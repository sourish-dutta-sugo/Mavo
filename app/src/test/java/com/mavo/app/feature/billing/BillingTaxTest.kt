package com.mavo.app.feature.billing

import com.mavo.app.data.VoucherItem
import org.junit.Assert.assertEquals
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
