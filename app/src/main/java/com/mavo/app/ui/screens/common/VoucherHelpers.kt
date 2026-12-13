package com.mavo.app.ui.screens.common

import androidx.compose.ui.graphics.Color
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.theme.AppColors
import java.util.Locale

val defaultIncomeCategories = listOf(
    "Sales Commission", "Interest Received", "Rental Income", "Freelance Services",
    "Consulting Fees", "Investment Returns", "Grants", "Donations",
    "Refunds Received", "Other Income"
)

val defaultExpenseCategories = listOf(
    "Rent", "Electricity", "Water", "Telephone", "Internet",
    "Staff Salary", "Transport", "Packaging", "Maintenance",
    "Office Supplies", "Advertising", "Insurance", "Bank Charges",
    "Miscellaneous", "Other"
)

val incomeCategories: List<String> get() = defaultIncomeCategories
val expenseCategories: List<String> get() = defaultExpenseCategories

data class VoucherTypeCardData(
    val key: String,
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color
)

data class VoucherTabGroup(
    val name: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val types: List<VoucherTypeCardData>
)

data class VoucherSortOption(val value: String, val label: String)

fun voucherTypeLabel(type: String): String = when (type) {
    "SALE" -> "Tax Invoice"
    "PURCHASE" -> "Purchase Invoice"
    "RECEIPT" -> "Receipt"
    "PAYMENT" -> "Payment"
    "JOURNAL" -> "Journal"
    "SALE_RETURN" -> "Sales Return"
    "PURCHASE_RETURN" -> "Purchase Return"
    "BILLS_RECEIVABLE" -> "Bills Receivable"
    "BILLS_PAYABLE" -> "Bills Payable"
    "DEBIT_NOTE" -> "Debit Note"
    "CREDIT_NOTE" -> "Credit Note"
    "QUOTATION" -> "Quotation"
    "DELIVERY_CHALLAN" -> "Delivery Challan"
    "INCOME" -> "Income"
    "EXPENSE" -> "Expense"
    "INQUIRY" -> "Inquiry / RFQ"
    "SALES_ORDER" -> "Sales Order"
    "PURCHASE_ORDER" -> "Purchase Order"
    "GOODS_RECEIPT_NOTE" -> "Goods Receipt Note"
    "MATERIAL_NOTE" -> "Material In/Out"
    "REJECTION_NOTE" -> "Rejection In/Out"
    "PETTY_CASH" -> "Petty Cash"
    "PROFORMA" -> "Proforma Invoice"
    else -> type.replace('_', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}

fun voucherBadgeColor(type: String): Color = when (type) {
    "SALE", "RECEIPT", "INCOME", "BILLS_RECEIVABLE" -> AppColors.success
    "PURCHASE", "PAYMENT", "EXPENSE", "BILLS_PAYABLE" -> AppColors.error
    "QUOTATION", "SALES_ORDER", "PURCHASE_ORDER", "PROFORMA", "INQUIRY" -> AppColors.warning
    "SALE_RETURN", "PURCHASE_RETURN", "CREDIT_NOTE", "DEBIT_NOTE", "REJECTION_NOTE", "JOURNAL" -> Color(0xFF0F766E)
    "DELIVERY_CHALLAN", "GOODS_RECEIPT_NOTE", "MATERIAL_NOTE" -> AppColors.badgePaymentText
    "PETTY_CASH" -> AppColors.primaryText
    else -> AppColors.primaryText
}

fun applyVoucherSorting(
    vouchers: List<Voucher>,
    sortOption: String,
    partyNameById: Map<String, String>
): List<Voucher> = when (sortOption) {
    "NEWEST_FIRST" -> vouchers.sortedByDescending { it.date }
    "OLDEST_FIRST" -> vouchers.sortedBy { it.date }
    "HIGHEST_AMOUNT" -> vouchers.sortedByDescending { it.netAmount }
    "LOWEST_AMOUNT" -> vouchers.sortedBy { it.netAmount }
    "VOUCHER_NUMBER" -> vouchers.sortedBy { it.voucherNo.lowercase(Locale.getDefault()) }
    "PARTY_NAME_AZ" -> vouchers.sortedBy { (it.partyId?.let { partyId -> partyNameById[partyId] } ?: "Cash / Bank").lowercase(Locale.getDefault()) }
    "PARTY_NAME_ZA" -> vouchers.sortedByDescending { (it.partyId?.let { partyId -> partyNameById[partyId] } ?: "Cash / Bank").lowercase(Locale.getDefault()) }
    else -> vouchers
}

data class VoucherFilterOption(val value: String, val label: String)

val voucherFilterOptions = listOf(
    VoucherFilterOption("ALL", "All types"),
    VoucherFilterOption("SALE", "Tax Invoice"),
    VoucherFilterOption("PURCHASE", "Purchase Invoice"),
    VoucherFilterOption("RECEIPT", "Receipt"),
    VoucherFilterOption("PAYMENT", "Payment"),
    VoucherFilterOption("QUOTATION", "Quotation"),
    VoucherFilterOption("SALES_ORDER", "Sales Order"),
    VoucherFilterOption("PURCHASE_ORDER", "Purchase Order"),
    VoucherFilterOption("EXPENSE", "Expense"),
    VoucherFilterOption("JOURNAL", "Journal")
)

fun voucherFilterLabel(filterOption: String): String =
    voucherFilterOptions.firstOrNull { it.value == filterOption }?.label ?: "All types"


