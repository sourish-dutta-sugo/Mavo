# COMPONENTS.md — Mavo

> Last updated: 2026-11-04

## Shared Components & Design System Composables

### AppIcons

- **File:** `ui/theme/AppIcons.kt`
- **Purpose:** Central semantic Lucide icon repository (`com.composables.icons.lucide`). Supplies icon glyphs across all screens, dialogs, sheets, navigation, and billing.
- **Where used:** Throughout all app UI screens, dialogs, sheets, navigation bar/rail, and action bars.

### GraphPaperBackground

- **File:** `ui/components/GraphPaperBackground.kt`
- **Purpose:** Renders the 60% Peach Paper background canvas (`#F6E0CF`) with a subtle grid overlay.
- **Where used:** Root content in `MainActivity.kt`, drawn behind all routes and system bars.

### AdaptiveAppShell

- **File:** `ui/components/AdaptiveAppShell.kt`
- **Purpose:** Material 3 adaptive layout shell that switches between a compact bottom navigation bar (Home, Vouchers, Parties, More, New Sale) and a medium/expanded navigation rail with a New Sale FAB.
- **Actions:** Home (`dashboard`), Vouchers (`vouchers`), Parties (`parties`), More (`settings`), and New Sale FAB/tab.
- **Where used:** `MainActivity.kt` wrapping top-level screen destinations.

### UiLoadStateNotice

- **File:** `ui/components/UiLoadStateNotice.kt`
- **Purpose:** Presents loading progress, confirmed-empty states, and retryable read errors without hiding cached content or showing uncached failures as empty states.
- **States:** Loading, confirmed empty with action, cached error with retry banner, uncached error with retry button.
- **Where used:** Dashboard, billing, vouchers, parties, products, reports, ledger books, income/expense, and Bank & Cash.

### LoadingIndicator

- **File:** `ui/components/LoadingIndicator.kt`
- **Purpose:** Theme-aware shimmer and skeleton loading placeholders using `Surface.shimmer` (`#E8D2C1`).
- **States:** Shimmer animation during asynchronous data reads, replaced seamlessly by content when loaded.
- **Where used:** List screens, dashboard summary cards, reports, and detail sheets.

### ZeroUi Kit

- **File:** `ui/components/ZeroUi.kt`
- **Purpose:** Material 3 expressively styled atomic controls matching the Mavo Loop 60:30:10 design tokens:
  - `CircleIconButton`: 48 dp touch target icon button.
  - `StepProgress`: Multi-step wizard indicator.
  - `WizardHeader` & `WizardTitle`: Standardized step headers with back/close navigation.
  - `ZbField`: Standardized 52 dp text field with 10% Mango Punch focus outline.
  - `PrimaryButton` & `SecondaryButton`: Standard CTA buttons with 12 dp rounded corners.
  - `FilterChip` & `SegmentedTabs`: Tabbed and filtered data controls.
  - `ZbCard`: Bordered paper surface cards (`#FAF0E6`).
  - `SearchField`: Standardized search bar with leading search icon and clear button.
  - `SectionLabel` & `EmptyState`: Standard section headers and empty list illustrations.
- **Where used:** First-run setup wizard, settings, vouchers, parties, products, and ledger screens.

### SharedComponents

- **File:** `ui/screens/common/SharedComponents.kt`
- **Purpose:** Reusable feature-level composable widgets:
  - `RetailTextField`: Thin delegate over `ZbField` with label-above formatting and optional focus targets.
  - `StateDropdownMenu`: Indian state code selector dropdown with auto-detection support.
  - `WizardScaffold`: Common layout chrome for wizard steps (header, scrollable body, pinned footer CTA).
- **Where used:** All setup wizard steps (`FirstRunFlow.kt`, `SetupScreen.kt`) and input forms.

### VoucherItemSheet

- **File:** `ui/screens/VoucherItemSheet.kt`
- **Purpose:** Bottom sheet for adding/editing a line item on a voucher.
- **Features:** Real-time calculation of taxable amount, CGST, SGST, IGST, discount (percentage or amount), and total item value.
- **Where used:** `NewVoucherScreen` across all voucher types.

### PartySheets

- **File:** `ui/screens/PartySheets.kt`
- **Purpose:** Bottom sheets for customer/supplier creation, editing, and party summary.
- **Where used:** `PartiesScreen`, `NewVoucherScreen` (party selection picker).

### BarcodeScannerDialog

- **File:** `ui/screens/BarcodeScannerDialog.kt`
- **Purpose:** Camera preview overlay for scanning product barcodes or reading text via CameraX and ML Kit.
- **Where used:** `ProductsScreen` (barcode field), `NewVoucherScreen` (line item scanning).

### ProductOptionalFields

- **File:** `ui/screens/ProductOptionalFields.kt`
- **Purpose:** Collapsible form section for optional inventory parameters (batch number, expiry date, serial number, secondary unit, conversion factor).
- **Where used:** `ProductsScreen` product creation and editing forms.

### BusinessProfileSettingsSection

- **File:** `ui/screens/BusinessProfileSettingsSection.kt`
- **Purpose:** Form for viewing and editing business profile parameters (business name, address, GSTIN, PAN, bank details, logo, signature).
- **Where used:** Inline section inside `SettingsScreen`.

### EmailAutomationSection

- **File:** `ui/screens/EmailAutomationSection.kt`
- **Purpose:** Interface for setting up automated email rules, managing linked email accounts, and viewing email dispatch logs.
- **Where used:** `SettingsScreen`.

### ProfileFormSupport

- **File:** `ui/screens/common/ProfileFormSupport.kt`
- **Purpose:** Validation helpers, step sequence logic, and GSTIN/PIN auto-lookup trigger functions.
- **Where used:** `FirstRunFlow`, `BusinessProfileSettingsSection`.

---

## Theme & Animation Composables

### MavoTheme

- **File:** `ui/theme/AppTheme.kt`
- **Purpose:** Root composition wrapper applying the 60:30:10 Mavo Loop palette (Peach Paper `#F6E0CF`, Aubergine Ink `#3A263A`, Mango Punch `#F2A83B`) to Material 3 `ColorScheme` and providing custom CompositionLocals.
- **Where used:** `MainActivity.kt` (root of composition hierarchy).

### mavoInputColors / MavoTextFieldDefaults

- **File:** `ui/theme/AppTheme.kt`
- **Purpose:** Pre-configured `TextFieldColors` matching the 60% Peach input container (`#FAF0E6`), Aubergine text (`#3A263A`), and Mango Punch focus border (`#F2A83B`).
- **Where used:** All `OutlinedTextField` and `ZbField` inputs in the app.

### PremiumMotion

- **File:** `ui/animation/PremiumMotion.kt`
- **Purpose:** Core animation utilities providing frame-budget-conscious transitions:
  - `enterTransition` / `exitTransition`: Navigation transitions between routes.
  - `dialogEnter` / `dialogExit`: Dialog scale & fade animations.
  - `pressScale` / `m3SpringPress` / `clickableScale`: Non-intrusive tap feedback (scale down to 0.97, no translations/glows).
  - `premiumClickable` / `premiumCombinedClickable`: Wrapper modifiers enforcing unified tap feedback.
  - Respects system animator duration scale (disables motion when scale is zero).
