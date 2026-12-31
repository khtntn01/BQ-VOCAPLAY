package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.SentencePattern
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object SentenceFileHelper {
    const val FORMAT_TXT = "txt"
    const val FORMAT_WORD = "docx"
    const val FORMAT_EXCEL = "xlsx"

    val headerColumns = listOf(
        "Tiếng Anh",
        "Phiên âm",
        "Nghĩa tiếng Việt",
        "Chủ đề",
        "Trình độ"
    )

    val samplePatterns: List<SentencePattern> = listOf(
        SentencePattern(
            structure = "Could you please repeat that?",
            pronunciation = "/kʊd juː pliːz rɪˈpiːt ðæt/",
            meaning = "Bạn có thể nhắc lại điều đó được không?",
            example = "Sorry, I didn't hear clearly. Could you please repeat that?",
            exampleTranslation = "Xin lỗi, tôi chưa nghe rõ. Bạn có thể nhắc lại được không?",
            topic = "Giao tiếp hàng ngày",
            level = "A2"
        ),
        SentencePattern(
            structure = "How long does it take to get to ...?",
            pronunciation = "/haʊ lɒŋ dʌz ɪt teɪk tə ɡet tuː/",
            meaning = "Mất bao lâu để đi đến ...?",
            example = "How long does it take to get to the airport?",
            exampleTranslation = "Mất bao lâu để đi đến sân bay?",
            topic = "Du lịch & Hỏi đường",
            level = "A2"
        ),
        SentencePattern(
            structure = "Would you mind + V-ing?",
            pronunciation = "/wʊd juː maɪnd/",
            meaning = "Bạn có phiền nếu làm việc gì đó không?",
            example = "Would you mind opening the window?",
            exampleTranslation = "Bạn có phiền mở cửa sổ giúp tôi không?",
            topic = "Giao tiếp hàng ngày",
            level = "B1"
        ),
        SentencePattern(
            structure = "I'm looking forward to + V-ing.",
            pronunciation = "/aɪm ˈlʊkɪŋ ˈfɔːrwərd tuː/",
            meaning = "Tôi rất mong chờ được làm gì đó.",
            example = "I'm looking forward to meeting you soon.",
            exampleTranslation = "Tôi rất mong chờ được sớm gặp bạn.",
            topic = "Công việc & Phỏng vấn",
            level = "B1"
        ),
        SentencePattern(
            structure = "Can I see the menu, please?",
            pronunciation = "/kæn aɪ siː ðə ˈmenjuː pliːz/",
            meaning = "Cho tôi xem thực đơn được không?",
            example = "Excuse me, can I see the menu, please?",
            exampleTranslation = "Xin lỗi, cho tôi xem thực đơn được không ạ?",
            topic = "Nhà hàng & Ăn uống",
            level = "A1"
        )
    )

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    fun buildTxtString(items: List<SentencePattern>): String {
        val sb = StringBuilder()
        sb.append(headerColumns.joinToString(" | ")).append("\n")
        for (s in items) {
            sb.append(
                listOf(
                    s.structure,
                    s.pronunciation,
                    s.meaning,
                    s.topic,
                    s.level
                ).joinToString(" | ") { it.replace(Regex("[\r\n|]+"), " ").trim() }
            ).append("\n")
        }
        return sb.toString()
    }

    fun buildWordDocxBytes(
        items: List<SentencePattern>,
        title: String = "DANH SÁCH MẪU CÂU TIẾNG ANH - BQ VOCAPLAY"
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("[Content_Types].xml"))
            zos.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>""".toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("_rels/.rels"))
            zos.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>""".toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("word/document.xml"))
            val docSb = StringBuilder()
            docSb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            docSb.append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
            docSb.append("""<w:p><w:r><w:rPr><w:b/><w:sz w:val="28"/></w:rPr><w:t>${escapeXml(title)}</w:t></w:r></w:p>""")
            docSb.append("""<w:p><w:r><w:t>Bạn có thể chỉnh sửa trực tiếp bảng mẫu câu dưới đây (5 cột: Tiếng Anh, Phiên âm, Nghĩa tiếng Việt, Chủ đề, Trình độ) hoặc thêm dòng mới rồi tải lên BQ VocaPlay.</w:t></w:r></w:p>""")
            docSb.append("""<w:tbl><w:tblPr><w:tblBorders>""")
            docSb.append("""<w:top w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:left w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:bottom w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:right w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>""")
            docSb.append("""<w:insideH w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>""")
            docSb.append("""<w:insideV w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>""")
            docSb.append("""</w:tblBorders></w:tblPr>""")

            docSb.append("<w:tr>")
            for (col in headerColumns) {
                docSb.append("""<w:tc><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>${escapeXml(col)}</w:t></w:r></w:p></w:tc>""")
            }
            docSb.append("</w:tr>")

            for (s in items) {
                val cells = listOf(
                    s.structure,
                    s.pronunciation,
                    s.meaning,
                    s.topic,
                    s.level
                )
                docSb.append("<w:tr>")
                for (cell in cells) {
                    docSb.append("""<w:tc><w:p><w:r><w:t>${escapeXml(cell)}</w:t></w:r></w:p></w:tc>""")
                }
                docSb.append("</w:tr>")
            }

            docSb.append("</w:tbl><w:sectPr/></w:body></w:document>")
            zos.write(docSb.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    fun buildExcelXlsxBytes(items: List<SentencePattern>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("[Content_Types].xml"))
            zos.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>""".toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("_rels/.rels"))
            zos.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("xl/workbook.xml"))
            zos.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="MauCau" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zos.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>""".toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val sheetSb = StringBuilder()
            sheetSb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sheetSb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            val colLetters = arrayOf("A", "B", "C", "D", "E")

            sheetSb.append("""<row r="1">""")
            for ((colIdx, colTitle) in headerColumns.withIndex()) {
                sheetSb.append("""<c r="${colLetters[colIdx]}1" t="inlineStr"><is><t>${escapeXml(colTitle)}</t></is></c>""")
            }
            sheetSb.append("""</row>""")

            for ((idx, s) in items.withIndex()) {
                val rowNum = idx + 2
                val cells = listOf(
                    s.structure,
                    s.pronunciation,
                    s.meaning,
                    s.topic,
                    s.level
                )
                sheetSb.append("""<row r="$rowNum">""")
                for ((colIdx, valStr) in cells.withIndex()) {
                    sheetSb.append("""<c r="${colLetters[colIdx]}$rowNum" t="inlineStr"><is><t>${escapeXml(valStr)}</t></is></c>""")
                }
                sheetSb.append("""</row>""")
            }

            sheetSb.append("""</sheetData></worksheet>""")
            zos.write(sheetSb.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    fun parseRowsToSentencePatterns(rows: List<List<String>>): Pair<List<SentencePattern>, Int> {
        val result = mutableListOf<SentencePattern>()
        var errors = 0
        val headerKeywords = setOf(
            "tiếng anh", "tieng anh", "english",
            "structure", "pattern", "sentence", "cấu trúc câu", "cau truc cau",
            "cấu trúc", "mẫu câu", "mau cau", "stt"
        )

        fun isIpaOrBlank(text: String): Boolean {
            val s = text.trim()
            return s.isEmpty() || s.startsWith("/") || s.startsWith("[") ||
                s.contains("/") || s.contains("ˈ") || s.contains("ˌ") || s.contains("ə")
        }

        for (rawCols in rows) {
            val cols = rawCols.map { it.trim().removePrefix("\uFEFF") }
            val cleaned = cols.dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
            if (cleaned.isEmpty()) continue
            if (cleaned.all { it.matches(Regex("^[:\\-=\\s]+$")) }) continue

            val first = cleaned[0].lowercase()
            if (first in headerKeywords ||
                first.startsWith("tiếng anh") ||
                first.startsWith("tieng anh") ||
                first.startsWith("english") ||
                first.startsWith("cấu trúc câu") ||
                first.startsWith("mẫu câu")
            ) {
                continue
            }

            // Skip leading serial number column if present (e.g. STT | Tiếng Anh | Phiên âm | Nghĩa | Chủ đề | Trình độ)
            val adjusted = if (first.matches(Regex("^\\d+$")) && cleaned.size >= 6) {
                cleaned.drop(1)
            } else {
                cleaned
            }

            val structure = adjusted.getOrNull(0).orEmpty().trim()
            if (structure.isBlank()) {
                errors++
                continue
            }

            var pronunciation = ""
            var meaning = ""
            var example = ""
            var exampleTranslation = ""
            var topic = "Mẫu câu nhập"
            var level = "A2"

            when {
                adjusted.size >= 7 -> {
                    // Legacy 7-column compatibility: Cấu trúc | Phiên âm | Nghĩa | Ví dụ | Dịch ví dụ | Chủ đề | Trình độ
                    pronunciation = adjusted[1]
                    meaning = adjusted[2]
                    example = adjusted[3]
                    exampleTranslation = adjusted[4]
                    topic = adjusted[5].ifBlank { "Mẫu câu nhập" }
                    level = adjusted[6].ifBlank { "A2" }
                }
                adjusted.size >= 5 -> {
                    // Standard 5-column format: Tiếng Anh | Phiên âm | Nghĩa tiếng Việt | Chủ đề | Trình độ
                    pronunciation = adjusted[1]
                    meaning = adjusted[2]
                    topic = adjusted[3].ifBlank { "Mẫu câu nhập" }
                    level = adjusted[4].ifBlank { "A2" }
                }
                adjusted.size == 4 -> {
                    val col1 = adjusted[1]
                    if (isIpaOrBlank(col1)) {
                        pronunciation = col1
                        meaning = adjusted[2]
                        topic = adjusted[3].ifBlank { "Mẫu câu nhập" }
                    } else {
                        meaning = col1
                        topic = adjusted[2].ifBlank { "Mẫu câu nhập" }
                        level = adjusted[3].ifBlank { "A2" }
                    }
                }
                adjusted.size == 3 -> {
                    val col1 = adjusted[1]
                    if (isIpaOrBlank(col1)) {
                        pronunciation = col1
                        meaning = adjusted[2]
                    } else {
                        meaning = col1
                        topic = adjusted[2].ifBlank { "Mẫu câu nhập" }
                    }
                }
                adjusted.size == 2 -> {
                    meaning = adjusted[1]
                }
                else -> {
                    errors++
                    continue
                }
            }

            if (meaning.isBlank()) {
                errors++
                continue
            }

            result.add(
                SentencePattern(
                    structure = structure,
                    pronunciation = pronunciation,
                    meaning = meaning,
                    example = example,
                    exampleTranslation = exampleTranslation,
                    topic = topic,
                    level = level
                )
            )
        }
        return Pair(result, errors)
    }

    fun downloadSampleFile(context: Context, format: String, shareFile: Boolean = false) {
        try {
            val (ext, mimeType, label) = VocabFileHelper.getFormatInfo(format)
            val filename = "mau_cau_mau_BQ_VocaPlay.$ext"
            val bytes = when (ext) {
                "docx" -> buildWordDocxBytes(samplePatterns, "FILE MẪU CÂU TIẾNG ANH MẪU - BQ VOCAPLAY")
                "xlsx" -> buildExcelXlsxBytes(samplePatterns)
                else -> buildTxtString(samplePatterns).toByteArray(Charsets.UTF_8)
            }
            saveBytesToDownloads(context, filename, mimeType, bytes)
            if (shareFile) {
                shareBytesFile(
                    context, filename, mimeType, bytes,
                    subject = "File mẫu câu tiếng Anh mẫu ($label) - BQ VocaPlay",
                    text = "File mẫu câu tiếng Anh mẫu định dạng $label của ứng dụng BQ VocaPlay."
                )
            }
            Toast.makeText(context, "✅ Đã tải file mẫu câu $label vào Downloads/$filename", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(context, "❌ Không thể xuất file mẫu: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    suspend fun exportSentenceFile(context: Context, items: List<SentencePattern>, format: String) {
        withContext(Dispatchers.IO) {
            try {
                if (items.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Kho mẫu câu đang trống, không có dữ liệu để xuất!", Toast.LENGTH_SHORT).show()
                    }
                    return@withContext
                }
                val (ext, mimeType, label) = VocabFileHelper.getFormatInfo(format)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val filename = "BQ_VocaPlay_MauCau_$timeStamp.$ext"
                val bytes = when (ext) {
                    "docx" -> buildWordDocxBytes(items, "KHO MẪU CÂU TIẾNG ANH (${items.size} CÂU) - BQ VOCAPLAY")
                    "xlsx" -> buildExcelXlsxBytes(items)
                    else -> buildTxtString(items).toByteArray(Charsets.UTF_8)
                }
                saveBytesToDownloads(context, filename, mimeType, bytes)
                withContext(Dispatchers.Main) {
                    shareBytesFile(
                        context, filename, mimeType, bytes,
                        subject = "Chia sẻ kho mẫu câu BQ VocaPlay ($filename)",
                        text = "Danh sách ${items.size} mẫu câu tiếng Anh định dạng $label xuất từ BQ VocaPlay."
                    )
                    Toast.makeText(
                        context,
                        "✅ Đã xuất ${items.size} mẫu câu ra file $label (Downloads/$filename)!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Lỗi khi xuất file mẫu câu: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun saveBytesToDownloads(context: Context, filename: String, mimeType: String, bytes: ByteArray) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val cv = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(bytes) }
                }
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!dir.exists()) dir.mkdirs()
                File(dir, filename).writeBytes(bytes)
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
            val contentUri = try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            } catch (_: Exception) {
                Uri.fromFile(cacheFile)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Lưu hoặc chia sẻ file mẫu câu...")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
