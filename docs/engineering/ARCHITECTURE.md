# ARCHITECTURE.md — Mavo

> Last updated: 2026-11-04

## Directory & Package Structure

```
app/src/main/java/com/mavo/app/
├── MainActivity.kt          # Single Activity, NavHost, adaptive shell, theme setup
├── data/
│   ├── AppDatabase.kt        # Room database class (version 16, 21 entities)
│   ├── AppDaos.kt            # All Room DAO interfaces
│   ├── AppRepository.kt      # Single central repository (all business logic)
│   ├── Entities.kt           # All Room entity data classes
│   ├── Migrations.kt         # Defensive migration & schema validation helpers
│   ├── AppPreferences.kt     # Jetpack DataStore wrapper
│   ├── ChangelogLoader.kt    # Loads changelog.json from assets
│   ├── FinancialYearUtils.kt # FY date calculations & range helpers
│   ├── HsnLookup.kt          # Built-in Indian HSN/SAC code lookup database
│   ├── InvoiceDefaults.kt    # Default terms and conditions text
│   ├── Utils.kt              # Data layer formatting utilities
│   └── VoucherExtras.kt      # Voucher entity helper extension functions
├── feature/
│   └── billing/              # BillingScreen.kt & ResponsivePaneLayout.kt
├── services/
│   ├── InvoiceGenerator.kt   # HTML → WebView → PDF invoice generation engine
│   ├── WebViewPdfWriter.java # Java WebView PDF printing bridge
│   ├── CsvTransferManager.kt # CSV/Excel data export & import (synonyms, dedupe/merge)
│   ├── XlsxSupport.kt        # Dependency-free .xlsx reader/writer (zip + SAX)
│   ├── ExportStorageManager.kt# External device storage file export helper
│   └── documents/            # Modular PDF document generators & registry
│       ├── DocumentGenerator.kt
│       ├── DocumentGeneratorRegistry.kt
│       ├── DocumentHtmlComponents.kt
│       ├── DocumentType.kt
│       └── outbound/         # TaxInvoice, CreditNote, DeliveryChallan, etc.
├── ui/
│   ├── AdaptiveLayout.kt    # Window size decisions & local composition provider
│   ├── AppViewModel.kt       # Primary ViewModel (database init, state management)
│   ├── DashboardViewModel.kt # Dashboard-specific KPI ViewModel
│   ├── UiDataCache.kt        # Process-local cached UI snapshots & read states
│   ├── components/
│   │   ├── AdaptiveAppShell.kt # Material 3 bottom navigation bar & rail
│   │   ├── (flat canvas in MainActivity) # 60% Soft Off-White canvas (#F9F9F6)
│   │   ├── LoadingIndicator.kt   # Shimmer & skeleton loading composables
│   │   ├── UiLoadStateNotice.kt  # Loading, empty, and retryable error state UI
│   │   └── ZeroUi.kt             # Atomic design system controls (ZbField, buttons, cards)
│   ├── screens/              # Unified adaptive screens & thin routers
│   │   ├── androidscreens/   # Combined phone + tablet screen implementations
│   │   ├── common/           # Shared form support, profile helpers & components
│   │   ├── Shared*.kt        # Shared BankCash, Invoice, Ledger implementations
│   │   └── *.kt              # Thin routers (DashboardScreen, VouchersScreen, PartiesScreen, etc.)
│   ├── theme/                # Mavo Loop 60:30:10 design tokens, AppTheme, Type, Icons
│   ├── animation/            # PremiumMotion transitions & spring press effects
│   └── selection/            # Universal selection state helpers
└── utils/
    └── FilePicker.kt         # System file picker wrapper
```

---

## Architecture Pattern: MVVM (Model-View-ViewModel)

Mavo uses the Jetpack MVVM pattern with a single-activity architecture, declarative Compose UI, state driven by ViewModels via Kotlin `StateFlow`, and Room local database persistence.

```
┌─────────────────────────────────────────────────────────────┐
│                       Compose UI                            │
│  (MainActivity, AdaptiveAppShell, Router & Screen Composables)│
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
│                  (AppRepository.kt)                         │
└──────────────────────────────┬──────────────────────────────┘
                               │ Executes atomic DAO operations
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                        Data Layer                           │
│        (AppDatabase.kt, Room DAOs, SharedPreferences)       │
└─────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

1. **UI Layer (`ui/`):** Declarative Jetpack Compose screens. Screens collect `StateFlow` values emitted by `AppViewModel` and delegate responsive layout rendering to unified `androidscreens/` and `Shared*` composables parameterized by `isTablet`.
2. **ViewModel Layer (`AppViewModel`, `DashboardViewModel`):** Manages UI state, handles user interactions, runs background coroutines on `Dispatchers.IO`, and updates process-local read caches (`UiDataCache`).
3. **Repository Layer (`AppRepository`):** Central source of truth for all business operations (posting vouchers, double-entry ledger creation, stock calculations, financial year closes, database backups).
4. **Data Layer (`data/`):** Room database (`Mavo.db`, schema version 16, 21 entities), DAOs, DataStore preferences, and registered migrations plus defensive column checks on open.

---

## State Management & UI Read Cache (`UiDataCache`)

- **State Emitting:** `AppViewModel` exposes typed `StateFlow` streams for UI rendering.
- **Process-Local Caching (`UiDataCache`):** Caches typed read snapshots in memory, keyed by dataset and financial year code (`financialYearCode`).
- **Data Freshness:** Room emissions replace cached snapshots in real time. Read failures retain existing cached values and present actionable retry notices via `UiLoadStateNotice`.

---

## Navigation Architecture

- **Single NavHost:** Configured in `MainActivity.kt`.
- **Adaptive Shell (`AdaptiveAppShell`):** navigation and phone-vs-tablet screen choice follow the device class (`LocalUseTabletScreens`: `smallestScreenWidthDp >= 600` and a non-compact window — see DECISIONS D11), not window width alone, so a phone in landscape keeps the phone shell. Within a tablet device, navigation is orientation-aware:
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
