package com.yingye.comics.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.coroutineContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.abs

const val KIND_LOCAL_TREE = "LOCAL_TREE"
const val KIND_LOCAL_FILES = "LOCAL_FILES"
const val KIND_SMB = "SMB"
const val COMIC_KIND_DOC = "DOC"
const val COMIC_KIND_SMB = "SMB"
/** 散图目录虚拟漫画：目录内直属图片按自然顺序作为页面。 */
const val COMIC_KIND_LOOSE = "LOOSE"

/** 封面探测中间结果：含直属散图的目录（rel 为相对路径或 SMB 完整目录路径）。 */
private data class LooseImageDir(val rel: String, val count: Int, val size: Long)

/** 多选导入的一个本地文件（持久化 content URI）。 */
data class LocalFileEntry(val uri: String, val name: String, val size: Long = 0L, val modifiedAt: Long = 0L)

/**
 * 书架的一级条目：一个「导入的目录 / 书源」。
 *  - LOCAL_TREE：SAF 文件夹（零拷贝，保存 tree URI；内部按需浏览/读取）
 *  - LOCAL_FILES：多选漫画压缩包（ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT）形成的虚拟目录（包含所选文件 URI）
 *  - SMB：SMB 2/3 目录（保存 host/port/share/dir/用户名/密码；默认共享 E）
 */
data class LibraryDirectory(
    val id: String,
    val name: String,
    val kind: String,
    val addedAt: Long,
    val treeUri: String? = null,
    val files: List<LocalFileEntry> = emptyList(),
    val smbHost: String? = null,
    val smbPort: Int = 445,
    val smbShare: String? = null,
    val smbDir: String? = null,
    val smbUser: String? = null,
    val smbPassword: String? = null,
) {
    val isSmb: Boolean get() = kind == KIND_SMB
}

/** 目录内一本漫画的引用（id 稳定，用于持久化阅读进度）。 */
data class ComicRef(
    val id: String,
    val directoryId: String,
    val title: String,
    val kind: String, // COMIC_KIND_DOC | COMIC_KIND_SMB | COMIC_KIND_LOOSE
    val uri: String? = null,
    val remotePath: String? = null,
    val size: Long = 0L,
    val subtitle: String? = null,
    /** 散图目录相对路径：本地为相对 SAF tree 根的 '/' 子路径；SMB 为相对导入根的子路径（仅展示/回溯用，实际读取用 remotePath）。 */
    val looseDir: String? = null,
) {
    val isSmb: Boolean get() = kind == COMIC_KIND_SMB || (kind == COMIC_KIND_LOOSE && remotePath != null)
    val isLoose: Boolean get() = kind == COMIC_KIND_LOOSE
}

/** 目录内容的一行：子文件夹或漫画。modifiedAt 来自源文件/文件夹本身的修改时间（Windows 资源管理器口径）。 */
sealed interface DirEntry {
    val modifiedAt: Long
    data class Folder(val name: String, val path: String, override val modifiedAt: Long = 0L) : DirEntry
    data class Comic(val ref: ComicRef, override val modifiedAt: Long = 0L) : DirEntry
}

// 最近一次成功 SMB 导入的连接信息存储键（仅主机/端口/共享/用户名/密码，刻意不含目录/路径）
private const val KEY_SMB_LAST_HOST = "last_host"
private const val KEY_SMB_LAST_PORT = "last_port"
private const val KEY_SMB_LAST_SHARE = "last_share"
private const val KEY_SMB_LAST_USERNAME = "last_username"
private const val KEY_SMB_LAST_PASSWORD = "last_password"

/**
 * 目录书库仓库：
 *  - 导入本地文件夹只保存 tree URI（零拷贝，瞬间完成）；不复制任何漫画文件；
 *  - 打开某本本地漫画时才按需把该文件复制到私有缓存（仅一次），之后直接读取缓存；
 *  - SMB 漫画通过 SmbZipArchiveSource 远程随机按页读取，并缓存页面到磁盘；
 *  - 阅读进度 / 封面（内存 + 磁盘）按目录、漫画独立缓存。
 */
class LibraryRepository(private val context: Context) {

    private val dirPrefs = context.getSharedPreferences("manxia_directories_v1", Context.MODE_PRIVATE)
    private val progressPrefs = context.getSharedPreferences("manxia_progress_v2", Context.MODE_PRIVATE)
    private val historyPrefs = context.getSharedPreferences("manxia_history_v1", Context.MODE_PRIVATE)
    private val favoritePrefs = context.getSharedPreferences("manxia_favorites_v1", Context.MODE_PRIVATE)
    private val downloadPrefs = context.getSharedPreferences("manxia_download_prefs", Context.MODE_PRIVATE)
    private val downloadedPrefs = context.getSharedPreferences("manxia_downloaded_v1", Context.MODE_PRIVATE)
    private val scrollPrefs = context.getSharedPreferences("manxia_scroll_positions_v1", Context.MODE_PRIVATE)
    private val scrollPosMem = java.util.concurrent.ConcurrentHashMap<String, Pair<Int, Int>>()
    /**
     * 封面内存缓存：720px 缩略图单张约 1–2MB。预算按应用堆上限动态分配（堆的 1/4，限制在 48–128MB）：
     *  - 512MB 堆上限设备分配 128MB（约 80 张封面），足以同时保留「上一级目录 + 当前目录」两层的可见封面，
     *    来回切换时不会因 LRU 互相淘汰而让部分封面从磁盘重新解码（表现为先闪默认占位图、且每次闪的封面不同）；
     *  - 256MB 堆上限设备分配 64MB，低堆设备最低保持 48MB；实际占用仍由 LruCache 按 bitmap byteCount 严格限制。
     */
    private val coverMem = object : LruCache<String, Bitmap>(coverMemoryBudgetKb()) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
    /** 限制同时进行的 SMB 封面连接数，避免大量卡片同时请求把服务器/连接池压垮导致部分封面永久失败。 */
    private val smbCoverGate = Semaphore(6)
    private val storagePrefs = context.getSharedPreferences("manxia_storage_prefs", Context.MODE_PRIVATE)
    private val coverPrefs = context.getSharedPreferences("yingye_cover_prefs", Context.MODE_PRIVATE)
    /** 最近一次成功导入的 SMB 连接信息（不含目录/路径）；用于下次打开 SMB 导入对话框时回填。 */
    private val smbRememberPrefs = context.getSharedPreferences("yingye_smb_last_connection_v1", Context.MODE_PRIVATE)
    /** 搜索/大小统计用的档案索引内存缓存（目录 id → 档案列表）；SMB 索引同时落盘。 */
    private val archiveIndexMem = java.util.concurrent.ConcurrentHashMap<String, List<ArchiveMeta>>()
    /** 页数内存缓存（漫画 id → 总页数）与目录总页数缓存（"目录id|相对路径" → 总页数）。 */
    private val pageCountMem = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val folderPageCountMem = java.util.concurrent.ConcurrentHashMap<String, Int>()

    // ---------------- 目录浏览滚动位置（跨页面重建/从阅读器返回也保留） ----------------

    /** 读取最近一次成功导入的 SMB 连接信息；从未成功导入过或数据无效时返回 null。 */
    fun loadSmbLastConnection(): SmbLastConnection? {
        val host = smbRememberPrefs.getString(KEY_SMB_LAST_HOST, null)?.trim().orEmpty()
        if (host.isEmpty()) return null
        val port = smbRememberPrefs.getInt(KEY_SMB_LAST_PORT, SmbDefaults.PORT.toIntOrNull() ?: 445)
            .takeIf { it in 1..65535 } ?: (SmbDefaults.PORT.toIntOrNull() ?: 445)
        return SmbLastConnection(
            host = host,
            port = port,
            share = smbRememberPrefs.getString(KEY_SMB_LAST_SHARE, null)?.trim().orEmpty(),
            username = smbRememberPrefs.getString(KEY_SMB_LAST_USERNAME, null)?.trim().orEmpty(),
            password = smbRememberPrefs.getString(KEY_SMB_LAST_PASSWORD, null).orEmpty(),
        )
    }

    /** 仅在 SMB 连接并导入成功后调用：保存连接信息（不保存目录/路径）。 */
    fun saveSmbLastConnection(connection: SmbLastConnection) {
        val host = connection.host.trim()
        if (host.isEmpty()) return
        smbRememberPrefs.edit()
            .putString(KEY_SMB_LAST_HOST, host)
            .putInt(KEY_SMB_LAST_PORT, connection.port)
            .putString(KEY_SMB_LAST_SHARE, connection.share.trim())
            .putString(KEY_SMB_LAST_USERNAME, connection.username.trim())
            .putString(KEY_SMB_LAST_PASSWORD, connection.password)
            .apply()
    }

    private fun scrollStorageKey(directoryId: String, viewMode: String, path: String): String =
        "$directoryId|$viewMode|${path.trim('/')}"

    /** 读取某目录+视图+相对路径保存的「首个可见条目索引, 像素偏移」；无记录返回 null。 */
    fun getSavedScrollPosition(directoryId: String, viewMode: String, path: String): Pair<Int, Int>? {
        val key = scrollStorageKey(directoryId, viewMode, path)
        scrollPosMem[key]?.let { return it }
        val raw = scrollPrefs.getString("s_" + sha1Hex(key), null) ?: return null
        val parts = raw.split(',')
        if (parts.size != 2) return null
        val index = parts[0].toIntOrNull()?.coerceAtLeast(0) ?: return null
        val offset = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: return null
        val pos = index to offset
        scrollPosMem[key] = pos
        return pos
    }

    fun saveScrollPosition(directoryId: String, viewMode: String, path: String, index: Int, offset: Int) {
        val key = scrollStorageKey(directoryId, viewMode, path)
        val pos = index.coerceAtLeast(0) to offset.coerceAtLeast(0)
        scrollPosMem[key] = pos
        scrollPrefs.edit().putString("s_" + sha1Hex(key), "${pos.first},${pos.second}").apply()
    }

    // ---------------- 目录持久化 ----------------

    @Synchronized
    fun loadDirectories(): List<LibraryDirectory> {
        val raw = dirPrefs.getString(KEY_DIRS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<LibraryDirectory>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val files = ArrayList<LocalFileEntry>()
                val fa = o.optJSONArray("files") ?: JSONArray()
                for (j in 0 until fa.length()) {
                    val fo = fa.getJSONObject(j)
                    files.add(LocalFileEntry(fo.optString("uri"), fo.optString("name"), fo.optLong("size"), fo.optLong("modifiedAt")))
                }
                out.add(
                    LibraryDirectory(
                        id = o.optString("id"),
                        name = o.optString("name", "目录"),
                        kind = o.optString("kind", KIND_LOCAL_TREE),
                        addedAt = o.optLong("addedAt"),
                        treeUri = o.optString("treeUri").takeIf { it.isNotBlank() },
                        files = files,
                        smbHost = o.optString("smbHost").takeIf { it.isNotBlank() },
                        smbPort = o.optInt("smbPort", 445),
                        smbShare = o.optString("smbShare").takeIf { it.isNotBlank() },
                        smbDir = o.optString("smbDir"),
                        smbUser = o.optString("smbUser").takeIf { it.isNotBlank() },
                        smbPassword = o.optString("smbPassword"),
                    )
                )
            }
            out.filter { it.id.isNotBlank() }.sortedByDescending { it.addedAt }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    @Synchronized
    private fun saveDirectories(list: List<LibraryDirectory>) {
        val arr = JSONArray()
        for (d in list) {
            val o = JSONObject()
            o.put("id", d.id)
            o.put("name", d.name)
            o.put("kind", d.kind)
            o.put("addedAt", d.addedAt)
            o.put("treeUri", d.treeUri ?: "")
            val fa = JSONArray()
            for (f in d.files) {
                fa.put(JSONObject().put("uri", f.uri).put("name", f.name).put("size", f.size).put("modifiedAt", f.modifiedAt))
            }
            o.put("files", fa)
            o.put("smbHost", d.smbHost ?: "")
            o.put("smbPort", d.smbPort)
            o.put("smbShare", d.smbShare ?: "")
            o.put("smbDir", d.smbDir ?: "")
            o.put("smbUser", d.smbUser ?: "")
            o.put("smbPassword", d.smbPassword ?: "")
            arr.put(o)
        }
        dirPrefs.edit().putString(KEY_DIRS, arr.toString()).apply()
    }

    @Synchronized
    private fun appendDirectory(dir: LibraryDirectory): LibraryDirectory {
        val list = loadDirectories().filterNot { it.id == dir.id } + dir
        saveDirectories(list)
        return dir
    }

    @Synchronized
    fun removeDirectory(id: String): List<LibraryDirectory> {
        val list = loadDirectories().filterNot { it.id == id }
        saveDirectories(list)
        coverMem.remove("dir:$id")
        runCatching { coverDiskFile("dir:$id").delete() }
        invalidateDirectoryIndex(id)
        return list.sortedByDescending { it.addedAt }
    }

    /** 在书架上添加一个 SMB 目录（调用方应先确认连接与目录可读）。 */
    suspend fun addSmbDirectory(
        host: String,
        port: Int,
        share: String,
        directory: String,
        user: String,
        password: String,
    ): Result<LibraryDirectory> = withContext(Dispatchers.IO) {
        runCatching {
            val normDir = SmbPaths.normalize(directory)
            val existing = loadDirectories()
            val dup = existing.any {
                it.kind == KIND_SMB && it.smbHost == host && (it.smbShare ?: SmbDefaults.SHARE) == share &&
                    (it.smbDir ?: "").equals(normDir, ignoreCase = true)
            }
            if (dup) error("这个 SMB 目录已经在书架里了")
            val name = normDir.replace('\\', '/').substringAfterLast('/').ifBlank { "SMB 根目录" }
            val dir = LibraryDirectory(
                id = UUID.randomUUID().toString(),
                name = name,
                kind = KIND_SMB,
                addedAt = System.currentTimeMillis(),
                smbHost = host,
                smbPort = port,
                smbShare = share,
                smbDir = normDir,
                smbUser = user,
                smbPassword = password,
            )
            appendDirectory(dir)
        }
    }

    // ---------------- 本地导入（零拷贝，瞬间完成） ----------------

    /** 选择一个本地文件夹：只保存持久化的 tree URI，不复制/不逐个扫描，立即返回完成。 */
    suspend fun addLocalTreeDirectory(uri: Uri): Result<LibraryDirectory> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = loadDirectories()
            if (existing.any { it.kind == KIND_LOCAL_TREE && it.treeUri == uri.toString() }) {
                error("这个文件夹已经在书架里了")
            }
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Throwable) {
            }
            val name = try {
                DocumentFile.fromTreeUri(context, uri)?.name
            } catch (t: Throwable) {
                null
            }?.takeIf { it.isNotBlank() } ?: "本地目录"
            val dir = LibraryDirectory(
                id = UUID.randomUUID().toString(),
                name = name,
                kind = KIND_LOCAL_TREE,
                addedAt = System.currentTimeMillis(),
                treeUri = uri.toString(),
            )
            appendDirectory(dir)
        }
    }

    /** 多选漫画压缩包（ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT）：只保存 URI 引用与文件名，不复制文件，瞬间成为一张虚拟目录卡片。 */
    suspend fun addLocalFilesDirectory(uris: List<Uri>): Result<LibraryDirectory> = withContext(Dispatchers.IO) {
        runCatching {
            val files = ArrayList<LocalFileEntry>()
            for (u in uris) {
                val name = queryDisplayName(u) ?: u.lastPathSegment?.substringAfterLast('/') ?: continue
                if (!ComicNames.isComicArchiveName(name)) continue
                try {
                    context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Throwable) {
                }
                val size = querySize(u)
                val modified = queryModified(u)
                files.add(LocalFileEntry(uri = u.toString(), name = name, size = size, modifiedAt = modified))
            }
            if (files.isEmpty()) error("没有选择有效的漫画压缩包（ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT）")
            val name = if (files.size == 1) {
                files[0].name.substringBeforeLast('.').ifBlank { files[0].name }
            } else {
                "已选漫画 · ${files.size} 本"
            }
            val dir = LibraryDirectory(
                id = UUID.randomUUID().toString(),
                name = name,
                kind = KIND_LOCAL_FILES,
                addedAt = System.currentTimeMillis(),
                files = files,
            )
            appendDirectory(dir)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun querySize(uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        } catch (t: Throwable) {
            0L
        }
    }

    /** 读取文档的修改时间（DocumentsContract 的 last_modified 列，与系统文件管理器/资源管理器显示的修改时间一致；不支持时为 0）。 */
    private fun queryModified(uri: Uri): Long {
        val column = DocumentsContract.Document.COLUMN_LAST_MODIFIED
        return try {
            context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(column)
                    if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        } catch (t: Throwable) {
            0L
        }
    }

    fun smbConfigFor(dir: LibraryDirectory): SmbConnectionConfig = SmbConnectionConfig(
        host = dir.smbHost ?: SmbDefaults.HOST,
        port = dir.smbPort,
        share = dir.smbShare ?: SmbDefaults.SHARE,
        username = dir.smbUser ?: "",
        password = dir.smbPassword ?: "",
    )

    // ---------------- 目录浏览 ----------------

    /**
     * 列出目录（或其中某个相对子目录）的内容：文件夹在前，漫画在后。
     * subPath 使用 '/' 分隔的相对路径（SMB 内部会转换成反斜杠）。
     */
    suspend fun browseDirectory(dir: LibraryDirectory, subPath: String = ""): Result<List<DirEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            when (dir.kind) {
                KIND_LOCAL_FILES -> {
                    if (subPath.isNotEmpty()) emptyList() else dir.files.map { f ->
                        val title = f.name.substringBeforeLast('.').ifBlank { f.name }
                        val modified = if (f.modifiedAt > 0L) f.modifiedAt else queryModified(Uri.parse(f.uri))
                        DirEntry.Comic(
                            ref = ComicRef(
                                id = "${dir.id}:doc:${f.uri}",
                                directoryId = dir.id,
                                title = title,
                                kind = COMIC_KIND_DOC,
                                uri = f.uri,
                                size = f.size,
                                subtitle = f.name,
                            ),
                            modifiedAt = modified,
                        )
                    }
                }

                KIND_LOCAL_TREE -> {
                    val root = DocumentFile.fromTreeUri(context, Uri.parse(dir.treeUri ?: error("目录 URI 缺失")))
                        ?: error("无法访问该文件夹（URI 权限可能已失效）")
                    var cur = root
                    if (subPath.isNotEmpty()) {
                        for (seg in subPath.split('/')) {
                            cur = cur.findFile(seg) ?: error("找不到子目录：$seg")
                        }
                    }
                    val children = cur.listFiles()
                    val entries = ArrayList<DirEntry>()
                    val looseImages = ArrayList<DocumentFile>()
                    for (child in children) {
                        val nm = child.name ?: continue
                        if (nm.startsWith(".") || nm.equals("__MACOSX", ignoreCase = true)) continue
                        if (child.isDirectory) {
                            entries.add(DirEntry.Folder(nm, if (subPath.isEmpty()) nm else "$subPath/$nm", child.lastModified()))
                        } else if (child.isFile && ComicNames.isComicArchiveName(nm)) {
                            val uri = child.uri.toString()
                            entries.add(
                                DirEntry.Comic(
                                    ref = ComicRef(
                                        id = "${dir.id}:doc:$uri",
                                        directoryId = dir.id,
                                        title = nm.substringBeforeLast('.').ifBlank { nm },
                                        kind = COMIC_KIND_DOC,
                                        uri = uri,
                                        size = child.length(),
                                        subtitle = nm,
                                    ),
                                    modifiedAt = child.lastModified(),
                                )
                            )
                        } else if (child.isFile && ComicNames.isImageEntry(nm)) {
                            looseImages.add(child)
                        }
                    }
                    if (looseImages.isNotEmpty()) {
                        // 当前目录直属的散装图片聚合为一本虚拟漫画，与 ZIP/CBZ 并列展示；子目录仍各自单独浏览
                        val folderTitle = (if (subPath.isEmpty()) dir.name else subPath.substringAfterLast('/')) + "（散图）"
                        entries.add(
                            DirEntry.Comic(
                                ref = ComicRef(
                                    id = "${dir.id}:loose:doc:$subPath",
                                    directoryId = dir.id,
                                    title = folderTitle,
                                    kind = COMIC_KIND_LOOSE,
                                    uri = dir.treeUri,
                                    size = looseImages.sumOf { it.length().coerceAtLeast(0L) },
                                    subtitle = "本目录散图 · ${looseImages.size} 张",
                                    looseDir = subPath,
                                ),
                                modifiedAt = looseImages.maxOfOrNull { it.lastModified() } ?: 0L,
                            )
                        )
                    }
                    // 排序由界面按用户偏好（名称/修改时间/大小）完成
                    entries
                }

                KIND_SMB -> {
                    val cfg = smbConfigFor(dir)
                    val base = dir.smbDir ?: ""
                    val rel = subPath.replace('/', '\\')
                    val target = when {
                        base.isEmpty() && rel.isEmpty() -> ""
                        base.isEmpty() -> rel
                        rel.isEmpty() -> base
                        else -> "$base\\$rel"
                    }
                    val items = SmbBrowser.list(cfg, target, includeImages = true)
                    val entries = ArrayList<DirEntry>()
                    val looseImages = ArrayList<SmbItem>()
                    for (item in items) {
                        when {
                            item.isDirectory -> entries.add(
                                DirEntry.Folder(item.name, if (subPath.isEmpty()) item.name else "$subPath/${item.name}", item.modifiedAt)
                            )
                            item.isComicArchive -> entries.add(
                                DirEntry.Comic(
                                ref = ComicRef(
                                    id = "${dir.id}:smb:${item.path}",
                                    directoryId = dir.id,
                                    title = item.name.substringBeforeLast('.').ifBlank { item.name },
                                    kind = COMIC_KIND_SMB,
                                    remotePath = item.path,
                                    size = item.size,
                                    subtitle = item.name,
                                ),
                                modifiedAt = item.modifiedAt,
                            )
                            )
                            item.isImage -> looseImages.add(item)
                        }
                    }
                    if (looseImages.isNotEmpty()) {
                        // SMB 当前目录直属散装图片聚合为一本虚拟漫画，例如「hr555（散图）· 本目录散图 · N 张」
                        val folderTitle = (if (subPath.isEmpty()) dir.name else subPath.substringAfterLast('/')) + "（散图）"
                        entries.add(
                            DirEntry.Comic(
                                ref = ComicRef(
                                    id = "${dir.id}:loose:smb:$target",
                                    directoryId = dir.id,
                                    title = folderTitle,
                                    kind = COMIC_KIND_LOOSE,
                                    remotePath = target,
                                    size = looseImages.sumOf { it.size.coerceAtLeast(0L) },
                                    subtitle = "本目录散图 · ${looseImages.size} 张",
                                    looseDir = subPath,
                                ),
                                modifiedAt = looseImages.maxOfOrNull { it.modifiedAt } ?: 0L,
                            )
                        )
                    }
                    entries
                }

                else -> error("未知的目录类型：${dir.kind}")
            }
        }
    }

    // ---------------- 打开归档 ----------------

    /** 打开散图目录归档（本地 SAF 或 SMB 目录）：仅列目录、不预下载图片，页面按需读取。 */
    private fun openLooseArchiveSync(comic: ComicRef): ArchiveSource {
        val remoteDir = comic.remotePath
        if (remoteDir != null) {
            val dir = loadDirectories().firstOrNull { it.id == comic.directoryId }
                ?: error("找不到该 SMB 书源（可能已被移除）")
            return SmbImageFolderArchiveSource(smbConfigFor(dir), remoteDir)
        }
        val uri = Uri.parse(comic.uri ?: error("散图目录 URI 缺失"))
        return LocalImageFolderArchiveSource(context, uri, comic.looseDir.orEmpty())
    }

    /** 按实际文件魔数打开本地归档：ZIP/CBZ 用原有随机访问，RAR/CBR、7z/CB7、TAR/CBT 用 7-Zip 引擎。 */
    private fun openLocalArchiveSource(file: File, pageCacheDir: File? = null, cacheKey: String = ""): ArchiveSource {
        return when (ComicArchiveFormats.detect(file) ?: error("无法识别的压缩格式（支持 ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT）")) {
            ComicArchiveKind.ZIP -> ZipArchiveSource(file)
            ComicArchiveKind.RAR, ComicArchiveKind.SEVEN_ZIP, ComicArchiveKind.TAR -> SevenZipArchiveSource(file, pageCacheDir, cacheKey)
        }
    }

    /** 本地 SAF 文档首次打开时整本复制到私有缓存（仅这一本、仅一次）；后续打开复用。 */
    private fun ensureLocalArchiveCacheFile(comic: ComicRef): File {
        val uri = Uri.parse(comic.uri ?: error("文件 URI 缺失"))
        val cacheDir = File(context.cacheDir, "local_books").apply { mkdirs() }
        // 沿用旧缓存文件名（.zip 后缀仅作缓存名；实际格式由文件魔数识别，兼容旧版已缓存的 ZIP）
        val cacheFile = File(cacheDir, sha1Hex(comic.uri ?: comic.id) + ".zip")
        val needCopy = !cacheFile.exists() || cacheFile.length() <= 0L
        if (needCopy) {
            val tmp = File(cacheDir, cacheFile.name + ".part")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out, DEFAULT_BUFFER_SIZE) }
                } ?: error("无法读取文件（URI 权限可能已失效）")
                if (!tmp.renameTo(cacheFile)) {
                    tmp.copyTo(cacheFile, overwrite = true)
                    tmp.delete()
                }
            } catch (t: Throwable) {
                runCatching { tmp.delete() }
                throw t
            }
        } else {
            // 命中本地副本缓存：刷新访问时间，供自动清理按「最久未使用」淘汰
            runCatching { cacheFile.setLastModified(System.currentTimeMillis()) }
        }
        return cacheFile
    }

    /**
     * 打开一本漫画的归档源：
     *  - 散图目录（LOOSE）：本地 DocumentFile / SMB 目录列表作为页面，按需读取每张图片；
     *  - 本地文档：首次按需复制该文件到私有缓存（仅这一本、仅一次），按格式选择 ZIP 或 7-Zip 引擎按页读取；
     *  - SMB ZIP/CBZ：SmbZipArchiveSource 远程读取中央目录 + 按页随机读取，不整包下载；
     *  - SMB RAR/7z/TAR：SmbSevenZipArchiveSource 通过随机读取的 SMB IInStream 按需解压，不整包下载。
     */
    suspend fun openArchive(comic: ComicRef): ArchiveSource = withContext(Dispatchers.IO) {
        // 每次打开前按上限自动淘汰最久未使用的缓存，防止缓存无限膨胀
        runCatching { pruneCachesInternal() }
        if (comic.kind == COMIC_KIND_LOOSE) {
            openLooseArchiveSync(comic)
        } else if (comic.kind == COMIC_KIND_SMB) {
            val dir = loadDirectories().firstOrNull { it.id == comic.directoryId }
                ?: error("找不到该 SMB 书源（可能已被移除）")
            val remotePath = comic.remotePath ?: error("远程路径缺失")
            if (ComicNames.isZipArchiveName(remotePath.substringAfterLast('\\'))) {
                val pageDir = File(context.cacheDir, "smb_pages").apply { mkdirs() }
                val key = sha1Hex(comic.id).take(24)
                SmbZipArchiveSource(
                    config = smbConfigFor(dir),
                    remotePath = remotePath,
                    fileSize = comic.size,
                    pageCacheDir = pageDir,
                    bookKey = key,
                )
            } else {
                val pageDir = File(context.cacheDir, "smb_pages").apply { mkdirs() }
                SmbSevenZipArchiveSource(
                    config = smbConfigFor(dir),
                    remotePath = remotePath,
                    fileSize = comic.size,
                    pageCacheDir = pageDir,
                    cacheKey = sha1Hex("solid:${comic.id}:${comic.size}").take(24),
                )
            }
        } else {
            val file = ensureLocalArchiveCacheFile(comic)
            val pageDir = File(context.cacheDir, "local_books").apply { mkdirs() }
            openLocalArchiveSource(
                file = file,
                pageCacheDir = pageDir,
                cacheKey = sha1Hex("solid:${comic.id}:${file.length()}").take(24),
            )
        }
    }

    // ---------------- 阅读进度 ----------------

    fun getProgress(comicId: String): Int = progressPrefs.getInt("p:$comicId", 0)

    fun getTotalPages(comicId: String): Int {
        pageCountMem[comicId]?.let { if (it > 0) return it }
        val saved = progressPrefs.getInt("t:$comicId", 0)
        if (saved > 0) pageCountMem[comicId] = saved
        return saved
    }

    fun saveTotalPages(comicId: String, totalPages: Int) {
        if (totalPages > 0) {
            pageCountMem[comicId] = totalPages
            progressPrefs.edit().putInt("t:$comicId", totalPages).apply()
        }
    }

    fun saveProgress(comicId: String, page: Int, totalPages: Int = 0) {
        val editor = progressPrefs.edit().putInt("p:$comicId", page.coerceAtLeast(0))
        if (totalPages > 0) {
            editor.putInt("t:$comicId", totalPages)
            pageCountMem[comicId] = totalPages
        }
        editor.apply()
    }

    // ---------------- 封面（漫画/目录） ----------------

    private fun coverDiskFile(key: String): File = File(File(context.cacheDir, "covers").apply { mkdirs() }, sha1Hex(key) + ".jpg")

    private fun cachedCover(key: String): Bitmap? {
        coverMem.get(key)?.let { return it }
        val f = coverDiskFile(key)
        if (f.exists()) {
            val bmp = try {
                BitmapFactory.decodeFile(f.absolutePath)
            } catch (t: Throwable) {
                null
            }
            if (bmp != null) {
                coverMem.put(key, bmp)
                return bmp
            }
        }
        return null
    }

    private fun storeCover(key: String, bitmap: Bitmap) {
        coverMem.put(key, bitmap)
        try {
            // 只缓存缩放后的缩略图（约 384px 长边、JPEG 80），不保存原图
            coverDiskFile(key).outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, COVER_JPEG_QUALITY, out)
            }
        } catch (_: Throwable) {
        }
    }

    // ---------------- 自定义目录封面（长按漫画/子目录“设置为封面”） ----------------

    private fun normalizedCoverPath(path: String): String = path.trim('/').trim()

    private fun customCoverFile(directoryId: String, targetPath: String): File {
        val dir = File(context.filesDir, "cover_overrides").apply { mkdirs() }
        return File(dir, sha1Hex("${directoryId}|${normalizedCoverPath(targetPath)}") + ".jpg")
    }

    /** 显示缓存 key：根目录用 dir:<id>（首页书架目录卡片），子目录用 folder:<id>:<path>（上级目录里的子文件夹卡片）。 */
    private fun directoryCoverCacheKey(directoryId: String, targetPath: String): String {
        val norm = normalizedCoverPath(targetPath)
        return if (norm.isEmpty()) "dir:$directoryId" else "folder:$directoryId:$norm"
    }

    private fun loadCustomCover(directoryId: String, targetPath: String, cacheKey: String, maxEdge: Int): Bitmap? {
        try {
            val f = customCoverFile(directoryId, targetPath)
            if (!f.exists() || f.length() <= 0L) return null
            val raw = BitmapFactory.decodeFile(f.absolutePath) ?: return null
            // 自定义封面按当前设置的最长边缩放（不放大原图），再刷新内存与显示缓存（覆盖此前自动挑选的旧封面）
            val bmp = scaleCoverBitmap(raw, maxEdge)
            // 命中自定义封面：刷新内存与显示缓存（覆盖此前自动挑选的旧封面）
            coverMem.put(cacheKey, bmp)
            runCatching {
                coverDiskFile(cacheKey).outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, COVER_JPEG_QUALITY, out)
                }
            }
            return bmp
        } catch (t: Throwable) {
            return null
        }
    }

    /** 按最长边上限等比缩小位图（不放大）；用于自定义封面跟随封面分辨率设置。 */
    private fun scaleCoverBitmap(bitmap: Bitmap, maxEdge: Int): Bitmap {
        if (maxEdge <= 0) return bitmap
        val (targetW, targetH) = scaledWithinMaxEdge(bitmap.width, bitmap.height, maxEdge)
        if (targetW == bitmap.width && targetH == bitmap.height) return bitmap
        val scaled = runCatching { Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) }.getOrNull() ?: return bitmap
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun applyCustomCover(directoryId: String, targetPath: String, bitmap: Bitmap) {
        val norm = normalizedCoverPath(targetPath)
        val f = customCoverFile(directoryId, norm)
        f.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, COVER_JPEG_QUALITY, out) }
        val cacheKey = directoryCoverCacheKey(directoryId, norm)
        coverMem.put(cacheKey, bitmap)
        runCatching { f.copyTo(coverDiskFile(cacheKey), overwrite = true) }
    }

    /** 把某本漫画的封面设置为 directory 的 targetPath（相对导入目录根；"" 为导入目录本身）的自定义封面。 */
    suspend fun setDirectoryCoverFromComic(directory: LibraryDirectory, targetPath: String, sourceComic: ComicRef): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = loadComicCover(sourceComic) ?: error("无法读取这本漫画的封面")
            applyCustomCover(directory.id, targetPath, bmp)
        }
    }

    /** 把某个子目录当前的封面（它自己的自定义封面或自动挑选的漫画首帧）设置为 directory 的 targetPath 的自定义封面。 */
    suspend fun setDirectoryCoverFromFolder(directory: LibraryDirectory, targetPath: String, sourceFolderPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val normSource = normalizedCoverPath(sourceFolderPath)
            if (normSource.isEmpty()) error("无效的子目录")
            val bmp = loadFolderCover(directory, normSource) ?: error("无法读取这个子目录的封面")
            applyCustomCover(directory.id, targetPath, bmp)
        }
    }

    /**
     * 一次性迁移（v0.10.0）：
     *  - 旧版读取 SMB 封面时会顺带把整页原图写入 smb_pages/<book>_0.bin（大量漫画可占用数 GB），现删除这些第 0 页整页缓存；
     *  - 旧版 480px/JPEG86 缩略图全部清除，按 384px/JPEG80 重新生成。
     * 正常阅读产生的其它页缓存、原始漫画、已下载文件、收藏/历史均不受影响。
     */
    @Synchronized
    fun migrateCoverCacheIfNeeded() {
        val prefs = context.getSharedPreferences("manxia_cover_cache", Context.MODE_PRIVATE)
        if (prefs.getInt("version", 0) >= COVER_CACHE_VERSION) return
        runCatching {
            coverMem.evictAll()
            File(context.cacheDir, "covers").listFiles()?.forEach { runCatching { it.deleteRecursively() } }
            File(context.cacheDir, "smb_pages").listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith("_0.bin") || f.name.endsWith("_0.bin.tmp"))) runCatching { f.delete() }
            }
        }
        prefs.edit().putInt("version", COVER_CACHE_VERSION).apply()
    }

    /** 从本地归档文件（ZIP/RAR/7z/TAR）读取第一页作封面，并顺带记录总页数。 */
    private fun decodeArchiveCover(file: File, comic: ComicRef, maxEdge: Int): Bitmap? {
        val archive = openLocalArchiveSource(file)
        try {
            val pages = archive.pages()
            if (pages.isEmpty()) return null
            saveTotalPages(comic.id, pages.size)
            val pick = pages.first()
            val bytes = archive.openEntry(pick).use { it.readBytes() }
            return PageDecoder.decodeCover(bytes, maxEdge)
        } finally {
            runCatching { archive.close() }
        }
    }

    /** 读取一本书的封面（内存/磁盘缓存 → 解码；阻塞，应在 IO 线程调用）。 */
    fun loadComicCoverBlocking(comic: ComicRef, requestedMaxEdge: Int = -1): Bitmap? {
        val maxEdge = coverEdgeFor(requestedMaxEdge)
        val key = "comic:${comic.id}"
        cachedCover(key)?.let { return it }
        val bitmap: Bitmap? = try {
            if (comic.kind == COMIC_KIND_LOOSE) {
                // 散图漫画：读取第一张散图作封面，并顺带记录总页数（N 张）
                val archive = openLooseArchiveSync(comic)
                try {
                    val pages = archive.pages()
                    if (pages.isEmpty()) null else {
                        saveTotalPages(comic.id, pages.size)
                        val pick = pages.first()
                        val bytes = archive.openEntry(pick).use { it.readBytes() }
                        PageDecoder.decodeCover(bytes, maxEdge)
                    }
                } finally {
                    runCatching { archive.close() }
                }
            } else if (comic.kind == COMIC_KIND_SMB) {
                val dir = loadDirectories().firstOrNull { it.id == comic.directoryId }
                val remotePath = comic.remotePath
                if (dir == null || remotePath == null) {
                    null
                } else if (!ComicNames.isZipArchiveName(remotePath.substringAfterLast('\\'))) {
                    // SMB 上的 RAR/7z/TAR：7-Zip 引擎经 SMB 随机读取仅取所需的封面数据，不整包下载
                    val archive = SmbSevenZipArchiveSource(smbConfigFor(dir), remotePath, comic.size)
                    try {
                        val pages = archive.pages()
                        if (pages.isEmpty()) null else {
                            saveTotalPages(comic.id, pages.size)
                            val bytes = archive.openEntry(pages.first()).use { it.readBytes() }
                            PageDecoder.decodeCover(bytes, maxEdge)
                        }
                    } finally {
                        runCatching { archive.close() }
                    }
                } else {
                    val pageDir = File(context.cacheDir, "smb_pages").apply { mkdirs() }
                    val archive = SmbZipArchiveSource(
                        config = smbConfigFor(dir),
                        remotePath = remotePath,
                        fileSize = comic.size,
                        pageCacheDir = pageDir,
                        bookKey = sha1Hex(comic.id).take(24),
                        // 封面读取不写页面缓存，只在 covers 中保存缩放缩略图
                        persistPageCache = false,
                    )
                    try {
                        val pages = archive.pages()
                        if (pages.isEmpty()) null else {
                            // 封面读取已经解析出中央目录：顺带记录总页数，供目录页“N页”角标使用
                            saveTotalPages(comic.id, pages.size)
                            // 封面固定取第一页（最稳定、通常也是封面页）
                            val pick = pages.first()
                            val bytes = archive.openEntry(pick).use { it.readBytes() }
                            PageDecoder.decodeCover(bytes, maxEdge)
                        }
                    } finally {
                        runCatching { archive.close() }
                    }
                }
            } else {
                val uriStr = comic.uri
                if (uriStr == null) {
                    null
                } else {
                    val uri = Uri.parse(uriStr)
                    val displayName = comic.subtitle?.takeIf { it.isNotBlank() } ?: queryDisplayName(uri)
                    val kind = displayName?.let { ComicArchiveFormats.kindByName(it) }
                    if (kind == ComicArchiveKind.ZIP || kind == null) {
                        // 本地 ZIP/CBZ 沿用轻量封面读取：不复制整本，从流中取第一张图片
                        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                            PageDecoder.readFirstImageBytes(input)
                        }
                        if (bytes != null) PageDecoder.decodeCover(bytes, maxEdge) else null
                    } else {
                        // 本地 RAR/CBR、7z/CB7、TAR/CBT：需要随机访问，首次复制到本地漫画缓存后解析封面/页数
                        decodeArchiveCover(ensureLocalArchiveCacheFile(comic), comic, maxEdge)
                    }
                }
            }
        } catch (t: Throwable) {
            null
        }
        if (bitmap != null) storeCover(key, bitmap)
        return bitmap
    }

    /**
     * 异步获取单本漫画的总页数（用于目录缩略图页数角标）：
     *  - 已打开过/已缓存 → 直接返回；
     *  - SMB：仅读取 ZIP 中央目录（不下载页面图片、不写页缓存），复用封面并发门控，结果持久化到进度偏好；
     *  - 本地文档未打开过时返回 0（避免为了页数把整本复制到本地缓存；阅读打开一次后即自动有页数）。
     */
    suspend fun pageCountFor(comic: ComicRef): Int {
        val cached = getTotalPages(comic.id)
        if (cached > 0) return cached
        if (comic.kind == COMIC_KIND_LOOSE) {
            return withContext(Dispatchers.IO) {
                runCatching {
                    openLooseArchiveSync(comic).use { archive ->
                        val n = archive.pages().size
                        if (n > 0) saveTotalPages(comic.id, n)
                        n
                    }
                }.getOrDefault(0)
            }
        }
        if (comic.kind != COMIC_KIND_SMB) return 0
        return smbCoverGate.withPermit {
            val again = getTotalPages(comic.id)
            if (again > 0) return@withPermit again
            withContext(Dispatchers.IO) {
                try {
                    val dir = loadDirectories().firstOrNull { it.id == comic.directoryId } ?: return@withContext 0
                    val remotePath = comic.remotePath ?: return@withContext 0
                    if (!ComicNames.isZipArchiveName(remotePath.substringAfterLast('\\'))) {
                        // SMB RAR/7z/TAR：7-Zip 引擎经 SMB 随机读取只解析归档目录，不下载页面数据
                        val n = SmbSevenZipArchiveSource(smbConfigFor(dir), remotePath, comic.size).use { it.pages().size }
                        if (n > 0) saveTotalPages(comic.id, n)
                        return@withContext n
                    }
                    val pageDir = File(context.cacheDir, "smb_pages").apply { mkdirs() }
                    val archive = SmbZipArchiveSource(
                        config = smbConfigFor(dir),
                        remotePath = remotePath,
                        fileSize = comic.size,
                        pageCacheDir = pageDir,
                        bookKey = sha1Hex(comic.id).take(24),
                        persistPageCache = false,
                    )
                    try {
                        val n = archive.pages().size
                        if (n > 0) saveTotalPages(comic.id, n)
                        n
                    } finally {
                        runCatching { archive.close() }
                    }
                } catch (t: Throwable) {
                    0
                }
            }
        }
    }

    /** 目录（含全部后代）总页数：按档案索引取其中全部漫画并汇总 pageCountFor，内存缓存；无索引/无已统计漫画时为 0。 */
    suspend fun folderPageCount(directory: LibraryDirectory, subPath: String): Int {
        val norm = subPath.trim('/')
        val key = "${directory.id}|$norm"
        folderPageCountMem[key]?.let { return it }
        val index = getArchiveIndex(directory).getOrNull() ?: return 0
        val matched = index.filter { norm.isEmpty() || it.relativeDir == norm || it.relativeDir.startsWith("$norm/") }
        if (matched.isEmpty()) {
            folderPageCountMem[key] = 0
            return 0
        }
        val comics = matched.mapNotNull { meta ->
            when (directory.kind) {
                KIND_SMB -> meta.remotePath?.let { r ->
                    ComicRef(
                        id = "${directory.id}:smb:$r", directoryId = directory.id, title = meta.title,
                        kind = COMIC_KIND_SMB, remotePath = r, size = meta.size, subtitle = r.substringAfterLast('\\'),
                    )
                }
                else -> meta.uri?.let { u ->
                    ComicRef(
                        id = "${directory.id}:doc:$u", directoryId = directory.id, title = meta.title,
                        kind = COMIC_KIND_DOC, uri = u, size = meta.size, subtitle = meta.title,
                    )
                }
            }
        }
        val total = coroutineScope {
            comics.map { c -> async { runCatching { pageCountFor(c) }.getOrDefault(0) } }.awaitAll().sum()
        }
        folderPageCountMem[key] = total
        return total
    }

    /** 读取漫画封面：SMB 走并发门控（最多 3 个同时连接），本地直接读取。 */
    suspend fun loadComicCover(comic: ComicRef, maxEdge: Int = -1): Bitmap? {
        return if (comic.isSmb) {
            smbCoverGate.withPermit { withContext(Dispatchers.IO) { loadComicCoverBlocking(comic, maxEdge) } }
        } else {
            withContext(Dispatchers.IO) { loadComicCoverBlocking(comic, maxEdge) }
        }
    }

    /**
     * 同步读取已加载的封面内存缓存（不触发磁盘 JPEG 解码或网络请求）。
     * 主页与子目录页面在 Composable 重建（来回切换）时用它作为封面初始值，
     * 让首帧直接复用上次显示的封面，避免先短暂显示默认占位图再加载。
     */
    fun peekDirectoryCover(dir: LibraryDirectory): Bitmap? = coverMem.get("dir:${dir.id}")

    fun peekFolderCover(dir: LibraryDirectory, subPath: String): Bitmap? = coverMem.get("folder:${dir.id}:$subPath")

    fun peekComicCover(comic: ComicRef): Bitmap? = coverMem.get("comic:${comic.id}")

    /** 当前封面解码分辨率（最长边，px）；非法值回退默认 720px。 */
    fun currentCoverEdge(): Int {
        val edge = coverPrefs.getInt(KEY_COVER_EDGE, DEFAULT_COVER_EDGE)
        return if (edge in COVER_EDGE_OPTIONS) edge else DEFAULT_COVER_EDGE
    }

    /**
     * 修改封面分辨率：先清空旧尺寸的封面内存/磁盘缓存（自定义封面原图保存在 filesDir/cover_overrides，不丢失），
     * 再保存新值；返回主页/目录页后按新尺寸重新生成并显示封面。
     */
    @Synchronized
    fun setCoverEdge(edge: Int) {
        if (edge !in COVER_EDGE_OPTIONS) return
        if (currentCoverEdge() == edge) return
        clearCoverCaches()
        coverPrefs.edit().putInt(KEY_COVER_EDGE, edge).apply()
    }

    /** maxEdge 由调用方显式指定时优先（如外层已解析的尺寸），否则读取当前设置。 */
    private fun coverEdgeFor(maxEdge: Int): Int = if (maxEdge > 0) maxEdge else currentCoverEdge()

    /** 目录封面：从目录内（含浅层子目录）找几本漫画，按目录 id 稳定“随机”选一本的首帧。 */
    suspend fun loadDirectoryCover(dir: LibraryDirectory, requestedMaxEdge: Int = -1): Bitmap? {
        val maxEdge = coverEdgeFor(requestedMaxEdge)
        val key = "dir:${dir.id}"
        // 内存/磁盘缓存读取（含磁盘 JPEG 解码）统一放到 IO 线程，绝不在主线程做磁盘解码
        withContext(Dispatchers.IO) { cachedCover(key) }?.let { return it }
        // 用户手动设置的自定义封面优先于自动挑选的封面（持久化在私有目录，不受缓存清理影响）
        withContext(Dispatchers.IO) { loadCustomCover(dir.id, "", key, maxEdge) }?.let { return it }
        return if (dir.isSmb) {
            smbCoverGate.withPermit { withContext(Dispatchers.IO) { loadDirectoryCoverInner(dir, maxEdge) } }
        } else {
            withContext(Dispatchers.IO) { loadDirectoryCoverInner(dir, maxEdge) }
        }
    }

    private suspend fun loadDirectoryCoverInner(dir: LibraryDirectory, maxEdge: Int): Bitmap? {
        val key = "dir:${dir.id}"
        cachedCover(key)?.let { return it }
        val bitmap: Bitmap? = try {
            val candidate: ComicRef? = when (dir.kind) {
                KIND_LOCAL_FILES -> {
                    val valid = dir.files.filter { ComicNames.isComicArchiveName(it.name) }
                    if (valid.isEmpty()) null else {
                        val f = valid[stableIndex(dir.id, valid.size)]
                        ComicRef(
                            id = "${dir.id}:doc:${f.uri}",
                            directoryId = dir.id,
                            title = f.name.substringBeforeLast('.').ifBlank { f.name },
                            kind = COMIC_KIND_DOC,
                            uri = f.uri,
                            size = f.size,
                        )
                    }
                }

                KIND_LOCAL_TREE -> {
                    val found = findLocalTreeCandidateIn(dir, "")
                    if (found != null) {
                        val f = found
                        val nm = f.name ?: "cover.zip"
                        ComicRef(
                            id = "${dir.id}:doc:${f.uri}",
                            directoryId = dir.id,
                            title = nm.substringBeforeLast('.').ifBlank { nm },
                            kind = COMIC_KIND_DOC,
                            uri = f.uri.toString(),
                            size = f.length(),
                        )
                    } else findLocalLooseCandidateIn(dir, "")
                }

                KIND_SMB -> findSmbCandidate(dir, "")
                else -> null
            }
            if (candidate == null) null else loadComicCoverBlocking(candidate, maxEdge)
        } catch (t: Throwable) {
            null
        }
        if (bitmap != null) storeCover(key, bitmap)
        return bitmap
    }

    /** 子目录封面：取该子目录内（含浅层子目录）某本漫画的首帧；缓存键为 folder:<dirId>:<subPath>。 */
    suspend fun loadFolderCover(dir: LibraryDirectory, subPath: String, requestedMaxEdge: Int = -1): Bitmap? {
        val maxEdge = coverEdgeFor(requestedMaxEdge)
        val key = "folder:${dir.id}:$subPath"
        // 缓存命中检查/磁盘解码放在 IO 线程（滚动目录时每张卡片都会调用，避免主线程解码造成掉帧）
        withContext(Dispatchers.IO) { cachedCover(key) }?.let { return it }
        // 用户为该子目录设置的自定义封面优先（由上级目录中长按漫画/子目录后“设置为封面”写入）
        withContext(Dispatchers.IO) { loadCustomCover(dir.id, subPath, key, maxEdge) }?.let { return it }
        val block: suspend () -> Bitmap? = {
            try {
                val candidate: ComicRef? = when (dir.kind) {
                    KIND_LOCAL_TREE -> {
                        val found = findLocalTreeCandidateIn(dir, subPath)
                        if (found != null) {
                            val f = found
                            val nm = f.name ?: "cover.zip"
                            ComicRef(
                                id = "${dir.id}:doc:${f.uri}",
                                directoryId = dir.id,
                                title = nm.substringBeforeLast('.').ifBlank { nm },
                                kind = COMIC_KIND_DOC,
                                uri = f.uri.toString(),
                                size = f.length(),
                            )
                        } else findLocalLooseCandidateIn(dir, subPath)
                    }

                    KIND_SMB -> findSmbCandidate(dir, subPath)
                    else -> null
                }
                val bitmap = if (candidate == null) null else loadComicCoverBlocking(candidate, maxEdge)
                if (bitmap != null) storeCover(key, bitmap)
                bitmap
            } catch (t: Throwable) {
                null
            }
        }
        return if (dir.isSmb) {
            smbCoverGate.withPermit { withContext(Dispatchers.IO) { block() } }
        } else {
            withContext(Dispatchers.IO) { block() }
        }
    }

    /** 在 SAF 目录树中（subPath 子目录）BFS 收集至多 6 本漫画，按目录/子路径稳定选一本做封面（最多访问约 160 个节点）。 */
    private fun findLocalTreeCandidateIn(dir: LibraryDirectory, subPath: String): DocumentFile? {
        val treeUri = dir.treeUri ?: return null
        var cur: DocumentFile = try {
            DocumentFile.fromTreeUri(context, Uri.parse(treeUri))
        } catch (t: Throwable) {
            null
        } ?: return null
        if (subPath.isNotEmpty()) {
            for (seg in subPath.split('/')) {
                cur = try {
                    cur.findFile(seg)
                } catch (t: Throwable) {
                    null
                } ?: return null
            }
        }
        val queue = ArrayDeque<DocumentFile>()
        queue.add(cur)
        val archives = ArrayList<DocumentFile>()
        var visited = 0
        while (queue.isNotEmpty() && visited < 160 && archives.size < 6) {
            val d = queue.removeFirst()
            visited++
            val children = try {
                d.listFiles()
            } catch (t: Throwable) {
                continue
            }
            for (c in children) {
                val nm = c.name ?: continue
                if (nm.startsWith(".") || nm.equals("__MACOSX", ignoreCase = true)) continue
                if (c.isDirectory) {
                    if (queue.size < 60) queue.add(c)
                } else if (c.isFile && ComicNames.isComicArchiveName(nm)) {
                    archives.add(c)
                    if (archives.size >= 6) break
                }
            }
            // 已经找到漫画就不再扫描其它子目录：子目录封面可以更快出现
            if (archives.isNotEmpty()) break
        }
        if (archives.isEmpty()) return null
        return archives[stableIndex("${dir.id}:$subPath", archives.size)]
    }

    /**
     * 在 SAF 目录树下寻找可用于封面的散图目录（优先当前目录，其次浅层子目录）。
     * 仅当 findLocalTreeCandidateIn 没有找到任何 ZIP/CBZ 时作为回退调用，因此混有压缩包的目录仍优先显示压缩包封面。
     */
    private fun findLocalLooseCandidateIn(dir: LibraryDirectory, subPath: String): ComicRef? {
        val treeUri = dir.treeUri ?: return null
        val root: DocumentFile = try {
            DocumentFile.fromTreeUri(context, Uri.parse(treeUri))
        } catch (t: Throwable) {
            null
        } ?: return null
        val norm = subPath.replace('\\', '/').trim('/')
        var start: DocumentFile = root
        if (norm.isNotEmpty()) {
            for (seg in norm.split('/')) {
                start = try {
                    start.findFile(seg)
                } catch (t: Throwable) {
                    null
                } ?: return null
            }
        }
        val found = ArrayList<LooseImageDir>()
        val queue = ArrayDeque<Pair<DocumentFile, String>>()
        queue.add(start to norm)
        var visited = 0
        while (queue.isNotEmpty() && visited < 160 && found.size < 6) {
            val (folder, rel) = queue.removeFirst()
            visited++
            val children = try {
                folder.listFiles()
            } catch (t: Throwable) {
                continue
            }
            var count = 0
            var size = 0L
            for (c in children) {
                val nm = c.name ?: continue
                if (nm.startsWith(".") || nm.equals("__MACOSX", ignoreCase = true)) continue
                when {
                    c.isDirectory -> if (queue.size < 60) queue.add(c to (if (rel.isEmpty()) nm else "$rel/$nm"))
                    c.isFile && ComicNames.isImageEntry(nm) -> {
                        count++
                        size += c.length().coerceAtLeast(0L)
                    }
                }
            }
            if (count > 0) found.add(LooseImageDir(rel, count, size))
        }
        if (found.isEmpty()) return null
        val pick = found[stableIndex("${dir.id}:$subPath", found.size)]
        val titleBase = if (pick.rel.isEmpty()) dir.name else pick.rel.substringAfterLast('/')
        return ComicRef(
            id = "${dir.id}:loose:doc:${pick.rel}",
            directoryId = dir.id,
            title = "$titleBase（散图）",
            kind = COMIC_KIND_LOOSE,
            uri = treeUri,
            size = pick.size,
            subtitle = "本目录散图 · ${pick.count} 张",
            looseDir = pick.rel,
        )
    }

    /** SMB 指定子目录里 BFS 找几本漫画（最多列 5 次目录），按目录/子路径稳定选一本做封面。 */
    private suspend fun findSmbCandidate(dir: LibraryDirectory, subPath: String): ComicRef? {
        val cfg = smbConfigFor(dir)
        val baseRoot = dir.smbDir ?: ""
        val rel = subPath.replace('/', '\\')
        val base = when {
            baseRoot.isEmpty() && rel.isEmpty() -> ""
            baseRoot.isEmpty() -> rel
            rel.isEmpty() -> baseRoot
            else -> "$baseRoot\\$rel"
        }
        val queue = ArrayDeque<String>()
        queue.add(base)
        val seen = HashSet<String>()
        val archives = ArrayList<SmbItem>()
        val looseDirs = ArrayList<LooseImageDir>()
        var requests = 0
        while (queue.isNotEmpty() && requests < 5 && archives.size < 5) {
            val d = queue.removeFirst()
            if (!seen.add(d)) continue
            val items = try {
                SmbBrowser.list(cfg, d, includeImages = true)
            } catch (t: Throwable) {
                requests++
                continue
            }
            requests++
            var imageCount = 0
            var imageSize = 0L
            for (it in items) {
                if (it.isComicArchive) archives.add(it)
                else if (it.isDirectory && queue.size < 12) queue.add(it.path)
                else if (it.isImage) {
                    imageCount++
                    imageSize += it.size.coerceAtLeast(0L)
                }
            }
            if (imageCount > 0) looseDirs.add(LooseImageDir(d, imageCount, imageSize))
            // 只需找到一个含漫画的目录：立即停止继续列其它目录（每个封面通常只列 1~2 次目录）
            if (archives.isNotEmpty()) break
        }
        if (archives.isNotEmpty()) {
            val pick = archives[stableIndex("${dir.id}:$subPath", archives.size)]
            return ComicRef(
                id = "${dir.id}:smb:${pick.path}",
                directoryId = dir.id,
                title = pick.name.substringBeforeLast('.').ifBlank { pick.name },
                kind = COMIC_KIND_SMB,
                remotePath = pick.path,
                size = pick.size,
                subtitle = pick.name,
            )
        }
        if (looseDirs.isEmpty()) return null
        val pick = looseDirs[stableIndex("${dir.id}:$subPath", looseDirs.size)]
        val titleBase = pick.rel.substringAfterLast('\\').ifBlank { dir.name }
        val looseRel = when {
            baseRoot.isEmpty() -> pick.rel
            pick.rel == baseRoot -> ""
            pick.rel.startsWith("$baseRoot\\") -> pick.rel.substring(baseRoot.length + 1)
            else -> pick.rel
        }.replace('\\', '/')
        return ComicRef(
            id = "${dir.id}:loose:smb:${pick.rel}",
            directoryId = dir.id,
            title = "$titleBase（散图）",
            kind = COMIC_KIND_LOOSE,
            remotePath = pick.rel,
            size = pick.size,
            subtitle = "本目录散图 · ${pick.count} 张",
            looseDir = looseRel,
        )
    }

    private fun stableIndex(seed: String, size: Int): Int {
        if (size <= 0) return 0
        return (seed.hashCode() and 0x7fffffff) % size
    }

    // ---------------- 设置页：管理漫画目录 ----------------

    /** 更新目录信息（改名、SMB 连接信息），清除封面缓存以便重新生成。 */
    suspend fun updateDirectory(updated: LibraryDirectory): List<LibraryDirectory> = withContext(Dispatchers.IO) {
        clearCoverCaches()
        invalidateDirectoryIndex(updated.id)
        val list = (loadDirectories().filterNot { it.id == updated.id } + updated).sortedByDescending { it.addedAt }
        saveDirectories(list)
        list
    }

    /** 清理全部封面（内存 + 磁盘）缓存；下次显示时会重新读取生成。 */
    fun clearCoverCaches() {
        coverMem.evictAll()
        runCatching {
            File(context.cacheDir, "covers").listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * 「同步」一个目录：验证源仍可访问并重新读取元数据；同时清除封面缓存使其重新生成。
     * 本地/SMB 目录内容本来就是实时浏览的，不保留旧索引，因此同步主要做连通性校验与封面刷新。
     */
    suspend fun syncDirectory(dir: LibraryDirectory): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val message = when (dir.kind) {
                KIND_SMB -> {
                    val items = SmbBrowser.list(smbConfigFor(dir), dir.smbDir ?: "")
                    "已同步「${dir.name}」：连接正常，当前目录 ${items.size} 项可用"
                }

                KIND_LOCAL_TREE -> {
                    val root = DocumentFile.fromTreeUri(context, Uri.parse(dir.treeUri ?: error("目录 URI 缺失")))
                        ?: error("无法访问该文件夹（URI 权限可能已失效）")
                    if (!root.exists() || !root.isDirectory) error("文件夹不存在或不可读")
                    val count = root.listFiles().size
                    "已同步「${dir.name}」：文件夹可访问，一级条目 $count 项"
                }

                KIND_LOCAL_FILES -> {
                    var ok = 0
                    for (f in dir.files) {
                        try {
                            context.contentResolver.openInputStream(Uri.parse(f.uri))?.use { ok++ }
                        } catch (_: Throwable) {
                        }
                    }
                    if (ok == 0) error("所选文件都不可访问（URI 权限可能已失效）")
                    "已同步「${dir.name}」：${ok}/${dir.files.size} 个文件可访问"
                }

                else -> "已同步「${dir.name}」"
            }
            clearCoverCaches()
            invalidateDirectoryIndex(dir.id)
            message
        }
    }

    // ---------------- 搜索索引 / 排序元数据 ----------------

    private fun indexFileFor(id: String): File = File(File(context.filesDir, "search_index").apply { mkdirs() }, "$id.json")

    /** 删除某目录的档案索引（SMB 磁盘缓存 + 内存），下次搜索/统计时重建。 */
    fun invalidateDirectoryIndex(id: String) {
        archiveIndexMem.remove(id)
        runCatching { indexFileFor(id).delete() }
    }

    /**
     * 获取一个目录的漫画档案索引（标题、所在子目录、大小、源修改时间），用于模糊搜索与大小统计。
     *  - LOCAL_FILES：直接用多选文件清单（旧条目缺修改时间时按需向系统查询）。
     *  - LOCAL_TREE：本机递归 SAF 扫描（内存缓存，同步/编辑后失效）。
     *  - SMB：单连接遍历目录树（可能耗时，带进度）；成功后缓存到磁盘 search_index/<目录id>.json，后续即时。
     * 取消协程会抛出 CancellationException（不会缓存不完整结果）。
     */
    suspend fun getArchiveIndex(dir: LibraryDirectory, onProgress: (String) -> Unit = {}): Result<List<ArchiveMeta>> = withContext(Dispatchers.IO) {
        archiveIndexMem[dir.id]?.let { return@withContext Result.success(it) }
        try {
            val metas: List<ArchiveMeta> = when (dir.kind) {
                KIND_LOCAL_FILES -> dir.files.map { f ->
                    val modified = if (f.modifiedAt > 0L) f.modifiedAt else queryModified(Uri.parse(f.uri))
                    ArchiveMeta(
                        title = f.name.substringBeforeLast('.').ifBlank { f.name },
                        relativeDir = "",
                        uri = f.uri,
                        size = f.size,
                        modifiedAt = modified,
                    )
                }

                KIND_LOCAL_TREE -> buildLocalTreeIndex(dir, onProgress)
                KIND_SMB -> loadOrBuildSmbIndex(dir, onProgress)
                else -> emptyList()
            }
            archiveIndexMem[dir.id] = metas
            Result.success(metas)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun buildLocalTreeIndex(dir: LibraryDirectory, onProgress: (String) -> Unit): List<ArchiveMeta> {
        val root = DocumentFile.fromTreeUri(context, Uri.parse(dir.treeUri ?: error("目录 URI 缺失")))
            ?: error("无法访问该文件夹（URI 权限可能已失效）")
        val out = ArrayList<ArchiveMeta>()
        val queue = ArrayDeque<Pair<DocumentFile, String>>()
        queue.add(root to "")
        var visited = 0
        while (queue.isNotEmpty() && visited < 60_000) {
            if (!coroutineContext.isActiveForIndex()) throw kotlinx.coroutines.CancellationException("已取消")
            val (folder, relDir) = queue.removeFirst()
            visited++
            val children = try {
                folder.listFiles()
            } catch (t: Throwable) {
                continue
            }
            for (c in children) {
                val nm = c.name ?: continue
                if (nm.startsWith(".") || nm.equals("__MACOSX", ignoreCase = true)) continue
                if (c.isDirectory) {
                    if (queue.size < 20_000) queue.add(c to (if (relDir.isEmpty()) nm else "$relDir/$nm"))
                } else if (c.isFile && ComicNames.isComicArchiveName(nm)) {
                    out.add(
                        ArchiveMeta(
                            title = nm.substringBeforeLast('.').ifBlank { nm },
                            relativeDir = relDir,
                            uri = c.uri.toString(),
                            size = c.length(),
                            modifiedAt = c.lastModified(),
                        )
                    )
                }
            }
            if (visited % 20 == 0) onProgress("正在扫描本地目录：已检查 $visited 个文件夹，找到 ${out.size} 本漫画…")
        }
        onProgress("本地目录扫描完成：共找到 ${out.size} 本漫画")
        return out
    }

    private suspend fun loadOrBuildSmbIndex(dir: LibraryDirectory, onProgress: (String) -> Unit): List<ArchiveMeta> {
        val file = indexFileFor(dir.id)
        if (file.exists()) {
            val cached: List<ArchiveMeta>? = try {
                val arr = JSONArray(file.readText())
                val list = ArrayList<ArchiveMeta>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        ArchiveMeta(
                            title = o.optString("title"),
                            relativeDir = o.optString("relativeDir"),
                            remotePath = o.optString("remotePath"),
                            size = o.optLong("size"),
                            modifiedAt = o.optLong("modifiedAt"),
                        )
                    )
                }
                list
            } catch (t: Throwable) {
                null
            }
            if (cached != null) return cached
        }
        onProgress("正在读取 SMB 目录结构（首次需要建立搜索索引，请稍候）…")
        val cfg = smbConfigFor(dir)
        val jobContext = coroutineContext
        val entries = SmbBrowser.indexArchives(
            config = cfg,
            rootDir = dir.smbDir ?: "",
            isCancelled = { !jobContext.isActiveForIndex() },
            onProgress = { dirsScanned, found ->
                onProgress("正在建立 SMB 搜索索引：已扫描 $dirsScanned 个目录，找到 $found 本漫画…")
            },
        )
        val metas = entries.map { ArchiveMeta(title = it.title, relativeDir = it.relativeDir, remotePath = it.path, size = it.size, modifiedAt = it.modifiedAt) }
        try {
            val arr = JSONArray()
            for (m in metas) {
                arr.put(
                    JSONObject()
                        .put("title", m.title)
                        .put("relativeDir", m.relativeDir)
                        .put("remotePath", m.remotePath ?: "")
                        .put("size", m.size)
                        .put("modifiedAt", m.modifiedAt)
                )
            }
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        } catch (_: Throwable) {
            // 写索引失败不影响本次搜索，下次重建
        }
        onProgress("SMB 搜索索引完成：共 ${metas.size} 本漫画")
        return metas
    }

    /** 兼容挂起上下文之外的 isActive 检查：在主线程/IO 协程中应通过取消状态判断。 */
    private fun kotlin.coroutines.CoroutineContext.isActiveForIndex(): Boolean = get(kotlinx.coroutines.Job)?.isActive ?: true

    /**
     * 模糊搜索所有导入目录中的漫画标题（忽略大小写、按空白分词全部匹配）。
     * 返回的 ComicSearchHit 可直接打开阅读；其 parentPath 用于返回时定位到漫画所在目录。
     * 进度通过 onProgress 回调（IO 线程调用，界面自行切回主线程）。
     */
    suspend fun searchComics(directories: List<LibraryDirectory>, query: String, onProgress: (String) -> Unit = {}): List<ComicSearchHit> = withContext(Dispatchers.IO) {
        val hits = ArrayList<ComicSearchHit>()
        if (query.isBlank()) return@withContext hits
        for (dir in directories) {
            if (!coroutineContext.isActiveForIndex()) throw kotlinx.coroutines.CancellationException("已取消")
            if (dir.kind == KIND_LOCAL_TREE || dir.kind == KIND_SMB) onProgress("正在读取「${dir.name}」的漫画索引…")
            val index = getArchiveIndex(dir) { msg -> onProgress("${dir.name}：$msg") }.getOrNull() ?: continue
            for (meta in index) {
                if (!fuzzyMatches(meta.title, query)) continue
                val isSmb = dir.kind == KIND_SMB
                val ref = ComicRef(
                    id = if (isSmb) "${dir.id}:smb:${meta.remotePath}" else "${dir.id}:doc:${meta.uri}",
                    directoryId = dir.id,
                    title = meta.title,
                    kind = if (isSmb) COMIC_KIND_SMB else COMIC_KIND_DOC,
                    uri = meta.uri,
                    remotePath = meta.remotePath,
                    size = meta.size,
                    subtitle = if (meta.relativeDir.isEmpty()) null else meta.relativeDir,
                )
                val location = buildString {
                    append(dir.name)
                    if (meta.relativeDir.isNotEmpty()) append(" / ").append(meta.relativeDir)
                }
                hits.add(ComicSearchHit(comic = ref, directoryName = dir.name, parentPath = meta.relativeDir, location = location))
            }
        }
        onProgress("")
        hits
    }

    /**
     * 首页目录按修改时间/大小排序所需的元数据：
     *  - modifiedAt：本地多选文件组取所选文件最新修改时间；本地文件夹取该文件夹在系统中的修改时间；
     *    SMB 目录取 Windows 共享根目录自身的 LastWriteTime（与资源管理器一致）。
     *  - sizeBytes：该目录（含所有子目录）下 ZIP/CBZ 的总字节数（来自档案索引；SMB 首次需要建立索引）。
     */
    suspend fun directorySortMetas(
        directories: List<LibraryDirectory>,
        needSize: Boolean,
        onProgress: (String) -> Unit = {},
    ): Map<String, DirSortMeta> = withContext(Dispatchers.IO) {
        val result = HashMap<String, DirSortMeta>()
        for (dir in directories) {
            if (!coroutineContext.isActiveForIndex()) throw kotlinx.coroutines.CancellationException("已取消")
            var size = 0L
            var modified = 0L
            when (dir.kind) {
                KIND_LOCAL_FILES -> {
                    val idx = getArchiveIndex(dir, onProgress).getOrNull().orEmpty()
                    modified = idx.maxOfOrNull { it.modifiedAt } ?: 0L
                    if (needSize) size = idx.sumOf { it.size }
                }

                KIND_LOCAL_TREE -> {
                    modified = try {
                        DocumentFile.fromTreeUri(context, Uri.parse(dir.treeUri ?: ""))?.lastModified() ?: 0L
                    } catch (t: Throwable) {
                        0L
                    }
                    if (needSize) {
                        onProgress("正在统计「${dir.name}」的大小…")
                        size = getArchiveIndex(dir, onProgress).getOrNull()?.sumOf { it.size } ?: 0L
                    }
                }

                KIND_SMB -> {
                    onProgress("正在读取「${dir.name}」的修改时间…")
                    modified = SmbBrowser.stat(smbConfigFor(dir), dir.smbDir ?: "")?.modifiedAt ?: 0L
                    if (needSize) {
                        onProgress("正在统计「${dir.name}」的大小…")
                        size = getArchiveIndex(dir, onProgress).getOrNull()?.sumOf { it.size } ?: 0L
                    }
                }
            }
            result[dir.id] = DirSortMeta(modifiedAt = modified, sizeBytes = size)
        }
        onProgress("")
        result
    }

    // ---------------- 历史记录 ----------------

    @Synchronized
    fun loadHistory(): List<HistoryRecord> {
        val raw = historyPrefs.getString("history_json_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<HistoryRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val comic = comicFromJson(o.getJSONObject("comic"))
                if (comic.id.isNotBlank()) {
                    out.add(
                        HistoryRecord(
                            comic = comic,
                            parentPath = o.optString("parentPath"),
                            directoryName = o.optString("directoryName"),
                            viewedAt = o.optLong("viewedAt"),
                        )
                    )
                }
            }
            out.sortedByDescending { it.viewedAt }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun saveHistory(list: List<HistoryRecord>) {
        val arr = JSONArray()
        for (h in list) {
            arr.put(
                JSONObject()
                    .put("comic", comicToJson(h.comic))
                    .put("parentPath", h.parentPath)
                    .put("directoryName", h.directoryName)
                    .put("viewedAt", h.viewedAt)
            )
        }
        historyPrefs.edit().putString("history_json_v1", arr.toString()).apply()
    }

    /** 打开漫画时调用：把它移到历史记录最前（同一本漫画只保留一条，记录父目录路径与所在目录名）。 */
    @Synchronized
    fun recordHistory(comic: ComicRef, parentPath: String) {
        val old = loadHistory()
        val dirName = loadDirectories().firstOrNull { it.id == comic.directoryId }?.name
            ?: old.firstOrNull { it.comic.id == comic.id }?.directoryName
            ?: ""
        val updated = listOf(HistoryRecord(comic, parentPath, dirName, System.currentTimeMillis())) +
            old.filterNot { it.comic.id == comic.id }.take(299)
        saveHistory(updated)
    }

    @Synchronized
    fun clearHistory() {
        historyPrefs.edit().remove("history_json_v1").apply()
    }

    // ---------------- 收藏 ----------------

    @Synchronized
    fun loadFavorites(): List<FavoriteRecord> {
        val raw = favoritePrefs.getString("favorites_json_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<FavoriteRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val comic = comicFromJson(o.getJSONObject("comic"))
                if (comic.id.isNotBlank()) {
                    out.add(
                        FavoriteRecord(
                            comic = comic,
                            parentPath = o.optString("parentPath"),
                            directoryName = o.optString("directoryName"),
                            addedAt = o.optLong("addedAt"),
                        )
                    )
                }
            }
            out.sortedByDescending { it.addedAt }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun saveFavorites(list: List<FavoriteRecord>) {
        val arr = JSONArray()
        for (f in list) {
            arr.put(
                JSONObject()
                    .put("comic", comicToJson(f.comic))
                    .put("parentPath", f.parentPath)
                    .put("directoryName", f.directoryName)
                    .put("addedAt", f.addedAt)
            )
        }
        favoritePrefs.edit().putString("favorites_json_v1", arr.toString()).apply()
    }

    fun favoriteIds(): Set<String> = loadFavorites().map { it.comic.id }.toSet()

    /** 批量收藏（已收藏的跳过；新加入的排在前面）。 */
    @Synchronized
    fun addFavorites(items: List<Pair<ComicRef, String>>) {
        if (items.isEmpty()) return
        val existing = loadFavorites().toMutableList()
        val ids = existing.map { it.comic.id }.toMutableSet()
        val dirNames = loadDirectories().associate { it.id to it.name }
        var ts = System.currentTimeMillis()
        for ((comic, parentPath) in items) {
            if (!ids.add(comic.id)) continue
            existing.add(
                FavoriteRecord(
                    comic = comic,
                    parentPath = parentPath,
                    directoryName = dirNames[comic.directoryId] ?: "",
                    addedAt = ts--,
                )
            )
        }
        saveFavorites(existing.sortedByDescending { it.addedAt })
    }

    @Synchronized
    fun removeFavorites(ids: Set<String>) {
        if (ids.isEmpty()) return
        saveFavorites(loadFavorites().filterNot { it.comic.id in ids })
    }

    // ---------------- 收藏的目录 ----------------

    @Synchronized
    fun loadFavoriteFolders(): List<FavoriteFolder> {
        val raw = favoritePrefs.getString("favorite_folders_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<FavoriteFolder>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    FavoriteFolder(
                        directoryId = o.optString("directoryId"),
                        path = o.optString("path"),
                        name = o.optString("name"),
                        directoryName = o.optString("directoryName"),
                        addedAt = o.optLong("addedAt"),
                    )
                )
            }
            out.sortedByDescending { it.addedAt }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun saveFavoriteFolders(list: List<FavoriteFolder>) {
        val arr = JSONArray()
        for (f in list) {
            arr.put(
                JSONObject()
                    .put("directoryId", f.directoryId)
                    .put("path", f.path)
                    .put("name", f.name)
                    .put("directoryName", f.directoryName)
                    .put("addedAt", f.addedAt)
            )
        }
        favoritePrefs.edit().putString("favorite_folders_v1", arr.toString()).apply()
    }

    fun favoriteFolderKeys(): Set<String> = loadFavoriteFolders().map { folderFavoriteKey(it.directoryId, it.path) }.toSet()

    /** 批量收藏目录（已收藏的跳过）。 */
    @Synchronized
    fun addFavoriteFolders(items: List<Pair<LibraryDirectory, String>>) {
        if (items.isEmpty()) return
        val existing = loadFavoriteFolders().toMutableList()
        val keys = existing.map { folderFavoriteKey(it.directoryId, it.path) }.toMutableSet()
        var ts = System.currentTimeMillis()
        for ((dir, path) in items) {
            val norm = path.trim('/')
            if (!keys.add(folderFavoriteKey(dir.id, norm))) continue
            val displayName = if (norm.isEmpty()) dir.name else norm.substringAfterLast('/')
            existing.add(FavoriteFolder(directoryId = dir.id, path = norm, name = displayName, directoryName = dir.name, addedAt = ts--))
        }
        saveFavoriteFolders(existing.sortedByDescending { it.addedAt })
    }

    @Synchronized
    fun removeFavoriteFolders(keys: Set<String>) {
        if (keys.isEmpty()) return
        saveFavoriteFolders(loadFavoriteFolders().filterNot { folderFavoriteKey(it.directoryId, it.path) in keys })
    }

    // ---------------- 下载（后台导出到默认下载文件夹，按源目录自动建子文件夹） ----------------

    fun getDownloadTarget(): DownloadTarget? {
        val uri = downloadPrefs.getString("download_tree_uri", null)?.takeIf { it.isNotBlank() } ?: return null
        val name = downloadPrefs.getString("download_tree_name", null)?.takeIf { it.isNotBlank() } ?: "下载"
        return DownloadTarget(uri, name, describeTreeUri(Uri.parse(uri)))
    }

    /** 设置默认下载文件夹（SAF 目录）；持久化读/写权限并记住显示名与可推导的完整路径。 */
    fun setDownloadTarget(uri: Uri): DownloadTarget {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (_: Throwable) {
            // 个别提供方可能只授予了临时权限；本次会话仍可尝试写入
        }
        val name = try {
            DocumentFile.fromTreeUri(context, uri)?.name
        } catch (t: Throwable) {
            null
        }?.takeIf { it.isNotBlank() } ?: "下载"
        val fullPath = describeTreeUri(uri)
        downloadPrefs.edit()
            .putString("download_tree_uri", uri.toString())
            .putString("download_tree_name", name)
            .putString("download_tree_path", fullPath)
            .apply()
        return DownloadTarget(uri.toString(), name, fullPath)
    }

    // ---------------- 已下载记录 ----------------

    private fun saveDownloaded(list: List<DownloadedRecord>) {
        val arr = JSONArray()
        for (d in list) {
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("originalComicId", d.originalComicId)
                    .put("comic", comicToJson(d.comic))
                    .put("parentPath", d.parentPath)
                    .put("directoryName", d.directoryName)
                    .put("savedAt", d.savedAt)
                    .put("destUri", d.destUri)
                    .put("displayName", d.displayName)
                    .put("size", d.size)
                    .put("filePath", d.filePath)
            )
        }
        downloadedPrefs.edit().putString("downloaded_json_v1", arr.toString()).apply()
    }

    @Synchronized
    fun loadDownloaded(): List<DownloadedRecord> {
        val raw = downloadedPrefs.getString("downloaded_json_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<DownloadedRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val comic = comicFromJson(o.getJSONObject("comic"))
                out.add(
                    DownloadedRecord(
                        id = o.optString("id"),
                        originalComicId = o.optString("originalComicId"),
                        comic = comic,
                        parentPath = o.optString("parentPath"),
                        directoryName = o.optString("directoryName"),
                        savedAt = o.optLong("savedAt"),
                        destUri = o.optString("destUri"),
                        displayName = o.optString("displayName"),
                        size = o.optLong("size"),
                        filePath = o.optString("filePath"),
                    )
                )
            }
            out.sortedByDescending { it.savedAt }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    fun downloadedOriginalIds(): Set<String> = loadDownloaded().map { it.originalComicId }.toSet()

    @Synchronized
    private fun addDownloadedRecord(record: DownloadedRecord) {
        val list = loadDownloaded().filterNot { it.id == record.id || it.destUri == record.destUri }.toMutableList()
        list.add(0, record)
        saveDownloaded(list.sortedByDescending { it.savedAt })
        DownloadCenter.notifyDownloadedChanged()
    }

    /** 删除一条已下载记录并删除设备上的对应文件；目录中的“已下载”标记随之消失。 */
    @Synchronized
    fun deleteDownloaded(record: DownloadedRecord): Boolean {
        var fileDeleted = false
        try {
            val uri = Uri.parse(record.destUri)
            val doc = DocumentFile.fromSingleUri(context, uri)
            if (doc != null && doc.exists()) fileDeleted = doc.delete()
            if (!fileDeleted) fileDeleted = runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
        } catch (_: Throwable) {
            fileDeleted = false
        }
        saveDownloaded(loadDownloaded().filterNot { it.id == record.id || it.destUri == record.destUri })
        DownloadCenter.notifyDownloadedChanged()
        return fileDeleted
    }

    private fun ensureSubdirectory(root: DocumentFile, name: String): DocumentFile {
        val existing = root.findFile(name)
        if (existing != null) {
            if (existing.isDirectory) return existing
            existing.delete()
        }
        return root.createDirectory(name) ?: error("无法创建子文件夹「$name」")
    }

    /** 在下载根目录下按 来源目录/相对子目录… 逐级创建并定位；返回目标文件夹及推导出的完整路径。 */
    private fun ensureTargetDirectory(root: DocumentFile, target: DownloadTarget, segments: List<String>): Pair<DocumentFile, String> {
        var dir = root
        var display = target.fullPath.trimEnd('/').ifEmpty { target.name }
        for (seg in segments) {
            val clean = sanitizePathSegment(seg)
            dir = ensureSubdirectory(dir, clean)
            display = display.trimEnd('/') + "/" + clean
        }
        return dir to display
    }

    /**
     * 批量下载到默认下载文件夹（前台服务调用；也可直接调用）：
     *  - 按 下载根目录/来源目录名/相对子目录…/原文件名 自动创建镜像目录，漫画不会直接堆在下载根目录；
     *  - SMB 漫画：SmbBrowser.downloadStream 以 1MB 缓冲直接写入目标 SAF 文档（无临时文件二次拷贝）；
     *  - 本地漫画（SAF URI）：流式复制到目标文档；
     *  - 目标同名旧文件被替换；每成功一本写入“已下载”记录，失败不影响其余本。
     */
    suspend fun downloadComics(
        requests: List<DownloadRequest>,
        onProgress: (String) -> Unit,
        abort: DownloadAbortSignal? = null,
    ): Result<DownloadSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val target = getDownloadTarget() ?: error("尚未设置默认下载路径，请先在设置中选择下载文件夹")
            val root = DocumentFile.fromTreeUri(context, Uri.parse(target.treeUri)) ?: error("无法访问下载文件夹（URI 权限可能已失效）")
            if (!root.exists() || !root.isDirectory) error("下载路径不是可用的文件夹")
            if (!root.canWrite()) error("下载文件夹不可写（请重新选择）")
            val dirs = loadDirectories()
            var saved = 0
            var failed = 0
            var firstError: String? = null
            for ((index, request) in requests.withIndex()) {
                if (!coroutineContext.isActiveForIndex()) throw kotlinx.coroutines.CancellationException("已取消")
                if (abort?.cancelled == true) throw kotlinx.coroutines.CancellationException("已取消下载")
                if (abort?.paused == true) throw kotlinx.coroutines.CancellationException("下载已暂停")
                val comic = request.comic
                onProgress("正在下载 ${index + 1}/${requests.size}：${comic.title}")
                var dest: DocumentFile? = null
                try {
                    val originalName = when (comic.kind) {
                        COMIC_KIND_LOOSE -> sanitizePathSegment(comic.title) + ".zip"
                        COMIC_KIND_SMB -> comic.remotePath?.substringAfterLast('\\')?.takeIf { it.isNotBlank() }
                            ?: (comic.title + ".cbz")
                        else -> comic.uri?.let { queryDisplayName(Uri.parse(it)) }?.takeIf { it.isNotBlank() }
                            ?: (comic.title + ".cbz")
                    }
                    val dirInfo = dirs.firstOrNull { it.id == comic.directoryId }
                    val sourceFolder = request.sourceFolder?.takeIf { it.isNotBlank() }
                        ?: dirInfo?.name?.takeIf { it.isNotBlank() }
                        ?: "漫画"
                    val relSegments = request.parentPath.split('/').filter { it.isNotBlank() }
                    val (parentDir, folderDisplay) = ensureTargetDirectory(root, target, listOf(sourceFolder) + relSegments)
                    runCatching { parentDir.findFile(originalName)?.let { if (it.isFile) it.delete() } }
                    var currentDoc = parentDir.createFile("application/octet-stream", originalName) ?: error("无法在目标文件夹创建文件")
                    dest = currentDoc
                    if (comic.kind == COMIC_KIND_SMB) {
                        val smbDir = dirInfo ?: error("找不到该 SMB 目录（可能已被移除）")
                        val remotePath = comic.remotePath ?: error("远程路径缺失")
                        val cfg = smbConfigFor(smbDir)
                        var lastPct = -1
                        val progress: (Long) -> Unit = { bytes ->
                            // 协作式暂停/取消：从读取回调抛出取消，立即中断顺序流或并行分块；半成品由 catch 清理
                            if (abort?.cancelled == true || abort?.paused == true) {
                                throw kotlinx.coroutines.CancellationException(if (abort.cancelled) "已取消下载" else "下载已暂停")
                            }
                            if (comic.size > 0L) {
                                val pct = ((bytes * 100L) / comic.size).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress("正在下载 ${index + 1}/${requests.size}：${comic.title} $pct%")
                                }
                            }
                        }
                        var parallelDone = false
                        // 大文件：4 连接 × 4MB 分块并行读取，按位置写入 SAF 文件通道；小文件/不支持随机写则顺序流
                        if (comic.size >= PARALLEL_MIN_BYTES) {
                            try {
                                val pfd = context.contentResolver.openFileDescriptor(currentDoc.uri, "rw")
                                    ?: error("提供方不支持随机写")
                                pfd.use { descriptor ->
                                    java.io.FileOutputStream(descriptor.fileDescriptor).use { fos ->
                                        val channel = fos.channel
                                        val writeLock = Any()
                                        SmbBrowser.downloadParallel(
                                            config = cfg,
                                            remotePath = remotePath,
                                            totalSize = comic.size,
                                            parallelism = PARALLEL_CONNECTIONS,
                                            onProgress = progress,
                                        ) { position, buffer, length ->
                                            synchronized(writeLock) {
                                                val bb = java.nio.ByteBuffer.wrap(buffer, 0, length)
                                                var w = 0
                                                while (w < length) {
                                                    val n = channel.write(bb, position + w)
                                                    if (n <= 0) error("写入目标文件失败")
                                                    w += n
                                                }
                                            }
                                        }
                                        runCatching { channel.force(false) }
                                        parallelDone = true
                                    }
                                }
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Throwable) {
                                // 并行失败（连接/位置写/提供方限制）：清理半成品，回退到单连接顺序直写
                                runCatching { currentDoc.delete() }
                                val retry = parentDir.createFile("application/octet-stream", originalName)
                                    ?: error("无法重新创建目标文件：${e.message ?: e.javaClass.simpleName}")
                                currentDoc = retry
                                dest = currentDoc
                                parallelDone = false
                            }
                        }
                        if (!parallelDone) {
                            val stream = context.contentResolver.openOutputStream(currentDoc.uri, "w") ?: error("无法写入下载文件夹")
                            stream.use { out ->
                                SmbBrowser.downloadStream(cfg, remotePath, out) { bytes -> progress(bytes) }
                            }
                        }
                    } else if (comic.kind == COMIC_KIND_LOOSE) {
                        // 散图漫画下载：按当前自然页序打包成标准 ZIP（之后可作为普通漫画离线阅读）
                        val archive = openArchive(comic)
                        try {
                            val out = context.contentResolver.openOutputStream(currentDoc.uri, "w") ?: error("无法写入下载文件夹")
                            out.use { raw ->
                                val zos = java.util.zip.ZipOutputStream(raw)
                                for (entry in archive.pages()) {
                                    if (abort?.cancelled == true || abort?.paused == true) {
                                        throw kotlinx.coroutines.CancellationException(if (abort.cancelled) "已取消下载" else "下载已暂停")
                                    }
                                    zos.putNextEntry(java.util.zip.ZipEntry(entry.name))
                                    archive.openEntry(entry).use { it.copyTo(zos, 128 * 1024) }
                                    zos.closeEntry()
                                }
                                zos.finish()
                            }
                        } finally {
                            runCatching { archive.close() }
                        }
                    } else {
                        val stream = context.contentResolver.openOutputStream(currentDoc.uri, "w") ?: error("无法写入下载文件夹")
                        stream.use { out ->
                            val uri = Uri.parse(comic.uri ?: error("文件 URI 缺失"))
                            val input = context.contentResolver.openInputStream(uri) ?: error("无法读取源文件（URI 权限可能已失效）")
                            input.use { input.copyTo(out, 1024 * 1024) }
                        }
                    }
                    val safeName = currentDoc.name ?: originalName
                    val written = currentDoc.length()
                    if (written <= 0L) error("写入后文件为空")
                    val now = System.currentTimeMillis()
                    val localDocUri = currentDoc.uri.toString()
                    val localComic = ComicRef(
                        id = "downloaded:$localDocUri",
                        directoryId = dirInfo?.id ?: comic.directoryId,
                        title = comic.title,
                        kind = COMIC_KIND_DOC,
                        uri = localDocUri,
                        remotePath = null,
                        size = written,
                        subtitle = safeName,
                    )
                    val filePath = folderDisplay.trimEnd('/') + "/" + safeName
                    addDownloadedRecord(
                        DownloadedRecord(
                            id = localDocUri,
                            originalComicId = comic.id,
                            comic = localComic,
                            parentPath = request.parentPath,
                            directoryName = dirInfo?.name ?: sourceFolder,
                            savedAt = now,
                            destUri = localDocUri,
                            displayName = safeName,
                            size = written,
                            filePath = filePath,
                        )
                    )
                    saved++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    if (dest != null) runCatching { dest.delete() }
                    throw e
                } catch (e: Throwable) {
                    if (dest != null) runCatching { dest.delete() }
                    failed++
                    if (firstError == null) firstError = "${comic.title}：${e.message ?: e.javaClass.simpleName}"
                }
            }
            onProgress("")
            DownloadSummary(saved = saved, failed = failed, firstError = firstError, folderName = target.fullPath)
        }
    }

    /** 把某个导入目录下 subPath（含全部后代子目录）里的所有漫画转成下载任务（供整目录下载使用）。 */
    suspend fun buildDirectoryDownloadRequests(
        directory: LibraryDirectory,
        subPath: String,
        onProgress: (String) -> Unit = {},
    ): Result<List<DownloadRequest>> {
        return try {
            val idx = getArchiveIndex(directory, onProgress).getOrThrow()
            val prefix = subPath.trim('/')
            val matched = idx.filter { meta ->
                prefix.isEmpty() || meta.relativeDir == prefix || meta.relativeDir.startsWith(prefix + "/")
            }
            val requests = matched.mapNotNull { meta ->
                when (directory.kind) {
                    KIND_SMB -> {
                        val remote = meta.remotePath ?: return@mapNotNull null
                        val comic = ComicRef(
                            id = "${directory.id}:smb:$remote",
                            directoryId = directory.id,
                            title = meta.title,
                            kind = COMIC_KIND_SMB,
                            remotePath = remote,
                            size = meta.size,
                            subtitle = remote.substringAfterLast('\\'),
                        )
                        DownloadRequest(comic, meta.relativeDir, directory.name)
                    }
                    else -> {
                        val uri = meta.uri ?: return@mapNotNull null
                        val comic = ComicRef(
                            id = "${directory.id}:doc:$uri",
                            directoryId = directory.id,
                            title = meta.title,
                            kind = COMIC_KIND_DOC,
                            uri = uri,
                            size = meta.size,
                            subtitle = meta.title,
                        )
                        DownloadRequest(comic, meta.relativeDir, directory.name)
                    }
                }
            }
            Result.success(requests)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    // ---------------- 存储与缓存管理 ----------------

    private fun cacheDir(name: String): File = File(context.cacheDir, name).apply { mkdirs() }

    private fun dirBytes(dir: File): Long = try {
        dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    } catch (t: Throwable) {
        0L
    }

    /** 当前应用内占用（字节）：SMB 解压页面缓存 / 本地漫画副本 / 封面图 / 旧版（≤0.2）整本导入副本；不含原始漫画与进度。 */
    fun cacheUsage(): CacheUsage = CacheUsage(
        smbPagesBytes = dirBytes(File(context.cacheDir, "smb_pages")),
        localBooksBytes = dirBytes(File(context.cacheDir, "local_books")),
        coversBytes = dirBytes(File(context.cacheDir, "covers")),
        legacyBooksBytes = dirBytes(File(context.filesDir, "books")),
    )

    /** 用户可设置的最大缓存容量（字节），默认 10GB；只约束 SMB 页面缓存 + 本地整本副本，封面缓存永不参与清理。 */
    fun getMaxCacheBytes(): Long = storagePrefs.getLong(KEY_MAX_CACHE_BYTES, DEFAULT_MAX_CACHE_BYTES).coerceIn(MIN_MAX_CACHE_BYTES, MAX_MAX_CACHE_BYTES)

    suspend fun setMaxCacheBytes(bytes: Long): CacheUsage = withContext(Dispatchers.IO) {
        storagePrefs.edit().putLong(KEY_MAX_CACHE_BYTES, bytes.coerceIn(MIN_MAX_CACHE_BYTES, MAX_MAX_CACHE_BYTES)).apply()
        pruneCachesInternal()
        cacheUsage()
    }

    @Synchronized
    private fun pruneCachesInternal() {
        // 旧版（≤0.2）“文件夹导入”复制到 filesDir/books 的整本副本已废弃，直接清理（原始文件不受影响）。
        runCatching { File(context.filesDir, "books").listFiles()?.forEach { it.deleteRecursively() } }
        // 封面小图不参与清理/淘汰；只对 SMB 页面缓存 + 本地整本副本按最大缓存容量进行 LRU 淘汰。
        val max = getMaxCacheBytes()
        val files = ArrayList<File>()
        for (name in listOf("smb_pages", "local_books")) {
            runCatching {
                File(context.cacheDir, name).listFiles()?.filter { it.isFile }?.let { files.addAll(it) }
            }
        }
        var total = files.sumOf { it.length() }
        if (total <= max) return
        val target = (max * 0.9).toLong()
        // 最久未使用的先删除（读取命中时会刷新 lastModified）
        for (f in files.sortedBy { it.lastModified() }) {
            if (total <= target) break
            val len = f.length()
            if (runCatching { f.delete() }.getOrDefault(false)) total -= len
        }
    }

    /** 按用户设置的最大缓存容量裁剪（App 启动、打开漫画前、进入设置页时自动调用）；不会动封面缓存。 */
    suspend fun pruneCaches(): CacheUsage = withContext(Dispatchers.IO) {
        pruneCachesInternal()
        cacheUsage()
    }

    /**
     * 「清理缓存」：清除 SMB 页面缓存、本地漫画副本与旧版遗留副本。
     * 保留漫画/目录的封面小图（covers 目录与内存封面缓存不动）、原始漫画文件与阅读进度。
     */
    suspend fun clearAllCaches(): CacheUsage = withContext(Dispatchers.IO) {
        for (name in listOf("smb_pages", "local_books")) {
            val dir = File(context.cacheDir, name)
            runCatching { dir.listFiles()?.forEach { it.deleteRecursively() } }
        }
        // 旧版导入留下的整本书副本（原文件不受影响）
        runCatching { File(context.filesDir, "books").listFiles()?.forEach { it.deleteRecursively() } }
        cacheUsage()
    }

    companion object {
        private const val KEY_DIRS = "directories_json_v1"
        private const val KEY_MAX_CACHE_BYTES = "max_cache_bytes"
        private const val DEFAULT_MAX_CACHE_BYTES = 10L * 1024 * 1024 * 1024
        private const val MIN_MAX_CACHE_BYTES = 1L * 1024 * 1024 * 1024
        private const val MAX_MAX_CACHE_BYTES = 100L * 1024 * 1024 * 1024
        /** 设置页可选的缓存上限（GB）；默认 10GB。 */
        /** 封面缩略图默认最长边 720px、JPEG 质量 86；用户可在设置页选择 480–1080px（不保存原图，SMB 封面不写整页缓存）。 */
        const val DEFAULT_COVER_EDGE = 720
        val COVER_EDGE_OPTIONS = listOf(480, 600, 720, 840, 960, 1080)
        private const val KEY_COVER_EDGE = "cover_edge"
        private const val COVER_JPEG_QUALITY = 86
        private const val COVER_CACHE_VERSION = 3
        /** SMB 大文件并行下载：4 条独立连接、4MB 分块（≥4MB 启用，失败自动回退顺序流）。 */
        private const val PARALLEL_CONNECTIONS = 4
        private const val PARALLEL_MIN_BYTES = 4L * 1024 * 1024
        val CACHE_CAPACITY_OPTIONS_GB = listOf(2, 5, 10, 20, 30, 50)
    }
}

/**
 * 封面内存缓存预算（单位 KB）：应用堆上限的 1/4，限制在 48–128MB。
 * 例：512MB 堆 → 128MB；256MB 堆 → 64MB；128MB 堆 → 48MB。
 */
internal fun coverMemoryBudgetKb(maxHeapBytes: Long = Runtime.getRuntime().maxMemory()): Int {
    val quarterMb = maxHeapBytes / (4L * 1024L * 1024L)
    return (quarterMb.coerceIn(48L, 128L) * 1024L).toInt()
}

/** 应用内缓存/副本占用明细（字节）。 */
data class CacheUsage(
    val smbPagesBytes: Long,
    val localBooksBytes: Long,
    val coversBytes: Long,
    val legacyBooksBytes: Long = 0L,
) {
    val totalBytes: Long get() = smbPagesBytes + localBooksBytes + coversBytes + legacyBooksBytes
    /** 可由「清理缓存」释放的部分（不含封面小图）。 */
    val cleanableBytes: Long get() = smbPagesBytes + localBooksBytes + legacyBooksBytes
}

/** 人类可读的字节数（B / KB / MB / GB）。 */
fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(java.util.Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(java.util.Locale.US, "%.1f MB", mb)
    return String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
}

/** 字符串 SHA-1 十六进制（用于缓存文件名/稳定 key）。 */
fun sha1Hex(text: String): String {
    val md = MessageDigest.getInstance("SHA-1")
    return md.digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
