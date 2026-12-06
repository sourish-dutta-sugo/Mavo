# Graph Report - Mavo  (2026-12-06)

## Corpus Check
- 137 files · ~156,296 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 21 file(s) not represented in the graph (top: .xml 11, (none) 3, .properties 3)

## Summary
- 1962 nodes · 6733 edges · 105 communities (84 shown, 21 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 282 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ee977cff`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SetupScreen.kt
- TabletDashboardScreen.kt
- MobileSettingsScreen.kt
- MobileProductsScreen.kt
- MobileReportsScreen.kt
- PremiumMotion.kt
- AppRepository
- InvoiceGenerator
- ZeroUi.kt
- Product
- CsvTransferManager.kt
- VouchersScreen.kt
- Query
- MainActivity.kt
- Voucher
- WebViewPdfWriter.java
- LedgerEntry
- DesignTokens.kt
- AppViewModel
- UiLoadState
- InvoiceGenerator.kt
- Insert
- .formatDate
- AppViewModel.kt
- DocumentType
- docs/README.md
- TabletInvoiceScreen.kt
- ExportStorageManager
- RetailTextField
- UiLoadStateNotice
- usesNavigationRail
- ProductsScreen.kt
- AppDatabase
- TabletVouchersScreen
- file
- LoadingText
- Party
- NewVoucherScreen
- VoucherItemEntrySheet
- MobileVouchersScreen
- ProductEditorScreen
- AppTheme.kt
- common/ProfileFormSupport.kt
- UniversalSelectionController
- MavoUiTest.kt
- AppRepository.kt
- filterDecimalInput
- AppPreferences
- SetupStep
- Surface
- screens/ProfileFormSupport.kt
- TabletPartiesScreen
- Modifier
- BusinessProfileSettingsSection
- FEATURES.md — Mavo
- Mavo 📒
- migrateLegacyDbFiles
- ResponsivePaneLayout
- VoucherDetailScreen.kt
- PRODUCT.md — Mavo Product Definition
- BusinessProfile
- Income
- DocumentGenerator
- API.md — Mavo (Services & Internal APIs)
- BillReceivable
- FinancialYear
- FinancialYearUtils
- InvoiceScreen
- DECISIONS.md — Mavo
- LedgerAccountFinancialYearBalance
- ProductFinancialYearBalance
- AppIcons
- AGENTS.md — Mavo (Android)
- EmailAutomationRule
- PartiesScreen.kt
- GstinValidationFeedback
- SetupStep
- ROADMAP.md — Mavo Product Roadmap & Milestones
- WebViewClient
- LedgerListScreen
- Test
- MainActivity
- AdaptiveLayout.kt
- AdaptiveLayoutTest
- Mavo Documentation Index
- BillingScreen
- FirstRunFlow
- RequiredBusinessField
- CHANGE_REPORT_GUIDE.md — Mavo Change Reports
- Mavo Responsive Compose Design
- SCREENS.md — Mavo
- GLOSSARY.md — Mavo
- DbInitState
- BarcodeScannerDialog
- SplashScreen
- [0.0.01]
- Theme & Animation Composables
- TYPOGRAPHY.md — Mavo
- DOC_SYNC_MAP.md — Documentation Synchronization Matrix

## God Nodes (most connected - your core abstractions)
1. `AppViewModel` - 169 edges
2. `Voucher` - 82 edges
3. `Party` - 69 edges
4. `InvoiceGenerator` - 63 edges
5. `AppRepository` - 60 edges
6. `CircleIconButton()` - 60 edges
7. `BusinessProfile` - 57 edges
8. `AppDatabase` - 53 edges
9. `NewVoucherScreen()` - 47 edges
10. `Product` - 46 edges

## Surprising Connections (you probably didn't know these)
- `Version Tracking & Migration Helper` --references--> `migrateLegacyDbFiles()`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/AppDatabase.kt
- `2. `business_profile` (`BusinessProfile`)` --references--> `BusinessProfile`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt
- `3. `parties` (`Party`)` --references--> `Party`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt
- `7. `vouchers` (`Voucher`)` --references--> `Voucher`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt
- `8. `voucher_items` (`VoucherItem`)` --references--> `VoucherItem`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt

## Import Cycles
- None detected.

## Communities (105 total, 21 thin omitted)

### Community 0 - "SetupScreen.kt"
Cohesion: 0.10
Nodes (3): MobilePair(), TabletPair(), AppColors

### Community 1 - "TabletDashboardScreen.kt"
Cohesion: 0.07
Nodes (42): ChoiceChipRow(), AnalyticsFilter, THIS_MONTH, THIS_QUARTER, THIS_WEEK, THIS_YEAR, TODAY, ChartType (+34 more)

### Community 2 - "MobileSettingsScreen.kt"
Cohesion: 0.10
Nodes (3): VoucherSortOption, voucherBadgeColor(), voucherBadgeColor()

### Community 3 - "MobileProductsScreen.kt"
Cohesion: 0.12
Nodes (6): Utils, dashboardMaxWidthDp(), premiumFabEntrance(), pressScale(), blocksContent(), valueOrEmpty()

### Community 4 - "MobileReportsScreen.kt"
Cohesion: 0.10
Nodes (42): AgedBillsListView(), BalanceSheetView(), DebtorsRemindersView(), DesktopReportMenuItem, GSTSummaryView(), MinimalReportCard(), MinimalReportItem, MinimalReportsMenuContent() (+34 more)

### Community 5 - "PremiumMotion.kt"
Cohesion: 0.08
Nodes (24): cardExpandClickable(), cardExpandPress(), clickableScale(), dialogEnter(), dialogExit(), enterTransition(), exitTransition(), lazyScrollBlurEffect() (+16 more)

### Community 6 - "AppRepository"
Cohesion: 0.08
Nodes (4): AppRepository, FinancialYearCloseResult, JournalLine, VoucherSaveExtras

### Community 7 - "InvoiceGenerator"
Cohesion: 0.12
Nodes (14): AdditionalCharge, formatDueDateText(), formatMoney(), formatQty(), InvoiceDocument, InvoiceDocumentData, InvoiceGenerator, InvoicePaymentSnapshot (+6 more)

### Community 8 - "ZeroUi.kt"
Cohesion: 0.10
Nodes (21): ChipRow(), CircleIconButton(), EmptyState(), LabeledStepProgress(), PrimaryButton(), SearchField(), SecondaryButton(), SectionLabel() (+13 more)

### Community 9 - "Product"
Cohesion: 0.07
Nodes (22): FinancialYearAuditLogDao, ProductDao, EmailAccount, FinancialYearAuditLog, JournalDraftLine, Product, ReceiptAllocation, StatusPill() (+14 more)

### Community 10 - "CsvTransferManager.kt"
Cohesion: 0.11
Nodes (17): Callback, ensureBankCashSourceVoucherColumn(), ensureBusinessProfileExtensionColumns(), ensureEmailAutomationTables(), ensureExpenseTable(), ensureFinancialYearColumnsAndIndexes(), ensureIncomeTable(), ensureLedgerEntryPartyIdColumn() (+9 more)

### Community 11 - "VouchersScreen.kt"
Cohesion: 0.07
Nodes (13): extractBillText(), orderedVoucherTypeTiles(), parseBillItemsFromText(), ParsedBillItemDraft, ParsedBillItemsDialog(), recognizeTextFromBitmap(), SelectionTile(), voucherBadgeColor() (+5 more)

### Community 12 - "Query"
Cohesion: 0.10
Nodes (6): BankCashDao, LedgerAccountDao, PartyDao, ReceiptAllocationDao, BankCashTransaction, LedgerAccount

### Community 13 - "MainActivity.kt"
Cohesion: 0.07
Nodes (9): AppContent(), invoiceRoute(), MainAppEntry(), MavoNavHost(), navigateToTopLevel(), newVoucherRoute(), partyDetailRoute(), Routes (+1 more)

### Community 14 - "Voucher"
Cohesion: 0.15
Nodes (6): VoucherDao, Voucher, DocumentHtmlComponents, quotationFamilyHtml(), TaxInvoiceGenerator, applyVoucherSorting()

### Community 15 - "WebViewPdfWriter.java"
Cohesion: 0.10
Nodes (7): Layout, PrintResultCallbackBridge, Write, Callback, WebViewPdfWriter, PrintResultCallbackBridge.Layout, PrintResultCallbackBridge.Write

### Community 16 - "LedgerEntry"
Cohesion: 0.09
Nodes (18): LedgerDao, LedgerEntry, AnalyticsFilter, THIS_MONTH, THIS_QUARTER, THIS_WEEK, THIS_YEAR, TODAY (+10 more)

### Community 17 - "DesignTokens.kt"
Cohesion: 0.11
Nodes (26): Badge, BrandColors, CafePalette, DimensionTokens, IconTokens, LayoutTokens, MavoTokens, Semantic (+18 more)

### Community 19 - "UiLoadState"
Cohesion: 0.15
Nodes (16): Content, Empty, Error, Loading, Snapshot, UiDataCache, UiDataKey, UiLoadState (+8 more)

### Community 21 - "Insert"
Cohesion: 0.12
Nodes (7): EmailAccountDao, EmailHistoryDao, JournalDraftLineDao, PartyFinancialYearBalanceDao, EmailHistory, PartyFinancialYearBalance, 21. `email_history` (`EmailHistory`)

### Community 22 - ".formatDate"
Cohesion: 0.14
Nodes (15): ExpensesScreen(), LedgerDraft, LedgerEntryScreen(), LedgerKind, LedgerListScreen(), LedgerRow, MobileExpensesScreen(), toLedgerRow() (+7 more)

### Community 23 - "AppViewModel.kt"
Cohesion: 0.11
Nodes (3): asCacheKeyFlow(), DashboardHeaderState, DashboardViewModel

### Community 24 - "DocumentType"
Cohesion: 0.08
Nodes (24): DocumentType, BILLS_PAYABLE, BILLS_RECEIVABLE, CREDIT_NOTE, DEBIT_NOTE, DELIVERY_CHALLAN, EXPENSE, GOODS_RECEIPT_NOTE (+16 more)

### Community 26 - "TabletInvoiceScreen.kt"
Cohesion: 0.18
Nodes (8): configureInvoiceWebView(), printInvoice(), shareInvoicePdf(), shareInvoicePdfToWhatsApp(), MobileInvoiceActionButton(), MobileInvoiceScreen(), TabletInvoiceActionButton(), TabletInvoiceScreen()

### Community 27 - "ExportStorageManager"
Cohesion: 0.13
Nodes (8): ExportResult, ExportStorageManager, ExportTarget, Backups, Exports, Invoices, Reports, Statements

### Community 28 - "RetailTextField"
Cohesion: 0.16
Nodes (17): ifscVerifiedMessage(), IfscVerifyEffect(), normalizeIfsc(), RetailTextField(), StateDropdownMenu(), WizardScaffold(), missingFieldsFor(), AdaptivePair() (+9 more)

### Community 29 - "UiLoadStateNotice"
Cohesion: 0.14
Nodes (10): UiLoadStateNotice(), BankCashScreen(), MobileAddTransactionForm(), MobileBankCashScreen(), TabletAddTransactionForm(), TabletBankCashScreen(), Financial-action checklist, Laws (+2 more)

### Community 30 - "usesNavigationRail"
Cohesion: 0.13
Nodes (12): usesNavigationRail(), DataManagementContent(), MobileSettingsScreen(), SettingsMenuSection(), SettingsRow(), SettingsScreen(), DataManagementContent(), SettingsMenuSection() (+4 more)

### Community 31 - "ProductsScreen.kt"
Cohesion: 0.12
Nodes (16): ProductSheetMode, ADD, EDIT, ProductEditorScreen(), ProductSheetMode, ProductsScreen(), AdaptiveAppShell, AppIcons (+8 more)

### Community 32 - "AppDatabase"
Cohesion: 0.12
Nodes (3): ExpenseDao, AppDatabase, Expense

### Community 33 - "TabletVouchersScreen"
Cohesion: 0.13
Nodes (15): applyVoucherSorting(), voucherBadgeColor(), voucherFilterLabel(), VoucherFilterOption, VoucherTabGroup, VoucherTypeCardData, voucherTypeLabel(), DashedBadge() (+7 more)

### Community 34 - "file"
Cohesion: 0.14
Nodes (3): UiLoadStateNoticeTest, UniversalSelectionControllerTest, AppThemeTest

### Community 35 - "LoadingText"
Cohesion: 0.26
Nodes (12): LoadingAvatar(), LoadingCard(), LoadingDefaults, LoadingListItem(), LoadingPlaceholder(), LoadingPreview(), LoadingRoundedPlaceholder(), loadingShimmerBrush() (+4 more)

### Community 36 - "Party"
Cohesion: 0.16
Nodes (5): VoucherItemDao, Party, VoucherItem, GroupedPartySurface(), PartyListRow()

### Community 37 - "NewVoucherScreen"
Cohesion: 0.18
Nodes (14): DashedBadge(), JournalLinesEditor(), JournalUiRow, LiveInvoicePreview(), NewVoucherScreen(), StickyBottomBar(), TransportDetailField(), TransportDetailsSection() (+6 more)

### Community 38 - "VoucherItemEntrySheet"
Cohesion: 0.17
Nodes (7): filterHsnInput(), HsnLookup, HsnResult, CalcLine(), DecimalInputField(), VoucherItemEntrySheet(), darkDropdownItemColors()

### Community 39 - "MobileVouchersScreen"
Cohesion: 0.15
Nodes (10): DashedBadge(), formatChronologicalHeader(), MobileVouchersScreen(), VoucherListRow(), voucherShortDate(), voucherSortLabel(), voucherTime(), voucherTypeIcon() (+2 more)

### Community 40 - "ProductEditorScreen"
Cohesion: 0.21
Nodes (9): ProductOptionalFields(), CollapsibleSectionCard(), DecimalField(), isLowStockAlertTriggered(), ProductEditorScreen(), ProductEditorState, ProductRow(), TabletProductsScreen() (+1 more)

### Community 41 - "AppTheme.kt"
Cohesion: 0.21
Nodes (6): AppTheme, mavoInputColors(), MavoTextFieldDefaults, MavoTheme(), ThemeRuntime, ThemeViewModel

### Community 43 - "common/ProfileFormSupport.kt"
Cohesion: 0.21
Nodes (9): DetectedLocation, detectGstStateInfoFromLocation(), getLastKnownLocation(), hasLocationPermission(), normalizeStateKey(), resolveIndianStateInfo(), reverseGeocodeStateInfo(), fetchPinLookup() (+1 more)

### Community 46 - "AppRepository.kt"
Cohesion: 0.17
Nodes (3): ChangelogData, ChangelogEntry, ChangelogLoader

### Community 47 - "filterDecimalInput"
Cohesion: 0.26
Nodes (9): filterDecimalInput(), CollapsibleSectionCard(), DecimalField(), isLowStockAlertTriggered(), MobileProductsScreen(), ProductEditorScreen(), ProductEditorState, ProductRow() (+1 more)

### Community 49 - "SetupStep"
Cohesion: 0.14
Nodes (14): missingFieldsFor(), missingRequiredBusinessFields(), RequiredBusinessField, Address, BusinessName, PinCode, SetupStep, Basic (+6 more)

### Community 50 - "Surface"
Cohesion: 0.34
Nodes (9): PinAutoFillEffect(), AddPartyForm(), CollapsibleSectionCard(), EditPartyForm(), MobilePartiesScreen(), PartyDetailScreen(), PartyDetailSkeleton(), PartySectionHeader() (+1 more)

### Community 51 - "screens/ProfileFormSupport.kt"
Cohesion: 0.25
Nodes (7): DetectedLocation, detectGstStateInfoFromLocation(), getLastKnownLocation(), hasLocationPermission(), normalizeStateKey(), resolveIndianStateInfo(), reverseGeocodeStateInfo()

### Community 52 - "TabletPartiesScreen"
Cohesion: 0.32
Nodes (10): AddPartyForm(), CollapsibleSectionCard(), EditPartyForm(), GroupedPartySurface(), PartyDetailScreen(), PartyListRow(), PartySectionHeader(), TabletPartiesScreen() (+2 more)

### Community 53 - "Modifier"
Cohesion: 0.41
Nodes (9): AdaptiveNavigationBar(), AdaptiveNavigationRail(), bottomHeaderBlurEffect(), BottomHeaderCard(), horizontalEndHeaderBlurEffect(), horizontalStartHeaderBlurEffect(), HorizontalStartHeaderCard(), topHeaderBlurEffect() (+1 more)

### Community 54 - "BusinessProfileSettingsSection"
Cohesion: 0.23
Nodes (6): BankAndTaxSettingsSection(), BusinessProfileSettingsSection(), ChoiceRow(), SetupCard(), copyUriToInternalStorage(), ProfileFormSupport

### Community 55 - "FEATURES.md — Mavo"
Cohesion: 0.15
Nodes (13): Bank & Cash, Billing & Invoicing, Camera / Scanning, Data Management, Email & Communication, Expenses & Incomes, FEATURES.md — Mavo, Financial Year Management (+5 more)

### Community 56 - "Mavo 📒"
Cohesion: 0.15
Nodes (13): Build & Run, Built for Every MSME Sector, ⚡ Core Value Pillars, ✨ Feature Inventory (Android Reference), 🚀 Getting Started, 📄 License & Rights, Mavo 📒, 📊 Mavo vs. The Market (+5 more)

### Community 57 - "migrateLegacyDbFiles"
Cohesion: 0.27
Nodes (7): migrateLegacyDbFiles(), LegacyDbMigrationTest, Build Environment & Execution Commands, Critical Test Paths, Pre-Completion Verification Checklist, Testing Infrastructure & Tooling, TESTING.md — Mavo

### Community 58 - "ResponsivePaneLayout"
Cohesion: 0.30
Nodes (3): ResponsivePaneLayout(), usesSplitPane(), ResponsivePaneLayoutTest

### Community 59 - "VoucherDetailScreen.kt"
Cohesion: 0.36
Nodes (7): DetailAction(), DetailHeader(), DetailTotalRow(), fullDate(), qtyLabel(), StatusPill(), VoucherDetailScreen()

### Community 60 - "PRODUCT.md — Mavo Product Definition"
Cohesion: 0.17
Nodes (12): 1. What Mavo Is, 2. Who Mavo Serves (Target Personas), 3. The Core Problems It Solves, 4. Product Design Principles, 5. Scope & Deliberate Boundaries, A. Retailers & Shop Owners, B. Wholesalers & Distributors, C. Manufacturers & Fabricators (+4 more)

### Community 61 - "BusinessProfile"
Cohesion: 0.22
Nodes (5): BusinessProfileDao, BusinessProfile, 1. Invoice & PDF Engine, 2. Document Generator Registry (`services/documents/`), Document & Invoice Generation Services

### Community 62 - "Income"
Cohesion: 0.22
Nodes (3): IncomeDao, Income, 18. `incomes` (`Income`)

### Community 63 - "DocumentGenerator"
Cohesion: 0.40
Nodes (7): DocumentGenerator, DocumentGeneratorRegistry, CreditNoteGenerator, DeliveryChallanGenerator, ProFormaInvoiceGenerator, QuotationGenerator, SalesOrderGenerator

### Community 64 - "API.md — Mavo (Services & Internal APIs)"
Cohesion: 0.18
Nodes (11): 1. Barcode Scanning & OCR (Text Recognition), 1. CSV Export & Import Manager, 1. Email Composition & Transport, 2. Export Storage Manager, 2. Location & Geocoding Service, 2. Scheduled Dispatch Automation, API.md — Mavo (Services & Internal APIs), Camera, ML Kit & Location Integrations (+3 more)

### Community 65 - "BillReceivable"
Cohesion: 0.27
Nodes (3): BillReceivableDao, BillReceivable, 15. `bills_receivable` (`BillReceivable`)

### Community 66 - "FinancialYear"
Cohesion: 0.29
Nodes (3): FinancialYearDao, FinancialYear, 1. `financial_years` (`FinancialYear`)

### Community 68 - "InvoiceScreen"
Cohesion: 0.27
Nodes (6): InvoiceScreen(), Flow 2: Daily Workspace Navigation & Counter Sale, Flow 3: Voucher Creation (Sales, Purchases, Receipts, Payments), Flow 5: Product Catalog & Inventory Alerts, Flow 6: Data Backup, Restore & CSV Export, USER_FLOWS.md — Mavo

### Community 69 - "DECISIONS.md — Mavo"
Cohesion: 0.20
Nodes (10): D10: Process-Local Read Cache (`UiDataCache`), D2: Single AppRepository (Central Repository Pattern), D3: Room (SQLite) Local-Only Storage, D4: Defensive Database Schema Execution (`Migrations.kt`), D5: Financial Year Scoping on All Data, D6: Mavo Loop 60:30:10 Canonical Theme System, D7: HTML → WebView → PDF Invoice Generation, D8: Direct JavaMail SMTP & OAuth for Email Dispatch (+2 more)

### Community 70 - "LedgerAccountFinancialYearBalance"
Cohesion: 0.33
Nodes (3): LedgerAccountFinancialYearBalanceDao, LedgerAccountFinancialYearBalance, 14. `ledger_account_financial_year_balances` (`LedgerAccountFinancialYearBalance`)

### Community 71 - "ProductFinancialYearBalance"
Cohesion: 0.33
Nodes (3): ProductFinancialYearBalanceDao, ProductFinancialYearBalance, 6. `product_financial_year_balances` (`ProductFinancialYearBalance`)

### Community 73 - "AGENTS.md — Mavo (Android)"
Cohesion: 0.25
Nodes (8): AGENTS.md — Mavo (Android), Changelog entry format, Database protection rules — CRITICAL, Definition of done, Read these docs first, Versioning rules, What agents must NOT do, What this project is

### Community 74 - "EmailAutomationRule"
Cohesion: 0.32
Nodes (3): EmailAutomationRuleDao, EmailAutomationRule, 20. `email_automation_rules` (`EmailAutomationRule`)

### Community 75 - "PartiesScreen.kt"
Cohesion: 0.46
Nodes (4): AddPartyForm(), EditPartyForm(), PartiesScreen(), PartyDetailScreen()

### Community 76 - "GstinValidationFeedback"
Cohesion: 0.29
Nodes (3): BusinessImageUploadSection(), CreatePartyInlineSheet(), GstinValidationFeedback()

### Community 77 - "SetupStep"
Cohesion: 0.25
Nodes (8): SetupStep, Basic, Location, Onboarding1, Onboarding2, Permission, TaxBank, Terms

### Community 78 - "ROADMAP.md — Mavo Product Roadmap & Milestones"
Cohesion: 0.25
Nodes (8): 🐛 Known Issues & Backlog, 📍 Phase 0: Core Foundation (Current State — v2.2.x), ⚡ Phase 1: Rapid Invoicing & Workflow Accelerators (Next Up), 🏢 Phase 2: Dynamic Business Mode Engine, 💻 Phase 3: Cross-Platform KMP Rebuild (Desktop & Web), ☁️ Phase 4: Multi-Device Cloud & Department Workspace, ROADMAP.md — Mavo Product Roadmap & Milestones, 🧭 Strategic Vision & Phases

### Community 79 - "WebViewClient"
Cohesion: 0.29
Nodes (3): WebViewClient, VisualStateCallback, WebViewClient

### Community 80 - "LedgerListScreen"
Cohesion: 0.57
Nodes (4): EditableLedgerAccountRow(), EditLedgerSheet(), LedgerAccountRow(), LedgerListScreen()

### Community 85 - "Mavo Documentation Index"
Cohesion: 0.33
Nodes (6): 🤖 Agent Rules & Protocols, 📜 Changes & Release History, ⚙️ Engineering & Architecture, Mavo Documentation Index, 📦 Product & Features, 🎨 UI & Design System

### Community 87 - "FirstRunFlow"
Cohesion: 0.80
Nodes (3): FirstRunFlow(), OnboardingDots(), OnboardingNotesScreen()

### Community 88 - "RequiredBusinessField"
Cohesion: 0.40
Nodes (5): missingRequiredBusinessFields(), RequiredBusinessField, Address, BusinessName, PinCode

### Community 89 - "CHANGE_REPORT_GUIDE.md — Mavo Change Reports"
Cohesion: 0.40
Nodes (5): CHANGE_REPORT_GUIDE.md — Mavo Change Reports, Copy-Paste Report Template, Naming Convention, Purpose & Requirement, Required Report Sections

### Community 90 - "Mavo Responsive Compose Design"
Cohesion: 0.40
Nodes (4): Direction, Mavo Responsive Compose Design, Required UI States, Responsive structure

### Community 91 - "SCREENS.md — Mavo"
Cohesion: 0.40
Nodes (5): Adaptive Top-Level Navigation, Full Screen Map & File Hierarchy, Navigation Flow Diagram, Navigation Structure, SCREENS.md — Mavo

### Community 92 - "GLOSSARY.md — Mavo"
Cohesion: 0.40
Nodes (5): Accounting & Transaction Terms, App Architecture & Data Terms, GLOSSARY.md — Mavo, Indian GST & Compliance Terms, TODO / Planned Terms

### Community 93 - "DbInitState"
Cohesion: 0.50
Nodes (4): DbInitState, Error, Loading, Success

### Community 96 - "[0.0.01]"
Cohesion: 0.50
Nodes (4): [0.0.01], Added, Changed, CHANGELOG.md — Mavo

### Community 97 - "Theme & Animation Composables"
Cohesion: 0.50
Nodes (4): COMPONENTS.md — Mavo, mavoInputColors / MavoTextFieldDefaults, MavoTheme, Theme & Animation Composables

### Community 98 - "TYPOGRAPHY.md — Mavo"
Cohesion: 0.50
Nodes (4): Financial & Form Numeric Formatting Rules, Type Scale Specification, TYPOGRAPHY.md — Mavo, Typography System

### Community 100 - "DOC_SYNC_MAP.md — Documentation Synchronization Matrix"
Cohesion: 0.67
Nodes (3): Change Mapping Matrix, DOC_SYNC_MAP.md — Documentation Synchronization Matrix, Verification Checklist

## Knowledge Gaps
- **69 isolated node(s):** `Invoices`, `Statements`, `Exports`, `Backups`, `Reports` (+64 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 389 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **21 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppViewModel` connect `AppViewModel` to `SetupScreen.kt`, `TabletDashboardScreen.kt`, `MobileSettingsScreen.kt`, `MobileProductsScreen.kt`, `MobileReportsScreen.kt`, `AppRepository`, `InvoiceGenerator`, `Product`, `VouchersScreen.kt`, `Query`, `MainActivity.kt`, `Voucher`, `LedgerEntry`, `UiLoadState`, `.formatDate`, `AppViewModel.kt`, `TabletInvoiceScreen.kt`, `ExportStorageManager`, `RetailTextField`, `UiLoadStateNotice`, `usesNavigationRail`, `ProductsScreen.kt`, `AppDatabase`, `TabletVouchersScreen`, `Party`, `NewVoucherScreen`, `MobileVouchersScreen`, `ProductEditorScreen`, `filterDecimalInput`, `AppPreferences`, `Surface`, `TabletPartiesScreen`, `BusinessProfileSettingsSection`, `VoucherDetailScreen.kt`, `BusinessProfile`, `Income`, `BillReceivable`, `FinancialYearUtils`, `InvoiceScreen`, `PartiesScreen.kt`, `LedgerListScreen`, `MainActivity`, `BillingScreen`, `FirstRunFlow`, `DbInitState`?**
  _High betweenness centrality (0.231) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppViewModel` (e.g. with `Layer Responsibilities` and `State Management & UI Read Cache (`UiDataCache`)`) actually correct?**
  _`AppViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Invoices`, `Statements`, `Exports` to the rest of the system?**
  _69 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `SetupScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.0963855421686747 - nodes in this community are weakly interconnected._
- **Why does `AppDatabase` connect `AppDatabase` to `BillReceivable`, `FinancialYear`, `Party`, `LedgerAccountFinancialYearBalance`, `ProductFinancialYearBalance`, `AppRepository`, `Product`, `EmailAutomationRule`, `CsvTransferManager.kt`, `Query`, `InvoiceGenerator`, `Voucher`, `LedgerEntry`, `InvoiceGenerator.kt`, `Insert`, `AppViewModel.kt`, `BusinessProfile`, `Income`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `Voucher` (e.g. with `1. Invoice & PDF Engine` and `7. `vouchers` (`Voucher`)`) actually correct?**
  _`Voucher` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `TabletDashboardScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07023705004389816 - nodes in this community are weakly interconnected._