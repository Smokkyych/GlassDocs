package com.smokkych.glassdocs.core.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.provider.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max

/**
 * Extracts readable UI accent colors from:
 * 1) Android WallpaperManager.getWallpaperColors (home + lock, permission-free)
 * 2) Any user-selected wallpaper/photo URI (fast 96px hue-bucket quantization, zero dependencies)
 */
object WallpaperPalette {

    /**
     * Returns true when the OS actually has a Material You / One UI Color Palette active.
     * On Samsung One UI with Color Palette OFF, dynamicDarkColorScheme falls back to default blue.
     */
    fun isSystemColorPaletteActive(context: Context): Boolean {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, "theme_customization_overlay_packages")
        }.getOrNull()
        return !raw.isNullOrBlank() && raw != "{}" &&
            (raw.contains("system_palette", ignoreCase = true) ||
                raw.contains("theme_style", ignoreCase = true) ||
                raw.contains("color_source", ignoreCase = true) ||
                raw.contains("accent", ignoreCase = true))
    }

    /**
     * Reads primary/secondary/tertiary colors from WallpaperManager (home & lock) and tone-adapts
     * dark/muted wallpaper colors so they remain crisp, legible UI accents.
     */
    fun extractSystemWallpaperSwatches(context: Context, isDarkTheme: Boolean): List<Long> {
        val result = linkedSetOf<Long>()
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            listOf(WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK).forEach { flag ->
                val wc = wm.getWallpaperColors(flag) ?: return@forEach
                listOfNotNull(wc.primaryColor, wc.secondaryColor, wc.tertiaryColor).forEach { c ->
                    val argb = c.toArgb()
                    result.add(adaptForUiAccent(argb, isDarkTheme))
                }
            }
        }
        return result.take(4)
    }

    /**
     * Extracts up to 5 distinct harmonious UI accent colors from any wallpaper or photo URI.
     */
    suspend fun extractPaletteFromImage(
        context: Context,
        uri: Uri,
        isDarkTheme: Boolean
    ): List<Long> = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sample = (maxDim / 96).coerceAtLeast(1)

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@withContext emptyList()

            try {
                quantizeBitmapToAccents(bitmap.width, bitmap.height, IntArray(bitmap.width * bitmap.height).also {
                    bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                }, isDarkTheme)
            } finally {
                bitmap.recycle()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun quantizeBitmapToAccents(
        width: Int,
        height: Int,
        pixels: IntArray,
        isDarkTheme: Boolean
    ): List<Long> {
        if (pixels.isEmpty()) return emptyList()

        // 18 hue buckets (20 deg each) + 1 neutral bucket
        val bucketCount = 18
        val weights = FloatArray(bucketCount)
        val sumR = FloatArray(bucketCount)
        val sumG = FloatArray(bucketCount)
        val sumB = FloatArray(bucketCount)

        var neutralWeight = 0f
        var neutralR = 0f
        var neutralG = 0f
        var neutralB = 0f

        val hsv = FloatArray(3)
        val step = max(1, (width * height) / 4096)
        var i = 0
        while (i < pixels.size) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a >= 128) {
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                AndroidColor.RGBToHSV(r, g, b, hsv)
                val s = hsv[1]
                val v = hsv[2]

                if (s >= 0.14f && v >= 0.08f) {
                    // Favor rich chromatic wallpaper accents over dark shadows or blown-out whites
                    val lumBoost = 1f - abs(v - 0.55f) * 0.85f
                    val w = (0.35f + s * 1.8f) * lumBoost.coerceAtLeast(0.2f)
                    val idx = ((hsv[0] / 20f).toInt()).coerceIn(0, bucketCount - 1)
                    weights[idx] += w
                    sumR[idx] += r * w
                    sumG[idx] += g * w
                    sumB[idx] += b * w
                } else if (v in 0.15f..0.88f) {
                    neutralWeight += 1f
                    neutralR += r
                    neutralG += g
                    neutralB += b
                }
            }
            i += step
        }

        val candidates = (0 until bucketCount)
            .filter { weights[it] > 0f }
            .sortedByDescending { weights[it] }
            .map { idx ->
                val w = weights[idx]
                val argb = AndroidColor.rgb(
                    (sumR[idx] / w).toInt().coerceIn(0, 255),
                    (sumG[idx] / w).toInt().coerceIn(0, 255),
                    (sumB[idx] / w).toInt().coerceIn(0, 255)
                )
                idx to argb
            }

        val picked = mutableListOf<Long>()
        val pickedHues = mutableListOf<Float>()
        for ((_, argb) in candidates) {
            AndroidColor.colorToHSV(argb, hsv)
            val hue = hsv[0]
            val tooClose = pickedHues.any { existing ->
                val diff = abs(existing - hue)
                val circular = minOf(diff, 360f - diff)
                circular < 26f
            }
            if (!tooClose) {
                picked.add(adaptForUiAccent(argb, isDarkTheme))
                pickedHues.add(hue)
                if (picked.size >= 5) break
            }
        }

        if (picked.isEmpty() && neutralWeight > 0f) {
            val argb = AndroidColor.rgb(
                (neutralR / neutralWeight).toInt().coerceIn(0, 255),
                (neutralG / neutralWeight).toInt().coerceIn(0, 255),
                (neutralB / neutralWeight).toInt().coerceIn(0, 255)
            )
            picked.add(adaptForUiAccent(argb, isDarkTheme))
        }
        return picked
    }

    /**
     * Preserves the wallpaper's true hue while lifting dark/washed-out pixels into a vibrant,
     * accessible accent range for buttons, chips, and active indicators.
     */
    fun adaptForUiAccent(rawArgb: Int, isDarkTheme: Boolean): Long {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(rawArgb, hsv)
        val isChromatic = hsv[1] >= 0.12f
        if (isChromatic) {
            hsv[1] = hsv[1].coerceIn(0.38f, 0.84f)
            hsv[2] = if (isDarkTheme) hsv[2].coerceIn(0.68f, 0.92f) else hsv[2].coerceIn(0.38f, 0.62f)
        } else {
            hsv[2] = if (isDarkTheme) hsv[2].coerceIn(0.62f, 0.80f) else hsv[2].coerceIn(0.32f, 0.48f)
        }
        return AndroidColor.HSVToColor(hsv).toLong() and 0xFFFFFFFFL
    }
}
