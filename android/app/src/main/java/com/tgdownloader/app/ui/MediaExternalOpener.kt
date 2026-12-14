package com.tgdownloader.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.tgdownloader.app.data.LibraryStorageTools
import kotlinx.coroutines.CancellationException
import java.io.File

/** ACTION_VIEW respects a user's default player; only this media URI is granted. */
internal suspend fun openMediaExternally(context: Context, location: String, mimeType: String): Boolean {
    return try {
        val info = LibraryStorageTools.metadata(context, location)
        if (!info.exists || !info.readable) {
            Toast.makeText(context, if (!info.exists) "文件已不存在，可在媒体库整理中修复记录" else "文件访问权限失效，请重新关联文件", Toast.LENGTH_LONG).show()
            return false
        }
        val uri = if (location.startsWith("content://")) location.toUri()
        else FileProvider.getUriForFile(context, "${context.packageName}.files",
            File(if (location.startsWith("file://")) requireNotNull(location.toUri().path) else location))
        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            clipData = ClipData.newRawUri("媒体文件", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
        true
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (_: Exception) {
        Toast.makeText(context, "未找到可用的播放器，或该文件暂时无法打开", Toast.LENGTH_LONG).show()
        false
    }
}
