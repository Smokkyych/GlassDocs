package com.smokkych.glassdocs.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.core.net.toUri
import com.smokkych.glassdocs.AppContainer
import com.smokkych.glassdocs.core.files.DocumentCategory
import com.smokkych.glassdocs.core.files.DocumentFormat
import com.smokkych.glassdocs.core.files.DocumentItem
import com.smokkych.glassdocs.core.files.DocumentSource
import com.smokkych.glassdocs.core.files.FavoriteFolder
import com.smokkych.glassdocs.core.files.FileRepository
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import com.smokkych.glassdocs.core.files.PinnedFolder
import com.smokkych.glassdocs.core.files.mergeLibraryDocuments
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveDialog
import com.smokkych.glassdocs.core.ui.AdaptiveLinearProgressIndicator
import com.smokkych.glassdocs.core.ui.AdaptiveLoadingIndicator
import com.smokkych.glassdocs.core.ui.AdaptiveSectionCard
import com.smokkych.glassdocs.core.ui.AdaptiveTextField
import com.smokkych.glassdocs.core.ui.AppLocaleState
import com.smokkych.glassdocs.core.ui.LocalCustomFontManager
import com.smokkych.glassdocs.core.ui.LocalIsEnglish
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.LocalThemeConfig
import com.smokkych.glassdocs.core.ui.ScreenTitleHeader
import com.smokkych.glassdocs.core.ui.SurfaceGlassContainer
import com.smokkych.glassdocs.core.ui.adaptiveBadgeShape
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveGroupedItems
import com.smokkych.glassdocs.core.ui.adaptiveMorphingChipCornerDp
import com.smokkych.glassdocs.core.ui.loc
import com.smokkych.glassdocs.engine.office.ConversionGroup
import com.smokkych.glassdocs.engine.office.ConversionMatrix
import com.smokkych.glassdocs.engine.office.ConversionPreset
import com.smokkych.glassdocs.engine.office.LokConversionResult
import com.smokkych.glassdocs.engine.pdf.PdfToolkit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

private enum class LibrarySortMode(val labelRu: String, val labelEn: String) {
    DATE_DESC("Сначала новые", "Newest first"),
    NAME_ASC("По имени (А–Я)", "Name (A–Z)"),
    SIZE_DESC("Сначала крупные", "Largest first"),
    SIZE_ASC("Сначала небольшие", "Smallest first");

    fun label(en: Boolean): String = if (en) labelEn else labelRu
}

@Composable
fun FilesTabScreen(
    container: AppContainer,
    onOpenDocument: (DocumentItem) -> Unit,
    onPinFolderClick: () -> Unit,
    onRequestScannerAccess: () -> Unit,
    topExtraPadding: Dp = 0.dp,
    bottomExtraPadding: Dp = 112.dp,
    showHeaderAddButton: Boolean = false,
    onHeaderAddClick: () -> Unit = {}
) {
    val config = LocalThemeConfig.current
    val isEn = LocalIsEnglish.current
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()
    val pinnedFolders by container.fileRepository.pinnedFolders.collectAsState()
    val isScanning by container.fileRepository.isScanning.collectAsState()
    val hasScanner by container.allFilesAccess.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(DocumentCategory.ALL) }
    var sortMode by rememberSaveable { mutableStateOf(LibrarySortMode.DATE_DESC) }
    var showSortDialog by remember { mutableStateOf(false) }
    var activeSafFolder by remember { mutableStateOf<PinnedFolder?>(null) }
    var safFolderDocs by remember { mutableStateOf<List<DocumentItem>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(activeSafFolder, recents) {
        safFolderDocs = activeSafFolder?.let {
            container.fileRepository.listSafFolderDocuments(it.treeUri)
        } ?: emptyList()
    }

    val mergedDocs = remember(recents, scanned, activeSafFolder, safFolderDocs, query, selectedCategory, sortMode) {
        val base = if (activeSafFolder != null) {
            safFolderDocs
        } else {
            mergeLibraryDocuments(recents, scanned)
        }
        val filtered = base.filter { doc ->
            val catOk = selectedCategory == DocumentCategory.ALL || doc.format.category == selectedCategory
            val qOk = query.isBlank() || doc.displayName.contains(query, ignoreCase = true)
            catOk && qOk
        }
        when (sortMode) {
            LibrarySortMode.DATE_DESC -> filtered
            LibrarySortMode.NAME_ASC -> filtered.sortedBy { it.displayName.lowercase() }
            LibrarySortMode.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
            LibrarySortMode.SIZE_ASC -> filtered.sortedBy { it.sizeBytes }
        }
    }

    val chipShape = RoundedCornerShape(adaptiveChipCornerDp(config))
    val sectionGap = config.uiDensity.listSpacingDp.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp + topExtraPadding,
            bottom = bottomExtraPadding
        )
    ) {
        // Editorial Screen Header
        item(key = "files_header") {
            ScreenTitleHeader(
                title = loc("Документы", "Documents"),
                subtitle = if (mergedDocs.isEmpty()) null else loc("${mergedDocs.size} файлов", "${mergedDocs.size} files"),
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sortActive = sortMode != LibrarySortMode.DATE_DESC
                        SurfaceGlassContainer(
                            shape = chipShape,
                            lightweight = true,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showSortDialog = true }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (sortActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = loc("Сортировка", "Sort"),
                                    tint = if (sortActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        if (hasScanner) {
                            SurfaceGlassContainer(
                                shape = chipShape,
                                lightweight = true,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(enabled = !isScanning) {
                                        scope.launch { container.fileRepository.scanDeviceDocuments() }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isScanning) {
                                        AdaptiveLoadingIndicator(size = 18.dp, strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = loc("Обновить", "Refresh"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                    .clickable { onRequestScannerAccess() }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = loc("Доступ", "Access"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (showHeaderAddButton) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(chipShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable(onClick = onHeaderAddClick),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = loc("Добавить", "Add"),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            )
            Spacer(Modifier.height(sectionGap))
        }

        // Clean Adaptive Search Field
        item(key = "files_search") {
            SurfaceGlassContainer(
                modifier = Modifier.fillMaxWidth(),
                shape = chipShape,
                lightweight = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = config.uiDensity.rowVerticalDp.dp),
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
                                text = loc("Поиск документов…", "Search documents…"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val fontManager = LocalCustomFontManager.current
                        val fontVersion = fontManager?.fontLoadVersion?.collectAsState()?.value ?: 0
                        val appFont = remember(config.appFont, config.appCustomFontFile, fontManager, fontVersion) {
                            fontManager?.resolve(config.appFont, config.appCustomFontFile)
                                ?: config.appFont.toFontFamily()
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = appFont,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = (15f * config.appFontScale).sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(sectionGap))
        }

        // Format Category Filter Chips (+ compact Pin Folder chip when no folders are pinned yet)
        item(key = "files_filters") {
            val categories = remember(isEn) {
                listOf(
                    DocumentCategory.ALL to loc(isEn, "Все", "All"),
                    DocumentCategory.WORD to "Word",
                    DocumentCategory.EXCEL to "Excel",
                    DocumentCategory.PPT to "PPT",
                    DocumentCategory.PDF to "PDF",
                    DocumentCategory.TEXT to loc(isEn, "Текст", "Text")
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.first.name }) { (cat, label) ->
                    val selected = selectedCategory == cat
                    val morphShape = RoundedCornerShape(adaptiveMorphingChipCornerDp(config, selected))
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .clip(morphShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        SurfaceGlassContainer(
                            shape = morphShape,
                            lightweight = true,
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                if (pinnedFolders.isEmpty()) {
                    item(key = "pin_folder_inline_chip") {
                        SurfaceGlassContainer(
                            shape = chipShape,
                            lightweight = true,
                            modifier = Modifier.clickable { onPinFolderClick() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = loc("+ Папка", "+ Folder"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(sectionGap))
        }

        // Compact Pinned Folders Strip (shown only once at least one folder is pinned)
        if (pinnedFolders.isNotEmpty()) {
            item(key = "files_pinned_folders") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pinnedFolders, key = { it.treeUri }) { folder ->
                        val isSelected = activeSafFolder?.treeUri == folder.treeUri
                        val folderShape = RoundedCornerShape(adaptiveMorphingChipCornerDp(config, isSelected))
                        Row(
                            modifier = Modifier
                                .clip(folderShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable {
                                    activeSafFolder = if (isSelected) null else folder
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = folder.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = loc("Открепить папку", "Unpin folder"),
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                },
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable {
                                        if (isSelected) activeSafFolder = null
                                        scope.launch {
                                            container.fileRepository.unpinSafFolder(folder.treeUri)
                                        }
                                    }
                            )
                        }
                    }
                    item(key = "pin_folder_add_more") {
                        SurfaceGlassContainer(
                            shape = chipShape,
                            lightweight = true,
                            modifier = Modifier.clickable { onPinFolderClick() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = loc("Закрепить папку", "Pin folder"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = loc("+ Папка", "+ Folder"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(sectionGap))
            }
        }

        // Section Header (shown only when viewing a pinned folder or non-default sort)
        if (activeSafFolder != null || sortMode != LibrarySortMode.DATE_DESC) {
            item(key = "files_list_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeSafFolder?.displayName ?: loc("Файлы", "Files"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sortMode != LibrarySortMode.DATE_DESC) {
                        Text(
                            text = sortMode.label(isEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSortDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (mergedDocs.isEmpty()) {
            item(key = "files_empty") {
                AdaptiveSectionCard {
                    Text(
                        text = loc(
                            "Документов пока нет. Нажмите +, чтобы открыть или создать файл.",
                            "No documents yet. Tap + to open or create a file."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            adaptiveGroupedItems(
                items = mergedDocs,
                config = config,
                key = { _, doc -> doc.id }
            ) { doc, _ ->
                DocumentRowContent(
                    item = doc,
                    onClick = { onOpenDocument(doc) },
                    onToggleFavorite = {
                        scope.launch { container.fileRepository.toggleFavorite(doc) }
                    }
                )
            }
        }
    }

    if (showSortDialog) {
        AdaptiveDialog(
            title = loc("Сортировка", "Sort by"),
            icon = Icons.AutoMirrored.Rounded.Sort,
            onDismissRequest = { showSortDialog = false },
            actions = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text(loc("Закрыть", "Close"))
                }
            }
        ) {
            LibrarySortMode.entries.forEach { mode ->
                val selected = sortMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable {
                            sortMode = mode
                            showSortDialog = false
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = mode.label(isEn),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private const val UNGROUPED_FOLDER_FILTER = "__ungrouped__"

@Composable
fun FavoritesTabScreen(
    container: AppContainer,
    onOpenDocument: (DocumentItem) -> Unit,
    topExtraPadding: Dp = 0.dp,
    bottomExtraPadding: Dp = 112.dp
) {
    val config = LocalThemeConfig.current
    val isEn = LocalIsEnglish.current
    val recents by container.fileRepository.recents.collectAsState()
    val favoriteFolders by container.fileRepository.favoriteFolders.collectAsState()
    val favorites = remember(recents) { recents.filter { it.isFavorite } }
    val folderNameById = remember(favoriteFolders) { favoriteFolders.associate { it.id to it.name } }
    val scope = rememberCoroutineScope()

    var selectedFolderFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<FavoriteFolder?>(null) }
    var deletingFolder by remember { mutableStateOf<FavoriteFolder?>(null) }
    var movingDoc by remember { mutableStateOf<DocumentItem?>(null) }

    // If selected folder was deleted, reset filter cleanly
    LaunchedEffect(favoriteFolders, selectedFolderFilter) {
        val sel = selectedFolderFilter
        if (sel != null && sel != UNGROUPED_FOLDER_FILTER && favoriteFolders.none { it.id == sel }) {
            selectedFolderFilter = null
        }
    }

    val filteredFavorites = remember(favorites, selectedFolderFilter) {
        when (val filter = selectedFolderFilter) {
            null -> favorites
            UNGROUPED_FOLDER_FILTER -> favorites.filter { it.favoriteFolderId == null }
            else -> favorites.filter { it.favoriteFolderId == filter }
        }
    }

    val activeFolderObj = remember(favoriteFolders, selectedFolderFilter) {
        favoriteFolders.firstOrNull { it.id == selectedFolderFilter }
    }
    val chipShape = RoundedCornerShape(adaptiveChipCornerDp(config))
    val sectionGap = config.uiDensity.listSpacingDp.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp + topExtraPadding,
            bottom = bottomExtraPadding
        )
    ) {
        item(key = "fav_header") {
            ScreenTitleHeader(
                title = loc("Избранное", "Favorites"),
                subtitle = if (favorites.isEmpty()) null else loc(isEn, "Файлов: ${favorites.size}", "${favorites.size} files"),
                trailing = {
                    SurfaceGlassContainer(
                        shape = chipShape,
                        lightweight = true,
                        modifier = Modifier.clickable { showCreateFolderDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CreateNewFolder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = loc("Папка", "Folder"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
            Spacer(Modifier.height(sectionGap))
        }

        // Favorite Folders Strip
        if (favoriteFolders.isNotEmpty() || favorites.isNotEmpty()) {
            item(key = "fav_folders_strip") {
                val ungroupedCount = remember(favorites) { favorites.count { it.favoriteFolderId == null } }
                val countsByFolder = remember(favorites) {
                    favorites.mapNotNull { it.favoriteFolderId }.groupingBy { it }.eachCount()
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "fav_all") {
                        FavoriteFolderChip(
                            label = loc(isEn, "Все (${favorites.size})", "All (${favorites.size})"),
                            selected = selectedFolderFilter == null,
                            shape = chipShape,
                            onClick = { selectedFolderFilter = null }
                        )
                    }
                    if (favoriteFolders.isNotEmpty()) {
                        item(key = "fav_ungrouped") {
                            FavoriteFolderChip(
                                label = loc(isEn, "Без папки ($ungroupedCount)", "Unfiled ($ungroupedCount)"),
                                selected = selectedFolderFilter == UNGROUPED_FOLDER_FILTER,
                                shape = chipShape,
                                onClick = { selectedFolderFilter = UNGROUPED_FOLDER_FILTER }
                            )
                        }
                    }
                    items(favoriteFolders, key = { it.id }) { folder ->
                        val count = countsByFolder[folder.id] ?: 0
                        FavoriteFolderChip(
                            label = "${folder.name} ($count)",
                            selected = selectedFolderFilter == folder.id,
                            shape = chipShape,
                            showFolderIcon = true,
                            onClick = {
                                selectedFolderFilter = if (selectedFolderFilter == folder.id) null else folder.id
                            }
                        )
                    }
                }
                Spacer(Modifier.height(sectionGap))
            }
        }

        // Active folder management bar (rename / delete)
        if (activeFolderObj != null) {
            item(key = "fav_folder_actions") {
                SurfaceGlassContainer(
                    shape = RoundedCornerShape(adaptiveCornerDp(config)),
                    lightweight = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = activeFolderObj.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { renamingFolder = activeFolderObj },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = loc("Переименовать", "Rename"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { deletingFolder = activeFolderObj },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = loc("Удалить папку", "Delete folder"),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(sectionGap))
            }
        }

        if (filteredFavorites.isEmpty()) {
            item(key = "fav_empty") {
                AdaptiveSectionCard {
                    Text(
                        text = if (favorites.isEmpty()) {
                            loc(
                                isEn,
                                "Добавьте важные документы звёздочкой, чтобы они были под рукой.",
                                "Star important documents to keep them close at hand."
                            )
                        } else {
                            loc(
                                isEn,
                                "В этой папке пока нет файлов.",
                                "No files in this folder yet."
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            adaptiveGroupedItems(
                items = filteredFavorites,
                config = config,
                key = { _, doc -> doc.id }
            ) { doc, _ ->
                DocumentRowContent(
                    item = doc,
                    folderBadge = if (selectedFolderFilter == null) doc.favoriteFolderId?.let { folderNameById[it] } else null,
                    onClick = { onOpenDocument(doc) },
                    onMoveToFolder = { movingDoc = doc },
                    onToggleFavorite = {
                        scope.launch { container.fileRepository.toggleFavorite(doc) }
                    }
                )
            }
        }
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        FolderNameDialog(
            title = loc("Новая папка", "New folder"),
            initialName = "",
            confirmLabel = loc("Создать", "Create"),
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name ->
                scope.launch {
                    val created = container.fileRepository.createFavoriteFolder(name)
                    if (created != null) selectedFolderFilter = created.id
                }
                showCreateFolderDialog = false
            }
        )
    }

    // Rename Folder Dialog
    val folderToRename = renamingFolder
    if (folderToRename != null) {
        FolderNameDialog(
            title = loc("Переименовать папку", "Rename folder"),
            initialName = folderToRename.name,
            confirmLabel = loc("Сохранить", "Save"),
            onDismiss = { renamingFolder = null },
            onConfirm = { newName ->
                scope.launch { container.fileRepository.renameFavoriteFolder(folderToRename.id, newName) }
                renamingFolder = null
            }
        )
    }

    // Delete Folder Confirmation Dialog
    val folderToDelete = deletingFolder
    if (folderToDelete != null) {
        AdaptiveDialog(
            title = loc("Удалить папку?", "Delete folder?"),
            subtitle = folderToDelete.name,
            icon = Icons.Rounded.DeleteOutline,
            onDismissRequest = { deletingFolder = null },
            actions = {
                TextButton(onClick = { deletingFolder = null }) {
                    Text(loc("Отмена", "Cancel"))
                }
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(adaptiveChipCornerDp(config)),
                    onClick = {
                        scope.launch { container.fileRepository.deleteFavoriteFolder(folderToDelete.id) }
                        if (selectedFolderFilter == folderToDelete.id) selectedFolderFilter = null
                        deletingFolder = null
                    }
                ) {
                    Text(loc("Удалить", "Delete"))
                }
            }
        ) {
            Text(
                text = loc(
                    isEn,
                    "Файлы не удаляются — они останутся в Избранном.",
                    "Files won't be deleted — they will stay in Favorites."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // Move Favorite Document to Folder Dialog
    val docToMove = movingDoc
    if (docToMove != null) {
        var inlineNewFolder by remember(docToMove.id) { mutableStateOf("") }
        AdaptiveDialog(
            title = loc("Папка для документа", "Folder for document"),
            subtitle = docToMove.displayName,
            icon = Icons.AutoMirrored.Rounded.DriveFileMove,
            onDismissRequest = { movingDoc = null },
            actions = {
                TextButton(onClick = { movingDoc = null }) {
                    Text(loc("Закрыть", "Close"))
                }
            }
        ) {
            MoveFolderOptionRow(
                label = loc("Без папки", "Unfiled"),
                selected = docToMove.favoriteFolderId == null,
                onClick = {
                    scope.launch { container.fileRepository.moveFavoriteToFolder(docToMove, null) }
                    movingDoc = null
                }
            )
            favoriteFolders.forEach { folder ->
                MoveFolderOptionRow(
                    label = folder.name,
                    selected = docToMove.favoriteFolderId == folder.id,
                    onClick = {
                        scope.launch { container.fileRepository.moveFavoriteToFolder(docToMove, folder.id) }
                        movingDoc = null
                    }
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdaptiveTextField(
                    value = inlineNewFolder,
                    onValueChange = { inlineNewFolder = it },
                    placeholder = loc("Новая папка...", "New folder..."),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = inlineNewFolder.isNotBlank(),
                    shape = RoundedCornerShape(adaptiveChipCornerDp(config)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = {
                        val targetName = inlineNewFolder.trim()
                        scope.launch {
                            val created = container.fileRepository.createFavoriteFolder(targetName)
                            if (created != null) {
                                container.fileRepository.moveFavoriteToFolder(docToMove, created.id)
                            }
                        }
                        movingDoc = null
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FavoriteFolderChip(
    label: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    showFolderIcon: Boolean = false,
    onClick: () -> Unit
) {
    val config = LocalThemeConfig.current
    val resolvedShape = RoundedCornerShape(adaptiveMorphingChipCornerDp(config, selected))
    if (selected) {
        Row(
            modifier = Modifier
                .clip(resolvedShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showFolderIcon) {
                Icon(
                    Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1
            )
        }
    } else {
        SurfaceGlassContainer(
            shape = resolvedShape,
            lightweight = true,
            modifier = Modifier.clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showFolderIcon) {
                    Icon(
                        Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MoveFolderOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FolderNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val config = LocalThemeConfig.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    AdaptiveDialog(
        title = title,
        icon = Icons.Rounded.CreateNewFolder,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text(loc("Отмена", "Cancel"))
            }
            Button(
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(adaptiveChipCornerDp(config)),
                onClick = { onConfirm(name.trim()) }
            ) {
                Text(confirmLabel)
            }
        }
    ) {
        AdaptiveTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = loc("Учёба, Работа, Чеки...", "Study, Work, Receipts...")
        )
    }
}

@Composable
fun ConverterTabScreen(
    container: AppContainer,
    onOpenDocument: (DocumentItem) -> Unit = {},
    pendingPdfToolId: String? = null,
    onConsumePendingPdfTool: () -> Unit = {},
    topExtraPadding: Dp = 0.dp,
    bottomExtraPadding: Dp = 112.dp
) {
    val context = LocalContext.current
    val config = LocalThemeConfig.current
    val isEn = LocalIsEnglish.current
    val scope = rememberCoroutineScope()
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()

    var lokInstalled by remember { mutableStateOf<Boolean?>(null) }
    var activePresetId by rememberSaveable { mutableStateOf<String?>(null) }
    var activePdfToolId by rememberSaveable { mutableStateOf<String?>(null) }
    val activePreset = remember(activePresetId) {
        activePresetId?.let { id -> ConversionMatrix.presets.firstOrNull { it.id == id } }
    }
    val activePdfTool = remember(activePdfToolId) {
        activePdfToolId?.let { id -> PdfToolkitTool.entries.firstOrNull { it.id == id } }
    }

    LaunchedEffect(pendingPdfToolId) {
        if (pendingPdfToolId != null) {
            val matched = PdfToolkitTool.entries.firstOrNull { it.id == pendingPdfToolId }
            if (matched != null) {
                activePresetId = null
                activePdfToolId = matched.id
            }
            onConsumePendingPdfTool()
        }
    }
    val modalHost = LocalModalHost.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var isConverting by remember { mutableStateOf(false) }
    var convertingLabel by remember { mutableStateOf<String?>(null) }
    var conversionError by remember { mutableStateOf<String?>(null) }
    var convertedResultPath by rememberSaveable { mutableStateOf<String?>(null) }
    var convertedResultFormatName by rememberSaveable { mutableStateOf<String?>(null) }
    val convertedResult: Pair<File, DocumentFormat>? = remember(convertedResultPath, convertedResultFormatName) {
        val path = convertedResultPath ?: return@remember null
        val fmtName = convertedResultFormatName ?: return@remember null
        val file = File(path).takeIf { it.exists() } ?: return@remember null
        val fmt = runCatching { DocumentFormat.valueOf(fmtName) }.getOrNull() ?: return@remember null
        file to fmt
    }
    fun setConvertedResult(pair: Pair<File, DocumentFormat>?) {
        convertedResultPath = pair?.first?.absolutePath
        convertedResultFormatName = pair?.second?.name
    }
    var conversionJob by remember { mutableStateOf<Job?>(null) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var pendingPasswordSource by remember { mutableStateOf<Pair<DocumentItem, DocumentFormat>?>(null) }
    var wrongPassword by remember { mutableStateOf(false) }

    BackHandler(enabled = activePreset != null && activePdfTool == null && modalHost?.isShowing != true) {
        conversionJob?.cancel()
        conversionJob = null
        isConverting = false
        convertingLabel = null
        activePresetId = null
        searchQuery = ""
        conversionError = null
        savedMessage = null
        setConvertedResult(null)
    }

    val saveConvertedMime = convertedResult?.second?.mimeType ?: "*/*"
    val saveConvertedContract = remember(saveConvertedMime) { PersistableCreateDocument(saveConvertedMime) }
    val saveConvertedLauncher = rememberLauncherForActivityResult(
        contract = saveConvertedContract
    ) { targetUri: Uri? ->
        val res = convertedResult ?: return@rememberLauncherForActivityResult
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
                    savedMessage = loc(isEn, "Сохранено: ${resolved.displayName}", "Saved: ${resolved.displayName}")
                }.onFailure { err ->
                    conversionError = err.localizedMessage
                        ?: loc(isEn, "Не удалось сохранить результат", "Failed to save result")
                }
            }
        }
    }

    val runConversion: (DocumentItem, DocumentFormat, String?) -> Unit = { source, targetFmt, pwd ->
        if (!isConverting) {
            conversionJob?.cancel()
            var thisJob: Job? = null
            thisJob = scope.launch {
                isConverting = true
                convertingLabel = "${source.displayName} → ${targetFmt.extension.uppercase()}"
                conversionError = null
                savedMessage = null
                setConvertedResult(null)
                var tempWsHash: String? = null
                try {
                    suspendRunCatching {
                        val ws = container.workspaceManager.openEphemeralWorkspace(source)
                        tempWsHash = ws.docHash
                        val baseName = FileSafetyUtils.sanitizeBaseName(source.displayName, "converted")
                        val outDir = File(context.cacheDir, "converted").apply { mkdirs() }
                        val outFile = FileSafetyUtils.safeChildFile(
                            outDir,
                            "$baseName.${targetFmt.extension}",
                            "converted.${targetFmt.extension}"
                        )
                        if (source.format == DocumentFormat.PDF && targetFmt == DocumentFormat.DOCX) {
                            try {
                                PdfToolkit.pdfToDocx(context, ws.workingFile, outFile, pwd)
                                pendingPasswordSource = null
                                wrongPassword = false
                                setConvertedResult(outFile to targetFmt)
                            } catch (_: SecurityException) {
                                pendingPasswordSource = source to targetFmt
                                wrongPassword = !pwd.isNullOrEmpty()
                            }
                        } else {
                            when (val res = container.lokClient.convertDocument(ws.workingFile, outFile, targetFmt.extension, pwd)) {
                                is LokConversionResult.Success -> {
                                    pendingPasswordSource = null
                                    wrongPassword = false
                                    setConvertedResult(res.outputFile to targetFmt)
                                }
                                is LokConversionResult.PasswordRequired -> {
                                    pendingPasswordSource = source to targetFmt
                                    wrongPassword = res.wrongPassword
                                }
                                is LokConversionResult.Error -> {
                                    pendingPasswordSource = null
                                    conversionError = res.message
                                }
                            }
                        }
                    }.onFailure { err ->
                        conversionError = err.localizedMessage
                            ?: loc(isEn, "Ошибка конвертации", "Conversion error")
                    }
                } finally {
                    tempWsHash?.let { hash ->
                        container.applicationScope.launch {
                            container.workspaceManager.cleanWorkspace(hash)
                        }
                    }
                    if (conversionJob === thisJob) {
                        conversionJob = null
                        isConverting = false
                        convertingLabel = null
                    }
                }
            }
            conversionJob = thisJob
        }
    }

    val pickForPresetContract = remember { PersistableOpenDocument() }
    val pickForPresetLauncher = rememberLauncherForActivityResult(
        contract = pickForPresetContract
    ) { uri: Uri? ->
        val preset = activePreset ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                }.onSuccess { doc ->
                    if (doc.format !in preset.sourceFormats) {
                        conversionError = loc(
                            isEn,
                            "Неподходящий формат файла (${doc.badgeLabel()}). Требуется: ${preset.acceptedSubtitle}",
                            "Unsupported file format (${doc.badgeLabel()}). Expected: ${preset.acceptedSubtitle}"
                        )
                    } else {
                        runConversion(doc, preset.targetFormat, null)
                    }
                }.onFailure { err ->
                    conversionError = err.localizedMessage
                        ?: loc(isEn, "Не удалось открыть выбранный файл", "Failed to open selected file")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        lokInstalled = container.lokClient.isNativeEngineInstalled()
    }

    val preset = activePreset
    val compatibleFiles = remember(preset, recents, scanned, searchQuery) {
        if (preset == null) {
            emptyList()
        } else {
            val merged = mergeLibraryDocuments(recents, scanned)
                .filter { it.format in preset.sourceFormats }
            val q = searchQuery.trim()
            if (q.isEmpty()) merged
            else merged.filter { it.displayName.contains(q, ignoreCase = true) }
        }
    }

    val sectionGap = config.uiDensity.listSpacingDp.dp
    val cardCorner = adaptiveCornerDp(config)
    val chipCorner = adaptiveChipCornerDp(config)

    Box(modifier = Modifier.fillMaxSize()) {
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
        if (preset == null) {
            // STEP 1: Choose conversion direction ("from -> to")
            item(key = "conv_header") {
                ScreenTitleHeader(
                    title = loc("Конвертер", "Convert")
                )
            }

            if (lokInstalled == false) {
                item(key = "conv_engine_err") {
                    SurfaceGlassContainer(
                        shape = RoundedCornerShape(cardCorner),
                        lightweight = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loc("Модуль конвертации недоступен", "Conversion engine unavailable"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Images & PDF Toolkit (Images -> PDF, PDF -> Images, Merge PDF, Split PDF)
            item(key = "conv_group_pdf_toolkit") {
                Text(
                    text = loc("Изображения и PDF", "Images & PDF"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            val toolkitRows = PdfToolkitTool.entries.chunked(2)
            items(toolkitRows.size, key = { idx -> "conv_toolkit_row_$idx" }) { rowIdx ->
                val pair = toolkitRows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { toolItem ->
                        PdfToolkitPresetCard(
                            tool = toolItem,
                            cornerRadius = cardCorner,
                            onClick = { activePdfToolId = toolItem.id },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            ConversionGroup.entries.forEach { group ->
                val groupPresets = ConversionMatrix.presets.filter { it.group == group }
                item(key = "conv_group_${group.name}") {
                    Text(
                        text = group.title(isEn),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                val rows = groupPresets.chunked(2)
                items(rows.size, key = { idx -> "conv_row_${group.name}_$idx" }) { rowIdx ->
                    val pair = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { itemPreset ->
                            ConversionPresetCard(
                                preset = itemPreset,
                                enabled = lokInstalled != false || itemPreset.id == "pdf_to_docx",
                                cornerRadius = cardCorner,
                                onClick = {
                                    conversionJob?.cancel()
                                    conversionJob = null
                                    activePresetId = itemPreset.id
                                    searchQuery = ""
                                    conversionError = null
                                    savedMessage = null
                                    setConvertedResult(null)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            // STEP 2: Pick a compatible recent/scanned file with search OR pick manually
            item(key = "conv_step2_header") {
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
                            .clickable {
                                conversionJob?.cancel()
                                conversionJob = null
                                isConverting = false
                                convertingLabel = null
                                activePresetId = null
                                searchQuery = ""
                                conversionError = null
                                savedMessage = null
                                setConvertedResult(null)
                            }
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
                            text = preset.localizedTitle(isEn),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (preset.isLossy) {
                                loc(
                                    isEn,
                                    "${preset.acceptedSubtitle} • форматирование может упроститься",
                                    "${preset.acceptedSubtitle} • layout may simplify"
                                )
                            } else {
                                preset.acceptedSubtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Progress / Error / Converted Result Card
            if (isConverting || conversionError != null || convertedResult != null) {
                item(key = "conv_status_card") {
                    AdaptiveSectionCard {
                        if (isConverting) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdaptiveLoadingIndicator(size = 20.dp, strokeWidth = 2.2.dp)
                                    Text(
                                        text = loc(
                                            isEn,
                                            "Конвертация: ${convertingLabel.orEmpty()}...",
                                            "Converting: ${convertingLabel.orEmpty()}..."
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                AdaptiveLinearProgressIndicator()
                            }
                        }
                        conversionError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        convertedResult?.let { (file, fmt) ->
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
                                        text = loc(
                                            isEn,
                                            "Готово: ${file.name} (${formatSize(file.length(), false)})",
                                            "Done: ${file.name} (${formatSize(file.length(), true)})"
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { saveConvertedLauncher.launch(file.name) },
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
                                            val tempDoc = DocumentItem(
                                                id = FileRepository.hashSource(source.rawId),
                                                displayName = file.name,
                                                source = source,
                                                format = fmt,
                                                sizeBytes = file.length(),
                                                lastModifiedMs = file.lastModified(),
                                                originLabel = loc(isEn, "Конвертер", "Converter")
                                            )
                                            onOpenDocument(tempDoc)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(chipCorner)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(loc("Открыть", "Open"), fontSize = 13.sp)
                                    }
                                }
                                savedMessage?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search bar across compatible files
            item(key = "conv_search") {
                SurfaceGlassContainer(
                    shape = RoundedCornerShape(chipCorner),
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
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = loc(
                                        isEn,
                                        "Поиск (${preset.acceptedSubtitle})...",
                                        "Search (${preset.acceptedSubtitle})..."
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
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

            // Manual file picker button
            item(key = "conv_pick_saf") {
                Button(
                    onClick = {
                        val mimes = preset.sourceFormats.map { it.mimeType }.distinct().toTypedArray()
                        pickForPresetLauncher.launch(if (mimes.isNotEmpty()) mimes else arrayOf("*/*"))
                    },
                    enabled = (lokInstalled == true || preset.id == "pdf_to_docx") && !isConverting,
                    shape = RoundedCornerShape(chipCorner),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(loc("Выбрать с устройства", "Pick from device"))
                }
            }

            // Compatible recent & scanned files list
            if (compatibleFiles.isNotEmpty()) {
                item(key = "conv_files_header") {
                    Text(
                        text = loc(isEn, "Файлы (${compatibleFiles.size})", "Files (${compatibleFiles.size})"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            if (compatibleFiles.isEmpty()) {
                item(key = "conv_files_empty") {
                    AdaptiveSectionCard {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                loc(
                                    isEn,
                                    "По запросу «$searchQuery» файлов не найдено.",
                                    "No files match \"$searchQuery\"."
                                )
                            } else {
                                loc(
                                    isEn,
                                    "Подходящих файлов (${preset.acceptedSubtitle}) нет в списке.",
                                    "No matching files (${preset.acceptedSubtitle}) found."
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                adaptiveGroupedItems(
                    items = compatibleFiles,
                    config = config,
                    key = { _, item -> "conv_${preset.id}_${item.id}" }
                ) { item, _ ->
                    DocumentRowContent(
                        item = item,
                        onClick = { runConversion(item, preset.targetFormat, null) },
                        onToggleFavorite = { scope.launch { container.fileRepository.toggleFavorite(item) } }
                    )
                }
            }
        }
    }

    pendingPasswordSource?.let { (source, targetFmt) ->
        PdfPasswordDialog(
            wrongPassword = wrongPassword,
            onSubmit = { pwd -> runConversion(source, targetFmt, pwd) },
            onDismiss = {
                pendingPasswordSource = null
                wrongPassword = false
            }
        )
    }

    activePdfTool?.let { selectedTool ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            PdfToolkitStepScreen(
                tool = selectedTool,
                container = container,
                onBack = { activePdfToolId = null },
                onOpenDocument = onOpenDocument,
                topExtraPadding = topExtraPadding,
                bottomExtraPadding = bottomExtraPadding
            )
        }
    }
    }
}

@Composable
private fun ConversionPresetCard(
    preset: ConversionPreset,
    enabled: Boolean,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = LocalIsEnglish.current
    val srcColor = formatBadgeColor(preset.sourceFormats.firstOrNull() ?: DocumentFormat.DOCX)
    val dstColor = formatBadgeColor(preset.targetFormat)

    SurfaceGlassContainer(
        shape = RoundedCornerShape(cornerRadius),
        lightweight = true,
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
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
                        .background(srcColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = preset.sourceBadge,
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
                        .background(dstColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = preset.targetBadge,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = preset.localizedTitle(isEn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = if (preset.isLossy) "${preset.acceptedSubtitle} *" else preset.acceptedSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DocumentRowContent(
    item: DocumentItem,
    folderBadge: String? = null,
    onClick: () -> Unit,
    onMoveToFolder: (() -> Unit)? = null,
    onToggleFavorite: () -> Unit
) {
    val config = LocalThemeConfig.current
    val isEn = LocalIsEnglish.current
    val badgeColor = formatBadgeColor(item.format)
    val badgeShape = adaptiveBadgeShape(config)
    val badgeSize = config.fileBadgeSizeDp.coerceIn(30, 58)
    val badgeFontSp = (badgeSize * 0.24f).coerceIn(8.5f, 13.5f).sp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = config.uiDensity.rowVerticalDp.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(badgeSize.dp)
                .clip(badgeShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.badgeLabel(),
                color = Color.White,
                fontSize = badgeFontSp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaParts = remember(folderBadge, item.sizeBytes, item.totalPages, item.lastPage, item.originLabel, isEn) {
                buildList {
                    if (!folderBadge.isNullOrBlank()) add(folderBadge)
                    if (item.sizeBytes > 0) add(formatSize(item.sizeBytes, isEn))
                    if (item.totalPages > 0) add(
                        loc(isEn, "Стр. ${item.lastPage + 1}/${item.totalPages}", "p. ${item.lastPage + 1}/${item.totalPages}")
                    )
                    if (item.originLabel.isNotBlank()) add(item.originLabel)
                }.joinToString(" • ")
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onMoveToFolder != null) {
            IconButton(onClick = onMoveToFolder) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                    contentDescription = loc("В папку", "Move to folder"),
                    tint = if (item.favoriteFolderId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = null,
                tint = if (item.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun formatBadgeColor(format: DocumentFormat): Color = when (format.category) {
    DocumentCategory.WORD -> Color(0xFF2563EB)
    DocumentCategory.EXCEL -> Color(0xFF059669)
    DocumentCategory.PPT -> Color(0xFFEA580C)
    DocumentCategory.PDF -> Color(0xFFDC2626)
    DocumentCategory.TEXT -> Color(0xFF475569)
    DocumentCategory.ALL -> Color(0xFF475569)
}

internal fun formatSize(bytes: Long, en: Boolean = AppLocaleState.isEnglish): String = when {
    bytes >= 1024 * 1024 -> "%.1f %s".format(bytes / (1024f * 1024f), if (en) "MB" else "МБ")
    bytes >= 1024 -> "${bytes / 1024} ${if (en) "KB" else "КБ"}"
    else -> "$bytes ${if (en) "B" else "Б"}"
}

fun buildAllFilesAccessIntent(packageName: String): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            "package:$packageName".toUri()
        )
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
    }
