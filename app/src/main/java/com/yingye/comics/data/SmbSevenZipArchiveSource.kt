package com.yingye.comics.data

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IInArchive
import net.sf.sevenzipjbinding.IInStream
import net.sf.sevenzipjbinding.ISeekableStream
import net.sf.sevenzipjbinding.PropID
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import com.hierynomus.smbj.share.File as SmbFile

/**
 * 基于 SMB 2/3 随机读取的 7-Zip IInStream：7-Zip 引擎可像访问本地文件一样 seek/read 远程归档。
 * 仅传输引擎实际请求的字节：封面/按页提取无需整包下载；读到的内容由 PageDecoder 缓存。
 */
private class SmbSevenZipInStream(
    config: SmbConnectionConfig,
    remotePath: String,
    declaredFileSize: Long,
) : IInStream {

    private val client: SMBClient
    private var connection: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null
    private var remote: SmbFile? = null
    private val lock = Any()
    private val fileSize: Long
    private var position = 0L
    private var closed = false

    init {
        val path = SmbPaths.normalize(remotePath)
        require(path.isNotEmpty()) { "远程归档路径为空" }
        val c = SMBClient(
            SmbConfig.builder()
                .withTimeout(15, TimeUnit.SECONDS)
                .withSoTimeout(30, TimeUnit.SECONDS)
                .build()
        )
        client = c
        try {
            val conn = c.connect(config.host, config.port)
            connection = conn
            val sess = conn.authenticate(AuthenticationContext(config.username.ifBlank { "guest" }, config.password.toCharArray(), config.domain))
            session = sess
            val connected = sess.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                error("共享 “${config.share}” 不是磁盘共享")
            }
            share = connected
            val actualSize = if (declaredFileSize > 0L) declaredFileSize else {
                runCatching { connected.getFileInformation(path).standardInformation.endOfFile }.getOrDefault(0L)
            }
            fileSize = actualSize
            remote = connected.openFile(
                path,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )
        } catch (t: Throwable) {
            runCatching { close() }
            throw t
        }
    }

    override fun seek(offset: Long, seekOrigin: Int): Long = synchronized(lock) {
        if (closed) throw SevenZipException("SMB 归档输入流已关闭")
        val base = when (seekOrigin) {
            ISeekableStream.SEEK_SET -> 0L
            ISeekableStream.SEEK_CUR -> position
            ISeekableStream.SEEK_END -> fileSize
            else -> throw SevenZipException("不支持的 seek 基准：$seekOrigin")
        }
        position = (base + offset).coerceAtLeast(0L)
        position
    }

    override fun read(data: ByteArray): Int = synchronized(lock) {
        if (closed) throw SevenZipException("SMB 归档输入流已关闭")
        if (data.isEmpty()) return 0
        if (fileSize > 0L && position >= fileSize) return 0
        val f = remote ?: throw SevenZipException("SMB 归档文件不可用")
        val n = try {
            f.read(data, position)
        } catch (t: Throwable) {
            throw SevenZipException("SMB 读取失败：${t.message ?: t.javaClass.simpleName}", t)
        }
        if (n <= 0) return 0
        position += n.toLong()
        n
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            runCatching { remote?.close() }
            runCatching { share?.close() }
            runCatching { session?.close() }
            runCatching { connection?.close() }
            runCatching { client.close() }
            remote = null
            share = null
            session = null
            connection = null
        }
    }
}

/**
 * SMB 2/3 上的 RAR/RAR5（.rar/.cbr）、7z（.7z/.cb7）与 TAR（.tar/.cbt）归档：
 * 复用与本地 [SevenZipArchiveSource] 相同的 7-Zip 引擎解析逻辑，仅输入流改为按需随机读取的 SMB IInStream。
 * 固实归档（包括默认 7z/CB7）在阅读时只顺序解压一次并把每页缓存到 pageCacheDir，避免反复从归档头读取/解压。
 * 不支持加密归档与分卷归档；远程读取需要服务器支持随机读（标准 SMB 2/3 文件共享均支持）。
 */
class SmbSevenZipArchiveSource(
    config: SmbConnectionConfig,
    remotePath: String,
    fileSize: Long = 0L,
    pageCacheDir: File? = null,
    cacheKey: String = "",
) : ArchiveSource {

    private val inStream: SmbSevenZipInStream
    private val archive: IInArchive
    private val archiveIndices: List<Int>
    private val pageEntries: List<ArchiveEntry>
    private val solidCache: SolidArchivePageCache?
    private val ioLock = Any()
    private var closed = false

    init {
        val openedStream = SmbSevenZipInStream(config, remotePath, fileSize)
        inStream = openedStream
        val openedArchive: IInArchive = try {
            SevenZip.openInArchive(null, openedStream)
        } catch (t: Throwable) {
            runCatching { openedStream.close() }
            throw IllegalStateException("无法打开远程压缩包：${t.message ?: t.javaClass.simpleName}", t)
        }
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
            throw t
        }
        val isSolid = runCatching { archive.getArchiveProperty(PropID.SOLID) as? Boolean ?: false }.getOrDefault(false)
        solidCache = if (isSolid && pageCacheDir != null && cacheKey.isNotBlank()) {
            SolidArchivePageCache(archive, pageEntries, archiveIndices, pageCacheDir, cacheKey, ioLock)
        } else {
            null
        }
    }

    override fun pages(): List<ArchiveEntry> = pageEntries

    override fun openEntry(entry: ArchiveEntry): InputStream {
        val i = entry.index
        if (i !in pageEntries.indices || pageEntries[i].name != entry.name) error("归档页码越界：$i")
        solidCache?.let { return it.openEntry(entry) }
        return synchronized(ioLock) {
            if (closed) error("归档已关闭")
            val out = ByteArrayOutputStream()
            val result = archive.extractSlow(archiveIndices[i]) { data ->
                out.write(data)
                data.size
            }
            if (result != ExtractOperationResult.OK) {
                error("远程解压失败（${entry.name}）：$result${if (result == ExtractOperationResult.WRONG_PASSWORD) "（不支持加密归档）" else ""}")
            }
            ByteArrayInputStream(out.toByteArray())
        }
    }

    override fun close() {
        // 必须与 openEntry/extractSlow 共用同一把锁：7-Zip 原生会话正在解压时若被另一线程关闭，
        // 原生进度回调会访问已销毁的 mutex 并直接 abort（缩略图后台解码与退出阅读器竞态）。
        // 等待正在进行的原生调用结束后再关闭，且 closed=true 后 openEntry 不再触碰原生对象。
        solidCache?.markClosing()
        synchronized(ioLock) {
            if (closed) return
            closed = true
            runCatching { archive.close() }
            runCatching { inStream.close() }
        }
    }
}
