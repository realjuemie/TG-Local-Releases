package com.tgdownloader.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoDurationTest {
    @Test fun missingMetadataIsNotZeroLength() {
        assertNull(formatVideoDuration(null))
        assertNull(formatVideoDuration(0))
        assertNull(formatVideoDuration(-1))
    }

    @Test fun secondsMinutesAndHoursAreUnambiguous() {
        assertEquals("00:01", formatVideoDuration(1))
        assertEquals("00:59", formatVideoDuration(59))
        assertEquals("01:00", formatVideoDuration(60))
        assertEquals("59:59", formatVideoDuration(3599))
        assertEquals("1:00:00", formatVideoDuration(3600))
        assertEquals("25:01:01", formatVideoDuration(90061))
    }
}
