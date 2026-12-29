package com.mavo.app

import com.mavo.app.data.migrateLegacyDbFiles
import com.mavo.app.services.CsvTransferManager
import com.mavo.app.services.TransferParsing
import com.mavo.app.services.XlsxSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LegacyDbMigrationTest {
    private fun tempDir(): File = Files.createTempDirectory("mavo-mig").toFile()

    @Test
    fun migratesLegacyDbAndRetiresOldFiles() {
        val dir = tempDir()
        File(dir, "ZeroBook.db").writeText("data")
        File(dir, "ZeroBook.db-wal").writeText("wal")

        migrateLegacyDbFiles(dir)

        assertEquals("data", File(dir, "Mavo.db").readText())
        assertEquals("wal", File(dir, "Mavo.db-wal").readText())
        assertFalse(File(dir, "ZeroBook.db").exists())
        assertFalse(File(dir, "ZeroBook.db-wal").exists())
    }

    @Test
    fun neverOverwritesAnExistingDb() {
        val dir = tempDir()
        File(dir, "Mavo.db").writeText("current")
        File(dir, "ZeroBook.db").writeText("old")

        migrateLegacyDbFiles(dir)

        assertEquals("current", File(dir, "Mavo.db").readText())
        assertTrue(File(dir, "ZeroBook.db").exists())
    }

    @Test
    fun failedCopyCleansPartialTargetAndKeepsLegacyForRetry() {
        val dir = tempDir()
        File(dir, "ZeroBook.db").writeText("data")
        File(dir, "ZeroBook.db-shm").writeText("shm")
        File(dir, "Mavo.db-shm").mkdirs() // blocks the sidecar copy mid-migration

        migrateLegacyDbFiles(dir)

        assertFalse(File(dir, "Mavo.db").exists())
        assertEquals("data", File(dir, "ZeroBook.db").readText())
    }
}

class TransferFormatTest {

    @Test
    fun xlsxRoundTrip_preservesSheetsTextAndNumbers() {
        val out = ByteArrayOutputStream()
        XlsxSupport.writeWorkbook(
            out,
            listOf(
                XlsxSupport.SheetSpec(
                    "Vouchers",
                    listOf("voucherNo", "partyName", "netAmount"),
                    listOf(
                        listOf("SAL/2026-27/0001", "Mehta, Brothers ₹", "1200.50"),
                        listOf("SAL/2", "", "100")
                    ).iterator()
                ),
                XlsxSupport.SheetSpec("Parties", listOf("name"), listOf(listOf("ACME")).iterator())
            )
        )
        val sheets = XlsxSupport.readWorkbook(ByteArrayInputStream(out.toByteArray()))
        assertEquals(2, sheets.size)
        assertEquals(listOf("voucherNo", "partyName", "netAmount"), sheets[0].rows[0])
        assertEquals(listOf("SAL/2026-27/0001", "Mehta, Brothers ₹", "1200.50"), sheets[0].rows[1])
        assertEquals(listOf("SAL/2", "", "100"), sheets[0].rows[2])
        assertEquals(listOf("ACME"), sheets[1].rows[1])
    }

    @Test
    fun xlsxReader_readsSharedStringsStyleFile() {
        // Hand-built like Excel/LibreOffice output: shared strings + numeric/date cells.
        val bytes = zipOf(
            "[Content_Types].xml" to """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/></Types>""",
            "_rels/.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sales Register" sheetId="1" r:id="rId7"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId7" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            "xl/sharedStrings.xml" to """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="3"><si><t>Invoice No</t></si><si><t>Customer</t></si><si><t>Amount</t></si></sst>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c></row><row r="2"><c r="A2" t="inlineStr"><is><t>INV-9</t></is></c><c r="C2"><v>2500.5</v></c></row></sheetData></worksheet>"""
        )
        val sheets = XlsxSupport.readWorkbook(ByteArrayInputStream(bytes))
        assertEquals("Sales Register", sheets[0].name)
        assertEquals(listOf("Invoice No", "Customer", "Amount"), sheets[0].rows[0])
        assertEquals(listOf("INV-9", "", "2500.5"), sheets[0].rows[1])
    }

    @Test
    fun parsing_amountsAndDates() {
        assertEquals(1200.50, TransferParsing.parseAmount("₹1,200.50"), 0.001)
        assertEquals(-500.0, TransferParsing.parseAmount("(500)"), 0.001)
        assertEquals(100000.0, TransferParsing.parseAmount("1,00,000"), 0.001)
        assertEquals(250.0, TransferParsing.parseAmount(" 250 DR "), 0.001)

        fun dateOf(millis: Long) =
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        assertEquals("2026-04-05", dateOf(TransferParsing.parseDateMillis("2026-04-05")))
        assertEquals("2026-04-05", dateOf(TransferParsing.parseDateMillis("05/04/2026")))
        assertEquals("2026-04-05", dateOf(TransferParsing.parseDateMillis("05-Apr-2026")))
        assertEquals("2024-01-01", dateOf(TransferParsing.parseDateMillis("45292")))
    }

    @Test
    fun detection_synonymsAndHeaderRowBelowTitle() {
        val parties = CsvTransferManager.parseTable(
            "Sheet1",
            listOf(
                listOf("Customer Master"),
                listOf("Customer Name", "Mobile No", "GSTIN", "Opening Balance"),
                listOf("Acme Traders", "9876543210", "19ABCDE1234F1Z5", "5000")
            )
        )
        assertEquals(CsvTransferManager.TableKind.PARTY, parties.kind)
        assertEquals(1, parties.dataRows.size)

        val vouchers = CsvTransferManager.parseTable(
            "Sales",
            listOf(
                listOf("Invoice No", "Date", "Customer", "Amount", "Mode"),
                listOf("INV-1", "01/04/2026", "Acme", "1000", "Cash")
            )
        )
        assertEquals(CsvTransferManager.TableKind.VOUCHER, vouchers.kind)

        val accounts = CsvTransferManager.parseTable(
            "Ledger Accounts",
            listOf(
                listOf("Account Name", "Group", "Opening Balance", "Balance Type"),
                listOf("Rent Expense", "Indirect Expenses", "10000", "DR")
            )
        )
        assertEquals(CsvTransferManager.TableKind.LEDGER_ACCOUNT, accounts.kind)

        val entries = CsvTransferManager.parseTable(
            "Ledger",
            listOf(
                listOf("Account Head", "Date", "Debit", "Credit", "Narration"),
                listOf("Sales", "01/04/2026", "0", "1000", "Sale")
            )
        )
        assertEquals(CsvTransferManager.TableKind.LEDGER_ENTRY, entries.kind)

        assertTrue(
            CsvTransferManager.parseTable(
                "Summary",
                listOf(listOf("Total Sales", "999"))
            ).kind == CsvTransferManager.TableKind.UNKNOWN
        )
    }

    @Test
    fun xlsxReader_readsRealAccountantStyleWorkbook() {
        // Generated with openpyxl (shared strings, real date cells, title row above headers).
        val stream = javaClass.getResourceAsStream("/accountant-sample.xlsx")!!
        val sheets = XlsxSupport.readWorkbook(stream)
        assertEquals(3, sheets.size)

        val sales = CsvTransferManager.parseTable(sheets[0].name, sheets[0].rows)
        assertEquals(CsvTransferManager.TableKind.VOUCHER, sales.kind)
        assertEquals(2, sales.dataRows.size)
        val partyIdx = sales.fieldIndex.getValue("partyName")
        assertEquals("Mehta Traders", sales.dataRows[0][partyIdx])
        // Date cells arrive as Excel serials and must convert back to the same day.
        val dateIdx = sales.fieldIndex.getValue("date")
        val millis = TransferParsing.parseDateMillis(sales.dataRows[0][dateIdx])
        val day =
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        assertEquals("2026-04-05", day)

        val parties = CsvTransferManager.parseTable(sheets[1].name, sheets[1].rows)
        assertEquals(CsvTransferManager.TableKind.PARTY, parties.kind)

        val accounts = CsvTransferManager.parseTable(sheets[2].name, sheets[2].rows)
        assertEquals(CsvTransferManager.TableKind.LEDGER_ACCOUNT, accounts.kind)
    }

    @Test
    fun stressFileHeaders_flattenedCsvAndTransactionLedger() {
        // One flattened CSV joining transaction+party+product+voucher (user stress file shape)
        val flat = CsvTransferManager.parseTable(
            "CSV",
            listOf(
                listOf(
                    "Transaction_Date",
                    "Voucher_No",
                    "Voucher_Type",
                    "Account_Head",
                    "Entry_Type",
                    "Transaction_Amount",
                    "Party_Name",
                    "Phone",
                    "GSTIN",
                    "Item_Name",
                    "Product_Name",
                    "Purchase_Price",
                    "Selling_Price",
                    "Opening_Stock",
                    "Quantity",
                    "Unit_Price",
                    "Total_Amount",
                    "Payment_Status",
                    "Payment_Mode"
                ),
                listOf(
                    "2026-06-01",
                    "EXP-2026-1001",
                    "Expense",
                    "Operating Expense",
                    "Credit (Payable)",
                    "16520",
                    "BlueDart Express",
                    "+91-9000000001",
                    "19ABCDE1234F1Z5",
                    "Sony Headphones",
                    "Sony Headphones",
                    "21500",
                    "27990",
                    "25",
                    "1",
                    "14000",
                    "16520",
                    "Paid",
                    "NEFT/RTGS"
                )
            )
        )
        assertTrue(
            flat.kinds.containsAll(
                listOf(
                    CsvTransferManager.TableKind.PARTY, CsvTransferManager.TableKind.PRODUCT,
                    CsvTransferManager.TableKind.VOUCHER, CsvTransferManager.TableKind.LEDGER_ENTRY
                )
            )
        )

        // Transactions ledger with single Amount + Entry_Type (no debit/credit columns)
        val txn = CsvTransferManager.parseTable(
            "Transactions_Ledger",
            listOf(
                listOf(
                    "Transaction_ID",
                    "Transaction_Date",
                    "Voucher_No",
                    "Party_Name",
                    "Account_Head",
                    "Entry_Type",
                    "Amount",
                    "Payment_Mode",
                    "Status",
                    "Remarks"
                ),
                listOf(
                    "TXN-1",
                    "2026-06-01",
                    "EXP-1",
                    "BlueDart",
                    "Operating Expense",
                    "Credit (Payable)",
                    "16520",
                    "NEFT",
                    "Paid",
                    "Posted"
                )
            )
        )
        assertTrue(txn.kinds.contains(CsvTransferManager.TableKind.LEDGER_ENTRY))
        assertTrue(
            txn.indexesByKind.getValue(CsvTransferManager.TableKind.LEDGER_ENTRY)
                .containsKey("entryType")
        )

        assertEquals("INQUIRY", TransferParsing.normalizeVoucherType("Inquiry / RFQ"))
        assertEquals("MATERIAL_NOTE", TransferParsing.normalizeVoucherType("Material In/Out"))
        assertEquals("SALE", TransferParsing.normalizeVoucherType("Tax Invoice"))
        assertEquals("EXPENSE", TransferParsing.normalizeVoucherType("Expense"))
        assertEquals("NEFT", TransferParsing.normalizePaymentMode("NEFT/RTGS"))
        assertEquals("BANK", TransferParsing.normalizePaymentMode("Bank Transfer"))
        assertEquals("", TransferParsing.normalizePaymentMode("N/A"))
        assertEquals("POSTED", TransferParsing.normalizeStatus("Paid"))
        assertEquals("DRAFT", TransferParsing.normalizeStatus("Draft"))
    }

    @Test
    fun xlsxRoundTrip_keepsNewlinesTabsAndUnicode() {
        val out = ByteArrayOutputStream()
        val text = "first line\nsecond\tline ₹"
        XlsxSupport.writeWorkbook(
            out,
            listOf(
                XlsxSupport.SheetSpec(
                    "Notes",
                    listOf("narration"),
                    listOf(listOf(text)).iterator()
                )
            )
        )
        val sheets = XlsxSupport.readWorkbook(ByteArrayInputStream(out.toByteArray()))
        assertEquals(text, sheets[0].rows[1][0])
    }

    @Test
    fun detection_vyaparAndKhatabookStyleFiles() {
        // Vyapar-style sales register: "HSN/SAC Code", party phone/GSTIN columns ride along.
        val vyapar = CsvTransferManager.parseTable(
            "Sales Report",
            listOf(
                listOf(
                    "Invoice Number", "Invoice Date", "Party Name", "Mobile No.", "GSTIN/UIN",
                    "Item Name", "HSN/SAC Code", "Qty (Nos)", "Unit Price (INR)", "GST %",
                    "Total Amount", "Amount Payable"
                ),
                listOf(
                    "INV-9", "05/04/2026", "Mehta Traders", "9876543210", "19ABCDE1234F1Z5",
                    "Pen", "9608", "2", "10", "18", "23.60", "23.60"
                )
            )
        )
        assertEquals(CsvTransferManager.TableKind.VOUCHER, vyapar.kind)
        assertTrue(vyapar.kinds.contains(CsvTransferManager.TableKind.VOUCHER_ITEM))
        val voucherIdx = vyapar.indexesByKind.getValue(CsvTransferManager.TableKind.VOUCHER)
        assertTrue(voucherIdx.containsKey("hsnCode"))
        assertTrue(voucherIdx.containsKey("partyPhone"))
        assertTrue(voucherIdx.containsKey("partyGstin"))
        assertTrue(voucherIdx.containsKey("gstRate"))
        val itemIdx = vyapar.indexesByKind.getValue(CsvTransferManager.TableKind.VOUCHER_ITEM)
        assertEquals("9608", vyapar.dataRows[0][itemIdx.getValue("hsnCode")])
        assertEquals(1, vyapar.dataRows.size)

        // Khatabook-style khata: You Gave = debit, You Got = credit.
        val khata = CsvTransferManager.parseTable(
            "Khata",
            listOf(
                listOf("Date", "Customer Name", "You Gave", "You Got", "Notes"),
                listOf("01/04/2026", "Acme", "5000", "0", "goods sold")
            )
        )
        assertEquals(CsvTransferManager.TableKind.LEDGER_ENTRY, khata.kind)
        assertTrue(khata.fieldIndex.containsKey("debit"))
        assertTrue(khata.fieldIndex.containsKey("credit"))

        assertEquals("SALE", TransferParsing.normalizeVoucherType("Sales Invoice"))
        assertEquals("9608", TransferParsing.normalizeHsn("9608.0"))
        assertEquals("851712", TransferParsing.normalizeHsn("HSN 8517 12"))
        assertEquals("", TransferParsing.normalizeHsn(""))
    }

    @Test
    fun csvText_decodesBomUtf16AndSniffsSemicolon() {
        val semicolon = "name;amount\nAcme;500\n"
        val rows = CsvTransferManager.parseCsvText(semicolon)
        assertEquals(listOf("name", "amount"), rows[0])
        assertEquals(listOf("Acme", "500"), rows[1])

        val utf16 = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
                "name,amount\nAcme,500\n".toByteArray(Charsets.UTF_16LE)
        val decoded = CsvTransferManager.decodeText(utf16)
        assertTrue(decoded.startsWith("name,amount"))
        assertEquals(listOf("Acme", "500"), CsvTransferManager.parseCsvText(decoded)[1])

        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
                "name,amount\n".toByteArray(Charsets.UTF_8)
        assertEquals("name,amount", CsvTransferManager.decodeText(utf8Bom).lineSequence().first())
    }

    @Test
    fun csvExport_escapesFormulaInjectionWithoutTouchingNumbers() {
        assertTrue(TransferParsing.csvSafe("=1+1").startsWith("\t"))
        assertTrue(TransferParsing.csvSafe("@SUM(A1)").startsWith("\t"))
        assertEquals("Mehta Traders", TransferParsing.csvSafe("Mehta Traders"))
        // Negative amounts must stay numeric for Excel and for our own re-import.
        assertEquals("-500.00", TransferParsing.csvSafe("-500.00"))
    }

    @Test
    fun detection_voucherItemsSheet() {
        val items = CsvTransferManager.parseTable(
            "Voucher Items",
            listOf(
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
                listOf(
                    "SAL/2026-27/0001",
                    "Pen",
                    "9608",
                    "PCS",
                    "2",
                    "10",
                    "0",
                    "PERCENT",
                    "18",
                    "20",
                    "1.8",
                    "1.8",
                    "0",
                    "23.6"
                )
            )
        )
        assertEquals(CsvTransferManager.TableKind.VOUCHER_ITEM, items.kind)
        assertEquals(1, items.dataRows.size)
    }

    @Test
    fun exportTables_includeVoucherItemsLedgerLinksAndReports() {
        val day = 1770000000000L
        val voucher = com.mavo.app.data.Voucher(
            id = "v1", voucherNo = "SAL/1", type = "SALE", date = day, partyId = "p1",
            narration = "sale", taxableAmount = 100.0, cgst = 9.0, sgst = 9.0, igst = 0.0,
            roundOff = 0.0, netAmount = 118.0, paymentMode = "CREDIT",
            chequeNo = null, chequeDate = null, bankName = null, isIgst = false, status = "POSTED"
        )
        val party = com.mavo.app.data.Party(
            id = "p1", name = "Acme", type = "CUSTOMER", phone = "", email = "", address = "",
            city = "", state = "", stateCode = "19", gstin = null, pan = null,
            openingBalance = 500.0, balanceType = "DR"
        )
        val product = com.mavo.app.data.Product(
            id = "pr1", name = "Pen", hsnCode = "9608", unit = "PCS",
            saleRate = 10.0, purchaseRate = 6.0, gstRate = 18.0, openingStock = 10.0
        )
        val item = com.mavo.app.data.VoucherItem(
            id = "i1", voucherId = "v1", productId = "pr1", productName = "Pen", hsnCode = "9608",
            qty = 2.0, unit = "PCS", rate = 10.0, discount = 0.0, discountType = "PERCENT",
            taxableAmount = 20.0, gstRate = 18.0, cgstAmount = 1.8, sgstAmount = 1.8,
            igstAmount = 0.0, totalAmount = 23.6
        )
        val ledger = com.mavo.app.data.LedgerEntry(
            id = "l1", accountHead = "Party: Acme", partyId = "p1", voucherId = "v1",
            date = day, debit = 200.0, credit = 0.0, narration = "sale"
        )
        val tables = CsvTransferManager.buildTables(
            listOf(voucher), listOf(party), listOf(product), listOf(ledger),
            emptyList(), mapOf("p1" to "Acme"), listOf(item)
        )
        val byName = tables.associateBy { it.name }
        assertEquals("SAL/1", byName.getValue("Voucher Items").rows[0][0])
        assertEquals("SAL/1", byName.getValue("Ledger").rows[0][5])
        assertEquals(listOf("Acme", "700.00"), byName.getValue("Report Receivables").rows[0])
        assertEquals("118.00", byName.getValue("Report Sales by Day").rows[0][6])
        assertEquals("Pen", byName.getValue("Report Stock Summary").rows[0][0])
    }

    @Test
    fun voucherLines_areSummedIntoOneVoucher() {
        val rows = listOf(
            listOf("A/1", "118", "9", "9", "0", "100"),
            listOf("A/1", "236", "18", "18", "0", "200"),
            listOf("A/2", "59", "4.5", "4.5", "0", "50")
        )
        val index = mapOf(
            "voucherNo" to 0, "netAmount" to 1, "cgst" to 2, "sgst" to 3,
            "igst" to 4, "taxableAmount" to 5
        )
        val sums = CsvTransferManager.aggregateVoucherAmounts(rows, index)
        assertEquals(354.0, sums.getValue("a/1|SALE").net, 0.001)
        assertEquals(300.0, sums.getValue("a/1|SALE").taxable ?: 0.0, 0.001)
        assertEquals(27.0, sums.getValue("a/1|SALE").cgst, 0.001)
        assertEquals(59.0, sums.getValue("a/2|SALE").net, 0.001)
    }

    @Test
    fun voucherLines_identicalRepeatedLineCountsOnce() {
        // Flattened transaction dumps repeat the same voucher row verbatim:
        // summing it twice doubles the voucher total.
        val row = listOf("A/1", "118", "9", "9", "0", "100")
        val rows = listOf(row, row, listOf("A/1", "59", "4.5", "4.5", "0", "50"))
        val index = mapOf(
            "voucherNo" to 0, "netAmount" to 1, "cgst" to 2, "sgst" to 3,
            "igst" to 4, "taxableAmount" to 5
        )
        val sums = CsvTransferManager.aggregateVoucherAmounts(rows, index)
        assertEquals(177.0, sums.getValue("a/1|SALE").net, 0.001)
    }

    @Test
    fun amounts_rebuiltFromQtyRateWhenTotalsBlank() {
        // Register leaves Subtotal/Tax/Total blank and Paid holds only a part
        // payment (0 on credit bills): rebuild from qty x rate x GST%.
        val index = mapOf(
            "netAmount" to 0, "paidAmount" to 1, "dueAmount" to 2,
            "qty" to 3, "rate" to 4, "gstRate" to 5
        )
        val credit = CsvTransferManager.amountsOfRow(
            listOf("", "0", "", "83", "1500", "18"), index
        )
        assertEquals(124500.0, credit.taxable ?: 0.0, 0.001)
        assertEquals(146910.0, credit.net, 0.001)
        val partial = CsvTransferManager.amountsOfRow(
            listOf("", "44073", "", "83", "1500", "18"), index
        )
        assertEquals(146910.0, partial.net, 0.001)
        assertEquals(22410.0, partial.cgst + partial.sgst + partial.igst, 0.001)
    }

    @Test
    fun transactionsLedgerSheet_isLedgerEntryNotVouchers() {
        val rows = listOf(
            listOf(
                "Transaction_ID", "Transaction_Date", "Voucher_No", "Voucher_Type",
                "Party_ID", "Party_Name", "Account_Head", "Entry_Type", "Amount",
                "Cash_Flow_Impact", "Payment_Mode", "Status", "Remarks"
            ),
            listOf(
                "TXN-1", "2026-06-01", "INV-1", "Tax Invoice", "P1", "Acme",
                "Cash", "Debit", "1180", "-1180", "Cash", "Paid", "note"
            )
        )
        val parsed = CsvTransferManager.parseTable("Transactions_Ledger", rows)
        assertEquals(CsvTransferManager.TableKind.LEDGER_ENTRY, parsed.kind)
        assertFalse(parsed.kinds.contains(CsvTransferManager.TableKind.VOUCHER))
    }

    @Test
    fun strictAmountParsing_flagsGarbageAndReadsLocalForms() {
        assertEquals(1234.56, TransferParsing.parseAmountOrNull("1,234.56/-")!!, 0.001)
        assertEquals(1234.56, TransferParsing.parseAmountOrNull("Rs 1234.56")!!, 0.001)
        assertEquals(1234.56, TransferParsing.parseAmountOrNull("1.234,56")!!, 0.001)
        assertEquals(0.0, TransferParsing.parseAmountOrNull("")!!, 0.001)
        assertEquals(null, TransferParsing.parseAmountOrNull("abc"))
        assertEquals(null, TransferParsing.parseAmountOrNull("1,2OO"))
    }

    @Test
    fun strictDateParsing_flagsGarbageAndReadsUsOrder() {
        fun dayOf(raw: String): String {
            val millis = TransferParsing.parseDateMillisOrNull(raw)!!
            return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                .toString()
        }
        assertEquals("2026-03-15", dayOf("03/15/2026"))
        assertEquals(null, TransferParsing.parseDateMillisOrNull("31/02/2026"))
        assertEquals(null, TransferParsing.parseDateMillisOrNull("garbage"))
        assertEquals(null, TransferParsing.parseDateMillisOrNull(""))
    }

    @Test
    fun xlsxReader_formulaCellReadsCachedValueOnly() {
        val bytes = zipOf(
            "[Content_Types].xml" to """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""",
            "_rels/.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Totals" sheetId="1" r:id="rId7"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId7" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/package/2006/spreadsheetml/main"><sheetData><row r="1"><c r="A1"><f>SUM(B1:B2)</f><v>42</v></c><c r="B1"><v>20</v></c></row></sheetData></worksheet>"""
        )
        val sheets = XlsxSupport.readWorkbook(ByteArrayInputStream(bytes))
        assertEquals("42", sheets[0].rows[0][0])
        assertEquals("20", sheets[0].rows[0][1])
    }

    @Test
    fun csvParser_inchQuoteInsideUnquotedFieldIsLiteral() {
        val rows = CsvTransferManager.parseCsvText("name,amount\n5\" Pipe,10\nNext,20\n")
        assertEquals(3, rows.size)
        assertEquals(listOf("5\" Pipe", "10"), rows[1])
        assertEquals(listOf("Next", "20"), rows[2])
    }

    @Test
    fun formatMoney_keepsDecimalPointUnderCommaLocale() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            assertEquals(
                "1,234.56",
                com.mavo.app.services.DocumentHtmlComponents.formatMoney(1234.56)
            )
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun transferCategories_detectExpensesIncomesBankCashAndBills() {
        val exp = CsvTransferManager.parseTable(
            "Expenses",
            listOf(
                listOf("date", "category", "amount", "paymentMode"),
                listOf("2026-04-10", "Rent", "12000", "BANK")
            )
        )
        assertEquals(CsvTransferManager.TableKind.EXPENSE, exp.kind)

        val inc = CsvTransferManager.parseTable(
            "Incomes",
            listOf(
                listOf("date", "category", "amount", "paymentMode"),
                listOf("2026-04-11", "Interest", "500", "BANK")
            )
        )
        assertEquals(CsvTransferManager.TableKind.INCOME, inc.kind)

        val bank = CsvTransferManager.parseTable(
            "BankCash",
            listOf(
                listOf("type", "mode", "amount", "date", "partyName"),
                listOf("RECEIPT", "UPI", "2500", "2026-04-12", "Amit")
            )
        )
        assertEquals(CsvTransferManager.TableKind.BANK_CASH, bank.kind)

        val bills = CsvTransferManager.parseTable(
            "BillsReceivable",
            listOf(
                listOf("voucherNo", "partyName", "originalAmount", "outstandingAmount"),
                listOf("SAL-1", "Amit", "1000", "400")
            )
        )
        assertEquals(CsvTransferManager.TableKind.BILL_RECEIVABLE, bills.kind)

        // Header-only detection for unique schemas when sheet name is generic "CSV".
        val bankGeneric = CsvTransferManager.parseTable(
            "CSV",
            listOf(
                listOf("type", "mode", "amount", "date"),
                listOf("RECEIPT", "UPI", "2500", "2026-04-12")
            )
        )
        assertEquals(CsvTransferManager.TableKind.BANK_CASH, bankGeneric.kind)

        val billsGeneric = CsvTransferManager.parseTable(
            "CSV",
            listOf(
                listOf(
                    "voucherNo",
                    "partyName",
                    "originalAmount",
                    "paidAmount",
                    "outstandingAmount"
                ), listOf("SAL-1", "Amit", "1000", "250", "")
            )
        )
        assertEquals(CsvTransferManager.TableKind.BILL_RECEIVABLE, billsGeneric.kind)

        // Shared-header Expense vs Income relies on filename/sheet discriminator.
        val expByName = CsvTransferManager.parseTable(
            "Mavo_Expenses_2025-26",
            listOf(listOf("date", "category", "amount"), listOf("2026-04-10", "Rent", "5000"))
        )
        assertEquals(CsvTransferManager.TableKind.EXPENSE, expByName.kind)

        val incByName = CsvTransferManager.parseTable(
            "Mavo_Incomes_2025-26",
            listOf(listOf("date", "category", "amount"), listOf("2026-04-10", "Interest", "500"))
        )
        assertEquals(CsvTransferManager.TableKind.INCOME, incByName.kind)
    }

    @Test
    fun sqlCipherReplace_preservesOriginalWhenReplacementFails() {
        val dir = Files.createTempDirectory("mavo_rep_").toFile()
        try {
            val liveDb = File(dir, "Mavo.db")
            liveDb.writeText("keep-me")
            val missingReplacement = File(dir, "does_not_exist.enc_tmp")
            val failed = runCatching {
                com.mavo.app.data.SqlCipherSupport.replaceDatabaseAtomically(
                    dir,
                    liveDb,
                    missingReplacement
                )
            }.isFailure
            assertTrue(failed)
            assertTrue(liveDb.exists())
            assertEquals("keep-me", liveDb.readText())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun sqlCipherHelpers_detectPlaintextHeaderAndLowerHex() {
        val tmpPlain = File.createTempFile("mavo_plain_", ".db")
        val tmpEnc = File.createTempFile("mavo_enc_", ".db")
        try {
            tmpPlain.writeBytes("SQLite format 3\u0000rest-of-page".toByteArray(Charsets.US_ASCII))
            tmpEnc.writeBytes(ByteArray(32) { it.toByte() })
            assertTrue(com.mavo.app.data.SqlCipherSupport.isPlaintextSqlite(tmpPlain))
            assertTrue(!com.mavo.app.data.SqlCipherSupport.isPlaintextSqlite(tmpEnc))
            assertEquals(
                "000aff",
                with(com.mavo.app.data.SqlCipherSupport) {
                    byteArrayOf(0x00, 0x0a, 0xff.toByte()).let { bytes ->
                        bytes.joinToString("") { "%02x".format(it) }
                    }
                }
            )
        } finally {
            tmpPlain.delete()
            tmpEnc.delete()
        }
    }

    private fun zipOf(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, body) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
