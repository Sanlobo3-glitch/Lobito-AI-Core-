package com.lobito.feature.chat
import android.app.Application
import android.content.ContentValues
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object DocWriter {
    fun saveFromResponse(app: Application, resp: String): String? {
        val doc = Regex("```(?:documento|document|doc|docx|word|pdf|markdown|md|texto)\\s*(.*?)```", RegexOption.DOT_MATCHES_ALL).find(resp)?.groupValues?.get(1)?.trim() ?: return null
        val lines = doc.lines()
        val ts = System.currentTimeMillis()
        save(app, "lobito_$ts.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", docx(lines))
        save(app, "lobito_$ts.pdf", "application/pdf", pdf(lines))
        return "lobito_$ts.docx y .pdf"
    }
    fun saveOne(app: Application, resp: String, pdf: Boolean): String? {
        val doc = Regex("```(?:documento|document|doc|docx|word|pdf|markdown|md|texto)\\s*(.*?)```", RegexOption.DOT_MATCHES_ALL).find(resp)?.groupValues?.get(1)?.trim() ?: return null
        val ts = System.currentTimeMillis()
        return if (pdf) { save(app, "lobito_$ts.pdf", "application/pdf", pdf(doc.lines())); "lobito_$ts.pdf" }
        else { save(app, "lobito_$ts.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", docx(doc.lines())); "lobito_$ts.docx" }
    }
    private fun save(app: Application, name: String, mime: String, bytes: ByteArray) {
        val v = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, name); put(MediaStore.Downloads.MIME_TYPE, mime) }
        val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return
        app.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
    }
    private fun clean(s: String) = s.replace("**","").replace("*","").trim()
    private fun esc(s: String) = clean(s).replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
    private fun docx(lines: List<String>): ByteArray {
        val body = StringBuilder()
        lines.forEach { l ->
            val t = l.trim()
            when {
                t.startsWith("# ") -> body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/></w:pPr><w:r><w:t xml:space=\"preserve\">${esc(t.drop(2))}</w:t></w:r></w:p>")
                t.startsWith("## ") -> body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading2\"/></w:pPr><w:r><w:t xml:space=\"preserve\">${esc(t.drop(3))}</w:t></w:r></w:p>")
                t.isEmpty() -> body.append("<w:p/>")
                else -> body.append("<w:p><w:r><w:t xml:space=\"preserve\">${esc(t)}</w:t></w:r></w:p>")
            }
        }
        val files = mapOf(
            "[Content_Types].xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/><Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/></Types>",
            "_rels/.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>",
            "word/_rels/document.xml.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>",
            "word/styles.xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:rPr><w:b/><w:sz w:val=\"36\"/></w:rPr></w:style><w:style w:type=\"paragraph\" w:styleId=\"Heading2\"><w:name w:val=\"heading 2\"/><w:rPr><w:b/><w:sz w:val=\"28\"/></w:rPr></w:style></w:styles>",
            "word/document.xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>$body</w:body></w:document>"
        )
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z -> files.forEach { (n,c) -> z.putNextEntry(ZipEntry(n)); z.write(c.toByteArray()); z.closeEntry() } }
        return bos.toByteArray()
    }
    private fun pdf(lines: List<String>): ByteArray {
        val doc = PdfDocument(); val paint = Paint().apply { isAntiAlias = true }
        var pageNum = 1; var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
        var y = 60f
        fun newPage() { doc.finishPage(page); pageNum++; page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create()); y = 60f }
        lines.forEach { l ->
            val t = l.trim()
            paint.textSize = when { t.startsWith("# ") -> 20f; t.startsWith("## ") -> 16f; else -> 12f }
            paint.isFakeBoldText = t.startsWith("#")
            val text = clean(t.removePrefix("## ").removePrefix("# "))
            if (text.isEmpty()) { y += 14f; return@forEach }
            var rest = text
            while (rest.isNotEmpty()) {
                var n = paint.breakText(rest, true, 475f, null); if (n <= 0) n = rest.length
                var chunk = rest.substring(0, n)
                if (n < rest.length) { val sp = chunk.lastIndexOf(' '); if (sp > 0) { chunk = chunk.substring(0, sp); n = sp + 1 } }
                if (y > 790f) newPage()
                page.canvas.drawText(chunk, 60f, y, paint); y += paint.textSize + 6f
                rest = rest.substring(n).trimStart()
            }
        }
        doc.finishPage(page)
        val bos = ByteArrayOutputStream(); doc.writeTo(bos); doc.close()
        return bos.toByteArray()
    }
}
