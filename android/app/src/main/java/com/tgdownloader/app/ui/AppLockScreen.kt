package com.tgdownloader.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tgdownloader.app.R
import com.tgdownloader.app.security.AppLockManager
import com.tgdownloader.app.ui.theme.AppUiStyle
import com.tgdownloader.app.ui.theme.LocalAppUiStyle

data class SecurityUiController(
    val manager: AppLockManager,
    val authenticate: (String, Boolean) -> Unit,
    val openDeviceSecurity: () -> Unit,
    val available: () -> Boolean,
)

val LocalSecurityController = staticCompositionLocalOf<SecurityUiController?> { null }

@Composable
fun AppLockScreen(
    busy: Boolean,
    message: String?,
    onUnlock: () -> Unit,
    onCredential: () -> Unit,
    onExit: () -> Unit,
    onManageSecurity: () -> Unit,
) {
    BackHandler(onBack = onExit)
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (busy) .96f else 1f, label = "lock-authentication")
    Surface(Modifier.fillMaxSize(), color = colors.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.ic_launcher_transparent), null, Modifier.size(30.dp))
                Text("TG Local", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(64.dp))
            Box(
                Modifier.size(156.dp).scale(scale).background(
                    Brush.radialGradient(listOf(colors.primary.copy(alpha = .14f), colors.background)), CircleShape,
                ), contentAlignment = Alignment.Center,
            ) {
                Surface(Modifier.size(100.dp), shape = CircleShape, color = colors.primaryContainer) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Fingerprint, "生物识别", Modifier.size(52.dp), tint = colors.primary)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("欢迎回来", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = colors.onBackground)
            Spacer(Modifier.height(12.dp))
            Text("验证身份，继续查看你的媒体", style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(36.dp))
            Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                        Text("应用已锁定", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(message ?: "使用系统指纹、人脸或锁屏密码解锁。后台下载不受影响。",
                        color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onUnlock, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.large) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Fingerprint, null, Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(if (busy) "正在验证身份…" else "验证并解锁")
                    }
                    TextButton(onClick = onCredential, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text("使用手机锁屏密码")
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
            TextButton(onClick = onManageSecurity, enabled = !busy) { Text("管理系统身份验证") }
            Text("身份验证由 Android 系统完成\nTG Local 不会读取或保存你的生物识别数据",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
fun PrivacySettingsCard() {
    val controller = LocalSecurityController.current ?: return
    val settings by controller.manager.settings.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    SettingsEntryCard(
        icon = Icons.Default.Fingerprint,
        title = "隐私与应用锁",
        subtitle = if (settings.lockEnabled) "已开启 · 系统身份验证" else "生物解锁、通知隐私与显示保护",
        onClick = { expanded = true },
    )
    if (expanded) Dialog(onDismissRequest = { expanded = false }, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
    )) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.safeDrawingPadding().fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { expanded = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                    Text("隐私与应用锁", style = MaterialTheme.typography.titleLarge)
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                        Surface(Modifier.size(88.dp), CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Fingerprint, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Text("只让你，继续查看", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.headlineMedium)
                    Text("优先使用指纹或人脸，也可使用手机锁屏密码。开启和关闭时均需验证身份。",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center)
                    PrivacyGroup {
                        PrivacySwitchRow("应用锁", "离开应用后按设定时间锁定", settings.lockEnabled) {
                            if (!controller.available()) controller.openDeviceSecurity()
                            else controller.authenticate(if (it) "enable" else "disable", false)
                        }
                        if (settings.lockEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f))
                            PrivacySwitchRow("自动唤起验证", "进入锁定页时自动使用系统验证", settings.autoBiometric) {
                                controller.manager.updateOptions(settings.copy(autoBiometric = it))
                            }
                            Text("自动锁定", style = MaterialTheme.typography.titleSmall)
                            listOf(0 to "立即", 30 to "30 秒", 60 to "1 分钟", 300 to "5 分钟").chunked(2).forEach { options ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { (seconds, label) ->
                                        FilterChip(selected = settings.lockAfterSeconds == seconds,
                                            onClick = { controller.manager.updateOptions(settings.copy(lockAfterSeconds = seconds)) },
                                            label = { Text(label) }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            OutlinedButton(onClick = { expanded = false; controller.manager.lockNow() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Lock, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("立即锁定")
                            }
                        }
                    }
                    PrivacyGroup {
                        PrivacySwitchRow("保护屏幕内容", "隐藏最近任务预览，并禁止截图与录屏", settings.hideRecents) {
                            controller.manager.updateOptions(settings.copy(hideRecents = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f))
                        PrivacySwitchRow("隐藏通知文件名", "下载通知只显示状态与进度", settings.hideNotificationNames) {
                            controller.manager.updateOptions(settings.copy(hideNotificationNames = it))
                        }
                    }
                    PrivacyGroup {
                        PrivacySwitchRow("低功耗玻璃效果", "保留胶囊布局，减少折射和图形开销", settings.lowPowerEffects) {
                            controller.manager.updateOptions(settings.copy(lowPowerEffects = it))
                        }
                    }
                    Text("应用锁保护应用内访问，不会加密已导出到系统相册或文件夹中的媒体。系统密码和生物识别均由 Android 管理。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = controller.openDeviceSecurity, modifier = Modifier.fillMaxWidth()) { Text("管理手机指纹、人脸与锁屏密码") }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

/** Standalone settings entries share the same row metrics as the grouped settings. */
@Composable
internal fun SettingsEntryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val shape = if (isMiuix) RoundedCornerShape(16.dp) else MaterialTheme.shapes.small
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isMiuix) 1f else .97f),
        border = if (isMiuix) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f),
        ),
    ) {
        SettingsRow(icon = icon, title = title, subtitle = subtitle, onClick = onClick)
    }
}

@Composable
private fun PrivacyGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun PrivacySwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
