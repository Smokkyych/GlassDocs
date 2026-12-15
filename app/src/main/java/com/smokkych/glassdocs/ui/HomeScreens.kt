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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.smokkych.glassdocs.AppContainer
import com.smokkych.glassdocs.R
import com.smokkych.glassdocs.core.files.DocumentCategory
import com.smokkych.glassdocs.core.files.DocumentFormat
import com.smokkych.glassdocs.core.files.DocumentItem
import com.smokkych.glassdocs.core.files.DocumentSource
import com.smokkych.glassdocs.core.files.FavoriteFolder
import com.smokkych.glassdocs.core.files.FileRepository
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import com.smokkych.glassdocs.core.files.PinnedFolder
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveDialog
import com.smokkych.glassdocs.core.ui.AdaptiveSectionCard
import com.smokkych.glassdocs.core.ui.AdaptiveTextField
import com.smokkych.glassdocs.core.ui.LocalCustomFontManager
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.LocalThemeConfig
import com.smokkych.glassdocs.core.ui.ScreenTitleHeader
import com.smokkych.glassdocs.core.ui.SurfaceGlassContainer
import com.smokkych.glassdocs.core.ui.adaptiveBadgeShape
import com.smokkych.glassdocs.core.ui.adaptiveChipCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveCornerDp
import com.smokkych.glassdocs.core.ui.adaptiveGroupedItems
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
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()
    val pinnedFolders by container.fileRepository.pinnedFolders.collectAsState()
    val isScanning by container.fileRepository.isScanning.collectAsState()
    val hasScanner by container.allFilesAccess.collectAsState()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DocumentCategory.ALL) }
    var activeSafFolder by remember { mutableStateOf<PinnedFolder?>(null) }
    var safFolderDocs by remember { mutableStateOf<List<DocumentItem>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(activeSafFolder, recents) {
        safFolderDocs = activeSafFolder?.let {
            container.fileRepository.listSafFolderDocuments(it.treeUri)
        } ?: emptyList()
    }

    val mergedDocs = remember(recents, scanned, activeSafFolder, safFolderDocs, query, selectedCategory) {
        val base = if (activeSafFolder != null) {
            safFolderDocs
        } else {
            val map = linkedMapOf<String, DocumentItem>()
            recents.forEach { map[it.id] = it }
            scanned.forEach { if (!map.containsKey(it.id)) map[it.id] = it }
            map.values.toList()
        }
        base.filter { doc ->
            val catOk = selectedCategory == DocumentCategory.ALL || doc.format.category == selectedCategory
            val qOk = query.isBlank() || doc.displayName.contains(query, ignoreCase = true)
            catOk && qOk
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
                title = "Документы",
                subtitle = if (mergedDocs.isEmpty()) null else "${mergedDocs.size} в списке",
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(
                                    if (hasScanner) Color(0x2210B981)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    if (hasScanner) scope.launch { container.fileRepository.scanDeviceDocuments() }
                                    else onRequestScannerAccess()
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (hasScanner) stringResource(R.string.scanner_on) else stringResource(R.string.scanner_off),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasScanner) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                    contentDescription = "Добавить",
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
                                text = stringResource(R.string.search_hint),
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

        // Format Category Filter Chips
        item(key = "files_filters") {
            val categories = remember {
                listOf(
                    DocumentCategory.ALL to "Все",
                    DocumentCategory.WORD to "Word",
                    DocumentCategory.EXCEL to "Excel",
                    DocumentCategory.PPT to "PPT",
                    DocumentCategory.PDF to "PDF",
                    DocumentCategory.TEXT to "Текст"
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.first.name }) { (cat, label) ->
                    val selected = selectedCategory == cat
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .clip(chipShape)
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
                            shape = chipShape,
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
            }
            Spacer(Modifier.height(sectionGap))
        }

        // Pinned SAF Folders Strip
        item(key = "files_pinned_folders") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.pinned_folders),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.pin_folder),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPinFolderClick() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (pinnedFolders.isEmpty()) {
                    SurfaceGlassContainer(
                        shape = RoundedCornerShape(adaptiveCornerDp(config)),
                        lightweight = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPinFolderClick() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = config.uiDensity.rowVerticalDp.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CreateNewFolder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Закрепить папку через SAF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val folderShape = RoundedCornerShape(adaptiveChipCornerDp(config))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pinnedFolders, key = { it.treeUri }) { folder ->
                            val isSelected = activeSafFolder?.treeUri == folder.treeUri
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
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                                    contentDescription = "Открепить папку",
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
                    }
                }
            }
            Spacer(Modifier.height(sectionGap))
        }

        // Section Header
        item(key = "files_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeSafFolder?.displayName ?: stringResource(R.string.recent_and_found),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }
        }

        if (mergedDocs.isEmpty()) {
            item(key = "files_empty") {
                AdaptiveSectionCard {
                    Text(
                        text = stringResource(R.string.empty_files),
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
    val recents by container.fileRepository.recents.collectAsState()
    val favoriteFolders by container.fileRepository.favoriteFolders.collectAsState()
    val favorites = remember(recents) { recents.filter { it.isFavorite } }
    val folderNameById = remember(favoriteFolders) { favoriteFolders.associate { it.id to it.name } }
    val scope = rememberCoroutineScope()

    var selectedFolderFilter by remember { mutableStateOf<String?>(null) }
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
                title = stringResource(R.string.tab_favorites),
                subtitle = if (favorites.isEmpty()) null else "Закреплено: ${favorites.size}",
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
                                text = "Папка",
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
                            label = "Все (${favorites.size})",
                            selected = selectedFolderFilter == null,
                            shape = chipShape,
                            onClick = { selectedFolderFilter = null }
                        )
                    }
                    if (favoriteFolders.isNotEmpty()) {
                        item(key = "fav_ungrouped") {
                            FavoriteFolderChip(
                                label = "Без папки ($ungroupedCount)",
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
                                    contentDescription = "Переименовать",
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
                                    contentDescription = "Удалить папку",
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
                            stringResource(R.string.empty_favorites)
                        } else {
                            "В этой папке пока нет файлов. Нажмите на иконку папки у любого избранного документа, чтобы перенести его сюда."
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
            title = "Новая папка избранного",
            initialName = "",
            confirmLabel = "Создать",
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
            title = "Переименовать папку",
            initialName = folderToRename.name,
            confirmLabel = "Сохранить",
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
            title = "Удалить папку?",
            subtitle = "«${folderToDelete.name}»",
            icon = Icons.Rounded.DeleteOutline,
            onDismissRequest = { deletingFolder = null },
            actions = {
                TextButton(onClick = { deletingFolder = null }) {
                    Text("Отмена")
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
                    Text("Удалить")
                }
            }
        ) {
            Text(
                text = "Файлы не удаляются — они останутся в Избранном в разделе «Без папки».",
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
            title = "Папка для документа",
            subtitle = docToMove.displayName,
            icon = Icons.AutoMirrored.Rounded.DriveFileMove,
            onDismissRequest = { movingDoc = null },
            actions = {
                TextButton(onClick = { movingDoc = null }) {
                    Text("Закрыть")
                }
            }
        ) {
            MoveFolderOptionRow(
                label = "Без папки (общий список)",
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
                    placeholder = "Создать новую папку...",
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
    if (selected) {
        Row(
            modifier = Modifier
                .clip(shape)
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
            shape = shape,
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
        subtitle = "Сгруппируйте важные документы по темам",
        icon = Icons.Rounded.CreateNewFolder,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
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
            placeholder = "Учёба, Работа, Чеки..."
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
    val scope = rememberCoroutineScope()
    val recents by container.fileRepository.recents.collectAsState()
    val scanned by container.fileRepository.scannedFiles.collectAsState()

    var lokInstalled by remember { mutableStateOf<Boolean?>(null) }
    var activePreset by remember { mutableStateOf<ConversionPreset?>(null) }
    var activePdfTool by remember { mutableStateOf<PdfToolkitTool?>(null) }

    LaunchedEffect(pendingPdfToolId) {
        if (pendingPdfToolId != null) {
            val matched = PdfToolkitTool.entries.firstOrNull { it.id == pendingPdfToolId }
            if (matched != null) {
                activePreset = null
                activePdfTool = matched
            }
            onConsumePendingPdfTool()
        }
    }
    val modalHost = LocalModalHost.current
    var searchQuery by remember { mutableStateOf("") }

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
        activePreset = null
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
                        } ?: error("Не удалось открыть файл для записи")
                    }
                    val resolved = container.fileRepository.resolveDocumentFromUri(targetUri, persistPermission = true)
                    container.fileRepository.recordOpened(resolved)
                    savedMessage = "Сохранено: ${resolved.displayName}"
                }.onFailure { err ->
                    conversionError = err.localizedMessage ?: "Не удалось сохранить результат"
                }
            }
        }
    }

    val runConversion: (DocumentItem, DocumentFormat, String?) -> Unit = { source, targetFmt, pwd ->
        if (!isConverting) {
            conversionJob?.cancel()
            conversionJob = scope.launch {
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
                        conversionError = err.localizedMessage ?: "Ошибка конвертации"
                    }
                } finally {
                    tempWsHash?.let { hash ->
                        container.applicationScope.launch {
                            container.workspaceManager.cleanWorkspace(hash)
                        }
                    }
                    isConverting = false
                    convertingLabel = null
                }
            }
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
                    runConversion(doc, preset.targetFormat, null)
                }.onFailure { err ->
                    conversionError = err.localizedMessage ?: "Не удалось открыть выбранный файл"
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
            val map = linkedMapOf<String, DocumentItem>()
            recents.forEach { if (it.format in preset.sourceFormats) map[it.id] = it }
            scanned.forEach { if (it.format in preset.sourceFormats && !map.containsKey(it.id)) map[it.id] = it }
            val q = searchQuery.trim()
            if (q.isEmpty()) map.values.toList()
            else map.values.filter { it.displayName.contains(q, ignoreCase = true) }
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
                    title = stringResource(R.string.converter_title),
                    subtitle = "Выберите направление конвертации • 100% локально"
                )
            }

            item(key = "conv_engine_pill") {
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
                            tint = if (lokInstalled == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when (lokInstalled) {
                                true -> "LibreOfficeKit 26.2 (:doc_engine) готов • без интернета"
                                false -> "Нативный движок LibreOfficeKit не найден"
                                null -> "Подключение к :doc_engine..."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Images & PDF Toolkit (Images -> PDF, PDF -> Images, Merge PDF, Split PDF)
            item(key = "conv_group_pdf_toolkit") {
                Text(
                    text = "Изображения и PDF-инструменты",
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
                            onClick = { activePdfTool = toolItem },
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
                        text = group.titleRu,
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
                                    activePreset = itemPreset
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
            // STEP 2: Pick a compatible recent/scanned file with search OR pick manually via SAF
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
                                activePreset = null
                                searchQuery = ""
                                conversionError = null
                                savedMessage = null
                                setConvertedResult(null)
                            }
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
                            text = preset.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (preset.isLossy) {
                                "${preset.acceptedSubtitle} • форматирование может упроститься"
                            } else {
                                "Поддерживаются: ${preset.acceptedSubtitle}"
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp)
                                Text(
                                    text = "Конвертация: ${convertingLabel.orEmpty()}...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                                        text = "Готово: ${file.name} (${formatSize(file.length())})",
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
                                        Text("Сохранить", fontSize = 13.sp)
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
                                                originLabel = "Конвертер"
                                            )
                                            onOpenDocument(tempDoc)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(chipCorner)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Открыть", fontSize = 13.sp)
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
                                    text = "Поиск среди файлов (${preset.acceptedSubtitle})...",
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
                                    contentDescription = "Очистить",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Manual SAF file picker button
            item(key = "conv_pick_saf") {
                Button(
                    onClick = {
                        val mimes = preset.sourceFormats.map { it.mimeType }.distinct().toTypedArray()
                        pickForPresetLauncher.launch(if (mimes.isNotEmpty()) mimes else arrayOf("*/*"))
                    },
                    enabled = lokInstalled == true && !isConverting,
                    shape = RoundedCornerShape(chipCorner),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Выбрать файл с устройства (SAF)")
                }
            }

            // Compatible recent & scanned files list
            item(key = "conv_files_header") {
                Text(
                    text = if (compatibleFiles.isNotEmpty()) {
                        "Недавние и найденные (${compatibleFiles.size})"
                    } else {
                        "Недавние и найденные"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if (compatibleFiles.isEmpty()) {
                item(key = "conv_files_empty") {
                    AdaptiveSectionCard {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "По запросу «$searchQuery» подходящих файлов не найдено."
                            } else {
                                "Подходящих файлов (${preset.acceptedSubtitle}) пока нет в списке. Нажмите «Выбрать файл с устройства», чтобы указать файл вручную."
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
                onBack = { activePdfTool = null },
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
                text = preset.title,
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
                text = item.format.extension.uppercase().take(4).ifBlank { "DOC" },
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
            val metaParts = remember(folderBadge, item.sizeBytes, item.totalPages, item.lastPage, item.originLabel) {
                buildList {
                    if (!folderBadge.isNullOrBlank()) add(folderBadge)
                    if (item.sizeBytes > 0) add(formatSize(item.sizeBytes))
                    if (item.totalPages > 0) add("Стр. ${item.lastPage + 1}/${item.totalPages}")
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
                    contentDescription = "В папку",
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

internal fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f МБ".format(bytes / (1024f * 1024f))
    bytes >= 1024 -> "${bytes / 1024} КБ"
    else -> "$bytes Б"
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
