package com.smokkych.glassdocs

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.annotation.DrawableRes

enum class AppIconCategory(val labelRu: String, val labelEn: String) {
    GLASS("Стекло", "Glass"),
    MONOCHROME("Монохромные", "Monochrome"),
    COLLECTION("Коллекция", "Collection");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class AppIconOption(
    val aliasSimpleName: String,
    val titleRu: String,
    val titleEn: String,
    val subtitleRu: String,
    val subtitleEn: String,
    val category: AppIconCategory,
    @DrawableRes val mipmapRes: Int,
    val enabledByDefault: Boolean = false,
    val isTranslucent: Boolean = false
) {
    DEFAULT(
        aliasSimpleName = "LauncherIconDefault",
        titleRu = "Liquid Glass",
        titleEn = "Liquid Glass",
        subtitleRu = "Классическая",
        subtitleEn = "Classic",
        category = AppIconCategory.GLASS,
        mipmapRes = R.mipmap.ic_launcher,
        enabledByDefault = true
    ),
    CLEAR(
        aliasSimpleName = "LauncherIconClear",
        titleRu = "Прозрачная",
        titleEn = "Clear",
        subtitleRu = "Чистое стекло",
        subtitleEn = "Clear glass",
        category = AppIconCategory.GLASS,
        mipmapRes = R.drawable.ic_launcher_clear_icon,
        isTranslucent = true
    ),
    FROSTED(
        aliasSimpleName = "LauncherIconFrosted",
        titleRu = "Матовое стекло",
        titleEn = "Frosted",
        subtitleRu = "Светлый лёд",
        subtitleEn = "Light ice",
        category = AppIconCategory.GLASS,
        mipmapRes = R.drawable.ic_launcher_frosted_icon,
        isTranslucent = true
    ),
    SMOKED(
        aliasSimpleName = "LauncherIconSmoked",
        titleRu = "Тёмное стекло",
        titleEn = "Smoked",
        subtitleRu = "Дымчатое",
        subtitleEn = "Smoked glass",
        category = AppIconCategory.GLASS,
        mipmapRes = R.drawable.ic_launcher_smoked_icon,
        isTranslucent = true
    ),
    MONO_DARK(
        aliasSimpleName = "LauncherIconMonoDark",
        titleRu = "AMOLED Чёрная",
        titleEn = "AMOLED Black",
        subtitleRu = "Чистый чёрный",
        subtitleEn = "Pure black",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_dark
    ),
    MONO_LIGHT(
        aliasSimpleName = "LauncherIconMonoLight",
        titleRu = "Белая",
        titleEn = "White",
        subtitleRu = "Минимализм",
        subtitleEn = "Minimal",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_light
    ),
    MONO_OUTLINE(
        aliasSimpleName = "LauncherIconMonoOutline",
        titleRu = "Контур",
        titleEn = "Outline",
        subtitleRu = "Линии",
        subtitleEn = "Wireframe",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_outline
    ),
    MONO_TITANIUM(
        aliasSimpleName = "LauncherIconMonoTitanium",
        titleRu = "Титан",
        titleEn = "Titanium",
        subtitleRu = "Графит и серебро",
        subtitleEn = "Graphite & silver",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_titanium
    ),
    PRISM(
        aliasSimpleName = "LauncherIconPrism",
        titleRu = "Кристалл",
        titleEn = "Prism",
        subtitleRu = "Призма",
        subtitleEn = "3D prism",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_prism
    ),
    AURORA(
        aliasSimpleName = "LauncherIconAurora",
        titleRu = "Аврора",
        titleEn = "Aurora",
        subtitleRu = "Изумруд",
        subtitleEn = "Emerald glass",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_aurora
    ),
    NEON(
        aliasSimpleName = "LauncherIconNeon",
        titleRu = "Неон",
        titleEn = "Neon",
        subtitleRu = "Кибер-контур",
        subtitleEn = "Cyber glow",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_neon
    ),
    GOLD(
        aliasSimpleName = "LauncherIconGold",
        titleRu = "Золото",
        titleEn = "Gold",
        subtitleRu = "Шампань",
        subtitleEn = "Champagne",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_gold
    );

    fun title(en: Boolean): String = if (en) titleEn else titleRu
    fun subtitle(en: Boolean): String = if (en) subtitleEn else subtitleRu

    fun componentName(context: Context): ComponentName =
        ComponentName(context.packageName, "com.smokkych.glassdocs.$aliasSimpleName")
}

object AppIconManager {

    private val switchLock = Any()

    /**
     * Detects when Samsung Good Lock Theme Park / Galaxy Themes applies a global icon pack,
     * which overrides per-app activity-alias icons on One UI Launcher & Finder.
     */
    fun isSystemIconPackOverriding(context: Context): Boolean {
        return runCatching {
            val secPack = Settings.System.getString(
                context.contentResolver,
                "current_sec_appicon_theme_package"
            )
            !secPack.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun getActiveIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        // Prefer explicitly enabled alias first
        for (option in AppIconOption.entries) {
            if (pm.getComponentEnabledSetting(option.componentName(context)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            ) {
                return option
            }
        }
        return AppIconOption.entries.firstOrNull { isEffectivelyEnabled(pm, context, it) }
            ?: AppIconOption.DEFAULT
    }

    /**
     * Switches the launcher icon safely: enables the target alias FIRST so the app
     * always has a valid launcher entry, then disables any previously enabled aliases.
     * Returns true if a change was applied.
     */
    fun applyIcon(context: Context, target: AppIconOption): Boolean = synchronized(switchLock) {
        val pm = context.packageManager
        if (getActiveIcon(context) == target &&
            AppIconOption.entries.count { isEffectivelyEnabled(pm, context, it) } == 1
        ) {
            return@synchronized false
        }

        pm.setComponentEnabledSetting(
            target.componentName(context),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )

        for (option in AppIconOption.entries) {
            if (option != target && isEffectivelyEnabled(pm, context, option)) {
                pm.setComponentEnabledSetting(
                    option.componentName(context),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        true
    }

    private fun isEffectivelyEnabled(
        pm: PackageManager,
        context: Context,
        option: AppIconOption
    ): Boolean {
        return when (pm.getComponentEnabledSetting(option.componentName(context))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> option.enabledByDefault
        }
    }
}
