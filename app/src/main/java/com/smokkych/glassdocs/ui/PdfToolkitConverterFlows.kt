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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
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
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveSectionCard
import com.smokkych.glassdocs.core.ui.AdaptiveTextField
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.LocalThemeConfig
import com.smokkych.glassdocs.core.ui.SurfaceGlassContainer
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveGroupedItems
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
    val sourceBadge: String,
    val targetBadge: String,
    val subtitle: String,
    val sourceColor: Color,
    val targetColor: Color
) {
    IMAGES_TO_PDF(
        id = "img_to_pdf",
        title = "Фото в PDF",
        sourceBadge = "IMG",
        targetBadge = "PDF",
        subtitle = "JPG, PNG, WebP → PDF",
        sourceColor = Color(0xFF8B5CF6),
        targetColor = Color(0xFFDC2626)
    ),
    PDF_TO_IMAGES(
        id = "pdf_to_img",
        title = "PDF в фото",
        sourceBadge = "PDF",
        targetBadge = "IMG",
        subtitle = "Страницы в PNG / JPG",
        sourceColor = Color(0xFFDC2626),
        targetColor = Color(0xFF8B5CF6)
    ),
    MERGE_PDF(
        id = "merge_pdf",
        title = "Склейка PDF",
        sourceBadge = "PDF+",
        targetBadge = "PDF",
        subtitle = "Объединить 2+ файла",
        sourceColor = Color(0xFFEA580C),
        targetColor = Color(0xFFDC2626)
    ),
    SPLIT_PDF(
        id = "split_pdf",
        title = "Расклейка PDF",
        sourceBadge = "PDF",
        targetBadge = "1,2…",
        subtitle = "Извлечь или разбить",
        sourceColor = Color(0xFFDC2626),
        targetColor = Color(0xFF0EA5E9)
    )
}

@Composable
internal fun PdfToolkitPresetCard(
    tool: PdfToolkitTool,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                text = tool.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tool.subtitle,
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
    val scope = rememberCoroutineScope()
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()

    val modalHost = LocalModalHost.current
    BackHandler(enabled = modalHost?.isShowing != true, onBack = onBack)

    val sectionGap = config.uiDensity.listSpacingDp.dp
    val cardCorner = adaptiveCornerDp(config)
    val chipCorner = adaptiveChipCornerDp(config)

    var searchQuery by remember(tool) { mutableStateOf("") }
    var isBusy by remember(tool) { mutableStateOf(false) }
    var busyLabel by remember(tool) { mutableStateOf<String?>(null) }
    var errorMsg by remember(tool) { mutableStateOf<String?>(null) }
    var statusMsg by remember(tool) { mutableStateOf<String?>(null) }

    // Single PDF result (for Images->PDF, Merge PDF, Split-Extract PDF)
    var singlePdfResult by remember(tool) { mutableStateOf<Pair<File, String>?>(null) }
    // Multi-image result (for PDF->Images)
    var exportedImages by remember(tool) { mutableStateOf<List<File>>(emptyList()) }
    var exportedImgAlbum by remember(tool) { mutableStateOf("PDF") }
    // Multi-PDF result (for Split by 1 page)
    var splitPdfFiles by remember(tool) { mutableStateOf<List<File>>(emptyList()) }

    // Tool-specific inputs
    val selectedImages = remember(tool) { mutableStateListOf<Pair<Uri, String>>() }
    var fitToA4 by remember(tool) { mutableStateOf(false) }

    var nextMergeUid by remember(tool) { mutableLongStateOf(1L) }
    val mergeQueue = remember(tool) { mutableStateListOf<Pair<Long, DocumentItem>>() }

    var selectedSourcePdf by remember(tool) { mutableStateOf<DocumentItem?>(null) }
    var sourcePdfPageCount by remember(tool) { mutableIntStateOf(0) }
    var sourcePdfLoadFailed by remember(tool) { mutableStateOf(false) }
    var imgFormat by remember(tool) { mutableStateOf(PdfImageExportFormat.PNG) }
    var highQualityImg by remember(tool) { mutableStateOf(false) }
    var pageRangeSpec by remember(tool) { mutableStateOf("") }
    var splitEveryPage by remember(tool) { mutableStateOf(false) }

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
                    errorMsg = "PDF не содержит страниц"
                }
            }.onFailure { err ->
                sourcePdfLoadFailed = true
                val msg = err.localizedMessage.orEmpty()
                errorMsg = if (msg.contains("password", ignoreCase = true) || msg.contains("decrypt", ignoreCase = true)) {
                    "Этот PDF защищён паролем — обработка зашифрованных PDF в инструменте не поддерживается"
                } else {
                    msg.ifBlank { "Не удалось прочитать PDF-файл" }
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
        val map = linkedMapOf<String, DocumentItem>()
        recents.forEach { if (it.format == DocumentFormat.PDF) map[it.id] = it }
        scanned.forEach { if (it.format == DocumentFormat.PDF && !map.containsKey(it.id)) map[it.id] = it }
        val q = searchQuery.trim()
        if (q.isEmpty()) map.values.toList()
        else map.values.filter { it.displayName.contains(q, ignoreCase = true) }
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
                        } ?: error("Не удалось открыть файл для записи")
                    }
                    val resolved = container.fileRepository.resolveDocumentFromUri(targetUri, persistPermission = true)
                    container.fileRepository.recordOpened(resolved)
                    statusMsg = "Сохранено: ${resolved.displayName}"
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Не удалось сохранить PDF"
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
                busyLabel = "Сохранение ${splitPdfFiles.size} файлов..."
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
                            errorMsg = "Не удалось сохранить ни одного файла в выбранную папку"
                        } else {
                            statusMsg = "Сохранено $savedCount из ${splitPdfFiles.size} PDF-файлов в выбранную папку"
                        }
                    }.onFailure { err ->
                        errorMsg = err.localizedMessage ?: "Не удалось сохранить файлы в папку"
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
                    errorMsg = err.localizedMessage ?: "Не удалось добавить изображения"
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
                        errorMsg = "Среди выбранных файлов нет PDF"
                    } else {
                        errorMsg = null
                        singlePdfResult = null
                    }
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Не удалось открыть выбранные PDF"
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
                    selectedSourcePdf = doc
                    errorMsg = null
                    statusMsg = null
                    singlePdfResult = null
                    exportedImages = emptyList()
                    splitPdfFiles = emptyList()
                    pageRangeSpec = ""
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Не удалось открыть выбранный PDF"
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
                            contentDescription = "Назад",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tool.subtitle,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp)
                            Text(
                                text = busyLabel ?: "Обработка...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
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
                                    text = "$summary • ${formatSize(file.length())}",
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
                                    Text("Сохранить", fontSize = 13.sp)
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
                                            originLabel = "PDF-инструмент"
                                        )
                                        onOpenDocument(doc)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(chipCorner)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Открыть", fontSize = 13.sp)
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
                                    text = "Готово изображений: ${exportedImages.size} (${imgFormat.label})",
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
                                        busyLabel = "Сохранение в Галерею..."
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
                                                    errorMsg = "Не удалось сохранить изображения в Галерею"
                                                } else {
                                                    statusMsg = "Сохранено в Галерею: $count шт. (Pictures/GlassDocs/$exportedImgAlbum)"
                                                }
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Не удалось сохранить в Галерею"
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
                                Text("Сохранить все в Галерею (${exportedImages.size})")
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
                                text = "Разбито на ${splitPdfFiles.size} отдельных PDF",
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
                                Text("Сохранить все в папку (SAF)")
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
                                label = "Без полей (по фото)",
                                selected = !fitToA4,
                                corner = chipCorner,
                                onClick = { fitToA4 = false }
                            )
                            ToolkitOptionChip(
                                label = "Лист A4",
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
                                Text(if (selectedImages.isEmpty()) "Выбрать фото" else "+ Ещё фото")
                            }
                            if (selectedImages.isNotEmpty()) {
                                Button(
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(chipCorner),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            busyLabel = "Сборка PDF из ${selectedImages.size} фото..."
                                            errorMsg = null
                                            statusMsg = null
                                            singlePdfResult = null
                                            try {
                                                suspendRunCatching {
                                                    val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                                                    val outFile = File(outDir, "images_${System.currentTimeMillis() % 100000}.pdf")
                                                    val pages = PdfToolkit.imagesToPdf(
                                                        context = context,
                                                        imageUris = selectedImages.map { it.first },
                                                        outputFile = outFile,
                                                        fitToA4 = fitToA4
                                                    )
                                                    singlePdfResult = outFile to "Создан PDF ($pages стр.)"
                                                }.onFailure { err ->
                                                    errorMsg = err.localizedMessage ?: "Ошибка создания PDF"
                                                }
                                            } finally {
                                                isBusy = false
                                                busyLabel = null
                                            }
                                        }
                                    }
                                ) {
                                    Text("Создать PDF (${selectedImages.size})")
                                }
                            }
                        }
                    }
                }

                if (selectedImages.isEmpty()) {
                    item(key = "img_empty") {
                        AdaptiveSectionCard {
                            Text(
                                text = "Выберите одно или несколько изображений (JPG, PNG, WebP). Можно поменять их порядок стрелками ↑ / ↓ перед сборкой в PDF.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    item(key = "img_list_label") {
                        Text(
                            text = "Порядок страниц (${selectedImages.size})",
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
                            onMoveUp = {
                                if (idx > 0) {
                                    val moved = selectedImages.removeAt(idx)
                                    selectedImages.add(idx - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (idx < selectedImages.lastIndex) {
                                    val moved = selectedImages.removeAt(idx)
                                    selectedImages.add(idx + 1, moved)
                                }
                            },
                            onRemove = { selectedImages.removeAt(idx) }
                        )
                    }
                }
            }

            PdfToolkitTool.MERGE_PDF -> {
                item(key = "merge_queue_card") {
                    AdaptiveSectionCard {
                        Text(
                            text = if (mergeQueue.isEmpty()) {
                                "Выберите минимум 2 PDF-файла из списка ниже или через кнопку SAF."
                            } else {
                                "Выбрано для склейки: ${mergeQueue.size}"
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
                                Text("Из файлов (SAF)", maxLines = 1)
                            }
                            Button(
                                enabled = mergeQueue.size >= 2 && !isBusy,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        busyLabel = "Склейка ${mergeQueue.size} PDF..."
                                        errorMsg = null
                                        statusMsg = null
                                        singlePdfResult = null
                                        val tempHashes = mutableListOf<String>()
                                        try {
                                            suspendRunCatching {
                                                val localFiles = mergeQueue.map { (_, doc) ->
                                                    val ws = container.workspaceManager.openEphemeralWorkspace(doc)
                                                    tempHashes.add(ws.docHash)
                                                    ws.workingFile
                                                }
                                                val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                                                val firstBase = FileSafetyUtils.sanitizeBaseName(
                                                    mergeQueue.first().second.displayName,
                                                    "merged"
                                                )
                                                val outFile = FileSafetyUtils.safeChildFile(
                                                    outDir,
                                                    "${firstBase}_merged.pdf",
                                                    "merged.pdf"
                                                )
                                                val totalPages = PdfToolkit.mergePdfs(context, localFiles, outFile)
                                                singlePdfResult = outFile to "Склеено: ${mergeQueue.size} файла ($totalPages стр.)"
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Ошибка склейки PDF"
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
                                Text("Склеить (${mergeQueue.size})", maxLines = 1)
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
                            onMoveUp = {
                                if (idx > 0) {
                                    val moved = mergeQueue.removeAt(idx)
                                    mergeQueue.add(idx - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (idx < mergeQueue.lastIndex) {
                                    val moved = mergeQueue.removeAt(idx)
                                    mergeQueue.add(idx + 1, moved)
                                }
                            },
                            onRemove = { mergeQueue.removeAt(idx) }
                        )
                    }
                }

                item(key = "merge_search") {
                    ToolkitSearchBar(
                        query = searchQuery,
                        placeholder = "Поиск PDF-файлов для добавления...",
                        corner = chipCorner,
                        onQueryChange = { searchQuery = it }
                    )
                }

                if (pdfCandidates.isNotEmpty()) {
                    item(key = "merge_cand_hdr") {
                        Text(
                            text = "Нажмите на PDF, чтобы добавить в очередь (${pdfCandidates.size})",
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
                            folderBadge = if (inQueueIdx >= 0) "В очереди #${inQueueIdx + 1}" else null,
                            onClick = { mergeQueue.add(nextMergeUid++ to item) },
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
                                            text = "Всего страниц: $sourcePdfPageCount",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    selectedSourcePdf = null
                                    exportedImages = emptyList()
                                    statusMsg = null
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Сменить файл")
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
                                    label = "250 DPI (чётче)",
                                    selected = highQualityImg,
                                    corner = chipCorner,
                                    onClick = { highQualityImg = true }
                                )
                            }

                            AdaptiveTextField(
                                value = pageRangeSpec,
                                onValueChange = { pageRangeSpec = it },
                                placeholder = "Страницы: пусто = все, или 1-3, 5"
                            )

                            Button(
                                enabled = !isBusy && !sourcePdfLoadFailed && sourcePdfPageCount > 0,
                                shape = RoundedCornerShape(chipCorner),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        busyLabel = "Рендер страниц PDF в ${imgFormat.label}..."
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
                                                require(total > 0) { "PDF не содержит страниц" }
                                                val indices: List<Int>? = if (pageRangeSpec.isBlank()) {
                                                    null
                                                } else {
                                                    PdfToolkit.parsePageRanges(pageRangeSpec, total).also { parsed ->
                                                        require(parsed.isNotEmpty()) {
                                                            "Некорректный диапазон страниц (доступно 1–$total)"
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
                                                errorMsg = err.localizedMessage ?: "Ошибка экспорта страниц"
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
                                Text("Конвертировать в ${imgFormat.label}")
                            }
                        }
                    }
                } else {
                    item(key = "p2i_search") {
                        ToolkitSearchBar(
                            query = searchQuery,
                            placeholder = "Поиск PDF-файла...",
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
                            Text("Выбрать PDF с устройства (SAF)")
                        }
                    }
                    if (pdfCandidates.isNotEmpty()) {
                        item(key = "p2i_hdr") {
                            Text(
                                text = "Недавние и найденные PDF (${pdfCandidates.size})",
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
                                onClick = { selectedSourcePdf = item },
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
                                            text = "Всего страниц: $sourcePdfPageCount",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    selectedSourcePdf = null
                                    singlePdfResult = null
                                    splitPdfFiles = emptyList()
                                    statusMsg = null
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Сменить файл")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ToolkitOptionChip(
                                    label = "Извлечь диапазон",
                                    selected = !splitEveryPage,
                                    corner = chipCorner,
                                    onClick = { splitEveryPage = false }
                                )
                                ToolkitOptionChip(
                                    label = "По 1 странице",
                                    selected = splitEveryPage,
                                    corner = chipCorner,
                                    onClick = { splitEveryPage = true }
                                )
                            }

                            if (!splitEveryPage) {
                                AdaptiveTextField(
                                    value = pageRangeSpec,
                                    onValueChange = { pageRangeSpec = it },
                                    placeholder = "Например: 1-3, 5 (из ${sourcePdfPageCount.coerceAtLeast(1)})"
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
                                            label = "Нечётные",
                                            selected = false,
                                            corner = chipCorner,
                                            onClick = {
                                                pageRangeSpec = (1..sourcePdfPageCount step 2).joinToString(", ")
                                            }
                                        )
                                        ToolkitOptionChip(
                                            label = "Чётные",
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
                                        busyLabel = if (splitEveryPage) "Разбивка по страницам..." else "Извлечение страниц..."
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
                                                    require(total > 0) { "PDF не содержит страниц" }
                                                    val indices = PdfToolkit.parsePageRanges(pageRangeSpec, total)
                                                    require(indices.isNotEmpty()) {
                                                        "Некорректный диапазон страниц (доступно 1–$total)"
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
                                                    singlePdfResult = outFile to "Извлечено страниц: $count"
                                                }
                                            }.onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Ошибка расклейки PDF"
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
                                Text(if (splitEveryPage) "Разбить на отдельные PDF" else "Извлечь выбранные страницы")
                            }
                        }
                    }
                } else {
                    item(key = "split_search") {
                        ToolkitSearchBar(
                            query = searchQuery,
                            placeholder = "Поиск PDF для расклейки...",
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
                            Text("Выбрать PDF с устройства (SAF)")
                        }
                    }
                    if (pdfCandidates.isNotEmpty()) {
                        item(key = "split_hdr") {
                            Text(
                                text = "Недавние и найденные PDF (${pdfCandidates.size})",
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
                                onClick = { selectedSourcePdf = item },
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
                        contentDescription = "Очистить",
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
                enabled = index > 0,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Выше", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onMoveDown,
                enabled = index < total - 1,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Ниже", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Убрать",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
