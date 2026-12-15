package com.smokkych.glassdocs.engine.office

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.Process
import android.os.SharedMemory
import android.util.Log
import org.libreoffice.kit.DirectBufferAllocator
import org.libreoffice.kit.Document
import org.libreoffice.kit.LibreOfficeKit
import org.libreoffice.kit.Office
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Isolated Android service running inside android:process=":doc_engine".
 * Hosts the single-threaded LibreOfficeKit 26.2 C++ engine so OOM or native faults
 * in large/corrupted Office documents never crash the main GlassDocs UI process.
 */
class LokEngineService : Service() {

    private val lokExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "lok-native-thread").apply { isDaemon = true }
    }

    @Volatile
    private var callback: ILokEngineCallback? = null

    @Volatile
    private var nativeLoaded: Boolean = false

    private var office: Office? = null
    private var activeDocument: Document? = null
    @Volatile
    private var activeDocumentPasswordProtected: Boolean = false
    private var reusableTileBuffer: ByteBuffer? = null
    private var reusableTileCapacity: Int = 0

    @Volatile
    private var lastErrorMsg: String = ""

    @Volatile
    private var lastErrCode: Int = ERR_NONE

    override fun onCreate() {
        super.onCreate()
        nativeLoaded = runCatching { LibreOfficeKit.isNativeLoaded() }.getOrDefault(false)
        Log.i(TAG, "LokEngineService created, nativeLoaded=$nativeLoaded")
    }

    private fun <T> runOnLok(defaultValue: T, block: () -> T): T {
        if (lokExecutor.isShutdown) return defaultValue
        return try {
            lokExecutor.submit(Callable { block() }).get()
        } catch (t: Throwable) {
            Log.e(TAG, "LOK task failed", t)
            lastErrorMsg = t.cause?.localizedMessage ?: t.localizedMessage ?: "Ошибка движка LibreOfficeKit"
            lastErrCode = ERR_INTERNAL
            defaultValue
        }
    }

    private fun postToLok(block: () -> Unit) {
        if (lokExecutor.isShutdown) return
        runCatching {
            lokExecutor.execute {
                runCatching(block)
            }
        }
    }

    private fun ensureOfficeInitialized(): Office? {
        office?.let { return it }
        if (!nativeLoaded) {
            lastErrCode = ERR_LOK_NOT_BUNDLED
            lastErrorMsg = "Нативный движок LibreOfficeKit не установлен."
            return null
        }

        unpackRuntimeAssetsIfNeeded()

        val dataDir = applicationInfo.dataDir
        File(dataDir, "cache/fontconfig").mkdirs()
        runCatching {
            LibreOfficeKit.putenv("FONTCONFIG_FILE=$dataDir/etc/fonts/fonts.conf")
        }

        val ok = LibreOfficeKit.init(applicationContext)
        if (!ok) {
            lastErrCode = ERR_INIT_FAILED
            lastErrorMsg = "Не удалось инициализировать LibreOfficeKit."
            return null
        }

        val handle = LibreOfficeKit.getLibreOfficeKitHandle()
        if (handle == null) {
            lastErrCode = ERR_INIT_FAILED
            lastErrorMsg = "Не получен указатель LibreOfficeKit."
            return null
        }

        val instance = Office(handle).apply {
            setOptionalFeatures(Document.LOK_FEATURE_DOCUMENT_PASSWORD)
        }
        office = instance
        Log.i(TAG, "LibreOfficeKit Office initialized successfully")
        return instance
    }

    private fun computeUnpackSignature(): String {
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
        }.getOrNull()
        val versionCode = pkgInfo?.longVersionCode ?: 0L
        val lastUpdate = pkgInfo?.lastUpdateTime ?: 0L
        return "$LOK_ASSET_VERSION:$versionCode:$lastUpdate"
    }

    private fun unpackRuntimeAssetsIfNeeded() {
        val dataDir = File(applicationInfo.dataDir)
        val marker = File(dataDir, UNPACK_MARKER)
        val expectedSig = computeUnpackSignature()
        if (marker.exists() && runCatching { marker.readText().trim() }.getOrNull() == expectedSig) {
            return
        }

        Log.i(TAG, "Unpacking LibreOfficeKit runtime assets into ${dataDir.absolutePath}")
        unpackAssetTree("unpack", dataDir, dataDir.absolutePath)
        val tmpMarker = File(dataDir, "$UNPACK_MARKER.tmp")
        runCatching {
            tmpMarker.writeText(expectedSig)
            if (!tmpMarker.renameTo(marker)) {
                tmpMarker.copyTo(marker, overwrite = true)
                tmpMarker.delete()
            }
        }.onFailure {
            runCatching { tmpMarker.delete() }
        }
    }

    @SuppressLint("SdCardPath")
    private fun unpackAssetTree(assetPath: String, targetRoot: File, dataDirPath: String) {
        val children = assets.list(assetPath) ?: emptyArray()
        if (children.isEmpty()) {
            // Leaf file: strip leading "unpack/" prefix
            val relPath = assetPath.removePrefix("unpack/")
            val destFile = File(targetRoot, relPath)
            destFile.parentFile?.mkdirs()

            if (relPath == "etc/fonts/fonts.conf") {
                val raw = assets.open(assetPath).bufferedReader().use { it.readText() }
                val patched = raw
                    .replace(
                        "/data/data/org.documentfoundation.libreoffice/fontconfig",
                        "$dataDirPath/cache/fontconfig"
                    )
                    .replace(
                        "<dir>/system/fonts</dir>",
                        "<dir>/system/fonts</dir>\n\t<dir>$dataDirPath/user/fonts</dir>"
                    )
                destFile.writeText(patched)
            } else {
                assets.open(assetPath).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        } else {
            for (child in children) {
                unpackAssetTree("$assetPath/$child", targetRoot, dataDirPath)
            }
        }
    }

    private fun ensureTileBuffer(requiredBytes: Int): ByteBuffer {
        val existing = reusableTileBuffer
        if (existing != null && reusableTileCapacity >= requiredBytes) {
            existing.clear()
            existing.limit(requiredBytes)
            return existing
        }
        val allocSize = maxOf(requiredBytes, 2 * 1024 * 1024)
        val fresh = DirectBufferAllocator.allocate(allocSize)
        reusableTileBuffer = fresh
        reusableTileCapacity = allocSize
        fresh.limit(requiredBytes)
        return fresh
    }

    private data class LoadedLokDoc(
        val document: Document,
        val passwordProtected: Boolean
    )

    private fun loadLokDocument(
        off: Office,
        filePath: String,
        password: String?
    ): LoadedLokDoc? {
        var passwordRequested = false
        var passwordAttempted = false

        off.setMessageCallback { signalNumber, payload ->
            if (signalNumber == Document.CALLBACK_DOCUMENT_PASSWORD ||
                signalNumber == Document.CALLBACK_DOCUMENT_PASSWORD_TO_MODIFY
            ) {
                passwordRequested = true
                if (!password.isNullOrEmpty() && !passwordAttempted) {
                    passwordAttempted = true
                    off.setDocumentPassword(payload, password)
                } else {
                    // Always reply with null to avoid blocking LOK forever
                    off.setDocumentPassword(payload, null)
                }
            }
        }

        val url = File(filePath).toURI().toASCIIString()
        val doc = off.documentLoad(url)
        if (doc == null) {
            if (passwordRequested) {
                lastErrCode = ERR_PASSWORD_REQUIRED
                lastErrorMsg = if (passwordAttempted) "Неверный пароль документа" else "Документ защищён паролем"
            } else {
                lastErrCode = ERR_OPEN_FAILED
                lastErrorMsg = off.error?.takeIf { it.isNotBlank() } ?: "Не удалось открыть документ"
            }
            return null
        }
        lastErrCode = ERR_NONE
        lastErrorMsg = ""
        return LoadedLokDoc(doc, passwordRequested)
    }

    private val binder = object : ILokEngineService.Stub() {

        override fun isNativeEngineInstalled(): Boolean = nativeLoaded

        override fun registerCallback(cb: ILokEngineCallback?) {
            callback = cb
        }

        override fun unregisterCallback() {
            callback = null
        }

        override fun openDocument(filePath: String?, password: String?): Boolean {
            if (filePath.isNullOrBlank()) {
                lastErrCode = ERR_OPEN_FAILED
                lastErrorMsg = "Empty file path"
                return false
            }
            return runOnLok(false) {
                activeDocument?.let { old ->
                    runCatching { old.destroy() }
                    activeDocument = null
                }
                activeDocumentPasswordProtected = false
                val off = ensureOfficeInitialized() ?: return@runOnLok false
                val loaded = loadLokDocument(off, filePath, password) ?: return@runOnLok false
                val doc = loaded.document
                activeDocumentPasswordProtected = loaded.passwordProtected

                doc.setMessageCallback { signalNumber, payload ->
                    when (signalNumber) {
                        Document.CALLBACK_INVALIDATE_TILES -> {
                            runCatching { callback?.onTilesInvalidated(payload ?: "EMPTY") }
                        }
                        Document.CALLBACK_DOCUMENT_SIZE_CHANGED -> {
                            runCatching {
                                callback?.onDocumentReady(
                                    doc.parts,
                                    doc.documentWidth,
                                    doc.documentHeight
                                )
                            }
                        }
                        Document.CALLBACK_STATE_CHANGED -> {
                            val parts = payload?.split("=", limit = 2)
                            if (parts != null && parts.size == 2) {
                                runCatching { callback?.onStateChanged(parts[0], parts[1]) }
                            }
                        }
                        Document.CALLBACK_INVALIDATE_VISIBLE_CURSOR,
                        Document.CALLBACK_CELL_CURSOR -> {
                            runCatching { callback?.onCursorChanged(payload.orEmpty()) }
                        }
                        Document.CALLBACK_CURSOR_VISIBLE -> {
                            if (payload.equals("false", ignoreCase = true)) {
                                runCatching { callback?.onCursorChanged("EMPTY") }
                            }
                        }
                        Document.CALLBACK_TEXT_SELECTION -> {
                            runCatching { callback?.onTextSelectionChanged(payload.orEmpty()) }
                        }
                        Document.CALLBACK_TEXT_SELECTION_START -> {
                            runCatching { callback?.onTextSelectionStartChanged(payload.orEmpty()) }
                        }
                        Document.CALLBACK_TEXT_SELECTION_END -> {
                            runCatching { callback?.onTextSelectionEndChanged(payload.orEmpty()) }
                        }
                    }
                }

                doc.initializeForRendering()
                activeDocument = doc
                runCatching {
                    callback?.onDocumentReady(doc.parts, doc.documentWidth, doc.documentHeight)
                }
                true
            }
        }

        override fun getDocumentType(): Int = runOnLok(Document.DOCTYPE_OTHER) {
            activeDocument?.documentType ?: Document.DOCTYPE_OTHER
        }

        override fun getPartsCount(): Int = runOnLok(0) {
            activeDocument?.parts ?: 0
        }

        override fun getCurrentPart(): Int = runOnLok(0) {
            activeDocument?.part ?: 0
        }

        override fun setPart(partIndex: Int) {
            runOnLok(Unit) {
                val doc = activeDocument ?: return@runOnLok
                // Writer is one continuous twips canvas; its setPart() jumps the cursor to the page
                // start and kills the text selection, so never call it for text documents.
                if (doc.documentType == Document.DOCTYPE_TEXT) return@runOnLok
                if (partIndex in 0 until doc.parts && doc.part != partIndex) {
                    doc.part = partIndex
                }
            }
        }

        override fun getPartName(partIndex: Int): String = runOnLok("") {
            val doc = activeDocument ?: return@runOnLok ""
            if (partIndex in 0 until doc.parts) doc.getPartName(partIndex).orEmpty() else ""
        }

        override fun getDocumentWidthTwips(): Long = runOnLok(0L) {
            activeDocument?.documentWidth ?: 0L
        }

        override fun getDocumentHeightTwips(): Long = runOnLok(0L) {
            activeDocument?.documentHeight ?: 0L
        }

        override fun getPartPageRectangles(): String = runOnLok("") {
            activeDocument?.partPageRectangles.orEmpty()
        }

        override fun renderTile(
            widthPx: Int,
            heightPx: Int,
            tileXTwips: Int,
            tileYTwips: Int,
            tileWidthTwips: Int,
            tileHeightTwips: Int,
            targetBuffer: SharedMemory?
        ): Boolean {
            if (targetBuffer == null) return false
            try {
                if (widthPx !in 1..MAX_TILE_DIM_PX || heightPx !in 1..MAX_TILE_DIM_PX ||
                    tileWidthTwips <= 0 || tileHeightTwips <= 0
                ) {
                    return false
                }
                val byteSizeLong = widthPx.toLong() * heightPx.toLong() * 4L
                if (byteSizeLong <= 0L || byteSizeLong > Int.MAX_VALUE.toLong()) {
                    return false
                }
                val byteSize = byteSizeLong.toInt()
                return runOnLok(false) {
                    val doc = activeDocument ?: return@runOnLok false
                    if (targetBuffer.size < byteSize) return@runOnLok false
                    val directBuf = ensureTileBuffer(byteSize)
                    directBuf.clear()
                    directBuf.limit(byteSize)
                    doc.paintTile(
                        directBuf,
                        widthPx,
                        heightPx,
                        tileXTwips,
                        tileYTwips,
                        tileWidthTwips,
                        tileHeightTwips
                    )
                    directBuf.position(0)
                    directBuf.limit(byteSize)

                    val mapped = targetBuffer.mapReadWrite()
                    try {
                        mapped.position(0)
                        mapped.put(directBuf)
                    } finally {
                        SharedMemory.unmap(mapped)
                    }
                    true
                }
            } finally {
                runCatching { targetBuffer.close() }
            }
        }

        override fun postUnoCommand(command: String?, argsJson: String?) {
            if (command.isNullOrBlank()) return
            postToLok {
                activeDocument?.postUnoCommand(command, argsJson ?: "", false)
            }
        }

        override fun postKeyEvent(type: Int, charCode: Int, keyCode: Int) {
            postToLok {
                activeDocument?.postKeyEvent(type, charCode, keyCode)
            }
        }

        override fun postPointerEvent(type: Int, xTwips: Int, yTwips: Int, count: Int) {
            postToLok {
                activeDocument?.postMouseEvent(
                    type,
                    xTwips,
                    yTwips,
                    count.coerceAtLeast(1),
                    Document.MOUSE_BUTTON_LEFT,
                    Document.KEYBOARD_MODIFIER_NONE
                )
            }
        }

        override fun setTextSelection(type: Int, xTwips: Int, yTwips: Int) {
            postToLok {
                activeDocument?.setTextSelection(type, xTwips, yTwips)
            }
        }

        override fun insertText(text: String?): Boolean {
            if (text.isNullOrEmpty()) return false
            return runOnLok(false) {
                val doc = activeDocument ?: return@runOnLok false
                var i = 0
                while (i < text.length) {
                    val cp = text.codePointAt(i)
                    i += Character.charCount(cp)
                    when (cp) {
                        '\r'.code -> Unit
                        '\n'.code -> {
                            doc.postKeyEvent(Document.KEY_EVENT_PRESS, 0, LOK_KEY_RETURN)
                            doc.postKeyEvent(Document.KEY_EVENT_RELEASE, 0, LOK_KEY_RETURN)
                        }
                        else -> {
                            doc.postKeyEvent(Document.KEY_EVENT_PRESS, cp, 0)
                            doc.postKeyEvent(Document.KEY_EVENT_RELEASE, cp, 0)
                        }
                    }
                }
                true
            }
        }

        override fun getSelectedText(): String = runOnLok("") {
            activeDocument?.getTextSelection("text/plain;charset=utf-8").orEmpty()
        }

        override fun resetSelection() {
            postToLok {
                activeDocument?.resetSelection()
            }
        }

        override fun isActiveDocumentEncrypted(): Boolean = activeDocumentPasswordProtected

        private fun isAllowedOutputFile(file: File): Boolean = runCatching {
            val cacheCanonical = cacheDir.canonicalPath
            val prefix = if (cacheCanonical.endsWith(File.separator)) cacheCanonical else cacheCanonical + File.separator
            file.canonicalPath.startsWith(prefix)
        }.getOrDefault(false)

        override fun saveAs(outputPath: String?, format: String?, filterOptions: String?): Boolean {
            if (outputPath.isNullOrBlank()) {
                lastErrCode = ERR_SAVE_FAILED
                lastErrorMsg = "Empty output path"
                return false
            }
            return runOnLok(false) {
                val doc = activeDocument ?: return@runOnLok false
                val outFile = File(outputPath)
                if (!isAllowedOutputFile(outFile)) {
                    lastErrCode = ERR_SAVE_FAILED
                    lastErrorMsg = "Недопустимый путь сохранения"
                    return@runOnLok false
                }
                val parent = outFile.parentFile
                parent?.mkdirs()
                val extSuffix = outFile.extension.takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
                val tmpFile = File(parent, ".lok_save_${System.nanoTime()}$extSuffix")
                try {
                    val url = tmpFile.toURI().toASCIIString()
                    doc.saveAs(url, format.orEmpty(), filterOptions.orEmpty())
                    val ok = tmpFile.exists() && tmpFile.length() > 0L
                    if (!ok) {
                        runCatching { tmpFile.delete() }
                        lastErrCode = ERR_SAVE_FAILED
                        lastErrorMsg = office?.error?.takeIf { it.isNotBlank() } ?: "Не удалось сохранить документ"
                        return@runOnLok false
                    }
                    if (!tmpFile.renameTo(outFile)) {
                        tmpFile.copyTo(outFile, overwrite = true)
                        tmpFile.delete()
                    }
                    true
                } catch (t: Throwable) {
                    runCatching { tmpFile.delete() }
                    lastErrCode = ERR_SAVE_FAILED
                    lastErrorMsg = t.localizedMessage ?: "Не удалось сохранить документ"
                    false
                }
            }
        }

        override fun convertDocument(
            inputPath: String?,
            outputPath: String?,
            targetFormat: String?,
            password: String?
        ): Boolean {
            if (inputPath.isNullOrBlank() || outputPath.isNullOrBlank() || targetFormat.isNullOrBlank()) {
                lastErrCode = ERR_CONVERT_FAILED
                lastErrorMsg = "Invalid conversion arguments"
                return false
            }
            return runOnLok(false) {
                val outFile = File(outputPath)
                if (!isAllowedOutputFile(outFile)) {
                    lastErrCode = ERR_CONVERT_FAILED
                    lastErrorMsg = "Недопустимый путь конвертации"
                    return@runOnLok false
                }
                val off = ensureOfficeInitialized() ?: return@runOnLok false
                val loaded = loadLokDocument(off, inputPath, password) ?: return@runOnLok false
                val tempDoc = loaded.document
                try {
                    outFile.parentFile?.mkdirs()
                    if (outFile.exists()) outFile.delete()
                    val url = outFile.toURI().toASCIIString()
                    tempDoc.saveAs(url, targetFormat, "")
                    val ok = outFile.exists() && outFile.length() > 0L
                    if (!ok) {
                        if (outFile.exists()) runCatching { outFile.delete() }
                        lastErrCode = ERR_CONVERT_FAILED
                        lastErrorMsg = off.error?.takeIf { it.isNotBlank() } ?: "Не удалось конвертировать файл"
                    }
                    ok
                } finally {
                    runCatching { tempDoc.destroy() }
                }
            }
        }

        override fun getLastError(): String = lastErrorMsg

        override fun getLastErrorCode(): Int = lastErrCode

        override fun closeDocument() {
            activeDocumentPasswordProtected = false
            postToLok {
                activeDocument?.let { old ->
                    runCatching { old.destroy() }
                    activeDocument = null
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onUnbind(intent: Intent?): Boolean {
        // When main :app unbinds after idle timeout, let onDestroy terminate :doc_engine completely
        // so 100% of LibreOfficeKit C++ native heap is returned to Android.
        return false
    }

    override fun onDestroy() {
        callback = null
        activeDocumentPasswordProtected = false
        val hadOffice = office != null
        runCatching {
            lokExecutor.submit {
                runCatching { activeDocument?.destroy() }
                activeDocument = null
                runCatching { office?.destroy() }
                office = null
            }.get(DESTROY_WAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
        lokExecutor.shutdownNow()
        super.onDestroy()
        if (hadOffice) {
            Log.i(TAG, "Terminating :doc_engine process after unbind to reclaim native RAM")
            Process.killProcess(Process.myPid())
        }
    }

    companion object {
        private const val TAG = "LokEngineService"
        private const val LOK_ASSET_VERSION = "26.2.7.5"
        private const val UNPACK_MARKER = ".lok_unpacked_meta"
        private const val LOK_KEY_RETURN = 1280
        private const val MAX_TILE_DIM_PX = 4096
        private const val DESTROY_WAIT_TIMEOUT_MS = 1_500L

        const val ERR_NONE = 0
        const val ERR_LOK_NOT_BUNDLED = 1001
        const val ERR_INIT_FAILED = 1002
        const val ERR_OPEN_FAILED = 1003
        const val ERR_PASSWORD_REQUIRED = 1004
        const val ERR_SAVE_FAILED = 1005
        const val ERR_CONVERT_FAILED = 1006
        const val ERR_INTERNAL = 1099
    }
}
