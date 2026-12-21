package com.smokkych.glassdocs.core.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import kotlin.math.abs

/**
 * Captures the underlying Compose content layer using Kyant0's Backdrop engine (`LayerBackdrop`)
 * so sibling GlassSurface components can render physically-based Liquid Glass refraction,
 * vibrancy, chromatic dispersion, and Fluent 2 Acrylic noise in a single recording pass.
 */
@Stable
class GlassBackdropState(val layerBackdrop: LayerBackdrop) {
    val graphicsLayer: GraphicsLayer get() = layerBackdrop.graphicsLayer
    var rootPositionInWindow by mutableStateOf(Offset.Zero)
    @Volatile
    var hasRecorded: Boolean = false
    @Volatile
    internal var isRecording: Boolean = false
}

@Composable
fun rememberGlassBackdrop(): GlassBackdropState {
    val stateHolder = remember { arrayOfNulls<GlassBackdropState>(1) }
    val layerBackdrop = rememberLayerBackdrop {
        val state = stateHolder[0]
        if (state != null) state.isRecording = true
        try {
            drawContent()
        } finally {
            if (state != null) {
                state.isRecording = false
                state.hasRecorded = true
            }
        }
    }
    return remember(layerBackdrop) {
        GlassBackdropState(layerBackdrop).also { stateHolder[0] = it }
    }
}

fun Modifier.glassRoot(
    backdrop: GlassBackdropState,
    invalidationTick: () -> Int = { 0 }
): Modifier = this
    .onGloballyPositioned { coords ->
        backdrop.rootPositionInWindow = coords.positionInWindow()
    }
    .layerBackdrop(backdrop.layerBackdrop)
    .drawWithContent {
        invalidationTick()
        drawContent()
    }

/**
 * Unified adaptive floating surface across all 4 design systems:
 * - LIQUID_GLASS: Kyant0 AndroidLiquidGlass (vibrancy + Gaussian blur + SDF lens refraction + highlights)
 * - MATERIAL_3_EXPRESSIVE: Pure tonal elevation container without hard borders
 * - FLUENT_2: Windows 11 Acrylic (blur + AGSL micro-noise grain) / Mica + WinUI top-lit 1px bezel
 * - AMOLED_MINIMAL: True black #08080A with crisp hairline edge
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    backdrop: GlassBackdropState? = LocalGlassBackdrop.current,
    exportedBackdrop: LayerBackdrop? = null,
    cornerRadius: Dp = LocalThemeConfig.current.cornerRadiusDp.dp,
    shape: Shape? = null,
    isPressed: Float = 0f,
    tintOverride: Color? = null,
    darkSurfaceOverride: Boolean? = null,
    enableLens: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalThemeConfig.current
    val caps = LocalActiveGlass.current
    val isDark = darkSurfaceOverride ?: LocalIsDarkTheme.current
    val density = LocalDensity.current
    val surfaceContentColor = if (isDark) Color(0xFFF2F4F8) else Color(0xFF111418)

    val resolvedRadius = if (config.style == UiStyle.FLUENT_2 && cornerRadius > 0.dp) {
        config.fluentCornerDp.dp
    } else {
        cornerRadius
    }
    val resolvedShape = shape ?: RoundedCornerShape(resolvedRadius)
    val isFullBleedDocked = shape == null && cornerRadius == 0.dp

    when (config.style) {
        UiStyle.CLASSIC_LITE -> {
            val bg = tintOverride ?: when (darkSurfaceOverride) {
                false -> Color(0xFFFFFFFF)
                true -> Color(0xFF1D2026)
                null -> MaterialTheme.colorScheme.surfaceContainer
            }
            Box(
                modifier = modifier
                    .clip(resolvedShape)
                    .background(bg)
                    .border(
                        0.75.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        resolvedShape
                    )
            ) {
                CompositionLocalProvider(LocalContentColor provides surfaceContentColor) {
                    content()
                }
            }
        }

        UiStyle.AMOLED_MINIMAL -> {
            Box(
                modifier = modifier
                    .clip(resolvedShape)
                    .background(tintOverride ?: if (isDark) Color(0xFF0A0A0D) else Color(0xFFF6F7FA))
                    .border(
                        0.75.dp,
                        if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                        resolvedShape
                    )
            ) {
                CompositionLocalProvider(LocalContentColor provides surfaceContentColor) {
                    content()
                }
            }
        }

        UiStyle.MATERIAL_3_EXPRESSIVE -> {
            // Genuine Material 3 Expressive: rich Material You tonal container tinted by accent, NO hard border
            val accent = MaterialTheme.colorScheme.primary
            val t = config.m3TonalContrast.coerceIn(0.2f, 1.0f)
            val bg = tintOverride ?: when (darkSurfaceOverride) {
                false -> lerp(Color(0xFFF2F4F9), accent, 0.10f + t * 0.10f)
                true -> lerp(Color(0xFF1E222B), accent, 0.14f + t * 0.14f)
                null -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            Box(
                modifier = modifier
                    .then(
                        if (isFullBleedDocked || shape != null) {
                            Modifier
                        } else {
                            Modifier.shadow(
                                elevation = 8.dp,
                                shape = resolvedShape,
                                ambientColor = accent.copy(alpha = 0.14f),
                                spotColor = Color.Black.copy(alpha = 0.24f)
                            )
                        }
                    )
                    .clip(resolvedShape)
                    .background(bg)
            ) {
                CompositionLocalProvider(LocalContentColor provides surfaceContentColor) {
                    content()
                }
            }
        }

        UiStyle.FLUENT_2 -> {
            var surfacePos by remember { mutableStateOf(Offset.Zero) }
            var surfaceSize by remember { mutableStateOf(IntSize.Zero) }

            val isAcrylic = config.fluentMaterial == FluentMaterial.ACRYLIC
            val fluentTint = tintOverride ?: if (isDark) {
                if (isAcrylic) Color(0xFF2C2C2C).copy(alpha = 0.70f)
                else Color(0xFF282828).copy(alpha = 0.88f)
            } else {
                if (isAcrylic) Color(0xFFFCFCFC).copy(alpha = 0.72f)
                else Color(0xFFF9F9F9).copy(alpha = 0.90f)
            }

            // Signature WinUI 3 elevation bezel: subtle lighter top edge fading down
            val winUiBezel = remember(isDark) {
                if (isDark) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.06f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.14f)
                        )
                    )
                }
            }

            val acrylicShader = remember(caps.agslReady) {
                if (caps.agslReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching { RuntimeShader(GlassShaders.FLUENT_ACRYLIC_AGSL) }.getOrNull()
                } else null
            }
            val blurPx = with(density) { (if (isAcrylic) 26f else 14f).dp.toPx() }

            Box(
                modifier = modifier
                    .onGloballyPositioned { coords ->
                        surfacePos = coords.positionInWindow()
                        surfaceSize = coords.size
                    }
                    .then(
                        if (isFullBleedDocked) {
                            Modifier
                        } else {
                            Modifier.shadow(
                                elevation = if (isDark) 10.dp else 6.dp,
                                shape = resolvedShape,
                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f),
                                spotColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.16f)
                            )
                        }
                    )
                    .clip(resolvedShape)
            ) {
                if (backdrop != null && surfaceSize.width > 0 && surfaceSize.height > 0 &&
                    caps.nativeBlurReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    val composeEffect = remember(isAcrylic, acrylicShader, fluentTint, config.fluentNoiseIntensity, blurPx) {
                        if (isAcrylic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && acrylicShader != null) {
                            acrylicShader.setFloatUniform(
                                "tintColor",
                                fluentTint.red, fluentTint.green, fluentTint.blue, fluentTint.alpha
                            )
                            acrylicShader.setFloatUniform("noiseStrength", config.fluentNoiseIntensity)
                            val blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                            val acrylic = RenderEffect.createRuntimeShaderEffect(acrylicShader, "content")
                            RenderEffect.createChainEffect(acrylic, blur).asComposeRenderEffect()
                        } else {
                            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                renderEffect = composeEffect
                                clip = true
                            }
                            .drawWithContent {
                                if (!backdrop.isRecording && backdrop.hasRecorded) {
                                    val dx = backdrop.rootPositionInWindow.x - surfacePos.x
                                    val dy = backdrop.rootPositionInWindow.y - surfacePos.y
                                    translate(left = dx, top = dy) {
                                        drawLayer(backdrop.graphicsLayer)
                                    }
                                }
                            }
                    )
                    if (!isAcrylic || acrylicShader == null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(fluentTint)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                tintOverride ?: if (isDark) Color(0xFF2B2B2B) else Color(0xFFFFFFFF)
                            )
                    )
                }

                if (isFullBleedDocked) {
                    val topLineColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBehind {
                                drawLine(
                                    color = topLineColor,
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, 0f),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .border(1.dp, winUiBezel, resolvedShape)
                    )
                }

                CompositionLocalProvider(LocalContentColor provides surfaceContentColor) {
                    content()
                }
            }
        }

        UiStyle.LIQUID_GLASS -> {
            val tintAlpha = config.glassTintAlpha.coerceIn(0.04f, 0.72f)
            val tintColor = tintOverride ?: if (isDark) {
                Color(0xFF0E1117).copy(alpha = tintAlpha)
            } else {
                Color(0xFFFFFFFF).copy(alpha = (tintAlpha + 0.16f).coerceAtMost(0.76f))
            }
            val rimFactor = config.glassRimStrength.coerceIn(0f, 1.4f)
            val highlightAlpha = (rimFactor * (0.82f + isPressed * 0.18f)).coerceIn(0f, 1f)

            val blurDp = (config.glassBlurRadiusDp * config.blurQuality.radiusScale).coerceIn(0f, 40f)
            val refractionDp = config.glassRefractionDp.coerceIn(0f, 28f)
            val hasChromaticAberration = config.glassChromaticAberrationDp > 0.25f
            val saturation = config.glassSaturation.coerceIn(0.6f, 1.8f)

            if (backdrop != null && caps.nativeBlurReady) {
                Box(
                    modifier = modifier
                        .then(
                            if (enableLens) {
                                Modifier.shadow(
                                    elevation = if (isDark) 10.dp else 6.dp,
                                    shape = resolvedShape,
                                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f),
                                    spotColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.16f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .drawBackdrop(
                            backdrop = backdrop.layerBackdrop,
                            shape = { resolvedShape },
                            effects = {
                                if (saturation >= 1.05f) {
                                    vibrancy()
                                } else if (abs(saturation - 1.0f) > 0.06f) {
                                    colorControls(
                                        brightness = if (isDark) -0.015f else 0.02f,
                                        contrast = 1.02f,
                                        saturation = saturation
                                    )
                                }
                                val effectiveBlurDp = if (enableLens) blurDp else blurDp.coerceAtLeast(14f)
                                val blurPx = effectiveBlurDp.dp.toPx()
                                if (blurPx > 0.5f) {
                                    blur(blurPx)
                                }
                                val refPx = refractionDp.dp.toPx()
                                if (enableLens && refPx > 0.5f && caps.agslReady && size.minDimension > 4f) {
                                    val maxHeight = (size.minDimension * 0.32f).coerceAtLeast(3f)
                                    val refHeight = (refPx * 0.90f).coerceIn(3f, maxHeight)
                                    val refAmount = (refPx * (1.45f + isPressed * 0.35f))
                                        .coerceAtMost(size.minDimension * 0.46f)
                                    lens(
                                        refractionHeight = refHeight,
                                        refractionAmount = refAmount,
                                        depthEffect = true,
                                        chromaticAberration = hasChromaticAberration
                                    )
                                }
                            },
                            highlight = {
                                // blurRadius = 0.dp avoids CPU BlurMaskFilter rasterization & slow bitmap uploads
                                if (highlightAlpha > 0.02f) {
                                    Highlight.Default.copy(
                                        width = (0.90f + isPressed * 0.30f).dp,
                                        blurRadius = 0.dp,
                                        alpha = highlightAlpha
                                    )
                                } else {
                                    null
                                }
                            },
                            shadow = null,
                            innerShadow = null,
                            exportedBackdrop = exportedBackdrop,
                            onDrawSurface = {
                                drawRect(tintColor)
                            }
                        )
                ) {
                    CompositionLocalProvider(LocalContentColor provides surfaceContentColor) {
                        content()
                    }
                }
            } else {
                val fallbackBg = tintOverride ?: if (isDark) {
                    Color(0xFF1A1E26).copy(alpha = (0.58f + tintAlpha * 0.45f).coerceIn(0.60f, 0.90f))
                } else {
                    Color(0xFFFFFFFF).copy(alpha = (0.72f + tintAlpha * 0.30f).coerceIn(0.75f, 0.94f))
                }
                Box(
                    modifier = modifier
                        .shadow(
                            elevation = if (isDark) 12.dp else 8.dp,
                            shape = resolvedShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.18f)
                        )
                        .clip(resolvedShape)
                        .background(fallbackBg)
                        .then(
                            if (rimFactor > 0.02f) {
                                Modifier.border(
                                    0.75.dp,
                                    Color.White.copy(alpha = (0.28f * rimFactor).coerceIn(0f, 0.75f)),
                                    resolvedShape
                                )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    CompositionLocalProvider(LocalContentColor provides surfaceContentColor) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * Adaptive surface for in-scroll cards, section blocks, search bars, and grouped rows.
 * Uses [LocalSurfaceBackdrop] (background-only layer) so Liquid Glass and Fluent 2 render
 * genuine live blur + highlights across the ENTIRE app (Home + Settings) without RenderNode cycles,
 * while Classic Lite / M3 / AMOLED incur zero GPU backdrop overhead.
 */
@Composable
fun SurfaceGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(adaptiveCornerDp(LocalThemeConfig.current)),
    lightweight: Boolean = false,
    showHighlight: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current

    when (config.style) {
        UiStyle.CLASSIC_LITE -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f), shape),
                content = content
            )
        }

        UiStyle.AMOLED_MINIMAL -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(Color(0xFF070709))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), shape),
                content = content
            )
        }

        UiStyle.MATERIAL_3_EXPRESSIVE -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                content = content
            )
        }

        UiStyle.FLUENT_2 -> {
            val winUiBezel = remember(isDark) {
                if (isDark) {
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.04f)))
                } else {
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.11f)))
                }
            }
            val isAcrylic = config.fluentMaterial == FluentMaterial.ACRYLIC
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isAcrylic) 0.84f else 0.96f))
                    .border(1.dp, winUiBezel, shape),
                content = content
            )
        }

        UiStyle.LIQUID_GLASS -> {
            // Single-pass GPU frosted glass for scrolling rows, search bars & cards:
            // eliminates 12-16 nested RenderEffect backdrop passes per frame inside LazyColumn
            // while reserving full live optical lens refraction for floating chrome (GlassSurface & LiquidBottomBar).
            val tintAlpha = (config.glassTintAlpha * (if (lightweight) 0.78f else 0.90f)).coerceIn(0.08f, 0.55f)
            val fillColor = if (isDark) {
                Color(0xFF171D27).copy(alpha = (tintAlpha + 0.34f).coerceIn(0.38f, 0.74f))
            } else {
                Color(0xFFFFFFFF).copy(alpha = (tintAlpha + 0.54f).coerceIn(0.60f, 0.88f))
            }
            val rimFactor = config.glassRimStrength.coerceIn(0f, 1.4f)
            val rimBrush = remember(isDark, rimFactor, lightweight) {
                if (isDark) {
                    val topA = ((if (lightweight) 0.14f else 0.24f) * rimFactor).coerceIn(0f, 0.42f)
                    val midA = ((if (lightweight) 0.05f else 0.08f) * rimFactor).coerceIn(0f, 0.18f)
                    val botA = ((if (lightweight) 0.08f else 0.13f) * rimFactor).coerceIn(0f, 0.24f)
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = topA),
                            Color.White.copy(alpha = midA),
                            Color.White.copy(alpha = botA)
                        )
                    )
                } else {
                    val topA = ((if (lightweight) 0.55f else 0.78f) * rimFactor).coerceIn(0f, 0.92f)
                    val botA = ((if (lightweight) 0.06f else 0.10f) * rimFactor).coerceIn(0f, 0.20f)
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = topA),
                            Color.Black.copy(alpha = botA)
                        )
                    )
                }
            }
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(fillColor)
                    .then(
                        if (showHighlight && rimFactor > 0.04f) {
                            Modifier.border(if (lightweight) 0.65.dp else 0.85.dp, rimBrush, shape)
                        } else {
                            Modifier
                        }
                    ),
                content = content
            )
        }
    }
}

/**
 * Returns the ColorFilter to apply to rendered PDF / Office page bitmaps.
 * Automatically falls back to [GlassShaders.smartDarkFallbackColorFilter] on API 33+ whenever
 * AGSL is still initializing or failed to compile so pages never flash untinted white in Smart Dark.
 */
@Composable
fun rememberPageColorFilter(pageMode: PageReadingMode): ColorFilter? {
    val caps = LocalActiveGlass.current
    val agslSmartDarkAvailable = remember(caps.agslReady) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            caps.agslReady &&
            GlassShaders.createSmartDarkRenderEffect() != null
    }
    return remember(pageMode, agslSmartDarkAvailable) {
        when (pageMode) {
            PageReadingMode.ORIGINAL -> null
            PageReadingMode.SEPIA -> GlassShaders.sepiaColorFilter()
            PageReadingMode.SMART_DARK ->
                if (agslSmartDarkAvailable) null
                else GlassShaders.smartDarkFallbackColorFilter()
        }
    }
}

/**
 * Applies Smart Dark or Sepia reading mode filter onto rendered document pages (PDF / LOK).
 */
fun Modifier.pageReadingModeEffect(mode: PageReadingMode): Modifier = composed {
    val caps = LocalActiveGlass.current
    when (mode) {
        PageReadingMode.ORIGINAL -> this
        PageReadingMode.SMART_DARK -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && caps.agslReady) {
                val effect = remember { GlassShaders.createSmartDarkRenderEffect() }
                if (effect != null) {
                    graphicsLayer { renderEffect = effect }
                } else {
                    this
                }
            } else {
                this
            }
        }
        PageReadingMode.SEPIA -> this
    }
}
