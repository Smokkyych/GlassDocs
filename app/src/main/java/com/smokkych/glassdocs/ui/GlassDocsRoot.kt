package com.smokkych.glassdocs.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokkych.glassdocs.AppContainer
import com.smokkych.glassdocs.MainNavViewModel
import com.smokkych.glassdocs.core.files.suspendRunCatching
import com.smokkych.glassdocs.core.ui.AdaptiveModalHostState
import com.smokkych.glassdocs.core.ui.AdaptiveModalOverlay
import com.smokkych.glassdocs.core.ui.FabPosition
import com.smokkych.glassdocs.core.ui.GlassBackgroundStyle
import com.smokkych.glassdocs.core.ui.GlassSurface
import com.smokkych.glassdocs.core.ui.LiquidBottomBar
import com.smokkych.glassdocs.core.ui.LiquidNavItem
import com.smokkych.glassdocs.core.ui.LocalGlassBackdrop
import com.smokkych.glassdocs.core.ui.LocalIsDarkTheme
import com.smokkych.glassdocs.core.ui.LocalIsEnglish
import com.smokkych.glassdocs.core.ui.LocalModalHost
import com.smokkych.glassdocs.core.ui.LocalSurfaceBackdrop
import com.smokkych.glassdocs.core.ui.LocalThemeConfig
import com.smokkych.glassdocs.core.ui.M3ExpressiveShape
import com.smokkych.glassdocs.core.ui.NavBarPosition
import com.smokkych.glassdocs.core.ui.UiStyle
import com.smokkych.glassdocs.core.ui.adaptiveFabShape
import com.smokkych.glassdocs.core.ui.buildNavTransition
import com.smokkych.glassdocs.core.ui.glassRoot
import com.smokkych.glassdocs.core.ui.loc
import com.smokkych.glassdocs.core.ui.rememberGlassBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Custom SAF CreateDocument contract requesting persistable read/write URI permission
 * so newly created files stay openable across app restarts and updates.
 */
class PersistableCreateDocument(private val mimeType: String) : ActivityResultContract<String, Uri?>() {
    override fun createIntent(context: Context, input: String): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, input)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}

/**
 * Custom SAF OpenDocument contract requesting persistable read/write URI permission.
 */
class PersistableOpenDocument : ActivityResultContract<Array<String>, Uri?>() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            if (input.isNotEmpty()) putExtra(Intent.EXTRA_MIME_TYPES, input)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}

@Composable
fun GlassDocsRoot(
    container: AppContainer,
    navViewModel: MainNavViewModel,
    incomingUri: Uri?,
    blockedUriWarning: Boolean,
    onIncomingUriConsumed: () -> Unit,
    onBlockedWarningConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val isEn = LocalIsEnglish.current
    val modalHost = remember { AdaptiveModalHostState() }
    val rootSnackbarHost = remember { SnackbarHostState() }

    val selectedTab by navViewModel.selectedTab.collectAsState()
    val activeDocument by navViewModel.activeDocument.collectAsState()
    var fabMenuExpanded by remember { mutableStateOf(false) }

    val openDoc = activeDocument
    val needsBackdrop = themeConfig.style.usesLiveBackdrop && openDoc == null
    val backdrop = if (needsBackdrop) rememberGlassBackdrop() else null

    BackHandler(enabled = modalHost.isShowing && openDoc == null) {
        modalHost.dismiss()
    }

    BackHandler(enabled = fabMenuExpanded && !modalHost.isShowing && openDoc == null) {
        fabMenuExpanded = false
    }

    // Refresh storage permission status and rescan when returning from system Settings (ON_RESUME)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, container) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                container.refreshAllFilesAccessAsync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        container.fileRepository.refreshAll()
    }

    LaunchedEffect(blockedUriWarning, isEn) {
        if (blockedUriWarning) {
            rootSnackbarHost.showSnackbar(
                loc(isEn, "Заблокирован небезопасный URI документа", "Blocked unsafe document URI")
            )
            onBlockedWarningConsumed()
        }
    }

    // Handle ACTION_VIEW intents from Telegram / Files / Browser
    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            suspendRunCatching {
                container.fileRepository.resolveDocumentFromUri(incomingUri)
            }.onSuccess { doc ->
                navViewModel.openDocument(doc)
            }.onFailure { err ->
                rootSnackbarHost.showSnackbar(err.localizedMessage ?: loc(isEn, "Не удалось открыть файл", "Failed to open file"))
            }
            onIncomingUriConsumed()
        }
    }

    val openDocContract = remember { PersistableOpenDocument() }
    val openDocLauncher = rememberLauncherForActivityResult(
        contract = openDocContract
    ) { uri ->
        if (uri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                }.onSuccess { doc ->
                    navViewModel.openDocument(doc)
                }.onFailure { err ->
                    rootSnackbarHost.showSnackbar(err.localizedMessage ?: loc(isEn, "Не удалось открыть выбранный файл", "Failed to open selected file"))
                }
            }
        }
    }

    val pinFolderContract = remember { ActivityResultContracts.OpenDocumentTree() }
    val pinFolderLauncher = rememberLauncherForActivityResult(
        contract = pinFolderContract
    ) { treeUri ->
        if (treeUri != null) {
            scope.launch {
                val ok = suspendRunCatching {
                    container.fileRepository.pinSafFolder(treeUri)
                }.getOrDefault(false)
                if (!ok) {
                    rootSnackbarHost.showSnackbar(loc(isEn, "Не удалось закрепить папку", "Could not pin folder"))
                }
            }
        }
    }

    val createMarkdownContract = remember { PersistableCreateDocument("text/markdown") }
    val createMarkdownLauncher = rememberLauncherForActivityResult(
        contract = createMarkdownContract
    ) { uri ->
        if (uri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.persistUriPermission(uri)
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error(loc(isEn, "Не удалось записать новый файл", "Could not write new file"))
                        val header = if (isEn) "# New document\n\n" else "# Новый документ\n\n"
                        out.use { it.write(header.toByteArray()) }
                    }
                    container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                }.onSuccess { doc ->
                    navViewModel.openDocument(doc)
                }.onFailure { err ->
                    rootSnackbarHost.showSnackbar(err.localizedMessage ?: loc(isEn, "Не удалось создать Markdown-файл", "Failed to create Markdown file"))
                }
            }
        }
    }

    val createPlainTextContract = remember { PersistableCreateDocument("text/plain") }
    val createPlainTextLauncher = rememberLauncherForActivityResult(
        contract = createPlainTextContract
    ) { uri ->
        if (uri != null) {
            scope.launch {
                suspendRunCatching {
                    container.fileRepository.persistUriPermission(uri)
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error(loc(isEn, "Не удалось записать новый файл", "Could not write new file"))
                        out.use { it.write(ByteArray(0)) }
                    }
                    container.fileRepository.resolveDocumentFromUri(uri, persistPermission = true)
                }.onSuccess { doc ->
                    navViewModel.openDocument(doc)
                }.onFailure { err ->
                    rootSnackbarHost.showSnackbar(err.localizedMessage ?: loc(isEn, "Не удалось создать текстовый файл", "Failed to create text file"))
                }
            }
        }
    }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        container.refreshAllFilesAccessAsync()
        if (!granted) {
            scope.launch {
                rootSnackbarHost.showSnackbar(
                    loc(isEn, "Доступ к хранилищу не выдан — файлы можно открывать через «+»", "Storage access denied — open files via «+»")
                )
            }
        }
    }

    val requestScannerPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                context.startActivity(buildAllFilesAccessIntent(context.packageName))
            }
        } else {
            legacyStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val navItems = listOf(
        LiquidNavItem("files", loc("Файлы", "Files"), Icons.Rounded.Description),
        LiquidNavItem("favorites", loc("Избранное", "Favorites"), Icons.Rounded.Star),
        LiquidNavItem("converter", loc("Конвертер", "Convert"), Icons.Rounded.SwapHoriz),
        LiquidNavItem("settings", loc("Настройки", "Settings"), Icons.Rounded.Settings)
    )

    val navInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topExtraPad = if (themeConfig.navBarPosition == NavBarPosition.TOP) {
        (themeConfig.navBarHeightDp + 24).dp
    } else {
        0.dp
    }
    val bottomExtraPad = when (themeConfig.navBarPosition) {
        NavBarPosition.TOP ->
            if (themeConfig.fabPosition == FabPosition.IN_HEADER) navInsetBottom + 24.dp else navInsetBottom + 96.dp
        NavBarPosition.BOTTOM_DOCKED ->
            if (themeConfig.fabPosition == FabPosition.IN_HEADER) {
                themeConfig.navBarHeightDp.dp + navInsetBottom + 20.dp
            } else {
                themeConfig.navBarHeightDp.dp + navInsetBottom + 96.dp
            }
        NavBarPosition.BOTTOM_FLOATING ->
            if (themeConfig.fabPosition == FabPosition.ABOVE_RIGHT) {
                themeConfig.navBarHeightDp.dp + navInsetBottom + 104.dp
            } else {
                themeConfig.navBarHeightDp.dp + navInsetBottom + 36.dp
            }
    }

    val fabButton: @Composable () -> Unit = {
        val fabSize = (themeConfig.navBarHeightDp - 4).coerceIn(52, 64).dp
        val fabShape = adaptiveFabShape(themeConfig)
        val useCustomPathFab = themeConfig.style == UiStyle.MATERIAL_3_EXPRESSIVE &&
            themeConfig.m3ExpressiveFab &&
            themeConfig.m3Shape != M3ExpressiveShape.ARCH &&
            themeConfig.m3Shape != M3ExpressiveShape.PILL
        if (useCustomPathFab) {
            // Avoid HWUI/Skia RenderNode shadow tessellation on concave GenericShape paths
            // (can hang/crash RenderThread on ColorOS 17 / Android 17): cast a convex CircleShape
            // shadow underneath and clip the expressive shape cleanly on top.
            Box(
                modifier = Modifier
                    .size(fabSize)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        clip = false
                    )
                    .clip(fabShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(
                        role = Role.Button,
                        onClick = { fabMenuExpanded = !fabMenuExpanded }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (fabMenuExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                    contentDescription = loc("Открыть или создать файл", "Open or create file"),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(25.dp)
                )
            }
        } else {
            FloatingActionButton(
                onClick = { fabMenuExpanded = !fabMenuExpanded },
                shape = fabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(fabSize)
            ) {
                Icon(
                    imageVector = if (fabMenuExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                    contentDescription = loc("Открыть или создать файл", "Open or create file"),
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassBackdrop provides backdrop,
        LocalSurfaceBackdrop provides null,
        LocalModalHost provides modalHost
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Outer content layer recorded for floating chrome (bottom bar, FAB popover) when backdrop is active
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.glassRoot(backdrop) else Modifier)
            ) {
                // Background-only sibling (no full-screen surfaceBackdrop GraphicsLayer recording overhead!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    if (themeConfig.style == UiStyle.LIQUID_GLASS && !themeConfig.amoledPureBlack) {
                        GlassBackdropCanvas(
                            style = themeConfig.glassBackgroundStyle,
                            primary = MaterialTheme.colorScheme.primary,
                            isDark = isDark
                        )
                    } else if (themeConfig.style == UiStyle.FLUENT_2 && !themeConfig.amoledPureBlack) {
                        val micaTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.055f else 0.045f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = micaTint)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        micaTint.copy(alpha = if (isDark) 0.14f else 0.10f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.25f, size.height * 0.12f),
                                    radius = size.width * 0.9f
                                ),
                                radius = size.width * 0.9f,
                                center = Offset(size.width * 0.25f, size.height * 0.12f)
                            )
                        }
                    }
                }

                // Foreground screens read LocalSurfaceBackdrop (never LocalGlassBackdrop) -> zero RenderNode cycles
                CompositionLocalProvider(LocalGlassBackdrop provides null) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            buildNavTransition(themeConfig, forward = targetState >= initialState)
                        },
                        label = "mainTabTransition"
                    ) { tab ->
                        when (tab) {
                            0 -> FilesTabScreen(
                                container = container,
                                onOpenDocument = { navViewModel.openDocument(it) },
                                onPinFolderClick = { pinFolderLauncher.launch(null) },
                                onRequestScannerAccess = requestScannerPermission,
                                topExtraPadding = topExtraPad,
                                bottomExtraPadding = bottomExtraPad,
                                showHeaderAddButton = themeConfig.fabPosition == FabPosition.IN_HEADER,
                                onHeaderAddClick = { fabMenuExpanded = !fabMenuExpanded }
                            )
                            1 -> FavoritesTabScreen(
                                container = container,
                                onOpenDocument = { navViewModel.openDocument(it) },
                                topExtraPadding = topExtraPad,
                                bottomExtraPadding = bottomExtraPad
                            )
                            2 -> {
                                val pendingPdfToolId by navViewModel.pendingPdfToolId.collectAsState()
                                ConverterTabScreen(
                                    container = container,
                                    onOpenDocument = { navViewModel.openDocument(it) },
                                    pendingPdfToolId = pendingPdfToolId,
                                    onConsumePendingPdfTool = { navViewModel.consumePendingPdfTool() },
                                    topExtraPadding = topExtraPad,
                                    bottomExtraPadding = bottomExtraPad
                                )
                            }
                            3 -> SettingsTabScreen(
                                container = container,
                                onRequestScannerAccess = requestScannerPermission,
                                topExtraPadding = topExtraPad,
                                bottomExtraPadding = bottomExtraPad
                            )
                        }
                    }
                }
            }

            // Floating + FAB Popover Menu
            val popoverAlignment = when {
                themeConfig.fabPosition == FabPosition.IN_HEADER -> Alignment.TopEnd
                themeConfig.fabPosition == FabPosition.LEFT_INLINE -> Alignment.BottomStart
                else -> Alignment.BottomEnd
            }
            val popoverPadding = when {
                themeConfig.fabPosition == FabPosition.IN_HEADER ->
                    Modifier
                        .statusBarsPadding()
                        .padding(top = topExtraPad + 64.dp, end = 16.dp)
                themeConfig.navBarPosition == NavBarPosition.BOTTOM_DOCKED ->
                    Modifier
                        .navigationBarsPadding()
                        .padding(
                            start = if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) 16.dp else 0.dp,
                            end = if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) 0.dp else 16.dp,
                            bottom = (themeConfig.navBarHeightDp + 88).dp
                        )
                themeConfig.navBarPosition == NavBarPosition.TOP ->
                    Modifier
                        .navigationBarsPadding()
                        .padding(
                            start = if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) 16.dp else 0.dp,
                            end = if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) 0.dp else 16.dp,
                            bottom = 86.dp
                        )
                themeConfig.fabPosition == FabPosition.LEFT_INLINE ->
                    Modifier
                        .navigationBarsPadding()
                        .padding(start = 16.dp, bottom = (themeConfig.navBarHeightDp + 24).dp)
                themeConfig.fabPosition == FabPosition.ABOVE_RIGHT ->
                    Modifier
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = (themeConfig.navBarHeightDp + 96).dp)
                else ->
                    Modifier
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = (themeConfig.navBarHeightDp + 24).dp)
            }

            AnimatedVisibility(
                visible = fabMenuExpanded,
                enter = fadeIn() + scaleIn(initialScale = 0.88f),
                exit = fadeOut() + scaleOut(targetScale = 0.88f),
                modifier = Modifier
                    .align(popoverAlignment)
                    .then(popoverPadding)
            ) {
                GlassSurface(
                    modifier = Modifier.width(232.dp),
                    cornerRadius = 22.dp
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        FabMenuItem(
                            icon = Icons.Rounded.FolderOpen,
                            label = loc("Открыть файл", "Open file"),
                            onClick = {
                                fabMenuExpanded = false
                                openDocLauncher.launch(arrayOf("*/*"))
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        FabMenuItem(
                            icon = Icons.Rounded.Description,
                            label = loc("Новый Markdown (.md)", "New Markdown (.md)"),
                            onClick = {
                                fabMenuExpanded = false
                                createMarkdownLauncher.launch("note.md")
                            }
                        )
                        FabMenuItem(
                            icon = Icons.Rounded.Description,
                            label = loc("Новый текст (.txt)", "New Text (.txt)"),
                            onClick = {
                                fabMenuExpanded = false
                                createPlainTextLauncher.launch("note.txt")
                            }
                        )
                    }
                }
            }

            // Adaptive Navigation Bar + FAB placement
            when (themeConfig.navBarPosition) {
                NavBarPosition.TOP -> {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidBottomBar(
                            items = navItems,
                            selectedIndex = selectedTab,
                            onSelect = { idx ->
                                navViewModel.selectTab(idx)
                                fabMenuExpanded = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (themeConfig.fabPosition != FabPosition.IN_HEADER) {
                        val fabAlign = if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) {
                            Alignment.BottomStart
                        } else {
                            Alignment.BottomEnd
                        }
                        Box(
                            modifier = Modifier
                                .align(fabAlign)
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            fabButton()
                        }
                    }
                }

                NavBarPosition.BOTTOM_DOCKED -> {
                    if (themeConfig.fabPosition != FabPosition.IN_HEADER) {
                        val fabAlign = if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) {
                            Alignment.BottomStart
                        } else {
                            Alignment.BottomEnd
                        }
                        Box(
                            modifier = Modifier
                                .align(fabAlign)
                                .navigationBarsPadding()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = (themeConfig.navBarHeightDp + 16).dp
                                )
                        ) {
                            fabButton()
                        }
                    }

                    // Docked bar extends full-bleed all the way down behind the gesture bar (inset handled inside LiquidBottomBar)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        LiquidBottomBar(
                            items = navItems,
                            selectedIndex = selectedTab,
                            onSelect = { idx ->
                                navViewModel.selectTab(idx)
                                fabMenuExpanded = false
                            },
                            isDocked = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                NavBarPosition.BOTTOM_FLOATING -> {
                    // Opaque-bottom gradient scrim hiding cut-off list text under the floating dock slit
                    // while leaving the glass pill above it 100% live-refracting from backdrop.
                    val scrimBase = MaterialTheme.colorScheme.background
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(navInsetBottom + (themeConfig.navBarHeightDp * 0.56f + 24f).dp)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.46f to scrimBase.copy(alpha = 0.88f),
                                    0.72f to scrimBase.copy(alpha = 0.98f),
                                    1.0f to scrimBase
                                )
                            )
                    )

                    if (themeConfig.fabPosition == FabPosition.ABOVE_RIGHT) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(
                                    end = 16.dp,
                                    bottom = (themeConfig.navBarHeightDp + 24).dp
                                )
                        ) {
                            fabButton()
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (themeConfig.fabPosition == FabPosition.LEFT_INLINE) {
                            fabButton()
                        }

                        LiquidBottomBar(
                            items = navItems,
                            selectedIndex = selectedTab,
                            onSelect = { idx ->
                                navViewModel.selectTab(idx)
                                fabMenuExpanded = false
                            },
                            modifier = Modifier.weight(1f)
                        )

                        if (themeConfig.fabPosition == FabPosition.RIGHT_INLINE) {
                            fabButton()
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = rootSnackbarHost,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = (themeConfig.navBarHeightDp + 24).dp)
            )

            // Live-backdrop modal dialog overlay (real Kyant0 Liquid Glass / M3 Expressive / Fluent 2 dialogs)
            AdaptiveModalOverlay(host = modalHost)

            // Full-screen ViewerScreen mounted as a sibling overlay so tab/scroll/converter states persist across opens,
            // keyed on openDoc.id so in-place document replacements cleanly reset state and close previous engines.
            if (openDoc != null) {
                key(openDoc.id) {
                    ViewerScreen(
                        container = container,
                        navViewModel = navViewModel,
                        document = openDoc,
                        onReplaceDocument = { replacement -> navViewModel.openDocument(replacement) },
                        onOpenPdfTool = { tool -> navViewModel.openPdfTool(tool.id) },
                        onClose = {
                            navViewModel.closeDocument()
                            scope.launch { container.fileRepository.refreshAll() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FabMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun GlassBackdropCanvas(
    style: GlassBackgroundStyle,
    primary: Color,
    isDark: Boolean
) {
    when (style) {
        GlassBackgroundStyle.CLEAN -> {
            // Subtle neutral zenith light so Liquid Glass cards still show authentic frost & edge depth
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sheen = if (isDark) Color(0xFFD8E0EC).copy(alpha = 0.08f) else Color(0xFF94A3B8).copy(alpha = 0.12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(sheen, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.06f),
                        radius = size.width * 0.95f
                    ),
                    radius = size.width * 0.95f,
                    center = Offset(size.width * 0.5f, size.height * 0.06f)
                )
            }
        }

        GlassBackgroundStyle.GRAPHITE -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topGlow = if (isDark) Color(0xFFE2E8F0).copy(alpha = 0.17f) else Color(0xFF475569).copy(alpha = 0.14f)
                val midGlow = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.14f) else Color(0xFF64748B).copy(alpha = 0.11f)
                val bottomGlow = if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.13f) else Color(0xFF334155).copy(alpha = 0.10f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(topGlow, Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.08f),
                        radius = size.width * 0.88f
                    ),
                    radius = size.width * 0.88f,
                    center = Offset(size.width * 0.18f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(midGlow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.44f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.88f, size.height * 0.44f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bottomGlow, Color.Transparent),
                        center = Offset(size.width * 0.30f, size.height * 0.92f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.30f, size.height * 0.92f)
                )
            }
        }

        GlassBackgroundStyle.SUBTLE_ACCENT -> {
            val alpha = if (isDark) 0.25f else 0.19f
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = alpha), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.10f),
                        radius = size.width * 0.90f
                    ),
                    radius = size.width * 0.90f,
                    center = Offset(size.width * 0.18f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = alpha * 0.72f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.55f),
                        radius = size.width * 0.82f
                    ),
                    radius = size.width * 0.82f,
                    center = Offset(size.width * 0.88f, size.height * 0.55f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) Color.White else primary).copy(alpha = alpha * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.92f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.25f, size.height * 0.92f)
                )
            }
        }
    }
}
