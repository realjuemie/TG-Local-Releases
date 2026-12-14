/*
 * LiquidBottomTabs is derived from Kyant0/AndroidLiquidGlass (Apache-2.0).
 * The three backdrop layers and their motion constants intentionally follow
 * the catalog demo; app navigation is committed synchronously for rapid taps.
 */
package com.tgdownloader.app.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private val LocalLiquidBottomTabScale = staticCompositionLocalOf { { 1f } }

/**
 * Rendering tiers deliberately follow platform graphics capabilities.
 *
 * Android 13 introduced the RuntimeShader path used by the reference liquid
 * material. Android 12 can reliably blur a captured backdrop with
 * RenderEffect, but must not execute the chromatic lens shader. Older releases
 * retain the same interaction and layout with a deterministic frosted
 * material that does not depend on RenderEffect at all.
 */
internal enum class LiquidDockRenderStrategy {
    FullLiquid,
    Gaussian,
    Frosted,
}

internal fun liquidDockRenderStrategy(sdkInt: Int): LiquidDockRenderStrategy = when {
    sdkInt >= Build.VERSION_CODES.TIRAMISU -> LiquidDockRenderStrategy.FullLiquid
    sdkInt >= Build.VERSION_CODES.S -> LiquidDockRenderStrategy.Gaussian
    else -> LiquidDockRenderStrategy.Frosted
}

@Composable
fun RowScope.LiquidBottomTab(
    onClick: () -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = LocalLiquidBottomTabScale.current
    Column(
        modifier = modifier
            .clip(Capsule())
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val itemScale = scale()
                scaleX = itemScale
                scaleY = itemScale
            },
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(onSelect: (Int) -> Unit) -> Unit,
) {
    val count = tabsCount.coerceAtLeast(1)
    val externalIndex = selectedTabIndex().coerceIn(0, count - 1)
    val latestSelectedTabIndex by rememberUpdatedState(selectedTabIndex)
    val latestOnTabSelected by rememberUpdatedState(onTabSelected)
    val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val accentColor = MaterialTheme.colorScheme.primary
    val privacy = LocalSecurityController.current?.manager?.settings?.collectAsStateWithLifecycle()?.value
    val renderStrategy = if (privacy?.lowPowerEffects == true) LiquidDockRenderStrategy.Frosted
        else liquidDockRenderStrategy(Build.VERSION.SDK_INT)
    val railContainerColor = when (renderStrategy) {
        LiquidDockRenderStrategy.FullLiquid -> if (isLightTheme) {
            Color(0xFFFAFAFA).copy(alpha = 0.26f)
        } else {
            Color(0xFF121212).copy(alpha = 0.30f)
        }
        LiquidDockRenderStrategy.Gaussian -> if (isLightTheme) {
            Color.White.copy(alpha = 0.38f)
        } else {
            Color(0xFF121212).copy(alpha = 0.48f)
        }
        LiquidDockRenderStrategy.Frosted -> if (isLightTheme) {
            Color.White.copy(alpha = 0.76f)
        } else {
            Color(0xFF171717).copy(alpha = 0.84f)
        }
    }
    // The hidden capture rail is the material sampled by the moving lens.
    // Keep the visible rail translucent, but retain the author's 0.40 alpha
    // here so chromatic refraction has enough contrast along both end caps.
    val captureContainerColor = if (isLightTheme) {
        Color(0xFFFAFAFA).copy(alpha = 0.40f)
    } else {
        Color(0xFF121212).copy(alpha = 0.40f)
    }
    val fullLiquid = renderStrategy == LiquidDockRenderStrategy.FullLiquid
    val capsule = Capsule()
    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 320.dp)
            .height(64.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8.dp.toPx()) / count
        }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth.toFloat())
                    .coerceIn(-1f, 1f)
                with(density) {
                    4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        var currentIndex by remember { mutableIntStateOf(externalIndex) }
        val commitIndex: (Int) -> Unit = { rawIndex ->
            val index = rawIndex.coerceIn(0, count - 1)
            currentIndex = index
            // Navigation is committed in the input frame. The glass spring is
            // visual state only and cannot hold the app on the previous page.
            latestOnTabSelected(index)
        }

        val dampedDragAnimation = remember(animationScope, count, tabWidth, isLtr) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = externalIndex.toFloat(),
                valueRange = 0f..(count - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.roundToInt().coerceIn(0, count - 1)
                    currentIndex = targetIndex
                    latestOnTabSelected(targetIndex)
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .coerceIn(0f, (count - 1).toFloat()),
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                },
            )
        }

        // External state can still change through Back or task-to-library
        // navigation. Keep the glass in sync without echoing a second callback.
        LaunchedEffect(count) {
            snapshotFlow { latestSelectedTabIndex().coerceIn(0, count - 1) }
                .collectLatest { index -> currentIndex = index }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                }
        }

        val interactiveHighlight = remember(animationScope, isLtr, tabWidth) {
            LiquidInteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        x = if (isLtr) {
                            (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        } else {
                            size.width -
                                (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        },
                        y = size.height / 2f,
                    )
                },
            )
        }

        val frostedRailBrush = Brush.linearGradient(
            colors = if (isLightTheme) {
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    railContainerColor,
                    Color(0xFFE9EEF5).copy(alpha = 0.76f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.13f),
                    railContainerColor,
                    Color.Black.copy(alpha = 0.20f),
                )
            },
        )
        val frostedBorderBrush = Brush.linearGradient(
            colors = if (isLightTheme) {
                listOf(Color.White.copy(alpha = 0.96f), Color(0xFF9AA6B2).copy(alpha = 0.42f))
            } else {
                listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.10f))
            },
        )

        // Visible rail surface. Only Android 13+ executes the reference
        // vibrancy/lens shaders. Android 12 uses the platform-backed Gaussian
        // backdrop blur, while older devices render a deterministic frosted
        // material without touching RenderEffect.
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = panelOffset }
                .then(
                    when (renderStrategy) {
                        LiquidDockRenderStrategy.FullLiquid -> Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsule },
                            effects = {
                                vibrancy()
                                blur(8.dp.toPx())
                                lens(24.dp.toPx(), 24.dp.toPx())
                            },
                            // The dark rail needs a continuous low-key edge
                            // highlight.  Without it, the backdrop's contrast
                            // falls off at the lower-left / upper-right ends
                            // and the capsule reads as if those two glow
                            // segments were clipped away.
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = if (isLightTheme) 0.10f else 0.20f,
                                )
                            },
                            // Match the catalog: while pressed the base rail
                            // expands by 16 dp.  Besides the tactile response,
                            // this supplies backdrop pixels around the first
                            // and last slot so the enlarged lens gets a full
                            // continuous chromatic end cap instead of a small
                            // rainbow sliver at the hard capture boundary.
                            layerBlock = {
                                val progress = dampedDragAnimation.pressProgress
                                val scale = lerp(1f, 1f + 16.dp.toPx() / size.width, progress)
                                scaleX = scale
                                scaleY = scale
                            },
                            onDrawSurface = { drawRect(railContainerColor) },
                        )
                        LiquidDockRenderStrategy.Gaussian -> Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsule },
                            effects = { blur(14.dp.toPx()) },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = if (isLightTheme) 0.12f else 0.18f,
                                )
                            },
                            onDrawSurface = { drawRect(railContainerColor) },
                        )
                        LiquidDockRenderStrategy.Frosted -> Modifier
                            .shadow(
                                elevation = 3.dp,
                                shape = capsule,
                                clip = false,
                            )
                            .clip(capsule)
                            .background(frostedRailBrush)
                            .border(0.75.dp, frostedBorderBrush, capsule)
                    },
                )
                .then(interactiveHighlight.modifier)
                .height(64.dp)
                .fillMaxWidth(),
        )

        // Neutral content is separate from the surface. Its pixels are removed
        // beneath the moving selection on every rendering tier, preventing a
        // neutral and accent glyph from being visible at the same time.
        Row(
            modifier = Modifier
                .selectableGroup()
                .graphicsLayer {
                    translationX = panelOffset
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val velocityScaleX: Float
                    val velocityScaleY: Float
                    if (fullLiquid) {
                            val velocity = dampedDragAnimation.velocity / 10f
                        velocityScaleX =
                            1f / (1f - (velocity * 0.75f).coerceIn(-0.2f, 0.2f))
                        velocityScaleY =
                            1f - (velocity * 0.25f).coerceIn(-0.2f, 0.2f)
                    } else {
                        velocityScaleX = 1f
                        velocityScaleY = 1f
                    }
                    val maskWidth =
                        tabWidth * dampedDragAnimation.scaleX * velocityScaleX + 3.dp.toPx()
                    val maskHeight =
                        56.dp.toPx() * dampedDragAnimation.scaleY * velocityScaleY + 3.dp.toPx()
                    val centerX = if (isLtr) {
                        (dampedDragAnimation.value + 0.5f) * tabWidth + 4.dp.toPx()
                    } else {
                        size.width -
                            (dampedDragAnimation.value + 0.5f) * tabWidth - 4.dp.toPx()
                    }
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(
                            x = centerX - maskWidth / 2f,
                            y = (size.height - maskHeight) / 2f,
                        ),
                        size = Size(maskWidth, maskHeight),
                        cornerRadius = CornerRadius(maskHeight / 2f),
                        blendMode = BlendMode.Clear,
                    )
                }
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content(commitIndex) }

        // Official alpha-zero accent capture layer. It is never painted as a
        // second explicit overlay; the moving combined backdrop samples it.
        if (fullLiquid) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                },
            ) {
                Row(
                    modifier = Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer { translationX = panelOffset }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsule },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(8.dp.toPx())
                                lens(
                                    24.dp.toPx() * progress,
                                    24.dp.toPx() * progress,
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = dampedDragAnimation.pressProgress,
                                )
                            },
                            onDrawSurface = { drawRect(captureContainerColor) },
                        )
                        .then(interactiveHighlight.modifier)
                        .height(56.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically,
                ) { content(commitIndex) }
            }
        }

        // Selection surface is intentionally separate from the input layer.
        // Navigation callbacks therefore commit in the tap frame regardless
        // of how expensive a platform rendering tier is.
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = if (isLtr) {
                        dampedDragAnimation.value * tabWidth + panelOffset
                    } else {
                        size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                    }
                }
                .then(
                    when (renderStrategy) {
                        LiquidDockRenderStrategy.FullLiquid -> Modifier.drawBackdrop(
                            backdrop = combinedBackdrop,
                            shape = { capsule },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    10.dp.toPx() * progress,
                                    14.dp.toPx() * progress,
                                    chromaticAberration = true,
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = dampedDragAnimation.pressProgress,
                                )
                            },
                            shadow = {
                                Shadow(alpha = dampedDragAnimation.pressProgress)
                            },
                            innerShadow = {
                                InnerShadow(
                                    radius = 8.dp * dampedDragAnimation.pressProgress,
                                    alpha = dampedDragAnimation.pressProgress,
                                )
                            },
                            layerBlock = {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                                val velocity = dampedDragAnimation.velocity / 10f
                                scaleX /=
                                    1f - (velocity * 0.75f).coerceIn(-0.2f, 0.2f)
                                scaleY *=
                                    1f - (velocity * 0.25f).coerceIn(-0.2f, 0.2f)
                            },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                drawRect(
                                    color = if (isLightTheme) {
                                        Color.Black.copy(alpha = 0.10f)
                                    } else {
                                        Color.White.copy(alpha = 0.10f)
                                    },
                                    alpha = 1f - progress,
                                )
                                drawRect(Color.Black.copy(alpha = 0.03f * progress))
                            },
                        )
                        LiquidDockRenderStrategy.Gaussian -> Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsule },
                            effects = { blur(12.dp.toPx()) },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = lerp(
                                        0.16f,
                                        0.28f,
                                        dampedDragAnimation.pressProgress,
                                    ),
                                )
                            },
                            layerBlock = {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                            },
                            onDrawSurface = {
                                drawRect(
                                    accentColor.copy(
                                        alpha = if (isLightTheme) 0.12f else 0.18f,
                                    ),
                                )
                            },
                        )
                        LiquidDockRenderStrategy.Frosted -> Modifier
                            .graphicsLayer {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                            }
                            .shadow(
                                elevation = 2.dp,
                                shape = capsule,
                                clip = false,
                            )
                            .clip(capsule)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        accentColor.copy(
                                            alpha = if (isLightTheme) 0.18f else 0.25f,
                                        ),
                                        Color.White.copy(
                                            alpha = if (isLightTheme) 0.44f else 0.10f,
                                        ),
                                    ),
                                ),
                            )
                            .border(
                                width = 0.75.dp,
                                color = accentColor.copy(alpha = 0.24f),
                                shape = capsule,
                            )
                    },
                )
                .height(56.dp)
                .fillMaxWidth(1f / count),
        )

        // API 31-32 and legacy devices do not have a chromatic lens to sample
        // the hidden accent rail. Draw one clipped accent copy explicitly,
        // using the exact same moving/scaling geometry as the selection. The
        // neutral copy has already been cleared underneath it above.
        if (!fullLiquid) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                },
            ) {
                Row(
                    modifier = Modifier
                        .clearAndSetSemantics {}
                        .graphicsLayer {
                            translationX = panelOffset
                            colorFilter = ColorFilter.tint(accentColor)
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            val drawAccentContent = { drawContent() }
                            val maskWidth =
                                tabWidth * dampedDragAnimation.scaleX + 3.dp.toPx()
                            val maskHeight =
                                56.dp.toPx() * dampedDragAnimation.scaleY + 3.dp.toPx()
                            val centerX = if (isLtr) {
                                (dampedDragAnimation.value + 0.5f) * tabWidth + 4.dp.toPx()
                            } else {
                                size.width -
                                    (dampedDragAnimation.value + 0.5f) * tabWidth - 4.dp.toPx()
                            }
                            val selectionPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = centerX - maskWidth / 2f,
                                        top = (size.height - maskHeight) / 2f,
                                        right = centerX + maskWidth / 2f,
                                        bottom = (size.height + maskHeight) / 2f,
                                        cornerRadius = CornerRadius(maskHeight / 2f),
                                    ),
                                )
                            }
                            clipPath(selectionPath) { drawAccentContent() }
                        }
                        .height(64.dp)
                        .fillMaxWidth()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { content(commitIndex) }
            }
        }

        // Transparent top-most input layer. Rendering never delays tab state.
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = if (isLtr) {
                        dampedDragAnimation.value * tabWidth + panelOffset
                    } else {
                        size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                    }
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .height(56.dp)
                .fillMaxWidth(1f / count),
        )
    }
}
