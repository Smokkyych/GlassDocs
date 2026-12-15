package com.smokkych.glassdocs.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.smokkych.glassdocs.core.files.DocumentCategory
import com.smokkych.glassdocs.core.files.DocumentFormat
import com.smokkych.glassdocs.core.files.DocumentItem
import com.smokkych.glassdocs.core.files.DocumentSource
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import com.smokkych.glassdocs.core.ui.AdaptiveDialog
import com.smokkych.glassdocs.core.ui.AdaptiveSwitch
import com.smokkych.glassdocs.core.ui.AppThemeConfig
import com.smokkych.glassdocs.core.ui.GlassSurface
import com.smokkych.glassdocs.core.ui.PageReadingMode
import com.smokkych.glassdocs.core.ui.UiStyle
import com.smokkych.glassdocs.core.ui.adaptiveBadgeShape
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.engine.pdf.PdfDocumentSession
import com.smokkych.glassdocs.engine.pdf.PdfOpenResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal object DocumentPrintHelper {

    private suspend fun snapshotForPrint(context: Context, source: File, ext: String): File =
        withContext(Dispatchers.IO) {
            val printDir = File(context.cacheDir, "print").apply { mkdirs() }
            val safeExt = FileSafetyUtils.sanitizeExtension(ext, "bin")
            val dest = File(printDir, "snap_${UUID.randomUUID().toString().replace("-", "").take(12)}.$safeExt")
            source.copyTo(dest, overwrite = true)
            dest
        }

    suspend fun printPdfFile(
        context: Context,
        pdfFile: File,
        displayName: String,
        deleteOnFinish: Boolean = false
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val safeName = FileSafetyUtils.sanitizeFileName(displayName, "document.pdf")
        val targetFile = if (deleteOnFinish) pdfFile else snapshotForPrint(context, pdfFile, "pdf")
        printManager.print(
            "GlassDocs — $safeName",
            PdfFilePrintAdapter(targetFile, safeName, deleteOnFinish = true),
            PrintAttributes.Builder().build()
        )
        return true
    }

    suspend fun printEncryptedPdfSession(
        context: Context,
        session: PdfDocumentSession,
        displayName: String
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val safeName = FileSafetyUtils.sanitizeFileName(displayName, "document.pdf")
        val snapshot = snapshotForPrint(context, session.file, "pdf")
        printManager.print(
            "GlassDocs — $safeName",
            PdfSessionPrintAdapter(
                appContext = context.applicationContext,
                pdfSnapshotFile = snapshot,
                password = session.password,
                documentName = safeName
            ),
            PrintAttributes.Builder().build()
        )
        return true
    }

    suspend fun printTextFile(
        context: Context,
        textFile: File,
        displayName: String,
        fontSizeSp: Int,
        isMonospace: Boolean
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val safeName = FileSafetyUtils.sanitizeFileName(displayName, "document.txt")
        val snapshot = snapshotForPrint(context, textFile, "txt")
        printManager.print(
            "GlassDocs — $safeName",
            TextFilePrintAdapter(context.applicationContext, snapshot, safeName, fontSizeSp, isMonospace),
            PrintAttributes.Builder().build()
        )
        return true
    }

    suspend fun shareWorkingFile(
        context: Context,
        document: DocumentItem,
        workingFile: File
    ) {
        val exportFile = withContext(Dispatchers.IO) {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val ext = FileSafetyUtils.sanitizeExtension(
                document.format.extension.ifBlank { workingFile.extension },
                "bin"
            )
            val fallbackName = "document.$ext"
            val targetName = FileSafetyUtils.sanitizeFileName(document.displayName, fallbackName)
            val out = FileSafetyUtils.safeChildFile(exportsDir, targetName, fallbackName)
            workingFile.copyTo(out, overwrite = true)
            out
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", exportFile)
        val mime = document.format.mimeType.ifBlank { "*/*" }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, document.displayName)
            clipData = ClipData.newRawUri(document.displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Поделиться файлом"))
    }
}

private class PdfFilePrintAdapter(
    private val pdfFile: File,
    private val documentName: String,
    private val deleteOnFinish: Boolean
) : PrintDocumentAdapter() {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
        }
        val job = ioScope.launch {
            if (!pdfFile.exists() || pdfFile.length() <= 0L) {
                callback?.onLayoutFailed("Файл для печати недоступен")
                return@launch
            }
            val info = PrintDocumentInfo.Builder(documentName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback?.onLayoutFinished(info, true)
        }
        cancellationSignal?.setOnCancelListener {
            job.cancel()
            callback?.onLayoutCancelled()
        }
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        if (destination == null) {
            callback?.onWriteFailed("Не удалось открыть поток печати")
            return
        }
        val job = ioScope.launch {
            try {
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onWriteCancelled()
                                return@launch
                            }
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (_: CancellationException) {
                callback?.onWriteCancelled()
            } catch (e: Exception) {
                callback?.onWriteFailed(e.localizedMessage ?: "Ошибка печати PDF")
            }
        }
        cancellationSignal?.setOnCancelListener {
            job.cancel()
        }
    }

    override fun onFinish() {
        ioScope.cancel()
        if (deleteOnFinish) {
            runCatching { pdfFile.delete() }
        }
    }
}

private class PdfSessionPrintAdapter(
    private val appContext: Context,
    private val pdfSnapshotFile: File,
    private val password: String?,
    private val documentName: String
) : PrintDocumentAdapter() {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var printAttrs: PrintAttributes = PrintAttributes.Builder().build()

    @Volatile
    private var ownSession: PdfDocumentSession? = null

    private suspend fun ensureSession(): PdfDocumentSession {
        ownSession?.let { return it }
        return when (val res = PdfDocumentSession.open(appContext, pdfSnapshotFile, password)) {
            is PdfOpenResult.Success -> res.session.also { ownSession = it }
            is PdfOpenResult.PasswordRequired -> throw SecurityException("Неверный пароль PDF для печати")
        }
    }

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
        }
        if (newAttributes != null) printAttrs = newAttributes
        val job = ioScope.launch {
            try {
                val session = ensureSession()
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return@launch
                }
                val total = session.pageCount
                if (total <= 0) {
                    callback?.onLayoutFailed("PDF не содержит страниц")
                    return@launch
                }
                val info = PrintDocumentInfo.Builder(documentName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(total)
                    .build()
                callback?.onLayoutFinished(info, true)
            } catch (_: CancellationException) {
                callback?.onLayoutCancelled()
            } catch (e: Exception) {
                callback?.onLayoutFailed(e.localizedMessage ?: "Не удалось подготовить PDF к печати")
            }
        }
        cancellationSignal?.setOnCancelListener {
            job.cancel()
        }
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        if (destination == null) {
            callback?.onWriteFailed("Не удалось открыть поток печати")
            return
        }
        val attrsSnapshot = printAttrs
        val job = ioScope.launch {
            val pdfDoc = PrintedPdfDocument(appContext, attrsSnapshot)
            try {
                val session = ensureSession()
                val total = session.pageCount
                val selected = resolveSelectedPages(pages, total)
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                for (idx in selected) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onWriteCancelled()
                        return@launch
                    }
                    val bmp = session.renderPageForExport(idx, targetWidthPx = 1650)
                    try {
                        val page = pdfDoc.startPage(idx)
                        val canvas = page.canvas
                        val cw = canvas.width.toFloat().coerceAtLeast(1f)
                        val ch = canvas.height.toFloat().coerceAtLeast(1f)
                        val scale = minOf(cw / bmp.width.coerceAtLeast(1), ch / bmp.height.coerceAtLeast(1))
                        val drawW = (bmp.width * scale).toInt()
                        val drawH = (bmp.height * scale).toInt()
                        val left = ((cw - drawW) / 2f).toInt()
                        val top = ((ch - drawH) / 2f).toInt()
                        canvas.drawBitmap(bmp, null, Rect(left, top, left + drawW, top + drawH), paint)
                        pdfDoc.finishPage(page)
                    } finally {
                        bmp.recycle()
                    }
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDoc.writeTo(out)
                    out.flush()
                }
                callback?.onWriteFinished(pages ?: arrayOf(PageRange.ALL_PAGES))
            } catch (_: CancellationException) {
                callback?.onWriteCancelled()
            } catch (e: Exception) {
                callback?.onWriteFailed(e.localizedMessage ?: "Ошибка печати PDF")
            } finally {
                pdfDoc.close()
            }
        }
        cancellationSignal?.setOnCancelListener {
            job.cancel()
        }
    }

    override fun onFinish() {
        ioScope.cancel()
        runCatching { ownSession?.close() }
        ownSession = null
        runCatching { pdfSnapshotFile.delete() }
    }
}

private class TextFilePrintAdapter(
    private val appContext: Context,
    private val textSnapshotFile: File,
    private val documentName: String,
    private val fontSizeSp: Int,
    private val isMonospace: Boolean
) : PrintDocumentAdapter() {

    private data class PaginatedText(
        val layout: StaticLayout,
        val pageLineRanges: List<IntRange>,
        val marginX: Float,
        val marginY: Float,
        val contentWidth: Int
    )

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var printAttrs: PrintAttributes = PrintAttributes.Builder().build()

    @Volatile
    private var paginated: PaginatedText? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
        }
        if (newAttributes != null) printAttrs = newAttributes
        val attrsSnapshot = printAttrs
        val job = ioScope.launch {
            try {
                if (!textSnapshotFile.exists()) {
                    callback?.onLayoutFailed("Файл недоступен")
                    return@launch
                }
                val mediaSize = attrsSnapshot.mediaSize ?: PrintAttributes.MediaSize.ISO_A4
                val minMargins = attrsSnapshot.minMargins
                val pageWidthPt = (mediaSize.widthMils * 72f / 1000f).toInt().coerceAtLeast(300)
                val pageHeightPt = (mediaSize.heightMils * 72f / 1000f).toInt().coerceAtLeast(400)
                val printerLeftPt = ((minMargins?.leftMils ?: 0) * 72f / 1000f).toInt()
                val printerRightPt = ((minMargins?.rightMils ?: 0) * 72f / 1000f).toInt()
                val printerTopPt = ((minMargins?.topMils ?: 0) * 72f / 1000f).toInt()
                val printerBottomPt = ((minMargins?.bottomMils ?: 0) * 72f / 1000f).toInt()

                // PrintedPdfDocument translates canvas by printer minMargins already; add clean breathing margin inside
                val innerMarginPt = 28
                val printableWidth = (pageWidthPt - printerLeftPt - printerRightPt).coerceAtLeast(220)
                val printableHeight = (pageHeightPt - printerTopPt - printerBottomPt).coerceAtLeast(260)
                val contentWidth = (printableWidth - innerMarginPt * 2).coerceAtLeast(160)
                val contentHeight = (printableHeight - innerMarginPt * 2).coerceAtLeast(200)

                val paint = createTextPaint()
                val rawText = runCatching {
                    val maxBytes = 2 * 1024 * 1024
                    FileInputStream(textSnapshotFile).use { fis ->
                        val buf = ByteArray(minOf(textSnapshotFile.length(), maxBytes.toLong()).toInt().coerceAtLeast(0))
                        var readTotal = 0
                        while (readTotal < buf.size) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onLayoutCancelled()
                                return@launch
                            }
                            val n = fis.read(buf, readTotal, buf.size - readTotal)
                            if (n <= 0) break
                            readTotal += n
                        }
                        String(buf, 0, readTotal, Charsets.UTF_8)
                    }
                }.getOrDefault("")

                val layout = StaticLayout.Builder
                    .obtain(rawText, 0, rawText.length, paint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.2f)
                    .build()

                val ranges = mutableListOf<IntRange>()
                var pageStartLine = 0
                var pageTopY = if (layout.lineCount > 0) layout.getLineTop(0) else 0
                for (lineIdx in 0 until layout.lineCount) {
                    val lineBottom = layout.getLineBottom(lineIdx)
                    if (lineBottom - pageTopY > contentHeight && lineIdx > pageStartLine) {
                        ranges.add(pageStartLine until lineIdx)
                        pageStartLine = lineIdx
                        pageTopY = layout.getLineTop(lineIdx)
                    }
                }
                if (layout.lineCount > 0) {
                    ranges.add(pageStartLine until layout.lineCount)
                } else {
                    ranges.add(0..0)
                }

                paginated = PaginatedText(
                    layout = layout,
                    pageLineRanges = ranges,
                    marginX = innerMarginPt.toFloat(),
                    marginY = innerMarginPt.toFloat(),
                    contentWidth = contentWidth
                )

                val info = PrintDocumentInfo.Builder(documentName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(ranges.size)
                    .build()
                callback?.onLayoutFinished(info, true)
            } catch (_: CancellationException) {
                callback?.onLayoutCancelled()
            } catch (e: Exception) {
                callback?.onLayoutFailed(e.localizedMessage ?: "Ошибка разметки текста")
            }
        }
        cancellationSignal?.setOnCancelListener {
            job.cancel()
        }
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        if (destination == null) {
            callback?.onWriteFailed("Не удалось открыть поток печати")
            return
        }
        val data = paginated
        if (data == null) {
            callback?.onWriteFailed("Разметка печати не готова")
            return
        }
        val attrsSnapshot = printAttrs
        val job = ioScope.launch {
            val pdfDoc = PrintedPdfDocument(appContext, attrsSnapshot)
            try {
                val selected = resolveSelectedPages(pages, data.pageLineRanges.size)
                for (idx in selected) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onWriteCancelled()
                        return@launch
                    }
                    val page: PdfDocument.Page = pdfDoc.startPage(idx)
                    val canvas = page.canvas
                    val range = data.pageLineRanges[idx]
                    if (data.layout.lineCount > 0 && range.first < data.layout.lineCount) {
                        val lastLine = range.last.coerceAtMost(data.layout.lineCount - 1)
                        val sliceTop = data.layout.getLineTop(range.first)
                        val sliceBottom = data.layout.getLineBottom(lastLine)
                        canvas.save()
                        canvas.translate(data.marginX, data.marginY - sliceTop.toFloat())
                        canvas.clipRect(0, sliceTop, data.contentWidth, sliceBottom)
                        data.layout.draw(canvas)
                        canvas.restore()
                    }
                    pdfDoc.finishPage(page)
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDoc.writeTo(out)
                    out.flush()
                }
                callback?.onWriteFinished(pages ?: arrayOf(PageRange.ALL_PAGES))
            } catch (_: CancellationException) {
                callback?.onWriteCancelled()
            } catch (e: Exception) {
                callback?.onWriteFailed(e.localizedMessage ?: "Ошибка печати текста")
            } finally {
                pdfDoc.close()
            }
        }
        cancellationSignal?.setOnCancelListener {
            job.cancel()
        }
    }

    override fun onFinish() {
        ioScope.cancel()
        paginated = null
        runCatching { textSnapshotFile.delete() }
    }

    private fun createTextPaint(): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.BLACK
        textSize = (fontSizeSp * 0.72f).coerceIn(8.5f, 18f)
        typeface = if (isMonospace) Typeface.MONOSPACE else Typeface.SANS_SERIF
    }
}

private fun resolveSelectedPages(ranges: Array<out PageRange>?, totalPages: Int): List<Int> {
    if (totalPages <= 0) return emptyList()
    if (ranges.isNullOrEmpty() || ranges.any { it == PageRange.ALL_PAGES }) {
        return (0 until totalPages).toList()
    }
    val out = linkedSetOf<Int>()
    for (range in ranges) {
        val lo = range.start.coerceIn(0, totalPages - 1)
        val hi = range.end.coerceIn(0, totalPages - 1)
        for (p in lo..hi) out.add(p)
    }
    return out.toList()
}

private class ViewerSheetRuntime {
    var activeAnimJob: Job? = null
    var pendingExitVelocity: Float = 0f
    var gestureStartedAtTop: Boolean = false
    var gestureConsumedInnerScroll: Boolean = false
    var bodyDraggingSheet: Boolean = false
    var headerCoords: LayoutCoordinates? = null
    var bodyCoords: LayoutCoordinates? = null
    val bodyVelocityTracker = VelocityTracker()
}

private val SheetEnterEasing = CubicBezierEasing(0.20f, 1.0f, 0.32f, 1.0f)
private val SheetExitEasing = CubicBezierEasing(0.32f, 0.0f, 0.78f, 0.18f)

/**
 * Top-right overflow submenu ("⋮") styled in the active GlassDocs design system
 * (Liquid Glass / Material 3 / Fluent 2 / AMOLED / Classic Lite) with:
 * - File header + Favorite toggle
 * - 4 quick tiles: Print, Save As, Quick Settings, Share
 * - Live inline Quick Settings panel (Reading mode, UI style, Text typography, One-hand, Immersive)
 * - Format-aware actions (PDF tools, Office -> PDF, Go-to-page, Search, File info, Remove from recents)
 */
@Composable
internal fun ViewerFileMenuSheet(
    visible: Boolean,
    document: DocumentItem,
    isFavorite: Boolean,
    workingFileSizeBytes: Long,
    pageSummary: String?,
    themeConfig: AppThemeConfig,
    isDarkSurface: Boolean,
    isPrintPreparing: Boolean,
    canEdit: Boolean,
    canSlideShow: Boolean,
    hasPdfSession: Boolean,
    hasOfficeInfo: Boolean,
    onDismiss: () -> Unit,
    onMountedChanged: (Boolean) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onPrint: () -> Unit,
    onSaveAs: () -> Unit,
    onShare: () -> Unit,
    onUpdateTheme: ((AppThemeConfig) -> AppThemeConfig) -> Unit,
    onPdfSearch: () -> Unit,
    onPdfGoToPage: () -> Unit,
    onPdfAnnotations: () -> Unit,
    onOpenPdfTool: (PdfToolkitTool) -> Unit,
    onOfficeConvertToPdf: () -> Unit,
    onOfficeSlideShow: () -> Unit,
    onOpenTextTypography: () -> Unit,
    onStartEdit: () -> Unit,
    onHideHud: () -> Unit,
    onShowFileInfo: () -> Unit,
    onRemoveRecent: () -> Unit
) {
    var showQuickSettings by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { 104.dp.toPx() }
    val defaultSheetHeightPx = with(density) { 640.dp.toPx() }

    val latestVisible by rememberUpdatedState(visible)
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnMountedChanged by rememberUpdatedState(onMountedChanged)
    val latestSpeed by rememberUpdatedState(themeConfig.animationSpeed.coerceIn(0.5f, 2.0f))

    // Single source of truth for sheet vertical offset (0f = fully open, sheetHeightPx = off-screen).
    // Eliminates all desync / jump bugs between drag offset and animation state.
    var isMounted by remember { mutableStateOf(visible) }
    var sheetHeightPx by remember { mutableFloatStateOf(defaultSheetHeightPx) }
    var offsetY by remember { mutableFloatStateOf(if (visible) 0f else defaultSheetHeightPx) }
    val runtime = remember { ViewerSheetRuntime() }

    fun enterAnimMs(): Int = (270f / latestSpeed).toInt().coerceIn(90, 380)
    fun exitAnimMs(): Int = (210f / latestSpeed).toInt().coerceIn(80, 300)

    fun requestDismiss(initialVelocity: Float = 0f) {
        if (!latestVisible) return
        runtime.pendingExitVelocity = initialVelocity.coerceAtLeast(0f)
        runtime.activeAnimJob?.cancel()
        runtime.activeAnimJob = null
        // Notify parent immediately so the top-right "⋮" button un-highlights on frame 0
        latestOnDismiss()
    }

    fun settleSheetDrag(velocityY: Float) {
        if (!latestVisible) return
        val current = offsetY
        if (current > dismissThresholdPx || (current > 24f && velocityY > 950f)) {
            requestDismiss(initialVelocity = velocityY.coerceAtLeast(0f))
        } else {
            runtime.activeAnimJob?.cancel()
            runtime.activeAnimJob = scope.launch {
                animate(
                    initialValue = offsetY,
                    targetValue = 0f,
                    initialVelocity = velocityY.coerceIn(-4000f, 1200f),
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = 520f * latestSpeed,
                        visibilityThreshold = 1f
                    )
                ) { value, _ ->
                    offsetY = value.coerceAtLeast(0f)
                }
                offsetY = 0f
            }
        }
    }

    LaunchedEffect(visible) {
        runtime.activeAnimJob?.cancel()
        runtime.activeAnimJob = null
        if (visible) {
            runtime.pendingExitVelocity = 0f
            runtime.bodyDraggingSheet = false
            runtime.gestureConsumedInnerScroll = false
            val fullHeight = sheetHeightPx.coerceAtLeast(defaultSheetHeightPx)
            if (!isMounted) {
                showQuickSettings = false
                offsetY = fullHeight
                isMounted = true
                latestOnMountedChanged(true)
            }
            val start = offsetY.coerceIn(0f, fullHeight)
            val frac = (start / fullHeight.coerceAtLeast(1f)).coerceIn(0.30f, 1f)
            val dur = (enterAnimMs() * frac).toInt().coerceAtLeast(80)
            val job = launch {
                animate(
                    initialValue = start,
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = dur, easing = SheetEnterEasing)
                ) { value, _ ->
                    offsetY = value
                }
                offsetY = 0f
            }
            runtime.activeAnimJob = job
            job.join()
        } else if (isMounted) {
            runtime.bodyDraggingSheet = false
            val target = sheetHeightPx.coerceAtLeast(defaultSheetHeightPx)
            val start = offsetY.coerceIn(0f, target)
            val exitVel = runtime.pendingExitVelocity
            runtime.pendingExitVelocity = 0f
            if (start < target - 1f) {
                if (exitVel > 200f) {
                    animate(
                        initialValue = start,
                        targetValue = target,
                        initialVelocity = exitVel.coerceAtMost(4800f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 440f * latestSpeed,
                            visibilityThreshold = 1f
                        )
                    ) { value, _ ->
                        offsetY = value
                    }
                } else {
                    val frac = ((target - start) / target.coerceAtLeast(1f)).coerceIn(0.25f, 1f)
                    val dur = (exitAnimMs() * frac).toInt().coerceAtLeast(70)
                    animate(
                        initialValue = start,
                        targetValue = target,
                        animationSpec = tween(durationMillis = dur, easing = SheetExitEasing)
                    ) { value, _ ->
                        offsetY = value
                    }
                }
            }
            offsetY = target
            showQuickSettings = false
            runtime.headerCoords = null
            runtime.bodyCoords = null
            isMounted = false
            latestOnMountedChanged(false)
        }
    }

    BackHandler(enabled = visible) {
        if (showQuickSettings) showQuickSettings = false else requestDismiss()
    }

    if (isMounted) {
        val sheetCorner = (adaptiveCornerDp(themeConfig) + 4.dp).coerceIn(14.dp, 30.dp)
        val sheetShape = RoundedCornerShape(topStart = sheetCorner, topEnd = sheetCorner)
        val chipCorner = adaptiveChipCornerDp(themeConfig)
        val badgeColor = formatBadgeColor(document.format)
        val badgeShape = adaptiveBadgeShape(themeConfig)
        val dateText = remember(document.lastModifiedMs) {
            if (document.lastModifiedMs > 0L) {
                SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(document.lastModifiedMs))
            } else null
        }
        val sizeBytes = workingFileSizeBytes.takeIf { it > 0L } ?: document.sizeBytes
        val subtitleText = remember(dateText, sizeBytes, pageSummary) {
            buildList {
                if (dateText != null) add(dateText)
                if (sizeBytes > 0L) add(formatSize(sizeBytes))
                if (!pageSummary.isNullOrBlank()) add(pageSummary)
            }.joinToString(" • ")
        }
        val bodyScrollState = rememberScrollState()

        val sheetNestedScroll = remember(bodyScrollState) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (!latestVisible || source != NestedScrollSource.UserInput) return Offset.Zero
                    val dy = available.y
                    if (runtime.bodyDraggingSheet && dy < 0f && offsetY > 0f) {
                        runtime.activeAnimJob?.cancel()
                        runtime.activeAnimJob = null
                        val cur = offsetY
                        val next = (cur + dy).coerceAtLeast(0f)
                        offsetY = next
                        return Offset(0f, next - cur)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    if (!latestVisible || source != NestedScrollSource.UserInput) return Offset.Zero
                    if (abs(consumed.y) > 0.5f) {
                        // User scrolled inner content in this gesture — never transition mid-gesture into sheet dismissal!
                        runtime.gestureConsumedInnerScroll = true
                        runtime.bodyDraggingSheet = false
                        return Offset.Zero
                    }
                    val dy = available.y
                    if (dy > 0f &&
                        bodyScrollState.value == 0 &&
                        runtime.gestureStartedAtTop &&
                        !runtime.gestureConsumedInnerScroll
                    ) {
                        runtime.activeAnimJob?.cancel()
                        runtime.activeAnimJob = null
                        runtime.bodyDraggingSheet = true
                        offsetY = (offsetY + dy).coerceAtLeast(0f)
                        return Offset(0f, dy)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (!latestVisible) return Velocity.Zero
                    if (runtime.bodyDraggingSheet) {
                        runtime.bodyDraggingSheet = false
                        val vy = runtime.bodyVelocityTracker.calculateVelocity().y
                        settleSheetDrag(vy)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!visible) {
                        // Swallow all pointer input while animating closed so stray taps cannot interfere
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            // Scrim opacity locked continuously to the sheet's slide progress (0 = offscreen, 1 = fully open)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val h = sheetHeightPx.coerceAtLeast(1f)
                        val progress = (1f - offsetY / h).coerceIn(0f, 1f)
                        alpha = progress
                    }
                    .background(Color.Black.copy(alpha = if (isDarkSurface) 0.56f else 0.38f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = visible,
                        onClick = { requestDismiss() }
                    )
            )

            // Full-height continuous slide sheet (0 -> 100% height off-screen, momentum-preserving)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (sz.height > 0) sheetHeightPx = sz.height.toFloat()
                    }
                    .graphicsLayer {
                        translationY = offsetY.coerceAtLeast(0f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = visible,
                        onClick = {}
                    )
            ) {
                GlassSurface(
                    darkSurfaceOverride = isDarkSurface,
                    shape = sheetShape,
                    cornerRadius = sheetCorner,
                    enableLens = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                ) {
                    val fg = LocalContentColor.current
                    val secondaryFg = fg.copy(alpha = 0.66f)
                    val accent = MaterialTheme.colorScheme.primary
                    val tileBg = when (themeConfig.style) {
                        UiStyle.LIQUID_GLASS -> fg.copy(alpha = if (isDarkSurface) 0.10f else 0.07f)
                        UiStyle.MATERIAL_3_EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                        UiStyle.FLUENT_2 -> fg.copy(alpha = 0.08f)
                        UiStyle.AMOLED_MINIMAL -> Color.White.copy(alpha = 0.08f)
                        UiStyle.CLASSIC_LITE -> fg.copy(alpha = 0.06f)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .nestedScroll(sheetNestedScroll)
                    ) {
                        // Swipe-down drag zone: white handle pill + file header (root-space tracking for zero jitter)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { runtime.headerCoords = it }
                                .pointerInput(visible) {
                                    if (!visible) return@pointerInput
                                    val tracker = VelocityTracker()
                                    fun toRootY(pos: Offset): Float =
                                        runtime.headerCoords?.takeIf { it.isAttached }?.localToRoot(pos)?.y ?: pos.y
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var lastRootY = toRootY(down.position)
                                        tracker.resetTracking()
                                        tracker.addPosition(down.uptimeMillis, Offset(0f, lastRootY))
                                        var dragged = false
                                        val slopChange = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                                            dragged = true
                                            runtime.activeAnimJob?.cancel()
                                            runtime.activeAnimJob = null
                                            val curRootY = toRootY(change.position)
                                            lastRootY = curRootY
                                            tracker.addPosition(change.uptimeMillis, Offset(0f, curRootY))
                                            offsetY = (offsetY + overSlop).coerceAtLeast(0f)
                                            change.consume()
                                        }
                                        if (slopChange != null) {
                                            val completed = verticalDrag(slopChange.id) { change ->
                                                val curRootY = toRootY(change.position)
                                                val dy = curRootY - lastRootY
                                                lastRootY = curRootY
                                                tracker.addPosition(change.uptimeMillis, Offset(0f, curRootY))
                                                offsetY = (offsetY + dy).coerceAtLeast(0f)
                                                change.consume()
                                            }
                                            if (dragged) {
                                                val vy = if (completed) tracker.calculateVelocity().y else 0f
                                                settleSheetDrag(vy)
                                            }
                                        }
                                    }
                                }
                                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Generous touch area for the drag handle pill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(fg.copy(alpha = 0.34f))
                                )
                            }

                            // Header: Format Badge + File name + Metadata + Favorite Star
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(badgeShape)
                                        .background(badgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = document.format.extension.uppercase().take(4).ifBlank { "DOC" },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = document.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subtitleText.isNotEmpty()) {
                                        Text(
                                            text = subtitleText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = onToggleFavorite) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = "Избранное",
                                        tint = if (isFavorite) Color(0xFFF59E0B) else secondaryFg
                                    )
                                }
                            }
                        }

                        // Scrollable actions / quick settings body
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { runtime.bodyCoords = it }
                                .pointerInput(bodyScrollState) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (!latestVisible) continue
                                            val primary = event.changes.firstOrNull() ?: continue
                                            if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                                                runtime.gestureStartedAtTop = bodyScrollState.value == 0
                                                runtime.gestureConsumedInnerScroll = false
                                                runtime.bodyDraggingSheet = false
                                                runtime.bodyVelocityTracker.resetTracking()
                                            }
                                            if (primary.pressed) {
                                                val rootY = runtime.bodyCoords
                                                    ?.takeIf { it.isAttached }
                                                    ?.localToRoot(primary.position)?.y
                                                    ?: primary.position.y
                                                runtime.bodyVelocityTracker.addPosition(
                                                    primary.uptimeMillis,
                                                    Offset(0f, rootY)
                                                )
                                            }
                                        }
                                    }
                                }
                                .verticalScroll(bodyScrollState)
                                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {

                        // 4 Quick Action Square Tiles (Print / Save As / Quick Settings / Share)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ViewerMenuQuickTile(
                                icon = Icons.Rounded.Print,
                                label = "Печать",
                                busy = isPrintPreparing,
                                active = false,
                                tileBg = tileBg,
                                fg = fg,
                                accent = accent,
                                isLiquidGlass = themeConfig.style == UiStyle.LIQUID_GLASS,
                                cornerDp = chipCorner,
                                modifier = Modifier.weight(1f),
                                onClick = onPrint
                            )
                            ViewerMenuQuickTile(
                                icon = Icons.Rounded.SaveAs,
                                label = "Сохранить",
                                busy = false,
                                active = false,
                                tileBg = tileBg,
                                fg = fg,
                                accent = accent,
                                isLiquidGlass = themeConfig.style == UiStyle.LIQUID_GLASS,
                                cornerDp = chipCorner,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onDismiss()
                                    onSaveAs()
                                }
                            )
                            ViewerMenuQuickTile(
                                icon = Icons.Rounded.Tune,
                                label = "Настройки",
                                busy = false,
                                active = showQuickSettings,
                                tileBg = tileBg,
                                fg = fg,
                                accent = accent,
                                isLiquidGlass = themeConfig.style == UiStyle.LIQUID_GLASS,
                                cornerDp = chipCorner,
                                modifier = Modifier.weight(1f),
                                onClick = { showQuickSettings = !showQuickSettings }
                            )
                            ViewerMenuQuickTile(
                                icon = Icons.Rounded.Share,
                                label = "Поделиться",
                                busy = false,
                                active = false,
                                tileBg = tileBg,
                                fg = fg,
                                accent = accent,
                                isLiquidGlass = themeConfig.style == UiStyle.LIQUID_GLASS,
                                cornerDp = chipCorner,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onDismiss()
                                    onShare()
                                }
                            )
                        }

                        HorizontalDivider(color = fg.copy(alpha = 0.10f))

                        // Switchable body: Quick Settings vs Actions List
                        AnimatedContent(
                            targetState = showQuickSettings,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                            label = "viewerMenuBody"
                        ) { inQuickSettings ->
                            if (inQuickSettings) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Режим чтения",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryFg
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val modes = listOf(
                                            PageReadingMode.ORIGINAL to "Светлая",
                                            PageReadingMode.SMART_DARK to "Smart Dark",
                                            PageReadingMode.SEPIA to "Сепия"
                                        )
                                        modes.forEach { (mode, label) ->
                                            val selected = themeConfig.pageMode == mode
                                            val shape = RoundedCornerShape(chipCorner)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(shape)
                                                    .background(if (selected) accent else tileBg)
                                                    .clickable { onUpdateTheme { it.copy(pageMode = mode) } }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else fg,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Стиль приложения",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryFg
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        UiStyle.entries.forEach { st ->
                                            val selected = themeConfig.style == st
                                            val shape = RoundedCornerShape(chipCorner)
                                            Box(
                                                modifier = Modifier
                                                    .clip(shape)
                                                    .background(if (selected) accent else tileBg)
                                                    .clickable { onUpdateTheme { it.copy(style = st) } }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = st.labelRu,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else fg
                                                )
                                            }
                                        }
                                    }

                                    if (document.format.isTextEditable) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Размер шрифта: ${themeConfig.defaultDocFontSizeSp} sp",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = fg
                                            )
                                            Slider(
                                                value = themeConfig.defaultDocFontSizeSp.toFloat(),
                                                onValueChange = { v ->
                                                    onUpdateTheme { it.copy(defaultDocFontSizeSp = v.toInt().coerceIn(12, 28)) }
                                                },
                                                valueRange = 12f..28f,
                                                modifier = Modifier.width(155.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Управление одной рукой",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = fg
                                            )
                                            Text(
                                                text = "Все кнопки в нижней панели",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = secondaryFg
                                            )
                                        }
                                        AdaptiveSwitch(
                                            checked = themeConfig.viewerOneHandMode,
                                            onCheckedChange = { checked ->
                                                onUpdateTheme { it.copy(viewerOneHandMode = checked) }
                                            }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Полный экран при открытии",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = fg
                                            )
                                            Text(
                                                text = "Скрывать панели автоматически",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = secondaryFg
                                            )
                                        }
                                        AdaptiveSwitch(
                                            checked = themeConfig.viewerStartImmersive,
                                            onCheckedChange = { checked ->
                                                onUpdateTheme { it.copy(viewerStartImmersive = checked) }
                                            }
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    // Format-specific actions
                                    if (document.format == DocumentFormat.PDF && hasPdfSession) {
                                        ViewerMenuActionRow(
                                            icon = Icons.Rounded.Image,
                                            label = "PDF в изображения",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onOpenPdfTool(PdfToolkitTool.PDF_TO_IMAGES)
                                            }
                                        )
                                        ViewerMenuActionRow(
                                            icon = Icons.AutoMirrored.Rounded.MergeType,
                                            label = "Слияние PDF-файлов",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onOpenPdfTool(PdfToolkitTool.MERGE_PDF)
                                            }
                                        )
                                        ViewerMenuActionRow(
                                            icon = Icons.AutoMirrored.Rounded.CallSplit,
                                            label = "Разделение PDF-файлов",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onOpenPdfTool(PdfToolkitTool.SPLIT_PDF)
                                            }
                                        )
                                        HorizontalDivider(
                                            color = fg.copy(alpha = 0.08f),
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                        ViewerMenuActionRow(
                                            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                            label = "Перейти на страницу",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onPdfGoToPage()
                                            }
                                        )
                                        ViewerMenuActionRow(
                                            icon = Icons.Rounded.Search,
                                            label = "Поиск по тексту PDF",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onPdfSearch()
                                            }
                                        )
                                        ViewerMenuActionRow(
                                            icon = Icons.Rounded.Draw,
                                            label = "Аннотации и выделение",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onPdfAnnotations()
                                            }
                                        )
                                    } else if (document.format.isOffice && hasOfficeInfo) {
                                        ViewerMenuActionRow(
                                            icon = Icons.Rounded.PictureAsPdf,
                                            label = "Конвертировать в PDF",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onOfficeConvertToPdf()
                                            }
                                        )
                                        if (canSlideShow) {
                                            ViewerMenuActionRow(
                                                icon = Icons.Rounded.PlayArrow,
                                                label = "Режим презентации",
                                                fg = fg,
                                                cornerDp = chipCorner,
                                                onClick = {
                                                    onDismiss()
                                                    onOfficeSlideShow()
                                                }
                                            )
                                        }
                                        if (canEdit) {
                                            ViewerMenuActionRow(
                                                icon = Icons.Rounded.Edit,
                                                label = "Редактировать документ",
                                                fg = fg,
                                                cornerDp = chipCorner,
                                                onClick = {
                                                    onDismiss()
                                                    onStartEdit()
                                                }
                                            )
                                        }
                                    } else if (document.format.isTextEditable) {
                                        ViewerMenuActionRow(
                                            icon = Icons.Rounded.FormatSize,
                                            label = "Шрифт и типографика",
                                            fg = fg,
                                            cornerDp = chipCorner,
                                            onClick = {
                                                onDismiss()
                                                onOpenTextTypography()
                                            }
                                        )
                                        if (canEdit) {
                                            ViewerMenuActionRow(
                                                icon = Icons.Rounded.Edit,
                                                label = "Редактировать текст",
                                                fg = fg,
                                                cornerDp = chipCorner,
                                                onClick = {
                                                    onDismiss()
                                                    onStartEdit()
                                                }
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        color = fg.copy(alpha = 0.08f),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )

                                    ViewerMenuActionRow(
                                        icon = Icons.Rounded.Fullscreen,
                                        label = "Скрыть панели (Полный экран)",
                                        fg = fg,
                                        cornerDp = chipCorner,
                                        onClick = {
                                            onDismiss()
                                            onHideHud()
                                        }
                                    )
                                    ViewerMenuActionRow(
                                        icon = Icons.Rounded.Info,
                                        label = "Данные",
                                        fg = fg,
                                        cornerDp = chipCorner,
                                        onClick = {
                                            onDismiss()
                                            onShowFileInfo()
                                        }
                                    )
                                    ViewerMenuActionRow(
                                        icon = Icons.Rounded.DeleteOutline,
                                        label = "Убрать из недавних",
                                        fg = MaterialTheme.colorScheme.error,
                                        cornerDp = chipCorner,
                                        onClick = {
                                            onDismiss()
                                            onRemoveRecent()
                                        }
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerMenuQuickTile(
    icon: ImageVector,
    label: String,
    busy: Boolean,
    active: Boolean,
    tileBg: Color,
    fg: Color,
    accent: Color,
    isLiquidGlass: Boolean,
    cornerDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(cornerDp.coerceIn(10.dp, 18.dp))
    val containerBg = if (active) accent else tileBg
    val iconTint = if (active) MaterialTheme.colorScheme.onPrimary else fg
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(shape)
                .background(containerBg)
                .then(
                    if (isLiquidGlass && !active) {
                        Modifier.border(0.75.dp, fg.copy(alpha = 0.16f), shape)
                    } else Modifier
                )
                .clickable(enabled = !busy, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = iconTint
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) accent else fg.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ViewerMenuActionRow(
    icon: ImageVector,
    label: String,
    fg: Color,
    cornerDp: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerDp.coerceIn(8.dp, 16.dp)))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg.copy(alpha = 0.88f),
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ViewerFileInfoDialog(
    document: DocumentItem,
    workingFileSizeBytes: Long,
    pageSummary: String?,
    isEncrypted: Boolean,
    themeConfig: AppThemeConfig,
    onDismiss: () -> Unit
) {
    val modifiedText = remember(document.lastModifiedMs) {
        if (document.lastModifiedMs > 0L) {
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(document.lastModifiedMs))
        } else "Неизвестно"
    }
    val sizeBytes = workingFileSizeBytes.takeIf { it > 0L } ?: document.sizeBytes
    val sourceText = when (val src = document.source) {
        is DocumentSource.LocalFile -> src.path
        is DocumentSource.ContentUri -> src.uriString
    }

    AdaptiveDialog(
        title = "Данные о файле",
        subtitle = document.displayName,
        icon = Icons.Rounded.Info,
        onDismissRequest = onDismiss,
        actions = {
            Button(
                shape = RoundedCornerShape(adaptiveChipCornerDp(themeConfig)),
                onClick = onDismiss
            ) {
                Text("Закрыть")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoRow("Формат", document.format.extension.uppercase().ifBlank { "Неизвестно" })
            InfoRow("Размер", if (sizeBytes > 0L) formatSize(sizeBytes) else "Неизвестно")
            if (!pageSummary.isNullOrBlank()) {
                InfoRow("Объём", pageSummary)
            }
            InfoRow("Изменён", modifiedText)
            InfoRow("Защита паролем", if (isEncrypted) "Да" else "Нет")
            InfoRow("Источник", sourceText)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}
