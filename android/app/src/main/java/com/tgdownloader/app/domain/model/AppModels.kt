package com.tgdownloader.app.domain.model

enum class AppDestination(val label: String) {
    Home("首页"),
    Tasks("任务"),
    Library("媒体库"),
    Settings("设置"),
    TelegramLogin("登录 Telegram"),
    ChatMedia("群聊 / 机器人"),
}

enum class DownloadStatus {
    Resolving,
    Queued,
    Downloading,
    Paused,
    Exporting,
    Completed,
    Failed,
    Cancelled,
}

enum class MediaKind {
    Photo,
    Video,
    Document,
    Album,
    Text,
}

enum class DownloadSource {
    PastedLink,
    SharedLink,
    ChatMedia,
}

data class DownloadTask(
    val id: String,
    /** Stable creation time used to keep task history grouped by calendar day. */
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val originalLink: String,
    val title: String,
    val sourceName: String,
    val source: DownloadSource,
    val kind: MediaKind,
    val status: DownloadStatus,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSecond: Long = 0,
    val itemCount: Int = 1,
    val currentItem: Int = 1,
    val errorMessage: String? = null,
    val localFilePath: String? = null,
    val telegramFileId: Int? = null,
    /** Telegram account that created this task. Never resume an unfinished task under another account. */
    val accountId: Long? = null,
    /** Stable source identity for chat-media tasks and resolved pasted links. */
    val chatId: Long? = null,
    val messageId: Long? = null,
    val mimeType: String? = null,
    val cacheOnly: Boolean = false,
    /**
     * A completed download can be removed from the task history without removing
     * the exported file (and therefore its media-library entry).  Keep that
     * metadata for the library, but do not show it in the task list again.
     */
    val hiddenFromTaskList: Boolean = false,
    /** Positive video duration in seconds; null means the source did not provide it. */
    val durationSeconds: Long? = null,
)

enum class TelegramChatKind {
    Group,
    Channel,
    Bot,
    Private,
}

data class TelegramChatSummary(
    val id: Long,
    val title: String,
    val kind: TelegramChatKind,
    val hasProtectedContent: Boolean,
    val lastMessageDate: Int = 0,
    /** TDLib file id for the chat's small profile photo. */
    val avatarFileId: Int? = null,
    /** Tiny inline preview supplied by TDLib while the full small photo is loading. */
    val avatarMinithumbnailBytes: ByteArray? = null,
    /** App-owned cached copy; never points into another app's private storage. */
    val avatarLocalPath: String? = null,
)

data class TelegramChatMediaPage(
    val items: List<TelegramMediaItem>,
    val nextFromMessageId: Long?,
    val hasMore: Boolean,
)

data class TelegramUserProfile(
    val id: Long,
    val displayName: String,
    val username: String?,
    val localAvatarPath: String? = null,
)

enum class MembershipVerificationStatus {
    NotChecked,
    Checking,
    Verified,
    Rejected,
    Error,
}

enum class MembershipTier {
    None,
    Standard,
    Premium,
}

data class MembershipVerificationState(
    val status: MembershipVerificationStatus = MembershipVerificationStatus.NotChecked,
    val tier: MembershipTier = MembershipTier.None,
    val lastVerifiedAtMillis: Long? = null,
    val message: String? = null,
)

data class MembershipCheckResult(
    val isMember: Boolean,
    val tier: MembershipTier = MembershipTier.None,
    val checkedAtMillis: Long,
    val message: String? = null,
)

sealed interface TelegramAuthState {
    data object LoggedOut : TelegramAuthState
    data object WaitingForPhone : TelegramAuthState
    data object WaitingForCode : TelegramAuthState
    data object WaitingForPassword : TelegramAuthState
    data class LoggedIn(val displayName: String) : TelegramAuthState
    data class Error(val message: String) : TelegramAuthState
}

data class ResolvedTelegramMessage(
    val chatId: Long,
    val messageId: Long,
    val chatTitle: String,
    val items: List<TelegramMediaItem>,
)

data class TelegramMediaItem(
    val fileId: Int,
    val messageId: Long,
    /** Owning chat. Together with messageId/fileId this is the stable UI identity. */
    val chatId: Long = 0L,
    val fileName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val kind: MediaKind,
    val caption: String?,
    val date: Int = 0,
    val canBeSaved: Boolean = true,
    val thumbnailFileId: Int? = null,
    val thumbnailLocalPath: String? = null,
    val minithumbnailBytes: ByteArray? = null,
    val cachedLocalPath: String? = null,
    val durationSeconds: Long? = null,
)

data class DownloadProgress(
    val fileId: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val localPath: String? = null,
    val completed: Boolean = false,
)
