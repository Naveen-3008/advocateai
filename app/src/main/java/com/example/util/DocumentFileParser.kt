package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream

data class ParsedLegalDocument(
    val fileName: String,
    val mimeType: String,
    val extractedText: String?,
    val pageBitmaps: List<Bitmap>,
    val errorMessage: String? = null,
    val pageCount: Int = 0,
    val formattedSizeLabel: String = ""
)

object DocumentFileParser {

    private const val MAX_FILE_BYTES = 10 * 1024 * 1024L // 10 MB limit for security & memory safety
    private const val MAX_BITMAP_EDGE = 1280

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(dir, "nyaya_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun readUriAsync(context: Context, uri: Uri): ParsedLegalDocument =
        withContext(Dispatchers.IO) {
            readUri(context.applicationContext, uri)
        }

    suspend fun readUrisAsync(context: Context, uris: List<Uri>, maxCount: Int = 4): List<ParsedLegalDocument> =
        withContext(Dispatchers.IO) {
            uris.take(maxCount).map { readUri(context.applicationContext, it) }
        }

    fun readUri(context: Context, uri: Uri): ParsedLegalDocument {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri).orEmpty()
        var fileName = "uploaded_document"
        var fileSize = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)
                }
            }

        if (fileSize > MAX_FILE_BYTES) {
            return errorDoc(
                fileName,
                mimeType,
                "File exceeds the 10 MB upload safety limit."
            )
        }

        val lowerName = fileName.lowercase(Locale.ROOT)
        return try {
            when {
                mimeType.startsWith("image/") || lowerName.endsWith(".png") ||
                    lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".webp") -> {
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return errorDoc(fileName, mimeType, "Unable to read selected image.")
                    if (bytes.size > MAX_FILE_BYTES) {
                        return errorDoc(fileName, mimeType, "Image exceeds 10 MB limit.")
                    }
                    val bmp = decodeScaledBitmap(bytes)
                        ?: return errorDoc(fileName, mimeType, "Could not decode image.")
                    ParsedLegalDocument(
                        fileName = fileName,
                        mimeType = mimeType.ifBlank { "image/*" },
                        extractedText = null,
                        pageBitmaps = listOf(bmp),
                        pageCount = 1,
                        formattedSizeLabel = formatSize(bytes.size.toLong())
                    )
                }

                mimeType == "application/pdf" || lowerName.endsWith(".pdf") -> {
                    val pfd = resolver.openFileDescriptor(uri, "r")
                        ?: return errorDoc(fileName, mimeType, "Unable to open PDF file.")
                    pfd.use { descriptor ->
                        val actualSize = if (fileSize > 0) fileSize else descriptor.statSize
                        if (actualSize > MAX_FILE_BYTES) {
                            return errorDoc(fileName, mimeType, "PDF exceeds the 10 MB upload safety limit.")
                        }
                        val renderer = PdfRenderer(descriptor)
                        renderer.use { pdf ->
                            if (pdf.pageCount <= 0) {
                                return errorDoc(fileName, mimeType, "The selected PDF contains zero readable pages.")
                            }
                            val maxPages = minOf(pdf.pageCount, 4)
                            val bitmaps = mutableListOf<Bitmap>()
                            for (i in 0 until maxPages) {
                                pdf.openPage(i).use { page ->
                                    val scale = minOf(2f, MAX_BITMAP_EDGE.toFloat() / maxOf(page.width, page.height))
                                    val w = maxOf(1, (page.width * scale).toInt())
                                    val h = maxOf(1, (page.height * scale).toInt())
                                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    Canvas(bitmap).drawColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    bitmaps.add(bitmap)
                                }
                            }
                            ParsedLegalDocument(
                                fileName = fileName,
                                mimeType = "application/pdf",
                                extractedText = if (pdf.pageCount > 4) {
                                    "Note: PDF has ${pdf.pageCount} pages; first 4 pages rendered for analysis."
                                } else null,
                                pageBitmaps = bitmaps,
                                pageCount = pdf.pageCount,
                                formattedSizeLabel = if (actualSize > 0) formatSize(actualSize) else "${pdf.pageCount} pages"
                            )
                        }
                    }
                }

                mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
                    lowerName.endsWith(".docx") -> {
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return errorDoc(fileName, mimeType, "Unable to read DOCX file.")
                    if (bytes.size > MAX_FILE_BYTES) {
                        return errorDoc(fileName, mimeType, "DOCX exceeds 10 MB limit.")
                    }
                    val text = extractDocxText(bytes)
                    if (text.isBlank()) {
                        errorDoc(fileName, mimeType, "No readable text found inside DOCX.")
                    } else {
                        ParsedLegalDocument(
                            fileName = fileName,
                            mimeType = mimeType.ifBlank { "application/vnd.openxmlformats-officedocument.wordprocessingml.document" },
                            extractedText = text,
                            pageBitmaps = emptyList(),
                            formattedSizeLabel = formatSize(bytes.size.toLong())
                        )
                    }
                }

                mimeType.startsWith("text/") || lowerName.endsWith(".txt") -> {
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return errorDoc(fileName, mimeType, "Unable to read text file.")
                    if (bytes.size > MAX_FILE_BYTES) {
                        return errorDoc(fileName, mimeType, "Text file exceeds 10 MB limit.")
                    }
                    val text = bytes.toString(Charsets.UTF_8)
                    ParsedLegalDocument(
                        fileName = fileName,
                        mimeType = mimeType.ifBlank { "text/plain" },
                        extractedText = text,
                        pageBitmaps = emptyList(),
                        formattedSizeLabel = formatSize(bytes.size.toLong())
                    )
                }

                else -> errorDoc(
                    fileName,
                    mimeType,
                    "Unsupported file type. Please upload PDF, DOCX, TXT, or scanned image (JPG/PNG)."
                )
            }
        } catch (e: Exception) {
            errorDoc(fileName, mimeType, e.localizedMessage ?: "Failed to parse uploaded document.")
        }
    }

    private fun errorDoc(name: String, mime: String, msg: String) =
        ParsedLegalDocument(name, mime, null, emptyList(), msg)

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return ""
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
        }
    }

    private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > MAX_BITMAP_EDGE || opts.outHeight / sample > MAX_BITMAP_EDGE) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val headers = StringBuilder()
        val body = StringBuilder()
        val footers = StringBuilder()

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val target = when {
                    entry.name == "word/document.xml" -> body
                    entry.name.startsWith("word/header") && entry.name.endsWith(".xml") -> headers
                    entry.name.startsWith("word/footer") && entry.name.endsWith(".xml") -> footers
                    else -> null
                }
                if (target != null) {
                    val xmlBytes = zis.readBytes()
                    parseWordXml(xmlBytes, target)
                }
                entry = zis.nextEntry
            }
        }
        return listOf(headers.toString().trim(), body.toString().trim(), footers.toString().trim())
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
            .trim()
    }

    private fun parseWordXml(xmlBytes: ByteArray, out: StringBuilder) {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "tab" -> out.append("\t")
                        "br", "cr" -> out.append("\n")
                    }
                }
                XmlPullParser.TEXT -> out.append(parser.text)
                XmlPullParser.END_TAG -> {
                    if (parser.name == "p" || parser.name == "tr") {
                        out.append("\n")
                    }
                }
            }
            event = parser.next()
        }
    }
}
