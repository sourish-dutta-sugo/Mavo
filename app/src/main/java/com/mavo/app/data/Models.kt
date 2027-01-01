package com.mavo.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "financial_years")
data class FinancialYear(
    @PrimaryKey val code: String,
    val startDate: Long,
    val endDate: Long,
    val isClosed: Boolean = false,
    val isLocked: Boolean = false,
    val sourceFinancialYearCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val lockedAt: Long? = null
)

@Entity(tableName = "business_profile")
data class BusinessProfile(
    @PrimaryKey val id: Int = 1,
    val businessName: String,
    val ownerName: String,
    val address: String,
    val city: String,
    val state: String,
    val pin: String,
    val phone: String,
    @ColumnInfo(name = "alt_phone")
    val altPhone: String = "",
    val email: String,
    val gstin: String,
    val pan: String,
    val stateCode: String,
    @ColumnInfo(name = "business_type")
    val businessType: String = "",
    @ColumnInfo(name = "selling_type")
    val sellingType: String = "",
    val bankName: String,
    val accountNo: String,
    val ifsc: String,
    @ColumnInfo(name = "bank_branch")
    val branchName: String = "",
    val upiId: String = "",
    val upiPhone: String = "",
    val logoPath: String? = null,
    val signaturePath: String? = null,
    val invoiceTitleDefault: String = "TAX INVOICE",
    val invoiceFooterText: String = "Thank you for your business",
    val showLogo: Boolean = true,
    val showSignature: Boolean = true,
    val showBankDetails: Boolean = true,
    val showUpiQr: Boolean = true,
    val showTransportDetails: Boolean = true,
    val showGstBreakup: Boolean = true,
    val showHsnColumn: Boolean = true,
    val showAmountInWords: Boolean = true,
    val showTaxAmountInWords: Boolean = true,
    @ColumnInfo(name = "composition_scheme")
    val compositionScheme: Boolean = false,
    @ColumnInfo(name = "previous_fy_aggregate_turnover")
    val previousFyAggregateTurnover: Double = 0.0,
    val fyLabel: String = FinancialYearUtils.currentFinancialYearCode(),
    val termsAndConditions: String = DEFAULT_TERMS_AND_CONDITIONS,
    @ColumnInfo(name = "smtp_email")
    val smtpEmail: String = "",
    @ColumnInfo(name = "smtp_host")
    val smtpHost: String = "smtp.gmail.com",
    @ColumnInfo(name = "smtp_port")
    val smtpPort: String = "587",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "parties")
data class Party(
    @PrimaryKey val id: String, // UUID
    val name: String,
    val type: String, // "CUSTOMER", "SUPPLIER", "BOTH"
    val phone: String,
    val email: String,
    val address: String,
    val city: String,
    val state: String,
    val stateCode: String,
    val pin: String = "",
    val gstin: String?,
    val pan: String?,
    val openingBalance: Double,
    val balanceType: String, // "DR" or "CR"
    @ColumnInfo(name = "credit_limit")
    val creditLimit: Double = 0.0,
    @ColumnInfo(name = "credit_days")
    val creditDays: Int = 0,
    val notes: String = "",
    @ColumnInfo(name = "total_purchases_amount")
    val totalPurchasesAmount: Double = 0.0,
    @ColumnInfo(name = "total_transactions")
    val totalTransactions: Int = 0,
    @ColumnInfo(name = "first_transaction_date")
    val firstTransactionDate: String = "",
    @ColumnInfo(name = "last_transaction_date")
    val lastTransactionDate: String = "",
    @ColumnInfo(name = "loyalty_points")
    val loyaltyPoints: Int = 0,
    val birthday: String = "",
    val anniversary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String, // UUID
    val name: String,
    val hsnCode: String,
    val unit: String, // "PCS", "KG", "LTR", "MTR", "BOX", "BAG", "NOS"
    val saleRate: Double,
    val purchaseRate: Double,
    val gstRate: Double, // GST 2.0 slabs: 0, 5, 18, 40 (1.5/3 for precious metals)
    @ColumnInfo(name = "godown_id")
    val godownId: String = "",
    val openingStock: Double,
    @ColumnInfo(name = "current_stock")
    val currentStock: Double = 0.0,
    @ColumnInfo(name = "enable_stock_alert")
    val enableStockAlert: Boolean = false,
    @ColumnInfo(name = "low_stock_threshold")
    val lowStockThreshold: Double = 5.0,
    @ColumnInfo(name = "stock_unit")
    val stockUnit: String = "PCS",
    @ColumnInfo(name = "barcode_value")
    val barcodeValue: String = "",
    @ColumnInfo(name = "secondary_unit")
    val secondaryUnit: String = "",
    @ColumnInfo(name = "conversion_factor")
    val conversionFactor: Double = 1.0,
    val batchEnabled: Boolean = false,
    val batchNumber: String = "",
    val expiryEnabled: Boolean = false,
    val expiryDate: String = "",
    val serialEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vouchers",
    indices = [
        Index(value = ["financialYearCode"]),
        Index(value = ["financialYearCode", "date"]),
        Index(value = ["type", "financialYearCode", "date"]),
        Index(value = ["partyId"]),
        Index(
            name = "index_vouchers_type_fy_no",
            value = ["type", "financialYearCode", "voucherNo"],
            unique = true
        )
    ]
)
data class Voucher(
    @PrimaryKey val id: String, // UUID
    val voucherNo: String,
    val type: String, // "SALE", "PURCHASE", "SALE_RETURN", "PURCHASE_RETURN", "RECEIPT", "PAYMENT", "DEBIT_NOTE", "CREDIT_NOTE", "QUOTATION", "DELIVERY_CHALLAN", "JOURNAL", "BILLS_RECEIVABLE", "BILLS_PAYABLE", "INCOME", "EXPENSE", "INQUIRY", "SALES_ORDER", "PURCHASE_ORDER", "GOODS_RECEIPT_NOTE", "MATERIAL_NOTE", "REJECTION_NOTE", "PETTY_CASH", "PROFORMA"
    val date: Long,
    val partyId: String?,
    val narration: String,
    val taxableAmount: Double,
    val cgst: Double,
    val sgst: Double,
    val igst: Double,
    val roundOff: Double,
    val netAmount: Double,
    val paymentMode: String, // "CASH", "BANK", "CHEQUE", "UPI"
    val chequeNo: String?,
    val chequeDate: Long?,
    val bankName: String?,
    val isIgst: Boolean,
    val documentType: String = "",
    val additionalChargesJson: String = "[]",
    @ColumnInfo(name = "transport_name")
    val transporterName: String = "",
    @ColumnInfo(name = "transport_lr_no")
    val lrNo: String = "",
    val lrDate: Long = 0,
    @ColumnInfo(name = "transport_vehicle")
    val vehicleNo: String = "",
    @ColumnInfo(name = "transport_gstin")
    val transportGstin: String = "",
    val dispatchDocNo: String = "",
    val dispatchDocDate: Long = 0,
    @ColumnInfo(name = "transport_destination")
    val destination: String = "",
    val termsOfDelivery: String = "",
    val buyerOrderNo: String = "",
    val buyerOrderDate: Long = 0,
    @ColumnInfo(name = "eway_bill_no")
    val ewayBillNo: String = "",
    @ColumnInfo(name = "source_voucher_id")
    val sourceVoucherId: String = "",
    val referenceNo: String = "",
    val status: String, // "DRAFT", "POSTED"
    val receiptImagePath: String? = null,
    val attachmentPath: String? = null,
    val bankIfsc: String? = null,
    val bankAccountHolder: String? = null,
    val bankNameDetail: String? = null,
    val memoNumber: String? = null,
    val branchName: String? = null,
    val outstandingAmount: Double = 0.0,
    val financialYearCode: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis(),
    // Raw extension columns historically added by ensureVoucherExtensionColumns.
    // Declared here so Room's post-migration schema validation matches the real table.
    @ColumnInfo(name = "payment_mode")
    val rawPaymentMode: String = "",
    @ColumnInfo(name = "partial_amount_paid")
    val partialAmountPaid: Double = 0.0,
    @ColumnInfo(name = "partial_payment_submode")
    val partialPaymentSubmode: String = "",
    @ColumnInfo(name = "credit_due_date")
    val creditDueDate: String = "",
    @ColumnInfo(name = "reference_no")
    val rawReferenceNo: String = "",
    @ColumnInfo(name = "other_references")
    val otherReferences: String = "",
    @ColumnInfo(name = "remaining_credit_amount")
    val remainingCreditAmount: Double = 0.0,
    @ColumnInfo(name = "is_advance")
    val isAdvance: Boolean = false,
    @ColumnInfo(name = "advance_for")
    val advanceFor: String = ""
)

@Entity(
    tableName = "voucher_items",
    indices = [
        Index(value = ["voucherId"]),
        Index(value = ["productId"]),
        Index(value = ["financialYearCode"])
    ]
)
data class VoucherItem(
    @PrimaryKey val id: String, // UUID
    val voucherId: String,
    val productId: String,
    val productName: String,
    val hsnCode: String,
    val qty: Double,
    val unit: String,
    val rate: Double,
    val discount: Double,
    val discountType: String, // "PERCENT", "AMOUNT"
    val taxableAmount: Double,
    val gstRate: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double,
    @ColumnInfo(name = "godown_id")
    val godownId: String = "",
    @ColumnInfo(name = "source_item_id")
    val sourceItemId: String = "",
    @ColumnInfo(name = "batch_number")
    val batchNumber: String = "",
    @ColumnInfo(name = "expiry_date")
    val expiryDate: String = "",
    @ColumnInfo(name = "serial_number")
    val serialNumber: String = "",
    val financialYearCode: String = FinancialYearUtils.currentFinancialYearCode()
)

// Additional charges can be serialized into voucher.additionalChargesJson
data class AdditionalCharge(
    val label: String,
    val amount: Double,
    val isTaxable: Boolean,
    val gstRate: Double,
    val gstAmount: Double
)

data class JournalLine(
    val accountHead: String,
    val debit: Double,
    val credit: Double
)

@Entity(
    tableName = "journal_draft_lines",
    primaryKeys = ["voucherId", "position"]
)
data class JournalDraftLine(
    val voucherId: String,
    val position: Int,
    val accountHead: String,
    val debit: Double,
    val credit: Double
)

@Entity(
    tableName = "ledger_entries",
    indices = [
        Index(value = ["voucherId"]),
        Index(value = ["partyId"]),
        Index(value = ["financialYearCode"]),
        Index(value = ["financialYearCode", "date"]),
        Index(value = ["accountHead", "financialYearCode"])
    ]
)
data class LedgerEntry(
    @PrimaryKey val id: String, // UUID
    val accountHead: String, // e.g. "Sales Account", "Party Name", "CGST Payable", "Round Off Account", "Cash", "Bank"
    val partyId: String? = null, // NEW: FK reference to Party.id, populated when this entry represents a party's account. Null for non-party ledger heads (Sales, GST, Cash, Bank, etc).
    val voucherId: String = "",
    val date: Long = 0L,
    val debit: Double = 0.0,
    val credit: Double = 0.0,
    val narration: String = "",
    val financialYearCode: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis()
) {
    constructor(
        id: String,
        accountHead: String,
        voucherId: String,
        date: Long,
        debit: Double,
        credit: Double,
        narration: String,
        financialYearCode: String = FinancialYearUtils.currentFinancialYearCode(),
        createdAt: Long = System.currentTimeMillis()
    ) : this(
        id = id,
        accountHead = accountHead,
        partyId = null,
        voucherId = voucherId,
        date = date,
        debit = debit,
        credit = credit,
        narration = narration,
        financialYearCode = financialYearCode,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "bank_cash_transactions",
    indices = [
        Index(value = ["sourceVoucherId"]),
        Index(value = ["financialYearCode"]),
        Index(value = ["financialYearCode", "mode", "date"])
    ]
)
data class BankCashTransaction(
    @PrimaryKey val id: String, // UUID
    val type: String, // "RECEIPT", "PAYMENT"
    val mode: String, // "CASH", "BANK", "CHEQUE", "UPI", "NEFT", "RTGS", "IMPS"
    val amount: Double,
    val date: Long,
    val partyId: String?,
    val partyName: String?,
    val sourceVoucherId: String? = null,
    val narration: String,
    val chequeNo: String?,
    val chequeDate: Long?,
    val bankName: String?,
    val receiptImagePath: String? = null,
    val financialYearCode: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "receipt_allocations",
    indices = [
        Index(value = ["receiptId"]),
        Index(value = ["invoiceId"]),
        Index(value = ["financialYearCode"])
    ]
)
data class ReceiptAllocation(
    @PrimaryKey val id: String, // UUID
    val receiptId: String, // Voucher ID of RECEIPT or PAYMENT voucher
    val invoiceId: String, // Voucher ID of SALE or PURCHASE voucher
    val allocatedAmount: Double,
    val financialYearCode: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ledger_accounts",
    indices = [
        Index(value = ["partyId"]),
        Index(value = ["name"])
    ]
)
data class LedgerAccount(
    @PrimaryKey val id: String, // UUID
    val name: String,
    val groupName: String,
    val openingBalance: Double = 0.0,
    val balanceType: String = "DR", // "DR" or "CR"
    val isSystem: Int = 0, // 0=no, 1=yes
    val isParty: Int = 0, // 0=no, 1=yes
    val partyId: String? = null,
    val gstin: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bills_receivable",
    indices = [
        Index(value = ["voucherId"]),
        Index(value = ["partyId"]),
        Index(value = ["financialYearCode"])
    ]
)
data class BillReceivable(
    @PrimaryKey val id: String, // UUID
    val voucherId: String,
    val voucherNo: String?,
    val partyId: String,
    val partyName: String?,
    val billDate: Long,
    val dueDate: Long?,
    val originalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val outstandingAmount: Double = 0.0,
    val status: String = "UNPAID", // UNPAID / PARTIAL / PAID / OVERDUE
    val daysOverdue: Int = 0,
    val lastReminderDate: Long? = null,
    val financialYearCode: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "party_financial_year_balances",
    primaryKeys = ["partyId", "financialYearCode"],
    indices = [Index(value = ["financialYearCode"])]
)
data class PartyFinancialYearBalance(
    val partyId: String,
    val financialYearCode: String,
    val openingBalance: Double = 0.0,
    val balanceType: String = "DR",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "product_financial_year_balances",
    primaryKeys = ["productId", "financialYearCode"],
    indices = [Index(value = ["financialYearCode"])]
)
data class ProductFinancialYearBalance(
    val productId: String,
    val financialYearCode: String,
    val openingStock: Double = 0.0,
    val openingStockValue: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ledger_account_financial_year_balances",
    primaryKeys = ["accountId", "financialYearCode"],
    indices = [Index(value = ["financialYearCode"])]
)
data class LedgerAccountFinancialYearBalance(
    val accountId: String,
    val financialYearCode: String,
    val openingBalance: Double = 0.0,
    val balanceType: String = "DR",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "financial_year_audit_logs")
data class FinancialYearAuditLog(
    @PrimaryKey val id: String,
    val action: String,
    val financialYearCode: String,
    val targetFinancialYearCode: String? = null,
    val detailsJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "godowns",
    indices = [Index(value = ["name"])]
)
data class Godown(
    @PrimaryKey val id: String, // UUID
    val name: String,
    val address: String = "",
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["fyLabel", "date"])]
)
data class Expense(
    @PrimaryKey val id: String,
    val date: Long,
    val category: String,
    val description: String = "",
    val amount: Double,
    val paymentMode: String = "CASH",
    val referenceNo: String = "",
    val attachmentPath: String = "",
    val voucherNo: String = "",
    val fyLabel: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "incomes",
    indices = [Index(value = ["fyLabel", "date"])]
)
data class Income(
    @PrimaryKey val id: String,
    val date: Long,
    val category: String,
    val description: String = "",
    val amount: Double,
    val paymentMode: String = "CASH",
    val referenceNo: String = "",
    val attachmentPath: String = "",
    val voucherNo: String = "",
    val fyLabel: String = FinancialYearUtils.currentFinancialYearCode(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "email_accounts")
data class EmailAccount(
    @PrimaryKey val accountId: String,
    val gmailAddress: String,
    val oauthStatus: String = "ACTIVE",
    val tokenReference: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "email_automation_rules")
data class EmailAutomationRule(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val customerEmail: String,
    val schedule: String = "09:00",
    val frequency: String = "DAILY",
    val template: String = "",
    val enabled: Boolean = true,
    val subject: String = "",
    val sendMode: String = "IMMEDIATELY",
    val sendHour: Int = 9,
    val sendMinute: Int = 0,
    val sendAmPm: String = "AM",
    val dueAmount: Double = 0.0,
    val dueDateLabel: String = "",
    val invoiceReference: String = "",
    val transactionReference: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "email_history")
data class EmailHistory(
    @PrimaryKey val id: String,
    val recipient: String,
    val subject: String,
    val timestamp: Long,
    val status: String,
    val attachment: String? = null,
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class VoucherSaveExtras(
    val partialAmountPaid: Double = 0.0,
    val partialPaymentSubmode: String = "",
    val creditDueDate: String = "",
    val remainingCreditAmount: Double = 0.0,
    val isAdvance: Boolean = false,
    val advanceFor: String = "",
    val referenceNo: String = "",
    val otherReferences: String = ""
)

const val DEFAULT_TERMS_AND_CONDITIONS: String =
    "1. Delay in payment beyond the agreed credit period will attract interest @ 24% p.a.\n" +
            "2. Goods once sold will not be taken back.\n" +
            "3. Subject to local jurisdiction only."
