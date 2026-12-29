package com.mavo.app

import com.mavo.app.data.DashboardLedgerAmount
import com.mavo.app.data.FinancialYearUtils
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.ui.parseGstinInput
import com.mavo.app.ui.screens.AnalyticsFilter
import com.mavo.app.ui.screens.computeAnalyticsPoints
import com.mavo.app.ui.screens.computeDashboardBalanceSnapshot
import com.mavo.app.ui.screens.computeDashboardVoucherSummary
import com.mavo.app.ui.screens.computeFinancialReportSnapshot
import com.mavo.app.ui.screens.computeFinancialReportSnapshotFromTotals
import com.mavo.app.ui.screens.computeLedgerAccountBalances
import com.mavo.app.ui.screens.computeLedgerAccountBalancesFromTotals
import com.mavo.app.ui.screens.computePartyBalancesFromTotals
import com.mavo.app.ui.screens.formatShortMoney
import com.mavo.app.ui.screens.isLowStockAlertTriggered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Calendar

class FormattingAndValidationTest {

    @Test
    fun indianGrouping_formatsLargeAndNegativeAmountsCorrectly() {
        assertEquals("0.00", Utils.formatIndianNumber(0.0))
        assertEquals("0.00", Utils.formatIndianNumber(-0.001))
        assertEquals("999.00", Utils.formatIndianNumber(999.0))
        assertEquals("1,000.00", Utils.formatIndianNumber(1000.0))
        assertEquals("1,23,456.79", Utils.formatIndianNumber(123456.789))
        assertEquals("12,34,56,789.00", Utils.formatIndianNumber(123456789.0))
        assertEquals("-1,25,000.50", Utils.formatIndianNumber(-125000.5))
        assertEquals("-₹1,25,000.50", Utils.formatIndianCurrency(-125000.5))
    }

    @Test
    fun shorthandDate_rejectsInvalidDatesAndAcceptsValidFormats() {
        assertNull(Utils.parseShorthandDate(""))
        assertNull(Utils.parseShorthandDate("abcd"))
        assertNull(Utils.parseShorthandDate("31/02/2026"))
        assertNull(Utils.parseShorthandDate("31-04-2026"))
        assertNotNull(Utils.parseShorthandDate("15/08/2026"))
        assertNotNull(Utils.parseShorthandDate("15-8-2026"))
        assertNotNull(Utils.parseShorthandDate("2026-08-15"))
        assertNotNull(Utils.parseShorthandDate("05/12"))
    }

    @Test
    fun financialYear_handlesTurnOfCenturyWithoutWrappingToTwoDigits() {
        assertEquals("1999-00", FinancialYearUtils.financialYearCodeFor(LocalDate.of(1999, 12, 1)))
        assertEquals("1999-00", FinancialYearUtils.financialYearCodeFor(LocalDate.of(2000, 3, 31)))
        assertEquals(LocalDate.of(1999, 4, 1), FinancialYearUtils.startDateFor("1999-00"))
        assertEquals(LocalDate.of(2000, 3, 31), FinancialYearUtils.endDateFor("1999-00"))
    }

    @Test
    fun gstinChecksumAndStateCode_rejectsInvalidChecksumsAndUnknownStates() {
        // Compute a valid GSTIN dynamically for Maharashtra (27) + PAN ABCDE1234F
        val prefix14 = "27ABCDE1234F1Z"
        val check = Utils.computeGstinCheckDigit(prefix14)
        val validGstin = prefix14 + check
        assertTrue(Utils.isValidGstin(validGstin))

        val parsedValid = parseGstinInput(validGstin, "", "", "")
        assertEquals(true, parsedValid.valid)
        assertEquals("27", parsedValid.stateCode)
        assertEquals("ABCDE1234F", parsedValid.pan)
        assertEquals("Maharashtra", parsedValid.stateName)

        // Corrupt check digit -> rejected
        val wrongCheck = if (check == '0') '1' else '0'
        val badChecksumGstin = prefix14 + wrongCheck
        assertFalse(Utils.isValidGstin(badChecksumGstin))
        assertEquals(false, parseGstinInput(badChecksumGstin, "", "", "").valid)

        // State code 99 (does not exist in India) -> rejected even with valid checksum
        val unknownStatePrefix = "99ABCDE1234F1Z"
        val unknownStateGstin =
            unknownStatePrefix + Utils.computeGstinCheckDigit(unknownStatePrefix)
        assertFalse(Utils.isValidGstin(unknownStateGstin))
    }

    @Test
    fun contactAndBankValidators_enforceIndianRules() {
        assertTrue(Utils.isValidPin("700001"))
        assertFalse(Utils.isValidPin("1"))
        assertFalse(Utils.isValidPin("70000"))

        assertTrue(Utils.isValidPhone("9876543210"))
        assertFalse(Utils.isValidPhone("12345"))

        assertTrue(Utils.isValidEmail("owner@shop.in"))
        assertFalse(Utils.isValidEmail("abc@"))

        assertTrue(Utils.isValidPan("ABCDE1234F"))
        assertFalse(Utils.isValidPan("12345"))

        assertTrue(Utils.isValidIfsc("HDFC0000123"))
        assertFalse(Utils.isValidIfsc("HDFC123"))
    }

    @Test
    fun shortMoney_roundsBeforeUnitBoundaryAndInvoiceWordsHandleNegatives() {
        assertEquals("₹1k", formatShortMoney(999.5))
        assertEquals("₹999", formatShortMoney(999.4))
        assertEquals("₹1L", formatShortMoney(99999.6))
        assertEquals("INR Minus Five Hundred Only", InvoiceGenerator.amountInWords(-500.0))
    }
}

class ReportAndDashboardAggregationTest {

    private fun party(id: String, name: String, opening: Double, balType: String = "DR") = Party(
        id = id,
        name = name,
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
        partyId: String? = null,
        date: Long = 1_770_000_000_000L
    ) = LedgerEntry(
        id = "$head-$partyId-$debit-$credit-$date",
        voucherId = "v1",
        date = date,
        accountHead = head,
        partyId = partyId,
        debit = debit,
        credit = credit
    )

    @Test
    fun sameNamedParties_keepSeparateBalancesByPartyId() {
        val p1 = party("p1", "Ramesh", opening = 1000.0, balType = "DR")
        val p2 = party("p2", "Ramesh", opening = 500.0, balType = "CR")
        val entries = listOf(
            entry("Party: Ramesh", debit = 200.0, partyId = "p1"),
            entry("Party: Ramesh", credit = 300.0, partyId = "p2")
        )

        val dash = computeDashboardBalanceSnapshot(entries, listOf(p1, p2))
        assertEquals(1200.0, dash.outstandingReceivable, 0.001)
        assertEquals(800.0, dash.outstandingPayable, 0.001)

        val report = computeFinancialReportSnapshot(listOf(p1, p2), entries, emptyList())
        assertEquals(1, report.debtorsList.size)
        assertEquals("p1", report.debtorsList.first().first.id)
        assertEquals(1200.0, report.debtorsList.first().second, 0.001)
        assertEquals(1, report.creditorsList.size)
        assertEquals("p2", report.creditorsList.first().first.id)
        assertEquals(800.0, report.creditorsList.first().second, 0.001)
    }

    @Test
    fun deletedPartyEntries_areExcludedFromDashboardReceivables() {
        val existing = party("p1", "Asha", opening = 0.0, balType = "DR")
        val entries = listOf(
            entry("Party: Asha", debit = 500.0, partyId = "p1"),
            entry("Party: Ghost", debit = 10_000.0, partyId = "deleted-id")
        )
        val dash = computeDashboardBalanceSnapshot(entries, listOf(existing))
        assertEquals(500.0, dash.outstandingReceivable, 0.001)
    }

    @Test
    fun gstSummaryNetPosition_isPositivePayableWhenOutputExceedsItc() {
        // 1,800 GST Payable (stored credit-signed -> -1800) and 500 ITC Receivable (+500)
        val entries = listOf(
            entry("CGST Payable", credit = 900.0),
            entry("SGST Payable", credit = 900.0),
            entry("CGST Receivable", debit = 250.0),
            entry("SGST Receivable", debit = 250.0)
        )
        val report = computeFinancialReportSnapshot(emptyList(), entries, emptyList())
        assertEquals(1800.0, report.outputTaxTotal, 0.001)
        assertEquals(500.0, report.inputTaxCredit, 0.001)
        assertEquals(1300.0, report.netGstPayable, 0.001)
        assertEquals(1300.0, report.liabilitiesDuties, 0.001)
        assertEquals(0.0, report.assetsDuties, 0.001)
    }

    @Test
    fun homeKpis_filterPostedAndMonthWindowAndNetGst() {
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026); set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val inMonth = firstOfMonth + 86_400_000L
        val priorMonth = firstOfMonth - 86_400_000L

        val vouchers = listOf(
            // Counted
            Voucher(
                id = "1", voucherNo = "S1", type = "SALE", date = inMonth, partyId = null,
                narration = "", taxableAmount = 1000.0, cgst = 90.0, sgst = 90.0, igst = 0.0,
                roundOff = 0.0, netAmount = 1180.0, paymentMode = "CASH", chequeNo = null,
                chequeDate = null, bankName = null, isIgst = false, status = "POSTED"
            ),
            Voucher(
                id = "2", voucherNo = "P1", type = "PURCHASE", date = inMonth, partyId = null,
                narration = "", taxableAmount = 500.0, cgst = 45.0, sgst = 45.0, igst = 0.0,
                roundOff = 0.0, netAmount = 590.0, paymentMode = "CASH", chequeNo = null,
                chequeDate = null, bankName = null, isIgst = false, status = "POSTED"
            ),
            // Draft -> must be ignored
            Voucher(
                id = "3", voucherNo = "D1", type = "SALE", date = inMonth, partyId = null,
                narration = "", taxableAmount = 5000.0, cgst = 450.0, sgst = 450.0, igst = 0.0,
                roundOff = 0.0, netAmount = 5900.0, paymentMode = "CASH", chequeNo = null,
                chequeDate = null, bankName = null, isIgst = false, status = "DRAFT"
            ),
            // Prior month -> ignored by month KPI
            Voucher(
                id = "4", voucherNo = "S0", type = "SALE", date = priorMonth, partyId = null,
                narration = "", taxableAmount = 2000.0, cgst = 180.0, sgst = 180.0, igst = 0.0,
                roundOff = 0.0, netAmount = 2360.0, paymentMode = "CASH", chequeNo = null,
                chequeDate = null, bankName = null, isIgst = false, status = "POSTED"
            )
        )
        val summary = computeDashboardVoucherSummary(vouchers, firstOfMonth)
        assertEquals(1180.0, summary.thisMonthSales, 0.001)
        assertEquals(590.0, summary.thisMonthPurchases, 0.001)
        assertEquals(500.0, summary.netProfit, 0.001)
        assertEquals(90.0, summary.gstValue, 0.001) // 180 output - 90 ITC
    }

    @Test
    fun analyticsReceivables_usesOutstandingAmountNotFakeMultiplier() {
        val now = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026); set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 16); set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sale = Voucher(
            id = "s1", voucherNo = "S1", type = "SALE", date = now, partyId = "p1",
            narration = "", taxableAmount = 1000.0, cgst = 0.0, sgst = 0.0, igst = 0.0,
            roundOff = 0.0, netAmount = 1000.0, paymentMode = "CREDIT", chequeNo = null,
            chequeDate = null, bankName = null, isIgst = false, status = "POSTED",
            outstandingAmount = 400.0
        )
        // Receivables is a cumulative party balance from ledger entries,
        // not the voucher's current outstandingAmount snapshot.
        val pts = computeAnalyticsPoints(
            title = "Receivables",
            filter = AnalyticsFilter.THIS_MONTH,
            vouchers = listOf(sale),
            products = emptyList(),
            ledgerEntries = listOf(
                entry("Party: Ramesh", debit = 1000.0, partyId = "p1", date = now),
                entry("Party: Ramesh", credit = 600.0, partyId = "p1", date = now)
            ),
            nowMillis = now
        )
        assertEquals(400.0, pts.last().value, 0.001)
    }

    @Test
    fun lowStockRule_andUnlistedLedgerAccountsAreHandledConsistently() {
        val disabledAlertProduct = Product(
            id = "1", name = "Disabled", hsnCode = "", unit = "PCS",
            saleRate = 10.0, purchaseRate = 5.0, gstRate = 0.0, openingStock = 0.0,
            currentStock = 0.0, lowStockThreshold = 5.0, enableStockAlert = false
        )
        val enabledAlertProduct = disabledAlertProduct.copy(id = "2", enableStockAlert = true)
        assertFalse(disabledAlertProduct.isLowStockAlertTriggered())
        assertTrue(enabledAlertProduct.isLowStockAlertTriggered())

        val rentAccount = LedgerAccount(
            id = "rent", name = "Rent", groupName = "Indirect Expenses",
            openingBalance = 0.0, balanceType = "DR", isSystem = 0, isParty = 0
        )
        val entries = listOf(
            entry("Rent", debit = 1000.0),
            entry("Cash", credit = 1000.0)
        )
        val report = computeFinancialReportSnapshot(
            parties = emptyList(),
            ledgerEntries = entries,
            products = emptyList(),
            ledgerAccounts = listOf(rentAccount)
        )
        assertEquals(1000.0, report.indirectExpenses, 0.001)
        assertEquals(-1000.0, report.netProfit, 0.001)
    }

    @Test
    fun groupedTotals_matchFullLedgerComputations() {
        val p1 = party("p1", "Asha", opening = 100.0, balType = "DR")
        val p2 = party("p2", "Bina", opening = 50.0, balType = "CR")
        val parties = listOf(p1, p2)
        val accounts = listOf(
            LedgerAccount(
                id = "cash", name = "Cash", groupName = "Cash-in-Hand",
                openingBalance = 0.0, balanceType = "DR", isSystem = 1, isParty = 0
            ),
            LedgerAccount(
                id = "asha-ac", name = "Asha", groupName = "Party Accounts",
                openingBalance = 0.0, balanceType = "DR", isSystem = 0, isParty = 1,
                partyId = "p1"
            ),
            LedgerAccount(
                id = "rent", name = "Rent", groupName = "Indirect Expenses",
                openingBalance = 0.0, balanceType = "DR", isSystem = 0, isParty = 0
            )
        )
        val entries = listOf(
            entry("Party: Asha", debit = 200.0, partyId = "p1"),
            entry("Party: Bina", credit = 80.0),
            entry("Party: Ghost", debit = 9_999.0, partyId = "deleted-id"),
            entry("Cash", credit = 120.0),
            entry("Rent", debit = 70.0),
            entry("Rent", debit = 50.0)
        )
        // Mirrors the SQL: GROUP BY accountHead, partyId with SUM(debit-credit).
        val totals = entries.groupBy { it.accountHead to it.partyId }
            .map { (headAndParty, rows) ->
                DashboardLedgerAmount(
                    headAndParty.first,
                    headAndParty.second,
                    rows.sumOf { it.debit - it.credit }
                )
            }

        val partyBalances = computePartyBalancesFromTotals(parties, totals)
        assertEquals(300.0, partyBalances["p1"]!!, 0.001)
        assertEquals(-130.0, partyBalances["p2"]!!, 0.001)
        assertEquals(2, partyBalances.size)

        assertEquals(
            computeLedgerAccountBalances(accounts, entries),
            computeLedgerAccountBalancesFromTotals(accounts, totals)
        )

        val fromRows = computeFinancialReportSnapshot(parties, entries, emptyList(), accounts)
        val fromTotals =
            computeFinancialReportSnapshotFromTotals(parties, totals, emptyList(), accounts)
        assertEquals(fromRows.ledgerBalances, fromTotals.ledgerBalances)
        assertEquals(fromRows.netProfit, fromTotals.netProfit, 0.001)
        assertEquals(fromRows.totalDebtors, fromTotals.totalDebtors, 0.001)
        assertEquals(fromRows.totalCreditors, fromTotals.totalCreditors, 0.001)
        assertEquals(fromRows.cashVal, fromTotals.cashVal, 0.001)
        assertEquals(fromRows.debtorsList, fromTotals.debtorsList)
        assertEquals(fromRows.creditorsList, fromTotals.creditorsList)
    }
}
