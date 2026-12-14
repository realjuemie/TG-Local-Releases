package com.tgdownloader.app.ui

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.tgdownloader.app.data.DownloadForegroundService
import com.tgdownloader.app.data.LocalMediaExporter
import com.tgdownloader.app.data.GitHubReleaseUpdater
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tgdownloader.app.data.TdlibTelegramGateway
import com.tgdownloader.app.domain.MembershipVerificationPolicy
import com.tgdownloader.app.domain.MessageLinkParser
import com.tgdownloader.app.domain.parseBatchLinks
import com.tgdownloader.app.domain.matchesSearchSession
import com.tgdownloader.app.domain.model.AppDestination
import com.tgdownloader.app.domain.model.DownloadSource
import com.tgdownloader.app.domain.model.DownloadStatus
import com.tgdownloader.app.domain.model.DownloadTask
import com.tgdownloader.app.domain.model.MembershipVerificationState
import com.tgdownloader.app.domain.model.MembershipVerificationStatus
import com.tgdownloader.app.domain.model.MembershipTier
import com.tgdownloader.app.domain.model.MediaKind
import com.tgdownloader.app.domain.model.TelegramUserProfile
import com.tgdownloader.app.domain.model.TelegramAuthState
import com.tgdownloader.app.domain.model.TelegramChatSummary
import com.tgdownloader.app.domain.model.TelegramMediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.channels.Channel
import com.tgdownloader.app.data.DownloadActionBus
import com.tgdownloader.app.data.MediaCoverLoader
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.tgdownloader.app.domain.model.TelegramChatKind
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

data class MainUiState(
    val destination: AppDestination = AppDestination.Home,
    val linkInput: String = "",
    val linkError: String? = null,
    val tasks: List<DownloadTask> = emptyList(),
    val account: TelegramUserProfile? = null,
    val membership: MembershipVerificationState = MembershipVerificationState(),
    val showUsageNotice: Boolean = true,
    val dontShowUsageNoticeAgain: Boolean = false,
    val selectionMode: Boolean = false,
    val selectedTaskIds: Set<String> = emptySet(),
    val showDeleteDialog: Boolean = false,
    val deleteLocalFiles: Boolean = false,
    val authState: TelegramAuthState = TelegramAuthState.LoggedOut,
    val authInput: String = "",
    val authError: String? = null,
    val authBusy: Boolean = false,
    val editingPhoneNumber: Boolean = false,
    val showAuthorizationRequiredDialog: Boolean = false,
    val showPremiumRequiredDialog: Boolean = false,
    val showMembershipTimeoutDialog: Boolean = false,
    val thumbnailAutoCleanupEnabled: Boolean = true,
    val thumbnailCacheLimitMb: Int = 20,
    val thumbnailCacheSizeBytes: Long = 0L,
    val queueConcurrency: Int = 3,
    val wifiOnly: Boolean = false,
    val autoRetry: Boolean = true,
    val downloadWholeAlbum: Boolean = false,
    val focusedLibraryTaskId: String? = null,
    val chatMedia: ChatMediaBrowserState = ChatMediaBrowserState(),
    val update: AppUpdateState = AppUpdateState(),
)

enum class ChatMediaFilter {
    All,
    Video,
    Photo,
    Document,
}

enum class ChatMediaChatFilter {
    All,
    Group,
    Channel,
    Bot,
    Private,
}

data class ChatMediaBrowserState(
    val chats: List<TelegramChatSummary> = emptyList(),
    val query: String = "",
    /** IDs returned by TDLib's active local/cloud/contact search for [query]. */
    val searchedChatIds: Set<Long> = emptySet(),
    val chatFilter: ChatMediaChatFilter = ChatMediaChatFilter.All,
    val selectedChatId: Long? = null,
    val mediaQuery: String = "",
    val activeMediaQuery: String = "",
    val favoriteChatIds: Set<Long> = emptySet(),
    val recentChatIds: List<Long> = emptyList(),
    val hasMoreChats: Boolean = true,
    val chatListScrollIndex: Int = 0,
    val chatListScrollOffset: Int = 0,
    val mediaScrollIndex: Int = 0,
    val mediaScrollOffset: Int = 0,
    val items: List<TelegramMediaItem> = emptyList(),
    val selectedItemKeys: Set<String> = emptySet(),
    val filter: ChatMediaFilter = ChatMediaFilter.All,
    val loadingChats: Boolean = false,
    val loadingMedia: Boolean = false,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val nextFromMessageId: Long? = null,
    val error: String? = null,
)

enum class UpdateCheckStatus {
    Disabled,
    Checking,
    UpToDate,
    Required,
    Error,
}

enum class UpdateDownloadStatus {
    Idle,
    Downloading,
    Verifying,
    ReadyToInstall,
    Error,
}

data class AppUpdateState(
    val status: UpdateCheckStatus = UpdateCheckStatus.Disabled,
    val latestVersion: String? = null,
    val latestVersionCode: Int? = null,
    val releaseUrl: String? = null,
    val downloadUrl: String? = null,
    val downloadSize: Long? = null,
    val downloadSha256: String? = null,
    val releaseNotes: String? = null,
    val downloadStatus: UpdateDownloadStatus = UpdateDownloadStatus.Idle,
    val downloadedBytes: Long = 0,
    val speedBytesPerSecond: Long = 0,
    val localApkPath: String? = null,
    val downloadError: String? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences(
        PREFERENCES_NAME,
        Application.MODE_PRIVATE,
    )
    private val telegramGateway = TdlibTelegramGateway.getInstance(application)
    private val mediaExporter = LocalMediaExporter(application)
    private val taskHistoryStore = TaskHistoryStore(application)
    private val persistenceRequests = Channel<Unit>(Channel.CONFLATED)
    private val _uiState = MutableStateFlow(
        MainUiState(
            showUsageNotice = !preferences.getBoolean(KEY_USAGE_NOTICE_DISMISSED, false),
            thumbnailAutoCleanupEnabled = preferences.getBoolean(KEY_THUMBNAIL_AUTO_CLEANUP, true),
            thumbnailCacheLimitMb = preferences.getInt(KEY_THUMBNAIL_CACHE_LIMIT_MB, DEFAULT_THUMBNAIL_CACHE_LIMIT_MB),
            tasks = restoreTasks(),
            queueConcurrency = preferences.getInt("queue_concurrency", 3).coerceIn(1, 5),
            wifiOnly = preferences.getBoolean("wifi_only", false),
            autoRetry = preferences.getBoolean("auto_retry", true),
            downloadWholeAlbum = preferences.getBoolean("whole_album", false),
        ),
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    private var lastUpdateCheckAt = 0L
    private val activeFileIds = mutableMapOf<String, Int>()
    private val taskJobs = mutableMapOf<String, Job>()
    private val downloadAttemptIds = mutableMapOf<String, Long>()
    private val downloadCancellationJobs = mutableMapOf<String, Job>()
    private var updateDownloadJob: Job? = null
    private var sessionRefreshJob: Job? = null
    private var membershipVerificationJob: Job? = null
    private var membershipVerificationGeneration = 0L
    private var chatMediaThumbnailJob: Job? = null
    private var chatAvatarJob: Job? = null
    private var chatSearchJob: Job? = null
    private var chatMediaLoadJob: Job? = null
    private var chatMediaRequestGeneration = 0L
    private var chatMediaAutoFillPagesRemaining = 0
    private var chatMediaSeekPagesRemaining = 0
    private var chatMediaSeekFilter: ChatMediaFilter? = null
    private var chatMediaSeekBaselineCount = 0
    private var membershipVerificationStartedAt = 0L
    private val pendingVerificationCallbacks = mutableListOf<() -> Unit>()
    private var pendingVerificationPromptIfRejected = false
    private var lastTaskPersistenceAt = 0L
    private val admittedDownloads = mutableSetOf<String>()
    private val retryCounts = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val networkPausedTaskIds = mutableSetOf<String>()
    private val priorityTaskIds = mutableSetOf<String>()
    private val chatSnapshots = LinkedHashMap<Long, ChatMediaBrowserState>()
    private var chatListLimit = CHAT_LIST_LIMIT
    private var visibleMediaKeys: List<String> = emptyList()
    private var visibleThumbnailJob: Job? = null
    private val previewOwners = java.util.concurrent.ConcurrentHashMap<Int, Long>()
    init {
        DownloadActionBus.handler = ::handleDownloadAction
        viewModelScope.launch {
            while (true) {
                delay(2_000L)
                if (_uiState.value.wifiOnly && !isWifiConnected()) {
                    _uiState.value.tasks.filter { it.status == DownloadStatus.Downloading }.forEach { task ->
                        pause(task.id)
                        networkPausedTaskIds.add(task.id)
                    }
                } else if (networkPausedTaskIds.isNotEmpty()) {
                    val ids = networkPausedTaskIds.toList()
                    networkPausedTaskIds.clear()
                    ids.forEach(::resume)
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            for (ignored in persistenceRequests) {
                runCatching { taskHistoryStore.save(_uiState.value.tasks, ::encodeTask) }.onFailure {
                    showDownloadQueuedFeedback("任务记录保存失败，请检查存储空间")
                }
            }
        }
        // 删除 0.3.0 及更早版本可能保留的机器人 Token。
        preferences.edit().remove("bot_token").apply()
        checkForUpdates(force = true)
        viewModelScope.launch {
            telegramGateway.authState.collect { auth ->
                _uiState.update {
                    it.copy(
                        authState = auth,
                        authBusy = false,
                        authError = (auth as? TelegramAuthState.Error)?.message,
                        editingPhoneNumber = if (
                            auth == TelegramAuthState.WaitingForPhone ||
                            auth is TelegramAuthState.LoggedIn
                        ) {
                            false
                        } else {
                            it.editingPhoneNumber
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            telegramGateway.profile.collect { profile ->
                if (profile == null) {
                    chatSnapshots.clear()
                    invalidateMembershipVerification()
                    stopDownloadsForAccountChange(newAccountId = null)
                    _uiState.update {
                        it.copy(
                            destination = if (it.destination == AppDestination.ChatMedia) {
                                AppDestination.Home
                            } else {
                                it.destination
                            },
                            account = null,
                            membership = MembershipVerificationState(),
                            chatMedia = ChatMediaBrowserState(),
                        )
                    }
                } else if (_uiState.value.account?.id != profile.id) {
                    onTelegramLoginSuccess(profile)
                } else {
                    _uiState.update { it.copy(account = profile) }
                }
            }
        }
        viewModelScope.launch {
            telegramGateway.authorizedGroupMembershipUpdates.collect { isMember ->
                if (!isMember && _uiState.value.account != null) {
                    revokeActiveDownloads()
                }
            }
        }
        cleanupThumbnailCacheIfNeeded()
    }

    override fun onCleared() {
        super.onCleared()
    }

    fun setQueueConcurrency(value: Int) {
        val count = value.coerceIn(1, 5)
        preferences.edit().putInt("queue_concurrency", count).apply()
        _uiState.update { it.copy(queueConcurrency = count) }
    }

    fun setWifiOnly(value: Boolean) {
        preferences.edit().putBoolean("wifi_only", value).apply()
        _uiState.update { it.copy(wifiOnly = value) }
    }

    fun setAutoRetry(value: Boolean) {
        preferences.edit().putBoolean("auto_retry", value).apply()
        _uiState.update { it.copy(autoRetry = value) }
    }

    fun setDownloadWholeAlbum(value: Boolean) {
        preferences.edit().putBoolean("whole_album", value).apply()
        _uiState.update { it.copy(downloadWholeAlbum = value) }
    }

    fun pauseAllDownloads() {
        networkPausedTaskIds.clear()
        _uiState.value.tasks.filter { it.status in ACTIVE_DOWNLOAD_STATUSES }.forEach { pause(it.id) }
    }

    fun resumeAllDownloads() {
        _uiState.value.tasks.filter { it.status == DownloadStatus.Paused }.forEach { resume(it.id) }
    }

    fun prioritizeTask(taskId: String) {
        priorityTaskIds.add(taskId)
        showDownloadQueuedFeedback("已设为优先下载，将在当前下载空出名额后开始")
    }

    fun handleDownloadAction(command: String, taskId: String?) {
        when (command) {
            "pause_all", "timeout" -> {
                pauseAllDownloads()
                if (command == "timeout") {
                    updateDownloadJob?.cancel()
                    _uiState.update { it.copy(update = it.update.copy(downloadStatus = UpdateDownloadStatus.Error, downloadError = "系统后台时限已到，请返回应用重新下载更新")) }
                    showDownloadQueuedFeedback("系统后台时限已到，任务已暂停，返回应用后可继续")
                }
            }
            "resume_all" -> resumeAllDownloads()
            "pause" -> taskId?.let(::pause)
            "resume" -> taskId?.let(::resume)
            "retry" -> taskId?.let(::retry)
            "cancel", "cancel_all" -> {
                val ids = _uiState.value.tasks.filter { it.status in ACTIVE_DOWNLOAD_STATUSES || it.status == DownloadStatus.Paused }
                    .filter { command == "cancel_all" || it.id == taskId }.map { it.id }
                ids.forEach { pause(it) }
                _uiState.update { it.copy(tasks = it.tasks.map { task -> if (task.id in ids) task.copy(status = DownloadStatus.Cancelled) else task }) }
                persistTasks()
            }
            "open_completed" -> _uiState.update { it.copy(destination = AppDestination.Library, focusedLibraryTaskId = taskId) }
            "open_failed" -> navigate(AppDestination.Tasks)
        }
    }

    private fun isWifiConnected(): Boolean = runCatching {
        val manager = getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java)
        manager.getNetworkCapabilities(manager.activeNetwork)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
    }.getOrDefault(false)

    /** Admission is serialized on the main dispatcher; waiting tasks never consume a slot. */
    private suspend fun <T> withDownloadSlot(taskId: String, block: suspend () -> T): T {
        while (true) {
            val state = _uiState.value
            val priorityWaiting = state.tasks.any { it.id in priorityTaskIds && it.status in ACTIVE_DOWNLOAD_STATUSES && it.id !in admittedDownloads }
            if ((!state.wifiOnly || isWifiConnected()) && admittedDownloads.size < state.queueConcurrency &&
                (!priorityWaiting || taskId in priorityTaskIds)) break
            delay(250L)
        }
        admittedDownloads.add(taskId)
        priorityTaskIds.remove(taskId)
        try { return block() } finally { admittedDownloads.remove(taskId) }
    }

    fun setSelectedChatMedia(keys: Set<String>) {
        _uiState.update { state ->
            val valid = state.chatMedia.items.mapTo(HashSet()) { it.key() }
            state.copy(chatMedia = state.chatMedia.copy(selectedItemKeys = keys.intersect(valid)))
        }
    }

    suspend fun previewChatMedia(item: TelegramMediaItem): String {
        check(hasPremiumChatAccess() && _uiState.value.account != null) { "请先完成高级会员授权验证" }
        item.cachedLocalPath?.takeIf { File(it).isFile }?.let { return it }
        val accountId = _uiState.value.account?.id
        if (accountId != null) previewOwners[item.fileId] = accountId
        val result = try {
            withTimeout(120_000L) {
                telegramGateway.cacheForPlayback(item.fileId).first { it.completed && !it.localPath.isNullOrBlank() }
            }
        } finally {
            if (_uiState.value.tasks.none { it.telegramFileId == item.fileId && it.status in ACTIVE_DOWNLOAD_STATUSES }) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    runCatching { telegramGateway.cancelDownload(item.fileId) }
                }
            }
        }
        check(accountId == _uiState.value.account?.id && hasPremiumChatAccess()) { "账号或授权状态已变化" }
        return requireNotNull(result.localPath)
    }

    fun releasePreviewMedia(item: TelegramMediaItem, deferForExternalViewer: Boolean = false) {
        val owner = previewOwners.remove(item.fileId) ?: return
        viewModelScope.launch {
            if (deferForExternalViewer) delay(60_000L)
            if (owner != _uiState.value.account?.id || previewOwners.containsKey(item.fileId)) return@launch
            // Only TDLib's temporary source is released. Exported library files are never touched.
            if (_uiState.value.tasks.none { it.telegramFileId == item.fileId && it.status in ACTIVE_DOWNLOAD_STATUSES }) {
                runCatching { telegramGateway.cancelDownload(item.fileId) }
                deleteTelegramCacheIfUnshared("preview", item.fileId)
            }
        }
    }

    fun refreshChatMediaThumbnail(item: TelegramMediaItem) {
        viewModelScope.launch(Dispatchers.IO) {
        item.thumbnailFileId?.let { runCatching { telegramGateway.invalidateThumbnail(it) } }
        _uiState.update { state -> state.copy(chatMedia = state.chatMedia.copy(items = state.chatMedia.items.map {
            if (it.key() == item.key()) it.copy(thumbnailLocalPath = null) else it
        })) }
        val chatId = _uiState.value.chatMedia.selectedChatId ?: return@launch
        loadChatMediaThumbnails(chatId, chatMediaRequestGeneration)
        }
    }

    fun setThumbnailAutoCleanupEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_THUMBNAIL_AUTO_CLEANUP, enabled).apply()
        _uiState.update { it.copy(thumbnailAutoCleanupEnabled = enabled) }
        if (enabled) cleanupThumbnailCacheIfNeeded()
    }

    fun setThumbnailCacheLimitMb(limitMb: Int) {
        val normalized = limitMb.coerceIn(MIN_THUMBNAIL_CACHE_LIMIT_MB, MAX_THUMBNAIL_CACHE_LIMIT_MB)
        preferences.edit().putInt(KEY_THUMBNAIL_CACHE_LIMIT_MB, normalized).apply()
        _uiState.update { it.copy(thumbnailCacheLimitMb = normalized) }
        if (_uiState.value.thumbnailAutoCleanupEnabled) cleanupThumbnailCacheIfNeeded()
    }

    fun cleanupThumbnailCacheNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val size = runCatching {
                // Manual cleanup is intentionally destructive: remove every app-owned
                // thumbnail, regardless of the automatic cleanup threshold.
                MediaCoverLoader.clear(getApplication())
                telegramGateway.cleanupThumbnailCache(0L)
            }.getOrDefault(state.thumbnailCacheSizeBytes)
            _uiState.update { current -> current.copy(thumbnailCacheSizeBytes = size, chatMedia = current.chatMedia.copy(
                chats = current.chatMedia.chats.map { it.copy(avatarLocalPath = null) },
                items = current.chatMedia.items.map { it.copy(thumbnailLocalPath = null) },
            )) }
            showDownloadQueuedFeedback("已清理全部封面缓存，再次浏览时会自动获取")
        }
    }

    private fun cleanupThumbnailCacheIfNeeded() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val maxBytes = if (state.thumbnailAutoCleanupEnabled) {
                state.thumbnailCacheLimitMb.toLong() * BYTES_PER_MEGABYTE
            } else {
                Long.MAX_VALUE
            }
            val size = runCatching {
                val telegramSize = telegramGateway.cleanupThumbnailCache(if (maxBytes == Long.MAX_VALUE) maxBytes else maxBytes / 2)
                MediaCoverLoader.trim(getApplication(), (maxBytes - telegramSize).coerceAtLeast(0))
                telegramSize + MediaCoverLoader.cacheBytes(getApplication())
            }
                .getOrDefault(state.thumbnailCacheSizeBytes)
            _uiState.update { current -> current.copy(thumbnailCacheSizeBytes = size, chatMedia = current.chatMedia.copy(
                chats = current.chatMedia.chats.map { if (it.avatarLocalPath != null && !File(it.avatarLocalPath).isFile) it.copy(avatarLocalPath = null) else it },
                items = current.chatMedia.items.map { if (it.thumbnailLocalPath != null && !File(it.thumbnailLocalPath).isFile) it.copy(thumbnailLocalPath = null) else it },
            )) }
        }
    }

    fun navigate(destination: AppDestination) {
        if (destination == AppDestination.ChatMedia) {
            openChatMedia()
            return
        }
        _uiState.update { it.copy(destination = destination) }
    }

    fun clearLibraryFocus() { _uiState.update { it.copy(focusedLibraryTaskId = null) } }

    /**
     * 群聊 / 机器人媒体的统一入口。任何 UI 都必须经过这里，避免直接导航绕过授权。
     */
    fun openChatMedia() {
        val state = _uiState.value
        if (state.account == null) {
            _uiState.update {
                it.copy(
                    destination = AppDestination.TelegramLogin,
                    authError = null,
                )
            }
            return
        }
        verifyMembership(
            force = false,
            showPromptIfRejected = true,
            onVerified = {
                if (hasPremiumChatAccess()) {
                    _uiState.update { it.copy(destination = AppDestination.ChatMedia) }
                    loadChatMediaChats()
                } else {
                    _uiState.update { it.copy(showPremiumRequiredDialog = true) }
                }
            },
        )
    }

    fun updateChatMediaQuery(value: String) {
        val query = value.trimStart()
        chatSearchJob?.cancel()
        _uiState.update {
            it.copy(
                chatMedia = it.chatMedia.copy(
                    query = query,
                    searchedChatIds = emptySet(),
                ),
            )
        }
        if (query.isBlank()) return
        chatSearchJob = viewModelScope.launch {
            delay(CHAT_SEARCH_DEBOUNCE_MILLIS)
            val normalized = query.trim()
            val matches = runCatching {
                telegramGateway.searchDownloadableChats(normalized, CHAT_SEARCH_LIMIT,
                    kind = when (_uiState.value.chatMedia.chatFilter) {
                        ChatMediaChatFilter.All -> null
                        ChatMediaChatFilter.Group -> TelegramChatKind.Group
                        ChatMediaChatFilter.Channel -> TelegramChatKind.Channel
                        ChatMediaChatFilter.Bot -> TelegramChatKind.Bot
                        ChatMediaChatFilter.Private -> TelegramChatKind.Private
                    },
                )
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                _uiState.update { current ->
                    if (current.chatMedia.query.trim() != normalized) current else current.copy(
                        chatMedia = current.chatMedia.copy(error = "搜索失败，请检查网络后重试"),
                    )
                }
                return@launch
            }
            _uiState.update { current ->
                // Discard a slow result after the user has already changed the query.
                if (current.chatMedia.query.trim() != normalized) return@update current
                val previousById = current.chatMedia.chats.associateBy(TelegramChatSummary::id)
                val merged = (current.chatMedia.chats + matches.map { match ->
                    val previous = previousById[match.id]
                    if (previous == null) match else match.copy(
                        avatarLocalPath = previous.avatarLocalPath,
                    )
                }).distinctBy(TelegramChatSummary::id)
                    .sortedByDescending(TelegramChatSummary::lastMessageDate)
                current.copy(
                    chatMedia = current.chatMedia.copy(
                        chats = merged,
                        searchedChatIds = matches.mapTo(mutableSetOf(), TelegramChatSummary::id),
                    ),
                )
            }
            loadChatAvatars()
        }
    }

    fun setChatMediaChatFilter(filter: ChatMediaChatFilter) {
        _uiState.update { it.copy(chatMedia = it.chatMedia.copy(chatFilter = filter, chatListScrollIndex = 0, chatListScrollOffset = 0)) }
        if (_uiState.value.chatMedia.query.isNotBlank()) updateChatMediaQuery(_uiState.value.chatMedia.query)
        loadChatAvatars()
    }

    fun loadMoreChats() {
        if (_uiState.value.chatMedia.loadingChats) return
        chatListLimit += CHAT_LIST_LIMIT
        loadChatMediaChats(force = true)
    }

    fun toggleFavoriteChat(chatId: Long) {
        _uiState.update { state ->
            val favorites = state.chatMedia.favoriteChatIds.toMutableSet()
            if (!favorites.add(chatId)) favorites.remove(chatId)
            preferences.edit().putStringSet("favorite_chats_${state.account?.id}", favorites.map(Long::toString).toSet()).apply()
            state.copy(chatMedia = state.chatMedia.copy(favoriteChatIds = favorites))
        }
    }

    fun saveChatScrollPosition(index: Int, offset: Int) {
        val changed = _uiState.value.chatMedia.chatListScrollIndex != index
        _uiState.update { it.copy(chatMedia = it.chatMedia.copy(chatListScrollIndex = index, chatListScrollOffset = offset)) }
        if (changed && index % 8 == 0) loadChatAvatars()
    }

    fun saveMediaScrollPosition(index: Int, offset: Int) {
        _uiState.update { it.copy(chatMedia = it.chatMedia.copy(mediaScrollIndex = index, mediaScrollOffset = offset)) }
    }

    fun onVisibleMediaKeys(keys: List<String>) {
        if (keys == visibleMediaKeys && _uiState.value.chatMedia.items.none {
            it.key() in keys && it.thumbnailFileId != null && it.thumbnailLocalPath == null
        }) return
        visibleMediaKeys = keys.distinct().take(48)
        visibleThumbnailJob?.cancel()
        visibleThumbnailJob = viewModelScope.launch {
            delay(100L)
            val browser = _uiState.value.chatMedia
            val missing = browser.items.any { it.key() in visibleMediaKeys && it.thumbnailFileId != null && it.thumbnailLocalPath == null }
            if (missing) browser.selectedChatId?.let { loadChatMediaThumbnails(it, chatMediaRequestGeneration) }
        }
    }

    fun loadChatMediaChats(force: Boolean = false) {
        val state = _uiState.value
        if (state.account == null || !hasPremiumChatAccess(state)) {
            openChatMedia()
            return
        }
        if (state.chatMedia.loadingChats) return
        if (!force && state.chatMedia.chats.isNotEmpty()) return
        chatAvatarJob?.cancel()
        _uiState.update {
            it.copy(chatMedia = it.chatMedia.copy(loadingChats = true, error = null))
        }
        viewModelScope.launch {
            if (_uiState.value.chatMedia.chats.isEmpty()) {
                runCatching { telegramGateway.getKnownDownloadableChats(chatListLimit) }.getOrNull()?.let { known ->
                    _uiState.update { it.copy(chatMedia = it.chatMedia.copy(chats = known)) }
                }
            }
            runCatching { telegramGateway.getDownloadableChats(chatListLimit) }
                .onSuccess { chats ->
                    _uiState.update { current ->
                        val selected = current.chatMedia.selectedChatId
                            ?.takeIf { id -> chats.any { it.id == id } }
                        current.copy(
                            chatMedia = current.chatMedia.copy(
                                chats = chats,
                                searchedChatIds = emptySet(),
                                selectedChatId = selected,
                                loadingChats = false,
                                hasMoreChats = chats.size >= chatListLimit,
                                error = null,
                            ),
                        )
                    }
                    loadChatAvatars()
                    // A manual refresh replaces the ordered base snapshot. Re-run
                    // an active server query so remote-only private chats/bots are
                    // not temporarily lost until the user edits the search text.
                    _uiState.value.chatMedia.query.takeIf(String::isNotBlank)?.let { query ->
                        updateChatMediaQuery(query)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            chatMedia = it.chatMedia.copy(
                                loadingChats = false,
                                error = error.message ?: "聊天列表加载失败",
                            ),
                        )
                    }
                }
        }
    }

    /**
     * Resolve small chat photos after the list is already visible. The inline
     * minithumbnail is shown immediately, then each app-owned cached photo replaces
     * it without making chat-list loading wait on the network.
     */
    private fun loadChatAvatars() {
        chatAvatarJob?.cancel()
        chatAvatarJob = viewModelScope.launch(Dispatchers.IO) {
        val browser = _uiState.value.chatMedia
        val avatarFileIds = browser.chats
            .asSequence()
            .filter { chat -> when (browser.chatFilter) {
                ChatMediaChatFilter.All -> true
                ChatMediaChatFilter.Group -> chat.kind == TelegramChatKind.Group
                ChatMediaChatFilter.Channel -> chat.kind == TelegramChatKind.Channel
                ChatMediaChatFilter.Bot -> chat.kind == TelegramChatKind.Bot
                ChatMediaChatFilter.Private -> chat.kind == TelegramChatKind.Private
            } }
            .filter { browser.query.isBlank() || it.id in browser.searchedChatIds || it.title.contains(browser.query.trim(), ignoreCase = true) }
            .sortedWith(compareByDescending<TelegramChatSummary> { it.id in browser.favoriteChatIds }.thenByDescending { it.lastMessageDate })
            .drop((browser.chatListScrollIndex - 8).coerceAtLeast(0))
            .take(80)
            .filter { chat ->
                chat.avatarLocalPath
                    ?.takeIf(String::isNotBlank)
                    ?.let { File(it).isFile } != true
            }
            .mapNotNull(TelegramChatSummary::avatarFileId)
            .filter { it > 0 }
            .distinct()
            .toList()
        if (avatarFileIds.isEmpty()) return@launch
        val permits = Semaphore(3)
        coroutineScope { avatarFileIds.map { fileId -> async {
            permits.withPermit {
                val localPath = runCatching {
                    withTimeout(20_000L) { telegramGateway.downloadThumbnail(fileId) }
                }.getOrNull() ?: return@withPermit
                _uiState.update { current ->
                    current.copy(
                        chatMedia = current.chatMedia.copy(
                            chats = current.chatMedia.chats.map { chat ->
                                if (chat.avatarFileId == fileId) {
                                    chat.copy(avatarLocalPath = localPath)
                                } else {
                                    chat
                                }
                            },
                        ),
                    )
                }
            }
        } }.awaitAll() }
            cleanupThumbnailCacheIfNeeded()
        }
    }

    fun selectChatMediaChat(chatId: Long) {
        visibleMediaKeys = emptyList()
        visibleThumbnailJob?.cancel()
        val chat = _uiState.value.chatMedia.chats.firstOrNull { it.id == chatId } ?: return
        chatMediaRequestGeneration += 1L
        val requestGeneration = chatMediaRequestGeneration
        chatMediaLoadJob?.cancel()
        chatMediaThumbnailJob?.cancel()
        chatMediaAutoFillPagesRemaining = 0
        resetChatMediaSeek()
        val cached = chatSnapshots.remove(chatId)
        val recentIds = (listOf(chatId) + _uiState.value.chatMedia.recentChatIds).distinct().take(20)
        preferences.edit().putString("recent_chats_${_uiState.value.account?.id}", recentIds.joinToString(",")).apply()
        _uiState.update {
            it.copy(
                chatMedia = (cached?.copy(
                    chats = it.chatMedia.chats,
                    query = it.chatMedia.query,
                    chatFilter = it.chatMedia.chatFilter,
                    searchedChatIds = it.chatMedia.searchedChatIds,
                    chatListScrollIndex = it.chatMedia.chatListScrollIndex,
                    chatListScrollOffset = it.chatMedia.chatListScrollOffset,
                    favoriteChatIds = it.chatMedia.favoriteChatIds,
                    recentChatIds = (listOf(chatId) + it.chatMedia.recentChatIds).distinct().take(20),
                    loadingMedia = false, loadingMore = false,
                ) ?: it.chatMedia.copy(
                    selectedChatId = chatId,
                    mediaQuery = "",
                    activeMediaQuery = "",
                    mediaScrollIndex = 0,
                    mediaScrollOffset = 0,
                    recentChatIds = (listOf(chatId) + it.chatMedia.recentChatIds).distinct().take(20),
                    items = emptyList(),
                    selectedItemKeys = emptySet(),
                    loadingMedia = false,
                    loadingMore = false,
                    hasMore = false,
                    nextFromMessageId = null,
                    error = null,
                )),
            )
        }
        if (cached != null && cached.items.isNotEmpty()) {
            loadChatMediaThumbnails(chatId, requestGeneration)
            return
        }
        // Pass the selected id explicitly. This avoids waiting for a second click when the
        // composable and a previous media request are both reacting to the old selection.
        loadChatMediaPage(
            loadMore = false,
            requestedChatId = chat.id,
            requestGeneration = requestGeneration,
        )
    }

    fun closeSelectedChatMedia() {
        val snapshot = _uiState.value.chatMedia
        snapshot.selectedChatId?.let { chatId ->
            chatSnapshots[chatId] = snapshot.copy(selectedItemKeys = emptySet(), loadingMedia = false, loadingMore = false)
            while (chatSnapshots.size > 5) chatSnapshots.remove(chatSnapshots.keys.first())
        }
        chatMediaRequestGeneration += 1L
        chatMediaLoadJob?.cancel()
        chatMediaThumbnailJob?.cancel()
        chatMediaAutoFillPagesRemaining = 0
        resetChatMediaSeek()
        _uiState.update {
            it.copy(
                chatMedia = it.chatMedia.copy(
                    selectedChatId = null,
                    mediaQuery = "",
                    activeMediaQuery = "",
                    items = emptyList(),
                    selectedItemKeys = emptySet(),
                    filter = ChatMediaFilter.All,
                    loadingMedia = false,
                    loadingMore = false,
                    hasMore = false,
                    nextFromMessageId = null,
                    error = null,
                ),
            )
        }
    }

    fun setChatMediaFilter(filter: ChatMediaFilter) {
        resetChatMediaSeek()
        _uiState.update { it.copy(chatMedia = it.chatMedia.copy(filter = filter)) }
        if (filter != ChatMediaFilter.All) {
            chatMediaAutoFillPagesRemaining = CHAT_MEDIA_FILTER_AUTO_FILL_PAGES
            continueChatMediaAutoFill(filter)
        } else {
            chatMediaAutoFillPagesRemaining = 0
        }
        _uiState.value.chatMedia.selectedChatId?.let { loadChatMediaThumbnails(it, chatMediaRequestGeneration) }
    }

    fun loadMoreChatMedia() {
        if (_uiState.value.chatMedia.activeMediaQuery.isNotBlank()) {
            loadMoreChatMediaSearch()
            return
        }
        chatMediaAutoFillPagesRemaining = 0
        val browser = _uiState.value.chatMedia
        if (browser.filter != ChatMediaFilter.All) {
            chatMediaSeekFilter = browser.filter
            chatMediaSeekBaselineCount = browser.visibleItemCount(browser.filter)
            chatMediaSeekPagesRemaining = CHAT_MEDIA_MANUAL_SEEK_PAGES
        } else {
            resetChatMediaSeek()
        }
        loadChatMediaPage(loadMore = true, requestGeneration = chatMediaRequestGeneration)
    }

    fun refreshSelectedChatMedia() {
        if (_uiState.value.chatMedia.activeMediaQuery.isNotBlank()) {
            searchSelectedChatMedia(_uiState.value.chatMedia.activeMediaQuery)
            return
        }
        val chatId = _uiState.value.chatMedia.selectedChatId ?: return
        chatMediaRequestGeneration += 1L
        val requestGeneration = chatMediaRequestGeneration
        chatMediaLoadJob?.cancel()
        chatMediaThumbnailJob?.cancel()
        chatMediaAutoFillPagesRemaining = 0
        resetChatMediaSeek()
        // Cancellation is cooperative. The cancelled request deliberately cannot
        // update a newer generation, so release its loading flags here before the
        // replacement request passes loadChatMediaPage's re-entry guard. Keep the
        // old items visible until the refreshed first page succeeds.
        _uiState.update { current ->
            current.copy(
                chatMedia = current.chatMedia.copy(
                    loadingMedia = false,
                    loadingMore = false,
                    error = null,
                ),
            )
        }
        loadChatMediaPage(
            loadMore = false,
            requestedChatId = chatId,
            requestGeneration = requestGeneration,
        )
    }

    fun jumpChatMediaDate(epochSeconds: Int) {
        if (!hasPremiumChatAccess()) { openChatMedia(); return }
        val chatId = _uiState.value.chatMedia.selectedChatId ?: return
        chatMediaRequestGeneration += 1
        val generation = chatMediaRequestGeneration
        chatMediaLoadJob?.cancel()
        chatMediaThumbnailJob?.cancel()
        chatMediaAutoFillPagesRemaining = 0
        resetChatMediaSeek()
        _uiState.update { it.copy(chatMedia = it.chatMedia.copy(
            mediaQuery = "", activeMediaQuery = "", loadingMedia = true, loadingMore = false, error = null,
        )) }
        chatMediaLoadJob = viewModelScope.launch {
            runCatching { telegramGateway.getChatMediaAroundDate(chatId, epochSeconds, CHAT_HISTORY_PAGE_SIZE) }
                .onSuccess { page ->
                    if (generation != chatMediaRequestGeneration || _uiState.value.chatMedia.selectedChatId != chatId) return@onSuccess
                    _uiState.update { it.copy(chatMedia = it.chatMedia.copy(
                        items = replaceChatMediaItemsPreservingMetadata(page.items, it.chatMedia.items),
                        selectedItemKeys = emptySet(), loadingMedia = false, loadingMore = false,
                        hasMore = page.hasMore, nextFromMessageId = page.nextFromMessageId,
                        mediaScrollIndex = 0, mediaScrollOffset = 0,
                    )) }
                    loadChatMediaThumbnails(chatId, generation)
                    continueChatMediaAutoFill(_uiState.value.chatMedia.filter)
                }.onFailure { error ->
                    if (error is CancellationException || generation != chatMediaRequestGeneration) return@onFailure
                    _uiState.update { it.copy(chatMedia = it.chatMedia.copy(loadingMedia = false, error = error.message ?: "跳转日期失败，请重试")) }
                }
        }
    }

    fun updateChatMediaMediaQuery(value: String) {
        _uiState.update { it.copy(chatMedia = it.chatMedia.copy(mediaQuery = value)) }
    }

    fun searchSelectedChatMedia(query: String = _uiState.value.chatMedia.mediaQuery) {
        val browser = _uiState.value.chatMedia
        val chatId = browser.selectedChatId ?: return
        val normalized = query.trim()
        chatMediaRequestGeneration += 1L
        val requestGeneration = chatMediaRequestGeneration
        chatMediaLoadJob?.cancel()
        chatMediaThumbnailJob?.cancel()
        resetChatMediaSeek()
        chatMediaAutoFillPagesRemaining = 0
        _uiState.update {
            it.copy(
                chatMedia = it.chatMedia.copy(
                    mediaQuery = normalized,
                    activeMediaQuery = normalized,
                    mediaScrollIndex = 0,
                    mediaScrollOffset = 0,
                    // Keep the last successful page visible while the replacement
                    // request is in flight. Apart from avoiding a blank flash, this
                    // lets a failed refresh retain usable previews and gives the
                    // fresh page a source from which to reuse downloaded thumbnails.
                    loadingMedia = false,
                    loadingMore = false,
                    hasMore = false,
                    nextFromMessageId = null,
                    error = null,
                ),
            )
        }
        if (normalized.isBlank()) {
            loadChatMediaPage(
                loadMore = false,
                requestedChatId = chatId,
                requestGeneration = requestGeneration,
            )
        } else {
            loadChatMediaSearchPage(
                loadMore = false,
                requestedChatId = chatId,
                requestGeneration = requestGeneration,
            )
        }
    }

    private fun loadMoreChatMediaSearch() {
        val browser = _uiState.value.chatMedia
        if (browser.activeMediaQuery.isBlank() || !browser.hasMore || browser.nextFromMessageId == null) return
        loadChatMediaSearchPage(
            loadMore = true,
            requestGeneration = chatMediaRequestGeneration,
        )
    }

    private fun loadChatMediaSearchPage(
        loadMore: Boolean,
        requestedChatId: Long? = null,
        requestGeneration: Long = chatMediaRequestGeneration,
    ) {
        val browser = _uiState.value.chatMedia
        val chatId = requestedChatId ?: browser.selectedChatId ?: return
        val query = browser.activeMediaQuery.trim()
        if (query.isBlank()) return
        if (browser.loadingMedia || browser.loadingMore) return
        if (loadMore && (!browser.hasMore || browser.nextFromMessageId == null)) return
        _uiState.update {
            it.copy(
                chatMedia = it.chatMedia.copy(
                    loadingMedia = !loadMore,
                    loadingMore = loadMore,
                    error = null,
                ),
            )
        }
        val request = viewModelScope.launch {
            runCatching {
                telegramGateway.searchChatMedia(
                    chatId = chatId,
                    query = query,
                    fromMessageId = if (loadMore) browser.nextFromMessageId ?: 0 else 0,
                    limit = CHAT_HISTORY_PAGE_SIZE,
                )
            }.onSuccess { page ->
                _uiState.update { current ->
                    if (!matchesSearchSession(requestGeneration, chatMediaRequestGeneration, chatId,
                            current.chatMedia.selectedChatId, query, current.chatMedia.activeMediaQuery)) {
                        return@update current
                    }
                    val merged = if (loadMore) {
                        mergeChatMediaItems(current.chatMedia.items, page.items)
                    } else {
                        replaceChatMediaItemsPreservingMetadata(
                            fresh = page.items,
                            previous = current.chatMedia.items,
                        )
                    }
                    current.copy(
                        chatMedia = current.chatMedia.copy(
                            items = merged,
                            selectedItemKeys = if (!loadMore) {
                                emptySet()
                            } else {
                                current.chatMedia.selectedItemKeys
                            },
                            loadingMedia = false,
                            loadingMore = false,
                            hasMore = page.hasMore,
                            nextFromMessageId = page.nextFromMessageId,
                            error = null,
                        ),
                    )
                }
                if (
                    requestGeneration != chatMediaRequestGeneration ||
                    _uiState.value.chatMedia.selectedChatId != chatId ||
                    _uiState.value.chatMedia.activeMediaQuery != query
                ) return@onSuccess
                loadChatMediaThumbnails(chatId, requestGeneration)
            }.onFailure { error ->
                if (
                    error is CancellationException ||
                    requestGeneration != chatMediaRequestGeneration ||
                    _uiState.value.chatMedia.selectedChatId != chatId ||
                    _uiState.value.chatMedia.activeMediaQuery != query
                ) return@onFailure
                _uiState.update {
                    it.copy(
                        chatMedia = it.chatMedia.copy(
                            loadingMedia = false,
                            loadingMore = false,
                            error = error.message ?: "搜索消息失败",
                        ),
                    )
                }
            }
        }
        chatMediaLoadJob = request
    }

    private fun loadChatMediaPage(
        loadMore: Boolean,
        requestedChatId: Long? = null,
        requestGeneration: Long = chatMediaRequestGeneration,
    ) {
        val browser = _uiState.value.chatMedia
        val chatId = requestedChatId ?: browser.selectedChatId ?: return
        if (!hasPremiumChatAccess()) {
            openChatMedia()
            return
        }
        if (browser.loadingMedia || browser.loadingMore) return
        if (loadMore && (!browser.hasMore || browser.nextFromMessageId == null)) return
        _uiState.update {
            it.copy(
                chatMedia = it.chatMedia.copy(
                    loadingMedia = !loadMore,
                    loadingMore = loadMore,
                    error = null,
                ),
            )
        }
        val request = viewModelScope.launch {
            runCatching {
                telegramGateway.getChatMedia(
                    chatId = chatId,
                    fromMessageId = if (loadMore) browser.nextFromMessageId ?: 0 else 0,
                    limit = CHAT_HISTORY_PAGE_SIZE,
                )
            }.onSuccess { page ->
                _uiState.update { current ->
                    if (
                        requestGeneration != chatMediaRequestGeneration ||
                        current.chatMedia.selectedChatId != chatId
                    ) return@update current
                    val merged = if (loadMore) {
                        mergeChatMediaItems(current.chatMedia.items, page.items)
                    } else {
                        // Refresh is a new pagination session. Replace the visible
                        // page and use its cursor; never carry an older cursor into
                        // the next-page request.
                        replaceChatMediaItemsPreservingMetadata(
                            fresh = page.items,
                            previous = current.chatMedia.items,
                        )
                    }
                    current.copy(
                        chatMedia = current.chatMedia.copy(
                            items = merged,
                            selectedItemKeys = if (loadMore) {
                                current.chatMedia.selectedItemKeys
                            } else {
                                emptySet()
                            },
                            loadingMedia = false,
                            loadingMore = false,
                            hasMore = page.hasMore,
                            nextFromMessageId = page.nextFromMessageId,
                            error = null,
                        ),
                    )
                }
                if (
                    requestGeneration != chatMediaRequestGeneration ||
                    _uiState.value.chatMedia.selectedChatId != chatId
                ) return@onSuccess
                loadChatMediaThumbnails(chatId, requestGeneration)
                if (!continueChatMediaSeek()) {
                    continueChatMediaAutoFill(_uiState.value.chatMedia.filter)
                }
            }.onFailure { error ->
                if (
                    error is CancellationException ||
                    requestGeneration != chatMediaRequestGeneration ||
                    _uiState.value.chatMedia.selectedChatId != chatId
                ) return@onFailure
                _uiState.update {
                    it.copy(
                        chatMedia = it.chatMedia.copy(
                            loadingMedia = false,
                            loadingMore = false,
                            error = error.message ?: "媒体加载失败",
                        ),
                    )
                }
            }
        }
        chatMediaLoadJob = request
    }

    private fun loadChatMediaThumbnails(
        chatId: Long,
        requestGeneration: Long,
    ) {
        // Always rescan the merged state. This makes a restarted/cancelled worker pick
        // up thumbnails from every loaded page, not only the most recent page.
        chatMediaThumbnailJob?.cancel()
        chatMediaThumbnailJob = viewModelScope.launch(Dispatchers.IO) {
        val browserSnapshot = _uiState.value.chatMedia
        val orderedItems = browserSnapshot.items.filter { item -> when (browserSnapshot.filter) {
                ChatMediaFilter.All -> true
                ChatMediaFilter.Video -> item.kind == MediaKind.Video
                ChatMediaFilter.Photo -> item.kind == MediaKind.Photo
                ChatMediaFilter.Document -> item.kind == MediaKind.Document
            } }
        val positions = orderedItems.mapIndexed { index, item -> item.key() to index }.toMap()
        val thumbnailRequests = orderedItems.asSequence()
            .filter { item ->
                item.thumbnailLocalPath.isNullOrBlank() ||
                    !File(item.thumbnailLocalPath!!).isFile
            }
            .mapNotNull { item ->
                item.thumbnailFileId
                    ?.takeIf { it > 0 }
                    ?.let { fileId -> ThumbnailRequest(item.key(), fileId) }
            }
            .distinctBy { it.itemKey }
            .sortedBy { request ->
                thumbnailPriority(request.itemKey, visibleMediaKeys, positions, browserSnapshot.mediaScrollIndex)
            }
            .take(80)
            .toList()
        if (thumbnailRequests.isEmpty()) {
            cleanupThumbnailCacheIfNeeded()
            return@launch
        }
            // Bind each asynchronous result to the exact media identity captured
            // by this pagination generation. A cancelled refresh must never paint
            // an old bitmap into a new/reused grid cell.
            val permits = Semaphore(4)
            coroutineScope { thumbnailRequests.map { request -> async {
            permits.withPermit {
                if (
                    requestGeneration != chatMediaRequestGeneration ||
                    _uiState.value.chatMedia.selectedChatId != chatId
                ) return@withPermit
                val localPath = runCatching {
                    withTimeout(20_000L) { telegramGateway.downloadThumbnail(request.fileId) }
                }.getOrNull() ?: return@withPermit
                _uiState.update { current ->
                    if (
                        requestGeneration != chatMediaRequestGeneration ||
                        current.chatMedia.selectedChatId != chatId
                    ) return@update current
                    current.copy(
                        chatMedia = current.chatMedia.copy(
                            items = current.chatMedia.items.map { item ->
                                if (
                                    item.key() == request.itemKey &&
                                    item.thumbnailFileId == request.fileId
                                ) {
                                    item.copy(thumbnailLocalPath = localPath)
                                } else {
                                    item
                                }
                            },
                        ),
                    )
                }
            }
            } }.awaitAll() }
            cleanupThumbnailCacheIfNeeded()
        }
    }

    private data class ThumbnailRequest(
        val itemKey: String,
        val fileId: Int,
    )

    /**
     * Merge fresh TDLib metadata without throwing away a valid app-owned thumbnail.
     * TDLib can still report its old local path briefly after deleteFile; only an
     * actually existing file is considered reusable.
     */
    private fun mergeChatMediaItems(
        primary: List<TelegramMediaItem>,
        secondary: List<TelegramMediaItem>,
    ): List<TelegramMediaItem> {
        val secondaryByKey = secondary.associateBy { it.key() }
        return (primary + secondary)
            .distinctBy { it.key() }
            .map { item ->
                val previous = secondaryByKey[item.key()]
                val itemThumbnail = item.thumbnailLocalPath
                    ?.takeIf { path -> path.isNotBlank() && File(path).isFile }
                val sameThumbnailFile = previous?.thumbnailFileId == item.thumbnailFileId
                val previousThumbnail = previous?.thumbnailLocalPath
                    ?.takeIf { sameThumbnailFile }
                    ?.takeIf { path -> path.isNotBlank() && File(path).isFile }
                item.copy(
                    thumbnailLocalPath = itemThumbnail ?: previousThumbnail,
                    minithumbnailBytes = item.minithumbnailBytes
                        ?: previous?.minithumbnailBytes?.takeIf { sameThumbnailFile },
                    cachedLocalPath = item.cachedLocalPath ?: previous?.cachedLocalPath,
                )
            }
    }

    /**
     * A first-page refresh starts a new pagination session, so stale rows must not
     * be appended. Reuse only presentation/cache metadata for identities that are
     * still present in the fresh page.
     */
    private fun replaceChatMediaItemsPreservingMetadata(
        fresh: List<TelegramMediaItem>,
        previous: List<TelegramMediaItem>,
    ): List<TelegramMediaItem> {
        val previousByKey = previous.associateBy { it.key() }
        return fresh
            .distinctBy { it.key() }
            .map { item ->
                val old = previousByKey[item.key()]
                val sameThumbnailFile = old?.thumbnailFileId == item.thumbnailFileId
                val freshThumbnail = item.thumbnailLocalPath
                    ?.takeIf { path -> path.isNotBlank() && File(path).isFile }
                val oldThumbnail = old?.thumbnailLocalPath
                    ?.takeIf { sameThumbnailFile }
                    ?.takeIf { path -> path.isNotBlank() && File(path).isFile }
                item.copy(
                    thumbnailLocalPath = freshThumbnail ?: oldThumbnail,
                    minithumbnailBytes = item.minithumbnailBytes
                        ?: old?.minithumbnailBytes?.takeIf { sameThumbnailFile },
                    cachedLocalPath = item.cachedLocalPath ?: old?.cachedLocalPath,
                )
            }
    }

    /**
     * Chat history pages contain mixed message types. When a media tab is selected,
     * prefetch a bounded number of history pages until the tab has a useful first
     * screen. Loading more remains explicit after that bound.
     */
    private fun continueChatMediaAutoFill(filter: ChatMediaFilter) {
        if (filter == ChatMediaFilter.All || chatMediaAutoFillPagesRemaining <= 0) return
        val browser = _uiState.value.chatMedia
        if (browser.activeMediaQuery.isNotBlank()) return
        if (browser.filter != filter || browser.loadingMedia || browser.loadingMore || !browser.hasMore) return
        val visibleCount = browser.visibleItemCount(filter)
        if (visibleCount >= CHAT_MEDIA_FILTER_INITIAL_ITEMS) {
            chatMediaAutoFillPagesRemaining = 0
            return
        }
        chatMediaAutoFillPagesRemaining -= 1
        loadChatMediaPage(loadMore = true)
    }

    /**
     * A history page can contain media of other types or no downloadable media at
     * all. A manual "next page" therefore keeps advancing a bounded number of raw
     * history cursors until the selected tab actually gains an item.
     */
    private fun continueChatMediaSeek(): Boolean {
        val filter = chatMediaSeekFilter ?: return false
        val browser = _uiState.value.chatMedia
        if (browser.filter != filter) {
            resetChatMediaSeek()
            return false
        }
        if (browser.visibleItemCount(filter) > chatMediaSeekBaselineCount) {
            resetChatMediaSeek()
            return false
        }
        if (!browser.hasMore || browser.nextFromMessageId == null || chatMediaSeekPagesRemaining <= 0) {
            resetChatMediaSeek()
            return false
        }
        chatMediaSeekPagesRemaining -= 1
        loadChatMediaPage(loadMore = true)
        return true
    }

    private fun resetChatMediaSeek() {
        chatMediaSeekPagesRemaining = 0
        chatMediaSeekFilter = null
        chatMediaSeekBaselineCount = 0
    }

    private fun ChatMediaBrowserState.visibleItemCount(filter: ChatMediaFilter): Int =
        items.count { item ->
            when (filter) {
                ChatMediaFilter.All -> true
                ChatMediaFilter.Video -> item.kind == MediaKind.Video
                ChatMediaFilter.Photo -> item.kind == MediaKind.Photo
                ChatMediaFilter.Document -> item.kind == MediaKind.Document
            }
        }

    fun toggleChatMediaSelection(item: TelegramMediaItem) {
        if (item.fileId <= 0) return
        val key = item.key()
        _uiState.update { state ->
            val selected = state.chatMedia.selectedItemKeys.toMutableSet()
            if (!selected.add(key)) selected.remove(key)
            state.copy(chatMedia = state.chatMedia.copy(selectedItemKeys = selected))
        }
    }

    fun enqueueSelectedChatMedia() = enqueueSelectedChatMedia(allowCompletedDuplicates = false)

    fun enqueueSelectedChatMedia(allowCompletedDuplicates: Boolean) {
        verifyMembership(
            force = false,
            showPromptIfRejected = true,
            onVerified = {
                if (!hasPremiumChatAccess()) {
                    _uiState.update { it.copy(showPremiumRequiredDialog = true) }
                    return@verifyMembership
                }
                val state = _uiState.value
                val browser = state.chatMedia
                val chat = browser.chats.firstOrNull { it.id == browser.selectedChatId }
                    ?: return@verifyMembership
                val accountId = state.account?.id ?: return@verifyMembership
                val activeFileIdsForAccount = state.tasks
                    .asSequence()
                    .filter { task ->
                        task.accountId == accountId &&
                            (task.status in ACTIVE_DOWNLOAD_STATUSES || (!allowCompletedDuplicates && task.status == DownloadStatus.Completed))
                    }
                    .mapNotNull(DownloadTask::telegramFileId)
                    .toSet()
                val selected = browser.items
                    .asSequence()
                    .filter {
                        it.key() in browser.selectedItemKeys &&
                            it.fileId > 0 &&
                            it.fileId !in activeFileIdsForAccount
                    }
                    // The same Telegram file can be attached to several messages.
                    // Starting duplicate TDLib downloads makes pausing either row
                    // cancel the shared file operation, so enqueue it only once.
                    .distinctBy(TelegramMediaItem::fileId)
                    .toList()
                val skipped = browser.selectedItemKeys.size - selected.size
                if (selected.isEmpty()) {
                    showDownloadQueuedFeedback("所选媒体已在下载队列或媒体库中，无需重复添加")
                    _uiState.update { it.copy(chatMedia = it.chatMedia.copy(selectedItemKeys = emptySet())) }
                    return@verifyMembership
                }
                val tasks = selected.map { item ->
                    DownloadTask(
                        id = UUID.randomUUID().toString(),
                        originalLink = "tg-local://chat/${chat.id}/${item.messageId}/${item.fileId}",
                        title = item.fileName,
                        sourceName = chat.title,
                        source = DownloadSource.ChatMedia,
                        kind = item.kind,
                        status = DownloadStatus.Queued,
                        progress = 0f,
                        downloadedBytes = 0,
                        totalBytes = item.sizeBytes,
                        telegramFileId = item.fileId,
                        accountId = accountId,
                        chatId = chat.id,
                        messageId = item.messageId,
                        mimeType = item.mimeType,
                        cacheOnly = !item.canBeSaved,
                        durationSeconds = item.durationSeconds,
                    )
                }
                _uiState.update {
                    it.copy(
                        tasks = tasks + it.tasks,
                        chatMedia = it.chatMedia.copy(selectedItemKeys = emptySet()),
                    )
                }
                persistTasks()
                tasks.zip(selected).forEach { (task, item) ->
                    startChatMediaDownloadRuntime(task, item)
                }
                // Android may report notifications as enabled while suppressing
                // foreground-service entries (OEM policy, old channel settings,
                // or a denied heads-up permission). Always provide a short,
                // main-thread confirmation in addition to the background service
                // notification so a successful enqueue is never silent.
                if (skipped > 0) showDownloadQueuedFeedback("已添加 ${tasks.size} 项，跳过 $skipped 项重复媒体")
                else showChatMediaQueuedToast(tasks.size)
            },
        )
    }

    private fun showChatMediaQueuedToast(count: Int) {
        val message = if (count > 1) {
            "已添加 $count 项下载任务"
        } else {
            "已添加下载任务"
        }
        showDownloadQueuedFeedback(message)
    }

    private fun showDownloadQueuedFeedback(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(getApplication<Application>(), message, Toast.LENGTH_SHORT).show()
        }
    }

    fun onAppResumed() {
        checkForUpdates()
        if (sessionRefreshJob?.isActive == true) return
        val checkingIsStale = _uiState.value.membership.status ==
            MembershipVerificationStatus.Checking &&
            System.currentTimeMillis() - membershipVerificationStartedAt >
            MEMBERSHIP_STALE_AFTER_MILLIS
        if (checkingIsStale) {
            invalidateMembershipVerification()
            _uiState.update {
                it.copy(
                    membership = MembershipVerificationState(
                        status = MembershipVerificationStatus.NotChecked,
                        message = "正在恢复 Telegram 连接…",
                    ),
                )
            }
        }
        sessionRefreshJob = viewModelScope.launch {
            runCatching { telegramGateway.refreshSession() }
                .onSuccess {
                    if (checkingIsStale && _uiState.value.account != null) {
                        verifyMembership(force = true)
                    } else if (_uiState.value.account != null) {
                        verifyMembership(force = false)
                    }
                }
                .onFailure { error ->
                    if (error !is CancellationException) {
                        _uiState.update {
                            it.copy(
                                authError = error.message ?: "Telegram 连接恢复失败",
                                membership = if (
                                    it.membership.status ==
                                    MembershipVerificationStatus.Checking
                                ) {
                                    MembershipVerificationState(
                                        status = MembershipVerificationStatus.Error,
                                        message = "Telegram 连接恢复失败，请点击检查重试",
                                    )
                                } else {
                                    it.membership
                                },
                            )
                        }
                    }
                }
        }
    }

    fun checkForUpdates(force: Boolean = false) {
        if (_uiState.value.update.downloadStatus in setOf(UpdateDownloadStatus.Downloading, UpdateDownloadStatus.Verifying, UpdateDownloadStatus.ReadyToInstall)) return
        val now = System.currentTimeMillis()
        if (_uiState.value.update.status == UpdateCheckStatus.Required) return
        if (!force && now - lastUpdateCheckAt < UPDATE_CHECK_INTERVAL_MILLIS) return
        lastUpdateCheckAt = now
        _uiState.update { it.copy(update = it.update.copy(status = UpdateCheckStatus.Checking)) }
        viewModelScope.launch {
            runCatching { GitHubReleaseUpdater.check() }
                .onSuccess { result ->
                    if (result != null && !result.updateRequired) {
                        clearDownloadedUpdateCache()
                    }
                    _uiState.update {
                        it.copy(
                            update = when {
                                result == null -> AppUpdateState(
                                    status = UpdateCheckStatus.Disabled,
                                )
                                result.updateRequired -> AppUpdateState(
                                    status = UpdateCheckStatus.Required,
                                    latestVersion = result.latestVersion,
                                    latestVersionCode = result.versionCode,
                                    releaseUrl = result.releaseUrl,
                                    downloadUrl = result.downloadUrl,
                                    downloadSize = result.downloadSize,
                                    downloadSha256 = result.downloadSha256,
                                    releaseNotes = result.releaseNotes,
                                )
                                else -> AppUpdateState(
                                    status = UpdateCheckStatus.UpToDate,
                                    latestVersion = result.latestVersion,
                                    releaseUrl = result.releaseUrl,
                                )
                            },
                        )
                    }
                }
                .onFailure {
                    _uiState.update { state ->
                        state.copy(
                            update = state.update.copy(status = UpdateCheckStatus.Error),
                        )
                    }
                }
        }
    }

    fun updateLink(value: String) {
        _uiState.update { it.copy(linkInput = value, linkError = null) }
    }

    fun consumeSharedText(value: String?) {
        if (value.isNullOrBlank()) return
        _uiState.update {
            if (it.linkInput == value) it
            else it.copy(
                destination = AppDestination.Home,
                linkInput = value,
                linkError = null,
            )
        }
    }

    fun enqueueCurrentLink() {
        val state = _uiState.value
        val links = parseBatchLinks(state.linkInput)
        if (links == null) {
            _uiState.update { it.copy(linkError = "请输入有效消息链接；多个链接请换行分隔，每次最多 100 个") }
            return
        }

        val account = state.account
        if (account == null) {
            _uiState.update { it.copy(linkError = "请先登录 Telegram 账户") }
            return
        }

        verifyMembership(
            force = false,
            showPromptIfRejected = true,
            onVerified = {
                links.forEach { parsed -> createDownloadTask(
                    link = parsed.raw,
                    username = parsed.username,
                    messageId = parsed.messageId,
                ) }
                showDownloadQueuedFeedback("已处理 ${links.size} 个链接，重复队列项会自动跳过")
            },
        )
    }

    private fun createDownloadTask(
        link: String,
        username: String?,
        messageId: Long,
    ) {
        val accountId = _uiState.value.account?.id ?: return
        if (_uiState.value.tasks.any { it.accountId == accountId && it.originalLink == link && it.status in ACTIVE_DOWNLOAD_STATUSES }) return
        val sourceTitle = username?.let { "@$it" } ?: "私密群消息"
        val task = DownloadTask(
            id = UUID.randomUUID().toString(),
            originalLink = link,
            title = "正在解析消息 $messageId",
            sourceName = sourceTitle,
            source = DownloadSource.PastedLink,
            kind = MediaKind.Document,
            status = DownloadStatus.Resolving,
            progress = 0f,
            downloadedBytes = 0,
            totalBytes = 0,
            accountId = accountId,
            messageId = messageId,
        )
        _uiState.update {
            it.copy(
                destination = AppDestination.Tasks,
                linkInput = "",
                linkError = null,
                tasks = listOf(task) + it.tasks,
            )
        }
        persistTasks()
        startDownloadRuntime(task.id, link, task.title)
    }

    private fun startDownloadRuntime(taskId: String, link: String, title: String) {
        val attemptId = (downloadAttemptIds[taskId] ?: 0L) + 1L
        downloadAttemptIds[taskId] = attemptId
        val pendingCancellation = downloadCancellationJobs[taskId]
        val job = PROCESS_DOWNLOAD_SCOPE.launch {
            pendingCancellation?.join()
            withDownloadSlot(taskId) {
                if (isDownloadAttemptCurrent(taskId, attemptId)) runDownload(taskId, link, attemptId)
            }
        }
        taskJobs[taskId] = job
        DownloadForegroundService.start(getApplication(), taskId, title)
        job.invokeOnCompletion {
            if (taskJobs[taskId] === job) {
                taskJobs.remove(taskId)
                DownloadForegroundService.stop(getApplication(), taskId)
            }
        }
    }

    private fun startChatMediaDownloadRuntime(
        task: DownloadTask,
        item: TelegramMediaItem,
    ) {
        val currentAccountId = _uiState.value.account?.id
        if (
            currentAccountId == null ||
            task.accountId == null ||
            task.accountId != currentAccountId
        ) {
            markTaskFailed(task.id, "任务不属于当前 Telegram 账号，请重新选择媒体")
            return
        }
        if (task.source == DownloadSource.ChatMedia && !hasPremiumChatAccess()) {
            _uiState.update { it.copy(showPremiumRequiredDialog = true) }
            markTaskFailed(task.id, "高级会员资格验证失败，任务未启动")
            return
        }
        if (hasActiveTaskForTelegramFile(task, excludingTaskId = task.id)) {
            markTaskFailed(task.id, "相同媒体已在下载队列中")
            return
        }
        val attemptId = (downloadAttemptIds[task.id] ?: 0L) + 1L
        downloadAttemptIds[task.id] = attemptId
        val pendingCancellation = downloadCancellationJobs[task.id]
        val job = PROCESS_DOWNLOAD_SCOPE.launch {
            pendingCancellation?.join()
            withDownloadSlot(task.id) {
                if (isDownloadAttemptCurrent(task.id, attemptId)) {
                    if ((task.source == DownloadSource.ChatMedia && !hasPremiumChatAccess()) || _uiState.value.account?.id != task.accountId) {
                        markTaskFailed(task.id, "高级会员资格或 Telegram 账号已变化，任务未启动")
                        return@withDownloadSlot
                    }
                    DownloadForegroundService.start(
                        getApplication(),
                        task.id,
                        task.title,
                    )
                    runChatMediaDownload(task.id, task.sourceName, item, attemptId)
                }
            }
        }
        taskJobs[task.id] = job
        job.invokeOnCompletion {
            if (taskJobs[task.id] === job) {
                taskJobs.remove(task.id)
                DownloadForegroundService.stop(getApplication(), task.id)
            }
        }
    }

    private suspend fun runChatMediaDownload(
        taskId: String,
        sourceName: String,
        item: TelegramMediaItem,
        attemptId: Long,
    ) {
        val taskCacheOnly = _uiState.value.tasks
            .firstOrNull { it.id == taskId }
            ?.cacheOnly == true
        val cacheOnly = taskCacheOnly || !item.canBeSaved
        if (item.fileId <= 0) {
            markTaskFailed(taskId, "无可下载文件")
            return
        }
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id == taskId) {
                        task.copy(
                            title = item.fileName,
                            sourceName = sourceName,
                            kind = item.kind,
                            status = DownloadStatus.Downloading,
                            totalBytes = item.sizeBytes,
                            telegramFileId = item.fileId,
                            mimeType = item.mimeType,
                            durationSeconds = item.durationSeconds,
                        )
                    } else task
                },
            )
        }
        persistTasks()
        activeFileIds[taskId] = item.fileId
        try {
            var lastSpeedAt = System.currentTimeMillis()
            var lastSpeedBytes = 0L
            val downloadFlow = if (cacheOnly) {
                telegramGateway.cacheForPlayback(item.fileId)
            } else {
                telegramGateway.download(item.fileId)
            }
            downloadFlow.collect { progress ->
                if (!isDownloadAttemptCurrent(taskId, attemptId)) {
                    cancelTelegramDownloadIfUnshared(taskId, item.fileId)
                    throw CancellationException("download paused or replaced")
                }
                val now = System.currentTimeMillis()
                val total = progress.totalBytes.takeIf { it > 0 } ?: item.sizeBytes
                val ratio = if (total > 0) progress.downloadedBytes.toFloat() / total else 0f
                val elapsed = (now - lastSpeedAt).coerceAtLeast(1L)
                val speed = if (progress.downloadedBytes >= lastSpeedBytes) {
                    (progress.downloadedBytes - lastSpeedBytes) * 1_000L / elapsed
                } else 0L
                lastSpeedAt = now
                lastSpeedBytes = progress.downloadedBytes
                if (progress.completed && !progress.localPath.isNullOrBlank()) {
                    setTaskStatus(taskId, DownloadStatus.Exporting)
                    mediaExporter.export(
                        sourcePath = progress.localPath,
                        requestedName = item.fileName,
                        mimeType = item.mimeType,
                        kind = item.kind,
                        chatTitle = sourceName,
                        dateEpochSeconds = item.date.takeIf { it > 0 }?.toLong(),
                        onCommitted = { location -> markTaskCompleted(taskId, total, location) },
                    )
                    deleteTelegramCacheIfUnshared(taskId, item.fileId)
                } else {
                    _uiState.update { state ->
                        state.copy(
                            tasks = state.tasks.map { task ->
                                if (task.id == taskId) {
                                    task.copy(
                                        status = DownloadStatus.Downloading,
                                        progress = ratio.coerceIn(0f, 1f),
                                        downloadedBytes = progress.downloadedBytes,
                                        totalBytes = total,
                                        speedBytesPerSecond = speed,
                                    )
                                } else task
                            },
                        )
                    }
                    persistTasksThrottled()
                    DownloadForegroundService.update(
                        context = getApplication(),
                        operationId = taskId,
                        title = item.fileName,
                        downloadedBytes = progress.downloadedBytes,
                        totalBytes = total,
                    )
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            markTaskFailed(taskId, error.message ?: "文件下载失败")
        } finally {
            if (activeFileIds[taskId] == item.fileId) activeFileIds.remove(taskId)
        }
    }

    private fun isDownloadAttemptCurrent(taskId: String, attemptId: Long): Boolean {
        if (downloadAttemptIds[taskId] != attemptId) return false
        return _uiState.value.tasks.firstOrNull { it.id == taskId }?.status in setOf(
            DownloadStatus.Resolving,
            DownloadStatus.Queued,
            DownloadStatus.Downloading,
            DownloadStatus.Exporting,
        )
    }

    private fun hasActiveTaskForTelegramFile(
        task: DownloadTask,
        excludingTaskId: String,
    ): Boolean {
        val fileId = task.telegramFileId ?: return false
        val accountId = task.accountId ?: return false
        return _uiState.value.tasks.any { other ->
            other.id != excludingTaskId &&
                other.accountId == accountId &&
                other.telegramFileId == fileId &&
                other.status in ACTIVE_DOWNLOAD_STATUSES
        }
    }

    /** TDLib file downloads are shared by file id; do not cancel a sibling task. */
    private suspend fun cancelTelegramDownloadIfUnshared(taskId: String, fileId: Int) {
        val sharedByAnotherTask = _uiState.value.tasks.any { it.id != taskId && it.telegramFileId == fileId && it.status in ACTIVE_DOWNLOAD_STATUSES }
        if (!sharedByAnotherTask) {
            runCatching { telegramGateway.cancelDownload(fileId) }
        }
    }

    private suspend fun deleteTelegramCacheIfUnshared(taskId: String, fileId: Int) {
        if (previewOwners.containsKey(fileId)) return
        if (_uiState.value.tasks.any { it.id != taskId && it.telegramFileId == fileId && it.status in ACTIVE_DOWNLOAD_STATUSES }) return
        runCatching { telegramGateway.deleteCachedFile(fileId) }
    }

    private suspend fun runDownload(taskId: String, link: String, attemptId: Long) {
        runCatching {
            telegramGateway.resolveMessageLink(link, includeAlbum = _uiState.value.downloadWholeAlbum)
        }.onSuccess { resolved ->
            val item = resolved.items.firstOrNull()
                ?: return@onSuccess markTaskFailed(taskId, "消息中没有可下载内容")
            if (!isDownloadAttemptCurrent(taskId, attemptId)) {
                cancelTelegramDownloadIfUnshared(taskId, item.fileId)
                return@onSuccess
            }
            val originalTask = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return@onSuccess
            val duplicates = _uiState.value.tasks.any { other ->
                other.id != taskId && other.accountId == originalTask.accountId && other.telegramFileId == item.fileId &&
                    (other.status in ACTIVE_DOWNLOAD_STATUSES || other.status == DownloadStatus.Completed)
            }
            if (duplicates) {
                setTaskStatus(taskId, DownloadStatus.Cancelled)
                showDownloadQueuedFeedback("该媒体已在下载队列或媒体库中，已跳过")
                return@onSuccess
            }
            if (resolved.items.size > 1 && _uiState.value.downloadWholeAlbum) {
                val existing = _uiState.value.tasks.filter { it.accountId == originalTask.accountId &&
                    (it.status in ACTIVE_DOWNLOAD_STATUSES || it.status == DownloadStatus.Completed) }.mapNotNull { it.telegramFileId }.toSet()
                val extras = resolved.items.drop(1).distinctBy { it.fileId }.filter { it.fileId !in existing }
                val extraTasks = extras.map { extra -> originalTask.copy(
                    id = UUID.randomUUID().toString(), title = extra.fileName, sourceName = resolved.chatTitle,
                    status = DownloadStatus.Queued, kind = extra.kind, telegramFileId = extra.fileId,
                    chatId = resolved.chatId, messageId = extra.messageId, mimeType = extra.mimeType,
                    totalBytes = extra.sizeBytes, cacheOnly = !extra.canBeSaved, durationSeconds = extra.durationSeconds,
                ) }
                _uiState.update { it.copy(tasks = extraTasks + it.tasks) }
                extraTasks.zip(extras).forEach { (task, extra) -> startChatMediaDownloadRuntime(task, extra) }
            }
            _uiState.update { state ->
                state.copy(
                    tasks = state.tasks.map { task ->
                        if (task.id == taskId) {
                            task.copy(
                                title = item.fileName,
                                sourceName = resolved.chatTitle,
                                kind = item.kind,
                                status = DownloadStatus.Downloading,
                                totalBytes = item.sizeBytes,
                                telegramFileId = item.fileId,
                                chatId = resolved.chatId,
                                messageId = resolved.messageId,
                                mimeType = item.mimeType,
                                cacheOnly = !item.canBeSaved,
                                durationSeconds = item.durationSeconds,
                            )
                        } else {
                            task
                        }
                    },
                )
            }
            persistTasks()

            if (item.kind == MediaKind.Text) {
                if (!isDownloadAttemptCurrent(taskId, attemptId)) return@onSuccess
                val temporaryFile = getApplication<Application>().cacheDir
                    .resolve(item.fileName)
                    .apply { writeText(item.caption.orEmpty()) }
                mediaExporter.export(
                    sourcePath = temporaryFile.absolutePath,
                    requestedName = item.fileName,
                    mimeType = item.mimeType,
                    kind = item.kind,
                    onCommitted = { location -> markTaskCompleted(taskId, item.sizeBytes, location) },
                )
                temporaryFile.delete()
                return@onSuccess
            }

            activeFileIds[taskId] = item.fileId
            runCatching {
                var lastSpeedAt = System.currentTimeMillis()
                var lastSpeedBytes = 0L
                val downloadFlow = if (item.canBeSaved) {
                    telegramGateway.download(item.fileId)
                } else {
                    telegramGateway.cacheForPlayback(item.fileId)
                }
                downloadFlow.collect { progress ->
                    if (!isDownloadAttemptCurrent(taskId, attemptId)) {
                        cancelTelegramDownloadIfUnshared(taskId, item.fileId)
                        throw CancellationException("download paused or replaced")
                    }
                    val now = System.currentTimeMillis()
                    val ratio = if (progress.totalBytes > 0) {
                        progress.downloadedBytes.toFloat() / progress.totalBytes
                    } else {
                        0f
                    }
                    val elapsed = (now - lastSpeedAt).coerceAtLeast(1L)
                    val speed = if (progress.downloadedBytes >= lastSpeedBytes) {
                        (progress.downloadedBytes - lastSpeedBytes) * 1_000L / elapsed
                    } else {
                        0L
                    }
                    lastSpeedAt = now
                    lastSpeedBytes = progress.downloadedBytes
                    if (progress.completed && !progress.localPath.isNullOrBlank()) {
                        setTaskStatus(taskId, DownloadStatus.Exporting)
                        mediaExporter.export(
                            sourcePath = progress.localPath,
                            requestedName = item.fileName,
                            mimeType = item.mimeType,
                            kind = item.kind,
                            chatTitle = resolved.chatTitle,
                            dateEpochSeconds = item.date.takeIf { it > 0 }?.toLong(),
                            onCommitted = { location -> markTaskCompleted(taskId, progress.totalBytes, location) },
                        )
                        deleteTelegramCacheIfUnshared(taskId, item.fileId)
                        return@collect
                    }
                    _uiState.update { state ->
                        state.copy(
                            tasks = state.tasks.map { task ->
                                if (task.id == taskId) {
                                    task.copy(
                                        status = DownloadStatus.Downloading,
                                        progress = ratio.coerceIn(0f, 1f),
                                        downloadedBytes = progress.downloadedBytes,
                                        totalBytes = progress.totalBytes,
                                        speedBytesPerSecond = speed,
                                    )
                                } else {
                                    task
                                }
                            },
                        )
                    }
                    persistTasksThrottled()
                    DownloadForegroundService.update(
                        context = getApplication(),
                        operationId = taskId,
                        title = item.fileName,
                        downloadedBytes = progress.downloadedBytes,
                        totalBytes = progress.totalBytes,
                    )
                }
            }.onFailure { error ->
                if (error !is CancellationException) {
                    markTaskFailed(taskId, error.message ?: "文件下载失败")
                }
            }
            if (activeFileIds[taskId] == item.fileId) {
                activeFileIds.remove(taskId)
            }
        }.onFailure { error ->
            if (error !is CancellationException) {
                markTaskFailed(taskId, error.message ?: "消息解析失败")
            }
        }
    }

    private suspend fun revokeActiveDownloads() {
        clearMembershipCache()
        activeFileIds.values.toSet().forEach { fileId ->
            runCatching { telegramGateway.cancelDownload(fileId) }
        }
        taskJobs.values.toList().forEach(Job::cancel)
        activeFileIds.clear()
        _uiState.update { state ->
            state.copy(
                destination = if (state.destination == AppDestination.ChatMedia) {
                    AppDestination.Home
                } else {
                    state.destination
                },
                membership = MembershipVerificationState(
                    status = MembershipVerificationStatus.Rejected,
                    lastVerifiedAtMillis = System.currentTimeMillis(),
                    message = "当前账号已离开授权群",
                ),
                showAuthorizationRequiredDialog = true,
                tasks = state.tasks.map { task ->
                    if (task.status in setOf(
                            DownloadStatus.Resolving,
                            DownloadStatus.Queued,
                            DownloadStatus.Downloading,
                            DownloadStatus.Exporting,
                        )
                    ) {
                        task.copy(
                            status = DownloadStatus.Failed,
                            errorMessage = "授权已失效，下载已停止",
                            speedBytesPerSecond = 0,
                        )
                    } else {
                        task
                    }
                },
            )
        }
        persistTasks()
    }

    private fun markTaskCompleted(taskId: String, bytes: Long, path: String) {
        retryCounts.remove(taskId)
        val completedTitle = _uiState.value.tasks
            .firstOrNull { it.id == taskId }
            ?.title
            ?: "Telegram 媒体"
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id == taskId) {
                        task.copy(
                            status = DownloadStatus.Completed,
                            progress = 1f,
                            downloadedBytes = bytes,
                            totalBytes = bytes,
                            speedBytesPerSecond = 0,
                            errorMessage = null,
                            localFilePath = path,
                        )
                    } else {
                        task
                    }
                },
            )
        }
        persistTasks()
        DownloadForegroundService.completed(
            context = getApplication(),
            operationId = taskId,
            title = "下载完成",
            detail = "$completedTitle 已保存到媒体库",
        )
    }

    private fun setTaskStatus(taskId: String, status: DownloadStatus) {
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id == taskId) task.copy(status = status) else task
                },
            )
        }
        persistTasks()
    }

    private fun markTaskFailed(taskId: String, message: String) {
        val failedTask = _uiState.value.tasks.firstOrNull { it.id == taskId }
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id == taskId) {
                        task.copy(
                            status = DownloadStatus.Failed,
                            speedBytesPerSecond = 0,
                            errorMessage = message,
                        )
                    } else {
                        task
                    }
                },
            )
        }
        persistTasks()
        val attempts = retryCounts[taskId] ?: 0
        val retryable = listOf("network", "timeout", "timed out", "连接", "网络", "超时", "长时间无").any { message.contains(it, ignoreCase = true) }
        if (_uiState.value.autoRetry && retryable && attempts < 2 && failedTask?.accountId == _uiState.value.account?.id) {
            retryCounts[taskId] = attempts + 1
            viewModelScope.launch {
                delay((attempts + 1) * 5_000L)
                val current = _uiState.value.tasks.firstOrNull { it.id == taskId }
                if (_uiState.value.autoRetry && current?.status == DownloadStatus.Failed && current.accountId == _uiState.value.account?.id) retry(taskId)
            }
        }
        if (failedTask != null && failedTask.status in ACTIVE_DOWNLOAD_STATUSES) {
            DownloadForegroundService.failed(
                context = getApplication(),
                operationId = taskId,
                title = "下载失败：${failedTask.title}",
                detail = message,
            )
        }
    }

    /**
     * 登录成功后由 TDLib 适配层调用，强制进行一次成员资格验证。
     */
    fun onTelegramLoginSuccess(profile: TelegramUserProfile) {
        chatSnapshots.clear()
        invalidateMembershipVerification()
        stopDownloadsForAccountChange(newAccountId = profile.id)
        val cachedMembership = restoreMembershipCache(profile.id)
        _uiState.update {
            it.copy(
                account = profile,
                chatMedia = ChatMediaBrowserState(
                    favoriteChatIds = preferences.getStringSet("favorite_chats_${profile.id}", emptySet()).orEmpty().mapNotNull(String::toLongOrNull).toSet(),
                    recentChatIds = preferences.getString("recent_chats_${profile.id}", "").orEmpty().split(",").mapNotNull(String::toLongOrNull).take(20),
                ),
                membership = cachedMembership ?: MembershipVerificationState(
                    status = MembershipVerificationStatus.NotChecked,
                ),
            )
        }
        if (cachedMembership == null) {
            verifyMembership(force = true)
        }
    }

    fun updateAuthInput(value: String) {
        _uiState.update { it.copy(authInput = value, authError = null) }
    }

    fun beginChangePhoneNumber() {
        _uiState.update {
            it.copy(
                editingPhoneNumber = true,
                authInput = "",
                authError = null,
                authBusy = false,
            )
        }
    }

    fun submitAuthInput() {
        val state = _uiState.value
        val value = state.authInput.trim()
        if (value.isBlank()) {
            _uiState.update { it.copy(authError = "请输入登录信息") }
            return
        }
        _uiState.update { it.copy(authBusy = true, authError = null) }
        viewModelScope.launch {
            runCatching {
                when (state.authState) {
                    TelegramAuthState.LoggedOut,
                    TelegramAuthState.WaitingForPhone,
                    -> telegramGateway.submitPhone(value)
                    TelegramAuthState.WaitingForCode -> if (state.editingPhoneNumber) {
                        telegramGateway.submitPhone(value)
                    } else {
                        telegramGateway.submitCode(value)
                    }
                    TelegramAuthState.WaitingForPassword -> telegramGateway.submitPassword(value)
                    else -> error("当前登录状态不需要输入")
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        authInput = "",
                        authBusy = false,
                        editingPhoneNumber = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        authBusy = false,
                        authError = error.message ?: "登录失败",
                    )
                }
            }
        }
    }

    fun logoutTelegram() {
        invalidateMembershipVerification()
        stopDownloadsForAccountChange(newAccountId = null)
        clearMembershipCache()
        viewModelScope.launch {
            runCatching { telegramGateway.logout() }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(authError = error.message ?: "退出登录失败")
                    }
                }
        }
    }

    /**
     * 当前为 TDLib 接入点。缓存策略和阻断逻辑已经生效；接入真实网关时只替换查询实现。
     */
    fun verifyMembership(
        force: Boolean = false,
        showPromptIfRejected: Boolean = false,
        onVerified: (() -> Unit)? = null,
    ) {
        val state = _uiState.value
        val profile = state.account ?: return
        val needsVerification = MembershipVerificationPolicy.needsVerification(
            nowMillis = System.currentTimeMillis(),
            lastVerifiedAtMillis = state.membership.lastVerifiedAtMillis,
            force = force,
        )
        if (!needsVerification && state.membership.status == MembershipVerificationStatus.Verified) {
            onVerified?.invoke()
            return
        }
        if (state.membership.status == MembershipVerificationStatus.Checking) {
            onVerified?.let(pendingVerificationCallbacks::add)
            pendingVerificationPromptIfRejected =
                pendingVerificationPromptIfRejected || showPromptIfRejected
            if (!force) return
            membershipVerificationJob?.cancel()
        } else {
            onVerified?.let(pendingVerificationCallbacks::add)
            pendingVerificationPromptIfRejected = showPromptIfRejected
        }

        val requestGeneration = ++membershipVerificationGeneration
        val requestedUserId = profile.id
        membershipVerificationStartedAt = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                membership = it.membership.copy(
                    status = MembershipVerificationStatus.Checking,
                    message = "正在检查资格…",
                ),
                linkError = null,
                showMembershipTimeoutDialog = false,
            )
        }
        val job = viewModelScope.launch {
            try {
                val result = withTimeout(MEMBERSHIP_CHECK_TIMEOUT_MILLIS) {
                    telegramGateway.verifyAuthorizedGroupMembership(requestedUserId)
                }
                if (!isMembershipVerificationCurrent(requestGeneration, requestedUserId)) {
                    return@launch
                }
                _uiState.update {
                    if (result.isMember) {
                        it.copy(
                            membership = MembershipVerificationState(
                                status = MembershipVerificationStatus.Verified,
                                tier = result.tier,
                                lastVerifiedAtMillis = result.checkedAtMillis,
                                message = result.message,
                            ),
                            linkError = null,
                        )
                    } else {
                        it.copy(
                            destination = if (it.destination == AppDestination.ChatMedia) {
                                AppDestination.Home
                            } else {
                                it.destination
                            },
                            membership = MembershipVerificationState(
                                status = MembershipVerificationStatus.Rejected,
                                lastVerifiedAtMillis = result.checkedAtMillis,
                                message = result.message,
                            ),
                            linkError = "当前账号不在授权群中",
                            showAuthorizationRequiredDialog = pendingVerificationPromptIfRejected,
                        )
                    }
                }
                if (result.isMember) {
                    saveMembershipCache(requestedUserId, result.checkedAtMillis, result.tier)
                    val callbacks = pendingVerificationCallbacks.toList()
                    pendingVerificationCallbacks.clear()
                    pendingVerificationPromptIfRejected = false
                    callbacks.forEach { callback -> callback() }
                } else {
                    clearMembershipCache()
                    pendingVerificationCallbacks.clear()
                    pendingVerificationPromptIfRejected = false
                }
            } catch (_: TimeoutCancellationException) {
                if (!isMembershipVerificationCurrent(requestGeneration, requestedUserId)) {
                    return@launch
                }
                pendingVerificationCallbacks.clear()
                pendingVerificationPromptIfRejected = false
                _uiState.update {
                    it.copy(
                        membership = MembershipVerificationState(
                            status = MembershipVerificationStatus.Error,
                            message = "验证超时",
                        ),
                        linkError = null,
                        // A timeout is a connection problem, not a rejected
                        // membership result. Keep this dialog independent from
                        // the authorization prompt so it cannot be covered by it.
                        showAuthorizationRequiredDialog = false,
                        showMembershipTimeoutDialog = true,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (!isMembershipVerificationCurrent(requestGeneration, requestedUserId)) {
                    return@launch
                }
                pendingVerificationCallbacks.clear()
                pendingVerificationPromptIfRejected = false
                _uiState.update {
                    it.copy(
                        destination = if (it.destination == AppDestination.ChatMedia) {
                            AppDestination.Home
                        } else {
                            it.destination
                        },
                        membership = MembershipVerificationState(
                            status = MembershipVerificationStatus.Error,
                            message = error.message ?: "成员资格验证失败",
                        ),
                        linkError = "成员资格验证失败，请稍后重试",
                    )
                }
            }
        }
        membershipVerificationJob = job
        job.invokeOnCompletion {
            if (membershipVerificationJob === job) {
                membershipVerificationJob = null
            }
        }
    }

    private fun isMembershipVerificationCurrent(generation: Long, userId: Long): Boolean =
        generation == membershipVerificationGeneration &&
            _uiState.value.account?.id == userId

    private fun invalidateMembershipVerification() {
        membershipVerificationGeneration += 1L
        membershipVerificationJob?.cancel()
        membershipVerificationJob = null
        membershipVerificationStartedAt = 0L
        pendingVerificationCallbacks.clear()
        pendingVerificationPromptIfRejected = false
    }

    /**
     * A TDLib file id is meaningful only within the account/session that produced
     * it. Stop work immediately when that identity disappears or changes.
     */
    private fun stopDownloadsForAccountChange(newAccountId: Long?) {
        val affected = _uiState.value.tasks.filter { task ->
            task.status in ACTIVE_DOWNLOAD_STATUSES &&
                (newAccountId == null || task.accountId != newAccountId)
        }
        if (affected.isEmpty()) return
        affected.forEach { task -> stopTaskRuntime(task.id) }
        val affectedIds = affected.mapTo(mutableSetOf(), DownloadTask::id)
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id in affectedIds) {
                        task.copy(
                            status = DownloadStatus.Failed,
                            speedBytesPerSecond = 0,
                            errorMessage = if (newAccountId == null) {
                                "Telegram 账号已退出，任务已停止"
                            } else {
                                "Telegram 账号已切换，旧账号任务已停止"
                            },
                        )
                    } else {
                        task
                    }
                },
            )
        }
        persistTasks()
    }

    fun dismissAuthorizationRequiredDialog() {
        _uiState.update { it.copy(showAuthorizationRequiredDialog = false) }
    }

    fun dismissPremiumRequiredDialog() {
        _uiState.update { it.copy(showPremiumRequiredDialog = false) }
    }

    fun dismissMembershipTimeoutDialog() {
        _uiState.update { it.copy(showMembershipTimeoutDialog = false) }
    }

    fun setDontShowUsageNoticeAgain(checked: Boolean) {
        _uiState.update { it.copy(dontShowUsageNoticeAgain = checked) }
    }

    fun acceptUsageNotice() {
        val dontShowAgain = _uiState.value.dontShowUsageNoticeAgain
        if (dontShowAgain) {
            preferences.edit().putBoolean(KEY_USAGE_NOTICE_DISMISSED, true).apply()
        }
        _uiState.update { it.copy(showUsageNotice = false) }
    }

    fun setSelectionMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                selectionMode = enabled,
                selectedTaskIds = if (enabled) it.selectedTaskIds else emptySet(),
            )
        }
    }

    fun toggleTaskSelection(taskId: String) {
        _uiState.update { state ->
            val selected = state.selectedTaskIds.toMutableSet()
            if (!selected.add(taskId)) selected.remove(taskId)
            state.copy(
                selectionMode = true,
                selectedTaskIds = selected,
            )
        }
    }

    fun selectAllTasks(taskIds: Set<String>) {
        _uiState.update {
            it.copy(
                selectionMode = true,
                selectedTaskIds = taskIds,
            )
        }
    }

    fun requestDeleteSelected() {
        if (_uiState.value.selectedTaskIds.isEmpty()) return
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false, deleteLocalFiles = false) }
    }

    fun setDeleteLocalFiles(checked: Boolean) {
        _uiState.update { it.copy(deleteLocalFiles = checked) }
    }

    fun confirmDeleteSelected() {
        val state = _uiState.value
        val selected = state.selectedTaskIds
        val stoppingJobs = selected.mapNotNull { taskJobs[it] }
        selected.forEach(::stopTaskRuntime)
        _uiState.update {
            it.copy(
                selectedTaskIds = emptySet(),
                selectionMode = false,
                showDeleteDialog = false,
                deleteLocalFiles = false,
            )
        }
        PROCESS_DOWNLOAD_SCOPE.launch(Dispatchers.IO) {
            stoppingJobs.forEach { it.join() }
            val selectedTasks = _uiState.value.tasks.filter { it.id in selected }
            val removeIds = mutableSetOf<String>()
            val hideIds = mutableSetOf<String>()
            val failedFileDeletes = mutableListOf<String>()
            selectedTasks.forEach { task ->
                val isCompletedExport =
                    task.status == DownloadStatus.Completed &&
                        !task.localFilePath.isNullOrBlank()
                when {
                    isCompletedExport && !state.deleteLocalFiles -> hideIds += task.id
                    state.deleteLocalFiles && !task.localFilePath.isNullOrBlank() -> {
                        val deleted = runCatching {
                            mediaExporter.delete(task.localFilePath.orEmpty())
                        }.getOrDefault(false)
                        if (deleted) removeIds += task.id
                        else failedFileDeletes += task.title
                    }
                    else -> removeIds += task.id
                }

                // An unfinished task has no exported media to protect. Always
                // discard its partial TDLib cache when the task itself is deleted.
                if (task.status != DownloadStatus.Completed || state.deleteLocalFiles) {
                    task.telegramFileId?.takeIf { it > 0 }?.let { fileId ->
                        cancelTelegramDownloadIfUnshared(task.id, fileId)
                        deleteTelegramCacheIfUnshared(task.id, fileId)
                    }
                }
            }
            _uiState.update { current ->
                current.copy(
                    tasks = current.tasks.mapNotNull { task ->
                        when (task.id) {
                            in removeIds -> null
                            in hideIds -> task.copy(hiddenFromTaskList = true)
                            else -> task
                        }
                    },
                )
            }
            persistTasks()
            if (failedFileDeletes.isNotEmpty()) {
                showDownloadQueuedFeedback(
                    "${failedFileDeletes.size} 个本地文件删除失败，已保留媒体库记录",
                )
            }
        }
    }

    private fun deleteSingleLocalFile(path: String): Boolean =
        runCatching { mediaExporter.delete(path) }.getOrDefault(false)

    fun retry(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        startExistingTask(task, resetProgress = true)
    }

    fun pause(taskId: String) {
        networkPausedTaskIds.remove(taskId)
        priorityTaskIds.remove(taskId)
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        if (task.status !in setOf(
                DownloadStatus.Resolving,
                DownloadStatus.Queued,
                DownloadStatus.Downloading,
            )
        ) {
            return
        }
        stopTaskRuntime(taskId)
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { current ->
                    if (current.id == taskId && current.status in ACTIVE_DOWNLOAD_STATUSES) {
                        current.copy(
                            status = DownloadStatus.Paused,
                            speedBytesPerSecond = 0,
                            errorMessage = null,
                        )
                    } else {
                        current
                    }
                },
            )
        }
        persistTasks()
    }

    fun resume(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        if (task.status != DownloadStatus.Paused) return
        startExistingTask(task, resetProgress = false)
    }

    private fun startExistingTask(task: DownloadTask, resetProgress: Boolean) {
        val currentAccountId = _uiState.value.account?.id
        if (currentAccountId == null) {
            _uiState.update { it.copy(linkError = "请先登录 Telegram 账户") }
            return
        }
        if (task.accountId == null || task.accountId != currentAccountId) {
            markTaskFailed(
                task.id,
                if (task.accountId == null) {
                    "旧任务未绑定 Telegram 账号，请重新添加"
                } else {
                    "任务属于其他 Telegram 账号，无法在当前账号恢复"
                },
            )
            return
        }
        if (
            task.source == DownloadSource.ChatMedia &&
            (task.chatId == null || task.chatId == 0L || task.messageId == null || task.messageId <= 0L)
        ) {
            markTaskFailed(task.id, "任务缺少聊天来源信息，请回到聊天重新选择媒体")
            return
        }
        verifyMembership(
            force = false,
            showPromptIfRejected = true,
            onVerified = {
                if (task.source == DownloadSource.ChatMedia && !hasPremiumChatAccess()) {
                    _uiState.update { it.copy(showPremiumRequiredDialog = true) }
                    return@verifyMembership
                }
                if (
                    task.source == DownloadSource.ChatMedia &&
                    hasActiveTaskForTelegramFile(task, excludingTaskId = task.id)
                ) {
                    markTaskFailed(task.id, "相同媒体已在下载队列中")
                    return@verifyMembership
                }
                _uiState.update { state ->
                    state.copy(tasks = state.tasks.map { current ->
                        if (current.id == task.id) {
                            current.copy(
                                status = DownloadStatus.Queued,
                                errorMessage = null,
                                progress = if (resetProgress) 0f else current.progress,
                                downloadedBytes = if (resetProgress) 0 else current.downloadedBytes,
                                speedBytesPerSecond = 0,
                            )
                        } else {
                            current
                        }
                    })
                }
                persistTasks()
                if (task.telegramFileId != null && task.chatId != null) {
                    val fileId = task.telegramFileId
                    if (fileId == null || fileId <= 0) {
                        markTaskFailed(task.id, "原 Telegram 文件已不可用，请回到聊天重新选择")
                    } else {
                        startChatMediaDownloadRuntime(
                            task,
                            TelegramMediaItem(
                                fileId = fileId,
                                messageId = task.messageId ?: 0,
                                chatId = task.chatId ?: 0,
                                fileName = task.title,
                                mimeType = task.mimeType,
                                sizeBytes = task.totalBytes,
                                kind = task.kind,
                                caption = null,
                                canBeSaved = !task.cacheOnly,
                                durationSeconds = task.durationSeconds,
                            ),
                        )
                    }
                } else {
                    startDownloadRuntime(task.id, task.originalLink, task.title)
                }
            },
        )
    }

    private fun stopTaskRuntime(taskId: String) {
        downloadAttemptIds[taskId] = (downloadAttemptIds[taskId] ?: 0L) + 1L
        taskJobs.remove(taskId)?.cancel()
        val fileId = activeFileIds.remove(taskId)
        val fileStillInUse = fileId != null && activeFileIds.values.any { it == fileId }
        if (fileId != null && !fileStillInUse) {
            val cancellation = PROCESS_DOWNLOAD_SCOPE.launch {
                runCatching { telegramGateway.cancelDownload(fileId) }
            }
            downloadCancellationJobs[taskId] = cancellation
            cancellation.invokeOnCompletion {
                if (downloadCancellationJobs[taskId] === cancellation) {
                    downloadCancellationJobs.remove(taskId)
                }
            }
        }
        DownloadForegroundService.stop(getApplication(), taskId)
    }

    /** Remove only records already verified missing; never delete a user's existing file. */
    fun removeMissingLibraryRecords(ids: Set<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val missing = _uiState.value.tasks.filter { it.id in ids && it.status == DownloadStatus.Completed }.filter { task ->
                val path = task.localFilePath ?: return@filter true
                runCatching {
                    if (path.startsWith("content://")) getApplication<Application>().contentResolver.openFileDescriptor(android.net.Uri.parse(path), "r")?.use { false } ?: true
                    else !File(path).isFile
                }.getOrDefault(false)
            }.mapTo(HashSet()) { it.id }
            _uiState.update { it.copy(tasks = it.tasks.filterNot { task -> task.id in missing }) }
            persistTasks()
            showDownloadQueuedFeedback("已清理 ${missing.size} 条失效记录，未删除任何文件")
        }
    }

    fun relinkLibraryItem(taskId: String, location: String) {
        _uiState.update { it.copy(tasks = it.tasks.map { task ->
            if (task.id == taskId && task.status == DownloadStatus.Completed) task.copy(localFilePath = location) else task
        }) }
        persistTasks()
        showDownloadQueuedFeedback("已重新关联本地文件")
    }

    fun downloadUpdate() {
        val update = _uiState.value.update
        val url = update.downloadUrl ?: return
        if (!GitHubReleaseUpdater.isTrustedDownloadUrl(url)) {
            _uiState.update {
                it.copy(
                    update = it.update.copy(
                        downloadStatus = UpdateDownloadStatus.Error,
                        downloadError = "更新包下载地址不可信",
                    ),
                )
            }
            return
        }
        update.downloadSize?.let { expectedSize ->
            if (!GitHubReleaseUpdater.isAcceptableApkSize(expectedSize)) {
                _uiState.update {
                    it.copy(
                        update = it.update.copy(
                            downloadStatus = UpdateDownloadStatus.Error,
                            downloadError = "更新包大小异常",
                        ),
                    )
                }
                return
            }
        }
        if (updateDownloadJob?.isActive == true) return
        _uiState.update {
            it.copy(
                update = it.update.copy(
                    downloadStatus = UpdateDownloadStatus.Downloading,
                    downloadedBytes = 0,
                    speedBytesPerSecond = 0,
                    downloadError = null,
                ),
            )
        }
        DownloadForegroundService.start(
            getApplication(),
            UPDATE_OPERATION_ID,
            "正在下载 TG Local ${update.latestVersion.orEmpty()}",
        )
        updateDownloadJob = PROCESS_DOWNLOAD_SCOPE.launch(Dispatchers.IO) {
            runCatching {
                downloadAndValidateUpdate(update, url)
            }.onSuccess { apk ->
                _uiState.update {
                    it.copy(
                        update = it.update.copy(
                            downloadStatus = UpdateDownloadStatus.ReadyToInstall,
                            localApkPath = apk.absolutePath,
                            speedBytesPerSecond = 0,
                        ),
                    )
                }
                DownloadForegroundService.completed(
                    context = getApplication(),
                    operationId = UPDATE_OPERATION_ID,
                    title = "应用更新已就绪",
                    detail = "点击打开 TG Local 安装新版本",
                )
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        update = it.update.copy(
                            downloadStatus = UpdateDownloadStatus.Error,
                            downloadError = error.message ?: "更新包下载失败",
                            speedBytesPerSecond = 0,
                        ),
                    )
                }
                DownloadForegroundService.failed(
                    context = getApplication(),
                    operationId = UPDATE_OPERATION_ID,
                    title = "应用更新下载失败",
                    detail = error.message ?: "请打开应用重试",
                )
            }
            DownloadForegroundService.stop(getApplication(), UPDATE_OPERATION_ID)
        }
    }

    private fun downloadAndValidateUpdate(update: AppUpdateState, url: String): File {
        check(GitHubReleaseUpdater.isTrustedDownloadUrl(url)) { "更新包下载地址不可信" }
        update.downloadSize?.let { expected ->
            check(GitHubReleaseUpdater.isAcceptableApkSize(expected)) { "更新包大小异常" }
        }
        val updateDirectory = getApplication<Application>().cacheDir
            .resolve("updates")
            .apply { mkdirs() }
        val partialFile = updateDirectory.resolve("tg-local-update.apk.part")
        val finalFile = updateDirectory.resolve("tg-local-update.apk")
        check(!finalFile.exists() || finalFile.delete()) { "无法替换旧更新包" }
        if (partialFile.length() > GitHubReleaseUpdater.MAX_APK_BYTES) {
            partialFile.delete()
        }

        var allowResume = partialFile.isFile && partialFile.length() > 0L
        repeat(2) { attempt ->
            val resumed = downloadUpdateBytes(
                update = update,
                url = url,
                partialFile = partialFile,
                allowResume = allowResume,
            )
            _uiState.update {
                it.copy(
                    update = it.update.copy(
                        downloadStatus = UpdateDownloadStatus.Verifying,
                        speedBytesPerSecond = 0,
                    ),
                )
            }
            val validation = runCatching {
                val actualSize = partialFile.length()
                check(GitHubReleaseUpdater.isAcceptableApkSize(actualSize)) {
                    "更新包大小异常"
                }
                update.downloadSize?.let { expected ->
                    check(actualSize == expected) {
                        "更新包下载不完整（$actualSize / $expected 字节）"
                    }
                }
                update.downloadSha256?.let { expected ->
                    check(partialFile.sha256().equals(expected, ignoreCase = true)) {
                        "更新包校验失败"
                    }
                }
                validateApkIdentity(partialFile)
            }
            if (validation.isSuccess) {
                check(partialFile.renameTo(finalFile)) { "无法保存已校验的更新包" }
                return finalFile
            }
            val error = validation.exceptionOrNull() ?: error("更新包校验失败")
            partialFile.delete()
            // A stale/corrupt resumed .part is retried once from byte zero.
            if (!resumed || attempt > 0) throw error
            allowResume = false
            _uiState.update {
                it.copy(
                    update = it.update.copy(
                        downloadStatus = UpdateDownloadStatus.Downloading,
                        downloadedBytes = 0,
                        speedBytesPerSecond = 0,
                    ),
                )
            }
        }
        error("更新包下载失败")
    }

    /** Returns true when this transfer appended to a pre-existing partial file. */
    private fun downloadUpdateBytes(
        update: AppUpdateState,
        url: String,
        partialFile: File,
        allowResume: Boolean,
    ): Boolean {
        val existingBytes = if (allowResume) partialFile.length() else 0L
        if (!allowResume) partialFile.delete()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "TG-Local/${com.tgdownloader.app.BuildConfig.VERSION_NAME}")
            if (existingBytes > 0) setRequestProperty("Range", "bytes=$existingBytes-")
        }
        try {
            val responseCode = connection.responseCode
            check(GitHubReleaseUpdater.isTrustedDownloadUrl(connection.url.toString())) {
                "更新包重定向到了不可信地址"
            }
            if (responseCode == 416 && existingBytes > 0L) {
                partialFile.delete()
                return downloadUpdateBytes(update, url, partialFile, allowResume = false)
            }
            check(responseCode in 200..299) { "更新包下载失败：HTTP $responseCode" }
            val append = responseCode == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0
            if (!append) partialFile.delete()
            var downloaded = if (append) existingBytes else 0L
            val responseLength = connection.contentLengthLong.coerceAtLeast(0)
            val total = update.downloadSize?.takeIf { it > 0 }
                ?: (downloaded + responseLength).takeIf { it > 0 }
                ?: 0L
            if (total > 0L) {
                check(GitHubReleaseUpdater.isAcceptableApkSize(total)) { "更新包大小异常" }
            }
            var lastReportAt = System.currentTimeMillis()
            var lastReportBytes = downloaded
            connection.inputStream.buffered().use { input ->
                FileOutputStream(partialFile, append).buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        check(downloaded <= GitHubReleaseUpdater.MAX_APK_BYTES) {
                            "更新包超过安全大小上限"
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastReportAt >= 250) {
                            val elapsed = (now - lastReportAt).coerceAtLeast(1)
                            val speed = (downloaded - lastReportBytes) * 1_000L / elapsed
                            reportUpdateProgress(downloaded, total, speed)
                            lastReportAt = now
                            lastReportBytes = downloaded
                        }
                    }
                }
            }
            reportUpdateProgress(downloaded, total, 0)
            return append
        } finally {
            connection.disconnect()
        }
    }

    private fun reportUpdateProgress(downloaded: Long, total: Long, speed: Long) {
        _uiState.update {
            it.copy(
                update = it.update.copy(
                    downloadedBytes = downloaded,
                    downloadSize = total.takeIf { value -> value > 0 } ?: it.update.downloadSize,
                    speedBytesPerSecond = speed,
                ),
            )
        }
        DownloadForegroundService.update(
            getApplication(),
            UPDATE_OPERATION_ID,
            "正在下载应用更新",
            downloaded,
            total,
        )
    }

    @Suppress("DEPRECATION")
    private fun validateApkIdentity(apk: File) {
        val packageManager = getApplication<Application>().packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archive = packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: run {
                apk.delete()
                error("下载的文件不是有效 APK")
            }
        check(archive.packageName == getApplication<Application>().packageName) {
            apk.delete()
            "更新包应用标识不匹配"
        }
        val installed = packageManager.getPackageInfo(
            getApplication<Application>().packageName,
            flags,
        )
        val archiveCode = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
        val installedCode = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        check(archiveCode > installedCode) { "更新包版本不高于当前版本" }
        _uiState.value.update.latestVersionCode?.let { expected -> check(archiveCode == expected.toLong()) { "更新包版本与更新公告不一致" } }
        val archiveSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.signingInfo?.apkContentsSigners.orEmpty()
        } else {
            archive.signatures.orEmpty()
        }
        val installedSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            installed.signingInfo?.apkContentsSigners.orEmpty()
        } else {
            installed.signatures.orEmpty()
        }
        check(
            archiveSignatures.isNotEmpty() &&
                archiveSignatures.any { candidate ->
                    installedSignatures.any { installedSignature ->
                        candidate.toByteArray().contentEquals(installedSignature.toByteArray())
                    }
                },
        ) {
            apk.delete()
            "更新包签名与当前应用不一致"
        }
    }

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun clearDownloadedUpdateCache() {
        getApplication<Application>().cacheDir
            .resolve("updates")
            .listFiles()
            ?.forEach { file -> runCatching { file.delete() } }
    }

    fun deleteLibraryItem(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        PROCESS_DOWNLOAD_SCOPE.launch(Dispatchers.IO) {
            val deleted = task.localFilePath
                ?.takeIf(String::isNotBlank)
                ?.let(::deleteSingleLocalFile)
                ?: true
            if (!deleted) {
                showDownloadQueuedFeedback("本地文件删除失败，媒体库记录已保留")
                return@launch
            }
            task.telegramFileId?.takeIf { it > 0 }?.let { fileId ->
                deleteTelegramCacheIfUnshared(taskId, fileId)
            }
            _uiState.update { state ->
                state.copy(
                    tasks = state.tasks.filterNot { it.id == taskId },
                    selectedTaskIds = state.selectedTaskIds - taskId,
                )
            }
            persistTasks()
        }
    }

    private fun restoreTasks(): List<DownloadTask> {
        val stored = runCatching { taskHistoryStore.readAll() }.getOrNull()
        if (stored != null) return stored.mapIndexedNotNull { index, item ->
            runCatching { restoreTask(item, index) }.getOrNull()
        }
        val raw = preferences.getString(KEY_COMPLETED_TASKS, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        return buildList {
            for (index in 0 until array.length()) {
                // One partially written or obsolete row must not erase the user's
                // entire task/media history. Skip only the row that cannot be read.
                runCatching { restoreTask(array.getJSONObject(index), index) }
                    .getOrNull()
                    ?.let(::add)
            }
        }
    }

    private fun restoreTask(item: JSONObject, index: Int): DownloadTask {
        val savedLocation = item.optString("location")
            .takeIf(String::isNotBlank)
        val restoredCreatedAt = item.optLong("createdAtEpochMillis", 0L)
            .takeIf { it > 0L }
            ?: savedLocation
                ?.takeUnless { it.startsWith("content://") }
                ?.let(::File)
                ?.takeIf(File::exists)
                ?.lastModified()
                ?.takeIf { it > 0L }
            // Old versions did not persist a creation time. Preserve their
            // existing newest-first order within today's group.
            ?: (System.currentTimeMillis() - index)
        val savedStatus = runCatching {
            DownloadStatus.valueOf(
                item.optString("status", DownloadStatus.Completed.name),
            )
        }.getOrDefault(DownloadStatus.Completed)
        val restoredStatus = when (savedStatus) {
            DownloadStatus.Resolving,
            DownloadStatus.Queued,
            DownloadStatus.Downloading,
            DownloadStatus.Exporting,
            -> DownloadStatus.Paused
            else -> savedStatus
        }
        return DownloadTask(
            id = item.getString("id"),
            createdAtEpochMillis = restoredCreatedAt,
            originalLink = item.optString("originalLink"),
            title = item.getString("title"),
            sourceName = item.optString("sourceName", "Telegram"),
            source = runCatching {
                DownloadSource.valueOf(
                    item.optString("source", DownloadSource.PastedLink.name),
                )
            }.getOrDefault(DownloadSource.PastedLink),
            kind = MediaKind.valueOf(item.getString("kind")),
            status = restoredStatus,
            progress = item.optDouble(
                "progress",
                if (restoredStatus == DownloadStatus.Completed) 1.0 else 0.0,
            ).toFloat(),
            downloadedBytes = item.optLong("downloadedBytes", item.optLong("bytes")),
            totalBytes = item.optLong("totalBytes", item.optLong("bytes")),
            errorMessage = item.optString("errorMessage").takeIf(String::isNotBlank),
            localFilePath = savedLocation,
            telegramFileId = item.optInt("telegramFileId").takeIf { it > 0 },
            accountId = item.optLong("accountId").takeIf { it > 0L },
            chatId = item.optLong("chatId").takeIf { it != 0L },
            messageId = item.optLong("messageId").takeIf { it > 0L },
            mimeType = item.optString("mimeType").takeIf(String::isNotBlank),
            cacheOnly = item.optBoolean("cacheOnly", false),
            hiddenFromTaskList = item.optBoolean("hiddenFromTaskList", false),
            durationSeconds = item.optLong("durationSeconds").takeIf { it > 0 },
        )
    }

    private fun persistTasks() {
        persistenceRequests.trySend(Unit)
        lastTaskPersistenceAt = System.currentTimeMillis()
    }

    private fun encodeTask(task: DownloadTask): JSONObject = JSONObject()
                        .put("id", task.id)
                        .put("createdAtEpochMillis", task.createdAtEpochMillis)
                        .put("originalLink", task.originalLink)
                        .put("title", task.title)
                        .put("sourceName", task.sourceName)
                        .put("source", task.source.name)
                        .put("kind", task.kind.name)
                        .put("status", task.status.name)
                        .put("progress", task.progress.toDouble())
                        .put("downloadedBytes", task.downloadedBytes)
                        .put("totalBytes", task.totalBytes)
                        .put("errorMessage", task.errorMessage ?: "")
                        .put("location", task.localFilePath ?: "")
                        .put("telegramFileId", task.telegramFileId ?: 0)
                        .put("accountId", task.accountId ?: 0L)
                        .put("chatId", task.chatId ?: 0L)
                        .put("messageId", task.messageId ?: 0L)
                        .put("mimeType", task.mimeType ?: "")
                        .put("durationSeconds", task.durationSeconds ?: 0L)
                        .put("cacheOnly", task.cacheOnly)
                        .put("hiddenFromTaskList", task.hiddenFromTaskList)

    private fun persistTasksThrottled() {
        if (
            System.currentTimeMillis() - lastTaskPersistenceAt >=
            TASK_PERSIST_INTERVAL_MILLIS
        ) {
            persistTasks()
        }
    }

    private fun restoreMembershipCache(userId: Long): MembershipVerificationState? {
        val cachedUserId = preferences.getLong(KEY_VERIFIED_USER_ID, Long.MIN_VALUE)
        val verifiedAt = preferences.getLong(KEY_MEMBERSHIP_VERIFIED_AT, -1L)
        if (cachedUserId != userId || verifiedAt < 0) return null
        if (
            MembershipVerificationPolicy.needsVerification(
                nowMillis = System.currentTimeMillis(),
                lastVerifiedAtMillis = verifiedAt,
            )
        ) {
            clearMembershipCache()
            return null
        }
        return MembershipVerificationState(
            status = MembershipVerificationStatus.Verified,
            tier = runCatching {
                MembershipTier.valueOf(
                    preferences.getString(KEY_MEMBERSHIP_TIER, MembershipTier.Standard.name)
                        ?: MembershipTier.Standard.name,
                )
            }.getOrDefault(MembershipTier.Standard),
            lastVerifiedAtMillis = verifiedAt,
            message = "已恢复最近的授权验证结果",
        )
    }

    private fun saveMembershipCache(userId: Long, verifiedAt: Long, tier: MembershipTier) {
        preferences.edit()
            .putLong(KEY_VERIFIED_USER_ID, userId)
            .putLong(KEY_MEMBERSHIP_VERIFIED_AT, verifiedAt)
            .putString(KEY_MEMBERSHIP_TIER, tier.name)
            .apply()
    }

    private fun clearMembershipCache() {
        preferences.edit()
            .remove(KEY_VERIFIED_USER_ID)
            .remove(KEY_MEMBERSHIP_VERIFIED_AT)
            .remove(KEY_MEMBERSHIP_TIER)
            .apply()
    }

    private fun hasPremiumChatAccess(state: MainUiState = _uiState.value): Boolean =
        state.membership.status == MembershipVerificationStatus.Verified &&
            state.membership.tier == MembershipTier.Premium

    companion object {
        /**
         * Phase-one runtime ownership: downloads survive Activity/ViewModel
         * destruction while this application process remains alive. A future
         * Room-backed coordinator is still required for process-death recovery.
         */
        private val PROCESS_DOWNLOAD_SCOPE = CoroutineScope(
            SupervisorJob() + Dispatchers.Main.immediate,
        )
        private const val UPDATE_CHECK_INTERVAL_MILLIS = 60L * 60L * 1_000L
        private const val MEMBERSHIP_CHECK_TIMEOUT_MILLIS = 20_000L
        private const val MEMBERSHIP_STALE_AFTER_MILLIS = 30_000L
        private const val TASK_PERSIST_INTERVAL_MILLIS = 2_000L
        private const val CHAT_LIST_LIMIT = 400
        private const val CHAT_SEARCH_LIMIT = 120
        private const val CHAT_SEARCH_DEBOUNCE_MILLIS = 280L
        private const val CHAT_HISTORY_PAGE_SIZE = 30
        private const val CHAT_MEDIA_DOWNLOAD_CONCURRENCY = 3
        private const val DEFAULT_THUMBNAIL_CACHE_LIMIT_MB = 20
        private const val MIN_THUMBNAIL_CACHE_LIMIT_MB = 5
        private const val MAX_THUMBNAIL_CACHE_LIMIT_MB = 500
        private const val BYTES_PER_MEGABYTE = 1024L * 1024L
        private const val PREFERENCES_NAME = "tg_downloader_preferences"
        private const val KEY_USAGE_NOTICE_DISMISSED = "usage_notice_dismissed"
        private const val KEY_COMPLETED_TASKS = "completed_tasks"
        private const val KEY_VERIFIED_USER_ID = "verified_user_id"
        private const val KEY_MEMBERSHIP_VERIFIED_AT = "membership_verified_at"
        private const val KEY_MEMBERSHIP_TIER = "membership_tier"
        private const val KEY_THUMBNAIL_AUTO_CLEANUP = "thumbnail_auto_cleanup"
        private const val KEY_THUMBNAIL_CACHE_LIMIT_MB = "thumbnail_cache_limit_mb"
        private const val CHAT_MEDIA_FILTER_INITIAL_ITEMS = 12
        private const val CHAT_MEDIA_FILTER_AUTO_FILL_PAGES = 6
        private const val CHAT_MEDIA_MANUAL_SEEK_PAGES = 12
        private const val UPDATE_OPERATION_ID = "app-update"
        private val ACTIVE_DOWNLOAD_STATUSES = setOf(
            DownloadStatus.Resolving,
            DownloadStatus.Queued,
            DownloadStatus.Downloading,
            DownloadStatus.Exporting,
        )
    }

}

fun TelegramMediaItem.key(): String = "$chatId:$messageId:$fileId"

/** Forces Compose image state to restart only for this exact media/thumbnail pair. */
fun TelegramMediaItem.thumbnailIdentity(): String = buildString {
    append(key())
    append(':')
    append(thumbnailFileId ?: 0)
    append(':')
    append(minithumbnailBytes?.contentHashCode() ?: 0)
}
