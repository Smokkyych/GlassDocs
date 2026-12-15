package com.smokkych.glassdocs

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.annotation.DrawableRes

enum class AppIconCategory(val labelRu: String) {
    GLASS("Стекло и прозрачные"),
    MONOCHROME("Монохромные"),
    COLLECTION("Авторская коллекция")
}

enum class AppIconOption(
    val aliasSimpleName: String,
    val titleRu: String,
    val subtitleRu: String,
    val category: AppIconCategory,
    @DrawableRes val mipmapRes: Int,
    val enabledByDefault: Boolean = false,
    val isTranslucent: Boolean = false
) {
    DEFAULT(
        aliasSimpleName = "LauncherIconDefault",
        titleRu = "Liquid Glass",
        subtitleRu = "Классическая",
        category = AppIconCategory.GLASS,
        mipmapRes = R.mipmap.ic_launcher,
        enabledByDefault = true
    ),
    CLEAR(
        aliasSimpleName = "LauncherIconClear",
        titleRu = "Прозрачная",
        subtitleRu = "Чистое стекло",
        category = AppIconCategory.GLASS,
        mipmapRes = R.drawable.ic_launcher_clear_icon,
        isTranslucent = true
    ),
    FROSTED(
        aliasSimpleName = "LauncherIconFrosted",
        titleRu = "Матовое стекло",
        subtitleRu = "Светлый лёд",
        category = AppIconCategory.GLASS,
        mipmapRes = R.drawable.ic_launcher_frosted_icon,
        isTranslucent = true
    ),
    SMOKED(
        aliasSimpleName = "LauncherIconSmoked",
        titleRu = "Тёмное стекло",
        subtitleRu = "Дымчатое",
        category = AppIconCategory.GLASS,
        mipmapRes = R.drawable.ic_launcher_smoked_icon,
        isTranslucent = true
    ),
    MONO_DARK(
        aliasSimpleName = "LauncherIconMonoDark",
        titleRu = "AMOLED Чёрная",
        subtitleRu = "Чистый чёрный",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_dark
    ),
    MONO_LIGHT(
        aliasSimpleName = "LauncherIconMonoLight",
        titleRu = "Белая",
        subtitleRu = "Минимализм",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_light
    ),
    MONO_OUTLINE(
        aliasSimpleName = "LauncherIconMonoOutline",
        titleRu = "Контур",
        subtitleRu = "AMOLED линии",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_outline
    ),
    MONO_TITANIUM(
        aliasSimpleName = "LauncherIconMonoTitanium",
        titleRu = "Титан",
        subtitleRu = "Графит и серебро",
        category = AppIconCategory.MONOCHROME,
        mipmapRes = R.mipmap.ic_launcher_mono_titanium
    ),
    PRISM(
        aliasSimpleName = "LauncherIconPrism",
        titleRu = "Кристалл 3D",
        subtitleRu = "Призма и блики",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_prism
    ),
    AURORA(
        aliasSimpleName = "LauncherIconAurora",
        titleRu = "Аврора",
        subtitleRu = "Изумрудное стекло",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_aurora
    ),
    NEON(
        aliasSimpleName = "LauncherIconNeon",
        titleRu = "Неон",
        subtitleRu = "Кибер-контур",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_neon
    ),
    GOLD(
        aliasSimpleName = "LauncherIconGold",
        titleRu = "Золото",
        subtitleRu = "Шампань и обсидиан",
        category = AppIconCategory.COLLECTION,
        mipmapRes = R.mipmap.ic_launcher_gold
    );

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
