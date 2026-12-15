package com.smokkych.glassdocs

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.smokkych.glassdocs.core.files.CoreLocale
import com.smokkych.glassdocs.core.files.DocumentItem
import com.smokkych.glassdocs.core.files.FileSafetyUtils
import com.smokkych.glassdocs.core.ui.GlassDocsTheme
import com.smokkych.glassdocs.core.ui.LocalIsDarkTheme
import com.smokkych.glassdocs.engine.pdf.PdfInkStroke
import com.smokkych.glassdocs.ui.GlassDocsRoot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ViewerRetainedState(
    val documentId: String,
    val isEditing: Boolean = false,
    val isDirty: Boolean = false,
    val textContent: String? = null,
    val largeTextChunkIndex: Int = 0,
    val currentPdfPage: Int = 0,
    val pdfPassword: String? = null,
    val pdfPendingInkPage: Int? = null,
    val pdfPendingInkStrokes: List<PdfInkStroke> = emptyList(),
    val officeActivePart: Int = 0,
    val officeVisibleIndex: Int = 0,
    val officePassword: String? = null
)

/**
 * Activity-scoped ViewModel surviving configuration changes (rotation, font scale, night mode)
 * so the active tab, open document, and in-progress edits are never lost.
 */
class MainNavViewModel : ViewModel() {
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _activeDocument = MutableStateFlow<DocumentItem?>(null)
    val activeDocument: StateFlow<DocumentItem?> = _activeDocument.asStateFlow()

    private val _pendingPdfToolId = MutableStateFlow<String?>(null)
    val pendingPdfToolId: StateFlow<String?> = _pendingPdfToolId.asStateFlow()

    @Volatile
    var retainedViewerState: ViewerRetainedState? = null

    @Volatile
    var pendingRotationBackupJob: Job? = null

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun openPdfTool(toolId: String) {
        retainedViewerState = null
        _activeDocument.value = null
        _selectedTab.value = 2
        _pendingPdfToolId.value = toolId
    }

    fun consumePendingPdfTool() {
        _pendingPdfToolId.value = null
    }

    fun openDocument(item: DocumentItem) {
        if (_activeDocument.value?.id != item.id) {
            retainedViewerState = null
        }
        _activeDocument.value = item
    }

    fun closeDocument() {
        retainedViewerState = null
        _activeDocument.value = null
    }
}

class MainActivity : ComponentActivity() {

    private val incomingUriFlow = MutableStateFlow<Uri?>(null)
    private val blockedUriWarningFlow = MutableStateFlow(false)
    private lateinit var navViewModel: MainNavViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        navViewModel = ViewModelProvider(this)[MainNavViewModel::class.java]
        if (savedInstanceState == null) {
            handleViewIntent(intent)
        }

        val container = (application as GlassDocsApp).container

        setContent {
            val themeConfig by container.themeRepository.config.collectAsState()
            val incomingUri by incomingUriFlow.collectAsState()
            val blockedUriWarning by blockedUriWarningFlow.collectAsState()

            LaunchedEffect(themeConfig.appLanguage) {
                CoreLocale.isEnglish = themeConfig.appLanguage.isEnglish()
            }

            GlassDocsTheme(
                config = themeConfig,
                customFontManager = container.customFontManager
            ) {
                val isDark = LocalIsDarkTheme.current
                LaunchedEffect(isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                }

                GlassDocsRoot(
                    container = container,
                    navViewModel = navViewModel,
                    incomingUri = incomingUri,
                    blockedUriWarning = blockedUriWarning,
                    onIncomingUriConsumed = { incomingUriFlow.value = null },
                    onBlockedWarningConsumed = { blockedUriWarningFlow.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                if (FileSafetyUtils.isSafeIncomingUri(this, uri)) {
                    incomingUriFlow.value = uri
                } else {
                    blockedUriWarningFlow.value = true
                }
            }
        }
    }
}
