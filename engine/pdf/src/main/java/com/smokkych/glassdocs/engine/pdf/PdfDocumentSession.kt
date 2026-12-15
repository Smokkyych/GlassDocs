package com.smokkych.glassdocs.engine.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.core.graphics.createBitmap
import io.legere.pdfiumandroid.PdfDocument
import io.legere.pdfiumandroid.PdfPage
import io.legere.pdfiumandroid.PdfTextPage
import io.legere.pdfiumandroid.PdfiumCore
import io.legere.pdfiumandroid.api.Bookmark
import io.legere.pdfiumandroid.api.PdfPasswordException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext

/**
 * Stage 2 PDF engine backed by PDFium (io.legere:pdfiumandroid, 16 KB aligned).
 * Supports high-DPI zoomed rendering, password-protected PDFs, table of contents (TOC),
 * full-text search with bounding rectangles, and touch-based text selection.
 */
class PdfDocumentSession private constructor(
    private val appContext: Context,
    val file: File,
    val password: String?,
    private val core: PdfiumCore,
    private var pfd: ParcelFileDescriptor,
    private var document: PdfDocument
) : Closeable {

    private val mutex = Mutex()
    private val closeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val closeScheduled = AtomicBoolean(false)

    @Volatile
    private var closed = false

    @Volatile
    var pageCount: Int = document.getPageCount()
        private set

    @Volatile
    var version: Int = 0
        private set

    private val pageSizeCache = ConcurrentHashMap<Int, PdfPageSize>()

    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 6L)
        .toInt()
        .coerceIn(12 * 1024, 64 * 1024)

    private val pageCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun getPageSize(pageIndex: Int): PdfPageSize = withContext(Dispatchers.IO) {
        pageSizeCache[pageIndex]?.let { return@withContext it }
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock PdfPageSize(595f, 842f)
            pageSizeCache[pageIndex]?.let { return@withLock it }
            document.openPage(pageIndex)?.use { page ->
                val w = page.getPageWidthPoint().coerceAtLeast(1).toFloat()
                val h = page.getPageHeightPoint().coerceAtLeast(1).toFloat()
                PdfPageSize(w, h).also { pageSizeCache[pageIndex] = it }
            } ?: PdfPageSize(595f, 842f)
        }
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap = withContext(Dispatchers.IO) {
        val clampedWidth = targetWidthPx.coerceIn(256, 1800)
        // Quantize width slightly to improve cache hit rate
        val bucketWidth = ((clampedWidth + 31) / 32) * 32
        val cacheKey = "${version}_${pageIndex}_$bucketWidth"
        pageCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }

        mutex.withLock {
            check(!closed) { "PDF session closed" }
            require(pageIndex in 0 until pageCount) { "PDF page index out of bounds: $pageIndex / $pageCount" }
            pageCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
            val page = document.openPage(pageIndex) ?: error("Unable to open PDF page $pageIndex")
            page.use { p ->
                val widthPt = p.getPageWidthPoint().coerceAtLeast(1).toFloat()
                val heightPt = p.getPageHeightPoint().coerceAtLeast(1).toFloat()
                pageSizeCache[pageIndex] = PdfPageSize(widthPt, heightPt)

                val aspect = heightPt / widthPt
                val heightPx = (bucketWidth * aspect).toInt().coerceIn(1, 3200)
                val bitmap = createBitmap(bucketWidth, heightPx)
                bitmap.eraseColor(Color.WHITE)
                p.renderPageBitmap(
                    bitmap,
                    0,
                    0,
                    bucketWidth,
                    heightPx,
                    true,   // renderAnnot
                    false,  // textMask
                    Color.WHITE,
                    Color.WHITE
                )
                pageCache.put(cacheKey, bitmap)
                bitmap
            }
        }
    }

    /**
     * Renders a page for high-DPI export (up to 2600px wide) without clamping to viewer width
     * or polluting the interactive [pageCache]. Caller owns the returned [Bitmap] and should recycle it.
     */
    suspend fun renderPageForExport(pageIndex: Int, targetWidthPx: Int): Bitmap = withContext(Dispatchers.IO) {
        val widthPx = targetWidthPx.coerceIn(256, 2600)
        mutex.withLock {
            check(!closed) { "PDF session closed" }
            require(pageIndex in 0 until pageCount) { "PDF page index out of bounds: $pageIndex / $pageCount" }
            val page = document.openPage(pageIndex) ?: error("Unable to open PDF page $pageIndex")
            page.use { p ->
                val widthPt = p.getPageWidthPoint().coerceAtLeast(1).toFloat()
                val heightPt = p.getPageHeightPoint().coerceAtLeast(1).toFloat()
                val aspect = heightPt / widthPt
                val heightPx = (widthPx * aspect).toInt().coerceIn(1, 4096)
                val bitmap = createBitmap(widthPx, heightPx)
                bitmap.eraseColor(Color.WHITE)
                p.renderPageBitmap(
                    bitmap,
                    0,
                    0,
                    widthPx,
                    heightPx,
                    true,   // renderAnnot
                    false,  // textMask
                    Color.WHITE,
                    Color.WHITE
                )
                bitmap
            }
        }
    }

    /**
     * Renders ONLY the visible normalized [region] of [pageIndex] at native 1:1 physical screen
     * resolution, keeping bitmap memory bounded (<= 16 MB) while achieving vector-sharp text up to 1000% zoom.
     */
    suspend fun renderPageRegion(
        pageIndex: Int,
        region: PdfNormRect,
        targetWidthPx: Int,
        targetHeightPx: Int
    ): PdfRenderedTile? = withContext(Dispatchers.IO) {
        val r = region.normalized()
        if (r.width < 0.002f || r.height < 0.002f) return@withContext null

        // Cap tile dimensions to <= 2048px (<= 16 MB ARGB_8888) to prevent OOM churn on zoom/pan
        val maxDim = 2048
        var tileW = targetWidthPx.coerceAtLeast(32)
        var tileH = targetHeightPx.coerceAtLeast(32)
        if (tileW > maxDim || tileH > maxDim) {
            val down = minOf(maxDim.toFloat() / tileW, maxDim.toFloat() / tileH)
            tileW = (tileW * down).toInt().coerceAtLeast(32)
            tileH = (tileH * down).toInt().coerceAtLeast(32)
        }

        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock null
            val page = document.openPage(pageIndex) ?: return@withLock null
            page.use { p ->
                val fullW = kotlin.math.round(tileW / r.width).toInt().coerceAtLeast(tileW)
                val fullH = kotlin.math.round(tileH / r.height).toInt().coerceAtLeast(tileH)
                val startX = -kotlin.math.round(r.left * fullW).toInt()
                val startY = -kotlin.math.round(r.top * fullH).toInt()

                val bitmap = createBitmap(tileW, tileH)
                bitmap.eraseColor(Color.WHITE)
                p.renderPageBitmap(
                    bitmap,
                    startX,
                    startY,
                    fullW,
                    fullH,
                    true,   // renderAnnot
                    false,  // textMask
                    Color.WHITE,
                    Color.WHITE
                )
                PdfRenderedTile(bitmap = bitmap, region = r, version = version)
            }
        }
    }

    suspend fun getTableOfContents(): List<PdfBookmark> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed) return@withLock emptyList()
            val out = mutableListOf<PdfBookmark>()
            fun walk(nodes: List<Bookmark>, depth: Int) {
                for (node in nodes) {
                    val title = node.title?.trim().orEmpty()
                    val idx = node.pageIdx.toInt()
                    if (title.isNotEmpty() && idx in 0 until pageCount) {
                        out.add(PdfBookmark(title = title, pageIndex = idx, depth = depth))
                    }
                    if (node.children.isNotEmpty()) {
                        walk(node.children, (depth + 1).coerceAtMost(5))
                    }
                }
            }
            runCatching { walk(document.getTableOfContents(), 0) }
            out
        }
    }

    suspend fun searchText(query: String, maxMatches: Int = 250): List<PdfSearchMatch> = withContext(Dispatchers.IO) {
        val needle = query.trim()
        if (needle.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<PdfSearchMatch>()
        val total = pageCount
        for (pageIndex in 0 until total) {
            coroutineContext.ensureActive()
            if (results.size >= maxMatches) break

            mutex.withLock {
                if (closed) return@withContext results
                document.openPage(pageIndex)?.use { page ->
                    val widthPt = page.getPageWidthPoint().coerceAtLeast(1).toFloat()
                    val heightPt = page.getPageHeightPoint().coerceAtLeast(1).toFloat()
                    val devW = COORD_SPACE
                    val devH = (COORD_SPACE * (heightPt / widthPt)).toInt().coerceAtLeast(1)

                    page.openTextPage().use { textPage ->
                        val charCountTotal = textPage.textPageCountChars()
                        if (charCountTotal <= 0) return@use

                        textPage.findStart(needle, emptySet(), 0)?.use { find ->
                            while (results.size < maxMatches && find.findNext()) {
                                val startIdx = find.getSchResultIndex()
                                val matchLen = find.getSchCount()
                                if (startIdx < 0 || matchLen <= 0) continue

                                val rects = extractNormalizedRects(page, textPage, startIdx, matchLen, devW, devH)
                                val snippetStart = (startIdx - 28).coerceAtLeast(0)
                                val snippetLen = (matchLen + 56).coerceAtMost(charCountTotal - snippetStart)
                                val snippet = runCatching {
                                    textPage.textPageGetText(snippetStart, snippetLen)
                                        ?.replace('\r', ' ')
                                        ?.replace('\n', ' ')
                                        ?.replace(Regex("\\s+"), " ")
                                        ?.trim()
                                        .orEmpty()
                                }.getOrDefault(needle)

                                results.add(
                                    PdfSearchMatch(
                                        pageIndex = pageIndex,
                                        charIndex = startIdx,
                                        charCount = matchLen,
                                        snippet = snippet,
                                        rects = rects
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        results
    }

    /**
     * Selects the word around a normalized tap coordinate (0..1).
     */
    suspend fun selectWordAt(pageIndex: Int, xNorm: Float, yNorm: Float): PdfTextSelection? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (closed || pageIndex !in 0 until pageCount) return@withLock null
                document.openPage(pageIndex)?.use { page ->
                    val widthPt = page.getPageWidthPoint().coerceAtLeast(1).toFloat()
                    val heightPt = page.getPageHeightPoint().coerceAtLeast(1).toFloat()
                    val devW = COORD_SPACE
                    val devH = (COORD_SPACE * (heightPt / widthPt)).toInt().coerceAtLeast(1)

                    val pagePt = page.mapDeviceCoordsToPage(
                        0, 0, devW, devH, 0,
                        (xNorm.coerceIn(0f, 1f) * devW).toInt(),
                        (yNorm.coerceIn(0f, 1f) * devH).toInt()
                    )

                    page.openTextPage().use { textPage ->
                        val totalChars = textPage.textPageCountChars()
                        if (totalChars <= 0) return@use null
                        val hit = textPage.textPageGetCharIndexAtPos(
                            pagePt.x.toDouble(),
                            pagePt.y.toDouble(),
                            16.0,
                            16.0
                        )
                        if (hit !in 0 until totalChars) return@use null

                        var start = hit
                        var end = hit
                        while (start > 0 && !isWordBoundary(textPage.textPageGetUnicode(start - 1))) {
                            start--
                        }
                        while (end < totalChars - 1 && !isWordBoundary(textPage.textPageGetUnicode(end + 1))) {
                            end++
                        }
                        val count = (end - start + 1).coerceAtLeast(1)
                        val text = textPage.textPageGetText(start, count)?.trim().orEmpty()
                        if (text.isEmpty()) return@use null
                        val rects = extractNormalizedRects(page, textPage, start, count, devW, devH)
                        if (rects.isEmpty()) return@use null
                        PdfTextSelection(pageIndex = pageIndex, text = text, rects = rects)
                    }
                }
            }
        }

    /**
     * Selects a range of text between two normalized points (drag selection or highlighter sweep).
     */
    suspend fun selectTextRange(
        pageIndex: Int,
        startXNorm: Float,
        startYNorm: Float,
        endXNorm: Float,
        endYNorm: Float
    ): PdfTextSelection? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock null
            document.openPage(pageIndex)?.use { page ->
                val widthPt = page.getPageWidthPoint().coerceAtLeast(1).toFloat()
                val heightPt = page.getPageHeightPoint().coerceAtLeast(1).toFloat()
                val devW = COORD_SPACE
                val devH = (COORD_SPACE * (heightPt / widthPt)).toInt().coerceAtLeast(1)

                val p1 = page.mapDeviceCoordsToPage(
                    0, 0, devW, devH, 0,
                    (startXNorm.coerceIn(0f, 1f) * devW).toInt(),
                    (startYNorm.coerceIn(0f, 1f) * devH).toInt()
                )
                val p2 = page.mapDeviceCoordsToPage(
                    0, 0, devW, devH, 0,
                    (endXNorm.coerceIn(0f, 1f) * devW).toInt(),
                    (endYNorm.coerceIn(0f, 1f) * devH).toInt()
                )

                page.openTextPage().use { textPage ->
                    val totalChars = textPage.textPageCountChars()
                    if (totalChars <= 0) return@use null

                    var idx1 = findNearestChar(textPage, p1.x.toDouble(), p1.y.toDouble())
                    var idx2 = findNearestChar(textPage, p2.x.toDouble(), p2.y.toDouble())
                    if (idx1 < 0 && idx2 < 0) return@use null
                    if (idx1 < 0) idx1 = idx2
                    if (idx2 < 0) idx2 = idx1

                    val start = minOf(idx1, idx2).coerceIn(0, totalChars - 1)
                    val end = maxOf(idx1, idx2).coerceIn(start, totalChars - 1)
                    val count = (end - start + 1).coerceAtLeast(1)

                    val text = textPage.textPageGetText(start, count)
                        ?.replace("\r\n", "\n")
                        ?.trim()
                        .orEmpty()
                    if (text.isEmpty()) return@use null

                    val rects = extractNormalizedRects(page, textPage, start, count, devW, devH)
                    if (rects.isEmpty()) return@use null
                    PdfTextSelection(pageIndex = pageIndex, text = text, rects = rects)
                }
            }
        }
    }

    suspend fun extractPageText(pageIndex: Int): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock ""
            document.openPage(pageIndex)?.use { page ->
                page.openTextPage().use { textPage ->
                    val count = textPage.textPageCountChars()
                    if (count <= 0) "" else textPage.textPageGetText(0, count)?.trim().orEmpty()
                }
            } ?: ""
        }
    }

    /**
     * Reopens the underlying PDFium document after PDFBox writes annotations to [file].
     */
    suspend fun reload() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed) return@withLock
            val newPfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val newDoc = try {
                if (password.isNullOrEmpty()) core.newDocument(newPfd)
                else core.newDocument(newPfd, password)
            } catch (e: Throwable) {
                runCatching { newPfd.close() }
                throw e
            }
            val oldDoc = document
            val oldPfd = pfd
            document = newDoc
            pfd = newPfd
            pageCount = newDoc.getPageCount()
            pageSizeCache.clear()
            pageCache.evictAll()
            version++
            runCatching { oldDoc.close() }
            runCatching { oldPfd.close() }
        }
    }

    override fun close() {
        closed = true
        pageCache.evictAll()
        pageSizeCache.clear()
        if (closeScheduled.compareAndSet(false, true)) {
            closeScope.launch {
                mutex.withLock {
                    runCatching { document.close() }
                    runCatching { pfd.close() }
                }
            }
        }
    }

    private fun findNearestChar(textPage: PdfTextPage, pageX: Double, pageY: Double): Int {
        for (tol in doubleArrayOf(12.0, 28.0, 56.0)) {
            val idx = textPage.textPageGetCharIndexAtPos(pageX, pageY, tol, tol)
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun extractNormalizedRects(
        page: PdfPage,
        textPage: PdfTextPage,
        startIndex: Int,
        count: Int,
        devW: Int,
        devH: Int
    ): List<PdfNormRect> {
        val rectCount = textPage.textPageCountRects(startIndex, count)
        if (rectCount <= 0) return emptyList()
        val list = ArrayList<PdfNormRect>(rectCount)
        val wF = devW.toFloat()
        val hF = devH.toFloat()
        for (i in 0 until rectCount) {
            val pageRect = textPage.textPageGetRect(i) ?: continue
            val devRect = page.mapRectToDevice(0, 0, devW, devH, 0, pageRect)
            val norm = PdfNormRect(
                left = devRect.left / wF,
                top = devRect.top / hF,
                right = devRect.right / wF,
                bottom = devRect.bottom / hF
            ).normalized()
            if (norm.width > 0.001f && norm.height > 0.001f) {
                list.add(norm)
            }
        }
        return list
    }

    private fun isWordBoundary(ch: Char): Boolean {
        return ch.isWhitespace() || ch in ".,;:!?()[]{}\"'«»—–/\\|<>@#$%^&*+=~"
    }

    companion object {
        private const val COORD_SPACE = 10000

        suspend fun open(
            context: Context,
            file: File,
            password: String? = null
        ): PdfOpenResult {
            var openedPfd: ParcelFileDescriptor? = null
            var openedDoc: PdfDocument? = null
            var createdSession: PdfDocumentSession? = null
            return try {
                withContext(Dispatchers.IO) {
                    val appCtx = context.applicationContext
                    val core = PdfiumCore(appCtx)
                    val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    openedPfd = pfd
                    val doc = if (password.isNullOrEmpty()) {
                        core.newDocument(pfd)
                    } else {
                        core.newDocument(pfd, password)
                    }
                    openedDoc = doc
                    coroutineContext.ensureActive()
                    val session = PdfDocumentSession(
                        appContext = appCtx,
                        file = file,
                        password = password,
                        core = core,
                        pfd = pfd,
                        document = doc
                    )
                    // Transfer ownership to session so cancellation during withContext handoff still closes it cleanly
                    createdSession = session
                    openedDoc = null
                    openedPfd = null
                    PdfOpenResult.Success(session)
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                createdSession?.close()
                runCatching { openedDoc?.close() }
                runCatching { openedPfd?.close() }
                throw ce
            } catch (e: PdfPasswordException) {
                runCatching { openedDoc?.close() }
                runCatching { openedPfd?.close() }
                PdfOpenResult.PasswordRequired(wrongPassword = !password.isNullOrEmpty())
            } catch (e: IOException) {
                runCatching { openedDoc?.close() }
                runCatching { openedPfd?.close() }
                val msg = e.message.orEmpty()
                if (msg.contains("password", ignoreCase = true)) {
                    PdfOpenResult.PasswordRequired(wrongPassword = !password.isNullOrEmpty())
                } else {
                    throw e
                }
            } catch (t: Throwable) {
                createdSession?.close()
                runCatching { openedDoc?.close() }
                runCatching { openedPfd?.close() }
                throw t
            }
        }
    }
}
