package com.smokkych.glassdocs.ui

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokkych.glassdocs.AppContainer
import com.smokkych.glassdocs.core.files.DocumentFormat
import com.smokkych.glassdocs.core.files.DocumentItem
import com.smokkych.glassdocs.core.files.DocumentSource
import com.smokkych.glassdocs.core.files.FileRepository
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import com.smokkych.glassdocs.core.files.mergeLibraryDocuments
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveLinearProgressIndicator
import com.smokkych.glassdocs.core.ui.AdaptiveLoadingIndicator
import com.smokkych.glassdocs.core.ui.AdaptiveSectionCard
import com.smokkych.glassdocs.core.ui.AdaptiveTextField
import com.smokkych.glassdocs.core.ui.LocalIsEnglish
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.LocalThemeConfig
import com.smokkych.glassdocs.core.ui.SurfaceGlassContainer
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveGroupedItems
import com.smokkych.glassdocs.core.ui.loc
import com.smokkych.glassdocs.engine.pdf.PdfImageExportFormat
import com.smokkych.glassdocs.engine.pdf.PdfToolkit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

enum class PdfToolkitTool(
    val id: String,
    val title: String,
    val titleEn: String,
    val sourceBadge: String,
    val targetBadge: String,
    val subtitle: String,
    val subtitleEn: String,
    val sourceColor: Color,
    val targetColor: Color
) {
    IMAGES_TO_PDF(
        id = "img_to_pdf",
        title = "Фото в PDF",
        titleEn = "Images to PDF",
        sourceBadge = "IMG",
        targetBadge = "PDF",
        subtitle = "JPG, PNG, WebP → PDF",
        subtitleEn = "JPG, PNG, WebP → PDF",
        sourceColor = Color(0xFF8B5CF6),
        targetColor = Color(0xFFDC2626)
    ),
    PDF_TO_IMAGES(
        id = "pdf_to_img",
        title = "PDF в фото",
        titleEn = "PDF to Images",
        sourceBadge = "PDF",
        targetBadge = "IMG",
        subtitle = "Страницы в PNG / JPG",
        subtitleEn = "Pages to PNG / JPG",
        sourceColor = Color(0xFFDC2626),
        targetColor = Color(0xFF8B5CF6)
    ),
    MERGE_PDF(
        id = "merge_pdf",
        title = "Склейка PDF",
        titleEn = "Merge PDF",
        sourceBadge = "PDF+",
        targetBadge = "PDF",
        subtitle = "Объединить 2+ файла",
        subtitleEn = "Combine 2+ files",
        sourceColor = Color(0xFFEA580C),
        targetColor = Color(0xFFDC2626)
    ),
    SPLIT_PDF(
        id = "split_pdf",
        title = "Разделение PDF",
        titleEn = "Split PDF",
        sourceBadge = "PDF",
        targetBadge = "1,2…",
        subtitle = "Извлечь или разбить",
        subtitleEn = "Extract or split pages",
        sourceColor = Color(0xFFDC2626),
        targetColor = Color(0xFF0EA5E9)
    );

    fun title(en: Boolean): String = if (en) titleEn else title
    fun subtitle(en: Boolean): String = if (en) subtitleEn else subtitle
}

@Composable
internal fun PdfToolkitPresetCard(
    tool: PdfToolkitTool,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = LocalIsEnglish.current
    SurfaceGlassContainer(
        shape = RoundedCornerShape(cornerRadius),
        lightweight = true,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(tool.sourceColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = tool.sourceBadge,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(tool.targetColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = tool.targetBadge,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = tool.title(isEn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tool.subtitle(isEn),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun PdfToolkitStepScreen(
    tool: PdfToolkitTool,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenDocument: (DocumentItem) -> Unit,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp
) {
    val context = LocalContext.current
    val config = LocalThemeConfig.current
    val isEn = LocalIsEnglish.current
    val scope = rememberCoroutineScope()
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()

    val modalHost = LocalModalHost.current
    BackHandler(enabled = modalHost?.isShowing != true, onBack = onBack)

    val sectionGap = config.uiDensity.listSpacingDp.dp
    val cardCorner = adaptiveCornerDp(config)
    val chipCorner = adaptiveChipCornerDp(config)

    var searchQuery by rememberSaveable(tool.id) { mutableStateOf("") }
    var isBusy by remember(tool) { mutableStateOf(false) }
    var busyLabel by remember(tool) { mutableStateOf<String?>(null) }
    var errorMsg by remember(tool) { mutableStateOf<String?>(null) }
    var statusMsg by remember(tool) { mutableStateOf<String?>(null) }

    // Single PDF result (for Images->PDF, Merge PDF, Split-Extract PDF)
    var singlePdfResult by rememberSaveable(
        tool.id,
        stateSaver = listSaver(
            save = { pair -> pair?.let { listOf(it.first.absolutePath, it.second) } ?: emptyList() },
            restore = { saved ->
                if (saved.size == 2) File(saved[0]).takeIf { it.exists() }?.let { it to saved[1] } else null
            }
        )
    ) { mutableStateOf<Pair<File, String>?>(null) }

    // Multi-image result (for PDF->Images)
    var exportedImages by rememberSaveable(
        tool.id,
        stateSaver = listSaver(
            save = { list -> list.map { it.absolutePath } },
            restore = { paths -> paths.map(::File).filter { it.exists() } }
        )
    ) { mutableStateOf<List<File>>(emptyList()) }
    var exportedImgAlbum by rememberSaveable(tool.id) { mutableStateOf("PDF") }

    // Multi-PDF result (for Split by 1 page)
    var splitPdfFiles by rememberSaveable(
        tool.id,
        stateSaver = listSaver(
            save = { list -> list.map { it.absolutePath } },
            restore = { paths -> paths.map(::File).filter { it.exists() } }
        )
    ) { mutableStateOf<List<File>>(emptyList()) }

    fun encodeDocItem(item: DocumentItem): List<String> = listOf(
        item.id,
        item.source.rawId,
        item.displayName,
        item.format.name,
        item.sizeBytes.toString(),
        item.lastModifiedMs.toString(),
        item.originLabel
    )

    fun decodeDocItem(fields: List<String>, offset: Int): DocumentItem? {
        if (offset + 6 >= fields.size) return null
        val fmt = runCatching { DocumentFormat.valueOf(fields[offset + 3]) }.getOrDefault(DocumentFormat.PDF)
        return DocumentItem(
            id = fields[offset],
            source = DocumentSource.parse(fields[offset + 1]),
            displayName = fields[offset + 2],
            format = fmt,
            sizeBytes = fields[offset + 4].toLongOrNull() ?: 0L,
            lastModifiedMs = fields[offset + 5].toLongOrNull() ?: 0L,
            originLabel = fields[offset + 6]
        )
    }

    // Tool-specific inputs (all preserved across rotation)
    val selectedImages = rememberSaveable(
        tool.id,
        saver = listSaver(
            save = { list -> list.flatMap { listOf(it.first.toString(), it.second) } },
            restore = { flat ->
                mutableStateListOf<Pair<Uri, String>>().apply {
                    var i = 0
                    while (i + 1 < flat.size) {
                        add(flat[i].toUri() to flat[i + 1])
                        i += 2
                    }
                }
            }
        )
    ) { mutableStateListOf<Pair<Uri, String>>() }
    var fitToA4 by rememberSaveable(tool.id) { mutableStateOf(false) }

    var nextMergeUid by rememberSaveable(tool.id) { mutableLongStateOf(1L) }
    val mergeQueue = rememberSaveable(
        tool.id,
        saver = listSaver(
            save = { list -> list.flatMap { (uid, doc) -> listOf(uid.toString()) + encodeDocItem(doc) } },
            restore = { flat ->
                mutableStateListOf<Pair<Long, DocumentItem>>().apply {
                    var i = 0
                    while (i + 7 < flat.size) {
                        val uid = flat[i].toLongOrNull() ?: (i.toLong() + 1L)
                        decodeDocItem(flat, i + 1)?.let { add(uid to it) }
                        i += 8
                    }
                }
            }
        )
    ) { mutableStateListOf<Pair<Long, DocumentItem>>() }

    var selectedSourcePdf by rememberSaveable(
        tool.id,
        stateSaver = listSaver(
            save = { doc -> doc?.let(::encodeDocItem) ?: emptyList() },
            restore = { fields -> decodeDocItem(fields, 0) }
        )
    ) { mutableStateOf<DocumentItem?>(null) }
    var sourcePdfPageCount by remember(tool) { mutableIntStateOf(0) }
    var sourcePdfLoadFailed by remember(tool) { mutableStateOf(false) }
    var imgFormat by rememberSaveable(tool.id) { mutableStateOf(PdfImageExportFormat.PNG) }
    var highQualityImg by rememberSaveable(tool.id) { mutableStateOf(false) }
    var pageRangeSpec by rememberSaveable(tool.id) { mutableStateOf("") }
    var splitEveryPage by rememberSaveable(tool.id) { mutableStateOf(false) }

    fun selectSourcePdf(doc: DocumentItem?) {
        selectedSourcePdf = doc
        errorMsg = null
        statusMsg = null
        singlePdfResult = null
        exportedImages = emptyList()
        splitPdfFiles = emptyList()
        pageRangeSpec = ""
    }

    // Load page count when a PDF is chosen for PDF->IMG or SPLIT
    LaunchedEffect(selectedSourcePdf?.id) {
        val doc = selectedSourcePdf ?: run {
            sourcePdfPageCount = 0
            sourcePdfLoadFailed = false
            return@LaunchedEffect
        }
        sourcePdfPageCount = 0
        sourcePdfLoadFailed = false
        var tempWsHash: String? = null
        try {
            suspendRunCatching {
                val ws = container.workspaceManager.openEphemeralWorkspace(doc)
                tempWsHash = ws.docHash
                PdfToolkit.readPageCount(context, ws.workingFile)
            }.onSuccess { count ->
                sourcePdfPageCount = count
                if (count <= 0) {
                    sourcePdfLoadFailed = true
                    errorMsg = loc(isEn, "PDF не содержит страниц", "PDF has no pages")
                }
            }.onFailure { err ->
                sourcePdfLoadFailed = true
                val msg = err.localizedMessage.orEmpty()
                errorMsg = if (msg.contains("password", ignoreCase = true) || msg.contains("decrypt", ignoreCase = true)) {
                    loc(
                        isEn,
                        "Этот PDF защищён паролем",
                        "This PDF is password-protected"
                    )
                } else {
                    msg.ifBlank { loc(isEn, "Не удалось прочитать PDF", "Failed to read PDF") }
                }
            }
        } finally {
            tempWsHash?.let { hash ->
                container.applicationScope.launch {
                    container.workspaceManager.cleanWorkspace(hash)
                }
            }
        }
    }

    val pdfCandidates = remember(recents, scanned, searchQuery) {
        val merged = mergeLibraryDocuments(recents, scanned).filter { it.format == DocumentFormat.PDF }
        val q = searchQuery.trim()
        if (q.isEmpty()) merged
        else merged.filter { it.displayName.contains(q, ignoreCase = true) }
    }

    val saveSinglePdfContract = remember { PersistableCreateDocument("application/pdf") }
    val saveSinglePdfLauncher = rememberLauncherForActivityResult(
        contract = saveSinglePdfContract
    ) { targetUri: Uri? ->
        val res = singlePdfResult ?: return@rememberLauncherForActivityResult
        if (targetUri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.persistUriPermission(targetUri)
                    withContext(Dispatchers.IO) {
                        FileSafetyUtils.openWriteStream(context.contentResolver, targetUri)?.use { out ->
                            FileInputStream(res.first).use { inp ->
                                inp.copyTo(out)
                                out.flush()
                            }
                        } ?: error(loc(isEn, "Не удалось открыть файл для записи", "Unable to open file for writing"))
                    }
                    val resolved = container.fileRepository.resolveDocumentFromUri(targetUri, persistPermission = true)
                    container.fileRepository.recordOpened(resolved)
                    statusMsg = loc(isEn, "Сохранено: ${resolved.displayName}", "Saved: ${resolved.displayName}")
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: loc(isEn, "Не удалось сохранить PDF", "Failed to save PDF")
                }
            }
        }
    }

    val saveSplitFolderContract = remember { ActivityResultContracts.OpenDocumentTree() }
    val saveSplitFolderLauncher = rememberLauncherForActivityResult(
        contract = saveSplitFolderContract
    ) { treeUri: Uri? ->
        if (treeUri != null && splitPdfFiles.isNotEmpty()) {
            scope.launch {
                isBusy = true
                busyLabel = loc(isEn, "Сохранение ${splitPdfFiles.size} файлов...", "Saving ${splitPdfFiles.size} files...")
                errorMsg = null
                statusMsg = null
                try {
                    suspendRunCatching {
                        val savedCount = withContext(Dispatchers.IO) {
                            val resolver = context.contentResolver
                            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(
                                treeUri,
                                DocumentsContract.getTreeDocumentId(treeUri)
                            )
                            var ok = 0
                            for (file in splitPdfFiles) {
                                val created = DocumentsContract.createDocument(
                                    resolver,
                                    parentDocUri,
                                    "application/pdf",
                                    file.name
                                ) ?: continue
                                val out = FileSafetyUtils.openWriteStream(resolver, created)
                                if (out == null) {
                                    runCatching { DocumentsContract.deleteDocument(resolver, created) }
                                    continue
                                }
                                out.use { stream ->
                                    FileInputStream(file).use { inp -> inp.copyTo(stream) }
                                    stream.flush()
                                }
                                ok++
                            }
                            ok
                        }
                        if (savedCount == 0) {
                            errorMsg = loc(isEn, "Не удалось сохранить файлы", "Failed to save files")
                        } else {
                            statusMsg = loc(
                                isEn,
                                "Сохранено $savedCount из ${splitPdfFiles.size} файлов",
                                "Saved $savedCount of ${splitPdfFiles.size} files"
                            )
                        }
                    }.onFailure { err ->
                        errorMsg = err.localizedMessage ?: loc(isEn, "Не удалось сохранить файлы", "Failed to save files")
                    }
                } finally {
                    isBusy = false
                    busyLabel = null
                }
            }
        }
    }

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                suspendRunCatching {
                    withContext(Dispatchers.IO) {
                        uris.map { uri -> uri to (FileRepository.queryDisplayName(context, uri) ?: "image.jpg") }
                    }
                }.onSuccess { resolved ->
                    resolved.forEach { pair ->
                        if (selectedImages.none { it.first == pair.first }) {
                            selectedImages.add(pair)
                        }
                    }
                    errorMsg = null
                    singlePdfResult = null
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: loc(isEn, "Не удалось добавить изображения", "Failed to add images")
                }
            }
        }
    }

    val pickMultiplePdfsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                suspendRunCatching {
                    var added = 0
                    for (uri in uris) {
                        val doc = container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                        if (doc.format == DocumentFormat.PDF) {
                            mergeQueue.add(nextMergeUid++ to doc)
                            added++
                        }
                    }
                    added
                }.onSuccess { added ->
                    if (added == 0) {
                        errorMsg = loc(isEn, "Среди выбранных файлов нет PDF", "No PDF files selected")
                    } else {
                        errorMsg = null
                        singlePdfResult = null
                    }
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: loc(isEn, "Не удалось открыть выбранные PDF", "Failed to open selected PDFs")
                }
            }
        }
    }

    val pickSinglePdfContract = remember { PersistableOpenDocument() }
    val pickSinglePdfLauncher = rememberLauncherForActivityResult(
        contract = pickSinglePdfContract
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                }.onSuccess { doc ->
                    if (doc.format != DocumentFormat.PDF) {
                        errorMsg = loc(
                            isEn,
                            "Выберите PDF-файл (выбран ${doc.badgeLabel()})",
                            "Please select a PDF file (selected ${doc.badgeLabel()})"
                        )
                    } else {
                        selectSourcePdf(doc)
                    }
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: loc(isEn, "Не удалось открыть PDF", "Failed to open PDF")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp + topExtraPadding,
            bottom = bottomExtraPadding
        ),
        verticalArrangement = Arrangement.spacedBy(sectionGap)
    ) {
        // Header with Back button
        item(key = "tk_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SurfaceGlassContainer(
                    shape = RoundedCornerShape(chipCorner),
                    lightweight = true,
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(onClick = onBack)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = loc("Назад", "Back"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.title(isEn),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tool.subtitle(isEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Busy / Error / Result status banner
        if (isBusy || errorMsg != null || singlePdfResult != null || exportedImages.isNotEmpty() || splitPdfFiles.isNotEmpty() || statusMsg != null) {
            item(key = "tk_status") {
                AdaptiveSectionCard {
                    if (isBusy) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdaptiveLoadingIndicator(size = 20.dp, strokeWidth = 2.2.dp)
                                Text(
                                    text = busyLabel ?: loc("Обработка...", "Processing..."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            AdaptiveLinearProgressIndicator()
                        }
                    }

                    errorMsg?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    singlePdfResult?.let { (file, summary) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$summary • ${formatSize(file.length(), isEn)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { saveSinglePdfLauncher.launch(file.name) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(chipCorner)
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(loc("Сохранить", "Save"), fontSize = 13.sp)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val source = DocumentSource.LocalFile(file.absolutePath)
                                        val doc = DocumentItem(
                                            id = FileRepository.hashSource(source.rawId),
                                            displayName = file.name,
                                            source = source,
                                            format = DocumentFormat.PDF,
                                            sizeBytes = file.length(),
                                            lastModifiedMs = file.lastModified(),
                                            originLabel = "PDF"
                                        )
                                        onOpenDocument(doc)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(chipCorner)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(loc("Открыть", "Open"), fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    if (exportedImages.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = loc(
                                        isEn,
                                        "Изображений: ${exportedImages.size} (${imgFormat.label})",
                                        "Images: ${exportedImages.size} (${imgFormat.label})"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                enabled = !isBusy,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        busyLabel = loc(isEn, "Сохранение в Галерею...", "Saving to Gallery...")
                                        errorMsg = null
                                        statusMsg = null
                                        try {
                                            suspendRunCatching {
                                                val count = PdfToolkit.saveImagesToGallery(
                                                    context = context,
                                                    files = exportedImages,
                                                    albumName = exportedImgAlbum,
                                                    format = imgFormat
                                                )
                                                if (count == 0) {
                                                    errorMsg = loc(isEn, "Не удалось сохранить в Галерею", "Failed to save to Gallery")
                                                } else {
                                                    statusMsg = loc(
                                                        isEn,
                                                        "Сохранено в Галерею: $count (Pictures/GlassDocs/$exportedImgAlbum)",
                                                        "Saved to Gallery: $count (Pictures/GlassDocs/$exportedImgAlbum)"
                                                    )
                                                }
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage
                                                    ?: loc(isEn, "Не удалось сохранить в Галерею", "Failed to save to Gallery")
                                            }
                                        } finally {
                                            isBusy = false
                                            busyLabel = null
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(loc(isEn, "В Галерею (${exportedImages.size})", "Save to Gallery (${exportedImages.size})"))
                            }
                        }
                    }

                    if (splitPdfFiles.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = loc(
                                    isEn,
                                    "Готово файлов: ${splitPdfFiles.size}",
                                    "Created ${splitPdfFiles.size} PDF files"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                enabled = !isBusy,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { saveSplitFolderLauncher.launch(null) }
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(loc("Сохранить в папку", "Save all to folder"))
                            }
                        }
                    }

                    statusMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Tool-specific workflow UI
        when (tool) {
            PdfToolkitTool.IMAGES_TO_PDF -> {
                item(key = "img_controls") {
                    AdaptiveSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ToolkitOptionChip(
                                label = loc("По фото", "Fit image"),
                                selected = !fitToA4,
                                corner = chipCorner,
                                onClick = { fitToA4 = false }
                            )
                            ToolkitOptionChip(
                                label = loc("Лист A4", "A4 page"),
                                selected = fitToA4,
                                corner = chipCorner,
                                onClick = { fitToA4 = true }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { pickImagesLauncher.launch(arrayOf("image/*")) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (selectedImages.isEmpty()) loc("Выбрать фото", "Pick images")
                                    else loc("+ Ещё", "+ More")
                                )
                            }
                            if (selectedImages.isNotEmpty()) {
                                Button(
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(chipCorner),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val imagesSnapshot = selectedImages.toList()
                                        if (imagesSnapshot.isEmpty()) return@Button
                                        scope.launch {
                                            isBusy = true
                                            busyLabel = loc(
                                                isEn,
                                                "Сборка PDF (${imagesSnapshot.size})...",
                                                "Building PDF (${imagesSnapshot.size})..."
                                            )
                                            errorMsg = null
                                            statusMsg = null
                                            singlePdfResult = null
                                            try {
                                                suspendRunCatching {
                                                    val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                                                    val outFile = File(outDir, "images_${System.currentTimeMillis() % 100000}.pdf")
                                                    val pages = PdfToolkit.imagesToPdf(
                                                        context = context,
                                                        imageUris = imagesSnapshot.map { it.first },
                                                        outputFile = outFile,
                                                        fitToA4 = fitToA4
                                                    )
                                                    singlePdfResult = outFile to loc(
                                                        isEn,
                                                        "Создан PDF ($pages стр.)",
                                                        "Created PDF ($pages p.)"
                                                    )
                                                }.onFailure { err ->
                                                    errorMsg = err.localizedMessage
                                                        ?: loc(isEn, "Ошибка создания PDF", "Failed to create PDF")
                                                }
                                            } finally {
                                                isBusy = false
                                                busyLabel = null
                                            }
                                        }
                                    }
                                ) {
                                    Text(loc(isEn, "Создать (${selectedImages.size})", "Create (${selectedImages.size})"))
                                }
                            }
                        }
                    }
                }

                if (selectedImages.isEmpty()) {
                    item(key = "img_empty") {
                        AdaptiveSectionCard {
                            Text(
                                text = loc(
                                    isEn,
                                    "Выберите изображения (JPG, PNG, WebP) и задайте порядок.",
                                    "Select images (JPG, PNG, WebP) and arrange their order."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    item(key = "img_list_label") {
                        Text(
                            text = loc(isEn, "Страницы (${selectedImages.size})", "Pages (${selectedImages.size})"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(selectedImages.size, key = { idx -> "img_${selectedImages[idx].first}" }) { idx ->
                        val (_, name) = selectedImages[idx]
                        ReorderableQueueRow(
                            index = idx,
                            total = selectedImages.size,
                            title = name,
                            badge = "${idx + 1}",
                            badgeColor = tool.sourceColor,
                            corner = cardCorner,
                            enabled = !isBusy,
                            onMoveUp = {
                                if (!isBusy && idx > 0) {
                                    val moved = selectedImages.removeAt(idx)
                                    selectedImages.add(idx - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (!isBusy && idx < selectedImages.lastIndex) {
                                    val moved = selectedImages.removeAt(idx)
                                    selectedImages.add(idx + 1, moved)
                                }
                            },
                            onRemove = { if (!isBusy && idx in selectedImages.indices) selectedImages.removeAt(idx) }
                        )
                    }
                }
            }

            PdfToolkitTool.MERGE_PDF -> {
                item(key = "merge_queue_card") {
                    AdaptiveSectionCard {
                        Text(
                            text = if (mergeQueue.isEmpty()) {
                                loc(isEn, "Выберите от 2 PDF-файлов.", "Select at least 2 PDF files.")
                            } else {
                                loc(isEn, "Выбрано: ${mergeQueue.size}", "Selected: ${mergeQueue.size}")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { pickMultiplePdfsLauncher.launch(arrayOf("application/pdf")) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(loc("С устройства", "From device"), maxLines = 1)
                            }
                            Button(
                                enabled = mergeQueue.size >= 2 && !isBusy,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val queueSnapshot = mergeQueue.toList()
                                    if (queueSnapshot.size < 2) return@Button
                                    scope.launch {
                                        isBusy = true
                                        busyLabel = loc(isEn, "Склейка ${queueSnapshot.size} PDF...", "Merging ${queueSnapshot.size} PDFs...")
                                        errorMsg = null
                                        statusMsg = null
                                        singlePdfResult = null
                                        val tempHashes = mutableListOf<String>()
                                        try {
                                            suspendRunCatching {
                                                val localFiles = queueSnapshot.map { (_, doc) ->
                                                    val ws = container.workspaceManager.openEphemeralWorkspace(doc)
                                                    tempHashes.add(ws.docHash)
                                                    ws.workingFile
                                                }
                                                val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                                                val firstBase = FileSafetyUtils.sanitizeBaseName(
                                                    queueSnapshot.first().second.displayName,
                                                    "merged"
                                                )
                                                val outFile = FileSafetyUtils.safeChildFile(
                                                    outDir,
                                                    "${firstBase}_merged.pdf",
                                                    "merged.pdf"
                                                )
                                                val totalPages = PdfToolkit.mergePdfs(context, localFiles, outFile)
                                                singlePdfResult = outFile to loc(
                                                    isEn,
                                                    "Склеено: ${queueSnapshot.size} ($totalPages стр.)",
                                                    "Merged ${queueSnapshot.size} files ($totalPages p.)"
                                                )
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage
                                                    ?: loc(isEn, "Ошибка склейки PDF", "Failed to merge PDFs")
                                            }
                                        } finally {
                                            if (tempHashes.isNotEmpty()) {
                                                val toClean = tempHashes.toList()
                                                container.applicationScope.launch {
                                                    toClean.forEach { container.workspaceManager.cleanWorkspace(it) }
                                                }
                                            }
                                            isBusy = false
                                            busyLabel = null
                                        }
                                    }
                                }
                            ) {
                                Text(loc(isEn, "Склеить (${mergeQueue.size})", "Merge (${mergeQueue.size})"), maxLines = 1)
                            }
                        }
                    }
                }

                if (mergeQueue.isNotEmpty()) {
                    items(mergeQueue.size, key = { idx -> "mq_${mergeQueue[idx].first}" }) { idx ->
                        val doc = mergeQueue[idx].second
                        ReorderableQueueRow(
                            index = idx,
                            total = mergeQueue.size,
                            title = doc.displayName,
                            badge = "${idx + 1}",
                            badgeColor = tool.sourceColor,
                            corner = cardCorner,
                            enabled = !isBusy,
                            onMoveUp = {
                                if (!isBusy && idx > 0) {
                                    val moved = mergeQueue.removeAt(idx)
                                    mergeQueue.add(idx - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (!isBusy && idx < mergeQueue.lastIndex) {
                                    val moved = mergeQueue.removeAt(idx)
                                    mergeQueue.add(idx + 1, moved)
                                }
                            },
                            onRemove = { if (!isBusy && idx in mergeQueue.indices) mergeQueue.removeAt(idx) }
                        )
                    }
                }

                item(key = "merge_search") {
                    ToolkitSearchBar(
                        query = searchQuery,
                        placeholder = loc("Поиск PDF...", "Search PDFs..."),
                        corner = chipCorner,
                        onQueryChange = { searchQuery = it }
                    )
                }

                if (pdfCandidates.isNotEmpty()) {
                    item(key = "merge_cand_hdr") {
                        Text(
                            text = loc(isEn, "Добавить из списка (${pdfCandidates.size})", "Tap to add (${pdfCandidates.size})"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    adaptiveGroupedItems(
                        items = pdfCandidates,
                        config = config,
                        key = { _, item -> "mc_${item.id}" }
                    ) { item, _ ->
                        val inQueueIdx = mergeQueue.indexOfFirst { it.second.id == item.id }
                        DocumentRowContent(
                            item = item,
                            folderBadge = if (inQueueIdx >= 0) "#${inQueueIdx + 1}" else null,
                            onClick = { if (!isBusy) mergeQueue.add(nextMergeUid++ to item) },
                            onToggleFavorite = { scope.launch { container.fileRepository.toggleFavorite(item) } }
                        )
                    }
                }
            }

            PdfToolkitTool.PDF_TO_IMAGES -> {
                if (selectedSourcePdf != null) {
                    val src = selectedSourcePdf!!
                    item(key = "p2i_config") {
                        AdaptiveSectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = src.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (sourcePdfPageCount > 0) {
                                        Text(
                                            text = loc(isEn, "Страниц: $sourcePdfPageCount", "Pages: $sourcePdfPageCount"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    enabled = !isBusy,
                                    onClick = { selectSourcePdf(null) }
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = loc("Сменить файл", "Change file"))
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PdfImageExportFormat.entries.forEach { fmt ->
                                    ToolkitOptionChip(
                                        label = fmt.label,
                                        selected = imgFormat == fmt,
                                        corner = chipCorner,
                                        onClick = { imgFormat = fmt }
                                    )
                                }
                                ToolkitOptionChip(
                                    label = "150 DPI",
                                    selected = !highQualityImg,
                                    corner = chipCorner,
                                    onClick = { highQualityImg = false }
                                )
                                ToolkitOptionChip(
                                    label = "250 DPI",
                                    selected = highQualityImg,
                                    corner = chipCorner,
                                    onClick = { highQualityImg = true }
                                )
                            }

                            AdaptiveTextField(
                                value = pageRangeSpec,
                                onValueChange = { pageRangeSpec = it },
                                placeholder = loc("Страницы: пусто = все, или 1-3, 5", "Pages: blank = all, or 1-3, 5")
                            )

                            Button(
                                enabled = !isBusy && !sourcePdfLoadFailed && sourcePdfPageCount > 0,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        busyLabel = loc(isEn, "Экспорт в ${imgFormat.label}...", "Exporting to ${imgFormat.label}...")
                                        errorMsg = null
                                        statusMsg = null
                                        exportedImages = emptyList()
                                        var tempWsHash: String? = null
                                        try {
                                            suspendRunCatching {
                                                val ws = container.workspaceManager.openEphemeralWorkspace(src)
                                                tempWsHash = ws.docHash
                                                val total = if (sourcePdfPageCount > 0) sourcePdfPageCount
                                                    else PdfToolkit.readPageCount(context, ws.workingFile)
                                                require(total > 0) { loc(isEn, "PDF не содержит страниц", "PDF has no pages") }
                                                val indices: List<Int>? = if (pageRangeSpec.isBlank()) {
                                                    null
                                                } else {
                                                    PdfToolkit.parsePageRanges(pageRangeSpec, total).also { parsed ->
                                                        require(parsed.isNotEmpty()) {
                                                            loc(isEn, "Некорректный диапазон (1–$total)", "Invalid range (1–$total)")
                                                        }
                                                    }
                                                }
                                                val base = FileSafetyUtils.sanitizeBaseName(src.displayName, "pdf")
                                                val outDir = File(context.cacheDir, "pdf_images_export")
                                                val files = PdfToolkit.pdfToImages(
                                                    context = context,
                                                    pdfFile = ws.workingFile,
                                                    outputDir = outDir,
                                                    baseName = base,
                                                    format = imgFormat,
                                                    renderWidthPx = if (highQualityImg) 2200 else 1400,
                                                    pageIndicesZeroBased = indices
                                                )
                                                exportedImgAlbum = base
                                                exportedImages = files
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage
                                                    ?: loc(isEn, "Ошибка экспорта страниц", "Failed to export pages")
                                            }
                                        } finally {
                                            tempWsHash?.let { hash ->
                                                container.applicationScope.launch {
                                                    container.workspaceManager.cleanWorkspace(hash)
                                                }
                                            }
                                            isBusy = false
                                            busyLabel = null
                                        }
                                    }
                                }
                            ) {
                                Text(loc(isEn, "Экспорт в ${imgFormat.label}", "Export to ${imgFormat.label}"))
                            }
                        }
                    }
                } else {
                    item(key = "p2i_search") {
                        ToolkitSearchBar(
                            query = searchQuery,
                            placeholder = loc("Поиск PDF...", "Search PDFs..."),
                            corner = chipCorner,
                            onQueryChange = { searchQuery = it }
                        )
                    }
                    item(key = "p2i_saf") {
                        Button(
                            onClick = { pickSinglePdfLauncher.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(chipCorner),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(loc("Выбрать с устройства", "Pick from device"))
                        }
                    }
                    if (pdfCandidates.isNotEmpty()) {
                        item(key = "p2i_hdr") {
                            Text(
                                text = "PDF (${pdfCandidates.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        adaptiveGroupedItems(
                            items = pdfCandidates,
                            config = config,
                            key = { _, item -> "p2i_${item.id}" }
                        ) { item, _ ->
                            DocumentRowContent(
                                item = item,
                                onClick = { selectSourcePdf(item) },
                                onToggleFavorite = { scope.launch { container.fileRepository.toggleFavorite(item) } }
                            )
                        }
                    }
                }
            }

            PdfToolkitTool.SPLIT_PDF -> {
                if (selectedSourcePdf != null) {
                    val src = selectedSourcePdf!!
                    item(key = "split_config") {
                        AdaptiveSectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = src.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (sourcePdfPageCount > 0) {
                                        Text(
                                            text = loc(isEn, "Страниц: $sourcePdfPageCount", "Pages: $sourcePdfPageCount"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    enabled = !isBusy,
                                    onClick = { selectSourcePdf(null) }
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = loc("Сменить файл", "Change file"))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ToolkitOptionChip(
                                    label = loc("Диапазон", "Range"),
                                    selected = !splitEveryPage,
                                    corner = chipCorner,
                                    onClick = { splitEveryPage = false }
                                )
                                ToolkitOptionChip(
                                    label = loc("По 1 странице", "Every page"),
                                    selected = splitEveryPage,
                                    corner = chipCorner,
                                    onClick = { splitEveryPage = true }
                                )
                            }

                            if (!splitEveryPage) {
                                AdaptiveTextField(
                                    value = pageRangeSpec,
                                    onValueChange = { pageRangeSpec = it },
                                    placeholder = loc(
                                        isEn,
                                        "Например: 1-3, 5 (из ${sourcePdfPageCount.coerceAtLeast(1)})",
                                        "e.g. 1-3, 5 (of ${sourcePdfPageCount.coerceAtLeast(1)})"
                                    )
                                )
                                if (sourcePdfPageCount >= 2) {
                                    val mid = sourcePdfPageCount / 2
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ToolkitOptionChip(
                                            label = "1–$mid",
                                            selected = pageRangeSpec == "1-$mid",
                                            corner = chipCorner,
                                            onClick = { pageRangeSpec = "1-$mid" }
                                        )
                                        ToolkitOptionChip(
                                            label = "${mid + 1}–$sourcePdfPageCount",
                                            selected = pageRangeSpec == "${mid + 1}-$sourcePdfPageCount",
                                            corner = chipCorner,
                                            onClick = { pageRangeSpec = "${mid + 1}-$sourcePdfPageCount" }
                                        )
                                        ToolkitOptionChip(
                                            label = loc("Нечётные", "Odd"),
                                            selected = false,
                                            corner = chipCorner,
                                            onClick = {
                                                pageRangeSpec = (1..sourcePdfPageCount step 2).joinToString(", ")
                                            }
                                        )
                                        ToolkitOptionChip(
                                            label = loc("Чётные", "Even"),
                                            selected = false,
                                            corner = chipCorner,
                                            onClick = {
                                                pageRangeSpec = (2..sourcePdfPageCount step 2).joinToString(", ")
                                            }
                                        )
                                    }
                                }
                            }

                            Button(
                                enabled = !isBusy && !sourcePdfLoadFailed && sourcePdfPageCount > 0 && (splitEveryPage || pageRangeSpec.isNotBlank()),
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        busyLabel = if (splitEveryPage) loc(isEn, "Разделение...", "Splitting...")
                                            else loc(isEn, "Извлечение...", "Extracting...")
                                        errorMsg = null
                                        statusMsg = null
                                        singlePdfResult = null
                                        splitPdfFiles = emptyList()
                                        var tempWsHash: String? = null
                                        try {
                                            suspendRunCatching {
                                                val ws = container.workspaceManager.openEphemeralWorkspace(src)
                                                tempWsHash = ws.docHash
                                                val base = FileSafetyUtils.sanitizeBaseName(src.displayName, "split")
                                                if (splitEveryPage) {
                                                    val outDir = File(context.cacheDir, "pdf_split_pages")
                                                    splitPdfFiles = PdfToolkit.splitPdfByPages(
                                                        context = context,
                                                        inputFile = ws.workingFile,
                                                        outputDir = outDir,
                                                        baseName = base
                                                    )
                                                } else {
                                                    val total = if (sourcePdfPageCount > 0) sourcePdfPageCount
                                                        else PdfToolkit.readPageCount(context, ws.workingFile)
                                                    require(total > 0) { loc(isEn, "PDF не содержит страниц", "PDF has no pages") }
                                                    val indices = PdfToolkit.parsePageRanges(pageRangeSpec, total)
                                                    require(indices.isNotEmpty()) {
                                                        loc(isEn, "Некорректный диапазон (1–$total)", "Invalid range (1–$total)")
                                                    }
                                                    val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                                                    val outFile = FileSafetyUtils.safeChildFile(
                                                        outDir,
                                                        "${base}_extracted.pdf",
                                                        "extracted.pdf"
                                                    )
                                                    val count = PdfToolkit.extractPdfPages(
                                                        context = context,
                                                        inputFile = ws.workingFile,
                                                        outputFile = outFile,
                                                        pageIndicesZeroBased = indices
                                                    )
                                                    singlePdfResult = outFile to loc(
                                                        isEn,
                                                        "Извлечено страниц: $count",
                                                        "Extracted $count pages"
                                                    )
                                                }
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage
                                                    ?: loc(isEn, "Ошибка разделения PDF", "Failed to split PDF")
                                            }
                                        } finally {
                                            tempWsHash?.let { hash ->
                                                container.applicationScope.launch {
                                                    container.workspaceManager.cleanWorkspace(hash)
                                                }
                                            }
                                            isBusy = false
                                            busyLabel = null
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    if (splitEveryPage) loc("Разбить по страницам", "Split all pages")
                                    else loc("Извлечь страницы", "Extract pages")
                                )
                            }
                        }
                    }
                } else {
                    item(key = "split_search") {
                        ToolkitSearchBar(
                            query = searchQuery,
                            placeholder = loc("Поиск PDF...", "Search PDFs..."),
                            corner = chipCorner,
                            onQueryChange = { searchQuery = it }
                        )
                    }
                    item(key = "split_saf") {
                        Button(
                            onClick = { pickSinglePdfLauncher.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(chipCorner),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(loc("Выбрать с устройства", "Pick from device"))
                        }
                    }
                    if (pdfCandidates.isNotEmpty()) {
                        item(key = "split_hdr") {
                            Text(
                                text = "PDF (${pdfCandidates.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        adaptiveGroupedItems(
                            items = pdfCandidates,
                            config = config,
                            key = { _, item -> "sp_${item.id}" }
                        ) { item, _ ->
                            DocumentRowContent(
                                item = item,
                                onClick = { selectSourcePdf(item) },
                                onToggleFavorite = { scope.launch { container.fileRepository.toggleFavorite(item) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolkitSearchBar(
    query: String,
    placeholder: String,
    corner: Dp,
    onQueryChange: (String) -> Unit
) {
    SurfaceGlassContainer(
        shape = RoundedCornerShape(corner),
        lightweight = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = loc("Очистить", "Clear"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolkitOptionChip(
    label: String,
    selected: Boolean,
    corner: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ReorderableQueueRow(
    index: Int,
    total: Int,
    title: String,
    badge: String,
    badgeColor: Color,
    corner: Dp,
    enabled: Boolean = true,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    SurfaceGlassContainer(
        shape = RoundedCornerShape(corner),
        lightweight = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onMoveUp,
                enabled = enabled && index > 0,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = loc("Выше", "Move up"), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onMoveDown,
                enabled = enabled && index < total - 1,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = loc("Ниже", "Move down"), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = loc("Убрать", "Remove"),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
