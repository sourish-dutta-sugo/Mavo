# COMPONENTS.md — Mavo

> Last updated: 2026-11-04

## Shared Components & Design System Composables

### AppIcons

- **File:** `ui/theme/AppIcons.kt`
- **Purpose:** Central semantic Lucide icon repository (`com.composables.icons.lucide`). Supplies icon glyphs across all screens, dialogs, sheets, navigation, and billing.
- **Where used:** Throughout all app UI screens, dialogs, sheets, navigation bar/rail, and action bars.

### Flat Canvas Background

- **File:** `MainActivity.kt` (root `Box` modifiers — no separate background component)
- **Purpose:** Flat 60% Soft Off-White canvas (`#F9F9F6`) behind all routes and system bars. No texture/grid overlay (One UI flat-canvas rule); definition comes from bordered Elev-1 cards.

### AdaptiveAppShell

- **File:** `ui/components/AdaptiveAppShell.kt`
- **Purpose:** Material 3 adaptive layout shell that switches between a compact floating pill bottom navigation bar (Elev-1 bar with soft shadow, Lime-100 selection pill, Lime-900 selected labels; Home, Vouchers, Parties, More, New Sale) and a medium/expanded navigation rail with a Lime-400 New Sale FAB (20dp radius, Jet icon).
- **Actions:** Home (`dashboard`), Vouchers (`vouchers`), Parties (`parties`), More (`settings`), and New Sale FAB/tab.
- **Where used:** `MainActivity.kt` wrapping top-level screen destinations.

### UiLoadStateNotice

- **File:** `ui/components/UiLoadStateNotice.kt`
- **Purpose:** Presents loading progress, confirmed-empty states, and retryable read errors without hiding cached content or showing uncached failures as empty states.
- **States:** Loading, confirmed empty with action, cached error with retry banner, uncached error with retry button.
- **Where used:** Dashboard, billing, vouchers, parties, products, reports, ledger books, income/expense, and Bank & Cash.

### LoadingIndicator

- **File:** `ui/components/LoadingIndicator.kt`
- **Purpose:** Theme-aware shimmer and skeleton loading placeholders using `Surface.shimmer` (`#E9ECEF`).
- **States:** Shimmer animation during asynchronous data reads, replaced seamlessly by content when loaded.
- **Where used:** List screens, dashboard summary cards, reports, and detail sheets.

### AnalyticsChart

- **File:** `ui/screens/AnalyticsChart.kt`
- **Purpose:** Shared interactive KPI analytics chart for the phone and tablet dashboard popups. X axis is time only (real hour/date labels from `computeAnalyticsPoints`: Today hourly, This Week daily, This Month every day, This Quarter weekly, This Year monthly); Y axis is money spanning negative values below a stronger zero line to positives above, with compact ₹ labels at the ends and at zero. Pinch zooms the time window around the fingers, two-finger drag pans, one-finger drag/tap scrubs a crosshair (date + exact ₹ tooltip pill, defaults to the latest bucket), double-tap or the Reset chip restores the full range. Line is one solid path with an area fill to the zero line and a marker at every zero crossing; Bar grows from zero up/down with a pill-shaped far end. There is no Pie chart type (removed entirely — only Line and Bar). No hint line in any mode; the tooltip pill sits in the top-right corner and carries no year. Plot padding hugs the card on phones: the phone left pad is sized from the widest ₹ label of the full range (text ~8dp from the card border, 6dp card padding) with 6dp right; tablet keeps a fixed 58dp / 10dp. X-axis date labels are vertical reading top-to-bottom (date first, e.g. "01" at the top then "Dec") and as dense as point spacing allows, with the bottom pad fitted to the longest label. A one-finger drag pans the window whenever zoomed in (at full fit it scrubs), and line/bar drawing is clipped to the plot with neighbour points included so zoomed edges run to the border.
- **Where used:** `MobileKpiAnalyticsPopup` (220dp portrait / 150dp landscape chart) and `TabletKpiAnalyticsPopup` (480dp portrait / remaining height landscape).

### ZeroUi Kit

- **File:** `ui/components/ZeroUi.kt`
- **Purpose:** Material 3 styled atomic controls matching the Cross-Platform 60:30:10 (Electric Lime) tokens with Samsung One UI polish:
  - `CircleIconButton`: 48 dp tonal Elev-2 circle icon button with hairline border.
  - `StepProgress`: Multi-step wizard indicator (Lime-500 active, Elev-3 inactive).
  - `WizardHeader` & `WizardTitle`: Standardized step headers with back/close navigation.
  - `ZbField`: Standardized 56 dp-minimum text field, Elev-2 container, Lime-600 focus border, Lime-700 cursor/focused label, tabular figures.
  - `PrimaryButton`: Lime-500 flow CTA, pill shape, 56 dp height, Jet text, 0.97 press-scale feedback.
  - `SecondaryButton`: Tonal Elev-2 pill, 56 dp height, charcoal text.
  - `FilterChip` & `SegmentedTabs`: Selected state is Lime-100 fill with Lime-900 label; unselected are Elev-1 with hairline borders.
  - `ZbCard`: Elev-1 cards (`#F8F9FA`), 20 dp radius, 1 dp `border-light`, 1 dp soft deep-shadow, 20 dp padding.
  - `SearchField`: Pill search field with leading search icon, clear button, visible hairline border.
  - `SectionLabel` & `EmptyState`: Muted tracked section headers; empty states use a lime-700 icon on an Elev-2 disc.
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
- **Purpose:** Root composition wrapper applying the Cross-Platform 60:30:10 Electric Lime palette (Soft Off-White `#F9F9F6`, Deep Charcoal `#1A1D20`, Lime-500 `#8CE025` / Lime-400 `#A8F542`) to Material 3 `ColorScheme` (surface-container roles mapped to the Elev-1/2/3 ladder, `surfaceTint` pinned to Elev-1) and `Shapes` (One UI radius scale), and providing custom CompositionLocals.
- **Where used:** `MainActivity.kt` (root of composition hierarchy).

### mavoInputColors / MavoTextFieldDefaults

- **File:** `ui/theme/AppTheme.kt`
- **Purpose:** Pre-configured `TextFieldColors` matching the Elev-2 input container (`#F1F3F5`, disabled `#E9ECEF`), Charcoal text (`#1A1D20`), Lime-600 focus border (`#74C119`), and Lime-700 cursor/focused label.
- **Where used:** All `OutlinedTextField` and `ZbField` inputs in the app.

### PremiumMotion

- **File:** `ui/animation/PremiumMotion.kt`
- **Purpose:** Core animation utilities providing frame-budget-conscious transitions:
  - `enterTransition` / `exitTransition`: Navigation transitions between routes.
  - `dialogEnter` / `dialogExit`: Dialog scale & fade animations.
  - `pressScale` / `m3SpringPress` / `clickableScale`: Non-intrusive tap feedback (scale down to 0.97, no translations/glows).
  - `premiumClickable` / `premiumCombinedClickable`: Wrapper modifiers enforcing unified tap feedback.
  - Respects system animator duration scale (disables motion when scale is zero).
