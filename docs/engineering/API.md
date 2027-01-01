# API.md — Mavo (Services & Internal APIs)

> Last updated: 2026-12-30

Mavo is an **offline-first local application** with no backend server dependency. All data is persisted locally in Room SQLite database (`Mavo.db`). This document details internal services, background workers, PDF document generators, and hardware/system integration modules.

---

## Document & Invoice Generation Services

### 1. Invoice & PDF Engine
- **Files:** `services/InvoicePdf.kt` & `android/print/PrintResultCallbackBridge.java`
- **Method:** Builds responsive HTML strings in Kotlin → loads into an Android WebView → writes PDF file via `PrintResultCallbackBridge` (`PrintDocumentAdapter` bridge).
- **Input:** `Voucher` + list of `VoucherItem` + `BusinessProfile`
- **Output:** PDF file stored on device external/internal storage ready for printing or sharing.
- **Print:** streams the generated PDF file via `PdfFilePrintAdapter` (`PdfRenderer` page count, bytes copied in `onWrite`). Printing from a detached WebView adapter was removed 2026-12-14 — destroying that WebView right after `PrintManager.print` made the spooler fail every job ("Sorry, that didn't work").
- **Features:** Business logo, signature, bank account details, UPI QR code, transport details, GST breakdown (CGST+SGST or IGST), HSN summary table, total amounts in words, custom terms & conditions.

### 2. Document Generator Registry (`services/InvoiceTemplates.kt`)
- **Registry:** `DocumentGeneratorRegistry` & `DocumentType` inside `services/InvoiceTemplates.kt`
- **Generators (all inside `services/InvoiceTemplates.kt`):**
  - `TaxInvoiceGenerator`: Standard Tax Invoice documents.
  - `CreditNoteGenerator`: Credit Note documents.
  - `DeliveryChallanGenerator`: Delivery Challan transport documents.
  - `ProFormaInvoiceGenerator`: Pro-Forma Invoice quotes.
  - `QuotationGenerator`: Business Quotations.
  - `SalesOrderGenerator`: Sales Order documents.
- **Shared Component Engine:** `DocumentHtmlComponents` (renders unified HTML headers, customer blocks, line item tables, tax summary cards, and footers).

---

## Data Transfer & File Export Services

### 1. CSV / Excel Transfer Manager
- **Files:** `services/DataTransfer.kt` (`CsvTransferManager`, `XlsxSupport`, `ExportStorageManager`)
- **Export:** User picks a format (`TransferFormat`): CSV writes one streamed file per table; Excel writes one .xlsx workbook via `XlsxSupport`, a dependency-free zip+SAX reader/writer (inline strings, numeric cells, shared-string reading). Sheets: Vouchers, Voucher Items, Parties, Products, Ledger, Ledger Accounts, then report-only sheets named `Report …` (Sales by Day, Purchases by Day, Receivables, Payables, Stock Summary). Streaming goes through `ExportStorageManager.exportStream`. CSV cells that could execute as spreadsheet formulas are tab-prefixed (OWASP CSV-injection mitigation); plain numbers are untouched.
- **Import:** Picker offers only CSV/XLSX MIME types; content is validated again by magic bytes, so PDF/RTF/binary files and old `.xls` are rejected with a clear message. Text decoding handles UTF-8 (BOM or not), UTF-16 with BOM, and a Windows-1252/ISO-8859-1 fallback; the CSV delimiter (comma, semicolon, tab, pipe) is sniffed from the header line. Every sheet is header-detected by synonym mapping (`TransferParsing` normalizes headers, amounts ₹/,/(negatives), and dates ISO/dd-MM-yyyy/dd/MM/yyyy/Excel serials), title rows above the header are skipped, and tables import masters-first (parties → products → ledger accounts → vouchers → voucher items → ledger entries) under a progress callback. Consolidation: parties dedupe by GSTIN/phone/name (blank fields only filled = "merged"), products/ledger accounts by name, vouchers by number in the current FY, voucher items by voucher+product+qty+rate, ledger entries by account+date+amounts+ref; parties/products named only in vouchers are created. Vouchers are saved through `AppRepository.saveAndPostVoucher`, so the same side effects as manual entry follow (ledger entries, bills receivable, cash/bank rows, stock, party analytics); ledger rows belonging to a voucher posted in the same run are skipped to avoid double counting. Sheets named `Report …` are export-only and ignored on import. Progress totals are row counts; the workbook is held in memory (see ceiling note in `XlsxSupport.kt`). Line-item registers are summed per voucher number + type before posting, and the summary lists skipped rows with sheet, row and reason (duplicate, missing name, locked year, already-posted ledger row, save error, …). `InvoiceGenerator` renders a summary line when a voucher has no items, so imported vouchers still produce PDFs.
- **Usage:** Data migration, Excel reporting, offline backups. Onboarding import is intentionally not wired to this yet (separate step).

### 2. Delete-All-Data (internal)

- **Entry point:** `AppRepository.deleteAllBusinessData(currentFinancialYearCode)`
  (`AccountingRepository.kt`), called from `AppViewModel.deleteAllBusinessData()` after the Settings
  danger-zone 4-second press-and-hold.
- **Effect:** In one transaction, deletes every row from all business tables in every financial
  year — vouchers, items, parties, products, **godowns**, ledger entries/accounts and their FY
  balances, bills receivable, bank/cash rows, expenses, incomes, email-automation tables and FY
  audit logs — then re-creates the current FY row, re-seeds system ledgers, truncates the WAL
  checkpoint and VACUUMs. Business profile, email login and app preferences are kept.
  `hasBusinessData()` (used for the "no data to clear" check and the sample-data guard) deliberately
  does **not** count the seeded default godown, so a fresh install still reports no data.

### 3. Export Storage Manager
- **File:** `services/DataTransfer.kt` (`ExportStorageManager`)
- **Method:** Manages device file I/O operations for saving generated PDFs and CSV exports into public storage directories (`Downloads/Mavo/`).

---

## Email Services & Dispatch Automation

Not implemented. There is no email sender, no OAuth linking, and no
WorkManager job in the app. The `email_accounts`, `email_automation_rules`,
and `email_history` Room tables exist for database compatibility only, and
the SMTP fields on `business_profile` are unused legacy columns. Invoice
sharing uses system share intents (`InvoiceGenerator.emailInvoicePdf`
opens a mail app chooser with the PDF attached).

---

## Camera, ML Kit & Location Integrations

### 1. Barcode Scanning & OCR (Text Recognition)
- **Camera Engine:** CameraX (`androidx.camera.camera2`, `core`, `lifecycle`, `view`).
- **Barcode Scanner:** Google ML Kit Barcode Scanning (`play-services-mlkit-barcode-scanning`).
- **Text Recognition:** Google ML Kit Text Recognition (`play-services-mlkit-text-recognition`).
- **Usage:** Auto-filling product barcodes in `ProductsScreen` and line items in `NewVoucherScreen`.

### 2. Location & Geocoding Service
- **Library:** Google Play Services Location (`play-services-location`).
- **Usage:** Auto-detecting PIN code, city, and state during setup (`detectGstStateInfoFromLocation` → `Geocoder` `en_IN`).
- **Fallback:** Graceful fallback to manual user input when GPS or location permissions are disabled.

---

## DataStore Preferences

- **File:** `data/AppPrefs.kt`
- **Preference Store Name:** `mavo_prefs`
- **Keys:** Financial year last checked date (`fy_last_checked_date`), last seen changelog version
  (`last_seen_changelog_version`), app-lock PIN hash (`app_lock_pin_hash`, SHA-256 hash only — the
  PIN itself is never stored).
