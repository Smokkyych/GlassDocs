package com.smokkych.glassdocs.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smokkych.glassdocs.AppContainer
import com.smokkych.glassdocs.MainNavViewModel
import com.smokkych.glassdocs.R
import com.smokkych.glassdocs.ViewerRetainedState
import com.smokkych.glassdocs.core.files.DocumentCategory
import com.smokkych.glassdocs.core.files.DocumentFormat
import com.smokkych.glassdocs.core.files.DocumentItem
import com.smokkych.glassdocs.core.files.DocumentSource
import com.smokkych.glassdocs.core.files.FileRepository
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import com.smokkych.glassdocs.core.files.OpenedWorkspace
import com.smokkych.glassdocs.core.files.SaveResult
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveDialog
import com.smokkych.glassdocs.core.ui.AdaptiveModalHostState
import com.smokkych.glassdocs.core.ui.AdaptiveModalOverlay
import com.smokkych.glassdocs.core.ui.AppThemeConfig
import com.smokkych.glassdocs.core.ui.DocumentFont
import com.smokkych.glassdocs.core.ui.GlassSurface
import com.smokkych.glassdocs.core.ui.LocalCustomFontManager
import com.smokkych.glassdocs.core.ui.LocalGlassBackdrop
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.NavTransitionStyle
import com.smokkych.glassdocs.core.ui.PageReadingMode
import com.smokkych.glassdocs.core.ui.UiStyle
import com.smokkych.glassdocs.core.ui.adaptiveBarCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveStyleIconShape
import com.smokkych.glassdocs.core.ui.glassRoot
import com.smokkych.glassdocs.core.ui.rememberGlassBackdrop
import com.smokkych.glassdocs.engine.office.LokConversionResult
import com.smokkych.glassdocs.engine.office.LokDocumentInfo
import com.smokkych.glassdocs.engine.office.LokDocumentType
import com.smokkych.glassdocs.engine.office.LokOpenResult
import com.smokkych.glassdocs.engine.pdf.PdfAnnotationColor
import com.smokkych.glassdocs.engine.pdf.PdfAnnotationEditor
import com.smokkych.glassdocs.engine.pdf.PdfAnnotationTool
import com.smokkych.glassdocs.engine.pdf.PdfBookmark
import com.smokkych.glassdocs.engine.pdf.PdfDocumentSession
import com.smokkych.glassdocs.engine.pdf.PdfInkStroke
import com.smokkych.glassdocs.engine.pdf.PdfNoteItem
import com.smokkych.glassdocs.engine.pdf.PdfOpenResult
import com.smokkych.glassdocs.engine.pdf.PdfSearchMatch
import com.smokkych.glassdocs.engine.pdf.PdfTextSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import java.io.File
import java.io.RandomAccessFile

private const val EDITABLE_TEXT_LIMIT_BYTES = 512 * 1024L
private const val LARGE_TEXT_CHUNK_BYTES = 128 * 1024

@Composable
fun ViewerScreen(
    container: AppContainer,
    navViewModel: MainNavViewModel,
    document: DocumentItem,
    onReplaceDocument: (DocumentItem) -> Unit = {},
    onOpenPdfTool: (PdfToolkitTool) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig by container.themeRepository.config.collectAsState()
    val recentsList by container.fileRepository.recents.collectAsState()
    val scannedList by container.fileRepository.scannedFiles.collectAsState()
    val isFavorite = remember(recentsList, scannedList, document.id, document.isFavorite) {
        recentsList.firstOrNull { it.id == document.id }?.isFavorite
            ?: scannedList.firstOrNull { it.id == document.id }?.isFavorite
            ?: document.isFavorite
    }
    var typographySheetVisible by remember(document.id) { mutableStateOf(false) }
    var fileMenuVisible by remember(document.id) { mutableStateOf(false) }
    var fileMenuMounted by remember(document.id) { mutableStateOf(false) }
    var fileInfoVisible by remember(document.id) { mutableStateOf(false) }
    var confirmRemoveRecent by remember(document.id) { mutableStateOf(false) }
    var printPreparing by remember(document.id) { mutableStateOf(false) }

    val retained = remember(document.id) {
        navViewModel.retainedViewerState?.takeIf { it.documentId == document.id }
    }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val viewerBackdrop = rememberGlassBackdrop()
    val viewerModalHost = remember { AdaptiveModalHostState() }
    val officeRenderMutex = remember(document.id) { Mutex() }

    var workspace by remember(document.id) { mutableStateOf<OpenedWorkspace?>(null) }
    var loadError by remember(document.id) { mutableStateOf<String?>(null) }
    var isPermissionDenied by remember(document.id) { mutableStateOf(false) }
    var hudVisible by remember(document.id) { mutableStateOf(!themeConfig.viewerStartImmersive) }
    var isEditing by remember(document.id) { mutableStateOf(retained?.isEditing ?: false) }
    var isDirty by remember(document.id) { mutableStateOf(retained?.isDirty ?: false) }
    var confirmDiscardChanges by remember(document.id) { mutableStateOf(false) }
    var showDraftBanner by remember(document.id) { mutableStateOf(false) }
    var officeEncryptedSaveWarning by remember(document.id) { mutableStateOf(false) }

    // Text / Markdown state (with chunked streaming protection for large >512 KB text/log files)
    var textContent by remember(document.id) { mutableStateOf(retained?.textContent.orEmpty()) }
    var isLargeTextFile by remember(document.id) { mutableStateOf(false) }
    var largeTextFileBytes by remember(document.id) { mutableLongStateOf(0L) }
    var largeTextChunkIndex by remember(document.id) { mutableIntStateOf(retained?.largeTextChunkIndex ?: 0) }
    var largeTextChunkCount by remember(document.id) { mutableIntStateOf(1) }
    var largeTextChunkLines by remember(document.id) { mutableStateOf<List<String>>(emptyList()) }
    val undoStack = remember(document.id) { mutableStateListOf<String>() }
    val redoStack = remember(document.id) { mutableStateListOf<String>() }

    // PDF Stage 2 state (PDFium + PDFBox-Android)
    var pdfSession by remember(document.id) { mutableStateOf<PdfDocumentSession?>(null) }
    var pdfSessionVersion by remember(document.id) { mutableIntStateOf(0) }
    var currentPdfPage by remember(document.id) { mutableIntStateOf(retained?.currentPdfPage ?: document.lastPage.coerceAtLeast(0)) }
    var pdfPasswordRequired by remember(document.id) { mutableStateOf(false) }
    var pdfWrongPassword by remember(document.id) { mutableStateOf(false) }
    var activePdfPassword by remember(document.id) { mutableStateOf(retained?.pdfPassword) }
    var pdfBookmarks by remember(document.id) { mutableStateOf<List<PdfBookmark>>(emptyList()) }
    var pdfNotes by remember(document.id) { mutableStateOf<List<PdfNoteItem>>(emptyList()) }
    var pdfTocDialogVisible by remember(document.id) { mutableStateOf(false) }

    // PDF Search state
    var pdfSearchVisible by remember(document.id) { mutableStateOf(false) }
    var pdfSearchQuery by remember(document.id) { mutableStateOf("") }
    var pdfSearchLoading by remember(document.id) { mutableStateOf(false) }
    var pdfSearchMatches by remember(document.id) { mutableStateOf<List<PdfSearchMatch>>(emptyList()) }
    var pdfActiveMatchIdx by remember(document.id) { mutableIntStateOf(0) }

    // PDF Annotations & Selection state
    var pdfToolsVisible by remember(document.id) { mutableStateOf(false) }
    var pdfActiveTool by remember(document.id) { mutableStateOf(PdfAnnotationTool.NONE) }
    var pdfActiveColor by remember(document.id) { mutableStateOf(PdfAnnotationColor.YELLOW) }
    var pdfTextSelection by remember(document.id) { mutableStateOf<PdfTextSelection?>(null) }
    var pdfPendingInkPage by remember(document.id) { mutableStateOf<Int?>(null) }
    val pdfPendingInkStrokes = remember(document.id) { mutableStateListOf<PdfInkStroke>() }
    var pdfPendingNoteTarget by remember(document.id) { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var pdfSelectedNote by remember(document.id) { mutableStateOf<PdfNoteItem?>(null) }
    var pdfAnnotBusy by remember(document.id) { mutableStateOf(false) }

    val pdfListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (retained?.currentPdfPage ?: document.lastPage).coerceAtLeast(0)
    )

    // Office (:doc_engine) state
    var lokAvailable by remember(document.id) { mutableStateOf<Boolean?>(null) }
    var officeDocInfo by remember(document.id) { mutableStateOf<LokDocumentInfo?>(null) }
    var officeActivePart by remember(document.id) { mutableIntStateOf(retained?.officeActivePart ?: 0) }
    var officeVisibleIndex by remember(document.id) { mutableIntStateOf(retained?.officeVisibleIndex ?: document.lastPage.coerceAtLeast(0)) }
    var officeRenderRevision by remember(document.id) { mutableIntStateOf(0) }
    var officePasswordRequired by remember(document.id) { mutableStateOf(false) }
    var officeWrongPassword by remember(document.id) { mutableStateOf(false) }
    var activeOfficePassword by remember(document.id) { mutableStateOf(retained?.officePassword) }
    var officePresentationMode by remember(document.id) { mutableStateOf(false) }
    val officeUnoStates by container.lokClient.unoStates.collectAsState()
    val officeCursorRect by container.lokClient.cursorRect.collectAsState()
    val officeSelectionRects by container.lokClient.selectionRects.collectAsState()
    val officeSelectionStartHandle by container.lokClient.selectionStartHandle.collectAsState()
    val officeSelectionEndHandle by container.lokClient.selectionEndHandle.collectAsState()
    val officeListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (retained?.officeVisibleIndex ?: document.lastPage).coerceAtLeast(0)
    )

    val openPdfWithPassword: suspend (OpenedWorkspace, String?) -> Unit = { ws, pwd ->
        when (val result = PdfDocumentSession.open(context, ws.workingFile, pwd)) {
            is PdfOpenResult.Success -> {
                if (!coroutineContext.isActive) {
                    result.session.close()
                } else {
                    try {
                        pdfSession?.close()
                        pdfSession = result.session
                        activePdfPassword = pwd
                        pdfSessionVersion++
                        pdfPasswordRequired = false
                        pdfWrongPassword = false
                        currentPdfPage = currentPdfPage.coerceIn(0, (result.session.pageCount - 1).coerceAtLeast(0))
                        pdfBookmarks = result.session.getTableOfContents()
                        pdfNotes = PdfAnnotationEditor.readNotes(context, ws.workingFile, pwd)
                    } catch (ce: CancellationException) {
                        result.session.close()
                        if (pdfSession === result.session) pdfSession = null
                        throw ce
                    }
                }
            }
            is PdfOpenResult.PasswordRequired -> {
                pdfPasswordRequired = true
                pdfWrongPassword = result.wrongPassword
            }
        }
    }

    val openOfficeWithPassword: suspend (OpenedWorkspace, String?) -> Unit = { ws, pwd ->
        when (val result = container.lokClient.openDocument(ws.workingFile, pwd)) {
            is LokOpenResult.Success -> {
                officeDocInfo = result.info
                activeOfficePassword = pwd
                val targetPart = officeActivePart.coerceIn(0, (result.info.partsCount - 1).coerceAtLeast(0))
                officeActivePart = targetPart
                if (targetPart != 0) {
                    container.lokClient.selectPart(targetPart)?.let { officeDocInfo = it }
                }
                officeRenderRevision++
                officePasswordRequired = false
                officeWrongPassword = false
            }
            is LokOpenResult.PasswordRequired -> {
                officePasswordRequired = true
                officeWrongPassword = result.wrongPassword
            }
            is LokOpenResult.Error -> {
                loadError = result.message
            }
        }
    }

    val flushOfficeToWorkingFile: suspend (OpenedWorkspace) -> Boolean = { ws ->
        val tmpSave = File(ws.workingFile.parentFile, "${ws.workingFile.name}.loksave")
        val saved = container.lokClient.saveAs(tmpSave, document.format.extension)
        if (saved && tmpSave.exists() && tmpSave.length() > 0L) {
            withContext(Dispatchers.IO) {
                tmpSave.copyTo(ws.workingFile, overwrite = true)
                tmpSave.delete()
            }
            true
        } else {
            runCatching { tmpSave.delete() }
            false
        }
    }

    val openContract = remember { PersistableOpenDocument() }
    val reselectLauncher = rememberLauncherForActivityResult(
        contract = openContract
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.removeRecent(document.id)
                    container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                }.onSuccess { replacement ->
                    onReplaceDocument(replacement)
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось открыть выбранный файл")
                }
            }
        }
    }

    val saveAsContract = remember(document.format.mimeType) { PersistableCreateDocument(document.format.mimeType) }
    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = saveAsContract
    ) { targetUri: Uri? ->
        val ws = workspace ?: return@rememberLauncherForActivityResult
        if (targetUri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.persistUriPermission(targetUri)
                    when {
                        document.format.isTextEditable && !isLargeTextFile -> {
                            withContext(Dispatchers.IO) { ws.workingFile.writeText(textContent) }
                        }
                        document.format.isOffice && officeDocInfo != null -> {
                            val ok = flushOfficeToWorkingFile(ws)
                            if (!ok) {
                                snackbarHostState.showSnackbar("Не удалось сохранить изменения через LibreOfficeKit")
                                return@launch
                            }
                        }
                    }
                    when (val res = container.workspaceManager.saveAs(ws, targetUri)) {
                        is SaveResult.Saved -> {
                            isDirty = false
                            snackbarHostState.showSnackbar("Сохранено в новый файл")
                        }
                        is SaveResult.Error -> snackbarHostState.showSnackbar(res.message)
                        SaveResult.ReadOnlyNeedsSaveAs -> Unit
                    }
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось сохранить файл")
                }
            }
        }
    }

    // Open isolated workspace
    LaunchedEffect(document.id) {
        workspace = null
        loadError = null
        isPermissionDenied = false
        pdfPasswordRequired = false
        pdfWrongPassword = false
        pdfBookmarks = emptyList()
        pdfNotes = emptyList()
        pdfSearchMatches = emptyList()
        pdfTextSelection = null
        pdfPendingInkStrokes.clear()
        pdfPendingInkPage = null
        officeDocInfo = null
        officePasswordRequired = false
        officeWrongPassword = false
        officePresentationMode = false

        if (document.format == DocumentFormat.UNKNOWN) {
            loadError = "Формат файла «${document.displayName}» не поддерживается для просмотра."
            return@LaunchedEffect
        }

        suspendRunCatching {
            val ws = container.workspaceManager.openWorkspace(document)
            // If returning from a config change with an active draft backup, restore workingFile silently
            val retainedState = retained
            if (retainedState != null && retainedState.isDirty && ws.existingDraft != null) {
                container.workspaceManager.restoreDraftIntoWorkspace(ws)
                showDraftBanner = false
            } else {
                showDraftBanner = ws.existingDraft != null
            }
            workspace = ws
            container.fileRepository.recordOpened(document)

            when {
                document.format == DocumentFormat.PDF -> {
                    openPdfWithPassword(ws, activePdfPassword)
                }
                document.format.isOffice -> {
                    val installed = container.lokClient.isNativeEngineInstalled()
                    lokAvailable = installed
                    if (installed) {
                        openOfficeWithPassword(ws, activeOfficePassword)
                    }
                }
                document.format.isTextEditable -> {
                    val fileLen = ws.workingFile.length()
                    if (fileLen > EDITABLE_TEXT_LIMIT_BYTES) {
                        isLargeTextFile = true
                        largeTextFileBytes = fileLen
                        largeTextChunkCount = ((fileLen + LARGE_TEXT_CHUNK_BYTES - 1) / LARGE_TEXT_CHUNK_BYTES)
                            .toInt()
                            .coerceAtLeast(1)
                        val chunkIdx = largeTextChunkIndex.coerceIn(0, (largeTextChunkCount - 1).coerceAtLeast(0))
                        largeTextChunkIndex = chunkIdx
                        textContent = ""
                        largeTextChunkLines = withContext(Dispatchers.IO) {
                            readUtf8Chunk(ws.workingFile, chunkIdx, LARGE_TEXT_CHUNK_BYTES).split('\n')
                        }
                    } else {
                        isLargeTextFile = false
                        largeTextFileBytes = fileLen
                        largeTextChunkIndex = 0
                        largeTextChunkCount = 1
                        largeTextChunkLines = emptyList()
                        if (retainedState?.textContent != null && retainedState.isDirty) {
                            textContent = retainedState.textContent
                        } else {
                            textContent = withContext(Dispatchers.IO) { ws.workingFile.readText() }
                        }
                    }
                }
                else -> {
                    loadError = "Формат файла «${document.displayName}» не поддерживается для просмотра."
                }
            }
        }.onFailure { err ->
            if (err is SecurityException || err.message?.contains("Permission Denial", ignoreCase = true) == true) {
                isPermissionDenied = true
                loadError = "Доступ к этому файлу истёк после перезапуска приложения (временное разрешение SAF)."
            } else {
                loadError = err.localizedMessage ?: "Не удалось открыть файл"
            }
        }
    }

    // Clear text selection when exiting Office editing mode
    LaunchedEffect(isEditing, document.id) {
        if (!isEditing && document.format.isOffice && officeDocInfo != null) {
            container.lokClient.resetSelection()
        }
    }

    // Listen to LOK tile invalidations with leading + trailing coalescing so final edits never drop
    LaunchedEffect(document.id, officeDocInfo != null) {
        if (!document.format.isOffice || officeDocInfo == null) return@LaunchedEffect
        var lastRefreshMs = 0L
        var trailingRefreshJob: Job? = null
        container.lokClient.tileInvalidations.collect { signal ->
            val now = System.currentTimeMillis()
            if (signal.startsWith("SIZE:")) {
                container.lokClient.refreshDocumentInfo()?.let { officeDocInfo = it }
            }
            val elapsed = now - lastRefreshMs
            if (elapsed >= 140L) {
                trailingRefreshJob?.cancel()
                trailingRefreshJob = null
                lastRefreshMs = now
                officeRenderRevision++
            } else if (trailingRefreshJob?.isActive != true) {
                val waitMs = (140L - elapsed).coerceAtLeast(16L)
                trailingRefreshJob = launch {
                    delay(waitMs)
                    lastRefreshMs = System.currentTimeMillis()
                    officeRenderRevision++
                }
            }
        }
    }

    // Debounced full-text PDF search
    LaunchedEffect(pdfSearchVisible, pdfSearchQuery, pdfSession) {
        val session = pdfSession
        if (!pdfSearchVisible || session == null || pdfSearchQuery.isBlank()) {
            pdfSearchMatches = emptyList()
            pdfActiveMatchIdx = 0
            pdfSearchLoading = false
            return@LaunchedEffect
        }
        pdfSearchLoading = true
        delay(260)
        val matches = suspendRunCatching { session.searchText(pdfSearchQuery) }.getOrDefault(emptyList())
        pdfSearchMatches = matches
        pdfActiveMatchIdx = 0
        pdfSearchLoading = false
        if (matches.isNotEmpty()) {
            pdfListState.animateScrollToItem(matches[0].pageIndex)
        }
    }

    // Helper: write annotation via PDFBox, reload PDFium session and refresh notes
    val applyPdfEdit: (String, suspend (OpenedWorkspace, PdfDocumentSession) -> Boolean) -> Unit = { successMsg, action ->
        val ws = workspace
        val session = pdfSession
        if (ws != null && session != null && !pdfAnnotBusy) {
            scope.launch {
                pdfAnnotBusy = true
                try {
                    suspendRunCatching {
                        val changed = action(ws, session)
                        if (changed) {
                            session.reload()
                            pdfSessionVersion++
                            pdfNotes = PdfAnnotationEditor.readNotes(context, ws.workingFile, session.password)
                            isDirty = true
                            snackbarHostState.showSnackbar(successMsg)
                        }
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось сохранить аннотацию")
                    }
                } finally {
                    pdfAnnotBusy = false
                }
            }
        }
    }

    val commitPendingInkIfAny: () -> Unit = {
        val targetPage = pdfPendingInkPage
        val strokes = pdfPendingInkStrokes.toList()
        if (targetPage != null && strokes.isNotEmpty()) {
            pdfPendingInkStrokes.clear()
            pdfPendingInkPage = null
            applyPdfEdit("Рисунок сохранён в PDF") { ws, session ->
                PdfAnnotationEditor.addInk(
                    context = context,
                    file = ws.workingFile,
                    password = session.password,
                    pageIndex = targetPage,
                    strokes = strokes
                )
                true
            }
        }
    }

    val requestClose: () -> Unit = {
        if (isDirty || pdfPendingInkStrokes.isNotEmpty()) {
            confirmDiscardChanges = true
        } else {
            onClose()
        }
    }

    BackHandler {
        when {
            officePresentationMode -> officePresentationMode = false
            viewerModalHost.isShowing -> viewerModalHost.dismiss()
            fileMenuVisible -> fileMenuVisible = false
            pdfTextSelection != null -> pdfTextSelection = null
            pdfSearchVisible -> {
                pdfSearchVisible = false
                pdfSearchQuery = ""
                pdfSearchMatches = emptyList()
            }
            pdfToolsVisible -> {
                commitPendingInkIfAny()
                pdfToolsVisible = false
                pdfActiveTool = PdfAnnotationTool.NONE
            }
            isEditing -> isEditing = false
            typographySheetVisible -> typographySheetVisible = false
            else -> requestClose()
        }
    }

    // Automatic crash-safe draft backup on ON_STOP using applicationScope (survives rotation & backgrounding)
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestWorkspace by rememberUpdatedState(workspace)
    val latestIsDirty by rememberUpdatedState(isDirty)
    val latestIsEditing by rememberUpdatedState(isEditing)
    val latestTextContent by rememberUpdatedState(textContent)
    val latestIsLargeText by rememberUpdatedState(isLargeTextFile)
    val latestOfficeDocInfo by rememberUpdatedState(officeDocInfo)
    val latestCurrentPdfPage by rememberUpdatedState(currentPdfPage)
    val latestPdfPassword by rememberUpdatedState(activePdfPassword)
    val latestOfficeActivePart by rememberUpdatedState(officeActivePart)
    val latestOfficeVisibleIndex by rememberUpdatedState(officeVisibleIndex)
    val latestOfficePassword by rememberUpdatedState(activeOfficePassword)
    val latestLargeChunkIdx by rememberUpdatedState(largeTextChunkIndex)

    DisposableEffect(lifecycleOwner, document.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && latestIsDirty) {
                val ws = latestWorkspace ?: return@LifecycleEventObserver
                val textSnapshot = latestTextContent
                val isLargeSnapshot = latestIsLargeText
                val officeInfoSnapshot = latestOfficeDocInfo
                // Never persist an unencrypted draft for password-protected Office documents
                if (document.format.isOffice && officeInfoSnapshot?.isPasswordProtected == true) {
                    return@LifecycleEventObserver
                }
                container.applicationScope.launch {
                    suspendRunCatching {
                        when {
                            document.format.isTextEditable && !isLargeSnapshot -> {
                                ws.workingFile.writeText(textSnapshot)
                            }
                            document.format.isOffice && officeInfoSnapshot != null -> {
                                flushOfficeToWorkingFile(ws)
                            }
                        }
                        container.workspaceManager.backupDraft(ws)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(document.id) {
        onDispose {
            val isConfigChange = (context as? Activity)?.isChangingConfigurations == true
            if (isConfigChange) {
                navViewModel.retainedViewerState = ViewerRetainedState(
                    documentId = document.id,
                    isEditing = latestIsEditing,
                    isDirty = latestIsDirty,
                    textContent = if (document.format.isTextEditable && !latestIsLargeText) latestTextContent else null,
                    largeTextChunkIndex = latestLargeChunkIdx,
                    currentPdfPage = latestCurrentPdfPage,
                    pdfPassword = latestPdfPassword,
                    officeActivePart = latestOfficeActivePart,
                    officeVisibleIndex = latestOfficeVisibleIndex,
                    officePassword = latestOfficePassword
                )
            } else {
                if (navViewModel.retainedViewerState?.documentId == document.id) {
                    navViewModel.retainedViewerState = null
                }
                container.applicationScope.launch {
                    container.workspaceManager.cleanWorkspace(document.id)
                }
            }
            pdfSession?.close()
            pdfSession = null
            if (document.format.isOffice) {
                container.lokClient.closeDocumentAsync()
            }
        }
    }

    val performSave: () -> Unit = {
        val ws = workspace
        if (ws != null) {
            if (document.format.isOffice && officeDocInfo?.isPasswordProtected == true) {
                // Never silently strip password protection from an encrypted Office file
                officeEncryptedSaveWarning = true
            } else {
                scope.launch {
                    suspendRunCatching {
                        when {
                            document.format.isTextEditable && !isLargeTextFile -> {
                                withContext(Dispatchers.IO) { ws.workingFile.writeText(textContent) }
                            }
                            document.format.isOffice && officeDocInfo != null -> {
                                val ok = flushOfficeToWorkingFile(ws)
                                if (!ok) {
                                    snackbarHostState.showSnackbar("Не удалось сохранить изменения через LibreOfficeKit")
                                    return@launch
                                }
                            }
                        }
                        when (val res = container.workspaceManager.saveToOriginal(ws)) {
                            is SaveResult.Saved -> {
                                isDirty = false
                                snackbarHostState.showSnackbar("Сохранено")
                            }
                            SaveResult.ReadOnlyNeedsSaveAs -> {
                                snackbarHostState.showSnackbar("Файл только для чтения — выберите место сохранения")
                                saveAsLauncher.launch(document.displayName)
                            }
                            is SaveResult.Error -> snackbarHostState.showSnackbar(res.message)
                        }
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось сохранить файл")
                    }
                }
            }
        }
    }

    val performPrint: () -> Unit = {
        val ws = workspace
        if (ws == null) {
            fileMenuVisible = false
            scope.launch { snackbarHostState.showSnackbar("Файл ещё загружается") }
        } else if (!printPreparing) {
            scope.launch {
                printPreparing = true
                suspendRunCatching {
                    when {
                        document.format == DocumentFormat.PDF -> {
                            val sess = pdfSession
                            if (sess != null && !sess.password.isNullOrEmpty()) {
                                DocumentPrintHelper.printEncryptedPdfSession(context, sess, document.displayName)
                            } else {
                                DocumentPrintHelper.printPdfFile(context, ws.workingFile, document.displayName)
                            }
                        }
                        document.format.isOffice -> {
                            if (isDirty) {
                                flushOfficeToWorkingFile(ws)
                            }
                            val printDir = File(context.cacheDir, "print").apply { mkdirs() }
                            val base = FileSafetyUtils.sanitizeBaseName(document.displayName, "document")
                            val tmpPdf = FileSafetyUtils.safeChildFile(
                                printDir,
                                "${base}_${System.currentTimeMillis()}.pdf",
                                "print.pdf"
                            )
                            when (val res = container.lokClient.convertDocument(ws.workingFile, tmpPdf, "pdf", activeOfficePassword)) {
                                is LokConversionResult.Success -> {
                                    DocumentPrintHelper.printPdfFile(context, res.outputFile, "${base}.pdf", deleteOnFinish = true)
                                }
                                is LokConversionResult.PasswordRequired -> error("Неверный пароль документа")
                                is LokConversionResult.Error -> error(res.message)
                            }
                        }
                        document.format.isTextEditable -> {
                            if (isDirty && !isLargeTextFile) {
                                withContext(Dispatchers.IO) { ws.workingFile.writeText(textContent) }
                            }
                            val isCode = document.format == DocumentFormat.CODE ||
                                document.format == DocumentFormat.JSON ||
                                document.format == DocumentFormat.XML
                            DocumentPrintHelper.printTextFile(
                                context = context,
                                textFile = ws.workingFile,
                                displayName = document.displayName,
                                fontSizeSp = themeConfig.defaultDocFontSizeSp,
                                isMonospace = isCode && themeConfig.codeUseMonospace
                            )
                        }
                        else -> error("Печать для этого формата не поддерживается")
                    }
                }.onSuccess { started ->
                    fileMenuVisible = false
                    if (!started) {
                        snackbarHostState.showSnackbar("Служба печати недоступна на устройстве")
                    }
                }.onFailure { err ->
                    fileMenuVisible = false
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось отправить на печать")
                }
                printPreparing = false
            }
        }
    }

    val performShare: () -> Unit = {
        val ws = workspace
        if (ws != null) {
            scope.launch {
                suspendRunCatching {
                    if (isDirty) {
                        if (document.format.isOffice) {
                            flushOfficeToWorkingFile(ws)
                        } else if (document.format.isTextEditable && !isLargeTextFile) {
                            withContext(Dispatchers.IO) { ws.workingFile.writeText(textContent) }
                        }
                    }
                    DocumentPrintHelper.shareWorkingFile(context, document, ws.workingFile)
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось поделиться файлом")
                }
            }
        }
    }

    val performOfficeConvertToPdf: () -> Unit = {
        val ws = workspace
        if (ws != null && document.format.isOffice) {
            scope.launch {
                snackbarHostState.showSnackbar("Конвертация в PDF...")
                suspendRunCatching {
                    if (isDirty) {
                        flushOfficeToWorkingFile(ws)
                    }
                    val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                    val base = FileSafetyUtils.sanitizeBaseName(document.displayName, "document")
                    val outFile = FileSafetyUtils.safeChildFile(outDir, "${base}.pdf", "document.pdf")
                    when (val res = container.lokClient.convertDocument(ws.workingFile, outFile, "pdf", activeOfficePassword)) {
                        is LokConversionResult.Success -> {
                            val f = res.outputFile
                            val src = DocumentSource.LocalFile(f.absolutePath)
                            DocumentItem(
                                id = FileRepository.hashSource(src.rawId),
                                displayName = f.name,
                                format = DocumentFormat.PDF,
                                source = src,
                                sizeBytes = f.length(),
                                lastModifiedMs = f.lastModified(),
                                originLabel = "Конвертер"
                            )
                        }
                        is LokConversionResult.PasswordRequired -> error("Требуется пароль документа")
                        is LokConversionResult.Error -> error(res.message)
                    }
                }.onSuccess { pdfDoc ->
                    onReplaceDocument(pdfDoc)
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось конвертировать в PDF")
                }
            }
        }
    }

    val cyclePageMode: () -> Unit = {
        val next = when (themeConfig.pageMode) {
            PageReadingMode.ORIGINAL -> PageReadingMode.SMART_DARK
            PageReadingMode.SMART_DARK -> PageReadingMode.SEPIA
            PageReadingMode.SEPIA -> PageReadingMode.ORIGINAL
        }
        container.themeRepository.update { it.copy(pageMode = next) }
    }

    val isDarkPage = themeConfig.pageMode == PageReadingMode.SMART_DARK
    val pageSurfaceBg = when (themeConfig.pageMode) {
        PageReadingMode.ORIGINAL -> Color(0xFFF3F4F6)
        PageReadingMode.SMART_DARK -> Color(0xFF101216)
        PageReadingMode.SEPIA -> Color(0xFFECE2CE)
    }

    val hudAnimMs = if (themeConfig.navTransitionStyle == NavTransitionStyle.NONE) {
        0
    } else {
        (220f / themeConfig.animationSpeed.coerceIn(0.5f, 2.0f)).toInt().coerceIn(70, 480)
    }

    val anyGlassOverlayVisible = hudVisible || isEditing || pdfSearchVisible || showDraftBanner || fileMenuVisible || fileMenuMounted || viewerModalHost.isShowing
    val needsBackdrop = themeConfig.style.usesLiveBackdrop && anyGlassOverlayVisible
    CompositionLocalProvider(
        LocalGlassBackdrop provides if (needsBackdrop) viewerBackdrop else null,
        LocalModalHost provides viewerModalHost
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // Document Viewport
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (needsBackdrop) Modifier.glassRoot(viewerBackdrop) else Modifier)
                    .background(pageSurfaceBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !isEditing && document.format != DocumentFormat.PDF && !document.format.isOffice
                    ) {
                        if (typographySheetVisible) {
                            typographySheetVisible = false
                        } else {
                            hudVisible = !hudVisible
                        }
                    }
            ) {
                CompositionLocalProvider(LocalGlassBackdrop provides null) {
                    when {
                        loadError != null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassSurface(
                                    darkSurfaceOverride = isDarkPage,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val fg = LocalContentColor.current
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.LockOpen,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = if (isPermissionDenied) "Нужно обновить доступ" else "Ошибка открытия",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = fg
                                            )
                                        }
                                        Text(
                                            text = loadError!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = fg.copy(alpha = 0.78f)
                                        )
                                        if (isPermissionDenied) {
                                            Text(
                                                text = "Новые файлы, созданные через «+», теперь автоматически сохраняют постоянное разрешение SAF.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = fg.copy(alpha = 0.62f)
                                            )
                                            Button(
                                                onClick = { reselectLauncher.launch(arrayOf("*/*")) },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Выбрать файл заново (SAF)")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        container.fileRepository.removeRecent(document.id)
                                                        onClose()
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Удалить из недавних")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        workspace == null ||
                            (document.format == DocumentFormat.PDF && pdfSession == null && !pdfPasswordRequired) ||
                            (document.format.isOffice && lokAvailable != false && officeDocInfo == null && !officePasswordRequired) -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    if (document.format.isOffice) {
                                        Text(
                                            text = "Загрузка LibreOfficeKit...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDarkPage) Color.White.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }

                        (document.format == DocumentFormat.PDF && pdfPasswordRequired && pdfSession == null) ||
                            (document.format.isOffice && officePasswordRequired && officeDocInfo == null) -> {
                            Box(Modifier.fillMaxSize())
                        }

                        document.format == DocumentFormat.PDF && pdfSession != null -> {
                            PdfPagesViewport(
                                session = pdfSession!!,
                                sessionVersion = pdfSessionVersion,
                                pageMode = themeConfig.pageMode,
                                oneHandMode = themeConfig.viewerOneHandMode,
                                listState = pdfListState,
                                activeTool = pdfActiveTool,
                                activeColor = pdfActiveColor,
                                searchMatches = pdfSearchMatches,
                                activeMatchIndex = pdfActiveMatchIdx,
                                textSelection = pdfTextSelection,
                                notes = pdfNotes,
                                pendingInkPage = pdfPendingInkPage,
                                pendingInkStrokes = pdfPendingInkStrokes,
                                onToggleHud = {
                                    if (pdfTextSelection != null) {
                                        pdfTextSelection = null
                                    } else {
                                        hudVisible = !hudVisible
                                    }
                                },
                                onPageChanged = { page ->
                                    currentPdfPage = page
                                    scope.launch {
                                        container.fileRepository.updateProgress(
                                            document.id,
                                            page,
                                            pdfSession!!.pageCount
                                        )
                                    }
                                },
                                onTextSelected = { selection ->
                                    pdfTextSelection = selection
                                    if (selection != null) hudVisible = true
                                },
                                onHighlightCommitted = { pageIndex, rects ->
                                    val colorArgb = pdfActiveColor.argb
                                    applyPdfEdit("Выделение добавлено в PDF") { ws, session ->
                                        PdfAnnotationEditor.addHighlight(
                                            context = context,
                                            file = ws.workingFile,
                                            password = session.password,
                                            pageIndex = pageIndex,
                                            rects = rects,
                                            colorArgb = colorArgb
                                        )
                                        true
                                    }
                                },
                                onInkStrokeAdded = { pageIndex, stroke ->
                                    if (pdfPendingInkPage != null && pdfPendingInkPage != pageIndex) {
                                        pdfPendingInkStrokes.clear()
                                    }
                                    pdfPendingInkPage = pageIndex
                                    pdfPendingInkStrokes.add(stroke)
                                },
                                onNoteTapCreate = { pageIndex, xn, yn ->
                                    pdfPendingNoteTarget = Triple(pageIndex, xn, yn)
                                },
                                onNoteClicked = { note ->
                                    pdfSelectedNote = note
                                }
                            )
                        }

                        document.format.isOffice && officeDocInfo != null -> {
                            OfficeDocumentViewport(
                                lokClient = container.lokClient,
                                docInfo = officeDocInfo!!,
                                activePart = officeActivePart,
                                renderRevision = officeRenderRevision,
                                isEditing = isEditing,
                                presentationModeActive = officePresentationMode,
                                renderMutex = officeRenderMutex,
                                cursorRect = officeCursorRect,
                                selectionRects = officeSelectionRects,
                                selectionStartHandle = officeSelectionStartHandle,
                                selectionEndHandle = officeSelectionEndHandle,
                                pageMode = themeConfig.pageMode,
                                oneHandMode = themeConfig.viewerOneHandMode,
                                listState = officeListState,
                                onToggleHud = { hudVisible = !hudVisible },
                                onVisibleIndexChanged = { idx ->
                                    officeVisibleIndex = idx
                                    val info = officeDocInfo!!
                                    val (pageToRecord, total) = when (info.type) {
                                        LokDocumentType.PRESENTATION, LokDocumentType.DRAWING -> idx to info.partsCount
                                        LokDocumentType.TEXT -> idx to info.pageRects.size
                                        LokDocumentType.SPREADSHEET -> officeActivePart to info.partsCount
                                        else -> idx to info.partsCount
                                    }
                                    scope.launch {
                                        container.fileRepository.updateProgress(document.id, pageToRecord, total)
                                    }
                                },
                                onTapInDocument = { partIdx, xTwips, yTwips, tapCount ->
                                    scope.launch {
                                        if (officeActivePart != partIdx) {
                                            container.lokClient.selectPart(partIdx)
                                            officeActivePart = partIdx
                                        }
                                        container.lokClient.postTap(xTwips, yTwips, tapCount)
                                    }
                                },
                                onMoveSelectionHandle = { handleType, xTwips, yTwips ->
                                    scope.launch {
                                        container.lokClient.setTextSelection(handleType, xTwips, yTwips)
                                    }
                                }
                            )
                        }

                        document.format.isOffice -> {
                            OfficeEnginePlaceholder(
                                document = document,
                                lokInstalled = lokAvailable == true,
                                isDarkPage = isDarkPage
                            )
                        }

                        else -> {
                            val isCodeFormat = document.format == DocumentFormat.CODE ||
                                document.format == DocumentFormat.JSON ||
                                document.format == DocumentFormat.XML
                            if (isLargeTextFile) {
                                LargeTextDocumentViewport(
                                    lines = largeTextChunkLines,
                                    chunkIndex = largeTextChunkIndex,
                                    chunkCount = largeTextChunkCount,
                                    totalBytes = largeTextFileBytes,
                                    config = themeConfig,
                                    isCodeFormat = isCodeFormat,
                                    oneHandMode = themeConfig.viewerOneHandMode,
                                    onSelectChunk = { nextIdx ->
                                        val ws = workspace ?: return@LargeTextDocumentViewport
                                        val clamped = nextIdx.coerceIn(0, (largeTextChunkCount - 1).coerceAtLeast(0))
                                        if (clamped != largeTextChunkIndex) {
                                            largeTextChunkIndex = clamped
                                            scope.launch {
                                                largeTextChunkLines = withContext(Dispatchers.IO) {
                                                    readUtf8Chunk(ws.workingFile, clamped, LARGE_TEXT_CHUNK_BYTES).split('\n')
                                                }
                                            }
                                        }
                                    }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .imePadding()
                                ) {
                                    TextDocumentViewport(
                                        content = textContent,
                                        isEditing = isEditing,
                                        config = themeConfig,
                                        isCodeFormat = isCodeFormat,
                                        oneHandMode = themeConfig.viewerOneHandMode,
                                        onTextChange = { updated ->
                                            undoStack.add(textContent)
                                            if (undoStack.size > 40) undoStack.removeAt(0)
                                            redoStack.clear()
                                            textContent = updated
                                            isDirty = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Draft Recovery Banner
            if (showDraftBanner) {
                GlassSurface(
                    darkSurfaceOverride = isDarkPage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = if (themeConfig.viewerOneHandMode) 12.dp else 74.dp, start = 16.dp, end = 16.dp)
                        .fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.draft_banner),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val ws = workspace ?: return@TextButton
                            scope.launch {
                                suspendRunCatching {
                                    if (container.workspaceManager.restoreDraftIntoWorkspace(ws)) {
                                        when {
                                            document.format.isTextEditable -> {
                                                textContent = withContext(Dispatchers.IO) { ws.workingFile.readText() }
                                            }
                                            document.format == DocumentFormat.PDF -> {
                                                pdfSession?.reload()
                                                pdfSessionVersion++
                                                pdfNotes = PdfAnnotationEditor.readNotes(
                                                    context,
                                                    ws.workingFile,
                                                    pdfSession?.password
                                                )
                                            }
                                            document.format.isOffice -> {
                                                openOfficeWithPassword(ws, activeOfficePassword)
                                            }
                                        }
                                        isDirty = true
                                    }
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось восстановить черновик")
                                }
                                showDraftBanner = false
                            }
                        }) {
                            Text(stringResource(R.string.restore))
                        }
                        TextButton(onClick = {
                            val ws = workspace ?: return@TextButton
                            scope.launch { container.workspaceManager.clearDraft(ws.docHash) }
                            showDraftBanner = false
                        }) {
                            Text(stringResource(R.string.discard))
                        }
                    }
                }
            }

            val viewerBarCorner = adaptiveBarCornerDp(themeConfig)
            val viewerChipCorner = adaptiveChipCornerDp(themeConfig)
            val isM3 = themeConfig.style == UiStyle.MATERIAL_3_EXPRESSIVE
            val accent = MaterialTheme.colorScheme.primary
            val m3PillBg = if (isDarkPage) {
                lerp(Color(0xFF282D38), accent, 0.28f)
            } else {
                lerp(Color(0xFFE9EDF7), accent, 0.20f)
            }

            // Top Floating Bar (hidden in One-Hand mode unless editing!)
            AnimatedVisibility(
                visible = (!themeConfig.viewerOneHandMode && hudVisible) || isEditing,
                enter = slideInVertically(tween(hudAnimMs)) { -it } + fadeIn(tween(hudAnimMs)),
                exit = slideOutVertically(tween(hudAnimMs)) { -it } + fadeOut(tween(hudAnimMs)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                GlassSurface(
                    darkSurfaceOverride = isDarkPage,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = viewerBarCorner
                ) {
                    val primaryFg = LocalContentColor.current
                    val secondaryFg = primaryFg.copy(alpha = 0.68f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ViewerActionIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            config = themeConfig,
                            isDarkSurface = isDarkPage,
                            fg = primaryFg,
                            onClick = { if (isEditing) isEditing = false else requestClose() }
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = document.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isM3) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(m3PillBg)
                                            .padding(horizontal = 7.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = document.format.extension.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryFg
                                        )
                                    }
                                    if (isDirty) {
                                        Text(
                                            text = "Изменено",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                } else {
                                    Text(
                                        text = buildString {
                                            append(document.format.extension.uppercase())
                                            if (isDirty) append(" • Изменено")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondaryFg
                                    )
                                }
                            }
                        }

                        if (isEditing) {
                            val canUndo = if (document.format.isOffice) true else undoStack.isNotEmpty()
                            val canRedo = if (document.format.isOffice) true else redoStack.isNotEmpty()
                            ViewerActionIconButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                config = themeConfig,
                                isDarkSurface = isDarkPage,
                                fg = if (canUndo) primaryFg else secondaryFg.copy(alpha = 0.4f),
                                enabled = canUndo,
                                onClick = {
                                    if (document.format.isOffice) {
                                        scope.launch {
                                            container.lokClient.postUnoCommand(".uno:Undo")
                                            delay(120)
                                            officeRenderRevision++
                                        }
                                    } else {
                                        val prev = undoStack.removeAt(undoStack.lastIndex)
                                        redoStack.add(textContent)
                                        textContent = prev
                                    }
                                }
                            )
                            ViewerActionIconButton(
                                icon = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                config = themeConfig,
                                isDarkSurface = isDarkPage,
                                fg = if (canRedo) primaryFg else secondaryFg.copy(alpha = 0.4f),
                                enabled = canRedo,
                                onClick = {
                                    if (document.format.isOffice) {
                                        scope.launch {
                                            container.lokClient.postUnoCommand(".uno:Redo")
                                            delay(120)
                                            officeRenderRevision++
                                        }
                                    } else {
                                        val next = redoStack.removeAt(redoStack.lastIndex)
                                        undoStack.add(textContent)
                                        textContent = next
                                    }
                                }
                            )
                            Button(
                                onClick = performSave,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(viewerChipCorner)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.save), fontSize = 12.sp)
                            }
                        } else {
                            if (document.format == DocumentFormat.PDF && pdfSession != null) {
                                ViewerActionIconButton(
                                    icon = Icons.Rounded.Search,
                                    contentDescription = "Поиск по PDF",
                                    config = themeConfig,
                                    isDarkSurface = isDarkPage,
                                    fg = if (pdfSearchVisible) MaterialTheme.colorScheme.onPrimary else primaryFg,
                                    active = pdfSearchVisible,
                                    onClick = {
                                        pdfSearchVisible = !pdfSearchVisible
                                        if (!pdfSearchVisible) {
                                            pdfSearchQuery = ""
                                            pdfSearchMatches = emptyList()
                                        }
                                    }
                                )
                                ViewerActionIconButton(
                                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    contentDescription = "Оглавление и переход",
                                    config = themeConfig,
                                    isDarkSurface = isDarkPage,
                                    fg = primaryFg,
                                    onClick = { pdfTocDialogVisible = true }
                                )
                            }
                            if (isDirty) {
                                ViewerActionIconButton(
                                    icon = Icons.Rounded.Save,
                                    contentDescription = stringResource(R.string.save),
                                    config = themeConfig,
                                    isDarkSurface = isDarkPage,
                                    fg = MaterialTheme.colorScheme.onPrimary,
                                    active = true,
                                    onClick = performSave
                                )
                            } else if (document.format != DocumentFormat.PDF) {
                                ViewerActionIconButton(
                                    icon = Icons.Rounded.SaveAs,
                                    contentDescription = stringResource(R.string.save_as),
                                    config = themeConfig,
                                    isDarkSurface = isDarkPage,
                                    fg = primaryFg,
                                    onClick = { saveAsLauncher.launch(document.displayName) }
                                )
                            }
                            ViewerActionIconButton(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Меню файла",
                                config = themeConfig,
                                isDarkSurface = isDarkPage,
                                fg = if (fileMenuVisible) MaterialTheme.colorScheme.onPrimary else primaryFg,
                                active = fileMenuVisible,
                                onClick = { fileMenuVisible = true }
                            )
                        }
                    }
                }
            }

            // PDF Search Floating Bar
            AnimatedVisibility(
                visible = document.format == DocumentFormat.PDF && pdfSession != null && pdfSearchVisible,
                enter = slideInVertically(tween(hudAnimMs)) { -it } + fadeIn(tween(hudAnimMs)),
                exit = slideOutVertically(tween(hudAnimMs)) { -it } + fadeOut(tween(hudAnimMs)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(
                        top = if (!themeConfig.viewerOneHandMode && hudVisible) 74.dp else 10.dp,
                        start = 14.dp,
                        end = 14.dp
                    )
            ) {
                PdfSearchOverlayBar(
                    query = pdfSearchQuery,
                    isSearching = pdfSearchLoading,
                    matchCount = pdfSearchMatches.size,
                    activeIndex = pdfActiveMatchIdx,
                    config = themeConfig,
                    isDarkSurface = isDarkPage,
                    onQueryChange = { pdfSearchQuery = it },
                    onPrev = {
                        if (pdfSearchMatches.isNotEmpty()) {
                            pdfActiveMatchIdx = (pdfActiveMatchIdx - 1 + pdfSearchMatches.size) % pdfSearchMatches.size
                            val targetPage = pdfSearchMatches[pdfActiveMatchIdx].pageIndex
                            scope.launch { pdfListState.animateScrollToItem(targetPage) }
                        }
                    },
                    onNext = {
                        if (pdfSearchMatches.isNotEmpty()) {
                            pdfActiveMatchIdx = (pdfActiveMatchIdx + 1) % pdfSearchMatches.size
                            val targetPage = pdfSearchMatches[pdfActiveMatchIdx].pageIndex
                            scope.launch { pdfListState.animateScrollToItem(targetPage) }
                        }
                    },
                    onClose = {
                        pdfSearchVisible = false
                        pdfSearchQuery = ""
                        pdfSearchMatches = emptyList()
                    }
                )
            }

            // Calc / Spreadsheet Sheet Tabs Bar
            val calcInfo = officeDocInfo?.takeIf { document.format.isOffice && it.type == LokDocumentType.SPREADSHEET }
            AnimatedVisibility(
                visible = calcInfo != null && calcInfo.partsCount > 1 && (hudVisible || isEditing),
                enter = slideInVertically(tween(hudAnimMs)) { -it } + fadeIn(tween(hudAnimMs)),
                exit = slideOutVertically(tween(hudAnimMs)) { -it } + fadeOut(tween(hudAnimMs)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(
                        top = if (!themeConfig.viewerOneHandMode || isEditing) 74.dp else 10.dp,
                        start = 14.dp,
                        end = 14.dp
                    )
            ) {
                if (calcInfo != null) {
                    OfficeSheetTabsBar(
                        partNames = calcInfo.partNames,
                        activePart = officeActivePart,
                        config = themeConfig,
                        isDarkSurface = isDarkPage,
                        onSelectPart = { idx ->
                            scope.launch {
                                officeActivePart = idx
                                container.lokClient.selectPart(idx)?.let { officeDocInfo = it }
                                officeRenderRevision++
                                officeListState.scrollToItem(0)
                            }
                        }
                    )
                }
            }

            // Bottom Floating Dock + Quick Typography Popover
            AnimatedVisibility(
                visible = hudVisible && !isEditing,
                enter = slideInVertically(tween(hudAnimMs)) { it } + fadeIn(tween(hudAnimMs)),
                exit = slideOutVertically(tween(hudAnimMs)) { it } + fadeOut(tween(hudAnimMs)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = typographySheetVisible && document.format.isTextEditable,
                        enter = fadeIn(tween(hudAnimMs)) + slideInVertically(tween(hudAnimMs)) { it / 3 },
                        exit = fadeOut(tween(hudAnimMs)) + slideOutVertically(tween(hudAnimMs)) { it / 3 }
                    ) {
                        GlassSurface(
                            darkSurfaceOverride = isDarkPage,
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = adaptiveCornerDp(themeConfig)
                        ) {
                            val fg = LocalContentColor.current
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Шрифт и размер: ${themeConfig.defaultDocFontSizeSp} sp",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilledTonalButton(
                                            onClick = {
                                                container.themeRepository.update {
                                                    it.copy(defaultDocFontSizeSp = (it.defaultDocFontSizeSp - 1).coerceAtLeast(12))
                                                }
                                            },
                                            shape = RoundedCornerShape(viewerChipCorner),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("A−", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                container.themeRepository.update {
                                                    it.copy(defaultDocFontSizeSp = (it.defaultDocFontSizeSp + 1).coerceAtMost(28))
                                                }
                                            },
                                            shape = RoundedCornerShape(viewerChipCorner),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("A+", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }

                                val importedFonts by container.customFontManager.fonts.collectAsState()
                                val fontLoadVersion by container.customFontManager.fontLoadVersion.collectAsState()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    importedFonts.forEach { custom ->
                                        val selected = themeConfig.docCustomFontFile == custom.fileName
                                        val customFamily = remember(custom.fileName, fontLoadVersion) {
                                            container.customFontManager.loadFontFamily(custom.fileName)
                                                ?: FontFamily.Default
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(viewerChipCorner))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else fg.copy(alpha = 0.10f)
                                                )
                                                .clickable {
                                                    container.themeRepository.update {
                                                        it.copy(docCustomFontFile = custom.fileName)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = custom.displayName,
                                                fontFamily = customFamily,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else fg
                                            )
                                        }
                                    }

                                    DocumentFont.entries.forEach { font ->
                                        val selected = themeConfig.docCustomFontFile == null && themeConfig.defaultDocFont == font
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(viewerChipCorner))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else fg.copy(alpha = 0.10f)
                                                )
                                                .clickable {
                                                    container.themeRepository.update {
                                                        it.copy(defaultDocFont = font, docCustomFontFile = null)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = font.labelRu,
                                                fontFamily = font.toFontFamily(),
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else fg
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Интервал: %.2fx".format(themeConfig.defaultDocLineHeight),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg.copy(alpha = 0.78f)
                                    )
                                    Slider(
                                        value = themeConfig.defaultDocLineHeight,
                                        onValueChange = { v ->
                                            container.themeRepository.update { it.copy(defaultDocLineHeight = v) }
                                        },
                                        valueRange = 1.15f..2.0f,
                                        modifier = Modifier.width(170.dp)
                                    )
                                }
                            }
                        }
                    }

                    // PDF Text Selection quick action bar
                    AnimatedVisibility(
                        visible = document.format == DocumentFormat.PDF && pdfTextSelection != null,
                        enter = fadeIn(tween(hudAnimMs)) + slideInVertically(tween(hudAnimMs)) { it / 3 },
                        exit = fadeOut(tween(hudAnimMs)) + slideOutVertically(tween(hudAnimMs)) { it / 3 }
                    ) {
                        val sel = pdfTextSelection
                        if (sel != null) {
                            PdfSelectionActionBar(
                                selection = sel,
                                config = themeConfig,
                                isDarkSurface = isDarkPage,
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("GlassDocs PDF", sel.text))
                                    pdfTextSelection = null
                                    scope.launch { snackbarHostState.showSnackbar("Текст скопирован") }
                                },
                                onHighlight = {
                                    val colorArgb = pdfActiveColor.argb
                                    pdfTextSelection = null
                                    applyPdfEdit("Выделение добавлено в PDF") { ws, session ->
                                        PdfAnnotationEditor.addHighlight(
                                            context = context,
                                            file = ws.workingFile,
                                            password = session.password,
                                            pageIndex = sel.pageIndex,
                                            rects = sel.rects,
                                            colorArgb = colorArgb
                                        )
                                        true
                                    }
                                },
                                onClear = { pdfTextSelection = null }
                            )
                        }
                    }

                    // PDF Annotation & Selection Tools Panel
                    AnimatedVisibility(
                        visible = document.format == DocumentFormat.PDF && pdfSession != null && pdfToolsVisible,
                        enter = fadeIn(tween(hudAnimMs)) + slideInVertically(tween(hudAnimMs)) { it / 3 },
                        exit = fadeOut(tween(hudAnimMs)) + slideOutVertically(tween(hudAnimMs)) { it / 3 }
                    ) {
                        PdfAnnotationDock(
                            activeTool = pdfActiveTool,
                            activeColor = pdfActiveColor,
                            pendingInkCount = pdfPendingInkStrokes.size,
                            isBusy = pdfAnnotBusy,
                            config = themeConfig,
                            isDarkSurface = isDarkPage,
                            onSelectTool = { tool ->
                                if (tool != PdfAnnotationTool.INK && pdfPendingInkStrokes.isNotEmpty()) {
                                    commitPendingInkIfAny()
                                }
                                pdfActiveTool = tool
                                if (tool != PdfAnnotationTool.SELECT_TEXT) pdfTextSelection = null
                            },
                            onSelectColor = { pdfActiveColor = it },
                            onUndoInkStroke = {
                                if (pdfPendingInkStrokes.isNotEmpty()) {
                                    pdfPendingInkStrokes.removeAt(pdfPendingInkStrokes.lastIndex)
                                    if (pdfPendingInkStrokes.isEmpty()) pdfPendingInkPage = null
                                }
                            },
                            onCommitInk = commitPendingInkIfAny,
                            onUndoLastAnnotation = {
                                val pageIdx = currentPdfPage
                                applyPdfEdit("Последняя аннотация удалена") { ws, session ->
                                    val removed = PdfAnnotationEditor.removeLastAnnotation(
                                        context = context,
                                        file = ws.workingFile,
                                        password = session.password,
                                        pageIndex = pageIdx
                                    )
                                    if (!removed) {
                                        snackbarHostState.showSnackbar("На этой странице нет аннотаций")
                                    }
                                    removed
                                }
                            }
                        )
                    }

                    if (document.format == DocumentFormat.PDF && pdfSession != null) {
                        val totalPdfPages = pdfSession!!.pageCount
                        val safePdfPage = if (totalPdfPages > 0) currentPdfPage.coerceIn(0, totalPdfPages - 1) + 1 else 0
                        val pagePillShape = RoundedCornerShape(
                            if (themeConfig.style == UiStyle.FLUENT_2) themeConfig.fluentCornerDp.dp else 50.dp
                        )
                        GlassSurface(
                            darkSurfaceOverride = isDarkPage,
                            tintOverride = if (isM3) m3PillBg else null,
                            cornerRadius = if (themeConfig.style == UiStyle.FLUENT_2) themeConfig.fluentCornerDp.dp else 50.dp,
                            modifier = Modifier
                                .clip(pagePillShape)
                                .clickable { pdfTocDialogVisible = true }
                        ) {
                            Text(
                                text = "Стр. $safePdfPage / $totalPdfPages",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (document.format.isOffice && officeDocInfo != null) {
                        val info = officeDocInfo!!
                        val counterText = when (info.type) {
                            LokDocumentType.PRESENTATION, LokDocumentType.DRAWING -> {
                                val total = info.partsCount.coerceAtLeast(1)
                                "Слайд ${officeVisibleIndex.coerceIn(0, total - 1) + 1} / $total"
                            }
                            LokDocumentType.TEXT -> {
                                val total = info.pageRects.size.coerceAtLeast(1)
                                "Стр. ${officeVisibleIndex.coerceIn(0, total - 1) + 1} / $total"
                            }
                            LokDocumentType.SPREADSHEET ->
                                info.partNames.getOrElse(officeActivePart) { "Лист ${officeActivePart + 1}" }
                            else -> "Стр. ${officeVisibleIndex.coerceAtLeast(0) + 1}"
                        }
                        GlassSurface(
                            darkSurfaceOverride = isDarkPage,
                            tintOverride = if (isM3) m3PillBg else null,
                            cornerRadius = if (themeConfig.style == UiStyle.FLUENT_2) themeConfig.fluentCornerDp.dp else 50.dp
                        ) {
                            Text(
                                text = counterText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    GlassSurface(
                        darkSurfaceOverride = isDarkPage,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = viewerBarCorner
                    ) {
                        val fg = LocalContentColor.current
                        val pillShape = RoundedCornerShape(viewerChipCorner)
                        val modePillBg = when (themeConfig.style) {
                            UiStyle.MATERIAL_3_EXPRESSIVE -> m3PillBg
                            UiStyle.LIQUID_GLASS -> fg.copy(alpha = if (isDarkPage) 0.11f else 0.08f)
                            UiStyle.FLUENT_2 -> fg.copy(alpha = 0.08f)
                            UiStyle.AMOLED_MINIMAL -> fg.copy(alpha = 0.08f)
                            UiStyle.CLASSIC_LITE -> fg.copy(alpha = 0.06f)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (themeConfig.viewerOneHandMode) {
                                    ViewerActionIconButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Назад",
                                        config = themeConfig,
                                        isDarkSurface = isDarkPage,
                                        fg = fg,
                                        onClick = requestClose
                                    )
                                    ViewerActionIconButton(
                                        icon = Icons.Rounded.MoreVert,
                                        contentDescription = "Меню файла",
                                        config = themeConfig,
                                        isDarkSurface = isDarkPage,
                                        fg = if (fileMenuVisible) MaterialTheme.colorScheme.onPrimary else fg,
                                        active = fileMenuVisible,
                                        onClick = { fileMenuVisible = true }
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(pillShape)
                                        .background(modePillBg)
                                        .then(
                                            if (themeConfig.style == UiStyle.LIQUID_GLASS) {
                                                Modifier.border(0.75.dp, fg.copy(alpha = 0.18f), pillShape)
                                            } else Modifier
                                        )
                                        .clickable(onClick = cyclePageMode)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Contrast,
                                        contentDescription = null,
                                        tint = if (isM3) accent else fg,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when (themeConfig.pageMode) {
                                            PageReadingMode.ORIGINAL -> "Светлая"
                                            PageReadingMode.SMART_DARK -> "Smart Dark"
                                            PageReadingMode.SEPIA -> "Сепия"
                                        },
                                        color = fg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (document.format.isTextEditable) {
                                    ViewerActionIconButton(
                                        icon = Icons.Rounded.FormatSize,
                                        contentDescription = "Шрифт и размер",
                                        config = themeConfig,
                                        isDarkSurface = isDarkPage,
                                        fg = if (typographySheetVisible) MaterialTheme.colorScheme.onPrimary else fg,
                                        active = typographySheetVisible,
                                        onClick = { typographySheetVisible = !typographySheetVisible }
                                    )
                                }

                                if (document.format == DocumentFormat.PDF && pdfSession != null && themeConfig.viewerOneHandMode) {
                                    ViewerActionIconButton(
                                        icon = Icons.Rounded.Search,
                                        contentDescription = "Поиск",
                                        config = themeConfig,
                                        isDarkSurface = isDarkPage,
                                        fg = if (pdfSearchVisible) MaterialTheme.colorScheme.onPrimary else fg,
                                        active = pdfSearchVisible,
                                        onClick = { pdfSearchVisible = !pdfSearchVisible }
                                    )
                                }
                                if (themeConfig.viewerOneHandMode && isDirty) {
                                    ViewerActionIconButton(
                                        icon = Icons.Rounded.Save,
                                        contentDescription = stringResource(R.string.save),
                                        config = themeConfig,
                                        isDarkSurface = isDarkPage,
                                        fg = MaterialTheme.colorScheme.onPrimary,
                                        active = true,
                                        onClick = performSave
                                    )
                                }
                            }

                            if (document.format.isTextEditable) {
                                if (isLargeTextFile) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .background(modePillBg)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = if (isM3) accent else fg.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Чтение • ${largeTextChunkIndex + 1}/$largeTextChunkCount",
                                            color = fg,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            typographySheetVisible = false
                                            isEditing = true
                                        },
                                        enabled = workspace != null,
                                        shape = RoundedCornerShape(viewerChipCorner),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.edit), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else if (document.format == DocumentFormat.PDF && pdfSession != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val toolsActive = pdfToolsVisible || pdfActiveTool != PdfAnnotationTool.NONE
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .background(if (toolsActive) accent else modePillBg)
                                            .then(
                                                if (!toolsActive && themeConfig.style == UiStyle.LIQUID_GLASS) {
                                                    Modifier.border(0.75.dp, fg.copy(alpha = 0.18f), pillShape)
                                                } else Modifier
                                            )
                                            .clickable {
                                                val opening = !pdfToolsVisible
                                                if (!opening) {
                                                    commitPendingInkIfAny()
                                                    pdfActiveTool = PdfAnnotationTool.NONE
                                                    pdfTextSelection = null
                                                } else if (pdfActiveTool == PdfAnnotationTool.NONE) {
                                                    pdfActiveTool = PdfAnnotationTool.SELECT_TEXT
                                                }
                                                pdfToolsVisible = opening
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        val contentTint = if (toolsActive) MaterialTheme.colorScheme.onPrimary else (if (isM3) accent else fg)
                                        Icon(
                                            Icons.Rounded.Draw,
                                            contentDescription = null,
                                            tint = contentTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (pdfActiveTool != PdfAnnotationTool.NONE) pdfActiveTool.labelRu else "Правка",
                                            color = if (toolsActive) MaterialTheme.colorScheme.onPrimary else fg,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else if (document.format.isOffice && officeDocInfo != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (officeDocInfo!!.type == LokDocumentType.PRESENTATION ||
                                        officeDocInfo!!.type == LokDocumentType.DRAWING
                                    ) {
                                        FilledTonalButton(
                                            onClick = { officePresentationMode = true },
                                            shape = RoundedCornerShape(viewerChipCorner),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Показ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Button(
                                        onClick = { isEditing = true },
                                        enabled = workspace != null,
                                        shape = RoundedCornerShape(viewerChipCorner),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(stringResource(R.string.edit), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else if (document.format != DocumentFormat.UNKNOWN) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(pillShape)
                                        .background(if (isM3) m3PillBg else Color.Transparent)
                                        .padding(horizontal = if (isM3) 12.dp else 8.dp, vertical = if (isM3) 8.dp else 4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = if (isM3) accent else fg.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Просмотр",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isM3) FontWeight.SemiBold else FontWeight.Medium,
                                        color = fg.copy(alpha = 0.90f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Office UNO Editing Toolbar (shown at bottom when editing DOCX/XLSX/PPTX/ODT)
            AnimatedVisibility(
                visible = document.format.isOffice && officeDocInfo != null && isEditing,
                enter = slideInVertically(tween(hudAnimMs)) { it } + fadeIn(tween(hudAnimMs)),
                exit = slideOutVertically(tween(hudAnimMs)) { it } + fadeOut(tween(hudAnimMs)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                OfficeEditToolbar(
                    unoStates = officeUnoStates,
                    hasSelection = officeSelectionRects.isNotEmpty(),
                    config = themeConfig,
                    isDarkSurface = isDarkPage,
                    onInsertText = { text ->
                        scope.launch {
                            container.lokClient.insertText(text)
                            isDirty = true
                            delay(80)
                            officeRenderRevision++
                        }
                    },
                    onKeyPress = { ch, key ->
                        scope.launch {
                            container.lokClient.postKeyPress(ch, key)
                            // Arrow keys only move the caret overlay — never re-render the page tile!
                            if (key != LOK_KEY_LEFT && key != LOK_KEY_RIGHT) {
                                isDirty = true
                                delay(80)
                                officeRenderRevision++
                            }
                        }
                    },
                    onUnoCommand = { cmd ->
                        scope.launch {
                            container.lokClient.postUnoCommand(cmd)
                            if (cmd != ".uno:SelectAll") {
                                isDirty = true
                                delay(100)
                                officeRenderRevision++
                            }
                        }
                    },
                    onCopySelection = {
                        scope.launch {
                            val selected = container.lokClient.getSelectedText()
                            if (selected.isNotBlank()) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("GlassDocs Office", selected))
                                snackbarHostState.showSnackbar("Текст скопирован")
                            } else {
                                snackbarHostState.showSnackbar("Дважды тапните по слову, чтобы выделить текст")
                            }
                        }
                    }
                )
            }

            // Office Encrypted Save Warning Dialog (never silently overwrite password-protected Office docs)
            if (officeEncryptedSaveWarning) {
                AdaptiveDialog(
                    title = "Документ защищён паролем",
                    subtitle = "Сохранение через LibreOfficeKit снимет защиту паролем. Чтобы не потерять шифрование оригинала, сохраните изменения в новый файл.",
                    icon = Icons.Rounded.LockOpen,
                    onDismissRequest = { officeEncryptedSaveWarning = false },
                    actions = {
                        TextButton(onClick = { officeEncryptedSaveWarning = false }) {
                            Text("Отмена")
                        }
                        Button(
                            onClick = {
                                officeEncryptedSaveWarning = false
                                saveAsLauncher.launch(document.displayName)
                            }
                        ) {
                            Text("Сохранить как…")
                        }
                    }
                ) {
                    Text(
                        text = "Исходный зашифрованный файл останется нетронутым.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = 0.78f)
                    )
                }
            }

            // Office Password Dialog (reuses styled AdaptiveDialog)
            if (officePasswordRequired && workspace != null) {
                PdfPasswordDialog(
                    wrongPassword = officeWrongPassword,
                    onSubmit = { pwd ->
                        val ws = workspace ?: return@PdfPasswordDialog
                        scope.launch {
                            suspendRunCatching { openOfficeWithPassword(ws, pwd) }
                                .onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Ошибка открытия документа")
                                }
                        }
                    },
                    onDismiss = {
                        officePasswordRequired = false
                        onClose()
                    }
                )
            }

            // Fullscreen Presentation Mode for PPTX / ODP
            if (officePresentationMode && officeDocInfo != null) {
                OfficePresentationOverlay(
                    lokClient = container.lokClient,
                    docInfo = officeDocInfo!!,
                    initialSlide = officeVisibleIndex,
                    renderMutex = officeRenderMutex,
                    onExit = { officePresentationMode = false }
                )
            }

            // PDF Stage 2 Adaptive Dialogs (render with live viewer backdrop!)
            if (pdfPasswordRequired && workspace != null) {
                PdfPasswordDialog(
                    wrongPassword = pdfWrongPassword,
                    onSubmit = { pwd ->
                        val ws = workspace ?: return@PdfPasswordDialog
                        scope.launch {
                            suspendRunCatching { openPdfWithPassword(ws, pwd) }
                                .onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Ошибка открытия PDF")
                                }
                        }
                    },
                    onDismiss = {
                        pdfPasswordRequired = false
                        onClose()
                    }
                )
            }

            if (pdfTocDialogVisible && pdfSession != null) {
                PdfTocAndJumpDialog(
                    bookmarks = pdfBookmarks,
                    currentPage = currentPdfPage,
                    pageCount = pdfSession!!.pageCount,
                    onJumpToPage = { targetPage ->
                        scope.launch { pdfListState.animateScrollToItem(targetPage) }
                    },
                    onDismiss = { pdfTocDialogVisible = false }
                )
            }

            pdfPendingNoteTarget?.let { (pageIdx, xn, yn) ->
                PdfNoteEditorDialog(
                    pageIndex = pageIdx,
                    onSave = { noteText ->
                        val colorArgb = pdfActiveColor.argb
                        pdfPendingNoteTarget = null
                        applyPdfEdit("Заметка добавлена в PDF") { ws, session ->
                            PdfAnnotationEditor.addNote(
                                context = context,
                                file = ws.workingFile,
                                password = session.password,
                                pageIndex = pageIdx,
                                xNorm = xn,
                                yNorm = yn,
                                text = noteText,
                                colorArgb = colorArgb
                            )
                            true
                        }
                    },
                    onDismiss = { pdfPendingNoteTarget = null }
                )
            }

            pdfSelectedNote?.let { note ->
                PdfNoteViewerDialog(
                    note = note,
                    onDelete = {
                        pdfSelectedNote = null
                        applyPdfEdit("Заметка удалена") { ws, session ->
                            PdfAnnotationEditor.deleteNote(
                                context = context,
                                file = ws.workingFile,
                                password = session.password,
                                pageIndex = note.pageIndex,
                                annotationIndex = note.annotationIndex
                            )
                        }
                    },
                    onDismiss = { pdfSelectedNote = null }
                )
            }

            val viewerPageSummary = remember(pdfSession, officeDocInfo, isLargeTextFile, largeTextChunkCount) {
                when {
                    pdfSession != null -> "${pdfSession!!.pageCount} стр."
                    officeDocInfo != null -> {
                        val info = officeDocInfo!!
                        when (info.type) {
                            LokDocumentType.PRESENTATION, LokDocumentType.DRAWING -> "${info.partsCount} слайд."
                            LokDocumentType.SPREADSHEET -> "${info.partsCount} лист."
                            LokDocumentType.TEXT -> "${info.pageRects.size.coerceAtLeast(1)} стр."
                            else -> null
                        }
                    }
                    isLargeTextFile -> "$largeTextChunkCount фрагм."
                    else -> null
                }
            }
            val workingBytes = workspace?.workingFile?.takeIf { it.exists() }?.length() ?: document.sizeBytes

            // Top-right overflow file submenu ("⋮"): Print, Quick Settings, Share, Format tools & Info
            ViewerFileMenuSheet(
                visible = fileMenuVisible,
                document = document,
                isFavorite = isFavorite,
                workingFileSizeBytes = workingBytes,
                pageSummary = viewerPageSummary,
                themeConfig = themeConfig,
                isDarkSurface = isDarkPage,
                isPrintPreparing = printPreparing,
                canEdit = (document.format.isTextEditable && !isLargeTextFile && workspace != null) ||
                    (document.format.isOffice && officeDocInfo != null && workspace != null),
                canSlideShow = officeDocInfo?.let {
                    it.type == LokDocumentType.PRESENTATION || it.type == LokDocumentType.DRAWING
                } == true,
                hasPdfSession = pdfSession != null,
                hasOfficeInfo = officeDocInfo != null,
                onDismiss = { fileMenuVisible = false },
                onMountedChanged = { fileMenuMounted = it },
                onToggleFavorite = {
                    scope.launch {
                        container.fileRepository.toggleFavorite(document.copy(isFavorite = isFavorite))
                    }
                },
                onPrint = performPrint,
                onSaveAs = { saveAsLauncher.launch(document.displayName) },
                onShare = performShare,
                onUpdateTheme = { transform -> container.themeRepository.update(transform) },
                onPdfSearch = {
                    pdfSearchVisible = true
                    hudVisible = true
                },
                onPdfGoToPage = { pdfTocDialogVisible = true },
                onPdfAnnotations = {
                    pdfToolsVisible = true
                    hudVisible = true
                    if (pdfActiveTool == PdfAnnotationTool.NONE) {
                        pdfActiveTool = PdfAnnotationTool.SELECT_TEXT
                    }
                },
                onOpenPdfTool = { tool -> onOpenPdfTool(tool) },
                onOfficeConvertToPdf = performOfficeConvertToPdf,
                onOfficeSlideShow = { officePresentationMode = true },
                onOpenTextTypography = {
                    typographySheetVisible = true
                    hudVisible = true
                },
                onStartEdit = {
                    typographySheetVisible = false
                    isEditing = true
                },
                onHideHud = { hudVisible = false },
                onShowFileInfo = { fileInfoVisible = true },
                onRemoveRecent = { confirmRemoveRecent = true }
            )

            if (fileInfoVisible) {
                ViewerFileInfoDialog(
                    document = document,
                    workingFileSizeBytes = workingBytes,
                    pageSummary = viewerPageSummary,
                    isEncrypted = !activePdfPassword.isNullOrEmpty() || officeDocInfo?.isPasswordProtected == true,
                    themeConfig = themeConfig,
                    onDismiss = { fileInfoVisible = false }
                )
            }

            if (confirmDiscardChanges) {
                AdaptiveDialog(
                    title = "Несохранённые изменения",
                    subtitle = document.displayName,
                    icon = Icons.Rounded.Save,
                    onDismissRequest = { confirmDiscardChanges = false },
                    actions = {
                        TextButton(onClick = { confirmDiscardChanges = false }) {
                            Text("Отмена")
                        }
                        TextButton(
                            onClick = {
                                confirmDiscardChanges = false
                                pdfPendingInkStrokes.clear()
                                pdfPendingInkPage = null
                                isDirty = false
                                onClose()
                            }
                        ) {
                            Text("Не сохранять")
                        }
                        Button(
                            shape = RoundedCornerShape(adaptiveChipCornerDp(themeConfig)),
                            onClick = {
                                confirmDiscardChanges = false
                                commitPendingInkIfAny()
                                performSave()
                            }
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    }
                ) {
                    Text(
                        text = "В документе есть несохранённые правки. Сохранить их перед закрытием?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (confirmRemoveRecent) {
                AdaptiveDialog(
                    title = "Убрать из недавних?",
                    subtitle = document.displayName,
                    icon = Icons.Rounded.DeleteOutline,
                    onDismissRequest = { confirmRemoveRecent = false },
                    actions = {
                        TextButton(onClick = { confirmRemoveRecent = false }) {
                            Text("Отмена")
                        }
                        Button(
                            shape = RoundedCornerShape(adaptiveChipCornerDp(themeConfig)),
                            onClick = {
                                confirmRemoveRecent = false
                                scope.launch {
                                    container.fileRepository.removeRecent(document.id)
                                    onClose()
                                }
                            }
                        ) {
                            Text("Убрать")
                        }
                    }
                ) {
                    Text(
                        text = "Файл будет удалён только из списка недавних GlassDocs; сам документ на устройстве сохранится.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = 0.78f)
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
            )

            // Live-backdrop modal overlay for Viewer dialogs
            AdaptiveModalOverlay(host = viewerModalHost)
        }
    }
}

@Composable
internal fun ViewerActionIconButton(
    icon: ImageVector,
    contentDescription: String?,
    config: AppThemeConfig,
    isDarkSurface: Boolean,
    fg: Color,
    enabled: Boolean = true,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = adaptiveStyleIconShape(config)
    val bg = when {
        active -> accent
        config.style == UiStyle.MATERIAL_3_EXPRESSIVE ->
            if (isDarkSurface) lerp(Color(0xFF2B303B), accent, 0.28f)
            else lerp(Color(0xFFE7ECF6), accent, 0.22f)
        config.style == UiStyle.LIQUID_GLASS -> fg.copy(alpha = if (isDarkSurface) 0.10f else 0.08f)
        config.style == UiStyle.FLUENT_2 -> fg.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val borderMod = if (!active && config.style == UiStyle.LIQUID_GLASS) {
        Modifier.border(0.75.dp, fg.copy(alpha = 0.18f), shape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(bg)
            .then(borderMod)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun TextDocumentViewport(
    content: String,
    isEditing: Boolean,
    config: AppThemeConfig,
    isCodeFormat: Boolean,
    oneHandMode: Boolean,
    onTextChange: (String) -> Unit
) {
    val textColor = when (config.pageMode) {
        PageReadingMode.ORIGINAL -> Color(0xFF111418)
        PageReadingMode.SMART_DARK -> Color(0xFFECEEF4)
        PageReadingMode.SEPIA -> Color(0xFF3B2F22)
    }
    val cardBg = when (config.pageMode) {
        PageReadingMode.ORIGINAL -> Color.White
        PageReadingMode.SMART_DARK -> Color(0xFF16181D)
        PageReadingMode.SEPIA -> Color(0xFFF5ECD9)
    }
    val fontManager = LocalCustomFontManager.current
    val fontVersion = fontManager?.fontLoadVersion?.collectAsState()?.value ?: 0
    val fontFamily = remember(isCodeFormat, config.codeUseMonospace, config.defaultDocFont, config.docCustomFontFile, fontManager, fontVersion) {
        if (isCodeFormat && config.codeUseMonospace) {
            FontFamily.Monospace
        } else {
            fontManager?.resolve(config.defaultDocFont, config.docCustomFontFile)
                ?: config.defaultDocFont.toFontFamily()
        }
    }
    val fontSizeSp = config.defaultDocFontSizeSp.sp
    val lineHeightSp = (config.defaultDocFontSizeSp * config.defaultDocLineHeight).sp
    val marginDp = config.defaultDocMarginDp.dp
    val screenHeightDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                top = if (oneHandMode && !isEditing) 16.dp else 82.dp,
                bottom = 116.dp,
                start = 12.dp,
                end = 12.dp
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = (screenHeightDp - 220.dp).coerceAtLeast(320.dp))
                .clip(RoundedCornerShape(adaptiveCornerDp(config)))
                .background(cardBg)
                .padding(horizontal = marginDp, vertical = 20.dp)
        ) {
            if (isEditing) {
                BasicTextField(
                    value = content,
                    onValueChange = onTextChange,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = fontSizeSp,
                        lineHeight = lineHeightSp,
                        fontFamily = fontFamily
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = content.ifEmpty { "(Пустой файл)" },
                    color = textColor,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

@Composable
private fun LargeTextDocumentViewport(
    lines: List<String>,
    chunkIndex: Int,
    chunkCount: Int,
    totalBytes: Long,
    config: AppThemeConfig,
    isCodeFormat: Boolean,
    oneHandMode: Boolean,
    onSelectChunk: (Int) -> Unit
) {
    val textColor = when (config.pageMode) {
        PageReadingMode.ORIGINAL -> Color(0xFF111418)
        PageReadingMode.SMART_DARK -> Color(0xFFECEEF4)
        PageReadingMode.SEPIA -> Color(0xFF3B2F22)
    }
    val cardBg = when (config.pageMode) {
        PageReadingMode.ORIGINAL -> Color.White
        PageReadingMode.SMART_DARK -> Color(0xFF16181D)
        PageReadingMode.SEPIA -> Color(0xFFF5ECD9)
    }
    val fontManager = LocalCustomFontManager.current
    val fontVersion = fontManager?.fontLoadVersion?.collectAsState()?.value ?: 0
    val fontFamily = remember(isCodeFormat, config.codeUseMonospace, config.defaultDocFont, config.docCustomFontFile, fontManager, fontVersion) {
        if (isCodeFormat && config.codeUseMonospace) {
            FontFamily.Monospace
        } else {
            fontManager?.resolve(config.defaultDocFont, config.docCustomFontFile)
                ?: config.defaultDocFont.toFontFamily()
        }
    }
    val fontSizeSp = config.defaultDocFontSizeSp.sp
    val lineHeightSp = (config.defaultDocFontSizeSp * config.defaultDocLineHeight).sp
    val marginDp = config.defaultDocMarginDp.dp
    val listState = rememberLazyListState()

    LaunchedEffect(chunkIndex) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            top = if (oneHandMode) 16.dp else 82.dp,
            bottom = 124.dp,
            start = 12.dp,
            end = 12.dp
        )
    ) {
        item(key = "large_text_banner") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(adaptiveCornerDp(config)))
                    .background(cardBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Большой текстовый файл (${formatSize(totalBytes)}) • потоковое чтение",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor
                )
                Text(
                    text = "Загружается частями по 128 КБ для защиты памяти. Часть ${chunkIndex + 1} из $chunkCount.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.72f)
                )
                if (chunkCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onSelectChunk(chunkIndex - 1) },
                            enabled = chunkIndex > 0,
                            shape = RoundedCornerShape(adaptiveChipCornerDp(config)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("◀ Назад", fontSize = 12.sp)
                        }
                        FilledTonalButton(
                            onClick = { onSelectChunk(chunkIndex + 1) },
                            enabled = chunkIndex < chunkCount - 1,
                            shape = RoundedCornerShape(adaptiveChipCornerDp(config)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Вперёд ▶", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        itemsIndexed(
            items = lines,
            key = { idx, _ -> "chunk_${chunkIndex}_line_$idx" }
        ) { idx, line ->
            val topCorner = if (idx == 0) adaptiveCornerDp(config) else 0.dp
            val bottomCorner = if (idx == lines.lastIndex) adaptiveCornerDp(config) else 0.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = topCorner,
                            topEnd = topCorner,
                            bottomStart = bottomCorner,
                            bottomEnd = bottomCorner
                        )
                    )
                    .background(cardBg)
                    .padding(
                        start = marginDp,
                        end = marginDp,
                        top = if (idx == 0) 16.dp else 0.dp,
                        bottom = if (idx == lines.lastIndex) 16.dp else 0.dp
                    )
            ) {
                Text(
                    text = line.ifEmpty { " " },
                    color = textColor,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

/**
 * Reads a fixed-size UTF-8 slice from [file] without loading the whole file into RAM.
 * Every UTF-8 character is owned by the chunk containing its leading byte:
 * - Chunks after 0 skip leading continuation bytes (10xxxxxx) owned by the previous chunk.
 * - Any chunk whose last character crosses the chunk boundary reads up to 3 continuation bytes
 *   past the boundary so multibyte characters (e.g. Cyrillic, emoji) are never dropped or corrupted.
 */
internal fun readUtf8Chunk(file: File, chunkIndex: Int, chunkSizeBytes: Int): String {
    val fileLen = file.length()
    if (fileLen <= 0L || chunkIndex < 0 || chunkSizeBytes <= 0) return ""
    val offset = chunkIndex.toLong() * chunkSizeBytes.toLong()
    if (offset >= fileLen) return ""

    val nominalLen = minOf(chunkSizeBytes.toLong(), fileLen - offset).toInt()
    val extraBytes = minOf(3L, (fileLen - offset) - nominalLen).toInt()
    val toRead = nominalLen + extraBytes
    val buf = ByteArray(toRead)
    val readCount = RandomAccessFile(file, "r").use { raf ->
        raf.seek(offset)
        var total = 0
        while (total < toRead) {
            val n = raf.read(buf, total, toRead - total)
            if (n <= 0) break
            total += n
        }
        total
    }
    if (readCount <= 0) return ""

    var start = 0
    if (offset > 0L) {
        // Skip leading UTF-8 continuation bytes (10xxxxxx) whose leading byte belonged to chunk N-1
        var skipped = 0
        while (start < nominalLen.coerceAtMost(readCount) && skipped < 3 && (buf[start].toInt() and 0xC0) == 0x80) {
            start++
            skipped++
        }
    }

    var end = nominalLen.coerceAtMost(readCount)
    // Extend past nominalLen over up to 3 trailing continuation bytes completing a split character
    var extended = 0
    while (end < readCount && extended < 3 && (buf[end].toInt() and 0xC0) == 0x80) {
        end++
        extended++
    }
    if (end <= start) return ""
    return String(buf, start, end - start, Charsets.UTF_8)
}

@Composable
private fun OfficeEnginePlaceholder(
    document: DocumentItem,
    lokInstalled: Boolean,
    isDarkPage: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            darkSurfaceOverride = isDarkPage,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp
        ) {
            val fg = LocalContentColor.current
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = document.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Text(
                    text = if (lokInstalled) {
                        "LibreOfficeKit (:doc_engine) загружен — готов к рендеру документа."
                    } else {
                        "Нативный движок LibreOfficeKit (liblo-native-code.so) не найден в сборке APK.\n" +
                            "Просмотр ${document.format.extension.uppercase()} недоступен на этой архитектуре."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = fg.copy(alpha = 0.72f)
                )
            }
        }
    }
}
