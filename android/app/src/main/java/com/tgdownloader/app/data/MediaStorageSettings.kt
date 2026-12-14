package com.tgdownloader.app.data

import android.content.Context
import android.os.Build
import android.provider.DocumentsContract
import android.net.Uri
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class StorageGrouping(val label: String) { None("不分类"), Date("按月份"), Chat("按聊天") }

class MediaStorageSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("tg_local_storage", Context.MODE_PRIVATE)
    val treeUri: String? get() = prefs.getString("tree_uri", null)
    val grouping: StorageGrouping get() = runCatching {
        StorageGrouping.valueOf(prefs.getString("grouping", "None") ?: "None")
    }.getOrDefault(StorageGrouping.None)
    fun setTreeUri(uri: String?) { prefs.edit().putString("tree_uri", uri).apply() }
    fun setGrouping(grouping: StorageGrouping) { prefs.edit().putString("grouping", grouping.name).apply() }
    val description: String get() = when {
        treeUri != null -> "自选目录 · ${grouping.label}"
        Build.VERSION.SDK_INT >= 29 -> "图片和视频存入系统相册，其他文件存入 Download/TG Local"
        else -> "应用专属下载目录（卸载时会删除）；建议选择公共保存目录"
    }
    fun subdirectory(chatTitle: String?, dateEpochSeconds: Long?): String? = when (grouping) {
        StorageGrouping.None -> null
        StorageGrouping.Chat -> safeExportFileName(chatTitle.orEmpty().ifBlank { "链接下载" }, "链接下载")
        StorageGrouping.Date -> DateTimeFormatter.ofPattern("yyyy-MM")
            .withZone(ZoneId.systemDefault()).format(dateEpochSeconds?.takeIf { it > 0 }?.let(Instant::ofEpochSecond) ?: Instant.now())
    }
}

/** Byte-safe on FAT/ext4 and leaves space for a collision suffix. */
internal fun safeExportFileName(requestedName: String, fallback: String): String {
    val sanitized = requestedName.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F]"), "_")
        .trim().trimEnd('.', ' ').ifBlank {
            fallback.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F]"), "_").trim('.',' ').ifBlank { "media" }
        }
    val suffix = sanitized.substringAfterLast('.', "").takeIf { it.isNotBlank() && it.length <= 16 }?.let { ".$it" }.orEmpty()
    val stem = sanitized.removeSuffix(suffix)
    val limit = 220 - suffix.toByteArray(Charsets.UTF_8).size
    val result = StringBuilder()
    var bytes = 0
    var index = 0
    while (index < stem.length) {
        val point = stem.codePointAt(index)
        val chunk = String(Character.toChars(point))
        val count = chunk.toByteArray(Charsets.UTF_8).size
        if (bytes + count > limit) break
        result.append(chunk); bytes += count; index += Character.charCount(point)
    }
    return result.toString().ifBlank { "media" } + suffix
}

internal fun findOrCreateDirectory(context: Context, tree: Uri, parent: Uri, name: String): Uri {
    val resolver = context.contentResolver
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent))
    resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { cursor ->
        while (cursor.moveToNext()) if (cursor.getString(1) == name && cursor.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
            return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
        }
    }
    return DocumentsContract.createDocument(resolver, parent, DocumentsContract.Document.MIME_TYPE_DIR, name)
        ?: error("无法在保存位置创建分类目录")
}
