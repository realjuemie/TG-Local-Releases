package com.tgdownloader.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import com.tgdownloader.app.BuildConfig
import com.tgdownloader.app.domain.gateway.TelegramGateway
import com.tgdownloader.app.domain.MessageLinkParser
import com.tgdownloader.app.domain.model.DownloadProgress
import com.tgdownloader.app.domain.model.MediaKind
import com.tgdownloader.app.domain.model.MembershipCheckResult
import com.tgdownloader.app.domain.model.MembershipTier
import com.tgdownloader.app.domain.model.ResolvedTelegramMessage
import com.tgdownloader.app.domain.model.TelegramAuthState
import com.tgdownloader.app.domain.model.TelegramChatKind
import com.tgdownloader.app.domain.model.TelegramChatMediaPage
import com.tgdownloader.app.domain.model.TelegramChatSummary
import com.tgdownloader.app.domain.model.TelegramMediaItem
import com.tgdownloader.app.domain.model.TelegramUserProfile
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import dev.g000sha256.tdl.dto.AuthorizationStateClosing
import dev.g000sha256.tdl.dto.AuthorizationStateLoggingOut
import dev.g000sha256.tdl.dto.AuthorizationState
import dev.g000sha256.tdl.dto.AuthorizationStateReady
import dev.g000sha256.tdl.dto.AuthorizationStateWaitCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPassword
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPhoneNumber
import dev.g000sha256.tdl.dto.AuthorizationStateWaitTdlibParameters
import dev.g000sha256.tdl.dto.File
import dev.g000sha256.tdl.dto.LinkPreview
import dev.g000sha256.tdl.dto.LinkPreviewAlbumMediaPhoto
import dev.g000sha256.tdl.dto.LinkPreviewAlbumMediaVideo
import dev.g000sha256.tdl.dto.LinkPreviewTypeAlbum
import dev.g000sha256.tdl.dto.LinkPreviewTypeAnimation
import dev.g000sha256.tdl.dto.LinkPreviewTypeDocument
import dev.g000sha256.tdl.dto.LinkPreviewTypeEmbeddedVideoPlayer
import dev.g000sha256.tdl.dto.LinkPreviewTypePhoto
import dev.g000sha256.tdl.dto.LinkPreviewTypeVideo
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.MessageAnimation
import dev.g000sha256.tdl.dto.MessagePhoto
import dev.g000sha256.tdl.dto.MessageText
import dev.g000sha256.tdl.dto.MessageVideo
import dev.g000sha256.tdl.dto.MessageVideoNote
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.NetworkType
import dev.g000sha256.tdl.dto.NetworkTypeMobile
import dev.g000sha256.tdl.dto.NetworkTypeNone
import dev.g000sha256.tdl.dto.NetworkTypeOther
import dev.g000sha256.tdl.dto.NetworkTypeWiFi
import dev.g000sha256.tdl.dto.ChatMemberStatusAdministrator
import dev.g000sha256.tdl.dto.ChatMemberStatusCreator
import dev.g000sha256.tdl.dto.ChatMemberStatusMember
import dev.g000sha256.tdl.dto.ChatMemberStatusRestricted
import dev.g000sha256.tdl.dto.ChatListArchive
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatTypeBasicGroup
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.ChatTypeSecret
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.UserTypeBot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File as IoFile
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

class TdlibTelegramGateway private constructor(
    context: Context,
) : TelegramGateway {
    private val context = context.applicationContext
    private val gatewayJob = SupervisorJob()
    private val scope = CoroutineScope(gatewayJob + Dispatchers.IO)
    @Volatile
    private var client = TdlClient.create()
    private val authorizationStateMutex = Mutex()
    private val clientLifecycleMutex = Mutex()
    private val membershipIdentityMutex = Mutex()
    private val thumbnailCacheMutex = Mutex()
    private val thumbnailPermits = Semaphore(4)
    private val thumbnailLocks = Array(64) { Mutex() }
    private val thumbnailPins = ConcurrentHashMap<String, Long>()
    private var cacheEpoch = this.context.getSharedPreferences("tg_thumbnail_identity", Context.MODE_PRIVATE)
        .getLong("epoch", 1L)
    private val summaryPermits = Semaphore(8)
    private val knownChatSummaries = ConcurrentHashMap<Long, TelegramChatSummary>()
    private val connectivityManager =
        this.context.getSystemService(ConnectivityManager::class.java)
    private val thumbnailCacheDir = this.context.cacheDir.resolve("tg_thumbnail_cache")
    private var authorizationUpdatesJob: Job? = null
    private var supergroupUpdatesJob: Job? = null
    private var userUpdatesJob: Job? = null
    private var accountAvatarJob: Job? = null
    private var accountAvatarIdentity: AccountAvatarIdentity? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var gatewayClosed = false
    private var tdlibConfigured = false
    private val validatedMembershipChatUsers = ConcurrentHashMap.newKeySet<Long>()
    private val _authState = MutableStateFlow<TelegramAuthState>(
        TelegramAuthState.LoggedOut,
    )
    private val _profile = MutableStateFlow<TelegramUserProfile?>(null)
    private val _authorizedGroupMembershipUpdates = MutableSharedFlow<Boolean>(
        extraBufferCapacity = 1,
    )

    override val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()
    override val profile: StateFlow<TelegramUserProfile?> = _profile.asStateFlow()
    override val authorizedGroupMembershipUpdates: Flow<Boolean> =
        _authorizedGroupMembershipUpdates.asSharedFlow()

    init {
        subscribeToClient(client)
        registerNetworkCallback()

        scope.launch {
            runCatching { refreshSession() }
                .onFailure {
                    _authState.value = TelegramAuthState.Error(
                        it.message ?: "无法启动 Telegram",
                    )
                }
        }
    }

    private fun subscribeToClient(sourceClient: TdlClient) {
        authorizationUpdatesJob?.cancel()
        supergroupUpdatesJob?.cancel()
        userUpdatesJob?.cancel()
        userUpdatesJob = sourceClient.userUpdates.onEach { update ->
            authorizationStateMutex.withLock {
                if (sourceClient === client && _profile.value?.id == update.user.id &&
                    _authState.value is TelegramAuthState.LoggedIn) {
                    publishCurrentUser(sourceClient, update.user)
                }
            }
        }.launchIn(scope)
        authorizationUpdatesJob = sourceClient.authorizationStateUpdates
            .onEach { update ->
                handleAuthorizationState(sourceClient, update.authorizationState)
            }
            .launchIn(scope)
        supergroupUpdatesJob = sourceClient.supergroupUpdates
            .filter { update ->
                sourceClient === client &&
                    update.supergroup.id == AUTHORIZED_SUPERGROUP_ID
            }
            .map { it.supergroup.status.isCurrentMember() }
            .onEach(_authorizedGroupMembershipUpdates::emit)
            .launchIn(scope)
    }

    private suspend fun handleAuthorizationState(
        sourceClient: TdlClient,
        state: AuthorizationState,
    ) {
        var restartClosedClient = false
        authorizationStateMutex.withLock {
            if (sourceClient !== client || gatewayClosed) return@withLock
            when (state) {
            is AuthorizationStateWaitTdlibParameters -> if (!tdlibConfigured) {
                configureTdlib(sourceClient)
                tdlibConfigured = true
            }
            is AuthorizationStateWaitPhoneNumber -> {
                clearAccountAvatar()
                _profile.value = null
                _authState.value = TelegramAuthState.WaitingForPhone
            }
            is AuthorizationStateWaitCode -> {
                _authState.value = TelegramAuthState.WaitingForCode
            }
            is AuthorizationStateWaitPassword -> {
                _authState.value = TelegramAuthState.WaitingForPassword
            }
            is AuthorizationStateReady -> {
                loadCurrentUser()
            }
            is AuthorizationStateLoggingOut,
            is AuthorizationStateClosing,
            -> {
                clearAccountAvatar()
                _profile.value = null
                _authState.value = TelegramAuthState.LoggedOut
                validatedMembershipChatUsers.clear()
                knownChatSummaries.clear()
            }
            is AuthorizationStateClosed -> {
                clearAccountAvatar()
                _profile.value = null
                _authState.value = TelegramAuthState.LoggedOut
                validatedMembershipChatUsers.clear()
                tdlibConfigured = false
                restartClosedClient = true
            }
            else -> Unit
        }
        }
        if (restartClosedClient) {
            scope.launch { recreateClosedClient(sourceClient) }
        }
    }

    private suspend fun recreateClosedClient(closedClient: TdlClient) {
        clientLifecycleMutex.withLock {
            if (gatewayClosed || client !== closedClient) return
            val replacement = TdlClient.create()
            client = replacement
            tdlibConfigured = false
            subscribeToClient(replacement)
            runCatching {
                replacement.setNetworkType(currentNetworkType()).valueOrThrow()
                val state = replacement.getAuthorizationState().valueOrThrow()
                handleAuthorizationState(replacement, state)
            }.onFailure { error ->
                if (replacement === client && !gatewayClosed) {
                    _authState.value = TelegramAuthState.Error(
                        error.message ?: "无法重新启动 Telegram",
                    )
                }
            }
        }
    }

    override suspend fun refreshSession() {
        withTimeout(SESSION_REFRESH_TIMEOUT_MILLIS) {
            val currentClient = client
            currentClient.setNetworkType(currentNetworkType()).valueOrThrow()
            handleAuthorizationState(
                currentClient,
                currentClient.getAuthorizationState().valueOrThrow(),
            )
        }
    }

    private fun currentNetworkType(): NetworkType {
        val network = connectivityManager.activeNetwork ?: return NetworkTypeNone()
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return NetworkTypeNone()
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                NetworkTypeWiFi()
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                NetworkTypeMobile()
            else -> NetworkTypeOther()
        }
    }

    private fun hasUsableNetwork(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallback() {
        if (networkCallback != null) return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = updateTdlibNetworkType()

            override fun onLost(network: Network) = updateTdlibNetworkType()

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) = updateTdlibNetworkType()
        }
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }.onSuccess {
            networkCallback = callback
        }
    }

    private fun updateTdlibNetworkType() {
        if (gatewayClosed) return
        scope.launch {
            val currentClient = client
            runCatching {
                currentClient.setNetworkType(currentNetworkType()).valueOrThrow()
            }
        }
    }

    override suspend fun submitPhone(phone: String) {
        client.setAuthenticationPhoneNumber(
            phoneNumber = phone.trim(),
            settings = null,
        ).valueOrThrow()
    }

    override suspend fun submitCode(code: String) {
        client.checkAuthenticationCode(code.trim()).valueOrThrow()
    }

    override suspend fun submitPassword(password: String) {
        client.checkAuthenticationPassword(password).valueOrThrow()
    }

    override suspend fun verifyAuthorizedGroupMembership(
        userId: Long,
    ): MembershipCheckResult {
        val checkedAt = System.currentTimeMillis()
        membershipIdentityMutex.withLock {
            if (userId !in validatedMembershipChatUsers) {
                val inviteInfo = client.checkChatInviteLink(
                    BuildConfig.AUTHORIZED_GROUP_INVITE_LINK,
                ).valueOrThrow()
                if (inviteInfo.chatId == 0L) {
                    return MembershipCheckResult(
                        isMember = false,
                        checkedAtMillis = checkedAt,
                        message = "当前账号尚未加入授权群",
                    )
                }
                check(inviteInfo.chatId == BuildConfig.AUTHORIZED_GROUP_CHAT_ID) {
                    "授权群链接与 Chat ID 不匹配"
                }
                validatedMembershipChatUsers += userId
            }
        }
        val member = client.getChatMember(
            chatId = BuildConfig.AUTHORIZED_GROUP_CHAT_ID,
            memberId = MessageSenderUser(userId),
        ).valueOrThrow()
        val isMember = member.status.isCurrentMember()
        // TDLib exposes an owner-assigned member title as ChatMember.tag. Any
        // non-blank tag is enough for the premium tier; administrator rights are
        // deliberately not used as a shortcut, so this never broadens access.
        val tier = when {
            !isMember -> MembershipTier.None
            member.tag.isNotBlank() -> MembershipTier.Premium
            else -> MembershipTier.Standard
        }
        return MembershipCheckResult(
            isMember = isMember,
            tier = tier,
            checkedAtMillis = checkedAt,
            message = if (isMember) {
                "授权群成员资格已通过当前账号验证"
            } else {
                "当前账号尚未加入授权群"
            },
        )
    }

    override suspend fun resolveMessageLink(link: String, includeAlbum: Boolean): ResolvedTelegramMessage {
        // Normalize Telegram's media-only `?single` suffix before handing the
        // URL to TDLib. The suffix is a client display hint and some channel
        // links are rejected by getMessageLinkInfo when it is left attached.
        val parsedLink = MessageLinkParser.parse(link)
        val normalizedLink = parsedLink?.raw ?: link.trim()
        val linkInfoResult = runCatching {
            client.getMessageLinkInfo(normalizedLink).valueOrThrow()
        }
        val info = linkInfoResult.getOrNull()
        // getMessageLinkInfo is not fully reliable for account-visible /c/ links
        // (and occasionally returns a chat without the message). Resolve the
        // deterministic private-channel chat id and request the exact message as
        // a supported TDLib fallback. This doesn't bypass Telegram permissions:
        // getChat/getMessage still authorize against the signed-in account.
        val directFallback = if (info?.message == null && parsedLink != null) {
            runCatching {
                val fallbackChat = when {
                    parsedLink.username != null ->
                        client.searchPublicChat(parsedLink.username).valueOrThrow()
                    parsedLink.privateChannelId != null ->
                        client.getChat(
                            telegramPrivateChannelChatId(parsedLink.privateChannelId),
                        ).valueOrThrow()
                    else -> error("链接缺少频道信息")
                }
                fallbackChat to client.getMessage(
                    chatId = fallbackChat.id,
                    messageId = parsedLink.messageId,
                ).valueOrThrow()
            }.getOrNull()
        } else {
            null
        }
        val message = info?.message ?: directFallback?.second
            ?: throw linkInfoResult.exceptionOrNull()
                ?: error("无法读取消息；请确认账号有权访问该群组或频道")
        val resolvedChatId = info?.chatId?.takeIf { it != 0L } ?: directFallback?.first?.id
            ?: error("无法确定消息所属频道")
        val chat = directFallback?.first?.takeIf { it.id == resolvedChatId }
            ?: client.getChat(resolvedChatId).valueOrThrow()
        // A protected message can still be readable by the signed-in account and
        // therefore playable through TDLib's managed cache. Preserve canBeSaved on
        // the resolved item instead of rejecting the link here; the download layer
        // will use the regular file path for saveable media and the playback-cache
        // path for protected media, matching the chat-media workflow.
        val messages = if (includeAlbum) expandMatchedMediaAlbums(resolvedChatId, listOf(message)) else listOf(message)
        val items = messages.flatMap { it.toDownloadableMediaItems() }
            .map { it.copy(chatId = resolvedChatId) }
        check(items.isNotEmpty()) { "这条消息没有支持下载的媒体" }
        return ResolvedTelegramMessage(
            chatId = resolvedChatId,
            messageId = message.id,
            chatTitle = chat.title,
            items = if (includeAlbum) items else items.take(1),
        )
    }

    override suspend fun getDownloadableChats(limit: Int): List<TelegramChatSummary> {
        check(_profile.value != null) { "请先登录 Telegram 账号" }
        val safeLimit = limit.coerceIn(40, 10_000)
        // loadChats advances TDLib's server-backed ordered list. A single call only
        // exposes the next bounded batch, which made older private chats and bots
        // disappear once an account had more than roughly one page of conversations.
        // Load several pages for both main and archive lists before taking a snapshot.
        coroutineScope { listOf(ChatListMain(), ChatListArchive()).map { chatList -> async {
            val available = client.getChats(chatList, safeLimit).valueOrThrow().chatIds.size
            val remaining = (safeLimit - available).coerceAtLeast(0)
            for (page in 0 until ((remaining + CHAT_LIST_LOAD_PAGE_SIZE - 1) / CHAT_LIST_LOAD_PAGE_SIZE)) {
                val loaded = try {
                    client.loadChats(chatList, CHAT_LIST_LOAD_PAGE_SIZE).valueOrThrow()
                    true
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    if (error.isChatListExhausted()) {
                        false
                    } else {
                        throw IllegalStateException(
                            "加载 Telegram 聊天列表失败：${error.userFacingMessage()}",
                            error,
                        )
                    }
                }
                // TDLib reports "all chats have been loaded" as an error; that is a
                // normal terminal state and there is no reason to issue more requests.
                if (!loaded) break
            }
        } }.awaitAll() }
        val chatIds = (
            client.getChats(ChatListMain(), safeLimit).valueOrThrow().chatIds.asList() +
                client.getChats(ChatListArchive(), safeLimit).valueOrThrow().chatIds.asList()
            ).distinct()
        return resolveChatSummaries(chatIds, "读取聊天列表")
            .sortedByDescending(TelegramChatSummary::lastMessageDate)
    }

    override suspend fun searchDownloadableChats(
        query: String,
        limit: Int,
        kind: TelegramChatKind?,
    ): List<TelegramChatSummary> {
        check(_profile.value != null) { "请先登录 Telegram 账号" }
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) return emptyList()
        val safeLimit = limit.coerceIn(20, 1000)

        // Independent indexes can be queried concurrently; avoid making a slow
        // public lookup block already available private/contact matches.
        val sourceLimit = if (kind == null) safeLimit else (safeLimit * 4).coerceAtMost(1000)
        val results = coroutineScope {
            listOf<suspend () -> List<Long>>(
                { client.searchChats(normalizedQuery, null, sourceLimit).valueOrThrow().chatIds.asList() },
                { client.searchChatsOnServer(normalizedQuery, null, sourceLimit).valueOrThrow().chatIds.asList() },
                { client.searchPublicChats(normalizedQuery.removePrefix("@"), null).valueOrThrow().chatIds.asList() },
                { client.searchContacts(normalizedQuery.removePrefix("@"), sourceLimit).valueOrThrow().userIds.asList() },
            ).map { request -> async {
                runCatching { request() }.onFailure { if (it is CancellationException) throw it }
            } }.awaitAll()
        }
        if (results.all { it.isFailure }) {
            val cause = results.firstNotNullOfOrNull { it.exceptionOrNull() }
            throw IllegalStateException(
                "搜索 Telegram 聊天失败：${cause.userFacingMessage()}",
                cause,
            )
        }
        val contactChatIds = coroutineScope { results[3].getOrDefault(emptyList()).map { userId -> async {
            summaryPermits.withPermit {
                runCatching { client.createPrivateChat(userId, false).valueOrThrow().id }
                    .onFailure { if (it is CancellationException) throw it }.getOrNull()
            }
        } }.awaitAll().filterNotNull() }

        val chatIds = (results.take(3).flatMap { it.getOrDefault(emptyList()) } + contactChatIds)
            .distinct()
        return resolveChatSummaries(chatIds, "读取搜索结果")
            .filter { kind == null || it.kind == kind }
            .sortedByDescending(TelegramChatSummary::lastMessageDate)
            .take(safeLimit)
    }

    private suspend fun resolveChatSummaries(
        chatIds: List<Long>,
        operation: String,
    ): List<TelegramChatSummary> {
        val results = coroutineScope { chatIds.map { chatId -> async {
            summaryPermits.withPermit {
                runCatching { chatSummary(chatId) }.onFailure { if (it is CancellationException) throw it }
            }
        } }.awaitAll() }
        val summaries = results.mapNotNull { it.getOrNull() }
        summaries.forEach { knownChatSummaries[it.id] = it }
        val failures = results.mapNotNull { it.exceptionOrNull() }
        if (chatIds.isNotEmpty() && summaries.isEmpty() && failures.isNotEmpty()) {
            val cause = failures.first()
            throw IllegalStateException(
                "${operation}失败：${cause.userFacingMessage()}",
                cause,
            )
        }
        return summaries
    }

    override suspend fun getKnownDownloadableChats(limit: Int): List<TelegramChatSummary> {
        if (_profile.value == null) return emptyList()
        if (knownChatSummaries.isNotEmpty()) return knownChatSummaries.values
            .sortedByDescending { it.lastMessageDate }.take(limit.coerceIn(1, 10_000))
        val ids = (client.getChats(ChatListMain(), limit.coerceIn(1, 10_000)).valueOrThrow().chatIds.asList() +
            client.getChats(ChatListArchive(), limit.coerceIn(1, 10_000)).valueOrThrow().chatIds.asList()).distinct()
        return resolveChatSummaries(ids, "读取本地聊天")
    }

    private suspend fun chatSummary(chatId: Long): TelegramChatSummary? {
        val chat = client.getChat(chatId).valueOrThrow()
        val kind = when (val type = chat.type) {
            is ChatTypeBasicGroup -> TelegramChatKind.Group
            is ChatTypeSupergroup -> if (type.isChannel) {
                TelegramChatKind.Channel
            } else {
                TelegramChatKind.Group
            }
            is ChatTypePrivate -> {
                val user = client.getUser(type.userId).valueOrThrow()
                if (user.type is UserTypeBot) TelegramChatKind.Bot else TelegramChatKind.Private
            }
            is ChatTypeSecret -> {
                val user = client.getUser(type.userId).valueOrThrow()
                if (user.type is UserTypeBot) TelegramChatKind.Bot else TelegramChatKind.Private
            }
            else -> return null
        }
        return TelegramChatSummary(
            id = chat.id,
            title = chat.title.ifBlank { "Telegram 聊天" },
            kind = kind,
            hasProtectedContent = chat.hasProtectedContent,
            lastMessageDate = chat.lastMessage?.date ?: 0,
            avatarFileId = chat.photo?.small?.id,
            avatarMinithumbnailBytes = chat.photo?.minithumbnail?.data,
        )
    }

    override suspend fun getChatMedia(
        chatId: Long,
        fromMessageId: Long,
        limit: Int,
    ): TelegramChatMediaPage {
        check(_profile.value != null) { "请先登录 Telegram 账号" }
        // Do not block the whole chat based on hasProtectedContent. Individual
        // message.canBeSaved values are the supported TDLib boundary.
        client.getChat(chatId).valueOrThrow()
        val safeLimit = limit.coerceIn(20, 100)
        val items = mutableListOf<TelegramMediaItem>()
        var cursor = fromMessageId
        var nextMessageId: Long? = null
        var canContinue = true

        // getChatHistory paginates raw messages, not media. A raw page can be
        // entirely text/service messages, which previously made Refresh appear
        // empty and made the first media show only after pressing Next. Scan a
        // small bounded number of contiguous history pages per UI page. The last
        // consumed raw-message id remains the one and only next-page cursor.
        repeat(CHAT_MEDIA_HISTORY_SCAN_PAGES) {
            if (!canContinue || items.size >= safeLimit) return@repeat
            val rawMessages = client.getChatHistory(
                chatId = chatId,
                fromMessageId = cursor,
                // TDLib includes fromMessageId at offset 0. Passing the last id
                // again and removing that single overlap avoids both gaps and
                // duplicates between requests.
                offset = 0,
                limit = safeLimit,
                onlyLocal = false,
            ).valueOrThrow().messages.filterNotNull()
            val newMessages = rawMessages.filter { message ->
                cursor == 0L || message.id != cursor
            }
            val advancedCursor = newMessages.minOfOrNull { it.id }
                ?.takeIf { it > 0 && (cursor == 0L || it < cursor) }
            if (advancedCursor == null) {
                canContinue = false
                return@repeat
            }
            items += newMessages.flatMap { message -> message.toDownloadableMediaItems() }
            cursor = advancedCursor
            nextMessageId = advancedCursor
        }
        return TelegramChatMediaPage(
            items = items
                .map { it.copy(chatId = chatId) }
                .distinctBy { "${it.chatId}:${it.messageId}:${it.fileId}" },
            nextFromMessageId = nextMessageId,
            // A short TDLib page is not proof of end-of-history. Only a page that
            // cannot advance beyond its incoming cursor closes pagination.
            hasMore = canContinue && nextMessageId != null,
        )
    }

    override suspend fun getChatMediaAroundDate(
        chatId: Long,
        dateEpochSeconds: Int,
        limit: Int,
    ): TelegramChatMediaPage {
        check(_profile.value != null) { "请先登录 Telegram 账号" }
        require(dateEpochSeconds > 0) { "请选择有效日期" }
        val anchor = client.getChatMessageByDate(chatId, dateEpochSeconds).valueOrThrow()
        val page = getChatMedia(chatId, anchor.id, limit)
        return page.copy(items = (anchor.toDownloadableMediaItems().map { it.copy(chatId = chatId) } + page.items)
            .distinctBy { "${it.chatId}:${it.messageId}:${it.fileId}" })
    }

    override suspend fun searchChatMedia(
        chatId: Long,
        query: String,
        fromMessageId: Long,
        limit: Int,
    ): TelegramChatMediaPage = coroutineScope {
        check(_profile.value != null) { "请先登录 Telegram 账号" }
        val normalizedQuery = query.trim()
        check(normalizedQuery.isNotBlank()) { "请输入要搜索的消息内容" }
        val safeLimit = limit.coerceIn(20, 100)
        val localScanRequest = async {
            scanHistoryForFuzzyMediaMatches(chatId, normalizedQuery, fromMessageId, safeLimit)
        }
        val result = client.searchChatMessages(
            chatId,
            null,
            normalizedQuery,
            null,
            fromMessageId,
            0,
            safeLimit,
            null,
        ).valueOrThrow()
        val serverMatches = result.messages.filterNotNull()

        // TDLib's server-side text index is excellent for complete words, but it
        // can miss partial Chinese/English terms and metadata such as a document
        // file name or a link-preview title. Scan a bounded raw-history window in
        // parallel and apply a tolerant local match. The returned cursor follows
        // this contiguous history window, so repeated "load more" never skips an
        // interval of messages even when server matches are much older.
        val localScan = localScanRequest.await()
        val messages = (serverMatches + localScan.matches).distinctBy { it.id }
        // Telegram albums are represented as several adjacent messages sharing
        // mediaAlbumId. Only one member normally owns the caption, therefore a
        // text search returns that member instead of the complete album. Expand
        // every matched album around its hit before converting messages to media.
        val expandedMessages = expandMatchedMediaAlbums(chatId, messages)
        val items = expandedMessages
            .flatMap { it.toDownloadableMediaItems() }
            .map { it.copy(chatId = chatId) }
            .distinctBy { "${it.chatId}:${it.messageId}:${it.fileId}" }
        val nextMessageId = localScan.nextFromMessageId
        TelegramChatMediaPage(
            items = items,
            nextFromMessageId = nextMessageId,
            hasMore = localScan.hasMore && nextMessageId != null,
        )
    }

    private data class LocalMediaSearchScan(
        val matches: List<Message>,
        val nextFromMessageId: Long?,
        val hasMore: Boolean,
    )

    /**
     * Searches a contiguous portion of history with Unicode/case/spacing tolerant
     * matching. More than one raw history page is read because media is sparse in
     * many chats; the bound keeps one UI request responsive on very large chats.
     */
    private suspend fun scanHistoryForFuzzyMediaMatches(
        chatId: Long,
        query: String,
        fromMessageId: Long,
        pageLimit: Int,
    ): LocalMediaSearchScan {
        val matches = mutableListOf<Message>()
        var cursor = fromMessageId
        var nextCursor: Long? = null
        var hasMore = true
        for (pageIndex in 0 until FUZZY_SEARCH_HISTORY_PAGES) {
            if (!hasMore) break
            val messages = client.getChatHistory(
                chatId = chatId,
                fromMessageId = cursor,
                offset = 0,
                limit = pageLimit,
                onlyLocal = false,
            ).valueOrThrow().messages
                .filterNotNull()
                .filter { cursor == 0L || it.id != cursor }
            if (messages.isEmpty()) {
                hasMore = false
                nextCursor = null
                break
            }
            matches += messages.filter { it.matchesMediaSearch(query) }
            val oldestId = messages.minOfOrNull { it.id }
                ?.takeIf { it > 0 && (cursor == 0L || it < cursor) }
            if (oldestId == null) {
                hasMore = false
                nextCursor = null
                break
            }
            nextCursor = oldestId
            cursor = oldestId
            // Stop once a useful screen is available. Exact TDLib matches are
            // merged separately, so this loop mainly fills fuzzy/metadata hits.
            if (matches.size >= FUZZY_SEARCH_TARGET_MATCHES) break
        }
        return LocalMediaSearchScan(
            matches = matches.distinctBy { it.id },
            nextFromMessageId = nextCursor,
            hasMore = hasMore && nextCursor != null,
        )
    }

    /**
     * Completes albums returned by searchChatMessages.
     *
     * A Telegram media album currently contains at most ten adjacent messages.
     * Reading ten newer and ten older messages around the matching member covers
     * the whole group even when the caption is attached to its first/last item.
     * A failed expansion keeps the original hit so search remains usable when
     * remote history is temporarily unavailable.
     */
    private suspend fun expandMatchedMediaAlbums(
        chatId: Long,
        matchedMessages: List<Message>,
    ): List<Message> = coroutineScope {
        val permits = Semaphore(3)
        val groups = matchedMessages.filter { it.mediaAlbumId != 0L }.groupBy { it.mediaAlbumId }
        val expanded = groups.map { (albumId, hits) -> async {
            permits.withPermit {
                runCatching {
                    val matched = hits.first()
                    val sides = listOf(-10, 0).map { offset -> async {
                        runCatching { client.getChatHistory(chatId, matched.id, offset, 11, false)
                            .valueOrThrow().messages.filterNotNull() }
                            .onFailure { if (it is CancellationException) throw it }.getOrDefault(emptyList())
                    } }.awaitAll().flatten()
                    (sides + hits).filter { it.mediaAlbumId == albumId }.distinctBy { it.id }
                }.onFailure { if (it is CancellationException) throw it }.getOrElse { hits }
            }
        } }.awaitAll().flatten()
        (matchedMessages + expanded).distinctBy { it.id }.sortedByDescending { it.id }
    }

    override suspend fun downloadThumbnail(fileId: Int): String? = withContext(Dispatchers.IO) {
        if (fileId <= 0) return@withContext null
        thumbnailLocks[fileId % thumbnailLocks.size].withLock {
          thumbnailPermits.withPermit {
            thumbnailCacheDir.mkdirs()
            // Namespace app-owned thumbnails by account and cache format. TDLib
            // file ids are local database identifiers and may be reused after an
            // account/database reset; an old `$fileId.thumb` could otherwise be
            // shown for an unrelated media item after an upgrade or relogin.
            val accountId = _profile.value?.id ?: 0L
            // v3 invalidates thumbnails written by older builds that could be
            // associated with a recycled list cell/media entry. The UI only ever
            // receives this immutable, file-id-specific app-owned copy.
            val epoch = cacheEpoch
            val target = IoFile(thumbnailCacheDir, "v4_${epoch}_${accountId}_$fileId.thumb")
            thumbnailPins[target.name] = System.currentTimeMillis()
            if (target.isFile && target.length() > 0L) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(target.path, bounds)
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    target.setLastModified(System.currentTimeMillis())
                    return@withPermit target.absolutePath
                }
                target.delete()
            }
            val cached = client.getFile(fileId).valueOrThrow()
            val downloaded = if (cached.local.isDownloadingCompleted && cached.local.path.isNotBlank()) {
                cached
            } else {
                var result: File? = null
                for (attempt in 0..1) {
                    try {
                        result = withTimeout(15_000) { client.downloadFile(
                            fileId = fileId, priority = THUMBNAIL_DOWNLOAD_PRIORITY,
                            offset = 0, limit = 0, synchronous = true,
                        ).valueOrThrow() }
                        break
                    } catch (error: Exception) {
                        if (error is CancellationException && error !is TimeoutCancellationException) throw error
                        currentCoroutineContext().ensureActive()
                        if (attempt == 1) throw error
                        delay(300)
                    }
                }
                requireNotNull(result)
            }
            val source = downloaded.local.path.takeIf {
                downloaded.local.isDownloadingCompleted && it.isNotBlank()
            }?.let(::IoFile) ?: return@withPermit null
            if (accountId != _profile.value?.id || epoch != cacheEpoch) return@withPermit null
            thumbnailCacheMutex.withLock {
                val temporary = IoFile(thumbnailCacheDir, "${target.name}.part")
                try {
                    source.copyTo(temporary, overwrite = true)
                    check(temporary.length() > 0L) { "缩略图为空" }
                    check(temporary.renameTo(target)) { "无法保存缩略图" }
                    target.setLastModified(System.currentTimeMillis())
                } finally { temporary.delete() }
            }
            // A thumbnail id is not proof of exclusive ownership: TDLib may
            // reuse that file for original media or an active export. Only the
            // download/preview coordinator can decide when its source is unused.
            // Image cache cleanup therefore deletes app-owned copies only.
            target.absolutePath
          }
        }
    }

    override suspend fun invalidateThumbnail(fileId: Int) = withContext(Dispatchers.IO) {
        if (fileId <= 0) return@withContext
        thumbnailLocks[fileId % thumbnailLocks.size].withLock {
            val name = "v4_${cacheEpoch}_${_profile.value?.id ?: 0L}_$fileId.thumb"
            thumbnailCacheMutex.withLock {
                IoFile(thumbnailCacheDir, name).delete()
                thumbnailPins.remove(name)
            }
            // Never invalidate the TDLib source here. It may still be used by
            // another download or by a copy already exporting to MediaStore.
            Unit
        }
    }

    override suspend fun cleanupThumbnailCache(maxBytes: Long): Long = thumbnailCacheMutex.withLock {
        thumbnailCacheDir.mkdirs()
        val files = thumbnailCacheDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
        var total = files.sumOf { it.length().coerceAtLeast(0L) }
        if (total > maxBytes.coerceAtLeast(0L)) {
            for (file in files) {
                if (total <= maxBytes) break
                // Keep recently requested/visible files alive. Manual clear (0)
                // intentionally overrides protection; the UI reloads missing paths.
                if (maxBytes > 0 && System.currentTimeMillis() - (thumbnailPins[file.name] ?: 0L) < 60_000L) continue
                val length = file.length().coerceAtLeast(0L)
                if (file.delete()) total -= length
            }
        }
        thumbnailPins.keys.removeAll { name -> !IoFile(thumbnailCacheDir, name).exists() }
        total.coerceAtLeast(0L)
    }

    override fun download(fileId: Int, priority: Int): Flow<DownloadProgress> =
        monitorDownload(
            fileId = fileId,
            priority = priority,
            stalledMessage = "Telegram 文件长时间无下载进度，请检查网络后重试",
        )

    override fun cacheForPlayback(fileId: Int, priority: Int): Flow<DownloadProgress> =
        monitorDownload(
            fileId = fileId,
            priority = priority,
            stalledMessage = "Telegram 播放缓存长时间无进度，请确认账号仍可读取该媒体",
        )

    /**
     * Observes TDLib's managed cache without treating a short inactive state as
     * a permanent failure. TDLib legitimately becomes inactive while reconnecting
     * or waiting for a remote file. Offline time never consumes the connected
     * stall budget; after connectivity returns the request is submitted again.
     */
    private fun monitorDownload(
        fileId: Int,
        priority: Int,
        stalledMessage: String,
    ): Flow<DownloadProgress> = flow {
        check(fileId > 0) { "Telegram 缓存文件不可用" }
        val downloadClient = client
        var file = downloadClient.getFile(fileId).valueOrThrow()
        if (file.local.isDownloadingCompleted && file.local.path.isNotBlank()) {
            emit(file.toProgress())
            return@flow
        }
        file = downloadClient.downloadFile(
            fileId = fileId,
            priority = priority,
            offset = 0,
            limit = 0,
            synchronous = false,
        ).valueOrThrow()
        var lastDownloaded = Long.MIN_VALUE
        var lastProgressAt = SystemClock.elapsedRealtime()
        var lastRequestAt = lastProgressAt
        var wasOffline = !hasUsableNetwork()
        while (true) {
            currentCoroutineContext().ensureActive()
            val now = SystemClock.elapsedRealtime()
            if (file.local.downloadedSize != lastDownloaded || file.local.isDownloadingCompleted) {
                emit(file.toProgress())
                if (lastDownloaded != Long.MIN_VALUE &&
                    file.local.downloadedSize > lastDownloaded
                ) {
                    lastProgressAt = now
                }
                lastDownloaded = file.local.downloadedSize
            }
            if (file.local.isDownloadingCompleted) break

            val networkAvailable = hasUsableNetwork()
            val justReconnected = networkAvailable && wasOffline
            if (!networkAvailable) {
                wasOffline = true
            } else if (justReconnected) {
                // Do not count offline duration as a connected download stall.
                wasOffline = false
                lastProgressAt = now
            }
            when (
                downloadRecoveryAction(
                    networkAvailable = networkAvailable,
                    justReconnected = justReconnected,
                    isDownloadingActive = file.local.isDownloadingActive,
                    millisWithoutProgress = now - lastProgressAt,
                    millisSinceRequest = now - lastRequestAt,
                )
            ) {
                DownloadRecoveryAction.Wait -> Unit
                DownloadRecoveryAction.Retry -> {
                    downloadClient.setNetworkType(currentNetworkType()).valueOrThrow()
                    file = downloadClient.downloadFile(
                        fileId = fileId,
                        priority = priority,
                        offset = 0,
                        limit = 0,
                        synchronous = false,
                    ).valueOrThrow()
                    lastRequestAt = now
                }
                DownloadRecoveryAction.Fail -> error(stalledMessage)
            }
            delay(DOWNLOAD_POLL_INTERVAL_MILLIS)
            file = downloadClient.getFile(fileId).valueOrThrow()
        }
    }

    override suspend fun cancelDownload(fileId: Int) {
        client.cancelDownloadFile(fileId = fileId, onlyIfPending = false).valueOrThrow()
    }

    override suspend fun deleteCachedFile(fileId: Int) {
        if (fileId > 0) client.deleteFile(fileId).valueOrThrow()
    }

    override suspend fun logout() {
        client.logOut().valueOrThrow()
        knownChatSummaries.clear()
        cacheEpoch += 1L
        context.getSharedPreferences("tg_thumbnail_identity", Context.MODE_PRIVATE)
            .edit().putLong("epoch", cacheEpoch).apply()
    }

    override suspend fun close() {
        clientLifecycleMutex.withLock {
            if (gatewayClosed) return
            gatewayClosed = true
            networkCallback?.let { callback ->
                runCatching { connectivityManager.unregisterNetworkCallback(callback) }
            }
            networkCallback = null
            authorizationUpdatesJob?.cancel()
            supergroupUpdatesJob?.cancel()
            userUpdatesJob?.cancel()
            accountAvatarJob?.cancel()
            runCatching { client.close().valueOrThrow() }
            gatewayJob.cancel()
            synchronized(Companion) {
                if (instance === this) instance = null
            }
        }
    }

    private suspend fun configureTdlib(targetClient: TdlClient) {
        val root = context.filesDir.resolve("tdlib").apply { mkdirs() }
        targetClient.setTdlibParameters(
            useTestDc = false,
            databaseDirectory = root.resolve("database").absolutePath,
            filesDirectory = root.resolve("files").absolutePath,
            databaseEncryptionKey = byteArrayOf(),
            useFileDatabase = true,
            useChatInfoDatabase = true,
            useMessageDatabase = true,
            useSecretChats = false,
            apiId = BuildConfig.TELEGRAM_API_ID,
            apiHash = BuildConfig.TELEGRAM_API_HASH,
            systemLanguageCode = "zh-hans",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            systemVersion = "Android ${Build.VERSION.RELEASE}",
            applicationVersion = BuildConfig.VERSION_NAME,
        ).valueOrThrow()
    }

    private suspend fun loadCurrentUser() {
        val sourceClient = client
        val user = sourceClient.getMe().valueOrThrow()
        if (sourceClient === client) publishCurrentUser(sourceClient, user)
    }

    private fun clearAccountAvatar() {
        accountAvatarJob?.cancel()
        accountAvatarJob = null
        accountAvatarIdentity = null
    }

    // Called under authorizationStateMutex, including user-update notifications.
    private fun publishCurrentUser(sourceClient: TdlClient, user: dev.g000sha256.tdl.dto.User) {
        val avatar = user.profilePhoto?.small
        val identity = avatar?.let { AccountAvatarIdentity(user.id, user.profilePhoto!!.id, it.id, cacheEpoch) }
        val unchanged = identity != null && identity == accountAvatarIdentity
        val existingPath = _profile.value?.takeIf { it.id == user.id && unchanged }?.localAvatarPath
            ?.takeIf { IoFile(it).isFile }
        if (!unchanged) clearAccountAvatar()
        accountAvatarIdentity = identity
        val displayName = listOf(user.firstName, user.lastName)
            .filter(String::isNotBlank)
            .joinToString(" ")
            .ifBlank { user.usernames?.activeUsernames?.firstOrNull() ?: user.id.toString() }
        _profile.value = TelegramUserProfile(
            id = user.id,
            displayName = displayName,
            username = user.usernames?.activeUsernames?.firstOrNull(),
            localAvatarPath = existingPath,
        )
        _authState.value = TelegramAuthState.LoggedIn(displayName)
        // Identity/authorization must not wait for an optional avatar transfer.
        if (avatar != null && identity != null && existingPath == null && accountAvatarJob?.isActive != true) {
            accountAvatarJob = scope.launch {
                var target: IoFile? = null
                var published = false
                try {
                    // Never reuse a media-thumbnail cache entry for an account avatar.
                    val file = sourceClient.getFile(avatar.id).valueOrThrow().let {
                        if (it.local.isDownloadingCompleted && it.local.path.isNotBlank()) it
                        else withTimeout(15_000) {
                            sourceClient.downloadFile(avatar.id, THUMBNAIL_DOWNLOAD_PRIORITY, 0, 0, true).valueOrThrow()
                        }
                    }
                    check(file.id == identity.fileId && file.local.isDownloadingCompleted)
                    val directory = context.cacheDir.resolve("account_avatar_cache").apply { mkdirs() }
                    target = IoFile(directory, "account_${user.id}_${java.util.UUID.randomUUID()}.jpg")
                    IoFile(file.local.path).copyTo(target!!, overwrite = false)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(target!!.path, bounds)
                    check(bounds.outWidth > 0 && bounds.outHeight > 0)
                    authorizationStateMutex.withLock {
                        val current = _profile.value
                        if (sourceClient === client && accountAvatarIdentity == identity && current?.id == user.id) {
                            _profile.value = current.copy(localAvatarPath = target!!.absolutePath)
                            published = true
                            // Only this feature's old avatar copies, never Telegram sources or exported media.
                            directory.listFiles()?.filter { it.name.startsWith("account_") && it != target }
                                ?.forEach { it.delete() }
                        }
                    }
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                } finally {
                    if (!published) target?.delete()
                }
            }
        }
    }

    private fun dev.g000sha256.tdl.dto.Message.toMediaItem(): TelegramMediaItem {
        val content = content
        return when (content) {
            is MessagePhoto -> {
                val largestSize = content.photo.sizes.maxByOrNull { it.width * it.height }
                    ?: error("照片没有可下载文件")
                val thumbnailFile = content.photo.sizes
                    .asSequence()
                    .filter { it.photo.id != largestSize.photo.id }
                    .minByOrNull { kotlin.math.abs(maxOf(it.width, it.height) - 480) }
                    ?.photo
                largestSize.photo.toMediaItem(
                    messageId = id,
                    fileName = "photo_$id.jpg",
                    mimeType = "image/jpeg",
                    kind = MediaKind.Photo,
                    caption = content.caption.text,
                    thumbnailFile = thumbnailFile,
                    minithumbnailBytes = content.photo.minithumbnail?.data,
                )
            }
            is MessageVideo -> content.video.video.toMediaItem(
                messageId = id,
                fileName = content.video.fileName.ifBlank { "video_$id.mp4" },
                mimeType = content.video.mimeType,
                kind = MediaKind.Video,
                caption = content.caption.text,
                thumbnailFile = content.video.thumbnail?.file,
                minithumbnailBytes = content.video.minithumbnail?.data,
                durationSeconds = content.video.duration.toLong(),
            )
            is MessageDocument -> content.document.document.toMediaItem(
                messageId = id,
                fileName = content.document.fileName.ifBlank { "document_$id" },
                mimeType = content.document.mimeType,
                kind = if (content.document.isVideoDocument()) {
                    MediaKind.Video
                } else {
                    MediaKind.Document
                },
                caption = content.caption.text,
                thumbnailFile = content.document.thumbnail?.file,
                minithumbnailBytes = content.document.minithumbnail?.data,
            )
            is MessageAnimation -> content.animation.animation.toMediaItem(
                messageId = id,
                fileName = content.animation.fileName.ifBlank { "animation_$id.mp4" },
                mimeType = content.animation.mimeType,
                kind = MediaKind.Video,
                caption = content.caption.text,
                thumbnailFile = content.animation.thumbnail?.file,
                minithumbnailBytes = content.animation.minithumbnail?.data,
                durationSeconds = content.animation.duration.toLong(),
            )
            is MessageVideoNote -> content.videoNote.video.toMediaItem(
                messageId = id,
                fileName = "video_note_$id.mp4",
                mimeType = "video/mp4",
                kind = MediaKind.Video,
                caption = null,
                thumbnailFile = content.videoNote.thumbnail?.file,
                minithumbnailBytes = content.videoNote.minithumbnail?.data,
                durationSeconds = content.videoNote.duration.toLong(),
            )
            is MessageText -> TelegramMediaItem(
                fileId = 0,
                messageId = id,
                fileName = "message_$id.txt",
                mimeType = "text/plain",
                sizeBytes = content.text.text.toByteArray().size.toLong(),
                kind = MediaKind.Text,
                caption = content.text.text,
            )
            else -> error("暂不支持这种消息类型：${content::class.simpleName}")
        }
    }

    private fun dev.g000sha256.tdl.dto.Message.toDownloadableMediaItemOrNull(): TelegramMediaItem? =
        runCatching {
            when (content) {
                is MessagePhoto,
                is MessageVideo,
                is MessageDocument,
                is MessageAnimation,
                is MessageVideoNote,
                -> toMediaItem().copy(date = date, canBeSaved = canBeSaved)
                else -> null
            }
        }.getOrNull()

    /**
     * A TDLib Message usually maps to one file, but MessageText link previews can
     * contain a complete photo/video album. Returning a list here prevents the
     * old one-message/one-file conversion from silently keeping only its first
     * image and dropping the remaining photos or videos.
     */
    private fun Message.toDownloadableMediaItems(): List<TelegramMediaItem> =
        runCatching {
            when (val messageContent = content) {
                is MessagePhoto,
                is MessageVideo,
                is MessageDocument,
                is MessageAnimation,
                is MessageVideoNote,
                -> listOf(toMediaItem())
                is MessageText -> messageContent.linkPreview
                    ?.toDownloadableMediaItems(
                        messageId = id,
                        caption = messageContent.text.text,
                    )
                    .orEmpty()
                else -> emptyList()
            }.map { item ->
                item.copy(date = date, canBeSaved = canBeSaved)
            }
        }.getOrDefault(emptyList())

    private fun Message.matchesMediaSearch(query: String): Boolean {
        val searchable = buildList {
            when (val messageContent = content) {
                is MessagePhoto -> add(messageContent.caption.text)
                is MessageVideo -> {
                    add(messageContent.caption.text)
                    add(messageContent.video.fileName)
                    add(messageContent.video.mimeType)
                }
                is MessageDocument -> {
                    add(messageContent.caption.text)
                    add(messageContent.document.fileName)
                    add(messageContent.document.mimeType)
                }
                is MessageAnimation -> {
                    add(messageContent.caption.text)
                    add(messageContent.animation.fileName)
                    add(messageContent.animation.mimeType)
                }
                is MessageText -> {
                    add(messageContent.text.text)
                    messageContent.linkPreview?.let { preview ->
                        add(preview.title)
                        add(preview.description.text)
                        add(preview.siteName)
                        add(preview.author)
                        add(preview.displayUrl)
                        add(preview.url)
                        addAll(preview.searchableMediaNames())
                    }
                }
                else -> Unit
            }
        }.joinToString(" ")
        return fuzzyContains(searchable, query)
    }

    private fun LinkPreview.searchableMediaNames(): List<String> = when (val previewType = type) {
        is LinkPreviewTypeVideo -> listOf(previewType.video.fileName, previewType.video.mimeType)
        is LinkPreviewTypeDocument -> listOf(previewType.document.fileName, previewType.document.mimeType)
        is LinkPreviewTypeAnimation -> listOf(previewType.animation.fileName, previewType.animation.mimeType)
        is LinkPreviewTypeEmbeddedVideoPlayer -> listOfNotNull(
            previewType.video?.fileName,
            previewType.video?.mimeType,
        )
        is LinkPreviewTypeAlbum -> previewType.media.flatMap { media ->
            when (media) {
                is LinkPreviewAlbumMediaVideo -> listOf(media.video.fileName, media.video.mimeType)
                else -> emptyList()
            }
        }
        else -> emptyList()
    }

    private fun fuzzyContains(source: String, query: String): Boolean {
        val normalizedSource = source.normalizedForSearch()
        val normalizedQuery = query.normalizedForSearch()
        if (normalizedQuery.isBlank()) return true
        if (normalizedSource.contains(normalizedQuery)) return true
        val compactSource = normalizedSource.replace(SEARCH_SPACING, "")
        val compactQuery = normalizedQuery.replace(SEARCH_SPACING, "")
        if (compactQuery.isNotBlank() && compactSource.contains(compactQuery)) return true
        val terms = normalizedQuery.split(SEARCH_SPACING).filter(String::isNotBlank)
        return terms.isNotEmpty() && terms.all { term ->
            normalizedSource.contains(term) || compactSource.contains(term)
        }
    }

    private fun String.normalizedForSearch(): String = Normalizer
        .normalize(this, Normalizer.Form.NFKC)
        .lowercase()
        .replace(SEARCH_PUNCTUATION, " ")
        .replace(SEARCH_SPACING, " ")
        .trim()

    private fun LinkPreview.toDownloadableMediaItems(
        messageId: Long,
        caption: String,
    ): List<TelegramMediaItem> = when (val previewType = type) {
        is LinkPreviewTypeAlbum -> previewType.media.mapIndexedNotNull { index, media ->
            when (media) {
                is LinkPreviewAlbumMediaPhoto -> media.photo.toPreviewPhotoItem(
                    messageId = messageId,
                    index = index,
                    caption = caption.ifBlank { previewType.caption },
                )
                is LinkPreviewAlbumMediaVideo -> media.video.toPreviewVideoItem(
                    messageId = messageId,
                    index = index,
                    caption = caption.ifBlank { previewType.caption },
                )
            }
        }
        is LinkPreviewTypePhoto -> listOfNotNull(
            previewType.photo.toPreviewPhotoItem(messageId, 0, caption),
        )
        is LinkPreviewTypeVideo -> listOf(
            previewType.video.toPreviewVideoItem(messageId, 0, caption),
        )
        is LinkPreviewTypeDocument -> listOf(
            previewType.document.document.toMediaItem(
                messageId = messageId,
                fileName = previewType.document.fileName.ifBlank { "preview_document_$messageId" },
                mimeType = previewType.document.mimeType,
                kind = if (previewType.document.isVideoDocument()) MediaKind.Video else MediaKind.Document,
                caption = caption,
                thumbnailFile = previewType.document.thumbnail?.file,
                minithumbnailBytes = previewType.document.minithumbnail?.data,
            ),
        )
        is LinkPreviewTypeAnimation -> listOf(
            previewType.animation.animation.toMediaItem(
                messageId = messageId,
                fileName = previewType.animation.fileName.ifBlank { "preview_animation_$messageId.mp4" },
                mimeType = previewType.animation.mimeType,
                kind = MediaKind.Video,
                caption = caption,
                thumbnailFile = previewType.animation.thumbnail?.file,
                minithumbnailBytes = previewType.animation.minithumbnail?.data,
                durationSeconds = previewType.animation.duration.toLong(),
            ),
        )
        is LinkPreviewTypeEmbeddedVideoPlayer -> listOfNotNull(
            previewType.video?.toPreviewVideoItem(messageId, 0, caption),
        )
        else -> emptyList()
    }

    private fun dev.g000sha256.tdl.dto.Photo.toPreviewPhotoItem(
        messageId: Long,
        index: Int,
        caption: String,
    ): TelegramMediaItem? {
        val largest = sizes.maxByOrNull { it.width * it.height } ?: return null
        val thumbnail = sizes
            .asSequence()
            .filter { it.photo.id != largest.photo.id }
            .minByOrNull { kotlin.math.abs(maxOf(it.width, it.height) - 480) }
            ?.photo
        return largest.photo.toMediaItem(
            messageId = messageId,
            fileName = "preview_photo_${messageId}_${index + 1}.jpg",
            mimeType = "image/jpeg",
            kind = MediaKind.Photo,
            caption = caption,
            thumbnailFile = thumbnail,
            minithumbnailBytes = minithumbnail?.data,
        )
    }

    private fun dev.g000sha256.tdl.dto.Video.toPreviewVideoItem(
        messageId: Long,
        index: Int,
        caption: String,
    ): TelegramMediaItem = video.toMediaItem(
        messageId = messageId,
        fileName = fileName.ifBlank { "preview_video_${messageId}_${index + 1}.mp4" },
        mimeType = mimeType,
        kind = MediaKind.Video,
        caption = caption,
        thumbnailFile = thumbnail?.file,
        minithumbnailBytes = minithumbnail?.data,
        durationSeconds = duration.toLong(),
    )

    private fun dev.g000sha256.tdl.dto.Document.isVideoDocument(): Boolean {
        if (mimeType.startsWith("video/", ignoreCase = true)) return true
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return extension in VIDEO_FILE_EXTENSIONS
    }

    private fun File.toMediaItem(
        messageId: Long,
        fileName: String,
        mimeType: String?,
        kind: MediaKind,
        caption: String?,
        thumbnailFile: File? = null,
        minithumbnailBytes: ByteArray? = null,
        durationSeconds: Long? = null,
    ) = TelegramMediaItem(
        fileId = id,
        messageId = messageId,
        fileName = fileName,
        mimeType = mimeType,
        sizeBytes = size,
        kind = kind,
        caption = caption,
        thumbnailFileId = thumbnailFile?.id,
        thumbnailLocalPath = thumbnailFile
            ?.local
            ?.path
            ?.takeIf {
                thumbnailFile.local.isDownloadingCompleted &&
                    it.isNotBlank() &&
                    IoFile(it).isFile
            },
        minithumbnailBytes = minithumbnailBytes,
        cachedLocalPath = local.path.takeIf { local.isDownloadingCompleted && it.isNotBlank() },
        durationSeconds = durationSeconds?.takeIf { it > 0 },
    )

    private fun File.toProgress() = DownloadProgress(
        fileId = id,
        downloadedBytes = local.downloadedSize,
        totalBytes = size.takeIf { it > 0 } ?: expectedSize,
        localPath = local.path,
        completed = local.isDownloadingCompleted,
    )

    private fun dev.g000sha256.tdl.dto.ChatMemberStatus.isCurrentMember(): Boolean =
        when (this) {
            is ChatMemberStatusCreator,
            is ChatMemberStatusAdministrator,
            is ChatMemberStatusMember,
            -> true
            is ChatMemberStatusRestricted -> isMember
            else -> false
        }

    companion object {
        private const val SESSION_REFRESH_TIMEOUT_MILLIS = 20_000L
        private const val DOWNLOAD_POLL_INTERVAL_MILLIS = 500L
        private const val THUMBNAIL_DOWNLOAD_PRIORITY = 1
        private const val CHAT_LIST_LOAD_PAGE_SIZE = 100
        private const val CHAT_MEDIA_HISTORY_SCAN_PAGES = 5
        private const val FUZZY_SEARCH_HISTORY_PAGES = 4
        private const val FUZZY_SEARCH_TARGET_MATCHES = 20
        private val SEARCH_PUNCTUATION = Regex("[\\p{P}\\p{S}]+")
        private val SEARCH_SPACING = Regex("\\s+")
        private val AUTHORIZED_SUPERGROUP_ID =
            -BuildConfig.AUTHORIZED_GROUP_CHAT_ID - 1_000_000_000_000L
        private val VIDEO_FILE_EXTENSIONS = setOf(
            "mp4", "mkv", "mov", "avi", "webm", "m4v", "3gp", "ts", "mpeg", "mpg",
        )

        @Volatile
        private var instance: TdlibTelegramGateway? = null

        fun getInstance(context: Context): TdlibTelegramGateway =
            instance ?: synchronized(this) {
                instance ?: TdlibTelegramGateway(context).also { instance = it }
            }
    }
}

internal fun telegramPrivateChannelChatId(privateChannelId: Long): Long {
    require(privateChannelId > 0L) { "Telegram 私密频道 ID 无效" }
    require(privateChannelId <= Long.MAX_VALUE - TELEGRAM_SUPERGROUP_CHAT_ID_PREFIX) {
        "Telegram 私密频道 ID 超出范围"
    }
    return -TELEGRAM_SUPERGROUP_CHAT_ID_PREFIX - privateChannelId
}

internal enum class DownloadRecoveryAction {
    Wait,
    Retry,
    Fail,
}

internal fun downloadRecoveryAction(
    networkAvailable: Boolean,
    justReconnected: Boolean,
    isDownloadingActive: Boolean,
    millisWithoutProgress: Long,
    millisSinceRequest: Long,
    inactiveRetryAfterMillis: Long = 10_000L,
    activeRetryAfterMillis: Long = 30_000L,
    connectedFailureAfterMillis: Long = 180_000L,
): DownloadRecoveryAction {
    if (!networkAvailable) return DownloadRecoveryAction.Wait
    if (millisWithoutProgress >= connectedFailureAfterMillis) {
        return DownloadRecoveryAction.Fail
    }
    if (justReconnected) return DownloadRecoveryAction.Retry
    if (!isDownloadingActive && millisSinceRequest >= inactiveRetryAfterMillis) {
        return DownloadRecoveryAction.Retry
    }
    if (millisWithoutProgress >= activeRetryAfterMillis &&
        millisSinceRequest >= activeRetryAfterMillis
    ) {
        return DownloadRecoveryAction.Retry
    }
    return DownloadRecoveryAction.Wait
}

internal class TdlibRequestException(
    val errorCode: Int,
    errorMessage: String,
) : IllegalStateException("Telegram 错误 $errorCode：$errorMessage")

private fun Throwable.isChatListExhausted(): Boolean =
    this is TdlibRequestException && errorCode == 404

private fun Throwable?.userFacingMessage(): String = when (this) {
    null -> "请检查网络后重试"
    is TdlibRequestException -> message.orEmpty()
    else -> message ?: "请检查网络后重试"
}

private fun <T> TdlResult<T>.valueOrThrow(): T = when (this) {
    is TdlResult.Success -> result
    is TdlResult.Failure -> throw TdlibRequestException(code, message)
}

private const val TELEGRAM_SUPERGROUP_CHAT_ID_PREFIX = 1_000_000_000_000L
