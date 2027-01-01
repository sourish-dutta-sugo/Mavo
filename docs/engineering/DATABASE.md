# DATABASE.md — Mavo

> Last updated: 2026-12-30  
> DB file: `Mavo.db` (SQLite via Room)  
> Current schema version: **19** (in `AppDatabase.kt`, `Database.kt`)

## Version Tracking & Migration Helper

| Concept           | Where Defined                               | Current Value |
|-------------------|---------------------------------------------|---------------|
| App version       | `app/build.gradle.kts` → `versionName`      | `0.0.01`      |
| DB schema version | `AppDatabase.kt` → `@Database(version = N)` | `19`          |

**Legacy DB File Migration:** `migrateLegacyDbFiles()` checks `context.databasesDir` on launch. If `ZeroBook.db` (pre-rebrand file) exists and `Mavo.db` does not, it safely copies `ZeroBook.db` (and `-shm`, `-wal` files) to `Mavo.db` before Room opens the database.

---

## Database Entities (22 Tables)

All entities are defined in `com.mavo.app.data.Models.kt` and registered in `@Database` in
`Database.kt` (`AppDatabase`).

### 1. `financial_years` (`FinancialYear`)
- **PK:** `code` (TEXT, e.g., "2025-2026")
- **Columns:** `startDate` (INTEGER epoch ms), `endDate` (INTEGER epoch ms), `isClosed` (INTEGER boolean), `isLocked` (INTEGER boolean), `sourceFinancialYearCode` (TEXT nullable), `createdAt` (INTEGER), `closedAt` (INTEGER nullable), `lockedAt` (INTEGER nullable)

### 2. `business_profile` (`BusinessProfile`)
- **PK:** `id` (INTEGER, singleton row = 1)
- **Columns:** `businessName`, `ownerName`, `address`, `city`, `state`, `pin`, `phone`, `alt_phone`,
  `email`, `business_type` (Manufacturer/Wholesaler/Retailer), `selling_type` (Products/Services),
  `gstin`, `pan`, `stateCode`, `bankName`, `accountNo`, `ifsc`, `bank_branch`, `upiId`, `upiPhone`,
  `logoPath` (nullable), `signaturePath` (nullable), `invoiceTitleDefault` ("TAX INVOICE"),
  `invoiceFooterText`, `show*` (8 boolean display toggles), `fyLabel`, `termsAndConditions`,
  `smtp_email`, `smtp_host`, `smtp_port`, `compositionScheme`, `previousFyAggregateTurnover`,
  `createdAt` (`smtp_password` was dropped in schema 17; composition scheme and previous-FY
  turnover columns are still stored but are no longer shown in the Bank & Tax UI as of 2026-12-30)

### 3. `parties` (`Party`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `name`, `type` (CUSTOMER/SUPPLIER/BOTH), `phone`, `email`, `address`, `city`, `state`, `stateCode`, `pin`, `gstin`, `pan`, `openingBalance` (REAL), `balanceType` (DR/CR), `credit_limit` (REAL), `credit_days` (INTEGER), `notes`, `total_purchases_amount`, `total_transactions`, `first_transaction_date`, `last_transaction_date`, `loyalty_points`, `birthday`, `anniversary`, `createdAt`

### 4. `party_financial_year_balances` (`PartyFinancialYearBalance`)
- **PK:** `(partyId, financialYearCode)`
- **Columns:** `partyId`, `financialYearCode`, `openingBalance`, `balanceType`, `createdAt`, `updatedAt`

### 5. `products` (`Product`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `name`, `hsnCode`, `unit` (PCS/KG/LTR/MTR/BOX/BAG/NOS), `saleRate`, `purchaseRate`,
  `gstRate`, `godown_id` (FK to `godowns`, blank = default godown), `openingStock`, `current_stock`,
  `enable_stock_alert`, `low_stock_threshold` (default 5.0), `stock_unit`, `barcode_value`,
  `secondary_unit`, `conversion_factor`, `batchEnabled`, `batchNumber`, `expiryEnabled`,
  `expiryDate`, `serialEnabled`, `createdAt`

### 6. `product_financial_year_balances` (`ProductFinancialYearBalance`)
- **PK:** `(productId, financialYearCode)`
- **Columns:** `productId`, `financialYearCode`, `openingStock`, `createdAt`, `updatedAt`

### 7. `vouchers` (`Voucher`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `voucherNo`, `type` (23 types: SALE, PURCHASE, RECEIPT, PAYMENT, JOURNAL, CONTRA, INVOICE, CREDIT_NOTE, DEBIT_NOTE, EXPENSE, INCOME, etc.), `date` (INTEGER epoch ms), `partyId` (nullable FK), `narration`, `taxableAmount`, `cgst`, `sgst`, `igst`, `roundOff`, `netAmount`, `paymentMode` (CASH/BANK/CHEQUE/UPI), `chequeNo`, `chequeDate`, `bankName`, `isIgst` (boolean), `documentType`, `additionalChargesJson`, `transport_*` (name, vehicle, LR no, GSTIN, destination), `dispatch_*`, `buyer_*`, `reference_*`, `status` (DRAFT/POSTED), `receiptImagePath`, `attachmentPath`, `bank details` (IFSC, holder, name, branch), `memoNumber`, `outstandingAmount`, `financialYearCode`, `createdAt`

### 8. `voucher_items` (`VoucherItem`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `voucherId` (FK), `productId`, `productName`, `hsnCode`, `qty`, `unit`, `rate`,
  `discount`, `discountType` (PERCENT/AMOUNT), `taxableAmount`, `gstRate`, `cgstAmount`,
  `sgstAmount`, `igstAmount`, `totalAmount`, `godown_id`, `source_item_id`, `batch_number`,
  `expiry_date`, `serial_number`, `financialYearCode`

### 9. `journal_draft_lines` (`JournalDraftLine`)
- **PK:** `(voucherId, position)`
- **Columns:** `voucherId`, `position`, `accountHead`, `debit`, `credit`

### 10. `ledger_entries` (`LedgerEntry`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `accountHead`, `partyId` (nullable FK), `voucherId` (FK), `date`, `debit`, `credit`, `narration`, `financialYearCode`, `createdAt`

### 11. `bank_cash_transactions` (`BankCashTransaction`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `type` (RECEIPT/PAYMENT), `mode` (CASH/BANK/CHEQUE/UPI/NEFT/RTGS/IMPS), `amount`, `date`, `partyId`, `partyName`, `sourceVoucherId` (nullable FK), `narration`, `chequeNo`, `chequeDate`, `bankName`, `receiptImagePath`, `financialYearCode`, `createdAt`

### 12. `receipt_allocations` (`ReceiptAllocation`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `receiptId` (FK), `invoiceId` (FK), `allocatedAmount`, `financialYearCode`, `createdAt`

### 13. `ledger_accounts` (`LedgerAccount`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `name`, `groupName`, `openingBalance`, `balanceType` (DR/CR), `isSystem` (0/1), `isParty` (0/1), `partyId` (nullable FK), `gstin`, `phone`, `email`, `address`, `createdAt`

### 14. `ledger_account_financial_year_balances` (`LedgerAccountFinancialYearBalance`)
- **PK:** `(accountId, financialYearCode)`
- **Columns:** `accountId`, `financialYearCode`, `openingBalance`, `balanceType`, `createdAt`, `updatedAt`

### 15. `bills_receivable` (`BillReceivable`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `voucherId`, `voucherNo`, `partyId`, `partyName`, `billDate`, `dueDate`, `originalAmount`, `paidAmount`, `outstandingAmount`, `status` (UNPAID/PARTIAL/PAID/OVERDUE), `daysOverdue`, `lastReminderDate`, `financialYearCode`, `createdAt`

### 16. `financial_year_audit_logs` (`FinancialYearAuditLog`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `action`, `financialYearCode`, `targetFinancialYearCode`, `detailsJson`, `createdAt`

### 17. `expenses` (`Expense`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `date`, `category`, `description`, `amount`, `paymentMode`, `referenceNo`, `attachmentPath`, `voucherNo`, `fyLabel`, `createdAt`

### 18. `incomes` (`Income`)
- **PK:** `id` (TEXT UUID)
- **Columns:** `date`, `category`, `description`, `amount`, `paymentMode`, `referenceNo`, `attachmentPath`, `voucherNo`, `fyLabel`, `createdAt`

### 19. `email_accounts` (`EmailAccount`)
- **PK:** `accountId` (TEXT)
- **Columns:** `gmailAddress`, `oauthStatus`, `tokenReference`

### 20. `email_automation_rules` (`EmailAutomationRule`)
- **PK:** `id` (TEXT)
- **Columns:** `customerId`, `schedule`, `frequency`, `template`, `enabled`

### 21. `email_history` (`EmailHistory`)
- **PK:** `id` (TEXT)
- **Columns:** `recipient`, `subject`, `timestamp`, `status`, `attachment`, `details`

### 22. `godowns` (`Godown`)

- **PK:** `id` (TEXT UUID; seeded default row id is `default-godown`)
- **Columns:** `name`, `address`, `is_default` (INTEGER boolean; at most one row true — enforced in
  `AppRepository.insertGodown`), `createdAt`
- **Notes:** Products and voucher items reference a godown via `godown_id`. A fresh install gets one
  seeded "Main Godown" (`ensureDefaultGodown()`). Deleting a godown moves its products to the
  default godown. "Delete all app data" (`deleteAllBusinessData`) deletes every row in this table
  along with all other business tables.

---

## Defensive Schema Execution (`Migrations.kt`)

Room schema integrity is guarded by defensive SQL helpers (`ensureVoucherExtensionColumns` and `ensureBusinessProfileExtensionColumns`) that query `PRAGMA table_info` before attempting `ALTER TABLE`.
- Prevents crashes when columns already exist.
- Executes safely on both database creation (`onCreate`) and open (`onOpen`).
- Never destroys existing user data (`fallbackToDestructiveMigration` is forbidden).
