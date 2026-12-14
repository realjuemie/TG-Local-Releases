package com.tgdownloader.app.ui

import org.junit.Assert.*
import org.junit.Test

class ThumbnailPriorityTest {
    @Test fun visibleIdentityWinsAfterReordering() {
        val positions = mapOf("a" to 0, "b" to 400)
        assertTrue(thumbnailPriority("b", listOf("b"), positions, 0) < thumbnailPriority("a", listOf("b"), positions, 0))
    }
    @Test fun gridIndexIsNotMultipliedByColumns() {
        assertEquals(100, thumbnailPriority("x", emptyList(), mapOf("x" to 20), 20))
    }
    @Test fun nextScreenFollowsVisibleOrder() {
        assertEquals(1, thumbnailPriority("next", listOf("now", "next"), mapOf("next" to 200), 0))
    }
}
