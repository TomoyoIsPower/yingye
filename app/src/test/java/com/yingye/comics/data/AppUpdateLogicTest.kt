package com.yingye.comics.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.security.MessageDigest

class AppUpdateLogicTest {
    @Test
    fun versionComparisonHandlesTagsAndPatches() {
        assertTrue(AppUpdateLogic.isNewerVersion("1.0.4", "1.0.3"))
        assertFalse(AppUpdateLogic.isNewerVersion("1.0.3", "1.0.4"))
        assertFalse(AppUpdateLogic.isNewerVersion("1.0.3", "1.0.3"))
        assertTrue(AppUpdateLogic.isNewerVersion("v1.0.10", "1.0.9"))
        assertTrue(AppUpdateLogic.isNewerVersion("2.0", "1.9.9"))
        assertTrue(AppUpdateLogic.isNewerVersion("1.0.4", "1.0"))
        assertFalse(AppUpdateLogic.isNewerVersion("1.0.4", "1.0.4.0"))
        assertFalse(AppUpdateLogic.isNewerVersion("not-a-version", "1.0.3"))
        assertFalse(AppUpdateLogic.isNewerVersion("1.0.4", "not-a-version"))
    }

    @Test
    fun selectsPreferredApkAssetAndRejectsInsecureUrls() {
        val assets = listOf(
            UpdateAsset("notes.txt", "https://example.com/notes.txt", 10),
            UpdateAsset("Other-1.0.4.apk", "https://example.com/Other-1.0.4.apk", 20),
            UpdateAsset("YingYe-1.0.4-debug.apk", "http://example.com/insecure.apk", 30),
            UpdateAsset("YingYe-1.0.4.apk", "https://example.com/YingYe-1.0.4.apk", 100, "a".repeat(64)),
        )
        val picked = AppUpdateLogic.chooseApkAsset(assets, "1.0.4")
        assertNotNull(picked)
        assertEquals("YingYe-1.0.4.apk", picked?.name)
        assertEquals("https://example.com/YingYe-1.0.4.apk", picked?.url)

        val fallback = AppUpdateLogic.chooseApkAsset(
            listOf(UpdateAsset("Other.apk", "https://example.com/Other.apk", 1)),
            "1.0.4",
        )
        assertEquals("Other.apk", fallback?.name)

        assertNull(
            AppUpdateLogic.chooseApkAsset(
                listOf(UpdateAsset("YingYe-1.0.4.apk", "http://example.com/insecure.apk", 1)),
                "1.0.4",
            )
        )
        assertNull(AppUpdateLogic.chooseApkAsset(emptyList(), "1.0.4"))
    }

    @Test
    fun safeFileNameAndReleaseNotesPreview() {
        assertEquals("1.0.4", AppUpdateLogic.safeVersionForFile("1.0.4"))
        val sanitized = AppUpdateLogic.safeVersionForFile("1.0.4-beta/../../x")
        assertFalse(sanitized.contains('/'))
        assertFalse(sanitized.contains('\\'))
        assertEquals("latest", AppUpdateLogic.safeVersionForFile("   "))

        val preview = AppUpdateLogic.releaseNotesPreview(
            "# 标题\n\n![图片](https://example.com/a.webp)\n\n- 修复了一件事\n- 优化了一件事\n",
            maxChars = 100,
        )
        assertEquals("# 标题\n- 修复了一件事\n- 优化了一件事", preview)
        val truncated = AppUpdateLogic.releaseNotesPreview("一二三四五六七八九十", maxChars = 5)
        assertEquals("一二三四五…", truncated)
    }

    @Test
    fun downloadWritesVerifiedApkAndReportsProgress() {
        val payload = ByteArray(300_000) { i ->
            when (i) {
                0 -> 'P'.code.toByte()
                1 -> 'K'.code.toByte()
                else -> (i % 251).toByte()
            }
        }
        val digest = sha256(payload)
        val dir = Files.createTempDirectory("yingye-update-test").toFile()
        val target = File(dir, "YingYe-test.apk")
        var callbacks = 0
        var lastDownloaded = -1L
        var lastTotal = -1L
        try {
            withServer(payload) { baseUrl ->
                downloadApkToFile("$baseUrl/apk", target, payload.size.toLong(), digest) { downloaded, total ->
                    callbacks++
                    lastDownloaded = downloaded
                    lastTotal = total
                }
            }
            assertTrue(target.isFile)
            assertEquals(payload.size.toLong(), target.length())
            assertArrayEquals(payload, target.readBytes())
            assertEquals(payload.size.toLong(), lastDownloaded)
            assertEquals(payload.size.toLong(), lastTotal)
            assertTrue(callbacks >= 2)
            assertFalse(File(dir, target.name + ".part").exists())
        } finally {
            target.delete()
            dir.deleteRecursively()
        }
    }

    @Test
    fun downloadRejectsChecksumMismatchAndRemovesTempFile() {
        val payload = ByteArray(80_000) { i ->
            when (i) {
                0 -> 'P'.code.toByte()
                1 -> 'K'.code.toByte()
                else -> (i % 239).toByte()
            }
        }
        val dir = Files.createTempDirectory("yingye-update-test").toFile()
        val target = File(dir, "YingYe-test.apk")
        try {
            withServer(payload) { baseUrl ->
                try {
                    downloadApkToFile("$baseUrl/apk", target, payload.size.toLong(), "0".repeat(64)) { _, _ -> }
                    fail("expected IOException for checksum mismatch")
                } catch (expected: IOException) {
                    assertTrue(expected.message.orEmpty().contains("SHA-256"))
                }
            }
            assertFalse(target.exists())
            assertFalse(File(dir, target.name + ".part").exists())
        } finally {
            target.delete()
            dir.deleteRecursively()
        }
    }

    private fun withServer(payload: ByteArray, block: (String) -> Unit) {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val worker = Thread {
            try {
                server.accept().use { socket ->
                    val input = socket.getInputStream()
                    val header = StringBuilder()
                    while (!header.endsWith("\r\n\r\n") && header.length < 16384) {
                        val b = input.read()
                        if (b < 0) break
                        header.append(b.toChar())
                    }
                    val output = socket.getOutputStream()
                    val responseHeader = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: application/vnd.android.package-archive\r\n" +
                        "Content-Length: ${payload.size}\r\n" +
                        "Connection: close\r\n\r\n"
                    output.write(responseHeader.toByteArray(Charsets.ISO_8859_1))
                    output.write(payload)
                    output.flush()
                    socket.shutdownOutput()
                }
            } catch (_: Throwable) {
                // 测试主线程会报告下载失败
            }
        }
        worker.isDaemon = true
        worker.start()
        try {
            block("http://127.0.0.1:${server.localPort}")
        } finally {
            runCatching { server.close() }
            worker.join(2000)
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
}
