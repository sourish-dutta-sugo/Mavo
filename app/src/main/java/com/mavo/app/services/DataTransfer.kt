package com.mavo.app.services

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.AppRepository
import com.mavo.app.data.BankCashTransaction
import com.mavo.app.data.BillReceivable
import com.mavo.app.data.Expense
import com.mavo.app.data.Income
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.VoucherSaveExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.Charset
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory

enum class TransferFormat(val extension: String, val mimeType: String, val label: String) {
    CSV("csv", "text/csv", "CSV"),
    EXCEL("xlsx", XlsxSupport.XLSX_MIME, "Excel")
}

/** Pure parsing helpers (unit-testable without Android). */
object TransferParsing {
    // STRICT resolution: 31/02/2026 is rejected instead of smart-adjusting
    // to 28 Feb. uuuu (proleptic year) is required for strict parsing.
    private val dateFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd-MM-uuuu"),
        DateTimeFormatter.ofPattern("dd/MM/uuuu"),
        DateTimeFormatter.ofPattern("d/M/uuuu"),
        DateTimeFormatter.ofPattern("dd-MM-uu"),
        DateTimeFormatter.ofPattern("dd/MM/uu"),
        DateTimeFormatter.ofPattern("uuuu/MM/dd"),
        DateTimeFormatter.ofPattern("dd MMM uuuu"),
        DateTimeFormatter.ofPattern("dd-MMM-uuuu"),
        DateTimeFormatter.ofPattern("d MMM uuuu"),
        DateTimeFormatter.ofPattern("MMM dd, uuuu"),
        // US order last: dd/MM is tried first, so 03/15/2026 only lands here.
        DateTimeFormatter.ofPattern("MM/dd/uuuu")
    ).map { it.withResolverStyle(ResolverStyle.STRICT) }

    fun normalizeHeader(raw: String): String =
        raw.trim().lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9]"), "")

    fun normalizeName(raw: String): String =
        raw.trim().lowercase(Locale.ENGLISH).replace(Regex("\\s+"), " ")

    fun parseAmount(raw: String?): Double = parseAmountOrNull(raw) ?: 0.0

    /** Null only when non-blank text is not a number; blank is a real zero. */
    fun parseAmountOrNull(raw: String?): Double? {
        if (raw.isNullOrBlank()) return 0.0
        var s = raw.trim()
        val negative = s.startsWith("(") && s.endsWith(")")
        s = s.trim('(', ')')
            .replace(Regex("(?i)^\\s*(rs\\.?|inr)\\s*"), "")
            .replace("₹", "").replace("$", "")
            .replace(Regex("(?i)\\b(DR|CR)$"), "")
            .replace("%", "").trim()
        if (s.endsWith("/-")) s = s.dropLast(2).trim()
        // European grouping 1.234,56: dots are thousands, comma is decimal.
        if (Regex("^-?\\d{1,3}(\\.\\d{3})+,\\d+$").matches(s)) {
            s = s.replace(".", "").replace(",", ".")
        } else {
            s = s.replace(",", "")
        }
        val value = s.toDoubleOrNull() ?: return null
        return if (negative) -value else value
    }

    fun parseDateMillis(raw: String?): Long =
        parseDateMillisOrNull(raw) ?: System.currentTimeMillis()

    /** Null when the text matches no known format (blank included). */
    fun parseDateMillisOrNull(raw: String?): Long? {
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return null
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
                return LocalDate.parse(s, formatter).atStartOfDay(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
            }
        }
        runCatching { return Instant.parse(s).toEpochMilli() }
        return null
    }

    fun normalizeVoucherType(raw: String): String {
        val t = raw.trim().uppercase(Locale.ENGLISH)
            .replace(Regex("[^A-Z0-9]+"), "_").trim('_').replace(Regex("_+"), "_")
        return when {
            t.isBlank() -> ""
            t == "SALES" || t.endsWith("SALE_INVOICE") || t == "SALES_INVOICE" || t == "SALES_BILL" || t == "TAX_INVOICE" || t == "INVOICE" || t == "SALE" -> "SALE"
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

    /** "HSN 8517 12", 9608.0 (numeric Excel cell) -> "851712" / "9608"; blank stays blank. */
    fun normalizeHsn(raw: String?): String {
        var s = raw.orEmpty().trim().uppercase(Locale.ENGLISH)
            .removePrefix("HSN").removePrefix("SAC").trim().replace(Regex("[^0-9A-Z]"), "")
        if (Regex("^\\d+0$").containsMatchIn(s) && s.length > 4 && raw.orEmpty().contains('.')) {
            s = s.dropLast(1)
        }
        return s
    }

    fun money(value: Double): String = String.format(Locale.US, "%.2f", value)
    fun qty(value: Double): String = stripZeros(value)
    private fun stripZeros(v: Double): String {
        if (v == v.toLong().toDouble()) return v.toLong().toString()
        val formatted = String.format(Locale.US, "%.3f", v)
        return formatted.trimEnd('0').trimEnd('.')
    }

    /**
     * CSV only: Excel/LibreOffice execute cells starting with = + - @ as formulas
     * (CSV injection). Prefix a tab (OWASP's Excel-resistant mitigation) on text
     * cells; import trims the tab back off. Plain numbers stay untouched so
     * negative amounts round-trip. XLSX needs this not: inline strings are text.
     */
    fun csvSafe(value: String): String {
        if (value.isEmpty()) return value
        val first = value.first()
        val triggers = first == '=' || first == '+' || first == '-' || first == '@' ||
                first == '\t' || first == '\r' || first == '\n'
        return if (triggers && value.toDoubleOrNull() == null) "\t$value" else value
    }
}

object CsvTransferManager {
    data class ImportSummary(
        val typeLabel: String,
        val importedCount: Int,
        val skippedCount: Int,
        val mergedCount: Int = 0,
        val detail: String = "",
        val duplicateCount: Int = 0,
        val invalidCount: Int = 0,
        val invalidItems: List<String> = emptyList()
    )

    private val exportDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    val importMimeTypes: Array<String> = arrayOf(
        "text/csv", "application/csv", "text/comma-separated-values",
        "application/vnd.ms-excel", // many CSV providers (and old .xls) report this
        XlsxSupport.XLSX_MIME
    )

    // ---------- Export ----------

    data class TableSpec(val name: String, val headers: List<String>, val rows: List<List<String>>)

    internal data class VoucherAmounts(
        val net: Double,
        val taxable: Double?,
        val cgst: Double,
        val sgst: Double,
        val igst: Double,
        val roundOff: Double,
        val paid: Double,
        val due: Double
    )

    private fun field(row: List<String>, fieldIndex: Map<String, Int>, field: String): String {
        val idx = fieldIndex[field] ?: return ""
        return row.getOrNull(idx)?.trim().orEmpty()
    }

    internal fun amountsOfRow(
        row: List<String>,
        fieldIndex: Map<String, Int>,
        isInterstate: Boolean = false
    ): VoucherAmounts {
        val paid = TransferParsing.parseAmount(field(row, fieldIndex, "paidAmount"))
        val due = TransferParsing.parseAmount(field(row, fieldIndex, "dueAmount"))
        var net = TransferParsing.parseAmount(field(row, fieldIndex, "netAmount"))
        if (net == 0.0 && paid + due != 0.0) net = paid + due
        var cgst = TransferParsing.parseAmount(field(row, fieldIndex, "cgst"))
        var sgst = TransferParsing.parseAmount(field(row, fieldIndex, "sgst"))
        var igst = TransferParsing.parseAmount(field(row, fieldIndex, "igst"))
        if (cgst == 0.0 && sgst == 0.0 && igst == 0.0) {
            val taxAmt = TransferParsing.parseAmount(field(row, fieldIndex, "taxAmount"))
            if (taxAmt != 0.0) {
                if (isInterstate) {
                    igst = taxAmt
                } else {
                    cgst = taxAmt / 2
                    sgst = taxAmt / 2
                }
            }
        }
        val taxableRaw = field(row, fieldIndex, "taxableAmount")
        // Some registers leave Subtotal/Tax/Total blank and fill only Paid (0 for
        // credit bills): rebuild taxable/tax/net from qty x rate x GST% instead
        // of importing a zero-value voucher.
        val lineTaxable = TransferParsing.parseAmount(field(row, fieldIndex, "qty")) *
                TransferParsing.parseAmount(field(row, fieldIndex, "rate"))
        if (cgst == 0.0 && sgst == 0.0 && igst == 0.0 && taxableRaw.isBlank() && lineTaxable > 0.0) {
            val rateTax = lineTaxable *
                    TransferParsing.parseAmount(field(row, fieldIndex, "gstRate")) / 100.0
            // Net may hold only the Paid part (partial/credit rows): never
            // let it stay below the rebuilt line total.
            val effectiveNet = maxOf(net, lineTaxable + rateTax)
            val lineTax = effectiveNet - lineTaxable
            if (lineTax > 0.0 || effectiveNet > net) {
                if (isInterstate) igst = lineTax else {
                    cgst = lineTax / 2; sgst = lineTax / 2
                }
                net = effectiveNet
            }
        }
        return VoucherAmounts(
            net = net,
            taxable = taxableRaw.takeIf { it.isNotBlank() }
                ?.let { TransferParsing.parseAmount(it) }
                ?: lineTaxable.takeIf { it > 0.0 && cgst + sgst + igst > 0.0 },
            cgst = cgst, sgst = sgst, igst = igst,
            roundOff = TransferParsing.parseAmount(field(row, fieldIndex, "roundOff")),
            paid = paid, due = due
        )
    }

    internal fun VoucherAmounts.plus(other: VoucherAmounts): VoucherAmounts = VoucherAmounts(
        net = net + other.net,
        taxable = if (taxable == null && other.taxable == null) null else (taxable
            ?: 0.0) + (other.taxable ?: 0.0),
        cgst = cgst + other.cgst, sgst = sgst + other.sgst, igst = igst + other.igst,
        // Header-level fields repeat across line items: take first non-zero instead of summing.
        roundOff = if (roundOff != 0.0) roundOff else other.roundOff,
        paid = if (paid != 0.0) paid else other.paid,
        due = if (due != 0.0) due else other.due
    )

    /**
     * Line-item registers repeat the voucher number on every line. Summing the
     * lines rebuilds the real voucher total instead of keeping only line one.
     */
    internal fun aggregateVoucherAmounts(
        rows: List<List<String>>,
        fieldIndex: Map<String, Int>
    ): Map<String, VoucherAmounts> {
        val voucherNoIdx = fieldIndex["voucherNo"] ?: return emptyMap()
        val sums = linkedMapOf<String, VoucherAmounts>()
        // A repeated row carrying identical line amounts is the same line
        // listed twice (common in flattened transaction dumps): count it
        // once, or the voucher total doubles. Distinct lines still sum.
        val seenLines = mutableSetOf<String>()
        rows.forEach { row ->
            val no = row.getOrNull(voucherNoIdx)?.trim().orEmpty()
            if (no.isBlank()) return@forEach
            // Keep voucher types apart: a receipt can reuse its invoice number.
            val type = TransferParsing.normalizeVoucherType(field(row, fieldIndex, "type"))
                .ifBlank { "SALE" }
            val key = "${no.lowercase(Locale.ENGLISH)}|$type"
            val amount = amountsOfRow(row, fieldIndex)
            val lineSig = listOf(
                key, amount.net, amount.taxable, amount.cgst, amount.sgst, amount.igst,
                field(row, fieldIndex, "productName"), field(row, fieldIndex, "qty"),
                field(row, fieldIndex, "rate")
            ).joinToString("|")
            if (!seenLines.add(lineSig)) return@forEach
            sums[key] = sums[key]?.let { it.plus(amount) } ?: amount
        }
        return sums
    }

    fun buildTables(
        vouchers: List<Voucher>,
        parties: List<Party>,
        products: List<Product>,
        ledgerEntries: List<LedgerEntry>,
        ledgerAccounts: List<LedgerAccount>,
        partyLookup: Map<String, String>,
        voucherItems: List<VoucherItem> = emptyList(),
        voucherExtrasById: Map<String, VoucherSaveExtras> = emptyMap(),
        expenses: List<Expense> = emptyList(),
        incomes: List<Income> = emptyList(),
        bankCashTransactions: List<BankCashTransaction> = emptyList(),
        billsReceivable: List<BillReceivable> = emptyList()
    ): List<TableSpec> {
        val voucherNoById = vouchers.associate { it.id to it.voucherNo }
        val balances = partyBalances(parties, ledgerEntries)
        return buildList {
            add(
                TableSpec(
                    "Vouchers",
                    listOf(
                        "voucherNo",
                        "type",
                        "date",
                        "partyName",
                        "netAmount",
                        "paymentMode",
                        "status",
                        "narration",
                        "taxableAmount",
                        "cgst",
                        "sgst",
                        "igst",
                        "roundOff",
                        "referenceNo",
                        "dueDate",
                        "paidAmount",
                        "dueAmount",
                        "isAdvance"
                    ),
                    vouchers.map { v ->
                        val extras = voucherExtrasById[v.id]
                        val paidAmount = when {
                            extras != null && v.paymentMode == "PART PAYMENT" -> extras.partialAmountPaid
                            v.paymentMode == "CREDIT" -> (v.netAmount - v.outstandingAmount).coerceAtLeast(
                                0.0
                            )

                            else -> v.netAmount
                        }
                        val dueAmount =
                            extras?.remainingCreditAmount?.takeIf { v.paymentMode == "PART PAYMENT" }
                                ?: v.outstandingAmount
                        listOf(
                            v.voucherNo,
                            v.type,
                            millisToDate(v.date),
                            partyLookup[v.partyId].orEmpty(),
                            TransferParsing.money(v.netAmount),
                            v.paymentMode,
                            v.status,
                            v.narration,
                            TransferParsing.money(v.taxableAmount),
                            TransferParsing.money(v.cgst),
                            TransferParsing.money(v.sgst),
                            TransferParsing.money(v.igst),
                            TransferParsing.money(v.roundOff),
                            v.referenceNo,
                            extras?.creditDueDate.orEmpty(),
                            TransferParsing.money(paidAmount),
                            TransferParsing.money(dueAmount),
                            if (extras?.isAdvance == true) "YES" else "NO"
                        )
                    }
                )
            )
            if (voucherItems.isNotEmpty()) {
                add(
                    TableSpec(
                        "Voucher Items",
                        listOf(
                            "voucherNo",
                            "productName",
                            "hsnCode",
                            "unit",
                            "qty",
                            "rate",
                            "discount",
                            "discountType",
                            "gstRate",
                            "taxableAmount",
                            "cgstAmount",
                            "sgstAmount",
                            "igstAmount",
                            "totalAmount"
                        ),
                        voucherItems.map { item ->
                            listOf(
                                voucherNoById[item.voucherId].orEmpty(),
                                item.productName,
                                item.hsnCode,
                                item.unit,
                                TransferParsing.qty(item.qty),
                                TransferParsing.money(item.rate),
                                TransferParsing.money(item.discount),
                                item.discountType,
                                TransferParsing.money(item.gstRate),
                                TransferParsing.money(item.taxableAmount),
                                TransferParsing.money(item.cgstAmount),
                                TransferParsing.money(item.sgstAmount),
                                TransferParsing.money(item.igstAmount),
                                TransferParsing.money(item.totalAmount)
                            )
                        }
                    )
                )
            }
            add(
                TableSpec(
                    "Parties",
                    listOf(
                        "name",
                        "type",
                        "phone",
                        "email",
                        "gstin",
                        "openingBalance",
                        "balanceType",
                        "address",
                        "city",
                        "state",
                        "stateCode",
                        "pin",
                        "pan"
                    ),
                    parties.map {
                        listOf(
                            it.name,
                            it.type,
                            it.phone,
                            it.email,
                            it.gstin.orEmpty(),
                            TransferParsing.money(it.openingBalance),
                            it.balanceType,
                            it.address,
                            it.city,
                            it.state,
                            it.stateCode,
                            it.pin,
                            it.pan.orEmpty()
                        )
                    }
                )
            )
            add(
                TableSpec(
                    "Products",
                    listOf(
                        "name",
                        "hsnCode",
                        "unit",
                        "saleRate",
                        "purchaseRate",
                        "gstRate",
                        "openingStock",
                        "currentStock",
                        "stockUnit"
                    ),
                    products.map {
                        listOf(
                            it.name,
                            it.hsnCode,
                            it.unit,
                            TransferParsing.money(it.saleRate),
                            TransferParsing.money(it.purchaseRate),
                            TransferParsing.money(it.gstRate),
                            TransferParsing.qty(it.openingStock),
                            TransferParsing.qty(it.currentStock),
                            it.stockUnit
                        )
                    }
                )
            )
            add(
                TableSpec(
                    "Ledger",
                    listOf("accountHead", "date", "debit", "credit", "narration", "voucherNo"),
                    ledgerEntries.map {
                        listOf(
                            it.accountHead,
                            millisToDate(it.date),
                            TransferParsing.money(it.debit),
                            TransferParsing.money(it.credit),
                            it.narration,
                            voucherNoById[it.voucherId] ?: it.voucherId
                        )
                    }
                )
            )
            add(
                TableSpec(
                    "LedgerAccounts",
                    listOf(
                        "name",
                        "groupName",
                        "openingBalance",
                        "balanceType",
                        "gstin",
                        "phone",
                        "email",
                        "address"
                    ),
                    ledgerAccounts.map {
                        listOf(
                            it.name,
                            it.groupName,
                            TransferParsing.money(it.openingBalance),
                            it.balanceType,
                            it.gstin,
                            it.phone,
                            it.email,
                            it.address
                        )
                    }
                )
            )
            if (expenses.isNotEmpty()) {
                add(
                    TableSpec(
                        "Expenses",
                        listOf(
                            "date",
                            "category",
                            "description",
                            "amount",
                            "paymentMode",
                            "referenceNo",
                            "voucherNo"
                        ),
                        expenses.map {
                            listOf(
                                millisToDate(it.date),
                                it.category,
                                it.description,
                                TransferParsing.money(it.amount),
                                it.paymentMode,
                                it.referenceNo,
                                it.voucherNo
                            )
                        }
                    )
                )
            }
            if (incomes.isNotEmpty()) {
                add(
                    TableSpec(
                        "Incomes",
                        listOf(
                            "date",
                            "category",
                            "description",
                            "amount",
                            "paymentMode",
                            "referenceNo",
                            "voucherNo"
                        ),
                        incomes.map {
                            listOf(
                                millisToDate(it.date),
                                it.category,
                                it.description,
                                TransferParsing.money(it.amount),
                                it.paymentMode,
                                it.referenceNo,
                                it.voucherNo
                            )
                        }
                    )
                )
            }
            if (bankCashTransactions.isNotEmpty()) {
                add(
                    TableSpec(
                        "BankCash",
                        listOf(
                            "type",
                            "mode",
                            "amount",
                            "date",
                            "partyName",
                            "narration",
                            "chequeNo",
                            "bankName"
                        ),
                        bankCashTransactions.map {
                            listOf(
                                it.type,
                                it.mode,
                                TransferParsing.money(it.amount),
                                millisToDate(it.date),
                                it.partyName ?: partyLookup[it.partyId].orEmpty(),
                                it.narration,
                                it.chequeNo.orEmpty(),
                                it.bankName.orEmpty()
                            )
                        }
                    )
                )
            }
            if (billsReceivable.isNotEmpty()) {
                add(
                    TableSpec(
                        "BillsReceivable",
                        listOf(
                            "voucherNo",
                            "partyName",
                            "billDate",
                            "dueDate",
                            "originalAmount",
                            "paidAmount",
                            "outstandingAmount",
                            "status"
                        ),
                        billsReceivable.map {
                            listOf(
                                it.voucherNo.orEmpty(),
                                it.partyName ?: partyLookup[it.partyId].orEmpty(),
                                millisToDate(it.billDate),
                                it.dueDate?.let(::millisToDate).orEmpty(),
                                TransferParsing.money(it.originalAmount),
                                TransferParsing.money(it.paidAmount),
                                TransferParsing.money(it.outstandingAmount),
                                it.status
                            )
                        }
                    )
                )
            }
            // Report-only sheets. The importer ignores sheet names starting with
            // "Report", so exporting and re-importing the same workbook is safe.
            addAll(dayReport("Report Sales by Day", vouchers.filter { it.type == "SALE" }))
            addAll(dayReport("Report Purchases by Day", vouchers.filter { it.type == "PURCHASE" }))
            add(
                TableSpec(
                    "Report Receivables",
                    listOf("partyName", "outstandingAmount"),
                    balances.filter { it.value > 0.0 }.entries.sortedByDescending { it.value }
                        .map {
                            listOf(
                                it.key.removePrefix("Party: "),
                                TransferParsing.money(it.value)
                            )
                        }
                )
            )
            add(
                TableSpec(
                    "Report Payables",
                    listOf("partyName", "outstandingAmount"),
                    balances.filter { it.value < 0.0 }.entries.sortedBy { it.value }
                        .map {
                            listOf(
                                it.key.removePrefix("Party: "),
                                TransferParsing.money(-it.value)
                            )
                        }
                )
            )
            add(
                TableSpec(
                    "Report Stock Summary",
                    listOf(
                        "productName",
                        "hsnCode",
                        "unit",
                        "openingStock",
                        "currentStock",
                        "lowStockThreshold",
                        "saleRate",
                        "purchaseRate",
                        "stockValue",
                        "lowStock"
                    ),
                    products.map {
                        listOf(
                            it.name,
                            it.hsnCode,
                            it.unit,
                            TransferParsing.qty(it.openingStock),
                            TransferParsing.qty(it.currentStock),
                            TransferParsing.qty(it.lowStockThreshold),
                            TransferParsing.money(it.saleRate),
                            TransferParsing.money(it.purchaseRate),
                            TransferParsing.money(it.currentStock * it.purchaseRate),
                            if (it.currentStock <= it.lowStockThreshold) "YES" else "NO"
                        )
                    }
                )
            )
        }
    }

    private fun dayReport(name: String, vouchers: List<Voucher>): List<TableSpec> = listOf(
        TableSpec(
            name,
            listOf("date", "vouchers", "taxableAmount", "cgst", "sgst", "igst", "netAmount"),
            vouchers.groupBy { millisToDate(it.date) }.toSortedMap().map { (day, rows) ->
                listOf(
                    day, rows.size.toString(),
                    TransferParsing.money(rows.sumOf { it.taxableAmount }),
                    TransferParsing.money(rows.sumOf { it.cgst }),
                    TransferParsing.money(rows.sumOf { it.sgst }),
                    TransferParsing.money(rows.sumOf { it.igst }),
                    TransferParsing.money(rows.sumOf { it.netAmount })
                )
            }
        )
    )

    /** Party net balance: FY opening + every party ledger posting (same basis as the dashboard). */
    fun partyBalances(parties: List<Party>, ledgerEntries: List<LedgerEntry>): Map<String, Double> {
        val balances = linkedMapOf<String, Double>()
        parties.forEach { party ->
            balances["Party: ${party.name}"] =
                if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
        }
        val headByPartyId = parties.associate { it.id to "Party: ${it.name}" }
        ledgerEntries.forEach { entry ->
            val head = entry.partyId?.let { headByPartyId[it] }
                ?: entry.accountHead.takeIf { it.startsWith("Party:") }
                ?: return@forEach
            balances[head] = (balances[head] ?: 0.0) + entry.debit - entry.credit
        }
        return balances
    }

    fun exportAll(
        context: Context,
        vouchers: List<Voucher>,
        parties: List<Party>,
        products: List<Product>,
        ledgerEntries: List<LedgerEntry>,
        partyLookup: Map<String, String>,
        financialYearLabel: String,
        ledgerAccounts: List<LedgerAccount> = emptyList(),
        voucherItems: List<VoucherItem> = emptyList(),
        format: TransferFormat = TransferFormat.CSV,
        voucherExtrasById: Map<String, VoucherSaveExtras> = emptyMap(),
        expenses: List<Expense> = emptyList(),
        incomes: List<Income> = emptyList(),
        bankCashTransactions: List<BankCashTransaction> = emptyList(),
        billsReceivable: List<BillReceivable> = emptyList(),
        onProgress: (processed: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): List<ExportStorageManager.ExportResult> {
        val stamp = financialYearLabel.replace("/", "-")
        val tables = buildTables(
            vouchers,
            parties,
            products,
            ledgerEntries,
            ledgerAccounts,
            partyLookup,
            voucherItems,
            voucherExtrasById,
            expenses,
            incomes,
            bankCashTransactions,
            billsReceivable
        )
        val total = tables.sumOf { it.rows.size }
        return when (format) {
            TransferFormat.CSV -> {
                var base = 0
                tables.map { table ->
                    val start = base
                    val result = exportCsvStream(
                        context,
                        "Mavo_${table.name}_$stamp.csv",
                        table
                    ) { rowsDone ->
                        onProgress(start + rowsDone, total, table.name)
                    }
                    base += table.rows.size
                    result
                }
            }

            TransferFormat.EXCEL -> listOf(
                ExportStorageManager.exportStream(
                    context,
                    "Mavo_Export_$stamp.xlsx",
                    TransferFormat.EXCEL.mimeType,
                    ExportTarget.Exports
                ) { out ->
                    XlsxSupport.writeWorkbook(
                        out,
                        tables.map {
                            XlsxSupport.SheetSpec(
                                it.name,
                                it.headers,
                                it.rows.iterator()
                            )
                        }
                    ) { done ->
                        if (done % 50 == 0 || done == total) onProgress(
                            done,
                            total,
                            "Excel workbook"
                        )
                    }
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
                XlsxSupport.writeWorkbook(
                    out,
                    listOf(XlsxSupport.SheetSpec(sheetName, headers, rows.iterator()))
                ) { done ->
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

    // CSV text is decoded fully in memory; cap keeps a low-end device safe.
    private const val MAX_IMPORT_FILE_BYTES = 25L * 1024L * 1024L

    suspend fun importFile(
        context: Context,
        uri: Uri,
        financialYearCode: String,
        onProgress: (processed: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ImportSummary = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri)
        val (sourceLabel, tables, csvWarnings) = context.contentResolver.openInputStream(uri)
            ?.use { rawStream ->
                readTablesStream(BufferedInputStream(rawStream), displayName)
            } ?: throw IllegalArgumentException("Could not read the selected file.")
        val importer =
            Importer(
                AppDatabase.getDatabase(context), financialYearCode, onProgress, csvWarnings,
                sourceLabel
            )
        importer.importAll(tables)
    }

    data class StagedImportSummary(
        val batchId: String,
        val sourceFileName: String,
        val totalRows: Int,
        val validRows: Int,
        val errorRows: Int,
        val errors: List<String>
    )

    /**
     * Parses a CSV/XLSX import into `mavo_staging.db` (`import_batches` + `import_rows`),
     * validates each row, and returns a summary before touching `Mavo.db`.
     */
    suspend fun stageImportFile(
        context: Context,
        uri: Uri,
        financialYearCode: String,
        validator: (sheetName: String, headers: List<String>, row: List<String>) -> String? = ::defaultValidateImportRow
    ): StagedImportSummary = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "import"
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                total += n
                require(total <= MAX_IMPORT_FILE_BYTES) { "Import file exceeds 25 MiB limit." }
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } ?: throw IllegalArgumentException("Could not read the selected file.")
        val sha256 = com.mavo.app.data.storage.EncryptedFileVault.sha256Hex(rawBytes)
        val (sourceLabel, tables, _) = readTablesStream(
            BufferedInputStream(ByteArrayInputStream(rawBytes)),
            displayName
        )
        stageImportTables(
            context = context,
            sourceFileName = sourceLabel.ifBlank { displayName },
            sourceSha256 = sha256,
            format = if (displayName.endsWith(".xlsx", ignoreCase = true)) "XLSX" else "CSV",
            financialYearCode = financialYearCode,
            tables = tables,
            validator = validator
        )
    }

    /** Internal/testable staging entrypoint operating on already-parsed sheets. */
    internal suspend fun stageImportTables(
        context: Context,
        sourceFileName: String,
        sourceSha256: String,
        format: String,
        financialYearCode: String,
        tables: List<XlsxSupport.SheetData>,
        validator: (sheetName: String, headers: List<String>, row: List<String>) -> String? = ::defaultValidateImportRow
    ): StagedImportSummary = withContext(Dispatchers.IO) {
        val staging = com.mavo.app.data.storage.StagingDatabase.getDatabase(context)
        val batchId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val stagedRows = mutableListOf<com.mavo.app.data.storage.ImportRowEntity>()
        val errorSamples = mutableListOf<String>()
        var validCount = 0
        var errorCount = 0

        // SheetData.rows holds the header row at index 0 followed by data rows.
        tables.forEach { sheet ->
            val headers = sheet.rows.firstOrNull().orEmpty()
            if (headers.isEmpty()) return@forEach
            val headerJson = org.json.JSONArray(headers).toString()
            stagedRows += com.mavo.app.data.storage.ImportRowEntity(
                batchId = batchId,
                sheetName = sheet.name,
                rowIndex = -1,
                rawJson = headerJson,
                status = com.mavo.app.data.storage.ImportRowStatus.VALID
            )
            sheet.rows.drop(1).forEachIndexed { idx, row ->
                val error = validator(sheet.name, headers, row)
                val rowJson = org.json.JSONArray(row).toString()
                if (error == null) {
                    validCount++
                } else {
                    errorCount++
                    if (errorSamples.size < 25) {
                        errorSamples += "${sheet.name}#${idx + 1}: $error"
                    }
                }
                stagedRows += com.mavo.app.data.storage.ImportRowEntity(
                    batchId = batchId,
                    sheetName = sheet.name,
                    rowIndex = idx,
                    rawJson = rowJson,
                    validationError = error,
                    status = if (error == null) {
                        com.mavo.app.data.storage.ImportRowStatus.VALID
                    } else {
                        com.mavo.app.data.storage.ImportRowStatus.ERROR
                    }
                )
            }
        }

        val totalDataRows = validCount + errorCount
        val batchStatus = when {
            totalDataRows == 0 -> com.mavo.app.data.storage.ImportBatchStatus.FAILED
            else -> com.mavo.app.data.storage.ImportBatchStatus.VALIDATED
        }
        staging.importBatchDao().upsert(
            com.mavo.app.data.storage.ImportBatchEntity(
                batchId = batchId,
                sourceFileName = sourceFileName,
                sourceSha256 = sourceSha256,
                format = format,
                financialYearCode = financialYearCode,
                status = batchStatus,
                totalRows = totalDataRows,
                validRows = validCount,
                errorRows = errorCount,
                createdAt = now,
                updatedAt = now
            )
        )
        if (stagedRows.isNotEmpty()) {
            staging.importRowDao().insertAll(stagedRows)
        }
        StagedImportSummary(
            batchId = batchId,
            sourceFileName = sourceFileName,
            totalRows = totalDataRows,
            validRows = validCount,
            errorRows = errorCount,
            errors = errorSamples
        )
    }

    /**
     * Commits ONLY validated rows from a staged batch into `Mavo.db` inside a single
     * Room transaction via the existing [Importer], marks the batch `COMMITTED`,
     * purges staged rows, and checkpoints `mavo_staging.db`.
     */
    suspend fun commitStagedBatch(
        context: Context,
        batchId: String,
        targetDb: AppDatabase = AppDatabase.getDatabase(context),
        onProgress: (processed: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ImportSummary = withContext(Dispatchers.IO) {
        val staging = com.mavo.app.data.storage.StagingDatabase.getDatabase(context)
        val batch = staging.importBatchDao().getById(batchId)
            ?: throw IllegalArgumentException("Staged import batch not found: $batchId")
        val validRows = staging.importRowDao().getRowsByStatus(
            batchId,
            com.mavo.app.data.storage.ImportRowStatus.VALID
        )
        val bySheet = validRows.groupBy { it.sheetName }
        val sheets = bySheet.mapNotNull { (sheetName, rows) ->
            val headerRow = rows.firstOrNull { it.rowIndex == -1 } ?: return@mapNotNull null
            val headers = jsonArrayToList(headerRow.rawJson)
            val dataRows = rows.filter { it.rowIndex >= 0 }
                .sortedBy { it.rowIndex }
                .map { jsonArrayToList(it.rawJson) }
            if (dataRows.isEmpty()) return@mapNotNull null
            XlsxSupport.SheetData(name = sheetName, rows = listOf(headers) + dataRows)
        }

        val summary = targetDb.withTransaction {
            val importer = Importer(
                targetDb,
                batch.financialYearCode,
                onProgress,
                emptyList(),
                batch.sourceFileName
            )
            importer.importAll(sheets)
        }
        staging.importBatchDao().updateStatus(
            batchId = batchId,
            status = com.mavo.app.data.storage.ImportBatchStatus.COMMITTED,
            validRows = batch.validRows,
            errorRows = batch.errorRows,
            updatedAt = System.currentTimeMillis()
        )
        staging.importRowDao().deleteForBatch(batchId)
        com.mavo.app.data.storage.StagingDatabase.checkpointAndVacuum(context)
        summary
    }

    private fun jsonArrayToList(raw: String): List<String> {
        val arr = org.json.JSONArray(raw)
        return List(arr.length()) { idx -> arr.optString(idx, "") }
    }

    private fun defaultValidateImportRow(
        sheetName: String,
        headers: List<String>,
        row: List<String>
    ): String? {
        if (row.all { it.isBlank() }) return "Blank row"
        val index = headers.mapIndexed { i, h -> TransferParsing.normalizeHeader(h) to i }.toMap()
        val sheetKey = sheetName.lowercase(Locale.ENGLISH)
        // Check amount fields parse cleanly when non-blank.
        for (key in listOf(
            "netamount",
            "taxableamount",
            "cgst",
            "sgst",
            "igst",
            "amount",
            "rate",
            "salerate",
            "purchaserate",
            "openingbalance"
        )) {
            val idx = index[key] ?: continue
            val cell = row.getOrNull(idx)?.trim().orEmpty()
            if (cell.isNotBlank() && TransferParsing.parseAmountOrNull(cell) == null) {
                return "Invalid number in $key: '$cell'"
            }
        }
        // Require non-blank party/product name when importing master sheets.
        if (sheetKey.contains("part") || sheetKey.contains("product")) {
            val nameIdx = index["name"] ?: index["partyname"] ?: index["productname"]
            if (nameIdx != null && row.getOrNull(nameIdx).isNullOrBlank()) {
                return "Missing required name"
            }
        }
        return null
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
        }
    }.getOrNull()

    private fun readTablesStream(
        input: BufferedInputStream,
        csvDisplayName: String? = null
    ): Triple<String, List<XlsxSupport.SheetData>, List<String>> {
        input.mark(8192)
        val header = ByteArray(4096)
        val headerLen = input.read(header).coerceAtLeast(0)
        input.reset()
        val headBytes = header.copyOf(headerLen)
        val isZip =
            headBytes.size >= 4 && headBytes[0] == 'P'.code.toByte() && headBytes[1] == 'K'.code.toByte()
        val isOle =
            headBytes.size >= 4 && headBytes[0] == 0xD0.toByte() && headBytes[1] == 0xCF.toByte()
        val utf16Bom = headBytes.size >= 2 && (
                (headBytes[0].toInt() and 0xFF) == 0xFF && (headBytes[1].toInt() and 0xFF) == 0xFE ||
                        (headBytes[0].toInt() and 0xFF) == 0xFE && (headBytes[1].toInt() and 0xFF) == 0xFF
                )
        val head = headBytes.take(8).toByteArray().toString(Charsets.ISO_8859_1)
        return when {
            isOle -> throw IllegalArgumentException("Old .xls format is not supported. Save the file as .xlsx and import again.")
            isZip -> {
                val sheets = runCatching { XlsxSupport.readWorkbook(input) }
                    .getOrElse { throw IllegalArgumentException("This Excel file looks corrupted and could not be read: ${it.message}") }
                Triple("Excel workbook (${sheets.size} sheet(s))", sheets, emptyList())
            }

            head.startsWith("%PDF") || head.startsWith("{\\rtf") ||
                    (!utf16Bom && headBytes.any { it == 0.toByte() }) ->
                throw IllegalArgumentException("Unsupported file type. Choose a CSV or Excel (.xlsx) file.")

            else -> {
                val bytes = readBoundedBytes(input, MAX_IMPORT_FILE_BYTES)
                val text = decodeText(bytes)
                val parseResult = parseCsvTextDetailed(text)
                val sheetName =
                    csvDisplayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "CSV"
                Triple(
                    "CSV file",
                    listOf(XlsxSupport.SheetData(sheetName, parseResult.rows)),
                    parseResult.warnings
                )
            }
        }
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            require(total <= maxBytes) { "Import file exceeds maximum supported size (${maxBytes / (1024 * 1024)} MB)." }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    internal class Importer(
        private val db: AppDatabase,
        private val fyCode: String,
        private val onProgress: (Int, Int, String) -> Unit,
        private val preWarnings: List<String> = emptyList(),
        private val sourceLabel: String = ""
    ) {
        private val repo = AppRepository(db)
        private var processed = 0
        private var totalRows = 0
        private var importedTotal = 0
        private var skippedTotal = 0
        private var mergedTotal = 0
        private val detailLines = mutableListOf<String>()
        private val problemLines = mutableListOf<String>()
        private var problemTotal = 0
        private var duplicateTotal = 0
        private val invalidItems = mutableListOf<String>()

        private val partiesByName = mutableMapOf<String, Party>()
        private val partiesByGstin = mutableMapOf<String, Party>()
        private val partiesByPhone = mutableMapOf<String, Party>()
        private val productsByKey = mutableMapOf<String, Product>()
        private val productsByName = mutableMapOf<String, Product>()
        private val ledgerAccountsByName = mutableMapOf<String, LedgerAccount>()
        private val voucherKeys = mutableSetOf<String>()
        private val ledgerKeys = mutableSetOf<String>()
        private val vouchersByNoAndType = mutableMapOf<String, Voucher>()
        private val vouchersByNoOnly = mutableMapOf<String, Voucher>()
        private val voucherIdByNoAndType = mutableMapOf<String, String>()
        private val voucherIdByNoOnly = mutableMapOf<String, String>()
        private val ledgerEntriesByVoucherId = mutableMapOf<String, List<LedgerEntry>>()
        private val pendingLedgerEntries = mutableListOf<LedgerEntry>()
        private val importedVoucherIds = mutableSetOf<String>()
        private val itemKeys = mutableSetOf<String>()
        private val importedItemProductIds = mutableSetOf<String>()
        private val importedVoucherDates = mutableListOf<Long>()
        private var itemsImported = false
        private var businessStateCode: String = ""

        suspend fun importAll(rawTables: List<XlsxSupport.SheetData>): ImportSummary {
            // "Report ..." sheets are export-only analytics; never import them as data.
            val dataTables = rawTables.filterNot { isReportSheet(it.name) }
            val parsed = dataTables.map { sheet -> parseTable(sheet.name, sheet.rows) }
            val known = parsed.filter { it.kind != TableKind.UNKNOWN }
            // One flattened table can feed several kinds (e.g. a joined CSV): one work item per kind.
            val works = known.flatMap { table -> table.kinds.map { kind -> table to kind } }
            totalRows =
                works.sumOf { it.first.dataRows.size } + parsed.filter { it.kind == TableKind.UNKNOWN }
                    .sumOf { it.dataRows.size }
            onProgress(0, totalRows, "Preparing")
            detailLines += preWarnings

            val countersByKey = linkedMapOf<String, Counters>()
            db.withTransaction {
                businessStateCode = db.businessProfileDao().getProfileSync()?.let { p ->
                    Utils.resolveIndianStateInfo(p.stateCode.ifBlank { p.state })?.second
                        ?: p.stateCode
                }.orEmpty()
                db.partyDao().getAllPartiesSync().forEach { registerParty(it) }
                db.productDao().getAllProductsSync().forEach { registerProduct(it) }
                db.ledgerAccountDao().getAllLedgerAccountsSync().forEach {
                    ledgerAccountsByName[TransferParsing.normalizeName(it.name)] = it
                }
                db.voucherDao().getAllVouchersForYearSync(fyCode).forEach { registerVoucher(it) }
                db.voucherItemDao().getAllItemsForYearSync(fyCode).forEach {
                    itemKeys += itemKey(it.voucherId, it.productName, it.qty, it.rate)
                }
                val allLedgerEntries = db.ledgerDao().getAllLedgerEntriesForYearSync(fyCode)
                allLedgerEntries.forEach {
                    ledgerKeys += ledgerKey(
                        it.accountHead,
                        it.date,
                        it.debit,
                        it.credit,
                        it.voucherId
                    )
                }
                ledgerEntriesByVoucherId.putAll(allLedgerEntries.groupBy { it.voucherId })

                // Masters first, so vouchers/ledger can link to parties & products created in the same file.
                val ordered = works.sortedBy { it.second.importOrder }
                for ((table, kind) in ordered) {
                    val kindTable = table.copy(
                        kind = kind,
                        fieldIndex = table.indexesByKind[kind] ?: table.fieldIndex
                    )
                    val counters = when (kind) {
                        TableKind.PARTY -> importParties(kindTable)
                        TableKind.PRODUCT -> importProducts(kindTable)
                        TableKind.LEDGER_ACCOUNT -> importLedgerAccounts(kindTable)
                        TableKind.VOUCHER -> importVouchers(kindTable)
                        TableKind.VOUCHER_ITEM -> importVoucherItems(kindTable)
                        TableKind.LEDGER_ENTRY -> importLedgerEntries(kindTable)
                        TableKind.EXPENSE -> importExpenses(kindTable)
                        TableKind.INCOME -> importIncomes(kindTable)
                        TableKind.BANK_CASH -> importBankCash(kindTable)
                        TableKind.BILL_RECEIVABLE -> importBillsReceivable(kindTable)
                        TableKind.UNKNOWN -> Counters()
                    }
                    val key = "${kind.label}|${table.sheetName}"
                    val aggregate = countersByKey.getOrPut(key) { Counters() }
                    aggregate.imported += counters.imported; aggregate.merged += counters.merged; aggregate.skipped += counters.skipped
                    importedTotal += counters.imported; skippedTotal += counters.skipped; mergedTotal += counters.merged
                }
                if (pendingLedgerEntries.isNotEmpty()) {
                    pendingLedgerEntries.chunked(500).forEach { chunk ->
                        db.ledgerDao().insertLedgerEntries(chunk)
                    }
                    pendingLedgerEntries.clear()
                }
                if (itemsImported) {
                    // Items can arrive after their voucher was posted (separate sheet), so
                    // stock movements for the touched products are rebuilt once at the end.
                    repo.refreshDerivedData(fyCode, productIds = importedItemProductIds)
                    detailLines += "Stock recalculated from the imported items"
                }
            }
            countersByKey.forEach { (key, counters) ->
                val (kindLabel, sheet) = key.split("|", limit = 2)
                val where = if (sheet == "CSV" || sheet.equals(kindLabel, ignoreCase = true)) {
                    kindLabel
                } else {
                    "$kindLabel ($sheet)"
                }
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
            if (problemTotal > 0) {
                detailLines += "Why rows were skipped:"
                detailLines += problemLines
                if (problemTotal > problemLines.size) detailLines += "… ${problemTotal - problemLines.size} more"
            }
            importedVoucherDates.minOrNull()?.let { oldest ->
                val monthStart = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.DAY_OF_MONTH, 1)
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                if (oldest < monthStart) {
                    detailLines += "Note: the Sales/Purchase/Profit cards show this month only. Older imported vouchers still appear in Vouchers, reports, parties and receivables."
                }
            }
            val typeLabel = sourceLabel.ifBlank {
                if (dataTables.size == 1 && dataTables.first().name == "CSV") "CSV file"
                else "Excel (${rawTables.size} sheet(s))"
            }
            return ImportSummary(
                typeLabel,
                importedTotal,
                skippedTotal,
                mergedTotal,
                detailLines.joinToString("\n"),
                duplicateCount = duplicateTotal,
                invalidCount = (skippedTotal - duplicateTotal).coerceAtLeast(0),
                invalidItems = invalidItems.toList()
            )
        }

        private fun tick(label: String) {
            processed++
            if (processed % 20 == 0 || processed == totalRows) onProgress(
                processed,
                totalRows,
                label
            )
        }

        /** First field whose non-blank text is not a number, so bad money rows are skipped. */
        private fun invalidAmountField(
            table: ParsedTable,
            row: List<String>,
            vararg fields: String
        ): String? =
            fields.firstOrNull { field ->
                val raw = value(row, table, field)
                raw.isNotBlank() && TransferParsing.parseAmountOrNull(raw) == null
            }

        private fun problem(table: ParsedTable, rowIndex: Int, label: String, reason: String) {
            problemTotal++
            val lower = reason.lowercase(Locale.ENGLISH)
            val isDuplicate = "already exist" in lower || "duplicate" in lower ||
                    "already posted" in lower
            if (isDuplicate) {
                duplicateTotal++
            } else if (invalidItems.size < 500) {
                val who = label.ifBlank { "row" }
                invalidItems += "Row ${rowIndex + 1} · $who — $reason"
            }
            if (problemLines.size < 30) {
                val who = label.ifBlank { "row" }
                problemLines += "${table.sheetName} row ${rowIndex + 1} ($who): $reason"
            }
        }

        private data class Counters(
            var imported: Int = 0,
            var merged: Int = 0,
            var skipped: Int = 0
        )

        private fun registerParty(party: Party) {
            partiesByName[TransferParsing.normalizeName(party.name)] = party
            party.gstin?.trim()?.uppercase(Locale.ENGLISH)?.takeIf { it.isNotBlank() }
                ?.let { partiesByGstin[it] = party }
            phoneKey(party.phone)?.let { partiesByPhone[it] = party }
        }

        private fun registerVoucher(voucher: Voucher) {
            val noKey = voucher.voucherNo.trim().lowercase(Locale.ENGLISH)
            val key = voucherKey(voucher.voucherNo, voucher.type)
            vouchersByNoAndType.putIfAbsent(key, voucher)
            vouchersByNoOnly.putIfAbsent(noKey, voucher)
            voucherIdByNoAndType.putIfAbsent(key, voucher.id)
            voucherIdByNoOnly.putIfAbsent(noKey, voucher.id)
            voucherKeys += key
        }

        private fun itemKey(
            voucherId: String,
            productName: String,
            qty: Double,
            rate: Double
        ) = "$voucherId|${TransferParsing.normalizeName(productName)}|$qty|$rate"

        private fun findParty(name: String, gstin: String, phone: String): Party? =
            gstin.trim().uppercase(Locale.ENGLISH).takeIf { it.isNotBlank() }
                ?.let { partiesByGstin[it] }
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
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val name = value(row, table, "name")
                    if (name.isBlank()) {
                        c.skipped++; problem(table, rowIndex, "", "name is empty"); continue
                    }
                    val badPartyAmount = invalidAmountField(table, row, "openingBalance")
                    if (badPartyAmount != null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            name,
                            "amount in $badPartyAmount is not a number"
                        ); continue
                    }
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
                            id = UUID.randomUUID().toString(),
                            name = name,
                            type = normPartyType(value(row, table, "type")),
                            phone = phone,
                            email = value(row, table, "email"),
                            address = value(row, table, "address"),
                            city = cityVal,
                            state = stateVal,
                            stateCode = value(row, table, "stateCode"),
                            pin = value(row, table, "pin"),
                            gstin = gstin.ifBlank { null },
                            pan = value(row, table, "pan").ifBlank { null },
                            openingBalance = TransferParsing.parseAmount(
                                value(
                                    row,
                                    table,
                                    "openingBalance"
                                )
                            ),
                            balanceType = trimDrCr(value(row, table, "balanceType"))
                        )
                        repo.insertParty(party, fyCode); registerParty(party); c.imported++
                    } else {
                        val mergedParty = existing.copy(
                            phone = existing.phone.ifBlank { phone },
                            email = existing.email.ifBlank { value(row, table, "email") },
                            address = existing.address.ifBlank { value(row, table, "address") },
                            city = existing.city.ifBlank { cityVal },
                            state = existing.state.ifBlank { stateVal },
                            stateCode = existing.stateCode.ifBlank {
                                value(
                                    row,
                                    table,
                                    "stateCode"
                                )
                            },
                            pin = existing.pin.ifBlank { value(row, table, "pin") },
                            gstin = existing.gstin ?: gstin.ifBlank { null },
                            pan = existing.pan ?: value(row, table, "pan").ifBlank { null },
                            type = if (existing.type.isBlank()) normPartyType(
                                value(
                                    row,
                                    table,
                                    "type"
                                )
                            ) else existing.type
                        )
                        if (mergedParty != existing) {
                            db.partyDao()
                                .insertParty(mergedParty); registerParty(mergedParty); c.merged++
                        } else c.skipped++
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++
                    problem(table, rowIndex, "", e.message ?: "could not save party")
                }
            }
            return c
        }

        private suspend fun importProducts(table: ParsedTable): Counters {
            val c = Counters()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val name = value(row, table, "name")
                    if (name.isBlank()) {
                        c.skipped++; problem(table, rowIndex, "", "name is empty"); continue
                    }
                    val badProductAmount = invalidAmountField(
                        table,
                        row,
                        "saleRate",
                        "purchaseRate",
                        "gstRate",
                        "openingStock",
                        "currentStock"
                    )
                    if (badProductAmount != null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            name,
                            "amount in $badProductAmount is not a number"
                        ); continue
                    }
                    val hsn = TransferParsing.normalizeHsn(value(row, table, "hsnCode"))
                    val existing = productsByKey[productKey(name, hsn)]
                        ?: if (hsn.isBlank()) productsByName[TransferParsing.normalizeName(name)] else null
                    if (existing == null) {
                        val p = Product(
                            id = UUID.randomUUID().toString(), name = name, hsnCode = hsn,
                            unit = value(row, table, "unit").ifBlank { "PCS" },
                            saleRate = TransferParsing.parseAmount(value(row, table, "saleRate")),
                            purchaseRate = TransferParsing.parseAmount(
                                value(
                                    row,
                                    table,
                                    "purchaseRate"
                                )
                            ),
                            gstRate = TransferParsing.parseAmount(value(row, table, "gstRate")),
                            openingStock = TransferParsing.parseAmount(
                                value(
                                    row,
                                    table,
                                    "openingStock"
                                )
                            ),
                            // No current-stock column in the file: start at opening stock.
                            currentStock = value(row, table, "currentStock")
                                .takeIf { it.isNotBlank() }
                                ?.let { TransferParsing.parseAmount(it) }
                                ?: TransferParsing.parseAmount(value(row, table, "openingStock")),
                            stockUnit = value(row, table, "unit").ifBlank { "PCS" },
                            barcodeValue = value(row, table, "barcode")
                        )
                        repo.insertProduct(p, fyCode); registerProduct(p); c.imported++
                    } else {
                        val mergedP = existing.copy(
                            hsnCode = existing.hsnCode.ifBlank { hsn },
                            saleRate = if (existing.saleRate == 0.0) TransferParsing.parseAmount(
                                value(row, table, "saleRate")
                            ) else existing.saleRate,
                            purchaseRate = if (existing.purchaseRate == 0.0) TransferParsing.parseAmount(
                                value(row, table, "purchaseRate")
                            ) else existing.purchaseRate,
                            gstRate = if (existing.gstRate == 0.0) TransferParsing.parseAmount(
                                value(
                                    row,
                                    table,
                                    "gstRate"
                                )
                            ) else existing.gstRate,
                            barcodeValue = existing.barcodeValue.ifBlank {
                                value(
                                    row,
                                    table,
                                    "barcode"
                                )
                            }
                        )
                        if (mergedP != existing) {
                            db.productDao()
                                .insertProduct(mergedP); registerProduct(mergedP); c.merged++
                        } else c.skipped++
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++
                    problem(table, rowIndex, "", e.message ?: "could not save product")
                }
            }
            return c
        }

        private suspend fun importLedgerAccounts(table: ParsedTable): Counters {
            val c = Counters()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val name = value(row, table, "name")
                    if (name.isBlank()) {
                        c.skipped++; problem(table, rowIndex, "", "name is empty"); continue
                    }
                    val badAccountAmount = invalidAmountField(table, row, "openingBalance")
                    if (badAccountAmount != null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            name,
                            "amount in $badAccountAmount is not a number"
                        ); continue
                    }
                    val key = TransferParsing.normalizeName(name)
                    val existing = ledgerAccountsByName[key]
                    if (existing == null) {
                        val a = LedgerAccount(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            groupName = value(row, table, "groupName").ifBlank { "General" },
                            openingBalance = TransferParsing.parseAmount(
                                value(
                                    row,
                                    table,
                                    "openingBalance"
                                )
                            ),
                            balanceType = trimDrCr(value(row, table, "balanceType")),
                            gstin = value(row, table, "gstin"),
                            phone = value(row, table, "phone"),
                            email = value(row, table, "email"),
                            address = value(row, table, "address")
                        )
                        repo.insertLedgerAccount(a, fyCode); ledgerAccountsByName[key] =
                            a; c.imported++
                    } else {
                        val mergedA = existing.copy(
                            gstin = existing.gstin.ifBlank { value(row, table, "gstin") },
                            phone = existing.phone.ifBlank { value(row, table, "phone") },
                            email = existing.email.ifBlank { value(row, table, "email") },
                            address = existing.address.ifBlank { value(row, table, "address") },
                            groupName = existing.groupName.ifBlank {
                                value(
                                    row,
                                    table,
                                    "groupName"
                                )
                            }
                        )
                        if (mergedA != existing) {
                            db.ledgerAccountDao()
                                .insertLedgerAccount(mergedA); ledgerAccountsByName[key] =
                                mergedA; c.merged++
                        } else c.skipped++
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++
                    problem(table, rowIndex, "", e.message ?: "could not save ledger account")
                }
            }
            return c
        }

        private suspend fun importVouchers(table: ParsedTable): Counters {
            val c = Counters()
            var partiesCreated = 0
            var importedValue = 0.0
            // A flattened line-item register repeats the voucher number on every
            // line. Sum those lines into one voucher instead of keeping only the
            // first line's amount (which left sales/profit KPIs understated).
            val aggregates: Map<String, VoucherAmounts> =
                if (table.kinds.contains(TableKind.VOUCHER_ITEM)) {
                    aggregateVoucherAmounts(table.dataRows, table.fieldIndex)
                } else emptyMap()

            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val voucherNo = value(row, table, "voucherNo")
                    if (voucherNo.isBlank()) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            "",
                            "voucher number is empty"
                        ); continue
                    }
                    val badAmountField = invalidAmountField(
                        table, row, "netAmount", "cgst", "sgst", "igst", "taxAmount",
                        "taxableAmount", "roundOff", "paidAmount", "dueAmount", "qty", "rate"
                    )
                    if (badAmountField != null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            "amount in $badAmountField is not a number"
                        ); continue
                    }
                    val dateRaw = value(row, table, "date")
                    val parsedDate = TransferParsing.parseDateMillisOrNull(dateRaw)
                    if (parsedDate == null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            if (dateRaw.isBlank()) "date is empty" else "date '$dateRaw' is not recognised"
                        ); continue
                    }
                    val type = TransferParsing.normalizeVoucherType(value(row, table, "type"))
                        .ifBlank { "SALE" }
                    val key = voucherKey(voucherNo, type)
                    if (key in voucherKeys) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            "voucher number already exists"
                        ); continue
                    }

                    val partyName = value(row, table, "partyName")
                    val partyGstin =
                        value(row, table, "partyGstin").ifBlank { value(row, table, "gstin") }
                    val partyPhone =
                        value(row, table, "partyPhone").ifBlank { value(row, table, "phone") }
                    var party = findParty(partyName, partyGstin, partyPhone)
                    if (party == null && partyName.isNotBlank()) {
                        party = Party(
                            id = UUID.randomUUID().toString(),
                            name = partyName,
                            type = if (type.startsWith("PURCHASE")) "SUPPLIER" else "CUSTOMER",
                            phone = partyPhone,
                            email = value(row, table, "partyEmail"),
                            address = "",
                            city = "",
                            state = "",
                            stateCode = "",
                            gstin = partyGstin.ifBlank { null },
                            pan = null,
                            openingBalance = 0.0,
                            balanceType = "DR"
                        )
                        repo.insertParty(party, fyCode); registerParty(party); partiesCreated++
                    }

                    val partyStateCode = party?.let {
                        Utils.resolveIndianStateInfo(it.stateCode.ifBlank { it.state })?.second
                            ?: it.stateCode
                    }.orEmpty()
                    val rowInterstate = businessStateCode.isNotBlank() &&
                            partyStateCode.isNotBlank() &&
                            businessStateCode != partyStateCode
                    val aggregateKey = "${voucherNo.trim().lowercase(Locale.ENGLISH)}|$type"
                    val amounts = aggregates[aggregateKey] ?: amountsOfRow(
                        row,
                        table.fieldIndex,
                        rowInterstate
                    )
                    val net = amounts.net
                    val cgst = amounts.cgst
                    val sgst = amounts.sgst
                    val igst = amounts.igst
                    val taxable = amounts.taxable?.takeIf { it != 0.0 }
                        ?: (net - cgst - sgst - igst - amounts.roundOff)
                    val voucherId = UUID.randomUUID().toString()
                    val date = parsedDate
                    var paymentMode =
                        TransferParsing.normalizePaymentMode(value(row, table, "paymentMode"))
                    // A sale with no recorded mode is a credit sale, otherwise
                    // it debits the party without creating a receivable bill.
                    if (paymentMode.isBlank() && type == "SALE") paymentMode = "CREDIT"
                    // Receipt/payment rows almost always move cash or bank; a blank mode
                    // would otherwise be booked to Bank by the ledger rules.
                    if (paymentMode.isBlank() && type in setOf(
                            "RECEIPT",
                            "PAYMENT",
                            "EXPENSE",
                            "INCOME",
                            "PETTY_CASH"
                        )
                    ) paymentMode = "CASH"
                    val status = TransferParsing.normalizeStatus(value(row, table, "status"))
                    val referenceNo =
                        value(row, table, "referenceNo").ifBlank { value(row, table, "category") }
                    var voucher = Voucher(
                        id = voucherId, voucherNo = voucherNo, type = type, date = date,
                        partyId = party?.id,
                        narration = value(row, table, "narration"),
                        taxableAmount = taxable,
                        cgst = cgst, sgst = sgst, igst = igst,
                        roundOff = amounts.roundOff,
                        netAmount = net,
                        paymentMode = paymentMode,
                        chequeNo = null, chequeDate = null, bankName = null,
                        isIgst = igst > 0.0,
                        referenceNo = referenceNo,
                        status = status,
                        financialYearCode = fyCode
                    )
                    if (voucher.type in setOf(
                            "EXPENSE",
                            "INCOME"
                        ) && voucher.referenceNo.isBlank() && voucher.status == "POSTED"
                    ) {
                        voucher = voucher.copy(referenceNo = "General")
                    }

                    // If the same sheet also imports as VOUCHER_ITEM, let importVoucherItems create all items once.
                    val items = mutableListOf<VoucherItem>()
                    if (!table.kinds.contains(TableKind.VOUCHER_ITEM)) {
                        val productName =
                            value(row, table, "productName").ifBlank {
                                value(
                                    row,
                                    table,
                                    "itemName"
                                )
                            }
                        val qty = TransferParsing.parseAmount(value(row, table, "qty"))
                        val rate = TransferParsing.parseAmount(value(row, table, "rate"))
                        if (productName.isNotBlank() && qty != 0.0) {
                            val rowHsn = TransferParsing.normalizeHsn(value(row, table, "hsnCode"))
                            var product = productsByKey[productKey(productName, rowHsn)]
                                ?: productsByName[TransferParsing.normalizeName(productName)]
                            val rowGstRate =
                                value(row, table, "gstRate").takeIf { it.isNotBlank() }
                                    ?.let { TransferParsing.parseAmountOrNull(it) }
                            if (product == null) {
                                product = Product(
                                    id = UUID.randomUUID().toString(),
                                    name = productName,
                                    hsnCode = rowHsn,
                                    unit = value(row, table, "productUnit").ifBlank { "PCS" },
                                    saleRate = rate,
                                    purchaseRate = 0.0,
                                    gstRate = rowGstRate ?: 0.0,
                                    openingStock = 0.0
                                )
                                repo.insertProduct(product, fyCode); registerProduct(product)
                            } else if (product.hsnCode.isBlank() && rowHsn.isNotBlank() ||
                                product.gstRate == 0.0 && (rowGstRate ?: 0.0) != 0.0
                            ) {
                                val merged = product.copy(
                                    hsnCode = product.hsnCode.ifBlank { rowHsn },
                                    gstRate = if (product.gstRate == 0.0) rowGstRate
                                        ?: 0.0 else product.gstRate
                                )
                                db.productDao()
                                    .insertProduct(merged); registerProduct(merged); product =
                                    merged
                            }
                            val lineTaxable = qty * rate
                            val gstRate = rowGstRate ?: product.gstRate
                            val gstAmt = lineTaxable * gstRate / 100.0
                            items += VoucherItem(
                                id = UUID.randomUUID().toString(),
                                voucherId = voucherId,
                                productId = product.id,
                                productName = product.name,
                                hsnCode = rowHsn.ifBlank { product.hsnCode },
                                qty = qty,
                                unit = value(row, table, "productUnit").ifBlank { product.unit },
                                rate = rate,
                                discount = TransferParsing.parseAmount(
                                    value(
                                        row,
                                        table,
                                        "discount"
                                    )
                                ),
                                discountType = "PERCENT",
                                taxableAmount = lineTaxable,
                                gstRate = gstRate,
                                cgstAmount = if (voucher.isIgst) 0.0 else gstAmt / 2,
                                sgstAmount = if (voucher.isIgst) 0.0 else gstAmt / 2,
                                igstAmount = if (voucher.isIgst) gstAmt else 0.0,
                                totalAmount = lineTaxable + gstAmt,
                                financialYearCode = fyCode
                            )
                        }
                    }

                    val isAdvanceFlag =
                        value(row, table, "isAdvance").equals("YES", ignoreCase = true) ||
                                value(row, table, "isAdvance").equals("TRUE", ignoreCase = true) ||
                                value(row, table, "isAdvance") == "1"
                    val extras = VoucherSaveExtras(
                        partialAmountPaid = if (paymentMode == "PART PAYMENT") amounts.paid else 0.0,
                        partialPaymentSubmode = if (paymentMode == "PART PAYMENT") "CASH" else "",
                        creditDueDate = value(row, table, "dueDate"),
                        remainingCreditAmount = if (paymentMode == "PART PAYMENT") amounts.due else 0.0,
                        isAdvance = isAdvanceFlag,
                        referenceNo = voucher.referenceNo
                    )
                    // Same posting path as a voucher typed in the app: ledger entries,
                    // bills receivable, cash/bank rows, stock and party totals all follow.
                    repo.saveAndPostVoucher(voucher, items, party?.name, extras)
                    importedVoucherIds += voucherId
                    importedVoucherDates += date
                    registerVoucher(voucher)
                    items.forEach {
                        itemKeys += itemKey(
                            voucherId,
                            it.productName,
                            it.qty,
                            it.rate
                        )
                    }
                    importedValue += net
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++
                    problem(
                        table,
                        rowIndex,
                        value(row, table, "voucherNo"),
                        e.message ?: e.javaClass.simpleName
                    )
                }
            }
            if (partiesCreated > 0) detailLines += "Created $partiesCreated party/parties named in vouchers"
            if (c.imported > 0) {
                detailLines += "Posted ${c.imported} voucher(s) worth ${
                    TransferParsing.money(
                        importedValue
                    )
                } to ledger, stock, bills and cash/bank"
            }
            return c
        }

        private suspend fun importVoucherItems(table: ParsedTable): Counters {
            val c = Counters()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val voucherNo = value(row, table, "voucherNo")
                    val rowType = TransferParsing.normalizeVoucherType(value(row, table, "type"))
                    val voucher = rowType.takeIf { it.isNotBlank() }
                        ?.let { vouchersByNoAndType[voucherKey(voucherNo, it)] }
                        ?: vouchersByNoOnly[voucherNo.trim().lowercase(Locale.ENGLISH)]
                    if (voucher == null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            "voucher not found in this financial year"
                        ); continue
                    }
                    // Flattened files may fill Item_Name while Product_Name stays blank.
                    val productName = value(row, table, "productName")
                        .ifBlank { value(row, table, "itemName") }
                    if (productName.isBlank()) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            "product name is empty"
                        ); continue
                    }
                    val badItemAmount = invalidAmountField(
                        table, row, "qty", "rate", "taxableAmount", "discount",
                        "gstRate", "cgstAmount", "sgstAmount", "igstAmount", "totalAmount"
                    )
                    if (badItemAmount != null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            "amount in $badItemAmount is not a number"
                        ); continue
                    }
                    val qty = TransferParsing.parseAmount(value(row, table, "qty"))
                    val rate = TransferParsing.parseAmount(value(row, table, "rate"))
                    val taxableRaw = TransferParsing.parseAmount(value(row, table, "taxableAmount"))
                    val taxable = if (taxableRaw != 0.0) taxableRaw else qty * rate
                    val key = itemKey(voucher.id, productName, qty, rate)
                    if (key in itemKeys) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo,
                            "item already exists on this voucher"
                        ); continue
                    }

                    val hsn = TransferParsing.normalizeHsn(value(row, table, "hsnCode"))
                    var product = productsByKey[productKey(productName, hsn)]
                        ?: productsByName[TransferParsing.normalizeName(productName)]
                    val rowGstRate = value(row, table, "gstRate").takeIf { it.isNotBlank() }
                        ?.let { TransferParsing.parseAmount(it) }
                    if (product == null) {
                        product = Product(
                            id = UUID.randomUUID().toString(), name = productName, hsnCode = hsn,
                            unit = value(row, table, "unit").ifBlank { "PCS" },
                            saleRate = rate, purchaseRate = 0.0,
                            gstRate = rowGstRate ?: 0.0,
                            openingStock = 0.0
                        )
                        repo.insertProduct(product, fyCode); registerProduct(product)
                    } else if (product.hsnCode.isBlank() && hsn.isNotBlank() ||
                        product.gstRate == 0.0 && (rowGstRate ?: 0.0) != 0.0
                    ) {
                        val merged = product.copy(
                            hsnCode = product.hsnCode.ifBlank { hsn },
                            gstRate = if (product.gstRate == 0.0) rowGstRate
                                ?: 0.0 else product.gstRate
                        )
                        db.productDao().insertProduct(merged); registerProduct(merged); product =
                            merged
                    }
                    val gstRate = rowGstRate ?: product.gstRate
                    // Files often give only GST % (no CGST/SGST split): derive it so
                    // the item total and PDF GST breakup are not understated.
                    val fileCgst = TransferParsing.parseAmount(value(row, table, "cgstAmount"))
                    val fileSgst = TransferParsing.parseAmount(value(row, table, "sgstAmount"))
                    val fileIgst = TransferParsing.parseAmount(value(row, table, "igstAmount"))
                    val derivedTax = taxable * gstRate / 100.0
                    val cgstAmt = when {
                        fileCgst != 0.0 || fileSgst != 0.0 || fileIgst != 0.0 -> fileCgst
                        voucher.isIgst -> 0.0
                        else -> derivedTax / 2
                    }
                    val sgstAmt = when {
                        fileCgst != 0.0 || fileSgst != 0.0 || fileIgst != 0.0 -> fileSgst
                        voucher.isIgst -> 0.0
                        else -> derivedTax / 2
                    }
                    val igstAmt = when {
                        fileCgst != 0.0 || fileSgst != 0.0 || fileIgst != 0.0 -> fileIgst
                        voucher.isIgst -> derivedTax
                        else -> 0.0
                    }
                    db.voucherItemDao().insertItems(
                        listOf(
                            VoucherItem(
                                id = UUID.randomUUID().toString(),
                                voucherId = voucher.id,
                                productId = product.id,
                                productName = product.name,
                                hsnCode = hsn.ifBlank { product.hsnCode },
                                qty = qty,
                                unit = value(row, table, "unit").ifBlank { product.unit },
                                rate = rate,
                                discount = TransferParsing.parseAmount(
                                    value(
                                        row,
                                        table,
                                        "discount"
                                    )
                                ),
                                discountType = value(
                                    row,
                                    table,
                                    "discountType"
                                ).ifBlank { "PERCENT" },
                                taxableAmount = taxable,
                                gstRate = gstRate,
                                cgstAmount = cgstAmt,
                                sgstAmount = sgstAmt,
                                igstAmount = igstAmt,
                                totalAmount = TransferParsing.parseAmount(
                                    value(
                                        row,
                                        table,
                                        "totalAmount"
                                    )
                                )
                                    .takeIf { it != 0.0 }
                                    ?: (taxable + cgstAmt + sgstAmt + igstAmt),
                                financialYearCode = fyCode
                            )))
                    itemKeys += key
                    importedItemProductIds += product.id
                    itemsImported = true
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++
                    problem(
                        table,
                        rowIndex,
                        value(row, table, "voucherNo"),
                        e.message ?: "could not save item"
                    )
                }
            }
            return c
        }

        private suspend fun importLedgerEntries(table: ParsedTable): Counters {
            val c = Counters()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val accountHead = value(row, table, "accountHead")
                    if (accountHead.isBlank()) {
                        c.skipped++; problem(table, rowIndex, "", "account head is empty"); continue
                    }
                    val badLedgerAmount =
                        invalidAmountField(table, row, "debit", "credit", "amount")
                    if (badLedgerAmount != null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            accountHead,
                            "amount in $badLedgerAmount is not a number"
                        ); continue
                    }
                    val ledgerDateRaw = value(row, table, "date")
                    val parsedLedgerDate = TransferParsing.parseDateMillisOrNull(ledgerDateRaw)
                    if (parsedLedgerDate == null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            accountHead,
                            if (ledgerDateRaw.isBlank()) "date is empty" else "date '$ledgerDateRaw' is not recognised"
                        ); continue
                    }
                    val date = parsedLedgerDate
                    var debit = TransferParsing.parseAmount(value(row, table, "debit"))
                    var credit = TransferParsing.parseAmount(value(row, table, "credit"))
                    if (debit == 0.0 && credit == 0.0) {
                        // Single-amount ledgers: side comes from Entry_Type (Debit/Credit...).
                        val amount = TransferParsing.parseAmount(value(row, table, "amount"))
                        val entryType = value(row, table, "entryType").uppercase(Locale.ENGLISH)
                        when {
                            amount == 0.0 -> {
                                c.skipped++; problem(
                                    table,
                                    rowIndex,
                                    accountHead,
                                    "no debit, credit or amount"
                                ); continue
                            }

                            entryType.contains("DEBIT") || entryType.startsWith("DR") -> debit =
                                amount

                            entryType.contains("CREDIT") || entryType.startsWith("CR") -> credit =
                                amount

                            else -> {
                                // memo/stock rows are not ledger postings
                                c.skipped++; problem(
                                    table,
                                    rowIndex,
                                    accountHead,
                                    "amount has no Debit/Credit entry type"
                                ); continue
                            }
                        }
                    }
                    val voucherRef = value(row, table, "voucherNo")
                    // A voucher row already posted these entries; importing the matching
                    // ledger sheet again would double every receivable/payable.
                    if (alreadyPostedByVoucher(voucherRef, accountHead, date, debit, credit)) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            accountHead,
                            "already posted by voucher ${voucherRef.ifBlank { "?" }}"
                        ); continue
                    }
                    val key = ledgerKey(accountHead, date, debit, credit, voucherRef)
                    if (key in ledgerKeys) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            accountHead,
                            "duplicate ledger row"
                        ); continue
                    }
                    pendingLedgerEntries += LedgerEntry(
                        id = UUID.randomUUID().toString(),
                        accountHead = accountHead,
                        partyId = partiesByName[TransferParsing.normalizeName(accountHead)]?.id,
                        voucherId = voucherIdByNoOnly[voucherRef.trim().lowercase(Locale.ENGLISH)]
                            ?: voucherRef,
                        date = date, debit = debit, credit = credit,
                        narration = value(row, table, "narration"),
                        financialYearCode = fyCode
                    )
                    ledgerKeys += key
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++
                    problem(
                        table,
                        rowIndex,
                        value(row, table, "accountHead"),
                        e.message ?: "could not save ledger row"
                    )
                }
            }
            return c
        }

        private fun localDayKey(millis: Long): String =
            LocalDate.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).toString()

        private suspend fun importExpenses(table: ParsedTable): Counters {
            val c = Counters()
            val existingKeys = db.expenseDao().getExpensesSync(fyCode)
                .map {
                    "${localDayKey(it.date)}|${TransferParsing.normalizeName(it.category)}|" +
                            "${TransferParsing.money(it.amount)}|${TransferParsing.normalizeName(it.voucherNo)}"
                }
                .toMutableSet()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val category = value(row, table, "category").ifBlank { "General Expense" }
                    val amount = TransferParsing.parseAmountOrNull(value(row, table, "amount"))
                    if (amount == null || amount <= 0.0) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            category,
                            "invalid or empty amount"
                        ); continue
                    }
                    val dateRaw = value(row, table, "date")
                    val date = TransferParsing.parseDateMillisOrNull(dateRaw)
                    if (date == null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            category,
                            "date '$dateRaw' is not recognised"
                        ); continue
                    }
                    val voucherNo = value(row, table, "voucherNo")
                    val key = "${localDayKey(date)}|${TransferParsing.normalizeName(category)}|" +
                            "${TransferParsing.money(amount)}|${
                                TransferParsing.normalizeName(
                                    voucherNo
                                )
                            }"
                    if (!existingKeys.add(key)) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            category,
                            "duplicate expense row"
                        ); continue
                    }
                    db.expenseDao().insertExpense(
                        Expense(
                            id = UUID.randomUUID().toString(),
                            date = date,
                            category = category,
                            description = value(row, table, "description"),
                            amount = amount,
                            paymentMode = TransferParsing.normalizePaymentMode(
                                value(
                                    row,
                                    table,
                                    "paymentMode"
                                )
                            ).ifBlank { "CASH" },
                            referenceNo = value(row, table, "referenceNo"),
                            voucherNo = voucherNo,
                            fyLabel = fyCode
                        )
                    )
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++; problem(
                        table,
                        rowIndex,
                        value(row, table, "category"),
                        e.message ?: "could not save expense"
                    )
                }
            }
            return c
        }

        private suspend fun importIncomes(table: ParsedTable): Counters {
            val c = Counters()
            val existingKeys = db.incomeDao().getIncomesSync(fyCode)
                .map {
                    "${localDayKey(it.date)}|${TransferParsing.normalizeName(it.category)}|" +
                            "${TransferParsing.money(it.amount)}|${TransferParsing.normalizeName(it.voucherNo)}"
                }
                .toMutableSet()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val category = value(row, table, "category").ifBlank { "General Income" }
                    val amount = TransferParsing.parseAmountOrNull(value(row, table, "amount"))
                    if (amount == null || amount <= 0.0) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            category,
                            "invalid or empty amount"
                        ); continue
                    }
                    val dateRaw = value(row, table, "date")
                    val date = TransferParsing.parseDateMillisOrNull(dateRaw)
                    if (date == null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            category,
                            "date '$dateRaw' is not recognised"
                        ); continue
                    }
                    val voucherNo = value(row, table, "voucherNo")
                    val key = "${localDayKey(date)}|${TransferParsing.normalizeName(category)}|" +
                            "${TransferParsing.money(amount)}|${
                                TransferParsing.normalizeName(
                                    voucherNo
                                )
                            }"
                    if (!existingKeys.add(key)) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            category,
                            "duplicate income row"
                        ); continue
                    }
                    db.incomeDao().insertIncome(
                        Income(
                            id = UUID.randomUUID().toString(),
                            date = date,
                            category = category,
                            description = value(row, table, "description"),
                            amount = amount,
                            paymentMode = TransferParsing.normalizePaymentMode(
                                value(
                                    row,
                                    table,
                                    "paymentMode"
                                )
                            ).ifBlank { "CASH" },
                            referenceNo = value(row, table, "referenceNo"),
                            voucherNo = voucherNo,
                            fyLabel = fyCode
                        )
                    )
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++; problem(
                        table,
                        rowIndex,
                        value(row, table, "category"),
                        e.message ?: "could not save income"
                    )
                }
            }
            return c
        }

        private suspend fun importBankCash(table: ParsedTable): Counters {
            val c = Counters()
            val partyNameById = db.partyDao().getAllPartiesSync().associate { it.id to it.name }
            val existingKeys = db.bankCashDao().getAllTransactionsForYearSync(fyCode)
                .map {
                    val resolvedParty = it.partyName ?: partyNameById[it.partyId].orEmpty()
                    "${it.date}|${it.type}|${it.mode}|${it.amount}|${
                        TransferParsing.normalizeName(
                            resolvedParty
                        )
                    }"
                }
                .toMutableSet()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val amount = TransferParsing.parseAmountOrNull(value(row, table, "amount"))
                    if (amount == null || amount <= 0.0) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            "",
                            "invalid or empty amount"
                        ); continue
                    }
                    val dateRaw = value(row, table, "date")
                    val date = TransferParsing.parseDateMillisOrNull(dateRaw)
                    if (date == null) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            "",
                            "date '$dateRaw' is not recognised"
                        ); continue
                    }
                    val typeRaw = value(row, table, "type").uppercase(Locale.ENGLISH)
                    val type =
                        if (typeRaw.contains("PAY") || typeRaw.contains("OUT") || typeRaw.contains("DEBIT")) "PAYMENT" else "RECEIPT"
                    val mode = TransferParsing.normalizePaymentMode(value(row, table, "mode"))
                        .ifBlank { "CASH" }
                    val partyName = value(row, table, "partyName")
                    val key =
                        "$date|$type|$mode|$amount|${TransferParsing.normalizeName(partyName)}"
                    if (!existingKeys.add(key)) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            partyName,
                            "duplicate bank/cash transaction"
                        ); continue
                    }
                    val party = partiesByName[TransferParsing.normalizeName(partyName)]
                    db.bankCashDao().insertTransaction(
                        BankCashTransaction(
                            id = UUID.randomUUID().toString(),
                            type = type,
                            mode = mode,
                            amount = amount,
                            date = date,
                            partyId = party?.id,
                            partyName = partyName.ifBlank { null },
                            narration = value(row, table, "narration"),
                            chequeNo = value(row, table, "chequeNo").ifBlank { null },
                            chequeDate = null,
                            bankName = value(row, table, "bankName").ifBlank { null },
                            financialYearCode = fyCode
                        )
                    )
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++; problem(
                        table,
                        rowIndex,
                        value(row, table, "partyName"),
                        e.message ?: "could not save bank/cash row"
                    )
                }
            }
            return c
        }

        private suspend fun importBillsReceivable(table: ParsedTable): Counters {
            val c = Counters()
            val partyNameById = db.partyDao().getAllPartiesSync().associate { it.id to it.name }
            val existingKeys = db.billReceivableDao().getAllBillsSync(fyCode)
                .map {
                    val resolvedParty = it.partyName ?: partyNameById[it.partyId].orEmpty()
                    "${TransferParsing.normalizeName(it.voucherNo.orEmpty())}|${
                        TransferParsing.normalizeName(
                            resolvedParty
                        )
                    }|${it.originalAmount}"
                }
                .toMutableSet()
            for ((rowIndex, row) in table.dataRows.withIndex()) {
                tick(table.kind.label)
                try {
                    val voucherNo = value(row, table, "voucherNo")
                    val partyName = value(row, table, "partyName")
                    val originalAmount =
                        TransferParsing.parseAmountOrNull(value(row, table, "originalAmount"))
                    if (originalAmount == null || originalAmount <= 0.0) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo.ifBlank { partyName },
                            "invalid original amount"
                        ); continue
                    }
                    val billDate =
                        TransferParsing.parseDateMillisOrNull(value(row, table, "billDate"))
                            ?: System.currentTimeMillis()
                    val dueDate =
                        TransferParsing.parseDateMillisOrNull(value(row, table, "dueDate"))
                    val paidAmount = TransferParsing.parseAmount(value(row, table, "paidAmount"))
                    val outstandingRaw = value(row, table, "outstandingAmount")
                    val outstandingAmount = if (outstandingRaw.isBlank()) {
                        (originalAmount - paidAmount).coerceAtLeast(0.0)
                    } else {
                        TransferParsing.parseAmountOrNull(outstandingRaw)
                            ?: (originalAmount - paidAmount).coerceAtLeast(0.0)
                    }
                    val key = "${TransferParsing.normalizeName(voucherNo)}|${
                        TransferParsing.normalizeName(partyName)
                    }|$originalAmount"
                    if (!existingKeys.add(key)) {
                        c.skipped++; problem(
                            table,
                            rowIndex,
                            voucherNo.ifBlank { partyName },
                            "duplicate bill receivable"
                        ); continue
                    }
                    val voucherId = voucherIdByNoOnly[voucherNo.trim().lowercase(Locale.ENGLISH)]
                        ?: UUID.randomUUID().toString()
                    val partyId = partiesByName[TransferParsing.normalizeName(partyName)]?.id ?: ""
                    val status = value(row, table, "status").uppercase(Locale.ENGLISH).ifBlank {
                        when {
                            outstandingAmount <= 0.005 -> "PAID"
                            paidAmount > 0.0 -> "PARTIAL"
                            else -> "UNPAID"
                        }
                    }
                    db.billReceivableDao().insertBill(
                        BillReceivable(
                            id = UUID.randomUUID().toString(),
                            voucherId = voucherId,
                            voucherNo = voucherNo.ifBlank { null },
                            partyId = partyId,
                            partyName = partyName.ifBlank { null },
                            billDate = billDate,
                            dueDate = dueDate,
                            originalAmount = originalAmount,
                            paidAmount = paidAmount,
                            outstandingAmount = outstandingAmount,
                            status = status,
                            financialYearCode = fyCode
                        )
                    )
                    c.imported++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    c.skipped++; problem(
                        table,
                        rowIndex,
                        value(row, table, "voucherNo"),
                        e.message ?: "could not save bill receivable"
                    )
                }
            }
            return c
        }

        private suspend fun alreadyPostedByVoucher(
            voucherRef: String,
            accountHead: String,
            date: Long,
            debit: Double,
            credit: Double
        ): Boolean {
            if (voucherRef.isBlank()) return false
            val voucherId =
                voucherIdByNoOnly[voucherRef.trim().lowercase(Locale.ENGLISH)] ?: voucherRef
            val posted = ledgerEntriesByVoucherId[voucherId]
                ?: db.ledgerDao().getLedgerEntriesByVoucherId(voucherId)
                    .also { ledgerEntriesByVoucherId[voucherId] = it }
            // If this run posted the voucher, its ledger is already generated in
            // full; re-importing the matching ledger sheet would double it.
            if (voucherId in importedVoucherIds && posted.isNotEmpty()) return true
            val account = TransferParsing.normalizeName(accountHead)
            return posted.any {
                TransferParsing.normalizeName(it.accountHead) == account &&
                        sameDay(it.date, date) &&
                        kotlin.math.abs(it.debit - debit) < 0.01 &&
                        kotlin.math.abs(it.credit - credit) < 0.01
            }
        }

        private fun sameDay(a: Long, b: Long): Boolean =
            LocalDate.ofInstant(Instant.ofEpochMilli(a), ZoneId.systemDefault()) ==
                    LocalDate.ofInstant(Instant.ofEpochMilli(b), ZoneId.systemDefault())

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

        private fun voucherKey(no: String, type: String) =
            "${no.trim().lowercase(Locale.ENGLISH)}|${type.trim().uppercase(Locale.ENGLISH)}"

        private fun ledgerKey(
            account: String,
            date: Long,
            debit: Double,
            credit: Double,
            voucherRef: String
        ) =
            "${TransferParsing.normalizeName(account)}|$date|$debit|$credit|${voucherRef.trim()}"

        /** Export-only analytics sheets are named "Report ..." and never imported. */
        private fun isReportSheet(name: String): Boolean =
            TransferParsing.normalizeHeader(name).startsWith("report")
    }

    // ---------- Table detection (synonyms) ----------

    enum class TableKind(val label: String, val importOrder: Int) {
        PARTY("Parties", 0), PRODUCT("Products", 1), LEDGER_ACCOUNT("Ledger accounts", 2),
        VOUCHER("Vouchers", 3), VOUCHER_ITEM("Voucher items", 4),
        LEDGER_ENTRY("Ledger entries", 5), EXPENSE("Expenses", 6), INCOME("Incomes", 7),
        BANK_CASH("Bank & Cash", 8), BILL_RECEIVABLE("Bills receivable", 9),
        UNKNOWN("Unknown", 10)
    }

    internal data class ParsedTable(
        val sheetName: String, val kind: TableKind,
        val fieldIndex: Map<String, Int>, val dataRows: List<List<String>>,
        val kinds: List<TableKind> = listOf(kind),
        val indexesByKind: Map<TableKind, Map<String, Int>> = mapOf(kind to fieldIndex)
    )

    private val aliases: Map<TableKind, Map<String, List<String>>> = mapOf(
        TableKind.VOUCHER to mapOf(
            "voucherNo" to listOf(
                "voucherno",
                "invoiceno",
                "invoicenumber",
                "invoice",
                "billno",
                "billnumber",
                "documentno",
                "docno",
                "refno",
                "referenceno",
                "voucherid",
                "number",
                "no",
                "vchno",
                "vchnumber",
                "voucher",
                "txnno",
                "transactionno",
                "transactionid"
            ),
            "type" to listOf(
                "type",
                "vouchertype",
                "transactiontype",
                "category",
                "doctype",
                "documenttype",
                "kind",
                "vchtype"
            ),
            "date" to listOf(
                "date",
                "voucherdate",
                "invoicedate",
                "billdate",
                "transactiondate",
                "vchdate",
                "txndate"
            ),
            "partyName" to listOf(
                "partyname",
                "party",
                "customer",
                "supplier",
                "customername",
                "suppliername",
                "accountname",
                "ledgername",
                "buyer",
                "seller",
                "nameofparty",
                "partyledgername",
                "clientname",
                "client",
                "billedto",
                "billedparty"
            ),
            "partyPhone" to listOf(
                "partyphone", "phone", "phoneno", "phonenumber", "mobile", "mobileno",
                "mobilenumber", "contactno", "contactnumber", "whatsappnumber"
            ),
            "partyGstin" to listOf("partygstin", "gstin", "gstno", "gstnumber", "gstinuin", "gst"),
            "partyEmail" to listOf("partyemail", "email", "emailid"),
            "hsnCode" to listOf("hsncode", "hsn", "sac", "hsnsac", "hsnsaccode", "hscode"),
            "gstRate" to listOf("gstrate", "gstpercent", "gstpct", "taxrate", "taxratepct", "gst"),
            "discount" to listOf("discount", "discountamount", "disc"),
            "netAmount" to listOf(
                "netamount",
                "amount",
                "total",
                "totalamount",
                "grandtotal",
                "nettotal",
                "billamount",
                "invoiceamount",
                "invoicevalue",
                "amountpayable",
                "totalpayable",
                "billedamount",
                "value"
            ),
            "paymentMode" to listOf("paymentmode", "mode", "paymode", "paymenttype"),
            "status" to listOf("status", "paymentstatus", "transactionstatus"),
            "narration" to listOf(
                "narration",
                "notes",
                "note",
                "remark",
                "remarks",
                "referencenotes",
                "description"
            ),
            "taxableAmount" to listOf(
                "taxableamount",
                "taxablevalue",
                "assessablevalue",
                "taxable",
                "subtotal"
            ),
            "paidAmount" to listOf(
                "paidamount", "paid", "amountreceived", "amountpaid", "received",
                "paymentreceived"
            ),
            "dueAmount" to listOf(
                "dueamount", "due", "outstandingamount", "outstanding", "balancedue",
                "balanceamount", "outstandingbalance"
            ),
            "taxAmount" to listOf("taxamount", "tax", "gstamount", "totaltax"),
            "cgst" to listOf("cgst", "cgstamount"),
            "sgst" to listOf("sgst", "sgstamount"),
            "igst" to listOf("igst", "igstamount"),
            "productName" to listOf("productname", "product", "itemname", "item"),
            "itemName" to listOf("itemname", "item"),
            "qty" to listOf("qty", "quantity", "qtynos", "quantitynos"),
            "rate" to listOf("rate", "unitprice", "unitpriceinr", "priceperunit"),
            "productUnit" to listOf("productunit"),
            "roundOff" to listOf("roundoff", "rounding", "roundoffamount"),
            "referenceNo" to listOf(
                "referenceno",
                "reference",
                "refno",
                "billno",
                "invoiceno",
                "category"
            ),
            "dueDate" to listOf("duedate", "creditduedate", "paymentduedate"),
            "isAdvance" to listOf("isadvance", "advance")
        ),
        TableKind.VOUCHER_ITEM to mapOf(
            "voucherNo" to listOf(
                "voucherno",
                "invoiceno",
                "invoicenumber",
                "invoice",
                "billno",
                "billnumber",
                "documentno",
                "refno",
                "voucherid",
                "transactionid"
            ),
            "productName" to listOf(
                "productname",
                "product",
                "itemname",
                "item",
                "particulars",
                "description"
            ),
            "itemName" to listOf("itemname", "item"),
            "hsnCode" to listOf("hsncode", "hsn", "sac", "hsnsac", "hsnsaccode", "hscode"),
            "unit" to listOf("unit", "uom", "productunit"),
            "qty" to listOf("qty", "quantity", "qnty", "qtynos", "quantitynos"),
            "rate" to listOf(
                "rate",
                "unitprice",
                "price",
                "saleprice",
                "unitpriceinr",
                "priceperunit"
            ),
            "discount" to listOf("discount", "discountamount", "disc"),
            "discountType" to listOf("discounttype", "disctype"),
            "gstRate" to listOf("gstrate", "gst", "taxrate", "gstpercent", "gstpct", "taxratepct"),
            "taxableAmount" to listOf("taxableamount", "taxablevalue", "taxable", "amount"),
            "cgstAmount" to listOf("cgstamount", "cgst"),
            "sgstAmount" to listOf("sgstamount", "sgst"),
            "igstAmount" to listOf("igstamount", "igst"),
            "totalAmount" to listOf("totalamount", "total", "linetotal", "amountwithtax")
        ),
        TableKind.PARTY to mapOf(
            "name" to listOf(
                "name",
                "partyname",
                "customername",
                "suppliername",
                "ledgername",
                "accountname",
                "contactname",
                "party",
                "firmname",
                "clientname",
                "client"
            ),
            "type" to listOf("type", "partytype", "category"),
            "phone" to listOf(
                "phone",
                "phoneno",
                "phonenumber",
                "mobile",
                "mobileno",
                "mobilenumber",
                "contactno",
                "contactnumber",
                "telephone",
                "whatsappnumber"
            ),
            "email" to listOf("email", "emailid", "mail"),
            "gstin" to listOf("gstin", "gstno", "gstnumber", "gst", "gstinuin"),
            "pan" to listOf("pan", "panno"),
            "openingBalance" to listOf(
                "openingbalance",
                "opbal",
                "openingbal",
                "balance",
                "opbalance",
                "opening"
            ),
            "balanceType" to listOf("balancetype", "dr-cr", "drcr", "type"),
            "address" to listOf("address", "addr"),
            "city" to listOf("city", "town", "citystate"),
            "state" to listOf("state"),
            "stateCode" to listOf("statecode", "gststatecode"),
            "pin" to listOf("pin", "pincode", "postalcode")
        ),
        TableKind.PRODUCT to mapOf(
            "name" to listOf(
                "name",
                "productname",
                "itemname",
                "item",
                "product",
                "stockitem",
                "particulars",
                "itemdescription"
            ),
            "hsnCode" to listOf("hsncode", "hsn", "sac", "hsnsac", "hsnsaccode", "hscode"),
            "unit" to listOf("unit", "uom", "units", "stockunit"),
            "saleRate" to listOf("salerate", "saleprice", "sellingprice", "price", "rate", "mrp"),
            "purchaseRate" to listOf(
                "purchaserate",
                "purchaseprice",
                "buyingprice",
                "costprice",
                "costrate"
            ),
            "gstRate" to listOf(
                "gstrate",
                "gst",
                "taxrate",
                "gstpercent",
                "gstpercentage",
                "taxgstpct",
                "gstpct",
                "taxgst"
            ),
            "openingStock" to listOf(
                "openingstock",
                "stock",
                "openingqty",
                "stockbalance",
                "balanceqty",
                "currentstock"
            ),
            "currentStock" to listOf("currentstock"),
            "barcode" to listOf("barcode", "barcodevalue", "barcodeno", "sku")
        ),
        TableKind.LEDGER_ACCOUNT to mapOf(
            "name" to listOf(
                "name",
                "accountname",
                "ledgername",
                "ledger",
                "account",
                "head",
                "accounthead"
            ),
            "groupName" to listOf("groupname", "group", "category", "accountgroup", "parentgroup"),
            "openingBalance" to listOf(
                "openingbalance",
                "opbal",
                "openingbal",
                "balance",
                "opbalance"
            ),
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
            "accountHead" to listOf(
                "accounthead",
                "account",
                "accountname",
                "ledger",
                "ledgername",
                "head",
                "partyname",
                "party",
                "name",
                "customername",
                "suppliername",
                "clientname"
            ),
            "date" to listOf("date", "transactiondate", "entrydate", "vchdate"),
            "debit" to listOf(
                "debit", "debitamount", "dr", "dramount", "debitamt", "yougave",
                "youllget", "youwillget", "willget"
            ),
            "credit" to listOf(
                "credit", "creditamount", "cr", "cramount", "creditamt", "yougot",
                "youllgive", "youwillgive", "willgive"
            ),
            "narration" to listOf(
                "narration",
                "description",
                "remark",
                "remarks",
                "notes",
                "particulars",
                "referencenotes"
            ),
            "amount" to listOf("amount", "transactionamount"),
            "entryType" to listOf("entrytype", "drcr", "type", "entry"),
            "voucherNo" to listOf(
                "voucherno",
                "invoiceno",
                "refno",
                "referenceno",
                "reference",
                "voucherid",
                "vchno",
                "voucher"
            )
        ),
        TableKind.EXPENSE to mapOf(
            "date" to listOf("date", "expensedate", "txndate", "billdate"),
            "category" to listOf(
                "category",
                "expensecategory",
                "head",
                "accounthead",
                "type",
                "name"
            ),
            "description" to listOf(
                "description",
                "narration",
                "details",
                "remarks",
                "notes",
                "particulars"
            ),
            "amount" to listOf("amount", "expenseamount", "total", "totalamount", "value"),
            "paymentMode" to listOf("paymentmode", "mode", "paidvia", "method"),
            "referenceNo" to listOf("referenceno", "refno", "reference", "chequeno"),
            "voucherNo" to listOf("voucherno", "billno", "invoiceno", "docno")
        ),
        TableKind.INCOME to mapOf(
            "date" to listOf("date", "incomedate", "txndate", "receiptdate"),
            "category" to listOf(
                "category",
                "incomecategory",
                "source",
                "head",
                "accounthead",
                "type",
                "name"
            ),
            "description" to listOf(
                "description",
                "narration",
                "details",
                "remarks",
                "notes",
                "particulars"
            ),
            "amount" to listOf("amount", "incomeamount", "total", "totalamount", "value"),
            "paymentMode" to listOf("paymentmode", "mode", "receivedvia", "method"),
            "referenceNo" to listOf("referenceno", "refno", "reference", "chequeno"),
            "voucherNo" to listOf("voucherno", "receiptno", "invoiceno", "docno")
        ),
        TableKind.BANK_CASH to mapOf(
            "type" to listOf("type", "txntype", "transactiontype", "direction"),
            "mode" to listOf("mode", "paymentmode", "account", "channel", "method"),
            "amount" to listOf("amount", "txnamount", "total", "value"),
            "date" to listOf("date", "txndate", "transactiondate", "valuedate"),
            "partyName" to listOf(
                "partyname",
                "party",
                "name",
                "customer",
                "supplier",
                "payee",
                "payer"
            ),
            "narration" to listOf("narration", "description", "remarks", "notes", "particulars"),
            "chequeNo" to listOf("chequeno", "checkno", "chqno", "utr", "refno"),
            "bankName" to listOf("bankname", "bank")
        ),
        TableKind.BILL_RECEIVABLE to mapOf(
            "voucherNo" to listOf("voucherno", "invoiceno", "billno", "refno"),
            "partyName" to listOf("partyname", "party", "customer", "customername", "name"),
            "billDate" to listOf("billdate", "invoicedate", "date"),
            "dueDate" to listOf("duedate", "paymentduedate"),
            "originalAmount" to listOf(
                "originalamount",
                "billamount",
                "invoiceamount",
                "totalamount",
                "amount"
            ),
            "paidAmount" to listOf("paidamount", "receivedamount", "paid"),
            "outstandingAmount" to listOf(
                "outstandingamount",
                "balance",
                "dueamount",
                "pendingamount"
            ),
            "status" to listOf("status", "paymentstatus", "billstatus")
        )
    )

    internal fun parseTable(sheetName: String, rows: List<List<String>>): ParsedTable {
        if (rows.isEmpty()) return ParsedTable(
            sheetName,
            TableKind.UNKNOWN,
            emptyMap(),
            emptyList()
        )
        // Header may sit below title rows in accountant files: scan the first 5 rows.
        var headerIndex = -1
        var bestScore = 0
        val allAliases = aliases.values.flatMap { it.values.flatten() }.toSet()
        for (i in 0 until minOf(10, rows.size)) {
            val score = rows[i].count { TransferParsing.normalizeHeader(it) in allAliases }
            if (score > bestScore) {
                bestScore = score; headerIndex = i
            }
        }
        if (headerIndex < 0 || bestScore < 2) {
            return ParsedTable(
                sheetName,
                TableKind.UNKNOWN,
                emptyMap(),
                rows.filter { r -> r.any { it.isNotBlank() } })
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
                TableKind.VOUCHER -> if (listOf(
                        "voucher",
                        "invoice",
                        "bill",
                        "sale",
                        "purchase"
                    ).any { n.contains(it) }
                ) 2 else 0

                TableKind.PARTY -> if (listOf(
                        "party",
                        "parties",
                        "customer",
                        "supplier",
                        "debtor",
                        "creditor"
                    ).any { n.contains(it) }
                ) 2 else 0

                TableKind.PRODUCT -> if (listOf(
                        "product",
                        "item",
                        "stock",
                        "inventory"
                    ).any { n.contains(it) }
                ) 2 else 0

                TableKind.LEDGER_ACCOUNT -> if (n.contains("ledgeraccount") || n.contains("chartofaccount")) 3 else if (n.contains(
                        "account"
                    )
                ) 1 else 0

                TableKind.LEDGER_ENTRY -> if (n.contains("ledger") && !n.contains("ledgeraccount")) 2 else if (n.contains(
                        "journal"
                    )
                ) 2 else 0

                TableKind.EXPENSE -> if (n.contains("expense")) 4 else 0
                TableKind.INCOME -> if (n.contains("income")) 4 else 0
                TableKind.BANK_CASH -> if (n.contains("bank") || n.contains("cash")) 4 else 0
                TableKind.BILL_RECEIVABLE -> if (n.contains("bill") && n.contains("receiv")) 4 else if (n.contains(
                        "receivable"
                    )
                ) 2 else 0

                else -> 0
            }
        }

        val priority = listOf(
            TableKind.VOUCHER_ITEM,
            TableKind.VOUCHER,
            TableKind.EXPENSE,
            TableKind.INCOME,
            TableKind.BANK_CASH,
            TableKind.BILL_RECEIVABLE,
            TableKind.LEDGER_ENTRY,
            TableKind.LEDGER_ACCOUNT,
            TableKind.PARTY,
            TableKind.PRODUCT
        )
        val allIndexes = priority.associateWith { fieldIndexes(it) }
        var bestKind = TableKind.UNKNOWN
        var bestIndexes: Map<String, Int> = emptyMap()
        var bestScore2 = -1
        for (kind in priority) {
            val indexes = allIndexes.getValue(kind)
            val valid = when (kind) {
                TableKind.VOUCHER -> indexes.containsKey("voucherNo") && indexes.size >= 2
                TableKind.VOUCHER_ITEM -> indexes.containsKey("voucherNo") &&
                        indexes.containsKey("productName") && indexes.containsKey("qty") &&
                        !(allIndexes.getValue(TableKind.VOUCHER).containsKey("netAmount") &&
                                allIndexes.getValue(TableKind.VOUCHER).containsKey("partyName"))

                TableKind.LEDGER_ENTRY -> indexes.containsKey("accountHead") && (indexes.containsKey(
                    "debit"
                ) || indexes.containsKey("credit") || indexes.containsKey("amount")) && indexes.size >= 3

                TableKind.EXPENSE, TableKind.INCOME ->
                    indexes.containsKey("amount") && indexes.containsKey("category") && sheetBonus(
                        kind
                    ) > 0

                TableKind.BANK_CASH ->
                    indexes.containsKey("amount") && indexes.containsKey("mode") &&
                            (sheetBonus(kind) > 0 || !allIndexes.getValue(TableKind.VOUCHER)
                                .containsKey("voucherNo"))

                TableKind.BILL_RECEIVABLE ->
                    indexes.containsKey("originalAmount") &&
                            (indexes.containsKey("voucherNo") || indexes.containsKey("partyName"))

                else -> indexes.containsKey("name") && indexes.size >= 2
            }
            if (!valid) continue
            // Entry_Type + Amount is a ledger sheet signature: a transactions
            // ledger must not win as VOUCHER and spawn duplicate vouchers.
            val ledgerBonus = if (kind == TableKind.LEDGER_ENTRY &&
                indexes.containsKey("entryType")
            ) 3 else 0
            val score = indexes.size + sheetBonus(kind) + ledgerBonus
            if (score > bestScore2) {
                bestScore2 = score; bestKind = kind; bestIndexes = indexes
            }
        }
        if (bestKind == TableKind.UNKNOWN) {
            return ParsedTable(sheetName, bestKind, bestIndexes, dataRows, emptyList(), allIndexes)
        }
        // Flattened/joint files (e.g. one CSV joining transactions+party+product):
        // also import the other kinds whose identifying fields are present.
        fun has(kind: TableKind, vararg fields: String) =
            fields.any { allIndexes.getValue(kind).containsKey(it) }

        val secondary = mutableListOf<TableKind>()
        if (bestKind != TableKind.PARTY && allIndexes.getValue(TableKind.PARTY)
                .containsKey("name") &&
            has(TableKind.PARTY, "phone", "gstin", "email")
        ) secondary += TableKind.PARTY
        if (bestKind != TableKind.PRODUCT && bestKind != TableKind.VOUCHER_ITEM &&
            allIndexes.getValue(TableKind.PRODUCT).containsKey("name") &&
            has(TableKind.PRODUCT, "openingStock", "purchaseRate", "saleRate", "currentStock")
        ) secondary += TableKind.PRODUCT
        if (bestKind != TableKind.VOUCHER && bestKind != TableKind.VOUCHER_ITEM &&
            bestKind != TableKind.LEDGER_ENTRY &&
            allIndexes.getValue(TableKind.VOUCHER).containsKey("voucherNo") &&
            allIndexes.getValue(TableKind.VOUCHER).containsKey("netAmount")
        ) secondary += TableKind.VOUCHER
        if (bestKind != TableKind.VOUCHER_ITEM && allIndexes.getValue(TableKind.VOUCHER_ITEM)
                .containsKey("voucherNo") &&
            allIndexes.getValue(TableKind.VOUCHER_ITEM).containsKey("productName") &&
            allIndexes.getValue(TableKind.VOUCHER_ITEM).containsKey("qty") &&
            allIndexes.getValue(TableKind.VOUCHER).containsKey("netAmount")
        ) secondary += TableKind.VOUCHER_ITEM
        val ledgerIndexes = allIndexes.getValue(TableKind.LEDGER_ENTRY)
        if (bestKind != TableKind.LEDGER_ENTRY && ledgerIndexes.containsKey("accountHead") &&
            (ledgerIndexes.containsKey("debit") || ledgerIndexes.containsKey("credit") ||
                    (ledgerIndexes.containsKey("amount") &&
                            (bestKind != TableKind.VOUCHER || ledgerIndexes.containsKey("entryType"))))
        ) secondary += TableKind.LEDGER_ENTRY
        if (bestKind != TableKind.LEDGER_ACCOUNT && allIndexes.getValue(TableKind.LEDGER_ACCOUNT)
                .containsKey("name") &&
            allIndexes.getValue(TableKind.LEDGER_ACCOUNT).containsKey("groupName")
        ) secondary += TableKind.LEDGER_ACCOUNT
        val kinds = (listOf(bestKind) + secondary.sortedBy { it.importOrder }).distinct()
        return ParsedTable(sheetName, bestKind, bestIndexes, dataRows, kinds, allIndexes)
    }

    // ---------- CSV primitives ----------

    private fun escapeCsv(raw: String): String {
        val value = TransferParsing.csvSafe(raw)
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") ||
            escaped.contains("\r") || escaped.contains("\t")
        ) "\"$escaped\"" else escaped
    }

    private data class CsvParseResult(val rows: List<List<String>>, val warnings: List<String>)

    /** Reads a CSV file: text decoding (BOM/UTF-16/legacy fallback) + delimiter sniffing. */
    internal fun parseCsvText(content: String): List<List<String>> =
        parseCsvTextDetailed(content).rows

    private fun parseCsvTextDetailed(content: String): CsvParseResult =
        parseCsvDetailed(content, detectDelimiter(content))

    /**
     * Picks comma, semicolon, tab or pipe from the first ~5 non-blank lines, counting
     * only separators outside quotes. Excel exports from some locales use ';'.
     */
    internal fun detectDelimiter(content: String): Char {
        val sampleLines = content.lineSequence().filter { it.isNotBlank() }.take(5).toList()
        if (sampleLines.isEmpty()) return ','
        val counts = linkedMapOf(',' to 0, ';' to 0, '\t' to 0, '|' to 0)
        for (line in sampleLines) {
            var inQuotes = false
            for (char in line) {
                when (char) {
                    '"' -> inQuotes = !inQuotes
                    in counts.keys -> if (!inQuotes) counts[char] = counts.getValue(char) + 1
                }
            }
        }
        return counts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key ?: ','
    }

    /** UTF-8 (with or without BOM), UTF-16 with BOM, otherwise Windows-1252/ISO-8859-1. */
    internal fun decodeText(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            if (b0 == 0xFE && b1 == 0xFF) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8 = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF')
        if (utf8.none { it == '\uFFFD' }) return utf8
        val legacy =
            runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)
        return String(bytes, legacy).trimStart('\uFEFF')
    }

    private fun parseCsvDetailed(content: String, delimiter: Char = ','): CsvParseResult {
        if (content.isBlank()) return CsvParseResult(emptyList(), emptyList())
        val rows = mutableListOf<List<String>>()
        val warnings = mutableListOf<String>()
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
                // Only a quote at field start opens quoting; a quote inside an
                // unquoted field (inch marks) is literal text.
                char == '"' && !inQuotes && currentField.isEmpty() -> inQuotes = true
                char == '"' && inQuotes -> inQuotes = false
                char == '"' -> currentField.append('"')
                char == delimiter && !inQuotes -> {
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
        if (inQuotes) {
            warnings += "Warning: CSV file has an unterminated quote near the end; trailing rows may be merged."
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += currentField.toString()
            if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
        }
        return CsvParseResult(rows, warnings)
    }

    private fun millisToDate(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            .format(exportDateFormatter)
}

/**
 * Minimal .xlsx (OOXML) reader/writer on stdlib zip + SAX only.
 * XLSX is a zip of XML parts; this covers what transfer files need:
 * multiple sheets, shared strings, inline strings, plain/formula numbers.
 * ponytail: whole workbook is held in memory while reading/writing a sheet
 * stream at a time; upgrade to SAX-streamed zip entry parsing only if
 * real files exceed ~100MB.
 */
object XlsxSupport {
    data class SheetSpec(
        val name: String,
        val headers: List<String>,
        val rows: Iterator<List<String>>
    )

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
        if (value.length > 12) return false // keep long barcodes/account numbers as inline strings
        return value.matches(Regex("-?\\d{1,11}(\\.\\d{1,4})?"))
    }

    private const val MAX_ZIP_ENTRIES = 256
    private const val MAX_ZIP_ENTRY_BYTES = 20L * 1024L * 1024L
    private const val MAX_ZIP_TOTAL_BYTES = 50L * 1024L * 1024L

    fun readWorkbook(input: InputStream): List<SheetData> {
        val entries = mutableMapOf<String, ByteArray>()
        var totalBytes = 0L
        var entryCount = 0
        val buffer = ByteArray(16 * 1024)
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entryCount++
                require(entryCount <= MAX_ZIP_ENTRIES) { "Excel archive has too many entries." }
                if (!entry.isDirectory) {
                    val out = ByteArrayOutputStream()
                    var entryBytes = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read <= 0) break
                        entryBytes += read
                        totalBytes += read
                        require(entryBytes <= MAX_ZIP_ENTRY_BYTES && totalBytes <= MAX_ZIP_TOTAL_BYTES) {
                            "Excel workbook exceeds safe uncompressed size limit."
                        }
                        out.write(buffer, 0, read)
                    }
                    entries[entry.name] = out.toByteArray()
                }
                entry = zip.nextEntry
            }
        }
        require(entries.containsKey("xl/workbook.xml")) { "Not a valid Excel file (missing workbook)." }

        val rels = mutableMapOf<String, String>()
        entries["xl/_rels/workbook.xml.rels"]?.let { bytes ->
            parseXml(bytes, object : DefaultHandler() {
                override fun startElement(
                    uri: String,
                    local: String,
                    qName: String,
                    attributes: Attributes
                ) {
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
                override fun startElement(
                    uri: String,
                    local: String,
                    qName: String,
                    attributes: Attributes
                ) {
                    when (qName.substringAfterLast(':')) {
                        "si" -> current = StringBuilder()
                        "t" -> { /* text collected in characters() while current != null */
                        }
                    }
                }

                override fun characters(ch: CharArray, start: Int, length: Int) {
                    current?.appendRange(ch, start, start + length)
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
            override fun startElement(
                uri: String,
                local: String,
                qName: String,
                attributes: Attributes
            ) {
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
            override fun startElement(
                uri: String,
                local: String,
                qName: String,
                attributes: Attributes
            ) {
                when (qName.substringAfterLast(':')) {
                    "row" -> {
                        inRow = true; cells = mutableMapOf(); nextCol = 0
                    }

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
                    "v" -> {
                        inV = true; text = StringBuilder()
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inT) inline?.appendRange(ch, start, start + length) else if (inV) text?.appendRange(
                    ch,
                    start,
                    start + length
                )
            }

            override fun endElement(uri: String, local: String, qName: String) {
                when (qName.substringAfterLast(':')) {
                    "t" -> inT = false
                    "v" -> inV = false
                    "c" -> if (inRow) {
                        val value = when (cellType) {
                            "s" -> text?.toString()?.toIntOrNull()
                                ?.let { sharedStrings.getOrNull(it) }.orEmpty()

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
        val factory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching {
                setFeature(
                    "http://xml.org/sax/features/external-general-entities",
                    false
                )
            }
            runCatching {
                setFeature(
                    "http://xml.org/sax/features/external-parameter-entities",
                    false
                )
            }
            runCatching {
                setFeature(
                    "http://apache.org/xml/features/nonvalidating/load-external-dtd",
                    false
                )
            }
            runCatching { isXIncludeAware = false }
        }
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

enum class ExportTarget(val relativeDir: String) {
    Invoices("${Environment.DIRECTORY_DOWNLOADS}/Mavo/Invoices"),
    Statements("${Environment.DIRECTORY_DOWNLOADS}/Mavo/Statements"),
    Exports("${Environment.DIRECTORY_DOWNLOADS}/Mavo"),
    Backups("${Environment.DIRECTORY_DOWNLOADS}/Mavo/Backups"),
    Reports("${Environment.DIRECTORY_DOWNLOADS}/Mavo/Reports")
}

object ExportStorageManager {
    data class ExportResult(
        val fileName: String,
        val locationLabel: String,
        val uri: Uri,
        val mimeType: String
    )

    fun exportBytes(
        context: Context,
        bytes: ByteArray,
        displayName: String,
        mimeType: String,
        target: ExportTarget
    ): ExportResult = exportStream(context, displayName, mimeType, target) { it.write(bytes) }

    /** Streams a (possibly large) export to storage without holding it all in memory. */
    fun exportStream(
        context: Context,
        displayName: String,
        mimeType: String,
        target: ExportTarget,
        writer: (OutputStream) -> Unit
    ): ExportResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, target.relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = requireNotNull(
                resolver.insert(MediaStore.Files.getContentUri("external"), values)
            ) { "Unable to create export file." }
            try {
                resolver.openOutputStream(uri)?.use { out -> writer(out) }
                    ?: error("Unable to open export file.")
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            ExportResult(displayName, "${target.relativeDir}/$displayName", uri, mimeType)
        } else {
            val exportDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                target.relativeDir.removePrefix("${Environment.DIRECTORY_DOWNLOADS}/")
            )
            if (!exportDir.exists()) exportDir.mkdirs()
            val exportedFile = File(exportDir, displayName)
            val tmpFile = File(exportDir, "$displayName.tmp")
            try {
                tmpFile.outputStream().use { out -> writer(out) }
                if (exportedFile.exists()) exportedFile.delete()
                if (!tmpFile.renameTo(exportedFile)) {
                    tmpFile.copyTo(exportedFile, overwrite = true)
                    tmpFile.delete()
                }
            } catch (e: Exception) {
                tmpFile.delete()
                throw e
            }
            ExportResult(
                fileName = displayName,
                locationLabel = exportedFile.absolutePath,
                uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    exportedFile
                ),
                mimeType = mimeType
            )
        }
    }

    fun exportFile(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        target: ExportTarget
    ): ExportResult = exportStream(context, displayName, mimeType, target) { out ->
        FileInputStream(sourceFile).use { input -> input.copyTo(out) }
    }

    fun writeFileToUri(
        context: Context,
        sourceFile: File,
        destinationUri: Uri
    ) {
        val descriptor = context.contentResolver.openFileDescriptor(destinationUri, "w")
            ?: error("Unable to open destination for export.")
        descriptor.use { parcel ->
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(parcel.fileDescriptor).use { output ->
                    input.copyTo(output)
                    output.flush()
                    output.fd.sync()
                }
            }
        }
    }

    fun shareFile(context: Context, exportResult: ExportResult) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = exportResult.mimeType
            putExtra(Intent.EXTRA_STREAM, exportResult.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share File"))
    }
}
