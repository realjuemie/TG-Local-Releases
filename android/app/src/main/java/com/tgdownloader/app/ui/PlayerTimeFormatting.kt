package com.tgdownloader.app.ui

internal fun playerTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1_000L
    val minutes = seconds / 60L
    return if (minutes >= 60L) "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"
    else "${minutes.toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"
}

internal fun playerSeekPosition(position: Long, delta: Long, duration: Long): Long {
    val end = duration.coerceAtLeast(0L)
    val current = position.coerceIn(0L, end)
    return if (delta >= 0L) current + delta.coerceAtMost(end - current) else current + delta.coerceAtLeast(-current)
}
