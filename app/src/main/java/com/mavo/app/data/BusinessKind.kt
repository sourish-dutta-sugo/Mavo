package com.mavo.app.data

import java.util.Locale

/** Voucher types offered in the create picker, in tile order. */
val ALL_VOUCHER_TYPES = listOf(
    "QUOTATION", "SALES_ORDER", "PROFORMA", "DELIVERY_CHALLAN", "SALE",
    "RECEIPT", "CREDIT_NOTE", "DEBIT_NOTE", "INCOME", "EXPENSE", "PAYMENT",
    "PETTY_CASH", "PURCHASE_ORDER", "GOODS_RECEIPT_NOTE", "PURCHASE",
    "MATERIAL_NOTE", "REJECTION_NOTE", "INQUIRY", "JOURNAL", "CONTRA"
)

/** Vouchers that move physical stock; meaningless when nothing physical is sold. */
/** Bank-to-bank / cash-to-bank transfers: allowed for every business kind. */
val CONTRA_CORE_VOUCHER_TYPES = setOf("CONTRA")

private val STOCK_MOVEMENT_VOUCHER_TYPES = setOf(
    "DELIVERY_CHALLAN", "GOODS_RECEIPT_NOTE", "MATERIAL_NOTE", "REJECTION_NOTE"
)

/**
 * Onboarding/profile rule: type-of-business and what-you-sell are each
 * optional, but picking one obliges picking the other. Neither = defaults
 * (all vouchers, Products/Services left as stored).
 */
fun isBusinessKindPairIncomplete(businessType: String, sellingType: String): Boolean =
    businessType.isBlank() xor sellingType.isBlank()

fun BusinessProfile?.isServicesBusiness(): Boolean =
    this?.sellingType?.equals("Services", ignoreCase = true) == true

fun isTaxInvoiceEligible(gstin: String, compositionScheme: Boolean): Boolean =
    gstin.isNotBlank() && !compositionScheme

fun BusinessProfile?.saleInvoiceTitle(): String =
    if (this != null && isTaxInvoiceEligible(
            gstin,
            compositionScheme
        )
    ) "Tax Invoice" else "Sales Invoice"

/**
 * Voucher types a business may create, by (businessType, sellingType).
 * Only the create picker is filtered — existing vouchers of any type stay
 * listed, editable and in the ledger (see [findIncompatibleVouchers]).
 *
 * Principle (TallyPrime/Busy voucher sets): accounting vouchers are
 * universal; the difference between businesses is the document cycle
 * around them — order cycle (quotation/SO/PO/proforma/RFQ), stock cycle
 * (delivery challan, receipt note/GRN, material transfer, rejection).
 *
 * - Incomplete pair (exactly one picked, e.g. legacy/imported profiles):
 *   no complete choice was made, so everything is offered — same as
 *   picking neither.
 * - Services: no physical stock moves, so the stock cycle is hidden.
 *   Order cycle stays (sales/purchase orders, proforma, RFQ to engage
 *   subcontractors/suppliers of services); SALE/PURCHASE become
 *   service tax invoice / inward supply invoice with SAC codes.
 * - Manufacturer + Products: full cycle incl. material in/out (job work
 *   and godown transfer), GRN, delivery challan, rejection, RFQ.
 * - Wholesaler + Products: same full trading cycle — wholesalers quote,
 *   take sales orders, place purchase orders/RFQs, dispatch on delivery
 *   challans, receive on GRNs, reject goods and transfer stock between
 *   godowns. (No production/BOM voucher exists in the app to separate
 *   wholesaler from manufacturer.)
 * - Retailer + Products: counter trading. Stock cycle stays (supplier
 *   deliveries on GRN, dispatch, rejection of damaged goods, shop/godown
 *   transfer) but the B2B order cycle — Sales Order, Proforma Invoice,
 *   Inquiry/RFQ — is hidden.
 */
fun allowedVoucherTypes(businessType: String, sellingType: String): Set<String> {
    if (isBusinessKindPairIncomplete(businessType, sellingType) || sellingType.isBlank()) {
        return ALL_VOUCHER_TYPES.toSet()
    }
    if (sellingType.equals("Services", ignoreCase = true)) {
        return ALL_VOUCHER_TYPES.toSet() - STOCK_MOVEMENT_VOUCHER_TYPES
    }
    return when (businessType.trim().lowercase(Locale.ROOT)) {
        "retailer" -> ALL_VOUCHER_TYPES.toSet() - setOf("SALES_ORDER", "PROFORMA", "INQUIRY")
        else -> ALL_VOUCHER_TYPES.toSet() // Manufacturer / Wholesaler / unknown products trade
    }
}

fun BusinessProfile?.allowedVoucherTypes(): Set<String> =
    if (this == null) ALL_VOUCHER_TYPES.toSet() else allowedVoucherTypes(businessType, sellingType)

/**
 * Existing vouchers whose type is no longer offered for this profile.
 * They are never hidden or deleted; this only drives the (later) notice
 * that they predate the current business-type selection.
 */
/** Sec 34(2): compare credit-note date with original supply FY deadline. */
fun isCreditNotePastDeclarationDeadline(
    originalInvoiceDateMillis: Long,
    creditNoteDateMillis: Long
): Boolean {
    val fyCode = FinancialYearUtils.financialYearCodeFor(originalInvoiceDateMillis)
    val deadline = FinancialYearUtils.endDateFor(fyCode)
        .withMonth(11).withDayOfMonth(30)
    val creditNoteDate = java.time.Instant.ofEpochMilli(creditNoteDateMillis)
        .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    return creditNoteDate.isAfter(deadline)
}

/** Keep converted document quantities linked to their source item row. */
fun remainingVoucherItems(
    sourceItems: List<VoucherItem>,
    alreadyConvertedItems: List<VoucherItem>
): List<VoucherItem> {
    val usedBySourceItem = alreadyConvertedItems
        .filter { it.sourceItemId.isNotBlank() }
        .groupBy { it.sourceItemId }
        .mapValues { (_, rows) -> rows.sumOf { it.qty } }
    return sourceItems.mapNotNull { source ->
        val remaining = (source.qty - (usedBySourceItem[source.id] ?: 0.0)).coerceAtLeast(0.0)
        if (remaining <= 0.0005) return@mapNotNull null
        val ratio = if (source.qty <= 0.0) 0.0 else remaining / source.qty
        source.copy(
            id = java.util.UUID.randomUUID().toString(),
            voucherId = "",
            sourceItemId = source.id,
            qty = remaining,
            taxableAmount = source.taxableAmount * ratio,
            cgstAmount = source.cgstAmount * ratio,
            sgstAmount = source.sgstAmount * ratio,
            igstAmount = source.igstAmount * ratio,
            totalAmount = source.totalAmount * ratio
        )
    }
}

fun findIncompatibleVouchers(vouchers: List<Voucher>, profile: BusinessProfile?): List<Voucher> {
    val allowed = profile.allowedVoucherTypes()
    return vouchers.filter { it.type in ALL_VOUCHER_TYPES && it.type !in allowed }
}
