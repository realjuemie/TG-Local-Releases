package com.tgdownloader.app.ui

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun readPlayerLandscape(context: Context, location: String): Boolean? = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        val uri = location.toUri()
        if (uri.scheme == "content") retriever.setDataSource(context, uri)
        else retriever.setDataSource(if (uri.scheme == "file") uri.path else location)
        playerIsLandscape(
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0,
        )
    } catch (_: Exception) { null } finally { runCatching { retriever.release() } }
}
