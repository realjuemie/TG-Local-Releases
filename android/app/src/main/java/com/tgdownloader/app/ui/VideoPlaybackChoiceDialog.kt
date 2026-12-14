package com.tgdownloader.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

private enum class PlaybackChoice { Cancel, Internal, External }

@Composable
internal fun VideoPlaybackChoiceDialog(
    title: String,
    detail: String,
    onDismiss: () -> Unit,
    onInternalPlayer: () -> Unit,
    onExternalPlayer: () -> Unit,
) {
    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    var closing by remember { mutableStateOf<PlaybackChoice?>(null) }
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestInternal by rememberUpdatedState(onInternalPlayer)
    val latestExternal by rememberUpdatedState(onExternalPlayer)
    fun finish(choice: PlaybackChoice) {
        if (closing != null) return
        closing = choice
        visibility.targetState = false
    }
    // Commit once, after exit: rapid taps cannot start two players or skip the animation.
    LaunchedEffect(visibility.isIdle, visibility.currentState, closing) {
        if (visibility.isIdle && !visibility.currentState && closing != null) {
            when (closing) {
                PlaybackChoice.Internal -> latestInternal()
                PlaybackChoice.External -> latestExternal()
                else -> latestDismiss()
            }
        }
    }
    Dialog(onDismissRequest = { finish(PlaybackChoice.Cancel) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f) }
        val scrim by animateFloatAsState(if (visibility.targetState) 0.38f else 0f, tween(180), label = "playerChoiceScrim")
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrim))
                .clickable(remember { MutableInteractionSource() }, indication = null) { finish(PlaybackChoice.Cancel) }
                .safeDrawingPadding().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visibleState = visibility,
                enter = fadeIn(tween(180)) + scaleIn(tween(240), initialScale = 0.94f) + slideInVertically(tween(240)) { it / 12 },
                exit = fadeOut(tween(140)) + scaleOut(tween(180), targetScale = 0.97f) + slideOutVertically(tween(180)) { it / 16 },
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
                        .clickable(remember { MutableInteractionSource() }, indication = null) {},
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("播放视频", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { finish(PlaybackChoice.Cancel) }) { Icon(Icons.Default.Close, "关闭播放选择") }
                        }
                        Column(Modifier.heightIn(max = 128.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium)
                            if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PlaybackOption(Icons.Default.PlayArrow, "应用内播放", "倍速、进度控制与横屏播放", true, closing == null) { finish(PlaybackChoice.Internal) }
                        PlaybackOption(Icons.AutoMirrored.Filled.OpenInNew, "系统默认播放器", "使用手机已设置的默认应用", false, closing == null) { finish(PlaybackChoice.External) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackOption(icon: ImageVector, title: String, subtitle: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(if (primary) colors.primaryContainer else colors.surfaceContainer)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(28.dp), tint = if (primary) colors.primary else colors.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (primary) colors.onPrimaryContainer else colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
