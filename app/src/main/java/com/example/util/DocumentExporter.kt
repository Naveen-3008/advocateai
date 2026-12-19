package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object DocumentExporter {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(48).ifBlank { "nyaya_document" }

    suspend fun exportAndSharePdfAsync(
        context: Context,
        title: String,
        subtitle: String,
        bodyText: String,
        isDraft: Boolean
    ): Result<Unit> = runCatching {
        val outFile = withContext(Dispatchers.IO) {
            generatePdfFile(context.applicationContext, title, subtitle, bodyText, isDraft)
        }
        withContext(Dispatchers.Main) {
            shareFile(context, outFile, "application/pdf", title.ifBlank { "NYAYA Document" })
        }
    }

    suspend fun exportAndShareDocxAsync(
        context: Context,
        title: String,
        bodyText: String,
        isDraft: Boolean
    ): Result<Unit> = runCatching {
        val outFile = withContext(Dispatchers.IO) {
            generateDocxFile(context.applicationContext, title, bodyText, isDraft)
        }
        withContext(Dispatchers.Main) {
            shareFile(
                context,
                outFile,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                title.ifBlank { "NYAYA Draft" }
            )
        }
    }

    suspend fun exportAndShareJsonAsync(
        context: Context,
        fileName: String,
        jsonText: String
    ): Result<Unit> = runCatching {
        val outFile = withContext(Dispatchers.IO) {
            val file = File(exportsDir(context.applicationContext), "${sanitizeFileName(fileName)}.json")
            file.writeText(jsonText, Charsets.UTF_8)
            file
        }
        withContext(Dispatchers.Main) {
            shareFile(context, outFile, "application/json", "NYAYA AI Personal Data Export")
        }
    }

    private fun generatePdfFile(
        context: Context,
        title: String,
        subtitle: String,
        bodyText: String,
        isDraft: Boolean
    ): File {
        val pdf = PdfDocument()
        try {
            val pageWidth = 595 // A4 width in points (72 dpi)
            val pageHeight = 842 // A4 height in points
            val margin = 44
            val contentWidth = pageWidth - margin * 2

            val headerPaint = Paint().apply {
                color = Color.parseColor("#13294B")
                style = Paint.Style.FILL
            }
            val titlePaint = TextPaint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subtitlePaint = TextPaint().apply {
                color = Color.parseColor("#F3E5C2")
                textSize = 11f
                isAntiAlias = true
            }
            val bodyPaint = TextPaint().apply {
                color = Color.parseColor("#1C2331")
                textSize = 11.5f
                isAntiAlias = true
            }
            val footerPaint = TextPaint().apply {
                color = Color.parseColor("#64748B")
                textSize = 9f
                isAntiAlias = true
            }

            val cleanBody = bodyText.trim().ifBlank { "(Empty legal document)" }
            val fullBody = if (isDraft) {
                "DRAFT DOCUMENT — FOR INFORMATION & ADVOCATE REVIEW BEFORE SIGNING OR FILING\n\n$cleanBody"
            } else {
                cleanBody
            }

            val layout = StaticLayout.Builder.obtain(
                fullBody,
                0,
                fullBody.length,
                bodyPaint,
                contentWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.15f)
                .build()

            var lineIdx = 0
            var pageNum = 1
            while (lineIdx < layout.lineCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                val topStartY: Float
                if (pageNum == 1) {
                    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerPaint)
                    canvas.drawText("NYAYA AI — ${title.ifBlank { "Document" }}".take(54), margin.toFloat(), 38f, titlePaint)
                    canvas.drawText(subtitle.take(74), margin.toFloat(), 62f, subtitlePaint)
                    topStartY = 112f
                } else {
                    topStartY = margin.toFloat()
                }

                val availableHeight = pageHeight - margin - 26f - topStartY
                var drawnHeight = 0f
                while (lineIdx < layout.lineCount) {
                    val lineTop = layout.getLineTop(lineIdx)
                    val lineBottom = layout.getLineBottom(lineIdx)
                    val lineHeight = (lineBottom - lineTop).toFloat()
                    if (drawnHeight + lineHeight > availableHeight && drawnHeight > 0f) {
                        break
                    }
                    val baseline = topStartY + drawnHeight + (layout.getLineBaseline(lineIdx) - lineTop)
                    val start = layout.getLineStart(lineIdx)
                    val end = layout.getLineEnd(lineIdx)
                    canvas.drawText(fullBody, start, end, margin.toFloat(), baseline, bodyPaint)
                    drawnHeight += lineHeight
                    lineIdx++
                }

                canvas.drawText(
                    "Generated by NYAYA AI (Informational only — verify with a qualified advocate) • Page $pageNum",
                    margin.toFloat(),
                    (pageHeight - 20).toFloat(),
                    footerPaint
                )
                pdf.finishPage(page)
                pageNum++
            }

            val outFile = File(exportsDir(context), "${sanitizeFileName(title)}.pdf")
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            return outFile
        } finally {
            pdf.close()
        }
    }

    private fun generateDocxFile(
        context: Context,
        title: String,
        bodyText: String,
        isDraft: Boolean
    ): File {
        val outFile = File(exportsDir(context), "${sanitizeFileName(title)}.docx")
        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()

        val rels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        val lines = buildList {
            add("NYAYA AI — ${title.ifBlank { "Document" }}")
            if (isDraft) {
                add("[DRAFT — FOR REVIEW BY A QUALIFIED ADVOCATE BEFORE SIGNING OR FILING]")
            }
            add("")
            addAll(bodyText.ifBlank { "(Empty legal document)" }.split("\n"))
        }

        val paragraphsXml = lines.joinToString("\n") { line ->
            val escaped = line
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            """<w:p><w:r><w:t xml:space="preserve">$escaped</w:t></w:r></w:p>"""
        }

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                $paragraphsXml
                <w:sectPr/>
              </w:body>
            </w:document>
        """.trimIndent()

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun writeEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            writeEntry("[Content_Types].xml", contentTypes)
            writeEntry("_rels/.rels", rels)
            writeEntry("word/document.xml", documentXml)
        }
        return outFile
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share $subject").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }
}
