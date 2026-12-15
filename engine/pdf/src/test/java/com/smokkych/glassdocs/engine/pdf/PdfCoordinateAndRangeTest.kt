package com.smokkych.glassdocs.engine.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

class PdfCoordinateAndRangeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun normToPdfPoint_exactCornerMappingForAllRotations() {
        val llx = 10f
        val lly = 20f
        val urx = 210f
        val ury = 420f

        // 0 deg: screen TL(0,0) -> PDF TL(llx, ury); TR(1,0) -> (urx, ury); BL(0,1) -> (llx, lly)
        assertPairEquals(llx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 0, 0f, 0f))
        assertPairEquals(urx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 0, 1f, 0f))
        assertPairEquals(llx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 0, 0f, 1f))

        // 90 deg CW: old BL -> screen TL(0,0); old TL -> screen TR(1,0); old BR -> screen BL(0,1)
        assertPairEquals(llx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 90, 0f, 0f))
        assertPairEquals(llx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 90, 1f, 0f))
        assertPairEquals(urx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 90, 0f, 1f))
        assertPairEquals(urx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 90, 1f, 1f))

        // 180 deg CW: old BR -> screen TL(0,0); old BL -> screen TR(1,0); old TR -> screen BL(0,1)
        assertPairEquals(urx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 180, 0f, 0f))
        assertPairEquals(llx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 180, 1f, 0f))
        assertPairEquals(urx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 180, 0f, 1f))

        // 270 deg CW: old TR -> screen TL(0,0); old BR -> screen TR(1,0); old TL -> screen BL(0,1)
        assertPairEquals(urx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 270, 0f, 0f))
        assertPairEquals(urx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 270, 1f, 0f))
        assertPairEquals(llx to ury, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 270, 0f, 1f))
        assertPairEquals(llx to lly, PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, 270, 1f, 1f))
    }

    @Test
    fun normToPdfPoint_and_pdfPointToNorm_roundTripAcrossRotations() {
        val llx = 15f
        val lly = 30f
        val urx = 610f
        val ury = 870f
        val testPoints = listOf(0.15f to 0.25f, 0.8f to 0.1f, 0.33f to 0.77f, 0.5f to 0.5f)
        for (rot in listOf(0, 90, 180, 270, -90, 450)) {
            for ((u, v) in testPoints) {
                val (px, py) = PdfAnnotationEditor.normToPdfPoint(llx, lly, urx, ury, rot, u, v)
                val (uBack, vBack) = PdfAnnotationEditor.pdfPointToNorm(llx, lly, urx, ury, rot, px, py)
                assertEquals("rot=$rot u mismatch", u, uBack, 1e-4f)
                assertEquals("rot=$rot v mismatch", v, vBack, 1e-4f)
            }
        }
    }

    @Test
    fun parsePageRanges_handlesValidSpacesOutOfRangeAndInvalidSpecs() {
        // Blank returns all pages
        assertEquals(listOf(0, 1, 2, 3, 4), PdfToolkit.parsePageRanges("", 5))
        assertEquals(listOf(0, 1, 2, 3, 4), PdfToolkit.parsePageRanges("   ", 5))

        // Standard and spaced ranges
        assertEquals(listOf(0, 1, 2, 4), PdfToolkit.parsePageRanges("1-3, 5", 6))
        assertEquals(listOf(0, 1, 2, 4), PdfToolkit.parsePageRanges("1 - 3, 5", 6))
        assertEquals(listOf(1, 2, 3, 4), PdfToolkit.parsePageRanges("5-2", 6))

        // Partial overlap clamps to valid range
        assertEquals(listOf(3, 4), PdfToolkit.parsePageRanges("4-10", 5))

        // Completely out-of-range ranges must return empty (not clamp to last page!)
        assertTrue(PdfToolkit.parsePageRanges("99-100", 5).isEmpty())
        assertTrue(PdfToolkit.parsePageRanges("0-0", 5).isEmpty())
        assertTrue(PdfToolkit.parsePageRanges("99", 5).isEmpty())
        assertTrue(PdfToolkit.parsePageRanges("abc, 1-2-3", 5).isEmpty())
        assertTrue(PdfToolkit.parsePageRanges("1-3", 0).isEmpty())
    }

    @Test
    fun normalizeEncryptionKeyLength_mapsOnlyValidPdfBoxValues() {
        assertEquals(40, PdfAnnotationEditor.normalizeEncryptionKeyLength(version = 1, rawLengthBits = 40))
        assertEquals(40, PdfAnnotationEditor.normalizeEncryptionKeyLength(version = 2, rawLengthBits = 56))
        assertEquals(128, PdfAnnotationEditor.normalizeEncryptionKeyLength(version = 4, rawLengthBits = 0))
        assertEquals(128, PdfAnnotationEditor.normalizeEncryptionKeyLength(version = 4, rawLengthBits = 192))
        assertEquals(256, PdfAnnotationEditor.normalizeEncryptionKeyLength(version = 5, rawLengthBits = 40))
        assertEquals(256, PdfAnnotationEditor.normalizeEncryptionKeyLength(version = 5, rawLengthBits = 256))
    }

    @Test
    fun writePlainPagesToDocx_producesValidOoxmlZipWithEscapingAndPageBreaks() {
        val out = File(tempFolder.root, "converted.docx")
        PdfToolkit.writePlainPagesToDocx(
            pagesText = listOf("Привет & <мир>\nСтрока 2", "Страница 2 \"цитата\""),
            outputFile = out
        )
        assertTrue(out.exists() && out.length() > 100)
        ZipFile(out).use { zip ->
            assertTrue(zip.getEntry("[Content_Types].xml") != null)
            assertTrue(zip.getEntry("_rels/.rels") != null)
            val docEntry = zip.getEntry("word/document.xml")
            assertTrue(docEntry != null)
            val xml = zip.getInputStream(docEntry).bufferedReader().use { it.readText() }
            assertTrue(xml.contains("Привет &amp; &lt;мир&gt;"))
            assertTrue(xml.contains("Строка 2"))
            assertTrue(xml.contains("<w:br w:type=\"page\"/>"))
            assertTrue(xml.contains("&quot;цитата&quot;"))
        }
    }

    @Test
    fun escapeXml_stripsIllegalXml10CharsAndLoneSurrogates_whilePreservingValidEmoji() {
        val raw = "A\u0000\u000B\uFFFE\uFFFF\uD83D" + "B\uDC00C\uD83D\uDE00D\t\n"
        val escaped = PdfToolkit.escapeXml(raw)
        assertEquals("ABC\uD83D\uDE00D\t\n", escaped)
    }

    private fun assertPairEquals(expected: Pair<Float, Float>, actual: Pair<Float, Float>) {
        assertEquals(expected.first, actual.first, 1e-3f)
        assertEquals(expected.second, actual.second, 1e-3f)
    }
}
