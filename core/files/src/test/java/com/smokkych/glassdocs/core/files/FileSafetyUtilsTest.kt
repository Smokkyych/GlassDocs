package com.smokkych.glassdocs.core.files

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileSafetyUtilsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun sanitizeFileName_stripsTraversalAndUnsafeChars() {
        assertEquals(
            "secret.docx",
            FileSafetyUtils.sanitizeFileName("../../files/drafts/secret.docx")
        )
        assertEquals(
            "evil.pdf",
            FileSafetyUtils.sanitizeFileName("..\\..\\evil.pdf")
        )
        assertEquals(
            "document",
            FileSafetyUtils.sanitizeFileName("../../..")
        )
        assertEquals(
            "document",
            FileSafetyUtils.sanitizeFileName("   ")
        )
        assertEquals(
            "Отчёт_2026.docx",
            FileSafetyUtils.sanitizeFileName("Отчёт:2026.docx")
        )
    }

    @Test
    fun sanitizeBaseNameAndExtension_normalizeInputs() {
        assertEquals("report", FileSafetyUtils.sanitizeBaseName("../dir/report.pdf"))
        assertEquals("fallback", FileSafetyUtils.sanitizeBaseName("....", fallback = "fallback"))
        assertEquals("docx", FileSafetyUtils.sanitizeExtension("../DOCX!!"))
        assertEquals("bin", FileSafetyUtils.sanitizeExtension("///"))
    }

    @Test
    fun safeChildFile_alwaysStaysInsideParentDir() {
        val parent = tempFolder.newFolder("converted")
        val child = FileSafetyUtils.safeChildFile(parent, "../../files/drafts/pwn.pdf")
        assertTrue(child.canonicalPath.startsWith(parent.canonicalPath + File.separator))
        assertEquals("pwn.pdf", child.name)
    }

    @Test
    fun isSafeLocalPath_blocksPrivateDataDirProcAndSys() {
        val appData = tempFolder.newFolder("app_data")
        val privateDb = File(appData, "databases/glassdocs.db").path
        val externalDoc = File(tempFolder.root, "Download/contract.pdf").path

        assertFalse(FileSafetyUtils.isSafeLocalPath(appData.path, privateDb))
        assertFalse(FileSafetyUtils.isSafeLocalPath(appData.path, "${appData.path}/files/../databases/glassdocs.db"))
        assertFalse(FileSafetyUtils.isSafeLocalPath(appData.path, "/proc/self/environ"))
        assertFalse(FileSafetyUtils.isSafeLocalPath(appData.path, "/sys/class/net"))
        assertFalse(FileSafetyUtils.isSafeLocalPath(appData.path, ""))
        assertTrue(FileSafetyUtils.isSafeLocalPath(appData.path, externalDoc))
    }

    @Test
    fun suspendRunCatching_rethrowsCancellationAndCatchesOtherErrors() = runBlocking {
        try {
            suspendRunCatching<Unit> {
                throw CancellationException("cancelled")
            }
            fail("Expected CancellationException to be rethrown")
        } catch (_: CancellationException) {
            // Expected
        }

        val failure = suspendRunCatching<Int> {
            throw IllegalStateException("boom")
        }
        assertTrue(failure.isFailure)
        assertEquals("boom", failure.exceptionOrNull()?.message)

        val success = suspendRunCatching { 42 }
        assertEquals(42, success.getOrThrow())
    }

    @Test
    fun sanitizeFileName_preservesExtensionOnLongNamesAndDoubleDots() {
        assertEquals("report.pdf", FileSafetyUtils.sanitizeFileName("report..pdf"))
        assertEquals("report_v2.docx", FileSafetyUtils.sanitizeFileName("report..v2.docx"))

        val longName = "a".repeat(200) + ".pdf"
        val sanitized = FileSafetyUtils.sanitizeFileName(longName)
        assertTrue(sanitized.length <= 160)
        assertTrue(sanitized.endsWith(".pdf"))
    }

    @Test
    fun documentFormat_handlesMimeParamsAndCsvTextEditability() {
        assertEquals(DocumentFormat.CSV, DocumentFormat.fromMimeType("text/csv; charset=utf-8"))
        assertEquals(DocumentFormat.MD, DocumentFormat.fromMimeType("text/markdown; charset=UTF-8"))
        assertEquals(DocumentFormat.TXT, DocumentFormat.fromMimeType("text/plain; charset=windows-1251"))
        assertTrue(DocumentFormat.CSV.isTextEditable)
        assertTrue(DocumentFormat.TXT.isTextEditable)
        assertFalse(DocumentFormat.DOCX.isTextEditable)
        assertFalse(DocumentFormat.PDF.isTextEditable)
    }

    @Test
    fun documentItem_badgeLabel_usesRealExtensionForCodeFiles() {
        fun item(name: String, fmt: DocumentFormat) = DocumentItem(
            id = name,
            source = DocumentSource.LocalFile("/tmp/$name"),
            displayName = name,
            format = fmt,
            sizeBytes = 100L,
            lastModifiedMs = 1L
        )

        assertEquals("LOG", item("Vertex-boot-events.log", DocumentFormat.CODE).badgeLabel())
        assertEquals("PY", item("analyze.py", DocumentFormat.CODE).badgeLabel())
        assertEquals("YAML", item("docker-compose.yaml", DocumentFormat.CODE).badgeLabel())
        assertEquals("TXT", item("README", DocumentFormat.CODE).badgeLabel())
        assertEquals("JSON", item("ttcuz-settings.json", DocumentFormat.JSON).badgeLabel())
        assertEquals("PDF", item("contract.pdf", DocumentFormat.PDF).badgeLabel())
    }

    @Test
    fun mergeLibraryDocuments_deduplicatesContentUriAgainstScannedFile_andPreservesDistinctLocalFiles() {
        val recentSaf = DocumentItem(
            id = "hash_content_uri",
            source = DocumentSource.ContentUri("content://com.android.providers.downloads/document/42"),
            displayName = "ttcuz-settings.json",
            format = DocumentFormat.JSON,
            sizeBytes = 4096L,
            lastModifiedMs = 1000L,
            lastOpenedMs = 5000L,
            isFavorite = true,
            originLabel = ""
        )
        val scannedSame = DocumentItem(
            id = "hash_local_file",
            source = DocumentSource.LocalFile("/storage/emulated/0/Download/ttcuz-settings.json"),
            displayName = "ttcuz-settings.json",
            format = DocumentFormat.JSON,
            sizeBytes = 4096L,
            lastModifiedMs = 2000L,
            originLabel = "Download"
        )
        val localInDownload = DocumentItem(
            id = "hash_local_1",
            source = DocumentSource.LocalFile("/storage/emulated/0/Download/notes.txt"),
            displayName = "notes.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 128L,
            lastModifiedMs = 3000L,
            originLabel = "Download"
        )
        val localInDocs = DocumentItem(
            id = "hash_local_2",
            source = DocumentSource.LocalFile("/storage/emulated/0/Documents/notes.txt"),
            displayName = "notes.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 128L,
            lastModifiedMs = 3000L,
            originLabel = "Documents"
        )

        val merged = mergeLibraryDocuments(
            recents = listOf(recentSaf, localInDownload),
            scanned = listOf(scannedSame, localInDocs)
        )

        assertEquals(3, merged.size)
        val jsonItem = merged.first { it.displayName == "ttcuz-settings.json" }
        assertTrue(jsonItem.isFavorite)
        assertEquals("Download", jsonItem.originLabel)
        assertEquals(2000L, jsonItem.lastModifiedMs)
        // Both distinct LocalFile paths with the same name & size must remain visible
        assertEquals(2, merged.count { it.displayName == "notes.txt" })
    }

    @Test
    fun mergeLibraryDocuments_deduplicatesEditedSizeAndSdcardSymlinkPaths() {
        val recentUnlabelled = DocumentItem(
            id = "hash_saf_old",
            source = DocumentSource.ContentUri("content://com.android.externalstorage.documents/document/primary%3ADownload%2Fttcuz-settings.json"),
            displayName = "ttcuz-settings.json",
            format = DocumentFormat.JSON,
            sizeBytes = 3900L, // old size before edit
            lastModifiedMs = 1000L,
            lastOpenedMs = 9000L,
            isFavorite = true,
            originLabel = ""
        )
        val scannedUpdated = DocumentItem(
            id = "hash_local_new",
            source = DocumentSource.LocalFile("/storage/emulated/0/Download/ttcuz-settings.json"),
            displayName = "ttcuz-settings.json",
            format = DocumentFormat.JSON,
            sizeBytes = 4120L, // new size after edit
            lastModifiedMs = 5000L,
            originLabel = "Download"
        )
        val recentSdcard = DocumentItem(
            id = "hash_sdcard",
            source = DocumentSource.LocalFile("/sdcard/Documents/guide.pdf"),
            displayName = "guide.pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 1000L,
            lastModifiedMs = 2000L,
            lastPage = 3,
            totalPages = 10,
            originLabel = "Documents"
        )
        val scannedEmulated = DocumentItem(
            id = "hash_emulated",
            source = DocumentSource.LocalFile("/storage/emulated/0/Documents/guide.pdf"),
            displayName = "guide.pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 1000L,
            lastModifiedMs = 2000L,
            originLabel = "Documents"
        )

        val merged = mergeLibraryDocuments(
            recents = listOf(recentUnlabelled, recentSdcard),
            scanned = listOf(scannedUpdated, scannedEmulated)
        )

        assertEquals(2, merged.size)
        val jsonItem = merged.first { it.displayName == "ttcuz-settings.json" }
        assertTrue(jsonItem.isFavorite)
        assertEquals("Download", jsonItem.originLabel)
        assertEquals(4120L, jsonItem.sizeBytes)

        val pdfItem = merged.first { it.displayName == "guide.pdf" }
        assertEquals(3, pdfItem.lastPage)
        assertEquals(10, pdfItem.totalPages)
    }

    @Test
    fun mergeLibraryDocuments_neverCollapsesDifferentFolders_andDecodesCyrillicUtf8Uris() {
        // 1) Download/notes.txt (SAF, 100B, blank originLabel) must NOT collapse with Documents/notes.txt (500B)
        val safDownload = DocumentItem(
            id = "saf_dl_notes",
            source = DocumentSource.ContentUri("content://com.android.externalstorage.documents/document/primary%3ADownload%2Fnotes.txt"),
            displayName = "notes.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 100L,
            lastModifiedMs = 1000L,
            originLabel = ""
        )
        val scannedDocsDifferentSize = DocumentItem(
            id = "local_docs_notes",
            source = DocumentSource.LocalFile("/storage/emulated/0/Documents/notes.txt"),
            displayName = "notes.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 500L,
            lastModifiedMs = 2000L,
            originLabel = "Documents"
        )
        val mergedDiffFolder = mergeLibraryDocuments(
            recents = listOf(safDownload),
            scanned = listOf(scannedDocsDifferentSize)
        )
        assertEquals(2, mergedDiffFolder.size)

        // 2) Opaque Downloads URI must match Download/dup.txt and NOT be stolen by newer Documents/dup.txt of same size
        val opaqueDownloads = DocumentItem(
            id = "opaque_dl_dup",
            source = DocumentSource.ContentUri("content://com.android.providers.downloads/document/77"),
            displayName = "dup.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 128L,
            lastModifiedMs = 1000L,
            originLabel = ""
        )
        val scannedDocsDup = DocumentItem(
            id = "local_docs_dup",
            source = DocumentSource.LocalFile("/storage/emulated/0/Documents/dup.txt"),
            displayName = "dup.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 128L,
            lastModifiedMs = 5000L,
            originLabel = "Documents"
        )
        val scannedDlDup = DocumentItem(
            id = "local_dl_dup",
            source = DocumentSource.LocalFile("/storage/emulated/0/Download/dup.txt"),
            displayName = "dup.txt",
            format = DocumentFormat.TXT,
            sizeBytes = 128L,
            lastModifiedMs = 2000L,
            originLabel = "Download"
        )
        val mergedOpaque = mergeLibraryDocuments(
            recents = listOf(opaqueDownloads),
            scanned = listOf(scannedDocsDup, scannedDlDup)
        )
        assertEquals(2, mergedOpaque.size)
        assertEquals("Download", mergedOpaque.first { it.id == "opaque_dl_dup" }.originLabel)
        assertTrue(mergedOpaque.any { it.id == "local_docs_dup" })

        // 3) Cyrillic percent-encoded UTF-8 SAF URI must deduplicate against scanned Download/Отчёт.pdf even after size change
        val cyrillicSaf = DocumentItem(
            id = "saf_cyrillic",
            source = DocumentSource.ContentUri("content://com.android.externalstorage.documents/document/primary%3ADownload%2F%D0%9E%D1%82%D1%87%D1%91%D1%82.pdf"),
            displayName = "Отчёт.pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 2000L,
            lastModifiedMs = 1000L,
            originLabel = ""
        )
        val cyrillicScanned = DocumentItem(
            id = "local_cyrillic",
            source = DocumentSource.LocalFile("/storage/emulated/0/Download/Отчёт.pdf"),
            displayName = "Отчёт.pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 2500L,
            lastModifiedMs = 4000L,
            originLabel = "Download"
        )
        val mergedCyrillic = mergeLibraryDocuments(
            recents = listOf(cyrillicSaf),
            scanned = listOf(cyrillicScanned)
        )
        assertEquals(1, mergedCyrillic.size)
        assertEquals("Download", mergedCyrillic.first().originLabel)
        assertEquals(2500L, mergedCyrillic.first().sizeBytes)

        // 4) Symmetric favoriteFolderId merge in recents preserves metadata from both entries
        val recentUnfoldered = DocumentItem(
            id = "rec_a",
            source = DocumentSource.ContentUri("content://com.android.providers.downloads/document/99"),
            displayName = "plan.pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 300L,
            lastModifiedMs = 1000L,
            lastOpenedMs = 5000L,
            favoriteFolderId = null
        )
        val recentFoldered = DocumentItem(
            id = "rec_b",
            source = DocumentSource.LocalFile("/storage/emulated/0/Download/plan.pdf"),
            displayName = "plan.pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 300L,
            lastModifiedMs = 2000L,
            lastOpenedMs = 3000L,
            lastPage = 4,
            totalPages = 12,
            isFavorite = true,
            favoriteFolderId = "work",
            originLabel = "Download"
        )
        val mergedRecents = mergeLibraryDocuments(
            recents = listOf(recentUnfoldered, recentFoldered),
            scanned = emptyList()
        )
        assertEquals(1, mergedRecents.size)
        assertEquals("work", mergedRecents.first().favoriteFolderId)
        assertEquals(4, mergedRecents.first().lastPage)
        assertEquals(12, mergedRecents.first().totalPages)
        assertTrue(mergedRecents.first().isFavorite)
    }
}
