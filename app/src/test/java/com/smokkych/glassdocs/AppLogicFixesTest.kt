package com.smokkych.glassdocs

import com.smokkych.glassdocs.ui.findTextLineMatches
import com.smokkych.glassdocs.ui.findTextMatches
import com.smokkych.glassdocs.ui.readUtf8Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import kotlin.math.ceil

class AppLogicFixesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun readUtf8Chunk_preservesMultibyteUtf8AcrossAllChunkAlignments() {
        val original = buildString {
            append("Привет, мир! ")
            append("АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ ")
            append("中文日本語한국어 ")
            append("😀🚀📄✨🔥🎉 ")
            append("ASCII-end-12345")
        }
        val file = tempFolder.newFile("utf8_test.txt")
        file.writeText(original, Charsets.UTF_8)
        val totalBytes = file.length()

        // Test multiple small chunk sizes so 2-byte, 3-byte, and 4-byte UTF-8 sequences land across boundaries
        for (chunkSize in listOf(4, 5, 7, 11, 16, 31)) {
            val totalChunks = ceil(totalBytes.toDouble() / chunkSize.toDouble()).toInt()
            val reconstructed = buildString {
                for (i in 0 until totalChunks) {
                    val part = readUtf8Chunk(file, i, chunkSize)
                    assertFalse("Replacement char found for chunkSize=$chunkSize idx=$i", '\uFFFD' in part)
                    append(part)
                }
            }
            assertEquals("Mismatch for chunkSize=$chunkSize", original, reconstructed)
        }
    }

    @Test
    fun updateChecker_validateReleaseUrl_enforcesStrictGithubRepoHttps() {
        val checker = UpdateChecker(owner = "Smokkych", repo = "GlassDocs", currentVersion = "0.1.0-alpha")
        val fallback = "https://github.com/Smokkych/GlassDocs/releases"

        val valid = "https://github.com/Smokkych/GlassDocs/releases/tag/v0.2.0"
        assertEquals(valid, checker.validateReleaseUrl(valid))

        assertEquals(fallback, checker.validateReleaseUrl("http://github.com/Smokkych/GlassDocs/releases/tag/v0.2.0"))
        assertEquals(fallback, checker.validateReleaseUrl("intent://evil/#Intent;end"))
        assertEquals(fallback, checker.validateReleaseUrl("file:///etc/hosts"))
        assertEquals(fallback, checker.validateReleaseUrl("https://evil-github.com/Smokkych/GlassDocs/releases"))
        assertEquals(fallback, checker.validateReleaseUrl("https://github.com/OtherOwner/OtherRepo/releases"))
        assertEquals(fallback, checker.validateReleaseUrl("https://github.com/Smokkych/GlassDocs/../../Other/Repo"))
        assertEquals(fallback, checker.validateReleaseUrl("https://user@github.com/Smokkych/GlassDocs/releases"))
        assertEquals(fallback, checker.validateReleaseUrl("https://github.com:8443/Smokkych/GlassDocs/releases"))
        assertEquals(fallback, checker.validateReleaseUrl(""))
    }

    @Test
    fun updateChecker_readBoundedUtf8_enforcesMaxBytesLimit() {
        val okPayload = "hello-utf8-привет".toByteArray(Charsets.UTF_8)
        assertEquals(
            "hello-utf8-привет",
            UpdateChecker.readBoundedUtf8(ByteArrayInputStream(okPayload), maxBytes = okPayload.size)
        )

        val tooBig = ByteArray(129) { 'A'.code.toByte() }
        try {
            UpdateChecker.readBoundedUtf8(ByteArrayInputStream(tooBig), maxBytes = 128)
            fail("Expected IllegalStateException when stream exceeds maxBytes")
        } catch (_: IllegalStateException) {
            // Expected
        }
    }

    @Test
    fun appIconOptions_haveUniqueAliasesAndSingleDefault() {
        val entries = AppIconOption.entries
        assertEquals(12, entries.size)
        assertEquals(entries.size, entries.map { it.aliasSimpleName }.toSet().size)
        assertEquals(entries.size, entries.map { it.mipmapRes }.toSet().size)
        assertEquals(1, entries.count { it.enabledByDefault })
        assertEquals(AppIconOption.DEFAULT, entries.first { it.enabledByDefault })
    }

    @Test
    fun updateChecker_isNewerVersion_handlesSemverPrereleaseAndDowngrades() {
        assertTrue(UpdateChecker.isNewerVersion("v0.2.0", "0.1.0-alpha"))
        assertTrue(UpdateChecker.isNewerVersion("0.1.0", "0.1.0-alpha"))
        assertTrue(UpdateChecker.isNewerVersion("v0.1.0-beta", "0.1.0-alpha"))
        assertTrue(UpdateChecker.isNewerVersion("1.0.0", "0.9.9"))

        assertFalse(UpdateChecker.isNewerVersion("0.1.0-alpha", "0.1.0-alpha"))
        assertFalse(UpdateChecker.isNewerVersion("v0.1.0-alpha", "0.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.1.0", "0.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("not-a-version", "0.1.0"))
    }

    @Test
    fun findTextMatches_andLineMatches_areCaseInsensitiveAndNonOverlapping() {
        val sample = "{\"dim_on\": true, \"DIM_level\": 5, \"dim\": \"ПриВет привет\"}"
        val dimHits = findTextMatches(sample, "dim")
        assertEquals(3, dimHits.size)
        assertEquals("dim", sample.substring(dimHits[0]).lowercase())
        assertEquals("dim", sample.substring(dimHits[1]).lowercase())
        assertEquals("dim", sample.substring(dimHits[2]).lowercase())

        val ruHits = findTextMatches(sample, "привет")
        assertEquals(2, ruHits.size)

        // Non-overlapping: "aaaa" with query "aa" -> 2 hits (0..1, 2..3)
        assertEquals(listOf(0..1, 2..3), findTextMatches("aaaa", "aa"))
        assertTrue(findTextMatches(sample, "").isEmpty())

        val lines = listOf("INFO boot started", "WARN dim_on=true; dim=1", "ERROR failed")
        val lineHits = findTextLineMatches(lines, "DIM")
        assertEquals(2, lineHits.size)
        assertEquals(1, lineHits[0].first)
        assertEquals(1, lineHits[1].first)
        assertTrue(lineHits[0].second.last < lineHits[1].second.first)
    }
}
