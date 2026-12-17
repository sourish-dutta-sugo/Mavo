# API.md — Mavo (Services & Internal APIs)

> Last updated: 2026-11-04

Mavo is an **offline-first local application** with no backend server dependency. All data is persisted locally in Room SQLite database (`Mavo.db`). This document details internal services, background workers, PDF document generators, and hardware/system integration modules.

---

## Document & Invoice Generation Services

### 1. Invoice & PDF Engine
- **Files:** `services/InvoiceGenerator.kt` & `services/WebViewPdfWriter.java`
- **Method:** Builds responsive HTML strings in Kotlin → loads into an Android WebView → writes PDF file via Java `PrintDocumentAdapter` bridge (`WebViewPdfWriter`).
- **Input:** `Voucher` + list of `VoucherItem` + `BusinessProfile`
- **Output:** PDF file stored on device external/internal storage ready for printing or sharing.
- **Print:** streams the generated PDF file via `PdfFilePrintAdapter` (`PdfRenderer` page count, bytes copied in `onWrite`). Printing from a detached WebView adapter was removed 2026-12-14 — destroying that WebView right after `PrintManager.print` made the spooler fail every job ("Sorry, that didn't work").
- **Features:** Business logo, signature, bank account details, UPI QR code, transport details, GST breakdown (CGST+SGST or IGST), HSN summary table, total amounts in words, custom terms & conditions.

### 2. Document Generator Registry (`services/documents/`)
- **Registry:** `DocumentGeneratorRegistry.kt` & `DocumentType.kt`
- **Generators:**
  - `TaxInvoiceGenerator.kt`: Standard Tax Invoice documents.
  - `CreditNoteGenerator.kt`: Credit Note documents.
  - `DeliveryChallanGenerator.kt`: Delivery Challan transport documents.
  - `ProFormaInvoiceGenerator.kt`: Pro-Forma Invoice quotes.
  - `QuotationGenerator.kt`: Business Quotations.
  - `SalesOrderGenerator.kt`: Sales Order documents.
- **Shared Component Engine:** `DocumentHtmlComponents.kt` (renders unified HTML headers, customer blocks, line item tables, tax summary cards, and footers).

---

## Data Transfer & File Export Services

### 1. CSV / Excel Transfer Manager
- **Files:** `services/CsvTransferManager.kt`, `services/XlsxSupport.kt`
- **Export:** User picks a format (`TransferFormat`): CSV writes one streamed file per table; Excel writes one .xlsx workbook (Vouchers, Parties, Products, Ledger, Ledger Accounts sheets) via `XlsxSupport`, a dependency-free zip+SAX reader/writer (inline strings, numeric cells, shared-string reading). Streaming goes through `ExportStorageManager.exportStream`.
- **Import:** Picker offers only CSV/XLSX MIME types. Format is detected by magic bytes; every sheet is header-detected by synonym mapping (`TransferParsing` normalizes headers, amounts ₹/,/(negatives), and dates ISO/dd-MM-yyyy/dd/MM/yyyy/Excel serials), title rows above the header are skipped, and tables import masters-first (parties → products → ledger accounts → vouchers → ledger entries) under a progress callback. Consolidation: parties dedupe by GSTIN/phone/name (blank fields only filled = "merged"), products/ledger accounts by name, vouchers by type+number in the current FY, ledger entries by account+date+amounts+ref; parties/products named only in vouchers are created. Old binary `.xls` is rejected with a save-as-.xlsx message. Progress totals are row counts; the workbook is held in memory (see ceiling note in `XlsxSupport.kt`).
- **Usage:** Data migration, Excel reporting, offline backups. Onboarding import is intentionally not wired to this yet (separate step).

### 2. Export Storage Manager
- **File:** `services/ExportStorageManager.kt`
- **Method:** Manages device file I/O operations for saving generated PDFs and CSV exports into public storage directories (`Downloads/Mavo/`).

---

## Email Services & Dispatch Automation

### 1. Email Composition & Transport
- **Files:** `services/EmailComposer.kt` & `services/EmailAutomationService.kt`
- **Transport:** Direct JavaMail SMTP client (`com.sun.mail:android-mail:1.6.7`).
- **Default Host:** `smtp.gmail.com:587` (TLS enabled).
- **Authentication:** Password-based SMTP or Google OAuth 2.0 (`play-services-auth:21.3.0`).
- **Attachment:** PDF invoices attached directly to MIME emails.

### 2. Scheduled Dispatch Automation
- **Engine:** Android WorkManager (`androidx.work:work-runtime-ktx:2.10.1`).
- **Functionality:** Periodically checks active `email_automation_rules`, generates requested PDF documents, dispatches email notifications, and logs history in `email_history`.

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

- **File:** `data/AppPreferences.kt`
- **Preference Store Name:** `mavo_prefs`
- **Keys:** Financial Year last checked date, last seen changelog version, setup completion status, progress tracker flags.
