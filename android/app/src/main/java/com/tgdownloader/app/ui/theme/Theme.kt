package com.tgdownloader.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.MiuixTheme as PlatformMiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

private val LightColors = lightColorScheme(
    // Telegram-inspired blue palette.  Keep the values local to the app rather
    // than using dynamic colors so screenshots and download states stay stable
    // across devices.
    primary = Color(0xFF229AF0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7F4FF),
    onPrimaryContainer = Color(0xFF0D7FCF),
    secondary = Color(0xFF75787A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1F2F3),
    onSecondaryContainer = Color(0xFF303235),
    tertiary = Color(0xFF31B545),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE5F7E8),
    onTertiaryContainer = Color(0xFF1D6B2A),
    background = Color(0xFFF1F1F3),
    onBackground = Color(0xFF1A1D21),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1D21),
    onSurfaceVariant = Color(0xFF75787A),
    outline = Color(0xFFBFC3C7),
    outlineVariant = Color(0xFFD9DADC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1F2F3),
    surfaceContainerHighest = Color(0xFFE7E8E9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EB5F7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B5278),
    onPrimaryContainer = Color(0xFFE4F2FF),
    secondary = Color(0xFF828282),
    onSecondary = Color(0xFF181819),
    secondaryContainer = Color(0xFF242426),
    onSecondaryContainer = Color(0xFFF1F1F1),
    tertiary = Color(0xFF5CC76B),
    onTertiary = Color(0xFF002C10),
    tertiaryContainer = Color(0xFF203C28),
    onTertiaryContainer = Color(0xFFC3F2C8),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF181819),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF828282),
    outline = Color(0xFF424244),
    outlineVariant = Color(0xFF2B2B2D),
    surfaceContainer = Color(0xFF181819),
    surfaceContainerHigh = Color(0xFF242426),
    surfaceContainerHighest = Color(0xFF2B2B2D),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

private val MiuixLightColors = lightColorScheme(
    primary = Color(0xFF3482FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF2FF),
    onPrimaryContainer = Color(0xFF246FDE),
    secondary = Color(0xFF8C93A8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color(0xFF303030),
    tertiary = Color(0xFF31B545),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE8F7EB),
    onTertiaryContainer = Color(0xFF1D6B2A),
    background = Color(0xFFF7F7F7),
    onBackground = Color(0xFF111111),
    surface = Color.White,
    onSurface = Color(0xFF111111),
    onSurfaceVariant = Color(0xFF777777),
    outline = Color(0xFFD9D9D9),
    outlineVariant = Color(0xFFE3E3E3),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEDEDED),
    surfaceContainerHighest = Color(0xFFE8E8E8),
)

private val MiuixDarkColors = darkColorScheme(
    primary = Color(0xFF5E9DFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B3B54),
    onPrimaryContainer = Color(0xFFAECFFF),
    secondary = Color(0xFF909090),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF434343),
    onSecondaryContainer = Color(0xFFD9D9D9),
    tertiary = Color(0xFF5CC76B),
    onTertiary = Color(0xFF002C10),
    tertiaryContainer = Color(0xFF203C28),
    onTertiaryContainer = Color(0xFFC3F2C8),
    background = Color(0xFF242424),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF101010),
    onSurface = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFFA6A6A6),
    outline = Color(0xFF484848),
    outlineVariant = Color(0xFF383838),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF383838),
    surfaceContainerHighest = Color(0xFF434343),
)

private val MiuixShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val MiuixTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 23.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 17.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

enum class AppUiStyle(val label: String, val description: String) {
    Current("经典界面", "当前 Telegram 风格界面"),
    Miuix("Miuix", "小米 HyperOS 风格界面"),
}

val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.Current }

enum class AppThemePreference(val label: String) {
    System("跟随系统"),
    Light("浅色"),
    Dark("深色"),
}

/** Accent palettes inspired by Telegram's built-in and community themes. */
enum class AppAccentPreference(
    val label: String,
    val light: Color,
    val dark: Color,
) {
    TelegramBlue("Telegram 蓝", Color(0xFF229AF0), Color(0xFF5EB5F7)),
    Aqua("天空青", Color(0xFF26A9E0), Color(0xFF65C9F2)),
    Green("清新绿", Color(0xFF28B463), Color(0xFF65D391)),
    Purple("暮光紫", Color(0xFF8E62D9), Color(0xFFB995F2)),
    Orange("暖阳橙", Color(0xFFE88924), Color(0xFFFFB45B)),
    Rose("玫瑰粉", Color(0xFFCD5F93), Color(0xFFE38BB4)),
    Graphite("石墨蓝灰", Color(0xFF7B88AB), Color(0xFFADB8D4)),
}

/** Chooses the higher-contrast foreground for a user-selected accent. */
private fun contrastingForeground(background: Color): Color {
    val luminance = background.luminance()
    val blackContrast = (luminance + 0.05f) / 0.05f
    val whiteContrast = 1.05f / (luminance + 0.05f)
    return if (blackContrast >= whiteContrast) Color.Black else Color.White
}

@Composable
fun TgDownloaderTheme(
    preference: AppThemePreference = AppThemePreference.System,
    accent: AppAccentPreference = AppAccentPreference.TelegramBlue,
    uiStyle: AppUiStyle = AppUiStyle.Current,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val darkTheme = when (preference) {
        AppThemePreference.System -> isSystemInDarkTheme()
        AppThemePreference.Light -> false
        AppThemePreference.Dark -> true
    }
    val baseColors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)

        uiStyle == AppUiStyle.Miuix && darkTheme -> MiuixDarkColors
        uiStyle == AppUiStyle.Miuix -> MiuixLightColors
        darkTheme -> DarkColors
        else -> LightColors
    }
    val accentColor = if (darkTheme) accent.dark else accent.light
    val accentForeground = contrastingForeground(accentColor)
    val colors = baseColors.copy(
        primary = accentColor,
        onPrimary = accentForeground,
        primaryContainer = if (darkTheme) {
            accent.dark.copy(alpha = 0.28f)
        } else {
            accent.light.copy(alpha = 0.13f)
        },
        onPrimaryContainer = if (darkTheme) Color.White else accent.light,
    )

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Keep the edge-to-edge status/navigation surfaces identical to the
            // page background so no stray grey strip appears below the system
            // status bar on Android versions that enforce edge-to-edge.
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val materialContent: @Composable () -> Unit = {
        CompositionLocalProvider(LocalAppUiStyle provides uiStyle) {
            if (uiStyle == AppUiStyle.Miuix) {
                val miuixColors = if (darkTheme) {
                    miuixDarkColorScheme(
                        primary = accent.dark,
                        primaryVariant = accent.dark,
                        primaryContainer = accent.dark,
                        onPrimaryContainer = accentForeground,
                    )
                } else {
                    miuixLightColorScheme(
                        primary = accent.light,
                        primaryVariant = accent.light,
                        primaryContainer = accent.light,
                        onPrimaryContainer = accentForeground,
                    )
                }
                PlatformMiuixTheme(colors = miuixColors, content = content)
            } else {
                content()
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = if (uiStyle == AppUiStyle.Miuix) MiuixTypography else AppTypography,
        shapes = if (uiStyle == AppUiStyle.Miuix) MiuixShapes else AppShapes,
        content = materialContent,
    )
}
