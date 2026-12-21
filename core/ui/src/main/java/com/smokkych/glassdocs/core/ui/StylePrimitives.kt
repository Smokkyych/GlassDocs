package com.smokkych.glassdocs.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/**
 * Builds a ContentTransform for AnimatedContent honoring the user's NavTransitionStyle & animationSpeed.
 */
fun buildNavTransition(config: AppThemeConfig, forward: Boolean = true): ContentTransform {
    val speed = config.animationSpeed.coerceIn(0.5f, 2.0f)
    val ms = (240f / speed).toInt().coerceIn(70, 520)
    val dir = if (forward) 1 else -1

    return when (config.navTransitionStyle) {
        NavTransitionStyle.NONE -> EnterTransition.None togetherWith ExitTransition.None

        NavTransitionStyle.FADE_SCALE ->
            (fadeIn(tween(ms)) + scaleIn(initialScale = 0.96f, animationSpec = tween(ms))) togetherWith
                (fadeOut(tween((ms * 0.75f).toInt())) + scaleOut(targetScale = 0.98f, animationSpec = tween((ms * 0.75f).toInt())))

        NavTransitionStyle.SLIDE ->
            (slideInHorizontally(tween(ms)) { dir * it / 4 } + fadeIn(tween(ms))) togetherWith
                (slideOutHorizontally(tween(ms)) { -dir * it / 6 } + fadeOut(tween((ms * 0.75f).toInt())))

        NavTransitionStyle.SPRING -> {
            val stiffness = 360f * speed
            val springOffset = spring<IntOffset>(dampingRatio = 0.74f, stiffness = stiffness)
            val springAlpha = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
            (slideInHorizontally(springOffset) { dir * it / 5 } + fadeIn(springAlpha)) togetherWith
                (slideOutHorizontally(springOffset) { -dir * it / 7 } + fadeOut(springAlpha))
        }
    }
}

/**
 * Editorial large screen title with strong typographic hierarchy, honoring app font, scale, and boldness.
 */
@Composable
fun ScreenTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val config = LocalThemeConfig.current
    val fontManager = LocalCustomFontManager.current
    val fontVersion = fontManager?.fontLoadVersion?.collectAsState()?.value ?: 0
    val appFontFamily = remember(config.appFont, config.appCustomFontFile, fontManager, fontVersion) {
        fontManager?.resolve(config.appFont, config.appCustomFontFile) ?: config.appFont.toFontFamily()
    }
    val scaledSize = (28f * config.appFontScale).sp
    val scaledLine = (33f * config.appFontScale).sp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = appFontFamily,
                fontSize = scaledSize,
                lineHeight = scaledLine,
                letterSpacing = (-0.5).sp,
                fontWeight = config.headerBoldness.weight,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

fun adaptiveStyleIconShape(config: AppThemeConfig): Shape = when (config.style) {
    UiStyle.MATERIAL_3_EXPRESSIVE -> config.m3Shape.toComposeShape()
    UiStyle.FLUENT_2 -> RoundedCornerShape((config.fluentCornerDp - 2).coerceAtLeast(4).dp)
    UiStyle.LIQUID_GLASS -> CircleShape
    UiStyle.AMOLED_MINIMAL -> RoundedCornerShape(10.dp)
    UiStyle.CLASSIC_LITE -> RoundedCornerShape(10.dp)
}

fun adaptiveBadgeShape(config: AppThemeConfig): Shape = when (config.fileBadgeShape) {
    FileBadgeShape.CIRCLE -> CircleShape
    FileBadgeShape.ROUNDED -> RoundedCornerShape(12.dp)
    FileBadgeShape.SQUARE -> RoundedCornerShape(4.dp)
    FileBadgeShape.SQUIRCLE -> M3ExpressiveShape.SQUIRCLE.toComposeShape()
    FileBadgeShape.AUTO -> when (config.style) {
        UiStyle.MATERIAL_3_EXPRESSIVE -> config.m3Shape.toComposeShape()
        UiStyle.FLUENT_2 -> RoundedCornerShape((config.fluentCornerDp - 2).coerceAtLeast(4).dp)
        UiStyle.LIQUID_GLASS -> RoundedCornerShape((config.cornerRadiusDp * 0.55f).toInt().coerceIn(6, 16).dp)
        UiStyle.AMOLED_MINIMAL -> RoundedCornerShape((config.cornerRadiusDp * 0.5f).toInt().coerceIn(6, 14).dp)
        UiStyle.CLASSIC_LITE -> RoundedCornerShape(10.dp)
    }
}

fun adaptiveFabShape(config: AppThemeConfig): Shape = when (config.style) {
    UiStyle.MATERIAL_3_EXPRESSIVE ->
        if (config.m3ExpressiveFab) config.m3Shape.toComposeShape() else RoundedCornerShape(config.chipCornerDp.dp)
    UiStyle.FLUENT_2 -> RoundedCornerShape(config.fluentCornerDp.dp)
    UiStyle.LIQUID_GLASS -> CircleShape
    UiStyle.AMOLED_MINIMAL -> CircleShape
    UiStyle.CLASSIC_LITE -> RoundedCornerShape(16.dp)
}

fun adaptiveCornerDp(config: AppThemeConfig): Dp = when (config.style) {
    UiStyle.FLUENT_2 -> config.fluentCornerDp.dp
    UiStyle.CLASSIC_LITE -> 12.dp
    else -> config.cornerRadiusDp.dp
}

fun adaptiveChipCornerDp(config: AppThemeConfig): Dp = when (config.style) {
    UiStyle.FLUENT_2 -> config.fluentCornerDp.dp
    UiStyle.CLASSIC_LITE -> 10.dp
    else -> config.chipCornerDp.dp
}

fun adaptiveBarCornerDp(config: AppThemeConfig): Dp = when (config.style) {
    UiStyle.FLUENT_2 -> config.fluentCornerDp.dp
    UiStyle.CLASSIC_LITE -> 12.dp
    else -> config.barCornerDp.dp
}

@Composable
fun AdaptiveSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val config = LocalThemeConfig.current
    val radius = adaptiveCornerDp(config)
    val shape = RoundedCornerShape(radius)
    val pad = (config.uiDensity.rowVerticalDp + 3).dp

    SurfaceGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        lightweight = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy((config.uiDensity.listSpacingDp - 2).coerceAtLeast(6).dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
fun <T> AdaptiveGroupedList(
    items: List<T>,
    modifier: Modifier = Modifier,
    rowContent: @Composable (item: T, index: Int) -> Unit
) {
    if (items.isEmpty()) return
    val config = LocalThemeConfig.current
    val outerRadius = adaptiveCornerDp(config)

    when (config.style) {
        UiStyle.MATERIAL_3_EXPRESSIVE -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (config.m3SegmentedGroups) 3.dp else 8.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    val shape = if (config.m3SegmentedGroups) {
                        ExpressiveShapes.segmentedItemShape(idx, items.size, outerRadius, 4.dp)
                    } else {
                        RoundedCornerShape(outerRadius)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        rowContent(item, idx)
                    }
                }
            }
        }

        UiStyle.LIQUID_GLASS -> {
            val shape = RoundedCornerShape(outerRadius)
            SurfaceGlassContainer(
                modifier = modifier.fillMaxWidth(),
                shape = shape,
                lightweight = false
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    items.forEachIndexed { idx, item ->
                        rowContent(item, idx)
                        if (idx < items.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 52.dp, end = 14.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
                            )
                        }
                    }
                }
            }
        }

        UiStyle.FLUENT_2 -> {
            val shape = RoundedCornerShape(config.fluentCornerDp.dp)
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    SurfaceGlassContainer(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        lightweight = true
                    ) {
                        rowContent(item, idx)
                    }
                }
            }
        }

        UiStyle.AMOLED_MINIMAL -> {
            Column(modifier = modifier.fillMaxWidth()) {
                items.forEachIndexed { idx, item ->
                    rowContent(item, idx)
                    if (idx < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            thickness = 0.5.dp,
                            color = Color.White.copy(alpha = 0.12f)
                        )
                    }
                }
            }
        }

        UiStyle.CLASSIC_LITE -> {
            val shape = RoundedCornerShape(outerRadius)
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f), shape)
            ) {
                items.forEachIndexed { idx, item ->
                    rowContent(item, idx)
                    if (idx < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Truly lazy grouped list builder for large document lists (100–5000+ items).
 * Renders ONLY on-screen items via LazyColumn recycling while preserving each UiStyle's
 * signature connected card geometry, eliminating tab-switch UI freezes.
 */
fun <T> LazyListScope.adaptiveGroupedItems(
    items: List<T>,
    config: AppThemeConfig,
    key: (index: Int, item: T) -> Any,
    rowContent: @Composable (item: T, index: Int) -> Unit
) {
    val total = items.size
    if (total == 0) return
    val outerRadius = adaptiveCornerDp(config)

    itemsIndexed(
        items = items,
        key = key,
        contentType = { _, _ -> "adaptive_grouped_row" }
    ) { idx, item ->
        val isFirst = idx == 0
        val isLast = idx == total - 1
        val separated = config.fileListSeparated

        if (separated) {
            val tileShape = RoundedCornerShape(outerRadius)
            val gap = (config.uiDensity.listSpacingDp * 0.65f).toInt().coerceIn(5, 12).dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isLast) 0.dp else gap)
            ) {
                SurfaceGlassContainer(
                    modifier = Modifier.fillMaxWidth(),
                    shape = tileShape,
                    lightweight = true,
                    showHighlight = true
                ) {
                    rowContent(item, idx)
                }
            }
            return@itemsIndexed
        }

        when (config.style) {
            UiStyle.MATERIAL_3_EXPRESSIVE -> {
                val shape = if (config.m3SegmentedGroups) {
                    ExpressiveShapes.segmentedItemShape(idx, total, outerRadius, 4.dp)
                } else {
                    RoundedCornerShape(outerRadius)
                }
                val gap = if (config.m3SegmentedGroups) 3.dp else 8.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isLast) 0.dp else gap)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    rowContent(item, idx)
                }
            }

            UiStyle.LIQUID_GLASS -> {
                val topR = if (isFirst) outerRadius else 0.dp
                val botR = if (isLast) outerRadius else 0.dp
                val shape = RoundedCornerShape(
                    topStart = topR,
                    topEnd = topR,
                    bottomStart = botR,
                    bottomEnd = botR
                )
                SurfaceGlassContainer(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    lightweight = true,
                    showHighlight = isFirst && isLast
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        rowContent(item, idx)
                        if (!isLast) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f)
                            )
                        }
                    }
                }
            }

            UiStyle.FLUENT_2 -> {
                val shape = RoundedCornerShape(config.fluentCornerDp.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isLast) 0.dp else 4.dp)
                ) {
                    SurfaceGlassContainer(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        lightweight = true
                    ) {
                        rowContent(item, idx)
                    }
                }
            }

            UiStyle.AMOLED_MINIMAL -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    rowContent(item, idx)
                    if (!isLast) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            thickness = 0.5.dp,
                            color = Color.White.copy(alpha = 0.12f)
                        )
                    }
                }
            }

            UiStyle.CLASSIC_LITE -> {
                val topR = if (isFirst) outerRadius else 0.dp
                val botR = if (isLast) outerRadius else 0.dp
                val shape = RoundedCornerShape(
                    topStart = topR,
                    topEnd = topR,
                    bottomStart = botR,
                    bottomEnd = botR
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    rowContent(item, idx)
                    if (!isLast) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Style-authentic toggle switch across all 5 design systems:
 * - LIQUID_GLASS: iOS 26 luminous pill toggle with frosted capsule thumb
 * - MATERIAL_3_EXPRESSIVE: Material 3 switch with expressive checkmark thumb
 * - FLUENT_2: WinUI 3 compact pill switch with crisp border
 * - AMOLED / CLASSIC_LITE: clean standard Material switch
 */
@Composable
fun AdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current

    when (config.style) {
        UiStyle.LIQUID_GLASS -> {
            val trackColor by animateColorAsState(
                targetValue = if (checked) MaterialTheme.colorScheme.primary
                else (if (isDark) Color.White else Color.Black).copy(alpha = if (isDark) 0.18f else 0.14f),
                label = "glassSwitchTrack"
            )
            val thumbOffset by animateDpAsState(
                targetValue = if (checked) 22.dp else 3.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                label = "glassSwitchThumb"
            )
            Box(
                modifier = modifier
                    .width(52.dp)
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .border(
                        0.75.dp,
                        Color.White.copy(alpha = if (checked) 0.42f else if (isDark) 0.22f else 0.35f),
                        CircleShape
                    )
                    .toggleable(
                        value = checked,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = androidx.compose.ui.semantics.Role.Switch,
                        onValueChange = onCheckedChange
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                        .width(27.dp)
                        .height(24.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.96f))
                        .border(0.75.dp, Color.White, CircleShape)
                )
            }
        }

        UiStyle.FLUENT_2 -> {
            val trackColor by animateColorAsState(
                targetValue = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
                label = "fluentSwitchTrack"
            )
            val thumbOffset by animateDpAsState(
                targetValue = if (checked) 24.dp else 4.dp,
                animationSpec = tween(140),
                label = "fluentSwitchThumb"
            )
            val borderColor = if (checked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            Box(
                modifier = modifier
                    .width(44.dp)
                    .height(22.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .border(1.2.dp, borderColor, CircleShape)
                    .toggleable(
                        value = checked,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = androidx.compose.ui.semantics.Role.Switch,
                        onValueChange = onCheckedChange
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(
                            if (checked) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                )
            }
        }

        UiStyle.MATERIAL_3_EXPRESSIVE -> {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                thumbContent = if (checked) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else null
            )
        }

        UiStyle.AMOLED_MINIMAL, UiStyle.CLASSIC_LITE -> {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier
            )
        }
    }
}

/**
 * Clean single-line adaptive text input matching every UiStyle (glass pill, M3 tonal pill, Fluent box, Classic).
 */
@Composable
fun AdaptiveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val config = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val fontManager = LocalCustomFontManager.current
    val fontVersion = fontManager?.fontLoadVersion?.collectAsState()?.value ?: 0
    val appFont = remember(config.appFont, config.appCustomFontFile, fontManager, fontVersion) {
        fontManager?.resolve(config.appFont, config.appCustomFontFile) ?: config.appFont.toFontFamily()
    }
    val shape = when (config.style) {
        UiStyle.LIQUID_GLASS -> RoundedCornerShape(16.dp)
        UiStyle.MATERIAL_3_EXPRESSIVE -> RoundedCornerShape(18.dp)
        UiStyle.FLUENT_2 -> RoundedCornerShape(config.fluentCornerDp.dp)
        UiStyle.AMOLED_MINIMAL -> RoundedCornerShape(12.dp)
        UiStyle.CLASSIC_LITE -> RoundedCornerShape(10.dp)
    }
    val bgColor = when (config.style) {
        UiStyle.LIQUID_GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = if (isDark) 0.10f else 0.06f)
        UiStyle.MATERIAL_3_EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHighest
        UiStyle.FLUENT_2 -> MaterialTheme.colorScheme.surfaceContainerLowest
        UiStyle.AMOLED_MINIMAL -> Color(0xFF121216)
        UiStyle.CLASSIC_LITE -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderMod = when (config.style) {
        UiStyle.LIQUID_GLASS -> Modifier.border(
            0.85.dp,
            (if (isDark) Color.White else Color.Black).copy(alpha = 0.22f),
            shape
        )
        UiStyle.FLUENT_2 -> Modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
            shape
        )
        UiStyle.AMOLED_MINIMAL -> Modifier.border(0.75.dp, Color.White.copy(alpha = 0.18f), shape)
        UiStyle.CLASSIC_LITE -> Modifier.border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        UiStyle.MATERIAL_3_EXPRESSIVE -> Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = appFont,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = (15f * config.appFontScale).sp
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * In-window modal host so dialogs render as sibling overlays above `.glassRoot(backdrop)` in GlassDocsRoot.
 * This allows Kyant0 Liquid Glass and Fluent Acrylic modals to genuinely blur & refract the live screen behind them!
 */
@Stable
class AdaptiveModalHostState {
    private class Entry(
        val token: Any,
        val onDismiss: () -> Unit,
        val modalContent: @Composable () -> Unit
    )

    private val stack = androidx.compose.runtime.mutableStateListOf<Entry>()
    internal var lastRenderedContent by mutableStateOf<(@Composable () -> Unit)?>(null)

    internal val content: (@Composable () -> Unit)?
        get() = stack.lastOrNull()?.modalContent ?: lastRenderedContent

    internal val onDismiss: (() -> Unit)?
        get() = stack.lastOrNull()?.onDismiss

    val isShowing: Boolean get() = stack.isNotEmpty()

    fun dismiss() {
        stack.lastOrNull()?.onDismiss?.invoke()
    }

    fun show(token: Any, onDismissRequest: () -> Unit, modalContent: @Composable () -> Unit) {
        val idx = stack.indexOfFirst { it.token === token }
        val entry = Entry(token, onDismissRequest, modalContent)
        if (idx >= 0) {
            stack[idx] = entry
        } else {
            stack.add(entry)
        }
        lastRenderedContent = modalContent
    }

    fun clear(token: Any? = null) {
        if (token == null) {
            stack.clear()
        } else {
            val idx = stack.indexOfFirst { it.token === token }
            if (idx >= 0) {
                stack.removeAt(idx)
            }
        }
        stack.lastOrNull()?.let { lastRenderedContent = it.modalContent }
    }

    internal fun clearLastRenderedIfIdle() {
        if (stack.isEmpty()) {
            lastRenderedContent = null
        }
    }
}

val LocalModalHost = compositionLocalOf<AdaptiveModalHostState?> { null }

/**
 * Declarative in-window adaptive dialog. Place inside any composable when a dialog should be shown;
 * it automatically mounts into GlassDocsRoot's live-backdrop modal overlay without per-keystroke SideEffect churn.
 */
@Composable
fun AdaptiveDialog(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onDismissRequest: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val host = LocalModalHost.current
    if (host != null) {
        val token = remember { Any() }
        val currentTitle by rememberUpdatedState(title)
        val currentSubtitle by rememberUpdatedState(subtitle)
        val currentIcon by rememberUpdatedState(icon)
        val currentOnDismiss by rememberUpdatedState(onDismissRequest)
        val currentActions by rememberUpdatedState(actions)
        val currentContent by rememberUpdatedState(content)

        DisposableEffect(host, token) {
            host.show(
                token = token,
                onDismissRequest = { currentOnDismiss() },
                modalContent = {
                    AdaptiveModalCard(
                        title = currentTitle,
                        subtitle = currentSubtitle,
                        icon = currentIcon,
                        actions = { currentActions() },
                        content = { currentContent() }
                    )
                }
            )
            onDispose { host.clear(token) }
        }
    }
}

@Composable
fun AdaptiveModalOverlay(host: AdaptiveModalHostState) {
    val visible = host.isShowing
    val isDark = LocalIsDarkTheme.current
    val config = LocalThemeConfig.current

    AnimatedVisibility(
        visible = visible,
        enter = if (config.navTransitionStyle == NavTransitionStyle.NONE) EnterTransition.None
        else fadeIn(tween(180)) + scaleIn(initialScale = 0.93f, animationSpec = tween(180)),
        exit = if (config.navTransitionStyle == NavTransitionStyle.NONE) ExitTransition.None
        else fadeOut(tween(140)) + scaleOut(targetScale = 0.95f, animationSpec = tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { host.onDismiss?.invoke() }
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            DisposableEffect(host) {
                onDispose { host.clearLastRenderedIfIdle() }
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume tap on modal card */ }
            ) {
                host.content?.invoke()
            }
        }
    }
}

@Composable
private fun AdaptiveModalCard(
    title: String,
    subtitle: String?,
    icon: ImageVector?,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val config = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val modalRadius = when (config.style) {
        UiStyle.LIQUID_GLASS -> 28.dp
        UiStyle.MATERIAL_3_EXPRESSIVE -> 28.dp
        UiStyle.FLUENT_2 -> config.fluentCornerDp.dp
        UiStyle.AMOLED_MINIMAL -> 20.dp
        UiStyle.CLASSIC_LITE -> 16.dp
    }

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = modalRadius
    ) {
        val fg = LocalContentColor.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Style-signature Header with optional expressive/glass icon badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (icon != null) {
                    val iconShape = adaptiveStyleIconShape(config)
                    val iconBg = when (config.style) {
                        UiStyle.MATERIAL_3_EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
                        UiStyle.LIQUID_GLASS -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f)
                        UiStyle.FLUENT_2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        UiStyle.AMOLED_MINIMAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        UiStyle.CLASSIC_LITE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    }
                    val iconTint = when (config.style) {
                        UiStyle.MATERIAL_3_EXPRESSIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(iconShape)
                            .background(iconBg)
                            .then(
                                if (config.style == UiStyle.LIQUID_GLASS) {
                                    Modifier.border(0.75.dp, Color.White.copy(alpha = 0.28f), iconShape)
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = fg.copy(alpha = 0.68f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/**
 * Material 3 Expressive spring shape-morphing corner radius for filter chips & segmented controls:
 * pill when unselected -> tactile rounded-rect (10 dp) with spring bounce when selected.
 * Other UI styles keep their standard chip corner radius with zero overhead.
 */
@Composable
fun adaptiveMorphingChipCornerDp(
    config: AppThemeConfig,
    selected: Boolean
): Dp {
    if (config.style != UiStyle.MATERIAL_3_EXPRESSIVE) {
        return adaptiveChipCornerDp(config)
    }
    val target = if (selected) 10.dp else 24.dp
    if (!config.microAnimations || config.navTransitionStyle == NavTransitionStyle.NONE) {
        return target
    }
    val speed = config.animationSpeed.coerceIn(0.5f, 2.0f)
    val animated by animateDpAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 460f * speed
        ),
        label = "m3ChipMorphCorner"
    )
    return animated
}

/**
 * Style-adaptive loading indicator:
 * - MATERIAL_3_EXPRESSIVE: signature shape-morphing LoadingIndicator (Cookie8 -> Clover4 -> SoftBurst12 -> Arch3)
 *   rendered on pure Compose Canvas with zero per-frame allocations and zero extra dependencies.
 * - All other styles: clean CircularProgressIndicator.
 */
@Composable
fun AdaptiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 3.dp
) {
    val config = LocalThemeConfig.current
    if (config.style != UiStyle.MATERIAL_3_EXPRESSIVE) {
        CircularProgressIndicator(
            modifier = modifier.size(size),
            color = color,
            strokeWidth = strokeWidth
        )
        return
    }

    val speed = config.animationSpeed.coerceIn(0.5f, 2.0f)
    val cycleMs = (2400f / speed).toInt().coerceIn(900, 4800)

    val transition = rememberInfiniteTransition(label = "m3MorphLoader")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "m3MorphPhase"
    )

    val containerBg = if (size >= 34.dp) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    } else {
        Color.Transparent
    }
    val path = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = min(cx, cy)
        if (outerR <= 0f) return@Canvas

        if (containerBg.alpha > 0.01f) {
            drawCircle(color = containerBg, radius = outerR, center = Offset(cx, cy))
        }

        val shapeScale = if (containerBg.alpha > 0.01f) 0.68f else 0.88f
        val baseR = outerR * shapeScale
        val seg = floor(phase).toInt() and 3
        val nextSeg = (seg + 1) and 3
        val frac = phase - floor(phase)
        val smoothT = frac * frac * (3f - 2f * frac)
        val rotRad = phase * (PI / 2.0)

        fun polarFactor(shapeIdx: Int, theta: Double): Float = when (shapeIdx) {
            0 -> 1f + 0.115f * cos(8.0 * theta).toFloat() // 8-lobe Cookie
            1 -> 1f + 0.170f * cos(4.0 * theta + PI / 4.0).toFloat() // 4-leaf Clover
            2 -> 1f + 0.070f * cos(12.0 * theta).toFloat() // 12-lobe SoftBurst
            else -> 1f + 0.130f * cos(3.0 * theta).toFloat() // Expressive rounded tri-lobe
        }

        path.rewind()
        val steps = 64
        for (i in 0 until steps) {
            val theta = (2.0 * PI * i) / steps
            val r0 = polarFactor(seg, theta)
            val r1 = polarFactor(nextSeg, theta)
            val r = baseR * (r0 + (r1 - r0) * smoothT)
            val a = theta + rotRad
            val x = cx + r * cos(a).toFloat()
            val y = cy + r * sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = color)
    }
}

/**
 * Style-adaptive indeterminate linear progress indicator:
 * - MATERIAL_3_EXPRESSIVE: authentic moving Wavy Progress Indicator (sinusoidal active wave
 *   over a straight muted track, rendered on pure Compose Canvas).
 * - All other styles: clean LinearProgressIndicator.
 */
@Composable
fun AdaptiveLinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val config = LocalThemeConfig.current
    if (config.style != UiStyle.MATERIAL_3_EXPRESSIVE) {
        LinearProgressIndicator(
            modifier = modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = color,
            trackColor = trackColor
        )
        return
    }

    val speed = config.animationSpeed.coerceIn(0.5f, 2.0f)
    val slideMs = (1450f / speed).toInt().coerceIn(600, 2800)
    val waveMs = (750f / speed).toInt().coerceIn(320, 1500)

    val transition = rememberInfiniteTransition(label = "m3WavyLinear")
    val slideProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = slideMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "m3WavySlide"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = waveMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "m3WavyPhase"
    )

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val w = size.width
        val midY = size.height / 2f
        val strokePx = 3.2.dp.toPx()
        val ampPx = 2.8.dp.toPx()
        val wavelengthPx = 26.dp.toPx().coerceAtLeast(8f)
        val padX = strokePx
        val maxEnd = w - padX
        if (maxEnd <= padX) return@Canvas

        // Straight inactive track
        drawLine(
            color = trackColor,
            start = Offset(padX, midY),
            end = Offset(maxEnd, midY),
            strokeWidth = strokePx * 0.85f,
            cap = StrokeCap.Round
        )

        // Sliding expressive active segment bounds
        val travelSpan = (maxEnd - padX).coerceAtLeast(1f)
        val segFraction = 0.28f + 0.16f * sin(slideProgress * PI).toFloat()
        val segWidth = travelSpan * segFraction
        val headX = padX + slideProgress * (travelSpan + segWidth)
        val startX = (headX - segWidth).coerceIn(padX, maxEnd)
        val endX = headX.coerceIn(padX, maxEnd)

        if (endX - startX > 2f) {
            wavePath.rewind()
            val stepPx = 2.dp.toPx().coerceAtLeast(2f)
            var x = startX
            var first = true
            while (x <= endX) {
                val y = midY + ampPx * sin((x / wavelengthPx) * (2.0 * PI) - wavePhase).toFloat()
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += stepPx
            }
            val endY = midY + ampPx * sin((endX / wavelengthPx) * (2.0 * PI) - wavePhase).toFloat()
            wavePath.lineTo(endX, endY)

            drawPath(
                path = wavePath,
                color = color,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
