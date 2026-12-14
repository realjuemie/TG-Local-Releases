package com.tgdownloader.app.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.tgdownloader.app.domain.model.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.InputStream
import java.io.OutputStream

class LocalMediaExporter(private val context: Context) {
    suspend fun export(
        sourcePath: String,
        requestedName: String,
        mimeType: String?,
        kind: MediaKind,
        chatTitle: String? = null,
        dateEpochSeconds: Long? = null,
        onCommitted: (String) -> Unit = {},
    ): String = withContext(Dispatchers.IO) {
        val source = File(sourcePath)
        require(source.isFile) { "Telegram 下载文件不存在" }
        val fileName = safeExportFileName(requestedName, source.name)
        val settings = MediaStorageSettings(context)
        val folder = settings.subdirectory(chatTitle, dateEpochSeconds)
        settings.treeUri?.let { treeValue ->
            val tree = Uri.parse(treeValue)
            var parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            if (folder != null) parent = directoryMutex.withLock { findOrCreateDirectory(context, tree, parent, folder) }
            val target = DocumentsContract.createDocument(context.contentResolver, parent, mimeType ?: "application/octet-stream", fileName)
                ?: error("无法在自选目录创建文件，请重新授权保存位置")
            try {
                context.contentResolver.openOutputStream(target, "w").use { output ->
                    requireNotNull(output) { "无法写入自选目录" }
                    source.inputStream().use { copyCancellable(it, output) }
                }
                currentCoroutineContext().ensureActive()
                return@withContext target.toString().also(onCommitted)
            } catch (error: Throwable) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, target) }
                throw error
            }
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            var destinationRoot = context
                .getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?.resolve("TG Local")
                ?: context.filesDir.resolve("downloads")
            if (folder != null) destinationRoot = destinationRoot.resolve(folder)
            destinationRoot.mkdirs()
            ensureSpace(destinationRoot, source.length())
            return@withContext directoryMutex.withLock {
                val destination = uniqueFile(destinationRoot, fileName)
                val temporary = File.createTempFile("tg_export_", ".part", destinationRoot)
                try {
                    source.inputStream().use { input -> temporary.outputStream().use { output -> copyCancellable(input, output) } }
                    currentCoroutineContext().ensureActive()
                    check(temporary.renameTo(destination)) { "保存文件失败，请检查存储空间" }
                    destination.absolutePath.also(onCommitted)
                } finally { temporary.delete() }
            }
        }

        val (collection, relativePath) = when (kind) {
            MediaKind.Photo -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to
                "${Environment.DIRECTORY_PICTURES}/TG Local"
            MediaKind.Video -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to
                "${Environment.DIRECTORY_MOVIES}/TG Local"
            else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to
                "${Environment.DIRECTORY_DOWNLOADS}/TG Local"
        }
        // The Telegram source still occupies space until the export commits.
        ensureSpace(Environment.getExternalStorageDirectory(), source.length())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType ?: "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, if (folder == null) relativePath else "$relativePath/$folder")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values)
            ?: error("无法在系统媒体库中创建文件")
        try {
            resolver.openOutputStream(uri, "w").use { output ->
                requireNotNull(output) { "无法打开系统媒体库文件" }
                source.inputStream().use { input -> copyCancellable(input, output) }
            }
            currentCoroutineContext().ensureActive()
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null,
            )
            uri.toString().also(onCommitted)
        } catch (error: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }

    /**
     * Deletes an exported file and reports whether it is now absent. A missing
     * file is considered success, while a provider/filesystem refusal is not.
     */
    fun delete(exportedLocation: String): Boolean {
        if (exportedLocation.startsWith("content://")) {
            val uri = Uri.parse(exportedLocation)
            val exists = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor -> cursor.moveToFirst() } == true
            }.getOrElse { true }
            if (!exists) return true
            return if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            } else context.contentResolver.delete(uri, null, null) > 0
        } else {
            val file = File(exportedLocation)
            if (!file.exists()) return true
            return file.isFile && file.delete()
        }
    }

    private suspend fun copyCancellable(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(128 * 1024)
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            output.write(buffer, 0, count)
        }
        output.flush()
    }

    private fun ensureSpace(root: File, size: Long) {
        val available = root.usableSpace
        check(available <= 0L || available >= size + 8L * 1024 * 1024) { "存储空间不足，请释放空间后继续" }
    }

    private fun uniqueFile(root: File, fileName: String): File {
        val original = root.resolve(fileName)
        if (!original.exists()) return original
        val extension = original.extension.takeIf(String::isNotBlank)?.let { ".$it" }.orEmpty()
        val stem = original.name.removeSuffix(extension)
        var index = 2
        while (true) {
            val candidate = root.resolve("$stem ($index)$extension")
            if (!candidate.exists()) return candidate
            index++
        }
    }

    private companion object {
        val directoryMutex = Mutex()
    }
}
