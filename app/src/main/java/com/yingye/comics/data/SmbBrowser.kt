package com.yingye.comics.data

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.msfscc.fileinformation.FileIdBothDirectoryInformation
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import com.hierynomus.smbj.share.File as SmbFile

/** SMB 2/3 连接参数（仅内存保存，密码不落盘）。 */
data class SmbConnectionConfig(
    val host: String,
    val port: Int = 445,
    val share: String,
    val username: String = "",
    val password: String = "",
    val domain: String = "",
)

data class SmbItem(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    /** 相对共享根的路径（反斜杠分隔）；共享根为空字符串。 */
    val path: String,
    /** 文件/文件夹在 Windows 上的修改时间（SMB LastWriteTime，epoch 毫秒）。 */
    val modifiedAt: Long = 0L,
) {
    val isComicArchive: Boolean get() = !isDirectory && ComicNames.isComicArchiveName(name)
    val isImage: Boolean get() = !isDirectory && ComicNames.isImageEntry(name)
}

/** 通过 SMB 取得的单个路径元数据。 */
data class SmbStat(val isDirectory: Boolean, val size: Long, val modifiedAt: Long)

/** 搜索/大小排序索引中的一本远程漫画。relativeDir 为相对导入目录根的子目录（'/' 分隔，根为空）。 */
data class SmbArchiveEntry(val relativeDir: String, val title: String, val path: String, val size: Long, val modifiedAt: Long)

/**
 * 基于 SMBJ（SMB 2/3）的只读局域网浏览与下载。
 * 说明：所有调用都应发生在 IO 线程（函数内部已用 Dispatchers.IO）。
 */
object SmbBrowser {

    private fun newConfig(): SmbConfig = SmbConfig.builder()
        .withTimeout(15, TimeUnit.SECONDS)
        .withSoTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun normalize(path: String): String = SmbPaths.normalize(path)

    private fun authenticate(config: SmbConnectionConfig): AuthenticationContext =
        AuthenticationContext(
            config.username.ifBlank { "guest" },
            config.password.toCharArray(),
            config.domain,
        )

    /**
     * 列出某个目录下的条目（文件夹 + 漫画归档 ZIP/CBZ/RAR/CBR/7z/CB7/TAR/CBT），目录在前。
     * includeImages=true 时额外包含散装图片文件（供「散图目录当作漫画」浏览与封面探测使用）。
     */
    suspend fun list(config: SmbConnectionConfig, directory: String, includeImages: Boolean = false): List<SmbItem> = withContext(Dispatchers.IO) {
        val dir = normalize(directory)
        val client = SMBClient(newConfig())
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        try {
            connection = client.connect(config.host, config.port)
            session = connection.authenticate(authenticate(config))
            val connected = session.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                error("共享 “${config.share}” 不是磁盘共享")
            }
            share = connected
            val infos: List<FileIdBothDirectoryInformation> = share.list(dir)
            val result = ArrayList<SmbItem>(infos.size)
            for (info in infos) {
                val name = info.fileName ?: continue
                if (name.isEmpty() || name == "." || name == "..") continue
                if (name.startsWith(".")) continue
                val isDir = (info.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                // 默认只关心文件夹与支持的漫画归档；目录浏览按需把散装图片也返回，由上层聚合为“散图漫画”。
                if (!isDir && !ComicNames.isComicArchiveName(name) && !(includeImages && ComicNames.isImageEntry(name))) continue
                if (isDir && (name.startsWith("$") || name.equals("System Volume Information", ignoreCase = true))) continue
                val childPath = if (dir.isEmpty()) name else "$dir\\$name"
                val modifiedAt = runCatching { info.lastWriteTime.toEpochMillis() }.getOrDefault(0L)
                result.add(SmbItem(name = name, isDirectory = isDir, size = info.endOfFile, path = childPath, modifiedAt = modifiedAt))
            }
            result.sortedWith { a, b ->
                if (a.isDirectory != b.isDirectory) {
                    if (a.isDirectory) -1 else 1
                } else {
                    NaturalOrder.compareNatural(a.name, b.name)
                }
            }
        } finally {
            runCatching { share?.close() }
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
        }
    }

    /** 读取单个远程路径的元数据（文件夹/文件大小、修改时间）；失败返回 null。 */
    suspend fun stat(config: SmbConnectionConfig, remotePath: String): SmbStat? = withContext(Dispatchers.IO) {
        val path = normalize(remotePath)
        if (path.isEmpty()) return@withContext null
        val client = SMBClient(newConfig())
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        try {
            connection = client.connect(config.host, config.port)
            session = connection.authenticate(authenticate(config))
            val connected = session.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                return@withContext null
            }
            share = connected
            val info = share.getFileInformation(path)
            val attrs = info.basicInformation.fileAttributes
            val isDir = (attrs and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
            val modified = runCatching { info.basicInformation.lastWriteTime.toEpochMillis() }.getOrDefault(0L)
            SmbStat(isDirectory = isDir, size = if (isDir) 0L else info.standardInformation.endOfFile, modifiedAt = modified)
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { share?.close() }
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
        }
    }

    /**
     * 探测服务器上当前账号可访问的盘符共享（C–Z，例如 E、F）；普通自定义共享名仍可手动输入。
     * 连接失败返回空列表。
     */
    suspend fun discoverDriveShares(config: SmbConnectionConfig): List<String> = withContext(Dispatchers.IO) {
        val client = SMBClient(newConfig())
        var connection: Connection? = null
        var session: Session? = null
        try {
            val conn = client.connect(config.host, config.port)
            connection = conn
            val sess = conn.authenticate(authenticate(config))
            session = sess
            val found = ArrayList<String>()
            for (c in 'C'..'Z') {
                val name = c.toString()
                val s = try {
                    sess.connectShare(name)
                } catch (t: Throwable) {
                    null
                }
                if (s != null) {
                    if (s is DiskShare) found.add(name)
                    runCatching { s.close() }
                }
            }
            found
        } catch (t: Throwable) {
            emptyList()
        } finally {
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
        }
    }

    /**
     * 用一条 SMB 连接广度优先遍历远程目录树，收集所有支持的漫画归档的标题、相对目录、大小与修改时间。
     * 供「搜索」「按大小/修改时间排序」「目录大小统计」使用；结果由调用方缓存。
     * 每处理一个目录检查一次 isCancelled()，取消时抛出 CancellationException。
     */
    suspend fun indexArchives(
        config: SmbConnectionConfig,
        rootDir: String,
        isCancelled: () -> Boolean = { false },
        onProgress: (dirsScanned: Int, archivesFound: Int) -> Unit = { _, _ -> },
    ): List<SmbArchiveEntry> = withContext(Dispatchers.IO) {
        val root = normalize(rootDir)
        val client = SMBClient(newConfig())
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        try {
            connection = client.connect(config.host, config.port)
            session = connection.authenticate(authenticate(config))
            val connected = session.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                error("共享 “${config.share}” 不是磁盘共享")
            }
            share = connected
            val out = ArrayList<SmbArchiveEntry>()
            val queue = ArrayDeque<String>()
            val visited = HashSet<String>()
            queue.add(root)
            var scanned = 0
            while (queue.isNotEmpty()) {
                if (isCancelled()) throw java.util.concurrent.CancellationException("已取消")
                val dir = queue.removeFirst()
                if (!visited.add(dir)) continue
                val infos: List<FileIdBothDirectoryInformation> = try {
                    share.list(dir)
                } catch (t: Throwable) {
                    scanned++
                    onProgress(scanned, out.size)
                    continue
                }
                scanned++
                for (info in infos) {
                    val name = info.fileName ?: continue
                    if (name.isEmpty() || name == "." || name == ".." || name.startsWith(".")) continue
                    val isDir = (info.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                    if (isDir) {
                        if (name.startsWith("$") || name.equals("System Volume Information", ignoreCase = true)) continue
                        val child = if (dir.isEmpty()) name else "$dir\\$name"
                        if (visited.size + queue.size < 200_000) queue.add(child)
                    } else if (ComicNames.isComicArchiveName(name)) {
                        val fullPath = if (dir.isEmpty()) name else "$dir\\$name"
                        val relDir = when {
                            root.isEmpty() -> dir
                            dir == root -> ""
                            dir.startsWith("$root\\") -> dir.substring(root.length + 1)
                            else -> dir
                        }
                        val modified = runCatching { info.lastWriteTime.toEpochMillis() }.getOrDefault(0L)
                        out.add(
                            SmbArchiveEntry(
                                relativeDir = relDir.replace('\\', '/'),
                                title = name.substringBeforeLast('.').ifBlank { name },
                                path = fullPath,
                                size = info.endOfFile,
                                modifiedAt = modified,
                            )
                        )
                    }
                }
                if (scanned % 4 == 0 || queue.isEmpty()) onProgress(scanned, out.size)
            }
            onProgress(scanned, out.size)
            out
        } finally {
            runCatching { share?.close() }
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
        }
    }

    /** 把共享中的文件分块读取下载到本地目标文件（阻塞版本，供封面/归档缓存等同步 IO 路径调用）；返回字节数。 */
    fun downloadBlocking(
        config: SmbConnectionConfig,
        remotePath: String,
        dest: File,
        onProgress: (Long) -> Unit = {},
    ): Long {
        val path = normalize(remotePath)
        val client = SMBClient(newConfig())
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        var remoteFile: SmbFile? = null
        try {
            connection = client.connect(config.host, config.port)
            session = connection.authenticate(authenticate(config))
            val connected = session.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                error("共享 “${config.share}” 不是磁盘共享")
            }
            share = connected
            val file = share.openFile(
                path,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )
            remoteFile = file
            var total = 0L
            // 增大读取缓冲到 1MB，减少 SMB READ 往返次数，显著提升顺序下载吞吐
            val buffer = ByteArray(1024 * 1024)
            dest.outputStream().use { out ->
                while (true) {
                    val read = file.read(buffer, total)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    total += read.toLong()
                    if (total and 0x3FFFFF < read) onProgress(total) // 约每 4MB 回调一次即可，避免进度回调过密拖慢
                }
                onProgress(total)
            }
            if (total <= 0L) error("下载到的文件为空")
            return total
        } finally {
            runCatching { remoteFile?.close() }
            runCatching { share?.close() }
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
        }
    }

    /** 把共享中的文件分块读取下载到本地目标文件；返回字节数。 */
    suspend fun download(
        config: SmbConnectionConfig,
        remotePath: String,
        dest: File,
        onProgress: (Long) -> Unit = {},
    ): Long = withContext(Dispatchers.IO) {
        downloadBlocking(config, remotePath, dest, onProgress)
    }

    /**
     * 直接把远程文件分块写入调用方提供的输出流（例如 SAF 下载目标），不再经过临时文件二次拷贝。
     * 1MB 读取缓冲减少往返；不关闭 output（由调用方负责）。返回写入的总字节数。
     */
    suspend fun downloadStream(
        config: SmbConnectionConfig,
        remotePath: String,
        output: java.io.OutputStream,
        onProgress: (Long) -> Unit = {},
    ): Long = withContext(Dispatchers.IO) {
        val path = normalize(remotePath)
        val client = SMBClient(newConfig())
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        var remoteFile: SmbFile? = null
        try {
            connection = client.connect(config.host, config.port)
            session = connection.authenticate(authenticate(config))
            val connected = session.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                error("共享 “${config.share}” 不是磁盘共享")
            }
            share = connected
            val file = share.openFile(
                path,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )
            remoteFile = file
            var total = 0L
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val read = file.read(buffer, total)
                if (read <= 0) break
                output.write(buffer, 0, read)
                total += read.toLong()
                if (total and 0x3FFFFF < read) onProgress(total)
            }
            onProgress(total)
            if (total <= 0L) error("下载到的文件为空")
            total
        } finally {
            runCatching { remoteFile?.close() }
            runCatching { share?.close() }
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
        }
    }

    /**
     * 多连接分段并行下载（用于大文件提速）：
     *  - 把文件按 [partSize]（默认 4MB）切块，[parallelism]（默认 4）个协程各自建立独立的 SMB 连接/会话并行读取；
     *  - 每个 1MB 读取块立即通过 [writeAt] 按文件位置写入目标（调用方用 FileChannel 随机写 SAF 文档，无需临时文件）；
     *  - 单个连接只需约 1MB 缓冲 × 连接数；超出单连接吞吐/往返延迟限制时可显著提升总速度；
     *  - 任一连接失败会取消其它分块并抛出异常，由调用方清理不完整文件并回退顺序下载。
     * 返回实际写入总字节数（等于 totalSize 才成功）。
     */
    suspend fun downloadParallel(
        config: SmbConnectionConfig,
        remotePath: String,
        totalSize: Long,
        parallelism: Int = 4,
        startOffset: Long = 0L,
        partSize: Long = 4L * 1024 * 1024,
        onProgress: (Long) -> Unit = {},
        writeAt: (position: Long, buffer: ByteArray, length: Int) -> Unit,
    ): Long = withContext(Dispatchers.IO) {
        require(totalSize > 0L) { "文件大小未知，无法并行下载" }
        require(startOffset >= 0L && partSize > 0L) { "非法起始偏移或分块大小" }
        val path = normalize(remotePath)
        val readSize = 1024 * 1024
        val chunkCount = ((totalSize + partSize - 1L) / partSize).toInt()
        val nextChunk = AtomicInteger(0)
        val downloaded = AtomicLong(0L)
        val workers = parallelism.coerceIn(1, 8).coerceAtMost(chunkCount)
        coroutineScope {
            (0 until workers).map {
                async(Dispatchers.IO) {
                    val client = SMBClient(newConfig())
                    var connection: Connection? = null
                    var session: Session? = null
                    var share: DiskShare? = null
                    var remoteFile: SmbFile? = null
                    try {
                        connection = client.connect(config.host, config.port)
                        session = connection.authenticate(authenticate(config))
                        val connected = session.connectShare(config.share)
                        if (connected !is DiskShare) {
                            runCatching { connected.close() }
                            error("共享 “${config.share}” 不是磁盘共享")
                        }
                        share = connected
                        val file = share.openFile(
                            path,
                            EnumSet.of(AccessMask.GENERIC_READ),
                            null,
                            SMB2ShareAccess.ALL,
                            SMB2CreateDisposition.FILE_OPEN,
                            null,
                        )
                        remoteFile = file
                        while (true) {
                            val chunk = nextChunk.getAndIncrement()
                            if (chunk >= chunkCount) break
                            val start = startOffset + chunk.toLong() * partSize
                            val end = minOf(startOffset + totalSize, start + partSize)
                            var pos = start
                            while (pos < end) {
                                val want = minOf(readSize.toLong(), end - pos).toInt()
                                val block = ByteArray(want)
                                val n = file.read(block, pos)
                                if (n <= 0) error("远程文件提前结束（位置 $pos / 总大小 $totalSize）")
                                // writeAt 的位置相对于读取区间起点（整文件下载时 startOffset=0 即绝对文件位置）
                                writeAt(pos - startOffset, block, n)
                                pos += n.toLong()
                                onProgress(downloaded.addAndGet(n.toLong()))
                            }
                        }
                    } finally {
                        runCatching { remoteFile?.close() }
                        runCatching { share?.close() }
                        runCatching { session?.close() }
                        runCatching { connection?.close() }
                        runCatching { client.close() }
                    }
                }
            }.awaitAll()
        }
        val total = downloaded.get()
        if (total != totalSize) error("并行下载字节数不完整：$total/$totalSize")
        onProgress(total)
        total
    }
}
