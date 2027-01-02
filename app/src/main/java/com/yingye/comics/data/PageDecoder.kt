package com.yingye.comics.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 计算等比缩放到最长边不超过 maxEdge 的目标尺寸（不放大）。
 * 例：1400×2000、maxEdge=720 → 504×720；800×1200、maxEdge=720 → 480×720；500×650 → 500×650。
 */
internal fun scaledWithinMaxEdge(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
    if (width <= 0 || height <= 0 || maxEdge <= 0) return width to height
    val maxDim = max(width, height)
    if (maxDim <= maxEdge) return width to height
    val scale = maxEdge.toFloat() / maxDim.toFloat()
    val targetW = max(1, (width * scale).roundToInt())
    val targetH = max(1, (height * scale).roundToInt())
    return targetW to targetH
}

/** 一页的解码结果：静态位图，或可播放的动画 WebP/GIF/APNG。 */
sealed interface PageImage {
    data class Still(val bitmap: Bitmap) : PageImage
    /** 由平台 AnimatedImageDrawable 承载的多帧动画；keepAlive 保证其源字节在播放期间不被回收。 */
    class Animated(
        val drawable: AnimatedImageDrawable,
        internal val keepAlive: ByteArray? = null,
        /** 静态首帧预览图：供跨轴跟手叠加层/过渡期间轻量绘制，不抢占正在播放的 AnimatedImageDrawable 回调。 */
        val previewBitmap: Bitmap? = null,
    ) : PageImage
}

/**
 * 通过文件魔数轻量识别"可能是多帧动画"：
 *  - GIF87a / GIF89a
 *  - 动画 WebP：RIFF....WEBP，VP8X 的 animation 标志位（0x02），或存在 ANIM / ANMF 块
 *  - APNG：PNG 中的 acTL 块
 * 真正的动画帧由平台 ImageDecoder 解码为 AnimatedImageDrawable；若识别后平台无法按动画解码，会回退为静态首帧。
 */
object AnimatedWebP {
    fun looksAnimated(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        if (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) return true
        val riffWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        if (riffWebp) {
            var off = 12
            while (off + 8 <= bytes.size) {
                val fourcc = String(bytes, off, 4, Charsets.US_ASCII)
                val size = (bytes[off + 4].toLong() and 0xFFL) or
                    ((bytes[off + 5].toLong() and 0xFFL) shl 8) or
                    ((bytes[off + 6].toLong() and 0xFFL) shl 16) or
                    ((bytes[off + 7].toLong() and 0xFFL) shl 24)
                if (fourcc == "ANIM" || fourcc == "ANMF") return true
                if (fourcc == "VP8X" && off + 8 < bytes.size && (bytes[off + 8].toInt() and 0x02) != 0) return true
                if (size < 0 || size > bytes.size.toLong()) break
                val next = off + 8L + size + (size and 1L)
                if (next <= off.toLong() || next > Int.MAX_VALUE) break
                off = next.toInt()
            }
            return false
        }
        val png = bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte()
        if (png) {
            var off = 8
            while (off + 8 <= bytes.size) {
                val len = ((bytes[off].toInt() and 0xFF) shl 24) or ((bytes[off + 1].toInt() and 0xFF) shl 16) or
                    ((bytes[off + 2].toInt() and 0xFF) shl 8) or (bytes[off + 3].toInt() and 0xFF)
                val type = String(bytes, off + 4, 4, Charsets.US_ASCII)
                if (type == "acTL") return true
                if (type == "IEND") break
                if (len < 0) break
                val next = off + 12L + len
                if (next <= off || next > Int.MAX_VALUE) break
                off = next.toInt()
            }
        }
        return false
    }
}

/** 已解码静态页的内存缓存（按 1/4 堆上限或 96MB 封顶，以 KB 计量）。 */
object StillPageCache {
    private val maxKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 4L).coerceAtMost(96L * 1024L).toInt().coerceAtLeast(1024)
    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

/** 底部缩略图条的小图缓存。 */
object ThumbnailCache {
    private val maxKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 6L).coerceAtMost(32L * 1024L).toInt().coerceAtLeast(512)
    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

/**
 * 统一页面解码入口（API 28+）：
 *  - 静态页：ImageDecoder 按目标最长边下采样解码为软件 Bitmap；失败时用 BitmapFactory(inSampleSize) 兜底。
 *  - 动画页（动态 WebP / GIF / APNG）：AnimatedImageDrawable，限制到最多 1600px 以控制多帧内存。
 */
object PageDecoder {

    /** 已解码动画页的小容量缓存：跨轴提交后新 Pager 可首帧同步复用，无需再次异步解码。 */
    private val animatedCache = object : LruCache<String, PageImage.Animated>(4) {}

    /**
     * 同步读取已解码静态页内存缓存（不会触发 IO/解码）。
     * 供 ReaderPage 首帧直接进入 Ready：跨轴跟手叠加层、换轴后重建的 Pager 都能在同一帧立即显示画面，
     * 避免 produceState 初始 Loading 导致的一帧黑屏/闪烁。
     */
    fun cachedStill(bookKey: String, pageIndex: Int, targetMaxEdge: Int): PageImage? {
        val cacheKey = "$bookKey:$pageIndex:$targetMaxEdge"
        return StillPageCache.get(cacheKey)?.let { PageImage.Still(it) }
    }

    /** 同步读取完整已解码页（静态位图或动画页）内存缓存；不会触发 IO/解码。 */
    fun cachedPage(bookKey: String, pageIndex: Int, targetMaxEdge: Int): PageImage? {
        val cacheKey = "$bookKey:$pageIndex:$targetMaxEdge"
        StillPageCache.get(cacheKey)?.let { return PageImage.Still(it) }
        return animatedCache.get(cacheKey)
    }

    fun decode(archive: ArchiveSource, entry: ArchiveEntry, bookKey: String, targetMaxEdge: Int): PageImage {
        val cacheKey = "$bookKey:${entry.index}:$targetMaxEdge"
        StillPageCache.get(cacheKey)?.let { return PageImage.Still(it) }
        animatedCache.get(cacheKey)?.let { return it }
        val bytes = archive.openEntry(entry).use { it.readBytes() }
        if (bytes.isEmpty()) error("图片数据为空")
        if (AnimatedWebP.looksAnimated(bytes)) {
            decodeAnimated(bytes, targetMaxEdge)?.let {
                animatedCache.put(cacheKey, it)
                return it
            }
        }
        val bitmap = decodeStillBitmap(bytes, targetMaxEdge)
        StillPageCache.put(cacheKey, bitmap)
        return PageImage.Still(bitmap)
    }

    /** 缩略图条用的静态小图：动图也取静态首帧。 */
    fun decodeThumbnail(archive: ArchiveSource, entry: ArchiveEntry, bookKey: String, maxEdge: Int = 300): Bitmap {
        val key = "$bookKey:${entry.index}:$maxEdge"
        ThumbnailCache.get(key)?.let { return it }
        val bytes = archive.openEntry(entry).use { it.readBytes() }
        val bitmap = decodeCover(bytes, maxEdge)
        ThumbnailCache.put(key, bitmap)
        return bitmap
    }

    private fun scaleDecoder(decoder: ImageDecoder, width: Int, height: Int, maxEdge: Int) {
        val (targetW, targetH) = scaledWithinMaxEdge(width, height, maxEdge)
        if (targetW != width || targetH != height) {
            decoder.setTargetSize(targetW, targetH)
        }
    }

    /**
     * BitmapFactory 回退路径：先用 inSampleSize（2 的幂）粗降采样到目标附近，再按原图宽高比精确缩放到最长边 maxEdge。
     * 原实现只做 inSampleSize：例如 800×1200、目标 720 时 inSampleSize 仍为 1，得到 800×1200 的过大位图；
     * 现在保证回退路径与 ImageDecoder 的尺寸一致，不会多占内存或出现“尺寸明显大于设置值”的不一致。
     */
    private fun decodeBitmapFallback(bytes: ByteArray, targetMaxEdge: Int, errorMessage: String): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) error(errorMessage)
        val maxDim = max(srcW, srcH)
        var sample = 1
        if (targetMaxEdge > 0 && maxDim > targetMaxEdge) {
            // 取最大 2 的幂使粗采样后的最长边仍 ≥ 目标值，随后精确缩放；避免一次采样过小导致细节丢失
            while (maxDim / (sample * 2) >= targetMaxEdge) sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: error(errorMessage)
        val (targetW, targetH) = scaledWithinMaxEdge(srcW, srcH, targetMaxEdge)
        if (decoded.width == targetW && decoded.height == targetH) return decoded
        return try {
            val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            if (scaled !== decoded) decoded.recycle()
            scaled
        } catch (t: Throwable) {
            // 极端情况下无法创建精确缩放位图时保留粗采样结果，避免崩溃
            decoded
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeAnimated(bytes: ByteArray, targetMaxEdge: Int): PageImage.Animated? {
        return try {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                scaleDecoder(decoder, info.size.width, info.size.height, minOf(targetMaxEdge, 1600))
            }
            if (drawable is AnimatedImageDrawable) {
                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                val preview = runCatching { decodeStillBitmap(bytes, minOf(targetMaxEdge, 960)) }.getOrNull()
                PageImage.Animated(drawable, bytes, preview)
            } else {
                null
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun decodeStillBitmap(bytes: ByteArray, targetMaxEdge: Int): Bitmap {
        try {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                scaleDecoder(decoder, info.size.width, info.size.height, targetMaxEdge)
            }
        } catch (t: Throwable) {
            // 回退到 BitmapFactory
        }
        return decodeBitmapFallback(bytes, targetMaxEdge, "无法解码该页图片")
    }

    /** 仅取静态首帧（封面、缩略图；动图会走 BitmapFactory 取第一帧）。 */
    fun decodeCover(bytes: ByteArray, maxEdge: Int = 480): Bitmap {
        try {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                scaleDecoder(decoder, info.size.width, info.size.height, maxEdge)
            }
        } catch (t: Throwable) {
            // fallback below
        }
        return decodeBitmapFallback(bytes, maxEdge, "无法生成封面")
    }

    /** 从顺序 ZIP 流中读取第一张图片条目的字节（用于零拷贝本地源的封面/校验）。 */
    fun readFirstImageBytes(input: java.io.InputStream, maxBytes: Int = 64 * 1024 * 1024): ByteArray {
        val zis = java.util.zip.ZipInputStream(java.io.BufferedInputStream(input))
        try {
            var ze = zis.nextEntry
            while (ze != null) {
                if (!ze.isDirectory && ComicNames.isImageEntry(ze.name)) {
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    var total = 0
                    while (true) {
                        val n = zis.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > maxBytes) error("图片过大")
                        out.write(buf, 0, n)
                    }
                    return out.toByteArray()
                }
                ze = zis.nextEntry
            }
            error("压缩包里没有可显示的图片")
        } finally {
            runCatching { zis.close() }
        }
    }
}
