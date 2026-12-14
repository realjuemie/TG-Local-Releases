package com.tgdownloader.app.domain

/** Validate the complete batch before any task is created; canonical URLs deduplicate ?single. */
fun parseBatchLinks(value: String, limit: Int = 100): List<TelegramMessageLink>? {
    val tokens = value.trim().split(Regex("\\s+")).filter(String::isNotBlank)
    if (tokens.isEmpty() || tokens.size > limit) return null
    val parsed = tokens.map { MessageLinkParser.parse(it) ?: return null }
    return parsed.distinctBy(TelegramMessageLink::raw)
}

fun matchesSearchSession(
    requestGeneration: Long,
    currentGeneration: Long,
    requestedChatId: Long,
    currentChatId: Long?,
    query: String,
    activeQuery: String,
): Boolean = requestGeneration == currentGeneration && requestedChatId == currentChatId && query == activeQuery
