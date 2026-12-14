package com.tgdownloader.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoPlayerTest {
    @Test fun playbackTimeUsesStableMinuteAndHourFormatting() {
        assertEquals("00:00", playerTime(-1))
        assertEquals("00:00", playerTime(999))
        assertEquals("01:05", playerTime(65_000))
        assertEquals("59:59", playerTime(3_599_000))
        assertEquals("1:00:00", playerTime(3_600_000))
        assertEquals("12:34:56", playerTime(45_296_000))
    }

    @Test fun seeksStayInsideTheMedia() {
        assertEquals(0L, playerSeekPosition(4_000, -10_000, 20_000))
        assertEquals(20_000L, playerSeekPosition(15_000, 10_000, 20_000))
        assertEquals(15_000L, playerSeekPosition(5_000, 10_000, 20_000))
        assertEquals(0L, playerSeekPosition(5_000, 10_000, 0))
        assertEquals(20_000L, playerSeekPosition(5_000, Long.MAX_VALUE, 20_000))
        assertEquals(0L, playerSeekPosition(5_000, Long.MIN_VALUE, 20_000))
    }
}
