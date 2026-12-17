package com.mavo.app.services

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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
                    listOf(listOf("SAL/2026-27/0001", "Mehta, Brothers ₹", "1200.50"), listOf("SAL/2", "", "100")).iterator()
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

        fun dateOf(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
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

        assertTrue(CsvTransferManager.parseTable("Summary", listOf(listOf("Total Sales", "999"))).kind == CsvTransferManager.TableKind.UNKNOWN)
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
        val day = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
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
                listOf("Transaction_Date", "Voucher_No", "Voucher_Type", "Account_Head", "Entry_Type", "Transaction_Amount", "Party_Name", "Phone", "GSTIN", "Item_Name", "Product_Name", "Purchase_Price", "Selling_Price", "Opening_Stock", "Quantity", "Unit_Price", "Total_Amount", "Payment_Status", "Payment_Mode"),
                listOf("2026-06-01", "EXP-2026-1001", "Expense", "Operating Expense", "Credit (Payable)", "16520", "BlueDart Express", "+91-9000000001", "19ABCDE1234F1Z5", "Sony Headphones", "Sony Headphones", "21500", "27990", "25", "1", "14000", "16520", "Paid", "NEFT/RTGS")
            )
        )
        assertTrue(flat.kinds.containsAll(listOf(
            CsvTransferManager.TableKind.PARTY, CsvTransferManager.TableKind.PRODUCT,
            CsvTransferManager.TableKind.VOUCHER, CsvTransferManager.TableKind.LEDGER_ENTRY
        )))

        // Transactions ledger with single Amount + Entry_Type (no debit/credit columns)
        val txn = CsvTransferManager.parseTable(
            "Transactions_Ledger",
            listOf(
                listOf("Transaction_ID", "Transaction_Date", "Voucher_No", "Party_Name", "Account_Head", "Entry_Type", "Amount", "Payment_Mode", "Status", "Remarks"),
                listOf("TXN-1", "2026-06-01", "EXP-1", "BlueDart", "Operating Expense", "Credit (Payable)", "16520", "NEFT", "Paid", "Posted")
            )
        )
        assertTrue(txn.kinds.contains(CsvTransferManager.TableKind.LEDGER_ENTRY))
        assertTrue(txn.indexesByKind.getValue(CsvTransferManager.TableKind.LEDGER_ENTRY).containsKey("entryType"))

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
