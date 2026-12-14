package com.tgdownloader.app.domain

import java.net.URI

data class TelegramMessageLink(
    val raw: String,
    val privateChannelId: Long?,
    val username: String?,
    val messageId: Long,
    val topicId: Long?,
)

object MessageLinkParser {
    private val allowedHosts = setOf("t.me", "telegram.me", "www.t.me", "www.telegram.me")

    fun parse(value: String): TelegramMessageLink? {
        val trimmed = value.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        if (uri.host?.lowercase() !in allowedHosts) return null

        val segments = uri.path
            .split('/')
            .map(String::trim)
            .filter(String::isNotEmpty)

        if (segments.size < 2) return null

        val messageId = segments.last().toLongOrNull()?.takeIf { it > 0 } ?: return null
        // Telegram appends ?single to media links copied from a channel. It is
        // only a display hint; TDLib's getMessageLinkInfo expects the canonical
        // message URL and may reject the hint on some channel links.
        val canonicalRaw = trimmed
            .substringBefore('#')
            .let { withoutFragment ->
                val query = uri.rawQuery.orEmpty()
                val queryParts = query.split('&').filter(String::isNotBlank)
                if (queryParts.isNotEmpty() && queryParts.all {
                        it.equals("single", ignoreCase = true) ||
                            it.startsWith("single=", ignoreCase = true)
                    }) {
                    withoutFragment.substringBefore('?')
                } else {
                    withoutFragment
                }
            }
        return if (segments.first() == "c") {
            if (segments.size !in 3..4) return null
            val channelId = segments[1].toLongOrNull()?.takeIf { it > 0 } ?: return null
            val topicId = if (segments.size == 4) {
                segments[2].toLongOrNull()?.takeIf { it > 0 } ?: return null
            } else {
                null
            }
            TelegramMessageLink(
                raw = canonicalRaw,
                privateChannelId = channelId,
                username = null,
                messageId = messageId,
                topicId = topicId,
            )
        } else {
            if (segments.size !in 2..3) return null
            val username = segments.first()
                .takeIf { it.matches(Regex("[A-Za-z0-9_]{3,}")) }
                ?: return null
            val topicId = if (segments.size == 3) {
                segments[1].toLongOrNull()?.takeIf { it > 0 } ?: return null
            } else {
                null
            }
            TelegramMessageLink(
                raw = canonicalRaw,
                privateChannelId = null,
                username = username,
                messageId = messageId,
                topicId = topicId,
            )
        }
    }
}
