# DESIGN_SYSTEM.md — Mavo

> Last updated: 2026-11-04  
> Source of truth: `ui/theme/` package — `DesignTokens.kt`, `AppTheme.kt`, `AppColors.kt`, `Type.kt`

## Themes (Mavo Loop 60:30:10 System)

Mavo uses a single canonical soothing light theme (`MAVO`) built on the **60:30:10 Mavo Loop** color system. All theme requests (`ZERO`, `SAFFRON`, `SLATE`, `LEDGER`, `NIGHT`) and legacy preferences stored in SharedPreferences (`app_theme_prefs` → `selected_theme`) resolve directly to `AppTheme.MAVO`.

- **60% Dominant Base**: Peach Paper canvas (`#F6E0CF`), Peach Card Surface (`#FAF0E6`), Grouped Surface (`#EED6C2`)
- **30% Structural Medium**: Aubergine Ink structure & text (`#3A263A`), Medium Aubergine (`#5E455E`), Soft Aubergine (`#8A718A`)
- **10% Accent Punch**: Mango Punch (`#F2A83B`), Light Mango (`#FADAA8`)

| Theme Name | Key | 10% Accent | 60% Canvas | 30% Text & Structure | Dark? |
|------------|-----|------------|------------|----------------------|-------|
| Mavo (Canonical) | `MAVO` | `#F2A83B` (Mango Punch) | `#F6E0CF` (Peach Paper) | `#3A263A` (Aubergine Ink) | No |
| Zero / Saffron / Slate / Ledger / Night | `ZERO`… | `#F2A83B` | `#F6E0CF` | `#3A263A` | No |

`AppTheme.fromName(themeName)` unconditionally returns `AppTheme.MAVO`. `ThemeRuntime.currentTheme` holds `AppTheme.MAVO`.
All composable screens draw on `Surface.paperBackground` (`#F6E0CF`). Material 3 surfaces remain opaque behind text, fields, and financial data.

---

## Colors — Semantic & Accounting Status

Defined in `DesignTokens.kt` → `Semantic` and `Badge` objects. Theme-independent.

| Token | Color Hex | Usage |
|-------|-----------|-------|
| `success` | `#386641` | Positive actions, credit, paid status (bg `#E4EFE2`) |
| `error` | `#9E2A2B` | Errors, debit, overdue, returns (bg `#F9E8E8`) |
| `warning` | `#B5651D` | Warnings, pending, receipt vouchers (bg `#F9EFE6`) |
| `info` | `#5A485A` | Informational text/elements (bg `#ECE3EC`) |
| `debit` | `#9E2A2B` | DR amounts (bg `#F9E8E8`) |
| `credit` | `#386641` | CR amounts (bg `#E4EFE2`) |
| `chartIncome` | `#386641` | Income in financial charts |
| `chartExpense` | `#9E2A2B` | Expenses in financial charts |
| `chartPending` | `#B5651D` | Outstanding / pending balances |
| `chartNeutral` | `#705B70` | Neutral analytics series |

---

## Tonal Surfaces (`Surface` object)

| Role | Hex Code | Usage |
|------|----------|-------|
| `background` / `paperBackground` | `#F6E0CF` | 60% Peach Paper root canvas |
| `card` | `#FAF0E6` | Light Peach card surface |
| `cardBorder` | `#E5CCA8` | Soft card border outline |
| `input` | `#FAF0E6` | Input text field container background |
| `inputBorder` | `#DEC3B1` | Standard input border outline |
| `inputBorderFocus` | `#F2A83B` | Focused input border (10% Mango Punch) |
| `divider` | `#E6CCA8` | Hairline section dividers |
| `border` | `#DFC4AF` | General container border |
| `borderLight` | `#EED6C2` | Light container border |
| `shimmer` | `#E8D2C1` | Loading skeleton shimmer fill |
| `sectionHeaderBg` | `#EED6C2` | Table/section header background |
| `tableRowEven` | `#FAF0E6` | Even table row fill |
| `tableRowOdd` | `#F4DDD0` | Odd table row fill |

---

## Text Colors (`TextColors` object)

| Token | Hex Code | Contrast / Usage |
|-------|----------|------------------|
| `primary` | `#3A263A` | 30% Aubergine Ink (10.8:1 contrast on Peach Paper) |
| `secondary` | `#5E455E` | Medium Aubergine subtitle and body text |
| `tertiary` | `#8A718A` | Soft Aubergine captions and placeholders |
| `onPrimary` | `#3A263A` | Aubergine Ink on Mango Punch (6.9:1 contrast; never white on Mango) |
| `onDark` | `#FFFFFF` | High-contrast white text on dark overlays |
| `disabled` | `#A693A6` | Disabled text and icons |
| `label` | `#5E455E` | Field and section labels |

---

## Spacing & Layout Tokens (`LayoutTokens`, `SpacingTokens`)

All layout padding, margins, gaps, and heights follow a 4 dp grid (4 / 8 / 12 / 16 / 24 / 32 / 48 dp).

| Token | Value (dp) | Usage |
|-------|-----------:|-------|
| `hairline` | 1 | 1 dp subtle borders |
| `micro` | 4 | Tiny spacing |
| `small` | 8 | Compact spacing, row gap, icon gap |
| `medium` | 12 | Card gap, compact padding |
| `large` | 16 | Standard screen padding, card padding, pane gap |
| `xl` | 24 | Dialog padding, section gap |
| `xxl` | 32 | Major section spacing |
| `xxxl` / `minTouchTarget` | 48 | Minimum accessible touch target |
| `paneGap` | 16 | Expanded split pane gap |
| `compactPaneGap` | 12 | Stacked compact pane gap |

---

## Shape Tokens (`ShapeTokens`)

| Token | Radius (dp) | Applied Component Shape |
|-------|------------:|-------------------------|
| `xs` | 4 | Tiny chips, tags |
| `small` / `chipRadius` | 8 | Filter chips, small tags |
| `medium` / `buttonRadius` / `inputRadius` | 12 | Buttons, input text fields |
| `navItem` | 14 | Navigation rail / bar active indicator |
| `large` / `cardRadius` / `dialogRadius` | 16 | Cards, dialogs |
| `xl` / `sheetRadius` | 24 | Bottom sheet top corners |
| `xxl` / `barRadius` | 28 | Navigation bar corners |
| `pill` / `badgeRadius` | 999 | Status badges, pill buttons, avatars |

---

## Dimension Tokens (`DimensionTokens`)

| Token | Value (dp) | Usage |
|-------|-----------:|-------|
| `borderThin` | 1 | Standard hairline borders |
| `borderThick` | 2 | Focused stroke, active outlines |
| `buttonHeightSmall` | 36 | Compact CTA buttons |
| `buttonHeightMedium` | 44 | Standard buttons |
| `buttonHeightLarge` | 52 | Primary full-width CTA buttons |
| `buttonHeightHero` | 56 | Wizard / setup hero buttons |
| `inputHeight` | 52 | Form input text field height |
| `barHeight` | 56 | Top app bar & bottom navigation bar |
| `railWidth` | 88 | Medium / expanded navigation rail width |
| `fabSize` | 52 | Floating action button size |

---

## Icon & Text Size Tokens (`IconTokens`, `TextSizeTokens`)

### Icons
- `micro`: 12 dp | `small`: 16 dp | `medium`: 20 dp | `standard`: 24 dp | `large`: 32 dp | `xl`: 40 dp | `xxl`: 48 dp | `hero`: 64 dp

### Typography (Source of truth: `Type.kt`)
- **Display & Headings:** `DynaPuffFontFamily` (`res/font/dynapuff.ttf`)
- **Body, Labels & Numerics:** `TomorrowFontFamily` (`res/font/tomorrow_*.ttf`)
- `NumericFontFamily` = `TomorrowFontFamily` (proportional, highly legible financial figures).

| Style | Font Size | Line Height | Font Family | Weight | Letter Spacing |
|-------|-----------|-------------|-------------|--------|----------------|
| `displayLarge` | 32 sp | 40 sp | DynaPuff | Bold | -0.5 sp |
| `displayMedium` | 28 sp | 36 sp | DynaPuff | Bold | -0.3 sp |
| `displaySmall` | 24 sp | 32 sp | DynaPuff | Bold | 0 sp |
| `headlineLarge` | 24 sp | 32 sp | DynaPuff | Bold | -0.3 sp |
| `headlineMedium` | 20 sp | 28 sp | DynaPuff | SemiBold | 0 sp |
| `headlineSmall` | 18 sp | 24 sp | DynaPuff | SemiBold | 0 sp |
| `titleLarge` | 20 sp | 28 sp | DynaPuff | SemiBold | 0 sp |
| `titleMedium` | 16 sp | 22 sp | DynaPuff | SemiBold | 0 sp |
| `titleSmall` | 14 sp | 20 sp | DynaPuff | SemiBold | 0 sp |
| `bodyLarge` | 16 sp | 24 sp | Tomorrow | Normal | 0.5 sp |
| `bodyMedium` | 14 sp | 20 sp | Tomorrow | Normal | 0.2 sp |
| `bodySmall` | 12 sp | 16 sp | Tomorrow | Normal | 0 sp |
| `labelLarge` | 14 sp | 20 sp | Tomorrow | SemiBold | 0 sp |
| `labelMedium` | 12 sp | 16 sp | Tomorrow | Medium | 0 sp |
| `labelSmall` | 11 sp | 16 sp | Tomorrow | Medium | 0.5 sp |

---

## Adaptive Windows & Layout Rules

Use Material 3 window width classes (`WindowWidthSizeClass`):
- **Compact:** Single-column workflow with bottom navigation bar.
- **Medium / Expanded:** Navigation rail (88 dp width) with responsive 2-column or 3-column bento grids, split product/cart panes (`ResponsivePaneLayout`), and content width caps on wide screens.
