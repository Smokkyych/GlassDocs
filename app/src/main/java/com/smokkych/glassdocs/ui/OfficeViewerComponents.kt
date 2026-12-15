package com.smokkych.glassdocs.ui

import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveLoadingIndicator
import com.smokkych.glassdocs.core.ui.AppThemeConfig
import com.smokkych.glassdocs.core.ui.GlassShaders
import com.smokkych.glassdocs.core.ui.GlassSurface
import com.smokkych.glassdocs.core.ui.LocalIsEnglish
import com.smokkych.glassdocs.core.ui.PageReadingMode
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.loc
import com.smokkych.glassdocs.core.ui.pageReadingModeEffect
import com.smokkych.glassdocs.engine.office.LokClient
import com.smokkych.glassdocs.engine.office.LokDocumentInfo
import com.smokkych.glassdocs.engine.office.LokDocumentType
import com.smokkych.glassdocs.engine.office.LokPageRectTwips
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs
import kotlin.math.roundToInt

// LibreOffice AWT key codes (com.sun.star.awt.Key)
internal const val LOK_KEY_LEFT = 1026
internal const val LOK_KEY_RIGHT = 1027
internal const val LOK_KEY_RETURN = 1280
internal const val LOK_KEY_BACKSPACE = 1283

private data class OfficeTileBand(
    val id: String,
    val partIndex: Int,
    val rectTwips: LokPageRectTwips,
    val label: String
)

private data class OfficeScreenTile(
    val bandId: String,
    val bitmap: Bitmap,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val capturedScale: Float,
    val capturedOffsetX: Float,
    val capturedOffsetY: Float,
    val capturedFirstIndex: Int,
    val capturedFirstScroll: Int,
    val revision: Int
)

/**
 * Tiled LibreOfficeKit viewport for DOCX, DOC, ODT, RTF, XLSX, XLS, ODS, PPTX, PPT, ODP.
 * Supports 120fps pinch-to-zoom (up to 10x / 1000%) + unscaled 1:1 physical-pixel hi-DPI overlay,
 * live blinking cursor, selection highlights & draggable selection handles.
 */
@Composable
internal fun OfficeDocumentViewport(
    lokClient: LokClient,
    docInfo: LokDocumentInfo,
    activePart: Int,
    renderRevision: Int,
    isEditing: Boolean,
    presentationModeActive: Boolean,
    renderMutex: Mutex,
    cursorRect: LokPageRectTwips?,
    selectionRects: List<LokPageRectTwips>,
    selectionStartHandle: LokPageRectTwips?,
    selectionEndHandle: LokPageRectTwips?,
    pageMode: PageReadingMode,
    oneHandMode: Boolean,
    listState: LazyListState,
    onToggleHud: () -> Unit,
    onVisibleIndexChanged: (Int) -> Unit,
    onTapInDocument: (partIndex: Int, xTwips: Int, yTwips: Int, tapCount: Int) -> Unit,
    onMoveSelectionHandle: (handleType: Int, xTwips: Int, yTwips: Int) -> Unit,
    zoom: DocumentZoomState<String> = remember(docInfo) { DocumentZoomState() }
) {
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    val density = LocalDensity.current
    val baseWidthPx = (containerWidthPx - with(density) { 24.dp.toPx().toInt() })
        .coerceIn(720, 1500)

    // Bounded LRU cache for base band bitmaps so scrolling back & forth avoids redundant IPC + paintTile calls
    val bandCache = remember(docInfo) {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L)
            .toInt()
            .coerceIn(8 * 1024, 32 * 1024)
        object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
        }
    }
    LaunchedEffect(renderRevision) {
        bandCache.evictAll()
    }
    DisposableEffect(docInfo) {
        onDispose { bandCache.evictAll() }
    }

    val colorFilter = com.smokkych.glassdocs.core.ui.rememberPageColorFilter(pageMode)

    // Build render bands depending on Office document type (keyed only on docInfo & activePart so language toggles don't wipe cached tiles)
    val isEn = LocalIsEnglish.current
    val bands = remember(docInfo, activePart) {
        when (docInfo.type) {
            LokDocumentType.PRESENTATION, LokDocumentType.DRAWING -> {
                val w = docInfo.widthTwips.toInt().coerceAtLeast(1000)
                val h = docInfo.heightTwips.toInt().coerceAtLeast(1000)
                (0 until docInfo.partsCount).map { idx ->
                    OfficeTileBand(
                        id = "slide_$idx",
                        partIndex = idx,
                        rectTwips = LokPageRectTwips(0, 0, w, h),
                        label = docInfo.partNames.getOrElse(idx) {
                            loc(isEn, "Слайд ${idx + 1}", "Slide ${idx + 1}")
                        }
                    )
                }
            }

            LokDocumentType.SPREADSHEET -> {
                // Slice large spreadsheets into crisp scrollable vertical bands so huge sheets stay fast
                val docW = docInfo.widthTwips.toInt().coerceIn(8000, 26000)
                val docH = docInfo.heightTwips.toInt().coerceIn(8000, 320000)
                val bandH = 14000
                val count = ((docH + bandH - 1) / bandH).coerceIn(1, 32)
                (0 until count).map { idx ->
                    val y = idx * bandH
                    val h = minOf(bandH, docH - y).coerceAtLeast(2000)
                    OfficeTileBand(
                        id = "sheet_${activePart}_band_$idx",
                        partIndex = activePart,
                        rectTwips = LokPageRectTwips(0, y, docW, h),
                        label = loc(isEn, "Лист ${activePart + 1}", "Sheet ${activePart + 1}")
                    )
                }
            }

            else -> {
                // Writer (DOCX / ODT / RTF): one card per real document page rectangle
                docInfo.pageRects.mapIndexed { idx, rect ->
                    OfficeTileBand(
                        id = "page_${activePart}_$idx",
                        partIndex = activePart,
                        rectTwips = rect,
                        label = loc(isEn, "Стр. ${idx + 1}", "Page ${idx + 1}")
                    )
                }
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { onVisibleIndexChanged(it) }
    }

    val topPad = when {
        docInfo.type == LokDocumentType.SPREADSHEET && (!oneHandMode || isEditing) -> 124.dp
        oneHandMode && !isEditing -> 16.dp
        else -> 80.dp
    }

    val imeBottomDp = if (isEditing) WindowInsets.ime.asPaddingValues().calculateBottomPadding() else 0.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onGloballyPositioned { coords ->
                zoom.viewportCoords = coords
                if (zoom.viewportSize != coords.size) {
                    zoom.viewportSize = coords.size
                    zoom.layoutGeneration++
                }
            }
            .documentZoomGestures(
                zoom = zoom,
                pinchEnabled = true,
                tapEnabled = !isEditing,
                doubleTapScale = 2.4f,
                respectConsumedOrHandle = true,
                onToggleHud = onToggleHud
            )
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = !zoom.isDraggingHandle,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offsetX
                    translationY = zoom.offsetY
                }
                .statusBarsPadding()
                .onGloballyPositioned { zoom.listCoords = it },
            contentPadding = PaddingValues(
                top = topPad,
                bottom = (if (isEditing) 172.dp else 132.dp) + imeBottomDp,
                start = 12.dp,
                end = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(
                if (docInfo.type == LokDocumentType.SPREADSHEET) 2.dp else 12.dp
            )
        ) {
            items(bands.size, key = { bands[it].id }) { idx ->
                val band = bands[idx]
                OfficeBandCard(
                    lokClient = lokClient,
                    docInfo = docInfo,
                    band = band,
                    renderRevision = renderRevision,
                    baseWidthPx = baseWidthPx,
                    bandCache = bandCache,
                    zoom = zoom,
                    renderMutex = renderMutex,
                    paused = presentationModeActive,
                    isEditing = isEditing,
                    pageMode = pageMode,
                    colorFilter = colorFilter,
                    onTapTwips = { xTwips, yTwips, count ->
                        onTapInDocument(band.partIndex, xTwips, yTwips, count)
                    }
                )
            }
        }

        // Unscaled 1:1 physical-pixel screen-space overlay for crisp zoom up to 1000%
        if (!presentationModeActive) {
            OfficeScreenHiResOverlay(
                lokClient = lokClient,
                bands = bands,
                renderRevision = renderRevision,
                zoom = zoom,
                listState = listState,
                renderMutex = renderMutex,
                pageMode = pageMode,
                colorFilter = colorFilter
            )
        }

        // Screen-space blinking cursor, selection highlights & draggable start/end handles
        if (isEditing) {
            OfficeSelectionOverlay(
                docType = docInfo.type,
                bands = bands,
                activePart = activePart,
                cursorRect = cursorRect,
                selectionRects = selectionRects,
                selectionStartHandle = selectionStartHandle,
                selectionEndHandle = selectionEndHandle,
                zoom = zoom,
                listState = listState,
                onMoveSelectionHandle = onMoveSelectionHandle
            )
        }

        ViewerZoomResetPill(
            zoom = zoom,
            oneHandMode = oneHandMode,
            modifier = Modifier.align(Alignment.TopEnd)
        )
    }
}

@Composable
private fun OfficeScreenHiResOverlay(
    lokClient: LokClient,
    bands: List<OfficeTileBand>,
    renderRevision: Int,
    zoom: DocumentZoomState<String>,
    listState: LazyListState,
    renderMutex: Mutex,
    pageMode: PageReadingMode,
    colorFilter: androidx.compose.ui.graphics.ColorFilter?
) {
    var tiles by remember(bands) { mutableStateOf<List<OfficeScreenTile>>(emptyList()) }
    val density = LocalDensity.current

    DisposableEffect(bands) {
        onDispose {
            val stale = tiles
            tiles = emptyList()
            stale.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }
    }

    suspend fun swapTiles(next: List<OfficeScreenTile>) {
        val prev = tiles
        tiles = next
        if (prev.isNotEmpty()) {
            runCatching { withFrameNanos { } }
            prev.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }
    }

    LaunchedEffect(bands, renderRevision, listState) {
        snapshotFlow {
            val s = zoom.scale
            if (s <= 1.06f) {
                null
            } else {
                listOf(
                    (s * 1000f).roundToInt(),
                    zoom.offsetX.roundToInt(),
                    zoom.offsetY.roundToInt(),
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    zoom.layoutGeneration
                )
            }
        }
            .distinctUntilChanged()
            .collectLatest { trigger ->
                if (trigger == null) {
                    swapTiles(emptyList())
                    return@collectLatest
                }
                delay(75)
                val vpCoords = zoom.viewportCoords?.takeIf { it.isAttached } ?: return@collectLatest
                val vpRect = vpCoords.unclippedBoundsInWindow()
                if (vpRect.width <= 1f || vpRect.height <= 1f) return@collectLatest
                val clipRect = zoom.listCoords?.takeIf { it.isAttached }
                    ?.unclippedBoundsInWindow()?.intersect(vpRect) ?: vpRect

                val capturedScale = zoom.scale
                val capturedOffX = zoom.offsetX
                val capturedOffY = zoom.offsetY
                val capturedFirstIdx = listState.firstVisibleItemIndex
                val capturedFirstScroll = listState.firstVisibleItemScrollOffset

                val renderedList = mutableListOf<OfficeScreenTile>()
                try {
                    for (band in bands) {
                        val cardCoords = zoom.itemCoords[band.id]?.takeIf { it.isAttached } ?: continue
                        val cardRect = cardCoords.unclippedBoundsInWindow()
                        if (cardRect.width <= 1f || cardRect.height <= 1f) continue
                        val inter = cardRect.intersect(clipRect)
                        if (inter.width <= 4f || inter.height <= 4f) continue

                        val leftNorm = ((inter.left - cardRect.left) / cardRect.width).coerceIn(0f, 1f)
                        val topNorm = ((inter.top - cardRect.top) / cardRect.height).coerceIn(0f, 1f)
                        val rightNorm = ((inter.right - cardRect.left) / cardRect.width).coerceIn(0f, 1f)
                        val bottomNorm = ((inter.bottom - cardRect.top) / cardRect.height).coerceIn(0f, 1f)
                        val wNorm = (rightNorm - leftNorm).coerceAtLeast(0f)
                        val hNorm = (bottomNorm - topNorm).coerceAtLeast(0f)
                        if (wNorm < 0.002f || hNorm < 0.002f) continue

                        // Cap tile max dimension to 2048px (<= 16 MB ARGB_8888) while preserving exact aspect ratio
                        val down = minOf(1f, 2048f / maxOf(inter.width, inter.height))
                        val targetW = (inter.width * down).roundToInt().coerceAtLeast(32)
                        val targetH = (inter.height * down).roundToInt().coerceAtLeast(32)
                        val tx = band.rectTwips.x + (leftNorm * band.rectTwips.width).roundToInt()
                        val ty = band.rectTwips.y + (topNorm * band.rectTwips.height).roundToInt()
                        val tw = (wNorm * band.rectTwips.width).roundToInt().coerceAtLeast(1)
                        val th = (hNorm * band.rectTwips.height).roundToInt().coerceAtLeast(1)

                        val bmp = suspendRunCatching {
                            renderMutex.withLock {
                                lokClient.ensurePart(band.partIndex)
                                lokClient.renderTileBitmap(targetW, targetH, tx, ty, tw, th)
                            }
                        }.getOrNull() ?: continue

                        renderedList.add(
                            OfficeScreenTile(
                                bandId = band.id,
                                bitmap = bmp,
                                leftNorm = leftNorm,
                                topNorm = topNorm,
                                rightNorm = rightNorm,
                                bottomNorm = bottomNorm,
                                leftPx = inter.left - vpRect.left,
                                topPx = inter.top - vpRect.top,
                                widthPx = inter.width,
                                heightPx = inter.height,
                                capturedScale = capturedScale,
                                capturedOffsetX = capturedOffX,
                                capturedOffsetY = capturedOffY,
                                capturedFirstIndex = capturedFirstIdx,
                                capturedFirstScroll = capturedFirstScroll,
                                revision = renderRevision
                            )
                        )
                    }
                    swapTiles(renderedList)
                } catch (ce: CancellationException) {
                    renderedList.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
                    throw ce
                }
            }
    }

    if (tiles.isEmpty()) return

    // Alignment visibility is evaluated inside graphicsLayer (draw phase) -> zero per-frame recomposition!
    Box(modifier = Modifier.fillMaxSize()) {
        tiles.forEach { tile ->
            if (!tile.bitmap.isRecycled) {
                val wDp = with(density) { tile.widthPx.toDp() }
                val hDp = with(density) { tile.heightPx.toDp() }
                val corner = (10.dp * tile.capturedScale).coerceAtMost(22.dp)
                val shape = RoundedCornerShape(
                    topStart = if (tile.leftNorm < 0.002f && tile.topNorm < 0.002f) corner else 0.dp,
                    topEnd = if (tile.rightNorm > 0.998f && tile.topNorm < 0.002f) corner else 0.dp,
                    bottomStart = if (tile.leftNorm < 0.002f && tile.bottomNorm > 0.998f) corner else 0.dp,
                    bottomEnd = if (tile.rightNorm > 0.998f && tile.bottomNorm > 0.998f) corner else 0.dp
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(tile.leftPx.roundToInt(), tile.topPx.roundToInt()) }
                        .size(width = wDp, height = hDp)
                        .graphicsLayer {
                            val aligned = !tile.bitmap.isRecycled &&
                                abs(zoom.scale - tile.capturedScale) < 0.002f &&
                                abs(zoom.offsetX - tile.capturedOffsetX) < 1.5f &&
                                abs(zoom.offsetY - tile.capturedOffsetY) < 1.5f &&
                                listState.firstVisibleItemIndex == tile.capturedFirstIndex &&
                                abs(listState.firstVisibleItemScrollOffset - tile.capturedFirstScroll) <= 2
                            alpha = if (aligned) 1f else 0f
                        }
                        .clip(shape)
                ) {
                    Image(
                        bitmap = tile.bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        colorFilter = colorFilter,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier
                            .fillMaxSize()
                            .pageReadingModeEffect(pageMode)
                    )
                }
            }
        }
    }
}

private data class OfficeProjected(val band: OfficeTileBand, val rect: Rect, val cardRect: Rect)

/**
 * Projects a LOK twips rect to viewport-local screen pixels using the CURRENT (unclipped, transformed)
 * band layout. Must be called from draw/layout phase so it never lags behind zoom/pan/scroll.
 */
private fun projectTwips(
    twips: LokPageRectTwips,
    bands: List<OfficeTileBand>,
    activePart: Int,
    zoom: DocumentZoomState<String>
): OfficeProjected? {
    val vpRect = zoom.viewportCoords?.takeIf { it.isAttached }?.unclippedBoundsInWindow() ?: return null
    val midY = twips.y + twips.height / 2
    val band = bands.firstOrNull { b ->
        b.partIndex == activePart &&
            midY >= b.rectTwips.y - 200 &&
            midY <= b.rectTwips.y + b.rectTwips.height + 200
    } ?: return null
    val card = zoom.itemCoords[band.id]?.takeIf { it.isAttached }?.unclippedBoundsInWindow() ?: return null
    if (card.width <= 1f || card.height <= 1f) return null
    val bw = band.rectTwips.width.coerceAtLeast(1).toFloat()
    val bh = band.rectTwips.height.coerceAtLeast(1).toFloat()
    val left = card.left - vpRect.left + (twips.x - band.rectTwips.x) / bw * card.width
    val top = card.top - vpRect.top + (twips.y - band.rectTwips.y) / bh * card.height
    val rect = Rect(left, top, left + twips.width / bw * card.width, top + twips.height / bh * card.height)
    return OfficeProjected(band, rect, card.translate(-vpRect.left, -vpRect.top))
}

@Composable
private fun OfficeSelectionOverlay(
    docType: LokDocumentType,
    bands: List<OfficeTileBand>,
    activePart: Int,
    cursorRect: LokPageRectTwips?,
    selectionRects: List<LokPageRectTwips>,
    selectionStartHandle: LokPageRectTwips?,
    selectionEndHandle: LokPageRectTwips?,
    zoom: DocumentZoomState<String>,
    listState: LazyListState,
    onMoveSelectionHandle: (handleType: Int, xTwips: Int, yTwips: Int) -> Unit
) {
    var cursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(cursorRect, selectionRects.isEmpty()) {
        if (cursorRect == null || selectionRects.isNotEmpty()) {
            cursorVisible = false
            return@LaunchedEffect
        }
        cursorVisible = true
        while (true) {
            delay(530)
            cursorVisible = !cursorVisible
        }
    }

    val accent = MaterialTheme.colorScheme.primary

    // Reads transform/scroll state so draw & placement re-run on every zoom/pan/scroll frame
    fun observeTransform(): Float = zoom.scale + zoom.offsetX + zoom.offsetY +
        listState.firstVisibleItemIndex + listState.firstVisibleItemScrollOffset + zoom.layoutGeneration

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Selection highlight rectangles + blinking caret (computed in draw phase = no lag)
        Canvas(modifier = Modifier.fillMaxSize()) {
            observeTransform()
            val vp = zoom.viewportCoords?.takeIf { it.isAttached }?.unclippedBoundsInWindow() ?: return@Canvas
            val list = zoom.listCoords?.takeIf { it.isAttached }?.unclippedBoundsInWindow()
                ?.intersect(vp)?.translate(-vp.left, -vp.top) ?: Rect(0f, 0f, size.width, size.height)
            clipRect(list.left, list.top, list.right, list.bottom) {
                if (selectionRects.isNotEmpty()) {
                    selectionRects.forEach { sel ->
                        val proj = projectTwips(sel, bands, activePart, zoom)?.rect ?: return@forEach
                        drawRoundRect(
                            color = accent.copy(alpha = 0.30f),
                            topLeft = Offset(proj.left, proj.top),
                            size = Size(proj.width.coerceAtLeast(4f), proj.height.coerceAtLeast(8f)),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                } else if (cursorRect != null && cursorVisible) {
                    val proj = projectTwips(cursorRect, bands, activePart, zoom)?.rect
                    if (proj != null) {
                        if (docType == LokDocumentType.SPREADSHEET && proj.width > 8f) {
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(proj.left, proj.top),
                                size = Size(proj.width, proj.height.coerceAtLeast(12f)),
                                cornerRadius = CornerRadius(3f, 3f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        } else {
                            val caretW = 2.4.dp.toPx()
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(proj.left - caretW / 2f, proj.top),
                                size = Size(caretW, proj.height.coerceAtLeast(12f)),
                                cornerRadius = CornerRadius(caretW / 2f, caretW / 2f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Draggable Start & End selection handles
        if (selectionRects.isNotEmpty()) {
            val startSource = selectionStartHandle ?: selectionRects.first()
            val endSource = selectionEndHandle ?: selectionRects.last()
            OfficeSelectionHandle(startSource, true, bands, activePart, zoom, accent, ::observeTransform, onMoveSelectionHandle)
            OfficeSelectionHandle(endSource, false, bands, activePart, zoom, accent, ::observeTransform, onMoveSelectionHandle)
        }
    }
}

@Composable
private fun OfficeSelectionHandle(
    source: LokPageRectTwips,
    isStart: Boolean,
    bands: List<OfficeTileBand>,
    activePart: Int,
    zoom: DocumentZoomState<String>,
    accent: Color,
    observeTransform: () -> Float,
    onMoveSelectionHandle: (handleType: Int, xTwips: Int, yTwips: Int) -> Unit
) {
    val handleType = if (isStart) LokClient.SELECTION_START else LokClient.SELECTION_END
    val hitSizeDp = 44.dp
    val hitPx = with(LocalDensity.current) { hitSizeDp.toPx() }
    val latestSource by androidx.compose.runtime.rememberUpdatedState(source)
    val latestBands by androidx.compose.runtime.rememberUpdatedState(bands)
    val latestActivePart by androidx.compose.runtime.rememberUpdatedState(activePart)

    // While dragging, the node stays frozen (stable pointer coords) and only its visual is translated
    var dragging by remember { mutableStateOf(false) }
    var frozenOffset by remember { mutableStateOf(IntOffset.Zero) }
    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    fun liveOffset(): IntOffset? {
        observeTransform()
        val p = projectTwips(latestSource, latestBands, latestActivePart, zoom)?.rect ?: return null
        val anchorX = if (isStart) p.left else p.right
        return IntOffset((anchorX - hitPx / 2f).roundToInt(), (p.bottom - 2f).roundToInt())
    }

    Box(
        modifier = Modifier
            .offset { if (dragging) frozenOffset else (liveOffset() ?: IntOffset(-10000, -10000)) }
            .size(hitSizeDp)
            .pointerInput(isStart) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    down.consume()
                    val proj = projectTwips(latestSource, latestBands, latestActivePart, zoom) ?: return@awaitEachGesture
                    val band = proj.band
                    var pointX = if (isStart) proj.rect.left else proj.rect.right
                    var pointY = proj.rect.center.y
                    var lastSentMs = 0L

                    fun send() {
                        val vp = zoom.viewportCoords?.takeIf { it.isAttached }?.unclippedBoundsInWindow() ?: return
                        val winX = vp.left + pointX
                        val winY = vp.top + pointY
                        var resolvedBand = band
                        var resolvedCard = zoom.itemCoords[band.id]?.takeIf { it.isAttached }?.unclippedBoundsInWindow()
                        var bestDist = Float.MAX_VALUE
                        for (candidate in latestBands) {
                            val cRect = zoom.itemCoords[candidate.id]?.takeIf { it.isAttached }?.unclippedBoundsInWindow() ?: continue
                            if (cRect.width <= 1f || cRect.height <= 1f) continue
                            if (winY in cRect.top..cRect.bottom) {
                                resolvedBand = candidate
                                resolvedCard = cRect
                                break
                            }
                            val dist = kotlin.math.abs(winY - cRect.center.y)
                            if (dist < bestDist) {
                                bestDist = dist
                                resolvedBand = candidate
                                resolvedCard = cRect
                            }
                        }
                        val card = resolvedCard ?: return
                        if (card.width <= 1f || card.height <= 1f) return
                        val nx = ((winX - card.left) / card.width).coerceIn(0f, 1f)
                        val ny = ((winY - card.top) / card.height).coerceIn(0f, 1f)
                        onMoveSelectionHandle(
                            handleType,
                            resolvedBand.rectTwips.x + (nx * resolvedBand.rectTwips.width).roundToInt(),
                            resolvedBand.rectTwips.y + (ny * resolvedBand.rectTwips.height).roundToInt()
                        )
                    }

                    frozenOffset = liveOffset() ?: frozenOffset
                    dragDx = 0f
                    dragDy = 0f
                    dragging = true
                    zoom.isDraggingHandle = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                send()
                                break
                            }
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                change.consume()
                                pointX += delta.x
                                pointY += delta.y
                                dragDx += delta.x
                                dragDy += delta.y
                                val now = System.currentTimeMillis()
                                if (now - lastSentMs >= 30L) {
                                    lastSentMs = now
                                    send()
                                }
                            }
                        }
                    } finally {
                        zoom.isDraggingHandle = false
                        dragging = false
                        dragDx = 0f
                        dragDy = 0f
                    }
                }
            }
            .graphicsLayer {
                translationX = dragDx
                translationY = dragDy
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val shape = RoundedCornerShape(
            topStart = if (isStart) 13.dp else 3.dp,
            topEnd = if (isStart) 3.dp else 13.dp,
            bottomStart = 13.dp,
            bottomEnd = 13.dp
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(shape)
                .background(accent)
                .border(1.5.dp, Color.White, shape)
        )
    }
}

@Composable
private fun OfficeBandCard(
    lokClient: LokClient,
    docInfo: LokDocumentInfo,
    band: OfficeTileBand,
    renderRevision: Int,
    baseWidthPx: Int,
    bandCache: LruCache<String, Bitmap>,
    zoom: DocumentZoomState<String>,
    renderMutex: Mutex,
    paused: Boolean,
    isEditing: Boolean,
    pageMode: PageReadingMode,
    colorFilter: androidx.compose.ui.graphics.ColorFilter?,
    onTapTwips: (xTwips: Int, yTwips: Int, tapCount: Int) -> Unit
) {
    val cacheKey = "${band.id}_${baseWidthPx}_$renderRevision"
    var baseBitmap by remember(docInfo, band.id) {
        mutableStateOf(bandCache.get(cacheKey)?.takeIf { !it.isRecycled })
    }

    val aspect = band.rectTwips.aspectRatio

    DisposableEffect(zoom, band.id) {
        onDispose { zoom.itemCoords.remove(band.id) }
    }

    // Crisp 1x base tile render backed by shared LRU cache (zoomed sharpness comes from OfficeScreenHiResOverlay!)
    LaunchedEffect(docInfo, band.id, baseWidthPx, renderRevision, paused) {
        if (paused) return@LaunchedEffect
        val cached = bandCache.get(cacheKey)?.takeIf { !it.isRecycled }
        if (cached != null) {
            baseBitmap = cached
            return@LaunchedEffect
        }
        val heightPx = (baseWidthPx / aspect).roundToInt().coerceIn(120, 2200)
        val bmp = suspendRunCatching {
            renderMutex.withLock {
                lokClient.ensurePart(band.partIndex)
                lokClient.renderTileBitmap(
                    widthPx = baseWidthPx,
                    heightPx = heightPx,
                    tileXTwips = band.rectTwips.x,
                    tileYTwips = band.rectTwips.y,
                    tileWidthTwips = band.rectTwips.width,
                    tileHeightTwips = band.rectTwips.height
                )
            }
        }.getOrNull()
        if (bmp != null) {
            bandCache.put(cacheKey, bmp)
            baseBitmap = bmp
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .onGloballyPositioned { coords ->
                val isNew = !zoom.itemCoords.containsKey(band.id)
                zoom.itemCoords[band.id] = coords
                if (isNew) zoom.layoutGeneration++
            }
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .pointerInput(band.id, isEditing) {
                if (!isEditing) return@pointerInput
                detectTapGestures(
                    onTap = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val xTwips = band.rectTwips.x + ((pos.x / w) * band.rectTwips.width).roundToInt()
                        val yTwips = band.rectTwips.y + ((pos.y / h) * band.rectTwips.height).roundToInt()
                        onTapTwips(xTwips, yTwips, 1)
                    },
                    onDoubleTap = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val xTwips = band.rectTwips.x + ((pos.x / w) * band.rectTwips.width).roundToInt()
                        val yTwips = band.rectTwips.y + ((pos.y / h) * band.rectTwips.height).roundToInt()
                        onTapTwips(xTwips, yTwips, 2)
                    },
                    onLongPress = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val xTwips = band.rectTwips.x + ((pos.x / w) * band.rectTwips.width).roundToInt()
                        val yTwips = band.rectTwips.y + ((pos.y / h) * band.rectTwips.height).roundToInt()
                        onTapTwips(xTwips, yTwips, 2)
                    }
                )
            }
    ) {
        val bmp = baseBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = band.label,
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier
                    .fillMaxSize()
                    .pageReadingModeEffect(pageMode)
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AdaptiveLoadingIndicator(size = 24.dp, strokeWidth = 2.dp)
            }
        }
    }
}

/**
 * Sheet selector strip for Excel / Calc workbooks.
 */
@Composable
internal fun OfficeSheetTabsBar(
    partNames: List<String>,
    activePart: Int,
    config: AppThemeConfig,
    isDarkSurface: Boolean,
    onSelectPart: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (partNames.size <= 1) return
    GlassSurface(
        darkSurfaceOverride = isDarkSurface,
        cornerRadius = adaptiveCornerDp(config),
        modifier = modifier.fillMaxWidth()
    ) {
        val fg = LocalContentColor.current
        val chipShape = RoundedCornerShape(adaptiveChipCornerDp(config))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            partNames.forEachIndexed { idx, name ->
                val selected = idx == activePart
                Box(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else fg.copy(alpha = 0.09f)
                        )
                        .clickable { onSelectPart(idx) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = name,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Compact UNO editing toolbar (Unicode/Cyrillic insertion + cursor arrows + Select All +
 * Bold/Italic/Underline/Strike/Align/Lists + Copy).
 */
@Composable
internal fun OfficeEditToolbar(
    unoStates: Map<String, String>,
    hasSelection: Boolean,
    config: AppThemeConfig,
    isDarkSurface: Boolean,
    onInsertText: (String) -> Unit,
    onKeyPress: (charCode: Int, keyCode: Int) -> Unit,
    onUnoCommand: (String) -> Unit,
    onCopySelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val chipShape = RoundedCornerShape(adaptiveChipCornerDp(config))

    GlassSurface(
        darkSurfaceOverride = isDarkSurface,
        cornerRadius = adaptiveCornerDp(config),
        modifier = modifier.fillMaxWidth()
    ) {
        val fg = LocalContentColor.current
        val accent = MaterialTheme.colorScheme.primary

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Unicode/Cyrillic text input bar + Enter + Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(chipShape)
                        .background(fg.copy(alpha = 0.09f))
                        .border(0.75.dp, fg.copy(alpha = 0.16f), chipShape)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (hasSelection) loc("Заменить...", "Replace...") else loc("Введите текст...", "Type text..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = fg.copy(alpha = 0.58f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        textStyle = TextStyle(color = fg, fontSize = 14.sp),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (inputText.isNotEmpty()) {
                                onInsertText(inputText)
                                inputText = ""
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                ViewerActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = loc("Вставить текст", "Insert text"),
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = if (inputText.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else fg.copy(alpha = 0.4f),
                    active = inputText.isNotEmpty(),
                    enabled = inputText.isNotEmpty(),
                    onClick = {
                        if (inputText.isNotEmpty()) {
                            onInsertText(inputText)
                            inputText = ""
                        }
                    }
                )
                ViewerActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    contentDescription = "Enter",
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = fg,
                    onClick = { onKeyPress(0, LOK_KEY_RETURN) }
                )
                ViewerActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = fg,
                    onClick = { onKeyPress(0, LOK_KEY_BACKSPACE) }
                )
            }

            // Row 2: UNO formatting commands + cursor nudge + select all + copy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isEn = LocalIsEnglish.current
                val buttons: List<Triple<String, ImageVector, String>> = listOf(
                    Triple(".uno:Bold", Icons.Rounded.FormatBold, loc(isEn, "Жирный", "Bold")),
                    Triple(".uno:Italic", Icons.Rounded.FormatItalic, loc(isEn, "Курсив", "Italic")),
                    Triple(".uno:Underline", Icons.Rounded.FormatUnderlined, loc(isEn, "Подчёркнутый", "Underline")),
                    Triple(".uno:Strikeout", Icons.Rounded.FormatStrikethrough, loc(isEn, "Зачёркнутый", "Strikethrough")),
                    Triple(".uno:LeftPara", Icons.AutoMirrored.Rounded.FormatAlignLeft, loc(isEn, "По левому краю", "Align left")),
                    Triple(".uno:CenterPara", Icons.Rounded.FormatAlignCenter, loc(isEn, "По центру", "Align center")),
                    Triple(".uno:RightPara", Icons.AutoMirrored.Rounded.FormatAlignRight, loc(isEn, "По правому краю", "Align right")),
                    Triple(".uno:DefaultBullet", Icons.AutoMirrored.Rounded.FormatListBulleted, loc(isEn, "Список", "Bullets")),
                    Triple(".uno:DefaultNumbering", Icons.Rounded.FormatListNumbered, loc(isEn, "Нумерация", "Numbering"))
                )
                buttons.forEach { (cmd, icon, desc) ->
                    val isActive = unoStates[cmd].equals("true", ignoreCase = true)
                    ViewerActionIconButton(
                        icon = icon,
                        contentDescription = desc,
                        config = config,
                        isDarkSurface = isDarkSurface,
                        fg = if (isActive) MaterialTheme.colorScheme.onPrimary else fg,
                        active = isActive,
                        onClick = { onUnoCommand(cmd) }
                    )
                }
                ViewerActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = loc(isEn, "Курсор влево", "Cursor left"),
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = fg,
                    onClick = { onKeyPress(0, LOK_KEY_LEFT) }
                )
                ViewerActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = loc(isEn, "Курсор вправо", "Cursor right"),
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = fg,
                    onClick = { onKeyPress(0, LOK_KEY_RIGHT) }
                )
                ViewerActionIconButton(
                    icon = Icons.Rounded.SelectAll,
                    contentDescription = loc(isEn, "Выделить всё", "Select all"),
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = fg,
                    onClick = { onUnoCommand(".uno:SelectAll") }
                )
                ViewerActionIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = loc(isEn, "Копировать выделенное", "Copy selection"),
                    config = config,
                    isDarkSurface = isDarkSurface,
                    fg = if (hasSelection) MaterialTheme.colorScheme.onPrimary else fg,
                    active = hasSelection,
                    onClick = onCopySelection
                )
            }
        }
    }
}

/**
 * Fullscreen PPTX / ODP Presentation mode with swipe & edge-tap slide navigation.
 */
@Composable
internal fun OfficePresentationOverlay(
    lokClient: LokClient,
    docInfo: LokDocumentInfo,
    initialSlide: Int,
    renderMutex: Mutex,
    onExit: () -> Unit
) {
    val isEn = LocalIsEnglish.current
    var slideIndex by remember { mutableIntStateOf(initialSlide.coerceIn(0, (docInfo.partsCount - 1).coerceAtLeast(0))) }
    var hudShown by remember { mutableStateOf(true) }
    var slideBitmap by remember { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            val prev = slideBitmap
            slideBitmap = null
            if (prev != null && !prev.isRecycled) prev.recycle()
        }
    }

    val containerSize = LocalWindowInfo.current.containerSize
    val screenW = containerSize.width.coerceAtLeast(720)
    val screenH = containerSize.height.coerceAtLeast(720)

    LaunchedEffect(slideIndex, docInfo) {
        val wTwips = docInfo.widthTwips.toInt().coerceAtLeast(1000)
        val hTwips = docInfo.heightTwips.toInt().coerceAtLeast(1000)
        val maxW = maxOf(screenW, 1440).coerceAtMost(1920)
        val maxH = maxOf(screenH, 1440).coerceAtMost(2048)
        val fitScale = minOf(maxW.toFloat() / wTwips.toFloat(), maxH.toFloat() / hTwips.toFloat())
        val targetW = (wTwips * fitScale).roundToInt().coerceIn(360, maxW)
        val targetH = (hTwips * fitScale).roundToInt().coerceIn(360, maxH)

        val nextBmp = suspendRunCatching {
            renderMutex.withLock {
                lokClient.ensurePart(slideIndex)
                lokClient.renderTileBitmap(targetW, targetH, 0, 0, wTwips, hTwips)
            }
        }.getOrNull()
        val prev = slideBitmap
        slideBitmap = nextBmp
        if (prev != null && prev !== nextBmp && !prev.isRecycled) {
            runCatching { withFrameNanos { } }
            prev.recycle()
        }
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(docInfo.partsCount) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum < -90f && slideIndex < docInfo.partsCount - 1) {
                            slideIndex++
                        } else if (dragAccum > 90f && slideIndex > 0) {
                            slideIndex--
                        }
                        dragAccum = 0f
                    }
                )
            }
            .pointerInput(docInfo.partsCount) {
                detectTapGestures { pos ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    when {
                        pos.x < w * 0.22f && slideIndex > 0 -> slideIndex--
                        pos.x > w * 0.78f && slideIndex < docInfo.partsCount - 1 -> slideIndex++
                        else -> hudShown = !hudShown
                    }
                }
            }
    ) {
        val bmp = slideBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = loc(isEn, "Слайд ${slideIndex + 1}", "Slide ${slideIndex + 1}"),
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AdaptiveLoadingIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        AnimatedVisibility(
            visible = hudShown,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = slideIndex > 0) { slideIndex-- },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = loc(isEn, "Предыдущий", "Previous"),
                        tint = if (slideIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }

                Text(
                    text = "${loc(isEn, "Слайд", "Slide")} ${slideIndex + 1} / ${docInfo.partsCount}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = slideIndex < docInfo.partsCount - 1) { slideIndex++ },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = loc(isEn, "Следующий", "Next"),
                        tint = if (slideIndex < docInfo.partsCount - 1) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }

                Spacer(Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { onExit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = loc(isEn, "Выйти", "Exit presentation"),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
