package com.smokkych.glassdocs.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiModelsTest {

    @Test
    fun uiStyle_usesLiveBackdrop_onlyForLiquidGlassAndFluent2() {
        assertTrue(UiStyle.LIQUID_GLASS.usesLiveBackdrop)
        assertTrue(UiStyle.FLUENT_2.usesLiveBackdrop)
        assertFalse(UiStyle.MATERIAL_3_EXPRESSIVE.usesLiveBackdrop)
        assertFalse(UiStyle.AMOLED_MINIMAL.usesLiveBackdrop)
        assertFalse(UiStyle.CLASSIC_LITE.usesLiveBackdrop)
    }

    @Test
    fun adaptiveModalHostState_handlesStackedModalsWithoutCollision() {
        val host = AdaptiveModalHostState()
        assertFalse(host.isShowing)

        var dismissedA = 0
        var dismissedB = 0
        val tokenA = Any()
        val tokenB = Any()

        host.show(tokenA, onDismissRequest = { dismissedA++ }) { }
        assertTrue(host.isShowing)

        host.show(tokenB, onDismissRequest = { dismissedB++ }) { }
        assertTrue(host.isShowing)

        // Dismiss targets topmost modal B
        host.dismiss()
        assertEquals(0, dismissedA)
        assertEquals(1, dismissedB)

        // Clearing B preserves A underneath
        host.clear(tokenB)
        assertTrue(host.isShowing)
        host.dismiss()
        assertEquals(1, dismissedA)

        // Clearing A empties the stack
        host.clear(tokenA)
        assertFalse(host.isShowing)
        host.clearLastRenderedIfIdle()
        assertEquals(null, host.lastRenderedContent)
    }

    @Test
    fun appThemeConfig_fontLabels_stripExtensionsAndUnderscores() {
        val cfg = AppThemeConfig(appCustomFontFile = "Inter_Medium.ttf", docCustomFontFile = null)
        assertEquals("Inter Medium", cfg.activeAppFontLabel(en = false))
        assertEquals("Inter Medium", cfg.activeAppFontLabel(en = true))
        assertEquals(DocumentFont.SYSTEM.labelRu, cfg.activeDocFontLabel(en = false))
        assertEquals(DocumentFont.SYSTEM.labelEn, cfg.activeDocFontLabel(en = true))
        assertEquals(NavLabelMode.SELECTED_ONLY, cfg.navLabelMode)
        assertFalse(cfg.codeWrapLines)
    }

    @Test
    fun appLanguage_resolvesRussianAndEnglishCorrectly() {
        assertFalse(AppLanguage.RU.isEnglish())
        assertTrue(AppLanguage.EN.isEnglish())
        assertEquals("Файлы", loc(en = false, ru = "Файлы", enStr = "Files"))
        assertEquals("Files", loc(en = true, ru = "Файлы", enStr = "Files"))
        assertEquals("Авто", AppLanguage.SYSTEM.label(en = false))
        assertEquals("System", AppLanguage.SYSTEM.label(en = true))
        assertEquals("Русский", AppLanguage.RU.label(en = true))
        assertEquals("Docked bottom", NavBarPosition.BOTTOM_DOCKED.label(en = true))
    }
}
