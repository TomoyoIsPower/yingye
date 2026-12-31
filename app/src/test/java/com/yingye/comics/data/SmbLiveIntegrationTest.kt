package com.yingye.comics.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * 可选的真实 SMB 联调测试（默认跳过，不参与常规 CI）。
 * 运行方式：
 *   $env:MANXIA_SMB_LIVE_TEST='1'
 *   $env:MANXIA_SMB_PASSWORD='<密码>'
 *   .\gradlew.bat testDebugUnitTest --tests "*SmbLiveIntegrationTest"
 * 可选环境变量：MANXIA_SMB_HOST / MANXIA_SMB_USER / MANXIA_SMB_SHARE / MANXIA_SMB_PATH
 */
class SmbLiveIntegrationTest {

    @Test
    fun listAndDownloadFromLiveServerWhenEnabled() {
        assumeTrue("Set MANXIA_SMB_LIVE_TEST=1 to run the live SMB integration test", System.getenv("MANXIA_SMB_LIVE_TEST") == "1")
        val config = SmbConnectionConfig(
            host = System.getenv("MANXIA_SMB_HOST") ?: SmbDefaults.HOST,
            port = 445,
            share = System.getenv("MANXIA_SMB_SHARE") ?: SmbDefaults.SHARE,
            username = System.getenv("MANXIA_SMB_USER") ?: SmbDefaults.USERNAME,
            password = System.getenv("MANXIA_SMB_PASSWORD") ?: "",
        )
        val start = System.getenv("MANXIA_SMB_PATH") ?: SmbDefaults.START_PATH
        runBlocking {
            val items = SmbBrowser.list(config, start)
            println("[live-sm] listed ${items.size} items under '$start' (share=${config.share})")
            println("[live-sm] first items: " + items.take(6).joinToString { (if (it.isDirectory) "D " else "F ") + it.name + " (" + it.size + ")" })
            assertTrue("expected at least one folder or archive under $start", items.isNotEmpty())
            // 结果只应包含文件夹与 ZIP/CBZ（及隐藏项被过滤）
            assertTrue(items.all { it.isDirectory || it.isComicArchive })
            assertTrue(items.none { (it.name ?: "").startsWith(".") })

            // 广度优先找一个不超过 80MB 的 ZIP/CBZ，验证分块下载链路（最多列 12 个目录、最多下载 80MB）
            var candidate: SmbItem? = null
            val queue = ArrayDeque<String>()
            val visited = HashSet<String>()
            queue.add(start)
            var requests = 0
            while (queue.isNotEmpty() && candidate == null && requests < 12) {
                val dir = queue.removeFirst()
                if (!visited.add(dir)) continue
                val listing = if (dir == start) items else SmbBrowser.list(config, dir)
                requests++
                for (it in listing) {
                    if (it.isComicArchive && it.size in 1..80_000_000L) {
                        candidate = it
                        break
                    }
                    if (it.isDirectory && visited.size + queue.size < 30) queue.add(it.path)
                }
            }
            println("[live-sm] bfs requests=$requests candidate=${candidate?.name} size=${candidate?.size}")
            if (candidate != null) {
                val tmp = File.createTempFile("manxia-smb-live-", ".zip")
                try {
                    var progressCalls = 0
                    val total = SmbBrowser.download(config, candidate!!.path, tmp) { progressCalls++ }
                    println("[live-sm] downloaded '${candidate!!.name}' bytes=$total progressCallbacks=$progressCalls")
                    assertTrue(total > 0)
                    assertEquals(total, tmp.length())
                    // 下载到的必须是可打开的 ZIP 且包含漫画页
                    ZipArchiveSource(tmp).use { archive ->
                        val pages = archive.pages()
                        println("[live-sm] archive pages=${pages.size}")
                        assertTrue(pages.isNotEmpty())
                        val firstBytes = archive.openEntry(pages.first()).use { it.readBytes() }
                        println("[live-sm] first page '${pages.first().name}' bytes=${firstBytes.size} magic=${firstBytes.take(4).joinToString(" ") { "%02x".format(it) }}")
                        assertTrue(firstBytes.isNotEmpty())
                    }
                } finally {
                    tmp.delete()
                }
            } else {
                println("[live-sm] no archive <= 80MB found in BFS window; listing part passed, download part not exercised")
            }
        }
    }
}
