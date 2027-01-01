package com.mavo.app

import com.mavo.app.data.ALL_VOUCHER_TYPES
import com.mavo.app.data.SacLookup
import com.mavo.app.data.allowedVoucherTypes
import com.mavo.app.data.isBusinessKindPairIncomplete
import com.mavo.app.data.isCreditNotePastDeclarationDeadline
import com.mavo.app.data.isTaxInvoiceEligible
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BusinessKindTest {
    @Test
    fun pairIncomplete_onlyWhenExactlyOnePicked() {
        assertFalse(isBusinessKindPairIncomplete("", ""))
        assertFalse(isBusinessKindPairIncomplete("Manufacturer", "Products"))
        assertTrue(isBusinessKindPairIncomplete("Manufacturer", ""))
        assertTrue(isBusinessKindPairIncomplete("", "Services"))
    }

    @Test
    fun taxInvoiceRequiresGstinAndRegularScheme() {
        assertFalse(isTaxInvoiceEligible("", false))
        assertFalse(isTaxInvoiceEligible("19ABCDE1234F1ZX", true))
        assertTrue(isTaxInvoiceEligible("19ABCDE1234F1ZX", false))
    }

    @Test
    fun allowedVouchers_byBusinessKind() {
        assertEquals(20, ALL_VOUCHER_TYPES.size)
        assertEquals(ALL_VOUCHER_TYPES.toSet(), allowedVoucherTypes("", ""))
        assertEquals(ALL_VOUCHER_TYPES.toSet(), allowedVoucherTypes("Manufacturer", "Products"))
        assertEquals(ALL_VOUCHER_TYPES.toSet(), allowedVoucherTypes("Wholesaler", "Products"))
        // Incomplete pair (one side blank) is treated as no choice made: everything.
        assertEquals(ALL_VOUCHER_TYPES.toSet(), allowedVoucherTypes("", "Products"))
        assertEquals(ALL_VOUCHER_TYPES.toSet(), allowedVoucherTypes("Manufacturer", ""))
        val retailer = allowedVoucherTypes("Retailer", "Products")
        assertFalse(retailer.contains("SALES_ORDER") || retailer.contains("INQUIRY"))
        assertFalse(retailer.contains("PROFORMA"))
        assertTrue(retailer.contains("SALE") && retailer.contains("PURCHASE"))
        assertTrue(retailer.contains("MATERIAL_NOTE") && retailer.contains("GOODS_RECEIPT_NOTE"))
        val services = allowedVoucherTypes("Retailer", "Services")
        assertFalse(
            services.contains("DELIVERY_CHALLAN") || services.contains("GOODS_RECEIPT_NOTE") ||
                    services.contains("MATERIAL_NOTE") || services.contains("REJECTION_NOTE")
        )
        assertTrue(services.contains("SALE") && services.contains("PURCHASE_ORDER"))
    }

    @Test
    fun creditNoteDeadline_after30NovFollowingFy() {
        fun millis(d: LocalDate) = d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // FY 2025-26 ends 31 Mar 2026; declaration deadline 30 Nov 2026.
        val sourceInvoiceDate = millis(LocalDate.of(2025, 6, 30))
        assertFalse(
            isCreditNotePastDeclarationDeadline(
                sourceInvoiceDate,
                millis(LocalDate.of(2026, 11, 30))
            )
        )
        assertTrue(
            isCreditNotePastDeclarationDeadline(
                sourceInvoiceDate,
                millis(LocalDate.of(2026, 12, 1))
            )
        )
        assertFalse(
            isCreditNotePastDeclarationDeadline(
                sourceInvoiceDate,
                millis(LocalDate.of(2026, 3, 31))
            )
        )
    }

    @Test
    fun sacLookup_findsServiceCodes() {
        assertTrue(SacLookup.search("accounting").first().hsnCode.startsWith("998"))
        assertEquals("998222", SacLookup.search("bookkeeping").first().hsnCode)
        assertEquals("998221", SacLookup.search("auditing").first().hsnCode)
        assertEquals("998315", SacLookup.search("website hosting").first().hsnCode)
        assertEquals("998311", SacLookup.search("management consulting").first().hsnCode)
    }
}
