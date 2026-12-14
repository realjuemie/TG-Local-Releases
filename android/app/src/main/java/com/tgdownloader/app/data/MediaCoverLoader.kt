package com.tgdownloader.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** One bounded image pipeline shared by chat previews, avatars and the library. */
object MediaCoverLoader {
    private val memory = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }
    private val readers = Semaphore(3)
    // Striped locks bound memory regardless of the number of files browsed.
    private val locks = Array(64) { Mutex() }
    private val failures = ConcurrentHashMap<String, Long>()
    private fun directory(context: Context) = context.cacheDir.resolve("media_cover_cache")
    private fun hash(text: String) = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    suspend fun load(context: Context, location: String, video: Boolean = false, size: Int = 512): Bitmap? =
        withContext(Dispatchers.IO) {
            if (location.isBlank()) return@withContext null
            val uri = Uri.parse(location)
            if (uri.scheme != null && uri.scheme !in listOf("content", "file")) return@withContext null
            val dimensions = size.coerceIn(64, 2048)
            val key = "${hash(location)}_${hash("${version(context, location)}:$video:$dimensions")}" 
            memory.get(key)?.let { return@withContext it }
            if (System.currentTimeMillis() - (failures[key] ?: 0) < 5_000L) return@withContext null
            locks[(key.hashCode() and Int.MAX_VALUE) % locks.size].withLock {
                memory.get(key)?.let { return@withLock it }
                readers.withPermit {
                    val cached = directory(context).resolve("$key.jpg")
                    val diskBitmap = if (cached.isFile) BitmapFactory.decodeFile(cached.path) else null
                    if (diskBitmap != null) {
                        cached.setLastModified(System.currentTimeMillis())
                        memory.put(key, diskBitmap)
                        return@withPermit diskBitmap
                    }
                    val bitmap = try {
                        if (video) videoFrame(context, location, dimensions) else photo(context, location, dimensions)
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        null
                    }
                    currentCoroutineContext().ensureActive()
                    if (bitmap != null) {
                        memory.put(key, bitmap)
                        failures.remove(key)
                        runCatching {
                            cached.parentFile?.mkdirs()
                            val temporary = File(cached.parentFile, "${cached.name}.part")
                            try {
                                temporary.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                                temporary.renameTo(cached)
                            } finally { temporary.delete() }
                            enforceConfiguredBudget(context)
                        }
                    } else {
                        if (failures.size > 512) failures.clear()
                        failures[key] = System.currentTimeMillis()
                    }
                    bitmap
                }
            }
        }

    /** Version metadata prevents stale images after an external editor changes a file. */
    internal fun version(context: Context, location: String): String {
        val uri = Uri.parse(location)
        if (uri.scheme != "content") {
            val file = File(if (uri.scheme == "file") uri.path.orEmpty() else location)
            return "${file.length()}:${file.lastModified()}"
        }
        val mediaStoreVersion = runCatching {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED), null, null, null)?.use {
                if (it.moveToFirst()) "${it.getLong(0)}:${it.getLong(1)}" else "missing"
            }
        }.getOrNull()
        if (mediaStoreVersion != null) return mediaStoreVersion
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use {
                if (it.moveToFirst()) "${it.getLong(0)}:${it.getLong(1)}" else "missing"
            }
        }.getOrNull() ?: "unknown:${System.currentTimeMillis() / 300_000L}"
    }

    private fun photo(context: Context, location: String, size: Int): Bitmap? {
        fun open() = if (location.startsWith("content://")) context.contentResolver.openInputStream(Uri.parse(location))
            else File(if (location.startsWith("file://")) Uri.parse(location).path.orEmpty() else location).inputStream()
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, options) }
        var sample = 1
        while (maxOf(options.outWidth, options.outHeight) / sample > size * 2) sample *= 2
        val bitmap = open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return null
        val exif = runCatching { open()?.use { ExifInterface(it) } }.getOrNull()
        val matrix = Matrix()
        if (exif?.isFlipped == true) matrix.postScale(-1f, 1f)
        if (exif != null && exif.rotationDegrees != 0) matrix.postRotate(exif.rotationDegrees.toFloat())
        val oriented = if (!matrix.isIdentity) Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true) else bitmap
        return scaled(oriented, size)
    }

    private fun videoFrame(context: Context, location: String, size: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            if (location.startsWith("content://")) retriever.setDataSource(context, Uri.parse(location))
            else retriever.setDataSource(if (location.startsWith("file://")) Uri.parse(location).path else location)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (duration > 0L) LocalVideoDuration.remember(context, location, (duration / 1000).coerceAtLeast(1))
            var fallback: Bitmap? = null
            val offsets = listOf(minOf(1_000L, duration / 10), duration / 10, duration / 3, 0L).distinct()
            for (millis in offsets) {
                val raw = if (Build.VERSION.SDK_INT >= 27) {
                    retriever.getScaledFrameAtTime(millis * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, size, size)
                } else retriever.getFrameAtTime(millis * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (raw == null) continue
                val bitmap = scaled(raw, size)
                if (!isBlack(bitmap)) { fallback?.takeIf { it !== bitmap }?.recycle(); return bitmap }
                if (fallback == null) fallback = bitmap else bitmap.recycle()
            }
            return fallback
        } finally { retriever.release() }
    }

    private fun isBlack(bitmap: Bitmap): Boolean {
        var sum = 0L
        for (x in 1..6) for (y in 1..6) {
            val color = bitmap.getPixel(bitmap.width * x / 7, bitmap.height * y / 7)
            sum += (color shr 16 and 255) + (color shr 8 and 255) + (color and 255)
        }
        return sum / 108 < 12
    }

    private fun scaled(bitmap: Bitmap, size: Int): Bitmap {
        val ratio = minOf(1f, size.toFloat() / maxOf(bitmap.width, bitmap.height))
        if (ratio == 1f) return bitmap
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1), true).also { if (it !== bitmap) bitmap.recycle() }
    }

    suspend fun invalidate(context: Context, location: String) = withContext(Dispatchers.IO) {
        val prefix = hash(location) + "_"
        memory.snapshot().keys.filter { it.startsWith(prefix) }.forEach(memory::remove)
        failures.keys.removeAll { it.startsWith(prefix) }
        directory(context).listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        memory.evictAll()
        failures.clear()
        directory(context).listFiles()?.filter { it.isFile }?.forEach { it.delete() }
    }

    fun cacheBytes(context: Context): Long = directory(context).listFiles()?.sumOf { it.length() } ?: 0L

    private fun enforceConfiguredBudget(context: Context) {
        val prefs = context.getSharedPreferences("tg_downloader_preferences", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("thumbnail_auto_cleanup", true)) return
        val limit = prefs.getInt("thumbnail_cache_limit_mb", 20).coerceIn(5, 500) * 1024L * 1024L
        val telegramBytes = context.cacheDir.resolve("tg_thumbnail_cache").listFiles()?.sumOf { it.length() } ?: 0L
        trim(context, (limit - telegramBytes).coerceAtLeast(0))
    }

    fun trim(context: Context, maxBytes: Long) {
        val files = directory(context).listFiles()?.filter { it.isFile && !it.name.endsWith(".part") }
            ?.sortedBy { it.lastModified() }.orEmpty()
        var total = files.sumOf { it.length() }
        for (file in files) {
            if (total <= maxBytes) break
            val length = file.length()
            if (file.delete()) total -= length
        }
    }
}
