package com.smokkych.glassdocs.engine.office

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.IBinder
import android.os.SharedMemory
import androidx.core.graphics.createBitmap
import com.smokkych.glassdocs.core.files.CoreLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

enum class LokConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    CRASHED
}

enum class LokDocumentType(val code: Int) {
    TEXT(0),
    SPREADSHEET(1),
    PRESENTATION(2),
    DRAWING(3),
    OTHER(4);

    companion object {
        fun fromCode(code: Int): LokDocumentType =
            entries.firstOrNull { it.code == code } ?: OTHER
    }
}

data class LokPageRectTwips(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
) {
    val aspectRatio: Float
        get() = (width.toFloat() / height.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
}

data class LokDocumentInfo(
    val type: LokDocumentType,
    val partsCount: Int,
    val partNames: List<String>,
    val widthTwips: Long,
    val heightTwips: Long,
    val pageRects: List<LokPageRectTwips>,
    val isPasswordProtected: Boolean = false
)

sealed interface LokOpenResult {
    data class Success(val info: LokDocumentInfo) : LokOpenResult
    data class PasswordRequired(val wrongPassword: Boolean) : LokOpenResult
    data class Error(val message: String) : LokOpenResult
}

sealed interface LokConversionResult {
    data class Success(val outputFile: File) : LokConversionResult
    data class PasswordRequired(val wrongPassword: Boolean) : LokConversionResult
    data class Error(val message: String) : LokConversionResult
}

class LokClient(private val context: Context) {

    private val _connectionState = MutableStateFlow(LokConnectionState.DISCONNECTED)
    val connectionState: StateFlow<LokConnectionState> = _connectionState.asStateFlow()

    private val _tileInvalidations = MutableSharedFlow<String>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val tileInvalidations: SharedFlow<String> = _tileInvalidations.asSharedFlow()

    private val _unoStates = MutableStateFlow<Map<String, String>>(emptyMap())
    val unoStates: StateFlow<Map<String, String>> = _unoStates.asStateFlow()

    private val _cursorRect = MutableStateFlow<LokPageRectTwips?>(null)
    val cursorRect: StateFlow<LokPageRectTwips?> = _cursorRect.asStateFlow()

    private val _selectionRects = MutableStateFlow<List<LokPageRectTwips>>(emptyList())
    val selectionRects: StateFlow<List<LokPageRectTwips>> = _selectionRects.asStateFlow()

    private val _selectionStartHandle = MutableStateFlow<LokPageRectTwips?>(null)
    val selectionStartHandle: StateFlow<LokPageRectTwips?> = _selectionStartHandle.asStateFlow()

    private val _selectionEndHandle = MutableStateFlow<LokPageRectTwips?>(null)
    val selectionEndHandle: StateFlow<LokPageRectTwips?> = _selectionEndHandle.asStateFlow()

    @Volatile
    private var service: ILokEngineService? = null

    @Volatile
    private var isBound: Boolean = false

    @Volatile
    private var hasActiveDocument: Boolean = false

    private val activeConversions = AtomicInteger(0)
    private val connectMutex = Mutex()
    private val docLifecycleMutex = Mutex()
    private val docGeneration = AtomicInteger(0)
    private val bindStateLock = Any()
    private val lifecycleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var idleReclaimJob: Job? = null

    @Volatile
    private var pendingConnect: CompletableDeferred<ILokEngineService?>? = null

    private val callbackStub = object : ILokEngineCallback.Stub() {
        override fun onDocumentReady(partsCount: Int, docWidthTwips: Long, docHeightTwips: Long) {
            _tileInvalidations.tryEmit("SIZE:$partsCount:$docWidthTwips:$docHeightTwips")
        }

        override fun onTilesInvalidated(rectSpec: String?) {
            _tileInvalidations.tryEmit(rectSpec ?: "ALL")
        }

        override fun onStateChanged(unoCommand: String?, stateValue: String?) {
            if (!unoCommand.isNullOrBlank()) {
                _unoStates.update { current -> current + (unoCommand to stateValue.orEmpty()) }
            }
        }

        override fun onCursorChanged(rectSpec: String?) {
            _cursorRect.value = parseSingleTwipRect(rectSpec)
        }

        override fun onTextSelectionChanged(rectsSpec: String?) {
            val rects = parseTwipRectList(rectsSpec)
            _selectionRects.value = rects
            if (rects.isEmpty()) {
                _selectionStartHandle.value = null
                _selectionEndHandle.value = null
            }
        }

        override fun onTextSelectionStartChanged(rectSpec: String?) {
            _selectionStartHandle.value = parseSingleTwipRect(rectSpec)
        }

        override fun onTextSelectionEndChanged(rectSpec: String?) {
            _selectionEndHandle.value = parseSingleTwipRect(rectSpec)
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val stub = ILokEngineService.Stub.asInterface(binder)
            val deferredToComplete: CompletableDeferred<ILokEngineService?>?
            val shouldAccept: Boolean
            synchronized(bindStateLock) {
                shouldAccept = isBound
                deferredToComplete = pendingConnect
                pendingConnect = null
                if (shouldAccept) {
                    service = stub
                    _connectionState.value = LokConnectionState.CONNECTED
                }
            }
            if (shouldAccept) {
                runCatching { stub.registerCallback(callbackStub) }
                deferredToComplete?.complete(stub)
            } else {
                // Late callback after ensureConnected() timed out and unbound — ignore & ensure clean unbind
                deferredToComplete?.complete(null)
                runCatching { context.unbindService(this) }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            val deferredToComplete = synchronized(bindStateLock) {
                service = null
                hasActiveDocument = false
                _connectionState.value = LokConnectionState.CRASHED
                pendingConnect.also { pendingConnect = null }
            }
            deferredToComplete?.complete(null)
        }

        override fun onBindingDied(name: ComponentName?) {
            val deferredToComplete = synchronized(bindStateLock) {
                service = null
                hasActiveDocument = false
                _connectionState.value = LokConnectionState.CRASHED
                pendingConnect.also { pendingConnect = null }
            }
            deferredToComplete?.complete(null)
        }

        override fun onNullBinding(name: ComponentName?) {
            val deferredToComplete = synchronized(bindStateLock) {
                service = null
                hasActiveDocument = false
                _connectionState.value = LokConnectionState.DISCONNECTED
                pendingConnect.also { pendingConnect = null }
            }
            deferredToComplete?.complete(null)
        }
    }

    private fun cancelIdleReclaim() {
        idleReclaimJob?.cancel()
        idleReclaimJob = null
    }

    private fun scheduleIdleReclaimIfUnused() {
        if (hasActiveDocument || activeConversions.get() > 0 || !isBound) return
        idleReclaimJob?.cancel()
        idleReclaimJob = lifecycleScope.launch {
            delay(IDLE_RECLAIM_DELAY_MS)
            connectMutex.withLock {
                if (!hasActiveDocument && activeConversions.get() == 0 && isBound) {
                    disconnectLocked()
                }
            }
        }
    }

    suspend fun ensureConnected(): ILokEngineService? = connectMutex.withLock {
        cancelIdleReclaim()
        service?.let { if (it.asBinder().isBinderAlive) return@withLock it }
        synchronized(bindStateLock) {
            if (isBound) {
                runCatching { context.unbindService(connection) }
                isBound = false
            }
            service = null
            _connectionState.value = LokConnectionState.CONNECTING
        }
        val deferred = CompletableDeferred<ILokEngineService?>()
        synchronized(bindStateLock) {
            pendingConnect = deferred
            isBound = true
        }
        val intent = Intent(context, LokEngineService::class.java)
        val bound = runCatching {
            context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)
        if (!bound) {
            synchronized(bindStateLock) {
                isBound = false
                pendingConnect = null
                _connectionState.value = LokConnectionState.DISCONNECTED
            }
            return@withLock null
        }
        val connected = withTimeoutOrNull(CONNECT_TIMEOUT_MS) { deferred.await() }
        if (connected == null) {
            val shouldUnbind = synchronized(bindStateLock) {
                pendingConnect = null
                val wasBound = isBound
                isBound = false
                service = null
                _connectionState.value = LokConnectionState.DISCONNECTED
                wasBound
            }
            if (shouldUnbind) {
                runCatching { context.unbindService(connection) }
            }
        }
        connected
    }

    /**
     * Checks whether liblo-native-code.so is packaged without spawning :doc_engine.
     * Supports both extracted jniLibs and uncompressed mmap (useLegacyPackaging = false).
     */
    suspend fun isNativeEngineInstalled(): Boolean = withContext(Dispatchers.IO) {
        val nativeDir = context.applicationInfo.nativeLibraryDir
        if (!nativeDir.isNullOrBlank() && File(nativeDir, "liblo-native-code.so").exists()) {
            return@withContext true
        }
        val apkPaths = buildList {
            context.applicationInfo.sourceDir?.let(::add)
            context.applicationInfo.splitSourceDirs?.forEach(::add)
        }
        apkPaths.any { path ->
            runCatching {
                java.util.zip.ZipFile(path).use { zip ->
                    zip.getEntry("lib/arm64-v8a/liblo-native-code.so") != null
                }
            }.getOrDefault(false)
        }
    }

    private fun activeDocumentService(): ILokEngineService? {
        if (!hasActiveDocument) return null
        val svc = service ?: return null
        return if (svc.asBinder().isBinderAlive) svc else {
            hasActiveDocument = false
            _connectionState.value = LokConnectionState.CRASHED
            null
        }
    }

    private fun localizedEngineError(
        code: Int,
        rawError: String?,
        fallbackRu: String,
        fallbackEn: String
    ): String {
        val defaultByCode = when (code) {
            LokEngineService.ERR_LOK_NOT_BUNDLED -> CoreLocale.text(
                "Модуль просмотра офисных документов недоступен",
                "Office document engine is not available"
            )
            LokEngineService.ERR_INIT_FAILED -> CoreLocale.text(
                "Не удалось запустить движок документов",
                "Failed to initialize document engine"
            )
            LokEngineService.ERR_PASSWORD_REQUIRED -> CoreLocale.text(
                "Документ защищён паролем",
                "Document is password-protected"
            )
            LokEngineService.ERR_SAVE_FAILED -> CoreLocale.text(
                "Не удалось сохранить документ",
                "Failed to save document"
            )
            LokEngineService.ERR_CONVERT_FAILED -> CoreLocale.text(
                "Не удалось конвертировать файл",
                "Failed to convert file"
            )
            LokEngineService.ERR_OPEN_FAILED -> CoreLocale.text(
                "Не удалось открыть документ",
                "Failed to open document"
            )
            LokEngineService.ERR_INTERNAL -> CoreLocale.text(
                "Внутренняя ошибка обработки документа",
                "Internal document processing error"
            )
            else -> CoreLocale.text(fallbackRu, fallbackEn)
        }
        val trimmed = rawError?.trim().orEmpty()
        // Pass through native non-Cyrillic engine diagnostics only when detailed and non-generic
        return if (trimmed.isNotEmpty() && code == LokEngineService.ERR_NONE) trimmed else defaultByCode
    }

    suspend fun openDocument(file: File, password: String? = null): LokOpenResult = withContext(Dispatchers.IO) {
        docGeneration.incrementAndGet()
        docLifecycleMutex.withLock {
            cancelIdleReclaim()
            val svc = ensureConnected()
                ?: return@withLock LokOpenResult.Error(
                    CoreLocale.text(
                        "Не удалось подключиться к движку документов",
                        "Failed to connect to document engine"
                    )
                )
            _unoStates.value = emptyMap()
            _cursorRect.value = null
            _selectionRects.value = emptyList()
            _selectionStartHandle.value = null
            _selectionEndHandle.value = null
            val opened = runCatching { svc.openDocument(file.absolutePath, password) }.getOrDefault(false)
            if (!opened) {
                hasActiveDocument = false
                scheduleIdleReclaimIfUnused()
                val code = runCatching { svc.lastErrorCode }.getOrDefault(LokEngineService.ERR_OPEN_FAILED)
                val err = runCatching { svc.lastError }.getOrNull()
                return@withLock if (code == LokEngineService.ERR_PASSWORD_REQUIRED) {
                    LokOpenResult.PasswordRequired(wrongPassword = !password.isNullOrEmpty())
                } else {
                    LokOpenResult.Error(
                        localizedEngineError(code, err, "Не удалось открыть документ", "Failed to open document")
                    )
                }
            }
            hasActiveDocument = true
            LokOpenResult.Success(readDocumentInfo(svc))
        }
    }

    suspend fun selectPart(partIndex: Int): LokDocumentInfo? = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext null
        runCatching {
            svc.setPart(partIndex)
            readDocumentInfo(svc)
        }.getOrNull()
    }

    suspend fun refreshDocumentInfo(): LokDocumentInfo? = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext null
        runCatching { readDocumentInfo(svc) }.getOrNull()
    }

    /**
     * Lightweight part switch for tile rendering (no document info re-read).
     * The service ignores it for Writer, where setPart would jump the cursor and drop the selection.
     */
    suspend fun ensurePart(partIndex: Int) = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext
        runCatching { svc.setPart(partIndex) }
    }

    suspend fun renderTileBitmap(
        widthPx: Int,
        heightPx: Int,
        tileXTwips: Int,
        tileYTwips: Int,
        tileWidthTwips: Int,
        tileHeightTwips: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext null
        val w = widthPx.coerceIn(32, MAX_TILE_DIM_PX)
        val h = heightPx.coerceIn(32, MAX_TILE_DIM_PX)
        val byteSize = w * h * 4

        val shm = SharedMemory.create("lok_tile", byteSize)
        try {
            val ok = svc.renderTile(w, h, tileXTwips, tileYTwips, tileWidthTwips, tileHeightTwips, shm)
            if (!ok) return@withContext null
            val ro = shm.mapReadOnly()
            try {
                val bitmap = createBitmap(w, h)
                ro.position(0)
                bitmap.copyPixelsFromBuffer(ro)
                bitmap
            } finally {
                SharedMemory.unmap(ro)
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { shm.close() }
        }
    }

    suspend fun postUnoCommand(command: String, argsJson: String = "") = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext
        runCatching { svc.postUnoCommand(command, argsJson) }
    }

    suspend fun postKeyPress(charCode: Int, keyCode: Int) = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext
        runCatching {
            svc.postKeyEvent(0, charCode, keyCode)
            svc.postKeyEvent(1, charCode, keyCode)
        }
    }

    suspend fun postTap(xTwips: Int, yTwips: Int, count: Int = 1) = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext
        runCatching {
            svc.postPointerEvent(0, xTwips, yTwips, count)
            svc.postPointerEvent(1, xTwips, yTwips, count)
        }
    }

    suspend fun setTextSelection(type: Int, xTwips: Int, yTwips: Int) = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext
        runCatching { svc.setTextSelection(type, xTwips, yTwips) }
    }

    suspend fun insertText(text: String): Boolean = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext false
        runCatching { svc.insertText(text) }.getOrDefault(false)
    }

    suspend fun getSelectedText(): String = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext ""
        runCatching { svc.selectedText.orEmpty() }.getOrDefault("")
    }

    suspend fun resetSelection() = withContext(Dispatchers.IO) {
        val svc = activeDocumentService() ?: return@withContext
        runCatching { svc.resetSelection() }
        _selectionRects.value = emptyList()
        _selectionStartHandle.value = null
        _selectionEndHandle.value = null
    }

    suspend fun saveAs(outputFile: File, format: String = "", filterOptions: String = ""): Boolean =
        withContext(Dispatchers.IO) {
            val svc = activeDocumentService() ?: return@withContext false
            runCatching { svc.saveAs(outputFile.absolutePath, format, filterOptions) }.getOrDefault(false)
        }

    suspend fun convertDocument(
        inputFile: File,
        outputFile: File,
        targetFormat: String,
        password: String? = null
    ): LokConversionResult = withContext(Dispatchers.IO) {
        cancelIdleReclaim()
        activeConversions.incrementAndGet()
        try {
            val svc = ensureConnected()
                ?: return@withContext LokConversionResult.Error(
                    CoreLocale.text(
                        "Не удалось подключиться к движку документов",
                        "Failed to connect to document engine"
                    )
                )
            val ok = runCatching {
                svc.convertDocument(inputFile.absolutePath, outputFile.absolutePath, targetFormat, password)
            }.getOrDefault(false)
            if (ok) {
                LokConversionResult.Success(outputFile)
            } else {
                val code = runCatching { svc.lastErrorCode }.getOrDefault(LokEngineService.ERR_CONVERT_FAILED)
                val err = runCatching { svc.lastError }.getOrNull()
                if (code == LokEngineService.ERR_PASSWORD_REQUIRED) {
                    LokConversionResult.PasswordRequired(wrongPassword = !password.isNullOrEmpty())
                } else {
                    LokConversionResult.Error(
                        localizedEngineError(code, err, "Ошибка конвертации", "Conversion error")
                    )
                }
            }
        } finally {
            activeConversions.decrementAndGet()
            scheduleIdleReclaimIfUnused()
        }
    }

    /**
     * Non-suspending fire-and-forget close safe to call from Compose DisposableEffect.onDispose
     * (whose rememberCoroutineScope is already cancelled during disposal).
     * Captures the current document generation so a late close never destroys a newly opened document.
     */
    fun closeDocumentAsync() {
        val targetGen = docGeneration.get()
        lifecycleScope.launch {
            closeDocumentIfGeneration(targetGen)
        }
    }

    suspend fun closeDocument() {
        val targetGen = docGeneration.get()
        closeDocumentIfGeneration(targetGen)
    }

    private suspend fun closeDocumentIfGeneration(expectedGen: Int) = withContext(Dispatchers.IO) {
        docLifecycleMutex.withLock {
            if (docGeneration.get() != expectedGen) return@withLock
            hasActiveDocument = false
            _cursorRect.value = null
            _selectionRects.value = emptyList()
            _selectionStartHandle.value = null
            _selectionEndHandle.value = null
            service?.let { svc ->
                runCatching { svc.closeDocument() }
            }
            scheduleIdleReclaimIfUnused()
        }
    }

    fun disconnect() {
        lifecycleScope.launch {
            connectMutex.withLock {
                disconnectLocked()
            }
        }
    }

    private fun disconnectLocked() {
        cancelIdleReclaim()
        val (deferredToComplete, oldService, wasBound) = synchronized(bindStateLock) {
            val d = pendingConnect
            pendingConnect = null
            val s = service
            service = null
            val b = isBound
            isBound = false
            hasActiveDocument = false
            _connectionState.value = LokConnectionState.DISCONNECTED
            Triple(d, s, b)
        }
        deferredToComplete?.complete(null)
        oldService?.let { svc ->
            runCatching { svc.unregisterCallback() }
        }
        if (wasBound) {
            runCatching { context.unbindService(connection) }
        }
    }

    private fun readDocumentInfo(svc: ILokEngineService): LokDocumentInfo {
        val type = LokDocumentType.fromCode(svc.documentType)
        val parts = svc.partsCount.coerceAtLeast(1)
        val names = (0 until parts).map { idx ->
            svc.getPartName(idx).orEmpty().ifBlank {
                when (type) {
                    LokDocumentType.SPREADSHEET -> "Лист ${idx + 1}"
                    LokDocumentType.PRESENTATION -> "Слайд ${idx + 1}"
                    else -> "Часть ${idx + 1}"
                }
            }
        }
        val width = svc.documentWidthTwips.coerceAtLeast(1L)
        val height = svc.documentHeightTwips.coerceAtLeast(1L)
        val pageRects = parsePageRectangles(svc.partPageRectangles.orEmpty(), width, height)
        val encrypted = runCatching { svc.isActiveDocumentEncrypted }.getOrDefault(false)
        return LokDocumentInfo(
            type = type,
            partsCount = parts,
            partNames = names,
            widthTwips = width,
            heightTwips = height,
            pageRects = pageRects,
            isPasswordProtected = encrypted
        )
    }

    private fun parsePageRectangles(raw: String, docW: Long, docH: Long): List<LokPageRectTwips> {
        if (raw.isBlank()) {
            return listOf(LokPageRectTwips(0, 0, docW.toInt().coerceAtLeast(1), docH.toInt().coerceAtLeast(1)))
        }
        val parsed = raw.split(";").mapNotNull { entry ->
            val nums = entry.trim().split(",").mapNotNull { it.trim().toIntOrNull() }
            if (nums.size == 4 && nums[2] > 0 && nums[3] > 0) {
                LokPageRectTwips(nums[0], nums[1], nums[2], nums[3])
            } else null
        }
        return parsed.ifEmpty {
            listOf(LokPageRectTwips(0, 0, docW.toInt().coerceAtLeast(1), docH.toInt().coerceAtLeast(1)))
        }
    }

    private fun parseSingleTwipRect(raw: String?): LokPageRectTwips? {
        if (raw.isNullOrBlank() || raw.equals("EMPTY", ignoreCase = true)) return null
        val cleaned = extractRectangleField(raw)
        val nums = cleaned.split(",").mapNotNull { it.trim().toIntOrNull() }
        if (nums.size < 4) return null
        val w = nums[2].coerceAtLeast(0)
        val h = nums[3].coerceAtLeast(0)
        if (w == 0 && h == 0) return null
        return LokPageRectTwips(nums[0], nums[1], w, h)
    }

    private fun parseTwipRectList(raw: String?): List<LokPageRectTwips> {
        if (raw.isNullOrBlank() || raw.equals("EMPTY", ignoreCase = true)) return emptyList()
        val cleaned = extractRectangleField(raw)
        return cleaned.split(";").mapNotNull { entry ->
            val nums = entry.trim().split(",").mapNotNull { it.trim().toIntOrNull() }
            if (nums.size >= 4 && nums[2] > 0 && nums[3] > 0) {
                LokPageRectTwips(nums[0], nums[1], nums[2], nums[3])
            } else null
        }
    }

    /**
     * LibreOfficeKit 26.2 may emit either plain "x, y, w, h" or JSON {"rectangle": "x, y, w, h", ...}.
     */
    private fun extractRectangleField(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return trimmed
        val match = Regex("\"rectangle\"\\s*:\\s*\"([^\"]+)\"").find(trimmed)
        return match?.groupValues?.getOrNull(1)?.trim() ?: trimmed
    }

    companion object {
        const val SELECTION_START = 0
        const val SELECTION_END = 1
        const val SELECTION_RESET = 2
        private const val IDLE_RECLAIM_DELAY_MS = 75_000L
        private const val CONNECT_TIMEOUT_MS = 15_000L
        private const val MAX_TILE_DIM_PX = 2048
    }
}
