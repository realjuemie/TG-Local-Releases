package com.tgdownloader.app.ui

import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Size
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.FilterList
import com.tgdownloader.app.data.MediaCoverLoader
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.core.content.FileProvider
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur as backdropBlur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.tgdownloader.app.R
import com.tgdownloader.app.BuildConfig
import com.tgdownloader.app.domain.model.AppDestination
import com.tgdownloader.app.domain.model.DownloadSource
import com.tgdownloader.app.domain.model.DownloadStatus
import com.tgdownloader.app.domain.model.DownloadTask
import com.tgdownloader.app.domain.model.MediaKind
import com.tgdownloader.app.domain.model.MembershipVerificationStatus
import com.tgdownloader.app.domain.model.MembershipTier
import com.tgdownloader.app.domain.model.TelegramUserProfile
import com.tgdownloader.app.domain.model.TelegramAuthState
import com.tgdownloader.app.domain.model.TelegramChatKind
import com.tgdownloader.app.domain.model.TelegramChatSummary
import com.tgdownloader.app.domain.model.TelegramMediaItem
import com.tgdownloader.app.ui.theme.AppAccentPreference
import com.tgdownloader.app.ui.theme.AppThemePreference
import com.tgdownloader.app.ui.theme.AppUiStyle
import com.tgdownloader.app.ui.theme.LocalAppUiStyle
import top.yukonga.miuix.kmp.basic.BasicComponent as MiuixBasicComponent
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.Locale
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

private val MainDestinations = listOf(
    AppDestination.Home,
    AppDestination.Tasks,
    AppDestination.Library,
    AppDestination.Settings,
)

private const val PrivateLinkPermissionHint = "私密链接需当前账号拥有查看权限"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TgDownloaderApp(
    initialSharedText: String?,
    themePreference: AppThemePreference,
    onThemePreferenceChange: (AppThemePreference) -> Unit,
    accentPreference: AppAccentPreference,
    onAccentPreferenceChange: (AppAccentPreference) -> Unit,
    uiStyle: AppUiStyle,
    onUiStyleChange: (AppUiStyle) -> Unit,
    appViewModel: AppViewModel = viewModel(),
    onSharedTextConsumed: () -> Unit = {},
) {
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    val loginVisible = state.destination == AppDestination.TelegramLogin
    val chatMediaVisible = state.destination == AppDestination.ChatMedia
    val detailVisible = loginVisible || chatMediaVisible
    val context = LocalContext.current
    var librarySearchVisible by remember { mutableStateOf(false) }
    var libraryQuery by remember { mutableStateOf("") }
    var libraryFocusTaskId by remember { mutableStateOf<String?>(null) }
    // Deliberately not saveable: a consumed notification must not reopen a
    // sensitive viewer after rotation or a subsequent app-lock unlock.
    var notificationViewerTaskId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.focusedLibraryTaskId) {
        state.focusedLibraryTaskId?.let { id ->
            librarySearchVisible = false
            libraryQuery = ""
            libraryFocusTaskId = id
            notificationViewerTaskId = id
            appViewModel.clearLibraryFocus()
        }
    }
    // Telegram's Android client uses a quiet, solid surface behind content.
    // Keeping this flat also improves thumbnail contrast and reduces GPU work.
    val appBackground = MaterialTheme.colorScheme.background
    // One stable source layer feeds the floating Dock.  The source stays alive
    // while pages animate underneath it, so the glass samples the real content
    // instead of blurring its own surface.
    val appBackdrop = rememberLayerBackdrop()
    val destinationState = rememberSaveableStateHolder()

    BackHandler(enabled = detailVisible) {
        if (chatMediaVisible && state.chatMedia.selectedChatId != null) {
            appViewModel.closeSelectedChatMedia()
        } else {
            appViewModel.navigate(AppDestination.Home)
        }
    }

    LaunchedEffect(initialSharedText) {
        appViewModel.consumeSharedText(initialSharedText)
        if (!initialSharedText.isNullOrBlank()) onSharedTextConsumed()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        appViewModel.onAppResumed()
    }

    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(appBackground),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(appBackdrop),
        ) {
            if (detailVisible) {
                val selectedChat = state.chatMedia.chats
                    .firstOrNull { it.id == state.chatMedia.selectedChatId }
                val detailTitle = if (loginVisible) {
                    if (state.authState is TelegramAuthState.LoggedIn) "Telegram 账号" else "登录 Telegram"
                } else selectedChat?.title ?: "选择聊天"
                val onBack = {
                    if (chatMediaVisible && state.chatMedia.selectedChatId != null) {
                        appViewModel.closeSelectedChatMedia()
                    } else {
                        appViewModel.navigate(AppDestination.Home)
                    }
                }
                if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
                    MiuixSmallTopAppBar(
                        title = detailTitle,
                        color = MaterialTheme.colorScheme.background,
                        titleColor = MaterialTheme.colorScheme.onBackground,
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回首页",
                                )
                            }
                        },
                    )
                } else CenterAlignedTopAppBar(
                    title = {
                        if (chatMediaVisible && selectedChat != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChatAvatar(
                                    chat = selectedChat,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    selectedChat.title,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Text(
                                detailTitle,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回首页",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        // Keep detail pages on the same page tone as Home.  A
                        // different scrolled surface made the task/media
                        // headers look like a separate white strip.
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            } else {
                TelegramTopBar(
                    destination = state.destination,
                    actionActive = when (state.destination) {
                        AppDestination.Tasks -> state.selectionMode
                        AppDestination.Library -> librarySearchVisible
                        else -> false
                    },
                    account = state.account,
                    onAction = {
                        when (state.destination) {
                            AppDestination.Home -> appViewModel.navigate(AppDestination.Settings)
                            AppDestination.Tasks -> {
                                appViewModel.setSelectionMode(!state.selectionMode)
                            }
                            AppDestination.Library -> {
                                if (librarySearchVisible) {
                                    librarySearchVisible = false
                                    libraryQuery = ""
                                } else {
                                    librarySearchVisible = true
                                }
                            }
                            AppDestination.Settings -> {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            }
                            AppDestination.TelegramLogin -> Unit
                            AppDestination.ChatMedia -> Unit
                        }
                    },
                )
            }
            AnimatedContent(
            targetState = state.destination,
            label = "main-navigation",
            transitionSpec = {
                val initialIndex = MainDestinations.indexOf(initialState)
                val targetIndex = MainDestinations.indexOf(targetState)
                val forward = targetIndex >= 0 &&
                    (initialIndex < 0 || targetIndex > initialIndex)
                if (forward) {
                    (slideInHorizontally(
                        animationSpec = tween(220),
                        initialOffsetX = { it },
                    ) + fadeIn(animationSpec = tween(180))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { -it / 3 },
                        ) + fadeOut(animationSpec = tween(120)))
                } else {
                    (slideInHorizontally(
                        animationSpec = tween(220),
                        initialOffsetX = { -it },
                    ) + fadeIn(animationSpec = tween(180))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { it / 3 },
                        ) + fadeOut(animationSpec = tween(120)))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            ) { destination ->
            destinationState.SaveableStateProvider(destination.name) {
            when (destination) {
                AppDestination.Home -> TelegramHomeScreen(
                    state = state,
                    onLinkChange = appViewModel::updateLink,
                    onDownload = appViewModel::enqueueCurrentLink,
                    onVerifyMembership = {
                        appViewModel.verifyMembership(
                            force = true,
                            showPromptIfRejected = true,
                        )
                    },
                    onLogin = { appViewModel.navigate(AppDestination.TelegramLogin) },
                    onOpenChatMedia = appViewModel::openChatMedia,
                )

                AppDestination.Tasks -> TelegramTasksScreen(
                    state = state,
                    onPauseAll = appViewModel::pauseAllDownloads,
                    onResumeAll = appViewModel::resumeAllDownloads,
                    onPrioritize = appViewModel::prioritizeTask,
                    onRetry = appViewModel::retry,
                    onPause = appViewModel::pause,
                    onResume = appViewModel::resume,
                    onSelectionModeChange = appViewModel::setSelectionMode,
                    onToggleSelection = appViewModel::toggleTaskSelection,
                    onSelectAll = appViewModel::selectAllTasks,
                    onRequestDelete = appViewModel::requestDeleteSelected,
                    onOpenInLibrary = { task ->
                        if (
                            task.status == DownloadStatus.Completed &&
                            !task.localFilePath.isNullOrBlank()
                        ) {
                            librarySearchVisible = false
                            libraryQuery = ""
                            libraryFocusTaskId = task.id
                            appViewModel.navigate(AppDestination.Library)
                        } else {
                            Toast.makeText(
                                context,
                                if (task.status == DownloadStatus.Completed) {
                                    "本地文件已不可用"
                                } else {
                                    "任务完成后可在媒体库中查看"
                                },
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )

                AppDestination.Library -> LibraryScreen(
                    tasks = state.tasks,
                    onRemoveMissing = appViewModel::removeMissingLibraryRecords,
                    onRelink = appViewModel::relinkLibraryItem,
                    searchVisible = librarySearchVisible,
                    searchQuery = libraryQuery,
                    onSearchQueryChange = { libraryQuery = it },
                    onDismissSearch = {
                        librarySearchVisible = false
                        libraryQuery = ""
                    },
                    onDelete = appViewModel::deleteLibraryItem,
                    focusTaskId = libraryFocusTaskId,
                    onFocusConsumed = { libraryFocusTaskId = null },
                    notificationViewerTaskId = notificationViewerTaskId,
                    onNotificationViewerConsumed = { notificationViewerTaskId = null },
                )
                AppDestination.Settings -> SettingsScreen(
                    state = state,
                    appViewModel = appViewModel,
                    uiStyle = uiStyle,
                    onUiStyleChange = onUiStyleChange,
                    themePreference = themePreference,
                    onThemePreferenceChange = onThemePreferenceChange,
                    accentPreference = accentPreference,
                    onAccentPreferenceChange = onAccentPreferenceChange,
                    onOpenLogin = { appViewModel.navigate(AppDestination.TelegramLogin) },
                    onLogout = appViewModel::logoutTelegram,
                    onVerifyMembership = {
                        appViewModel.verifyMembership(
                            force = true,
                            showPromptIfRejected = true,
                        )
                    },
                    onThumbnailAutoCleanupChange = appViewModel::setThumbnailAutoCleanupEnabled,
                    onThumbnailCacheLimitChange = appViewModel::setThumbnailCacheLimitMb,
                    onCleanupThumbnailCache = appViewModel::cleanupThumbnailCacheNow,
                )

                AppDestination.TelegramLogin -> TelegramLoginScreen(
                    state = state,
                    onInputChange = appViewModel::updateAuthInput,
                    onSubmit = appViewModel::submitAuthInput,
                    onChangePhoneNumber = appViewModel::beginChangePhoneNumber,
                    onBack = { appViewModel.navigate(AppDestination.Home) },
                    onLogout = appViewModel::logoutTelegram,
                    onVerifyMembership = { appViewModel.verifyMembership(force = true, showPromptIfRejected = true) },
                )

                AppDestination.ChatMedia -> ChatMediaPreviewScreen(
                    state = state.chatMedia,
                    tasks = state.tasks.filter { it.accountId == state.account?.id },
                    onPreview = appViewModel::previewChatMedia,
                    onReleasePreview = { item, external -> appViewModel.releasePreviewMedia(item, deferForExternalViewer = external) },
                    onVisibleMediaKeys = appViewModel::onVisibleMediaKeys,
                    onJumpDate = appViewModel::jumpChatMediaDate,
                    onRefreshCover = appViewModel::refreshChatMediaThumbnail,
                    onRedownload = { appViewModel.enqueueSelectedChatMedia(allowCompletedDuplicates = true) },
                    onFavorite = appViewModel::toggleFavoriteChat,
                    onLoadMoreChats = appViewModel::loadMoreChats,
                    onSaveChatScroll = appViewModel::saveChatScrollPosition,
                    onSaveMediaScroll = appViewModel::saveMediaScrollPosition,
                    onSetSelection = appViewModel::setSelectedChatMedia,
                    onQueryChange = appViewModel::updateChatMediaQuery,
                    onChatFilterChange = appViewModel::setChatMediaChatFilter,
                    onRefreshChats = {
                        appViewModel.loadChatMediaChats(force = true)
                        appViewModel.refreshSelectedChatMedia()
                    },
                    onSelectChat = appViewModel::selectChatMediaChat,
                    onMediaQueryChange = appViewModel::updateChatMediaMediaQuery,
                    onSearchMedia = appViewModel::searchSelectedChatMedia,
                    onFilterChange = appViewModel::setChatMediaFilter,
                    onToggleSelection = appViewModel::toggleChatMediaSelection,
                    onLoadMore = appViewModel::loadMoreChatMedia,
                    onRefreshMedia = appViewModel::refreshSelectedChatMedia,
                    onDownloadSelected = appViewModel::enqueueSelectedChatMedia,
                )

            }
            }
            }
        }
        if (!detailVisible) {
            FloatingExpressiveDock(
                selectedDestination = state.destination,
                onNavigate = appViewModel::navigate,
                backdrop = appBackdrop,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        }
    }

    if (state.showUsageNotice) {
        UsageNoticeDialog(
            dontShowAgain = state.dontShowUsageNoticeAgain,
            onDontShowAgainChange = appViewModel::setDontShowUsageNoticeAgain,
            onConfirm = appViewModel::acceptUsageNotice,
        )
    }

    if (state.showDeleteDialog) {
        DeleteTasksDialog(
            selectedCount = state.selectedTaskIds.size,
            deleteLocalFiles = state.deleteLocalFiles,
            onDeleteLocalFilesChange = appViewModel::setDeleteLocalFiles,
            onDismiss = appViewModel::dismissDeleteDialog,
            onConfirm = appViewModel::confirmDeleteSelected,
        )
    }

    if (state.showAuthorizationRequiredDialog) {
        AuthorizationRequiredDialog(
            onDismiss = appViewModel::dismissAuthorizationRequiredDialog,
        )
    }
    if (state.showPremiumRequiredDialog) {
        PremiumRequiredDialog(onDismiss = appViewModel::dismissPremiumRequiredDialog)
    }
    if (state.showMembershipTimeoutDialog) {
        MembershipVerificationTimeoutDialog(
            onDismiss = appViewModel::dismissMembershipTimeoutDialog,
        )
    }

    if (state.update.status == UpdateCheckStatus.Required) {
        ForceUpdateDialog(
            update = state.update,
            onDownload = appViewModel::downloadUpdate,
            onInstall = { path -> installUpdateApk(context, path) },
        )
    }
}

@Composable
private fun TelegramTopBar(
    destination: AppDestination,
    actionActive: Boolean,
    account: TelegramUserProfile?,
    onAction: () -> Unit,
) {
    val title = when (destination) {
        AppDestination.Home -> stringResource(R.string.app_name)
        AppDestination.Tasks -> "任务"
        AppDestination.Library -> "媒体库"
        AppDestination.Settings -> "设置"
        AppDestination.TelegramLogin -> if (account != null) "Telegram 账号" else "登录 Telegram"
        AppDestination.ChatMedia -> "群聊 / 机器人"
    }
    val actionIcon = when (destination) {
        AppDestination.Tasks -> if (actionActive) Icons.Default.Close else Icons.Default.SelectAll
        AppDestination.Library -> if (actionActive) Icons.Default.Close else Icons.Default.Search
        AppDestination.Settings -> Icons.Default.Info
        AppDestination.TelegramLogin -> Icons.Default.Info
        AppDestination.ChatMedia -> Icons.Default.Search
        AppDestination.Home -> Icons.Default.MoreVert
    }
    val hasAction = destination == AppDestination.Tasks || destination == AppDestination.Library
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixSmallTopAppBar(
            title = title,
            color = MaterialTheme.colorScheme.background,
            titleColor = MaterialTheme.colorScheme.onBackground,
            navigationIconPadding = 16.dp,
            titlePadding = 10.dp,
            navigationIcon = {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_transparent),
                    contentDescription = "TG Local",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(30.dp),
                )
            },
            actions = {
                if (hasAction) {
                    IconButton(onClick = onAction) {
                        Icon(
                            actionIcon,
                            contentDescription = "页面操作",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
        return
    }
    Surface(
        // All primary destinations share one quiet page surface.  Cards and
        // controls provide hierarchy; the app bar must not introduce a
        // second, mismatched band above Tasks or Library.
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_transparent),
                contentDescription = "TG Local",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hasAction) {
                IconButton(onClick = onAction) {
                    Icon(
                        actionIcon,
                        contentDescription = "页面操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressivePageHeader(
    destination: AppDestination,
    actionActive: Boolean,
    onAction: () -> Unit,
) {
    val (title, subtitle) = when (destination) {
        AppDestination.Home -> "Telegram\n本地下载" to null
        AppDestination.Tasks -> "任务" to "当前下载"
        AppDestination.Library -> "媒体库" to "已下载的媒体"
        AppDestination.Settings -> "Telegram\n本地下载" to null
        AppDestination.TelegramLogin -> "登录 Telegram" to null
        AppDestination.ChatMedia -> "选择聊天媒体" to "群聊 / 机器人"
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        val compactWidth = maxWidth < 360.dp
        val logoSize = if (compactWidth) 34.dp else 38.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compactWidth) 12.dp else 16.dp,
                    top = 4.dp,
                    end = if (compactWidth) 12.dp else 16.dp,
                    bottom = 4.dp,
                ),
        ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_transparent),
            contentDescription = "TG Local",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(logoSize),
        )
        Spacer(Modifier.width(if (compactWidth) 8.dp else 10.dp))
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                title,
                style = if (compactWidth) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.titleLarge
                },
            )
            subtitle?.let {
                Spacer(Modifier.height(3.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            onClick = onAction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp,
            modifier = Modifier.size(if (compactWidth) 40.dp else 44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    when (destination) {
                        AppDestination.Home -> Icons.Default.Settings
                        AppDestination.Tasks -> if (actionActive) {
                            Icons.Default.Close
                        } else {
                            Icons.Default.SelectAll
                        }
                        AppDestination.Library -> if (actionActive) {
                            Icons.Default.Close
                        } else {
                            Icons.Default.Search
                        }
                        AppDestination.Settings -> Icons.Default.Info
                        AppDestination.TelegramLogin -> Icons.Default.Info
                        AppDestination.ChatMedia -> Icons.Default.Search
                    },
                    contentDescription = when (destination) {
                        AppDestination.Home -> "打开设置"
                        AppDestination.Tasks -> if (actionActive) "退出多选" else "多选管理"
                        AppDestination.Library -> if (actionActive) "关闭搜索" else "搜索媒体库"
                        AppDestination.Settings -> "打开系统应用信息"
                        AppDestination.TelegramLogin -> "页面信息"
                        AppDestination.ChatMedia -> "搜索聊天媒体"
                    },
                    modifier = Modifier.size(if (compactWidth) 22.dp else 24.dp),
                )
                if (actionActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 7.dp, end = 6.dp)
                            .size(9.dp)
                            .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun DockBackdrop(
    modifier: Modifier = Modifier,
) {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fadeColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .blur(14.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        fadeColor.copy(alpha = 0.20f),
                        fadeColor.copy(alpha = 0.82f),
                    ),
                ),
            ),
    )
}

@Composable
private fun FloatingExpressiveDockLegacy(
    selectedDestination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val dockShape = RoundedCornerShape(28.dp)
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val accentColor = MaterialTheme.colorScheme.primary
    val animationScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val tabsBackdrop = rememberLayerBackdrop()
    val selectedBackdrop = if (glassSupported) {
        rememberCombinedBackdrop(backdrop, tabsBackdrop)
    } else {
        backdrop
    }
    val dockTint = MaterialTheme.colorScheme.surface.copy(
        alpha = if (glassSupported) {
            // Keep the backdrop readable without letting the accent color
            // bleed through the entire navigation surface.
            if (darkTheme) 0.60f else 0.66f
        } else {
            if (darkTheme) 0.88f else 0.90f
        },
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 344.dp)
                .height(56.dp),
        ) {
            val selectedIndex = MainDestinations.indexOf(selectedDestination).coerceAtLeast(0)
            val slotWidth = (maxWidth - 8.dp) / MainDestinations.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val indicatorPosition = remember {
                Animatable(selectedIndex.toFloat(), visibilityThreshold = 0.001f)
            }
            val pressProgress = remember { Animatable(0f, visibilityThreshold = 0.001f) }
            var dragging by remember { mutableStateOf(false) }

            LaunchedEffect(selectedIndex) {
                if (!dragging) {
                    indicatorPosition.animateTo(
                        selectedIndex.toFloat(),
                        spring(dampingRatio = 0.72f, stiffness = 520f),
                    )
                }
            }

            @Composable
            fun DockItems(
                accentContent: Boolean,
                interactive: Boolean,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                ) {
                    MainDestinations.forEach { destination ->
                        val selected = destination == selectedDestination
                        val tint = if (accentContent || selected) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val itemModifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .then(
                                if (interactive) {
                                    Modifier.clickable(
                                        interactionSource = remember(destination) { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            val index = MainDestinations.indexOf(destination)
                                            animationScope.launch {
                                                indicatorPosition.animateTo(
                                                    index.toFloat(),
                                                    spring(dampingRatio = 0.72f, stiffness = 520f),
                                                )
                                            }
                                            onNavigate(destination)
                                        },
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .graphicsLayer {
                                val selectedPress = if (selected) pressProgress.value else 0f
                                val itemScale = if (selected) 1f + selectedPress * 0.05f else 0.97f
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .padding(vertical = 3.dp)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = itemModifier,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(50.dp)
                                    .height(24.dp),
                            ) {
                                Icon(
                                    destination.icon(selected),
                                    contentDescription = if (interactive) destination.label else null,
                                    tint = tint,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                destination.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                color = tint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // The base panel is the only clipped node. The parent remains
            // unclipped so the pressed capsule can stretch beyond the Dock
            // edge, matching the reference interaction.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (glassSupported) {
                            Modifier.drawBackdrop(
                                backdrop = backdrop,
                                shape = { dockShape },
                                effects = {
                                    backdropBlur(6.dp.toPx())
                                },
                                highlight = { null },
                                shadow = { null },
                                onDrawSurface = { drawRect(color = dockTint) },
                            )
                        } else {
                            Modifier
                                .clip(dockShape)
                                .background(dockTint)
                                .border(
                                    width = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                                    shape = dockShape,
                                )
                        }
                    ),
            )

            if (glassSupported) {
                // Record a neutral base surface for the selected capsule. The
                // old implementation recorded accent-colored icons here,
                // which created the large blurred theme-color halo behind the
                // glass. Accent color is now drawn only by the visible icons
                // and a very small press tint.
                Box(
                    modifier = Modifier
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop),
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { dockShape },
                                effects = { backdropBlur(6.dp.toPx()) },
                                highlight = { null },
                                shadow = { null },
                                onDrawSurface = { drawRect(color = dockTint) },
                            ),
                    )
                }
            }

            val indicatorInteraction = Modifier.pointerInput(slotWidthPx, MainDestinations.size) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial,
                            )
                            val pointerId = down.id
                            val startPosition = indicatorPosition.value
                            var totalDrag = 0f
                            var didDrag = false
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                            dragging = true
                            animationScope.launch {
                                pressProgress.animateTo(
                                    1f,
                                    spring(dampingRatio = 0.62f, stiffness = 720f),
                                )
                            }

                            var released = false
                            while (!released) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || change.changedToUpIgnoreConsumed()) {
                                    released = true
                                } else {
                                    val delta = change.position.x - change.previousPosition.x
                                    totalDrag += delta
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    if (abs(totalDrag) > touchSlop) didDrag = true
                                    if (didDrag) {
                                        val dragPosition = (startPosition + totalDrag / slotWidthPx)
                                            .coerceIn(0f, (MainDestinations.size - 1).toFloat())
                                        animationScope.launch {
                                            indicatorPosition.snapTo(dragPosition)
                                        }
                                        change.consume()
                                    }
                                }
                            }

                            val velocitySlots = velocityTracker.calculateVelocity().x / slotWidthPx
                            val releasedPosition = (startPosition + totalDrag / slotWidthPx)
                                .coerceIn(0f, (MainDestinations.size - 1).toFloat())
                            val projected = if (didDrag) {
                                releasedPosition + velocitySlots * 0.10f
                            } else {
                                startPosition
                            }
                            val targetIndex = projected.roundToInt()
                                .coerceIn(0, MainDestinations.lastIndex)
                            dragging = false
                            animationScope.launch {
                                launch {
                                    indicatorPosition.animateTo(
                                        targetIndex.toFloat(),
                                        spring(dampingRatio = 0.68f, stiffness = 560f),
                                    )
                                }
                                launch {
                                    pressProgress.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.72f, stiffness = 620f),
                                    )
                                }
                            }
                            onNavigate(MainDestinations[targetIndex])
                        }
                    }
            val indicatorShape = RoundedCornerShape(25.dp)
            val indicatorGeometry = Modifier
                .padding(start = 4.dp, top = 3.dp, bottom = 3.dp)
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = indicatorPosition.value * slotWidthPx
                    scaleX = 1f + pressProgress.value * 0.13f
                    scaleY = 1f + pressProgress.value * 0.07f
                }
            // Draw the moving glass before the labels/icons so the content
            // stays crisp instead of being covered by the surface tint.
            Box(
                modifier = indicatorGeometry.then(
                        if (glassSupported) {
                            Modifier.drawBackdrop(
                                backdrop = selectedBackdrop,
                                shape = { indicatorShape },
                                effects = {
                                    backdropBlur(4.dp.toPx())
                                    lens(
                                        10.dp.toPx() * pressProgress.value,
                                        14.dp.toPx() * pressProgress.value,
                                        chromaticAberration = true,
                                    )
                                },
                                highlight = {
                                    Highlight.Default.copy(alpha = 0.08f + pressProgress.value * 0.62f)
                                },
                                shadow = { null },
                                onDrawSurface = {
                                    drawRect(
                                        color = if (darkTheme) {
                                            Color.White.copy(alpha = 0.07f + pressProgress.value * 0.04f)
                                        } else {
                                            Color.White.copy(alpha = 0.20f + pressProgress.value * 0.08f)
                                        },
                                    )
                                    if (pressProgress.value > 0f) {
                                        drawRect(
                                            color = accentColor.copy(alpha = 0.025f * pressProgress.value),
                                        )
                                    }
                                },
                            )
                        } else {
                            Modifier
                                .clip(indicatorShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f))
                        }
                    ),
            )

            // Keep the labels/icons above the moving glass. Their selected
            // tint is now primary, while the capsule itself stays neutral.
            DockItems(accentContent = false, interactive = true)

            // A transparent interaction layer sits above the icons. This
            // keeps the drag gesture active without painting over the selected
            // icon/text, and it can scale beyond the Dock without clipping.
            Box(
                modifier = indicatorGeometry.then(indicatorInteraction),
            )
        }
    }
}

/**
 * Main Dock entry point. The visual/gesture implementation intentionally
 * lives in the project-local LiquidBottomTabs component so every future
 * bottom navigation surface uses the same glass interaction.
 */
@Composable
private fun FloatingExpressiveDock(
    selectedDestination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    @Composable
    fun DockTabContent(
        destination: AppDestination,
        modifier: Modifier = Modifier,
    ) {
        // The official LiquidBottomTabs uses one neutral, identical content
        // tree for both rails. The hidden copy is tinted by ColorFilter and
        // revealed through the moving combined-backdrop lens.
        val tint = MaterialTheme.colorScheme.onSurface
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier,
        ) {
            Icon(
                destination.icon(selected = true),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                destination.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        LiquidBottomTabs(
            selectedTabIndex = {
                MainDestinations.indexOf(selectedDestination).coerceAtLeast(0)
            },
            onTabSelected = { index ->
                MainDestinations.getOrNull(index)?.let(onNavigate)
            },
            backdrop = backdrop,
            tabsCount = MainDestinations.size,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp),
        ) { selectTab ->
                MainDestinations.forEachIndexed { index, destination ->
                    LiquidBottomTab(
                        onClick = { selectTab(index) },
                        selected = destination == selectedDestination,
                    ) {
                    DockTabContent(
                        destination = destination,
                        modifier = Modifier.fillMaxSize(),
                    )
                    }
                }
            }
    }
}

@Composable
private fun TelegramHomeScreen(
    state: MainUiState,
    onLinkChange: (String) -> Unit,
    onDownload: () -> Unit,
    onVerifyMembership: () -> Unit,
    onLogin: () -> Unit,
    onOpenChatMedia: () -> Unit,
) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixHomeScreen(
            state = state,
            onLinkChange = onLinkChange,
            onDownload = onDownload,
            onVerifyMembership = onVerifyMembership,
            onLogin = onLogin,
            onOpenChatMedia = onOpenChatMedia,
        )
        return
    }
    val clipboard = LocalClipboardManager.current
    val canDownload = state.linkInput.isNotBlank() &&
        state.account != null &&
        state.membership.status != MembershipVerificationStatus.Checking
    val chatMediaEnabled = state.membership.status == MembershipVerificationStatus.Verified &&
        state.membership.tier == MembershipTier.Premium

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useScrollFallback = maxHeight < 600.dp ||
            LocalDensity.current.fontScale > 1.15f ||
            (state.linkError != null && maxHeight < 680.dp)
        val fallbackScrollState = rememberScrollState()
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (useScrollFallback) Modifier.verticalScroll(fallbackScrollState)
                    else Modifier,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = if (useScrollFallback) 88.dp else 0.dp),
        ) {
        if (state.account != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp),
            ) {
                CompactAccountSummaryCard(
                    account = state.account,
                    verificationStatus = state.membership.status,
                    onLogin = onLogin,
                    modifier = Modifier.weight(1f),
                )
                CompactAuthorizationStatusCard(
                    status = state.membership.status,
                    tier = state.membership.tier,
                    message = state.membership.message,
                    onCheck = onVerifyMembership,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            TelegramLoginRow(onClick = onLogin)
        }

        Text(
            "选择下载来源",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 2.dp, start = 2.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            // Keep the source selector independent from the optional home
            // scroll fallback. A child with only heightIn(min) can consume the
            // remaining unbounded scroll height after login and stretch its
            // selected background over the whole page.
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            TelegramSourceTab(
                label = "粘贴链接",
                icon = Icons.Default.AddLink,
                selected = true,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            TelegramSourceTab(
                label = "群聊 / 机器人",
                icon = Icons.Default.AccountCircle,
                selected = false,
                // 普通会员保持灰色提示，但入口仍需响应点击，以便展示
                // 高级会员说明弹窗；真正的权限校验仍由 openChatMedia 负责。
                available = chatMediaEnabled,
                onClick = onOpenChatMedia,
                modifier = Modifier.weight(1f),
            )
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp),
            ) {
                LinkEntryHeader(state.linkInput, onLinkChange, onDownload)
                Text(
                    "支持频道、群组中的图片、视频和文件",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = state.linkInput,
                    onValueChange = onLinkChange,
                    placeholder = {
                        Text(
                            "https://t.me/username/12345",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                        )
                    },
                    isError = state.linkError != null,
                    supportingText = state.linkError?.let { message -> { Text(message) } },
                    leadingIcon = {
                        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(19.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = { clipboard.getText()?.text?.let(onLinkChange) }) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "粘贴链接", modifier = Modifier.size(19.dp))
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        PrivateLinkPermissionHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Button(
            onClick = onDownload,
            enabled = canDownload,
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("确认下载", style = MaterialTheme.typography.labelLarge)
        }
    }
    }
}

/** Home layout made from Miuix primitives; the classic Telegram layout above is untouched. */
@Composable
private fun MiuixHomeScreen(
    state: MainUiState,
    onLinkChange: (String) -> Unit,
    onDownload: () -> Unit,
    onVerifyMembership: () -> Unit,
    onLogin: () -> Unit,
    onOpenChatMedia: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val canDownload = state.linkInput.isNotBlank() &&
        state.account != null &&
        state.membership.status != MembershipVerificationStatus.Checking
    val chatMediaEnabled = state.membership.status == MembershipVerificationStatus.Verified &&
        state.membership.tier == MembershipTier.Premium

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useScrollFallback = maxHeight < 620.dp ||
            LocalDensity.current.fontScale > 1.15f ||
            (state.linkError != null && maxHeight < 700.dp)
        val fallbackScrollState = rememberScrollState()
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (useScrollFallback) Modifier.verticalScroll(fallbackScrollState)
                    else Modifier,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = if (useScrollFallback) 88.dp else 0.dp),
        ) {
        if (state.account != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    // Keep the Miuix home information density, but retain the
                    // proven classic card layout.  The earlier 78 dp summary
                    // rows had no room for a two-line membership state.
                    .height(108.dp),
            ) {
                CompactAccountSummaryCard(
                    account = state.account,
                    verificationStatus = state.membership.status,
                    onLogin = onLogin,
                    modifier = Modifier.weight(1f),
                )
                CompactAuthorizationStatusCard(
                    status = state.membership.status,
                    tier = state.membership.tier,
                    message = state.membership.message,
                    onCheck = onVerifyMembership,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            // MiuixCard's colour is intentionally transparent in the current
            // library renderer.  This login affordance needs an actual surface
            // in dark mode, so provide the Miuix layout inside a real rounded
            // Material surface instead of leaving only floating text.
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onLogin),
            ) {
                MiuixBasicComponent(
                    title = "登录 Telegram",
                    summary = "登录后开始下载",
                    startAction = { AccountAvatar(null, compact = true) },
                    endActions = {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "登录",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }

        MiuixSmallTitle(
            text = "选择下载来源",
            textColor = MaterialTheme.colorScheme.primary,
            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MiuixSourceCard(
                label = "粘贴链接",
                icon = Icons.Default.AddLink,
                selected = true,
                available = true,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            MiuixSourceCard(
                label = "群聊 / 机器人",
                icon = Icons.Default.AccountCircle,
                selected = false,
                available = chatMediaEnabled,
                onClick = onOpenChatMedia,
                modifier = Modifier.weight(1f),
            )
        }

        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            colors = MiuixCardDefaults.defaultColors(
                color = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            LinkEntryHeader(state.linkInput, onLinkChange, onDownload)
            Spacer(Modifier.height(3.dp))
            Text(
                "支持频道、群组中的图片、视频和文件",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            MiuixCenteredTextField(
                value = state.linkInput,
                onValueChange = onLinkChange,
                placeholder = "https://t.me/username/12345",
                label = "Telegram 链接",
                isError = state.linkError != null,
                errorMessage = state.linkError,
                // A neutral grey input looked detached on the light Miuix
                // surface.  Use the selected accent's low-contrast container
                // there, while the dark theme keeps a distinct raised field.
                containerColor = if (isDark) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.AddLink,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { clipboard.getText()?.text?.let(onLinkChange) }) {
                        Icon(
                            Icons.Default.ContentPaste,
                            contentDescription = "粘贴链接",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(58.dp),
            )
            if (state.linkError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    state.linkError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(17.dp))
                    // Keep the link field, permission hint and disabled action
                    // in one accent family on light Miuix pages instead of
                    // mixing a themed field with a neutral grey bottom block.
                    .background(
                        if (isDark) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    )
                    .padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        PrivateLinkPermissionHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
                MiuixPrimaryDownloadButton(
                    onClick = onDownload,
                    enabled = canDownload,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                )
            }
        }
    }
    }
}

/**
 * Miuix' default Button is deliberately very restrained, which made a valid
 * pasted link look disabled on the home screen.  This primary action keeps the
 * same rounded/Sink interaction but makes its enabled state unmistakable.
 */
@Composable
private fun MiuixPrimaryDownloadButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val container = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        // Only the action itself is neutral while no link is available.  The
        // surrounding permission panel remains accent-coloured, as requested.
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = if (enabled) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)
    }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        color = container,
        contentColor = content,
        shape = shape,
        modifier = modifier
            .clip(shape)
            // Disabled is still an actionable affordance after the user enters
            // a link.  Keep a restrained outline instead of letting it merge
            // into the information panel behind it.
            .then(
                if (enabled) {
                    Modifier
                } else {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f),
                        shape = shape,
                    )
                },
            )
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                Icons.Default.Download,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "确认下载",
                style = MaterialTheme.typography.labelLarge,
                color = content,
            )
        }
    }
}

/**
 * Compact Miuix-style input whose editable line is measured at its intrinsic
 * height and then centred by the decoration row.  This avoids the top-aligned
 * caret produced when the upstream label-based field expands vertically.
 */
@Composable
private fun MiuixCenteredTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String = placeholder,
    isError: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
        ),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(containerColor)
            .then(
                if (isError) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error,
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            )
            .semantics {
                contentDescription = label
                errorMessage
                    ?.takeIf { isError && it.isNotBlank() }
                    ?.let { error(it) }
            },
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
            ) {
                if (leadingIcon != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(28.dp),
                    ) { leadingIcon() }
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (trailingIcon != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(contentAlignment = Alignment.Center) { trailingIcon() }
                }
            }
        },
    )
}

@Composable
private fun MiuixSourceCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    available: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val foreground = when {
        !available -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    MiuixCard(
        modifier = modifier.height(52.dp),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
        colors = MiuixCardDefaults.defaultColors(
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = false,
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = foreground,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TelegramLoginRow(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            AccountAvatar(null, compact = true)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("登录 Telegram", style = MaterialTheme.typography.titleMedium)
                Text(
                    "登录后开始下载",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "登录", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TelegramSourceTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    available: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
        contentColor = if (available) {
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        },
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize(),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun HomeScreen(
    state: MainUiState,
    onLinkChange: (String) -> Unit,
    onDownload: () -> Unit,
    onVerifyMembership: () -> Unit,
    onLogin: () -> Unit,
    onOpenChatMedia: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val canDownload = state.linkInput.isNotBlank() &&
        state.account != null &&
        state.membership.status != MembershipVerificationStatus.Checking

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 10.dp),
    ) {
        if (state.account != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TelegramAccountSummaryRow(
                    account = state.account,
                    verificationStatus = state.membership.status,
                    onLogin = onLogin,
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp),
                )
                TelegramAuthorizationSummaryRow(
                    status = state.membership.status,
                    tier = state.membership.tier,
                    message = state.membership.message,
                    onCheck = onVerifyMembership,
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp),
                )
            }
        } else {
            AccountSummaryCard(
                account = null,
                verificationStatus = state.membership.status,
                onLogin = onLogin,
                compact = true,
            )
        }

        DownloadSourceSwitch(
            chatMediaEnabled = state.membership.status == MembershipVerificationStatus.Verified &&
                state.membership.tier == MembershipTier.Premium,
            onOpenChatMedia = onOpenChatMedia,
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "粘贴 Telegram 链接",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "支持频道、群组中的图片、视频、音频和文件。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
                        )
                    }
                }
                OutlinedTextField(
                    value = state.linkInput,
                    onValueChange = onLinkChange,
                    placeholder = {
                        Text(
                            "https://t.me/username/12345",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
                        )
                    },
                    isError = state.linkError != null,
                    supportingText = state.linkError?.let { message ->
                        { Text(message) }
                    },
                    leadingIcon = {
                        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(19.dp))
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                clipboard.getText()?.text?.let(onLinkChange)
                            },
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "粘贴", modifier = Modifier.size(19.dp))
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        PrivateLinkPermissionHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        PrimaryDownloadButton(
            enabled = canDownload,
            onClick = onDownload,
        )
    }
}

@Composable
private fun TelegramAccountSummaryRow(
    account: TelegramUserProfile,
    verificationStatus: MembershipVerificationStatus,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verified = verificationStatus == MembershipVerificationStatus.Verified
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val cardShape = if (isMiuix) RoundedCornerShape(18.dp) else MaterialTheme.shapes.small
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isMiuix) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surface,
        ),
        border = if (isMiuix) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.clip(cardShape).clickable(onClick = onLogin),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            AccountAvatar(account, compact = true)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    account.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (verified) "已登录 · 已验证" else "已登录",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "账户详情",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TelegramAuthorizationSummaryRow(
    status: MembershipVerificationStatus,
    tier: MembershipTier,
    message: String?,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verified = status == MembershipVerificationStatus.Verified
    val checking = status == MembershipVerificationStatus.Checking
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val cardShape = if (isMiuix) RoundedCornerShape(18.dp) else MaterialTheme.shapes.small
    val accent = if (verified) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val tierAccent = membershipTierAccent(tier)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isMiuix) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surface,
        ),
        border = if (isMiuix) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        if (verified) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        CircleShape,
                    ),
            ) {
                Icon(
                    if (verified) Icons.Default.VerifiedUser else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (verified) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    when {
                        verified -> "授权验证成功"
                        checking -> "正在验证"
                        else -> "需要验证授权"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (verified) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (verified) {
                        if (tier == MembershipTier.Premium) "高级会员" else "普通会员"
                    } else if (checking) {
                        "请稍候…"
                    } else {
                        message ?: "点击刷新验证"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (verified) tierAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (verified) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onCheck,
                enabled = !checking,
                modifier = Modifier.size(48.dp),
            ) {
                if (checking) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "刷新验证",
                        tint = accent,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactAccountSummaryCard(
    account: TelegramUserProfile,
    verificationStatus: MembershipVerificationStatus,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusText = if (verificationStatus == MembershipVerificationStatus.Verified) {
        "已登录 · 已验证"
    } else {
        "已登录"
    }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.clickable(onClick = onLogin),
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            AccountAvatar(account, compact = true)
            Spacer(Modifier.height(4.dp))
            Text(
                account.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun membershipTierAccent(tier: MembershipTier): Color {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (tier) {
        MembershipTier.Premium -> if (darkTheme) Color(0xFFFFD166) else Color(0xFFB77900)
        MembershipTier.Standard -> if (darkTheme) Color(0xFF72B1FF) else Color(0xFF126FE5)
        MembershipTier.None -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
private fun CompactAuthorizationStatusCard(
    status: MembershipVerificationStatus,
    tier: MembershipTier,
    message: String?,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verified = status == MembershipVerificationStatus.Verified
    val checking = status == MembershipVerificationStatus.Checking
    val accent = if (verified) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val tierAccent = membershipTierAccent(tier)
    val title = when {
        verified -> "授权验证成功"
        checking -> "正在验证"
        else -> "需要验证授权"
    }
    val description = when {
        verified && tier == MembershipTier.Premium -> "高级会员"
        verified -> "普通会员"
        checking -> "请稍候…"
        else -> message ?: "点击刷新验证"
    }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (verified) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ),
        border = BorderStroke(
            1.dp,
            if (verified) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            if (verified) {
                                Brush.linearGradient(listOf(Color(0xFF45D66C), Color(0xFF0EAB45)))
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.secondary,
                                        MaterialTheme.colorScheme.secondary,
                                    ),
                                )
                            },
                            CircleShape,
                        ),
                ) {
                    Icon(
                        if (verified) Icons.Default.VerifiedUser else Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (verified) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    // Membership tiers need to be recognizable at a glance. Keep the
                    // verification card green, while the tier label itself uses a
                    // stable blue (standard) or gold (premium) accent.
                    color = if (verified) tierAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (verified) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            IconButton(
                onClick = onCheck,
                enabled = !checking,
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.TopEnd),
            ) {
                if (checking) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "重新检查授权",
                        tint = accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadSourceSwitch(
    chatMediaEnabled: Boolean,
    onOpenChatMedia: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
                Text("选择下载来源", style = MaterialTheme.typography.labelLarge)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SourceModeChip(
                    label = "粘贴链接",
                    icon = Icons.Default.AddLink,
                    selected = true,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
                SourceModeChip(
                    label = "群聊 / 机器人",
                    icon = Icons.Default.AccountCircle,
                    selected = false,
                    // Keep the chip visually disabled for standard members, but
                    // leave it tappable so the access explanation can be shown.
                    enabled = true,
                    available = chatMediaEnabled,
                    onClick = onOpenChatMedia,
                    modifier = Modifier.weight(1.35f),
                )
            }
        }
    }
}

@Composable
private fun SourceModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean = true,
    available: Boolean = enabled,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(15.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (!available) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f)
        } else if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (!available) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            } else if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

private data class ChatMediaDemoItem(
    val title: String,
    val subtitle: String,
    val sizeBytes: Long,
    val kind: MediaKind,
)

@Composable
private fun ChatMediaPreviewScreen(
    state: ChatMediaBrowserState,
    tasks: List<DownloadTask>,
    onPreview: suspend (TelegramMediaItem) -> String,
    onReleasePreview: (TelegramMediaItem, Boolean) -> Unit,
    onVisibleMediaKeys: (List<String>) -> Unit,
    onJumpDate: (Int) -> Unit,
    onRefreshCover: (TelegramMediaItem) -> Unit,
    onRedownload: () -> Unit,
    onFavorite: (Long) -> Unit,
    onLoadMoreChats: () -> Unit,
    onSaveChatScroll: (Int, Int) -> Unit,
    onSaveMediaScroll: (Int, Int) -> Unit,
    onSetSelection: (Set<String>) -> Unit,
    onQueryChange: (String) -> Unit,
    onChatFilterChange: (ChatMediaChatFilter) -> Unit,
    onRefreshChats: () -> Unit,
    onSelectChat: (Long) -> Unit,
    onMediaQueryChange: (String) -> Unit,
    onSearchMedia: () -> Unit,
    onFilterChange: (ChatMediaFilter) -> Unit,
    onToggleSelection: (TelegramMediaItem) -> Unit,
    onLoadMore: () -> Unit,
    onRefreshMedia: () -> Unit,
    onDownloadSelected: () -> Unit,
) {
    val selectedChat = state.chats.firstOrNull { it.id == state.selectedChatId }
    val browserStateHolder = rememberSaveableStateHolder()
    browserStateHolder.SaveableStateProvider(selectedChat?.id?.toString() ?: "chat-picker") {
    if (selectedChat == null) {
        ChatMediaChatPicker(
            state = state,
            onFavorite = onFavorite,
            onLoadMoreChats = onLoadMoreChats,
            onSaveScroll = onSaveChatScroll,
            onQueryChange = onQueryChange,
            onChatFilterChange = onChatFilterChange,
            onRefreshChats = onRefreshChats,
            onSelectChat = onSelectChat,
        )
    } else {
        ChatMediaBrowser(
            state = state,
            tasks = tasks,
            onPreview = onPreview,
            onReleasePreview = onReleasePreview,
            onVisibleMediaKeys = onVisibleMediaKeys,
            onJumpDate = onJumpDate,
            onRefreshCover = onRefreshCover,
            onRedownload = onRedownload,
            onSaveScroll = onSaveMediaScroll,
            onSetSelection = onSetSelection,
            chat = selectedChat,
            onMediaQueryChange = onMediaQueryChange,
            onSearchMedia = onSearchMedia,
            onFilterChange = onFilterChange,
            onToggleSelection = onToggleSelection,
            onLoadMore = onLoadMore,
            onRefreshMedia = onRefreshMedia,
            onDownloadSelected = onDownloadSelected,
        )
    }
    }
}

@Composable
private fun ChatMediaChatPicker(
    state: ChatMediaBrowserState,
    onFavorite: (Long) -> Unit,
    onLoadMoreChats: () -> Unit,
    onSaveScroll: (Int, Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onChatFilterChange: (ChatMediaChatFilter) -> Unit,
    onRefreshChats: () -> Unit,
    onSelectChat: (Long) -> Unit,
) {
    val listState = rememberLazyListState(state.chatListScrollIndex, state.chatListScrollOffset)
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> onSaveScroll(index, offset) }
    }
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 240
        }
    }
    val filteredChats = remember(
        state.chats,
        state.query,
        state.chatFilter,
        state.searchedChatIds,
        state.favoriteChatIds,
        state.recentChatIds,
        favoritesOnly,
    ) {
        val query = state.query.trim().lowercase(Locale.ROOT)
        state.chats.filter { chat ->
            val matchesType = when (state.chatFilter) {
                ChatMediaChatFilter.All -> true
                ChatMediaChatFilter.Group -> chat.kind == TelegramChatKind.Group
                ChatMediaChatFilter.Channel -> chat.kind == TelegramChatKind.Channel
                ChatMediaChatFilter.Bot -> chat.kind == TelegramChatKind.Bot
                ChatMediaChatFilter.Private -> chat.kind == TelegramChatKind.Private
            }
            (!favoritesOnly || chat.id in state.favoriteChatIds) && matchesType && (
                query.isBlank() ||
                    chat.title.lowercase(Locale.ROOT).contains(query) ||
                    chat.id in state.searchedChatIds
                )
        }.sortedWith(compareByDescending<TelegramChatSummary> { it.id in state.favoriteChatIds }
            .thenBy { state.recentChatIds.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
        item {
            if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
                MiuixCenteredTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = "搜索群聊、频道、机器人或私聊",
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = if (state.query.isNotBlank()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "清除搜索")
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            } else {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = { Text("搜索群聊、频道、机器人或私聊") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (state.query.isNotBlank()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "清除搜索")
                            }
                        }
                    } else null,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
        }
        item {
            val filters = listOf(
                    ChatMediaChatFilter.All to "全部",
                    ChatMediaChatFilter.Group to "群聊",
                    ChatMediaChatFilter.Channel to "频道",
                    ChatMediaChatFilter.Bot to "机器人",
                    ChatMediaChatFilter.Private to "私聊",
            )
            TelegramCategoryTabs(
                labels = filters.map { it.second },
                selectedIndex = filters.indexOfFirst { it.first == state.chatFilter },
                onSelect = { onChatFilterChange(filters[it].first) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp),
            ) {
                Text(
                    if (state.loadingChats) "正在同步…" else "${filteredChats.size} 个聊天",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { favoritesOnly = !favoritesOnly }) {
                    Icon(if (favoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                        if (favoritesOnly) "显示全部聊天" else "只显示收藏", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onRefreshChats, enabled = !state.loadingChats) {
                    if (state.loadingChats) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新聊天列表")
                    }
                }
            }
        }
        if (state.loadingChats && state.chats.isEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("正在读取聊天列表…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (filteredChats.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.AccountCircle,
                    title = "没有可用聊天",
                    message = state.error ?: "当前账号还没有可读取的聊天。",
                    modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
                )
            }
        } else {
            items(filteredChats, key = { it.id }) { chat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { ChatMediaChatRow(chat = chat, onClick = { onSelectChat(chat.id) }) }
                    IconButton(onClick = { onFavorite(chat.id) }) {
                        Icon(if (chat.id in state.favoriteChatIds) Icons.Default.Star else Icons.Default.StarBorder,
                            "收藏 ${chat.title}", tint = if (chat.id in state.favoriteChatIds) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (state.hasMoreChats && state.query.isBlank()) item {
            TextButton(onClick = onLoadMoreChats, enabled = !state.loadingChats, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.loadingChats) "正在加载…" else "加载更多聊天")
            }
        }
        if (state.error != null && filteredChats.isNotEmpty()) {
            item {
                Text(state.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
        }
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            ScrollToTopButton {
                coroutineScope.launch { listState.animateScrollToItem(0) }
            }
        }
    }
}

@Composable
private fun ChatAvatar(
    chat: TelegramChatSummary,
    modifier: Modifier = Modifier,
) {
    val avatarBitmap = rememberCoverBitmap(chat.id, chat.avatarLocalPath, size = 160, mini = chat.avatarMinithumbnailBytes)
    Surface(
        shape = CircleShape,
        color = if (chat.kind == TelegramChatKind.Bot) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap!!.asImageBitmap(),
                    contentDescription = "${chat.title}头像",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    when (chat.kind) {
                        TelegramChatKind.Bot -> Icons.Default.VerifiedUser
                        TelegramChatKind.Channel -> Icons.Default.Folder
                        TelegramChatKind.Group -> Icons.Default.AccountCircle
                        TelegramChatKind.Private -> Icons.Default.AccountCircle
                    },
                    contentDescription = null,
                    tint = if (chat.kind == TelegramChatKind.Bot) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatMediaChatRow(chat: TelegramChatSummary, onClick: () -> Unit) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixCard(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = false,
            onClick = onClick,
        ) {
            MiuixBasicComponent(
                title = chat.title,
                summary = when (chat.kind) {
                    TelegramChatKind.Bot -> "机器人"
                    TelegramChatKind.Channel -> "频道"
                    TelegramChatKind.Group -> "群聊"
                    TelegramChatKind.Private -> "私聊"
                } + if (chat.hasProtectedContent) " · 受保护内容" else "",
                startAction = {
                    ChatAvatar(chat = chat, modifier = Modifier.size(46.dp))
                },
                endActions = {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "打开",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            )
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            ChatAvatar(
                chat = chat,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(chat.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when (chat.kind) {
                        TelegramChatKind.Bot -> "机器人"
                        TelegramChatKind.Channel -> "频道"
                        TelegramChatKind.Group -> "群聊"
                        TelegramChatKind.Private -> "私聊"
                    } + if (chat.hasProtectedContent) " · 受保护内容" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "打开", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(modifier = Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    }
}

@Composable
private fun ChatMediaSmallTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
        )
    }
}

@Composable
private fun ChatMediaBrowser(
    state: ChatMediaBrowserState,
    tasks: List<DownloadTask>,
    onPreview: suspend (TelegramMediaItem) -> String,
    onReleasePreview: (TelegramMediaItem, Boolean) -> Unit,
    onVisibleMediaKeys: (List<String>) -> Unit,
    onJumpDate: (Int) -> Unit,
    onRefreshCover: (TelegramMediaItem) -> Unit,
    onRedownload: () -> Unit,
    onSaveScroll: (Int, Int) -> Unit,
    onSetSelection: (Set<String>) -> Unit,
    chat: TelegramChatSummary,
    onMediaQueryChange: (String) -> Unit,
    onSearchMedia: () -> Unit,
    onFilterChange: (ChatMediaFilter) -> Unit,
    onToggleSelection: (TelegramMediaItem) -> Unit,
    onLoadMore: () -> Unit,
    onRefreshMedia: () -> Unit,
    onDownloadSelected: () -> Unit,
) {
    val gridState = rememberLazyGridState(state.mediaScrollIndex, state.mediaScrollOffset)
    var options by rememberSaveable(chat.id, stateSaver = MediaExploreOptionsSaver) { mutableStateOf(MediaExploreOptions()) }
    var showOptions by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<TelegramMediaItem?>(null) }
    var rangeAnchor by remember { mutableStateOf<String?>(null) }
    var confirmRedownload by remember { mutableStateOf(false) }
    val taskByFile = remember(tasks, chat.id) { tasks.filter { it.chatId == chat.id }.groupBy { it.telegramFileId }.mapValues { (_, entries) ->
        entries.sortedWith(compareByDescending<DownloadTask> { it.status in setOf(DownloadStatus.Queued, DownloadStatus.Resolving, DownloadStatus.Downloading, DownloadStatus.Exporting) }
            .thenByDescending { it.status == DownloadStatus.Completed }.thenByDescending { it.createdAtEpochMillis }).first()
    } }
    LaunchedEffect(gridState, chat.id) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> onSaveScroll(index, offset) }
    }
    val coroutineScope = rememberCoroutineScope()
    // Keep the grid as the backdrop source and the action bar as its sibling.
    // This avoids a circular sample (the bar must never sample itself).
    val mediaBackdrop = rememberLayerBackdrop()
    val glassSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val showScrollToTop by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 240
        }
    }
    val visibleItems = remember(state.items, state.filter, options, taskByFile) {
        state.items.filter { item ->
            options.accepts(item.date.toLong(), item.durationSeconds, item.sizeBytes) &&
            (!options.hideDownloaded || taskByFile[item.fileId]?.status != DownloadStatus.Completed) && when (state.filter) {
                ChatMediaFilter.All -> true
                ChatMediaFilter.Video -> item.kind == MediaKind.Video
                ChatMediaFilter.Photo -> item.kind == MediaKind.Photo
                ChatMediaFilter.Document -> item.kind == MediaKind.Document
            }
        }.let { items -> when (options.order) {
            MediaOrder.Newest -> items.sortedByDescending { it.date }
            MediaOrder.Oldest -> items.sortedBy { it.date }
            MediaOrder.Largest -> items.sortedByDescending { it.sizeBytes }
            MediaOrder.Longest -> items.sortedByDescending { it.durationSeconds ?: 0 }
        } }
    }
    val latestVisibleItems by rememberUpdatedState(visibleItems)
    val latestBrowserState by rememberUpdatedState(state)
    LaunchedEffect(gridState, chat.id) {
        snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String } to gridState.isScrollInProgress
        }.collect { (keys, scrolling) ->
            val current = latestVisibleItems
            val visibleKeys = keys.filter { key -> current.any { it.key() == key } }
            val lastIndex = current.indexOfLast { it.key() in visibleKeys }
            val nextScreen = if (lastIndex >= 0) current.drop(lastIndex + 1).take(12).map { it.key() } else emptyList()
            onVisibleMediaKeys((visibleKeys + nextScreen).distinct())
            val browser = latestBrowserState
            if (scrolling && lastIndex >= current.size - 5 && lastIndex >= 0 && browser.hasMore && !browser.loadingMore && !browser.loadingMedia && browser.error == null) onLoadMore()
        }
    }
    if (showOptions) MediaExploreDialog(options, { options = it }, { showOptions = false }, onJumpDate = { date ->
        onJumpDate(date)
        coroutineScope.launch { gridState.scrollToItem(0) }
    })
    previewItem?.let { selectedItem ->
        val item = state.items.firstOrNull { it.key() == selectedItem.key() } ?: selectedItem
        MediaViewerDialog(
            entry = MediaViewerEntry(item.fileName, taskByFile[item.fileId]?.localFilePath ?: item.cachedLocalPath, item.thumbnailLocalPath, item.kind == MediaKind.Video,
                "${formatBytes(item.sizeBytes)}${item.caption?.let { " · $it" }.orEmpty()}", visual = item.kind == MediaKind.Photo || item.kind == MediaKind.Video, mimeType = item.mimeType, identity = item.key()),
            onDismiss = { previewItem = null },
            loadOriginal = { onPreview(item) },
            onRegenerate = { onRefreshCover(item) },
            onRelease = { external -> onReleasePreview(item, external) },
        )
    }
    val selectedItems = state.items.filter { it.key() in state.selectedItemKeys }
    val selectedBytes = selectedItems.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    if (confirmRedownload) AlertDialog(
        onDismissRequest = { confirmRedownload = false },
        title = { Text("部分媒体已下载") },
        text = { Text("可以跳过已有媒体，也可以重新下载并保存一份。正在下载中的重复项仍会跳过。") },
        confirmButton = { TextButton(onClick = { confirmRedownload = false; onDownloadSelected() }) { Text("跳过已下载") } },
        dismissButton = { TextButton(onClick = { confirmRedownload = false; onRedownload() }) { Text("重新下载") } },
    )
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            // Two columns keep filenames and sizes readable; media details are
            // intentionally not hidden behind a Telegram-like dense grid.
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 106.dp),
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(mediaBackdrop),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "点击封面预览 · 勾选下载 · 长按两项选择范围",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onRefreshMedia,
                            enabled = !state.loadingMedia && !state.loadingMore,
                        ) {
                            if (state.loadingMedia) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "刷新媒体")
                            }
                        }
                    }
                    val mediaSearchTrailing: @Composable () -> Unit = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.mediaQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    onMediaQueryChange("")
                                    onSearchMedia()
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "清除搜索")
                                }
                            }
                            IconButton(
                                onClick = onSearchMedia,
                                enabled = !state.loadingMedia && !state.loadingMore,
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "搜索消息")
                            }
                        }
                    }
                    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
                        MiuixCenteredTextField(
                            value = state.mediaQuery,
                            onValueChange = onMediaQueryChange,
                            placeholder = "搜索消息或媒体描述",
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = mediaSearchTrailing,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearchMedia() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(
                            value = state.mediaQuery,
                            onValueChange = onMediaQueryChange,
                            singleLine = true,
                            placeholder = {
                                Text(
                                    "搜索消息或媒体描述",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.44f),
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = mediaSearchTrailing,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearchMedia() }),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val filters = listOf(
                            ChatMediaFilter.All to "全部",
                            ChatMediaFilter.Video to "视频",
                            ChatMediaFilter.Photo to "图片",
                            ChatMediaFilter.Document to "文件",
                    )
                    TelegramCategoryTabs(
                        labels = filters.map { it.second },
                        selectedIndex = filters.indexOfFirst { it.first == state.filter },
                        onSelect = { onFilterChange(filters[it].first) },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("显示 ${visibleItems.size} / ${state.items.size} 项", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.weight(1f))
                        Text("已选 ${state.selectedItemKeys.size} 项", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { showOptions = true }) { Icon(Icons.Default.FilterList, "筛选与排序") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { onSetSelection(state.selectedItemKeys + visibleItems.map { it.key() }) }) { Text("选择已显示") }
                        TextButton(onClick = { val keys = visibleItems.map { it.key() }.toSet(); onSetSelection((state.selectedItemKeys - keys) + (keys - state.selectedItemKeys)) }) { Text("反选") }
                        TextButton(onClick = { onSetSelection(emptySet()) }) { Text("清空 ${state.selectedItemKeys.size}") }
                    }
                }
            }
            if (state.loadingMedia && state.items.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在读取媒体…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (visibleItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        icon = Icons.Default.PhotoLibrary,
                        title = "没有此类媒体",
                        message = state.error ?: "${chat.title} 暂时没有可显示的内容",
                        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    )
                }
            } else {
                items(visibleItems, key = { it.key() }) { item ->
                    ChatMediaGridItem(
                        item = item,
                        checked = item.key() in state.selectedItemKeys,
                        onClick = { onToggleSelection(item) },
                        onPreview = { previewItem = item },
                        downloadStatus = taskByFile[item.fileId]?.status,
                        onLongClick = {
                            val start = visibleItems.indexOfFirst { it.key() == rangeAnchor }
                            val end = visibleItems.indexOf(item)
                            if (start >= 0) {
                                onSetSelection(state.selectedItemKeys + visibleItems.subList(minOf(start, end), maxOf(start, end) + 1).map { it.key() })
                                rangeAnchor = null
                            } else {
                                rangeAnchor = item.key()
                                onSetSelection(state.selectedItemKeys + item.key())
                            }
                        },
                    )
                }
            }
            if (state.error != null && visibleItems.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(state.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
            }
            if (state.hasMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OutlinedButton(onClick = onLoadMore, enabled = !state.loadingMore, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        if (state.loadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (state.loadingMore) "正在加载…" else if (state.error != null) "加载失败，点击重试" else "加载下一页")
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 82.dp),
        ) {
            ScrollToTopButton {
                coroutineScope.launch { gridState.animateScrollToItem(0) }
            }
        }
        // Match the main dock treatment: only the content underneath the capsule
        // fades into a light bottom blur. The capsule itself has no extra halo,
        // coloured blur block, thick shadow or decorative border.
        DockBackdrop(
            modifier = Modifier
                .align(Alignment.BottomCenter)
        )
        val actionShape = RoundedCornerShape(22.dp)
        val actionTint = if (state.selectedItemKeys.isNotEmpty()) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (glassSupported) 0.82f else 0.94f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = if (glassSupported) 0.58f else 0.94f)
        }
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .fillMaxWidth()
                .height(50.dp)
                .drawBackdrop(
                    backdrop = mediaBackdrop,
                    shape = { actionShape },
                    effects = {
                        if (glassSupported) backdropBlur(10f)
                    },
                    highlight = { null },
                    shadow = { null },
                    onDrawSurface = {
                        drawRect(color = actionTint)
                    },
                )
                .clip(actionShape)
                .clickable(enabled = state.selectedItemKeys.isNotEmpty(), onClick = {
                    if (selectedItems.any { taskByFile[it.fileId]?.status == DownloadStatus.Completed }) confirmRedownload = true else onDownloadSelected()
                }),
        ) {
            Icon(
                Icons.Default.Download,
                contentDescription = null,
                tint = if (state.selectedItemKeys.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                if (state.selectedItemKeys.isEmpty()) "选择媒体后下载" else "下载 ${state.selectedItemKeys.size} 项 · ${formatBytes(selectedBytes)}",
                style = MaterialTheme.typography.titleMedium,
                color = if (state.selectedItemKeys.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ScrollToTopButton(
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.primary,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.ArrowUpward,
                contentDescription = "回到顶部",
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMediaGridItem(
    item: TelegramMediaItem,
    checked: Boolean,
    onClick: () -> Unit,
    onPreview: () -> Unit,
    onLongClick: () -> Unit,
    downloadStatus: DownloadStatus?,
) {
    val canSelect = item.fileId > 0
    Card(
        modifier = Modifier.combinedClickable(onClick = onPreview, onLongClick = onLongClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
        border = when {
            checked -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            LocalAppUiStyle.current == AppUiStyle.Miuix -> null
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Box {
                ChatMediaItemPreview(item = item, modifier = Modifier.fillMaxWidth().aspectRatio(1.32f))
                if (item.kind == MediaKind.Video) {
                    VideoDurationBadge(
                        identity = "${item.chatId}:${item.messageId}:${item.fileId}",
                        durationSeconds = item.durationSeconds,
                        localPath = item.cachedLocalPath,
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                    )
                }
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onClick() },
                    enabled = canSelect,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
                if (downloadStatus != null && downloadStatus != DownloadStatus.Cancelled && downloadStatus != DownloadStatus.Failed) {
                    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .94f), shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                        Text(if (downloadStatus == DownloadStatus.Completed) "已下载" else "在队列中", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp))
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(item.fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text(
                    "${item.kind.label()} · ${formatBytes(item.sizeBytes)}" + if (!item.canBeSaved) " · 播放缓存" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!item.canBeSaved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ChatMediaItemPreview(
    item: TelegramMediaItem,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberCoverBitmap(item.thumbnailIdentity(), item.thumbnailLocalPath, mini = item.minithumbnailBytes)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(item.kind.previewGradient())),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = item.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (item.kind == MediaKind.Video) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.46f),
                    modifier = Modifier.size(27.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        } else {
            Icon(
                item.kind.icon(),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(25.dp),
            )
        }
    }
}

@Composable
private fun ChatMediaDemoPreviewScreen() {
    val demoItems = remember {
        listOf(
            ChatMediaDemoItem(
                title = "2023年闹獸場最新資源.mp4",
                subtitle = "视频 · 视频资源群 · 今天 21:18",
                sizeBytes = 59_600_000L,
                kind = MediaKind.Video,
            ),
            ChatMediaDemoItem(
                title = "001_分享视频.mp4",
                subtitle = "视频 · @media_bot · 昨天 18:42",
                sizeBytes = 103_600_000L,
                kind = MediaKind.Video,
            ),
            ChatMediaDemoItem(
                title = "频道说明与使用教程.pdf",
                subtitle = "文件 · 视频资源群 · 8月10日",
                sizeBytes = 51_400_000L,
                kind = MediaKind.Document,
            ),
        )
    }
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("视频") }
    var selectedIds by remember { mutableStateOf(setOf(0, 1)) }
    val selectedCount = selectedIds.size
    val selectedBytes = demoItems
        .filterIndexed { index, _ -> selectedIds.contains(index) }
        .sumOf { it.sizeBytes }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(13.dp),
        contentPadding = PaddingValues(start = 22.dp, top = 10.dp, end = 22.dp, bottom = 28.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("从聊天中选择媒体", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "演示页面 · 下一步接入 Telegram 聊天历史",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("搜索群聊、频道或机器人") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "清除搜索")
                        }
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(33.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("视频资源群", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "机器人 @media_bot · 可读取历史消息",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "切换聊天",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("媒体类型", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf("视频", "图片", "文件").forEach { label ->
                        SourceModeChip(
                            label = label,
                            icon = when (label) {
                                "图片" -> Icons.Default.Image
                                "文件" -> Icons.Default.Description
                                else -> Icons.Default.PlayArrow
                            },
                            selected = selectedFilter == label,
                            onClick = { selectedFilter = label },
                            modifier = Modifier.width(98.dp),
                        )
                    }
                }
            }
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("最近媒体", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "已选 $selectedCount 项",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    demoItems.forEachIndexed { index, item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 74.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Brush.linearGradient(item.kind.previewGradient())),
                            ) {
                                Icon(
                                    item.kind.icon(),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(27.dp),
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${item.subtitle} · ${formatBytes(item.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Checkbox(
                                checked = selectedIds.contains(index),
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) {
                                        selectedIds + index
                                    } else {
                                        selectedIds - index
                                    }
                                },
                            )
                        }
                        if (index < demoItems.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        }
                    }
                }
            }
        }
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "仅显示当前账号可以保存的内容，受保护媒体不会进入下载队列。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selectedCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    )
                    .clickable(enabled = selectedCount > 0) { },
            ) {
                Icon(
                    Icons.Default.Download,
                    contentDescription = null,
                    tint = if (selectedCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(23.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    "下载已选 $selectedCount 项 · ${formatBytes(selectedBytes)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selectedCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PrimaryDownloadButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val buttonShape = RoundedCornerShape(10.dp)
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(buttonShape)
            .background(
                if (enabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Icon(
            Icons.Default.Download,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(23.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            "确认下载",
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AuthorizationStatusCard(
    status: MembershipVerificationStatus,
    message: String?,
    onCheck: () -> Unit,
) {
    val verified = status == MembershipVerificationStatus.Verified
    val checking = status == MembershipVerificationStatus.Checking
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (verified) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ),
        border = BorderStroke(
            1.dp,
            if (verified) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (verified) {
                            Brush.linearGradient(
                                listOf(Color(0xFF45D66C), Color(0xFF0EAB45)),
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.secondary,
                                ),
                            )
                        },
                        CircleShape,
                    ),
            ) {
                Icon(
                    if (verified) Icons.Default.VerifiedUser else Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    when {
                        verified -> "授权验证成功"
                        checking -> "正在验证"
                        else -> "需要验证授权"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (verified) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    when {
                        checking -> "请稍候…"
                        message != null -> message
                        verified -> "当前账号已授权。"
                        else -> "点击刷新验证。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true,
                    overflow = TextOverflow.Visible,
                )
            }
            IconButton(
                onClick = onCheck,
                enabled = !checking,
            ) {
                if (checking) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "重新检查授权",
                        tint = if (verified) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountSummaryCard(
    account: TelegramUserProfile?,
    verificationStatus: MembershipVerificationStatus,
    onLogin: () -> Unit,
    compact: Boolean = false,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.height(82.dp) else Modifier)
            .clickable(onClick = onLogin),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 16.dp else 18.dp,
                    vertical = if (compact) 10.dp else 16.dp,
                ),
        ) {
            AccountAvatar(account, compact = compact)
            Spacer(Modifier.width(if (compact) 12.dp else 16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    account?.displayName ?: "尚未登录 Telegram",
                    style = if (compact) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 8.dp else 9.dp)
                            .background(
                                if (account != null) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                CircleShape,
                            ),
                    )
                    Spacer(Modifier.width(if (compact) 7.dp else 8.dp))
                    Text(
                        if (account != null) {
                            if (verificationStatus == MembershipVerificationStatus.Verified) {
                                "已登录 · 已验证"
                            } else {
                                "已登录"
                            }
                        } else {
                            "点击完成 Telegram 登录"
                        },
                        style = if (compact) {
                            MaterialTheme.typography.bodyMedium
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (compact) 22.dp else 30.dp),
            )
        }
    }
}

@Composable
private fun AccountAvatar(
    account: TelegramUserProfile?,
    compact: Boolean = false,
) {
    val avatar = rememberCoverBitmap(account?.id, account?.localAvatarPath, size = 192)?.asImageBitmap()
    val initials = account?.displayName
        .orEmpty()
        .trim()
        .take(2)
        .ifEmpty { "TG" }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(if (compact) 42.dp else 64.dp)
            .then(
                if (account == null) {
                    Modifier
                } else {
                    Modifier.background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary,
                            ),
                        ),
                        CircleShape,
                    )
                },
            ),
    ) {
        if (account == null) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_transparent),
                contentDescription = "TG Local",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
        } else if (avatar != null) {
            Image(
                bitmap = avatar,
                contentDescription = "${account.displayName}的头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Text(
                initials,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private enum class TaskFilter(val label: String) {
    All("全部"),
    Active("进行中"),
    Completed("已完成"),
    Failed("失败"),
}

@Composable
private fun TaskFilterBar(
    selected: TaskFilter,
    onSelect: (TaskFilter) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        TaskFilter.entries.forEach { item ->
            val isSelected = item == selected
            Surface(
                onClick = { onSelect(item) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                border = if (isSelected) {
                    null
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TelegramTasksScreen(
    state: MainUiState,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onPrioritize: (String) -> Unit,
    onRetry: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onSelectionModeChange: (Boolean) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: (Set<String>) -> Unit,
    onRequestDelete: () -> Unit,
    onOpenInLibrary: (DownloadTask) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(TaskFilter.All) }
    var showPriority by remember { mutableStateOf(false) }
    if (showPriority) AlertDialog(
        onDismissRequest = { showPriority = false },
        title = { Text("优先下载") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            val queued = state.tasks.filter { it.status == DownloadStatus.Queued || it.status == DownloadStatus.Paused }
            if (queued.isEmpty()) Text("暂无等待中的任务")
            queued.forEach { task -> TextButton(onClick = { onPrioritize(task.id); showPriority = false }) { Text(task.title) } }
        } },
        confirmButton = { TextButton(onClick = { showPriority = false }) { Text("关闭") } },
    )
    BackHandler(enabled = state.selectionMode) {
        onSelectionModeChange(false)
    }
    val visibleTasks = state.tasks.filter { task ->
        if (task.hiddenFromTaskList) return@filter false
        when (filter) {
            TaskFilter.All -> true
            TaskFilter.Active -> task.status in setOf(
                DownloadStatus.Resolving,
                DownloadStatus.Queued,
                DownloadStatus.Downloading,
                DownloadStatus.Paused,
                DownloadStatus.Exporting,
            )
            TaskFilter.Completed -> task.status == DownloadStatus.Completed
            TaskFilter.Failed -> task.status == DownloadStatus.Failed
        }
    }
    val zoneId = remember { ZoneId.systemDefault() }
    val groupedTasks = visibleTasks
        .sortedByDescending(DownloadTask::createdAtEpochMillis)
        .groupBy { task ->
            Instant.ofEpochMilli(task.createdAtEpochMillis)
                .atZone(zoneId)
                .toLocalDate()
        }
    LazyColumn(
        contentPadding = PaddingValues(top = 0.dp, bottom = 124.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            TelegramTaskTabs(selected = filter, onSelect = { filter = it })
        }
        if (state.tasks.any { !it.hiddenFromTaskList && it.status != DownloadStatus.Completed }) item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onPauseAll) { Icon(Icons.Default.Pause, null, Modifier.size(16.dp)); Text("全部暂停") }
                TextButton(onClick = onResumeAll) { Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp)); Text("全部继续") }
                IconButton(onClick = { showPriority = true }) { Icon(Icons.Default.ArrowUpward, "调整优先下载") }
            }
        }
        if (state.selectionMode) {
            item {
                Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text("已选择 ${state.selectedTaskIds.size} 项", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onSelectAll(visibleTasks.map { it.id }.toSet()) }) {
                        Icon(Icons.Default.SelectAll, contentDescription = "全选")
                    }
                    IconButton(onClick = onRequestDelete, enabled = state.selectedTaskIds.isNotEmpty()) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = { onSelectionModeChange(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "退出选择")
                    }
                }
            }
        }
        if (visibleTasks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Download,
                    title = "暂无下载任务",
                    message = "从首页粘贴 Telegram 链接即可开始下载。",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 260.dp),
                )
            }
        } else {
            groupedTasks.forEach { (date, tasksForDate) ->
                item(key = "date:$date") {
                    TaskDateHeader(
                        date = date,
                        taskCount = tasksForDate.size,
                    )
                }
                items(tasksForDate, key = { "task:${it.id}" }) { task ->
                    TelegramTaskRow(
                        task = task,
                        selectionMode = state.selectionMode,
                        selected = task.id in state.selectedTaskIds,
                        onToggleSelection = { onToggleSelection(task.id) },
                        onEnterSelection = {
                            if (!state.selectionMode) onSelectionModeChange(true)
                            if (task.id !in state.selectedTaskIds) {
                                onToggleSelection(task.id)
                            }
                        },
                        onOpen = { onOpenInLibrary(task) },
                        onRetry = { onRetry(task.id) },
                        onPause = { onPause(task.id) },
                        onResume = { onResume(task.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskDateHeader(
    date: LocalDate,
    taskCount: Int,
) {
    val today = remember { LocalDate.now() }
    val label = when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> {
            val pattern = if (date.year == today.year) "M月d日 EEEE" else "yyyy年M月d日"
            date.format(DateTimeFormatter.ofPattern(pattern, Locale.SIMPLIFIED_CHINESE))
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 4.dp),
    ) {
        Text(
            "$label · $taskCount",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.62f),
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f),
        )
    }
}

@Composable
private fun TelegramTaskTabs(selected: TaskFilter, onSelect: (TaskFilter) -> Unit) {
    val labels = mapOf(
        TaskFilter.All to "全部",
        TaskFilter.Active to "进行中",
        TaskFilter.Completed to "已完成",
        TaskFilter.Failed to "失败",
    )
    TelegramCategoryTabs(
        labels = TaskFilter.entries.map(labels::getValue),
        selectedIndex = TaskFilter.entries.indexOf(selected),
        onSelect = { onSelect(TaskFilter.entries[it]) },
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/** Telegram-style folder/status tabs: one soft selected capsule glides between slots. */
@Composable
private fun TelegramCategoryTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (labels.isEmpty()) return
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)
        val indicatorProgress by animateFloatAsState(
            targetValue = safeIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
            label = "miuix-category-tab-indicator",
        )
        val outerShape = RoundedCornerShape(14.dp)
        val indicatorColor = MaterialTheme.colorScheme.primary.copy(
            alpha = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) 0.18f else 0.11f,
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .height(48.dp)
                .clip(outerShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val slotWidth = size.width / labels.size
                val inset = 3.dp.toPx()
                val indicatorHeight = size.height - inset * 2f
                drawRoundRect(
                    color = indicatorColor,
                    topLeft = Offset(slotWidth * indicatorProgress + inset, inset),
                    size = GeometrySize(
                        width = (slotWidth - inset * 2f).coerceAtLeast(0f),
                        height = indicatorHeight.coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius(11.dp.toPx()),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = index == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(180),
                        label = "miuix-category-tab-color",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .selectable(
                                selected = selected,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = if (labels.size >= 5) 2.dp else 6.dp),
                    ) {
                        FittedCategoryLabel(label, textColor, selected)
                    }
                }
            }
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)
        val indicatorProgress by animateFloatAsState(
            targetValue = safeIndex.toFloat(),
            animationSpec = tween(260),
            label = "category-tab-indicator",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            val indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val slotWidthPx = size.width / labels.size
                val inset = 2.dp.toPx()
                val indicatorHeight = size.height - inset * 2
                drawRoundRect(
                    color = indicatorColor,
                    topLeft = Offset(
                        x = slotWidthPx * indicatorProgress + inset,
                        y = inset,
                    ),
                    size = GeometrySize(
                        width = (slotWidthPx - inset * 2).coerceAtLeast(0f),
                        height = indicatorHeight.coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius(indicatorHeight / 2f),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = index == safeIndex
                    val color by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(220),
                        label = "category-tab-color",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            ),
                    ) {
                        FittedCategoryLabel(label, color, selected)
                    }
                }
            }
        }
    }
}

@Composable
private fun FittedCategoryLabel(label: String, color: Color, selected: Boolean) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val fitted = ((maxWidth.value - 4f) / label.length.coerceAtLeast(1) / density.fontScale).coerceIn(8f, 14f)
        Text(label, color = color, fontSize = fitted.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1, softWrap = false)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TelegramTaskRow(
    task: DownloadTask,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelection: () -> Unit,
    onEnterSelection: () -> Unit,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val rowShape = RoundedCornerShape(if (isMiuix) 16.dp else 0.dp)
    val progress = task.progress.coerceIn(0f, 1f)
    val kindText = when (task.kind) {
        MediaKind.Photo -> "图片"
        MediaKind.Video -> "视频"
        MediaKind.Document -> "文件"
        MediaKind.Album -> "相册"
        MediaKind.Text -> "文本"
    }
    Column(
        modifier = Modifier
            .then(
                if (isMiuix) Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                else Modifier,
            )
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                else if (isMiuix) MaterialTheme.colorScheme.surfaceContainer
                else Color.Transparent,
            )
            .combinedClickable(
                onClick = {
                    if (selectionMode) onToggleSelection() else onOpen()
                },
                onLongClick = onEnterSelection,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onToggleSelection() })
                Spacer(Modifier.width(2.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
            ) {
                Icon(task.kind.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "$kindText · ${formatBytes(task.totalBytes)} · ${telegramTaskStatus(task.status)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (task.status == DownloadStatus.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!selectionMode) {
                when (task.status) {
                    DownloadStatus.Failed -> IconButton(onClick = onRetry) { Icon(Icons.Default.Refresh, contentDescription = "重试") }
                    DownloadStatus.Paused -> IconButton(onClick = onResume) { Icon(Icons.Default.PlayArrow, contentDescription = "继续") }
                    DownloadStatus.Resolving,
                    DownloadStatus.Queued,
                    DownloadStatus.Downloading,
                    DownloadStatus.Exporting -> IconButton(onClick = onPause) { Icon(Icons.Default.Pause, contentDescription = "暂停") }
                    else -> Unit
                }
            }
        }
        if (task.status != DownloadStatus.Completed && task.status != DownloadStatus.Failed) {
            Spacer(Modifier.height(8.dp))
            AdaptiveLinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (task.totalBytes > 0) "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
                    else telegramTaskStatus(task.status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (task.speedBytesPerSecond > 0) "${formatBytes(task.speedBytesPerSecond)}/s" else "--/s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        if (!isMiuix) {
            HorizontalDivider(
                modifier = Modifier.padding(top = 10.dp, start = 60.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun AdaptiveLinearProgressIndicator(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixLinearProgressIndicator(
            progress = progress,
            height = 6.dp,
            modifier = modifier,
        )
    } else if (progress != null) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = modifier.height(4.dp).clip(CircleShape),
        )
    } else {
        LinearProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = modifier.height(4.dp).clip(CircleShape),
        )
    }
}

private fun telegramTaskStatus(status: DownloadStatus): String = when (status) {
    DownloadStatus.Resolving -> "解析中"
    DownloadStatus.Queued -> "等待中"
    DownloadStatus.Downloading -> "下载中"
    DownloadStatus.Paused -> "已暂停"
    DownloadStatus.Exporting -> "保存中"
    DownloadStatus.Completed -> "已完成"
    DownloadStatus.Failed -> "失败"
    DownloadStatus.Cancelled -> "已取消"
}

@Composable
private fun TasksScreen(
    state: MainUiState,
    onRetry: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onSelectionModeChange: (Boolean) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: (Set<String>) -> Unit,
    onRequestDelete: () -> Unit,
) {
    var filter by remember { mutableStateOf(TaskFilter.All) }
    val visibleTasks = state.tasks.filter { task ->
        if (task.hiddenFromTaskList) return@filter false
        when (filter) {
            TaskFilter.All -> true
            TaskFilter.Active -> task.status in setOf(
                DownloadStatus.Resolving,
                DownloadStatus.Queued,
                DownloadStatus.Downloading,
                DownloadStatus.Paused,
                DownloadStatus.Exporting,
            )

            TaskFilter.Completed -> task.status == DownloadStatus.Completed
            TaskFilter.Failed -> task.status == DownloadStatus.Failed
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 6.dp,
            end = 16.dp,
            bottom = 132.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            TaskFilterBar(
                selected = filter,
                onSelect = { filter = it },
            )
        }
        if (state.selectionMode) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "已选择 ${state.selectedTaskIds.size} 项",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onSelectAll(visibleTasks.map { it.id }.toSet()) },
                    ) {
                        Icon(Icons.Default.SelectAll, contentDescription = "全选当前列表")
                    }
                    IconButton(
                        onClick = onRequestDelete,
                        enabled = state.selectedTaskIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除所选任务",
                            tint = if (state.selectedTaskIds.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                        )
                    }
                    IconButton(onClick = { onSelectionModeChange(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "退出选择")
                    }
                }
            }
        }
        if (visibleTasks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Download,
                    title = "这里还没有任务",
                    message = "返回首页粘贴 Telegram 消息链接即可开始。",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp),
                )
            }
        } else {
            items(visibleTasks, key = { it.id }) { task ->
                DownloadTaskCard(
                    task = task,
                    onRetry = { onRetry(task.id) },
                    onPause = { onPause(task.id) },
                    onResume = { onResume(task.id) },
                    selectionMode = state.selectionMode,
                    selected = task.id in state.selectedTaskIds,
                    onToggleSelection = { onToggleSelection(task.id) },
                )
            }
        }
        item {
            Text(
                "下载速度取决于你的本地网络环境；如果账号拥有 Telegram Premium，下载速度通常会更快。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (visibleTasks.isEmpty()) TextAlign.Center else TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTask,
    onRetry: () -> Unit,
    onPause: () -> Unit = {},
    onResume: () -> Unit = {},
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelection: () -> Unit = {},
) {
    val progress = task.progress.coerceIn(0f, 1f)
    val percent = (progress * 100).toInt()
    Card(
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.then(
            if (selectionMode) {
                Modifier.clickable(onClick = onToggleSelection)
            } else {
                Modifier
            },
        ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelection() },
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            Brush.linearGradient(task.kind.previewGradient()),
                            RoundedCornerShape(10.dp),
                        ),
                ) {
                    Icon(
                        task.kind.icon(),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(29.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleSmall,
                        softWrap = true,
                        overflow = TextOverflow.Visible,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${task.kind.label()} · ${formatBytes(task.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = true,
                        overflow = TextOverflow.Visible,
                    )
                }
                if (!selectionMode) {
                    when (task.status) {
                        DownloadStatus.Failed -> IconButton(onClick = onRetry) {
                            Icon(Icons.Default.Refresh, contentDescription = "重试")
                        }
                        DownloadStatus.Paused -> IconButton(onClick = onResume) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "继续下载")
                        }
                        DownloadStatus.Resolving,
                        DownloadStatus.Queued,
                        DownloadStatus.Downloading,
                        -> IconButton(onClick = onPause) {
                            Icon(Icons.Default.Pause, contentDescription = "暂停下载")
                        }
                        DownloadStatus.Completed -> Unit
                        else -> Unit
                    }
                }
            }

            if (task.status != DownloadStatus.Completed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.totalBytes > 0) {
                        AdaptiveLinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier
                                .weight(1f),
                        )
                    } else {
                        AdaptiveLinearProgressIndicator(
                            progress = null,
                            modifier = Modifier
                                .weight(1f),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        if (task.totalBytes > 0) "$percent%" else task.status.label(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TaskMetrics(task = task, compact = false)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "已保存到媒体库 · ${formatBytes(task.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskMetrics(
    task: DownloadTask,
    compact: Boolean,
) {
    val downloadedText = if (task.totalBytes > 0) {
        "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
    } else {
        "正在获取大小"
    }
    val speedText = task.speedBytesPerSecond.takeIf { it > 0 }
        ?.let { "${formatBytes(it)}/s" }
        ?: "--"

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (!compact && maxWidth >= 440.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TaskMetric(
                    icon = Icons.Default.Download,
                    text = downloadedText,
                    modifier = Modifier.weight(1.3f),
                )
                TaskMetric(
                    icon = Icons.Default.Speed,
                    text = speedText,
                    modifier = Modifier.weight(1f),
                )
                TaskMetric(
                    icon = Icons.Default.Schedule,
                    text = task.estimatedTimeText(),
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TaskMetric(
                        icon = Icons.Default.Download,
                        text = downloadedText,
                        modifier = Modifier.weight(1.25f),
                    )
                    TaskMetric(
                        icon = Icons.Default.Speed,
                        text = speedText,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!compact) {
                    TaskMetric(
                        icon = Icons.Default.Schedule,
                        text = task.estimatedTimeText(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskMetric(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = true,
            overflow = TextOverflow.Visible,
        )
    }
}

@Composable
private fun LibraryScreen(
    tasks: List<DownloadTask>,
    onRemoveMissing: (Set<String>) -> Unit,
    onRelink: (String, String) -> Unit,
    searchVisible: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onDismissSearch: () -> Unit,
    onDelete: (String) -> Unit,
    focusTaskId: String?,
    onFocusConsumed: () -> Unit,
    notificationViewerTaskId: String?,
    onNotificationViewerConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val uiPreferences = remember(context) {
        context.getSharedPreferences("tg_local_preferences", Context.MODE_PRIVATE)
    }
    val libraryScope = rememberCoroutineScope()
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // Keep the compact icon-only controls visually present over busy thumbnails without
    // turning them into solid primary buttons. Dark themes need a little more fill to
    // retain the same perceived contrast as the light palette.
    val libraryControlColor = if (isMiuix) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.primary.copy(
            alpha = if (isDarkTheme) 0.26f else 0.20f,
        )
    }
    val libraryControlShape = if (isMiuix) RoundedCornerShape(16.dp) else CircleShape
    val completed = remember(tasks) { tasks.filter { it.status == DownloadStatus.Completed } }
    var previewTask by remember { mutableStateOf<DownloadTask?>(null) }
    var playbackChoiceTask by remember { mutableStateOf<DownloadTask?>(null) }
    var autoPlayPreview by remember { mutableStateOf(false) }
    LaunchedEffect(notificationViewerTaskId) {
        val targetId = notificationViewerTaskId ?: return@LaunchedEffect
        // Clear the one-shot event before showing any content or opening a
        // dialog. Normal task clicks only set focusTaskId and never reach here.
        onNotificationViewerConsumed()
        val target = completed.firstOrNull { it.id == targetId && !it.localFilePath.isNullOrBlank() }
        if (target != null) {
            autoPlayPreview = false
            previewTask = target
        } else {
            Toast.makeText(context, "对应媒体已不在媒体库中", Toast.LENGTH_SHORT).show()
        }
    }
    var showTools by rememberSaveable { mutableStateOf(false) }
    var coverRevision by remember { mutableStateOf(0) }
    var fitCover by remember { mutableStateOf(uiPreferences.getBoolean("library_fit_cover", false)) }
    var options by rememberSaveable(stateSaver = MediaExploreOptionsSaver) { mutableStateOf(MediaExploreOptions()) }
    var showOptions by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(LibraryFilter.All) }
    var pendingDeletion by remember { mutableStateOf<DownloadTask?>(null) }
    var pendingBatchDeletion by remember { mutableStateOf<List<DownloadTask>?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var singleColumn by remember {
        mutableStateOf(uiPreferences.getBoolean("library_single_column", false))
    }
    var highlightedTaskId by remember { mutableStateOf<String?>(null) }
    val gridState = rememberLazyGridState()
    val visibleItems = remember(completed, filter, searchVisible, searchQuery, options) { completed.filter { task ->
        options.accepts(task.createdAtEpochMillis / 1000, task.durationSeconds, task.totalBytes) && filter.matches(task) && (
            !searchVisible ||
            searchQuery.isBlank() ||
                task.title.contains(searchQuery.trim(), ignoreCase = true) ||
                task.sourceName.contains(searchQuery.trim(), ignoreCase = true)
            )
    }.let { items -> when (options.order) {
        MediaOrder.Newest -> items.sortedByDescending { it.createdAtEpochMillis }
        MediaOrder.Oldest -> items.sortedBy { it.createdAtEpochMillis }
        MediaOrder.Largest -> items.sortedByDescending { it.totalBytes }
        MediaOrder.Longest -> items.sortedByDescending { it.durationSeconds ?: 0 }
    } } }
    if (showOptions) MediaExploreDialog(options, { options = it.copy(hideDownloaded = false) }, { showOptions = false }, allowHideDownloaded = false)
    if (showTools) LibraryToolsDialog(completed, onRemoveMissing, onRelink, onDismiss = { showTools = false }, onCoverReset = { coverRevision++ })
    playbackChoiceTask?.let { task ->
        VideoPlaybackChoiceDialog(
            title = task.title,
            detail = "${task.sourceName} · ${formatBytes(task.totalBytes)}",
            onDismiss = { playbackChoiceTask = null },
            onInternalPlayer = {
                playbackChoiceTask = null
                autoPlayPreview = true
                previewTask = task
            },
            onExternalPlayer = {
                playbackChoiceTask = null
                libraryScope.launch {
                    val location = task.localFilePath
                    if (location != null) openMediaExternally(context, location, "video/*")
                    else Toast.makeText(context, "此视频没有可用的本地文件", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
    previewTask?.let { task ->
        MediaViewerDialog(
            MediaViewerEntry(task.title, task.localFilePath, null, task.isVideoMedia(), "${task.sourceName} · ${formatBytes(task.totalBytes)}",
                visual = task.isVisualMedia(), mimeType = task.mimeType, identity = task.id),
            onDismiss = { previewTask = null },
            onRegenerate = { coverRevision++ },
            autoPlay = autoPlayPreview,
        )
    }
    LaunchedEffect(visibleItems.map { it.id }) {
        val visibleIds = visibleItems.mapTo(mutableSetOf()) { it.id }
        selectedIds = selectedIds.intersect(visibleIds)
        if (selectionMode && visibleItems.isEmpty()) selectionMode = false
    }
    BackHandler(enabled = selectionMode || searchVisible) {
        if (selectionMode) {
            selectionMode = false
            selectedIds = emptySet()
        } else {
            onDismissSearch()
        }
    }
    LaunchedEffect(
        focusTaskId,
        filter,
        searchVisible,
        visibleItems.map(DownloadTask::id),
    ) {
        val targetId = focusTaskId ?: return@LaunchedEffect
        if (filter != LibraryFilter.All) {
            filter = LibraryFilter.All
            return@LaunchedEffect
        }
        val targetIndex = visibleItems.indexOfFirst { it.id == targetId }
        if (targetIndex < 0) {
            onFocusConsumed()
            return@LaunchedEffect
        }
        val headerCount = 2 + if (searchVisible) 1 else 0
        gridState.animateScrollToItem(headerCount + targetIndex)
        highlightedTaskId = targetId
        delay(1_050)
        highlightedTaskId = null
        onFocusConsumed()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(if (singleColumn) 1 else 2),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 8.dp,
                end = 16.dp,
                bottom = if (selectionMode) 164.dp else 132.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isMiuix) 10.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (isMiuix) 10.dp else 4.dp),
            modifier = Modifier
                .fillMaxSize(),
        ) {
        if (searchVisible) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (isMiuix) {
                    MiuixCenteredTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = "搜索文件名或来源",
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("搜索文件名或来源") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            LibraryFilterBar(
                selected = filter,
                onSelect = { filter = it },
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("${visibleItems.size} 项 · ${formatBytes(visibleItems.sumOf { it.totalBytes })}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                IconButton(onClick = { showOptions = true }) { Icon(Icons.Default.FilterList, "筛选与排序") }
                IconButton(onClick = { fitCover = !fitCover; uiPreferences.edit().putBoolean("library_fit_cover", fitCover).apply() }) {
                    Icon(Icons.Default.Image, if (fitCover) "封面填满卡片" else "完整显示封面", tint = if (fitCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { showTools = true }) { Icon(Icons.Default.Storage, "媒体库整理与修复") }
            }
        }
        if (visibleItems.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Icons.Outlined.Folder,
                    title = if (completed.isEmpty()) "媒体库还是空的" else "没有这类文件",
                    message = "下载完成的图片、视频和文件会出现在这里。",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp),
                )
            }
        } else {
            items(
                items = visibleItems,
                key = { it.id },
                span = { task ->
                    if (task.isVisualMedia()) {
                        GridItemSpan(1)
                    } else {
                        GridItemSpan(maxLineSpan)
                    }
                },
            ) { task ->
                if (task.isVisualMedia()) {
                    MediaGridLibraryCard(
                        task = task,
                        fitCover = fitCover,
                        coverRevision = coverRevision,
                        highlighted = task.id == highlightedTaskId,
                        onOpen = {
                            if (task.isVideoMedia()) playbackChoiceTask = task
                            else {
                                autoPlayPreview = false
                                previewTask = task
                            }
                        },
                        onDelete = { pendingDeletion = task },
                        selectionMode = selectionMode,
                        selected = task.id in selectedIds,
                        onToggleSelection = {
                            selectedIds = if (task.id in selectedIds) {
                                selectedIds - task.id
                            } else {
                                selectedIds + task.id
                            }
                        },
                    )
                } else {
                    MediaFileListCard(
                        task = task,
                        highlighted = task.id == highlightedTaskId,
                        onOpen = { libraryScope.launch { openLibraryTask(context, task) } },
                        onDelete = { pendingDeletion = task },
                        selectionMode = selectionMode,
                        selected = task.id in selectedIds,
                        onToggleSelection = {
                            selectedIds = if (task.id in selectedIds) {
                                selectedIds - task.id
                            } else {
                                selectedIds + task.id
                            }
                        },
                    )
                }
            }
        }
        }

        // Do not cross-fade these translucent controls with the selection capsule.
        // Their overlapping alpha layers briefly looked like a flashing shadow.
        if (!selectionMode && visibleItems.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 106.dp),
            ) {
                Surface(
                    onClick = {
                        singleColumn = !singleColumn
                        uiPreferences.edit()
                            .putBoolean("library_single_column", singleColumn)
                            .apply()
                    },
                    shape = libraryControlShape,
                    color = libraryControlColor,
                    contentColor = MaterialTheme.colorScheme.primary,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (singleColumn) Icons.Default.ViewModule else Icons.Default.ViewList,
                            contentDescription = if (singleColumn) "切换双列显示" else "切换单列显示",
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Surface(
                    onClick = { selectionMode = true },
                    shape = libraryControlShape,
                    color = libraryControlColor,
                    contentColor = MaterialTheme.colorScheme.primary,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.DoneAll,
                            contentDescription = "批量选择",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        if (selectionMode) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                // Keep this capsule on the same visual layer as the main dock.  A
                // non-zero Surface elevation plus the old cross-fade rendered
                // overlapping layers, which caused a one-frame dark halo on entry.
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 22.dp, vertical = 104.dp)
                    .fillMaxWidth()
                    .height(58.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    IconButton(
                        onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        },
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "退出选择")
                    }
                    Text(
                        if (selectedIds.isEmpty()) "选择媒体" else "已选 ${selectedIds.size} 项",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == visibleItems.size) {
                                emptySet()
                            } else {
                                visibleItems.mapTo(mutableSetOf()) { it.id }
                            }
                        },
                        enabled = visibleItems.isNotEmpty(),
                    ) {
                        Text(if (selectedIds.size == visibleItems.size) "取消全选" else "全选")
                    }
                    Button(
                        onClick = {
                            pendingBatchDeletion = visibleItems.filter { it.id in selectedIds }
                        },
                        enabled = selectedIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("删除")
                    }
                }
            }
        }
    }

    pendingDeletion?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text("确认删除？") },
            text = {
                Text("将删除“${task.title}”。本地文件和媒体库记录都会移除，且无法恢复。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(task.id)
                        pendingDeletion = null
                    },
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeletion = null }) {
                    Text("取消")
                }
            },
        )
    }
    pendingBatchDeletion?.let { selectedTasks ->
        AlertDialog(
            onDismissRequest = { pendingBatchDeletion = null },
            title = { Text("确认删除 ${selectedTasks.size} 个媒体？") },
            text = { Text("选中的本地文件和媒体库记录都会移除，且无法恢复。") },
            confirmButton = {
                Button(
                    onClick = {
                        selectedTasks.forEach { onDelete(it.id) }
                        pendingBatchDeletion = null
                        selectedIds = emptySet()
                        selectionMode = false
                    },
                ) {
                    Text("删除全部")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingBatchDeletion = null }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun LibraryFilterBar(
    selected: LibraryFilter,
    onSelect: (LibraryFilter) -> Unit,
) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        TelegramCategoryTabs(
            labels = LibraryFilter.entries.map(LibraryFilter::label),
            selectedIndex = LibraryFilter.entries.indexOf(selected),
            onSelect = { onSelect(LibraryFilter.entries[it]) },
        )
        return
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columnCount = if (maxWidth < 260.dp) 2 else 3
        val spacing = 8.dp
        // Leave a tiny rounding margin so the last item never wraps on high-density screens.
        val itemWidth = (
            maxWidth - spacing * (columnCount - 1) - 2.dp
        ) / columnCount
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            LibraryFilter.entries.forEach { item ->
                val isSelected = selected == item
                val itemShape = RoundedCornerShape(15.dp)
                Surface(
                    shape = itemShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .width(itemWidth)
                        .height(42.dp)
                        .clip(itemShape)
                        .selectable(
                            selected = isSelected,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(item) },
                        ),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private enum class LibraryFilter(
    val label: String,
    val icon: ImageVector,
) {
    All("全部", Icons.Default.Folder),
    Video("视频", Icons.Default.PlayArrow),
    Photo("图片", Icons.Default.Image),
    Audio("音频", Icons.Default.AudioFile),
    File("文件", Icons.Default.Description),
    ;

    fun matches(task: DownloadTask): Boolean = when (this) {
        All -> true
        Video -> task.isVideoMedia()
        Photo -> task.isImageMedia()
        Audio -> task.isAudioFile()
        File -> !task.isVisualMedia() && !task.isAudioFile()
    }
}

@Composable
private fun LibraryItemSurface(
    emphasized: Boolean,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            insideMargin = PaddingValues(0.dp),
            colors = MiuixCardDefaults.defaultColors(
                color = if (emphasized) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = false,
            onClick = onClick,
            content = content,
        )
    } else {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = if (emphasized) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            ),
            border = BorderStroke(
                if (emphasized) 2.dp else 1.dp,
                if (emphasized) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .clip(shape)
                .clickable(onClick = onClick),
            content = content,
        )
    }
}

@Composable
private fun MediaGridLibraryCard(
    task: DownloadTask,
    fitCover: Boolean,
    coverRevision: Int,
    highlighted: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelection: () -> Unit,
) {
    LibraryItemSurface(
        emphasized = (selectionMode && selected) || highlighted,
        onClick = {
            if (selectionMode) onToggleSelection() else onOpen()
        },
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
            ) {
                MediaLibraryPreview(
                    task = task,
                    fitCover = fitCover,
                    coverRevision = coverRevision,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "已下载",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiary,
                        )
                    }
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelection() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                    )
                }
                Surface(
                    onClick = onDelete,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除文件",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    softWrap = true,
                    overflow = TextOverflow.Visible,
                )
                if (task.sourceName.isNotBlank() && task.sourceName != task.title) {
                    Text(
                        "来源：${task.sourceName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = true,
                        overflow = TextOverflow.Visible,
                    )
                }
                Text(
                    "${task.kind.label()} · ${formatBytes(task.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true,
                    overflow = TextOverflow.Visible,
                )
            }
        }
    }
}

@Composable
private fun MediaFileListCard(
    task: DownloadTask,
    highlighted: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelection: () -> Unit,
) {
    LibraryItemSurface(
        emphasized = (selectionMode && selected) || highlighted,
        onClick = {
            if (selectionMode) onToggleSelection() else onOpen()
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, top = 13.dp, end = 8.dp, bottom = 13.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .background(
                        Brush.linearGradient(task.kind.previewGradient()),
                        RoundedCornerShape(14.dp),
                    ),
            ) {
                Icon(
                    if (task.isAudioFile()) Icons.Default.AudioFile else task.kind.icon(),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    softWrap = true,
                    overflow = TextOverflow.Visible,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "${task.kind.label()} · ${formatBytes(task.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selectionMode) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggleSelection() },
                )
            }
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "已下载",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp),
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除文件",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private suspend fun openLibraryTask(
    context: Context,
    task: DownloadTask,
) {
    val location = task.localFilePath ?: return
    val info = com.tgdownloader.app.data.LibraryStorageTools.metadata(context, location)
    if (!info.exists || !info.readable) {
        Toast.makeText(context, if (!info.exists) "文件已不存在，可在媒体库整理中修复记录" else "文件访问权限失效，请重新关联文件", Toast.LENGTH_LONG).show()
        return
    }
    runCatching {
        val uri = if (location.startsWith("content://")) {
            Uri.parse(location)
        } else {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.files",
                File(location),
            )
        }
        val mimeType = context.contentResolver.getType(uri) ?: when (task.kind) {
            MediaKind.Photo -> "image/*"
            MediaKind.Video -> "video/*"
            MediaKind.Text -> "text/plain"
            else -> "*/*"
        }
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
        )
    }.onFailure {
        Toast.makeText(context, "没有可打开此文件的应用", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun MediaLibraryPreview(
    task: DownloadTask,
    fitCover: Boolean = false,
    coverRevision: Int = 0,
    modifier: Modifier = Modifier,
) {
    val preview = rememberCoverBitmap(task.id, task.localFilePath, video = task.isVideoMedia(), revision = coverRevision)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ),
            ),
    ) {
        if (preview != null) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = task.title,
                contentScale = if (fitCover) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                task.kind.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
        }
        if (task.isVideoMedia()) {
            VideoDurationBadge(
                identity = task.id,
                durationSeconds = task.durationSeconds,
                localPath = task.localFilePath,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
        }
    }
}

private data class MediaPreview(
    val bitmap: Bitmap,
    val aspectRatio: Float,
)

private fun loadMediaThumbnail(
    context: android.content.Context,
    location: String?,
    kind: MediaKind,
    mimeType: String?,
): MediaPreview? {
    if (location.isNullOrBlank()) return null
    val normalizedMime = mimeType
        ?.substringBefore(';')
        ?.trim()
        ?.lowercase()
    val isImage = kind == MediaKind.Photo || kind == MediaKind.Album ||
        normalizedMime?.startsWith("image/") == true
    val isVideo = kind == MediaKind.Video || normalizedMime?.startsWith("video/") == true
    if (!isImage && !isVideo) return null
    return runCatching {
        val contentUri = location
            .takeIf { it.startsWith("content://") }
            ?.let(Uri::parse)
        val contentThumbnail = if (contentUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.contentResolver.loadThumbnail(
                    contentUri,
                    Size(512, 512),
                    null,
                )
            }.getOrNull()
        } else {
            null
        }
        val bitmap = contentThumbnail ?: if (isImage) {
            if (contentUri != null) {
                decodeSampledContentUri(context, contentUri, 512)
            } else {
                decodeSampledFile(location, 512)
            }
        } else if (isVideo) {
            return@runCatching loadVideoPreview(context, location, contentUri)
        } else {
            null
        }
        bitmap?.let {
            MediaPreview(
                bitmap = it,
                aspectRatio = mediaAspectRatio(it.width, it.height),
            )
        }
    }.getOrNull()
}

private fun loadVideoPreview(
    context: android.content.Context,
    location: String,
    contentUri: Uri?,
): MediaPreview? {
    val retriever = MediaMetadataRetriever()
    return try {
        if (contentUri != null) {
            retriever.setDataSource(context, contentUri)
        } else {
            retriever.setDataSource(location)
        }
        val sourceWidth = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull()
            ?: 0
        val sourceHeight = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull()
            ?: 0
        val rotation = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            ?.toIntOrNull()
            ?: 0
        val rotated = rotation == 90 || rotation == 270
        val displayWidth = if (rotated) sourceHeight else sourceWidth
        val displayHeight = if (rotated) sourceWidth else sourceHeight
        val scale = if (sourceWidth > 0 && sourceHeight > 0) {
            minOf(1f, 512f / maxOf(sourceWidth, sourceHeight))
        } else {
            1f
        }
        val targetWidth = maxOf(1, (sourceWidth * scale).toInt())
        val targetHeight = maxOf(1, (sourceHeight * scale).toInt())
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(
                0,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                targetWidth,
                targetHeight,
            )
        } else {
            retriever.getFrameAtTime(
                0,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
            )
        } ?: return null
        MediaPreview(
            bitmap = bitmap,
            aspectRatio = if (displayWidth > 0 && displayHeight > 0) {
                mediaAspectRatio(displayWidth, displayHeight)
            } else {
                mediaAspectRatio(bitmap.width, bitmap.height)
            },
        )
    } finally {
        retriever.release()
    }
}

private fun mediaAspectRatio(width: Int, height: Int): Float =
    if (width > 0 && height > 0) {
        (width.toFloat() / height).coerceIn(0.55f, 2f)
    } else {
        1.25f
    }

private fun decodeSampledFile(path: String, targetSize: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    return BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds, targetSize)
        },
    )
}

private fun decodeSampledContentUri(
    context: android.content.Context,
    uri: Uri,
    targetSize: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }
    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(
            it,
            null,
            BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(bounds, targetSize)
            },
        )
    }
}

private fun calculateSampleSize(
    bounds: BitmapFactory.Options,
    targetSize: Int,
): Int {
    var sampleSize = 1
    while (
        bounds.outWidth / sampleSize > targetSize * 2 ||
        bounds.outHeight / sampleSize > targetSize * 2
    ) {
        sampleSize *= 2
    }
    return sampleSize
}

@Composable
private fun TelegramLoginScreen(
    state: MainUiState,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onChangePhoneNumber: () -> Unit,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onVerifyMembership: () -> Unit,
) {
    if (state.authState is TelegramAuthState.LoggedIn) {
        LoggedInAccountScreen(state, onBack, onLogout, onVerifyMembership)
        return
    }
    val uriHandler = LocalUriHandler.current
    val auth = state.authState
    val isPassword = auth == TelegramAuthState.WaitingForPassword
    val isEditingPhone = auth == TelegramAuthState.WaitingForCode &&
        state.editingPhoneNumber
    val title = when (auth) {
        TelegramAuthState.LoggedOut,
        TelegramAuthState.WaitingForPhone,
        -> "输入手机号"
        TelegramAuthState.WaitingForCode -> if (isEditingPhone) {
            "输入新的手机号"
        } else {
            "输入验证码"
        }
        TelegramAuthState.WaitingForPassword -> "输入两步验证密码"
        is TelegramAuthState.LoggedIn -> "登录成功"
        is TelegramAuthState.Error -> "登录遇到问题"
    }
    val description = when (auth) {
        TelegramAuthState.LoggedOut,
        TelegramAuthState.WaitingForPhone,
        -> "请输入带国家区号的手机号，例如 +8613800138000。"
        TelegramAuthState.WaitingForCode -> if (isEditingPhone) {
            "请输入带国家区号的新手机号，提交后 Telegram 会重新发送验证码。"
        } else {
            "验证码通常会发送到你已经登录的 Telegram 客户端。号码不正确时可在下方更改。"
        }
        TelegramAuthState.WaitingForPassword ->
            "该账号启用了两步验证，请输入 Telegram 云密码。"
        is TelegramAuthState.LoggedIn -> "当前账号：${auth.displayName}"
        is TelegramAuthState.Error -> auth.message
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(18.dp),
                ) {
                    FeatureIcon(
                        when (auth) {
                            TelegramAuthState.WaitingForPassword -> Icons.Default.Lock
                            TelegramAuthState.WaitingForCode -> Icons.Default.Key
                            else -> Icons.Default.Phone
                        },
                    )
                    Text(title, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (auth !is TelegramAuthState.LoggedIn) {
            item {
                OutlinedTextField(
                    value = state.authInput,
                    onValueChange = onInputChange,
                    label = { Text(title) },
                    isError = state.authError != null,
                    supportingText = state.authError?.let { message ->
                        { Text(message) }
                    },
                    visualTransformation = if (isPassword) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = when (auth) {
                            TelegramAuthState.WaitingForPassword -> KeyboardType.Password
                            TelegramAuthState.WaitingForCode -> if (isEditingPhone) {
                                KeyboardType.Phone
                            } else {
                                KeyboardType.Number
                            }
                            else -> KeyboardType.Phone
                        },
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Button(
                    onClick = onSubmit,
                    enabled = state.authInput.isNotBlank() && !state.authBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    if (state.authBusy) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when (auth) {
                            TelegramAuthState.WaitingForCode -> if (isEditingPhone) {
                                "重新发送验证码"
                            } else {
                                "验证验证码"
                            }
                            TelegramAuthState.WaitingForPassword -> "验证密码"
                            else -> "发送验证码"
                        },
                    )
                }
            }
            if (auth == TelegramAuthState.WaitingForCode && !isEditingPhone) {
                item {
                    OutlinedButton(
                        onClick = onChangePhoneNumber,
                        enabled = !state.authBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("手机号不正确？更改手机号")
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Icon(
                        Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            "使用前需要加入授权群",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "登录完成后，应用会自动检查当前账号的授权。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            uriHandler.openUri(BuildConfig.AUTHORIZED_GROUP_INVITE_LINK)
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("去授权")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    state: MainUiState,
    appViewModel: AppViewModel,
    uiStyle: AppUiStyle,
    onUiStyleChange: (AppUiStyle) -> Unit,
    themePreference: AppThemePreference,
    onThemePreferenceChange: (AppThemePreference) -> Unit,
    accentPreference: AppAccentPreference,
    onAccentPreferenceChange: (AppAccentPreference) -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onVerifyMembership: () -> Unit,
    onThumbnailAutoCleanupChange: (Boolean) -> Unit,
    onThumbnailCacheLimitChange: (Int) -> Unit,
    onCleanupThumbnailCache: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showThemeChooser by remember { mutableStateOf(false) }
    var showUiStyleChooser by remember { mutableStateOf(false) }
    var showAccentChooser by remember { mutableStateOf(false) }
    var showThumbnailCacheLimitChooser by remember { mutableStateOf(false) }
    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 8.dp,
            end = 16.dp,
            bottom = 132.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            if (state.account != null) {
                TelegramAccountSummaryRow(
                    account = state.account,
                    verificationStatus = state.membership.status,
                    onLogin = onOpenLogin,
                    modifier = Modifier.fillMaxWidth().height(76.dp),
                )
            } else {
                TelegramLoginRow(onClick = onOpenLogin)
            }
        }
        if (state.account != null) {
            item {
                TelegramAuthorizationSummaryRow(
                    status = state.membership.status,
                    tier = state.membership.tier,
                    message = state.membership.message,
                    onCheck = onVerifyMembership,
                    modifier = Modifier.fillMaxWidth().height(76.dp),
                )
            }
        }
        item { PrivacySettingsCard() }
        item { DownloadPreferencesCard(state, appViewModel) }
        item {
            SettingsSection("下载与应用") {
                SettingsRow(
                    icon = Icons.Default.Storage,
                    title = "保存位置",
                    subtitle = com.tgdownloader.app.data.MediaStorageSettings(context).description,
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "缩略图自动清理",
                    subtitle = if (state.thumbnailAutoCleanupEnabled) {
                        "上限 ${state.thumbnailCacheLimitMb} MB · 已用 ${formatBytes(state.thumbnailCacheSizeBytes)}\n超限后自动清理旧缓存"
                    } else {
                        "自动清理已关闭 · 已用 ${formatBytes(state.thumbnailCacheSizeBytes)}"
                    },
                    checked = state.thumbnailAutoCleanupEnabled,
                    onCheckedChange = onThumbnailAutoCleanupChange,
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Storage,
                    title = "缩略图缓存上限",
                    subtitle = "选择自动清理触发阈值，默认 20 MB",
                    onClick = { showThumbnailCacheLimitChooser = true },
                    trailing = {
                        Text(
                            "${state.thumbnailCacheLimitMb} MB",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Delete,
                     title = "立即清理全部缓存",
                     subtitle = "删除当前目录中的全部缩略图缓存文件",
                    onClick = onCleanupThumbnailCache,
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Refresh,
                    title = "软件更新",
                    subtitle = "当前版本 ${BuildConfig.VERSION_NAME} · ${
                        when (state.update.status) {
                            UpdateCheckStatus.Checking -> "正在检查更新"
                            UpdateCheckStatus.UpToDate -> "已是最新版本"
                            UpdateCheckStatus.Required -> "发现必须安装的新版本"
                            UpdateCheckStatus.Error -> "更新检查失败"
                            UpdateCheckStatus.Disabled -> "发布仓库尚未配置"
                        }
                    }",
                    onClick = BuildConfig.GITHUB_REPOSITORY
                        .takeIf(String::isNotBlank)
                        ?.let { repository ->
                            {
                                uriHandler.openUri(
                                    "https://github.com/$repository/releases",
                                )
                            }
                        },
                    trailing = {
                        Text(
                            if (state.update.status == UpdateCheckStatus.Required) {
                                "需更新"
                            } else {
                                "检查"
                            },
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Palette,
                    title = "界面风格",
                    subtitle = "在经典界面与 Miuix / HyperOS 风格之间切换",
                    onClick = { showUiStyleChooser = true },
                    trailing = {
                        Text(
                            uiStyle.label,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = when (themePreference) {
                        AppThemePreference.Dark -> Icons.Default.DarkMode
                        AppThemePreference.Light -> Icons.Default.LightMode
                        AppThemePreference.System -> Icons.Default.Settings
                    },
                    title = "主题",
                    subtitle = "切换应用的浅色、深色或系统默认外观",
                    onClick = { showThemeChooser = true },
                    trailing = {
                        Text(
                            themePreference.label,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Palette,
                    title = "主题色",
                    subtitle = "统一按钮、图标和选中态的 Telegram 风格色彩",
                    onClick = { showAccentChooser = true },
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (themePreference == AppThemePreference.Dark) accentPreference.dark else accentPreference.light),
                            )
                            Text(
                                accentPreference.label,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.NotificationsNone,
                    title = "通知",
                    subtitle = "在系统设置中管理下载进度、完成与错误提醒",
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            },
                        )
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Info,
                    title = "关于",
                    subtitle = "TG Local ${BuildConfig.VERSION_NAME} · 完全免费\n" +
                        "所有 Telegram 数据均在本机处理，付费获取请及时退款",
                )
            }
        }
        if (state.account != null) {
            item {
                SettingsSection("账户操作") {
                    SettingsRow(
                        icon = Icons.Default.Close,
                        title = "退出 Telegram",
                        subtitle = "清除本机保存的 Telegram 登录会话",
                        onClick = onLogout,
                    )
                }
            }
        }
    }

    if (showThemeChooser) {
        ThemeChooserDialog(
            selected = themePreference,
            onSelect = {
                onThemePreferenceChange(it)
                showThemeChooser = false
            },
            onDismiss = { showThemeChooser = false },
        )
    }

    if (showUiStyleChooser) {
        UiStyleChooserDialog(
            selected = uiStyle,
            onSelect = {
                onUiStyleChange(it)
                showUiStyleChooser = false
            },
            onDismiss = { showUiStyleChooser = false },
        )
    }

    if (showAccentChooser) {
        AccentChooserDialog(
            selected = accentPreference,
            onSelect = {
                onAccentPreferenceChange(it)
                showAccentChooser = false
            },
            onDismiss = { showAccentChooser = false },
        )
    }

    if (showThumbnailCacheLimitChooser) {
        ThumbnailCacheLimitDialog(
            selectedMb = state.thumbnailCacheLimitMb,
            onSelect = {
                onThumbnailCacheLimitChange(it)
                showThumbnailCacheLimitChooser = false
            },
            onDismiss = { showThumbnailCacheLimitChooser = false },
        )
    }
}

@Composable
private fun UiStyleChooserDialog(
    selected: AppUiStyle,
    onSelect: (AppUiStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择界面风格") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppUiStyle.entries.forEach { style ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelect(style) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        RadioButton(
                            selected = selected == style,
                            onClick = { onSelect(style) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                style.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun ThumbnailCacheLimitDialog(
    selectedMb: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(5, 10, 20, 50, 100, 200, 500)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择缩略图缓存上限") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEach { value ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(value) }
                            .padding(vertical = 3.dp),
                    ) {
                        RadioButton(
                            selected = selectedMb == value,
                            onClick = { onSelect(value) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${value} MB", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun ThemeChooserDialog(
    selected: AppThemePreference,
    onSelect: (AppThemePreference) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择主题") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppThemePreference.entries.forEach { preference ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(preference) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        RadioButton(
                            selected = selected == preference,
                            onClick = { onSelect(preference) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            preference.label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun AccentChooserDialog(
    selected: AppAccentPreference,
    onSelect: (AppAccentPreference) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择主题色") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppAccentPreference.entries.forEach { preference ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(preference) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(preference.light),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            preference.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        RadioButton(
                            selected = selected == preference,
                            onClick = { onSelect(preference) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun UsageNoticeDialog(
    dontShowAgain: Boolean,
    onDontShowAgainChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        iconContentColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        CircleShape,
                    ),
            ) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Text(
                "TG Local 使用说明",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "TG Local 可处理当前登录账号本人已经加入、并且有权查看的 Telegram 群组或频道文件，包括官方客户端中限制转发或保存的消息。实际可读取范围仍由 Telegram 和账号权限决定。",
                )
                Text(
                    "请仅下载、保存和回传你本人拥有或已经获得授权的内容，并遵守所在地法律、群组规则和内容版权要求。",
                )
                Text(
                    "隐私说明：软件本身不内置任何中转服务器。账号凭据、消息链接和文件不会上传给开发者，所有处理均在本机完成，网络只用于由本机直接连接 Telegram。",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "TG Local 完全免费。如果你通过其他渠道付费获取，请尽快自行申请退款。",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { onDontShowAgainChange(!dontShowAgain) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Checkbox(
                        checked = dontShowAgain,
                        onCheckedChange = onDontShowAgainChange,
                    )
                    Text("不再提示")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("我已了解")
            }
        },
    )
}

@Composable
private fun AuthorizationRequiredDialog(
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("需要加入授权群") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("当前 Telegram 账号尚未获得授权，是否现在加入授权群？")
                Text(
                    "本软件完全免费。如果你是通过其他渠道付费获取，请尽快自行退款。",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "加入后返回首页，点击“检查”即可立即重新验证。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("暂不加入")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    uriHandler.openUri(BuildConfig.AUTHORIZED_GROUP_INVITE_LINK)
                },
            ) {
                Text("加入授权群")
            }
        },
    )
}

@Composable
private fun PremiumRequiredDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        iconContentColor = Color(0xFFD39B19),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .background(Color(0xFFD39B19).copy(alpha = 0.14f), CircleShape),
            ) {
                Icon(
                    Icons.Default.Key,
                    contentDescription = null,
                    tint = Color(0xFFD39B19),
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Text(
                "高级会员专属功能",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "此入口用于批量下载私密群组媒体，也可保存禁止转发或保存的群聊与机器人媒体。该功能仅限高级会员使用。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            "如何升级",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "请在验证群中向群主或管理员索要任意 TAG。获得 TAG 后，返回首页刷新授权验证，系统会自动升级为高级会员。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("知道了")
            }
        },
    )
}

@Composable
private fun MembershipVerificationTimeoutDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        iconContentColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        CircleShape,
                    ),
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Text(
                "验证超时",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                "20 秒内未能完成资格验证。请检查当前网络环境，或重启软件后再试。",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("我知道了")
            }
        },
    )
}

@Composable
private fun ForceUpdateDialog(
    update: AppUpdateState,
    onDownload: () -> Unit,
    onInstall: (String) -> Unit,
) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixForceUpdateDialog(
            update = update,
            onDownload = onDownload,
            onInstall = onInstall,
        )
        return
    }

    AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                Icons.Default.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("TG Local 更新") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "请更新至 ${update.latestVersion.orEmpty()} 后继续使用。",
                )
                update.releaseNotes?.take(360)?.takeIf { it.isNotBlank() }?.let { notes ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
                UpdateDownloadStateContent(update)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (update.downloadStatus == UpdateDownloadStatus.ReadyToInstall) {
                        update.localApkPath?.let(onInstall)
                    } else {
                        onDownload()
                    }
                },
                enabled = !update.downloadUrl.isNullOrBlank() &&
                    update.downloadStatus !in setOf(
                        UpdateDownloadStatus.Downloading,
                        UpdateDownloadStatus.Verifying,
                    ),
            ) {
                Text(
                    when (update.downloadStatus) {
                        UpdateDownloadStatus.ReadyToInstall -> "安装更新"
                        UpdateDownloadStatus.Error -> "重新下载"
                        else -> "立即更新"
                    },
                )
            }
        },
    )
}

/** Miuix keeps update information in one soft, borderless sheet. */
@Composable
private fun MiuixForceUpdateDialog(
    update: AppUpdateState,
    onDownload: () -> Unit,
    onInstall: (String) -> Unit,
) {
    val actionEnabled = !update.downloadUrl.isNullOrBlank() &&
        update.downloadStatus !in setOf(
            UpdateDownloadStatus.Downloading,
            UpdateDownloadStatus.Verifying,
        )
    Dialog(onDismissRequest = {}) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(22.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "发现新版本",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "TG Local ${update.latestVersion.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    "更新后即可继续使用。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                update.releaseNotes?.take(360)?.takeIf { it.isNotBlank() }?.let { notes ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                RoundedCornerShape(18.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Text(
                            "本次更新",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                UpdateDownloadStateContent(update)

                Button(
                    onClick = {
                        if (update.downloadStatus == UpdateDownloadStatus.ReadyToInstall) {
                            update.localApkPath?.let(onInstall)
                        } else {
                            onDownload()
                        }
                    },
                    enabled = actionEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        updateActionLabel(update.downloadStatus),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "安装包由 GitHub Releases 提供",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun UpdateDownloadStateContent(update: AppUpdateState) {
    when (update.downloadStatus) {
        UpdateDownloadStatus.Downloading -> {
            val total = update.downloadSize ?: 0
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AdaptiveLinearProgressIndicator(
                    progress = total.takeIf { it > 0 }?.let {
                        (update.downloadedBytes.toFloat() / it).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    buildString {
                        append(formatBytes(update.downloadedBytes))
                        if (total > 0) append(" / ${formatBytes(total)}")
                        if (update.speedBytesPerSecond > 0) {
                            append(" · ${formatBytes(update.speedBytesPerSecond)}/s")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        UpdateDownloadStatus.Verifying -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("正在校验安装包…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        UpdateDownloadStatus.Error -> Text(
            update.downloadError ?: "下载失败，请重试",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        UpdateDownloadStatus.ReadyToInstall -> Text(
            "安装包校验通过，可以安装更新。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        UpdateDownloadStatus.Idle -> Unit
    }
}

private fun updateActionLabel(status: UpdateDownloadStatus): String = when (status) {
    UpdateDownloadStatus.ReadyToInstall -> "安装更新"
    UpdateDownloadStatus.Error -> "重新下载"
    else -> "立即更新"
}

private fun installUpdateApk(context: Context, apkPath: String) {
    val apk = File(apkPath)
    if (!apk.isFile) {
        Toast.makeText(context, "更新安装包不存在，请重新下载", Toast.LENGTH_LONG).show()
        return
    }
    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        Toast.makeText(
            context,
            "请允许 TG Local 安装未知应用，然后返回并再次点击“安装更新”",
            Toast.LENGTH_LONG,
        ).show()
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ),
        )
        return
    }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.files",
        apk,
    )
    context.startActivity(
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },
    )
}

@Composable
private fun DeleteTasksDialog(
    selectedCount: Int,
    deleteLocalFiles: Boolean,
    onDeleteLocalFilesChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text("删除 $selectedCount 个任务？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("任务记录将从列表中移除，此操作无法撤销。")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDeleteLocalFilesChange(!deleteLocalFiles)
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Checkbox(
                        checked = deleteLocalFiles,
                        onCheckedChange = onDeleteLocalFilesChange,
                    )
                    Column {
                        Text("同时删除本地文件")
                        Text(
                            "仅删除这些任务已经保存到本机的文件",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("取消")
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("删除")
            }
        },
    )
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MiuixSmallTitle(
                text = title,
                textColor = MaterialTheme.colorScheme.primary,
                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            )
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                content = content,
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Card(
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingsDivider() {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        Spacer(Modifier.height(2.dp))
    } else {
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
        MiuixBasicComponent(
            startAction = { FeatureIcon(icon) },
            endActions = {
                when {
                    trailing != null -> trailing.invoke()
                    onClick != null -> Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            onClick = onClick,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = true,
                overflow = TextOverflow.Visible,
            )
        }
        return
    }
    Row(
        // Some settings, especially thumbnail cleanup, have a wrapped
        // description. Center the icon against the complete text block so it
        // remains aligned with the title/subtitle group instead of sticking
        // to the row's top edge.
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
    ) {
        FeatureIcon(icon)
        Spacer(Modifier.width(14.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    softWrap = true,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier.weight(1f),
                )
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing.invoke()
                } else if (onClick != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = true,
                overflow = TextOverflow.Visible,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            if (LocalAppUiStyle.current == AppUiStyle.Miuix) {
                MiuixSwitch(checked = checked, onCheckedChange = onCheckedChange)
            } else {
                val colors = MaterialTheme.colorScheme
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        // Use the current surface rather than Material's
                        // derived on-primary token. Some bright accent themes
                        // resolve that token to black even on a light page.
                        checkedThumbColor = colors.surface,
                        checkedTrackColor = colors.primary,
                        checkedBorderColor = colors.primary,
                        uncheckedThumbColor = colors.onSurfaceVariant,
                        uncheckedTrackColor = colors.surfaceVariant,
                        uncheckedBorderColor = colors.outline,
                    ),
                )
            }
        },
    )
}

@Composable
private fun FeatureIcon(icon: ImageVector) {
    val isMiuix = LocalAppUiStyle.current == AppUiStyle.Miuix
    val accent = when (icon) {
        Icons.Default.VerifiedUser -> MaterialTheme.colorScheme.tertiary
        Icons.Default.Close -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(if (isMiuix) 36.dp else 40.dp)
            .background(
                accent.copy(alpha = if (isMiuix) 0.08f else 0.10f),
                RoundedCornerShape(if (isMiuix) 12.dp else 10.dp),
            ),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(if (isMiuix) 20.dp else 22.dp),
        )
    }
}

@Composable
private fun StatusPill(text: String, status: DownloadStatus) {
    val (container, content) = when (status) {
        DownloadStatus.Completed -> {
            MaterialTheme.colorScheme.tertiaryContainer to
                MaterialTheme.colorScheme.onTertiaryContainer
        }

        DownloadStatus.Failed -> {
            MaterialTheme.colorScheme.errorContainer to
                MaterialTheme.colorScheme.onErrorContainer
        }

        DownloadStatus.Paused -> {
            MaterialTheme.colorScheme.secondaryContainer to
                MaterialTheme.colorScheme.onSecondaryContainer
        }

        else -> {
            MaterialTheme.colorScheme.primaryContainer to
                MaterialTheme.colorScheme.onPrimaryContainer
        }
    }
    Surface(color = container, shape = CircleShape) {
        Text(
            text,
            color = content,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(32.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun AppDestination.icon(selected: Boolean): ImageVector = when (this) {
    // Bottom navigation deliberately uses the filled Telegram-style glyph set
    // in both states. Selection is communicated by the liquid accent reveal.
    AppDestination.Home -> Icons.Default.Home
    AppDestination.Tasks -> Icons.Default.Download
    AppDestination.Library -> Icons.Default.Folder
    AppDestination.Settings -> Icons.Default.Settings
    AppDestination.TelegramLogin -> Icons.Default.AccountCircle
    AppDestination.ChatMedia -> Icons.Default.AccountCircle
}

private fun MediaKind.icon(): ImageVector = when (this) {
    MediaKind.Photo -> Icons.Default.Image
    MediaKind.Video -> Icons.Default.PlayArrow
    MediaKind.Document -> Icons.AutoMirrored.Filled.InsertDriveFile
    MediaKind.Album -> Icons.Default.PhotoLibrary
    MediaKind.Text -> Icons.AutoMirrored.Filled.InsertDriveFile
}

private fun MediaKind.label(): String = when (this) {
    MediaKind.Photo -> "图片"
    MediaKind.Video -> "视频"
    MediaKind.Document -> "文件"
    MediaKind.Album -> "媒体组"
    MediaKind.Text -> "文本"
}

private fun MediaKind.previewGradient(): List<Color> = when (this) {
    MediaKind.Photo -> listOf(Color(0xFF39BFD0), Color(0xFF12798B))
    MediaKind.Video -> listOf(Color(0xFF348DFF), Color(0xFF1752B7))
    MediaKind.Document -> listOf(Color(0xFF8F70E8), Color(0xFF4D309E))
    MediaKind.Album -> listOf(Color(0xFF35A8FF), Color(0xFF2366D1))
    MediaKind.Text -> listOf(Color(0xFF7A8BA1), Color(0xFF435267))
}

private fun DownloadTask.isImageMedia(): Boolean =
    kind == MediaKind.Photo || kind == MediaKind.Album ||
        mimeType?.substringBefore(';')?.trim()?.lowercase()?.startsWith("image/") == true

private fun DownloadTask.isVideoMedia(): Boolean =
    kind == MediaKind.Video ||
        mimeType?.substringBefore(';')?.trim()?.lowercase()?.startsWith("video/") == true

private fun DownloadTask.isVisualMedia(): Boolean =
    isImageMedia() || isVideoMedia()

private fun DownloadTask.isAudioFile(): Boolean {
    if (kind != MediaKind.Document) return false
    val normalized = title.lowercase(Locale.ROOT)
    return normalized.endsWith(".mp3") ||
        normalized.endsWith(".m4a") ||
        normalized.endsWith(".aac") ||
        normalized.endsWith(".flac") ||
        normalized.endsWith(".ogg") ||
        normalized.endsWith(".wav")
}

private fun DownloadTask.estimatedTimeText(): String {
    if (speedBytesPerSecond <= 0 || totalBytes <= downloadedBytes) return "--"
    val seconds = ((totalBytes - downloadedBytes) / speedBytesPerSecond).coerceAtLeast(1)
    return when {
        seconds < 60 -> "${seconds}s"
        seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s"
        else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    }
}

private fun DownloadSource.label(): String = when (this) {
    DownloadSource.PastedLink -> "粘贴链接"
    DownloadSource.SharedLink -> "系统分享"
    DownloadSource.ChatMedia -> "聊天媒体"
}

private fun DownloadStatus.label(): String = when (this) {
    DownloadStatus.Resolving -> "解析中"
    DownloadStatus.Queued -> "等待中"
    DownloadStatus.Downloading -> "下载中"
    DownloadStatus.Paused -> "已暂停"
    DownloadStatus.Exporting -> "保存中"
    DownloadStatus.Completed -> "已完成"
    DownloadStatus.Failed -> "失败"
    DownloadStatus.Cancelled -> "已取消"
}

private fun MembershipVerificationStatus.label(): String = when (this) {
    MembershipVerificationStatus.NotChecked -> "待验证"
    MembershipVerificationStatus.Checking -> "验证中"
    MembershipVerificationStatus.Verified -> "已验证"
    MembershipVerificationStatus.Rejected -> "未授权"
    MembershipVerificationStatus.Error -> "验证失败"
}

private fun buildProgressText(task: DownloadTask): String {
    val byteText = if (task.totalBytes > 0) {
        "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
    } else {
        "正在获取文件信息"
    }
    val speed = task.speedBytesPerSecond.takeIf { it > 0 }?.let {
        " · ${formatBytes(it)}/s"
    }.orEmpty()
    val album = task.itemCount.takeIf { it > 1 }?.let {
        " · ${task.currentItem}/$it 项"
    }.orEmpty()
    val percent = task.totalBytes.takeIf { it > 0 }?.let {
        " · ${(task.progress.coerceIn(0f, 1f) * 100).toInt()}%"
    }.orEmpty()
    val error = task.errorMessage?.let { " · $it" }.orEmpty()
    return byteText + percent + speed + album + error
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    return if (index == 0) {
        "${value.toLong()} ${units[index]}"
    } else {
        String.format(Locale.getDefault(), "%.1f %s", value, units[index])
    }
}
