package com.tgdownloader.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MembershipVerificationPolicyTest {
    @Test
    fun `requires verification without cache`() {
        assertTrue(
            MembershipVerificationPolicy.needsVerification(
                nowMillis = 1_000L,
                lastVerifiedAtMillis = null,
            ),
        )
    }

    @Test
    fun `uses fresh verification cache`() {
        assertFalse(
            MembershipVerificationPolicy.needsVerification(
                nowMillis = MembershipVerificationPolicy.CACHE_TTL_MILLIS - 1,
                lastVerifiedAtMillis = 0L,
            ),
        )
    }

    @Test
    fun `rechecks expired or forced cache`() {
        assertTrue(
            MembershipVerificationPolicy.needsVerification(
                nowMillis = MembershipVerificationPolicy.CACHE_TTL_MILLIS,
                lastVerifiedAtMillis = 0L,
            ),
        )
        assertTrue(
            MembershipVerificationPolicy.needsVerification(
                nowMillis = 1_000L,
                lastVerifiedAtMillis = 999L,
                force = true,
            ),
        )
    }
}
