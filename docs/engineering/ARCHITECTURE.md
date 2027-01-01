# ARCHITECTURE.md — Mavo

> Last updated: 2026-12-30

## Directory & Package Structure

```
app/src/main/java/com/mavo/app/
├── MainActivity.kt              # Single Activity, NavHost, adaptive shell, theme setup
├── data/
│   ├── AccountingRepository.kt  # Single central repository (all business logic)
│   ├── AppPrefs.kt              # Jetpack DataStore wrapper & asset changelog loader
│   ├── BusinessKind.kt          # Products-vs-services business kind rules (godown/stock applicability)
│   ├── Database.kt              # Room database (version 19, 22 entities) & all DAOs
│   ├── DatabaseSecurity.kt      # SQLCipher passphrase handling & legacy DB file migration
│   ├── Formatters.kt            # Currency/date/qty formatters, FY utils, file picker
│   ├── HsnCatalog.kt            # Built-in Indian HSN/SAC code lookup & input filters
│   ├── Migrations.kt            # Defensive migration & schema validation helpers
│   ├── Models.kt                # Room entities, VoucherSaveExtras, invoice defaults
│   └── storage/
│       ├── BackupBundleManager.kt # Encrypted backup bundles (create/restore)
│       ├── EncryptedFileVault.kt  # Encrypted blob store for logos/signatures/attachments
│       ├── OpsDatabase.kt         # Ops/audit database (separate from business DB)
│       └── StagingDatabase.kt     # Staging database for import/restore work
├── services/
│   ├── CrashLogger.kt           # Crash capture to local log file
│   ├── DataTransfer.kt          # CSV/Excel export & import, XlsxSupport, ExportStorageManager
│   ├── DraftStore.kt            # Tiny draft persistence helper
│   ├── InvoicePdf.kt            # HTML -> WebView -> PDF engine & print/share bridge
│   └── InvoiceTemplates.kt      # DocumentType, registry, HTML helpers & outbound templates
├── ui/
│   ├── AppState.kt              # AppViewModel, DashboardViewModel & UiDataCache
│   ├── Controls.kt              # Atomic controls (ZeroUi, loaders, selection, delete sheets, GSTIN, shared inputs)
│   ├── Motion.kt                # Motion specs, transitions & spring press effects
│   ├── Navigation.kt            # Window size decisions, Locals & adaptive bar/rail shell
│   ├── Overlays.kt              # Universal search overlay & import/export/delete dialogs
│   ├── Theme.kt                 # 60:30:10 design tokens, MavoTheme, Type, AppColors, AppIcons
│   └── screens/                 # 15 unified adaptive domain screens (phone + tablet via isTablet)
│       ├── BankAndCash.kt       # Cash & bank registers and entry form
│       ├── Billing.kt           # Counter sale & split-pane ResponsivePaneLayout
│       ├── BusinessProfile.kt   # Business profile & bank/tax settings sections
│       ├── ExpensesAndLedgers.kt# Expenses/income registers & Chart of Accounts
│       ├── Home.kt              # Dashboard KPIs, quick actions, recent & notifications
│       ├── InvoiceViewer.kt     # Printable invoice preview, PDF export, share & print
│       ├── KpiChart.kt          # Interactive analytics chart & bucket computation
│       ├── Onboarding.kt        # Splash, first-run wizard, setup steps, location & legal texts
│       ├── Parties.kt           # Party directory, add/edit forms, detail & ledger statement
│       ├── Products.kt          # Product catalog, editor, HSN dialog & low-stock alerts
│       ├── Reports.kt           # Financial reports, stock summary & reminder/bills views
│       ├── Settings.kt          # More menu hub, About, FY & data management
│       ├── VoucherForm.kt       # 3-step create/edit voucher wizard (Details, Items, Review)
│       ├── VoucherPreview.kt    # Ticket preview, journal editor, transport, OCR & item sheet
│       └── Vouchers.kt          # Voucher list, detail view, sort/filter & type helpers
└── android/print/
    └── PrintResultCallbackBridge.java # Package-private PrintDocumentAdapter callback bridge
```

---

## Architecture Pattern: MVVM (Model-View-ViewModel)

Mavo uses the Jetpack MVVM pattern with a single-activity architecture, declarative Compose UI, state driven by ViewModels via Kotlin `StateFlow`, and Room local database persistence.

```
┌─────────────────────────────────────────────────────────────┐
│                       Compose UI                            │
│  (MainActivity shell, Router & Screen Composables)        │
└──────────────────────────────┬──────────────────────────────┘
                               │ Collects StateFlow / Triggers events
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                       ViewModel Layer                       │
│            (AppViewModel, DashboardViewModel)              │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls repository operations
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                       Repository Layer                      │
│                  (AccountingRepository.kt)                │
└──────────────────────────────┬──────────────────────────────┘
                               │ Executes atomic DAO operations
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                        Data Layer                           │
│        (Database.kt, Room DAOs, SharedPreferences)          │
└─────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

1. **UI Layer (`ui/`):** Declarative Jetpack Compose screens in `ui/screens/` and shared UI infrastructure in `ui/`. Screens collect `StateFlow` values emitted by `AppViewModel` and adapt phone vs. tablet layouts via `isTablet` (`LocalUseTabletScreens`).
2. **ViewModel Layer (`AppViewModel`, `DashboardViewModel`):** Manages UI state, handles user interactions, runs background coroutines on `Dispatchers.IO`, and updates process-local read caches (`UiDataCache`).
3. **Repository Layer (`AccountingRepository.kt` / `AppRepository`):** Central source of truth for
   all business operations (posting vouchers, double-entry ledger creation, stock calculations,
   financial year closes, database backups).
4. **Data Layer (`data/`):** Room database (`Mavo.db`, schema version 19, 22 entities), DAOs,
   DataStore preferences, and registered migrations plus defensive column checks on open.
   Encrypted single-purpose stores live in `data/storage/` (backup bundles, file vault, ops and
   staging databases) and are kept separate from the business database.

---

## State Management & UI Read Cache (`UiDataCache`)

- **State Emitting:** `AppViewModel` exposes typed `StateFlow` streams for UI rendering.
- **Process-Local Caching (`UiDataCache`):** Caches typed read snapshots in memory, keyed by dataset and financial year code (`financialYearCode`).
- **Data Freshness:** Room emissions replace cached snapshots in real time. Read failures retain existing cached values and present actionable retry notices via `UiLoadStateNotice`.

---

## Navigation Architecture

- **Single NavHost:** Configured in `MainActivity.kt`.
- **Adaptive Shell (in `MainActivity.kt` + `ui/Navigation.kt`):** navigation and phone-vs-tablet
  screen choice follow the device class (`LocalUseTabletScreens`: `smallestScreenWidthDp >= 600` and
  a non-compact window — see DECISIONS D11), not window width alone, so a phone in landscape keeps
  the phone shell. Within a tablet device, navigation is orientation-aware:
  - **Phone (any orientation) and portrait tablet windows:** pill bottom navigation bar with Home, Vouchers, Parties, More, plus the separate search button.
  - **Landscape tablet windows:** floating pill navigation rail (88dp width) with Home, Vouchers, Parties, More, plus the separate search circle below it.
- **Top-Level Destinations:** `dashboard` (Home), `vouchers` (Vouchers), `parties` (Parties), `settings` (More).
- **Sub-screen Navigation:** Managed via `navController.navigate(route)` with custom slide transitions (`PremiumMotion`).

---

## Transaction Flow: Voucher Posting & Double-Entry Accounting

```
User completes voucher form in NewVoucherScreen
  │
  ├─▶ AppRepository.saveVoucher(voucher, items, status)
  │     │
  │     ├── Inserts record into `vouchers` table
  │     ├── Inserts line items into `voucher_items` table
  │     │
  │     ├── IF status == DRAFT:
  │     │     └── Saves editable Journal draft rows in `journal_draft_lines` (No ledger/stock side effects)
  │     │
  │     └── IF status == POSTED:
  │           ├── Generates double-entry rows in `ledger_entries` (DR Cash/Bank/Party, CR Sales/Account)
  │           ├── Updates party outstanding balances (`parties` table & `party_financial_year_balances`)
  │           ├── Updates inventory stock levels (`products` table & `product_financial_year_balances`)
  │           ├── Creates `bank_cash_transactions` record (if Cash/Bank/UPI/Cheque payment)
  │           └── Creates `bills_receivable` record (if unpaid or partial Sale voucher)
```

---

## Godowns & Delete-All Notes (2026-12-30)

- **Godowns/warehouses** (`godowns` table, `GodownDao`): products and voucher items carry a
  `godownId`; services businesses do not use godowns (`BusinessKind`). Exactly one godown may be
  the default — `insertGodown` clears the flag on all others when a default is saved. A fresh
  install is seeded with a single "Main Godown" (`ensureDefaultGodown()` at startup,
  `AppState.initializeDatabaseAsync`); deleting a godown moves its products to the default.
- **Delete all app data** (`AppRepository.deleteAllBusinessData`): wipes every business table in
  every financial year — **including `godowns`** — then re-creates the current FY row, re-seeds
  system ledgers, checkpoints the WAL and VACUUMs. Business profile, email login and preferences
  survive. (The startup default-godown seed described above applies on next launch, like the
  system-ledger seed.)
- **Reports card analytics** (`Reports.kt`): tablet report cards show a yearly figure plus a
  monthly series of all 12 months of the current financial year (Apr–Mar), zero-filled; phone
  report cards show no analytics.
- **Chart of Accounts** (`ExpensesAndLedgers.kt`): the menu's two entry cards (Ledger accounts /
  Godowns-Warehouses) form a fixed 2-column report-style card grid; the inner screens are lists
  (ledgers under a "Ledger accounts" heading, godowns as selectable rows).
- **Scrollbars** (`Controls.kt`): shared on-top, always-visible, draggable thumb modifiers for
  lazy lists, lazy grids and `verticalScroll` columns — implemented but **unwired from the UI**
  as of 2026-12-31, so no scrollbar thumb appears anywhere (see DECISIONS D15).
