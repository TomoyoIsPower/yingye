package com.yingye.comics.data

import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * 纯 JVM 的命名/排序规则，既是归档层的基础，也可直接跑单元测试。
 */
object ComicNames {
    private val IMAGE_EXTENSIONS = setOf(
        "jpg", "jpeg", "png", "webp", "bmp", "gif", "apng", "avif", "heif", "heic"
    )

    /** 是否是被当作漫画页的图片条目（排除目录、隐藏文件、__MACOSX 等）。 */
    fun isImageEntry(name: String): Boolean {
        val normalized = name.replace('\\', '/')
        val base = normalized.substringAfterLast('/')
        if (base.isEmpty() || base.startsWith(".")) return false
        val lowerPath = normalized.lowercase()
        if (lowerPath.startsWith("__macosx/") || lowerPath.contains("/__macosx/")) return false
        if (base.equals("thumbs.db", ignoreCase = true) || base.equals("desktop.ini", ignoreCase = true)) return false
        val ext = base.substringAfterLast('.', "").lowercase()
        return ext in IMAGE_EXTENSIONS
    }

    /** 扩展名是否可能是动态图（用于 UI 提示，真正的判断在解码阶段看文件魔数）。 */
    fun isPotentialAnimated(name: String): Boolean {
        val base = name.replace('\\', '/').substringAfterLast('/')
        return base.substringAfterLast('.', "").lowercase() in setOf("webp", "gif", "apng")
    }

    /**
     * 当前支持的漫画归档扩展名（大小写不敏感）：
     *  - ZIP / CBZ
     *  - RAR / CBR（RAR4 与 RAR5 压缩包均支持，不支持分卷）
     *  - 7z / CB7
     *  - TAR / CBT（未压缩 tar，不支持分卷；暂不支持 tar.gz/tgz）
     */
    fun isComicArchiveName(name: String): Boolean {
        return ComicArchiveFormats.kindByName(name) != null
    }

    /** 是否应使用现有的远程随机访问 ZIP 读取路径（其它归档格式在 SMB 上先缓存为本地文件再解析）。 */
    fun isZipArchiveName(name: String): Boolean = ComicArchiveFormats.kindByName(name) == ComicArchiveKind.ZIP
}

/** 归档容器类型（用于按魔数选择本地读取实现；RAR4/RAR5 都由 7-Zip 引擎自动识别）。 */
enum class ComicArchiveKind { ZIP, RAR, SEVEN_ZIP, TAR }

/**
 * 归档格式识别：
 *  - kindByName：仅按文件名扩展名判断（目录扫描/列表展示用）；
 *  - detect：按文件头魔数判断（本地打开/封面用，扩展名与实际格式不符时也能正确识别）。
 */
object ComicArchiveFormats {

    fun kindByName(name: String): ComicArchiveKind? {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".tar") || lower.endsWith(".cbt") -> ComicArchiveKind.TAR
            lower.endsWith(".zip") || lower.endsWith(".cbz") -> ComicArchiveKind.ZIP
            lower.endsWith(".rar") || lower.endsWith(".cbr") -> ComicArchiveKind.RAR
            lower.endsWith(".7z") || lower.endsWith(".cb7") -> ComicArchiveKind.SEVEN_ZIP
            else -> null
        }
    }

    /** 按文件头魔数探测归档容器；无法识别时回退扩展名，仍未知则返回 null。 */
    fun detect(file: File): ComicArchiveKind? {
        val header = ByteArray(512)
        var read = 0
        try {
            file.inputStream().use { input ->
                while (read < header.size) {
                    val n = input.read(header, read, header.size - read)
                    if (n <= 0) break
                    read += n
                }
            }
        } catch (_: Throwable) {
            // 读取失败时退回扩展名
        }
        fun at(index: Int): Int = if (index in 0 until read) header[index].toInt() and 0xFF else -1
        fun startsWith(vararg bytes: Int): Boolean = bytes.indices.all { at(it) == bytes[it] }
        return when {
            // ZIP: local file header / empty archive / spanned
            startsWith(0x50, 0x4B, 0x03, 0x04) || startsWith(0x50, 0x4B, 0x05, 0x06) ||
                startsWith(0x50, 0x4B, 0x07, 0x08) -> ComicArchiveKind.ZIP
            // RAR4: "Rar!\x1A\x07\x00" / RAR5: "Rar!\x1A\x07\x01\x00"
            startsWith(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07) -> ComicArchiveKind.RAR
            // 7z: "7z\xBC\xAF\x27\x1C"
            startsWith(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C) -> ComicArchiveKind.SEVEN_ZIP
            // POSIX/GNU tar: 512 字节头中 offset 257 处 "ustar"
            read >= 263 && at(257) == 'u'.code && at(258) == 's'.code && at(259) == 't'.code &&
                at(260) == 'a'.code && at(261) == 'r'.code -> ComicArchiveKind.TAR
            else -> kindByName(file.name)
        }
    }
}

/**
 * 自然排序：把连续数字当作数字比较（2.jpg < 10.jpg），且忽略大小写。
 * 相同前缀时再按稳定性用原名兜底。
 */
object NaturalOrder {
    fun compareNatural(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                var i2 = i
                while (i2 < a.length && a[i2].isDigit()) i2++
                var j2 = j
                while (j2 < b.length && b[j2].isDigit()) j2++
                val na = a.substring(i, i2).trimStart('0')
                val nb = b.substring(j, j2).trimStart('0')
                if (na.length != nb.length) return na.length.compareTo(nb.length)
                val cmp = na.compareTo(nb)
                if (cmp != 0) return cmp
                i = i2
                j = j2
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                i++
                j++
            }
        }
        return (a.length - i).compareTo(b.length - j)
    }
}

/** 一页/一个图片条目的元数据（与具体归档后端无关）。 */
data class ArchiveEntry(
    val name: String,
    val size: Long,
    val compressedSize: Long,
    /** 在整本漫画页序中的序号（排序后、0 起始）。 */
    val index: Int,
)

interface ArchiveSource : AutoCloseable {
    /** 按漫画页序（自然排序、已过滤）返回页面条目。 */
    fun pages(): List<ArchiveEntry>
    /** 打开某一页的图片原始字节流（可多次调用）。 */
    fun openEntry(entry: ArchiveEntry): InputStream
}

/**
 * 本地文件 ZIP/CBZ 读取器（java.util.zip.ZipFile）。
 * - 随机访问每个条目；
 * - 页名自然排序；
 * - 默认 UTF-8 解码失败或出现替换符时回退 GB18030（老漫画常见 GBK/日文文件名）。
 */
class ZipArchiveSource(file: File) : ArchiveSource {
    private val zip: ZipFile = openZip(file)

    private val orderedPairs: List<Pair<ArchiveEntry, ZipEntry>> = run {
        val list = ArrayList<Pair<ArchiveEntry, ZipEntry>>()
        val e = zip.entries()
        while (e.hasMoreElements()) {
            val ze = e.nextElement()
            if (!ze.isDirectory && ComicNames.isImageEntry(ze.name)) {
                list.add(ArchiveEntry(ze.name, ze.size, ze.compressedSize, 0) to ze)
            }
        }
        list.sortedWith { a, b ->
            val c = NaturalOrder.compareNatural(a.first.name, b.first.name)
            if (c != 0) c else a.first.name.compareTo(b.first.name)
        }.mapIndexed { index, pair -> pair.first.copy(index = index) to pair.second }
    }

    private val pageEntries: List<ArchiveEntry> = orderedPairs.map { it.first }
    private val pageZipEntries: List<ZipEntry> = orderedPairs.map { it.second }

    override fun pages(): List<ArchiveEntry> = pageEntries

    override fun openEntry(entry: ArchiveEntry): InputStream {
        val ze = pageZipEntries.getOrNull(entry.index)?.takeIf { it.name == entry.name }
            ?: zip.getEntry(entry.name)
            ?: error("条目不存在: ${entry.name}")
        return zip.getInputStream(ze)
    }

    override fun close() {
        zip.close()
    }

    companion object {
        private fun openZip(file: File): ZipFile {
            val first: ZipFile = try {
                ZipFile(file)
            } catch (t: Throwable) {
                return ZipFile(file, Charset.forName("GB18030"))
            }
            var hasReplacement = false
            val e = first.entries()
            while (e.hasMoreElements()) {
                if (e.nextElement().name.contains('\uFFFD')) {
                    hasReplacement = true
                    break
                }
            }
            if (hasReplacement) {
                first.close()
                return ZipFile(file, Charset.forName("GB18030"))
            }
            return first
        }
    }
}
