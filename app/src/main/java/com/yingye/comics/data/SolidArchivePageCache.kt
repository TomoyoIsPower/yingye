package com.yingye.comics.data

import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.IInArchive
import net.sf.sevenzipjbinding.ISequentialOutStream
import net.sf.sevenzipjbinding.SevenZipException
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 固实（solid）7z/RAR 归档的页面缓存器。
 *
 * 固实归档必须从块开头顺序解压才能得到内部任意一页；若每个页面/缩略图都调用一次 extractSlow，
 * 每次都会从归档开头重新读取并解压，SMB 上会反复打满带宽且页面/缩略图严重排队。
 * 这里只在首次需要某页时启动一个后台线程，调用一次 IInArchive.extract(全部缺失页)：
 *  - 解出的每一页立即落盘为独立缓存文件；
 *  - openEntry 等待目标页缓存文件出现后直接读取；
 *  - 当前页、相邻页预载与缩略图共享同一次顺序解压的结果，不再重复从归档头读取；
 *  - 已缓存页面（例如第二次打开同一本漫画）直接命中磁盘缓存，零网络读取。
 * 线程/关闭安全：原生 extract 调用由调用方的 ioLock 串行化；关闭前先 markClosing() 唤醒所有等待者并禁止再启动原生提取，
 * 调用方随后在 ioLock 内等待正在运行的 extract 返回后再关闭原生归档。
 */
internal class SolidArchivePageCache(
    private val archive: IInArchive,
    private val pageEntries: List<ArchiveEntry>,
    private val archiveIndices: List<Int>,
    private val cacheDir: File,
    private val cacheKey: String,
    private val ioLock: Any,
) {
    private val archiveToPage: Map<Int, Int> = HashMap<Int, Int>(archiveIndices.size).apply {
        archiveIndices.forEachIndexed { pageIndex, archiveIndex -> put(archiveIndex, pageIndex) }
    }
    private val stateLock = ReentrantLock()
    private val pageAvailable = stateLock.newCondition()
    private var workerRunning = false
    private var failure: Throwable? = null
    @Volatile private var closing = false

    init {
        cacheDir.mkdirs()
    }

    private fun cacheFile(pageIndex: Int): File = File(cacheDir, "${cacheKey}_$pageIndex.bin")

    private fun isCached(file: File): Boolean = file.exists() && file.length() > 0L

    /** 由归档源在 close() 开始时调用：唤醒所有等待者，禁止继续启动/等待解压。 */
    fun markClosing() {
        closing = true
        stateLock.withLock { pageAvailable.signalAll() }
    }

    fun openEntry(entry: ArchiveEntry): InputStream {
        val pageIndex = entry.index
        if (pageIndex !in pageEntries.indices || pageEntries[pageIndex].name != entry.name) {
            error("归档页码越界：$pageIndex")
        }
        return stateLock.withLock {
            while (true) {
                if (closing) error("归档已关闭")
                val dest = cacheFile(pageIndex)
                if (dest.exists() && dest.length() > 0L) {
                    // 已解出的页面直接读本地缓存；不触碰原生对象
                    val bytes = runCatching { dest.readBytes() }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) {
                        runCatching { dest.setLastModified(System.currentTimeMillis()) }
                        return@withLock ByteArrayInputStream(bytes)
                    }
                    // 损坏/空的缓存文件：删除后由解压任务重建
                    runCatching { dest.delete() }
                }
                failure?.let { err ->
                    throw IllegalStateException("固实归档解压失败：${err.message ?: err.javaClass.simpleName}", err)
                }
                if (!workerRunning) {
                    // 没有可用缓存且没有解压任务（首次访问、或缓存页面被清理后再次访问）：启动一次顺序解压
                    startWorkerLocked()
                    if (!workerRunning) {
                        // 没有缺失页却仍读不到目标缓存（通常是缓存目录不可写/损坏），报错而非无限等待
                        error("无法读取固实归档页面缓存：${entry.name}")
                    }
                }
                // 每完成一页、解压线程结束或关闭都会 signalAll；无超时等待即可
                pageAvailable.awaitUninterruptibly()
            }
            @Suppress("UNREACHABLE_CODE")
            error("unreachable")
        }
    }

    /** 调用方必须持有 stateLock。 */
    private fun startWorkerLocked() {
        if (closing || workerRunning) return
        workerRunning = true
        failure = null
        val missing = pageEntries.filter { page -> !isCached(cacheFile(page.index)) }
            .sortedBy { page -> archiveIndices[page.index] }
        if (missing.isEmpty()) {
            workerRunning = false
            pageAvailable.signalAll()
            return
        }
        val selected = IntArray(missing.size) { i -> archiveIndices[missing[i].index] }
        Thread({ runExtraction(selected) }, "solid-archive-extract").apply {
            isDaemon = true
            start()
        }
    }

    private fun runExtraction(selectedArchiveIndices: IntArray) {
        var error: Throwable? = null
        try {
            synchronized(ioLock) {
                if (!closing) {
                    archive.extract(selectedArchiveIndices, false, ExtractAllCallback())
                }
            }
        } catch (t: Throwable) {
            error = t
        } finally {
            stateLock.withLock {
                workerRunning = false
                if (error != null && failure == null) failure = error
                pageAvailable.signalAll()
            }
        }
    }

    /** 一次 extract 调用的回调：按归档条目索引将每页写入 <cacheKey>_<pageIndex>.bin（先写唯一 .part 再改名）。 */
    private inner class ExtractAllCallback : IArchiveExtractCallback {
        private var out: FileOutputStream? = null
        private var currentPage = -1
        private var currentPart: File? = null

        override fun getStream(index: Int, extractAskMode: ExtractAskMode?): ISequentialOutStream? {
            if (extractAskMode != ExtractAskMode.EXTRACT) return null
            val page = archiveToPage[index] ?: return null
            // 唯一临时名：快速重新打开同一本固实归档时，新旧解压任务可能短暂并存，不能共用同一个 .part
            val part = File(cacheDir, "${cacheKey}_${page}_${System.nanoTime()}_${System.identityHashCode(Thread.currentThread())}.part")
            val fos = try {
                FileOutputStream(part)
            } catch (e: IOException) {
                throw SevenZipException("无法创建页面缓存文件：${e.message}", e)
            }
            out = fos
            currentPage = page
            currentPart = part
            return ISequentialOutStream { data ->
                try {
                    fos.write(data)
                } catch (e: IOException) {
                    throw SevenZipException("写入页面缓存失败：${e.message}", e)
                }
                data.size
            }
        }

        override fun prepareOperation(extractAskMode: ExtractAskMode?) = Unit

        override fun setOperationResult(extractOperationResult: ExtractOperationResult?) {
            val fos = out
            out = null
            runCatching { fos?.close() }
            val part = currentPart
            currentPart = null
            val page = currentPage
            currentPage = -1
            if (part != null && page >= 0) {
                if (extractOperationResult == ExtractOperationResult.OK) {
                    try {
                        val dest = cacheFile(page)
                        if (dest.exists() && dest.length() > 0L) {
                            // 另一解压任务已先产出完整缓存：保留它，丢弃自己的临时文件
                            runCatching { part.delete() }
                        } else {
                            if (dest.exists()) runCatching { dest.delete() }
                            if (!part.renameTo(dest)) {
                                part.copyTo(dest, overwrite = true)
                                runCatching { part.delete() }
                            }
                        }
                    } catch (t: Throwable) {
                        recordFailure(t)
                        runCatching { part.delete() }
                    }
                } else {
                    recordFailure(IllegalStateException("${pageEntries.getOrNull(page)?.name ?: "page_$page"} 解压失败：$extractOperationResult${if (extractOperationResult == ExtractOperationResult.WRONG_PASSWORD) "（不支持加密归档）" else ""}"))
                    runCatching { part.delete() }
                }
            } else if (extractOperationResult != null && extractOperationResult != ExtractOperationResult.OK) {
                recordFailure(IllegalStateException("固实归档条目解压失败：$extractOperationResult"))
            }
            // 每完成一页立即唤醒等待该页的读取（当前页解码、缩略图、相邻页预载）
            stateLock.withLock { pageAvailable.signalAll() }
        }

        private fun recordFailure(t: Throwable) {
            stateLock.withLock { if (failure == null) failure = t }
        }

        override fun setTotal(total: Long) = Unit

        override fun setCompleted(complete: Long) = Unit
    }
}
