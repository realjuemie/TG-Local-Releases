package com.tgdownloader.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tgdownloader.app.BuildConfig
import com.tgdownloader.app.R
import com.tgdownloader.app.domain.model.MembershipTier
import com.tgdownloader.app.domain.model.MembershipVerificationStatus
import com.tgdownloader.app.domain.model.TelegramAuthState
import com.tgdownloader.app.ui.theme.AppUiStyle
import com.tgdownloader.app.ui.theme.LocalAppUiStyle
import kotlinx.coroutines.launch

/** Account details are deliberately separate from the phone / verification-code form. */
@Composable
internal fun LoggedInAccountScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onVerifyMembership: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val shape = if (isMiuix) RoundedCornerShape(24.dp) else MaterialTheme.shapes.large
    val cardBorder = if (isMiuix) null else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .65f))
    val account = state.account
    val displayName = account?.displayName?.takeIf(String::isNotBlank)
        ?: (state.authState as? TelegramAuthState.LoggedIn)?.displayName?.takeIf(String::isNotBlank)
        ?: "Telegram 账号"
    val avatar = rememberCoverBitmap("account:${account?.id}", account?.localAvatarPath, size = 256)
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showLogoutConfirmation by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(88.dp),
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = .10f),
                ) {
                    if (avatar != null) {
                        Image(
                            bitmap = avatar.asImageBitmap(), contentDescription = "当前账号头像",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Image(painterResource(R.drawable.ic_launcher_transparent), null, Modifier.size(50.dp))
                        }
                    }
                }
                SelectionContainer {
                    Text(
                        displayName, style = MaterialTheme.typography.headlineLarge,
                        color = colors.onBackground, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Surface(shape = CircleShape, color = colors.tertiary.copy(alpha = .10f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = colors.tertiary, modifier = Modifier.size(16.dp))
                        Text("已登录 Telegram", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                    }
                }
            }

            Surface(Modifier.fillMaxWidth(), shape = shape, color = colors.surface, border = cardBorder) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                    AccountDetailRow(
                        label = "用户名",
                        value = account?.username?.takeIf(String::isNotBlank)?.let { "@${it.removePrefix("@")}" } ?: "未设置用户名",
                        canCopy = !account?.username.isNullOrBlank(),
                        onCopy = {
                            account?.username?.let { clipboard.setText(AnnotatedString("@${it.removePrefix("@")}")) }
                            scope.launch { snackbar.showSnackbar("用户名已复制") }
                        },
                    )
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = .55f))
                    AccountDetailRow(
                        label = "账号 ID", value = account?.id?.toString() ?: "正在获取账号资料",
                        canCopy = account != null,
                        onCopy = {
                            account?.let { clipboard.setText(AnnotatedString(it.id.toString())) }
                            scope.launch { snackbar.showSnackbar("账号 ID 已复制") }
                        },
                    )
                }
            }

            val membership = state.membership
            val checking = membership.status == MembershipVerificationStatus.Checking
            val verified = membership.status == MembershipVerificationStatus.Verified
            val premium = verified && membership.tier == MembershipTier.Premium
            val statusColor = when {
                premium -> if (colors.background.luminance() < .5f) Color(0xFFFFD16A) else Color(0xFF987000)
                verified -> colors.primary
                membership.status == MembershipVerificationStatus.Rejected || membership.status == MembershipVerificationStatus.Error -> colors.error
                else -> colors.onSurfaceVariant
            }
            val statusTitle = when {
                checking -> "正在验证资格"
                premium -> "高级会员"
                verified -> "普通会员"
                membership.status == MembershipVerificationStatus.Rejected -> "暂未获得授权"
                membership.status == MembershipVerificationStatus.Error -> "验证未完成"
                else -> "等待授权验证"
            }
            val statusDescription = when {
                checking -> "正在检查当前账号的会员资格，请稍候。"
                premium -> "已开通链接下载与群聊 / 机器人媒体下载。"
                verified -> "可使用链接下载；获得授权群 TAG 后，刷新即可更新会员资格。"
                membership.status == MembershipVerificationStatus.Error -> "请检查网络连接，然后重新验证。"
                else -> "加入授权群后，点击刷新验证当前账号。"
            }
            Surface(Modifier.fillMaxWidth(), shape = shape, color = colors.surface, border = cardBorder) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(Modifier.size(42.dp), shape = RoundedCornerShape(14.dp), color = statusColor.copy(alpha = .10f)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.VerifiedUser, null, tint = statusColor, modifier = Modifier.size(23.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("下载权限", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                            Text(statusTitle, color = statusColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        if (checking) {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        } else {
                            IconButton(onClick = onVerifyMembership, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Refresh, "刷新会员资格", tint = colors.primary)
                            }
                        }
                    }
                    Text(statusDescription, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    if (!verified && !checking) {
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri(BuildConfig.AUTHORIZED_GROUP_INVITE_LINK) }
                                .onFailure { scope.launch { snackbar.showSnackbar("暂时无法打开授权群，请稍后重试") } } },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                        ) { Text("前往授权群") }
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = if (isMiuix) RoundedCornerShape(18.dp) else MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                ) { Text("返回首页", style = MaterialTheme.typography.titleSmall) }
                TextButton(
                    onClick = { showLogoutConfirmation = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("退出当前账号")
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
    if (showLogoutConfirmation) {
        AccountLogoutConfirmation(
            onDismiss = { showLogoutConfirmation = false },
            onConfirm = { showLogoutConfirmation = false; onLogout() },
        )
    }
}

@Composable
private fun AccountDetailRow(label: String, value: String, canCopy: Boolean, onCopy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer {
                Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        if (canCopy) {
            IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.ContentCopy, "复制$label", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun AccountLogoutConfirmation(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    var confirmed by remember { mutableStateOf(false) }
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestConfirm by rememberUpdatedState(onConfirm)
    LaunchedEffect(visible.isIdle, visible.currentState, visible.targetState) {
        if (visible.isIdle && !visible.currentState && !visible.targetState) {
            if (confirmed) latestConfirm() else latestDismiss()
        }
    }
    Dialog(
        onDismissRequest = { visible.targetState = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(160)) + scaleIn(tween(220), initialScale = .94f),
            exit = fadeOut(tween(130)) + scaleOut(tween(130), targetScale = .97f),
        ) {
            Surface(
                modifier = Modifier.padding(24.dp).widthIn(max = 400.dp).fillMaxWidth(),
                shape = RoundedCornerShape(if (LocalAppUiStyle.current == AppUiStyle.Miuix) 28.dp else 24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f)),
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("退出当前账号？", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "退出后需要重新登录 Telegram 并验证授权，才能继续下载。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { confirmed = true; visible.targetState = false },
                        enabled = visible.targetState,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("退出登录") }
                    TextButton(
                        onClick = { visible.targetState = false },
                        enabled = visible.targetState,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("取消") }
                }
            }
        }
    }
}
