package com.smokkych.glassdocs.ui

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveDialog
import com.smokkych.glassdocs.core.ui.AdaptiveTextField
import com.smokkych.glassdocs.core.ui.AppThemeConfig
import com.smokkych.glassdocs.core.ui.GlassShaders
import com.smokkych.glassdocs.core.ui.GlassSurface
import com.smokkych.glassdocs.core.ui.PageReadingMode
import com.smokkych.glassdocs.core.ui.UiStyle
import com.smokkych.glassdocs.core.ui.adaptiveBarCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.pageReadingModeEffect
import com.smokkych.glassdocs.engine.pdf.PdfAnnotationColor
import com.smokkych.glassdocs.engine.pdf.PdfAnnotationTool
import com.smokkych.glassdocs.engine.pdf.PdfBookmark
import com.smokkych.glassdocs.engine.pdf.PdfDocumentSession
import com.smokkych.glassdocs.engine.pdf.PdfInkStroke
import com.smokkych.glassdocs.engine.pdf.PdfNormRect
import com.smokkych.glassdocs.engine.pdf.PdfNoteItem
import com.smokkych.glassdocs.engine.pdf.PdfSearchMatch
import com.smokkych.glassdocs.engine.pdf.PdfTextSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PdfScreenTile(
    val pageIndex: Int,
    val bitmap: Bitmap,
    val region: PdfNormRect,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val capturedScale: Float,
    val capturedOffsetX: Float,
    val capturedOffsetY: Float,
    val capturedFirstIndex: Int,
    val capturedFirstScroll: Int,
    val version: Int
)

/**
 * Transformed bounds in window WITHOUT ancestor clipping (unlike boundsInWindow, which returns only
 * the visible part). Needed to map the on-screen crop of a zoomed page back to page coordinates.
 */
internal fun LayoutCoordinates.unclippedBoundsInWindow(): Rect {
    val a = localToWindow(Offset.Zero)
    val b = localToWindow(Offset(size.width.toFloat(), size.height.toFloat()))
    return Rect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
}

@Stable
internal class DocumentZoomState<K> {
    var scale by mutableFloatStateOf(1f)
    var offsetX by mutableFloatStateOf(0f)
    var offsetY by mutableFloatStateOf(0f)
    var viewportCoords: LayoutCoordinates? = null
    var viewportSize: IntSize = IntSize.Zero
    var listCoords: LayoutCoordinates? = null
    val itemCoords = mutableMapOf<K, LayoutCoordinates>()
    var layoutGeneration by mutableIntStateOf(0)
    var isDraggingHandle by mutableStateOf(false)

    val isZoomed: Boolean by derivedStateOf { scale > 1.08f }
    val zoomPercent: Int by derivedStateOf { (scale * 100f).roundToInt() }

    fun reset() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }
}

/**
 * Shared pinch-to-zoom (1x..10x), zoomed pan, and tap/double-tap gesture modifier
 * used by both PDF and Office viewports.
 */
internal fun <K> Modifier.documentZoomGestures(
    zoom: DocumentZoomState<K>,
    pinchEnabled: Boolean,
    tapEnabled: Boolean,
    doubleTapScale: Float = 2.5f,
    respectConsumedOrHandle: Boolean = false,
    onToggleHud: () -> Unit
): Modifier = this
    .pointerInput(pinchEnabled, respectConsumedOrHandle) {
        if (!pinchEnabled) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                if (respectConsumedOrHandle && (zoom.isDraggingHandle || event.changes.any { it.isConsumed })) {
                    continue
                }
                val pressedCount = event.changes.count { it.pressed }
                val vw = zoom.viewportSize.width.toFloat().coerceAtLeast(1f)
                val vh = zoom.viewportSize.height.toFloat().coerceAtLeast(1f)

                if (pressedCount >= 2) {
                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()
                    val centroid = event.calculateCentroid(useCurrent = true)
                    if (zoomChange != 1f || panChange != Offset.Zero) {
                        val oldScale = zoom.scale
                        val newScale = (oldScale * zoomChange).coerceIn(1f, 10f)
                        val cx = centroid.x - vw / 2f
                        val cy = centroid.y - vh / 2f
                        val scaleRatio = newScale / oldScale
                        val nextX = (zoom.offsetX - cx) * scaleRatio + cx + panChange.x
                        val nextY = (zoom.offsetY - cy) * scaleRatio + cy + panChange.y
                        val maxX = (vw * (newScale - 1f)) / 2f
                        val maxY = (vh * (newScale - 1f)) / 2f
                        zoom.scale = newScale
                        if (newScale <= 1.01f) {
                            zoom.offsetX = 0f
                            zoom.offsetY = 0f
                        } else {
                            zoom.offsetX = nextX.coerceIn(-maxX, maxX)
                            zoom.offsetY = nextY.coerceIn(-maxY, maxY)
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                } else if (pressedCount == 1 && zoom.scale > 1.02f) {
                    val panChange = event.calculatePan()
                    if (abs(panChange.x) > 0.5f || abs(panChange.y) > 0.5f) {
                        val maxX = (vw * (zoom.scale - 1f)) / 2f
                        val maxY = (vh * (zoom.scale - 1f)) / 2f
                        val prevX = zoom.offsetX
                        val prevY = zoom.offsetY
                        val nextX = (prevX + panChange.x).coerceIn(-maxX, maxX)
                        val nextY = (prevY + panChange.y).coerceIn(-maxY, maxY)
                        val movedX = abs(nextX - prevX) > 0.5f
                        val movedY = abs(nextY - prevY) > 0.5f
                        zoom.offsetX = nextX
                        if (movedY) zoom.offsetY = nextY
                        if (movedX || movedY || abs(panChange.x) > abs(panChange.y)) {
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
    .pointerInput(tapEnabled, doubleTapScale) {
        if (!tapEnabled) return@pointerInput
        detectTapGestures(
            onTap = { onToggleHud() },
            onDoubleTap = { tap ->
                if (zoom.scale > 1.15f) {
                    zoom.reset()
                } else {
                    val vw = zoom.viewportSize.width.toFloat().coerceAtLeast(1f)
                    val vh = zoom.viewportSize.height.toFloat().coerceAtLeast(1f)
                    val maxX = (vw * (doubleTapScale - 1f)) / 2f
                    val maxY = (vh * (doubleTapScale - 1f)) / 2f
                    zoom.scale = doubleTapScale
                    zoom.offsetX = ((vw / 2f - tap.x) * (doubleTapScale - 1f)).coerceIn(-maxX, maxX)
                    zoom.offsetY = ((vh / 2f - tap.y) * (doubleTapScale - 1f)).coerceIn(-maxY, maxY)
                }
            }
        )
    }

@Composable
internal fun <K> ViewerZoomResetPill(
    zoom: DocumentZoomState<K>,
    oneHandMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (!zoom.isZoomed) return
    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = if (oneHandMode) 14.dp else 78.dp, end = 16.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { zoom.reset() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = "${zoom.zoomPercent}% • сброс",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Interactive PDF viewport powered by PDFium (Stage 2):
 * - Zero-recomposition 120fps pinch-to-zoom (1x..10x / 1000%) + pan + double-tap zoom
 * - True UNSCALED screen-space 1:1 physical-pixel hi-DPI overlay (zero pixelation up to 1000% zoom!)
 * - Search match overlays, touch/drag text selection, highlighter, live Ink, sticky notes
 */
@Composable
internal fun PdfPagesViewport(
    session: PdfDocumentSession,
    sessionVersion: Int,
    pageMode: PageReadingMode,
    oneHandMode: Boolean,
    listState: LazyListState,
    activeTool: PdfAnnotationTool,
    activeColor: PdfAnnotationColor,
    searchMatches: List<PdfSearchMatch>,
    activeMatchIndex: Int,
    textSelection: PdfTextSelection?,
    notes: List<PdfNoteItem>,
    pendingInkPage: Int?,
    pendingInkStrokes: List<PdfInkStroke>,
    onToggleHud: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onTextSelected: (PdfTextSelection?) -> Unit,
    onHighlightCommitted: (pageIndex: Int, rects: List<PdfNormRect>) -> Unit,
    onInkStrokeAdded: (pageIndex: Int, stroke: PdfInkStroke) -> Unit,
    onNoteTapCreate: (pageIndex: Int, xNorm: Float, yNorm: Float) -> Unit,
    onNoteClicked: (PdfNoteItem) -> Unit
) {
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    val density = LocalDensity.current
    // Crisp 1x physical screen width (never huge 65 MB bitmaps; zoom sharpness comes from hi-res visible tile!)
    val baseWidthPx = (containerWidthPx - with(density) { 24.dp.toPx().toInt() })
        .coerceIn(720, 1600)

    val zoom = remember(session) { DocumentZoomState<Int>() }

    LaunchedEffect(listState, session.pageCount) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { raw ->
                val clamped = if (session.pageCount > 0) raw.coerceIn(0, session.pageCount - 1) else 0
                onPageChanged(clamped)
            }
    }

    val colorFilter = remember(pageMode) {
        when (pageMode) {
            PageReadingMode.ORIGINAL -> null
            PageReadingMode.SEPIA -> GlassShaders.sepiaColorFilter()
            PageReadingMode.SMART_DARK ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) null
                else GlassShaders.smartDarkFallbackColorFilter()
        }
    }

    val zoomEnabled = activeTool == PdfAnnotationTool.NONE

    val matchesByPage = remember(searchMatches) { searchMatches.groupBy { it.pageIndex } }
    val activeMatch = searchMatches.getOrNull(activeMatchIndex)
    val notesByPage = remember(notes) { notes.groupBy { it.pageIndex } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onGloballyPositioned { coords ->
                val sizeChanged = zoom.viewportSize != coords.size
                zoom.viewportCoords = coords
                zoom.viewportSize = coords.size
                if (sizeChanged) zoom.layoutGeneration++
            }
            .documentZoomGestures(
                zoom = zoom,
                pinchEnabled = zoomEnabled,
                tapEnabled = zoomEnabled,
                doubleTapScale = 2.5f,
                respectConsumedOrHandle = false,
                onToggleHud = onToggleHud
            )
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = activeTool != PdfAnnotationTool.INK &&
                activeTool != PdfAnnotationTool.HIGHLIGHT &&
                activeTool != PdfAnnotationTool.SELECT_TEXT,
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
                top = if (oneHandMode) 16.dp else 80.dp,
                bottom = 132.dp,
                start = 12.dp,
                end = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(session.pageCount, key = { it }) { index ->
                PdfPageCard(
                    session = session,
                    sessionVersion = sessionVersion,
                    pageIndex = index,
                    baseWidthPx = baseWidthPx,
                    zoom = zoom,
                    pageMode = pageMode,
                    colorFilter = colorFilter,
                    activeTool = activeTool,
                    activeColor = activeColor,
                    pageMatches = matchesByPage[index].orEmpty(),
                    activeMatch = activeMatch?.takeIf { it.pageIndex == index },
                    pageSelection = textSelection?.takeIf { it.pageIndex == index },
                    pageNotes = notesByPage[index].orEmpty(),
                    pagePendingInk = if (pendingInkPage == index) pendingInkStrokes else emptyList(),
                    onTextSelected = onTextSelected,
                    onHighlightCommitted = { rects -> onHighlightCommitted(index, rects) },
                    onInkStrokeAdded = { stroke -> onInkStrokeAdded(index, stroke) },
                    onNoteTapCreate = { xn, yn -> onNoteTapCreate(index, xn, yn) },
                    onNoteClicked = onNoteClicked
                )
            }
        }

        // Unscaled 1:1 physical-pixel screen-space overlay for zero-pixelation zoom up to 1000%
        if (activeTool == PdfAnnotationTool.NONE) {
            PdfScreenHiResOverlay(
                session = session,
                sessionVersion = sessionVersion,
                zoom = zoom,
                listState = listState,
                pageMode = pageMode,
                colorFilter = colorFilter,
                matchesByPage = matchesByPage,
                activeMatch = activeMatch,
                textSelection = textSelection,
                notesByPage = notesByPage
            )
        }

        // Isolated composable so scale updates never recompose PdfPagesViewport or LazyColumn!
        ViewerZoomResetPill(
            zoom = zoom,
            oneHandMode = oneHandMode,
            modifier = Modifier.align(Alignment.TopEnd)
        )
    }
}

@Composable
private fun PdfScreenHiResOverlay(
    session: PdfDocumentSession,
    sessionVersion: Int,
    zoom: DocumentZoomState<Int>,
    listState: LazyListState,
    pageMode: PageReadingMode,
    colorFilter: androidx.compose.ui.graphics.ColorFilter?,
    matchesByPage: Map<Int, List<PdfSearchMatch>>,
    activeMatch: PdfSearchMatch?,
    textSelection: PdfTextSelection?,
    notesByPage: Map<Int, List<PdfNoteItem>>
) {
    var tiles by remember(session, sessionVersion) { mutableStateOf<List<PdfScreenTile>>(emptyList()) }
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary

    DisposableEffect(session, sessionVersion) {
        onDispose {
            val stale = tiles
            tiles = emptyList()
            stale.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }
    }

    suspend fun swapTiles(next: List<PdfScreenTile>) {
        val prev = tiles
        tiles = next
        if (prev.isNotEmpty()) {
            // Wait one display frame so Compose/Skia stops drawing previous bitmaps before recycling
            runCatching { withFrameNanos { } }
            prev.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }
    }

    LaunchedEffect(session, sessionVersion, listState) {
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
                    listState.firstVisibleItemScrollOffset
                )
            }
        }
            .distinctUntilChanged()
            .collectLatest { trigger ->
                if (trigger == null) {
                    swapTiles(emptyList())
                    return@collectLatest
                }
                delay(65)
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

                val visibleEntries = zoom.itemCoords.entries.toList()
                val renderedList = mutableListOf<PdfScreenTile>()

                try {
                    for ((pageIndex, cardCoords) in visibleEntries) {
                        if (!cardCoords.isAttached) continue
                        val cardRect = cardCoords.unclippedBoundsInWindow()
                        if (cardRect.width <= 1f || cardRect.height <= 1f) continue
                        val inter = cardRect.intersect(clipRect)
                        if (inter.width <= 4f || inter.height <= 4f) continue

                        val leftNorm = ((inter.left - cardRect.left) / cardRect.width).coerceIn(0f, 1f)
                        val topNorm = ((inter.top - cardRect.top) / cardRect.height).coerceIn(0f, 1f)
                        val rightNorm = ((inter.right - cardRect.left) / cardRect.width).coerceIn(0f, 1f)
                        val bottomNorm = ((inter.bottom - cardRect.top) / cardRect.height).coerceIn(0f, 1f)
                        val region = PdfNormRect(leftNorm, topNorm, rightNorm, bottomNorm).normalized()
                        if (region.width < 0.002f || region.height < 0.002f) continue

                        val targetW = inter.width.roundToInt().coerceAtLeast(32)
                        val targetH = inter.height.roundToInt().coerceAtLeast(32)
                        val rendered = suspendRunCatching {
                            session.renderPageRegion(pageIndex, region, targetW, targetH)
                        }.getOrNull() ?: continue

                        renderedList.add(
                            PdfScreenTile(
                                pageIndex = pageIndex,
                                bitmap = rendered.bitmap,
                                region = rendered.region,
                                leftPx = inter.left - vpRect.left,
                                topPx = inter.top - vpRect.top,
                                widthPx = inter.width,
                                heightPx = inter.height,
                                capturedScale = capturedScale,
                                capturedOffsetX = capturedOffX,
                                capturedOffsetY = capturedOffY,
                                capturedFirstIndex = capturedFirstIdx,
                                capturedFirstScroll = capturedFirstScroll,
                                version = sessionVersion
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
            if (!tile.bitmap.isRecycled && tile.version == sessionVersion) {
                val wDp = with(density) { tile.widthPx.toDp() }
                val hDp = with(density) { tile.heightPx.toDp() }
                val r = tile.region
                val corner = (12.dp * tile.capturedScale).coerceAtMost(24.dp)
                val shape = RoundedCornerShape(
                    topStart = if (r.left < 0.002f && r.top < 0.002f) corner else 0.dp,
                    topEnd = if (r.right > 0.998f && r.top < 0.002f) corner else 0.dp,
                    bottomStart = if (r.left < 0.002f && r.bottom > 0.998f) corner else 0.dp,
                    bottomEnd = if (r.right > 0.998f && r.bottom > 0.998f) corner else 0.dp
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

                    val pageMatches = matchesByPage[tile.pageIndex].orEmpty()
                    val pageSel = textSelection?.takeIf { it.pageIndex == tile.pageIndex }
                    val pageNotes = notesByPage[tile.pageIndex].orEmpty()
                    if (pageMatches.isNotEmpty() || pageSel != null || pageNotes.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            fun mapRect(nr: PdfNormRect): Pair<Offset, Size> {
                                val x = ((nr.left - r.left) / r.width) * size.width
                                val y = ((nr.top - r.top) / r.height) * size.height
                                val w = (nr.width / r.width) * size.width
                                val h = (nr.height / r.height) * size.height
                                return Offset(x, y) to Size(w.coerceAtLeast(4f), h.coerceAtLeast(4f))
                            }
                            pageMatches.forEach { match ->
                                val isCurrent = activeMatch != null &&
                                    activeMatch.pageIndex == tile.pageIndex &&
                                    match.charIndex == activeMatch.charIndex &&
                                    match.charCount == activeMatch.charCount
                                val fill = if (isCurrent) Color(0x99FF922B) else Color(0x66FFD43B)
                                match.rects.forEach { nr ->
                                    val (tl, sz) = mapRect(nr)
                                    drawRoundRect(
                                        color = fill,
                                        topLeft = tl,
                                        size = sz,
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    if (isCurrent) {
                                        drawRoundRect(
                                            color = Color(0xFFFF6B00),
                                            topLeft = tl,
                                            size = sz,
                                            cornerRadius = CornerRadius(4f, 4f),
                                            style = Stroke(width = 3f)
                                        )
                                    }
                                }
                            }
                            pageSel?.rects?.forEach { nr ->
                                val (tl, sz) = mapRect(nr)
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.34f),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                            pageNotes.forEach { note ->
                                val nx = ((note.xNorm - r.left) / r.width) * size.width
                                val ny = ((note.yNorm - r.top) / r.height) * size.height
                                if (nx in -32f..(size.width + 32f) && ny in -32f..(size.height + 32f)) {
                                    drawCircle(
                                        color = Color(0xFFFFD43B),
                                        radius = 12.dp.toPx(),
                                        center = Offset(nx, ny)
                                    )
                                    drawCircle(
                                        color = Color(0xFF9C6F00),
                                        radius = 12.dp.toPx(),
                                        center = Offset(nx, ny),
                                        style = Stroke(width = 2.dp.toPx())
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

@Composable
private fun PdfPageCard(
    session: PdfDocumentSession,
    sessionVersion: Int,
    pageIndex: Int,
    baseWidthPx: Int,
    zoom: DocumentZoomState<Int>,
    pageMode: PageReadingMode,
    colorFilter: androidx.compose.ui.graphics.ColorFilter?,
    activeTool: PdfAnnotationTool,
    activeColor: PdfAnnotationColor,
    pageMatches: List<PdfSearchMatch>,
    activeMatch: PdfSearchMatch?,
    pageSelection: PdfTextSelection?,
    pageNotes: List<PdfNoteItem>,
    pagePendingInk: List<PdfInkStroke>,
    onTextSelected: (PdfTextSelection?) -> Unit,
    onHighlightCommitted: (List<PdfNormRect>) -> Unit,
    onInkStrokeAdded: (PdfInkStroke) -> Unit,
    onNoteTapCreate: (Float, Float) -> Unit,
    onNoteClicked: (PdfNoteItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    var baseBitmap by remember(session, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var aspectRatio by remember(session, pageIndex) { mutableFloatStateOf(0.707f) }

    DisposableEffect(zoom, pageIndex) {
        onDispose { zoom.itemCoords.remove(pageIndex) }
    }

    // Always-cached crisp 1x base page (lightweight, never evicted by zoom!)
    LaunchedEffect(session, pageIndex, baseWidthPx, sessionVersion) {
        val sz = session.getPageSize(pageIndex)
        aspectRatio = sz.aspectRatio
        suspendRunCatching { session.renderPage(pageIndex, baseWidthPx) }
            .onSuccess { baseBitmap = it }
    }

    // Interactive state per page
    var dragPreviewRects by remember(session, pageIndex, activeTool) { mutableStateOf<List<PdfNormRect>>(emptyList()) }
    var dragFallbackRect by remember(session, pageIndex, activeTool) { mutableStateOf<PdfNormRect?>(null) }
    val liveStrokePoints = remember(session, pageIndex, activeTool) { mutableStateListOf<Pair<Float, Float>>() }

    val accent = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .onGloballyPositioned { zoom.itemCoords[pageIndex] = it }
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        val cardWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val cardHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val bmp = baseBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier
                    .fillMaxSize()
                    .pageReadingModeEffect(pageMode)
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }

        // Vector overlay: search highlights, text selection, live highlighter preview, live ink strokes
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Tap gesture for SELECT_TEXT (word tap) and NOTE (place note)
                .pointerInput(pageIndex, activeTool, cardWidthPx, cardHeightPx) {
                    if (activeTool != PdfAnnotationTool.SELECT_TEXT && activeTool != PdfAnnotationTool.NOTE) {
                        return@pointerInput
                    }
                    detectTapGestures { offset ->
                        val xn = (offset.x / cardWidthPx).coerceIn(0f, 1f)
                        val yn = (offset.y / cardHeightPx).coerceIn(0f, 1f)
                        when (activeTool) {
                            PdfAnnotationTool.SELECT_TEXT -> {
                                scope.launch {
                                    onTextSelected(session.selectWordAt(pageIndex, xn, yn))
                                }
                            }
                            PdfAnnotationTool.NOTE -> {
                                onNoteTapCreate(xn, yn)
                            }
                            PdfAnnotationTool.NONE,
                            PdfAnnotationTool.HIGHLIGHT,
                            PdfAnnotationTool.INK -> Unit
                        }
                    }
                }
                // Drag gesture for SELECT_TEXT, HIGHLIGHT, INK
                .pointerInput(pageIndex, activeTool, activeColor, cardWidthPx, cardHeightPx) {
                    if (activeTool != PdfAnnotationTool.SELECT_TEXT &&
                        activeTool != PdfAnnotationTool.HIGHLIGHT &&
                        activeTool != PdfAnnotationTool.INK
                    ) {
                        return@pointerInput
                    }
                    var startNorm = 0f to 0f
                    var endNorm = 0f to 0f
                    var lastQueryMs = 0L
                    var dragPreviewJob: Job? = null

                    detectDragGestures(
                        onDragStart = { pos ->
                            dragPreviewJob?.cancel()
                            dragPreviewJob = null
                            val xn = (pos.x / cardWidthPx).coerceIn(0f, 1f)
                            val yn = (pos.y / cardHeightPx).coerceIn(0f, 1f)
                            startNorm = xn to yn
                            endNorm = xn to yn
                            if (activeTool == PdfAnnotationTool.INK) {
                                liveStrokePoints.clear()
                                liveStrokePoints.add(xn to yn)
                            } else {
                                dragPreviewRects = emptyList()
                                dragFallbackRect = null
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val xn = (change.position.x / cardWidthPx).coerceIn(0f, 1f)
                            val yn = (change.position.y / cardHeightPx).coerceIn(0f, 1f)
                            endNorm = xn to yn

                            if (activeTool == PdfAnnotationTool.INK) {
                                val prev = liveStrokePoints.lastOrNull()
                                if (prev == null || abs(prev.first - xn) > 0.002f || abs(prev.second - yn) > 0.002f) {
                                    liveStrokePoints.add(xn to yn)
                                }
                            } else {
                                val now = System.currentTimeMillis()
                                val box = PdfNormRect(startNorm.first, startNorm.second, endNorm.first, endNorm.second).normalized()
                                dragFallbackRect = box
                                if (now - lastQueryMs > 65L) {
                                    lastQueryMs = now
                                    val sx = startNorm.first
                                    val sy = startNorm.second
                                    val ex = endNorm.first
                                    val ey = endNorm.second
                                    dragPreviewJob?.cancel()
                                    dragPreviewJob = scope.launch {
                                        val sel = suspendRunCatching {
                                            session.selectTextRange(pageIndex, sx, sy, ex, ey)
                                        }.getOrNull()
                                        dragPreviewRects = sel?.rects.orEmpty()
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            dragPreviewJob?.cancel()
                            dragPreviewJob = null
                            when (activeTool) {
                                PdfAnnotationTool.INK -> {
                                    if (liveStrokePoints.size >= 2) {
                                        onInkStrokeAdded(
                                            PdfInkStroke(
                                                points = liveStrokePoints.toList(),
                                                colorArgb = activeColor.argb
                                            )
                                        )
                                    }
                                    liveStrokePoints.clear()
                                }
                                PdfAnnotationTool.SELECT_TEXT -> {
                                    val sx = startNorm.first
                                    val sy = startNorm.second
                                    val ex = endNorm.first
                                    val ey = endNorm.second
                                    dragPreviewRects = emptyList()
                                    dragFallbackRect = null
                                    scope.launch {
                                        onTextSelected(session.selectTextRange(pageIndex, sx, sy, ex, ey))
                                    }
                                }
                                PdfAnnotationTool.HIGHLIGHT -> {
                                    val sx = startNorm.first
                                    val sy = startNorm.second
                                    val ex = endNorm.first
                                    val ey = endNorm.second
                                    val fallback = dragFallbackRect
                                    dragPreviewRects = emptyList()
                                    dragFallbackRect = null
                                    scope.launch {
                                        val sel = session.selectTextRange(pageIndex, sx, sy, ex, ey)
                                        val rects = sel?.rects?.takeIf { it.isNotEmpty() } ?: run {
                                            // Scanned PDF fallback: highlight the swept band directly
                                            val fb = fallback?.takeIf { it.width > 0.015f }
                                            if (fb != null) {
                                                val h = fb.height.coerceAtLeast(0.022f)
                                                val midY = (fb.top + fb.bottom) / 2f
                                                listOf(
                                                    PdfNormRect(
                                                        fb.left,
                                                        (midY - h / 2f).coerceIn(0f, 1f),
                                                        fb.right,
                                                        (midY + h / 2f).coerceIn(0f, 1f)
                                                    )
                                                )
                                            } else emptyList()
                                        }
                                        if (rects.isNotEmpty()) {
                                            onHighlightCommitted(rects)
                                        }
                                    }
                                }
                                PdfAnnotationTool.NONE,
                                PdfAnnotationTool.NOTE -> Unit
                            }
                        },
                        onDragCancel = {
                            dragPreviewJob?.cancel()
                            dragPreviewJob = null
                            dragPreviewRects = emptyList()
                            dragFallbackRect = null
                            liveStrokePoints.clear()
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height

            // 1. Search matches
            pageMatches.forEach { match ->
                val isCurrent = activeMatch != null &&
                    match.charIndex == activeMatch.charIndex &&
                    match.charCount == activeMatch.charCount
                val fill = if (isCurrent) Color(0x99FF922B) else Color(0x66FFD43B)
                match.rects.forEach { r ->
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(r.left * w, r.top * h),
                        size = Size((r.width * w).coerceAtLeast(4f), (r.height * h).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    if (isCurrent) {
                        drawRoundRect(
                            color = Color(0xFFFF6B00),
                            topLeft = Offset(r.left * w, r.top * h),
                            size = Size((r.width * w).coerceAtLeast(4f), (r.height * h).coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }

            // 2. Confirmed text selection
            pageSelection?.rects?.forEach { r ->
                drawRoundRect(
                    color = accent.copy(alpha = 0.34f),
                    topLeft = Offset(r.left * w, r.top * h),
                    size = Size((r.width * w).coerceAtLeast(4f), (r.height * h).coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // 3. Live drag selection / highlight preview
            val previewFill = if (activeTool == PdfAnnotationTool.HIGHLIGHT) {
                Color(activeColor.argb).copy(alpha = 0.45f)
            } else {
                accent.copy(alpha = 0.28f)
            }
            if (dragPreviewRects.isNotEmpty()) {
                dragPreviewRects.forEach { r ->
                    drawRoundRect(
                        color = previewFill,
                        topLeft = Offset(r.left * w, r.top * h),
                        size = Size((r.width * w).coerceAtLeast(4f), (r.height * h).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            } else if (dragFallbackRect != null) {
                val fb = dragFallbackRect!!
                val bandH = fb.height.coerceAtLeast(0.022f)
                val top = ((fb.top + fb.bottom) / 2f - bandH / 2f).coerceIn(0f, 1f)
                drawRoundRect(
                    color = previewFill,
                    topLeft = Offset(fb.left * w, top * h),
                    size = Size((fb.width * w).coerceAtLeast(6f), (bandH * h).coerceAtLeast(6f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // 4. Pending (uncommitted) Ink strokes + active live stroke
            fun drawInkStroke(points: List<Pair<Float, Float>>, colorArgb: Int, widthNorm: Float) {
                if (points.size < 2) return
                val path = Path().apply {
                    moveTo(points[0].first * w, points[0].second * h)
                    for (i in 1 until points.size) {
                        lineTo(points[i].first * w, points[i].second * h)
                    }
                }
                drawPath(
                    path = path,
                    color = Color(colorArgb).copy(alpha = 0.92f),
                    style = Stroke(
                        width = (widthNorm * w).coerceIn(2.5f, 18f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            pagePendingInk.forEach { stroke ->
                drawInkStroke(stroke.points, stroke.colorArgb, stroke.strokeWidthNorm)
            }
            if (liveStrokePoints.size >= 2) {
                drawInkStroke(liveStrokePoints, activeColor.argb, 0.0055f)
            }
        }

        // Interactive sticky-note badges
        pageNotes.forEach { note ->
            val badgePx = with(LocalDensity.current) { 28.dp.toPx() }
            val ox = (note.xNorm * cardWidthPx - badgePx / 2f).roundToInt()
                .coerceIn(0, (cardWidthPx - badgePx).roundToInt().coerceAtLeast(0))
            val oy = (note.yNorm * cardHeightPx - badgePx / 2f).roundToInt()
                .coerceIn(0, (cardHeightPx - badgePx).roundToInt().coerceAtLeast(0))
            Box(
                modifier = Modifier
                    .offset { IntOffset(ox, oy) }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFD43B))
                    .border(1.5.dp, Color(0xFF4A3B00).copy(alpha = 0.65f), CircleShape)
                    .clickable { onNoteClicked(note) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Comment,
                    contentDescription = "Заметка",
                    tint = Color(0xFF2B2100),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
internal fun PdfSearchOverlayBar(
    query: String,
    isSearching: Boolean,
    matchCount: Int,
    activeIndex: Int,
    config: AppThemeConfig,
    isDarkSurface: Boolean,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        darkSurfaceOverride = isDarkSurface,
        cornerRadius = adaptiveBarCornerDp(config),
        modifier = modifier.fillMaxWidth()
    ) {
        val fg = LocalContentColor.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = fg.copy(alpha = 0.72f),
                modifier = Modifier.size(19.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Поиск по PDF...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg.copy(alpha = 0.55f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = fg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (matchCount > 0) onNext() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isSearching) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (query.isNotBlank()) {
                Text(
                    text = if (matchCount > 0) "${activeIndex + 1}/$matchCount" else "0",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (matchCount > 0) fg else MaterialTheme.colorScheme.error
                )
            }

            ViewerActionIconButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Предыдущее",
                config = config,
                isDarkSurface = isDarkSurface,
                fg = if (matchCount > 0) fg else fg.copy(alpha = 0.35f),
                enabled = matchCount > 0,
                onClick = onPrev
            )
            ViewerActionIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Следующее",
                config = config,
                isDarkSurface = isDarkSurface,
                fg = if (matchCount > 0) fg else fg.copy(alpha = 0.35f),
                enabled = matchCount > 0,
                onClick = onNext
            )
            ViewerActionIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Закрыть поиск",
                config = config,
                isDarkSurface = isDarkSurface,
                fg = fg,
                onClick = onClose
            )
        }
    }
}

@Composable
internal fun PdfSelectionActionBar(
    selection: PdfTextSelection,
    config: AppThemeConfig,
    isDarkSurface: Boolean,
    onCopy: () -> Unit,
    onHighlight: () -> Unit,
    onClear: () -> Unit
) {
    GlassSurface(
        darkSurfaceOverride = isDarkSurface,
        cornerRadius = adaptiveCornerDp(config),
        modifier = Modifier.fillMaxWidth()
    ) {
        val fg = LocalContentColor.current
        val chipCorner = adaptiveChipCornerDp(config)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "«${selection.text}»",
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = onCopy,
                shape = RoundedCornerShape(chipCorner),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Копировать", fontSize = 12.sp)
            }
            Button(
                onClick = onHighlight,
                shape = RoundedCornerShape(chipCorner),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Rounded.BorderColor, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Маркер", fontSize = 12.sp)
            }
            ViewerActionIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Снять выделение",
                config = config,
                isDarkSurface = isDarkSurface,
                fg = fg,
                onClick = onClear
            )
        }
    }
}

@Composable
internal fun PdfAnnotationDock(
    activeTool: PdfAnnotationTool,
    activeColor: PdfAnnotationColor,
    pendingInkCount: Int,
    isBusy: Boolean,
    config: AppThemeConfig,
    isDarkSurface: Boolean,
    onSelectTool: (PdfAnnotationTool) -> Unit,
    onSelectColor: (PdfAnnotationColor) -> Unit,
    onUndoInkStroke: () -> Unit,
    onCommitInk: () -> Unit,
    onUndoLastAnnotation: () -> Unit
) {
    GlassSurface(
        darkSurfaceOverride = isDarkSurface,
        cornerRadius = adaptiveCornerDp(config),
        modifier = Modifier.fillMaxWidth()
    ) {
        val fg = LocalContentColor.current
        val chipCorner = adaptiveChipCornerDp(config)
        val accent = MaterialTheme.colorScheme.primary
        val isM3 = config.style == UiStyle.MATERIAL_3_EXPRESSIVE
        val pillBg = if (isM3) {
            if (isDarkSurface) lerp(Color(0xFF282D38), accent, 0.28f)
            else lerp(Color(0xFFE9EDF7), accent, 0.20f)
        } else {
            fg.copy(alpha = if (isDarkSurface) 0.11f else 0.08f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Tool picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tools = listOf(
                    Triple(PdfAnnotationTool.SELECT_TEXT, Icons.Rounded.TextFields, "Текст"),
                    Triple(PdfAnnotationTool.HIGHLIGHT, Icons.Rounded.BorderColor, "Маркер"),
                    Triple(PdfAnnotationTool.INK, Icons.Rounded.Draw, "Ручка"),
                    Triple(PdfAnnotationTool.NOTE, Icons.AutoMirrored.Rounded.Comment, "Заметка")
                )
                tools.forEach { (tool, icon, label) ->
                    val selected = activeTool == tool
                    val shape = RoundedCornerShape(chipCorner)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (selected) accent else pillBg)
                            .clickable {
                                onSelectTool(if (selected) PdfAnnotationTool.NONE else tool)
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else fg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Row 2: Color swatches + Undo / Commit Ink actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PdfAnnotationColor.entries.forEach { c ->
                        val selected = activeColor == c
                        Box(
                            modifier = Modifier
                                .size(if (selected) 28.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color(c.argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) fg else fg.copy(alpha = 0.28f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectColor(c) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeTool == PdfAnnotationTool.INK && pendingInkCount > 0) {
                        FilledTonalButton(
                            onClick = onUndoInkStroke,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(chipCorner),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Button(
                            onClick = onCommitInk,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(chipCorner),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("В PDF ($pendingInkCount)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onUndoLastAnnotation,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(chipCorner),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Отмена", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Helpful one-line hint for the active tool
            val hint = when (activeTool) {
                PdfAnnotationTool.SELECT_TEXT -> "Нажмите на слово или проведите пальцем, чтобы выделить текст"
                PdfAnnotationTool.HIGHLIGHT -> "Проведите пальцем по тексту, чтобы сразу выделить маркером"
                PdfAnnotationTool.INK -> "Рисуйте пальцем по странице и нажмите «В PDF» для записи"
                PdfAnnotationTool.NOTE -> "Коснитесь нужного места страницы, чтобы оставить заметку"
                PdfAnnotationTool.NONE -> "Выберите инструмент или закройте панель для обычного скролла"
            }
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
internal fun PdfPasswordDialog(
    wrongPassword: Boolean,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AdaptiveDialog(
        title = "Защищённый PDF",
        subtitle = "Введите пароль для расшифровки документа",
        icon = Icons.Rounded.Lock,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
            Button(
                onClick = { onSubmit(password) },
                enabled = password.isNotEmpty()
            ) {
                Text("Открыть")
            }
        }
    ) {
        val fg = LocalContentColor.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(fg.copy(alpha = 0.08f))
                .border(1.dp, fg.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (password.isEmpty()) {
                    Text(
                        text = "Пароль PDF",
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg.copy(alpha = 0.55f)
                    )
                }
                BasicTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    textStyle = TextStyle(color = fg, fontSize = 15.sp),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = {
                        if (password.isNotEmpty()) onSubmit(password)
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Icon(
                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = "Показать пароль",
                tint = fg.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(22.dp)
                    .clickable { visible = !visible }
            )
        }
        if (wrongPassword) {
            Text(
                text = "Неверный пароль. Попробуйте ещё раз.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
internal fun PdfTocAndJumpDialog(
    bookmarks: List<PdfBookmark>,
    currentPage: Int,
    pageCount: Int,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pageInput by remember { mutableStateOf("${currentPage + 1}") }
    val parsedPage = pageInput.toIntOrNull()?.minus(1)
    val validPage = parsedPage != null && parsedPage in 0 until pageCount

    AdaptiveDialog(
        title = "Оглавление и переход",
        subtitle = "Всего страниц: $pageCount",
        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
            Button(
                onClick = {
                    if (parsedPage != null && parsedPage in 0 until pageCount) {
                        onJumpToPage(parsedPage)
                        onDismiss()
                    }
                },
                enabled = validPage
            ) {
                Text("Перейти")
            }
        }
    ) {
        val fg = LocalContentColor.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Стр. №",
                style = MaterialTheme.typography.labelLarge,
                color = fg.copy(alpha = 0.8f)
            )
            AdaptiveTextField(
                value = pageInput,
                onValueChange = { raw -> pageInput = raw.filter { it.isDigit() }.take(5) },
                placeholder = "1..$pageCount",
                modifier = Modifier.weight(1f)
            )
        }

        if (bookmarks.isEmpty()) {
            Text(
                text = "В этом PDF нет встроенного оглавления (закладок).",
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.65f)
            )
        } else {
            HorizontalDivider(color = fg.copy(alpha = 0.14f))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = bookmarks,
                    key = { idx, item -> "${idx}_${item.pageIndex}_${item.title}" }
                ) { _, item ->
                    val isCurrent = item.pageIndex == currentPage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else Color.Transparent
                            )
                            .clickable {
                                onJumpToPage(item.pageIndex)
                                onDismiss()
                            }
                            .padding(
                                start = (8 + item.depth * 14).dp,
                                end = 10.dp,
                                top = 9.dp,
                                bottom = 9.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (item.depth == 0 || isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else fg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${item.pageIndex + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = fg.copy(alpha = 0.62f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfNoteEditorDialog(
    pageIndex: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf("") }

    AdaptiveDialog(
        title = "Новая заметка",
        subtitle = "Страница ${pageIndex + 1}",
        icon = Icons.AutoMirrored.Rounded.Comment,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
            Button(
                onClick = { onSave(text) },
                enabled = text.isNotBlank()
            ) {
                Text("Добавить")
            }
        }
    ) {
        AdaptiveTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = "Текст комментария к странице..."
        )
    }
}

@Composable
internal fun PdfNoteViewerDialog(
    note: PdfNoteItem,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AdaptiveDialog(
        title = "Заметка • стр. ${note.pageIndex + 1}",
        subtitle = note.author?.takeIf { it.isNotBlank() },
        icon = Icons.AutoMirrored.Rounded.Comment,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Удалить")
            }
            Button(onClick = onDismiss) {
                Text("Готово")
            }
        }
    ) {
        Text(
            text = note.content,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current
        )
    }
}
