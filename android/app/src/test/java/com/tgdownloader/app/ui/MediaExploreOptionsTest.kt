package com.tgdownloader.app.ui

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MediaExploreOptionsTest {
    private val date = LocalDate.of(2026, 11, 6).atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
    @Test fun emptyFiltersAcceptUnknownMetadata() { assertTrue(MediaExploreOptions().accepts(0, null, 0)) }
    @Test fun dateRangeIsInclusive() {
        assertTrue(MediaExploreOptions(fromDate = "2026-11-06", toDate = "2026-11-06").accepts(date, null, 0))
        assertFalse(MediaExploreOptions(fromDate = "2026-11-07").accepts(date, null, 0))
    }
    @Test fun minDurationExcludesUnknownVideos() {
        val option = MediaExploreOptions(minDurationMinutes = "10")
        assertFalse(option.accepts(date, null, 0))
        assertFalse(option.accepts(date, 599, 0))
        assertTrue(option.accepts(date, 600, 0))
    }
    @Test fun minSizeUsesMegabytes() {
        val option = MediaExploreOptions(minSizeMb = "100")
        assertFalse(option.accepts(date, 0, 100 * 1024 * 1024L - 1))
        assertTrue(option.accepts(date, 0, 100 * 1024 * 1024L))
    }
    @Test fun missingDateExcludedByDateFilter() { assertFalse(MediaExploreOptions(fromDate = "2026-01-01").accepts(0, null, 0)) }
}
