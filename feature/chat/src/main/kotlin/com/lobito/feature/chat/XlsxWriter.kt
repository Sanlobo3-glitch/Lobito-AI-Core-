package com.lobito.feature.chat
import android.app.Application
import android.content.ContentValues
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
object XlsxWriter {
    fun saveFromResponse(app: Application, resp: String): String? {
        val csv = Regex("```csv\\s*(.*?)```", RegexOption.DOT_MATCHES_ALL).find(resp)?.groupValues?.get(1)?.trim() ?: return null
        val rows = csv.lines().filter { it.isNotBlank() }.map { parseLine(it) }
        if (rows.isEmpty()) return null
        val widths = (0 until rows.maxOf { it.size }).map { c -> (rows.maxOf { it.getOrElse(c){""}.length } + 2).coerceIn(10, 60) }
        val sheet = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><cols>")
        widths.forEachIndexed { i, w -> sheet.append("<col min=\"${i+1}\" max=\"${i+1}\" width=\"$w\" customWidth=\"1\"/>") }
        sheet.append("</cols><sheetData>")
        rows.forEachIndexed { r, row ->
            sheet.append("<row r=\"${r+1}\">")
            row.forEachIndexed { c, v ->
                val ref = colName(c) + (r+1); val style = if (r == 0) " s=\"1\"" else ""
                val num = v.trim().toDoubleOrNull()
                if (r > 0 && num != null && v.trim().all { it.isDigit() || it=='.' || it=='-' })
                    sheet.append("<c r=\"$ref\"$style><v>$num</v></c>")
                else sheet.append("<c r=\"$ref\"$style t=\"inlineStr\"><is><t>${esc(v)}</t></is></c>")
            }
            sheet.append("</row>")
        }
        sheet.append("</sheetData></worksheet>")
        val styles = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font></fonts><fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF5B4CAD\"/></patternFill></fill></fills><borders count=\"1\"><border/></borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/><xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/></cellXfs></styleSheet>"
        val files = mapOf(
            "[Content_Types].xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>",
            "_rels/.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>",
            "xl/workbook.xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Lobito\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>",
            "xl/styles.xml" to styles,
            "xl/worksheets/sheet1.xml" to sheet.toString()
        )
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip -> files.forEach { (n, c) -> zip.putNextEntry(ZipEntry(n)); zip.write(c.toByteArray()); zip.closeEntry() } }
        val name = "lobito_" + System.currentTimeMillis() + ".xlsx"
        val values = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, name); put(MediaStore.Downloads.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") }
        val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        app.contentResolver.openOutputStream(uri)?.use { it.write(bos.toByteArray()) }
        return name
    }
    private fun esc(s: String) = s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
    private fun colName(c: Int): String { var n=c; var s=""; do { s=('A'+n%26)+s; n=n/26-1 } while(n>=0); return s }
    private fun parseLine(line: String): List<String> {
        val out=mutableListOf<String>(); val sb=StringBuilder(); var q=false; var i=0
        while(i<line.length){ val ch=line[i]
            if(ch=='"'){ if(q && i+1<line.length && line[i+1]=='"'){sb.append('"');i++} else q=!q }
            else if(ch==',' && !q){ out.add(sb.toString()); sb.clear() } else sb.append(ch); i++ }
        out.add(sb.toString()); return out
    }
}
