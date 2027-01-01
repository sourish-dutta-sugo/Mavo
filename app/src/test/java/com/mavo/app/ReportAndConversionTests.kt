package com.mavo.app

import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.isValidCodeDigits
import com.mavo.app.data.remainingVoucherItems
import com.mavo.app.ui.screens.buildGstr1Export
import com.mavo.app.ui.screens.buildGstr3bSummaryExport
import com.mavo.app.ui.screens.buildHsnSummaryExport
import com.mavo.app.ui.screens.computeFinancialReportSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportAndConversionTests {
    private fun voucher(id: String, type: String, taxable: Double, tax: Double = 0.0) = Voucher(
        id = id,
        voucherNo = "$type/1",
        type = type,
        date = 1_767_225_600_000L,
        partyId = "party",
        narration = "test",
        taxableAmount = taxable,
        cgst = tax / 2,
        sgst = tax / 2,
        igst = 0.0,
        roundOff = 0.0,
        netAmount = taxable + tax,
        paymentMode = "CREDIT",
        chequeNo = null,
        chequeDate = null,
        bankName = null,
        isIgst = false,
        status = "POSTED"
    )

    private fun item(
        id: String,
        voucherId: String,
        sourceItemId: String = "",
        qty: Double,
        taxable: Double
    ) =
        VoucherItem(
            id = id,
            voucherId = voucherId,
            productId = "p",
            productName = "Widget",
            hsnCode = "1234",
            qty = qty,
            unit = "PCS",
            rate = taxable / qty,
            discount = 0.0,
            discountType = "AMOUNT",
            taxableAmount = taxable,
            gstRate = 5.0,
            cgstAmount = taxable * 0.025,
            sgstAmount = taxable * 0.025,
            igstAmount = 0.0,
            totalAmount = taxable * 1.05,
            sourceItemId = sourceItemId
        )

    @Test
    fun hsnDigitsFollowTurnoverAndSacIsSixDigits() {
        assertTrue(isValidCodeDigits("1234", false, 50_000_000.0))
        assertTrue(isValidCodeDigits("123456", false, 50_000_001.0))
        assertTrue(!isValidCodeDigits("1234", false, 50_000_001.0))
        assertTrue(!isValidCodeDigits("12A4", false, 0.0))
        assertTrue(isValidCodeDigits("998222", true))
        assertTrue(!isValidCodeDigits("9982", true))
    }

    @Test
    fun partialConversionsLeaveOnlyUnconvertedSourceQuantity() {
        val source = item("source-item", "order", qty = 10.0, taxable = 1000.0)
        val alreadyConverted =
            item("invoice-item", "invoice", sourceItemId = source.id, qty = 4.0, taxable = 400.0)
        val remaining = remainingVoucherItems(listOf(source), listOf(alreadyConverted)).single()
        assertEquals(6.0, remaining.qty, 0.0001)
        assertEquals(600.0, remaining.taxableAmount, 0.0001)
        assertEquals(source.id, remaining.sourceItemId)
        assertTrue(
            remainingVoucherItems(
                listOf(source),
                listOf(
                    alreadyConverted,
                    item("more", "invoice2", sourceItemId = source.id, qty = 6.0, taxable = 600.0)
                )
            ).isEmpty()
        )
    }

    @Test
    fun customBankLedgerAppearsAsBankAssetNotOtherAsset() {
        val bank = LedgerAccount(
            id = "bank-2", name = "HDFC Current", groupName = "Bank Accounts",
            openingBalance = 0.0, balanceType = "DR", isSystem = 0, isParty = 0
        )
        val entry = LedgerEntry(
            id = "e", accountHead = "HDFC Current", voucherId = "v", date = 0L,
            debit = 100.0, credit = 0.0, narration = "opening"
        )
        val report =
            computeFinancialReportSnapshot(emptyList(), listOf(entry), emptyList(), listOf(bank))
        assertEquals(100.0, report.bankVal, 0.001)
        assertEquals(0.0, report.otherPositiveAssets, 0.001)
        assertEquals(100.0, report.totalAssets, 0.001)
    }

    @Test
    fun gstrExportsSeparateOutwardInvoicesAndHsnDirections() {
        val sale = voucher("sale", "SALE", 1000.0, 50.0)
        val creditNote = voucher("cn", "CREDIT_NOTE", 100.0, 5.0)
        val purchase = voucher("purchase", "PURCHASE", 500.0, 25.0)
        val party = Party(
            id = "party", name = "Buyer", type = "CUSTOMER", phone = "", email = "",
            address = "", city = "Kolkata", state = "West Bengal", stateCode = "19",
            gstin = "19ABCDE1234F1Z5", pan = null, openingBalance = 0.0, balanceType = "DR"
        )
        val items = listOf(
            item("s1", "sale", qty = 2.0, taxable = 1000.0),
            item("c1", "cn", qty = 1.0, taxable = 100.0),
            item("p1", "purchase", qty = 1.0, taxable = 500.0)
        )
        val gstr1 = buildGstr1Export(listOf(sale, creditNote, purchase), listOf(party))
        assertEquals(2, gstr1.rows.size)
        assertEquals("CREDIT NOTE", gstr1.rows.last()[7])
        val gstr3b = buildGstr3bSummaryExport(listOf(sale, creditNote, purchase))
        assertEquals("900.00", gstr3b.rows.first()[1])
        assertEquals("22.50", gstr3b.rows.first()[3])
        val hsn = buildHsnSummaryExport(items, listOf(sale, creditNote, purchase))
        assertEquals(3, hsn.rows.size)
        assertTrue(hsn.rows.any { it[0] == "OUTWARD" })
        assertTrue(hsn.rows.any { it[0] == "OUTWARD ADJUSTMENT" })
        assertTrue(hsn.rows.any { it[0] == "INWARD" })
    }
}
