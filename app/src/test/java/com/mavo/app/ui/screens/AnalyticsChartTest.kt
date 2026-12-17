package com.mavo.app.ui.screens

import com.mavo.app.data.Voucher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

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

    private fun points(filter: AnalyticsFilter, title: String = "Sales", vouchers: List<Voucher> = emptyList()) =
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
            set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val vouchers = listOf(
            voucher("SALE", dayStart, taxable = 3000.0, net = 3392.0),
            voucher("PURCHASE", dayStart, taxable = 8600.0, net = 10030.0)
        )
        assertEquals(3392.0, points(AnalyticsFilter.THIS_MONTH, "Sales", vouchers).last().value, 0.001)
        assertEquals(-5600.0, points(AnalyticsFilter.THIS_MONTH, "Profit", vouchers).last().value, 0.001)
        assertEquals(0.0, points(AnalyticsFilter.THIS_MONTH, "Profit", vouchers).first().value, 0.001)
    }

    @Test
    fun shortMoneyKeepsSignAndIndianScale() {
        assertEquals("₹999", formatShortMoney(999.0))
        assertEquals("-₹5.6k", formatShortMoney(-5600.0))
        assertEquals("₹1.2L", formatShortMoney(120000.0))
        assertEquals("₹0", formatShortMoney(0.0))
    }
}
