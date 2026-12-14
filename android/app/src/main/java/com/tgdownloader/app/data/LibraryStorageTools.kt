package com.tgdownloader.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class LocalMediaInfo(val location: String, val name: String, val size: Long, val exists: Boolean, val readable: Boolean)

object LibraryStorageTools {
    data class CacheUsage(val covers: Long, val telegramTemporary: Long)
    suspend fun cacheUsage(context: Context): CacheUsage = withContext(Dispatchers.IO) {
        fun bytes(root: File): Long = if (!root.isDirectory) 0 else root.walkTopDown()
            .filter { it.isFile }.sumOf { it.length() }
        CacheUsage(
            covers = MediaCoverLoader.cacheBytes(context) + bytes(context.cacheDir.resolve("tg_thumbnail_cache")),
            telegramTemporary = bytes(context.filesDir.resolve("tdlib/files")),
        )
    }
    suspend fun metadata(context: Context, location: String): LocalMediaInfo = withContext(Dispatchers.IO) {
        if (!location.startsWith("content://")) {
            val file = File(if (location.startsWith("file://")) Uri.parse(location).path.orEmpty() else location)
            return@withContext LocalMediaInfo(location, file.name, file.length(), file.isFile, file.canRead())
        }
        try {
            val cursor = context.contentResolver.query(Uri.parse(location), arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null) ?: return@withContext LocalMediaInfo(location, "", 0L, true, false)
            cursor.use {
                if (cursor.moveToFirst()) return@withContext LocalMediaInfo(location, cursor.getString(0).orEmpty(),
                    if (cursor.isNull(1)) 0L else cursor.getLong(1), true, true)
            }
            LocalMediaInfo(location, "", 0L, false, false)
        } catch (_: SecurityException) {
            // Permission loss isn't proof that the user deleted the file.
            LocalMediaInfo(location, "", 0L, true, false)
        } catch (_: java.io.FileNotFoundException) {
            LocalMediaInfo(location, "", 0L, false, false)
        } catch (_: IllegalArgumentException) {
            LocalMediaInfo(location, "", 0L, true, false)
        }
    }

    suspend fun exists(context: Context, location: String): Boolean = metadata(context, location).exists

    /** Called explicitly by the user, never hash large files while scrolling. */
    suspend fun findDuplicates(context: Context, locations: List<String>): List<List<String>> = withContext(Dispatchers.IO) {
        val infos = locations.distinct().map { metadata(context, it) }.filter { it.exists && it.readable && it.size > 0 }
        val result = mutableListOf<List<String>>()
        for (sameSize in infos.groupBy { it.size }.values.filter { it.size > 1 }) {
            val hashes = mutableMapOf<String, MutableList<String>>()
            for (item in sameSize) {
                currentCoroutineContext().ensureActive()
                val digest = MessageDigest.getInstance("SHA-256")
                val input = if (item.location.startsWith("content://")) context.contentResolver.openInputStream(Uri.parse(item.location))
                    else File(if (item.location.startsWith("file://")) Uri.parse(item.location).path.orEmpty() else item.location).inputStream()
                input?.use {
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = it.read(buffer); if (read < 0) break
                        digest.update(buffer, 0, read)
                    }
                    val key = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                    hashes.getOrPut(key) { mutableListOf() }.add(item.location)
                }
            }
            result += hashes.values.filter { it.size > 1 }
        }
        result
    }
}
