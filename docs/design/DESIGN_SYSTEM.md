# DESIGN_SYSTEM.md — Mavo

> Last updated: 2026-12-13
> Source of truth: `app/src/main/java/com/mavo/app/ui/Theme.kt` — `LayoutTokens`, `ShapeTokens`,
> `DimensionTokens`, `IconTokens`, `TextSizeTokens`, `Typography`
> Palette spec: `color_design_system_specification.md` (Cross-Platform 60:30:10, Electric Lime)

## Themes (Cross-Platform 60:30:10 — Electric Lime System)

Mavo uses a single canonical light theme (`MAVO`) built on the **Cross-Platform 60:30:10** color system with Samsung One UI component polish (flat off-white canvas, white-ish focus-block cards, pill controls, hairline borders, near-flat elevation). All theme requests (`ZERO`, `SAFFRON`, `SLATE`, `LEDGER`, `NIGHT`) and legacy preferences stored in SharedPreferences (`app_theme_prefs` → `selected_theme`) resolve directly to `AppTheme.MAVO`.

- **60% Dominant** (surfaces & backgrounds): Soft Off-White canvas (`#F9F9F6`, spec surface-base), white Elev-1 cards (`#FFFFFF` — one step above canvas, defined by border + shadow), Elev-2 nested wells/inputs (`#F1F3F5`), Elev-3 disabled (`#E9ECEF`)
- **30% Structural** (text, icons, borders, utility actions): Jet Black (`#121212`), Deep Charcoal (`#1A1D20`), Dark Slate (`#2B3035`), Neutral Dark (`#495057`), Muted (`#6C757D`), Dark Accent (`#0B0E11`)
- **10% Accent** (one focal action per screen): Electric Lime `#A8F542` (hero), `#8CE025` (flow), `#74C119` (pressed/focus), `#5C9E10` (text/icons on light)

| Theme Name | Key | 10% Accent | 60% Canvas | 30% Text & Structure | Dark? |
|------------|-----|------------|------------|----------------------|-------|
| Mavo (Canonical) | `MAVO` | `#8CE025` flow / `#A8F542` hero (Jet text, never white) | `#F9F9F6` (Soft Off-White canvas, white cards) | `#1A1D20` (Deep Charcoal) | No |
| Zero / Saffron / Slate / Ledger / Night | `ZERO`… | `#8CE025` | `#F9F9F6` | `#1A1D20` | No |

`AppTheme.fromName(themeName)` unconditionally returns `AppTheme.MAVO`. `ThemeRuntime.currentTheme` holds `AppTheme.MAVO`.
All composable screens draw on the flat `Surface.paperBackground` (`#F9F9F6`) canvas — no texture/grid overlay. Cards are white Elev-1 surfaces with a 1dp `border-light` + 1dp soft shadow (`shadow-deep` at 10% opacity); tonal icon buttons use the deeper Elev-3 tone (`#E9ECEF`) so back/close controls never blend into the light canvas.

### Accent ramp (`Lime` object)

| Token | Hex | Role |
|-------|-----|------|
| `lime50` | `#F6FFE6` | Ultra-light tint / hover wash |
| `lime100` | `#E7FFB8` | Selected chip / nav indicator tint |
| `lime200` | `#D3FF85` | Soft highlight (not used as a border — see focus note under Surfaces) |
| `lime300` | `#BEFF52` | Light accent highlight |
| `lime400` | `#A8F542` | Hero creation CTA (dashboard `+`, FABs) — Jet text only |
| `lime500` | `#8CE025` | Flow CTAs (Save / Continue / Add dialogs), Material `primary` |
| `lime600` | `#74C119` | Pressed state; input focus border |
| `lime700` | `#5C9E10` | Accent text/icons/links on light surfaces (`AppColors.primaryText`) |
| `lime800` | `#44770B` | Deep lime text on lime tints |
| `lime900` | `#2C5204` | Deepest lime (selected labels on lime-100) |

### Button hierarchy (one focal point per screen)

1. **Utility** (Add Party, Add Item, Create New, Preview, Select Logo): Dark Accent `#0B0E11` pill with white text — black button, never lime. Tonal Elev-2 is reserved for icon buttons and secondary rows.
2. **Hero creation** (dashboard Create, `+` FABs, initials avatar): Lime-400 `#A8F542`, Jet Black icon/text.
3. **Flow progression** (Save, Continue, wizard footers): Lime-500 `#8CE025`, Jet Black text (`PrimaryButton`) — the single lime focal action on its screen.
4. **Secondary**: tonal Elev-2 pill, charcoal text (`SecondaryButton`).
5. **Destructive**: Error filled (`#DC3545`, white text) for confirm actions, Error tint for icon discs — never lime.
6. **Selection** (segmented tabs, filter chips): segmented tabs use a light Elev-2 track (`#F1F3F5`, same treatment as the Reports tabs) with a white selected segment and charcoal text; selected chips are Dark Accent (`#0B0E11`) with white text. Lime is never the selection colour.
7. **Navigation**: Border Dark bar/rail (`#212529` — the spec's navigation-bar tone: darker than the canvas, not grey, not pure black); the selected destination is a white pill with Jet icon/label (never lime); unselected icons/labels are light grey (`#E9ECEF`) on the dark surface. The adjacent search button stays fully black (`#121212`) with a white icon, independent of the bar shade.
8. **Progress**: wizard step bars are Jet Black when reached (grey `#CED4DA` ahead). Icons and glyphs are Jet/Charcoal in light mode — accent colour is for fills and text accents, not icon tint.

---

## Dark Mode (from dark-mode spec, light is default)

Toggled in **Settings - Dark Mode** (Appearance card, animated sun/moon icon + switch; the row label/icon name the mode you'll switch TO — light mode shows moon + "Dark Mode" / "Light theme on", dark mode shows sun + "Light Mode" / "Dark theme on"), persisted as `dark_mode` in `app_theme_prefs`. Light remains the default (`false`). Toggling uses a **circular reveal from the switch UNDER the content**: a disc of the incoming background expands from (ON) or contracts to (OFF) the toggle behind the cards/text (above the scaffold canvas, ~500ms, no cover, no hold/fade). OFF flips the theme instantly (disc contracts over the held incoming-light canvas); ON keeps the light cards until the disc covers ~55%, then flips onto the already-dark canvas — so the expansion reads clearly in the gaps before landing, mirroring OFF instead of snapping. The scaffold canvas is held on the outgoing (ON) / incoming (OFF) colour during the reveal so the disc stays visible in the gaps; the first theme emission on cold start never plays a reveal. Status/navigation bar colours follow the *target* theme from the moment the reveal starts (no lagging bar flip). The reveal only plays when the Animations setting is on (immersive, the default); with animations off the theme snaps instantly. Defaults: Animations ON, Dark Mode OFF.

| Role | Light | Dark |
|------|-------|------|
| Canvas (`surface-base`) | `#F9F9F6` | `#16181D` (one shade lighter than pure-black obsidian, 2026-12-15) |
| Card (`surface-elev-1`) | `#FFFFFF` | `#1F2228` |
| Nested/elev-2, headers | `#F1F3F5` | `#272B33` |
| Inputs/elev-3, disabled | `#F1F3F5` / `#E9ECEF` | `#2E343E` |
| Borders/dividers | `#DEE2E6`-`#CED4DA` | `#2E343D` (subtle `#3B424D`) |
| Headings / body / secondary | `#1A1D20` / `#2B3035` / `#495057` | `#D8DBDF` / `#B9C0C8` / `#868E99` (dimmed one step 2026-12-15 so text doesn't glare) |
| Icons | Jet/Charcoal | Soft Off-White `#E3E6EA` |
| Focus border | Lime-600 `#74C119` | Lime-200 `#D3FF85` |
| Accent text (`primaryText`) | Lime-700 `#5C9E10` | Luminous Lime `#B5F75E` |
| Utility buttons | Dark Accent `#0B0E11`, white text | Light Accent `#D8DBDF`, obsidian text |
| Delete buttons | `#39404A` bg, red text (same dark-slate ground in both modes; deeper than Cancel, lighter than the old near-black `#0B0E11`) | `#39404A` bg, red text |
| Selected chips | Dark Accent bg, white text | Elev-3 (`#2E343E`) bg, soft white text (darkened 2026-12-14 — bright white selected pills glared on obsidian) |
| Wizard progress (reached) | Jet Black | Soft White `#E3E6EA` |
| KPI amounts (dashboard) | Uniform ink (`#1A1D20`); negatives show only a red `(−)` marker | Uniform soft white (`#D8DBDF`); negatives show only a soft-red `(−)` marker, amount itself white (2026-12-15) |

Rules: semantic status colours (success/error/warning/info, debit/credit, badges) are **identical in both modes** by developer instruction — the one exception is dashboard KPI card amounts, which use one uniform ink colour in both modes (light `#1A1D20`, dark `#D8DBDF`) with negatives marked only by a `(−)` prefix in red (light `#DC3545`, dark soft red `#E2959B`); positives show no sign. The KPI `highlight` colour remains only for the analytics popup chart. Lime hero/flow CTAs unchanged (Lime-400/500 with dark text). Navigation bar keeps Border Dark `#212529` in both modes (reads as elevated surface on the dark canvas); search button stays Jet `#121212` with white icon in both modes. Implementation: `Surface`/`TextColors`/`Lime` (50/100/700) are theme-aware getters reading `ThemeRuntime`; `ThemeColors` holds utility/delete/progress/chip action colours; `AppTheme.DARK` + `darkColorScheme` mirror the light scheme; status/navigation bar colours follow `currentTheme.statusBarColor`.

---

## Colors - Semantic & Accounting Status

Defined in `DesignTokens.kt` → `Semantic` and `Badge` objects. Foregrounds are theme-independent
spec primaries (identical in both modes by developer instruction); the background tints
(`successBg`/`errorBg`/`warningBg`/`infoBg`, and `debitBg`/`creditBg` via them) are theme-aware
getters with deep dark variants (`#0F2B1E`/`#33161B`/`#4D3D12`/`#152A4A`; warning lifted 2026-12-19
after device QA found the stock-attention card nearly invisible on the dark canvas) so banners and
total rows stay readable on the obsidian canvas — added 2026-12-14 after the device QA found
cream/pink tints with light text in dark mode. Badge text uses the darker paired shade from the same
tint families because the bright primaries fail 4.5:1 on their own tints.

| Token | Color Hex | Usage |
|-------|-----------|-------|
| `success` | `#198754` | Positive actions, credit, paid status (bg `#D1E7DD`) |
| `error` | `#DC3545` | Errors, debit, overdue, returns (bg `#F8D7DA`) |
| `warning` | `#8A6100` | Warnings, pending (bg `#FFF3CD`; bright `#FFC107` is unreadable as text) |
| `info` | `#0D6EFD` | Informational text/elements (bg `#CFE2FF`) |
| `debit` | `#DC3545` | DR amounts (bg `#F8D7DA`) |
| `credit` | `#198754` | CR amounts (bg `#D1E7DD`) |
| `chartIncome` | `#198754` | Income in financial charts |
| `chartExpense` | `#DC3545` | Expenses in financial charts |
| `chartPending` | `#8A6100` | Outstanding / pending balances |
| `chartNeutral` | `#495057` | Neutral analytics series |

---

## Tonal Surfaces (`Surface` object)

| Role | Hex Code | Usage |
|------|----------|-------|
| `background` / `paperBackground` | `#F9F9F6` | 60% Soft Off-White root canvas (spec surface-base) |
| `card` | `#FFFFFF` | Elev-1 white card / list surface |
| `cardBorder` | `#DEE2E6` | 1dp card outline (definition comes from border + shadow, not color contrast) |
| `input` | `#F1F3F5` | Elev-2 recessed input container |
| `inputDisabled` | `#E9ECEF` | Elev-3 disabled input container |
| `inputBorder` | `#DEE2E6` | Standard input border outline |
| `inputBorderFocus` | `#74C119` | Focused input border (Lime-600; spec Lime-200 is <1.5:1 on Elev surfaces) |
| `divider` | `#DEE2E6` | Hairline section dividers |
| `border` | `#CED4DA` | Heavier structural border |
| `borderLight` | `#DEE2E6` | Light container border |
| `shimmer` | `#E9ECEF` | Loading skeleton shimmer fill |
| `sectionHeaderBg` | `#F1F3F5` | Table/section header background (Elev-2) |
| `sectionHeaderText` | `#1A1D20` | Section header text |
| `tableHeaderText` | `#495057` | Table header text |
| `tableRowEven` | `#FFFFFF` | Even table row fill |
| `tableRowOdd` | `#F1F3F5` | Odd table row fill |
| `tinted` / `tintedStrong` | `#F4F8F0` / `#EBF3E3` | Lime-tinted active/selected surfaces |
| `shadowDeep` | `#151515` | Elevation shadow base (low opacity) |

Material 3 container roles map onto the same ladder: `surfaceContainerLowest` = white card, `Low`/`surfaceDim` = Soft Off-White canvas, `surface`/`Container`/`surfaceBright` = white Elev-1, `High`/`surfaceVariant` = Elev-2, `Highest` = Elev-3. `surfaceTint` is pinned to white so elevation never tints lime.

---

## Accent accessors (`AppColors`)

- `primary` (`#8CE025`): **filled containers only** — buttons, FABs, switch tracks, progress. Never text.
- `primaryText` / `primaryDark` (`#5C9E10` / `#44770B`): accent **text, icons, links** on light surfaces.
- `textOnPrimary` (`#121212`): Jet Black on any lime fill. Never white on lime.
- `borderFocus` / `inputBorderFocus` (`#74C119`): visible lime focus indication.

---

## Text Colors (`TextColors` object)

| Token | Hex Code | Contrast / Usage |
|-------|----------|------------------|
| `primary` | `#1A1D20` | Deep Charcoal headings & primary text (16.2:1 on canvas) |
| `secondary` | `#495057` | Neutral Dark subtitles and metadata (7.7:1) |
| `tertiary` | `#6C757D` | Muted captions and inactive icons |
| `onPrimary` | `#121212` | Jet Black on Lime (12.5:1; never white on Lime) |
| `onDark` | `#F9F9F6` | Off-white text on Dark Accent `#0B0E11` (>18:1) |
| `disabled` | `#ADB5BD` | Disabled text and icons |
| `label` | `#2B3035` | Dark Slate field and section labels |

---

## Spacing & Layout Tokens (`LayoutTokens`)

8pt spacing theory — one scale for the whole app:

1. **Every margin, padding and gap is a multiple of 8** (8 / 16 / 24 / 32 / 48 dp).
2. **Grouping (Gestalt proximity):** 8dp inside a group (related elements), 24dp between groups.
3. **One outer margin:** a single 16dp screen margin (`screenPadding`) so every surface lines up on
   the same edge.
4. **Cards:** equal padding on every side (16dp, `cardPadding`).
5. **Thumbs:** primary actions are large and low; every touch target is at least 48dp and takes the
   component's own shape (pill ripple stays pill, card ripple follows the card radius — see
   `premiumClickable(shape = …)`).

The only sub-8 value is the 1dp hairline, used for borders only — never spacing. Reference basis:
Material 3 layout grid (8dp spacing system) and Samsung One UI insets.

| Token                     | Value (dp) | Usage                                                      |
|---------------------------|-----------:|------------------------------------------------------------|
| `hairline`                |          1 | 1 dp subtle borders                                        |
| `micro` / `small`         |          8 | Inside-group spacing, row gap, icon gap                    |
| `medium` / `large`        |         16 | The one outer margin, card padding                         |
| `xl`                      |         24 | Between groups, section gap                                |
| `xxl`                     |         32 | Major section spacing                                      |
| `xxxl` / `minTouchTarget` |         48 | Minimum touch target (target, not glyph)                   |
| `screenPadding`           |         16 | The single outer screen margin                             |
| `cardPadding`             |         16 | Card internal padding (equal on all sides)                 |
| `cardCompactPadding`      |         16 | Compact card internal padding                              |
| `cardGap`                 |         24 | Gap between stacked cards (between groups)                 |
| `sectionGap`              |         24 | Gap between sections                                       |
| `paneGap`                 |         24 | Expanded split pane gap                                    |
| `compactPaneGap`          |         16 | Stacked compact pane gap                                   |
| `dialogPadding`           |         16 | Dialog internal padding (32 radius − 16 = 16 inner radius) |

---

## Shape Tokens (`ShapeTokens`)

8pt shape scale: tight small controls, open cards (24dp), large sheets/dialogs (32dp), fully-rounded
pills for pressables. **Concentric rule:** inner radius = outer radius − padding (card 24 − padding
16 = inner 8; dialog/sheet 32 − padding 16 = inner 16 = `inputRadius`), so nested corners stay
parallel.

| Token                                                              | Radius (dp) | Applied Component Shape                                             |
|--------------------------------------------------------------------|------------:|---------------------------------------------------------------------|
| `xs` / `small`                                                     |           8 | Inner corners inside cards, tiny tags                               |
| `medium` / `inputRadius`                                           |          16 | Inputs, compact controls (inner radius of dialogs/sheets)           |
| `large` / `cardRadius` / `xl`                                      |          24 | Cards, FABs, quick-action tiles                                     |
| `xxl` / `dialogRadius` / `sheetRadius` / `barRadius`               |          32 | Dialogs, bottom sheets, navigation bar container                    |
| `buttonRadius` / `chipRadius` / `badgeRadius` / `navItem` / `pill` |         999 | Buttons, filter chips, status badges, nav indicators, search fields |

Material 3 `Shapes` (components that take theme shapes) map: extraSmall 8, small 8, medium 24
(cards), large 24, extraLarge 32 (dialogs).

---

## Dimension Tokens (`DimensionTokens`) & Elevation (`ElevationTokens`)

| Token                                 | Value (dp) | Usage                                                                         |
|---------------------------------------|-----------:|-------------------------------------------------------------------------------|
| `borderThin`                          |          1 | Standard hairline borders                                                     |
| `borderThick`                         |          2 | Focused stroke, active outlines                                               |
| `buttonHeightSmall`                   |         48 | Compact actions (still at the touch-target floor)                             |
| `buttonHeightMedium`                  |         48 | Standard buttons (touch-target floor)                                         |
| `buttonHeightLarge`                   |         56 | Primary full-width CTA buttons (`PrimaryButton`, `SecondaryButton`)           |
| `buttonHeightHero`                    |         64 | Wizard / setup hero buttons                                                   |
| `inputHeight`                         |         56 | Form input text field minimum height                                          |
| `barHeight`                           |         56 | Top app bar height                                                            |
| `railWidth`                           |         88 | Medium / expanded navigation rail width                                       |
| `fabSize`                             |         56 | Floating action button size (20dp radius)                                     |
| Elevation `card` / `raised` / `modal` |  1 / 3 / 6 | Soft `shadow-deep` tint at 10% opacity; never heavy shadows on bordered cards |

Press feedback: shared buttons use the existing `pressScale` (0.97 spring, reduced-motion aware) — no animation on keyboard-initiated or high-frequency actions beyond press state.

---

## Icon & Text Size Tokens (`IconTokens`, `TextSizeTokens`)

### Icons
- `micro`: 12 dp | `small`: 16 dp | `medium`: 20 dp | `standard`: 24 dp | `large`: 32 dp | `xl`: 40 dp | `xxl`: 48 dp | `hero`: 64 dp
- UI glyphs and navigation icons: Jet Black `#121212` (selected states may use Lime-900 on lime-100 tints).

### Typography (Source of truth: `Type.kt`, fonts bundled in `res/font/`)

- **Display & Headings:** Manrope (`ManropeFontFamily`, static TTFs 400–800)
- **Body, Labels & Numerics:** Inter (`InterFontFamily`, static TTFs 400–700) with tabular figures (`tnum`)
- `NumericFontFamily` = `InterFontFamily`
- Legacy names `TomorrowFontFamily` / `DynaPuffFontFamily` remain as aliases (Manrope / Inter) so existing call sites compile unchanged.

| Style | Font Size | Line Height | Font Family | Weight | Letter Spacing |
|-------|-----------|-------------|-------------|--------|----------------|

Type scale grows by a fixed ratio **1.25** per step (10 → 13 → 16 → 20 → 25 → 31 → 39 sp); line
height is **~1.5×** the font size at every step. Body text colours meet WCAG AA **4.5:1** (tertiary
text and accent/semantic text shades were darkened one step to clear this on the canvas and on their
tints).

| `displayLarge` | 39 sp | 59 sp | Manrope | ExtraBold | -0.5 sp |
| `displayMedium` | 31 sp | 47 sp | Manrope | Bold | -0.3 sp |
| `displaySmall` | 31 sp | 47 sp | Manrope | Bold | 0 sp |
| `headlineLarge` | 25 sp | 38 sp | Manrope | Bold | -0.3 sp |
| `headlineMedium` | 25 sp | 38 sp | Manrope | SemiBold | 0 sp |
| `headlineSmall` | 20 sp | 30 sp | Manrope | SemiBold | 0 sp |
| `titleLarge` | 20 sp | 30 sp | Manrope | SemiBold | 0 sp |
| `titleMedium` | 16 sp | 24 sp | Manrope | SemiBold | -0.1 sp |
| `titleSmall` | 16 sp | 24 sp | Manrope | SemiBold | 0 sp |
| `bodyLarge` | 16 sp | 24 sp | Inter | Normal | 0 sp |
| `bodyMedium` | 16 sp | 24 sp | Inter | Normal | 0 sp |
| `bodySmall` | 13 sp | 20 sp | Inter | Normal | 0 sp |
| `labelLarge` | 16 sp | 24 sp | Inter | SemiBold | 0 sp |
| `labelMedium` | 13 sp | 20 sp | Inter | Medium | 0 sp |
| `labelSmall` | 10 sp | 15 sp | Inter | Medium | 0.2 sp |

Bundled static TTFs (latin subsets in `res/font/`) are deliberate: downloadable Google Fonts silently fell back to the device system font on devices where the provider download did not resolve, which destroyed the intended hierarchy. Bundling makes type deterministic offline and on first frame.

---

## Adaptive Windows & Layout Rules

Use Material 3 window width classes (`WindowWidthSizeClass`):

- **Compact:** Single-column workflow with floating pill bottom navigation (Border Dark `#212529`
  bar, white selection pill with Jet labels, light-grey unselected labels) and a Lime-400 hero FAB;
  the search button beside it stays fully black with a white icon. Segmented tabs (Vouchers/Parties)
  share one component: equal-weight segments, 4dp flush inset, light Elev-2 pill track with a dark
  selected segment that is a full pill on both ends (never M3 joined `itemShape` with one square
  end).
- **Medium / Expanded:** Navigation rail (88 dp width) with responsive 2-column or 3-column bento grids, split product/cart panes (`ResponsivePaneLayout`), and content width caps on wide screens.
- Viewing-area rule (One UI): titles/headers sit in the top viewing area; interactive groups sit below with consistent 16–20dp insets and grouped focus-block cards/lists.
