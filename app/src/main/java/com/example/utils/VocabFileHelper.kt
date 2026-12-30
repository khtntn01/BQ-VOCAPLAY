package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Word
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object VocabFileHelper {
    const val FORMAT_TXT = "txt"
    const val FORMAT_WORD = "docx"
    const val FORMAT_EXCEL = "xlsx"

    val sampleWords: List<Word> = listOf(
        Word(
            word = "apple",
            pronunciation = "/ˈæp.əl/",
            meaning = "quả táo",
            example = "An apple a day keeps the doctor away.",
            translation = "Mỗi ngày một quả táo giúp tránh xa bác sĩ.",
            topic = "Fruit",
            level = "A1",
            partOfSpeech = "(n) Danh từ"
        ),
        Word(
            word = "explore",
            pronunciation = "/ɪkˈsplɔːr/",
            meaning = "khám phá, thám hiểm",
            example = "We decided to explore the ancient forest.",
            translation = "Chúng tôi quyết định thám hiểm khu rừng cổ kính.",
            topic = "Travel",
            level = "B1",
            partOfSpeech = "(v) Động từ"
        ),
        Word(
            word = "innovative",
            pronunciation = "/ˈɪn.ə.veɪ.tɪv/",
            meaning = "sáng tạo, đổi mới",
            example = "The company is known for its innovative designs.",
            translation = "Công ty nổi tiếng với các thiết kế đổi mới sáng tạo.",
            topic = "Technology",
            level = "B2",
            partOfSpeech = "(adj) Tính từ"
        ),
        Word(
            word = "fluently",
            pronunciation = "/ˈfluː.ənt.li/",
            meaning = "một cách trôi chảy, lưu loát",
            example = "She speaks English very fluently.",
            translation = "Cô ấy nói tiếng Anh rất trôi chảy.",
            topic = "Communication",
            level = "B1",
            partOfSpeech = "(adv) Trạng từ"
        ),
        Word(
            word = "perseverance",
            pronunciation = "/ˌpɜː.sɪˈvɪə.rəns/",
            meaning = "sự kiên trì, bền bỉ",
            example = "Success requires hard work and perseverance.",
            translation = "Thành công đòi hỏi sự chăm chỉ và lòng kiên trì.",
            topic = "Mindset",
            level = "B2",
            partOfSpeech = "(n) Danh từ"
        )
    )

    private val headerColumns = listOf(
        "Từ vựng",
        "Từ loại",
        "Phiên âm",
        "Nghĩa tiếng Việt",
        "Ví dụ tiếng Anh",
        "Dịch ví dụ",
        "Chủ đề",
        "Trình độ"
    )

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun unescapeXml(input: String): String {
        return input
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#10;", "\n")
            .replace("&#13;", "\r")
            .replace("&#9;", "\t")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
    }

    fun buildTxtString(words: List<Word>): String {
        val sb = StringBuilder()
        sb.append(headerColumns.joinToString(" | ")).append("\n")
        for (w in words) {
            sb.append("${w.word} | ${w.displayPartOfSpeech} | ${w.pronunciation} | ${w.meaning} | ${w.example} | ${w.translation} | ${w.topic} | ${w.level}\n")
        }
        return sb.toString()
    }

    fun buildTxtBytes(words: List<Word>): ByteArray {
        return buildTxtString(words).toByteArray(Charsets.UTF_8)
    }

    /**
     * Generates a valid Office Open XML Word (.docx) file containing a structured table
     * that opens in Microsoft Word, Google Docs, WPS Office, and re-imports cleanly.
     */
    fun buildWordDocxBytes(words: List<Word>, title: String = "DANH SÁCH TỪ VỰNG TIẾNG ANH - BQ VOCAPLAY"): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            // 1. [Content_Types].xml
            zos.putNextEntry(ZipEntry("[Content_Types].xml"))
            val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""
            zos.write(contentTypes.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 2. _rels/.rels
            zos.putNextEntry(ZipEntry("_rels/.rels"))
            val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
            zos.write(rels.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 3. word/document.xml
            zos.putNextEntry(ZipEntry("word/document.xml"))
            val docSb = StringBuilder()
            docSb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            docSb.append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")

            // Title Paragraph
            docSb.append("""<w:p><w:r><w:rPr><w:b/><w:sz w:val="28"/></w:rPr><w:t>${escapeXml(title)}</w:t></w:r></w:p>""")
            docSb.append("""<w:p><w:r><w:t>Bạn có thể chỉnh sửa trực tiếp bảng dưới đây (bao gồm cột Từ loại: (n) Danh từ, (v) Động từ, (adj) Tính từ, (adv) Trạng từ...) hoặc thêm dòng mới rồi tải file Word (.docx) này lên ứng dụng BQ VocaPlay.</w:t></w:r></w:p>""")

            // Word Table
            docSb.append("""<w:tbl><w:tblPr><w:tblBorders>""")
            docSb.append("""<w:top w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:left w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:bottom w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:right w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:insideH w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>""")
            docSb.append("""<w:insideV w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>""")
            docSb.append("""</w:tblBorders></w:tblPr>""")

            // Header Row
            docSb.append("<w:tr>")
            for (col in headerColumns) {
                docSb.append("""<w:tc><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>${escapeXml(col)}</w:t></w:r></w:p></w:tc>""")
            }
            docSb.append("</w:tr>")

            // Data Rows
            for (w in words) {
                val cells = listOf(w.word, w.displayPartOfSpeech, w.pronunciation, w.meaning, w.example, w.translation, w.topic, w.level)
                docSb.append("<w:tr>")
                for (cell in cells) {
                    docSb.append("""<w:tc><w:p><w:r><w:t>${escapeXml(cell)}</w:t></w:r></w:p></w:tc>""")
                }
                docSb.append("</w:tr>")
            }

            docSb.append("</w:tbl>")
            docSb.append("<w:sectPr/></w:body></w:document>")
            zos.write(docSb.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    /**
     * Generates a valid Office Open XML Excel (.xlsx) spreadsheet file.
     */
    fun buildExcelXlsxBytes(words: List<Word>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            // 1. [Content_Types].xml
            zos.putNextEntry(ZipEntry("[Content_Types].xml"))
            val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            zos.write(contentTypes.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 2. _rels/.rels
            zos.putNextEntry(ZipEntry("_rels/.rels"))
            val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            zos.write(rootRels.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 3. xl/workbook.xml
            zos.putNextEntry(ZipEntry("xl/workbook.xml"))
            val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="TuVung" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            zos.write(workbookXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 4. xl/_rels/workbook.xml.rels
            zos.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            val wbRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
            zos.write(wbRels.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 5. xl/worksheets/sheet1.xml
            zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val sheetSb = StringBuilder()
            sheetSb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sheetSb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")

            val colLetters = arrayOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")

            // Row 1: Headers
            sheetSb.append("""<row r="1">""")
            for ((colIdx, colTitle) in headerColumns.withIndex()) {
                val cellRef = "${colLetters[colIdx]}1"
                sheetSb.append("""<c r="$cellRef" t="inlineStr"><is><t>${escapeXml(colTitle)}</t></is></c>""")
            }
            sheetSb.append("""</row>""")

            // Rows 2..N: Vocabulary items
            for ((idx, w) in words.withIndex()) {
                val rowNum = idx + 2
                val cells = listOf(w.word, w.displayPartOfSpeech, w.pronunciation, w.meaning, w.example, w.translation, w.topic, w.level)
                sheetSb.append("""<row r="$rowNum">""")
                for ((colIdx, cellVal) in cells.withIndex()) {
                    val cellRef = "${colLetters[colIdx]}$rowNum"
                    sheetSb.append("""<c r="$cellRef" t="inlineStr"><is><t>${escapeXml(cellVal)}</t></is></c>""")
                }
                sheetSb.append("""</row>""")
            }

            sheetSb.append("""</sheetData></worksheet>""")
            zos.write(sheetSb.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    fun getFormatInfo(format: String): Triple<String, String, String> {
        return when (format.lowercase()) {
            FORMAT_WORD, "doc", "word" -> Triple(
                "docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "Word (.docx)"
            )
            FORMAT_EXCEL, "xls", "excel" -> Triple(
                "xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "Excel (.xlsx)"
            )
            else -> Triple(
                "txt",
                "text/plain",
                "Văn bản (.txt)"
            )
        }
    }

    fun downloadSampleFile(
        context: Context,
        format: String,
        shareFile: Boolean = false
    ) {
        try {
            val (ext, mimeType, label) = getFormatInfo(format)
            val filename = "tu_vung_mau_BQ_VocaPlay.$ext"
            val bytes = when (ext) {
                "docx" -> buildWordDocxBytes(sampleWords, "FILE TỪ VỰNG MẪU - BQ VOCAPLAY")
                "xlsx" -> buildExcelXlsxBytes(sampleWords)
                else -> buildTxtBytes(sampleWords)
            }

            // Save to Downloads
            saveBytesToDownloads(context, filename, mimeType, bytes)

            if (shareFile) {
                shareBytesFile(
                    context = context,
                    filename = filename,
                    mimeType = mimeType,
                    bytes = bytes,
                    subject = "File từ vựng mẫu $label - BQ VocaPlay",
                    text = "File từ vựng mẫu định dạng $label của ứng dụng BQ VocaPlay."
                )
            }

            Toast.makeText(
                context,
                "✅ Đã xuất file mẫu $label vào Tải xuống: Downloads/$filename",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                context,
                "❌ Không thể xuất file mẫu: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    suspend fun exportVocabularyFile(
        context: Context,
        words: List<Word>,
        format: String
    ) {
        withContext(Dispatchers.IO) {
            try {
                if (words.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Kho từ vựng đang rỗng, không có dữ liệu để xuất!", Toast.LENGTH_SHORT).show()
                    }
                    return@withContext
                }

                val (ext, mimeType, label) = getFormatInfo(format)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val filename = "BQ_VocaPlay_TuVung_$timeStamp.$ext"

                val bytes = when (ext) {
                    "docx" -> buildWordDocxBytes(words, "KHO TỪ VỰNG TIẾNG ANH (${words.size} TỪ) - BQ VOCAPLAY")
                    "xlsx" -> buildExcelXlsxBytes(words)
                    else -> buildTxtBytes(words)
                }

                saveBytesToDownloads(context, filename, mimeType, bytes)

                withContext(Dispatchers.Main) {
                    shareBytesFile(
                        context = context,
                        filename = filename,
                        mimeType = mimeType,
                        bytes = bytes,
                        subject = "Chia sẻ kho từ vựng BQ VocaPlay ($filename)",
                        text = "Danh sách ${words.size} từ vựng định dạng $label xuất từ ứng dụng BQ VocaPlay."
                    )
                    Toast.makeText(
                        context,
                        "✅ Đã xuất ${words.size} từ vựng ra file $label (Downloads/$filename)!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Lỗi khi xuất file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun saveBytesToDownloads(context: Context, filename: String, mimeType: String, bytes: ByteArray) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    }
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = File(downloadsDir, filename)
                file.writeBytes(bytes)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun shareBytesFile(
        context: Context,
        filename: String,
        mimeType: String,
        bytes: ByteArray,
        subject: String,
        text: String
    ) {
        try {
            val cacheFile = File(context.cacheDir, filename)
            cacheFile.writeBytes(bytes)
            val contentUri: Uri = try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            } catch (_: Exception) {
                Uri.fromFile(cacheFile)
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Lưu hoặc chia sẻ file qua...")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Parses any uploaded file (TXT, CSV, Word .docx/.doc, Excel .xlsx/.xls) into rows of columns.
     */
    fun parseUploadedFile(context: Context, uri: Uri): List<List<String>> {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return emptyList()
        if (bytes.isEmpty()) return emptyList()

        val fileName = getFileName(context, uri).lowercase()

        // Check if ZIP archive (.docx or .xlsx)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            var wordDocXml: String? = null
            var excelSheetXml: String? = null
            val sharedStrings = mutableListOf<String>()

            try {
                ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val entryName = entry.name.lowercase()
                        when {
                            entryName == "word/document.xml" -> {
                                wordDocXml = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            entryName.endsWith("sharedstrings.xml") -> {
                                val ssXml = zis.readBytes().toString(Charsets.UTF_8)
                                parseExcelSharedStrings(ssXml, sharedStrings)
                            }
                            entryName.contains("worksheets/sheet") && entryName.endsWith(".xml") -> {
                                if (excelSheetXml == null || entryName.endsWith("sheet1.xml")) {
                                    excelSheetXml = zis.readBytes().toString(Charsets.UTF_8)
                                }
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            if (!wordDocXml.isNullOrBlank()) {
                val docxRows = parseWordDocxXml(wordDocXml!!)
                if (docxRows.isNotEmpty()) return docxRows
            }
            if (!excelSheetXml.isNullOrBlank()) {
                val xlsxRows = parseExcelSheetXml(excelSheetXml!!, sharedStrings)
                if (xlsxRows.isNotEmpty()) return xlsxRows
            }
        }

        // Check if legacy OLE2 Binary (.doc / .xls) starting with D0 CF 11 E0
        if (bytes.size >= 8 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
        ) {
            val extractedText = extractTextFromLegacyOfficeBinary(bytes)
            val legacyRows = parsePlainTextRows(extractedText)
            if (legacyRows.isNotEmpty()) return legacyRows
        }

        // Decode text (handle UTF-16 BOM or UTF-8 BOM)
        val text = decodeBytesToText(bytes)

        // Check if HTML / XML table (e.g. Word .doc or Excel .xls saved as HTML/XML)
        if (text.contains("<tr", ignoreCase = true) && (text.contains("<td", ignoreCase = true) || text.contains("<Data", ignoreCase = true))) {
            val htmlRows = parseHtmlOrXmlTableRows(text)
            if (htmlRows.isNotEmpty()) return htmlRows
        }

        // Check if Word XML 2003 (<w:wordDocument> or <w:tbl>)
        if (text.contains("<w:tr", ignoreCase = true) || text.contains("<w:p", ignoreCase = true)) {
            val xmlRows = parseWordDocxXml(text)
            if (xmlRows.isNotEmpty()) return xmlRows
        }

        // Standard TXT / CSV / TSV
        return parsePlainTextRows(text)
    }

    fun parseWordDocxXml(documentXml: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()

        // 1. Parse rows from Word tables (<w:tbl> -> <w:tr> -> <w:tc>)
        val trMatcher = Pattern.compile("<w:tr[\\s>](.*?)</w:tr>", Pattern.DOTALL).matcher(documentXml)
        while (trMatcher.find()) {
            val trContent = trMatcher.group(1) ?: continue
            val tcMatcher = Pattern.compile("<w:tc[\\s>](.*?)</w:tc>", Pattern.DOTALL).matcher(trContent)
            val rowCells = mutableListOf<String>()
            while (tcMatcher.find()) {
                val tcContent = tcMatcher.group(1) ?: ""
                val cellText = extractTextFromWordParagraphs(tcContent)
                rowCells.add(cellText.trim())
            }
            if (rowCells.count { it.isNotBlank() } >= 2) {
                rows.add(rowCells)
            } else if (rowCells.size == 1 && rowCells[0].isNotBlank()) {
                val splitCols = splitDelimitedLine(rowCells[0])
                if (splitCols.size >= 2) rows.add(splitCols)
            }
        }

        // 2. Also parse paragraphs outside tables (in case user typed lines in Word without a table)
        val xmlWithoutTables = documentXml.replace(Regex("<w:tbl[\\s>].*?</w:tbl>", RegexOption.DOT_MATCHES_ALL), "")
        val pMatcher = Pattern.compile("<w:p[\\s>](.*?)</w:p>", Pattern.DOTALL).matcher(xmlWithoutTables)
        while (pMatcher.find()) {
            val pContent = pMatcher.group(1) ?: continue
            val lineText = extractWtTags(pContent).trim()
            if (lineText.isNotBlank()) {
                val cols = splitDelimitedLine(lineText)
                if (cols.size >= 2) {
                    rows.add(cols)
                }
            }
        }

        return rows
    }

    private fun extractTextFromWordParagraphs(xmlChunk: String): String {
        val pMatcher = Pattern.compile("<w:p[\\s>](.*?)</w:p>", Pattern.DOTALL).matcher(xmlChunk)
        val parts = mutableListOf<String>()
        while (pMatcher.find()) {
            val pText = extractWtTags(pMatcher.group(1) ?: "").trim()
            if (pText.isNotBlank()) parts.add(pText)
        }
        return if (parts.isNotEmpty()) {
            parts.joinToString(" ")
        } else {
            extractWtTags(xmlChunk).trim()
        }
    }

    private fun extractWtTags(xmlChunk: String): String {
        val sb = StringBuilder()
        val tMatcher = Pattern.compile("<w:t(?:\\s[^>]*)?>(.*?)</w:t>", Pattern.DOTALL).matcher(xmlChunk)
        while (tMatcher.find()) {
            val raw = tMatcher.group(1) ?: ""
            sb.append(unescapeXml(raw))
        }
        return sb.toString()
    }

    private fun parseExcelSharedStrings(ssXml: String, outList: MutableList<String>) {
        val siMatcher = Pattern.compile("<si[^>]*>(.*?)</si>", Pattern.DOTALL).matcher(ssXml)
        var foundSi = false
        while (siMatcher.find()) {
            foundSi = true
            val siContent = siMatcher.group(1) ?: ""
            val tMatcher = Pattern.compile("<t[^>]*>(.*?)</t>", Pattern.DOTALL).matcher(siContent)
            val sb = StringBuilder()
            while (tMatcher.find()) {
                sb.append(unescapeXml(tMatcher.group(1) ?: ""))
            }
            outList.add(sb.toString())
        }
        if (!foundSi) {
            val tMatcher = Pattern.compile("<t[^>]*>(.*?)</t>", Pattern.DOTALL).matcher(ssXml)
            while (tMatcher.find()) {
                outList.add(unescapeXml(tMatcher.group(1) ?: ""))
            }
        }
    }

    private fun parseExcelSheetXml(sheetXml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val rowMatcher = Pattern.compile("<row[^>]*>(.*?)</row>", Pattern.DOTALL).matcher(sheetXml)
        while (rowMatcher.find()) {
            val rowContent = rowMatcher.group(1) ?: ""
            val cellMatcher = Pattern.compile("<c([^>]*)>(.*?)</c>", Pattern.DOTALL).matcher(rowContent)
            val cellValues = mutableListOf<String>()
            while (cellMatcher.find()) {
                val cellAttrs = cellMatcher.group(1) ?: ""
                val cellInner = cellMatcher.group(2) ?: ""

                // Determine column index from r="A1", "B1", etc. if present
                val refMatcher = Pattern.compile("r=[\"']([A-Z]+)\\d+[\"']").matcher(cellAttrs)
                val targetColIndex = if (refMatcher.find()) {
                    val colLetters = refMatcher.group(1) ?: "A"
                    columnLettersToIndex(colLetters)
                } else {
                    cellValues.size
                }

                while (cellValues.size < targetColIndex) {
                    cellValues.add("")
                }

                val isSharedString = cellAttrs.contains("t=\"s\"") || cellAttrs.contains("t='s'")
                val isInlineString = cellAttrs.contains("t=\"inlineStr\"") || cellAttrs.contains("t='inlineStr'")

                var valStr = ""
                if (isInlineString) {
                    val tMatcher = Pattern.compile("<t[^>]*>(.*?)</t>", Pattern.DOTALL).matcher(cellInner)
                    val sb = StringBuilder()
                    while (tMatcher.find()) {
                        sb.append(unescapeXml(tMatcher.group(1) ?: ""))
                    }
                    valStr = sb.toString()
                } else if (isSharedString) {
                    val vMatcher = Pattern.compile("<v>(.*?)</v>").matcher(cellInner)
                    if (vMatcher.find()) {
                        val idx = vMatcher.group(1)?.trim()?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) {
                            valStr = sharedStrings[idx]
                        }
                    }
                } else {
                    val vMatcher = Pattern.compile("<v>(.*?)</v>").matcher(cellInner)
                    if (vMatcher.find()) {
                        valStr = unescapeXml(vMatcher.group(1) ?: "")
                    } else {
                        val tMatcher = Pattern.compile("<t[^>]*>(.*?)</t>", Pattern.DOTALL).matcher(cellInner)
                        if (tMatcher.find()) {
                            valStr = unescapeXml(tMatcher.group(1) ?: "")
                        }
                    }
                }

                if (cellValues.size == targetColIndex) {
                    cellValues.add(valStr.trim())
                } else if (targetColIndex in cellValues.indices) {
                    cellValues[targetColIndex] = valStr.trim()
                }
            }
            if (cellValues.any { it.isNotBlank() }) {
                if (cellValues.count { it.isNotBlank() } == 1) {
                    val single = cellValues.first { it.isNotBlank() }
                    val split = splitDelimitedLine(single)
                    if (split.size >= 2) {
                        rows.add(split)
                    } else {
                        rows.add(cellValues)
                    }
                } else {
                    rows.add(cellValues)
                }
            }
        }
        return rows
    }

    private fun columnLettersToIndex(letters: String): Int {
        var result = 0
        for (ch in letters.uppercase()) {
            if (ch in 'A'..'Z') {
                result = result * 26 + (ch - 'A' + 1)
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun parseHtmlOrXmlTableRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val trMatcher = Pattern.compile("<(?:tr|Row)[^>]*>(.*?)</(?:tr|Row)>", Pattern.DOTALL or Pattern.CASE_INSENSITIVE).matcher(text)
        while (trMatcher.find()) {
            val trInner = trMatcher.group(1) ?: ""
            val tdMatcher = Pattern.compile("<(?:td|th|Cell|Data)[^>]*>(.*?)</(?:td|th|Cell|Data)>", Pattern.DOTALL or Pattern.CASE_INSENSITIVE).matcher(trInner)
            val cols = mutableListOf<String>()
            while (tdMatcher.find()) {
                val rawCell = tdMatcher.group(1) ?: ""
                val stripped = unescapeXml(rawCell.replace(Regex("<[^>]+>"), " ")).replace(Regex("\\s+"), " ").trim()
                cols.add(stripped)
            }
            if (cols.count { it.isNotBlank() } >= 2) {
                rows.add(cols)
            }
        }
        return rows
    }

    fun parsePlainTextRows(text: String): List<List<String>> {
        val lines = text.split(Regex("\r?\n"))
        val result = mutableListOf<List<String>>()
        for (line in lines) {
            val trimmed = line.trim().removePrefix("\uFEFF")
            if (trimmed.isBlank()) continue
            val cols = splitDelimitedLine(trimmed)
            if (cols.any { it.isNotBlank() }) {
                result.add(cols)
            }
        }
        return result
    }

    private fun splitDelimitedLine(trimmed: String): List<String> {
        val delimiter = when {
            trimmed.contains("|") -> "|"
            trimmed.contains("\t") -> "\t"
            trimmed.contains(";") -> ";"
            trimmed.contains(",") -> ","
            trimmed.contains(" - ") -> " - "
            trimmed.contains(" : ") -> " : "
            else -> ","
        }
        return trimmed.split(delimiter).map { col ->
            col.trim().removeSurrounding("\"").removeSurrounding("'")
        }
    }

    private fun decodeBytesToText(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            }
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun extractTextFromLegacyOfficeBinary(bytes: ByteArray): String {
        val sb = StringBuilder()
        // Extract printable UTF-16LE sequences and ASCII sequences
        val utf16Text = try {
            String(bytes, Charsets.UTF_16LE)
        } catch (_: Exception) {
            ""
        }
        for (line in utf16Text.split(Regex("[\r\n\u0007\u0000]+"))) {
            val clean = line.filter { it.code in 32..0x24F || it.code in 0x1E00..0x1EFF || it == '|' || it == '\t' }.trim()
            if (clean.length >= 3 && (clean.contains("|") || clean.contains("-") || clean.contains(",") || clean.contains("\t"))) {
                sb.append(clean).append("\n")
            }
        }
        return sb.toString()
    }

    fun getFileName(context: Context, uri: Uri): String {
        var result = ""
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx != -1) {
                            result = cursor.getString(nameIdx) ?: ""
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (result.isBlank()) {
            result = uri.path?.substringAfterLast('/') ?: "imported_file"
        }
        return result
    }
}
