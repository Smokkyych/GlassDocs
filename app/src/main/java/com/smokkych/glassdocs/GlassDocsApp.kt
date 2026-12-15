package com.smokkych.glassdocs

import android.app.Application
import android.content.Context
import com.smokkych.glassdocs.core.files.CoreLocale
import com.smokkych.glassdocs.core.files.FileRepository
import com.smokkych.glassdocs.core.files.SafeWorkspaceManager
import com.smokkych.glassdocs.core.ui.CustomFontManager
import com.smokkych.glassdocs.core.ui.ThemeRepository
import com.smokkych.glassdocs.engine.office.LokClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val themeRepository = ThemeRepository(context)
    val customFontManager = CustomFontManager(context)
    val fileRepository = FileRepository(context)
    val workspaceManager = SafeWorkspaceManager(context, fileRepository)
    val lokClient = LokClient(context)
    val updateChecker = UpdateChecker(
        owner = "Smokkyych",
        repo = "glassdocs",
        currentVersion = BuildConfig.VERSION_NAME
    )

    private val _allFilesAccess = MutableStateFlow(false)
    val allFilesAccess: StateFlow<Boolean> = _allFilesAccess.asStateFlow()

    init {
        applicationScope.launch {
            themeRepository.config.collect { cfg ->
                CoreLocale.isEnglish = cfg.appLanguage.isEnglish()
            }
        }
        applicationScope.launch {
            _allFilesAccess.value = fileRepository.hasAllFilesAccess()
            workspaceManager.pruneStaleCaches()
        }
    }

    fun refreshAllFilesAccessAsync(onGrantedChanged: ((Boolean) -> Unit)? = null) {
        applicationScope.launch {
            val prev = _allFilesAccess.value
            val current = fileRepository.hasAllFilesAccess()
            _allFilesAccess.value = current
            if (current && !prev) {
                fileRepository.refreshAll()
            }
            onGrantedChanged?.invoke(current)
        }
    }
}

class GlassDocsApp : Application() {
    val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Skip main UI container, SQLite, and cache pruning inside isolated :doc_engine process
        val processName = getProcessName().orEmpty()
        if (!processName.endsWith(":doc_engine")) {
            container
        }
    }
}
