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
)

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
