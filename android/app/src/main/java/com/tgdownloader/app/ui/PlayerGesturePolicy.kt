package com.tgdownloader.app.ui

/** null means unknown: do not force a direction before metadata is available. */
internal fun playerIsLandscape(width: Int, height: Int, rotation: Int): Boolean? {
    if (width <= 0 || height <= 0) return null
    val swap = ((rotation % 360 + 360) % 360) in listOf(90, 270)
    return if (swap) height > width else width > height
}

internal fun playerSliderPosition(progress: Int, max: Int, duration: Long): Long =
    if (max <= 0 || duration <= 0) 0 else
        (progress.coerceIn(0, max).toDouble() / max * duration).toLong().coerceIn(0, duration)

internal fun playerTapZone(x: Float, width: Float): Int = when {
    width <= 0 || !x.isFinite() -> 0
    x < width / 3f -> -1
    x > width * 2f / 3f -> 1
    else -> 0
}

internal fun playerDragPosition(origin: Long, deltaX: Float, width: Float, duration: Long): Long {
    if (width <= 0 || !deltaX.isFinite() || duration <= 0) return origin.coerceIn(0, duration.coerceAtLeast(0))
    val delta = (deltaX.toDouble() / width * minOf(duration, 120_000L)).toLong()
    return playerSeekPosition(origin, delta, duration)
}
