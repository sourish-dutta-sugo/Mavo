package com.mavo.app.services

import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParserFactory

/**
 * Minimal .xlsx (OOXML) reader/writer on stdlib zip + SAX only.
 * XLSX is a zip of XML parts; this covers what transfer files need:
 * multiple sheets, shared strings, inline strings, plain/formula numbers.
 * ponytail: whole workbook is held in memory while reading/writing a sheet
 * stream at a time; upgrade to SAX-streamed zip entry parsing only if
 * real files exceed ~100MB.
 */
object XlsxSupport {
    data class SheetSpec(val name: String, val headers: List<String>, val rows: Iterator<List<String>>)
    data class SheetData(val name: String, val rows: List<List<String>>)

    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun writeWorkbook(out: OutputStream, sheets: List<SheetSpec>, onRow: (Int) -> Unit = {}) {
        var written = 0
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, block: (BufferedWriter) -> Unit) {
                zip.putNextEntry(ZipEntry(name))
                val writer = BufferedWriter(OutputStreamWriter(zip, Charsets.UTF_8))
                try {
                    block(writer)
                } finally {
                    writer.flush() // closing the writer would close the whole zip stream
                }
                zip.closeEntry()
            }
            entry("[Content_Types].xml") { w ->
                w.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                w.write("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
                w.write("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
                w.write("""<Default Extension="xml" ContentType="application/xml"/>""")
                w.write("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
                sheets.forEachIndexed { i, _ ->
                    w.write("""<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
                }
                w.write("</Types>")
            }
            entry("_rels/.rels") { w ->
                w.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                w.write("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                w.write("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""")
                w.write("</Relationships>")
            }
            entry("xl/workbook.xml") { w ->
                w.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                w.write("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
                sheets.forEachIndexed { i, sheet ->
                    val name = escapeXml(sanitizeSheetName(sheet.name)).replace("\"", "&quot;")
                    w.write("""<sheet name="$name" sheetId="${i + 1}" r:id="rId${i + 1}"/>""")
                }
                w.write("</sheets></workbook>")
            }
            entry("xl/_rels/workbook.xml.rels") { w ->
                w.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                w.write("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                sheets.forEachIndexed { i, _ ->
                    w.write("""<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>""")
                }
                w.write("</Relationships>")
            }
            sheets.forEachIndexed { index, sheet ->
                entry("xl/worksheets/sheet${index + 1}.xml") { w ->
                    w.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                    w.write("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                    writeRow(w, 1, sheet.headers)
                    var rowIndex = 1
                    sheet.rows.forEach { row ->
                        rowIndex++
                        writeRow(w, rowIndex, row)
                        written++
                        onRow(written)
                    }
                    w.write("</sheetData></worksheet>")
                }
            }
        }
    }

    private fun writeRow(w: BufferedWriter, rowIndex: Int, values: List<String>) {
        w.write("""<row r="$rowIndex">""")
        values.forEachIndexed { colIndex, value ->
            if (value.isEmpty()) return@forEachIndexed
            val ref = "${columnLetters(colIndex)}$rowIndex"
            if (isNumericCell(value)) {
                w.write("""<c r="$ref"><v>$value</v></c>""")
            } else {
                w.write("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>""")
            }
        }
        w.write("</row>")
    }

    private fun isNumericCell(value: String): Boolean {
        if (value.length > 1 && value.startsWith("0") && value[1].isDigit()) return false // keep IDs/phones intact
        return value.matches(Regex("-?\\d+(\\.\\d+)?"))
    }

    fun readWorkbook(input: java.io.InputStream): List<SheetData> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
                entry = zip.nextEntry
            }
        }
        require(entries.containsKey("xl/workbook.xml")) { "Not a valid Excel file (missing workbook)." }

        val rels = mutableMapOf<String, String>()
        entries["xl/_rels/workbook.xml.rels"]?.let { bytes ->
            parseXml(bytes, object : DefaultHandler() {
                override fun startElement(uri: String, local: String, qName: String, attributes: Attributes) {
                    if (qName.substringAfterLast(':') == "Relationship") {
                        val id = attributes.getValue("Id") ?: return
                        val target = attributes.getValue("Target") ?: return
                        rels[id] = normalizeTarget(target)
                    }
                }
            })
        }

        val sharedStrings = mutableListOf<String>()
        entries["xl/sharedStrings.xml"]?.let { bytes ->
            var current: StringBuilder? = null
            parseXml(bytes, object : DefaultHandler() {
                override fun startElement(uri: String, local: String, qName: String, attributes: Attributes) {
                    when (qName.substringAfterLast(':')) {
                        "si" -> current = StringBuilder()
                        "t" -> { /* text collected in characters() while current != null */ }
                    }
                }
                override fun characters(ch: CharArray, start: Int, length: Int) {
                    current?.append(ch, start, length)
                }
                override fun endElement(uri: String, local: String, qName: String) {
                    if (qName.substringAfterLast(':') == "si") {
                        current?.let { sharedStrings += it.toString() }
                        current = null
                    }
                }
            })
        }

        val sheets = mutableListOf<Pair<String, String>>() // name to r:id
        parseXml(entries.getValue("xl/workbook.xml"), object : DefaultHandler() {
            override fun startElement(uri: String, local: String, qName: String, attributes: Attributes) {
                if (qName.substringAfterLast(':') == "sheet") {
                    val name = attributes.getValue("name") ?: "Sheet"
                    val rid = attributes.getValue("r:id") ?: attributes.getValue("id") ?: return
                    sheets += name to rid
                }
            }
        })

        return sheets.mapNotNull { (name, rid) ->
            val path = rels[rid] ?: return@mapNotNull null
            val bytes = entries[path] ?: return@mapNotNull null
            SheetData(name, parseSheet(bytes, sharedStrings))
        }
    }

    private fun parseSheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var cells = mutableMapOf<Int, String>()
        var inRow = false
        var nextCol = 0
        var cellCol = 0
        var cellType: String? = null
        var text: StringBuilder? = null // <v> content
        var inline: StringBuilder? = null // <is><t> content
        var inT = false
        var inV = false

        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String, local: String, qName: String, attributes: Attributes) {
                when (qName.substringAfterLast(':')) {
                    "row" -> { inRow = true; cells = mutableMapOf(); nextCol = 0 }
                    "c" -> {
                        val ref = attributes.getValue("r")
                        cellCol = ref?.let { columnIndexOf(it) } ?: nextCol
                        nextCol = cellCol + 1
                        cellType = attributes.getValue("t")
                        text = StringBuilder(); inline = StringBuilder()
                    }
                    "is" -> inline = StringBuilder()
                    "t" -> if (inline != null) inT = true
                    // Formula text (<f>) must not pollute the cached value in <v>.
                    "v" -> { inV = true; text = StringBuilder() }
                }
            }
            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inT) inline?.append(ch, start, length) else if (inV) text?.append(ch, start, length)
            }
            override fun endElement(uri: String, local: String, qName: String) {
                when (qName.substringAfterLast(':')) {
                    "t" -> inT = false
                    "v" -> inV = false
                    "c" -> if (inRow) {
                        val value = when (cellType) {
                            "s" -> text?.toString()?.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            "inlineStr" -> inline?.toString().orEmpty()
                            "b" -> if (text?.toString() == "1") "TRUE" else "FALSE"
                            else -> text?.toString().orEmpty()
                        }
                        if (value.isNotEmpty()) cells[cellCol] = value
                        text = null; inline = null; cellType = null
                    }
                    "row" -> {
                        inRow = false
                        if (cells.isNotEmpty()) {
                            val maxCol = cells.keys.max()
                            val row = MutableList(maxCol + 1) { cells[it].orEmpty() }
                            rows.add(row)
                        } else {
                            rows.add(emptyList<String>())
                        }
                    }
                }
            }
        })
        return rows
    }

    private fun parseXml(bytes: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance()
        factory.isNamespaceAware = false
        factory.newSAXParser().parse(ByteArrayInputStream(bytes), handler)
    }

    private fun normalizeTarget(target: String): String {
        val clean = target.removePrefix("/")
        return when {
            clean.startsWith("xl/") -> clean
            else -> "xl/$clean"
        }
    }

    private fun sanitizeSheetName(name: String): String =
        name.replace(Regex("[\\[\\]:*?/\\\\]"), " ").trim().take(31).ifBlank { "Sheet" }

    private fun escapeXml(value: String): String = buildString {
        for (c in value) when (c) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&apos;")
            '\t', '\n', '\r' -> append(c) // XML keeps these; dropping them lost narration line breaks
            else -> if (c.code >= 0x20) append(c)
        }
    }

    private fun columnLetters(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun columnIndexOf(ref: String): Int {
        var col = 0
        for (c in ref) {
            if (!c.isLetter()) break
            col = col * 26 + (c.uppercaseChar() - 'A' + 1)
        }
        return (col - 1).coerceAtLeast(0)
    }
}
