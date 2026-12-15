package com.smokkych.glassdocs.engine.office

import com.smokkych.glassdocs.core.files.DocumentFormat

enum class ConversionGroup(val titleRu: String, val titleEn: String) {
    TO_PDF("Конвертация в PDF", "Convert to PDF"),
    EDITABLE("Между форматами", "Between formats");

    fun title(en: Boolean): String = if (en) titleEn else titleRu
}

data class ConversionPreset(
    val id: String,
    val title: String,
    val titleEn: String,
    val sourceBadge: String,
    val targetBadge: String,
    val acceptedSubtitle: String,
    val sourceFormats: Set<DocumentFormat>,
    val targetFormat: DocumentFormat,
    val group: ConversionGroup,
    val isLossy: Boolean = false
) {
    fun localizedTitle(en: Boolean): String = if (en) titleEn else title
}

object ConversionMatrix {
    val presets: List<ConversionPreset> = listOf(
        ConversionPreset(
            id = "word_to_pdf",
            title = "Word в PDF",
            titleEn = "Word to PDF",
            sourceBadge = "DOCX",
            targetBadge = "PDF",
            acceptedSubtitle = "DOCX, DOC, ODT, RTF",
            sourceFormats = setOf(DocumentFormat.DOCX, DocumentFormat.DOC, DocumentFormat.ODT, DocumentFormat.RTF),
            targetFormat = DocumentFormat.PDF,
            group = ConversionGroup.TO_PDF
        ),
        ConversionPreset(
            id = "excel_to_pdf",
            title = "Excel в PDF",
            titleEn = "Excel to PDF",
            sourceBadge = "XLSX",
            targetBadge = "PDF",
            acceptedSubtitle = "XLSX, XLS, ODS, CSV",
            sourceFormats = setOf(DocumentFormat.XLSX, DocumentFormat.XLS, DocumentFormat.ODS, DocumentFormat.CSV),
            targetFormat = DocumentFormat.PDF,
            group = ConversionGroup.TO_PDF
        ),
        ConversionPreset(
            id = "ppt_to_pdf",
            title = "Слайды в PDF",
            titleEn = "Slides to PDF",
            sourceBadge = "PPTX",
            targetBadge = "PDF",
            acceptedSubtitle = "PPTX, PPT, ODP",
            sourceFormats = setOf(DocumentFormat.PPTX, DocumentFormat.PPT, DocumentFormat.ODP),
            targetFormat = DocumentFormat.PDF,
            group = ConversionGroup.TO_PDF
        ),
        ConversionPreset(
            id = "text_to_pdf",
            title = "Текст в PDF",
            titleEn = "Text to PDF",
            sourceBadge = "TXT",
            targetBadge = "PDF",
            acceptedSubtitle = "TXT, MD",
            sourceFormats = setOf(DocumentFormat.TXT, DocumentFormat.MD),
            targetFormat = DocumentFormat.PDF,
            group = ConversionGroup.TO_PDF
        ),
        ConversionPreset(
            id = "pdf_to_docx",
            title = "PDF в Word",
            titleEn = "PDF to Word",
            sourceBadge = "PDF",
            targetBadge = "DOCX",
            acceptedSubtitle = "PDF → DOCX",
            sourceFormats = setOf(DocumentFormat.PDF),
            targetFormat = DocumentFormat.DOCX,
            group = ConversionGroup.EDITABLE,
            isLossy = true
        ),
        ConversionPreset(
            id = "word_to_odt",
            title = "Word в ODT",
            titleEn = "Word to ODT",
            sourceBadge = "DOCX",
            targetBadge = "ODT",
            acceptedSubtitle = "DOCX, DOC, RTF",
            sourceFormats = setOf(DocumentFormat.DOCX, DocumentFormat.DOC, DocumentFormat.RTF),
            targetFormat = DocumentFormat.ODT,
            group = ConversionGroup.EDITABLE
        ),
        ConversionPreset(
            id = "odt_rtf_to_docx",
            title = "ODT / RTF в Word",
            titleEn = "ODT / RTF to Word",
            sourceBadge = "ODT",
            targetBadge = "DOCX",
            acceptedSubtitle = "ODT, RTF, DOC, TXT, MD",
            sourceFormats = setOf(DocumentFormat.ODT, DocumentFormat.RTF, DocumentFormat.DOC, DocumentFormat.TXT, DocumentFormat.MD),
            targetFormat = DocumentFormat.DOCX,
            group = ConversionGroup.EDITABLE
        ),
        ConversionPreset(
            id = "excel_to_csv",
            title = "Excel в CSV",
            titleEn = "Excel to CSV",
            sourceBadge = "XLSX",
            targetBadge = "CSV",
            acceptedSubtitle = "XLSX, XLS, ODS",
            sourceFormats = setOf(DocumentFormat.XLSX, DocumentFormat.XLS, DocumentFormat.ODS),
            targetFormat = DocumentFormat.CSV,
            group = ConversionGroup.EDITABLE,
            isLossy = true
        ),
        ConversionPreset(
            id = "ppt_to_odp",
            title = "PPTX в ODP",
            titleEn = "PPTX to ODP",
            sourceBadge = "PPTX",
            targetBadge = "ODP",
            acceptedSubtitle = "PPTX, PPT",
            sourceFormats = setOf(DocumentFormat.PPTX, DocumentFormat.PPT),
            targetFormat = DocumentFormat.ODP,
            group = ConversionGroup.EDITABLE
        ),
        ConversionPreset(
            id = "doc_to_txt",
            title = "Документ в TXT",
            titleEn = "Document to TXT",
            sourceBadge = "DOC",
            targetBadge = "TXT",
            acceptedSubtitle = "DOCX, DOC, ODT, RTF",
            sourceFormats = setOf(DocumentFormat.DOCX, DocumentFormat.DOC, DocumentFormat.ODT, DocumentFormat.RTF),
            targetFormat = DocumentFormat.TXT,
            group = ConversionGroup.EDITABLE,
            isLossy = true
        )
    )
}
