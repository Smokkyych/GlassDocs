package com.smokkych.glassdocs.core.files

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import java.io.File
import java.io.FileNotFoundException
import java.io.OutputStream

/**
 * Cancellation-safe replacement for Kotlin's [runCatching] inside coroutines.
 * Always rethrows [CancellationException] so structured concurrency is preserved.
 */
inline fun <R> suspendRunCatching(block: () -> R): Result<R> = try {
    Result.success(block())
} catch (ce: CancellationException) {
    throw ce
} catch (t: Throwable) {
    Result.failure(t)
}

/**
 * Shared lightweight language flag synced from UI ThemeRepository so non-UI modules
 * (:core:files, :engine:office, :engine:pdf) format user-facing errors in the active app language.
 */
object CoreLocale {
    @Volatile
    var isEnglish: Boolean = !java.util.Locale.getDefault().language.equals("ru", ignoreCase = true)

    fun text(ru: String, en: String): String = if (isEnglish) en else ru
}

object FileSafetyUtils {

    private val UNSAFE_NAME_CHARS = Regex("[^a-zA-Zа-яА-ЯёЁ0-9._ -]")
    private val SAFE_EXT_CHARS = Regex("[^a-zA-Z0-9]")
    private val MULTI_DOTS = Regex("\\.{2,}")

    /**
     * Strips directory traversal segments and unsafe characters from an untrusted filename
     * (e.g. OpenableColumns.DISPLAY_NAME from a third-party ContentProvider) while preserving
     * valid file extensions even for names >160 characters or containing ".." before the extension.
     */
    fun sanitizeFileName(raw: String?, fallback: String = "document"): String {
        if (raw.isNullOrBlank()) return fallback
        val leaf = raw
            .replace('\\', '/')
            .substringAfterLast('/')
            .trim()
        if (leaf.isEmpty() || leaf == "." || leaf == "..") return fallback

        val lastDot = leaf.lastIndexOf('.')
        val rawExt = if (lastDot > 0 && lastDot < leaf.lastIndex) leaf.substring(lastDot + 1) else ""
        val hasValidExt = rawExt.isNotEmpty() && rawExt.length <= 12 && rawExt.all { it.isLetterOrDigit() }

        if (hasValidExt) {
            val rawStem = leaf.substring(0, lastDot)
            val maxStemLen = (160 - 1 - rawExt.length).coerceAtLeast(1)
            val cleanedStem = rawStem
                .replace(UNSAFE_NAME_CHARS, "_")
                .replace(MULTI_DOTS, "_")
                .trim('.', ' ')
                .take(maxStemLen)
                .trimEnd('.', ' ')
            if (cleanedStem.isBlank() || cleanedStem.none { it.isLetterOrDigit() }) {
                return "${fallback.take(maxStemLen)}.$rawExt"
            }
            return "$cleanedStem.$rawExt"
        }

        val cleaned = leaf
            .replace(UNSAFE_NAME_CHARS, "_")
            .replace(MULTI_DOTS, "_")
            .trimStart('.', ' ')
            .trimEnd('.', ' ')
            .take(160)
            .trimEnd('.', ' ')
        return if (cleaned.isBlank() || cleaned.none { it.isLetterOrDigit() }) fallback else cleaned
    }

    /**
     * Opens a truncating [OutputStream] for a SAF/content URI using `"wt"`,
     * falling back to `"w"` on providers that do not support the `"t"` flag.
     */
    fun openWriteStream(resolver: ContentResolver, uri: Uri): OutputStream? {
        return try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: IllegalArgumentException) {
            resolver.openOutputStream(uri, "w")
        } catch (_: UnsupportedOperationException) {
            resolver.openOutputStream(uri, "w")
        } catch (_: FileNotFoundException) {
            resolver.openOutputStream(uri, "w")
        }
    }

    /**
     * Sanitizes the stem (without extension) of a filename for converter / PDF toolkit outputs.
     */
    fun sanitizeBaseName(raw: String?, fallback: String = "document"): String {
        val safeName = sanitizeFileName(raw, fallback)
        val stem = if ('.' in safeName) safeName.substringBeforeLast('.') else safeName
        val cleaned = stem
            .replace(UNSAFE_NAME_CHARS, "_")
            .replace("..", "_")
            .trim('.', ' ')
            .take(120)
        return if (cleaned.isBlank() || cleaned.none { it.isLetterOrDigit() }) fallback else cleaned
    }

    fun sanitizeExtension(raw: String?, fallback: String = "bin"): String {
        val cleaned = raw.orEmpty()
            .lowercase()
            .replace(SAFE_EXT_CHARS, "")
            .take(12)
        return cleaned.ifBlank { fallback }
    }

    /**
     * Builds a child [File] strictly inside [parentDir], preventing path traversal via canonical check.
     */
    fun safeChildFile(parentDir: File, rawFileName: String, fallback: String = "output"): File {
        parentDir.mkdirs()
        val safeName = sanitizeFileName(rawFileName, fallback)
        val candidate = File(parentDir, safeName)
        val parentCanonical = parentDir.canonicalPath
        val candidateCanonical = candidate.canonicalPath
        val prefix = if (parentCanonical.endsWith(File.separator)) parentCanonical else parentCanonical + File.separator
        require(candidateCanonical.startsWith(prefix)) {
            "Unsafe output path outside target directory"
        }
        return candidate
    }

    /**
     * Rejects URIs targeting GlassDocs's own private storage, proc/sys files, or own FileProvider.
     */
    fun isSafeIncomingUri(context: Context, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        return when (scheme) {
            "content" -> {
                val ownProvider = "${context.packageName}.fileprovider"
                !uri.authority.equals(ownProvider, ignoreCase = true)
            }
            "file" -> {
                val path = uri.path
                if (path.isNullOrBlank()) return false
                isSafeLocalPath(context.applicationInfo.dataDir, path)
            }
            else -> false
        }
    }

    /**
     * Pure path validator (testable on JVM) blocking private app dataDir, /proc, and /sys.
     */
    fun isSafeLocalPath(appDataDir: String?, rawPath: String): Boolean {
        if (rawPath.isBlank()) return false
        val canonical = runCatching { File(rawPath).canonicalPath }.getOrNull() ?: return false
        if (canonical == "/proc" || canonical.startsWith("/proc/")) return false
        if (canonical == "/sys" || canonical.startsWith("/sys/")) return false
        if (!appDataDir.isNullOrBlank()) {
            val dataCanonical = runCatching { File(appDataDir).canonicalPath }.getOrNull()
            if (!dataCanonical.isNullOrBlank() &&
                (canonical == dataCanonical || canonical.startsWith("$dataCanonical/"))
            ) {
                return false
            }
        }
        return true
    }
}
