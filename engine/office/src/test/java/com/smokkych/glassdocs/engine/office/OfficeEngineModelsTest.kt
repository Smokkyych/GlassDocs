package com.smokkych.glassdocs.engine.office

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficeEngineModelsTest {

    @Test
    fun conversionMatrix_hasUniqueIdsAndValidPresets() {
        val ids = ConversionMatrix.presets.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ConversionMatrix.presets.all { it.sourceFormats.isNotEmpty() })
        assertTrue(ConversionMatrix.presets.all { it.targetFormat.extension.isNotBlank() })
    }

    @Test
    fun lokDocumentType_andPageRectAspectRatio_areSafe() {
        assertEquals(LokDocumentType.TEXT, LokDocumentType.fromCode(0))
        assertEquals(LokDocumentType.SPREADSHEET, LokDocumentType.fromCode(1))
        assertEquals(LokDocumentType.PRESENTATION, LokDocumentType.fromCode(2))
        assertEquals(LokDocumentType.OTHER, LokDocumentType.fromCode(999))

        val rect = LokPageRectTwips(0, 0, 11906, 16838)
        assertTrue(rect.aspectRatio in 0.70f..0.72f)
        val zeroHeight = LokPageRectTwips(0, 0, 1000, 0)
        assertEquals(4f, zeroHeight.aspectRatio, 0.001f)
    }
}
