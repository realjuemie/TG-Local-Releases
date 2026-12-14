package com.tgdownloader.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tgdownloader.app.data.LocalVideoDuration
import com.tgdownloader.app.domain.formatVideoDuration

@Composable
internal fun VideoDurationBadge(
    identity: String,
    durationSeconds: Long?,
    localPath: String?,
    modifier: Modifier = Modifier,
) {
    // Reset on identity changes so reused grid cells cannot flash another video's duration.
    key(identity, localPath, durationSeconds) {
        val context = LocalContext.current.applicationContext
        val duration by produceState(initialValue = durationSeconds?.takeIf { it > 0 }) {
            if (value == null && !localPath.isNullOrBlank()) {
                value = LocalVideoDuration.read(context, localPath)
            }
        }
        val label = formatVideoDuration(duration) ?: "时长未知"
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.68f),
            contentColor = Color.White,
            modifier = modifier.semantics { contentDescription = "视频时长：$label" },
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}
