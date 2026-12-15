package com.smokkych.glassdocs.core.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asComposeColorFilter
import androidx.compose.ui.graphics.asComposeRenderEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AGSL shaders inspired by Mochy Music's modular glass architecture:
 * 1) Liquid Glass rim refraction + chromatic edge dispersion + specular sheen
 * 2) Luminance-preserving Smart Dark shader for rendered PDF / LOK pages
 */
object GlassShaders {

    /**
     * Windows 11 Fluent 2 Acrylic shader:
     * Samples the blurred backdrop, mixes WinUI tint & luminosity, and overlays subtle
     * high-frequency luminance micro-noise grain (no bitmap textures needed).
     */
    const val FLUENT_ACRYLIC_AGSL = """
        uniform shader content;
        uniform float4 tintColor;
        uniform float noiseStrength;

        float hash21(float2 p) {
            p = fract(p * float2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        half4 main(float2 fragCoord) {
            half4 src = content.eval(fragCoord);
            half3 rgb = mix(src.rgb, half3(tintColor.rgb), half(tintColor.a));
            float grain = (hash21(floor(fragCoord)) - 0.5) * noiseStrength * 0.10;
            rgb = clamp(rgb + half3(grain), half3(0.0), half3(1.0));
            return half4(rgb, 1.0);
        }
    """

    /**
     * Luminance-inverting HSL shader for PDF / Office pages in Smart Dark mode:
     * White paper -> soft dark slate (#16161A), black ink -> off-white (#ECEEF4),
     * while preserving hues of photos and charts.
     */
    const val SMART_DARK_PAGE_AGSL = """
        uniform shader content;

        half4 main(float2 fragCoord) {
            half4 src = content.eval(fragCoord);
            if (src.a <= 0.001) {
                return half4(0.0);
            }
            float a = float(src.a);
            float3 rgb = clamp(float3(src.rgb) / a, 0.0, 1.0);

            float maxC = max(rgb.r, max(rgb.g, rgb.b));
            float minC = min(rgb.r, min(rgb.g, rgb.b));
            float delta = maxC - minC;
            float l = (maxC + minC) * 0.5;

            float s = (delta < 0.0001) ? 0.0 : delta / (1.0 - abs(2.0 * l - 1.0));
            float h = 0.0;
            if (delta >= 0.0001) {
                if (maxC == rgb.r) h = mod((rgb.g - rgb.b) / delta, 6.0);
                else if (maxC == rgb.g) h = ((rgb.b - rgb.r) / delta) + 2.0;
                else h = ((rgb.r - rgb.g) / delta) + 4.0;
                h /= 6.0;
                if (h < 0.0) h += 1.0;
            }

            // Invert lightness smoothly into comfortable dark-paper range [0.09 .. 0.92]
            float invL = mix(0.09, 0.92, 1.0 - l);
            float adjS = s * 0.92;

            float c = (1.0 - abs(2.0 * invL - 1.0)) * adjS;
            float x = c * (1.0 - abs(mod(h * 6.0, 2.0) - 1.0));
            float m = invL - c * 0.5;

            float3 outRgb;
            float h6 = h * 6.0;
            if (h6 < 1.0) outRgb = float3(c, x, 0.0);
            else if (h6 < 2.0) outRgb = float3(x, c, 0.0);
            else if (h6 < 3.0) outRgb = float3(0.0, c, x);
            else if (h6 < 4.0) outRgb = float3(0.0, x, c);
            else if (h6 < 5.0) outRgb = float3(x, 0.0, c);
            else outRgb = float3(c, 0.0, x);

            return half4(half3((outRgb + m) * a), src.a);
        }
    """

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createSmartDarkRenderEffect(): androidx.compose.ui.graphics.RenderEffect? = runCatching {
        val shader = RuntimeShader(SMART_DARK_PAGE_AGSL)
        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }.getOrNull()

    fun smartDarkFallbackColorFilter(): ColorFilter {
        // Hue-preserving-ish smart inversion matrix for Android 10-12
        val matrix = ColorMatrix(
            floatArrayOf(
                -0.84f, 0f, 0f, 0f, 232f,
                0f, -0.84f, 0f, 0f, 232f,
                0f, 0f, -0.82f, 0f, 236f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(matrix).asComposeColorFilter()
    }

    fun sepiaColorFilter(): ColorFilter {
        val matrix = ColorMatrix(
            floatArrayOf(
                0.96f, 0.04f, 0.0f, 0f, 0f,
                0.02f, 0.91f, 0.0f, 0f, 0f,
                0.0f, 0.04f, 0.80f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(matrix).asComposeColorFilter()
    }
}

/**
 * Validates AGSL compilation off the main thread (Dispatchers.IO), matching Mochy Music's
 * centralized ActiveSkin/ActiveGlass pattern.
 */
data class ActiveGlassCapabilities(
    val agslReady: Boolean = false,
    val nativeBlurReady: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
)

@Composable
fun rememberActiveGlassCapabilities(): ActiveGlassCapabilities {
    var caps by remember { mutableStateOf(ActiveGlassCapabilities()) }
    LaunchedEffect(Unit) {
        val agslOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withContext(Dispatchers.IO) {
                runCatching {
                    RuntimeShader(GlassShaders.SMART_DARK_PAGE_AGSL)
                    true
                }.getOrDefault(false)
            }
        } else {
            false
        }
        caps = ActiveGlassCapabilities(
            agslReady = agslOk,
            nativeBlurReady = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        )
    }
    return caps
}
