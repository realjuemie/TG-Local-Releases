package com.tgdownloader.app.domain

object MembershipVerificationPolicy {
    const val CACHE_TTL_MILLIS = 15 * 60 * 1000L

    fun needsVerification(
        nowMillis: Long,
        lastVerifiedAtMillis: Long?,
        force: Boolean = false,
    ): Boolean {
        if (force || lastVerifiedAtMillis == null) return true
        if (nowMillis < lastVerifiedAtMillis) return true
        return nowMillis - lastVerifiedAtMillis >= CACHE_TTL_MILLIS
    }
}
