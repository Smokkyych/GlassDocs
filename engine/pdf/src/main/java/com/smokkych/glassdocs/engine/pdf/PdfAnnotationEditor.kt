package com.smokkych.glassdocs.engine.pdf

import android.content.Context
import android.graphics.Color
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationTextMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import com.smokkych.glassdocs.core.files.CoreLocale
import com.smokkych.glassdocs.core.files.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

/**
 * PDFBox-Android powered annotation engine for writing standard PDF 1.7 annotations
 * (Highlight, Ink freehand strokes, Sticky Note comments) directly into the PDF file
 * with generated appearance streams so PDFium and external viewers render them accurately.
 */
object PdfAnnotationEditor {

    private val writeMutex = Mutex()
    @Volatile
    private var initialized = false

    private fun ensureInit(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }

    suspend fun addHighlight(
        context: Context,
        file: File,
        password: String?,
        pageIndex: Int,
        rects: List<PdfNormRect>,
        colorArgb: Int,
        noteText: String? = null
    ) = withContext(Dispatchers.IO) {
        if (rects.isEmpty()) return@withContext
        ensureInit(context)
        writeMutex.withLock {
            editDocument(file, password) { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return@editDocument
                val page = doc.getPage(pageIndex)
                val quadPoints = FloatArray(rects.size * 8)
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = -Float.MAX_VALUE
                var maxY = -Float.MAX_VALUE

                rects.forEachIndexed { idx, norm ->
                    val r = norm.normalized()
                    val tl = normToPdfPoint(page, r.left, r.top)
                    val tr = normToPdfPoint(page, r.right, r.top)
                    val bl = normToPdfPoint(page, r.left, r.bottom)
                    val br = normToPdfPoint(page, r.right, r.bottom)

                    val base = idx * 8
                    // PDF QuadPoints order: top-left, top-right, bottom-left, bottom-right
                    quadPoints[base] = tl.first
                    quadPoints[base + 1] = tl.second
                    quadPoints[base + 2] = tr.first
                    quadPoints[base + 3] = tr.second
                    quadPoints[base + 4] = bl.first
                    quadPoints[base + 5] = bl.second
                    quadPoints[base + 6] = br.first
                    quadPoints[base + 7] = br.second

                    for ((px, py) in arrayOf(tl, tr, bl, br)) {
                        if (px < minX) minX = px
                        if (py < minY) minY = py
                        if (px > maxX) maxX = px
                        if (py > maxY) maxY = py
                    }
                }

                val highlight = PDAnnotationTextMarkup(PDAnnotationTextMarkup.SUB_TYPE_HIGHLIGHT).apply {
                    color = argbToPdColor(colorArgb)
                    constantOpacity = 0.44f
                    setQuadPoints(quadPoints)
                    rectangle = PDRectangle(minX, minY, (maxX - minX).coerceAtLeast(1f), (maxY - minY).coerceAtLeast(1f))
                    titlePopup = "GlassDocs"
                    creationDate = Calendar.getInstance()
                    if (!noteText.isNullOrBlank()) {
                        contents = noteText
                    }
                    constructAppearances(doc)
                }
                page.annotations.add(highlight)
            }
        }
    }

    suspend fun addInk(
        context: Context,
        file: File,
        password: String?,
        pageIndex: Int,
        strokes: List<PdfInkStroke>
    ) = withContext(Dispatchers.IO) {
        val validStrokes = strokes.filter { it.points.size >= 2 }
        if (validStrokes.isEmpty()) return@withContext
        ensureInit(context)
        writeMutex.withLock {
            editDocument(file, password) { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return@editDocument
                val page = doc.getPage(pageIndex)
                val pageWidthPt = displayBoxSize(page).first

                // Group consecutive strokes by (color, width) for clean PDF annotations
                val grouped = validStrokes.groupBy { it.colorArgb to it.strokeWidthNorm }
                for ((styleKey, groupStrokes) in grouped) {
                    val (colorArgb, widthNorm) = styleKey
                    val strokeWidthPt = (widthNorm * pageWidthPt).coerceIn(1.2f, 14f)

                    var minX = Float.MAX_VALUE
                    var minY = Float.MAX_VALUE
                    var maxX = -Float.MAX_VALUE
                    var maxY = -Float.MAX_VALUE

                    val inkPaths = Array(groupStrokes.size) { sIdx ->
                        val pts = groupStrokes[sIdx].points
                        val coords = FloatArray(pts.size * 2)
                        pts.forEachIndexed { pIdx, (xn, yn) ->
                            val (px, py) = normToPdfPoint(page, xn.coerceIn(0f, 1f), yn.coerceIn(0f, 1f))
                            coords[pIdx * 2] = px
                            coords[pIdx * 2 + 1] = py
                            if (px < minX) minX = px
                            if (py < minY) minY = py
                            if (px > maxX) maxX = px
                            if (py > maxY) maxY = py
                        }
                        coords
                    }

                    val pad = strokeWidthPt * 2f + 2f
                    val border = PDBorderStyleDictionary().apply {
                        width = strokeWidthPt
                        style = PDBorderStyleDictionary.STYLE_SOLID
                    }
                    val ink = PDAnnotationMarkup().apply {
                        cosObject.setName("Subtype", PDAnnotationMarkup.SUB_TYPE_INK)
                        inkList = inkPaths
                        color = argbToPdColor(colorArgb)
                        borderStyle = border
                        constantOpacity = 0.92f
                        rectangle = PDRectangle(
                            minX - pad,
                            minY - pad,
                            (maxX - minX + pad * 2f).coerceAtLeast(4f),
                            (maxY - minY + pad * 2f).coerceAtLeast(4f)
                        )
                        titlePopup = "GlassDocs"
                        creationDate = Calendar.getInstance()
                        constructAppearances(doc)
                    }
                    page.annotations.add(ink)
                }
            }
        }
    }

    suspend fun addNote(
        context: Context,
        file: File,
        password: String?,
        pageIndex: Int,
        xNorm: Float,
        yNorm: Float,
        text: String,
        colorArgb: Int
    ) = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext
        ensureInit(context)
        writeMutex.withLock {
            editDocument(file, password) { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return@editDocument
                val page = doc.getPage(pageIndex)
                val (px, py) = normToPdfPoint(page, xNorm.coerceIn(0.02f, 0.98f), yNorm.coerceIn(0.02f, 0.98f))
                val size = 22f
                val note = PDAnnotationText().apply {
                    name = PDAnnotationText.NAME_COMMENT
                    contents = trimmed
                    titlePopup = "GlassDocs"
                    color = argbToPdColor(colorArgb)
                    rectangle = PDRectangle(px - size / 2f, py - size / 2f, size, size)
                    creationDate = Calendar.getInstance()
                    constructAppearances(doc)
                }
                page.annotations.add(note)
            }
        }
    }

    suspend fun readNotes(
        context: Context,
        file: File,
        password: String?
    ): List<PdfNoteItem> = withContext(Dispatchers.IO) {
        ensureInit(context)
        writeMutex.withLock {
            suspendRunCatching {
                loadDocument(file, password).use { doc ->
                    val items = mutableListOf<PdfNoteItem>()
                    for (pageIndex in 0 until doc.numberOfPages) {
                        val page = doc.getPage(pageIndex)
                        val annots = page.annotations ?: continue
                        annots.forEachIndexed { annotIdx, annot ->
                            val content = annot.contents?.trim().orEmpty()
                            if (annot is PDAnnotationText && content.isNotEmpty()) {
                                val rect = annot.rectangle ?: return@forEachIndexed
                                val cx = (rect.lowerLeftX + rect.upperRightX) / 2f
                                val cy = (rect.lowerLeftY + rect.upperRightY) / 2f
                                val (xn, yn) = pdfPointToNorm(page, cx, cy)
                                items.add(
                                    PdfNoteItem(
                                        annotationIndex = annotIdx,
                                        pageIndex = pageIndex,
                                        xNorm = xn.coerceIn(0.03f, 0.97f),
                                        yNorm = yn.coerceIn(0.03f, 0.97f),
                                        content = content,
                                        author = annot.titlePopup
                                    )
                                )
                            }
                        }
                    }
                    items
                }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun deleteNote(
        context: Context,
        file: File,
        password: String?,
        pageIndex: Int,
        annotationIndex: Int
    ): Boolean = withContext(Dispatchers.IO) {
        ensureInit(context)
        writeMutex.withLock {
            var removed = false
            editDocument(file, password) { doc ->
                if (pageIndex in 0 until doc.numberOfPages) {
                    val annots = doc.getPage(pageIndex).annotations
                    if (annotationIndex in annots.indices && annots[annotationIndex] is PDAnnotationText) {
                        annots.removeAt(annotationIndex)
                        removed = true
                    }
                }
            }
            removed
        }
    }

    suspend fun removeLastAnnotation(
        context: Context,
        file: File,
        password: String?,
        pageIndex: Int
    ): Boolean = withContext(Dispatchers.IO) {
        ensureInit(context)
        writeMutex.withLock {
            var removed = false
            editDocument(file, password) { doc ->
                if (pageIndex in 0 until doc.numberOfPages) {
                    val annots = doc.getPage(pageIndex).annotations
                    val targetIdx = annots.indexOfLast { annot ->
                        annot is PDAnnotationMarkup && annot.titlePopup == "GlassDocs"
                    }
                    if (targetIdx >= 0) {
                        annots.removeAt(targetIdx)
                        removed = true
                    }
                }
            }
            removed
        }
    }

    private fun loadDocument(file: File, password: String?): PDDocument {
        val mem = MemoryUsageSetting.setupTempFileOnly()
        return if (password.isNullOrEmpty()) {
            PDDocument.load(file, mem)
        } else {
            PDDocument.load(file, password, mem)
        }
    }

    internal fun normalizeEncryptionKeyLength(version: Int, rawLengthBits: Int): Int = when {
        version >= 5 || rawLengthBits >= 256 -> 256
        version == 4 || rawLengthBits >= 128 -> 128
        else -> 40
    }

    private fun editDocument(file: File, password: String?, block: (PDDocument) -> Unit) {
        loadDocument(file, password).use { doc ->
            var reprotectPolicy: StandardProtectionPolicy? = null
            if (doc.isEncrypted) {
                val perm = doc.currentAccessPermission
                if (perm != null && !perm.canModifyAnnotations()) {
                    throw IllegalStateException(
                        CoreLocale.text(
                            "Документ защищён от добавления аннотаций",
                            "Document is protected against annotations"
                        )
                    )
                }
                if (!password.isNullOrEmpty()) {
                    val enc = doc.encryption
                    val keyLength = normalizeEncryptionKeyLength(
                        version = enc?.version ?: 4,
                        rawLengthBits = enc?.length ?: 128
                    )
                    val preservedPerm = perm ?: AccessPermission()
                    val isOwner = perm?.isOwnerPermission == true
                    val hasEmptyUserPassword = isOwner && runCatching {
                        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { true }
                    }.getOrDefault(false)
                    val ownerPass = if (isOwner) password else java.util.UUID.randomUUID().toString()
                    val userPass = if (hasEmptyUserPassword) "" else password
                    reprotectPolicy = StandardProtectionPolicy(ownerPass, userPass, preservedPerm).apply {
                        encryptionKeyLength = keyLength
                    }
                    // Clear existing read-only security handler before re-applying protection on save
                    doc.isAllSecurityToBeRemoved = true
                } else {
                    // Owner-only encrypted PDF opened with empty user password: do not silently strip encryption
                    throw IllegalStateException(
                        CoreLocale.text(
                            "Защищённый PDF нельзя перезаписать без пароля владельца",
                            "Protected PDF cannot be overwritten without owner password"
                        )
                    )
                }
            }
            block(doc)
            reprotectPolicy?.let { policy ->
                doc.isAllSecurityToBeRemoved = false
                doc.protect(policy)
            }
            val tmp = File(file.parentFile, "${file.name}.annot.tmp")
            try {
                doc.save(tmp)
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            } finally {
                if (tmp.exists()) tmp.delete()
            }
        }
    }

    private fun argbToPdColor(argb: Int): PDColor {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        return PDColor(floatArrayOf(r, g, b), PDDeviceRGB.INSTANCE)
    }

    private fun displayBoxSize(page: PDPage): Pair<Float, Float> {
        val box = page.cropBox ?: page.mediaBox
        val rot = ((page.rotation % 360) + 360) % 360
        return if (rot == 90 || rot == 270) {
            box.height to box.width
        } else {
            box.width to box.height
        }
    }

    /**
     * Converts normalized display coordinates (top-left = 0,0) into PDF page user-space,
     * properly accounting for page cropBox and rotation (0 / 90 / 180 / 270).
     */
    private fun normToPdfPoint(page: PDPage, xNorm: Float, yNorm: Float): Pair<Float, Float> {
        val box = page.cropBox ?: page.mediaBox
        return normToPdfPoint(
            lowerLeftX = box.lowerLeftX,
            lowerLeftY = box.lowerLeftY,
            upperRightX = box.upperRightX,
            upperRightY = box.upperRightY,
            rotationDeg = page.rotation,
            xNorm = xNorm,
            yNorm = yNorm
        )
    }

    internal fun normToPdfPoint(
        lowerLeftX: Float,
        lowerLeftY: Float,
        upperRightX: Float,
        upperRightY: Float,
        rotationDeg: Int,
        xNorm: Float,
        yNorm: Float
    ): Pair<Float, Float> {
        val width = upperRightX - lowerLeftX
        val height = upperRightY - lowerLeftY
        val rot = ((rotationDeg % 360) + 360) % 360
        val u = xNorm.coerceIn(0f, 1f)
        val v = yNorm.coerceIn(0f, 1f)
        return when (rot) {
            90 -> {
                val x = lowerLeftX + v * width
                val y = lowerLeftY + u * height
                x to y
            }
            180 -> {
                val x = upperRightX - u * width
                val y = lowerLeftY + v * height
                x to y
            }
            270 -> {
                val x = upperRightX - v * width
                val y = upperRightY - u * height
                x to y
            }
            else -> {
                val x = lowerLeftX + u * width
                val y = upperRightY - v * height
                x to y
            }
        }
    }

    private fun pdfPointToNorm(page: PDPage, px: Float, py: Float): Pair<Float, Float> {
        val box = page.cropBox ?: page.mediaBox
        return pdfPointToNorm(
            lowerLeftX = box.lowerLeftX,
            lowerLeftY = box.lowerLeftY,
            upperRightX = box.upperRightX,
            upperRightY = box.upperRightY,
            rotationDeg = page.rotation,
            px = px,
            py = py
        )
    }

    internal fun pdfPointToNorm(
        lowerLeftX: Float,
        lowerLeftY: Float,
        upperRightX: Float,
        upperRightY: Float,
        rotationDeg: Int,
        px: Float,
        py: Float
    ): Pair<Float, Float> {
        val rot = ((rotationDeg % 360) + 360) % 360
        val w = (upperRightX - lowerLeftX).coerceAtLeast(1f)
        val h = (upperRightY - lowerLeftY).coerceAtLeast(1f)
        return when (rot) {
            90 -> {
                val u = (py - lowerLeftY) / h
                val v = (px - lowerLeftX) / w
                u to v
            }
            180 -> {
                val u = (upperRightX - px) / w
                val v = (py - lowerLeftY) / h
                u to v
            }
            270 -> {
                val u = (upperRightY - py) / h
                val v = (upperRightX - px) / w
                u to v
            }
            else -> {
                val u = (px - lowerLeftX) / w
                val v = (upperRightY - py) / h
                u to v
            }
        }
    }
}
