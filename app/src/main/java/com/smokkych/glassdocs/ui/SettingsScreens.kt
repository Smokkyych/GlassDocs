package com.smokkych.glassdocs.ui

import android.content.Context
import android.content.Intent
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokkych.glassdocs.AppContainer
import com.smokkych.glassdocs.AppIconCategory
import com.smokkych.glassdocs.AppIconManager
import com.smokkych.glassdocs.AppIconOption
import com.smokkych.glassdocs.BuildConfig
import com.smokkych.glassdocs.UpdateCheckResult
import com.smokkych.glassdocs.core.ui.AccentPreset
import com.smokkych.glassdocs.core.ui.AdaptiveDialog
import com.smokkych.glassdocs.core.ui.AdaptiveGroupedList
import com.smokkych.glassdocs.core.ui.AdaptiveSectionCard
import com.smokkych.glassdocs.core.ui.AdaptiveSwitch
import com.smokkych.glassdocs.core.ui.AppLanguage
import com.smokkych.glassdocs.core.ui.AppStylePreset
import com.smokkych.glassdocs.core.ui.AppThemeConfig
import com.smokkych.glassdocs.core.ui.BlurQuality
import com.smokkych.glassdocs.core.ui.DocumentFont
import com.smokkych.glassdocs.core.ui.FabPosition
import com.smokkych.glassdocs.core.ui.FileBadgeShape
import com.smokkych.glassdocs.core.ui.FluentMaterial
import com.smokkych.glassdocs.core.ui.GlassBackgroundStyle
import com.smokkych.glassdocs.core.ui.GlassSurface
import com.smokkych.glassdocs.core.ui.HeaderBoldness
import com.smokkych.glassdocs.core.ui.LensSpring
import com.smokkych.glassdocs.core.ui.LensStyle
import com.smokkych.glassdocs.core.ui.LocalIsDarkTheme
import com.smokkych.glassdocs.core.ui.LocalIsEnglish
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.LocalThemeConfig
import com.smokkych.glassdocs.core.ui.M3ExpressiveShape
import com.smokkych.glassdocs.core.ui.NavBarPosition
import com.smokkych.glassdocs.core.ui.NavLabelMode
import com.smokkych.glassdocs.core.ui.NavTransitionStyle
import com.smokkych.glassdocs.core.ui.PageReadingMode
import com.smokkych.glassdocs.core.ui.ScreenTitleHeader
import com.smokkych.glassdocs.core.ui.SurfaceGlassContainer
import com.smokkych.glassdocs.core.ui.ThemeMode
import com.smokkych.glassdocs.core.ui.UiDensity
import com.smokkych.glassdocs.core.ui.UiStyle
import com.smokkych.glassdocs.core.ui.WallpaperPalette
import com.smokkych.glassdocs.core.ui.adaptiveBadgeShape
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveStyleIconShape
import com.smokkych.glassdocs.core.ui.buildNavTransition
import com.smokkych.glassdocs.core.ui.glassRoot
import com.smokkych.glassdocs.core.ui.loc
import com.smokkych.glassdocs.core.ui.rememberGlassBackdrop
import com.smokkych.glassdocs.core.ui.toComposeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private enum class SettingsSection {
    ROOT,
    APPEARANCE,
    APP_ICON,
    TYPOGRAPHY,
    ANIMATIONS,
    GEOMETRY,
    PANELS,
    LIQUID_GLASS,
    MATERIAL_3,
    FLUENT_2,
    DOCUMENTS,
    STORAGE,
    ABOUT
}

private data class SettingsMenuItem(
    val section: SettingsSection,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

@Composable
fun SettingsTabScreen(
    container: AppContainer,
    onRequestScannerAccess: () -> Unit,
    topExtraPadding: Dp = 0.dp,
    bottomExtraPadding: Dp = 112.dp
) {
    val context = LocalContext.current
    val config by container.themeRepository.config.collectAsState()
    var currentSection by rememberSaveable { mutableStateOf(SettingsSection.ROOT) }
    var activeAppIcon by remember { mutableStateOf(AppIconOption.DEFAULT) }

    LaunchedEffect(Unit) {
        activeAppIcon = withContext(Dispatchers.IO) {
            AppIconManager.getActiveIcon(context)
        }
    }

    val modalHost = LocalModalHost.current
    BackHandler(enabled = currentSection != SettingsSection.ROOT && modalHost?.isShowing != true) {
        currentSection = SettingsSection.ROOT
    }

    AnimatedContent(
        targetState = currentSection,
        transitionSpec = {
            buildNavTransition(config, forward = targetState != SettingsSection.ROOT)
        },
        label = "settingsSubmenu"
    ) { section ->
        when (section) {
            SettingsSection.ROOT -> SettingsHubMenu(
                container = container,
                config = config,
                activeAppIcon = activeAppIcon,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onOpenSection = { currentSection = it }
            )
            SettingsSection.APPEARANCE -> AppearanceSubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.APP_ICON -> AppIconSubmenu(
                config = config,
                activeIcon = activeAppIcon,
                onIconChanged = { activeAppIcon = it },
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.TYPOGRAPHY -> TypographySubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.ANIMATIONS -> AnimationsSubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.GEOMETRY -> GeometrySubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.PANELS -> PanelsSubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.LIQUID_GLASS -> LiquidGlassSubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.MATERIAL_3 -> Material3Submenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.FLUENT_2 -> FluentSubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.DOCUMENTS -> DocumentDefaultsSubmenu(
                container = container,
                config = config,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.STORAGE -> StorageSubmenu(
                container = container,
                onRequestScannerAccess = onRequestScannerAccess,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
            SettingsSection.ABOUT -> AboutSubmenu(
                container = container,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding,
                onBack = { currentSection = SettingsSection.ROOT }
            )
        }
    }
}

@Composable
private fun SettingsHubMenu(
    container: AppContainer,
    config: AppThemeConfig,
    activeAppIcon: AppIconOption,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onOpenSection: (SettingsSection) -> Unit
) {
    val isEn = LocalIsEnglish.current
    val hasScanner by container.allFilesAccess.collectAsState()

    val customizationItems = listOf(
        SettingsMenuItem(
            section = SettingsSection.APPEARANCE,
            icon = Icons.Rounded.Palette,
            title = loc("Тема и цвета", "Theme & colors"),
            subtitle = "${config.style.label(isEn)} • ${config.themeMode.label(isEn)}" +
                if (config.amoledPureBlack) " • AMOLED" else ""
        ),
        SettingsMenuItem(
            section = SettingsSection.APP_ICON,
            icon = Icons.Rounded.Apps,
            title = loc("Иконка приложения", "App icon"),
            subtitle = activeAppIcon.title(isEn)
        ),
        SettingsMenuItem(
            section = SettingsSection.TYPOGRAPHY,
            icon = Icons.Rounded.FontDownload,
            title = loc("Шрифт интерфейса", "Interface font"),
            subtitle = "${config.activeAppFontLabel(isEn)} • ${(config.appFontScale * 100).toInt()}%"
        ),
        SettingsMenuItem(
            section = SettingsSection.ANIMATIONS,
            icon = Icons.Rounded.Animation,
            title = loc("Анимации", "Animations"),
            subtitle = "${config.navTransitionStyle.label(isEn)} • ${"%.1fx".format(config.animationSpeed)}"
        ),
        SettingsMenuItem(
            section = SettingsSection.GEOMETRY,
            icon = Icons.Rounded.RoundedCorner,
            title = loc("Углы и плотность", "Corners & density"),
            subtitle = "${config.cornerRadiusDp} dp • ${config.uiDensity.label(isEn)}"
        ),
        SettingsMenuItem(
            section = SettingsSection.PANELS,
            icon = Icons.AutoMirrored.Rounded.ViewQuilt,
            title = loc("Панели и навигация", "Bars & navigation"),
            subtitle = config.navBarPosition.label(isEn)
        )
    )

    val engineStyleItems = listOf(
        SettingsMenuItem(
            section = SettingsSection.LIQUID_GLASS,
            icon = Icons.Rounded.BlurOn,
            title = "Liquid Glass",
            subtitle = "${loc(isEn, "Размытие", "Blur")} ${config.glassBlurRadiusDp.toInt()} dp • ${config.lensStyle.label(isEn)}"
        ),
        SettingsMenuItem(
            section = SettingsSection.MATERIAL_3,
            icon = Icons.Rounded.Category,
            title = "Material 3",
            subtitle = config.m3Shape.label(isEn)
        ),
        SettingsMenuItem(
            section = SettingsSection.FLUENT_2,
            icon = Icons.Rounded.GridView,
            title = "Fluent 2",
            subtitle = "${config.fluentMaterial.label(isEn)} • ${config.fluentCornerDp} dp"
        )
    )

    val appItems = listOf(
        SettingsMenuItem(
            section = SettingsSection.DOCUMENTS,
            icon = Icons.Rounded.Description,
            title = loc("Чтение", "Reading"),
            subtitle = "${config.activeDocFontLabel(isEn)} • ${config.defaultDocFontSizeSp} sp • ${config.pageMode.label(isEn)}"
        ),
        SettingsMenuItem(
            section = SettingsSection.STORAGE,
            icon = Icons.Rounded.Folder,
            title = loc("Хранилище", "Storage"),
            subtitle = if (hasScanner) loc(isEn, "Автосканер активен", "Auto-scanner active")
                else loc(isEn, "Выбор вручную", "Manual picker")
        ),
        SettingsMenuItem(
            section = SettingsSection.ABOUT,
            icon = Icons.Rounded.Info,
            title = loc("О приложении", "About"),
            subtitle = "GlassDocs ${BuildConfig.VERSION_NAME}"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp + topExtraPadding,
            bottom = bottomExtraPadding
        ),
        verticalArrangement = Arrangement.spacedBy(config.uiDensity.listSpacingDp.dp)
    ) {
        item {
            ScreenTitleHeader(
                title = loc("Настройки", "Settings")
            )
        }

        item {
            AdaptiveSectionCard(title = loc("Язык", "Language")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        SelectableChip(
                            label = lang.label(isEn),
                            selected = config.appLanguage == lang,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(appLanguage = lang) } }
                        )
                    }
                }
            }
        }

        item {
            SectionCaption(loc("Оформление", "Appearance"))
            Spacer(Modifier.height(6.dp))
            AdaptiveGroupedList(items = customizationItems) { item, _ ->
                SettingsRowItem(item = item, onClick = { onOpenSection(item.section) })
            }
        }

        item {
            SectionCaption(loc("Стили", "Styles"))
            Spacer(Modifier.height(6.dp))
            AdaptiveGroupedList(items = engineStyleItems) { item, _ ->
                SettingsRowItem(item = item, onClick = { onOpenSection(item.section) })
            }
        }

        item {
            SectionCaption(loc("Приложение", "App"))
            Spacer(Modifier.height(6.dp))
            AdaptiveGroupedList(items = appItems) { item, _ ->
                SettingsRowItem(item = item, onClick = { onOpenSection(item.section) })
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    item: SettingsMenuItem,
    onClick: () -> Unit
) {
    val config = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = config.uiDensity.rowVerticalDp.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (config.style) {
            UiStyle.MATERIAL_3_EXPRESSIVE -> {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(adaptiveStyleIconShape(config))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            UiStyle.LIQUID_GLASS -> {
                val badgeShape = adaptiveStyleIconShape(config)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(badgeShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.08f)
                            else Color.Black.copy(alpha = 0.05f)
                        )
                        .border(
                            0.75.dp,
                            (if (isDark) Color.White else Color.Black).copy(alpha = 0.14f),
                            badgeShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            UiStyle.FLUENT_2 -> {
                val badgeShape = adaptiveStyleIconShape(config)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(badgeShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            0.75.dp,
                            (if (isDark) Color.White else Color.Black).copy(alpha = 0.10f),
                            badgeShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            UiStyle.AMOLED_MINIMAL, UiStyle.CLASSIC_LITE -> {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun AppearanceSubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubmenuTopBar(title = loc("Тема и цвета", "Theme & colors"), onBack = onBack) }

        item {
            AdaptiveSectionCard(title = loc("Пресеты", "Presets")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppStylePreset.entries.forEach { preset ->
                        PresetCard(
                            preset = preset,
                            onClick = { container.themeRepository.applyPreset(preset) }
                        )
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Стиль интерфейса", "Interface style")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { style ->
                                SelectableChip(
                                    label = style.label(isEn),
                                    selected = config.style == style,
                                    modifier = Modifier.weight(1f),
                                    onClick = { container.themeRepository.update { it.copy(style = style) } }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Тема", "Theme")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        SelectableChip(
                            label = mode.label(isEn),
                            selected = config.themeMode == mode,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(themeMode = mode) } }
                        )
                    }
                }
                ToggleSettingRow(
                    title = loc("Чистый чёрный фон", "Pure black background"),
                    subtitle = loc("Для AMOLED-экранов в тёмной теме", "True black in dark mode"),
                    checked = config.amoledPureBlack,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(amoledPureBlack = checked) }
                    }
                )
            }
        }

        item {
            AccentColorPickerCard(container = container, config = config)
        }
    }
}

private enum class IconPreviewWallpaper(val labelRu: String, val labelEn: String) {
    GRADIENT("Градиент", "Gradient"),
    DARK("Тёмные", "Dark"),
    LIGHT("Светлые", "Light");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

private fun IconPreviewWallpaper.toBrush(): Brush = when (this) {
    IconPreviewWallpaper.GRADIENT -> Brush.linearGradient(
        listOf(
            Color(0xFF1D4ED8),
            Color(0xFF0E7490),
            Color(0xFF7C3AED),
            Color(0xFFDB2777)
        )
    )
    IconPreviewWallpaper.DARK -> Brush.linearGradient(
        listOf(Color(0xFF0B0F17), Color(0xFF161E2E), Color(0xFF1E293B))
    )
    IconPreviewWallpaper.LIGHT -> Brush.linearGradient(
        listOf(Color(0xFFDBEAFE), Color(0xFFF8FAFC), Color(0xFFFCE7F3))
    )
}

private fun renderAdaptiveIconPreview(
    context: Context,
    option: AppIconOption,
    sizePx: Int = 192
): ImageBitmap? = runCatching {
    val drawable = context.getDrawable(option.mipmapRes)?.mutate() ?: return null
    val bmp = createBitmap(sizePx, sizePx)
    val canvas = AndroidCanvas(bmp)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    bmp.asImageBitmap()
}.getOrNull()

@Composable
private fun AppIconSubmenu(
    config: AppThemeConfig,
    activeIcon: AppIconOption,
    onIconChanged: (AppIconOption) -> Unit,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val isEn = LocalIsEnglish.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val iconSwitchMutex = remember { Mutex() }
    var previewWallpaper by remember { mutableStateOf(IconPreviewWallpaper.GRADIENT) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var iconBitmaps by remember { mutableStateOf<Map<AppIconOption, ImageBitmap>>(emptyMap()) }
    var hasSystemIconPack by remember { mutableStateOf(AppIconManager.isSystemIconPackOverriding(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSystemIconPack = AppIconManager.isSystemIconPackOverriding(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        iconBitmaps = withContext(Dispatchers.Default) {
            buildMap {
                AppIconOption.entries.forEach { opt ->
                    renderAdaptiveIconPreview(context, opt, sizePx = 192)?.let { put(opt, it) }
                }
            }
        }
    }

    val previewShape = RoundedCornerShape((adaptiveCornerDp(config) - 2.dp).coerceIn(10.dp, 22.dp))
    val tileShape = RoundedCornerShape(adaptiveChipCornerDp(config).coerceIn(10.dp, 18.dp))
    val wallpaperBrush = remember(previewWallpaper) { previewWallpaper.toBrush() }
    val wallpaperLabelColor = if (previewWallpaper == IconPreviewWallpaper.LIGHT) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp + topExtraPadding,
            bottom = bottomExtraPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubmenuTopBar(title = loc("Иконка приложения", "App icon"), onBack = onBack) }

        item {
            AdaptiveSectionCard(title = loc("Предпросмотр", "Preview")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(previewShape)
                        .background(wallpaperBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val heroBitmap = iconBitmaps[activeIcon]
                        if (heroBitmap != null) {
                            Image(
                                bitmap = heroBitmap,
                                contentDescription = activeIcon.title(isEn),
                                modifier = Modifier.size(74.dp)
                            )
                        } else {
                            Box(modifier = Modifier.size(74.dp))
                        }
                        Text(
                            text = "GlassDocs",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = wallpaperLabelColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconPreviewWallpaper.entries.forEach { wp ->
                        SelectableChip(
                            label = wp.label(isEn),
                            selected = previewWallpaper == wp,
                            modifier = Modifier.weight(1f),
                            onClick = { previewWallpaper = wp }
                        )
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (hasSystemIconPack) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tileShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = loc(
                                isEn,
                                "Активен системный пакет иконок Theme Park — он перекрывает значок GlassDocs в лаунчере.",
                                "A system icon pack (Theme Park) is active and overrides the GlassDocs launcher icon."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        AppIconCategory.entries.forEach { category ->
            val options = AppIconOption.entries.filter { it.category == category }
            item(key = category.name) {
                AdaptiveSectionCard(title = category.label(isEn)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        options.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { option ->
                                    val selected = option == activeIcon
                                    val tileBg = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.42f else 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.65f else 0.85f)
                                    }
                                    val borderColor = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(tileShape)
                                            .background(tileBg)
                                            .border(if (selected) 1.8.dp else 0.75.dp, borderColor, tileShape)
                                            .clickable {
                                                if (option != activeIcon) {
                                                    onIconChanged(option)
                                                    statusMessage = loc(
                                                        isEn,
                                                        "Применяем «${option.title(false)}»…",
                                                        "Applying \"${option.title(true)}\"…"
                                                    )
                                                    scope.launch {
                                                        iconSwitchMutex.withLock {
                                                            val changed = withContext(Dispatchers.IO) {
                                                                AppIconManager.applyIcon(context, option)
                                                            }
                                                            val verified = withContext(Dispatchers.IO) {
                                                                AppIconManager.getActiveIcon(context)
                                                            }
                                                            onIconChanged(verified)
                                                            statusMessage = if (changed) {
                                                                loc(
                                                                    isEn,
                                                                    "Применено: ${verified.title(false)}",
                                                                    "Applied: ${verified.title(true)}"
                                                                )
                                                            } else {
                                                                null
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 12.dp)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = loc("Выбрано", "Selected"),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(18.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(66.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .then(
                                                        if (option.isTranslucent) {
                                                            Modifier.background(wallpaperBrush)
                                                        } else {
                                                            Modifier.background(
                                                                if (isDark) Color.White.copy(alpha = 0.04f)
                                                                else Color.Black.copy(alpha = 0.04f)
                                                            )
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val bmp = iconBitmaps[option]
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp,
                                                        contentDescription = option.title(isEn),
                                                        modifier = Modifier.size(56.dp)
                                                    )
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = option.title(isEn),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = option.subtitle(isEn),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypographySubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = loc("Шрифт интерфейса", "Interface font"),
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetTypographyAndMotion() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        // Live UI Typography Preview
        item {
            AdaptiveSectionCard {
                Text(
                    text = "GlassDocs",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = loc(
                        isEn,
                        "Быстрая рыжая лиса • 1234567890",
                        "The quick brown fox jumps • 1234567890"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            CustomFontsSection(
                container = container,
                selectedCustomFile = config.appCustomFontFile,
                onSelectCustom = { fileName ->
                    container.themeRepository.update { it.copy(appCustomFontFile = fileName) }
                },
                onAlsoApplyOther = { fileName ->
                    container.themeRepository.update {
                        it.copy(appCustomFontFile = fileName, docCustomFontFile = fileName)
                    }
                },
                alsoApplyLabel = loc("Везде", "Everywhere")
            )
        }

        item {
            AdaptiveSectionCard(title = loc("Шрифты", "Fonts")) {
                val chipRadius = adaptiveChipCornerDp(config)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DocumentFont.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { font ->
                                val selected = config.appCustomFontFile == null && config.appFont == font
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(chipRadius))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable {
                                            container.themeRepository.update {
                                                it.copy(appFont = font, appCustomFontFile = null)
                                            }
                                        }
                                        .padding(vertical = 11.dp, horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = font.label(isEn),
                                        fontFamily = font.toFontFamily(),
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Размер и жирность", "Scale & weight")) {
                LabeledSliderRow(
                    label = loc("Масштаб текста", "Text scale"),
                    valueText = "${(config.appFontScale * 100).toInt()}%",
                    value = config.appFontScale,
                    range = 0.85f..1.25f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(appFontScale = v) } }
                )

                Text(
                    text = loc("Заголовки", "Headers"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderBoldness.entries.forEach { b ->
                        SelectableChip(
                            label = b.label(isEn),
                            selected = config.headerBoldness == b,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(headerBoldness = b) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimationsSubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    var demoStep by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = loc("Анимации", "Animations"),
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetTypographyAndMotion() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        // Interactive transition preview card
        item {
            AdaptiveSectionCard(title = loc("Предпросмотр", "Preview")) {
                AnimatedContent(
                    targetState = demoStep,
                    transitionSpec = { buildNavTransition(config, forward = true) },
                    label = "animPreview"
                ) { step ->
                    val labels = if (isEn) {
                        listOf("Files", "Favorites", "Settings")
                    } else {
                        listOf("Файлы", "Избранное", "Настройки")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(adaptiveChipCornerDp(config)))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { demoStep = (demoStep + 1) % labels.size }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = labels[step],
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = loc("Тест →", "Tap →"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Переходы", "Transitions")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavTransitionStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { st ->
                                SelectableChip(
                                    label = st.label(isEn),
                                    selected = config.navTransitionStyle == st,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        container.themeRepository.update { it.copy(navTransitionStyle = st) }
                                        demoStep = (demoStep + 1) % 3
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Скорость и отклик", "Speed & feedback")) {
                LabeledSliderRow(
                    label = loc("Скорость", "Speed"),
                    valueText = "%.2fx".format(config.animationSpeed),
                    value = config.animationSpeed,
                    range = 0.5f..2.0f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(animationSpeed = v) } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0.6f to loc("Плавно", "Smooth"),
                        1.0f to "1.0x",
                        1.5f to loc("Быстро", "Fast"),
                        2.0f to loc("Макс", "Max")
                    ).forEach { (spd, lbl) ->
                        SelectableChip(
                            label = lbl,
                            selected = kotlin.math.abs(config.animationSpeed - spd) < 0.08f,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(animationSpeed = spd) } }
                        )
                    }
                }

                ToggleSettingRow(
                    title = loc("Микроанимации иконок", "Icon micro-animations"),
                    checked = config.microAnimations,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(microAnimations = checked) }
                    }
                )
                ToggleSettingRow(
                    title = loc("Виброотклик", "Haptic feedback"),
                    checked = config.lensHaptics,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(lensHaptics = checked) }
                    }
                )
            }
        }
    }
}

@Composable
private fun GeometrySubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = loc("Углы и плотность", "Corners & density"),
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetGeometryAndPanels() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        item {
            AdaptiveSectionCard(title = loc("Карточки файлов", "File rows")) {
                // Live interactive preview of file tiles
                val previewItems = if (isEn) {
                    listOf(
                        Triple("PDF", Color(0xFFDC2626), "Report_2026.pdf"),
                        Triple("MD", Color(0xFF475569), "Notes.md")
                    )
                } else {
                    listOf(
                        Triple("PDF", Color(0xFFDC2626), "Отчёт_2026.pdf"),
                        Triple("MD", Color(0xFF475569), "Заметки.md")
                    )
                }
                val badgeShape = adaptiveBadgeShape(config)
                val badgeSize = config.fileBadgeSizeDp.coerceIn(30, 58)
                val badgeFontSp = (badgeSize * 0.24f).coerceIn(8.5f, 13.5f).sp
                val cardCorner = adaptiveCornerDp(config)

                Column(
                    verticalArrangement = Arrangement.spacedBy(if (config.fileListSeparated) 6.dp else 0.dp)
                ) {
                    previewItems.forEachIndexed { idx, (ext, badgeCol, title) ->
                        val tileShape = if (config.fileListSeparated) {
                            RoundedCornerShape(cardCorner)
                        } else {
                            RoundedCornerShape(
                                topStart = if (idx == 0) cardCorner else 0.dp,
                                topEnd = if (idx == 0) cardCorner else 0.dp,
                                bottomStart = if (idx == previewItems.lastIndex) cardCorner else 0.dp,
                                bottomEnd = if (idx == previewItems.lastIndex) cardCorner else 0.dp
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(tileShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = config.uiDensity.rowVerticalDp.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(badgeSize.dp)
                                    .clip(badgeShape)
                                    .background(badgeCol),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ext,
                                    color = Color.White,
                                    fontSize = badgeFontSp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (idx == 0) loc(isEn, "142 КБ • Стр. 1/4", "142 KB • p. 1/4")
                                    else loc(isEn, "2 КБ • Документы", "2 KB • Documents"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = loc("Форма значков", "Badge shape"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileBadgeShape.entries.chunked(3).forEach { rowShapes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowShapes.forEach { shapeOption ->
                                SelectableChip(
                                    label = shapeOption.label(isEn),
                                    selected = config.fileBadgeShape == shapeOption,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        container.themeRepository.update { it.copy(fileBadgeShape = shapeOption) }
                                    }
                                )
                            }
                        }
                    }
                }

                LabeledSliderRow(
                    label = loc("Размер значков", "Badge size"),
                    valueText = "${config.fileBadgeSizeDp} dp",
                    value = config.fileBadgeSizeDp.toFloat(),
                    range = 30f..58f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(fileBadgeSizeDp = v.toInt()) } }
                )

                ToggleSettingRow(
                    title = loc("Отдельные карточки", "Separate cards"),
                    checked = config.fileListSeparated,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(fileListSeparated = checked) }
                    }
                )
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Скругление углов", "Corner radius")) {
                LabeledSliderRow(
                    label = loc("Карточки", "Cards"),
                    valueText = "${config.cornerRadiusDp} dp",
                    value = config.cornerRadiusDp.toFloat(),
                    range = 0f..32f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(cornerRadiusDp = v.toInt()) } }
                )
                LabeledSliderRow(
                    label = loc("Кнопки и поиск", "Buttons & search"),
                    valueText = "${config.chipCornerDp} dp",
                    value = config.chipCornerDp.toFloat(),
                    range = 0f..28f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(chipCornerDp = v.toInt()) } }
                )
                LabeledSliderRow(
                    label = loc("Панель навигации", "Navigation bar"),
                    valueText = "${config.barCornerDp} dp",
                    value = config.barCornerDp.toFloat(),
                    range = 0f..36f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(barCornerDp = v.toInt()) } }
                )
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Плотность", "Density")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiDensity.entries.forEach { d ->
                        SelectableChip(
                            label = d.label(isEn),
                            selected = config.uiDensity == d,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(uiDensity = d) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelsSubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = loc("Панели и навигация", "Bars & navigation"),
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetGeometryAndPanels() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        item {
            AdaptiveSectionCard(title = loc("Панель навигации", "Navigation bar")) {
                Text(
                    text = loc("Расположение", "Position"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavBarPosition.entries.forEach { pos ->
                        SelectableChip(
                            label = pos.label(isEn),
                            selected = config.navBarPosition == pos,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { container.themeRepository.update { it.copy(navBarPosition = pos) } }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = loc("Подписи вкладок", "Tab labels"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavLabelMode.entries.forEach { lm ->
                        SelectableChip(
                            label = lm.label(isEn),
                            selected = config.navLabelMode == lm,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(navLabelMode = lm) } }
                        )
                    }
                }

                LabeledSliderRow(
                    label = loc("Высота панели", "Bar height"),
                    valueText = "${config.navBarHeightDp} dp",
                    value = config.navBarHeightDp.toFloat(),
                    range = 52f..74f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(navBarHeightDp = v.toInt()) } }
                )
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Кнопка добавления", "Add button")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FabPosition.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { fp ->
                                SelectableChip(
                                    label = fp.label(isEn),
                                    selected = config.fabPosition == fp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { container.themeRepository.update { it.copy(fabPosition = fp) } }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Панели чтения", "Reader bars")) {
                ToggleSettingRow(
                    title = loc("Режим одной руки", "One-hand mode"),
                    subtitle = loc("Перенести «Назад» в нижнюю панель", "Move Back button to bottom bar"),
                    checked = config.viewerOneHandMode,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(viewerOneHandMode = checked) }
                    }
                )
                ToggleSettingRow(
                    title = loc("Полный экран при открытии", "Open in full screen"),
                    checked = config.viewerStartImmersive,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(viewerStartImmersive = checked) }
                    }
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: AppStylePreset,
    onClick: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    val bg = Color(preset.previewBg)
    val accent = Color(preset.previewAccent)
    val isLightPreset = preset == AppStylePreset.WARM_PAPER
    val fg = if (isLightPreset) Color(0xFF1A1A1A) else Color(0xFFF3F4F6)

    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(
                        when (preset) {
                            AppStylePreset.PIXEL_EXPRESSIVE -> M3ExpressiveShape.COOKIE.toComposeShape()
                            AppStylePreset.WINDOWS_FLUENT -> RoundedCornerShape(3.dp)
                            else -> CircleShape
                        }
                    )
                    .background(accent)
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(44.dp)
                    .clip(CircleShape)
                    .background(fg.copy(alpha = 0.25f))
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = preset.title(isEn),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
        Text(
            text = preset.subtitle(isEn),
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = fg.copy(alpha = 0.68f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiquidGlassSubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isEn = LocalIsEnglish.current
    val previewBackdrop = rememberGlassBackdrop()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = "Liquid Glass",
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetLiquidGlassDefaults() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(adaptiveCornerDp(config)))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        RoundedCornerShape(adaptiveCornerDp(config))
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassRoot(previewBackdrop)
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(Color(0xFF15181F), Color(0xFF212836), Color(0xFF12151B))
                                else listOf(Color(0xFFE5EAF2), Color(0xFFD5DFEE), Color(0xFFECEFF4))
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(width = 76.dp, height = 16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Box(Modifier.size(width = 110.dp, height = 12.dp).clip(CircleShape).background(if (isDark) Color(0xFF3A4354) else Color(0xFFB4BFCE)))
                            Box(Modifier.size(width = 90.dp, height = 12.dp).clip(CircleShape).background(Color(0xFF10B981)))
                        }
                        Box(
                            Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, Color(0xFF0EA5E9))))
                        )
                    }
                }

                GlassSurface(
                    backdrop = previewBackdrop,
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.78f)
                        .height(62.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (config.style == UiStyle.LIQUID_GLASS) {
                                "Liquid Glass"
                            } else {
                                loc("Включить Liquid Glass", "Enable Liquid Glass")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable(enabled = config.style != UiStyle.LIQUID_GLASS) {
                                    container.themeRepository.update { it.copy(style = UiStyle.LIQUID_GLASS) }
                                }
                                .padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Линза панели", "Bar lens")) {
                Text(
                    text = loc("Стиль", "Style"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LensStyle.entries.forEach { ls ->
                        SelectableChip(
                            label = ls.label(isEn),
                            selected = config.lensStyle == ls,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(lensStyle = ls) } }
                        )
                    }
                }
                LabeledSliderRow(
                    label = loc("Яркость линзы", "Lens opacity"),
                    valueText = "${(config.lensOpacity * 100).toInt()}%",
                    value = config.lensOpacity,
                    range = 0.2f..1.0f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(lensOpacity = v) } }
                )
                LabeledSliderRow(
                    label = loc("Увеличение при свайпе", "Drag zoom"),
                    valueText = "%.2fx".format(config.lensDragScale),
                    value = config.lensDragScale,
                    range = 1.0f..1.42f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(lensDragScale = v) } }
                )
                Text(
                    text = loc("Пружина", "Spring"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LensSpring.entries.forEach { sp ->
                        SelectableChip(
                            label = sp.label(isEn),
                            selected = config.lensSpring == sp,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(lensSpring = sp) } }
                        )
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Фон", "Background")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassBackgroundStyle.entries.forEach { bgStyle ->
                        SelectableChip(
                            label = bgStyle.label(isEn),
                            selected = config.glassBackgroundStyle == bgStyle,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(glassBackgroundStyle = bgStyle) } }
                        )
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Размытие и тонировка", "Blur & tint")) {
                LabeledSliderRow(
                    label = loc("Размытие", "Blur"),
                    valueText = "${config.glassBlurRadiusDp.toInt()} dp",
                    value = config.glassBlurRadiusDp,
                    range = 0f..36f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(glassBlurRadiusDp = v) } }
                )
                LabeledSliderRow(
                    label = loc("Тонировка", "Tint"),
                    valueText = "${(config.glassTintAlpha * 100).toInt()}%",
                    value = config.glassTintAlpha,
                    range = 0.06f..0.72f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(glassTintAlpha = v) } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(BlurQuality.ECO to "Eco", BlurQuality.AUTO to "Auto", BlurQuality.HIGH to "Ultra").forEach { (q, label) ->
                        SelectableChip(
                            label = label,
                            selected = config.blurQuality == q,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(blurQuality = q) } }
                        )
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Оптика и блик", "Optics & sheen")) {
                LabeledSliderRow(
                    label = loc("Преломление", "Refraction"),
                    valueText = "${config.glassRefractionDp.toInt()} dp",
                    value = config.glassRefractionDp,
                    range = 0f..24f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(glassRefractionDp = v) } }
                )
                LabeledSliderRow(
                    label = loc("Дисперсия", "Dispersion"),
                    valueText = "%.1f dp".format(config.glassChromaticAberrationDp),
                    value = config.glassChromaticAberrationDp,
                    range = 0f..5f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(glassChromaticAberrationDp = v) } }
                )
                LabeledSliderRow(
                    label = loc("Яркость блика", "Rim sheen"),
                    valueText = "${(config.glassRimStrength * 100).toInt()}%",
                    value = config.glassRimStrength,
                    range = 0f..1.4f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(glassRimStrength = v) } }
                )
                LabeledSliderRow(
                    label = loc("Насыщенность", "Saturation"),
                    valueText = "${(config.glassSaturation * 100).toInt()}%",
                    value = config.glassSaturation,
                    range = 0.8f..1.6f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(glassSaturation = v) } }
                )
            }
        }
    }
}

@Composable
private fun Material3Submenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = "Material 3",
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetM3Defaults() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        if (config.style != UiStyle.MATERIAL_3_EXPRESSIVE) {
            item {
                FilledTonalButton(
                    onClick = { container.themeRepository.update { it.copy(style = UiStyle.MATERIAL_3_EXPRESSIVE) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(loc("Включить Material 3", "Enable Material 3"))
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Фигуры", "Shapes")) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    M3ExpressiveShape.entries.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { m3Shape ->
                                val selected = config.m3Shape == m3Shape
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable {
                                            container.themeRepository.update { it.copy(m3Shape = m3Shape) }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(m3Shape.toComposeShape())
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.secondaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "PDF",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = m3Shape.label(isEn),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Слои и контраст", "Surfaces & contrast")) {
                ToggleSettingRow(
                    title = loc("Сегментированные списки", "Segmented lists"),
                    checked = config.m3SegmentedGroups,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(m3SegmentedGroups = checked) }
                    }
                )
                ToggleSettingRow(
                    title = loc("Фигурная кнопка добавления", "Shaped add button"),
                    checked = config.m3ExpressiveFab,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(m3ExpressiveFab = checked) }
                    }
                )
                LabeledSliderRow(
                    label = loc("Контраст поверхностей", "Surface contrast"),
                    valueText = "${(config.m3TonalContrast * 100).toInt()}%",
                    value = config.m3TonalContrast,
                    range = 0.2f..1.0f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(m3TonalContrast = v) } }
                )
            }
        }
    }
}

@Composable
private fun FluentSubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isEn = LocalIsEnglish.current
    val previewBackdrop = rememberGlassBackdrop()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = "Fluent 2",
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetFluentDefaults() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        if (config.style != UiStyle.FLUENT_2) {
            item {
                FilledTonalButton(
                    onClick = { container.themeRepository.update { it.copy(style = UiStyle.FLUENT_2) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(loc("Включить Fluent 2", "Enable Fluent 2"))
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(config.fluentCornerDp.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        RoundedCornerShape(config.fluentCornerDp.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassRoot(previewBackdrop)
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(Color(0xFF1A1F29), Color(0xFF233247), Color(0xFF1C1C1C))
                                else listOf(Color(0xFFE3ECF7), Color(0xFFF3F3F3), Color(0xFFDCE7F5))
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(width = 96.dp, height = 22.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.primary))
                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0078D4)))
                    }
                }

                GlassSurface(
                    backdrop = previewBackdrop,
                    cornerRadius = config.fluentCornerDp.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.80f)
                        .height(58.dp)
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Text(
                            text = "${config.fluentMaterial.label(isEn)} • ${config.fluentCornerDp} dp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        if (config.fluentAccentBar) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 5.dp)
                                    .width(28.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Материал", "Material")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluentMaterial.entries.forEach { mat ->
                        SelectableChip(
                            label = mat.label(isEn),
                            selected = config.fluentMaterial == mat,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(fluentMaterial = mat) } }
                        )
                    }
                }
                if (config.fluentMaterial == FluentMaterial.ACRYLIC) {
                    LabeledSliderRow(
                        label = loc("Зернистость", "Noise texture"),
                        valueText = "${(config.fluentNoiseIntensity * 100).toInt()}%",
                        value = config.fluentNoiseIntensity,
                        range = 0f..1.0f,
                        onValueChange = { v -> container.themeRepository.update { it.copy(fluentNoiseIntensity = v) } }
                    )
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Геометрия", "Geometry")) {
                LabeledSliderRow(
                    label = loc("Скругление углов", "Corner radius"),
                    valueText = "${config.fluentCornerDp} dp",
                    value = config.fluentCornerDp.toFloat(),
                    range = 4f..14f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(fluentCornerDp = v.toInt()) } }
                )
                ToggleSettingRow(
                    title = loc("Индикатор активной вкладки", "Active tab bar indicator"),
                    checked = config.fluentAccentBar,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(fluentAccentBar = checked) }
                    }
                )
            }
        }
    }
}

@Composable
private fun DocumentDefaultsSubmenu(
    container: AppContainer,
    config: AppThemeConfig,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    val previewBg = when (config.pageMode) {
        PageReadingMode.ORIGINAL -> Color.White
        PageReadingMode.SMART_DARK -> Color(0xFF16181D)
        PageReadingMode.SEPIA -> Color(0xFFF5ECD9)
    }
    val previewTextColor = when (config.pageMode) {
        PageReadingMode.ORIGINAL -> Color(0xFF111418)
        PageReadingMode.SMART_DARK -> Color(0xFFECEEF4)
        PageReadingMode.SEPIA -> Color(0xFF3B2F22)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubmenuTopBar(
                title = loc("Чтение", "Reading"),
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { container.themeRepository.resetDocumentDefaults() }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = loc("Сбросить", "Reset"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        item {
            val fontLoadVersion by container.customFontManager.fontLoadVersion.collectAsState()
            val previewFontFamily = remember(config.defaultDocFont, config.docCustomFontFile, fontLoadVersion) {
                container.customFontManager.resolve(config.defaultDocFont, config.docCustomFontFile)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(adaptiveCornerDp(config)))
                    .background(previewBg)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        RoundedCornerShape(adaptiveCornerDp(config))
                    )
                    .padding(horizontal = config.defaultDocMarginDp.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = loc("Пример страницы", "Sample page"),
                        color = previewTextColor,
                        fontFamily = previewFontFamily,
                        fontSize = (config.defaultDocFontSizeSp + 3).sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = loc(
                            isEn,
                            "Шрифт: ${config.activeDocFontLabel(false)} • ${config.defaultDocFontSizeSp} sp.",
                            "Font: ${config.activeDocFontLabel(true)} • ${config.defaultDocFontSizeSp} sp."
                        ),
                        color = previewTextColor.copy(alpha = 0.90f),
                        fontFamily = previewFontFamily,
                        fontSize = config.defaultDocFontSizeSp.sp,
                        lineHeight = (config.defaultDocFontSizeSp * config.defaultDocLineHeight).sp
                    )
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Режим страницы", "Page mode")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageReadingMode.entries.forEach { pm ->
                        SelectableChip(
                            label = pm.label(isEn),
                            selected = config.pageMode == pm,
                            modifier = Modifier.weight(1f),
                            onClick = { container.themeRepository.update { it.copy(pageMode = pm) } }
                        )
                    }
                }
            }
        }

        item {
            CustomFontsSection(
                container = container,
                selectedCustomFile = config.docCustomFontFile,
                onSelectCustom = { fileName ->
                    container.themeRepository.update { it.copy(docCustomFontFile = fileName) }
                },
                onAlsoApplyOther = { fileName ->
                    container.themeRepository.update {
                        it.copy(docCustomFontFile = fileName, appCustomFontFile = fileName)
                    }
                },
                alsoApplyLabel = loc("Везде", "Everywhere")
            )
        }

        item {
            AdaptiveSectionCard(title = loc("Шрифты", "Fonts")) {
                val chipRadius = adaptiveChipCornerDp(config)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DocumentFont.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { font ->
                                val selected = config.docCustomFontFile == null && config.defaultDocFont == font
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(chipRadius))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable {
                                            container.themeRepository.update {
                                                it.copy(defaultDocFont = font, docCustomFontFile = null)
                                            }
                                        }
                                        .padding(vertical = 11.dp, horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = font.label(isEn),
                                        fontFamily = font.toFontFamily(),
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Размер и отступы", "Size & spacing")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = loc(isEn, "Размер шрифта: ${config.defaultDocFontSizeSp} sp", "Font size: ${config.defaultDocFontSizeSp} sp"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = {
                                container.themeRepository.update {
                                    it.copy(defaultDocFontSizeSp = (it.defaultDocFontSizeSp - 1).coerceAtLeast(12))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("A−", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        FilledTonalButton(
                            onClick = {
                                container.themeRepository.update {
                                    it.copy(defaultDocFontSizeSp = (it.defaultDocFontSizeSp + 1).coerceAtMost(28))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("A+", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Slider(
                    value = config.defaultDocFontSizeSp.toFloat(),
                    onValueChange = { v -> container.themeRepository.update { it.copy(defaultDocFontSizeSp = v.toInt()) } },
                    valueRange = 12f..28f
                )
                LabeledSliderRow(
                    label = loc("Межстрочный интервал", "Line spacing"),
                    valueText = "%.2fx".format(config.defaultDocLineHeight),
                    value = config.defaultDocLineHeight,
                    range = 1.15f..2.0f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(defaultDocLineHeight = v) } }
                )
                LabeledSliderRow(
                    label = loc("Поля страницы", "Page margins"),
                    valueText = "${config.defaultDocMarginDp} dp",
                    value = config.defaultDocMarginDp.toFloat(),
                    range = 8f..28f,
                    onValueChange = { v -> container.themeRepository.update { it.copy(defaultDocMarginDp = v.toInt()) } }
                )
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Код и текст", "Code & text")) {
                ToggleSettingRow(
                    title = loc("Моноширинный для кода", "Monospace for code"),
                    checked = config.codeUseMonospace,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(codeUseMonospace = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                ToggleSettingRow(
                    title = loc("Перенос строк", "Wrap long lines"),
                    checked = config.codeWrapLines,
                    onCheckedChange = { checked ->
                        container.themeRepository.update { it.copy(codeWrapLines = checked) }
                    }
                )
            }
        }
    }
}

@Composable
private fun StorageSubmenu(
    container: AppContainer,
    onRequestScannerAccess: () -> Unit,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    val scope = rememberCoroutineScope()
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()
    val pinned by container.fileRepository.pinnedFolders.collectAsState()
    val hasAllFiles by container.allFilesAccess.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubmenuTopBar(title = loc("Хранилище", "Storage"), onBack = onBack) }

        item {
            AdaptiveSectionCard(title = loc("Сканер файлов", "File scanner")) {
                Text(
                    text = if (hasAllFiles) {
                        loc(
                            isEn,
                            "Доступ ко всем файлам выдан.",
                            "All files access is granted."
                        )
                    } else {
                        loc(
                            isEn,
                            "Выдайте доступ для автоматического поиска документов.",
                            "Grant access to scan documents automatically."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasAllFiles) {
                    Button(onClick = onRequestScannerAccess, modifier = Modifier.fillMaxWidth()) {
                        Text(loc("Включить автосканер", "Enable auto-scanner"))
                    }
                } else {
                    FilledTonalButton(
                        onClick = { scope.launch { container.fileRepository.scanDeviceDocuments() } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(loc("Пересканировать", "Rescan now"))
                    }
                }
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Статистика", "Summary")) {
                StatLine(loc("Недавние", "Recent"), "${recents.size}")
                StatLine(loc("Найдено сканером", "Scanned"), "${scanned.size}")
                StatLine(loc("Закреплённые папки", "Pinned folders"), "${pinned.size}")
            }
        }
    }
}

@Composable
private fun AboutSubmenu(
    container: AppContainer,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalIsEnglish.current
    val scope = rememberCoroutineScope()
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showLicenses by remember { mutableStateOf(false) }

    pendingUpdate?.let { update ->
        val cfg = LocalThemeConfig.current
        AdaptiveDialog(
            title = loc(isEn, "Доступно обновление ${update.tagName}", "Update available ${update.tagName}"),
            subtitle = loc(isEn, "Текущая версия: ${BuildConfig.VERSION_NAME}", "Current version: ${BuildConfig.VERSION_NAME}"),
            icon = Icons.Rounded.SystemUpdate,
            onDismissRequest = { pendingUpdate = null },
            actions = {
                TextButton(onClick = { pendingUpdate = null }) {
                    Text(loc("Позже", "Later"))
                }
                Button(
                    shape = RoundedCornerShape(adaptiveChipCornerDp(cfg)),
                    onClick = {
                        pendingUpdate = null
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, update.htmlUrl.toUri()))
                        }.onFailure {
                            updateStatus = loc(isEn, "Не удалось открыть браузер", "Unable to open browser")
                        }
                    }
                ) {
                    Text(loc("Открыть GitHub", "Open GitHub"))
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = update.notes.ifBlank {
                        loc(isEn, "Подробности на странице релиза.", "See release notes on GitHub.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = update.htmlUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showLicenses) {
        val cfg = LocalThemeConfig.current
        AdaptiveDialog(
            title = loc("Лицензии", "Licenses"),
            subtitle = "GlassDocs ${BuildConfig.VERSION_NAME}",
            icon = Icons.Rounded.Info,
            onDismissRequest = { showLicenses = false },
            actions = {
                Button(
                    shape = RoundedCornerShape(adaptiveChipCornerDp(cfg)),
                    onClick = { showLicenses = false }
                ) {
                    Text(loc("Закрыть", "Close"))
                }
            }
        ) {
            Text(
                text = "• Kyant0/AndroidLiquidGlass — Apache License 2.0\n" +
                    "• LibreOfficeKit 26.2 — Mozilla Public License 2.0 (MPL-2.0)\n" +
                    "• PDFium (legere/pdfiumandroid) — BSD-3-Clause / Apache License 2.0\n" +
                    "• PDFBox-Android — Apache License 2.0\n" +
                    "• AndroidX Jetpack Compose & Material 3 — Apache License 2.0\n" +
                    "• Liberation / Carlito / Caladea Fonts — SIL OFL 1.1",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp + topExtraPadding, bottom = bottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubmenuTopBar(title = loc("О приложении", "About"), onBack = onBack) }

        item {
            AdaptiveSectionCard(title = "GlassDocs") {
                StatLine(loc("Версия", "Version"), BuildConfig.VERSION_NAME)
                StatLine(loc("Режим", "Mode"), loc("Офлайн", "Offline"))
            }
        }

        item {
            AdaptiveSectionCard(title = loc("Обновления", "Updates")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (!checkingUpdate) {
                                checkingUpdate = true
                                scope.launch {
                                    when (val res = container.updateChecker.checkLatestRelease()) {
                                        is UpdateCheckResult.UpToDate ->
                                            updateStatus = loc(isEn, "Актуальная версия (${res.current})", "Up to date (${res.current})")
                                        is UpdateCheckResult.UpdateAvailable -> {
                                            updateStatus = loc(isEn, "Доступна ${res.tagName}", "Available: ${res.tagName}")
                                            pendingUpdate = res
                                        }
                                        is UpdateCheckResult.Failed ->
                                            updateStatus = loc(isEn, "Ошибка: ${res.reason}", "Error: ${res.reason}")
                                    }
                                    checkingUpdate = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(loc("Проверить", "Check updates"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = { showLicenses = true }) {
                        Icon(Icons.Rounded.Info, contentDescription = loc("Лицензии", "Licenses"), modifier = Modifier.size(18.dp))
                    }
                }
                updateStatus?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SubmenuTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val config = LocalThemeConfig.current
    val backLabel = loc("Назад", "Back")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (config.style) {
            UiStyle.LIQUID_GLASS -> {
                SurfaceGlassContainer(
                    shape = CircleShape,
                    lightweight = true,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onBack)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = backLabel,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            UiStyle.MATERIAL_3_EXPRESSIVE -> {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(adaptiveStyleIconShape(config))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backLabel,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            UiStyle.FLUENT_2 -> {
                SurfaceGlassContainer(
                    shape = RoundedCornerShape(config.fluentCornerDp.dp),
                    lightweight = true,
                    modifier = Modifier
                        .size(38.dp)
                        .clickable(onClick = onBack)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = backLabel,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            UiStyle.AMOLED_MINIMAL, UiStyle.CLASSIC_LITE -> {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backLabel,
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailingAction?.invoke()
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AdaptiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun SelectableChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val config = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val radius = adaptiveChipCornerDp(config)
    val shape = RoundedCornerShape(radius)
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary
        config.style == UiStyle.LIQUID_GLASS ->
            (if (isDark) Color.White else Color.Black).copy(alpha = if (isDark) 0.08f else 0.06f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderMod = when {
        selected -> Modifier
        config.style == UiStyle.LIQUID_GLASS -> Modifier.border(
            0.75.dp,
            (if (isDark) Color.White else Color.Black).copy(alpha = 0.16f),
            shape
        )
        config.style == UiStyle.FLUENT_2 -> Modifier.border(
            0.75.dp,
            (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f),
            shape
        )
        config.style == UiStyle.CLASSIC_LITE -> Modifier.border(
            0.75.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            shape
        )
        else -> Modifier
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccentColorPickerCard(
    container: AppContainer,
    config: AppThemeConfig
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val isEn = LocalIsEnglish.current
    val scope = rememberCoroutineScope()
    var systemPaletteActive by remember { mutableStateOf(false) }
    var systemWallpaperSwatches by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(context, isDark) {
        val (paletteActive, swatches) = withContext(Dispatchers.IO) {
            WallpaperPalette.isSystemColorPaletteActive(context) to
                WallpaperPalette.extractSystemWallpaperSwatches(context, isDark)
        }
        systemPaletteActive = paletteActive
        systemWallpaperSwatches = swatches
    }
    val allWallpaperSwatches = remember(systemWallpaperSwatches, config.extractedWallpaperSwatches) {
        (systemWallpaperSwatches + config.extractedWallpaperSwatches).distinct().take(6)
    }
    var paletteHint by remember { mutableStateOf<String?>(null) }
    val chipRadius = adaptiveChipCornerDp(config)

    val pickImageForPalette = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val extracted = WallpaperPalette.extractPaletteFromImage(context, uri, isDark)
                if (extracted.isNotEmpty()) {
                    container.themeRepository.update {
                        it.copy(
                            accent = AccentPreset.CUSTOM,
                            customAccentArgb = extracted.first(),
                            extractedWallpaperSwatches = extracted
                        )
                    }
                    paletteHint = loc(isEn, "Извлечено цветов: ${extracted.size}", "Extracted ${extracted.size} colors")
                } else {
                    paletteHint = loc(isEn, "Не удалось извлечь цвета", "Failed to extract colors")
                }
            }
        }
    }

    // Keep HSV state smooth while dragging sliders; sync only on external customAccentArgb changes
    val initialHsv = remember {
        FloatArray(3).also { AndroidColor.colorToHSV(config.customAccentArgb.toInt(), it) }
    }
    var lastEmittedArgb by remember { mutableLongStateOf(config.customAccentArgb) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.25f)) }
    var hexInput by remember {
        mutableStateOf("#%06X".format(config.customAccentArgb.toInt() and 0xFFFFFF))
    }

    LaunchedEffect(config.customAccentArgb) {
        if (config.customAccentArgb != lastEmittedArgb) {
            lastEmittedArgb = config.customAccentArgb
            val hsv = FloatArray(3).also { AndroidColor.colorToHSV(config.customAccentArgb.toInt(), it) }
            hue = hsv[0]
            sat = hsv[1]
            brightness = hsv[2].coerceAtLeast(0.25f)
            val expectedHex = "#%06X".format(config.customAccentArgb.toInt() and 0xFFFFFF)
            if (!hexInput.equals(expectedHex, ignoreCase = true)) {
                hexInput = expectedHex
            }
        }
    }

    fun applyHsv(h: Float, s: Float, v: Float) {
        hue = h
        sat = s
        brightness = v
        val argb = AndroidColor.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL
        lastEmittedArgb = argb
        hexInput = "#%06X".format(argb.toInt() and 0xFFFFFF)
        container.themeRepository.update {
            it.copy(accent = AccentPreset.CUSTOM, customAccentArgb = argb)
        }
    }

    AdaptiveSectionCard(title = loc("Акцентный цвет", "Accent color")) {
        // Wallpaper Auto + Pick Wallpaper/Photo for Palette
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isDynamic = config.accent == AccentPreset.DYNAMIC
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(chipRadius))
                    .background(
                        if (isDynamic) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .clickable {
                        container.themeRepository.update { it.copy(accent = AccentPreset.DYNAMIC) }
                    }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    tint = if (isDynamic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = loc("Из обоев", "Wallpaper"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDynamic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(chipRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { pickImageForPalette.launch("image/*") }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = loc("Из фото", "From image"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }

        // Swatches extracted from system wallpaper or user's chosen wallpaper image
        if (allWallpaperSwatches.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = loc("Палитра:", "Palette:"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                allWallpaperSwatches.forEach { argb ->
                    val isSelected = config.accent == AccentPreset.CUSTOM && config.customAccentArgb == argb
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape
                            )
                            .clickable {
                                container.themeRepository.update {
                                    it.copy(accent = AccentPreset.CUSTOM, customAccentArgb = argb)
                                }
                            }
                    )
                }
            }
        } else if (config.accent == AccentPreset.DYNAMIC && !systemPaletteActive) {
            Text(
                text = loc(
                    isEn,
                    "Включите цветовую палитру в настройках обоев или выберите картинку через «Из фото».",
                    "Enable system Color Palette in wallpaper settings or pick colors with \"From image\"."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        paletteHint?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // 12 Curated Palette Swatches (6x2 grid)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentPreset.palettePresets.chunked(6).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowPresets.forEach { preset ->
                        val selected = config.accent == preset
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(preset.toColor())
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.22f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    container.themeRepository.update { it.copy(accent = preset) }
                                }
                        )
                    }
                }
            }
        }

        // Custom Color Toggle + HSV/HEX Picker
        val isCustom = config.accent == AccentPreset.CUSTOM
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(chipRadius))
                .background(
                    if (isCustom) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .clickable {
                    container.themeRepository.update { it.copy(accent = AccentPreset.CUSTOM) }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Colorize,
                    contentDescription = null,
                    tint = if (isCustom) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = loc("Свой цвет", "Custom color"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCustom) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(config.customAccentArgb))
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            )
        }

        if (isCustom) {
            // Rainbow Hue Strip + Sliders
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        )
                    )
            )
            LabeledSliderRow(
                label = loc("Оттенок", "Hue"),
                valueText = "${hue.toInt()}°",
                value = hue,
                range = 0f..360f,
                onValueChange = { applyHsv(it, sat, brightness) }
            )
            LabeledSliderRow(
                label = loc("Насыщенность", "Saturation"),
                valueText = "${(sat * 100).toInt()}%",
                value = sat,
                range = 0f..1f,
                onValueChange = { applyHsv(hue, it, brightness) }
            )
            LabeledSliderRow(
                label = loc("Яркость", "Brightness"),
                valueText = "${(brightness * 100).toInt()}%",
                value = brightness,
                range = 0.25f..1f,
                onValueChange = { applyHsv(hue, sat, it) }
            )

            // Direct HEX input (#RRGGBB)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "HEX:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    BasicTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().take(7)
                            hexInput = clean
                            val hex = clean.removePrefix("#")
                            if (hex.length == 6 && hex.all { it in '0'..'9' || it in 'A'..'F' }) {
                                val parsed = (0xFF000000L or hex.toLong(16))
                                container.themeRepository.update {
                                    it.copy(accent = AccentPreset.CUSTOM, customAccentArgb = parsed)
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomFontsSection(
    container: AppContainer,
    selectedCustomFile: String?,
    onSelectCustom: (String) -> Unit,
    onAlsoApplyOther: (String) -> Unit,
    alsoApplyLabel: String
) {
    val config = LocalThemeConfig.current
    val isEn = LocalIsEnglish.current
    val scope = rememberCoroutineScope()
    val importedFonts by container.customFontManager.fonts.collectAsState()
    val fontLoadVersion by container.customFontManager.fontLoadVersion.collectAsState()
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val fontPickerContract = remember { PersistableOpenDocument() }
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = fontPickerContract
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = container.customFontManager.importFont(uri)
                res.onSuccess { entry ->
                    onSelectCustom(entry.fileName)
                    statusMessage = loc(isEn, "Применён: ${entry.displayName}", "Applied: ${entry.displayName}")
                }.onFailure { err ->
                    statusMessage = err.message ?: loc(isEn, "Не удалось загрузить шрифт", "Failed to load font")
                }
            }
        }
    }

    AdaptiveSectionCard(title = loc("Свои шрифты", "Custom fonts")) {
        FilledTonalButton(
            onClick = { fontPickerLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(loc("Загрузить (.ttf / .otf)", "Import (.ttf / .otf)"))
        }

        statusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (importedFonts.isNotEmpty()) {
            val chipRadius = adaptiveChipCornerDp(config)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                importedFonts.forEach { entry ->
                    val selected = selectedCustomFile == entry.fileName
                    val family = remember(entry.fileName, fontLoadVersion) {
                        container.customFontManager.loadFontFamily(entry.fileName) ?: FontFamily.Default
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(chipRadius))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .clickable { onSelectCustom(entry.fileName) }
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                fontFamily = family,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Aa Bb 123 — ${entry.fileName}",
                                fontFamily = family,
                                fontSize = 12.sp,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            TextButton(
                                onClick = {
                                    onAlsoApplyOther(entry.fileName)
                                    statusMessage = loc(isEn, "Применено: $alsoApplyLabel", "Applied: $alsoApplyLabel")
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(loc("Везде", "All"), fontSize = 12.sp)
                            }
                        }
                        IconButton(
                            onClick = {
                                container.customFontManager.deleteFont(entry.fileName)
                                container.themeRepository.update { cur ->
                                    cur.copy(
                                        appCustomFontFile = if (cur.appCustomFontFile == entry.fileName) null else cur.appCustomFontFile,
                                        docCustomFontFile = if (cur.docCustomFontFile == entry.fileName) null else cur.docCustomFontFile
                                    )
                                }
                                statusMessage = loc(isEn, "Шрифт удалён", "Font removed")
                            }
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = loc("Удалить", "Delete"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
