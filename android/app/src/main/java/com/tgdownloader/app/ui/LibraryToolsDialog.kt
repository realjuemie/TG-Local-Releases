package com.tgdownloader.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tgdownloader.app.data.LibraryStorageTools
import com.tgdownloader.app.data.MediaCoverLoader
import com.tgdownloader.app.domain.model.DownloadTask
import kotlinx.coroutines.launch

@Composable
internal fun LibraryToolsDialog(
    tasks: List<DownloadTask>,
    onRemoveMissing: (Set<String>) -> Unit,
    onRelink: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onCoverReset: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var missing by remember { mutableStateOf<List<DownloadTask>>(emptyList()) }
    var inaccessible by remember { mutableStateOf<List<DownloadTask>>(emptyList()) }
    var duplicates by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var coverBytes by remember { mutableStateOf(0L) }
    var telegramBytes by remember { mutableStateOf(0L) }
    var confirmMissing by remember { mutableStateOf(false) }
    var relinkId by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = relinkId
        relinkId = null
        if (uri != null && id != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            onRelink(id, uri.toString())
            missing = missing.filterNot { it.id == id }
            inaccessible = inaccessible.filterNot { it.id == id }
            message = "已重新关联所选文件"
        }.onFailure { message = "未取得文件访问权限，请重试" }
    }
    LaunchedEffect(Unit) {
        val usage = LibraryStorageTools.cacheUsage(context)
        coverBytes = usage.covers
        telegramBytes = usage.telegramTemporary
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("媒体库整理") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("媒体记录 ${tasks.size} 项 · ${sizeLabel(tasks.sumOf { it.totalBytes })}\n应用封面缓存 ${sizeLabel(coverBytes)}\nTelegram 临时媒体 ${sizeLabel(telegramBytes)}", style = MaterialTheme.typography.bodyMedium)
                Text("封面上限仅管理应用封面副本。Telegram 临时媒体可能用于下载、续传或预览，不会在清理封面时一并删除。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("此处不会自动删除任何媒体文件。重复扫描会读取本地文件，较大媒体需要一些时间。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(enabled = !busy, onClick = { scope.launch {
                    busy = true
                    try {
                        val checked = tasks.associateWith { LibraryStorageTools.metadata(context, it.localFilePath.orEmpty()) }
                        missing = checked.filterValues { !it.exists }.keys.toList()
                        inaccessible = checked.filterValues { it.exists && !it.readable }.keys.toList()
                        message = if (missing.isEmpty() && inaccessible.isEmpty()) "所有媒体文件均可访问" else "${missing.size} 项不存在 · ${inaccessible.size} 项无访问权限；可重新关联文件"
                    } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                    catch (error: Exception) { message = error.message ?: "检查失败，请重试" }
                    finally { busy = false }
                } }, modifier = Modifier.fillMaxWidth()) { Text("检查文件可用性") }
                OutlinedButton(enabled = !busy, onClick = { scope.launch {
                    busy = true
                    try {
                        duplicates = LibraryStorageTools.findDuplicates(context, tasks.mapNotNull { it.localFilePath })
                        message = if (duplicates.isEmpty()) "未发现内容相同的文件" else "发现 ${duplicates.size} 组内容相同的文件，请在媒体库确认后删除"
                    } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                    catch (error: Exception) { message = error.message ?: "扫描失败，请重试" }
                    finally { busy = false }
                } }, modifier = Modifier.fillMaxWidth()) { Text("扫描重复文件") }
                OutlinedButton(enabled = !busy, onClick = { scope.launch {
                    busy = true
                    try { MediaCoverLoader.clear(context); coverBytes = LibraryStorageTools.cacheUsage(context).covers; onCoverReset(); message = "媒体库封面已清理，返回后自动重新生成" }
                    finally { busy = false }
                } }, modifier = Modifier.fillMaxWidth()) { Text("重新生成媒体库封面") }
                if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                (missing + inaccessible).forEach { task ->
                    Column {
                        Text(task.title, style = MaterialTheme.typography.bodySmall)
                        TextButton(enabled = !busy, onClick = { relinkId = task.id; picker.launch(arrayOf("*/*")) }) { Text("重新关联文件") }
                    }
                }
                if (missing.isNotEmpty()) TextButton(enabled = !busy, onClick = { confirmMissing = true }) { Text("移除不可用记录（不删文件）", color = MaterialTheme.colorScheme.error) }
                duplicates.forEachIndexed { index, locations ->
                    Text("重复组 ${index + 1}\n" + tasks.filter { it.localFilePath in locations }.joinToString("\n") { it.title }, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (busy) "取消扫描并关闭" else "完成") } },
    )
    if (confirmMissing) AlertDialog(
        onDismissRequest = { confirmMissing = false },
        title = { Text("移除 ${missing.size} 条记录？") },
        text = { Text("仅移除媒体库中的不可用记录，不会删除任何源文件。存储设备未连接或权限失效也会显示不可用，请确认后继续。") },
        confirmButton = { TextButton(onClick = { onRemoveMissing(missing.map { it.id }.toSet()); missing = emptyList(); confirmMissing = false }) { Text("移除记录") } },
        dismissButton = { TextButton(onClick = { confirmMissing = false }) { Text("取消") } },
    )
}

private fun sizeLabel(bytes: Long): String = if (bytes < 1024 * 1024) "${bytes / 1024} KB" else String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1048576.0)
