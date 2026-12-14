package com.tgdownloader.app.ui

/** Grid indices are item indices, not row indices. Exact identities win after any UI sorting/filtering. */
internal fun thumbnailPriority(key: String, visibleKeys: List<String>, positions: Map<String, Int>, firstVisibleItem: Int): Int {
    val visible = visibleKeys.indexOf(key)
    return if (visible >= 0) visible else 100 + kotlin.math.abs((positions[key] ?: 0) - firstVisibleItem)
}
