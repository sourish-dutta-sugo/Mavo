# Graph Report - Mavo  (2026-12-06)

## Corpus Check
- 137 files · ~156,296 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 21 file(s) not represented in the graph (top: .xml 11, (none) 3, .properties 3)

## Summary
- 1967 nodes · 6732 edges · 99 communities (74 shown, 25 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 286 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ece33607`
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
- AppDatabase
- .onCreate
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
- CsvTransferManager.kt
- RetailTextField
- UiLoadStateNotice
- usesNavigationRail
- ProductEditorScreen
- Expense
- TabletVouchersScreen
- file
- Flow
- Voucher
- LedgerEntry
- ReceiptAllocation
- PartyFinancialYearBalance
- ARCHITECTURE.md — Mavo
- AppTheme.kt
- common/ProfileFormSupport.kt
- UniversalSelectionController
- MavoUiTest.kt
- .load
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
- Income
- DocumentGenerator
- BillReceivable
- FinancialYear
- FinancialYearUtils
- NewVoucherScreen
- DECISIONS.md — Mavo
- ProductFinancialYearBalance
- AppIcons
- AGENTS.md — Mavo (Android)
- EmailAutomationRule
- PartiesScreen.kt
- SetupStep
- ROADMAP.md — Mavo Product Roadmap & Milestones
- Test
- MavoNavHost
- AdaptiveLayoutTest
- Mavo Documentation Index
- BillingScreen
- FirstRunFlow
- RequiredBusinessField
- CHANGE_REPORT_GUIDE.md — Mavo Change Reports
- SCREENS.md — Mavo
- GLOSSARY.md — Mavo
- DbInitState
- BarcodeScannerDialog.kt
- [0.0.01]
- TYPOGRAPHY.md — Mavo
- DOC_SYNC_MAP.md — Documentation Synchronization Matrix

## God Nodes (most connected - your core abstractions)
1. `AppViewModel` - 169 edges
2. `Voucher` - 82 edges
3. `Party` - 69 edges
4. `InvoiceGenerator` - 63 edges
5. `AppRepository` - 60 edges
6. `CircleIconButton()` - 59 edges
7. `BusinessProfile` - 57 edges
8. `AppDatabase` - 53 edges
9. `NewVoucherScreen()` - 47 edges
10. `Product` - 46 edges

## Surprising Connections (you probably didn't know these)
- `Flow 6: Data Backup, Restore & CSV Export` --references--> `CsvTransferManager`  [INFERRED]
  docs/design/USER_FLOWS.md → app/src/main/java/com/mavo/app/services/CsvTransferManager.kt
- `13. `ledger_accounts` (`LedgerAccount`)` --references--> `LedgerAccount`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt
- `7. `vouchers` (`Voucher`)` --references--> `Voucher`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt
- `D10: Process-Local Read Cache (`UiDataCache`)` --references--> `UiDataCache`  [INFERRED]
  docs/engineering/DECISIONS.md → app/src/main/java/com/mavo/app/ui/UiDataCache.kt
- `3. `parties` (`Party`)` --references--> `Party`  [INFERRED]
  docs/engineering/DATABASE.md → app/src/main/java/com/mavo/app/data/Entities.kt

## Import Cycles
- None detected.

## Communities (99 total, 25 thin omitted)

### Community 0 - "SetupScreen.kt"
Cohesion: 0.17
Nodes (4): MobilePair(), ProductOptionalFields(), TabletPair(), AppColors

### Community 1 - "TabletDashboardScreen.kt"
Cohesion: 0.07
Nodes (41): AnalyticsFilter, THIS_MONTH, THIS_QUARTER, THIS_WEEK, THIS_YEAR, TODAY, ChartType, BAR (+33 more)

### Community 2 - "MobileSettingsScreen.kt"
Cohesion: 0.10
Nodes (7): premiumFabEntrance(), pressScale(), blocksContent(), valueOrEmpty(), VoucherSortOption, voucherBadgeColor(), voucherBadgeColor()

### Community 4 - "MobileReportsScreen.kt"
Cohesion: 0.07
Nodes (47): filterHsnInput(), HsnLookup, HsnResult, AgedBillsListView(), BalanceSheetView(), DebtorsRemindersView(), DesktopReportMenuItem, GSTSummaryView() (+39 more)

### Community 5 - "PremiumMotion.kt"
Cohesion: 0.08
Nodes (24): cardExpandClickable(), cardExpandPress(), clickableScale(), dialogEnter(), dialogExit(), enterTransition(), exitTransition(), lazyScrollBlurEffect() (+16 more)

### Community 6 - "AppRepository"
Cohesion: 0.08
Nodes (4): AppRepository, FinancialYearCloseResult, JournalLine, VoucherSaveExtras

### Community 7 - "InvoiceGenerator"
Cohesion: 0.13
Nodes (14): AdditionalCharge, formatDueDateText(), formatMoney(), formatQty(), InvoiceDocument, InvoiceDocumentData, InvoiceGenerator, InvoicePaymentSnapshot (+6 more)

### Community 8 - "ZeroUi.kt"
Cohesion: 0.10
Nodes (22): ChipRow(), ChoiceChipRow(), CircleIconButton(), EmptyState(), PrimaryButton(), SearchField(), SecondaryButton(), SectionLabel() (+14 more)

### Community 9 - "AppDatabase"
Cohesion: 0.11
Nodes (7): EmailHistoryDao, FinancialYearAuditLogDao, AppDatabase, EmailHistory, FinancialYearAuditLog, 16. `financial_year_audit_logs` (`FinancialYearAuditLog`), 21. `email_history` (`EmailHistory`)

### Community 10 - ".onCreate"
Cohesion: 0.27
Nodes (13): Callback, ensureBankCashSourceVoucherColumn(), ensureBusinessProfileExtensionColumns(), ensureEmailAutomationTables(), ensureExpenseTable(), ensureFinancialYearColumnsAndIndexes(), ensureIncomeTable(), ensureLedgerEntryPartyIdColumn() (+5 more)

### Community 11 - "VouchersScreen.kt"
Cohesion: 0.06
Nodes (25): applyVoucherSorting(), DashedBadge(), extractBillText(), JournalLinesEditor(), JournalUiRow, LiveInvoicePreview(), orderedVoucherTypeTiles(), parseBillItemsFromText() (+17 more)

### Community 12 - "Query"
Cohesion: 0.09
Nodes (9): LedgerAccountDao, PartyDao, VoucherDao, VoucherItemDao, LedgerAccount, EditableLedgerAccountRow(), EditLedgerSheet(), LedgerAccountRow() (+1 more)

### Community 14 - "Voucher"
Cohesion: 0.24
Nodes (3): DocumentHtmlComponents, quotationFamilyHtml(), TaxInvoiceGenerator

### Community 15 - "WebViewPdfWriter.java"
Cohesion: 0.10
Nodes (7): Layout, PrintResultCallbackBridge, Write, Callback, WebViewPdfWriter, PrintResultCallbackBridge.Layout, PrintResultCallbackBridge.Write

### Community 16 - "LedgerEntry"
Cohesion: 0.10
Nodes (16): ProductDao, Product, AnalyticsFilter, THIS_MONTH, THIS_QUARTER, THIS_WEEK, THIS_YEAR, TODAY (+8 more)

### Community 17 - "DesignTokens.kt"
Cohesion: 0.08
Nodes (39): LoadingAvatar(), LoadingCard(), LoadingDefaults, LoadingListItem(), LoadingPlaceholder(), LoadingPreview(), LoadingRoundedPlaceholder(), loadingShimmerBrush() (+31 more)

### Community 18 - "AppViewModel"
Cohesion: 0.06
Nodes (4): AppViewModel, VoucherPrefillRequest, ifscVerifiedMessage(), IfscVerifyEffect()

### Community 19 - "UiLoadState"
Cohesion: 0.23
Nodes (9): Content, Empty, Error, Loading, Snapshot, UiDataCache, UiDataKey, UiLoadState (+1 more)

### Community 21 - "Insert"
Cohesion: 0.10
Nodes (9): BusinessProfileDao, EmailAccountDao, JournalDraftLineDao, LedgerAccountFinancialYearBalanceDao, EmailAccount, JournalDraftLine, LedgerAccountFinancialYearBalance, 19. `email_accounts` (`EmailAccount`) (+1 more)

### Community 22 - ".formatDate"
Cohesion: 0.14
Nodes (15): ExpensesScreen(), LedgerDraft, LedgerEntryScreen(), LedgerKind, LedgerListScreen(), LedgerRow, MobileExpensesScreen(), toLedgerRow() (+7 more)

### Community 24 - "DocumentType"
Cohesion: 0.07
Nodes (24): DocumentType, BILLS_PAYABLE, BILLS_RECEIVABLE, CREDIT_NOTE, DEBIT_NOTE, DELIVERY_CHALLAN, EXPENSE, GOODS_RECEIPT_NOTE (+16 more)

### Community 26 - "TabletInvoiceScreen.kt"
Cohesion: 0.06
Nodes (20): ExportResult, ExportStorageManager, ExportTarget, Backups, Exports, Invoices, Reports, Statements (+12 more)

### Community 28 - "RetailTextField"
Cohesion: 0.18
Nodes (14): normalizeIfsc(), RetailTextField(), WizardScaffold(), missingFieldsFor(), AdaptivePair(), ChoiceRow(), DraftUpdate, SetupBasicScreen() (+6 more)

### Community 29 - "UiLoadStateNotice"
Cohesion: 0.13
Nodes (11): usesNavigationRail(), UiLoadStateNotice(), BankCashScreen(), MobileAddTransactionForm(), MobileBankCashScreen(), TabletAddTransactionForm(), TabletBankCashScreen(), Financial-action checklist (+3 more)

### Community 30 - "usesNavigationRail"
Cohesion: 0.12
Nodes (12): DataManagementContent(), MobileSettingsScreen(), SettingsMenuSection(), SettingsRow(), SettingsScreen(), DataManagementContent(), SettingsMenuSection(), SettingsRow() (+4 more)

### Community 31 - "ProductEditorScreen"
Cohesion: 0.07
Nodes (29): ProductSheetMode, ADD, EDIT, ProductEditorScreen(), ProductSheetMode, ProductsScreen(), CollapsibleSectionCard(), DecimalField() (+21 more)

### Community 32 - "Expense"
Cohesion: 0.22
Nodes (3): ExpenseDao, Expense, 17. `expenses` (`Expense`)

### Community 33 - "TabletVouchersScreen"
Cohesion: 0.09
Nodes (23): applyVoucherSorting(), voucherBadgeColor(), voucherFilterLabel(), VoucherFilterOption, VoucherTabGroup, VoucherTypeCardData, voucherTypeLabel(), DashedBadge() (+15 more)

### Community 34 - "file"
Cohesion: 0.14
Nodes (3): UiLoadStateNoticeTest, UniversalSelectionControllerTest, AppThemeTest

### Community 35 - "Flow"
Cohesion: 0.21
Nodes (3): BankCashDao, BankCashTransaction, 11. `bank_cash_transactions` (`BankCashTransaction`)

### Community 36 - "Voucher"
Cohesion: 0.30
Nodes (5): BusinessProfile, Party, Voucher, VoucherItem, 1. Invoice & PDF Engine

### Community 37 - "LedgerEntry"
Cohesion: 0.20
Nodes (5): LedgerDao, LedgerEntry, LedgerStatementRow, LedgerStatementRow, 10. `ledger_entries` (`LedgerEntry`)

### Community 38 - "ReceiptAllocation"
Cohesion: 0.21
Nodes (3): ReceiptAllocationDao, ReceiptAllocation, 12. `receipt_allocations` (`ReceiptAllocation`)

### Community 39 - "PartyFinancialYearBalance"
Cohesion: 0.33
Nodes (3): PartyFinancialYearBalanceDao, PartyFinancialYearBalance, 4. `party_financial_year_balances` (`PartyFinancialYearBalance`)

### Community 40 - "ARCHITECTURE.md — Mavo"
Cohesion: 0.29
Nodes (7): ARCHITECTURE.md — Mavo, Architecture Pattern: MVVM (Model-View-ViewModel), Directory & Package Structure, Layer Responsibilities, Navigation Architecture, State Management & UI Read Cache (`UiDataCache`), Transaction Flow: Voucher Posting & Double-Entry Accounting

### Community 41 - "AppTheme.kt"
Cohesion: 0.17
Nodes (5): AppTheme, mavoInputColors(), MavoTextFieldDefaults, ThemeRuntime, ThemeViewModel

### Community 43 - "common/ProfileFormSupport.kt"
Cohesion: 0.17
Nodes (12): DetectedLocation, detectGstStateInfoFromLocation(), getLastKnownLocation(), hasLocationPermission(), missingFieldsFor(), missingRequiredBusinessFields(), normalizeStateKey(), RequiredBusinessField (+4 more)

### Community 46 - ".load"
Cohesion: 0.48
Nodes (3): ChangelogData, ChangelogEntry, ChangelogLoader

### Community 47 - "filterDecimalInput"
Cohesion: 0.27
Nodes (8): CollapsibleSectionCard(), DecimalField(), isLowStockAlertTriggered(), MobileProductsScreen(), ProductEditorScreen(), ProductEditorState, ProductRow(), toEditorState()

### Community 49 - "SetupStep"
Cohesion: 0.25
Nodes (8): SetupStep, Basic, Location, Onboarding1, Onboarding2, Permission, TaxBank, Terms

### Community 50 - "Surface"
Cohesion: 0.20
Nodes (12): AddPartyForm(), CollapsibleSectionCard(), EditPartyForm(), GroupedPartySurface(), MobilePartiesScreen(), PartyDetailScreen(), PartyDetailSkeleton(), PartyListRow() (+4 more)

### Community 51 - "screens/ProfileFormSupport.kt"
Cohesion: 0.25
Nodes (7): DetectedLocation, detectGstStateInfoFromLocation(), getLastKnownLocation(), hasLocationPermission(), normalizeStateKey(), resolveIndianStateInfo(), reverseGeocodeStateInfo()

### Community 52 - "TabletPartiesScreen"
Cohesion: 0.16
Nodes (18): filterDecimalInput(), resolveIndianStateInfo(), fetchPinLookup(), PinAutoFillEffect(), PinLookupResult, StateDropdownMenu(), CreatePartyInlineSheet(), AddPartyForm() (+10 more)

### Community 53 - "Modifier"
Cohesion: 0.24
Nodes (11): AppNavigationDestination, usesTwoPaneLayout(), AdaptiveNavigationBar(), AdaptiveNavigationRail(), bottomHeaderBlurEffect(), BottomHeaderCard(), horizontalEndHeaderBlurEffect(), horizontalStartHeaderBlurEffect() (+3 more)

### Community 54 - "BusinessProfileSettingsSection"
Cohesion: 0.33
Nodes (5): BankAndTaxSettingsSection(), BusinessProfileSettingsSection(), ChoiceRow(), SetupCard(), BusinessImageUploadSection()

### Community 55 - "FEATURES.md — Mavo"
Cohesion: 0.14
Nodes (13): Bank & Cash, Billing & Invoicing, Camera / Scanning, Data Management, Email & Communication, Expenses & Incomes, FEATURES.md — Mavo, Financial Year Management (+5 more)

### Community 56 - "Mavo 📒"
Cohesion: 0.15
Nodes (13): Build & Run, Built for Every MSME Sector, ⚡ Core Value Pillars, ✨ Feature Inventory (Android Reference), 🚀 Getting Started, 📄 License & Rights, Mavo 📒, 📊 Mavo vs. The Market (+5 more)

### Community 57 - "migrateLegacyDbFiles"
Cohesion: 0.22
Nodes (9): migrateLegacyDbFiles(), LegacyDbMigrationTest, DATABASE.md — Mavo, Version Tracking & Migration Helper, Build Environment & Execution Commands, Critical Test Paths, Pre-Completion Verification Checklist, Testing Infrastructure & Tooling (+1 more)

### Community 58 - "ResponsivePaneLayout"
Cohesion: 0.18
Nodes (7): ResponsivePaneLayout(), usesSplitPane(), ResponsivePaneLayoutTest, Direction, Mavo Responsive Compose Design, Required UI States, Responsive structure

### Community 59 - "VoucherDetailScreen.kt"
Cohesion: 0.20
Nodes (9): DeleteStatRow(), VoucherDeleteSheet(), DetailAction(), DetailHeader(), DetailTotalRow(), fullDate(), qtyLabel(), StatusPill() (+1 more)

### Community 60 - "PRODUCT.md — Mavo Product Definition"
Cohesion: 0.15
Nodes (12): 1. What Mavo Is, 2. Who Mavo Serves (Target Personas), 3. The Core Problems It Solves, 4. Product Design Principles, 5. Scope & Deliberate Boundaries, A. Retailers & Shop Owners, B. Wholesalers & Distributors, C. Manufacturers & Fabricators (+4 more)

### Community 62 - "Income"
Cohesion: 0.22
Nodes (3): IncomeDao, Income, 18. `incomes` (`Income`)

### Community 63 - "DocumentGenerator"
Cohesion: 0.44
Nodes (7): DocumentGenerator, DocumentGeneratorRegistry, CreditNoteGenerator, DeliveryChallanGenerator, ProFormaInvoiceGenerator, QuotationGenerator, SalesOrderGenerator

### Community 65 - "BillReceivable"
Cohesion: 0.27
Nodes (3): BillReceivableDao, BillReceivable, 15. `bills_receivable` (`BillReceivable`)

### Community 66 - "FinancialYear"
Cohesion: 0.29
Nodes (3): FinancialYearDao, FinancialYear, 1. `financial_years` (`FinancialYear`)

### Community 68 - "NewVoucherScreen"
Cohesion: 0.10
Nodes (22): LabeledStepProgress(), NewVoucherScreen(), VouchersScreen(), AdaptiveAppShell, AppIcons, COMPONENTS.md — Mavo, GraphPaperBackground, LoadingIndicator (+14 more)

### Community 69 - "DECISIONS.md — Mavo"
Cohesion: 0.20
Nodes (10): D10: Process-Local Read Cache (`UiDataCache`), D2: Single AppRepository (Central Repository Pattern), D3: Room (SQLite) Local-Only Storage, D4: Defensive Database Schema Execution (`Migrations.kt`), D5: Financial Year Scoping on All Data, D6: Mavo Loop 60:30:10 Canonical Theme System, D7: HTML → WebView → PDF Invoice Generation, D8: Direct JavaMail SMTP & OAuth for Email Dispatch (+2 more)

### Community 71 - "ProductFinancialYearBalance"
Cohesion: 0.33
Nodes (3): ProductFinancialYearBalanceDao, ProductFinancialYearBalance, 6. `product_financial_year_balances` (`ProductFinancialYearBalance`)

### Community 73 - "AGENTS.md — Mavo (Android)"
Cohesion: 0.25
Nodes (8): AGENTS.md — Mavo (Android), Changelog entry format, Database protection rules — CRITICAL, Definition of done, Read these docs first, Versioning rules, What agents must NOT do, What this project is

### Community 74 - "EmailAutomationRule"
Cohesion: 0.15
Nodes (10): EmailAutomationRuleDao, EmailAutomationRule, 13. `ledger_accounts` (`LedgerAccount`), 14. `ledger_account_financial_year_balances` (`LedgerAccountFinancialYearBalance`), 20. `email_automation_rules` (`EmailAutomationRule`), 2. `business_profile` (`BusinessProfile`), 3. `parties` (`Party`), 7. `vouchers` (`Voucher`) (+2 more)

### Community 75 - "PartiesScreen.kt"
Cohesion: 0.46
Nodes (4): AddPartyForm(), EditPartyForm(), PartiesScreen(), PartyDetailScreen()

### Community 77 - "SetupStep"
Cohesion: 0.25
Nodes (8): SetupStep, Basic, Location, Onboarding1, Onboarding2, Permission, TaxBank, Terms

### Community 78 - "ROADMAP.md — Mavo Product Roadmap & Milestones"
Cohesion: 0.25
Nodes (8): 🐛 Known Issues & Backlog, 📍 Phase 0: Core Foundation (Current State — v2.2.x), ⚡ Phase 1: Rapid Invoicing & Workflow Accelerators (Next Up), 🏢 Phase 2: Dynamic Business Mode Engine, 💻 Phase 3: Cross-Platform KMP Rebuild (Desktop & Web), ☁️ Phase 4: Multi-Device Cloud & Department Workspace, ROADMAP.md — Mavo Product Roadmap & Milestones, 🧭 Strategic Vision & Phases

### Community 82 - "MavoNavHost"
Cohesion: 0.13
Nodes (12): AppContent(), invoiceRoute(), MainActivity, MainAppEntry(), MavoNavHost(), navigateToTopLevel(), newVoucherRoute(), partyDetailRoute() (+4 more)

### Community 85 - "Mavo Documentation Index"
Cohesion: 0.33
Nodes (6): 🤖 Agent Rules & Protocols, 📜 Changes & Release History, ⚙️ Engineering & Architecture, Mavo Documentation Index, 📦 Product & Features, 🎨 UI & Design System

### Community 87 - "FirstRunFlow"
Cohesion: 0.33
Nodes (5): FirstRunFlow(), OnboardingDots(), OnboardingNotesScreen(), SplashScreen(), Flow 1: First Launch & Business Setup Wizard

### Community 88 - "RequiredBusinessField"
Cohesion: 0.40
Nodes (5): missingRequiredBusinessFields(), RequiredBusinessField, Address, BusinessName, PinCode

### Community 89 - "CHANGE_REPORT_GUIDE.md — Mavo Change Reports"
Cohesion: 0.40
Nodes (5): CHANGE_REPORT_GUIDE.md — Mavo Change Reports, Copy-Paste Report Template, Naming Convention, Purpose & Requirement, Required Report Sections

### Community 91 - "SCREENS.md — Mavo"
Cohesion: 0.33
Nodes (5): Adaptive Top-Level Navigation, Full Screen Map & File Hierarchy, Navigation Flow Diagram, Navigation Structure, SCREENS.md — Mavo

### Community 92 - "GLOSSARY.md — Mavo"
Cohesion: 0.33
Nodes (5): Accounting & Transaction Terms, App Architecture & Data Terms, GLOSSARY.md — Mavo, Indian GST & Compliance Terms, TODO / Planned Terms

### Community 93 - "DbInitState"
Cohesion: 0.50
Nodes (4): DbInitState, Error, Loading, Success

### Community 96 - "[0.0.01]"
Cohesion: 0.40
Nodes (4): [0.0.01], Added, Changed, CHANGELOG.md — Mavo

### Community 98 - "TYPOGRAPHY.md — Mavo"
Cohesion: 0.40
Nodes (4): Financial & Form Numeric Formatting Rules, Type Scale Specification, TYPOGRAPHY.md — Mavo, Typography System

### Community 100 - "DOC_SYNC_MAP.md — Documentation Synchronization Matrix"
Cohesion: 0.67
Nodes (3): Change Mapping Matrix, DOC_SYNC_MAP.md — Documentation Synchronization Matrix, Verification Checklist

## Knowledge Gaps
- **69 isolated node(s):** `Error`, `Loading`, `Success`, `THIS_MONTH`, `THIS_QUARTER` (+64 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 395 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **25 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppViewModel` connect `AppViewModel` to `SetupScreen.kt`, `TabletDashboardScreen.kt`, `MobileSettingsScreen.kt`, `MobileProductsScreen.kt`, `MobileReportsScreen.kt`, `AppRepository`, `InvoiceGenerator`, `VouchersScreen.kt`, `Query`, `MainActivity.kt`, `LedgerEntry`, `UiLoadState`, `.formatDate`, `AppViewModel.kt`, `TabletInvoiceScreen.kt`, `RetailTextField`, `UiLoadStateNotice`, `usesNavigationRail`, `ProductEditorScreen`, `Expense`, `TabletVouchersScreen`, `Flow`, `Voucher`, `LedgerEntry`, `ReceiptAllocation`, `ARCHITECTURE.md — Mavo`, `filterDecimalInput`, `Surface`, `TabletPartiesScreen`, `BusinessProfileSettingsSection`, `VoucherDetailScreen.kt`, `Income`, `BillReceivable`, `FinancialYearUtils`, `NewVoucherScreen`, `PartiesScreen.kt`, `MavoNavHost`, `BillingScreen`, `FirstRunFlow`, `DbInitState`?**
  _High betweenness centrality (0.211) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppViewModel` (e.g. with `Layer Responsibilities` and `State Management & UI Read Cache (`UiDataCache`)`) actually correct?**
  _`AppViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Error`, `Loading`, `Success` to the rest of the system?**
  _69 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `TabletDashboardScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06599597585513078 - nodes in this community are weakly interconnected._
- **Why does `Voucher` connect `Voucher` to `TabletDashboardScreen.kt`, `MobileSettingsScreen.kt`, `MobileProductsScreen.kt`, `MobileReportsScreen.kt`, `AppRepository`, `InvoiceGenerator`, `AppDatabase`, `VouchersScreen.kt`, `Query`, `Voucher`, `LedgerEntry`, `AppViewModel`, `InvoiceGenerator.kt`, `Insert`, `AppViewModel.kt`, `CsvTransferManager.kt`, `TabletVouchersScreen`, `QuotationGenerator.kt`, `DocumentGenerator`, `EmailAutomationRule`, `BillingScreen`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `Voucher` (e.g. with `1. Invoice & PDF Engine` and `7. `vouchers` (`Voucher`)`) actually correct?**
  _`Voucher` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `MobileSettingsScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.09550396708786366 - nodes in this community are weakly interconnected._