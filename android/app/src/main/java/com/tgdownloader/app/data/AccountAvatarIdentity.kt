package com.tgdownloader.app.data

/** A file id alone is local to a TDLib session and cannot identify a profile photo. */
internal data class AccountAvatarIdentity(val accountId: Long, val photoId: Long, val fileId: Int, val epoch: Long)
