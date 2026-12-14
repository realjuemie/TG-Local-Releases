package com.tgdownloader.app.domain

import org.junit.Assert.*
import org.junit.Test

class BatchAndSearchSessionTest {
    @Test fun multilineBatchDeduplicatesCanonicalUrls() {
        val result = parseBatchLinks("https://t.me/example/100?single\nhttps://t.me/example/100\nhttps://t.me/example/200")!!
        assertEquals(listOf(100L, 200L), result.map { it.messageId })
    }
    @Test fun invalidBatchNeverPartiallyEnqueues() {
        assertNull(parseBatchLinks("https://t.me/example/100\nnot-a-link"))
        assertNull(parseBatchLinks(""))
    }
    @Test fun batchLimitIsBounded() {
        assertNull(parseBatchLinks((1..101).joinToString("\n") { "https://t.me/example/$it" }))
        assertEquals(100, parseBatchLinks((1..100).joinToString("\n") { "https://t.me/example/$it" })!!.size)
    }
    @Test fun onlyActiveSubmittedSearchAcceptsResults() {
        assertTrue(matchesSearchSession(2, 2, 10, 10, "猫", "猫"))
        assertFalse(matchesSearchSession(1, 2, 10, 10, "猫", "猫"))
        assertFalse(matchesSearchSession(2, 2, 10, 11, "猫", "猫"))
        assertFalse(matchesSearchSession(2, 2, 10, 10, "猫", "dog"))
    }
}
