package com.yingye.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 运行在 JVM 上的归档/命名/动图魔数逻辑测试（不依赖 Android 运行时）。
 * 运行：gradlew testDebugUnitTest
 */
class ArchiveLogicTest {

    @Test
    fun naturalOrderSortsNumbersNumerically() {
        val names = listOf("p10.jpg", "p2.jpg", "p1.jpg", "P3.jpg", "ch1/p9.jpg")
        val sorted = names.sortedWith { a, b -> NaturalOrder.compareNatural(a, b) }
        // 忽略大小写与数字大小：'c' < 'p'，且 p1 < p2 < P3 < p10
        assertEquals(listOf("ch1/p9.jpg", "p1.jpg", "p2.jpg", "P3.jpg", "p10.jpg"), sorted)
    }

    @Test
    fun imageNameFilteringExcludesJunk() {
        assertTrue(ComicNames.isImageEntry("pages/001.jpg"))
        assertTrue(ComicNames.isImageEntry("a/b/cover.WEBP"))
        assertTrue(ComicNames.isImageEntry("002.PNG"))
        assertFalse(ComicNames.isImageEntry("__MACOSX/pages/._001.jpg"))
        assertFalse(ComicNames.isImageEntry("pages/__MACOSX/001.jpg"))
        assertFalse(ComicNames.isImageEntry(".hidden.jpg"))
        assertFalse(ComicNames.isImageEntry("pages/._001.jpg"))
        assertFalse(ComicNames.isImageEntry("Thumbs.db"))
        assertFalse(ComicNames.isImageEntry("folder/Thumbs.db"))
        assertFalse(ComicNames.isImageEntry("notes.txt"))
        assertFalse(ComicNames.isImageEntry("comic.cbz"))
        assertFalse(ComicNames.isImageEntry("folder/"))
        assertTrue(ComicNames.isComicArchiveName("a.zip"))
        assertTrue(ComicNames.isComicArchiveName("A.CBZ"))
        assertTrue(ComicNames.isComicArchiveName("a.rar"))
        assertTrue(ComicNames.isComicArchiveName("A.CBR"))
        assertTrue(ComicNames.isComicArchiveName("a.7z"))
        assertTrue(ComicNames.isComicArchiveName("A.CB7"))
        assertTrue(ComicNames.isComicArchiveName("a.tar"))
        assertTrue(ComicNames.isComicArchiveName("A.CBT"))
        assertFalse(ComicNames.isComicArchiveName("a.tgz"))
        assertFalse(ComicNames.isComicArchiveName("a.tar.gz"))
        assertFalse(ComicNames.isComicArchiveName("a.ace"))
        assertFalse(ComicNames.isComicArchiveName("a.txt"))
        assertTrue(ComicNames.isZipArchiveName("a.zip") && ComicNames.isZipArchiveName("A.CBZ"))
        assertFalse(ComicNames.isZipArchiveName("a.rar") || ComicNames.isZipArchiveName("a.7z") || ComicNames.isZipArchiveName("a.tar"))
        assertTrue(ComicNames.isPotentialAnimated("x/anim.WEBP"))
        assertFalse(ComicNames.isPotentialAnimated("x/01.jpg"))
    }

    @Test
    fun zipPagesAreFilteredNaturallySortedAndReadable() {
        val file = File.createTempFile("manxia-test-", ".cbz")
        file.deleteOnExit()
        val contents = linkedMapOf(
            "10.jpg" to "ten",
            "2.jpg" to "two",
            "1.jpg" to "one",
            "cover.webp" to "cover",
            "sub/3.png" to "three",
            "__MACOSX/._1.jpg" to "junk",
            "Thumbs.db" to "junk",
            "notes.txt" to "junk",
        )
        ZipOutputStream(file.outputStream()).use { zos ->
            for ((name, data) in contents) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(data.toByteArray())
                zos.closeEntry()
            }
        }
        ZipArchiveSource(file).use { source ->
            val pages = source.pages()
            assertEquals(listOf("1.jpg", "2.jpg", "10.jpg", "cover.webp", "sub/3.png"), pages.map { it.name })
            assertEquals(pages.indices.toList(), pages.map { it.index })
            for (page in pages) {
                val text = source.openEntry(page).use { it.readBytes().decodeToString() }
                assertEquals(contents[page.name], text)
            }
        }
    }

    @Test
    fun gbkEntryNamesFallBackToGb18030() {
        val file = File.createTempFile("manxia-gbk-", ".zip")
        file.deleteOnExit()
        val name = "第1话/001.jpg"
        ZipOutputStream(file.outputStream(), Charset.forName("GBK")).use { zos ->
            zos.putNextEntry(ZipEntry(name))
            zos.write("x".toByteArray())
            zos.closeEntry()
        }
        ZipArchiveSource(file).use { source ->
            assertEquals(listOf(name), source.pages().map { it.name })
        }
    }

    @Test
    fun invalidZipFailsToOpen() {
        val file = File.createTempFile("manxia-bad-", ".zip")
        file.deleteOnExit()
        file.writeText("this is not a zip file")
        var failed = false
        try {
            ZipArchiveSource(file).close()
        } catch (t: Throwable) {
            failed = true
        }
        assertTrue("a non-zip file must not open as archive", failed)
    }

    // ---------- 动态图魔数检测 ----------

    private fun le32(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value ushr 8) and 0xFF).toByte(),
        ((value ushr 16) and 0xFF).toByte(),
        ((value ushr 24) and 0xFF).toByte(),
    )

    private fun riffWebp(vararg chunks: Pair<String, ByteArray>): ByteArray {
        val body = ByteArrayOutputStream()
        body.write("WEBP".toByteArray(Charsets.US_ASCII))
        for ((fourcc, data) in chunks) {
            body.write(fourcc.toByteArray(Charsets.US_ASCII))
            body.write(le32(data.size))
            body.write(data)
            if (data.size % 2 == 1) body.write(0)
        }
        val payload = body.toByteArray()
        val out = ByteArrayOutputStream()
        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        out.write(le32(payload.size + 4))
        out.write(payload)
        return out.toByteArray()
    }

    private fun vp8x(flags: Int): Pair<String, ByteArray> =
        "VP8X" to (byteArrayOf(flags.toByte()) + ByteArray(9))

    private fun pngWithChunk(type: String): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        // 一个普通 IHDR 块（长度 0，后缀 4 字节 CRC 占位）
        out.write(byteArrayOf(0, 0, 0, 0))
        out.write("IHDR".toByteArray(Charsets.US_ASCII))
        out.write(ByteArray(4))
        // 目标块（长度 0）
        out.write(byteArrayOf(0, 0, 0, 0))
        out.write(type.toByteArray(Charsets.US_ASCII))
        out.write(ByteArray(4))
        return out.toByteArray()
    }

    @Test
    fun animatedWebpDetectionUsesVp8xFlagAndChunks() {
        assertTrue(AnimatedWebP.looksAnimated(riffWebp(vp8x(0x02), "ANIM" to ByteArray(6))))
        assertTrue(AnimatedWebP.looksAnimated(riffWebp(vp8x(0x02), "VP8 " to ByteArray(10))))
        // 仅有 alpha 标志、无 ANIM/ANMF 的静态 WebP
        assertFalse(AnimatedWebP.looksAnimated(riffWebp(vp8x(0x10), "VP8 " to ByteArray(10))))
        // 普通有损 / 无损 WebP
        assertFalse(AnimatedWebP.looksAnimated(riffWebp("VP8 " to ByteArray(12))))
        assertFalse(AnimatedWebP.looksAnimated(riffWebp("VP8L" to ByteArray(13))))
        // ANMF 帧块意味着动画
        assertTrue(AnimatedWebP.looksAnimated(riffWebp("ANMF" to ByteArray(16))))
        // 非 WebP 的 RIFF（例如 WAVE）不应被误判
        val wave = "RIFF".toByteArray() + le32(20) + "WAVE".toByteArray() + ByteArray(20)
        assertFalse(AnimatedWebP.looksAnimated(wave))
    }

    @Test
    fun gifAndApngDetection() {
        assertTrue(AnimatedWebP.looksAnimated("GIF89a".toByteArray() + ByteArray(20)))
        assertFalse(AnimatedWebP.looksAnimated("not-an-image".toByteArray()))
        assertFalse(AnimatedWebP.looksAnimated(ByteArray(0)))
        assertTrue(AnimatedWebP.looksAnimated(pngWithChunk("acTL")))
        assertFalse(AnimatedWebP.looksAnimated(pngWithChunk("IDAT")))
    }

    @Test
    fun archiveFormatsAreDetectedByMagicNotOnlyExtension() {
        fun probe(name: String, vararg bytes: Int): ComicArchiveKind? {
            val f = File.createTempFile("yingye-format-", name)
            f.deleteOnExit()
            f.writeBytes(bytes.map { it.toByte() }.toByteArray())
            return ComicArchiveFormats.detect(f)
        }
        assertEquals(ComicArchiveKind.ZIP, probe(".bin", 0x50, 0x4B, 0x03, 0x04))
        assertEquals(ComicArchiveKind.RAR, probe(".bin", 0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x00))
        assertEquals(ComicArchiveKind.RAR, probe(".bin", 0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x01, 0x00))
        assertEquals(ComicArchiveKind.SEVEN_ZIP, probe(".bin", 0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C))
        val tar = ByteArray(512)
        "ustar".encodeToByteArray().copyInto(tar, 257)
        val tarFile = File.createTempFile("yingye-format-", ".dat")
        tarFile.deleteOnExit()
        tarFile.writeBytes(tar)
        assertEquals(ComicArchiveKind.TAR, ComicArchiveFormats.detect(tarFile))
        // 无法从魔数识别时回退扩展名
        assertEquals(ComicArchiveKind.SEVEN_ZIP, probe(".CB7", 0x00, 0x01))
        assertEquals(null, probe(".unknown", 0x00))
    }

    @Test
    fun looseImageFolderComicRefsDistinguishLocalAndSmb() {
        val localLoose = ComicRef(
            id = "dir:loose:doc:hr555",
            directoryId = "dir",
            title = "hr555（散图）",
            kind = COMIC_KIND_LOOSE,
            uri = "content://com.android.externalstorage.documents/tree/primary%3A%E6%8F%92%E7%94%BB-pixiv",
            looseDir = "hr555",
        )
        assertTrue(localLoose.isLoose)
        assertFalse(localLoose.isSmb)
        val smbLoose = localLoose.copy(
            id = "dir:loose:smb:E\\插画-pixiv\\hr555",
            uri = null,
            remotePath = "E\\插画-pixiv\\hr555",
        )
        assertTrue(smbLoose.isLoose)
        assertTrue(smbLoose.isSmb)
        assertFalse(localLoose.copy(kind = COMIC_KIND_DOC).isLoose)
        assertFalse(localLoose.copy(kind = COMIC_KIND_DOC).isSmb)
    }
}
