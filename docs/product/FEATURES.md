# FEATURES.md — Mavo

> Last updated: 2026-12-30

Status key: ✅ Done · 🟡 Partial · 📋 Planned

## Billing & Invoicing

| Feature | Status | Notes |
|---------|--------|-------|
| Sale voucher (Tax Invoice) | ✅ | Auto CGST/SGST/IGST based on state code comparison |
| Purchase voucher | ✅ | |
| Sale Return | ✅ | Reverses stock and ledger entries |
| Purchase Return | ✅ | |
| Receipt voucher | ✅ | Payment received from party |
| Payment voucher | ✅ | Payment made to party |
| Debit Note | ✅ | Posts to ledger accounts |
| Credit Note | ✅ | Posts to ledger accounts |
| Quotation | ✅ | Non-posting voucher |
| Proforma Invoice | ✅ | Non-posting voucher |
| Delivery Challan | ✅ | |
| Journal Entry | ✅ | Multi-line DR/CR; unposted rows persist with draft vouchers |
| Bills Receivable / Payable | ✅ | Auto-created from sale/purchase vouchers |
| Sales Order | ✅ | |
| Purchase Order | ✅ | |
| Goods Receipt Note | ✅ | |
| Material Note | ✅ | |
| Rejection Note | ✅ | |
| Petty Cash | ✅ | |
| Income voucher | ✅ | Full voucher type; category, payment account, description, and amount in the phone wizard |
| Expense voucher | ✅ | Full voucher type; category, payment account, description, and amount in the phone wizard |
| Quick Sale (counter sale) | 🟡 | Screen exists, minimal implementation |
| Additional charges on vouchers | ✅ | JSON-serialized in voucher |
| Transport details on vouchers | ✅ | Transporter name, LR no, vehicle, GSTIN, destination |
| Round-off calculation | ✅ | Automatic |
| Voucher numbering (auto-increment) | ✅ | Per type, per FY |
| Voucher draft / posted status | ✅ | Save Draft is available throughout the new phone wizard; draft data is stored without ledger, bank/cash, or stock posting |
| Voucher entry 3-step wizard | ✅ | Details → Items → Review for every voucher type on phones; edit opens as a single page with an "EDITING" header |
| Discount (percent / amount) | ✅ | Per line item |
| Voucher detail screen | ✅ | Zero summary with totals, line items, Edit/Share/PDF/Print actions (phones) |
| Multi-select batch actions | ✅ | Black selection bar: Select/Deselect all, CSV/Excel export, delete (phones) |
| Delete with reversal stats | ✅ | Bottom sheet shows voucher count, ledger entries reversed, total value |

## Party & Ledger Management

| Feature                                      | Status | Notes                                                                                                                                                                                                                                     |
|----------------------------------------------|--------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Party CRUD (Customer / Supplier / Both)      | ✅     |                                                                                                                                                                                                                                           |
| Party detail view with transaction history   | ✅     |                                                                                                                                                                                                                                           |
| Running balance per party                    | ✅     | DR/CR with FY-wise opening balances                                                                                                                                                                                                       |
| Credit limit and credit days                 | ✅     |                                                                                                                                                                                                                                           |
| Loyalty points, birthday, anniversary        | ✅     | Fields present, not used in logic                                                                                                                                                                                                         |
| Ledger accounts (chart of accounts)          | ✅     | System + user-created; the Chart of Accounts menu opens "Ledger accounts" as a grouped list (group headers, tap to view, pencil to edit). The menu cards themselves (Ledger accounts / Godowns) are report-style cards in a 2-column grid |
| Ledger entries (double-entry)                | ✅     | Auto-posted from vouchers                                                                                                                                                                                                                 |
| FY-wise party balance carry-forward          | ✅     |                                                                                                                                                                                                                                           |
| FY-wise ledger account balance carry-forward | ✅     |                                                                                                                                                                                                                                           |
| Receipt allocation against invoices          | ✅     |                                                                                                                                                                                                                                           |
| Outstanding amount tracking                  | ✅     |                                                                                                                                                                                                                                           |

## Inventory / Products

| Feature                                           | Status | Notes                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
|---------------------------------------------------|--------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Product CRUD                                      | ✅     | Zero "New Product" entry form (phones)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| HSN code lookup (built-in database)               | ✅     | `HsnCatalog.kt` (`HsnLookup` / `SacLookup`); Search HSN/SAC dialog with keyword search + Use-code confirm; typing a product/service name also auto-fills the code                                                                                                                                                                                                                                                                                                                                                      |
| Godowns / warehouses                              | ✅     | Chart of Accounts → Godowns/Warehouses: add/edit (with "make default" checkbox — first godown is default, exactly one default at a time), tap a card to see its items, long-press for multi-select (Select all, Edit single, Delete via bottom sheet with bulk progress bar; items move to the default godown). Products and voucher items carry a godown; fresh installs seed one "Main Godown". Shown as a list of rows inside its own screen (the 2-column report-card grid is on the Chart of Accounts menu cards) |
| Stock tracking (current stock)                    | ✅     | Updated on voucher post                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| Low stock alerts                                  | ✅     | Configurable threshold                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| Low & Out of Stock alert screen                   | ✅     | From Dashboard alert or Products banner; Reorder / Create purchase order opens a Purchase voucher                                                                                                                                                                                                                                                                                                                                                                                                                      |
| Multiple units (PCS, KG, LTR, MTR, BOX, BAG, NOS) | ✅     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| Secondary unit + conversion factor                | ✅     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| Barcode value field                               | ✅     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| Batch number / expiry date fields                 | ✅     | Fields present                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Stock report                                      | ✅     | Stock Summary: SKU / stock value / low-out stats, search toggle, filter chips, status pills                                                                                                                                                                                                                                                                                                                                                                                                                            |
| FY-wise product stock carry-forward               | ✅     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |

## Services (service businesses)

| Feature                               | Status | Notes                                                                                                                                                                                                                     |
|---------------------------------------|--------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Service catalog (instead of products) | ✅     | Businesses selling services get Services instead of Products; no stock, purchase price or godown                                                                                                                          |
| New Service screen                    | ✅     | Plain on-canvas form — service name, SAC code, sale price only (no extra card/heading blocks); typing a name auto-fills the SAC code from the built-in catalog (`SacLookup`), manual entry and SAC search still available |

## Bank & Cash

| Feature | Status | Notes |
|---------|--------|-------|
| Cash transactions | ✅ | |
| Bank transactions (NEFT, RTGS, IMPS, cheque, UPI) | ✅ | |
| Auto-linked to voucher (sourceVoucherId) | ✅ | |
| Receipt image attachment | ✅ | |

## Expenses & Incomes

| Feature | Status | Notes |
|---------|--------|-------|
| Expense logging with categories | ✅ | Separate from trading vouchers; tap a row to view, edit, or delete (2026-12-14) |
| Income logging with categories | ✅ | |
| Attachment support | ✅ | |
| FY-scoped | ✅ | |

## Reports

| Feature                                                                | Status | Notes                                                                                                                                                                                                                                              |
|------------------------------------------------------------------------|--------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Business reports (sales, purchases, P&L, balance sheet, trial balance) | ✅     |                                                                                                                                                                                                                                                    |
| Monthly analytics on report cards                                      | ✅     | **Tablet only:** report cards show the yearly figure plus a bar chart of all 12 months of the current financial year (Apr–Mar), zero-filled so every month is present. Phone report cards show no analytics (title, description, View Report only) |
| Stock report                                                           | ✅     | Stock Summary (Zero restyle)                                                                                                                                                                                                                       |
| Day book                                                               | ✅     |                                                                                                                                                                                                                                                    |
| Party-wise reports                                                     | ✅     |                                                                                                                                                                                                                                                    |
| GST summary                                                            | ✅     |                                                                                                                                                                                                                                                    |
| Aging / overdue reports                                                | ✅     |                                                                                                                                                                                                                                                    |

## Camera / Scanning

| Feature | Status | Notes |
|---------|--------|-------|
| Barcode scanning (ML Kit) | ✅ | CameraX integration |
| OCR text recognition (ML Kit) | ✅ | For purchase bills |
| OCR-based auto data extraction | 📋 | Planned |

## Email & Communication

| Feature | Status | Notes |
|---------|--------|-------|
| Email composer (JavaMail) | 📋 Planned | Not implemented: no sender exists; sharing uses system share intents |
| Google OAuth email account linking | 📋 Planned | Not implemented |
| Email automation rules per customer | 📋 Planned | Schema tables exist, no UI or worker |
| Email reminders (WorkManager) | 📋 Planned | Not implemented (no WorkManager dependency) |
| Email history log | 📋 Planned | Schema table exists, never written |

## Invoice / Document Generation

| Feature | Status | Notes |
|---------|--------|-------|
| PDF invoice generation (HTML → WebView → PDF) | ✅ | `InvoiceGenerator.kt` |
| Configurable invoice layout | ✅ | Logo, signature, bank details, UPI QR, terms |
| CSV + Excel export / import (with dedupe/merge) | ✅ | `CsvTransferManager.kt`, `XlsxSupport.kt`; vouchers, items, parties, products, ledgers + report sheets; imports post like manual entry |

## UI / Theme

| Feature | Status | Notes |
|---------|--------|-------|
| Single MAVO light theme (legacy names Zero/Saffron/Slate/Ledger/Night all map to it) | ✅ | Material 3 |
| Dark mode toggle | ✅ | Settings → Dark Mode; light stays the default |
| Skeleton loading states | ✅ | |
| Premium motion system (transitions, press feedback) | ✅ | |
| Splash screen | ✅ | AndroidX SplashScreen; Zero restyle: dark icon tile + "Mavo" wordmark on light bg |
| Initialising screen | ✅ | DB init + setup-status gate: Zero logo tile, "INITIALIZING", progress bar |
| Progress tracker (dashboard KPI) | ✅ | Configurable metric/period/target |

## Financial Year Management

| Feature | Status | Notes |
|---------|--------|-------|
| FY creation and switching | ✅ | Settings → Financial Year → Switch financial year (inline start-year field, Save changes) |
| FY close / lock | ✅ | Settings → Financial Year → Close current books: confirm dialog, locks source year, auto-advances active year |
| Balance carry-forward (parties, products, ledger accounts) | ✅ | |
| Audit log for FY transitions | ✅ | Viewable at Settings → Data Management → Audit log |

## Data Management

| Feature                             | Status                 | Notes                                                                                                                                                                                                                                                                                                                          |
|-------------------------------------|------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Setup screen (first-run onboarding) | ✅                     | 3 steps: Basic details, Where you are, Tax & bank                                                                                                                                                                                                                                                                              |
| First-run wizard                    | ✅                     | Onboarding ×2 → Terms page → permission → 3 setup steps (`FirstRunFlow.kt`), Zero restyle                                                                                                                                                                                                                                      |
| Terms & privacy consent             | ✅                     | Terms page: document rows + agreement checkbox gates the wizard until accepted                                                                                                                                                                                                                                                 |
| Location permission step            | ✅                     | Optional GST state code auto-detect; skippable                                                                                                                                                                                                                                                                                 |
| Business type & selling type        | ✅                     | Manufacturer/Wholesaler/Retailer · Products/Services                                                                                                                                                                                                                                                                           |
| Settings screen                     | ✅                     | Zero-style grouped menu: Profile & master data, Appearance, Financial, Data sections                                                                                                                                                                                                                                           |
| Data management screen              | ✅                     | Settings → Data Management: DB size/records, backup (.db/Excel/CSV), restore, CSV/Excel export/import with progress + summary (imports update ledger, receivables, stock and KPIs), hold-to-delete danger zone (4s red fill; deletes all business data including godowns/warehouses; keeps profile/settings), audit log viewer |
| Search clear button                 | ✅                     | Every search field in the app shows a ✕ button whenever text is entered, clearing the search in one tap; bottom search bars (Products, Godowns, ledgers) stay above the keyboard while typing                                                                                                                                 |
| Voucher list chrome                 | ✅                     | Mobile voucher header, segmented tabs and Filter/Sort row stay pinned at the top; only the voucher list scrolls                                                                                                                                                                                                                |
| Scrollbars                          | 🚫 Hidden (2026-12-31) | No scrollbar thumb is shown anywhere in the UI. The shared modifiers (`lazyListScrollbar` / `lazyGridScrollbar` / `verticalListScrollbar` in `Controls.kt`, on-top + draggable implementations) remain in code but are unwired from every screen                                                                               |
| In-app changelog (What's New)       | ✅                     | Reads from `changelog.json`                                                                                                                                                                                                                                                                                                    |
| Version display                     | ✅                     | From `BuildConfig.VERSION_NAME`                                                                                                                                                                                                                                                                                                |
