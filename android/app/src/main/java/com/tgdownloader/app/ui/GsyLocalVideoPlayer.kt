package com.tgdownloader.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.ViewCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shuyu.gsyvideoplayer.player.PlayerFactory
import com.shuyu.gsyvideoplayer.utils.GSYVideoType
import tv.danmaku.ijk.media.exo2.Exo2PlayerManager
import kotlinx.coroutines.launch

/** GSYVideoPlayer + Media3 backend, deliberately without background playback. */
@Composable
internal fun LocalVideoPlayer(location: String, title: String, modifier: Modifier = Modifier,
    onExternalPlayer: () -> Unit, onClose: () -> Unit, backRequest: Int = 0) {
    val context = LocalContext.current
    val activity = remember(context) { context.playerActivity() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val accent = MaterialTheme.colorScheme.primary.toArgb()
    var fullscreen by remember { mutableStateOf(false) }
    val landscapeMedia by produceState<Boolean?>(null, location) { value = readPlayerLandscape(context, location) }
    val hostView = LocalView.current
    val window = (hostView.parent as? DialogWindowProvider)?.window ?: activity?.window
    var speedDialog by remember { mutableStateOf(false) }
    var optionsDialog by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var fill by remember { mutableStateOf(false) }
    var fitDialog by remember { mutableStateOf(false) }
    var licenses by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val close by rememberUpdatedState(onClose)
    val external by rememberUpdatedState(onExternalPlayer)
    val orientation = remember { activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    val originalShowType = remember { GSYVideoType.getShowType() }
    val view = remember(location, context) {
        PlayerFactory.setPlayManager(Exo2PlayerManager::class.java)
        ModernGSYPlayer(context).apply {
            foregroundAllowed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            setUp(location, false, title)
        }
    }
    fun rotate() {
        view.finishGesture(false)
        fullscreen = !fullscreen
    }
    LaunchedEffect(fullscreen, landscapeMedia) {
        activity?.requestedOrientation = if (!fullscreen) orientation else when (landscapeMedia) {
            true -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            false -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            null -> orientation
        }
        view.updateFullscreen(fullscreen)
    }
    DisposableEffect(window, fullscreen) {
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val insets = window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
        val statusVisible = insets?.isVisible(WindowInsetsCompat.Type.statusBars()) ?: true
        val navigationVisible = insets?.isVisible(WindowInsetsCompat.Type.navigationBars()) ?: true
        val behavior = controller?.systemBarsBehavior
        if (fullscreen) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (fullscreen) {
                if (statusVisible) controller?.show(WindowInsetsCompat.Type.statusBars())
                if (navigationVisible) controller?.show(WindowInsetsCompat.Type.navigationBars())
                if (behavior != null) controller?.systemBarsBehavior = behavior
            }
        }
    }
    fun back() {
        when {
            speedDialog -> speedDialog = false
            optionsDialog -> optionsDialog = false
            fitDialog -> fitDialog = false
            view.locked -> view.setLocked(false)
            fullscreen -> rotate()
            else -> close()
        }
    }
    SideEffect {
        view.applyAccent(accent)
        view.onClose = { back() }
        view.onRotate = { rotate() }
        view.onSpeed = { speedDialog = true }
        view.onOptions = { optionsDialog = true }
        view.onFit = { fitDialog = true }
        view.onFailure = { error = true }
    }
    BackHandler { back() }
    LaunchedEffect(backRequest) { if (backRequest > 0) back() }
    DisposableEffect(view, lifecycle) {
        var started = false
        fun startIfReady() {
            if (!started && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                started = true
                view.startPlayLogic()
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> { view.foregroundAllowed = true; startIfReady() }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    view.foregroundAllowed = false
                    view.onVideoPause()
                }
                else -> Unit
            }
        }
        val noisy = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { view.onVideoPause() }
        }
        ContextCompat.registerReceiver(context, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        lifecycle.addObserver(observer)
        startIfReady()
        onDispose {
            lifecycle.removeObserver(observer)
            context.unregisterReceiver(noisy)
            view.disposePlayer()
            GSYVideoType.setShowType(originalShowType)
            activity?.requestedOrientation = orientation
        }
    }
    Box(modifier.background(Color.Black).safeDrawingPadding()) {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize(), onReset = null,
            update = { it.applyAccent(accent) })
    }
    if (speedDialog) AlertDialog(onDismissRequest = { speedDialog = false }, title = { Text("播放速度") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("长按画面临时倍速，松手恢复此设置。", style = MaterialTheme.typography.bodySmall)
            listOf(.5f, .75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                TextButton(onClick = { view.chooseSpeed(speed); speedDialog = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("${speed}×${if (view.chosenSpeed == speed) "  ✓" else ""}")
                }
            }
        } }, confirmButton = { TextButton(onClick = { speedDialog = false }) { Text("完成") } })
    if (optionsDialog) AlertDialog(onDismissRequest = { optionsDialog = false }, title = { Text("播放选项") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            TextButton(onClick = { muted = !muted; view.setMuted(muted); optionsDialog = false }, modifier = Modifier.fillMaxWidth()) { Text(if (muted) "取消静音" else "静音") }
            TextButton(onClick = { fitDialog = true; optionsDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("画面比例") }
            TextButton(onClick = { optionsDialog = false; view.onVideoPause(); external() }, modifier = Modifier.fillMaxWidth()) { Text("系统播放器打开") }
            TextButton(onClick = {
                optionsDialog = false
                scope.launch {
                    licenses = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        listOf("PLAYER-NOTICE.txt", "GSYVideoPlayer-LICENSE.txt").joinToString("\n\n") { file ->
                            context.assets.open("licenses/$file").bufferedReader().use { it.readText() }
                        }
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("开源播放器与许可") }
            Text("中间双击播放／暂停\n左右双击后退／快进 10 秒\n横向滑动预览进度，松手跳转\n长按临时 2×，松手恢复原速度", modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall)
        } }, confirmButton = { TextButton(onClick = { optionsDialog = false }) { Text("完成") } })
    if (fitDialog) AlertDialog(onDismissRequest = { fitDialog = false }, title = { Text("画面比例") },
        text = { Column {
            Text("自适应全屏按视频方向显示，不会将竖屏视频强制旋转。", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { fill = false; view.setFill(false); fitDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("适应屏幕 · 完整画面${if (!fill) "  ✓" else ""}") }
            TextButton(onClick = { fill = true; view.setFill(true); fitDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("铺满屏幕 · 可能裁切${if (fill) "  ✓" else ""}") }
        } }, confirmButton = { TextButton(onClick = { fitDialog = false }) { Text("完成") } })
    if (error) AlertDialog(onDismissRequest = { error = false; close() }, title = { Text("暂时无法播放") },
        text = { Text("文件可能已移动、访问权限失效，或设备不支持此视频编码。") },
        confirmButton = { TextButton(onClick = { error = false; view.startPlayLogic() }) { Text("重试") } },
        dismissButton = { TextButton(onClick = { view.onVideoPause(); external() }) { Text("系统播放器") } })
    licenses?.let { text -> AlertDialog(onDismissRequest = { licenses = null }, title = { Text("开源许可") },
        text = { Text(text, Modifier.verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodySmall) },
        confirmButton = { TextButton(onClick = { licenses = null }) { Text("关闭") } }) }
}

private tailrec fun Context.playerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext !== this) baseContext.playerActivity() else null
    else -> null
}
