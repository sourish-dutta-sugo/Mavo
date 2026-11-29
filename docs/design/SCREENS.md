# SCREENS.md — Mavo

> Last updated: 2026-11-04

All screens share the 60% Peach Paper canvas (`#F6E0CF`). Content sits on opaque paper cards (`#FAF0E6`) with Aubergine Ink text (`#3A263A`) and 10% Mango Punch accents (`#F2A83B`). Theme selection uses the canonical Mavo Loop theme system.

---

## Navigation Structure

```
App Launch
  ├─ SplashScreen (Mavo logo & wordmark on Peach Paper canvas)
  ├─ Initialising (Database migration check & setup status verification)
  ├─ (no profile) → FirstRunFlow wizard
  │     Onboarding 1 → Onboarding 2 (pager dots, pill Next)
  │       → Terms & Privacy page (agree checkbox + document rows) → Location permission
  │       → Setup 1 "Basic details" → Setup 2 "Where you are" → Setup 3 "Tax & bank"
  │       → Dashboard
  └─ (has profile) → PIN lock (if enabled) → Dashboard
```

The setup wizard is executed inline in `MainActivity.kt` based on profile availability. System Back navigates backward through wizard steps.

---

## Adaptive Top-Level Navigation

| Window Size Class | Navigation Pattern | Destinations |
|-------------------|--------------------|--------------|
| Compact (`width < 600dp`) | Material 3 Bottom Navigation Bar | Home, Vouchers, Parties, More, New Sale |
| Medium / Expanded (`width >= 600dp`) | Material 3 Navigation Rail (88dp) | Home, Vouchers, Parties, More; New Sale FAB |

The navigation shell is visible only on top-level destinations. It is hidden during onboarding, PIN entry, and full-screen document editors.

---

## Full Screen Map & File Hierarchy

Each major feature screen uses a thin router file in `ui/screens/` that delegates based on window width to dedicated `mobile/Mobile<Screen>.kt` or `tablet/Tablet<Screen>.kt` implementations, sharing state and models in `common/`.

| Screen Router File | Mobile Implementation | Tablet Implementation | Route | Purpose | Entry From |
|--------------------|-----------------------|-----------------------|-------|---------|------------|
| `SplashScreen.kt` | `mobile/MobileSplashScreen.kt` | `tablet/TabletSplashScreen.kt` | (initial) | App logo & brand splash screen | App launch |
| `DashboardScreen.kt` | `mobile/MobileDashboardScreen.kt` | `tablet/TabletDashboardScreen.kt` | `dashboard` | Action-first daily workspace with bento metrics, stock alerts, and recent vouchers | Shell (Home) |
| `VouchersScreen.kt` | `mobile/MobileVouchersScreen.kt` | `tablet/TabletVouchersScreen.kt` | `vouchers` | Searchable, filterable list of vouchers with multi-select, export, and delete | Shell (Vouchers) |
| `PartiesScreen.kt` | `mobile/MobilePartiesScreen.kt` | `tablet/TabletPartiesScreen.kt` | `parties` | Customer & supplier directory with CRUD and outstanding balance tracking | Shell (Parties) |
| `SettingsScreen.kt` | `mobile/MobileSettingsScreen.kt` | `tablet/TabletSettingsScreen.kt` | `settings` | More menu hub for Products, Reports, Ledger, Bank & Cash, Expenses, and Settings | Shell (More) |
| `ProductsScreen.kt` | `mobile/MobileProductsScreen.kt` | `tablet/TabletProductsScreen.kt` | `products` | Inventory product catalog with stock status, low-stock alerts, and CRUD | Settings → Products |
| `ReportsScreen.kt` | `mobile/MobileReportsScreen.kt` | `tablet/TabletReportsScreen.kt` | `reports` | Financial & business reports (Trial Balance, P&L, Balance Sheet, Aged Receivables) | Settings → Reports |
| `BankCashScreen.kt` | `mobile/MobileBankCashScreen.kt` | `tablet/TabletBankCashScreen.kt` | `bank_cash` | Cash & bank registers, transaction logs, and entry dialogs | Settings → Bank & Cash |
| `LedgerScreens.kt` | `mobile/MobileLedgerScreens.kt` | `tablet/TabletLedgerScreens.kt` | `expenses` | Expense & Income ledger tracking and category breakdowns | Settings → Expenses |
| `InvoiceScreen.kt` | `mobile/MobileInvoiceScreen.kt` | `tablet/TabletInvoiceScreen.kt` | `invoice/{voucherId}` | Printable invoice preview with PDF export, email, and print capabilities | Vouchers / NewVoucher |
| `BillingScreen.kt` | (feature/billing package) | (feature/billing package) | `counter_sale` | Material 3 counter sale with product search and split product/cart pane on tablets | Dashboard quick action |
| `NewVoucherScreen.kt` | (inline wizard router) | (inline wizard router) | `new_voucher?voucherId={id}` | 3-step wizard for creating or editing vouchers of any type (Sale, Purchase, Receipt, etc.) | Dashboard / Vouchers |
| `LowStockScreen.kt` | `lowstock` | `lowstock` | `lowstock` | Inventory alert screen listing products below low-stock threshold | Products / Dashboard |
| `StockReportScreen.kt` | (inline in Reports) | (inline in Reports) | `stock_report` | Detailed SKU stock value summary, low/out chips, and CSV export | ReportsScreen |
| `VoucherDetailScreen.kt` | `voucher_detail/{voucherId}` | `voucher_detail/{voucherId}` | `voucher_detail/{voucherId}` | Complete summary of a posted or draft voucher with line items and actions | Vouchers row tap |
| `LedgerListScreen.kt` | `ledger_books` | `ledger_books` | `ledger_books` | Chart of accounts list and FY-scoped ledger balances | Settings → Ledger |

---

## Navigation Flow Diagram

```mermaid
graph TD
    A["App Launch"] --> B["SplashScreen"]
    B --> I["Initialising (DB & Setup Status)"]
    I -->|no profile| W1["FirstRunFlow: Onboarding 1-2"]
    W1 --> W2["Terms & Privacy Page"]
    W2 --> W3["Location Permission"]
    W3 --> W4["Setup 1: Basic Business Details"]
    W4 --> W5["Setup 2: Location & GST Toggle"]
    W5 --> W6["Setup 3: Tax & Bank Details"]
    W6 --> D["DashboardScreen"]
    I -->|has profile| P["PIN Lock (if enabled)"]
    P --> D
    D --> E["VouchersScreen"]
    D --> F["PartiesScreen"]
    D --> G["SettingsScreen"]
    G --> H["ProductsScreen"]
    H --> LS["LowStockScreen"]
    D -->|stock alert| LS
    D --> I2["ReportsScreen"]
    D --> J["BankCashScreen"]
    D --> K["LedgerScreens (Expenses/Income)"]
    D --> L["LedgerListScreen"]
    D --> M["BillingScreen (Counter Sale)"]
    E --> VD["VoucherDetailScreen"]
    VD --> N["NewVoucherScreen"]
    VD --> O["InvoiceScreen"]
    N --> O
```
