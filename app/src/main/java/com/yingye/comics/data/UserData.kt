package com.yingye.comics.data

import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONObject

/** 浏览历史记录（按最后浏览时间倒序展示）。 */
data class HistoryRecord(
    val comic: ComicRef,
    val parentPath: String,
    val directoryName: String,
    val viewedAt: Long,
)

/** 收藏记录。 */
data class FavoriteRecord(
    val comic: ComicRef,
    val parentPath: String,
    val directoryName: String,
    val addedAt: Long,
)

/** 收藏的子目录记录（目录收藏与漫画收藏同时展示在“我的收藏”）。 */
data class FavoriteFolder(
    val directoryId: String,
    /** 相对导入目录根的子目录路径（'/' 分隔，"" 表示导入目录根）。 */
    val path: String,
    val name: String,
    val directoryName: String,
    val addedAt: Long,
)

/** 默认下载文件夹（SAF tree URI、显示名、推导出的完整路径）。 */
data class DownloadTarget(val treeUri: String, val name: String, val fullPath: String)

/** 收藏目录的唯一键：目录 id + 相对子目录路径（/ 分隔，根为空）。 */
fun folderFavoriteKey(directoryId: String, path: String): String = "$directoryId|${path.trim('/')}"

/** 一个下载任务项：要下载的漫画 + 它相对导入目录所在的子目录 + 来源目录名（用于在下载根目录下自动建立镜像文件夹）。 */
data class DownloadRequest(
    val comic: ComicRef,
    val parentPath: String = "",
    val sourceFolder: String? = null,
)

/** 一条已下载记录（本地 SAF 文档副本，可直接离线阅读与删除）。 */
data class DownloadedRecord(
    val id: String,
    /** 原始漫画 id（SMB 的 "${dirId}:smb:${remotePath}" 或本地文档 id），用于在目录中显示“已下载”图标。 */
    val originalComicId: String,
    /** 指向本地已下载文档的 ComicRef（kind=DOC, uri=destUri）。 */
    val comic: ComicRef,
    val parentPath: String,
    val directoryName: String,
    val savedAt: Long,
    val destUri: String,
    val displayName: String,
    val size: Long,
    /** 完整的目标文件路径（尽量按 /storage/... 展示；SAF 更复杂时可能为 URI）。 */
    val filePath: String,
)

/** 一次批量下载的结果。 */
data class DownloadSummary(
    val saved: Int,
    val failed: Int,
    val firstError: String?,
    val folderName: String,
)

internal fun comicToJson(c: ComicRef): JSONObject = JSONObject().apply {
    put("id", c.id)
    put("directoryId", c.directoryId)
    put("title", c.title)
    put("kind", c.kind)
    put("uri", c.uri ?: "")
    put("remotePath", c.remotePath ?: "")
    put("size", c.size)
    put("subtitle", c.subtitle ?: "")
    put("looseDir", c.looseDir ?: "")
}

internal fun comicFromJson(o: JSONObject): ComicRef = ComicRef(
    id = o.optString("id"),
    directoryId = o.optString("directoryId"),
    title = o.optString("title"),
    kind = o.optString("kind", COMIC_KIND_DOC),
    uri = o.optString("uri").takeIf { it.isNotEmpty() },
    remotePath = o.optString("remotePath").takeIf { it.isNotEmpty() },
    size = o.optLong("size"),
    subtitle = o.optString("subtitle").takeIf { it.isNotEmpty() },
    looseDir = o.optString("looseDir").takeIf { it.isNotEmpty() },
)

/** 把 SAF 目录 tree URI 尽量还原为完整文件系统路径（如 /storage/emulated/0/Download/ManXia）；无法还原时回退为 URI 字符串。 */
fun describeTreeUri(uri: Uri): String {
    val docId = try {
        DocumentsContract.getTreeDocumentId(uri)
    } catch (t: Throwable) {
        null
    }
    if (docId.isNullOrBlank()) return uri.toString()
    return try {
        when {
            docId == "primary" -> "/storage/emulated/0"
            docId.startsWith("primary:") -> "/storage/emulated/0/" + docId.removePrefix("primary:").trimStart('/')
            docId.contains(':') -> {
                val idx = docId.indexOf(':')
                val vol = docId.substring(0, idx)
                val rest = docId.substring(idx + 1).trimStart('/')
                when {
                    vol.equals("home", ignoreCase = true) -> if (rest.isEmpty()) "/data/home" else "/data/home/$rest"
                    rest.isEmpty() -> "/storage/$vol"
                    else -> "/storage/$vol/$rest"
                }
            }
            else -> docId
        }
    } catch (t: Throwable) {
        uri.toString()
    }
}

/** 清洗自动创建的文件夹/文件名片段：替换文件系统非法字符、去除首尾空白与末尾的点。 */
fun sanitizePathSegment(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().trimEnd('.').trim()
    return cleaned.take(80).ifBlank { "未命名" }
}
