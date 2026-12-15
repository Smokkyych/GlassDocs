package com.smokkych.glassdocs.engine.pdf

import android.graphics.Bitmap

/**
 * Page dimensions in PDF points (1/72 inch).
 */
data class PdfPageSize(
    val widthPt: Float,
    val heightPt: Float
) {
    val aspectRatio: Float
        get() = (widthPt / heightPt.coerceAtLeast(1f)).coerceIn(0.25f, 4f)
}

/**
 * High-resolution rasterized tile covering a normalized sub-region of a PDF page.
 */
data class PdfRenderedTile(
    val bitmap: Bitmap,
    val region: PdfNormRect,
    val version: Int
)

/**
 * Normalized rectangle in display space (origin top-left, 0f..1f across page width & height).
 */
data class PdfNormRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)

    fun normalized(): PdfNormRect = PdfNormRect(
        left = minOf(left, right).coerceIn(0f, 1f),
        top = minOf(top, bottom).coerceIn(0f, 1f),
        right = maxOf(left, right).coerceIn(0f, 1f),
        bottom = maxOf(top, bottom).coerceIn(0f, 1f)
    )
}

/**
 * Flattened table-of-contents entry from PDF outline tree.
 */
data class PdfBookmark(
    val title: String,
    val pageIndex: Int,
    val depth: Int
)

/**
 * Single full-text search hit with normalized highlight rectangles.
 */
data class PdfSearchMatch(
    val pageIndex: Int,
    val charIndex: Int,
    val charCount: Int,
    val snippet: String,
    val rects: List<PdfNormRect>
)

/**
 * Selected text range on a PDF page.
 */
data class PdfTextSelection(
    val pageIndex: Int,
    val text: String,
    val rects: List<PdfNormRect>
)

/**
 * Sticky-note / comment annotation on a PDF page.
 */
data class PdfNoteItem(
    val annotationIndex: Int,
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val content: String,
    val author: String?
)

/**
 * Normalized freehand stroke (list of (xNorm, yNorm) points in 0..1 page display coordinates).
 */
data class PdfInkStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Int,
    val strokeWidthNorm: Float = 0.0055f
)

enum class PdfAnnotationTool(val labelRu: String, val labelEn: String) {
    NONE("Просмотр", "View"),
    SELECT_TEXT("Текст", "Text"),
    HIGHLIGHT("Маркер", "Highlight"),
    INK("Ручка", "Pen"),
    NOTE("Заметка", "Note");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

enum class PdfAnnotationColor(val labelRu: String, val labelEn: String, val argb: Int) {
    YELLOW("Жёлтый", "Yellow", 0xFFFFE066.toInt()),
    GREEN("Зелёный", "Green", 0xFF69DB7C.toInt()),
    BLUE("Голубой", "Blue", 0xFF74C0FC.toInt()),
    PINK("Розовый", "Pink", 0xFFFFA8A8.toInt()),
    RED("Красный", "Red", 0xFFFF595E.toInt());

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

sealed interface PdfOpenResult {
    data class Success(val session: PdfDocumentSession) : PdfOpenResult
    data class PasswordRequired(val wrongPassword: Boolean) : PdfOpenResult
}
