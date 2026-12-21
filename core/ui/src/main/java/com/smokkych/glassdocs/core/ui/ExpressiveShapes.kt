package com.smokkych.glassdocs.core.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Authentic Material 3 Expressive geometric shapes implemented via lightweight Compose Path math
 * (zero external libraries or bitmap assets).
 */
object ExpressiveShapes {

    /** 8-lobe organic scalloped "Cookie" shape (signature Material 3 Expressive badge/FAB). */
    val Cookie: Shape = polarHarmonicShape(lobes = 8, amplitude = 0.088f, phaseRad = 0.0)

    /** 4-leaf organic "Clover" shape (Material 3 Expressive 4-sided cookie). */
    val Clover: Shape = polarHarmonicShape(lobes = 4, amplitude = 0.145f, phaseRad = PI / 4.0)

    /** 12-lobe gentle "Soft Burst" shape. */
    val SoftBurst: Shape = polarHarmonicShape(lobes = 12, amplitude = 0.055f, phaseRad = 0.0)

    /** Smooth mathematical superellipse ("Squircle", n = 3.2). */
    val Squircle: Shape = GenericShape { size, _ ->
        if (size.width <= 0f || size.height <= 0f) return@GenericShape
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width / 2f
        val ry = size.height / 2f
        val exp = 2.0 / 3.2
        val steps = 64
        for (i in 0 until steps) {
            val theta = (2.0 * PI * i) / steps
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + rx * sign(ct).toFloat() * abs(ct).pow(exp).toFloat()
            val y = cy + ry * sign(st).toFloat() * abs(st).pow(exp).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** Expressive Arch: dome top with softly rounded base. */
    val Arch: Shape = RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 20,
        bottomEndPercent = 20
    )

    val Pill: Shape = CircleShape

    private fun polarHarmonicShape(lobes: Int, amplitude: Float, phaseRad: Double): Shape =
        GenericShape { size, _ ->
            if (size.width <= 0f || size.height <= 0f) return@GenericShape
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = min(size.width, size.height) / 2f
            val baseR = maxR / (1f + amplitude)
            val steps = 64
            for (i in 0 until steps) {
                val theta = (2.0 * PI * i) / steps
                val r = baseR * (1f + amplitude * cos(lobes * (theta + phaseRad)).toFloat())
                val x = cx + r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

    /**
     * Connected segmented card shape (Android 16 Material 3 Expressive list pattern):
     * First item gets rounded top, last gets rounded bottom, adjacent edges stay tight (4dp).
     */
    fun segmentedItemShape(
        index: Int,
        count: Int,
        outerRadius: Dp = 22.dp,
        innerRadius: Dp = 4.dp
    ): Shape {
        if (count <= 1) return RoundedCornerShape(outerRadius)
        return when (index) {
            0 -> RoundedCornerShape(
                topStart = outerRadius,
                topEnd = outerRadius,
                bottomStart = innerRadius,
                bottomEnd = innerRadius
            )
            count - 1 -> RoundedCornerShape(
                topStart = innerRadius,
                topEnd = innerRadius,
                bottomStart = outerRadius,
                bottomEnd = outerRadius
            )
            else -> RoundedCornerShape(innerRadius)
        }
    }
}

fun M3ExpressiveShape.toComposeShape(): Shape = when (this) {
    M3ExpressiveShape.COOKIE -> ExpressiveShapes.Cookie
    M3ExpressiveShape.CLOVER -> ExpressiveShapes.Clover
    M3ExpressiveShape.SQUIRCLE -> ExpressiveShapes.Squircle
    M3ExpressiveShape.SOFT_BURST -> ExpressiveShapes.SoftBurst
    M3ExpressiveShape.ARCH -> ExpressiveShapes.Arch
    M3ExpressiveShape.PILL -> ExpressiveShapes.Pill
}
