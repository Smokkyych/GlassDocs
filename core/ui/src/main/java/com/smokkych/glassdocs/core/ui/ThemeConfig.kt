package com.smokkych.glassdocs.core.ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class AppLanguage(val labelRu: String, val labelEn: String) {
    SYSTEM("Авто", "System"),
    RU("Русский", "Русский"),
    EN("English", "English");

    fun label(en: Boolean): String = if (en) labelEn else labelRu

    fun isEnglish(): Boolean = when (this) {
        EN -> true
        RU -> false
        SYSTEM -> !Locale.getDefault().language.equals("ru", ignoreCase = true)
    }
}

object AppLocaleState {
    @Volatile
    var isEnglish: Boolean = !Locale.getDefault().language.equals("ru", ignoreCase = true)
}

val LocalIsEnglish = compositionLocalOf { false }

@Composable
fun loc(ru: String, en: String): String = if (LocalIsEnglish.current) en else ru

fun loc(en: Boolean, ru: String, enStr: String): String = if (en) enStr else ru

enum class UiStyle(val labelRu: String, val labelEn: String = labelRu) {
    LIQUID_GLASS("Liquid Glass", "Liquid Glass"),
    MATERIAL_3_EXPRESSIVE("Material 3", "Material 3"),
    FLUENT_2("Fluent 2", "Fluent 2"),
    AMOLED_MINIMAL("AMOLED", "AMOLED"),
    CLASSIC_LITE("Базовый", "Classic");

    fun label(en: Boolean): String = if (en) labelEn else labelRu

    /** Only Liquid Glass and Fluent 2 need live LayerBackdrop GPU capture. */
    val usesLiveBackdrop: Boolean
        get() = this == LIQUID_GLASS || this == FLUENT_2
}

enum class ThemeMode(val labelRu: String, val labelEn: String) {
    SYSTEM("Авто", "Auto"),
    LIGHT("Светлая", "Light"),
    DARK("Тёмная", "Dark");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class BlurQuality(val radiusScale: Float) {
    AUTO(1.0f),
    HIGH(1.25f),
    ECO(0.65f)
}

enum class GlassBackgroundStyle(val labelRu: String, val labelEn: String) {
    CLEAN("Чистый", "Clean"),
    GRAPHITE("Графит", "Graphite"),
    SUBTLE_ACCENT("Акцент", "Accent");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class LensStyle(val labelRu: String, val labelEn: String) {
    CRYSTAL("Хрустальная", "Crystal"),
    OUTLINE("Контурная", "Outline"),
    TINTED("Тонированная", "Tinted");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class LensSpring(val labelRu: String, val labelEn: String, val damping: Float, val stiffness: Float) {
    SOFT("Мягкая", "Soft", 0.78f, 300f),
    BALANCED("Стандарт", "Balanced", 0.68f, 430f),
    BOUNCY("Упругая", "Bouncy", 0.54f, 520f);

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class M3ExpressiveShape(val labelRu: String, val labelEn: String) {
    COOKIE("Куки", "Cookie"),
    CLOVER("Клевер", "Clover"),
    SQUIRCLE("Сквиркл", "Squircle"),
    SOFT_BURST("Звезда", "Star"),
    ARCH("Арка", "Arch"),
    PILL("Капсула", "Pill");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class FluentMaterial(val labelRu: String, val labelEn: String = labelRu) {
    MICA("Mica", "Mica"),
    ACRYLIC("Acrylic", "Acrylic");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class PageReadingMode(val labelRu: String, val labelEn: String) {
    ORIGINAL("Светлая", "Light"),
    SMART_DARK("Тёмная", "Dark"),
    SEPIA("Сепия", "Sepia");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class DocumentFont(val labelRu: String, val labelEn: String) {
    SYSTEM("Системный", "System"),
    SERIF("Книжный", "Serif"),
    SANS_CONDENSED("Компактный", "Condensed"),
    SANS_LIGHT("Тонкий", "Light"),
    MONOSPACE("Моноширинный", "Monospace"),
    CASUAL("Мягкий", "Casual");

    fun label(en: Boolean): String = if (en) labelEn else labelRu

    private val cachedFamily: FontFamily by lazy(LazyThreadSafetyMode.PUBLICATION) {
        when (this) {
            SYSTEM -> FontFamily.Default
            SERIF -> FontFamily.Serif
            SANS_CONDENSED -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
            SANS_LIGHT -> FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))
            MONOSPACE -> FontFamily.Monospace
            CASUAL -> FontFamily(Typeface.create("casual", Typeface.NORMAL))
        }
    }

    fun toFontFamily(): FontFamily = cachedFamily
}

enum class HeaderBoldness(val labelRu: String, val labelEn: String, val weight: FontWeight) {
    MEDIUM("Обычный", "Regular", FontWeight.SemiBold),
    BOLD("Жирный", "Bold", FontWeight.Bold),
    EXTRA_BOLD("Крупный", "Heavy", FontWeight.ExtraBold);

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class NavTransitionStyle(val labelRu: String, val labelEn: String) {
    FADE_SCALE("Плавный", "Smooth"),
    SLIDE("Сдвиг", "Slide"),
    SPRING("Пружина", "Spring"),
    NONE("Выкл", "Off");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class UiDensity(val labelRu: String, val labelEn: String, val rowVerticalDp: Int, val listSpacingDp: Int) {
    COMPACT("Компактно", "Compact", 8, 8),
    STANDARD("Стандарт", "Standard", 12, 12),
    COMFORTABLE("Просторно", "Spacious", 16, 16);

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class FileBadgeShape(val labelRu: String, val labelEn: String) {
    AUTO("По стилю", "Auto"),
    CIRCLE("Круглые", "Circle"),
    ROUNDED("Скруглённые", "Rounded"),
    SQUARE("Квадратные", "Square"),
    SQUIRCLE("Сквиркл", "Squircle");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class NavBarPosition(val labelRu: String, val labelEn: String) {
    BOTTOM_FLOATING("Снизу плавающая", "Floating bottom"),
    BOTTOM_DOCKED("Снизу полная", "Docked bottom"),
    TOP("Сверху", "Top");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class FabPosition(val labelRu: String, val labelEn: String) {
    RIGHT_INLINE("Справа", "Right"),
    LEFT_INLINE("Слева", "Left"),
    ABOVE_RIGHT("Над панелью", "Above bar"),
    IN_HEADER("В шапке", "In header");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class NavLabelMode(val labelRu: String, val labelEn: String) {
    ALWAYS("Всегда", "Always"),
    SELECTED_ONLY("Активная", "Active"),
    ICONS_ONLY("Иконки", "Icons");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class AccentPreset(val colorHex: Long, val labelRu: String, val labelEn: String) {
    DYNAMIC(0xFF3B82F6, "Из обоев", "Wallpaper"),
    CUSTOM(0xFF3B82F6, "Свой цвет", "Custom"),
    OCEAN_BLUE(0xFF3B82F6, "Океан", "Ocean"),
    SKY(0xFF0EA5E9, "Небо", "Sky"),
    TEAL(0xFF14B8A6, "Бирюза", "Teal"),
    EMERALD(0xFF10B981, "Изумруд", "Emerald"),
    LIME(0xFF84CC16, "Лайм", "Lime"),
    AMBER(0xFFF59E0B, "Янтарь", "Amber"),
    TANGERINE(0xFFF97316, "Мандарин", "Tangerine"),
    ROSE(0xFFF43F5E, "Коралл", "Rose"),
    CRIMSON(0xFFEF4444, "Рубин", "Crimson"),
    INDIGO(0xFF6366F1, "Индиго", "Indigo"),
    NEON_VIOLET(0xFF8B5CF6, "Лаванда", "Violet"),
    SLATE(0xFF64748B, "Графит", "Slate");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
    fun toColor(): Color = Color(colorHex)

    companion object {
        val palettePresets: List<AccentPreset> = entries.filter { it != DYNAMIC && it != CUSTOM }
    }
}

enum class AppStylePreset(
    val titleRu: String,
    val titleEn: String,
    val subtitleRu: String,
    val subtitleEn: String,
    val previewBg: Long,
    val previewAccent: Long
) {
    APPLE_GLASS("Liquid Glass", "Liquid Glass", "Чистое стекло и линза", "Clear glass & lens", 0xFF12151B, 0xFF3B82F6),
    FROSTED_ICE("Матовый лёд", "Frosted Ice", "Плотное стекло", "Frosted blur", 0xFF1C2330, 0xFF38BDF8),
    PIXEL_EXPRESSIVE("Material 3", "Material 3", "Фигуры и тональные блоки", "Expressive shapes & tones", 0xFF1A1C22, 0xFF8AB4F8),
    WINDOWS_FLUENT("Fluent 2", "Fluent 2", "Акрил и строгие углы", "Acrylic & crisp corners", 0xFF202020, 0xFF0078D4),
    PURE_AMOLED("AMOLED", "AMOLED", "Чистый чёрный", "Pure black minimal", 0xFF000000, 0xFFE5E7EB),
    WARM_PAPER("Тёплая бумага", "Warm Paper", "Светлый фон и сепия", "Light tone & sepia", 0xFFF4EFE6, 0xFFD97706),
    CLASSIC_LITE("Базовый", "Classic", "Без стекла и эффектов", "Flat & lightweight", 0xFF1E2229, 0xFF2563EB);

    fun title(en: Boolean): String = if (en) titleEn else titleRu
    fun subtitle(en: Boolean): String = if (en) subtitleEn else subtitleRu
}

data class AppThemeConfig(
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val style: UiStyle = UiStyle.LIQUID_GLASS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentPreset = AccentPreset.DYNAMIC,
    val customAccentArgb: Long = 0xFF3B82F6,
    val extractedWallpaperSwatches: List<Long> = emptyList(),
    val amoledPureBlack: Boolean = false,
    // App-wide Typography
    val appFont: DocumentFont = DocumentFont.SYSTEM,
    val appCustomFontFile: String? = null,
    val appFontScale: Float = 1.0f,
    val headerBoldness: HeaderBoldness = HeaderBoldness.BOLD,
    // Animations & Physics
    val navTransitionStyle: NavTransitionStyle = NavTransitionStyle.FADE_SCALE,
    val animationSpeed: Float = 1.0f,
    val microAnimations: Boolean = true,
    // Geometry: separate corners, file badges & density
    val cornerRadiusDp: Int = 22,
    val chipCornerDp: Int = 20,
    val barCornerDp: Int = 32,
    val uiDensity: UiDensity = UiDensity.STANDARD,
    val fileBadgeShape: FileBadgeShape = FileBadgeShape.AUTO,
    val fileBadgeSizeDp: Int = 42,
    val fileListSeparated: Boolean = false,
    // Panel positions & navigation behavior
    val navBarPosition: NavBarPosition = NavBarPosition.BOTTOM_FLOATING,
    val fabPosition: FabPosition = FabPosition.RIGHT_INLINE,
    val navLabelMode: NavLabelMode = NavLabelMode.SELECTED_ONLY,
    val navBarHeightDp: Int = 64,
    val viewerOneHandMode: Boolean = false,
    val viewerStartImmersive: Boolean = false,
    // Detailed Liquid Glass controls
    val blurQuality: BlurQuality = BlurQuality.AUTO,
    val glassBlurRadiusDp: Float = 7f,
    val glassTintAlpha: Float = 0.18f,
    val glassRefractionDp: Float = 14f,
    val glassChromaticAberrationDp: Float = 1.8f,
    val glassRimStrength: Float = 0.88f,
    val glassSaturation: Float = 1.18f,
    val glassBackgroundStyle: GlassBackgroundStyle = GlassBackgroundStyle.CLEAN,
    // Draggable Lens ("перетаскиватель") settings for LiquidBottomBar
    val lensStyle: LensStyle = LensStyle.CRYSTAL,
    val lensOpacity: Float = 0.86f,
    val lensDragScale: Float = 1.28f,
    val lensSpring: LensSpring = LensSpring.BALANCED,
    val lensHaptics: Boolean = true,
    // Material 3 Expressive settings
    val m3Shape: M3ExpressiveShape = M3ExpressiveShape.COOKIE,
    val m3SegmentedGroups: Boolean = true,
    val m3TonalContrast: Float = 0.65f,
    val m3ExpressiveFab: Boolean = true,
    // Fluent 2 (Windows 11) settings
    val fluentMaterial: FluentMaterial = FluentMaterial.ACRYLIC,
    val fluentNoiseIntensity: Float = 0.35f,
    val fluentCornerDp: Int = 8,
    val fluentAccentBar: Boolean = true,
    // Default document reading & typography settings
    val pageMode: PageReadingMode = PageReadingMode.ORIGINAL,
    val defaultDocFont: DocumentFont = DocumentFont.SYSTEM,
    val docCustomFontFile: String? = null,
    val defaultDocFontSizeSp: Int = 16,
    val defaultDocLineHeight: Float = 1.48f,
    val defaultDocMarginDp: Int = 16,
    val codeUseMonospace: Boolean = true,
    val codeWrapLines: Boolean = false
) {
    fun activeAppFontLabel(en: Boolean = AppLocaleState.isEnglish): String =
        appCustomFontFile?.substringBeforeLast('.')?.replace('_', ' ') ?: appFont.label(en)

    fun activeDocFontLabel(en: Boolean = AppLocaleState.isEnglish): String =
        docCustomFontFile?.substringBeforeLast('.')?.replace('_', ' ') ?: defaultDocFont.label(en)
}

class ThemeRepository(context: Context) {
    private val appContext = context.applicationContext
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val prefs: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences("glassdocs_theme", Context.MODE_PRIVATE)
    }

    private val _config = MutableStateFlow(AppThemeConfig())
    val config: StateFlow<AppThemeConfig> = _config.asStateFlow()

    private val stateLock = Any()
    private var isLoaded = false
    private val pendingUpdates = mutableListOf<(AppThemeConfig) -> AppThemeConfig>()

    init {
        ioScope.launch {
            val loaded = load()
            var toSave: AppThemeConfig? = null
            synchronized(stateLock) {
                var merged = loaded
                if (pendingUpdates.isNotEmpty()) {
                    for (transform in pendingUpdates) {
                        merged = transform(merged)
                    }
                    pendingUpdates.clear()
                    toSave = merged
                }
                isLoaded = true
                _config.value = merged
                AppLocaleState.isEnglish = merged.appLanguage.isEnglish()
            }
            toSave?.let { save(it) }
        }
    }

    fun update(transform: (AppThemeConfig) -> AppThemeConfig) {
        val shouldPersist: Boolean = synchronized(stateLock) {
            if (!isLoaded) {
                pendingUpdates.add(transform)
                _config.update(transform)
                AppLocaleState.isEnglish = _config.value.appLanguage.isEnglish()
                false
            } else {
                var snapshot = _config.value
                _config.update { current ->
                    transform(current).also { snapshot = it }
                }
                AppLocaleState.isEnglish = snapshot.appLanguage.isEnglish()
                true
            }
        }
        if (shouldPersist) {
            // ioScope is single-threaded (limitedParallelism(1)); reading latest config under stateLock
            // guarantees out-of-order concurrent updates can never overwrite newer preferences on disk.
            ioScope.launch {
                val latest = synchronized(stateLock) { _config.value }
                save(latest)
            }
        }
    }

    fun applyPreset(preset: AppStylePreset) {
        when (preset) {
            AppStylePreset.APPLE_GLASS -> update {
                it.copy(
                    style = UiStyle.LIQUID_GLASS,
                    themeMode = ThemeMode.SYSTEM,
                    accent = AccentPreset.DYNAMIC,
                    amoledPureBlack = false,
                    navTransitionStyle = NavTransitionStyle.FADE_SCALE,
                    animationSpeed = 1.0f,
                    microAnimations = true,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_FLOATING,
                    cornerRadiusDp = 24,
                    chipCornerDp = 24,
                    barCornerDp = 32,
                    fileBadgeShape = FileBadgeShape.AUTO,
                    fileBadgeSizeDp = 42,
                    fileListSeparated = false,
                    glassBlurRadiusDp = 7f,
                    glassTintAlpha = 0.18f,
                    glassRefractionDp = 14f,
                    glassChromaticAberrationDp = 1.8f,
                    glassRimStrength = 0.90f,
                    glassSaturation = 1.20f,
                    glassBackgroundStyle = GlassBackgroundStyle.GRAPHITE,
                    lensStyle = LensStyle.CRYSTAL,
                    lensOpacity = 0.88f,
                    lensDragScale = 1.28f,
                    lensSpring = LensSpring.BALANCED
                )
            }

            AppStylePreset.FROSTED_ICE -> update {
                it.copy(
                    style = UiStyle.LIQUID_GLASS,
                    themeMode = ThemeMode.DARK,
                    accent = AccentPreset.SKY,
                    amoledPureBlack = false,
                    navTransitionStyle = NavTransitionStyle.FADE_SCALE,
                    animationSpeed = 1.0f,
                    microAnimations = true,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_FLOATING,
                    cornerRadiusDp = 24,
                    chipCornerDp = 24,
                    barCornerDp = 32,
                    fileBadgeShape = FileBadgeShape.CIRCLE,
                    fileBadgeSizeDp = 42,
                    fileListSeparated = true,
                    glassBlurRadiusDp = 30f,
                    glassTintAlpha = 0.36f,
                    glassRefractionDp = 8f,
                    glassChromaticAberrationDp = 0.8f,
                    glassRimStrength = 0.95f,
                    glassSaturation = 1.14f,
                    glassBackgroundStyle = GlassBackgroundStyle.SUBTLE_ACCENT,
                    lensStyle = LensStyle.OUTLINE,
                    lensOpacity = 0.86f,
                    lensDragScale = 1.08f,
                    lensSpring = LensSpring.SOFT
                )
            }

            AppStylePreset.PIXEL_EXPRESSIVE -> update {
                it.copy(
                    style = UiStyle.MATERIAL_3_EXPRESSIVE,
                    themeMode = ThemeMode.SYSTEM,
                    accent = AccentPreset.DYNAMIC,
                    amoledPureBlack = false,
                    navTransitionStyle = NavTransitionStyle.SPRING,
                    animationSpeed = 1.0f,
                    microAnimations = true,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_FLOATING,
                    cornerRadiusDp = 26,
                    chipCornerDp = 24,
                    barCornerDp = 32,
                    fileBadgeShape = FileBadgeShape.AUTO,
                    fileBadgeSizeDp = 44,
                    fileListSeparated = false,
                    m3Shape = M3ExpressiveShape.COOKIE,
                    m3SegmentedGroups = true,
                    m3TonalContrast = 0.78f,
                    m3ExpressiveFab = true
                )
            }

            AppStylePreset.WINDOWS_FLUENT -> update {
                it.copy(
                    style = UiStyle.FLUENT_2,
                    themeMode = ThemeMode.SYSTEM,
                    accent = AccentPreset.OCEAN_BLUE,
                    amoledPureBlack = false,
                    navTransitionStyle = NavTransitionStyle.SLIDE,
                    animationSpeed = 1.1f,
                    microAnimations = true,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_DOCKED,
                    cornerRadiusDp = 8,
                    chipCornerDp = 6,
                    barCornerDp = 8,
                    fileBadgeShape = FileBadgeShape.SQUARE,
                    fileBadgeSizeDp = 40,
                    fileListSeparated = true,
                    fluentMaterial = FluentMaterial.ACRYLIC,
                    fluentNoiseIntensity = 0.38f,
                    fluentCornerDp = 8,
                    fluentAccentBar = true
                )
            }

            AppStylePreset.PURE_AMOLED -> update {
                it.copy(
                    style = UiStyle.AMOLED_MINIMAL,
                    themeMode = ThemeMode.DARK,
                    accent = AccentPreset.DYNAMIC,
                    amoledPureBlack = true,
                    navTransitionStyle = NavTransitionStyle.FADE_SCALE,
                    animationSpeed = 1.0f,
                    microAnimations = true,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_FLOATING,
                    cornerRadiusDp = 16,
                    chipCornerDp = 16,
                    barCornerDp = 24,
                    fileBadgeShape = FileBadgeShape.AUTO,
                    fileBadgeSizeDp = 40,
                    fileListSeparated = false
                )
            }

            AppStylePreset.WARM_PAPER -> update {
                it.copy(
                    style = UiStyle.MATERIAL_3_EXPRESSIVE,
                    themeMode = ThemeMode.LIGHT,
                    accent = AccentPreset.AMBER,
                    amoledPureBlack = false,
                    navTransitionStyle = NavTransitionStyle.FADE_SCALE,
                    animationSpeed = 1.0f,
                    microAnimations = true,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_FLOATING,
                    cornerRadiusDp = 22,
                    chipCornerDp = 20,
                    barCornerDp = 28,
                    fileBadgeShape = FileBadgeShape.SQUIRCLE,
                    fileBadgeSizeDp = 42,
                    fileListSeparated = false,
                    m3Shape = M3ExpressiveShape.SQUIRCLE,
                    m3SegmentedGroups = true,
                    m3TonalContrast = 0.65f,
                    m3ExpressiveFab = true,
                    pageMode = PageReadingMode.SEPIA,
                    defaultDocFont = DocumentFont.SERIF,
                    docCustomFontFile = null,
                    defaultDocFontSizeSp = 17,
                    defaultDocLineHeight = 1.56f
                )
            }

            AppStylePreset.CLASSIC_LITE -> update {
                it.copy(
                    style = UiStyle.CLASSIC_LITE,
                    themeMode = ThemeMode.SYSTEM,
                    accent = AccentPreset.OCEAN_BLUE,
                    amoledPureBlack = false,
                    navTransitionStyle = NavTransitionStyle.NONE,
                    animationSpeed = 1.0f,
                    microAnimations = false,
                    uiDensity = UiDensity.STANDARD,
                    navBarPosition = NavBarPosition.BOTTOM_DOCKED,
                    cornerRadiusDp = 12,
                    chipCornerDp = 10,
                    barCornerDp = 0,
                    fileBadgeShape = FileBadgeShape.ROUNDED,
                    fileBadgeSizeDp = 40,
                    fileListSeparated = false,
                    blurQuality = BlurQuality.ECO,
                    lensHaptics = false
                )
            }
        }
    }

    fun resetTypographyAndMotion() {
        val d = AppThemeConfig()
        update {
            it.copy(
                appFont = d.appFont,
                appCustomFontFile = null,
                appFontScale = d.appFontScale,
                headerBoldness = d.headerBoldness,
                navTransitionStyle = d.navTransitionStyle,
                animationSpeed = d.animationSpeed,
                microAnimations = d.microAnimations
            )
        }
    }

    fun resetGeometryAndPanels() {
        val d = AppThemeConfig()
        update {
            it.copy(
                cornerRadiusDp = d.cornerRadiusDp,
                chipCornerDp = d.chipCornerDp,
                barCornerDp = d.barCornerDp,
                uiDensity = d.uiDensity,
                fileBadgeShape = d.fileBadgeShape,
                fileBadgeSizeDp = d.fileBadgeSizeDp,
                fileListSeparated = d.fileListSeparated,
                navBarPosition = d.navBarPosition,
                fabPosition = d.fabPosition,
                navLabelMode = d.navLabelMode,
                navBarHeightDp = d.navBarHeightDp,
                viewerOneHandMode = d.viewerOneHandMode,
                viewerStartImmersive = d.viewerStartImmersive
            )
        }
    }

    fun resetLiquidGlassDefaults() {
        val d = AppThemeConfig()
        update {
            it.copy(
                blurQuality = d.blurQuality,
                glassBlurRadiusDp = d.glassBlurRadiusDp,
                glassTintAlpha = d.glassTintAlpha,
                glassRefractionDp = d.glassRefractionDp,
                glassChromaticAberrationDp = d.glassChromaticAberrationDp,
                glassRimStrength = d.glassRimStrength,
                glassSaturation = d.glassSaturation,
                glassBackgroundStyle = d.glassBackgroundStyle,
                lensStyle = d.lensStyle,
                lensOpacity = d.lensOpacity,
                lensDragScale = d.lensDragScale,
                lensSpring = d.lensSpring,
                lensHaptics = d.lensHaptics
            )
        }
    }

    fun resetM3Defaults() {
        val d = AppThemeConfig()
        update {
            it.copy(
                m3Shape = d.m3Shape,
                m3SegmentedGroups = d.m3SegmentedGroups,
                m3TonalContrast = d.m3TonalContrast,
                m3ExpressiveFab = d.m3ExpressiveFab
            )
        }
    }

    fun resetFluentDefaults() {
        val d = AppThemeConfig()
        update {
            it.copy(
                fluentMaterial = d.fluentMaterial,
                fluentNoiseIntensity = d.fluentNoiseIntensity,
                fluentCornerDp = d.fluentCornerDp,
                fluentAccentBar = d.fluentAccentBar
            )
        }
    }

    fun resetDocumentDefaults() {
        val d = AppThemeConfig()
        update {
            it.copy(
                pageMode = d.pageMode,
                defaultDocFont = d.defaultDocFont,
                docCustomFontFile = null,
                defaultDocFontSizeSp = d.defaultDocFontSizeSp,
                defaultDocLineHeight = d.defaultDocLineHeight,
                defaultDocMarginDp = d.defaultDocMarginDp,
                codeUseMonospace = d.codeUseMonospace,
                codeWrapLines = d.codeWrapLines
            )
        }
    }

    private fun load(): AppThemeConfig {
        val tuningVersion = prefs.getInt("liquid_glass_tuning_v", 0)
        val upgradeOptics = tuningVersion < 2
        val loaded = AppThemeConfig(
            appLanguage = enumPref("app_language", AppLanguage.SYSTEM),
            style = enumPref("style", UiStyle.LIQUID_GLASS),
            themeMode = enumPref("theme_mode", ThemeMode.SYSTEM),
            accent = enumPref("accent", AccentPreset.DYNAMIC),
            customAccentArgb = prefs.getLong("custom_accent_argb", 0xFF3B82F6),
            extractedWallpaperSwatches = prefs.getString("extracted_swatches_csv", "")
                ?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?: emptyList(),
            amoledPureBlack = prefs.getBoolean("amoled_pure_black", false),
            appFont = enumPref("app_font", DocumentFont.SYSTEM),
            appCustomFontFile = prefs.getString("app_custom_font_file", null),
            appFontScale = prefs.getFloat("app_font_scale", 1.0f).coerceIn(0.85f, 1.25f),
            headerBoldness = enumPref("header_boldness", HeaderBoldness.BOLD),
            navTransitionStyle = enumPref("nav_transition", NavTransitionStyle.FADE_SCALE),
            animationSpeed = prefs.getFloat("anim_speed", 1.0f).coerceIn(0.5f, 2.0f),
            microAnimations = prefs.getBoolean("micro_anims", true),
            cornerRadiusDp = prefs.getInt("corner_radius_dp", 22).coerceIn(0, 32),
            chipCornerDp = prefs.getInt("chip_corner_dp", 20).coerceIn(0, 28),
            barCornerDp = prefs.getInt("bar_corner_dp", 32).coerceIn(0, 36),
            uiDensity = enumPref("ui_density", UiDensity.STANDARD),
            fileBadgeShape = enumPref("file_badge_shape", FileBadgeShape.AUTO),
            fileBadgeSizeDp = prefs.getInt("file_badge_size_dp", 42).coerceIn(30, 58),
            fileListSeparated = prefs.getBoolean("file_list_separated", false),
            navBarPosition = enumPref("nav_bar_pos", NavBarPosition.BOTTOM_FLOATING),
            fabPosition = enumPref("fab_pos", FabPosition.RIGHT_INLINE),
            navLabelMode = enumPref("nav_label_mode", NavLabelMode.SELECTED_ONLY),
            navBarHeightDp = prefs.getInt("nav_bar_height_dp", 64).coerceIn(52, 74),
            viewerOneHandMode = prefs.getBoolean("viewer_one_hand", false),
            viewerStartImmersive = prefs.getBoolean("viewer_start_immersive", false),
            blurQuality = enumPref("blur_quality", BlurQuality.AUTO),
            glassBlurRadiusDp = if (upgradeOptics) 7f else prefs.getFloat("glass_blur_dp", 7f).coerceIn(0f, 36f),
            glassTintAlpha = if (upgradeOptics) 0.18f else prefs.getFloat("glass_tint_alpha", 0.18f).coerceIn(0.04f, 0.72f),
            glassRefractionDp = if (upgradeOptics) 14f else prefs.getFloat("glass_refraction_dp", 14f).coerceIn(0f, 24f),
            glassChromaticAberrationDp = if (upgradeOptics) 1.8f else prefs.getFloat("glass_ca_dp", 1.8f).coerceIn(0f, 5f),
            glassRimStrength = if (upgradeOptics) 0.88f else prefs.getFloat("glass_rim_strength", 0.88f).coerceIn(0f, 1.4f),
            glassSaturation = prefs.getFloat("glass_saturation", 1.18f).coerceIn(0.8f, 1.6f),
            glassBackgroundStyle = enumPref("glass_bg_style", GlassBackgroundStyle.CLEAN),
            lensStyle = enumPref("lens_style", LensStyle.CRYSTAL),
            lensOpacity = if (upgradeOptics) 0.86f else prefs.getFloat("lens_opacity", 0.86f).coerceIn(0.2f, 1.0f),
            lensDragScale = if (upgradeOptics) 1.28f else prefs.getFloat("lens_drag_scale", 1.28f).coerceIn(1.0f, 1.42f),
            lensSpring = enumPref("lens_spring", LensSpring.BALANCED),
            lensHaptics = prefs.getBoolean("lens_haptics", true),
            m3Shape = enumPref("m3_shape", M3ExpressiveShape.COOKIE),
            m3SegmentedGroups = prefs.getBoolean("m3_segmented", true),
            m3TonalContrast = prefs.getFloat("m3_tonal_contrast", 0.65f).coerceIn(0.2f, 1.0f),
            m3ExpressiveFab = prefs.getBoolean("m3_expressive_fab", true),
            fluentMaterial = enumPref("fluent_material", FluentMaterial.ACRYLIC),
            fluentNoiseIntensity = prefs.getFloat("fluent_noise", 0.35f).coerceIn(0f, 1.0f),
            fluentCornerDp = prefs.getInt("fluent_corner_dp", 8).coerceIn(4, 14),
            fluentAccentBar = prefs.getBoolean("fluent_accent_bar", true),
            pageMode = enumPref("page_mode", PageReadingMode.ORIGINAL),
            defaultDocFont = enumPref("doc_font", DocumentFont.SYSTEM),
            docCustomFontFile = prefs.getString("doc_custom_font_file", null),
            defaultDocFontSizeSp = prefs.getInt("doc_font_size_sp", 16).coerceIn(12, 28),
            defaultDocLineHeight = prefs.getFloat("doc_line_height", 1.48f).coerceIn(1.15f, 2.0f),
            defaultDocMarginDp = prefs.getInt("doc_margin_dp", 16).coerceIn(8, 28),
            codeUseMonospace = prefs.getBoolean("code_use_mono", true),
            codeWrapLines = prefs.getBoolean("code_wrap_lines", false)
        )
        if (upgradeOptics) {
            save(loaded)
        }
        return loaded
    }

    private inline fun <reified T : Enum<T>> enumPref(key: String, default: T): T =
        runCatching { enumValueOf<T>(prefs.getString(key, default.name)!!) }.getOrDefault(default)

    private fun save(c: AppThemeConfig) {
        prefs.edit {
            putInt("liquid_glass_tuning_v", 2)
            putString("app_language", c.appLanguage.name)
            putString("style", c.style.name)
            putString("theme_mode", c.themeMode.name)
            putString("accent", c.accent.name)
            putLong("custom_accent_argb", c.customAccentArgb)
            putString("extracted_swatches_csv", c.extractedWallpaperSwatches.joinToString(","))
            putBoolean("amoled_pure_black", c.amoledPureBlack)
            putString("app_font", c.appFont.name)
            putString("app_custom_font_file", c.appCustomFontFile)
            putFloat("app_font_scale", c.appFontScale)
            putString("header_boldness", c.headerBoldness.name)
            putString("nav_transition", c.navTransitionStyle.name)
            putFloat("anim_speed", c.animationSpeed)
            putBoolean("micro_anims", c.microAnimations)
            putInt("corner_radius_dp", c.cornerRadiusDp)
            putInt("chip_corner_dp", c.chipCornerDp)
            putInt("bar_corner_dp", c.barCornerDp)
            putString("ui_density", c.uiDensity.name)
            putString("file_badge_shape", c.fileBadgeShape.name)
            putInt("file_badge_size_dp", c.fileBadgeSizeDp)
            putBoolean("file_list_separated", c.fileListSeparated)
            putString("nav_bar_pos", c.navBarPosition.name)
            putString("fab_pos", c.fabPosition.name)
            putString("nav_label_mode", c.navLabelMode.name)
            putInt("nav_bar_height_dp", c.navBarHeightDp)
            putBoolean("viewer_one_hand", c.viewerOneHandMode)
            putBoolean("viewer_start_immersive", c.viewerStartImmersive)
            putString("blur_quality", c.blurQuality.name)
            putFloat("glass_blur_dp", c.glassBlurRadiusDp)
            putFloat("glass_tint_alpha", c.glassTintAlpha)
            putFloat("glass_refraction_dp", c.glassRefractionDp)
            putFloat("glass_ca_dp", c.glassChromaticAberrationDp)
            putFloat("glass_rim_strength", c.glassRimStrength)
            putFloat("glass_saturation", c.glassSaturation)
            putString("glass_bg_style", c.glassBackgroundStyle.name)
            putString("lens_style", c.lensStyle.name)
            putFloat("lens_opacity", c.lensOpacity)
            putFloat("lens_drag_scale", c.lensDragScale)
            putString("lens_spring", c.lensSpring.name)
            putBoolean("lens_haptics", c.lensHaptics)
            putString("m3_shape", c.m3Shape.name)
            putBoolean("m3_segmented", c.m3SegmentedGroups)
            putFloat("m3_tonal_contrast", c.m3TonalContrast)
            putBoolean("m3_expressive_fab", c.m3ExpressiveFab)
            putString("fluent_material", c.fluentMaterial.name)
            putFloat("fluent_noise", c.fluentNoiseIntensity)
            putInt("fluent_corner_dp", c.fluentCornerDp)
            putBoolean("fluent_accent_bar", c.fluentAccentBar)
            putString("page_mode", c.pageMode.name)
            putString("doc_font", c.defaultDocFont.name)
            putString("doc_custom_font_file", c.docCustomFontFile)
            putInt("doc_font_size_sp", c.defaultDocFontSizeSp)
            putFloat("doc_line_height", c.defaultDocLineHeight)
            putInt("doc_margin_dp", c.defaultDocMarginDp)
            putBoolean("code_use_mono", c.codeUseMonospace)
            putBoolean("code_wrap_lines", c.codeWrapLines)
        }
    }
}
