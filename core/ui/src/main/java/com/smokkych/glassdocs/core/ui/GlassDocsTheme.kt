package com.smokkych.glassdocs.core.ui

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalThemeConfig = compositionLocalOf { AppThemeConfig() }
val LocalActiveGlass = compositionLocalOf { ActiveGlassCapabilities() }
val LocalGlassBackdrop = compositionLocalOf<GlassBackdropState?> { null }
val LocalSurfaceBackdrop = compositionLocalOf<GlassBackdropState?> { null }
val LocalIsDarkTheme = compositionLocalOf { true }

@Composable
fun GlassDocsTheme(
    config: AppThemeConfig,
    customFontManager: CustomFontManager? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when {
        config.style == UiStyle.AMOLED_MINIMAL -> true
        config.themeMode == ThemeMode.DARK -> true
        config.themeMode == ThemeMode.LIGHT -> false
        else -> systemDark
    }

    val context = LocalContext.current
    val needsDynamicWallpaper = config.accent == AccentPreset.DYNAMIC && config.style != UiStyle.CLASSIC_LITE
    var systemPaletteActive by remember { mutableStateOf(false) }
    var directWallpaperAccent by remember(config.extractedWallpaperSwatches) {
        mutableStateOf(config.extractedWallpaperSwatches.firstOrNull())
    }
    LaunchedEffect(context, isDark, needsDynamicWallpaper, config.extractedWallpaperSwatches) {
        if (!needsDynamicWallpaper) return@LaunchedEffect
        val (paletteActive, wallpaperAccent) = withContext(Dispatchers.IO) {
            val active = WallpaperPalette.isSystemColorPaletteActive(context)
            val accent = WallpaperPalette.extractSystemWallpaperSwatches(context, isDark).firstOrNull()
                ?: config.extractedWallpaperSwatches.firstOrNull()
            active to accent
        }
        systemPaletteActive = paletteActive
        directWallpaperAccent = wallpaperAccent
    }

    val wallpaperAccent = directWallpaperAccent
    val baseScheme: ColorScheme = when {
        config.style == UiStyle.CLASSIC_LITE -> {
            val staticAccent = when (config.accent) {
                AccentPreset.DYNAMIC -> Color(0xFF2563EB)
                AccentPreset.CUSTOM -> Color(config.customAccentArgb)
                else -> config.accent.toColor()
            }
            if (isDark) buildCustomDarkScheme(staticAccent) else buildCustomLightScheme(staticAccent)
        }
        config.accent == AccentPreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && systemPaletteActive -> {
            safeDynamicColorScheme(context, isDark)
        }
        config.accent == AccentPreset.DYNAMIC && wallpaperAccent != null -> {
            if (isDark) buildCustomDarkScheme(Color(wallpaperAccent))
            else buildCustomLightScheme(Color(wallpaperAccent))
        }
        config.accent == AccentPreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            safeDynamicColorScheme(context, isDark)
        }
        config.accent == AccentPreset.CUSTOM -> {
            val c = Color(config.customAccentArgb)
            if (isDark) buildCustomDarkScheme(c) else buildCustomLightScheme(c)
        }
        isDark -> buildCustomDarkScheme(config.accent.toColor())
        else -> buildCustomLightScheme(config.accent.toColor())
    }

    val styledScheme = when (config.style) {
        UiStyle.AMOLED_MINIMAL -> baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            onBackground = Color(0xFFF3F4F6),
            onSurface = Color(0xFFF3F4F6),
            onSurfaceVariant = Color(0xFF9CA3AF),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF08080A),
            surfaceContainer = Color(0xFF0E0E12),
            surfaceContainerHigh = Color(0xFF16161C),
            surfaceContainerHighest = Color(0xFF202028),
            outlineVariant = Color(0xFF27272F)
        )

        UiStyle.LIQUID_GLASS -> if (isDark) {
            baseScheme.copy(
                background = Color(0xFF0E1014),
                surface = Color(0xFF12151B),
                onBackground = Color(0xFFF2F4F8),
                onSurface = Color(0xFFF2F4F8),
                onSurfaceVariant = Color(0xFF9AA3B1),
                surfaceContainerLowest = Color(0xFF0A0C0F),
                surfaceContainerLow = Color(0xFF14171D),
                surfaceContainer = Color(0xFF191D25),
                surfaceContainerHigh = Color(0xFF222731),
                surfaceContainerHighest = Color(0xFF2B313D),
                outlineVariant = Color(0xFF2F3542)
            )
        } else {
            baseScheme.copy(
                background = Color(0xFFF2F3F6),
                surface = Color(0xFFF7F8FA),
                onBackground = Color(0xFF111418),
                onSurface = Color(0xFF111418),
                onSurfaceVariant = Color(0xFF5A6270),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF7F8FA),
                surfaceContainer = Color(0xFFFFFFFF),
                surfaceContainerHigh = Color(0xFFE9ECF1),
                surfaceContainerHighest = Color(0xFFDFE3EA),
                outlineVariant = Color(0xFFD5DAE2)
            )
        }

        UiStyle.FLUENT_2 -> if (isDark) {
            baseScheme.copy(
                background = Color(0xFF1C1C1C),
                surface = Color(0xFF202020),
                onBackground = Color(0xFFF3F3F3),
                onSurface = Color(0xFFF3F3F3),
                onSurfaceVariant = Color(0xFFA6A6A6),
                surfaceContainerLowest = Color(0xFF171717),
                surfaceContainerLow = Color(0xFF242424),
                surfaceContainer = Color(0xFF2B2B2B),
                surfaceContainerHigh = Color(0xFF323232),
                surfaceContainerHighest = Color(0xFF3A3A3A),
                outlineVariant = Color(0xFF404040)
            )
        } else {
            baseScheme.copy(
                background = Color(0xFFF3F3F3),
                surface = Color(0xFFF3F3F3),
                onBackground = Color(0xFF1A1A1A),
                onSurface = Color(0xFF1A1A1A),
                onSurfaceVariant = Color(0xFF5D5D5D),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFAFAFA),
                surfaceContainer = Color(0xFFFFFFFF),
                surfaceContainerHigh = Color(0xFFEDEDED),
                surfaceContainerHighest = Color(0xFFE3E3E3),
                outlineVariant = Color(0xFFE0E0E0)
            )
        }

        UiStyle.CLASSIC_LITE -> if (isDark) {
            baseScheme.copy(
                background = Color(0xFF121417),
                surface = Color(0xFF121417),
                onBackground = Color(0xFFEDEDED),
                onSurface = Color(0xFFEDEDED),
                onSurfaceVariant = Color(0xFF9E9E9E),
                surfaceContainerLowest = Color(0xFF101215),
                surfaceContainerLow = Color(0xFF171A1F),
                surfaceContainer = Color(0xFF1D2026),
                surfaceContainerHigh = Color(0xFF262A32),
                surfaceContainerHighest = Color(0xFF2E333C),
                outlineVariant = Color(0xFF2F343D)
            )
        } else {
            baseScheme.copy(
                background = Color(0xFFF6F7F9),
                surface = Color(0xFFF6F7F9),
                onBackground = Color(0xFF1A1C1E),
                onSurface = Color(0xFF1A1C1E),
                onSurfaceVariant = Color(0xFF5F6368),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainer = Color(0xFFFFFFFF),
                surfaceContainerHigh = Color(0xFFECEFF3),
                surfaceContainerHighest = Color(0xFFE2E6EC),
                outlineVariant = Color(0xFFDADCE0)
            )
        }

        UiStyle.MATERIAL_3_EXPRESSIVE -> {
            val t = config.m3TonalContrast.coerceIn(0.2f, 1.0f)
            val tint = baseScheme.primary
            if (isDark) {
                val bg = lerp(Color(0xFF101319), tint, 0.06f + t * 0.05f)
                baseScheme.copy(
                    background = bg,
                    surface = bg,
                    surfaceContainerLowest = lerp(Color(0xFF0B0D12), tint, 0.04f),
                    surfaceContainerLow = lerp(bg, lerp(Color(0xFF202530), tint, 0.14f), 0.35f + t * 0.35f),
                    surfaceContainer = lerp(bg, lerp(Color(0xFF282E3B), tint, 0.18f), 0.50f + t * 0.42f),
                    surfaceContainerHigh = lerp(bg, lerp(Color(0xFF333A4A), tint, 0.22f), 0.58f + t * 0.38f),
                    surfaceContainerHighest = lerp(bg, lerp(Color(0xFF3E4658), tint, 0.26f), 0.64f + t * 0.34f),
                    secondaryContainer = lerp(bg, tint, 0.28f + t * 0.12f),
                    onSecondaryContainer = Color(0xFFF4F7FF)
                )
            } else {
                val bg = lerp(Color(0xFFF6F7FB), tint, 0.04f + t * 0.04f)
                baseScheme.copy(
                    background = bg,
                    surface = bg,
                    surfaceContainerLowest = Color.White,
                    surfaceContainerLow = lerp(Color.White, tint, 0.05f + t * 0.04f),
                    surfaceContainer = lerp(bg, lerp(Color(0xFFE5EAF4), tint, 0.14f), 0.42f + t * 0.45f),
                    surfaceContainerHigh = lerp(bg, lerp(Color(0xFFD9E1F0), tint, 0.18f), 0.52f + t * 0.42f),
                    surfaceContainerHighest = lerp(bg, lerp(Color(0xFFCCD6EA), tint, 0.22f), 0.58f + t * 0.38f),
                    secondaryContainer = lerp(Color.White, tint, 0.18f + t * 0.08f),
                    onSecondaryContainer = Color(0xFF101520)
                )
            }
        }
    }

    val colorScheme = if (isDark && config.amoledPureBlack) {
        styledScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0C)
        )
    } else {
        styledScheme
    }

    val fontLoadVersion = customFontManager?.fontLoadVersion?.collectAsState()?.value ?: 0
    val resolvedAppFont = remember(config.appFont, config.appCustomFontFile, customFontManager, fontLoadVersion) {
        customFontManager?.resolve(config.appFont, config.appCustomFontFile) ?: config.appFont.toFontFamily()
    }

    val typography = remember(resolvedAppFont, config.appFontScale, config.headerBoldness) {
        buildAppTypography(
            fontFamily = resolvedAppFont,
            scale = config.appFontScale.coerceIn(0.85f, 1.25f),
            headerWeight = config.headerBoldness
        )
    }

    val activeGlass = rememberActiveGlassCapabilities()
    val isEnglish = config.appLanguage.isEnglish()
    AppLocaleState.isEnglish = isEnglish

    CompositionLocalProvider(
        LocalThemeConfig provides config,
        LocalActiveGlass provides activeGlass,
        LocalIsDarkTheme provides isDark,
        LocalIsEnglish provides isEnglish,
        LocalCustomFontManager provides customFontManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}

private fun buildAppTypography(
    fontFamily: FontFamily,
    scale: Float,
    headerWeight: HeaderBoldness
): Typography {
    val base = Typography()
    fun TextStyle.adapt(isHeader: Boolean = false): TextStyle = copy(
        fontFamily = fontFamily,
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale,
        fontWeight = if (isHeader) headerWeight.weight else fontWeight
    )
    return Typography(
        displayLarge = base.displayLarge.adapt(isHeader = true),
        displayMedium = base.displayMedium.adapt(isHeader = true),
        displaySmall = base.displaySmall.adapt(isHeader = true),
        headlineLarge = base.headlineLarge.adapt(isHeader = true),
        headlineMedium = base.headlineMedium.adapt(isHeader = true),
        headlineSmall = base.headlineSmall.adapt(isHeader = true),
        titleLarge = base.titleLarge.adapt(isHeader = true),
        titleMedium = base.titleMedium.adapt(),
        titleSmall = base.titleSmall.adapt(),
        bodyLarge = base.bodyLarge.adapt(),
        bodyMedium = base.bodyMedium.adapt(),
        bodySmall = base.bodySmall.adapt(),
        labelLarge = base.labelLarge.adapt(),
        labelMedium = base.labelMedium.adapt(),
        labelSmall = base.labelSmall.adapt()
    )
}

@RequiresApi(Build.VERSION_CODES.S)
private fun safeDynamicColorScheme(context: Context, isDark: Boolean): ColorScheme =
    runCatching {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }.getOrElse {
        if (isDark) buildCustomDarkScheme(Color(0xFF3B82F6)) else buildCustomLightScheme(Color(0xFF3B82F6))
    }

/**
 * Guarantees legible foreground on any custom or wallpaper accent color.
 */
private fun contrastingOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.48f) Color(0xFF111418) else Color.White

private fun buildCustomDarkScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = contrastingOnAccent(accent),
    primaryContainer = accent.copy(alpha = 0.24f),
    onPrimaryContainer = Color.White,
    secondary = accent.copy(alpha = 0.85f),
    secondaryContainer = accent.copy(alpha = 0.22f),
    onSecondaryContainer = Color.White,
    background = Color(0xFF111317),
    surface = Color(0xFF111317),
    surfaceContainerLow = Color(0xFF171A20),
    surfaceContainer = Color(0xFF1D2129),
    surfaceContainerHigh = Color(0xFF252A34),
    onBackground = Color(0xFFF2F4F8),
    onSurface = Color(0xFFF2F4F8),
    onSurfaceVariant = Color(0xFF9EA6B4)
)

private fun buildCustomLightScheme(accent: Color): ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = contrastingOnAccent(accent),
    primaryContainer = accent.copy(alpha = 0.16f),
    onPrimaryContainer = Color(0xFF111418),
    secondary = accent,
    secondaryContainer = accent.copy(alpha = 0.18f),
    onSecondaryContainer = Color(0xFF111418),
    background = Color(0xFFF5F6F9),
    surface = Color(0xFFF5F6F9),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFECEEF3),
    surfaceContainerHigh = Color(0xFFE2E5EC),
    onBackground = Color(0xFF111418),
    onSurface = Color(0xFF111418),
    onSurfaceVariant = Color(0xFF525B68)
)
