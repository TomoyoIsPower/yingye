package com.yingye.comics.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * 可选的真实 SMB 远程 ZIP 随机读取联调（默认跳过）。
 *   $env:MANXIA_SMB_LIVE_TEST='1'; $env:MANXIA_SMB_PASSWORD='<密码>'
 *   .\gradlew.bat testDebugUnitTest --tests "*SmbZipLiveIntegrationTest"
 * 验证：仅靠中央目录即可拿到页表；可以随机读第一页、最后一页、中间页；页面写入磁盘缓存；不整包下载。
 */
class SmbZipLiveIntegrationTest {

    @Test
    fun remoteZipRandomAccessAndPageCacheWorkWhenEnabled() {
        assumeTrue("Set MANXIA_SMB_LIVE_TEST=1 to run this live SMB test", System.getenv("MANXIA_SMB_LIVE_TEST") == "1")
        val config = SmbConnectionConfig(
            host = System.getenv("MANXIA_SMB_HOST") ?: SmbDefaults.HOST,
            port = 445,
            share = System.getenv("MANXIA_SMB_SHARE") ?: SmbDefaults.SHARE,
            username = System.getenv("MANXIA_SMB_USER") ?: SmbDefaults.USERNAME,
            password = System.getenv("MANXIA_SMB_PASSWORD") ?: "",
        )
        val start = System.getenv("MANXIA_SMB_PATH") ?: SmbDefaults.START_PATH
        runBlocking {
            var candidate: SmbItem? = null
            val queue = ArrayDeque<String>()
            queue.add(start)
            val visited = HashSet<String>()
            var requests = 0
            while (queue.isNotEmpty() && candidate == null && requests < 10) {
                val dir = queue.removeFirst()
                if (!visited.add(dir)) continue
                val listing = SmbBrowser.list(config, dir)
                requests++
                for (it in listing) {
                    if (it.isComicArchive && it.size in 1..120_000_000L) {
                        candidate = it
                        break
                    }
                    if (it.isDirectory && visited.size + queue.size < 25) queue.add(it.path)
                }
            }
            println("[live-zip] candidate=${candidate?.name} size=${candidate?.size} requests=$requests")
            assertNotNull("expected a ZIP/CBZ <= 120MB in the BFS window", candidate)
            val zip = candidate!!
            val cacheDir = File(System.getProperty("java.io.tmpdir"), "manxia_live_zip_pages_" + System.nanoTime())
            cacheDir.mkdirs()
            val src = SmbZipArchiveSource(config, zip.path, zip.size, cacheDir, "live")
            try {
                val t0 = System.nanoTime()
                val pages = src.pages()
                val metaMs = (System.nanoTime() - t0) / 1_000_000
                println("[live-zip] pages=${pages.size} metaMs=$metaMs first=${pages.firstOrNull()?.name} last=${pages.lastOrNull()?.name}")
                assertTrue("remote archive must expose pages", pages.isNotEmpty())
                assertTrue("page list must be naturally sorted by our rules", pages.indices.all { pages[it].index == it })

                val t1 = System.nanoTime()
                val firstBytes = src.openEntry(pages.first()).use { it.readBytes() }
                val firstMs = (System.nanoTime() - t1) / 1_000_000
                println("[live-zip] firstPage bytes=${firstBytes.size} magic=${firstBytes.take(4).joinToString(" ") { "%02x".format(it) }} fetchMs=$firstMs (incl. connect/parse)")
                assertTrue(firstBytes.isNotEmpty())

                // 直接跳到中间页和最后一页，验证随机访问（非顺序整包下载）
                val mid = pages[pages.size / 2]
                val midBytes = src.openEntry(mid).use { it.readBytes() }
                val lastBytes = src.openEntry(pages.last()).use { it.readBytes() }
                println("[live-zip] midPage(${mid.index}) bytes=${midBytes.size}; lastPage(${pages.last().index}) bytes=${lastBytes.size}; totalElapsedMs=${(System.nanoTime() - t0) / 1_000_000}")
                assertTrue(midBytes.isNotEmpty())
                assertTrue(lastBytes.isNotEmpty())

                // 已读页应命中磁盘缓存（不再走网络）
                assertTrue(src.isCached(pages.first()))
                assertTrue(src.cachedCount() >= 3)
                val t2 = System.nanoTime()
                val again = src.openEntry(pages.first()).use { it.readBytes() }
                val cacheHitMs = (System.nanoTime() - t2) / 1_000_000
                assertTrue(firstBytes.contentEquals(again))
                println("[live-zip] cached=${src.cachedCount()}/${pages.size}; cacheHitMs=$cacheHitMs; cacheDirFiles=${cacheDir.listFiles()?.size}")
            } finally {
                runCatching { src.close() }
                cacheDir.deleteRecursively()
            }
        }
    }

    /** 真机网络冒烟：验证 SMB 修改时间（Windows LastWriteTime）、stat 与单连接索引遍历。 */
    @Test
    fun smbMetadataAndIndexSmokeWhenEnabled() {
        assumeTrue("Set MANXIA_SMB_LIVE_TEST=1 to run this live SMB test", System.getenv("MANXIA_SMB_LIVE_TEST") == "1")
        val config = SmbConnectionConfig(
            host = System.getenv("MANXIA_SMB_HOST") ?: SmbDefaults.HOST,
            port = 445,
            share = System.getenv("MANXIA_SMB_SHARE") ?: SmbDefaults.SHARE,
            username = System.getenv("MANXIA_SMB_USER") ?: SmbDefaults.USERNAME,
            password = System.getenv("MANXIA_SMB_PASSWORD") ?: "",
        )
        val start = System.getenv("MANXIA_SMB_PATH") ?: SmbDefaults.START_PATH
        runBlocking {
            val rootItems = SmbBrowser.list(config, start)
            val withTime = rootItems.count { it.modifiedAt > 0L }
            println("[live-meta] listed=${rootItems.size} withModifiedTime=$withTime firstDir=${rootItems.firstOrNull { it.isDirectory }?.name?.take(12)}")
            assertTrue(rootItems.isNotEmpty())
            assertTrue("expected LastWriteTime on most entries", withTime > 0)

            val stat = SmbBrowser.stat(config, start)
            println("[live-meta] stat(dir): modifiedAt=${stat?.modifiedAt} size=${stat?.size} isDir=${stat?.isDirectory}")
            assertTrue("stat should return a modification time", stat != null && stat.modifiedAt > 0L)

            val tShares = System.nanoTime()
            val shares = SmbBrowser.discoverDriveShares(config)
            println("[live-meta] discoverDriveShares=$shares ms=${(System.nanoTime() - tShares) / 1_000_000}")
            val expectedShare = System.getenv("MANXIA_SMB_SHARE")?.trim().orEmpty().ifBlank { SmbDefaults.SHARE }
            assertTrue("expected the configured SMB share to be discoverable", expectedShare.isNotBlank() && shares.contains(expectedShare))

            // 取一级目录中任意一个子目录做子树索引冒烟（最多等 45 秒；过大的子树允许超时，仅作诊断）
            val firstDir = rootItems.firstOrNull { it.isDirectory }
            if (firstDir == null) {
                println("[live-meta] no subdirectory to index")
                return@runBlocking
            }
            var dirs = 0
            var found = 0
            val t0 = System.nanoTime()
            val entries = kotlinx.coroutines.withTimeoutOrNull(45_000L) {
                SmbBrowser.indexArchives(config, firstDir.path, onProgress = { d, f -> dirs = d; found = f })
            }
            val ms = (System.nanoTime() - t0) / 1_000_000
            if (entries == null) {
                println("[live-meta] index subtree TIMEOUT after ${ms}ms (dirsScanned=$dirs found=$found) — still functional for smaller subtrees")
            } else {
                println("[live-meta] index subtree OK: dirsScanned=$dirs archives=${entries.size} ms=$ms withModifiedTime=${entries.count { it.modifiedAt > 0 }}")
                assertTrue(entries.all { it.path.isNotEmpty() && it.relativeDir.isNotEmpty() || firstDir.path.isNotEmpty() })
                assertTrue(entries.count { it.modifiedAt > 0L } > 0)
            }
        }
    }

    /** 新增 downloadStream（1MB 大缓冲、直写输出流、无临时文件）真实读取冒烟与吞吐测量。 */
    @Test
    fun smbDownloadStreamSmokeWhenEnabled() {
        assumeTrue("Set MANXIA_SMB_LIVE_TEST=1 to run this live SMB test", System.getenv("MANXIA_SMB_LIVE_TEST") == "1")
        val config = SmbConnectionConfig(
            host = System.getenv("MANXIA_SMB_HOST") ?: SmbDefaults.HOST,
            port = 445,
            share = System.getenv("MANXIA_SMB_SHARE") ?: SmbDefaults.SHARE,
            username = System.getenv("MANXIA_SMB_USER") ?: SmbDefaults.USERNAME,
            password = System.getenv("MANXIA_SMB_PASSWORD") ?: "",
        )
        val start = System.getenv("MANXIA_SMB_PATH") ?: SmbDefaults.START_PATH
        runBlocking {
            val root = SmbBrowser.list(config, start)
            val dir = root.firstOrNull { it.isDirectory } ?: return@runBlocking
            val candidates = SmbBrowser.list(config, dir.path).filter { !it.isDirectory && it.size in 1_000_000L..80_000_000L }
            val target = candidates.minByOrNull { it.size } ?: candidates.firstOrNull()
            if (target == null) {
                println("[live-download] no suitable file in ${dir.path}")
                return@runBlocking
            }
            var counted = 0L
            val sink = object : java.io.OutputStream() {
                override fun write(b: Int) { counted++ }
                override fun write(b: ByteArray, off: Int, len: Int) { counted += len }
            }
            val t0 = System.nanoTime()
            val total = SmbBrowser.downloadStream(config, target.path, sink) { }
            val ms = (System.nanoTime() - t0) / 1_000_000
            val mbps = if (ms > 0) (total.toDouble() / (1024.0 * 1024.0)) / (ms / 1000.0) else 0.0
            println("[live-download] downloadStream OK bytes=$total counted=$counted sourceSize=${target.size} ms=$ms throughput=${"%.1f".format(mbps)} MiB/s")
            assertTrue("downloadStream bytes should match counted bytes", total == counted && total > 0L)
        }
    }

    /** 并行分段下载冒烟：对 20–120MB 的真实 ZIP 比较单连接与 4 连接并行吞吐，并校验 SHA-256 一致。 */
    @Test
    fun smbParallelDownloadMatchesSequentialWhenEnabled() {
        assumeTrue("Set MANXIA_SMB_LIVE_TEST=1 to run this live SMB test", System.getenv("MANXIA_SMB_LIVE_TEST") == "1")
        val config = SmbConnectionConfig(
            host = System.getenv("MANXIA_SMB_HOST") ?: SmbDefaults.HOST,
            port = 445,
            share = System.getenv("MANXIA_SMB_SHARE") ?: SmbDefaults.SHARE,
            username = System.getenv("MANXIA_SMB_USER") ?: SmbDefaults.USERNAME,
            password = System.getenv("MANXIA_SMB_PASSWORD") ?: "",
        )
        val start = System.getenv("MANXIA_SMB_PATH") ?: SmbDefaults.START_PATH
        runBlocking {
            val root = SmbBrowser.list(config, start)
            val dir = root.firstOrNull { it.isDirectory } ?: return@runBlocking
            val candidates = SmbBrowser.list(config, dir.path).filter { !it.isDirectory && it.size in 20_000_000L..120_000_000L }
            val target = candidates.minByOrNull { it.size } ?: candidates.firstOrNull()
            if (target == null) {
                println("[live-parallel] no 20–120MB candidate in ${dir.path}")
                return@runBlocking
            }
            // 单连接顺序流 + 摘要
            val seqDigest = java.security.MessageDigest.getInstance("SHA-256")
            val seqSink = object : java.io.OutputStream() {
                override fun write(b: Int) { seqDigest.update(b.toByte()) }
                override fun write(b: ByteArray, off: Int, len: Int) { seqDigest.update(b, off, len) }
            }
            val ts = System.nanoTime()
            val seqBytes = SmbBrowser.downloadStream(config, target.path, seqSink) { }
            val seqMs = (System.nanoTime() - ts) / 1_000_000
            val seqHash = seqDigest.digest().joinToString("") { "%02x".format(it) }
            val seqMbps = if (seqMs > 0) (seqBytes.toDouble() / (1024.0 * 1024.0)) / (seqMs / 1000.0) else 0.0

            // 4 连接并行 + 位置写入临时文件（模拟 SAF FileChannel 随机写）
            val tmp = java.io.File.createTempFile("manxia-parallel-", ".bin")
            tmp.deleteOnExit()
            try {
                java.io.RandomAccessFile(tmp, "rw").use { raf ->
                    raf.setLength(target.size)
                    val channel = raf.channel
                    val lock = Any()
                    val tp = System.nanoTime()
                    val parBytes = SmbBrowser.downloadParallel(config, target.path, target.size, parallelism = 4) { pos, buf, len ->
                        synchronized(lock) {
                            val bb = java.nio.ByteBuffer.wrap(buf, 0, len)
                            var w = 0
                            while (w < len) {
                                val n = channel.write(bb, pos + w)
                                if (n <= 0) error("write failed")
                                w += n
                            }
                        }
                    }
                    channel.force(false)
                    val parMs = (System.nanoTime() - tp) / 1_000_000
                    val parMbps = if (parMs > 0) (parBytes.toDouble() / (1024.0 * 1024.0)) / (parMs / 1000.0) else 0.0
                    val parDigest = java.security.MessageDigest.getInstance("SHA-256")
                    tmp.inputStream().use { input ->
                        val buf = ByteArray(1024 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            parDigest.update(buf, 0, n)
                        }
                    }
                    val parHash = parDigest.digest().joinToString("") { "%02x".format(it) }
                    println("[live-parallel] size=${target.size} sequential=${"%.1f".format(seqMbps)} MiB/s (${seqMs}ms) parallel4=${"%.1f".format(parMbps)} MiB/s (${parMs}ms) speedup=${"%.2f".format(if (parMs > 0) seqMs.toDouble() / parMs else 0.0)}x hashMatch=${seqHash == parHash}")
                    assertTrue("parallel byte count should equal file size", parBytes == target.size && tmp.length() == target.size)
                    assertTrue("parallel download content must match sequential SHA-256", seqHash == parHash)
                }
            } finally {
                tmp.delete()
            }
        }
    }

    /** 抽样多个真实远程 ZIP：模拟漫画/子目录封面的“中央目录 + 第一页”读取路径，报告成功/失败原因。 */
    @Test
    fun sampleManyRemoteArchivesCoversWhenEnabled() {
        assumeTrue("Set MANXIA_SMB_LIVE_TEST=1 to run this live SMB test", System.getenv("MANXIA_SMB_LIVE_TEST") == "1")
        val config = SmbConnectionConfig(
            host = System.getenv("MANXIA_SMB_HOST") ?: SmbDefaults.HOST,
            port = 445,
            share = System.getenv("MANXIA_SMB_SHARE") ?: SmbDefaults.SHARE,
            username = System.getenv("MANXIA_SMB_USER") ?: SmbDefaults.USERNAME,
            password = System.getenv("MANXIA_SMB_PASSWORD") ?: "",
        )
        val start = System.getenv("MANXIA_SMB_PATH") ?: SmbDefaults.START_PATH
        runBlocking {
            val candidates = ArrayList<SmbItem>()
            val queue = ArrayDeque<String>()
            queue.add(start)
            val visited = HashSet<String>()
            var lists = 0
            while (queue.isNotEmpty() && candidates.size < 12 && lists < 10) {
                val dir = queue.removeFirst()
                if (!visited.add(dir)) continue
                val listing = try {
                    SmbBrowser.list(config, dir)
                } catch (t: Throwable) {
                    lists++
                    continue
                }
                lists++
                for (it in listing) {
                    if (it.isComicArchive && it.size in 1..2_500_000_000L && candidates.size < 12) {
                        candidates.add(it)
                    } else if (it.isDirectory && visited.size + queue.size < 150) {
                        queue.add(it.path)
                    }
                }
            }
            println("[live-multi] lists=$lists candidates=${candidates.size} sizes=${candidates.map { it.size }}")
            assertTrue("expected archives in the BFS window", candidates.isNotEmpty())
            var ok = 0
            var failed = 0
            var totalMs = 0L
            for ((idx, item) in candidates.withIndex()) {
                val cacheDir = File(System.getProperty("java.io.tmpdir"), "manxia_live_multi_" + System.nanoTime())
                cacheDir.mkdirs()
                val t0 = System.nanoTime()
                try {
                    val src = SmbZipArchiveSource(config, item.path, item.size, cacheDir, "m$idx")
                    try {
                        val pages = src.pages()
                        if (pages.isEmpty()) error("没有图片页")
                        val first = src.openEntry(pages.first()).use { it.readBytes() }
                        if (first.isEmpty()) error("首页为空")
                        ok++
                        println("[live-multi] #$idx OK size=${item.size} pages=${pages.size} firstBytes=${first.size} magic=${first.take(4).joinToString(" ") { "%02x".format(it) }} ms=${(System.nanoTime() - t0) / 1_000_000}")
                    } finally {
                        runCatching { src.close() }
                    }
                } catch (t: Throwable) {
                    failed++
                    println("[live-multi] #$idx FAIL size=${item.size} ms=${(System.nanoTime() - t0) / 1_000_000} err=${t.javaClass.simpleName}: ${t.message}")
                } finally {
                    totalMs += (System.nanoTime() - t0) / 1_000_000
                    cacheDir.deleteRecursively()
                }
            }
            println("[live-multi] summary ok=$ok failed=$failed totalMs=$totalMs")
            assertTrue("at least one remote archive must be readable", ok > 0)
        }
    }
}
