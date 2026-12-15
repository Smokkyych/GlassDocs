package com.smokkych.glassdocs.core.ui

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class CustomFontEntry(
    val fileName: String,
    val displayName: String,
    val filePath: String
)

/**
 * Manages user-imported TTF/OTF font files stored permanently in app private storage
 * (`filesDir/custom_fonts/`), with streaming size enforcement, header validation,
 * and off-main-thread cached Compose FontFamily loading.
 */
class CustomFontManager(context: Context) {
    private val appContext = context.applicationContext
    private val fontsDir = File(appContext.filesDir, "custom_fonts")
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val familyCache = ConcurrentHashMap<String, FontFamily>()
    private val pendingLoads = ConcurrentHashMap.newKeySet<String>()
    private val missingFiles = ConcurrentHashMap.newKeySet<String>()
    private val fontOpMutex = Mutex()

    private val _fonts = MutableStateFlow<List<CustomFontEntry>>(emptyList())
    val fonts: StateFlow<List<CustomFontEntry>> = _fonts.asStateFlow()

    private val _fontLoadVersion = MutableStateFlow(0)
    val fontLoadVersion: StateFlow<Int> = _fontLoadVersion.asStateFlow()

    init {
        ioScope.launch {
            fontsDir.mkdirs()
            val scanned = scanFonts()
            _fonts.value = scanned
            scanned.forEach { entry -> loadFontFamilyIo(entry.fileName) }
        }
    }

    /**
     * Non-blocking O(1) lookup safe for Compose composition on the Main Thread.
     * If a custom font is not yet in memory, triggers an async load on Dispatchers.IO
     * and returns [builtIn] until ready (bumping [fontLoadVersion] once loaded).
     */
    fun resolve(builtIn: DocumentFont, customFileName: String?): FontFamily {
        if (!customFileName.isNullOrBlank()) {
            loadFontFamily(customFileName)?.let { return it }
        }
        return builtIn.toFontFamily()
    }

    fun loadFontFamily(fileName: String): FontFamily? {
        familyCache[fileName]?.let { return it }
        if (fileName in missingFiles) return null
        if (pendingLoads.add(fileName)) {
            ioScope.launch {
                try {
                    loadFontFamilyIo(fileName)
                } finally {
                    pendingLoads.remove(fileName)
                }
            }
        }
        return null
    }

    private fun loadFontFamilyIo(fileName: String): FontFamily? {
        familyCache[fileName]?.let { return it }
        val safeLeaf = File(fileName).name
        if (safeLeaf != fileName || safeLeaf.startsWith(".")) {
            missingFiles.add(fileName)
            return null
        }
        val file = File(fontsDir, safeLeaf)
        if (!file.exists() || !file.isFile) {
            missingFiles.add(fileName)
            return null
        }
        val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
        if (typeface == null) {
            missingFiles.add(fileName)
            return null
        }
        val family = FontFamily(typeface)
        missingFiles.remove(fileName)
        familyCache[fileName] = family
        _fontLoadVersion.update { it + 1 }
        return family
    }

    suspend fun importFont(uri: Uri): Result<CustomFontEntry> = withContext(Dispatchers.IO) {
        try {
            fontsDir.mkdirs()
            val rawName = queryDisplayName(uri) ?: "custom_font.ttf"
            val ext = rawName.substringAfterLast('.', "").lowercase()
            val safeExt = when (ext) {
                "ttf", "otf", "ttc" -> ext
                else -> "ttf"
            }
            val baseName = rawName.substringBeforeLast('.')
                .replace(Regex("[^a-zA-Zа-яА-ЯёЁ0-9_\\- ]"), "_")
                .trim()
                .ifBlank { "Font_${System.currentTimeMillis() % 10000}" }
                .take(40)

            val tmpFile = File(fontsDir, ".import_tmp_${System.currentTimeMillis()}.$safeExt")
            try {
                val input = appContext.contentResolver.openInputStream(uri)
                    ?: error(loc(AppLocaleState.isEnglish, "Не удалось прочитать файл шрифта", "Could not read font file"))
                var totalBytes = 0L
                input.use { inp ->
                    FileOutputStream(tmpFile).use { out ->
                        val buf = ByteArray(8192)
                        while (true) {
                            val read = inp.read(buf)
                            if (read < 0) break
                            totalBytes += read
                            require(totalBytes <= MAX_FONT_BYTES) {
                                loc(AppLocaleState.isEnglish, "Файл шрифта превышает 30 МБ", "Font file exceeds 30 MB limit")
                            }
                            out.write(buf, 0, read)
                        }
                        out.flush()
                    }
                }
                require(totalBytes >= MIN_FONT_BYTES) {
                    loc(AppLocaleState.isEnglish, "Некорректный размер файла шрифта", "Invalid font file size")
                }
                require(hasValidFontSignature(tmpFile)) {
                    loc(AppLocaleState.isEnglish, "Файл не является шрифтом TTF или OTF", "File is not a valid TTF or OTF font")
                }
                // Verify Android can actually parse the typeface before keeping it
                val parsedTypeface = Typeface.createFromFile(tmpFile)
                require(parsedTypeface != null && parsedTypeface != Typeface.DEFAULT) {
                    loc(AppLocaleState.isEnglish, "Не удалось прочитать файл шрифта", "Failed to parse font file")
                }

                fontOpMutex.withLock {
                    var targetFileName = "$baseName.$safeExt"
                    var dest = File(fontsDir, targetFileName)
                    var counter = 2
                    while (dest.exists()) {
                        targetFileName = "${baseName}_$counter.$safeExt"
                        dest = File(fontsDir, targetFileName)
                        counter++
                    }
                    if (!tmpFile.renameTo(dest)) {
                        tmpFile.copyTo(dest, overwrite = true)
                        tmpFile.delete()
                    }
                    missingFiles.remove(targetFileName)
                    familyCache[targetFileName] = FontFamily(parsedTypeface)
                    _fontLoadVersion.update { it + 1 }
                    val updated = scanFonts()
                    _fonts.value = updated
                    Result.success(updated.first { it.fileName == targetFileName })
                }
            } finally {
                if (tmpFile.exists()) tmpFile.delete()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun deleteFont(fileName: String) {
        familyCache.remove(fileName)
        missingFiles.add(fileName)
        _fonts.update { list -> list.filterNot { it.fileName == fileName } }
        _fontLoadVersion.update { it + 1 }
        ioScope.launch {
            fontOpMutex.withLock {
                val safeLeaf = File(fileName).name
                if (safeLeaf == fileName && !safeLeaf.startsWith(".")) {
                    runCatching { File(fontsDir, safeLeaf).delete() }
                }
                _fonts.value = scanFonts()
            }
        }
    }

    private fun scanFonts(): List<CustomFontEntry> {
        val files = fontsDir.listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && !it.name.startsWith(".") }
            .sortedBy { it.name.lowercase() }
            .map { file ->
                CustomFontEntry(
                    fileName = file.name,
                    displayName = file.name.substringBeforeLast('.').replace('_', ' '),
                    filePath = file.absolutePath
                )
            }
    }

    private fun queryDisplayName(uri: Uri): String? {
        runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun hasValidFontSignature(file: File): Boolean {
        val header = ByteArray(4)
        val read = file.inputStream().use { it.read(header) }
        if (read < 4) return false
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        val isTtf = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
        val ascii = String(header, Charsets.US_ASCII)
        return isTtf || ascii == "OTTO" || ascii == "true" || ascii == "ttcf"
    }

    companion object {
        private const val MIN_FONT_BYTES = 1024L
        private const val MAX_FONT_BYTES = 30L * 1024L * 1024L
    }
}

val LocalCustomFontManager = staticCompositionLocalOf<CustomFontManager?> { null }
