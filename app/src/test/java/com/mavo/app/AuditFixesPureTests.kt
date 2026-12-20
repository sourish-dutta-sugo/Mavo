package com.mavo.app

import com.mavo.app.data.AppPreferences
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.ui.decryptBackupStream
import com.mavo.app.ui.encryptBackupStream
import com.mavo.app.ui.screens.computeDashboardBalanceSnapshot
import com.mavo.app.ui.screens.computeFinancialReportSnapshot
import com.mavo.app.ui.screens.computeLedgerAccountBalances
import com.mavo.app.ui.screens.parseBillItemsFromText
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditFixesPureTests {

    private fun party(id: String, opening: Double, balType: String = "DR") = Party(
        id = id,
        name = "Party $id",
        type = "CUSTOMER",
        phone = "",
        email = "",
        address = "",
        city = "",
        state = "",
        stateCode = "",
        gstin = null,
        pan = null,
        openingBalance = opening,
        balanceType = balType
    )

    private fun entry(
        head: String,
        debit: Double = 0.0,
        credit: Double = 0.0,
        partyId: String? = null
    ) = LedgerEntry(
        id = "$head-$debit-$credit-$partyId",
        accountHead = head,
        partyId = partyId,
        voucherId = "v1",
        date = 1_770_000_000_000L,
        debit = debit,
        credit = credit
    )

    @Test
    fun roundOff_isNotCountedTwiceInNetProfit() {
        val roundOffAccount = LedgerAccount(
            id = "ro",
            name = "Round Off Account",
            groupName = "Indirect Expenses",
            openingBalance = 0.0,
            balanceType = "DR",
            isSystem = 1
        )
        val entries = listOf(
            entry("Cash", debit = 110.0),
            entry("Sales Account", credit = 100.0),
            entry("Round Off Account", credit = 10.0)
        )
        val report = computeFinancialReportSnapshot(
            parties = emptyList(),
            ledgerEntries = entries,
            products = emptyList(),
            ledgerAccounts = listOf(roundOffAccount)
        )
        assertEquals(100.0, report.salesRevenue, 0.001)
        assertEquals(0.0, report.indirectExpenses, 0.001)
        assertEquals(110.0, report.netProfit, 0.001)
    }

    @Test
    fun saleAndPurchaseReturns_reachTradingAccount() {
        val product = Product(
            id = "pr1",
            name = "Widget",
            hsnCode = "",
            unit = "PCS",
            saleRate = 0.0,
            purchaseRate = 1.0,
            gstRate = 0.0,
            openingStock = 0.0,
            currentStock = 700.0
        )
        val entries = listOf(
            entry("Purchase Account", debit = 1000.0),
            entry("Purchase Return", credit = 300.0)
        )
        val report = computeFinancialReportSnapshot(
            parties = emptyList(),
            ledgerEntries = entries,
            products = listOf(product)
        )
        assertEquals(700.0, report.purchasesCost, 0.001)
        assertEquals(0.0, report.grossProfit, 0.001)
        assertEquals(0.0, report.netProfit, 0.001)
    }

    @Test
    fun balanceSheet_tiesOnBalancedOpenings() {
        val customer = party("p1", opening = 800.0)
        val cash = LedgerAccount(
            id = "cash",
            name = "Cash",
            groupName = "Cash-in-Hand",
            openingBalance = 9200.0,
            balanceType = "DR",
            isSystem = 1
        )
        val capital = LedgerAccount(
            id = "capital",
            name = "Capital Account",
            groupName = "Capital Account",
            openingBalance = 10000.0,
            balanceType = "CR",
            isSystem = 1
        )
        val report = computeFinancialReportSnapshot(
            parties = listOf(customer),
            ledgerEntries = emptyList(),
            products = emptyList(),
            ledgerAccounts = listOf(cash, capital)
        )
        val totalLiabilities = report.capitalCr + report.netProfit +
                report.totalCreditors + report.liabilitiesDuties +
                report.otherNegativeLiabilities + report.openingStockValue
        assertEquals(10000.0, report.totalAssets, 0.001)
        assertEquals(10000.0, report.capitalCr, 0.001)
        assertEquals(report.totalAssets, totalLiabilities, 0.001)
    }

    @Test
    fun homeCashAndBank_includeOpeningBalances() {
        val cash = LedgerAccount(
            id = "cash",
            name = "Cash",
            groupName = "Cash-in-Hand",
            openingBalance = 10000.0,
            balanceType = "DR",
            isSystem = 1
        )
        val bank = LedgerAccount(
            id = "bank",
            name = "Bank",
            groupName = "Bank Accounts",
            openingBalance = 5000.0,
            balanceType = "DR",
            isSystem = 1
        )
        val snapshot = computeDashboardBalanceSnapshot(
            ledgerEntries = emptyList(),
            parties = emptyList(),
            ledgerAccounts = listOf(cash, bank)
        )
        assertEquals(10000.0, snapshot.cashBalance, 0.001)
        assertEquals(5000.0, snapshot.bankBalance, 0.001)
    }

    @Test
    fun chartOfAccounts_partyEntryMatchesByPartyId() {
        val partyAccount = LedgerAccount(
            id = "acc1",
            name = "Ramesh",
            groupName = "Sundry Debtors",
            openingBalance = 1000.0,
            balanceType = "DR",
            isParty = 1,
            partyId = "p1"
        )
        val rentAccount = LedgerAccount(
            id = "acc2",
            name = "Rent",
            groupName = "Indirect Expenses",
            openingBalance = 0.0,
            balanceType = "DR",
            isSystem = 1
        )
        val balances = computeLedgerAccountBalances(
            accounts = listOf(partyAccount, rentAccount),
            entries = listOf(
                entry("Party: Ramesh", debit = 500.0, partyId = "p1"),
                entry("Rent", debit = 100.0)
            )
        )
        assertEquals(1500.0, balances["acc1"] ?: 0.0, 0.001)
        assertEquals(100.0, balances["acc2"] ?: 0.0, 0.001)
    }

    @Test
    fun ocrParser_findsQtyRateTotalTriple() {
        val items = parseBillItemsFromText("MILK 500 ML 2 60 120")
        assertEquals(1, items.size)
        assertEquals("2", items[0].qty)
        assertEquals("60", items[0].rate)
        assertTrue(items[0].name.contains("MILK"))

        val pen = parseBillItemsFromText("Pen 2 100 200")
        assertEquals(1, pen.size)
        assertEquals("2", pen[0].qty)
        assertEquals("100", pen[0].rate)
    }

    @Test
    fun invoiceWords_carryRoundedPaiseIntoRupees() {
        assertEquals("INR Eleven Only", InvoiceGenerator.amountInWords(10.999))
        assertEquals("INR Five Hundred Only", InvoiceGenerator.amountInWords(500.0))
    }

    @Test
    fun qtyCompact_noFloatNoise() {
        assertEquals("0.3", Utils.formatQtyCompact(0.1 + 0.2))
        assertEquals("2", Utils.formatQtyCompact(2.0))
        assertEquals("0.125", Utils.formatQtyCompact(0.125))
    }

    @Test
    fun backupCrypto_roundTripAndWrongPasswordFails() {
        val plain = "backup-contents-\u20B9".toByteArray(Charsets.UTF_8)
        val encrypted = ByteArrayOutputStream()
        encryptBackupStream(ByteArrayInputStream(plain), encrypted, "correct horse")

        val decrypted = ByteArrayOutputStream()
        assertTrue(
            decryptBackupStream(
                ByteArrayInputStream(encrypted.toByteArray()), decrypted, "correct horse"
            )
        )
        assertTrue(plain.contentEquals(decrypted.toByteArray()))

        val wrongOut = ByteArrayOutputStream()
        assertFalse(
            decryptBackupStream(
                ByteArrayInputStream(encrypted.toByteArray()), wrongOut, "wrong password"
            )
        )
    }

    @Test
    fun pinHash_pbkdf2RoundTripAndLegacyVerify() {
        val stored = AppPreferences.newPinHash("1234")
        assertTrue(stored.startsWith("pbkdf2$"))
        assertTrue(AppPreferences.verifyPin("1234", stored))
        assertFalse(AppPreferences.verifyPin("9999", stored))
        assertNotEquals(AppPreferences.newPinHash("1234"), AppPreferences.newPinHash("1234"))
        assertTrue(AppPreferences.verifyPin("1234", AppPreferences.hashPin("1234")))
        assertFalse(AppPreferences.verifyPin("1234", "pbkdf2\$garbage"))
    }
}
