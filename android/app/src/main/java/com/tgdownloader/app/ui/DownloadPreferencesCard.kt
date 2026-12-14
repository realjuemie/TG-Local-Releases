package com.tgdownloader.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tgdownloader.app.data.MediaStorageSettings
import com.tgdownloader.app.data.StorageGrouping

@Composable
internal fun DownloadPreferencesCard(state: MainUiState, viewModel: AppViewModel) {
    var opened by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val storage = remember { MediaStorageSettings(context) }
    var storageDescription by remember { mutableStateOf(storage.description) }
    var storageError by remember { mutableStateOf<String?>(null) }
    val directoryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            storage.setTreeUri(uri.toString())
            storageDescription = storage.description
        }.onFailure { storageError = "无法保存此目录的访问权限，请重新选择" }
    }
    SettingsEntryCard(
        icon = Icons.Default.Tune,
        title = "下载与存储",
        subtitle = "队列、网络、相册与保存目录",
        onClick = { opened = true },
    )
    if (opened) AlertDialog(
        onDismissRequest = { opened = false }, title = { Text("下载与存储") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("同时下载 ${state.queueConcurrency} 项", style = MaterialTheme.typography.titleSmall)
                Slider(value = state.queueConcurrency.toFloat(), onValueChange = { viewModel.setQueueConcurrency(it.toInt()) }, valueRange = 1f..5f, steps = 3)
                PreferenceToggle("仅 Wi-Fi 下载", "使用移动网络时等待，不自动消耗流量", state.wifiOnly, viewModel::setWifiOnly)
                PreferenceToggle("失败自动重试", "暂时断网时有限重试，不无限循环", state.autoRetry, viewModel::setAutoRetry)
                PreferenceToggle("链接下载整个相册", "关闭时只下载链接指向的当前媒体", state.downloadWholeAlbum, viewModel::setDownloadWholeAlbum)
                HorizontalDivider()
                Text("保存目录", style = MaterialTheme.typography.titleSmall)
                Text(storageDescription, style = MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(onClick = { directoryPicker.launch(null) }) { Text("选择目录") }
                    TextButton(onClick = { storage.setTreeUri(null); storageDescription = storage.description }) { Text("恢复默认") }
                }
                Text("自动分类", style = MaterialTheme.typography.titleSmall)
                var grouping by remember { mutableStateOf(storage.grouping) }
                StorageGrouping.entries.forEach { group ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(grouping == group, { grouping = group; storage.setGrouping(group) })
                        Text(when (group.name) { "Date" -> "按日期"; "Chat" -> "按聊天"; else -> "不分类" })
                    }
                }
                storageError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { opened = false }) { Text("完成") } },
    )
}

@Composable
private fun PreferenceToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onChange)
    }
}
