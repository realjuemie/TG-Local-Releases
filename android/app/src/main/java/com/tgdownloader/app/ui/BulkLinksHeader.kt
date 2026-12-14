package com.tgdownloader.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import com.tgdownloader.app.domain.MessageLinkParser

@Composable
internal fun LinkEntryHeader(input: String, onInput: (String) -> Unit, onDownload: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("粘贴 Telegram 链接", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = { draft = input; expanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.PlaylistAdd, "批量粘贴多个链接", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
    }
    if (expanded) {
        val tokens = draft.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        val valid = tokens.mapNotNull(MessageLinkParser::parse).distinctBy { it.raw }
        val invalid = tokens.count { MessageLinkParser.parse(it) == null }
        AlertDialog(
            onDismissRequest = { expanded = false },
            title = { Text("批量添加链接") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("每行一个消息链接，最多 100 条。相册范围可在设置 → 下载与存储中选择。", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = draft, onValueChange = { draft = it }, minLines = 4, maxLines = 9,
                        placeholder = { Text("https://t.me/channel/123\nhttps://t.me/channel/456") }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { clipboard.getText()?.text?.let { draft = it } }) { Text("从剪贴板粘贴") }
                    Text("有效 ${valid.size} 条" + if (invalid > 0) " · 无效 $invalid 条" else " · 重复链接自动合并",
                        color = if (invalid > 0 || valid.size > 100) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = { TextButton(enabled = valid.isNotEmpty() && valid.size <= 100 && invalid == 0, onClick = {
                onInput(valid.joinToString("\n") { it.raw }); onDownload(); expanded = false
            }) { Text("确认添加 ${valid.size} 条") } },
            dismissButton = { TextButton(onClick = { expanded = false }) { Text("取消") } },
        )
    }
}
