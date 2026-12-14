package com.tgdownloader.app.domain.gateway

import com.tgdownloader.app.domain.model.DownloadProgress
import com.tgdownloader.app.domain.model.MembershipCheckResult
import com.tgdownloader.app.domain.model.ResolvedTelegramMessage
import com.tgdownloader.app.domain.model.TelegramAuthState
import com.tgdownloader.app.domain.model.TelegramUserProfile
import com.tgdownloader.app.domain.model.TelegramChatSummary
import com.tgdownloader.app.domain.model.TelegramChatMediaPage
import com.tgdownloader.app.domain.model.TelegramChatKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * TDLib 用户账号适配层。UI 和下载队列只能依赖此接口，不能直接依赖 TDLib 类型。
 */
interface TelegramGateway {
    val authState: StateFlow<TelegramAuthState>
    val profile: StateFlow<TelegramUserProfile?>
    val authorizedGroupMembershipUpdates: Flow<Boolean>

    suspend fun submitPhone(phone: String)
    suspend fun submitCode(code: String)
    suspend fun submitPassword(password: String)
    suspend fun refreshSession()
    suspend fun verifyAuthorizedGroupMembership(userId: Long): MembershipCheckResult
    suspend fun resolveMessageLink(link: String, includeAlbum: Boolean = false): ResolvedTelegramMessage
    suspend fun getDownloadableChats(limit: Int = 80): List<TelegramChatSummary>
    /** Fast snapshot, without waiting for additional remote chat-list pages. */
    suspend fun getKnownDownloadableChats(limit: Int = 400): List<TelegramChatSummary> = emptyList()
    /**
     * Searches the account's local/cloud chat index and Telegram's contact/public
     * index. This complements [getDownloadableChats], whose ordered chat lists may
     * not contain dormant private chats or bots until they are explicitly searched.
     */
    suspend fun searchDownloadableChats(query: String, limit: Int = 80, kind: TelegramChatKind? = null): List<TelegramChatSummary>
    suspend fun getChatMedia(
        chatId: Long,
        fromMessageId: Long = 0,
        limit: Int = 50,
    ): TelegramChatMediaPage
    /** Starts a history page at a server-resolved date, without scanning from today. */
    suspend fun getChatMediaAroundDate(chatId: Long, dateEpochSeconds: Int, limit: Int = 50): TelegramChatMediaPage
    /** Searches message text/captions in one chat and returns matching media. */
    suspend fun searchChatMedia(
        chatId: Long,
        query: String,
        fromMessageId: Long = 0,
        limit: Int = 50,
    ): TelegramChatMediaPage
    suspend fun downloadThumbnail(fileId: Int): String?
    suspend fun invalidateThumbnail(fileId: Int) {}
    /** Returns the current app-owned thumbnail cache size after enforcing its limit. */
    suspend fun cleanupThumbnailCache(maxBytes: Long): Long
    fun download(fileId: Int, priority: Int = 16): Flow<DownloadProgress>
    /**
     * Requests the file through TDLib's managed cache, like an in-app player.
     * Telegram still decides whether the signed-in account may read the bytes.
     */
    fun cacheForPlayback(fileId: Int, priority: Int = 24): Flow<DownloadProgress>
    suspend fun cancelDownload(fileId: Int)
    suspend fun deleteCachedFile(fileId: Int)
    suspend fun logout()
    suspend fun close()
}
