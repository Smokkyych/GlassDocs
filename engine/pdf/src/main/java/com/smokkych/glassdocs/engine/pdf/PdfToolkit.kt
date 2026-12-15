package com.smokkych.glassdocs.engine.pdf

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.smokkych.glassdocs.core.files.CoreLocale
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class PdfImageExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val compressFormat: Bitmap.CompressFormat
) {
    PNG("PNG", "png", "image/png", Bitmap.CompressFormat.PNG),
    JPG("JPG", "jpg", "image/jpeg", Bitmap.CompressFormat.JPEG)
}

/**
 * 100% offline PDF toolkit powered by PDFium (rendering) and PDFBox-Android (structure):
 * - Images (JPG/PNG/WebP) -> PDF
 * - PDF -> Images (PNG/JPG + MediaStore Gallery export)
 * - Merge multiple PDFs into one
 * - Split / extract page ranges from a PDF
 */
object PdfToolkit {

    private fun ensurePdfBox(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    /**
     * Parses a 1-based page specification like "1-3, 5, 8-10" (or "1 - 3") into 0-based page indices.
     * Blank input returns all pages [0 until pageCount].
     * Completely out-of-range intervals (e.g. "99-100" on a 5-page PDF) and invalid tokens are ignored
     * so callers can distinguish invalid specs (empty list) from blank ("all pages").
     */
    fun parsePageRanges(spec: String, pageCount: Int): List<Int> {
        if (pageCount <= 0) return emptyList()
        val trimmed = spec.trim()
        if (trimmed.isEmpty()) return (0 until pageCount).toList()

        // Normalize spaces around hyphens so "1 - 3" stays a single range token "1-3"
        val normalized = trimmed.replace(Regex("\\s*-\\s*"), "-")
        val result = linkedSetOf<Int>()
        for (token in normalized.split(Regex("[,;\\s]+"))) {
            val part = token.trim()
            if (part.isEmpty()) continue
            if ('-' in part) {
                val bounds = part.split('-', limit = 3)
                if (bounds.size != 2) continue
                val start = bounds[0].toIntOrNull() ?: continue
                val end = bounds[1].toIntOrNull() ?: continue
                if (start <= 0 && end <= 0) continue
                val rawLo = minOf(start, end)
                val rawHi = maxOf(start, end)
                if (rawHi < 1 || rawLo > pageCount) continue
                val lo = rawLo.coerceAtLeast(1)
                val hi = rawHi.coerceAtMost(pageCount)
                for (p in lo..hi) result.add(p - 1)
            } else {
                val single = part.toIntOrNull() ?: continue
                if (single in 1..pageCount) result.add(single - 1)
            }
        }
        return result.toList()
    }

    /**
     * Quickly reads page count of a local PDF file (handles optional password).
     */
    suspend fun readPageCount(context: Context, pdfFile: File, password: String? = null): Int =
        withContext(Dispatchers.IO) {
            ensurePdfBox(context)
            val doc = if (password.isNullOrEmpty()) {
                PDDocument.load(pdfFile, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(pdfFile, password, MemoryUsageSetting.setupTempFileOnly())
            }
            doc.use { it.numberOfPages }
        }

    /**
     * Converts one or more gallery/SAF images into a single offline PDF document.
     * Automatically handles EXIF rotation and downscales huge camera photos to prevent OOM.
     */
    private fun commitTempFile(tmp: File, outputFile: File) {
        if (!tmp.renameTo(outputFile)) {
            tmp.copyTo(outputFile, overwrite = true)
            tmp.delete()
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputFile: File,
        fitToA4: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) {
            CoreLocale.text("Выберите хотя бы одно изображение", "Select at least one image")
        }
        ensurePdfBox(context)
        outputFile.parentFile?.mkdirs()

        val doc = PDDocument()
        val tmpFile = File(outputFile.parentFile, ".${outputFile.name}.${System.nanoTime()}.tmp")
        try {
            var pagesAdded = 0
            for (uri in imageUris) {
                val bmp = decodeScaledBitmap(context, uri, maxDim = 2200) ?: continue
                var flattened: Bitmap? = null
                try {
                    val opaqueBmp = if (bmp.hasAlpha()) {
                        createBitmap(bmp.width, bmp.height).also { dst ->
                            val canvas = Canvas(dst)
                            canvas.drawColor(Color.WHITE)
                            canvas.drawBitmap(bmp, 0f, 0f, null)
                            flattened = dst
                        }
                    } else {
                        bmp
                    }
                    val pdImage = JPEGFactory.createFromImage(doc, opaqueBmp, 0.90f)
                    val imgW = opaqueBmp.width.toFloat().coerceAtLeast(1f)
                    val imgH = opaqueBmp.height.toFloat().coerceAtLeast(1f)

                    val pageRect: PDRectangle
                    val drawX: Float
                    val drawY: Float
                    val drawW: Float
                    val drawH: Float

                    if (fitToA4) {
                        val landscape = imgW > imgH
                        pageRect = if (landscape) {
                            PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width)
                        } else {
                            PDRectangle.A4
                        }
                        val margin = 20f
                        val availW = pageRect.width - margin * 2f
                        val availH = pageRect.height - margin * 2f
                        val scale = minOf(availW / imgW, availH / imgH)
                        drawW = imgW * scale
                        drawH = imgH * scale
                        drawX = (pageRect.width - drawW) / 2f
                        drawY = (pageRect.height - drawH) / 2f
                    } else {
                        // Fit width to A4 (595 pt) preserving exact image aspect ratio with zero borders
                        val targetW = PDRectangle.A4.width
                        val targetH = targetW * (imgH / imgW)
                        pageRect = PDRectangle(targetW, targetH)
                        drawX = 0f
                        drawY = 0f
                        drawW = targetW
                        drawH = targetH
                    }

                    val page = PDPage(pageRect)
                    doc.addPage(page)
                    PDPageContentStream(doc, page).use { cs ->
                        cs.drawImage(pdImage, drawX, drawY, drawW, drawH)
                    }
                    pagesAdded++
                } finally {
                    flattened?.recycle()
                    bmp.recycle()
                }
            }
            require(pagesAdded > 0) {
                CoreLocale.text("Не удалось прочитать выбранные изображения", "Failed to read selected images")
            }
            doc.save(tmpFile)
            commitTempFile(tmpFile, outputFile)
            pagesAdded
        } finally {
            runCatching { doc.close() }
            if (tmpFile.exists()) runCatching { tmpFile.delete() }
        }
    }

    /**
     * Renders selected pages of a PDF into crisp PNG or JPG files using native PDFium.
     */
    suspend fun pdfToImages(
        context: Context,
        pdfFile: File,
        outputDir: File,
        baseName: String,
        format: PdfImageExportFormat,
        renderWidthPx: Int = 1650,
        pageIndicesZeroBased: List<Int>? = null,
        password: String? = null
    ): List<File> = withContext(Dispatchers.IO) {
        val runDir = File(outputDir, "run_${System.currentTimeMillis()}").apply { mkdirs() }

        val opened = PdfDocumentSession.open(context, pdfFile, password)
        val session = when (opened) {
            is PdfOpenResult.Success -> opened.session
            is PdfOpenResult.PasswordRequired -> throw SecurityException(
                CoreLocale.text("PDF защищён паролем", "PDF is password-protected")
            )
        }

        val savedFiles = mutableListOf<File>()
        try {
            require(session.pageCount > 0) {
                CoreLocale.text("PDF не содержит страниц", "PDF has no pages")
            }
            val indices = if (pageIndicesZeroBased == null) {
                (0 until session.pageCount).toList()
            } else {
                pageIndicesZeroBased.filter { it in 0 until session.pageCount }.also { valid ->
                    require(valid.isNotEmpty()) {
                        CoreLocale.text(
                            "Укажите корректные страницы в диапазоне 1–${session.pageCount}",
                            "Specify valid pages in range 1–${session.pageCount}"
                        )
                    }
                }
            }

            val safeBase = FileSafetyUtils.sanitizeBaseName(baseName, "page")
            for (idx in indices) {
                val bmp = session.renderPageForExport(idx, renderWidthPx)
                try {
                    val outFile = FileSafetyUtils.safeChildFile(
                        runDir,
                        "${safeBase}_${String.format(Locale.US, "%03d", idx + 1)}.${format.extension}",
                        "page_${idx + 1}.${format.extension}"
                    )
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(format.compressFormat, 92, fos)
                        fos.flush()
                    }
                    savedFiles.add(outFile)
                } finally {
                    bmp.recycle()
                }
            }
        } finally {
            session.close()
        }
        savedFiles
    }

    /**
     * Saves exported image files directly to Android Gallery (Pictures/GlassDocs/<albumName>) via MediaStore.
     */
    suspend fun saveImagesToGallery(
        context: Context,
        files: List<File>,
        albumName: String,
        format: PdfImageExportFormat
    ): Int = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val safeAlbum = FileSafetyUtils.sanitizeBaseName(albumName, "PDF")
        val relativePath = "${Environment.DIRECTORY_PICTURES}/GlassDocs/$safeAlbum"
        var saved = 0
        for (file in files) {
            var insertedUri: Uri? = null
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, FileSafetyUtils.sanitizeFileName(file.name, "page.${format.extension}"))
                    put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: continue
                insertedUri = uri
                val out = resolver.openOutputStream(uri)
                    ?: throw java.io.IOException("Failed to open gallery output stream")
                out.use { stream ->
                    FileInputStream(file).use { inp -> inp.copyTo(stream) }
                    stream.flush()
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                saved++
            } catch (ce: CancellationException) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                throw ce
            } catch (_: Throwable) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            }
        }
        saved
    }

    /**
     * Merges 2 or more PDF files sequentially into [outputFile] using low-memory temp-file streaming.
     */
    suspend fun mergePdfs(
        context: Context,
        inputFiles: List<File>,
        outputFile: File
    ): Int = withContext(Dispatchers.IO) {
        require(inputFiles.size >= 2) {
            CoreLocale.text("Выберите минимум 2 PDF-файла для склейки", "Select at least 2 PDF files to merge")
        }
        ensurePdfBox(context)
        outputFile.parentFile?.mkdirs()
        val tmpFile = File(outputFile.parentFile, ".${outputFile.name}.${System.nanoTime()}.tmp")

        try {
            val merger = PDFMergerUtility().apply {
                destinationFileName = tmpFile.absolutePath
                inputFiles.forEach { addSource(it) }
            }
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
            commitTempFile(tmpFile, outputFile)
        } finally {
            if (tmpFile.exists()) runCatching { tmpFile.delete() }
        }
        val opened = PdfDocumentSession.open(context, outputFile, null)
        when (opened) {
            is PdfOpenResult.Success -> opened.session.use { it.pageCount }
            is PdfOpenResult.PasswordRequired -> 0
        }
    }

    /**
     * Extracts specific 0-based pages from [inputFile] into a single new PDF [outputFile].
     */
    suspend fun extractPdfPages(
        context: Context,
        inputFile: File,
        outputFile: File,
        pageIndicesZeroBased: List<Int>,
        password: String? = null
    ): Int = withContext(Dispatchers.IO) {
        require(pageIndicesZeroBased.isNotEmpty()) {
            CoreLocale.text("Укажите хотя бы одну страницу", "Specify at least one page")
        }
        ensurePdfBox(context)
        outputFile.parentFile?.mkdirs()

        val source = if (password.isNullOrEmpty()) {
            PDDocument.load(inputFile, MemoryUsageSetting.setupTempFileOnly())
        } else {
            PDDocument.load(inputFile, password, MemoryUsageSetting.setupTempFileOnly())
        }
        val tmpFile = File(outputFile.parentFile, ".${outputFile.name}.${System.nanoTime()}.tmp")
        try {
            source.use { src ->
                val valid = pageIndicesZeroBased.filter { it in 0 until src.numberOfPages }
                require(valid.isNotEmpty()) {
                    CoreLocale.text(
                        "Указанные страницы выходят за пределы документа (1–${src.numberOfPages})",
                        "Specified pages are out of range (1–${src.numberOfPages})"
                    )
                }
                PDDocument().use { out ->
                    for (idx in valid) {
                        out.importPage(src.getPage(idx))
                    }
                    out.save(tmpFile)
                    commitTempFile(tmpFile, outputFile)
                    valid.size
                }
            }
        } finally {
            if (tmpFile.exists()) runCatching { tmpFile.delete() }
        }
    }

    /**
     * Splits every page of [inputFile] into separate single-page PDF files inside [outputDir].
     */
    suspend fun splitPdfByPages(
        context: Context,
        inputFile: File,
        outputDir: File,
        baseName: String,
        password: String? = null
    ): List<File> = withContext(Dispatchers.IO) {
        ensurePdfBox(context)
        val runDir = File(outputDir, "run_${System.currentTimeMillis()}").apply { mkdirs() }

        val source = if (password.isNullOrEmpty()) {
            PDDocument.load(inputFile, MemoryUsageSetting.setupTempFileOnly())
        } else {
            PDDocument.load(inputFile, password, MemoryUsageSetting.setupTempFileOnly())
        }
        val safeBase = FileSafetyUtils.sanitizeBaseName(baseName, "doc")
        val result = mutableListOf<File>()
        source.use { src ->
            require(src.numberOfPages > 0) {
                CoreLocale.text("PDF не содержит страниц", "PDF has no pages")
            }
            for (idx in 0 until src.numberOfPages) {
                val partFile = FileSafetyUtils.safeChildFile(
                    runDir,
                    "${safeBase}_p${String.format(Locale.US, "%03d", idx + 1)}.pdf",
                    "doc_p${idx + 1}.pdf"
                )
                PDDocument().use { single ->
                    single.importPage(src.getPage(idx))
                    single.save(partFile)
                }
                result.add(partFile)
            }
        }
        result
    }

    /**
     * Converts a PDF with a text layer into an editable OOXML Word document (.docx) 100% offline
     * using PDFium text extraction + standard ZipOutputStream OOXML packaging.
     * Supports password-protected PDFs and preserves paragraph/page boundaries.
     */
    suspend fun pdfToDocx(
        context: Context,
        pdfFile: File,
        outputFile: File,
        password: String? = null
    ): Int = withContext(Dispatchers.IO) {
        val opened = PdfDocumentSession.open(context, pdfFile, password)
        val session = when (opened) {
            is PdfOpenResult.Success -> opened.session
            is PdfOpenResult.PasswordRequired -> throw SecurityException(
                CoreLocale.text("PDF защищён паролем", "PDF is password-protected")
            )
        }
        val pagesText = session.use { s ->
            require(s.pageCount > 0) {
                CoreLocale.text("PDF не содержит страниц", "PDF has no pages")
            }
            (0 until s.pageCount).map { idx -> s.extractPageText(idx) }
        }
        if (pagesText.all { it.isBlank() }) {
            throw IllegalStateException(
                CoreLocale.text(
                    "PDF не содержит текстового слоя (похоже на скан — используйте «PDF в изображения»)",
                    "PDF has no text layer (looks like a scan — use \"PDF to Images\")"
                )
            )
        }
        writePlainPagesToDocx(pagesText, outputFile)
        pagesText.size
    }

    internal fun writePlainPagesToDocx(pagesText: List<String>, outputFile: File) {
        outputFile.parentFile?.mkdirs()

        val bodyXml = buildString {
            pagesText.forEachIndexed { pageIdx, rawPage ->
                if (pageIdx > 0) {
                    append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
                }
                val normalized = rawPage.replace("\r\n", "\n").replace('\r', '\n')
                val lines = if (normalized.isEmpty()) listOf("") else normalized.split('\n')
                for (line in lines) {
                    append("<w:p><w:r><w:t xml:space=\"preserve\">")
                    append(escapeXml(line))
                    append("</w:t></w:r></w:p>")
                }
            }
            append(
                "<w:sectPr>" +
                    "<w:pgSz w:w=\"11906\" w:h=\"16838\"/>" +
                    "<w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\"/>" +
                    "</w:sectPr>"
            )
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>$bodyXml</w:body>
</w:document>"""

        val tmpFile = File(outputFile.parentFile, ".${outputFile.name}.${System.nanoTime()}.tmp")
        try {
            ZipOutputStream(FileOutputStream(tmpFile)).use { zos ->
                fun addEntry(name: String, content: String) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                addEntry("[Content_Types].xml", contentTypesXml)
                addEntry("_rels/.rels", relsXml)
                addEntry("word/document.xml", documentXml)
            }
            commitTempFile(tmpFile, outputFile)
        } finally {
            if (tmpFile.exists()) runCatching { tmpFile.delete() }
        }
    }

    internal fun escapeXml(text: String): String = buildString(text.length) {
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> {
                    val code = ch.code
                    when {
                        ch.isHighSurrogate() -> {
                            // Keep only valid UTF-16 surrogate pairs (e.g. emoji); drop lone surrogates illegal in XML 1.0
                            if (i + 1 < text.length && text[i + 1].isLowSurrogate()) {
                                append(ch)
                                append(text[i + 1])
                                i++
                            }
                        }
                        ch.isLowSurrogate() -> Unit
                        code == 0x09 || code == 0x0A || code == 0x0D ||
                            (code in 0x20..0xD7FF) || (code in 0xE000..0xFFFD) -> append(ch)
                    }
                }
            }
            i++
        }
    }

    @SuppressLint("ExifInterface")
    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sample = 1
        while ((rawW / sample) > (maxDim * 1.5f).toInt() || (rawH / sample) > (maxDim * 1.5f).toInt()) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return null

        if (decoded.width > maxDim || decoded.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
            val scaledW = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val scaledH = (decoded.height * ratio).toInt().coerceAtLeast(1)
            val downscaled = decoded.scale(scaledW, scaledH)
            if (downscaled !== decoded) decoded.recycle()
            decoded = downscaled
        }

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                android.media.ExifInterface(stream).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: android.media.ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return decoded
        }

        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }
}
