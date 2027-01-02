package com.yingye.comics.data

import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IInArchive
import net.sf.sevenzipjbinding.PropID
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile

/**
 * 基于 7-Zip-JBinding 的本地归档读取器，统一支持 RAR4/RAR5（.rar/.cbr）、7z（.7z/.cb7）与 TAR（.tar/.cbt）。
 *  - 打开时只解析归档目录并筛选图片条目（自然排序），不整包解压；
 *  - 读取某一页时由 7-Zip 引擎按条目解压到内存字节流（由 PageDecoder 做后续解码/内存缓存）；
 *  - 若归档为固实（solid，例如默认 7z/CB7）且提供了 pageCacheDir/cacheKey，则首次取页时只做一次顺序解压并把每页写入页缓存，
 *    当前页/相邻页/缩略图共享结果，避免每次随机取页都从头重新解压；
 *  - 加密归档、损坏归档会抛出可读异常；不支持分卷（如 part1.rar / .z01 等）与 tar.gz/tgz。
 */
class SevenZipArchiveSource(
    file: File,
    pageCacheDir: File? = null,
    cacheKey: String = "",
) : ArchiveSource {

    private val raf: RandomAccessFile
    private val inStream: RandomAccessFileInStream
    private val archive: IInArchive
    private val archiveIndices: List<Int>
    private val pageEntries: List<ArchiveEntry>
    private val solidCache: SolidArchivePageCache?
    private val ioLock = Any()
    private var closed = false

    init {
        val openedRaf = RandomAccessFile(file, "r")
        val openedStream = RandomAccessFileInStream(openedRaf)
        val openedArchive: IInArchive = try {
            // null = 自动识别 RAR/RAR5/7z/TAR 等容器
            SevenZip.openInArchive(null, openedStream)
        } catch (t: Throwable) {
            runCatching { openedStream.close() }
            runCatching { openedRaf.close() }
            throw IllegalStateException("无法打开压缩包（${formatHint(file.name)}）：${t.message ?: t.javaClass.simpleName}", t)
        }
        raf = openedRaf
        inStream = openedStream
        archive = openedArchive
        try {
            val candidates = ArrayList<Pair<ArchiveEntry, Int>>()
            val count = archive.numberOfItems
            for (i in 0 until count) {
                val isFolder = (runCatching { archive.getProperty(i, PropID.IS_FOLDER) }.getOrNull() as? Boolean) ?: false
                if (isFolder) continue
                val rawName = runCatching { archive.getStringProperty(i, PropID.PATH) }.getOrNull()
                    ?: runCatching { archive.getStringProperty(i, PropID.NAME) }.getOrNull()
                    ?: continue
                val name = rawName.replace('\\', '/').trimStart('/')
                if (name.isEmpty() || !ComicNames.isImageEntry(name)) continue
                val size = (runCatching { archive.getProperty(i, PropID.SIZE) }.getOrNull() as? Number)?.toLong() ?: 0L
                val packed = (runCatching { archive.getProperty(i, PropID.PACKED_SIZE) }.getOrNull() as? Number)?.toLong() ?: size
                candidates.add(ArchiveEntry(name, size.coerceAtLeast(0L), packed.coerceAtLeast(0L), 0) to i)
            }
            candidates.sortWith { a, b ->
                val c = NaturalOrder.compareNatural(a.first.name, b.first.name)
                if (c != 0) c else a.first.name.compareTo(b.first.name)
            }
            archiveIndices = candidates.map { it.second }
            pageEntries = candidates.mapIndexed { index, pair -> pair.first.copy(index = index) }
        } catch (t: Throwable) {
            runCatching { archive.close() }
            runCatching { inStream.close() }
            runCatching { raf.close() }
            throw t
        }
        val isSolid = runCatching { archive.getArchiveProperty(PropID.SOLID) as? Boolean ?: false }.getOrDefault(false)
        solidCache = if (isSolid && pageCacheDir != null && cacheKey.isNotBlank()) {
            SolidArchivePageCache(archive, pageEntries, archiveIndices, pageCacheDir, cacheKey, ioLock)
        } else {
            null
        }
    }

    private fun formatHint(name: String): String = when (ComicArchiveFormats.kindByName(name)) {
        ComicArchiveKind.RAR -> "RAR/CBR"
        ComicArchiveKind.SEVEN_ZIP -> "7z/CB7"
        ComicArchiveKind.TAR -> "TAR/CBT"
        else -> "归档"
    }

    override fun pages(): List<ArchiveEntry> = pageEntries

    override fun openEntry(entry: ArchiveEntry): InputStream {
        val i = entry.index
        if (i !in pageEntries.indices || pageEntries[i].name != entry.name) error("归档页码越界：$i")
        solidCache?.let { return it.openEntry(entry) }
        return synchronized(ioLock) {
            if (closed) error("压缩包已关闭")
            val out = ByteArrayOutputStream()
            val result = archive.extractSlow(archiveIndices[i]) { data ->
                out.write(data)
                data.size
            }
            if (result != ExtractOperationResult.OK) {
                error("解压失败（${entry.name}）：$result${if (result == ExtractOperationResult.WRONG_PASSWORD) "（不支持加密归档）" else ""}")
            }
            ByteArrayInputStream(out.toByteArray())
        }
    }

    override fun close() {
        // 与 openEntry 共用同一把锁，避免原生解压进行中被并发 close 销毁 JBindingSession。
        solidCache?.markClosing()
        synchronized(ioLock) {
            if (closed) return
            closed = true
            runCatching { archive.close() }
            runCatching { inStream.close() }
            runCatching { raf.close() }
        }
    }
}
