package com.mavo.app.services

import android.content.Context
import android.net.Uri
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.OutputStreamWriter
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

enum class TransferFormat(val extension: String, val mimeType: String, val label: String) {
    CSV("csv", "text/csv", "CSV"),
    EXCEL("xlsx", XlsxSupport.XLSX_MIME, "Excel")
}

/** Pure parsing helpers (unit-testable without Android). */
object TransferParsing {
    private val dateFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yy"),
        DateTimeFormatter.ofPattern("dd/MM/yy"),
        DateTimeFormatter.ofPattern("yyyy/MM/dd"),
        DateTimeFormatter.ofPattern("dd MMM yyyy"),
        DateTimeFormatter.ofPattern("dd-MMM-yyyy"),
        DateTimeFormatter.ofPattern("d MMM yyyy"),
        DateTimeFormatter.ofPattern("MMM dd, yyyy")
    )

    fun normalizeHeader(raw: String): String =
        raw.trim().lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9]"), "")

    fun normalizeName(raw: String): String =
        raw.trim().lowercase(Locale.ENGLISH).replace(Regex("\\s+"), " ")

    fun parseAmount(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        var s = raw.trim()
        val negative = s.startsWith("(") && s.endsWith(")")
        s = s.trim('(', ')').replace("₹", "").replace("$", "").replace(",", "").replace("%", "")
            .replace(Regex("(?i)\\b(DR|CR)$"), "").trim()
        val value = s.toDoubleOrNull() ?: return 0.0
        return if (negative) -value else value
    }

    fun parseDateMillis(raw: String?): Long {
        val fallback = System.currentTimeMillis()
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return fallback
        // Excel serial date (also how .xlsx readers surface real date cells)
        s.toDoubleOrNull()?.let { num ->
            when {
                num in 20000.0..80000.0 -> return LocalDate.of(1899, 12, 30).plusDays(num.toLong())
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                num > 1_000_000_000_000.0 -> return num.toLong()
                num in 1_000_000_000.0..10_000_000_000.0 -> return (num * 1000).toLong()
            }
        }
        for (formatter in dateFormatters) {
            runCatching {
                return LocalDate.parse(s, formatter).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
        runCatching { return java.time.Instant.parse(s).toEpochMilli() }
        return fallback
    }

    fun normalizeVoucherType(raw: String): String {
        val t = raw.trim().uppercase(Locale.ENGLISH)
            .replace(Regex("[^A-Z0-9]+"), "_").trim('_').replace(Regex("_+"), "_")
        return when {
            t.isBlank() -> ""
            t == "SALES" || t.endsWith("SALE_INVOICE") || t == "TAX_INVOICE" || t == "INVOICE" || t == "SALE" -> "SALE"
            t == "PURCHASE_INVOICE" || t == "PURCHASES" || t == "PURCHASE" -> "PURCHASE"
            t == "CREDIT" || t.contains("CREDIT_NOTE") -> "CREDIT_NOTE"
            t == "DEBIT" || t.contains("DEBIT_NOTE") -> "DEBIT_NOTE"
            t.contains("SALE_RETURN") || t == "RETURN_SALE" -> "SALE_RETURN"
            t.contains("PURCHASE_RETURN") || t == "RETURN_PURCHASE" -> "PURCHASE_RETURN"
            t.startsWith("RECEIPT") -> "RECEIPT"
            t.startsWith("PAYMENT") -> "PAYMENT"
            t.contains("INQUIRY") || t.contains("RFQ") -> "INQUIRY"
            t.contains("MATERIAL") && t.contains("OUT") -> "MATERIAL_NOTE"
            t.contains("MATERIAL") -> "MATERIAL_NOTE"
            t.contains("QUOTATION") -> "QUOTATION"
            t.contains("PROFORMA") -> "PROFORMA"
            t.contains("CHALLAN") -> "DELIVERY_CHALLAN"
            t.contains("EXPENSE") -> "EXPENSE"
            t.contains("INCOME") -> "INCOME"
            t.contains("JOURNAL") -> "JOURNAL"
            t.contains("SALES_ORDER") -> "SALES_ORDER"
            t.contains("PURCHASE_ORDER") -> "PURCHASE_ORDER"
            t.contains("CREDIT") -> "CREDIT_NOTE"
            t.contains("DEBIT") -> "DEBIT_NOTE"
            else -> t
        }
    }

    fun normalizePaymentMode(raw: String): String {
        val t = raw.trim().uppercase(Locale.ENGLISH)
        return when {
            t.isBlank() || t == "N/A" || t == "NA" || t == "-" || t == "NONE" -> ""
            t.contains("NEFT") || t.contains("RTGS") || t.contains("IMPS") -> "NEFT"
            t.contains("UPI") -> "UPI"
            t.contains("CHEQUE") || t.contains("CHECK") -> "CHEQUE"
            t.contains("BANK") -> "BANK"
            t.contains("CASH") -> "CASH"
            else -> t
        }
    }

    fun normalizeStatus(raw: String): String =
        if (raw.trim().uppercase(Locale.ENGLISH).contains("DRAFT")) "DRAFT" else "POSTED"

    fun money(value: Double): String = String.format(Locale.US, "%.2f", value)
    fun qty(value: Double): String = String.format(Locale.US, "%s", stripZeros(value))
    private fun stripZeros(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
}

object CsvTransferManager {
    data class ImportSummary(
        val typeLabel: String,
        val importedCount: Int,
        val skippedCount: Int,
        val mergedCount: Int = 0,
        val detail: String = ""
    )

    private val exportDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    val importMimeTypes: Array<String> = arrayOf(
        "text/csv", "application/csv", "text/comma-separated-values", XlsxSupport.XLSX_MIME
    )

    // ---------- Export ----------

    data class TableSpec(val name: String, val headers: List<String>, val rows: List<List<String>>)

    fun buildTables(
        vouchers: List<Voucher>,
        parties: List<Party>,
        products: List<Product>,
        ledgerEntries: List<LedgerEntry>,
        ledgerAccounts: List<LedgerAccount>,
        partyLookup: Map<String, String>
    ): List<TableSpec> = listOf(
        TableSpec(
            "Vouchers",
            listOf("voucherNo", "type", "date", "partyName", "netAmount", "paymentMode", "status", "narration", "taxableAmount", "cgst", "sgst", "igst"),
            vouchers.map { v ->
                listOf(
                    v.voucherNo, v.type, millisToDate(v.date), partyLookup[v.partyId].orEmpty(),
                    TransferParsing.money(v.netAmount), v.paymentMode, v.status, v.narration,
                    TransferParsing.money(v.taxableAmount), TransferParsing.money(v.cgst),
                    TransferParsing.money(v.sgst), TransferParsing.money(v.igst)
                )
            }
        ),
        TableSpec(
            "Parties",
            listOf("name", "type", "phone", "email", "gstin", "openingBalance", "balanceType", "address", "city", "state", "stateCode", "pin", "pan"),
            parties.map {
                listOf(it.name, it.type, it.phone, it.email, it.gstin.orEmpty(), TransferParsing.money(it.openingBalance), it.balanceType, it.address, it.city, it.state, it.stateCode, it.pin, it.pan.orEmpty())
            }
        ),
        TableSpec(
            "Products",
            listOf("name", "hsnCode", "unit", "saleRate", "purchaseRate", "gstRate", "openingStock", "currentStock", "stockUnit"),
            products.map {
                listOf(it.name, it.hsnCode, it.unit, TransferParsing.money(it.saleRate), TransferParsing.money(it.purchaseRate), TransferParsing.money(it.gstRate), TransferParsing.qty(it.openingStock), TransferParsing.qty(it.currentStock), it.stockUnit)
            }
        ),
        TableSpec(
            "Ledger",
            listOf("accountHead", "date", "debit", "credit", "narration", "voucherNo"),
            ledgerEntries.map {
                listOf(it.accountHead, millisToDate(it.date), TransferParsing.money(it.debit), TransferParsing.money(it.credit), it.narration, it.voucherId)
            }
        ),
        TableSpec(
            "LedgerAccounts",
            listOf("name", "groupName", "openingBalance", "balanceType", "gstin", "phone", "email", "address"),
            ledgerAccounts.map {
                listOf(it.name, it.groupName, TransferParsing.money(it.openingBalance), it.balanceType, it.gstin, it.phone, it.email, it.address)
            }
        )
    )

    fun exportAll(
        context: Context,
        vouchers: List<Voucher>,
        parties: List<Party>,
        products: List<Product>,
        ledgerEntries: List<LedgerEntry>,
        partyLookup: Map<String, String>,
        financialYearLabel: String,
        ledgerAccounts: List<LedgerAccount> = emptyList(),
        format: TransferFormat = TransferFormat.CSV,
        onProgress: (processed: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): List<ExportStorageManager.ExportResult> {
        val stamp = financialYearLabel.replace("/", "-")
        val tables = buildTables(vouchers, parties, products, ledgerEntries, ledgerAccounts, partyLookup)
        val total = tables.sumOf { it.rows.size }
        return when (format) {
            TransferFormat.CSV -> tables.map { table ->
                var done = 0
                // ponytail: count rows already exported by earlier tables via closure base
                val base = tables.takeWhile { it !== table }.sumOf { it.rows.size }
                exportCsvStream(context, "Mavo_${table.name}_$stamp.csv", table) { rowsDone ->
                    done = rowsDone
                    onProgress(base + done, total, table.name)
                }
            }
            TransferFormat.EXCEL -> listOf(
                ExportStorageManager.exportStream(
                    context, "Mavo_Export_$stamp.xlsx", TransferFormat.EXCEL.mimeType, ExportTarget.Exports
                ) { out ->
                    XlsxSupport.writeWorkbook(
                        out,
                        tables.map { XlsxSupport.SheetSpec(it.name, it.headers, it.rows.iterator()) }
                    ) { done -> if (done % 50 == 0 || done == total) onProgress(done, total, "Excel workbook") }
                }
            )
        }
    }

    /** Single-table export (voucher selection, ledger register, stock report, ...). */
    fun exportTable(
        context: Context,
        baseName: String,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>,
        format: TransferFormat,
        target: ExportTarget = ExportTarget.Exports,
        onProgress: (processed: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ExportStorageManager.ExportResult {
        val table = TableSpec(sheetName, headers, rows)
        return when (format) {
            TransferFormat.CSV -> exportCsvStream(context, "$baseName.csv", table, target) { done ->
                onProgress(done, rows.size, sheetName)
            }
            TransferFormat.EXCEL -> ExportStorageManager.exportStream(
                context, "$baseName.xlsx", TransferFormat.EXCEL.mimeType, target
            ) { out ->
                XlsxSupport.writeWorkbook(out, listOf(XlsxSupport.SheetSpec(sheetName, headers, rows.iterator()))) { done ->
                    onProgress(done, rows.size, sheetName)
                }
            }
        }
    }

    private fun exportCsvStream(
        context: Context,
        fileName: String,
        table: TableSpec,
        target: ExportTarget = ExportTarget.Exports,
        onRow: (Int) -> Unit = {}
    ): ExportStorageManager.ExportResult =
        ExportStorageManager.exportStream(context, fileName, "text/csv", target) { out ->
            BufferedWriter(OutputStreamWriter(out, Charsets.UTF_8)).use { w ->
                w.write(table.headers.joinToString(",") { escapeCsv(it) }); w.append('\n')
                table.rows.forEachIndexed { i, row ->
                    w.write(row.joinToString(",") { escapeCsv(it) }); w.append('\n')
                    if ((i + 1) % 50 == 0 || i == table.rows.lastIndex) onRow(i + 1)
                }
                w.flush()
            }
        }

    // ---------- Import ----------

    suspend fun importCsv(context: Context, uri: Uri, financialYearCode: String): ImportSummary =
        importFile(context, uri, financialYearCode)

    suspend fun importFile(
        context: Context,
        uri: Uri,
        financialYearCode: String,
        onProgress: (processed: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ImportSummary = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Could not read the selected file.")
        val (label, tables) = readTables(bytes)
        val importer = Importer(AppDatabase.getDatabase(context), financialYearCode, onProgress)
        importer.importAll(tables)
    }

    private fun readTables(bytes: ByteArray): Pair<String, List<XlsxSupport.SheetData>> {
        val isZip = bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        val isOle = bytes.size >= 4 && bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte()
        return when {
            isOle -> throw IllegalArgumentException("Old .xls format is not supported. Save the file as .xlsx and import again.")
            isZip -> {
                val sheets = runCatching { XlsxSupport.readWorkbook(ByteArrayInputStream(bytes)) }
                    .getOrElse { throw IllegalArgumentException("This Excel file looks corrupted and could not be read: ${it.message}") }
                "Excel workbook (${sheets.size} sheet(s))" to sheets
            }
            else -> {
                val text = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF')
                "CSV file" to listOf(XlsxSupport.SheetData("CSV", parseCsv(text)))
            }
        }
    }

    private class Importer(
        private val db: AppDatabase,
        private val fyCode: String,
        private val onProgress: (Int, Int, String) -> Unit
    ) {
        private var processed = 0
        private var totalRows = 0
        private var importedTotal = 0
        private var skippedTotal = 0
        private var mergedTotal = 0
        private val detailLines = mutableListOf<String>()

        private val partiesByName = mutableMapOf<String, Party>()
        private val partiesByGstin = mutableMapOf<String, Party>()
        private val partiesByPhone = mutableMapOf<String, Party>()
        private val productsByKey = mutableMapOf<String, Product>()
        private val productsByName = mutableMapOf<String, Product>()
        private val ledgerAccountsByName = mutableMapOf<String, LedgerAccount>()
        private val voucherKeys = mutableSetOf<String>()
        private val ledgerKeys = mutableSetOf<String>()

        suspend fun importAll(rawTables: List<XlsxSupport.SheetData>): ImportSummary {
            val parsed = rawTables.map { sheet ->
                val table = parseTable(sheet.name, sheet.rows)
                table
            }
            val known = parsed.filter { it.kind != TableKind.UNKNOWN }
            // One flattened table can feed several kinds (e.g. a joined CSV): one work item per kind.
            val works = known.flatMap { table -> table.kinds.map { kind -> table to kind } }
            totalRows = works.sumOf { it.first.dataRows.size } + parsed.filter { it.kind == TableKind.UNKNOWN }.sumOf { it.dataRows.size }
            onProgress(0, totalRows, "Preparing")

            db.partyDao().getAllPartiesSync().forEach { registerParty(it) }
            db.productDao().getAllProductsSync().forEach { registerProduct(it) }
            db.ledgerAccountDao().getAllLedgerAccountsSync().forEach {
                ledgerAccountsByName[TransferParsing.normalizeName(it.name)] = it
            }
            db.voucherDao().getAllVouchersForYearSync(fyCode).forEach {
                voucherKeys += voucherKey(it.voucherNo)
            }
            db.ledgerDao().getAllLedgerEntriesForYearSync(fyCode).forEach {
                ledgerKeys += ledgerKey(it.accountHead, it.date, it.debit, it.credit, it.voucherId)
            }

            // Masters first, so vouchers/ledger can link to parties & products created in the same file.
            val ordered = works.sortedBy { it.second.importOrder }
            val countersByKey = linkedMapOf<String, Counters>()
            for ((table, kind) in ordered) {
                val kindTable = table.copy(kind = kind, fieldIndex = table.indexesByKind[kind] ?: table.fieldIndex)
                val counters = when (kind) {
                    TableKind.PARTY -> importParties(kindTable)
                    TableKind.PRODUCT -> importProducts(kindTable)
                    TableKind.LEDGER_ACCOUNT -> importLedgerAccounts(kindTable)
                    TableKind.VOUCHER -> importVouchers(kindTable)
                    TableKind.LEDGER_ENTRY -> importLedgerEntries(kindTable)
                    TableKind.UNKNOWN -> Counters()
                }
                val key = "${kind.label}|${table.sheetName}"
                val aggregate = countersByKey.getOrPut(key) { Counters() }
                aggregate.imported += counters.imported; aggregate.merged += counters.merged; aggregate.skipped += counters.skipped
                importedTotal += counters.imported; skippedTotal += counters.skipped; mergedTotal += counters.merged
            }
            countersByKey.forEach { (key, counters) ->
                val (kindLabel, sheet) = key.split("|", limit = 2)
                val where = if (sheet == "CSV") kindLabel else "$kindLabel ($sheet)"
                if (counters.imported + counters.merged + counters.skipped > 0) {
                    detailLines += "$where: ${counters.imported} imported" +
                        (if (counters.merged > 0) ", ${counters.merged} merged with existing" else "") +
                        (if (counters.skipped > 0) ", ${counters.skipped} skipped" else "")
                }
            }
            for (table in parsed.filter { it.kind == TableKind.UNKNOWN }) {
                skippedTotal += table.dataRows.size
                table.dataRows.forEach { tick("${table.sheetName} (ignored)") }
                if (table.dataRows.isNotEmpty()) detailLines += "${table.sheetName}: not recognised — skipped"
            }
            val typeLabel = if (rawTables.size == 1 && rawTables.first().name == "CSV") "CSV" else "Excel (${rawTables.size} sheet(s))"
            return ImportSummary(typeLabel, importedTotal, skippedTotal, mergedTotal, detailLines.joinToString("\n"))
        }

        private fun tick(label: String) {
            processed++
            if (processed % 20 == 0 || processed == totalRows) onProgress(processed, totalRows, label)
        }

        private data class Counters(var imported: Int = 0, var merged: Int = 0, var skipped: Int = 0)

        private fun registerParty(party: Party) {
            partiesByName[TransferParsing.normalizeName(party.name)] = party
            party.gstin?.trim()?.uppercase(Locale.ENGLISH)?.takeIf { it.isNotBlank() }?.let { partiesByGstin[it] = party }
            phoneKey(party.phone)?.let { partiesByPhone[it] = party }
        }

        private fun findParty(name: String, gstin: String, phone: String): Party? =
            gstin.trim().uppercase(Locale.ENGLISH).takeIf { it.isNotBlank() }?.let { partiesByGstin[it] }
                ?: phoneKey(phone)?.let { partiesByPhone[it] }
                ?: partiesByName[TransferParsing.normalizeName(name)]

        private fun phoneKey(phone: String): String? {
            val digits = phone.filter { it.isDigit() }.takeLast(10)
            return digits.takeIf { it.length >= 10 }
        }

        private fun registerProduct(p: Product) {
            productsByKey[productKey(p.name, p.hsnCode)] = p
            productsByName.putIfAbsent(TransferParsing.normalizeName(p.name), p)
        }

        private suspend fun importParties(table: ParsedTable): Counters {
            val c = Counters()
            for (row in table.dataRows) {
                tick(table.kind.label)
                try {
                    val name = value(row, table, "name")
                    if (name.isBlank()) { c.skipped++; continue }
                    val gstin = value(row, table, "gstin")
                    val phone = value(row, table, "phone")
                    val existing = findParty(name, gstin, phone)
                    // Combined "City, State" columns (e.g. "Kolkata, WB")
                    var cityVal = value(row, table, "city")
                    var stateVal = value(row, table, "state")
                    if (stateVal.isBlank() && cityVal.contains(",")) {
                        stateVal = cityVal.substringAfterLast(",").trim()
                        cityVal = cityVal.substringBeforeLast(",").trim()
                    }
                    if (existing == null) {
                        val party = Party(
                            id = UUID.randomUUID().toString(), name = name,
                            type = normPartyType(value(row, table, "type")),
                            phone = phone, email = value(row, table, "email"),
                            address = value(row, table, "address"), city = cityVal,
                            state = stateVal, stateCode = value(row, table, "stateCode"),
                            pin = value(row, table, "pin"),
                            gstin = gstin.ifBlank { null }, pan = value(row, table, "pan").ifBlank { null },
                            openingBalance = TransferParsing.parseAmount(value(row, table, "openingBalance")),
                            balanceType = trimDrCr(value(row, table, "balanceType"))
                        )
                        db.partyDao().insertParty(party); registerParty(party); c.imported++
                    } else {
                        val mergedParty = existing.copy(
                            phone = existing.phone.ifBlank { phone },
                            email = existing.email.ifBlank { value(row, table, "email") },
                            address = existing.address.ifBlank { value(row, table, "address") },
                            city = existing.city.ifBlank { cityVal },
                            state = existing.state.ifBlank { stateVal },
                            stateCode = existing.stateCode.ifBlank { value(row, table, "stateCode") },
                            pin = existing.pin.ifBlank { value(row, table, "pin") },
                            gstin = existing.gstin ?: gstin.ifBlank { null },
                            pan = existing.pan ?: value(row, table, "pan").ifBlank { null },
                            type = if (existing.type.isBlank()) normPartyType(value(row, table, "type")) else existing.type
                        )
                        if (mergedParty != existing) {
                            db.partyDao().insertParty(mergedParty); registerParty(mergedParty); c.merged++
                        } else c.skipped++
                    }
                } catch (_: Exception) { c.skipped++ }
            }
            return c
        }

        private suspend fun importProducts(table: ParsedTable): Counters {
            val c = Counters()
            for (row in table.dataRows) {
                tick(table.kind.label)
                try {
                    val name = value(row, table, "name")
                    if (name.isBlank()) { c.skipped++; continue }
                    val hsn = value(row, table, "hsnCode")
                    val existing = productsByKey[productKey(name, hsn)]
                        ?: if (hsn.isBlank()) productsByName[TransferParsing.normalizeName(name)] else null
                    if (existing == null) {
                        val p = Product(
                            id = UUID.randomUUID().toString(), name = name, hsnCode = hsn,
                            unit = value(row, table, "unit").ifBlank { "PCS" },
                            saleRate = TransferParsing.parseAmount(value(row, table, "saleRate")),
                            purchaseRate = TransferParsing.parseAmount(value(row, table, "purchaseRate")),
                            gstRate = TransferParsing.parseAmount(value(row, table, "gstRate")),
                            openingStock = TransferParsing.parseAmount(value(row, table, "openingStock")),
                            currentStock = TransferParsing.parseAmount(value(row, table, "currentStock")),
                            stockUnit = value(row, table, "unit").ifBlank { "PCS" },
                            barcodeValue = value(row, table, "barcode")
                        )
                        db.productDao().insertProduct(p); registerProduct(p); c.imported++
                    } else {
                        val mergedP = existing.copy(
                            hsnCode = existing.hsnCode.ifBlank { hsn },
                            saleRate = if (existing.saleRate == 0.0) TransferParsing.parseAmount(value(row, table, "saleRate")) else existing.saleRate,
                            purchaseRate = if (existing.purchaseRate == 0.0) TransferParsing.parseAmount(value(row, table, "purchaseRate")) else existing.purchaseRate,
                            gstRate = if (existing.gstRate == 0.0) TransferParsing.parseAmount(value(row, table, "gstRate")) else existing.gstRate,
                            barcodeValue = existing.barcodeValue.ifBlank { value(row, table, "barcode") }
                        )
                        if (mergedP != existing) { db.productDao().insertProduct(mergedP); registerProduct(mergedP); c.merged++ }
                        else c.skipped++
                    }
                } catch (_: Exception) { c.skipped++ }
            }
            return c
        }

        private suspend fun importLedgerAccounts(table: ParsedTable): Counters {
            val c = Counters()
            for (row in table.dataRows) {
                tick(table.kind.label)
                try {
                    val name = value(row, table, "name")
                    if (name.isBlank()) { c.skipped++; continue }
                    val key = TransferParsing.normalizeName(name)
                    val existing = ledgerAccountsByName[key]
                    if (existing == null) {
                        val a = LedgerAccount(
                            id = UUID.randomUUID().toString(), name = name,
                            groupName = value(row, table, "groupName").ifBlank { "General" },
                            openingBalance = TransferParsing.parseAmount(value(row, table, "openingBalance")),
                            balanceType = trimDrCr(value(row, table, "balanceType")),
                            gstin = value(row, table, "gstin"), phone = value(row, table, "phone"),
                            email = value(row, table, "email"), address = value(row, table, "address")
                        )
                        db.ledgerAccountDao().insertLedgerAccount(a); ledgerAccountsByName[key] = a; c.imported++
                    } else {
                        val mergedA = existing.copy(
                            gstin = existing.gstin.ifBlank { value(row, table, "gstin") },
                            phone = existing.phone.ifBlank { value(row, table, "phone") },
                            email = existing.email.ifBlank { value(row, table, "email") },
                            address = existing.address.ifBlank { value(row, table, "address") },
                            groupName = existing.groupName.ifBlank { value(row, table, "groupName") }
                        )
                        if (mergedA != existing) { db.ledgerAccountDao().insertLedgerAccount(mergedA); ledgerAccountsByName[key] = mergedA; c.merged++ }
                        else c.skipped++
                    }
                } catch (_: Exception) { c.skipped++ }
            }
            return c
        }

        private suspend fun importVouchers(table: ParsedTable): Counters {
            val c = Counters()
            var partiesCreated = 0
            for (row in table.dataRows) {
                tick(table.kind.label)
                try {
                    val voucherNo = value(row, table, "voucherNo")
                    if (voucherNo.isBlank()) { c.skipped++; continue }
                    val type = TransferParsing.normalizeVoucherType(value(row, table, "type")).ifBlank { "SALE" }
                    val key = voucherKey(voucherNo)
                    if (key in voucherKeys) { c.skipped++; continue }

                    val partyName = value(row, table, "partyName")
                    var party = partiesByName[TransferParsing.normalizeName(partyName)]
                    if (party == null && partyName.isNotBlank()) {
                        party = Party(
                            id = UUID.randomUUID().toString(), name = partyName,
                            type = if (type.startsWith("PURCHASE")) "SUPPLIER" else "CUSTOMER",
                            phone = "", email = "", address = "", city = "", state = "", stateCode = "",
                            gstin = null, pan = null, openingBalance = 0.0, balanceType = "DR"
                        )
                        db.partyDao().insertParty(party); registerParty(party); partiesCreated++
                    }

                    var net = TransferParsing.parseAmount(value(row, table, "netAmount"))
                    if (net == 0.0) {
                        val paidDue = TransferParsing.parseAmount(value(row, table, "paidAmount")) +
                            TransferParsing.parseAmount(value(row, table, "dueAmount"))
                        if (paidDue != 0.0) net = paidDue
                    }
                    val taxableRaw = value(row, table, "taxableAmount")
                    var cgst = TransferParsing.parseAmount(value(row, table, "cgst"))
                    var sgst = TransferParsing.parseAmount(value(row, table, "sgst"))
                    var igst = TransferParsing.parseAmount(value(row, table, "igst"))
                    if (cgst == 0.0 && sgst == 0.0 && igst == 0.0) {
                        val taxAmt = TransferParsing.parseAmount(value(row, table, "taxAmount"))
                        if (taxAmt != 0.0) { cgst = taxAmt / 2; sgst = taxAmt / 2 }
                    }
                    val voucherId = UUID.randomUUID().toString()
                    db.voucherDao().insertVoucher(
                        Voucher(
                            id = voucherId, voucherNo = voucherNo, type = type,
                            date = TransferParsing.parseDateMillis(value(row, table, "date")),
                            partyId = party?.id,
                            narration = value(row, table, "narration"),
                            taxableAmount = if (taxableRaw.isBlank()) net else TransferParsing.parseAmount(taxableRaw),
                            cgst = cgst, sgst = sgst, igst = igst, roundOff = 0.0,
                            netAmount = net,
                            paymentMode = TransferParsing.normalizePaymentMode(value(row, table, "paymentMode")),
                            chequeNo = null, chequeDate = null, bankName = null,
                            isIgst = igst > 0.0,
                            status = TransferParsing.normalizeStatus(value(row, table, "status")),
                            financialYearCode = fyCode
                        )
                    )
                    voucherKeys += key
                    c.imported++

                    // Optional flattened line item columns (product/qty/rate) from accountant files.
                    // Service rows often fill Item_Name while Product_Name stays blank.
                    val productName = value(row, table, "productName").ifBlank { value(row, table, "itemName") }
                    val qty = TransferParsing.parseAmount(value(row, table, "qty"))
                    val rate = TransferParsing.parseAmount(value(row, table, "rate"))
                    if (productName.isNotBlank() && qty != 0.0) {
                        var product = productsByName[TransferParsing.normalizeName(productName)]
                        if (product == null) {
                            product = Product(
                                id = UUID.randomUUID().toString(), name = productName, hsnCode = "",
                                unit = value(row, table, "productUnit").ifBlank { "PCS" },
                                saleRate = rate, purchaseRate = 0.0, gstRate = 0.0, openingStock = 0.0
                            )
                            db.productDao().insertProduct(product); registerProduct(product)
                        }
                        val taxable = qty * rate
                        val gstRate = product.gstRate
                        val gstAmt = taxable * gstRate / 100.0
                        db.voucherItemDao().insertItems(listOf(VoucherItem(
                            id = UUID.randomUUID().toString(), voucherId = voucherId, productId = product.id,
                            productName = product.name, hsnCode = product.hsnCode, qty = qty,
                            unit = product.unit, rate = rate, discount = 0.0, discountType = "PERCENT",
                            taxableAmount = taxable, gstRate = gstRate,
                            cgstAmount = gstAmt / 2, sgstAmount = gstAmt / 2, igstAmount = 0.0,
                            totalAmount = taxable + gstAmt, financialYearCode = fyCode
                        )))
                    }
                } catch (_: Exception) { c.skipped++ }
            }
            if (partiesCreated > 0) detailLines += "Created $partiesCreated party/parties named in vouchers"
            return c
        }

        private suspend fun importLedgerEntries(table: ParsedTable): Counters {
            val c = Counters()
            for (row in table.dataRows) {
                tick(table.kind.label)
                try {
                    val accountHead = value(row, table, "accountHead")
                    if (accountHead.isBlank()) { c.skipped++; continue }
                    val date = TransferParsing.parseDateMillis(value(row, table, "date"))
                    var debit = TransferParsing.parseAmount(value(row, table, "debit"))
                    var credit = TransferParsing.parseAmount(value(row, table, "credit"))
                    if (debit == 0.0 && credit == 0.0) {
                        // Single-amount ledgers: side comes from Entry_Type (Debit/Credit...).
                        val amount = TransferParsing.parseAmount(value(row, table, "amount"))
                        val entryType = value(row, table, "entryType").uppercase(Locale.ENGLISH)
                        when {
                            amount == 0.0 -> { c.skipped++; continue }
                            entryType.contains("DEBIT") || entryType.startsWith("DR") -> debit = amount
                            entryType.contains("CREDIT") || entryType.startsWith("CR") -> credit = amount
                            else -> { c.skipped++; continue } // memo/stock rows are not ledger postings
                        }
                    }
                    val voucherRef = value(row, table, "voucherNo")
                    val key = ledgerKey(accountHead, date, debit, credit, voucherRef)
                    if (key in ledgerKeys) { c.skipped++; continue }
                    db.ledgerDao().insertLedgerEntries(listOf(LedgerEntry(
                        id = UUID.randomUUID().toString(),
                        accountHead = accountHead,
                        partyId = partiesByName[TransferParsing.normalizeName(accountHead)]?.id,
                        voucherId = voucherRef,
                        date = date, debit = debit, credit = credit,
                        narration = value(row, table, "narration"),
                        financialYearCode = fyCode
                    )))
                    ledgerKeys += key
                    c.imported++
                } catch (_: Exception) { c.skipped++ }
            }
            return c
        }

        private fun value(row: List<String>, table: ParsedTable, field: String): String {
            val idx = table.fieldIndex[field] ?: return ""
            return row.getOrNull(idx)?.trim().orEmpty()
        }

        private fun normPartyType(raw: String): String {
            val t = raw.trim().uppercase(Locale.ENGLISH)
            return when {
                t.isBlank() -> "CUSTOMER"
                t.contains("SUPPL") || t.contains("VENDOR") || t.contains("CREDITOR") -> "SUPPLIER"
                t.contains("BOTH") -> "BOTH"
                else -> "CUSTOMER"
            }
        }

        private fun trimDrCr(raw: String): String {
            val t = raw.trim().uppercase(Locale.ENGLISH)
            return if (t == "CR" || t == "CREDIT") "CR" else "DR"
        }

        private fun productKey(name: String, hsn: String) =
            "${TransferParsing.normalizeName(name)}|${hsn.trim().uppercase(Locale.ENGLISH)}"
        // Voucher numbers are unique in practice (type is in the prefix); auto-linked
        // payment/receipt rows reuse an invoice number under a different type string,
        // so dedupe must be by number alone or those rows duplicate the invoice.
        private fun voucherKey(no: String) =
            no.trim().lowercase(Locale.ENGLISH)
        private fun ledgerKey(account: String, date: Long, debit: Double, credit: Double, voucherRef: String) =
            "${TransferParsing.normalizeName(account)}|$date|$debit|$credit|${voucherRef.trim()}"
    }

    // ---------- Table detection (synonyms) ----------

    enum class TableKind(val label: String, val importOrder: Int) {
        PARTY("Parties", 0), PRODUCT("Products", 1), LEDGER_ACCOUNT("Ledger accounts", 2),
        VOUCHER("Vouchers", 3), LEDGER_ENTRY("Ledger entries", 4), UNKNOWN("Unknown", 9)
    }

    internal data class ParsedTable(
        val sheetName: String, val kind: TableKind,
        val fieldIndex: Map<String, Int>, val dataRows: List<List<String>>,
        val kinds: List<TableKind> = listOf(kind),
        val indexesByKind: Map<TableKind, Map<String, Int>> = mapOf(kind to fieldIndex)
    )

    private val aliases: Map<TableKind, Map<String, List<String>>> = mapOf(
        TableKind.VOUCHER to mapOf(
            "voucherNo" to listOf("voucherno", "invoiceno", "invoice", "billno", "billnumber", "documentno", "docno", "refno", "referenceno", "voucherid", "number", "no"),
            "type" to listOf("type", "vouchertype", "transactiontype", "category", "doctype", "documenttype", "kind"),
            "date" to listOf("date", "voucherdate", "invoicedate", "billdate", "transactiondate"),
            "partyName" to listOf("partyname", "party", "customer", "supplier", "customername", "suppliername", "accountname", "ledgername", "buyer", "seller", "nameofparty"),
            "netAmount" to listOf("netamount", "amount", "total", "totalamount", "grandtotal", "nettotal", "billamount", "invoiceamount", "value"),
            "paymentMode" to listOf("paymentmode", "mode", "paymode", "paymenttype"),
            "status" to listOf("status", "paymentstatus", "transactionstatus"),
            "narration" to listOf("narration", "notes", "note", "remark", "remarks", "referencenotes", "description"),
            "taxableAmount" to listOf("taxableamount", "taxablevalue", "assessablevalue", "taxable", "subtotal"),
            "paidAmount" to listOf("paidamount", "paid"),
            "dueAmount" to listOf("dueamount", "due", "outstandingamount", "outstanding"),
            "taxAmount" to listOf("taxamount", "tax"),
            "cgst" to listOf("cgst", "cgstamount"),
            "sgst" to listOf("sgst", "sgstamount"),
            "igst" to listOf("igst", "igstamount"),
            "productName" to listOf("productname", "product", "itemname", "item"),
            "itemName" to listOf("itemname", "item"),
            "qty" to listOf("qty", "quantity"),
            "rate" to listOf("rate", "unitprice"),
            "productUnit" to listOf("productunit")
        ),
        TableKind.PARTY to mapOf(
            "name" to listOf("name", "partyname", "customername", "suppliername", "ledgername", "accountname", "contactname", "party", "firmname"),
            "type" to listOf("type", "partytype", "category"),
            "phone" to listOf("phone", "phoneno", "mobile", "mobileno", "contactno", "contactnumber", "telephone"),
            "email" to listOf("email", "emailid", "mail"),
            "gstin" to listOf("gstin", "gstno", "gstnumber", "gst"),
            "pan" to listOf("pan", "panno"),
            "openingBalance" to listOf("openingbalance", "opbal", "openingbal", "balance", "opbalance", "opening"),
            "balanceType" to listOf("balancetype", "dr-cr", "drcr", "type"),
            "address" to listOf("address", "addr"),
            "city" to listOf("city", "town", "citystate"),
            "state" to listOf("state"),
            "stateCode" to listOf("statecode", "gststatecode"),
            "pin" to listOf("pin", "pincode", "postalcode")
        ),
        TableKind.PRODUCT to mapOf(
            "name" to listOf("name", "productname", "itemname", "item", "product", "stockitem", "particulars"),
            "hsnCode" to listOf("hsncode", "hsn", "sac", "hsnsac"),
            "unit" to listOf("unit", "uom", "units", "stockunit"),
            "saleRate" to listOf("salerate", "saleprice", "sellingprice", "price", "rate", "mrp"),
            "purchaseRate" to listOf("purchaserate", "purchaseprice", "buyingprice", "costprice", "costrate"),
            "gstRate" to listOf("gstrate", "gst", "taxrate", "gstpercent", "gstpercentage", "taxgstpct", "gstpct", "taxgst"),
            "openingStock" to listOf("openingstock", "stock", "openingqty", "stockbalance", "balanceqty", "currentstock"),
            "currentStock" to listOf("currentstock"),
            "barcode" to listOf("barcode", "barcodevalue", "barcodeno", "sku")
        ),
        TableKind.LEDGER_ACCOUNT to mapOf(
            "name" to listOf("name", "accountname", "ledgername", "ledger", "account", "head", "accounthead"),
            "groupName" to listOf("groupname", "group", "category", "accountgroup", "parentgroup"),
            "openingBalance" to listOf("openingbalance", "opbal", "openingbal", "balance", "opbalance"),
            "balanceType" to listOf("balancetype", "type"),
            "gstin" to listOf("gstin", "gstno", "gstnumber"),
            "phone" to listOf("phone", "mobile", "contactno"),
            "email" to listOf("email", "emailid"),
            "address" to listOf("address"),
            "city" to listOf("city"),
            "state" to listOf("state"),
            "pin" to listOf("pin", "pincode")
        ),
        TableKind.LEDGER_ENTRY to mapOf(
            "accountHead" to listOf("accounthead", "account", "accountname", "ledger", "ledgername", "head"),
            "date" to listOf("date", "transactiondate", "entrydate"),
            "debit" to listOf("debit", "debitamount", "dr"),
            "credit" to listOf("credit", "creditamount", "cr"),
            "narration" to listOf("narration", "description", "remark", "remarks", "notes", "particulars", "referencenotes"),
            "amount" to listOf("amount", "transactionamount"),
            "entryType" to listOf("entrytype"),
            "voucherNo" to listOf("voucherno", "invoiceno", "refno", "referenceno", "reference", "voucherid")
        )
    )

    internal fun parseTable(sheetName: String, rows: List<List<String>>): ParsedTable {
        if (rows.isEmpty()) return ParsedTable(sheetName, TableKind.UNKNOWN, emptyMap(), emptyList())
        // Header may sit below title rows in accountant files: scan the first 5 rows.
        var headerIndex = -1
        var bestScore = 0
        val allAliases = aliases.values.flatMap { it.values.flatten() }.toSet()
        for (i in 0 until minOf(5, rows.size)) {
            val score = rows[i].count { TransferParsing.normalizeHeader(it) in allAliases }
            if (score > bestScore) { bestScore = score; headerIndex = i }
        }
        if (headerIndex < 0 || bestScore < 2) {
            return ParsedTable(sheetName, TableKind.UNKNOWN, emptyMap(), rows.filter { r -> r.any { it.isNotBlank() } })
        }
        val headers = rows[headerIndex].map { TransferParsing.normalizeHeader(it) }
        val dataRows = rows.drop(headerIndex + 1).filter { r -> r.any { it.isNotBlank() } }

        fun fieldIndexes(kind: TableKind): Map<String, Int> {
            val map = mutableMapOf<String, Int>()
            aliases.getValue(kind).forEach { (field, names) ->
                val idx = names.firstNotNullOfOrNull { n -> headers.indexOf(n).takeIf { it >= 0 } }
                if (idx != null) map[field] = idx
            }
            return map
        }

        fun sheetBonus(kind: TableKind): Int {
            val n = TransferParsing.normalizeHeader(sheetName)
            return when (kind) {
                TableKind.VOUCHER -> if (listOf("voucher", "invoice", "bill", "sale", "purchase").any { n.contains(it) }) 2 else 0
                TableKind.PARTY -> if (listOf("party", "parties", "customer", "supplier", "debtor", "creditor").any { n.contains(it) }) 2 else 0
                TableKind.PRODUCT -> if (listOf("product", "item", "stock", "inventory").any { n.contains(it) }) 2 else 0
                TableKind.LEDGER_ACCOUNT -> if (n.contains("ledgeraccount") || n.contains("chartofaccount")) 3 else if (n.contains("account")) 1 else 0
                TableKind.LEDGER_ENTRY -> if (n.contains("ledger") && !n.contains("ledgeraccount")) 2 else if (n.contains("journal")) 2 else 0
                else -> 0
            }
        }

        val priority = listOf(TableKind.VOUCHER, TableKind.LEDGER_ENTRY, TableKind.LEDGER_ACCOUNT, TableKind.PARTY, TableKind.PRODUCT)
        val allIndexes = priority.associateWith { fieldIndexes(it) }
        var bestKind = TableKind.UNKNOWN
        var bestIndexes: Map<String, Int> = emptyMap()
        var bestScore2 = -1
        for (kind in priority) {
            val indexes = allIndexes.getValue(kind)
            val valid = when (kind) {
                TableKind.VOUCHER -> indexes.containsKey("voucherNo") && indexes.size >= 2
                TableKind.LEDGER_ENTRY -> indexes.containsKey("accountHead") && (indexes.containsKey("debit") || indexes.containsKey("credit") || indexes.containsKey("amount")) && indexes.size >= 3
                else -> indexes.containsKey("name") && indexes.size >= 2
            }
            if (!valid) continue
            val score = indexes.size + sheetBonus(kind)
            if (score > bestScore2) { bestScore2 = score; bestKind = kind; bestIndexes = indexes }
        }
        if (bestKind == TableKind.UNKNOWN) {
            return ParsedTable(sheetName, bestKind, bestIndexes, dataRows, emptyList(), allIndexes)
        }
        // Flattened/joint files (e.g. one CSV joining transactions+party+product):
        // also import the other kinds whose identifying fields are present.
        fun has(kind: TableKind, vararg fields: String) = fields.any { allIndexes.getValue(kind).containsKey(it) }
        val secondary = mutableListOf<TableKind>()
        if (bestKind != TableKind.PARTY && allIndexes.getValue(TableKind.PARTY).containsKey("name") &&
            has(TableKind.PARTY, "phone", "gstin", "email")
        ) secondary += TableKind.PARTY
        if (bestKind != TableKind.PRODUCT && allIndexes.getValue(TableKind.PRODUCT).containsKey("name") &&
            has(TableKind.PRODUCT, "openingStock", "purchaseRate", "saleRate", "currentStock")
        ) secondary += TableKind.PRODUCT
        if (bestKind != TableKind.VOUCHER && allIndexes.getValue(TableKind.VOUCHER).containsKey("voucherNo") &&
            allIndexes.getValue(TableKind.VOUCHER).containsKey("netAmount")
        ) secondary += TableKind.VOUCHER
        if (bestKind != TableKind.LEDGER_ENTRY && allIndexes.getValue(TableKind.LEDGER_ENTRY).containsKey("accountHead") &&
            has(TableKind.LEDGER_ENTRY, "debit", "credit", "amount")
        ) secondary += TableKind.LEDGER_ENTRY
        if (bestKind != TableKind.LEDGER_ACCOUNT && allIndexes.getValue(TableKind.LEDGER_ACCOUNT).containsKey("name") &&
            allIndexes.getValue(TableKind.LEDGER_ACCOUNT).containsKey("groupName")
        ) secondary += TableKind.LEDGER_ACCOUNT
        val kinds = (listOf(bestKind) + secondary.sortedBy { it.importOrder }).distinct()
        return ParsedTable(sheetName, bestKind, bestIndexes, dataRows, kinds, allIndexes)
    }

    // ---------- CSV primitives ----------

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) "\"$escaped\"" else escaped
    }

    private fun parseCsv(content: String): List<List<String>> {
        if (content.isBlank()) return emptyList()
        val rows = mutableListOf<List<String>>()
        var currentField = StringBuilder()
        var currentRow = mutableListOf<String>()
        var inQuotes = false
        var index = 0
        while (index < content.length) {
            val char = content[index]
            when {
                char == '"' && inQuotes && index + 1 < content.length && content[index + 1] == '"' -> {
                    currentField.append('"'); index++
                }
                char == '"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    currentRow += currentField.toString(); currentField = StringBuilder()
                }
                (char == '\n' || char == '\r') && !inQuotes -> {
                    if (char == '\r' && index + 1 < content.length && content[index + 1] == '\n') index++
                    currentRow += currentField.toString()
                    if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
                    currentRow = mutableListOf(); currentField = StringBuilder()
                }
                else -> currentField.append(char)
            }
            index++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += currentField.toString()
            if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
        }
        return rows
    }

    private fun millisToDate(timestamp: Long): String =
        LocalDate.ofInstant(java.time.Instant.ofEpochMilli(timestamp), ZoneId.systemDefault()).format(exportDateFormatter)
}
