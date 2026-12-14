package com.tgdownloader.app.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.tgdownloader.app.data.MediaCoverLoader
import com.tgdownloader.app.domain.model.DownloadTask
import com.tgdownloader.app.domain.model.TelegramMediaItem
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun rememberCoverBitmap(identity: Any?, path: String?, video: Boolean = false, size: Int = 512, mini: ByteArray? = null, revision: Int = 0): android.graphics.Bitmap? {
    val context = LocalContext.current
    // A new identity creates a new state immediately, so recycled cells cannot show a prior image.
    return key(identity, path, video, revision) {
        val bitmap by produceState<android.graphics.Bitmap?>(null) {
            value = path?.let { MediaCoverLoader.load(context, it, video, size) }
                ?: mini?.let { bytes -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                } }
        }
        bitmap
    }
}

internal enum class MediaOrder(val label: String) { Newest("最新优先"), Oldest("最早优先"), Largest("文件最大"), Longest("时长最长") }

/** Filters operate on loaded records only; the UI explicitly states this scope. */
internal data class MediaExploreOptions(
    val order: MediaOrder = MediaOrder.Newest,
    val fromDate: String = "",
    val toDate: String = "",
    val minDurationMinutes: String = "",
    val minSizeMb: String = "",
    val hideDownloaded: Boolean = false,
) {
    fun accepts(dateSeconds: Long, durationSeconds: Long?, bytes: Long): Boolean {
        val day = if (dateSeconds > 0) java.time.Instant.ofEpochSecond(dateSeconds).atZone(ZoneId.systemDefault()).toLocalDate() else null
        val from = runCatching { LocalDate.parse(fromDate) }.getOrNull()
        val to = runCatching { LocalDate.parse(toDate) }.getOrNull()
        return (from == null || day != null && !day.isBefore(from)) &&
            (to == null || day != null && !day.isAfter(to)) &&
            (minDurationMinutes.toLongOrNull()?.takeIf { it > 0 }?.let { (durationSeconds ?: 0) >= it * 60 } ?: true) &&
            (minSizeMb.toLongOrNull()?.takeIf { it > 0 }?.let { bytes >= it * 1024 * 1024 } ?: true)
    }
}

internal val MediaExploreOptionsSaver = listSaver<MediaExploreOptions, Any>(
    save = { listOf(it.order.name, it.fromDate, it.toDate, it.minDurationMinutes, it.minSizeMb, it.hideDownloaded) },
    restore = { MediaExploreOptions(MediaOrder.valueOf(it[0] as String), it[1] as String, it[2] as String, it[3] as String, it[4] as String, it[5] as Boolean) },
)

@Composable
internal fun MediaExploreDialog(options: MediaExploreOptions, onApply: (MediaExploreOptions) -> Unit, onDismiss: () -> Unit, onJumpDate: ((Int) -> Unit)? = null, allowHideDownloaded: Boolean = true) {
    var draft by remember { mutableStateOf(options) }
    var jumpDate by remember { mutableStateOf(LocalDate.now().toString()) }
    val jumpEpoch = runCatching {
        val value = LocalDate.parse(jumpDate).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toEpochSecond() - 1
        value.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
    }.getOrNull()
    val datesValid = listOf(draft.fromDate, draft.toDate).all { it.isBlank() || runCatching { LocalDate.parse(it) }.isSuccess }
    val rangeValid = !datesValid || draft.fromDate.isBlank() || draft.toDate.isBlank() || draft.fromDate <= draft.toDate
    val numbersValid = listOf(draft.minDurationMinutes, draft.minSizeMb).all { it.isBlank() || (it.toLongOrNull() ?: -1) in 0..1_000_000 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("筛选与排序") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("仅筛选已加载的媒体；继续加载可扩大范围。", style = MaterialTheme.typography.bodySmall)
                if (onJumpDate != null) {
                    OutlinedTextField(jumpDate, { jumpDate = it }, label = { Text("跳转日期 · YYYY-MM-DD") }, singleLine = true)
                    Text("直接定位聊天历史，从所选日期向前浏览；会清除当前关键词和筛选。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(enabled = jumpEpoch != null, onClick = {
                        onApply(MediaExploreOptions()); onJumpDate(jumpEpoch!!); onDismiss()
                    }) { Icon(Icons.Default.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("跳到此日期") }
                    HorizontalDivider()
                }
                MediaOrder.entries.forEach { order ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(draft.order == order, { draft = draft.copy(order = order) })
                        Text(order.label)
                    }
                }
                OutlinedTextField(draft.fromDate, { draft = draft.copy(fromDate = it) }, label = { Text("开始日期 · YYYY-MM-DD") }, singleLine = true)
                OutlinedTextField(draft.toDate, { draft = draft.copy(toDate = it) }, label = { Text("结束日期 · YYYY-MM-DD") }, singleLine = true)
                OutlinedTextField(draft.minDurationMinutes, { draft = draft.copy(minDurationMinutes = it.filter(Char::isDigit)) }, label = { Text("最短时长（分钟，留空不限）") }, singleLine = true)
                OutlinedTextField(draft.minSizeMb, { draft = draft.copy(minSizeMb = it.filter(Char::isDigit)) }, label = { Text("最小文件（MB，留空不限）") }, singleLine = true)
                if (allowHideDownloaded) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(draft.hideDownloaded, { draft = draft.copy(hideDownloaded = it) })
                    Text("隐藏已下载的媒体")
                }
                if (!datesValid || !rangeValid || !numbersValid) Text("请检查日期范围和输入数值", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(enabled = datesValid && rangeValid && numbersValid, onClick = { onApply(draft); onDismiss() }) { Text("应用") } },
        dismissButton = { TextButton(onClick = { onApply(MediaExploreOptions()); onDismiss() }) { Text("重置") } },
    )
}

internal data class MediaViewerEntry(val title: String, val location: String?, val thumbnail: String?, val video: Boolean, val detail: String,
    val visual: Boolean = true, val mimeType: String? = null, val identity: String = location ?: title)

/** Fullscreen, theme-aware viewer. Network/cache work starts only after explicit user action. */
@Composable
internal fun MediaViewerDialog(
    entry: MediaViewerEntry,
    onDismiss: () -> Unit,
    loadOriginal: (suspend () -> String)? = null,
    onRegenerate: (() -> Unit)? = null,
    onRelease: ((Boolean) -> Unit)? = null,
    autoPlay: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewerIdentity = entry.identity to entry.video
    var location by remember(viewerIdentity) { mutableStateOf(entry.location) }
    var loading by remember(viewerIdentity) { mutableStateOf(false) }
    var error by remember(viewerIdentity) { mutableStateOf<String?>(null) }
    var playing by remember(viewerIdentity) { mutableStateOf(autoPlay && entry.video && entry.location != null) }
    var playerBackRequest by remember(viewerIdentity) { mutableIntStateOf(0) }
    var openedExternally by remember(viewerIdentity) { mutableStateOf(false) }
    var externalOpening by remember(viewerIdentity) { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { externalOpening = false }
    fun openExternal(mimeType: String) {
        val path = location ?: return
        if (externalOpening) return
        externalOpening = true
        scope.launch {
            try {
                if (openMediaExternally(context, path, mimeType)) openedExternally = true
                // Also guard the short gap between startActivity and lifecycle pause.
                kotlinx.coroutines.delay(600)
            } finally { externalOpening = false }
        }
    }
    val latestOnRelease by rememberUpdatedState(onRelease)
    DisposableEffect(viewerIdentity) { onDispose { latestOnRelease?.invoke(openedExternally) } }
    var revision by remember { mutableIntStateOf(0) }
    var scale by remember(viewerIdentity) { mutableFloatStateOf(1f) }
    var offsetX by remember(viewerIdentity) { mutableFloatStateOf(0f) }
    var offsetY by remember(viewerIdentity) { mutableFloatStateOf(0f) }
    val bitmap by produceState<android.graphics.Bitmap?>(null, entry, location, revision, playing) {
        value = null
        val path = location ?: entry.thumbnail
        if (path != null && entry.visual && !playing) value = MediaCoverLoader.load(context, path, video = entry.video && location != null, size = 1600)
    }
    Dialog(onDismissRequest = {
        if (playing && entry.video && location != null) playerBackRequest++ else onDismiss()
    }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            if (playing && entry.video && location != null) {
                LocalVideoPlayer(
                    location = location!!,
                    title = entry.title,
                    modifier = Modifier.fillMaxSize(),
                    backRequest = playerBackRequest,
                    onClose = onDismiss,
                    onExternalPlayer = { openExternal("video/*") },
                )
            } else {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onDismiss) { Icon(Icons.Default.Close, "关闭预览") }
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (onRegenerate != null) IconButton(onClick = {
                        scope.launch {
                            location?.let { MediaCoverLoader.invalidate(context, it) }
                            onRegenerate()
                            revision++
                        }
                    }) { Icon(Icons.Default.Refresh, "重新生成封面") }
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        bitmap?.let { image -> Image(image.asImageBitmap(), entry.title, contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().pointerInput(entry) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                    offsetX = if (scale == 1f) 0f else (offsetX + pan.x).coerceIn(-size.width.toFloat(), size.width.toFloat())
                                    offsetY = if (scale == 1f) 0f else (offsetY + pan.y).coerceIn(-size.height.toFloat(), size.height.toFloat())
                                }
                            }.graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX; translationY = offsetY }) }
                        if (bitmap == null && !loading) Icon(if (entry.visual) Icons.Default.PhotoLibrary else Icons.Default.Description, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                        if (loading) CircularProgressIndicator()
                }
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.heightIn(max = 112.dp).verticalScroll(rememberScrollState())) {
                        Text(entry.title, style = MaterialTheme.typography.bodyMedium)
                        Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (location == null && loadOriginal != null) {
                        Text("预览会读取媒体并产生流量，不会加入下载列表。", style = MaterialTheme.typography.bodySmall)
                        Button(enabled = !loading, onClick = {
                            scope.launch {
                                loading = true; error = null
                                try { location = loadOriginal(); playing = entry.video }
                                catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                                catch (failure: Exception) { error = failure.message ?: "预览加载失败，请重试" }
                                finally { loading = false }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "正在准备预览…" else if (!entry.visual) "读取文件以预览" else if (entry.video) "加载视频预览" else "查看清晰原图") }
                    } else if (entry.video && location != null && !playing) Button(onClick = { playing = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("播放视频")
                    }
                    if (!entry.visual && location != null) Button(
                        enabled = !externalOpening,
                        onClick = { openExternal(entry.mimeType ?: "*/*") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (externalOpening) "正在打开…" else "使用其他应用预览") }
                }
            }
            }
        }
    }
}
