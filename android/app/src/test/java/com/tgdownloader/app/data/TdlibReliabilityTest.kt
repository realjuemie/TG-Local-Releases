package com.tgdownloader.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TdlibReliabilityTest {
    @Test
    fun `converts private channel id to tdlib chat id`() {
        assertEquals(-1_000_000_123_456L, telegramPrivateChannelChatId(123_456L))
    }

    @Test
    fun `rejects invalid private channel id`() {
        assertThrows(IllegalArgumentException::class.java) {
            telegramPrivateChannelChatId(0L)
        }
    }

    @Test
    fun `offline download waits without consuming retry budget`() {
        assertEquals(
            DownloadRecoveryAction.Wait,
            downloadRecoveryAction(
                networkAvailable = false,
                justReconnected = false,
                isDownloadingActive = false,
                millisWithoutProgress = 600_000L,
                millisSinceRequest = 600_000L,
            ),
        )
    }

    @Test
    fun `reconnected download is submitted again immediately`() {
        assertEquals(
            DownloadRecoveryAction.Retry,
            downloadRecoveryAction(
                networkAvailable = true,
                justReconnected = true,
                isDownloadingActive = false,
                millisWithoutProgress = 0L,
                millisSinceRequest = 1_000L,
            ),
        )
    }

    @Test
    fun `short inactive state does not fail download`() {
        assertEquals(
            DownloadRecoveryAction.Wait,
            downloadRecoveryAction(
                networkAvailable = true,
                justReconnected = false,
                isDownloadingActive = false,
                millisWithoutProgress = 6_000L,
                millisSinceRequest = 6_000L,
            ),
        )
    }

    @Test
    fun `connected download eventually reports a real stall`() {
        assertEquals(
            DownloadRecoveryAction.Fail,
            downloadRecoveryAction(
                networkAvailable = true,
                justReconnected = false,
                isDownloadingActive = true,
                millisWithoutProgress = 180_000L,
                millisSinceRequest = 30_000L,
            ),
        )
    }
}
