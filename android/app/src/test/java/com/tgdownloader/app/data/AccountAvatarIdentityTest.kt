package com.tgdownloader.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AccountAvatarIdentityTest {
    @Test fun oldAvatarResultsCannotMatchNewAccountPhotoOrSession() {
        val current = AccountAvatarIdentity(100, 200, 10, 1)
        assertEquals(current, current.copy())
        assertNotEquals(current, current.copy(accountId = 101))
        assertNotEquals(current, current.copy(photoId = 201))
        assertNotEquals(current, current.copy(fileId = 11))
        assertNotEquals(current, current.copy(epoch = 2))
    }
}
