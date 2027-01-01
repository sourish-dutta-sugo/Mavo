package com.mavo.app

import com.mavo.app.ui.screens.usesSplitPane
import com.mavo.app.ui.screens.withBillingTax

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.ui.screens.AnalyticsFilter
import com.mavo.app.ui.screens.computeAnalyticsPoints
import com.mavo.app.ui.screens.missingFieldsFor
import com.mavo.app.ui.screens.RequiredBusinessField
import com.mavo.app.ui.screens.SetupDraft
import com.mavo.app.ui.screens.SetupStep
import com.mavo.app.ui.screens.formatShortMoney
import com.mavo.app.ui.wrapAtCharLimit
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingTaxTest {
    private fun item(qty: Double, rate: Double, gstRate: Double) = VoucherItem(
        id = "i1", voucherId = "", productId = "p1", productName = "Pen", hsnCode = "9608",
        qty = qty, unit = "PCS", rate = rate, discount = 0.0, discountType = "AMOUNT",
        taxableAmount = 0.0, gstRate = gstRate, cgstAmount = 0.0, sgstAmount = 0.0,
        igstAmount = 0.0, totalAmount = 0.0
    )

    @Test
    fun quantityScalesTaxableAndTaxIntrastate() {
        val result = item(qty = 2.0, rate = 100.0, gstRate = 18.0).withBillingTax(isIgst = false)
        assertEquals(200.0, result.taxableAmount, 0.001)
        assertEquals(18.0, result.cgstAmount, 0.001)
        assertEquals(18.0, result.sgstAmount, 0.001)
        assertEquals(0.0, result.igstAmount, 0.001)
        assertEquals(236.0, result.totalAmount, 0.001)
    }

    @Test
    fun interstateMovesWholeTaxToIgst() {
        val result = item(qty = 3.0, rate = 100.0, gstRate = 18.0).withBillingTax(isIgst = true)
        assertEquals(300.0, result.taxableAmount, 0.001)
        assertEquals(0.0, result.cgstAmount, 0.001)
        assertEquals(0.0, result.sgstAmount, 0.001)
        assertEquals(54.0, result.igstAmount, 0.001)
        assertEquals(354.0, result.totalAmount, 0.001)
    }
}

class ResponsivePaneLayoutTest {
    @Test
    fun compactAndMediumUseSinglePane() {
        assertFalse(usesSplitPane(WindowWidthSizeClass.Compact))
        assertFalse(usesSplitPane(WindowWidthSizeClass.Medium))
    }

    @Test
    fun expandedUsesSplitPane() {
        assertTrue(usesSplitPane(WindowWidthSizeClass.Expanded))
    }
}

class AnalyticsChartTest {
    private val now: Long = Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026); set(Calendar.MONTH, Calendar.DECEMBER)
        set(Calendar.DAY_OF_MONTH, 16); set(Calendar.HOUR_OF_DAY, 19)
        set(Calendar.MINUTE, 34); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun voucher(type: String, date: Long, taxable: Double, net: Double) = Voucher(
        id = "$type-$date-$taxable", voucherNo = "T/${type}/1", type = type, date = date,
        partyId = null, narration = "", taxableAmount = taxable, cgst = 0.0, sgst = 0.0,
        igst = 0.0, roundOff = 0.0, netAmount = net, paymentMode = "CASH",
        chequeNo = null, chequeDate = null, bankName = null, isIgst = false,
        status = "POSTED"
    )

    private fun points(
        filter: AnalyticsFilter,
        title: String = "Sales",
        vouchers: List<Voucher> = emptyList()
    ) =
        computeAnalyticsPoints(title, filter, vouchers, emptyList(), emptyList(), now)

    @Test
    fun monthIsEveryRealDayOfCurrentMonth() {
        val pts = points(AnalyticsFilter.THIS_MONTH)
        assertEquals(16, pts.size)
        assertEquals("01 Dec", pts.first().label)
        assertEquals("16 Dec", pts.last().label)
        assertEquals("16 Dec", pts.last().tooltip)
        assertTrue(pts.zipWithNext().all { (a, b) -> b.timestamp > a.timestamp })
    }

    @Test
    fun weekYearAndTodayUseRealTimelineLabels() {
        val week = points(AnalyticsFilter.THIS_WEEK)
        assertEquals(7, week.size)
        assertEquals("10 Dec", week.first().label)
        assertEquals("16 Dec", week.last().label)

        val year = points(AnalyticsFilter.THIS_YEAR)
        assertEquals(12, year.size)
        assertEquals("Jan '26", year.first().label)
        assertEquals("Dec '26", year.last().label)

        val today = points(AnalyticsFilter.TODAY)
        assertEquals(20, today.size)
        assertEquals("12 AM", today.first().label)
        assertEquals("7 PM", today.last().label)
    }

    @Test
    fun profitGoesNegativeWhenPurchasesExceedSales() {
        val dayStart = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(
            Calendar.MILLISECOND,
            0
        )
        }.timeInMillis
        val vouchers = listOf(
            voucher("SALE", dayStart, taxable = 3000.0, net = 3392.0),
            voucher("PURCHASE", dayStart, taxable = 8600.0, net = 10030.0)
        )
        assertEquals(
            3392.0,
            points(AnalyticsFilter.THIS_MONTH, "Sales", vouchers).last().value,
            0.001
        )
        assertEquals(
            -5600.0,
            points(AnalyticsFilter.THIS_MONTH, "Profit", vouchers).last().value,
            0.001
        )
        assertEquals(
            0.0,
            points(AnalyticsFilter.THIS_MONTH, "Profit", vouchers).first().value,
            0.001
        )
    }

    @Test
    fun shortMoneyKeepsSignAndIndianScale() {
        assertEquals("₹999", formatShortMoney(999.0))
        assertEquals("-₹5.6k", formatShortMoney(-5600.0))
        assertEquals("₹1.2L", formatShortMoney(120000.0))
        assertEquals("₹0", formatShortMoney(0.0))
    }
}

class SetupStepValidationTest {

    @Test
    fun basicStep_requiresBusinessNameOnly() {
        assertEquals(
            listOf(RequiredBusinessField.BusinessName),
            missingFieldsFor(SetupStep.Basic, businessName = "", address = "", pinCode = "")
        )
        assertTrue(
            missingFieldsFor(
                SetupStep.Basic,
                businessName = "Mavo Traders",
                address = "",
                pinCode = ""
            )
                .isEmpty()
        )
    }

    @Test
    fun locationStep_requiresPinAndAddress() {
        assertEquals(
            listOf(RequiredBusinessField.Address, RequiredBusinessField.PinCode),
            missingFieldsFor(SetupStep.Location, businessName = "", address = "", pinCode = "")
        )
        assertEquals(
            listOf(RequiredBusinessField.Address),
            missingFieldsFor(
                SetupStep.Location,
                businessName = "",
                address = "",
                pinCode = "400001"
            )
        )
        assertTrue(
            missingFieldsFor(
                SetupStep.Location,
                businessName = "",
                address = "1 Main St",
                pinCode = "400001"
            )
                .isEmpty()
        )
    }

    @Test
    fun nonSetupSteps_neverBlockNavigation() {
        val steps = listOf(
            SetupStep.Onboarding1,
            SetupStep.Onboarding2,
            SetupStep.Terms,
            SetupStep.Permission,
            SetupStep.TaxBank
        )
        steps.forEach { step ->
            assertTrue(
                missingFieldsFor(step, businessName = "", address = "", pinCode = "").isEmpty()
            )
        }
    }

    @Test
    fun setupDraft_mapsEveryCollectedFieldOntoTheProfile() {
        val draft = SetupDraft(
            businessName = "Mavo Traders",
            ownerName = "Ravi",
            phone = "9000000001",
            altPhone = "9000000002",
            email = "ravi@mavo.test",
            address = "1 Main St",
            businessType = "Retailer",
            sellingType = "Products",
            pin = "400001",
            city = "Mumbai",
            state = "Maharashtra",
            stateCode = "27",
            gstEnabled = true,
            gstin = "27ABCDE1234F1Z5",
            pan = "ABCDE1234F",
            bankName = "HDFC",
            accountNo = "1234567890",
            ifsc = "HDFC0000123",
            bankBranch = "Andheri"
        )

        val profile = draft.toProfile()

        assertEquals("Mavo Traders", profile.businessName)
        assertEquals("Ravi", profile.ownerName)
        assertEquals("9000000001", profile.phone)
        assertEquals("9000000002", profile.altPhone)
        assertEquals("ravi@mavo.test", profile.email)
        assertEquals("1 Main St", profile.address)
        assertEquals("Retailer", profile.businessType)
        assertEquals("Products", profile.sellingType)
        assertEquals("400001", profile.pin)
        assertEquals("Mumbai", profile.city)
        assertEquals("Maharashtra", profile.state)
        assertEquals("27", profile.stateCode)
        assertEquals("27ABCDE1234F1Z5", profile.gstin)
        assertEquals("ABCDE1234F", profile.pan)
        assertEquals("HDFC", profile.bankName)
        assertEquals("1234567890", profile.accountNo)
        assertEquals("HDFC0000123", profile.ifsc)
        assertEquals("Andheri", profile.branchName)
    }

    @Test
    fun businessNameWrapsAt18Chars() {
        // Breaks at the last space within 18 chars, no ellipsis truncation.
        assertEquals(
            "Mavo Test Store\nand building new\nitems",
            wrapAtCharLimit("Mavo Test Store and building new items")
        )
        assertEquals("Mavo Traders", wrapAtCharLimit("Mavo Traders"))
        // A continuous word longer than 18 chars is hard-broken mid-word.
        assertEquals("MavoTestStoreAndBu\nildingNewItemsNow", wrapAtCharLimit("MavoTestStoreAndBuildingNewItemsNow"))
        assertTrue(wrapAtCharLimit("a ".repeat(30)).lines().all { it.length <= 18 })
    }
}
