package com.yingye.comics.data

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import java.util.zip.Inflater
import com.hierynomus.smbj.share.File as SmbFile

/**
 * SMB 2/3 上的“远程 ZIP/CBZ”随机访问实现：
 *  - 只读取文件末尾 EOCD 与中央目录（通常几十 KB），立即得到全部页面列表（自然排序、已过滤图片）；
 *  - 打开某一页时，只读取该条目的本地文件头 + 压缩数据并在内存解压（store/deflate）；
 *  - 解压后的页面字节缓存到 pageCacheDir（bookKey 区分书籍），已缓存的页面零网络读取；
 *  - 供阅读器“首屏立即可见 + 后台逐页预取缓存”使用，不需要先完整下载整本漫画。
 *
 * 纯 JVM 实现（SMBJ + java.util.zip.Inflater），可在 JVM 测试中直接对真实服务器联调。
 * 限制：不支持 ZIP64、加密 ZIP、非 store/deflate 的压缩方式（例如 deflate64）；这些会抛出带说明的异常。
 */
class SmbZipArchiveSource(
    private val config: SmbConnectionConfig,
    remotePath: String,
    private val fileSize: Long,
    private val pageCacheDir: File,
    private val bookKey: String,
    /** false = 不读写磁盘页缓存（用于封面等一次性读取，避免把整页原图留在 SMB 页面缓存中）。 */
    private val persistPageCache: Boolean = true,
) : ArchiveSource {

    private data class ZipMeta(
        val name: String,
        val method: Int,
        val compressedSize: Long,
        val uncompressedSize: Long,
        val localHeaderOffset: Long,
    )

    private val readLock = Any()
    private val fetchLock = Any()
    private val client: SMBClient
    private var connection: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null
    private var remote: SmbFile? = null
    private val remoteFilePath = SmbPaths.normalize(remotePath)
    private val metas: List<ZipMeta>
    private val pageEntries: List<ArchiveEntry>
    private var closed = false

    init {
        require(remoteFilePath.isNotEmpty()) { "远程路径为空" }
        if (persistPageCache) pageCacheDir.mkdirs()
        client = SMBClient(SmbConfig.builder().withTimeout(15, TimeUnit.SECONDS).withSoTimeout(30, TimeUnit.SECONDS).build())
        try {
            val conn = client.connect(config.host, config.port)
            connection = conn
            val auth = AuthenticationContext(config.username.ifBlank { "guest" }, config.password.toCharArray(), config.domain)
            val sess = conn.authenticate(auth)
            session = sess
            val connected = sess.connectShare(config.share)
            if (connected !is DiskShare) {
                runCatching { connected.close() }
                error("共享 “${config.share}” 不是磁盘共享")
            }
            share = connected
            remote = connected.openFile(
                remoteFilePath,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )
            val parsed = parseCentralDirectory()
            metas = parsed
            pageEntries = parsed.mapIndexed { index, meta ->
                ArchiveEntry(meta.name, meta.uncompressedSize, meta.compressedSize, index)
            }
        } catch (t: Throwable) {
            runCatching { close() }
            throw t
        }
    }

    override fun pages(): List<ArchiveEntry> = pageEntries

    /** 读取（必要时远程获取并解压、写磁盘缓存）某一页的原始图片字节。 */
    override fun openEntry(entry: ArchiveEntry): InputStream = ByteArrayInputStream(readPageBytes(entry.index))

    /** 后台预取用：确保某页已写入磁盘缓存（返回时该页可零网络读取）。 */
    fun ensureCached(entry: ArchiveEntry) {
        readPageBytes(entry.index)
    }

    fun isCached(entry: ArchiveEntry): Boolean {
        val f = cacheFile(entry.index)
        return f.exists() && f.length() > 0
    }

    fun cachedCount(): Int = pageEntries.count { isCached(it) }

    private fun cacheFile(index: Int): File = File(pageCacheDir, "${bookKey}_$index.bin")

    private fun readPageBytes(index: Int): ByteArray {
        val meta = metas.getOrElse(index) { error("页码越界: $index") }
        if (!persistPageCache) {
            // 仅内存解压本次读取的页，不落盘：封面解码后只在 covers 里保留 384px 缩略图
            synchronized(fetchLock) { return fetchPage(meta) }
        }
        val cf = cacheFile(index)
        if (cf.exists()) {
            val cached = cf.readBytes()
            if (cached.isNotEmpty()) {
                // 命中缓存时刷新访问时间，供自动清理按「最久未使用」淘汰
                runCatching { cf.setLastModified(System.currentTimeMillis()) }
                return cached
            }
        }
        synchronized(fetchLock) {
            if (cf.exists()) {
                val cached = cf.readBytes()
                if (cached.isNotEmpty()) {
                    runCatching { cf.setLastModified(System.currentTimeMillis()) }
                    return cached
                }
            }
            val bytes = fetchPage(meta)
            try {
                val tmp = File(cf.parentFile, cf.name + ".tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(cf)) {
                    tmp.copyTo(cf, overwrite = true)
                    tmp.delete()
                }
            } catch (_: Throwable) {
                // 写缓存失败不影响本次读取
            }
            return bytes
        }
    }

    private fun fetchPage(meta: ZipMeta): ByteArray {
        val f = remote ?: error("SMB 连接已关闭")
        val header = readRemoteFully(f, meta.localHeaderOffset, 30)
        val sig = le32(header, 0)
        if (sig != 0x04034b50L) error("ZIP 本地文件头签名无效（offset=${meta.localHeaderOffset}）")
        val nameLen = le16(header, 26)
        val extraLen = le16(header, 28)
        val dataOffset = meta.localHeaderOffset + 30 + nameLen + extraLen
        if (meta.compressedSize <= 0 || meta.compressedSize > MAX_PAGE_COMPRESSED) error("页面压缩数据大小异常: ${meta.compressedSize}")
        val compressedSize = meta.compressedSize.toInt()
        // 大尺寸页面（≥2MB，且处于正常阅读/预取而非封面/页数统计）：
        // 用 4 条独立 SMB 连接按 1MB 分块并行读取压缩数据，突破单连接约 20MB/s 的读取上限；失败自动回退单连接 1MB 缓冲顺序读。
        val compressed: ByteArray = if (persistPageCache && compressedSize >= PARALLEL_PAGE_MIN_BYTES) {
            try {
                val buffer = ByteArray(compressedSize)
                val got = kotlinx.coroutines.runBlocking {
                    SmbBrowser.downloadParallel(
                        config = config,
                        remotePath = remoteFilePath,
                        totalSize = compressedSize.toLong(),
                        parallelism = PARALLEL_PAGE_CONNECTIONS,
                        startOffset = dataOffset,
                        partSize = 1024L * 1024L,
                    ) { position, block, length ->
                        System.arraycopy(block, 0, buffer, position.toInt(), length)
                    }
                }
                if (got == compressedSize.toLong()) buffer else readRemoteFully(f, dataOffset, compressedSize)
            } catch (t: Throwable) {
                readRemoteFully(f, dataOffset, compressedSize)
            }
        } else {
            readRemoteFully(f, dataOffset, compressedSize)
        }
        return when (meta.method) {
            0 -> compressed
            8 -> inflateRaw(compressed)
            else -> error("不支持的 ZIP 压缩方式 method=${meta.method}（远程阅读仅支持 store/deflate）")
        }
    }

    private fun inflateRaw(compressed: ByteArray): ByteArray {
        val inflater = Inflater(true)
        try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream(64 * 1024)
            val buf = ByteArray(128 * 1024)
            while (!inflater.finished()) {
                val n = try {
                    inflater.inflate(buf)
                } catch (t: Throwable) {
                    error("ZIP 数据解压失败：${t.message ?: t.javaClass.simpleName}")
                }
                if (n > 0) {
                    out.write(buf, 0, n)
                } else if (inflater.finished()) {
                    break
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break
                } else {
                    break
                }
            }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    // ---------- 远程随机读取 ----------
    private fun readRemoteFully(f: SmbFile, offset: Long, length: Int): ByteArray {
        if (offset < 0 || length < 0 || length > MAX_SINGLE_READ) error("非法读取范围: offset=$offset length=$length")
        val out = ByteArray(length)
        if (length == 0) return out
        synchronized(readLock) {
            // 1MB 大缓冲读取：把每次 SMB READ 的有效载荷从 64KB 提升到 1MB，显著减少往返（阅读页/封面/索引通用）
            val chunkSize = minOf(length, 1024 * 1024).coerceAtLeast(1)
            val chunk = ByteArray(chunkSize)
            var pos = 0
            while (pos < length) {
                val want = minOf(chunk.size, length - pos)
                val n = try {
                    f.read(chunk, offset + pos)
                } catch (t: Throwable) {
                    error("SMB 读取失败：${t.message ?: t.javaClass.simpleName}")
                }
                if (n <= 0) break
                val copy = minOf(n, want)
                System.arraycopy(chunk, 0, out, pos, copy)
                pos += copy
                if (n < 0) break
            }
            if (pos < length) error("远程读取不完整：期望 $length 字节，实际 $pos 字节（offset=$offset）")
        }
        return out
    }

    // ---------- 中央目录解析 ----------
    private fun parseCentralDirectory(): List<ZipMeta> {
        val f = remote ?: error("SMB 连接未建立")
        if (fileSize < 22) error("文件过小，不是有效的 ZIP")
        val tailLen = minOf(fileSize, 70_000L).toInt()
        val tail = readRemoteFully(f, fileSize - tailLen, tailLen)
        var eocd = -1
        for (i in tail.size - 22 downTo 0) {
            if (le32(tail, i) == EOCD_SIG) {
                // 注释长度必须落在尾部范围内，避免把 ZIP 注释里的伪签名当作 EOCD
                val commentLen = le16(tail, i + 20)
                if (i + 22 + commentLen <= tail.size) {
                    eocd = i
                    break
                }
            }
        }
        if (eocd < 0) error("找不到 ZIP 结束记录（EOCD）")
        var totalEntries = le16(tail, eocd + 10).toLong()
        var cdSize = le32(tail, eocd + 12)
        var cdOffset = le32(tail, eocd + 16)
        // ZIP64：经典 EOCD 的计数字段溢出时，使用其前面的 ZIP64 定位器指向 ZIP64 EOCD 记录
        if (totalEntries == 0xFFFFL || cdSize == 0xFFFFFFFFL || cdOffset == 0xFFFFFFFFL) {
            if (eocd >= 20 && le32(tail, eocd - 20) == ZIP64_LOCATOR_SIG) {
                val zip64EocdOffset = le64(tail, eocd - 20 + 8)
                val rec = readRemoteFully(f, zip64EocdOffset, 56)
                if (le32(rec, 0) != ZIP64_EOCD_SIG) error("ZIP64 EOCD 记录无效")
                totalEntries = le64(rec, 32)
                cdSize = le64(rec, 40)
                cdOffset = le64(rec, 48)
            } else {
                error("暂不支持缺少 ZIP64 定位器的超大 ZIP")
            }
        }
        if (cdSize <= 0 || cdSize > MAX_CENTRAL_DIR) error("ZIP 中央目录大小异常")
        if (totalEntries < 0 || totalEntries > 10_000_000L) error("ZIP 条目数量异常")
        val cd = readRemoteFully(f, cdOffset, cdSize.toInt())
        val list = ArrayList<ZipMeta>()
        var p = 0
        var count = 0L
        while (p + 46 <= cd.size && count < totalEntries) {
            if (le32(cd, p) != 0x02014b50L) error("ZIP 中央目录记录损坏（offset=$p）")
            val flags = le16(cd, p + 8)
            val method = le16(cd, p + 10)
            var compSize = le32(cd, p + 20)
            var uncompSize = le32(cd, p + 24)
            val nameLen = le16(cd, p + 28)
            val extraLen = le16(cd, p + 30)
            val commentLen = le16(cd, p + 32)
            val diskStart = le16(cd, p + 34)
            var localOffset = le32(cd, p + 42)
            if (p + 46 + nameLen + extraLen + commentLen > cd.size) error("ZIP 中央目录被截断")
            // ZIP64 扩展字段（id=0x0001）：按「未压缩大小、压缩大小、本地头偏移、磁盘号」顺序只存放溢出的字段
            if (compSize == 0xFFFFFFFFL || uncompSize == 0xFFFFFFFFL || localOffset == 0xFFFFFFFFL || diskStart == 0xFFFF) {
                var e = p + 46 + nameLen
                val extraEnd = e + extraLen
                while (e + 4 <= extraEnd) {
                    val id = le16(cd, e)
                    val sz = le16(cd, e + 2)
                    val dataStart = e + 4
                    if (dataStart + sz > extraEnd) break
                    if (id == 0x0001) {
                        var q = dataStart
                        val qEnd = dataStart + sz
                        if (uncompSize == 0xFFFFFFFFL && q + 8 <= qEnd) {
                            uncompSize = le64(cd, q)
                            q += 8
                        }
                        if (compSize == 0xFFFFFFFFL && q + 8 <= qEnd) {
                            compSize = le64(cd, q)
                            q += 8
                        }
                        if (localOffset == 0xFFFFFFFFL && q + 8 <= qEnd) {
                            localOffset = le64(cd, q)
                            q += 8
                        }
                        break
                    }
                    e = dataStart + sz
                }
            }
            if (compSize == 0xFFFFFFFFL || uncompSize == 0xFFFFFFFFL || localOffset == 0xFFFFFFFFL) error("ZIP64 条目信息缺失")
            val name = decodeZipName(cd.copyOfRange(p + 46, p + 46 + nameLen), flags)
            if (ComicNames.isImageEntry(name)) {
                list.add(ZipMeta(name, method, compSize, uncompSize, localOffset))
            }
            p += 46 + nameLen + extraLen + commentLen
            count++
        }
        return list.sortedWith { a, b ->
            val c = NaturalOrder.compareNatural(a.name, b.name)
            if (c != 0) c else a.name.compareTo(b.name)
        }
    }

    private fun le64(b: ByteArray, o: Int): Long {
        var v = 0L
        for (i in 0 until 8) {
            v = v or ((b[o + i].toLong() and 0xFFL) shl (8 * i))
        }
        return v
    }

    private fun decodeZipName(bytes: ByteArray, flags: Int): String {
        if (flags and 0x800 != 0) return String(bytes, Charsets.UTF_8)
        return try {
            val dec = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            dec.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (t: Throwable) {
            String(bytes, Charset.forName("GB18030"))
        }
    }

    private fun le16(b: ByteArray, o: Int): Int = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    private fun le32(b: ByteArray, o: Int): Long =
        (b[o].toLong() and 0xFFL) or
            ((b[o + 1].toLong() and 0xFFL) shl 8) or
            ((b[o + 2].toLong() and 0xFFL) shl 16) or
            ((b[o + 3].toLong() and 0xFFL) shl 24)

    override fun close() {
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

    companion object {
        private const val MAX_SINGLE_READ = 256 * 1024 * 1024
        private const val MAX_PAGE_COMPRESSED = 256L * 1024 * 1024
        /** 阅读大页面时启用多连接分段并行读取的阈值/连接数（1MB 读取块、1MB 分块）。 */
        private const val PARALLEL_PAGE_MIN_BYTES = 2 * 1024 * 1024
        private const val PARALLEL_PAGE_CONNECTIONS = 4
        private const val MAX_CENTRAL_DIR = 64L * 1024 * 1024
        private const val EOCD_SIG = 0x06054b50L
        private const val ZIP64_LOCATOR_SIG = 0x07064b50L
        private const val ZIP64_EOCD_SIG = 0x06064b50L
    }
}
