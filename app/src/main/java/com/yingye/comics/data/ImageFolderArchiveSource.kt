package com.yingye.comics.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import com.hierynomus.smbj.share.File as SmbFile

/** 把本地 SAF 目录中直属的散装图片文件按自然顺序当作一本漫画的页面来读取。 */
class LocalImageFolderArchiveSource(
    private val context: Context,
    treeUri: Uri,
    relativeDir: String,
) : ArchiveSource {
    private val pageUris: List<Uri>
    private val pageEntries: List<ArchiveEntry>

    init {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: error("无法访问散图目录（URI 权限可能已失效）")
        var cur = root
        for (seg in relativeDir.replace('\\', '/').trim('/').split('/').filter { it.isNotBlank() }) {
            cur = cur.findFile(seg) ?: error("找不到子目录：$seg")
        }
        if (!cur.exists() || !cur.isDirectory) error("散图目录不存在或不可读")
        val images = cur.listFiles()
            .filter { it.isFile && ComicNames.isImageEntry(it.name ?: "") }
            .sortedWith { a, b ->
                val an = a.name ?: ""
                val bn = b.name ?: ""
                val c = NaturalOrder.compareNatural(an, bn)
                if (c != 0) c else an.compareTo(bn)
            }
        pageUris = images.map { it.uri }
        pageEntries = images.mapIndexed { index, file ->
            val len = file.length()
            ArchiveEntry(file.name ?: "page_${index + 1}", len, len, index)
        }
    }

    override fun pages(): List<ArchiveEntry> = pageEntries

    override fun openEntry(entry: ArchiveEntry): InputStream {
        val i = entry.index
        if (i !in pageEntries.indices || pageEntries[i].name != entry.name) error("散图页码越界：$i")
        return context.contentResolver.openInputStream(pageUris[i]) ?: error("无法读取图片：${entry.name}")
    }

    override fun close() = Unit
}

/**
 * 把 SMB 2/3 远程目录中直属的散装图片文件按自然顺序当作一本漫画的页面来读取：
 *  - 打开时只列一次目录获得页面清单，不预下载图片；
 *  - 读取某一页时通过单条 SMB 会话读取该图片字节（由 PageDecoder 做解码与内存缓存）；
 *  - 页面顺序与 ZIP 归档一致：自然排序，忽略隐藏文件/Thumbs.db/desktop.ini 等。
 */
class SmbImageFolderArchiveSource(
    config: SmbConnectionConfig,
    remoteDir: String,
) : ArchiveSource {
    private val client: SMBClient
    private var connection: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null
    private val ioLock = Any()
    private val directoryPath = SmbPaths.normalize(remoteDir)
    private val pageEntries: List<ArchiveEntry>
    private val pagePaths: List<String>
    private var closed = false

    init {
        client = SMBClient(
            SmbConfig.builder()
                .withTimeout(15, TimeUnit.SECONDS)
                .withSoTimeout(30, TimeUnit.SECONDS)
                .build()
        )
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
            val infos = connected.list(directoryPath)
            val images = ArrayList<Pair<String, Long>>()
            for (info in infos) {
                val name = info.fileName ?: continue
                val isDir = (info.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                if (isDir) continue
                if (!ComicNames.isImageEntry(name)) continue
                images.add(name to info.endOfFile)
            }
            images.sortWith { a, b ->
                val c = NaturalOrder.compareNatural(a.first, b.first)
                if (c != 0) c else a.first.compareTo(b.first)
            }
            pagePaths = images.map { if (directoryPath.isEmpty()) it.first else "$directoryPath\\${it.first}" }
            pageEntries = images.mapIndexed { index, (name, size) ->
                ArchiveEntry(name, size, size, index)
            }
        } catch (t: Throwable) {
            runCatching { close() }
            throw t
        }
    }

    override fun pages(): List<ArchiveEntry> = pageEntries

    override fun openEntry(entry: ArchiveEntry): InputStream {
        val i = entry.index
        if (i !in pageEntries.indices || pageEntries[i].name != entry.name) error("散图页码越界：$i")
        return ByteArrayInputStream(readPageBytes(i))
    }

    private fun readPageBytes(index: Int): ByteArray = synchronized(ioLock) {
        if (closed) error("SMB 散图会话已关闭")
        val sh = share ?: error("SMB 连接不可用")
        val path = pagePaths.getOrElse(index) { error("散图页码越界：$index") }
        var remote: SmbFile? = null
        try {
            remote = sh.openFile(
                path,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(1024 * 1024)
            var offset = 0L
            while (true) {
                val read = remote.read(buffer, offset)
                if (read <= 0) break
                out.write(buffer, 0, read)
                offset += read.toLong()
            }
            if (out.size() <= 0) error("图片数据为空：${entryName(index)}")
            out.toByteArray()
        } finally {
            runCatching { remote?.close() }
        }
    }

    private fun entryName(index: Int): String = pageEntries.getOrNull(index)?.name ?: "page_${index + 1}"

    override fun close() {
        if (closed) return
        closed = true
        runCatching { share?.close() }
        runCatching { session?.close() }
        runCatching { connection?.close() }
        runCatching { client.close() }
        share = null
        session = null
        connection = null
    }
}
