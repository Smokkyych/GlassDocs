package com.smokkych.glassdocs.core.files

import android.net.Uri
import androidx.core.net.toUri
import java.io.File

enum class DocumentCategory {
    ALL, WORD, EXCEL, PPT, PDF, TEXT
}

enum class DocumentFormat(
    val extension: String,
    val mimeType: String,
    val category: DocumentCategory,
    val isOffice: Boolean = false
) {
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", DocumentCategory.WORD, true),
    DOC("doc", "application/msword", DocumentCategory.WORD, true),
    ODT("odt", "application/vnd.oasis.opendocument.text", DocumentCategory.WORD, true),
    RTF("rtf", "application/rtf", DocumentCategory.WORD, true),

    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", DocumentCategory.EXCEL, true),
    XLS("xls", "application/vnd.ms-excel", DocumentCategory.EXCEL, true),
    ODS("ods", "application/vnd.oasis.opendocument.spreadsheet", DocumentCategory.EXCEL, true),
    CSV("csv", "text/csv", DocumentCategory.EXCEL, false),

    PPTX("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", DocumentCategory.PPT, true),
    PPT("ppt", "application/vnd.ms-powerpoint", DocumentCategory.PPT, true),
    ODP("odp", "application/vnd.oasis.opendocument.presentation", DocumentCategory.PPT, true),

    PDF("pdf", "application/pdf", DocumentCategory.PDF, false),

    MD("md", "text/markdown", DocumentCategory.TEXT, false),
    TXT("txt", "text/plain", DocumentCategory.TEXT, false),
    JSON("json", "application/json", DocumentCategory.TEXT, false),
    XML("xml", "application/xml", DocumentCategory.TEXT, false),
    CODE("txt", "text/plain", DocumentCategory.TEXT, false),
    UNKNOWN("", "application/octet-stream", DocumentCategory.ALL, false);

    /** True for plain text, markdown, code, and CSV opened in the native text viewer/editor. */
    val isTextEditable: Boolean
        get() = category == DocumentCategory.TEXT || this == CSV

    companion object {
        private val codeExtensions = setOf(
            "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx",
            "c", "cpp", "h", "hpp", "rs", "go", "sh", "yaml", "yml",
            "toml", "gradle", "html", "css", "sql", "ini", "conf", "log"
        )

        val allSupportedExtensions: Set<String> = buildSet {
            entries.filter { it.extension.isNotEmpty() }.forEach { add(it.extension) }
            addAll(codeExtensions)
            add("markdown")
        }

        fun fromFileName(name: String, mimeType: String? = null): DocumentFormat {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                ext == "docx" -> DOCX
                ext == "doc" -> DOC
                ext == "odt" -> ODT
                ext == "rtf" -> RTF
                ext == "xlsx" -> XLSX
                ext == "xls" -> XLS
                ext == "ods" -> ODS
                ext == "csv" -> CSV
                ext == "pptx" -> PPTX
                ext == "ppt" -> PPT
                ext == "odp" -> ODP
                ext == "pdf" -> PDF
                ext == "md" || ext == "markdown" -> MD
                ext == "txt" -> TXT
                ext == "json" -> JSON
                ext == "xml" -> XML
                ext in codeExtensions -> CODE
                mimeType != null -> fromMimeType(mimeType)
                else -> UNKNOWN
            }
        }

        fun fromMimeType(mime: String): DocumentFormat {
            val normalized = mime.substringBefore(';').trim().lowercase()
            return when (normalized) {
                DOCX.mimeType -> DOCX
                DOC.mimeType -> DOC
                ODT.mimeType -> ODT
                RTF.mimeType, "text/rtf" -> RTF
                XLSX.mimeType -> XLSX
                XLS.mimeType -> XLS
                ODS.mimeType -> ODS
                "text/csv", "text/comma-separated-values" -> CSV
                PPTX.mimeType -> PPTX
                PPT.mimeType -> PPT
                ODP.mimeType -> ODP
                PDF.mimeType -> PDF
                "text/markdown", "text/x-markdown" -> MD
                "application/json" -> JSON
                "application/xml", "text/xml" -> XML
                "text/plain" -> TXT
                else -> if (normalized.startsWith("text/")) TXT else UNKNOWN
            }
        }
    }
}

sealed class DocumentSource {
    abstract val rawId: String

    data class LocalFile(val path: String) : DocumentSource() {
        override val rawId: String = "file://$path"
        fun asFile(): File = File(path)
    }

    data class ContentUri(val uriString: String) : DocumentSource() {
        override val rawId: String = uriString
        fun asUri(): Uri = uriString.toUri()
    }

    companion object {
        fun parse(raw: String): DocumentSource =
            if (raw.startsWith("file://")) LocalFile(raw.removePrefix("file://"))
            else if (raw.startsWith("/")) LocalFile(raw)
            else ContentUri(raw)
    }
}

data class DocumentItem(
    val id: String,
    val source: DocumentSource,
    val displayName: String,
    val format: DocumentFormat,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val lastOpenedMs: Long = 0L,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val isFavorite: Boolean = false,
    val favoriteFolderId: String? = null,
    val originLabel: String = ""
) {
    /**
     * Human-friendly uppercase format badge label.
     * For generic CODE / UNKNOWN entries uses the real file extension (e.g. LOG, PY, YAML) instead of TXT.
     */
    fun badgeLabel(): String {
        val rawExt = displayName.substringAfterLast('.', "")
            .takeIf { displayName.contains('.') && it.length in 1..5 && it.all { ch -> ch.isLetterOrDigit() } }
        return when (format) {
            DocumentFormat.CODE, DocumentFormat.UNKNOWN ->
                (rawExt ?: format.extension).uppercase().take(4).ifBlank { "DOC" }
            else ->
                format.extension.uppercase().take(4).ifBlank { "DOC" }
        }
    }
}

private val PERCENT_UTF8_RUN = Regex("(?:%[0-9A-Fa-f]{2})+")

internal fun decodeUriUtf8(raw: String): String =
    PERCENT_UTF8_RUN.replace(raw) { match ->
        val s = match.value
        val bytes = ByteArray(s.length / 3)
        for (i in bytes.indices) {
            bytes[i] = s.substring(i * 3 + 1, i * 3 + 3).toInt(16).toByte()
        }
        String(bytes, Charsets.UTF_8)
    }.lowercase()

/**
 * Merges recents (prioritized) and auto-scanned device documents while deduplicating:
 * 1) Identical IDs or normalized LocalFile paths (/sdcard/ == /storage/emulated/0/).
 * 2) ContentUri entries matching a LocalFile by decoded UTF-8 URI folder+name path,
 *    or unambiguous exact (name, format, size) without conflicting folder hints.
 * Two distinct files in different folders are never collapsed.
 */
@android.annotation.SuppressLint("SdCardPath")
fun mergeLibraryDocuments(
    recents: List<DocumentItem>,
    scanned: List<DocumentItem>
): List<DocumentItem> {
    data class ContentKey(val nameLower: String, val format: DocumentFormat, val sizeBytes: Long)
    data class NameKey(val nameLower: String, val format: DocumentFormat)

    fun normalizeLocalPath(path: String): String {
        val cleaned = path.replace('\\', '/').replace(Regex("/+"), "/").trimEnd('/')
        val canonical = when {
            cleaned.startsWith("/sdcard/") -> "/storage/emulated/0/" + cleaned.removePrefix("/sdcard/")
            cleaned == "/sdcard" -> "/storage/emulated/0"
            else -> cleaned
        }
        return canonical.lowercase()
    }

    fun extractUriFolderHint(uriString: String, displayName: String): String? {
        val decoded = decodeUriUtf8(uriString).substringBefore('?').substringBefore('#').trimEnd('/')
        val nameLower = displayName.lowercase()
        val slashSuffix = "/$nameLower"
        if (decoded.endsWith(slashSuffix)) {
            val prefix = decoded.dropLast(slashSuffix.length)
            val parent = prefix.substringAfterLast('/').substringAfterLast(':').trim()
            if (parent.isNotEmpty() && parent !in setOf("document", "file", "tree", "media", "external", "raw")) {
                return parent
            }
        }
        return null
    }

    fun extractUriAuthorityFolderHint(uriString: String): String? {
        val lower = uriString.lowercase()
        val authority = lower.substringAfter("content://", "").substringBefore('/')
        return when {
            authority.contains("downloads") -> "download"
            else -> null
        }
    }

    fun DocumentItem.folderHint(): String? = when (source) {
        is DocumentSource.LocalFile -> originLabel.ifBlank { File(source.path).parentFile?.name.orEmpty() }
            .trim()
            .lowercase()
            .takeIf { it.isNotEmpty() }
        is DocumentSource.ContentUri -> originLabel.trim().lowercase().takeIf { it.isNotEmpty() }
            ?: extractUriFolderHint(source.uriString, displayName)
    }

    fun foldersConflict(a: String?, b: String?): Boolean =
        a != null && b != null && a != b

    fun DocumentItem.contentKey(): ContentKey? =
        if (sizeBytes > 0L) ContentKey(displayName.lowercase(), format, sizeBytes) else null

    fun DocumentItem.nameKey(): NameKey = NameKey(displayName.lowercase(), format)

    fun mergeMetadata(primary: DocumentItem, secondary: DocumentItem): DocumentItem = primary.copy(
        sizeBytes = if (primary.sizeBytes > 0L) primary.sizeBytes else secondary.sizeBytes,
        lastModifiedMs = maxOf(primary.lastModifiedMs, secondary.lastModifiedMs),
        lastOpenedMs = maxOf(primary.lastOpenedMs, secondary.lastOpenedMs),
        lastPage = if (primary.lastPage > 0) primary.lastPage else secondary.lastPage,
        totalPages = maxOf(primary.totalPages, secondary.totalPages),
        isFavorite = primary.isFavorite || secondary.isFavorite,
        favoriteFolderId = primary.favoriteFolderId ?: secondary.favoriteFolderId,
        originLabel = primary.originLabel.ifBlank { secondary.originLabel }
    )

    val result = mutableListOf<DocumentItem>()
    val seenIds = hashSetOf<String>()
    val seenLocalPaths = hashMapOf<String, Int>()
    val seenContentKeyIndices = hashMapOf<ContentKey, MutableList<Int>>()
    val contentUriIndicesByName = hashMapOf<NameKey, MutableList<Int>>()

    fun registerIndex(doc: DocumentItem, idx: Int) {
        if (doc.source is DocumentSource.LocalFile) {
            seenLocalPaths.putIfAbsent(normalizeLocalPath(doc.source.path), idx)
        } else if (doc.source is DocumentSource.ContentUri) {
            contentUriIndicesByName.getOrPut(doc.nameKey()) { mutableListOf() }.add(idx)
        }
        doc.contentKey()?.let { seenContentKeyIndices.getOrPut(it) { mutableListOf() }.add(idx) }
    }

    for (doc in recents) {
        if (!seenIds.add(doc.id)) continue

        if (doc.source is DocumentSource.LocalFile) {
            val normPath = normalizeLocalPath(doc.source.path)
            val existingLocal = seenLocalPaths[normPath]
            if (existingLocal != null) {
                result[existingLocal] = mergeMetadata(result[existingLocal], doc)
                continue
            }
        }

        val key = doc.contentKey()
        if (key != null) {
            val docFolder = doc.folderHint()
            val existingIdx = seenContentKeyIndices[key]?.firstOrNull { idx ->
                val existing = result[idx]
                val involvesContentUri = doc.source is DocumentSource.ContentUri ||
                    existing.source is DocumentSource.ContentUri
                val favCompatible = existing.favoriteFolderId == doc.favoriteFolderId ||
                    existing.favoriteFolderId == null ||
                    doc.favoriteFolderId == null
                involvesContentUri && favCompatible && !foldersConflict(existing.folderHint(), docFolder)
            }
            if (existingIdx != null) {
                result[existingIdx] = mergeMetadata(result[existingIdx], doc)
                continue
            }
        }

        val idx = result.size
        result.add(doc)
        registerIndex(doc, idx)
    }

    // Precompute scanned counts & folders per ContentKey so ambiguous opaque ContentUris never mis-merge
    val scannedSizeCounts = hashMapOf<ContentKey, Int>()
    val scannedFoldersByKey = hashMapOf<ContentKey, MutableSet<String>>()
    for (doc in scanned) {
        val ck = doc.contentKey() ?: continue
        scannedSizeCounts[ck] = (scannedSizeCounts[ck] ?: 0) + 1
        doc.folderHint()?.let { scannedFoldersByKey.getOrPut(ck) { hashSetOf() }.add(it) }
    }

    val matchedContentUriIndices = hashSetOf<Int>()

    for (doc in scanned) {
        if (!seenIds.add(doc.id)) continue

        if (doc.source is DocumentSource.LocalFile) {
            val normPath = normalizeLocalPath(doc.source.path)
            val existingLocal = seenLocalPaths[normPath]
            if (existingLocal != null) {
                val existing = result[existingLocal]
                result[existingLocal] = existing.copy(
                    sizeBytes = if (doc.sizeBytes > 0L) doc.sizeBytes else existing.sizeBytes,
                    lastModifiedMs = maxOf(existing.lastModifiedMs, doc.lastModifiedMs),
                    isFavorite = existing.isFavorite || doc.isFavorite,
                    favoriteFolderId = existing.favoriteFolderId ?: doc.favoriteFolderId,
                    originLabel = existing.originLabel.ifBlank { doc.originLabel }
                )
                continue
            }
        }

        val docFolder = doc.folderHint()
        val docContentKey = doc.contentKey()
        val candidates = contentUriIndicesByName[doc.nameKey()]
        val matchedIdx = candidates?.firstOrNull { idx ->
            if (idx in matchedContentUriIndices) return@firstOrNull false
            val existing = result[idx]
            if (existing.source !is DocumentSource.ContentUri) return@firstOrNull false

            val uriFolder = extractUriFolderHint(existing.source.uriString, existing.displayName)
                ?: existing.originLabel.trim().lowercase().takeIf { it.isNotEmpty() }

            // 1) Explicit folder in URI / recent originLabel: match strictly by folder (survives size edits, never merges across folders)
            if (uriFolder != null && docFolder != null) {
                return@firstOrNull uriFolder == docFolder
            }

            // 2) Opaque ContentUri (no folder path in URI): require exact size match and unambiguous folder
            if (docContentKey != null && existing.sizeBytes > 0L && existing.sizeBytes == doc.sizeBytes) {
                val authHint = extractUriAuthorityFolderHint(existing.source.uriString)
                val foldersForSize = scannedFoldersByKey[docContentKey].orEmpty()
                if (authHint != null && authHint in foldersForSize) {
                    return@firstOrNull docFolder == authHint
                }
                return@firstOrNull (scannedSizeCounts[docContentKey] ?: 0) == 1
            }

            false
        }

        if (matchedIdx != null) {
            matchedContentUriIndices.add(matchedIdx)
            val existing = result[matchedIdx]
            result[matchedIdx] = existing.copy(
                sizeBytes = if (doc.sizeBytes > 0L) doc.sizeBytes else existing.sizeBytes,
                lastModifiedMs = maxOf(existing.lastModifiedMs, doc.lastModifiedMs),
                isFavorite = existing.isFavorite || doc.isFavorite,
                favoriteFolderId = existing.favoriteFolderId ?: doc.favoriteFolderId,
                originLabel = existing.originLabel.ifBlank { doc.originLabel }
            )
            continue
        }

        val idx = result.size
        result.add(doc)
        registerIndex(doc, idx)
    }

    return result
}

data class FavoriteFolder(
    val id: String,
    val name: String,
    val createdAtMs: Long
)

data class PinnedFolder(
    val treeUri: String,
    val displayName: String,
    val addedAtMs: Long
)

data class DraftRecord(
    val docHash: String,
    val originalSource: String,
    val displayName: String,
    val draftPath: String,
    val updatedAtMs: Long
)

data class OpenedWorkspace(
    val docHash: String,
    val source: DocumentSource,
    val displayName: String,
    val format: DocumentFormat,
    val workingFile: File,
    val existingDraft: DraftRecord? = null
)

sealed class SaveResult {
    data object Saved : SaveResult()
    data object ReadOnlyNeedsSaveAs : SaveResult()
    data class Error(val message: String, val cause: Throwable? = null) : SaveResult()
}
