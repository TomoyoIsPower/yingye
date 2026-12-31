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

    /** 首发仅支持 ZIP / CBZ。 */
    fun isComicArchiveName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext == "zip" || ext == "cbz"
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
