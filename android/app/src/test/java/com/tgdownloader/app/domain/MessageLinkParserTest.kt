package com.tgdownloader.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MessageLinkParserTest {
    @Test
    fun `parses public message link`() {
        val result = MessageLinkParser.parse("https://t.me/example_channel/456")

        assertEquals("example_channel", result?.username)
        assertEquals(456L, result?.messageId)
        assertNull(result?.privateChannelId)
    }

    @Test
    fun `normalizes channel single query parameter`() {
        val result = MessageLinkParser.parse("https://t.me/nsfcz/555?single")

        assertEquals("https://t.me/nsfcz/555", result?.raw)
        assertEquals("nsfcz", result?.username)
        assertEquals(555L, result?.messageId)
    }

    @Test
    fun `normalizes private channel single query parameter`() {
        val result = MessageLinkParser.parse("https://t.me/c/123456/555?single")

        assertEquals("https://t.me/c/123456/555", result?.raw)
        assertEquals(123456L, result?.privateChannelId)
        assertEquals(555L, result?.messageId)
    }

    @Test
    fun `parses private group topic link`() {
        val result = MessageLinkParser.parse("https://t.me/c/123456/77/891")

        assertEquals(123456L, result?.privateChannelId)
        assertEquals(77L, result?.topicId)
        assertEquals(891L, result?.messageId)
    }

    @Test
    fun `rejects unsupported host and malformed topic`() {
        assertNull(MessageLinkParser.parse("https://example.com/channel/1"))
        assertNull(MessageLinkParser.parse("https://t.me/c/123/topic/1"))
    }
}
