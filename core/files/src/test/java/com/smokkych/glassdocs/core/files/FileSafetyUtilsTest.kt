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
}
