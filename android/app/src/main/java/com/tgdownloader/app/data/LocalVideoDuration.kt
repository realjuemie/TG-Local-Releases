package com.tgdownloader.app.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Read only local media; scrolling through a chat must not start video downloads. */
internal object LocalVideoDuration {
    private val cache = LruCache<String, Long>(256)
    private val readers = Semaphore(2)

    fun remember(context: Context, location: String, seconds: Long) {
        if (seconds <= 0L) return
        val key = "$location:${MediaCoverLoader.version(context, location)}"
        cache.put(key, seconds)
        context.getSharedPreferences("local_video_duration", Context.MODE_PRIVATE).edit()
            .putLong(key, seconds).apply()
    }

    suspend fun read(context: Context, location: String): Long? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(location)
        if (uri.scheme != null && uri.scheme !in listOf("content", "file")) return@withContext null
        val path = if (uri.scheme == "file") uri.path ?: return@withContext null else location
        val file = if (uri.scheme == "content") null else File(path)
        val key = "$location:${MediaCoverLoader.version(context, location)}"
        cache.get(key)?.let { return@withContext it }
        val preferences = context.getSharedPreferences("local_video_duration", Context.MODE_PRIVATE)
        preferences.getLong(key, 0L).takeIf { it > 0L }?.let { cache.put(key, it); return@withContext it }
        readers.withPermit {
            cache.get(key)?.let { return@withPermit it }
            val millis = if (uri.scheme == "content") {
                runCatching {
                    context.contentResolver.query(
                        uri, arrayOf(MediaStore.Video.Media.DURATION), null, null, null,
                    )?.use { cursor ->
                        if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
                    }
                }.getOrNull()?.takeIf { it > 0 }
            } else null
            val resolvedMillis = millis ?: runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    if (uri.scheme == "content") retriever.setDataSource(context, uri)
                    else retriever.setDataSource(path)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                } finally {
                    retriever.release()
                }
            }.getOrNull()
            resolvedMillis?.takeIf { it > 0 }?.let {
                (it / 1000).coerceAtLeast(1).also { seconds -> remember(context, location, seconds) }
            }
        }
    }
}
