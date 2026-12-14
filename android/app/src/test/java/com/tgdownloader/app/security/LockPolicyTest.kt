package com.tgdownloader.app.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPolicyTest {
    @Test fun coldStartAlwaysLocks() {
        assertTrue(LockPolicy.requiresLock(false, null, 1000, 300))
    }
    @Test fun gracePeriodExpiresAtExactBoundary() {
        assertFalse(LockPolicy.requiresLock(true, 1000, 30999, 30))
        assertTrue(LockPolicy.requiresLock(true, 1000, 31000, 30))
    }
    @Test fun immediateAndClockRollbackAreSafe() {
        assertTrue(LockPolicy.requiresLock(true, 1000, 1000, 0))
        assertTrue(LockPolicy.requiresLock(true, 2000, 1000, 300))
        assertFalse(LockPolicy.requiresLock(true, null, 1000, 0))
    }
}
