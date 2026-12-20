# USER_FLOWS.md — Mavo

> Last updated: 2026-11-04

All flows run on the flat 60% Soft Off-White canvas (`#F9F9F6`) with 30% Deep Charcoal structure (`#1A1D20`) and a single 10% Electric Lime focal action per screen (Lime-400 hero / Lime-500 flow, Jet text).

---

## Flow 1: First Launch & Business Setup Wizard

Triggered when no `business_profile` record exists. Subsequent launches skip to PIN (if enabled) → Dashboard.

| Step | Trigger | UI State / Composable | Data Processed | Result / Transition | Error State |
|------|---------|-----------------------|----------------|---------------------|-------------|
| 1 | App launch without profile | `SplashScreen` → `Initialising` | `businessProfileDao.getProfile()` is null | Transitions to `FirstRunFlow` wizard | — |
| 2 | Onboarding screens | `FirstRunFlow` (Onboarding 1 & 2) | Static intro cards with page indicator | Next pill button (›) advances | — |
| 3 | Terms & Privacy page | Terms agreement card | Agreement checkbox state | "Get Started" enabled when checked | Button dimmed if unchecked |
| 4 | Location permission | Location rationale dialog | `play-services-location` GPS check | Auto-detects PIN, city, state code | Fallback to manual entry |
| 5 | Setup 1: Basic Details | `SetupScreen` Step 1 | Business Name*, Owner, Phone, Address* | Form validation enables Continue | Missing required fields highlighted |
| 6 | Setup 2: Location & Tax | `SetupScreen` Step 2 | PIN*, City, State, GST toggle | PIN auto-lookup fills city & state | "Unable to fetch location" notice |
| 7 | Setup 3: Tax & Bank | `SetupScreen` Step 3 | GSTIN, PAN, Bank Account, IFSC, Branch | GSTIN & IFSC auto-lookup | Manual correction allowed |
| 8 | Sample Data Choice | Import sample vs Start clean dialog | Inserts initial `BusinessProfile` (id=1) | Profile saved → Navigates to Dashboard | Database error notice |

---

## Flow 2: Daily Workspace Navigation & Counter Sale

| Step | Trigger              | UI State / Composable                    | Data Processed                                   | Result / Transition                             |
|------|----------------------|------------------------------------------|--------------------------------------------------|-------------------------------------------------|
| 1    | Navigation           | `MainActivity` shell (Bottom bar / Rail) | Window size class                                | Selects Home, Vouchers, Parties, or More        |
| 2    | Open Counter Sale    | Tap "New Sale" or Billing action         | `BillingScreen` (`counter_sale` route)           | Opens counter billing workspace                 |
| 3    | Product Search & Add | Search bar query or barcode scan         | Catalog products in active FY                    | Item added to cart with GST calculation         |
| 4    | Customer & Payment   | Select customer chip & payment mode      | `parties` table & payment mode selector          | Totals update (Taxable, CGST, SGST/IGST, Net)   |
| 5    | Save & Invoice       | Tap "Save Sale"                          | Inserts Sale voucher + ledger + inventory update | Clears cart → Opens `InvoiceScreen` PDF preview |

---

## Flow 3: Voucher Creation (Sales, Purchases, Receipts, Payments)

| Step | Trigger | UI State / Composable | Data Processed | Result / Transition |
|------|---------|-----------------------|----------------|---------------------|
| 1 | New Voucher or Edit action | `NewVoucherScreen` | Voucher type selection or existing voucher | Opens 3-step voucher editor (Details → Items → Review); edit reuses the same wizard with Update in place of Post |
| 2 | Step 1: Details | Voucher number, Date, Party picker | `partyDao.getAllParties()` | Party selected, GST mode auto-determined (IGST vs CGST+SGST) |
| 3 | Step 2: Line Items | `VoucherItemSheet` | Products, Qty, Rate, Discount | Calculates taxable value and GST per line item |
| 4 | Step 3: Review & Post | Voucher summary & totals breakdown | Financial Year status check | Saves voucher with `POSTED` status; updates ledger entries and inventory |
| 5 | Post-save | PDF rendering | `InvoiceGenerator` HTML template | Navigates to `InvoiceScreen` for PDF sharing or printing |

Back/exit behaviour (2026-12-14): top-bar back arrows pop to the previous screen (list/detail), not Dashboard. Leaving the wizard or voucher edit with unsaved entries asks for discard confirmation (X button or back at step 1); voucher number is read-only while editing. Edit uses the same three-step wizard as create since 2026-12-17 (Details → Items → Review, Update on the final step), and discarding an edit returns to the voucher detail screen, never the create/type-selection screen. Step 1 Continue requires a party for party-based types (Purchase, Payment, Receipt, orders/GRN, returns, notes, credit/part-payment sales); Step 2 Review requires at least one line item for item-based types. Expense rows tap through to details with Edit/Delete.

---

## Flow 4: Voucher Draft Management

| Step | Trigger | UI State / Composable | Data Processed | Result / Transition |
|------|---------|-----------------------|----------------|---------------------|
| 1 | Save Draft button | `NewVoucherScreen` wizard step | Partial form data | Voucher saved with `DRAFT` status; no ledger/inventory side-effects |
| 2 | Reopen Draft | Tap draft row in `VouchersScreen` | Voucher + `journal_draft_lines` | Opens voucher editor in pre-filled draft state |
| 3 | Complete & Post | Tap "Save & Post" | Full voucher validation | Converts status to `POSTED`, writes double-entry ledger entries, updates inventory |

---

## Flow 5: Product Catalog & Inventory Alerts

| Step | Trigger | UI State / Composable | Data Processed | Result / Transition |
|------|---------|-----------------------|----------------|---------------------|
| 1 | Open Products | Settings → Products | `productDao.getAllProducts()` | Displays catalog with current stock levels |
| 2 | Add Product | Tap FAB ("+") | Product details (name, unit, rate, HSN, stock alert) | Inserts product into `products` table |
| 3 | Barcode Scan | Tap barcode icon | CameraX & ML Kit barcode scanning | Auto-fills barcode value field |
| 4 | Low Stock Alert | Tap low-stock banner or Dashboard alert | `LowStockScreen` (`current_stock <= low_stock_threshold`) | Displays low & out of stock products |
| 5 | Reorder | Tap "Reorder" on low stock item | Prefills `NewVoucherScreen` | Opens Purchase voucher with product prefilled |

---

## Flow 6: Data Backup, Restore & CSV Export

| Step | Trigger | UI State / Composable | Data Processed | Result / Transition |
|------|---------|-----------------------|----------------|---------------------|
| 1 | Data Management | Settings → Data Management | Local database file & preferences | Shows record counts and last backup timestamp |
| 2 | Backup | Tap "Backup Now", choose format | `AppViewModel.backupDatabase()` (.db) or `CsvTransferManager.exportAll` (CSV/Excel) | Copies DB file to Downloads/Mavo/Backups, or writes CSV files / one Excel workbook to Downloads/Mavo |
| 3 | Restore Database | Tap "Restore from Backup" | System FilePicker document selector | Restores SQLite database file and prompts app restart |
| 4 | Export | Tap "Export as CSV / Excel", choose format | `CsvTransferManager` | Writes vouchers, voucher items, parties, products, ledger entries, ledger accounts and report sheets (day-wise sales/purchases, receivables, payables, stock summary) as CSV files or one Excel workbook, with a progress dialog |
| 5 | Import | Tap "Import from CSV / Excel" (picker shows only CSV/Excel files) | `CsvTransferManager.importFile` | Progress dialog while importing; summary dialog afterwards (imported / merged / skipped per table, plus the reason for each skipped row). Vouchers post through the same path as manual entry, so ledger balances, receivables/payables, cash/bank rows, bills and stock update. Duplicates consolidate instead of repeating; nothing existing is deleted |
| 6 | Delete app data | Danger zone → "Delete app data" → warning (Backup first / Continue) → press and hold 4s | `AppRepository.deleteAllBusinessData` | Red fill and countdown while holding; armed state expires after 4s idle; with no data left it says "There is no data to clear."; all business data in every FY is deleted, business profile and settings stay; success popup scales from the button. On tablet two-pane every popup stays inside the right pane |
