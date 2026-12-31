# Mavo — App Store & Play Store Screenshot Specification

> Generated: 2026-12-31  
> App ID: `com.mavo.app` (`versionName = "0.0.01"`, `minSdk = 24`, `targetSdk = 35`)  
> Brand tagline: **Record. Transact. Grow.**  
> Runtime source of truth: [`app/src/main/java/com/mavo/app/ui/Theme.kt`](../../app/src/main/java/com/mavo/app/ui/Theme.kt) and [`app/src/main/java/com/mavo/app/MainActivity.kt`](../../app/src/main/java/com/mavo/app/MainActivity.kt)

This document specifies **8 primary Play Store / App Store screenshots ("appshots")**—plus **3 bonus wired slides** for App Store's 10-slot limit and tablet listings—grounded strictly in features that are **currently wired into the UI and reachable from `MainActivity.kt`**. Every typography value, dimension, component, and icon mapping comes directly from runtime Kotlin code, not older design docs.

---

## Stale Doc Warning

Do **not** copy tokens from older repository docs when building store frames:

- [`docs/design/TYPOGRAPHY.md`](TYPOGRAPHY.md) references a removed path (`ui/theme/Type.kt`) and an outdated scale (`32 / 28 / 24 / 20 / 18 / 14 / 12 / 11 sp`). Runtime `Theme.kt` uses a **1.25 scale**: `39 / 31 / 25 / 20 / 16 / 13 / 10 sp`.
- `brand/tokens/mavo.tokens.json` differs from runtime semantic colors. Runtime `Theme.kt` (`Warning` object) uses `#D32F2F` (red), `#B8860B` (yellow), and `#2E7D32` (green), and routes `successBg`, `errorBg`, and `warningBg` to `Surface.sectionHeaderBg`.

---

## Global Design System Quick Reference (`Theme.kt`)

### Font Families
Static TTFs bundled in `app/src/main/res/font/`:
- **Headings / Display / Titles (`ManropeFontFamily`):** `manrope_regular`, `manrope_medium`, `manrope_semibold`, `manrope_bold`, `manrope_extrabold`
- **Body / Labels / Numerics (`InterFontFamily`, aliased as `NumericFontFamily`):** `inter_regular`, `inter_medium`, `inter_semibold`, `inter_bold` — tabular figures (`fontFeatureSettings = "tnum"`) enabled on all `body*` and `label*` styles.

### Typography Scale (`Typography` & `TextSizeTokens`)

| Style | Size | Line Height | Font Family | Weight | Letter Spacing | Notes |
|---|---|---|---|---|---|---|
| `displayLarge` | `39.sp` | `59.sp` | Manrope | ExtraBold | `-0.5.sp` | Tablet KPI amount / popup total |
| `displayMedium` | `31.sp` | `47.sp` | Manrope | Bold | `-0.3.sp` | Analytics headline amount |
| `displaySmall` | `31.sp` | `47.sp` | Manrope | Bold | `0.sp` | Secondary display metric |
| `headlineLarge` | `25.sp` | `38.sp` | Manrope | Bold | `-0.3.sp` | Business name, tablet screen titles |
| `headlineMedium` | `25.sp` | `38.sp` | Manrope | SemiBold | `0.sp` | Section headline |
| `headlineSmall` / `titleLarge` | `20.sp` | `30.sp` | Manrope | SemiBold | `0.sp` | Phone screen titles, Net Total |
| `titleMedium` | `16.sp` | `24.sp` | Manrope | SemiBold | `-0.1.sp` | Row headers, group titles |
| `titleSmall` | `16.sp` | `24.sp` | Manrope | SemiBold | `0.sp` | Sub-headers |
| `bodyLarge` / `bodyMedium` | `16.sp` | `24.sp` | Inter | Normal | `0.sp` | `tnum`; primary copy & inputs |
| `bodySmall` | `13.sp` | `20.sp` | Inter | Normal | `0.sp` | `tnum`; subtitles & captions |
| `labelLarge` | `16.sp` | `24.sp` | Inter | SemiBold | `0.sp` | `tnum`; CTAs & action labels |
| `labelMedium` | `13.sp` | `20.sp` | Inter | Medium | `0.sp` | `tnum`; chips, table headers |
| `labelSmall` | `10.sp` | `15.sp` | Inter | Medium | `0.2.sp` | `tnum`; timestamps, micro-labels |

### Color Palette (`AppTheme`, `Lime`, `Ink`, `Surface`, `TextColors`, `Warning`)

| Token | Light Mode | Dark Mode | Role |
|---|---|---|---|
| `backgroundPrimary` / `screenBg` | `#F9F9F6` | `#16181D` | App canvas |
| `backgroundSecondary` / `cardBg` | `#FFFFFF` | `#1F2228` | Card surfaces |
| `backgroundTertiary` / `sectionHeaderBg` | `#F1F3F5` | `#272B33` | Sunken wells, quick-action tiles, badge bg |
| `Surface.input` | `#F1F3F5` | `#2E343E` | Text fields |
| `Surface.inputDisabled` | `#E9ECEF` | `#2E343E` | Disabled fields |
| `Surface.cardBorder` / `divider` / `inputBorder` | `#DEE2E6` | `#2E343D` | Hairlines and card borders |
| `Surface.border` | `#CED4DA` | `#3B424D` | Stronger outlines |
| `Surface.inputBorderFocus` | `#74C119` | `#D3FF85` | Focused field outline |
| `Surface.navInactive` | `#E9ECEF` | `#B9C0C8` | Inactive floating nav icons/labels |
| `textPrimary` | `#1A1D20` | `#D8DBDF` | Primary text |
| `textSecondary` | `#495057` | `#868E99` | Secondary text |
| `textTertiary` (`AppTheme` / `TextColors`) | `#5C636A` | `#5D646E` / `#9AA2AC` | Muted labels / hints |
| `Lime.lime50` / `lime100` (`goldLight`) | `#F6FFE6` / `#E7FFB8` | `#19240D` / `#263B11` | Tinted lime highlights, Net Total band |
| `Lime.lime200` / `lime300` | `#D3FF85` | `#BEFF52` | Accent highlights |
| `Lime.lime400` (`BrandColors.mangoPunch` / `gold`) | `#A8F542` | `#A8F542` | Hero Create tile & accent highlights |
| `Lime.lime500` (`accentPrimary`) | `#8CE025` | `#8CE025` | Primary accent & tablet report bars |
| `Lime.lime600` / `lime700` | `#74C119` / `#5C9E10` | `#74C119` / `#B5F75E` | Focus border & info accent |
| `Lime.lime800` / `lime900` | `#44770B` / `#2C5204` | `#44770B` / `#2C5204` | `primaryText` (light) / `onPrimaryContainer` |
| `Ink.jet` / `Ink.borderDark` / `Ink.slate` / `Ink.darkAccent` | `#121212` / `#212529` / `#2B3035` / `#0B0E11` | same | Floating pill nav (`#212529`), selected chips, dark utility pills |
| `Warning.green` / `Warning.red` / `Warning.yellow` | `#2E7D32` / `#D32F2F` / `#B8860B` | same | Credit/success, debit/error, pending/warning |

### Layout, Shape, Icon, Dimension & Elevation Tokens

- **`LayoutTokens`:** `hairline=1.dp`, `micro=8.dp`, `small=8.dp`, `medium=16.dp`, `large=16.dp`, `xl=24.dp`, `xxl=32.dp`, `xxxl=48.dp`, `minTouchTarget=48.dp`, `screenPadding=16.dp`, `cardPadding=16.dp`, `cardGap=24.dp`, `itemGap=8.dp`, `sectionGap=24.dp`, `paneGap=24.dp`, `compactPaneGap=16.dp`, `dialogPadding=16.dp`.
- **`ShapeTokens`:** `xs=8.dp`, `small=8.dp`, `medium=16.dp` (`cardRadius`, `inputRadius`), `large=24.dp` (`dialogRadius`, `sheetRadius`), `xl=24.dp`, `xxl=32.dp` (`barRadius`), `pill=999.dp` (`buttonRadius`, `chipRadius`, `badgeRadius`, `navItem`).
- **`IconTokens`:** `micro=12.dp`, `small=16.dp`, `medium=20.dp`, `standard=24.dp`, `large=32.dp`, `xl=40.dp`, `xxl=48.dp`, `hero=64.dp`.
- **`DimensionTokens`:** `borderThin=1.dp`, `borderThick=2.dp`, `buttonHeightSmall/Medium=48.dp`, `buttonHeightLarge=56.dp`, `buttonHeightHero=64.dp`, `inputHeight=56.dp`, `barHeight=56.dp`, `railWidth=88.dp`, `fabSize=56.dp`, `avatarSmall/Medium/Large=32/40/48.dp`.
- **`ElevationTokens`:** `none=0.dp`, `card=1.dp`, `raised=3.dp`, `modal=6.dp`, `spotShadowAlpha=0.10f`.

### Icon Library (`com.composables.icons.lucide.Lucide` via `AppIcons`)
Key mappings used across the featured screens:

`Home -> House`, `Vouchers -> ReceiptText`, `Parties -> Users`, `Settings -> Settings`, `Add -> Plus`, `Moon -> Moon`, `Sun -> Sun`, `Back -> ArrowLeft`, `Close/Clear -> X`, `User -> User`, `Check -> Check`, `Search -> Search`, `Remove -> Minus`, `Edit -> Pencil`, `ChevronDown -> ChevronDown`, `ChevronRight -> ChevronRight`, `BookOpen -> BookOpen`, `ReceiptLong/Receipt -> Receipt`, `Tag -> Tag`, `Items -> Package`, `CheckCircle -> CircleCheck`, `FilePdf/RequestQuote/Description -> FileText`, `Warning -> TriangleAlert`, `Delete -> Trash2`, `ClipboardText -> ClipboardList`, `Share -> Share2`, `Print -> Printer`, `ArrowsLeftRight -> ArrowLeftRight`, `Truck -> Truck`, `Money -> Banknote`, `Card -> CreditCard`, `Lock -> Lock`, `Store -> Store`, `Download -> Download`, `Upload -> Upload`, `Calendar -> Calendar`, `CalendarMonth -> CalendarDays`, `Paperclip -> Paperclip`, `ArrowDown -> ArrowDown`, `ArrowUp -> ArrowUp`, `ArrowRight -> ArrowRight`, `Notification -> Bell`, `Email -> Mail`, `Phone -> Phone`, `Location -> MapPin`, `Business -> Building2`, `Calculator -> Calculator`, `CurrencyRupee -> IndianRupee`, `Clock -> Clock`, `Wallet -> Wallet`, `Hash -> Hash`, `Map -> Map`, `History -> History`, `Database -> Database`, `Info -> Info`, `ChartLine -> TrendingUp`, `Bank -> Landmark`, `Percent -> Percent`, `Sale -> BadgePercent`, `Purchase -> ShoppingBag`, `Filter -> Filter`, `Sort -> ArrowUpDown`, `Shield -> Shield`, `ScrollText -> ScrollText`, `Github -> Github`, `Linkedin -> Linkedin`, `Heart -> Heart`.

Brand drawables: `R.drawable.ic_mavo_logo` / `R.drawable.ic_mavo_logo_on_dark`.

---

## Primary 8 Store Screenshots (Play Store 8-Slot Lineup)

Every single screen below is live, wired in `MainActivity.kt`, and safe to showcase in production store listings.

---

### Slide 1 — Command Center Home Dashboard & Floating Navigation Shell

- **One-line header/tag:** `Your whole shop in one offline screen.`
- **Competes with:** Vyapar, myBillBook, Khatabook, and Zoho Invoice mobile dashboards.
- **Entry route:** Start destination (`Routes.Dashboard`).
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Home.kt` (`DashboardScreen`, `DashboardScreenContent`, `DashboardKpiHorizontalGrid`, `CompactKpiCard`, `DashboardQuickActionsRow`, `DashboardQuickActionItem`, `DashboardRecentTransactionsSection`, `KpiAmountText`)
  - `app/src/main/java/com/mavo/app/ui/Navigation.kt` (`AdaptiveNavigationBar`, `AdaptiveNavigationRail`)
  - `app/src/main/java/com/mavo/app/ui/Overlays.kt` (`FloatingSearchButton`, `UniversalSearchOverlay`)
  - `app/src/main/java/com/mavo/app/MainActivity.kt` (shell host, floating bar & search button sizing)
  - `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Wired feature moments to highlight:**
  - Business header with logo, FY label, live date, and business name.
  - Horizontal fading KPI card strip (`Sales`, `Purchase`, `Profit & Loss`, `Receivables`, `Payables`, `Cash Account`, `Bank & UPI`, `Inventory`, plus conditional `GST`). On tablet, each card adds a Catmull-Rom sparkline.
  - 4-tile Quick Actions row (`Products` or `Services`, `Chart of Accounts`, `Reports`, and the hero lime `#A8F542` `Create` tile).
  - `Recent` transactions card (`Name` / `Amount` strip, signed `₹` amounts with `+` / `−`, tap row to open voucher detail, `See all` navigates to Vouchers).
  - Dark floating pill `AdaptiveNavigationBar` (`#212529` with animated white sliding pill indicator) paired with the circular `FloatingSearchButton` launching `UniversalSearchOverlay`.
- **Exact text sizes & weights:**
  - FY / date header: `16.sp` phone / `20.sp` tablet, Bold.
  - Business name: `25.sp`, Bold.
  - KPI title: `13.sp` Medium (`textSecondary`) phone / `16.sp` Medium (`textPrimary`) tablet.
  - KPI amount (`KpiAmountText`): `16.sp` Bold phone / `39.sp` tablet (`Inter`, `tnum`).
  - Quick Action label: `13.sp` phone / `16.sp` tablet, Medium (`Inter`).
  - `Recent` header: `16.sp` phone / `20.sp` tablet, Bold; `See all`: `16.sp`.
  - Recent table strip (`Name` / `Amount`): `13.sp`, Bold; empty state: `13.sp` phone / `16.sp` tablet.
  - Floating nav labels: `13.sp` phone (`large = false`) / `16.sp` tablet (`large = true`), Bold selected / Medium unselected.
- **Exact spacing, dimensions, shapes:**
  - Page horizontal padding: `16.dp` phone; `32.dp` tablet portrait; `24.dp` start / `40.dp` end tablet landscape.
  - Header top/bottom padding: `16.dp` / `8.dp`; vertical gap `16.dp`; logo `52.dp` phone / `60.dp` tablet; text-column gap `8.dp`.
  - Scroll content top/bottom padding: `16.dp` / `80.dp`; vertical section spacing `16.dp`.
  - KPI card: phone `165.dp × 88.dp`, `16.dp` padding, `8.dp` card gap, `ShapeTokens.card` (`16.dp`), `0.dp` elevation; tablet `340.dp × 204.dp`, `16.dp` padding, `16.dp` gap, sparkline stroke `3f` with vertical line at `62%` width.
  - Quick Action tiles: `60.dp` phone / `88.dp` tablet square (`16.dp` radius), `8.dp` phone / `16.dp` tablet horizontal gap, `8.dp` / `16.dp` label spacer, `4.dp` vertical padding; hero tile fill `Lime.lime400` (`#A8F542`), standard tile fill `AppColors.sectionHeaderBg`.
  - Recent card: `16.dp` radius phone / `24.dp` tablet, `1.dp` border, `0.dp` elevation, strip padding `16.dp` phone / `32.dp` tablet horizontal and `8.dp` vertical, list `heightIn(max = 380.dp)` phone / `480.dp` tablet.
  - Floating nav bar: outer horizontal padding `24.dp`, bottom `8.dp`, container `CircleShape`, `#212529` fill, `1.dp` `#2B3035` border, `4.dp` inner padding, `3.dp` shadow (`0.10f` spot alpha), item height `52.dp` phone / `64.dp` tablet.
  - `FloatingSearchButton`: default `52.dp` in `Overlays.kt`, sized `60.dp` phone / `72.dp` tablet in `MainActivity.kt` bottom bar (`62.dp` rail variant), `CircleShape`, `#212529` fill.
- **Components used:** `Card`, `LazyRow` (`horizontalFadeEdges`), `HorizontalDivider`, `Canvas` (tablet sparkline), `AdaptiveNavigationBar` / `AdaptiveNavigationRail`, `FloatingSearchButton`, `CircleShape`, `DropdownMenu` (note: non-clickable bell — see Exclusion Audit).
- **Icons (`AppIcons` → `Lucide`):**
  - Quick Actions: `Items -> Package`, `BookOpen -> BookOpen`, `ClipboardText -> ClipboardList`, `Add -> Plus` (`26.dp` phone / `38.dp` tablet).
  - Bottom Nav: `Home -> House`, `Vouchers -> ReceiptText`, `Parties -> Users`, `Settings -> Settings` (`20.dp` phone / `30.dp` tablet; rail `24.dp` compact / `30.dp` standard).
  - Search orb: `Search -> Search` (`24.dp` phone / `28.dp` tablet / `26.dp` rail variant).
- **Capture note:** Populate realistic FY data (do **not** shoot `₹0.00` KPIs as seen in `brand/screenshots/ui-light-home.png`). Pair a **Light Mode** primary frame with an optional **Dark Mode** showcase variant (`#16181D` canvas / `#1F2228` cards / `#A8F542` hero tile). Do **not** draw callouts on the top-right bell icon (`Home.kt:606-620`).

---

### Slide 2 — Interactive KPI Analytics Sheet (Pinch-Zoom Line & Bar)

- **One-line header/tag:** `Pinch, pan, and read every rupee.`
- **Competes with:** Zoho Invoice/Books analytics, TallyPrime mobile trends.
- **Entry route:** Tap any KPI card on `Routes.Dashboard`.
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Home.kt` (`KpiAnalyticsPopup`, `AnalyticsStat`)
  - `app/src/main/java/com/mavo/app/ui/screens/KpiChart.kt` (`computeAnalyticsPoints`, `AnalyticsChart`)
  - `app/src/main/java/com/mavo/app/ui/Controls.kt` (`ZbCard`, `OptionChipFlow`)
  - `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Wired feature moments to highlight:**
  - Instant modal sheet (phone) or spacious dialog (tablet) with metric total, period filter (`Today`, `Week`, `Month`, `Quarter`, `Year`), and chart-type switch (`Line` / `Bar`).
  - Interactive gestures on `AnalyticsChart`: pinch-to-zoom, 1-finger pan when zoomed, 1-finger scrub crosshair with floating tooltip pill, vertical date axis labels, zero baseline, compact `₹` labels (`k`, `L`).
  - `Highest`, `Lowest`, and `Average` summary stat cards (`ZbCard`).
- **Exact text sizes & weights:**
  - Phone sheet title: `25.sp` Bold; summary total: `31.sp` Bold.
  - Tablet dialog title: `31.sp` Bold; summary total: `39.sp` Bold (`displayLarge`).
  - `Filter: ...` and `Chart: ...` pill buttons: `13.sp`, SemiBold.
  - Filter/Chart dialog titles: `20.sp`; `Save` / `Cancel`: `13.sp` phone / `16.sp` tablet.
  - Chart axis labels & selected crosshair tooltip pill: `10.sp` phone / `13.sp` tablet.
- **Exact spacing, dimensions, shapes:**
  - Phone sheet: `16.dp` vertical spacing, filter/chart pills `padding(horizontal = 16.dp, vertical = 8.dp)`, `8.dp` gap, `ShapeTokens.pillShape`, `1.dp` border (`Surface.cardBorder`), chart inside `ZbCard(contentPadding = 6)` with `220.dp` portrait / `150.dp` landscape height, stat cards in 2-col row (`16.dp` gap) + full-width `Average` (`ZbCard(contentPadding = 12)`).
  - Tablet dialog: outer margin `96.dp × 32.dp` landscape / `24.dp` portrait, `24.dp` corner radius, `24.dp` inner padding, inline `300.dp`-wide stat cards (`24.dp` gap) in landscape, chart `480.dp` height portrait / flexible `fillMaxSize` landscape.
- **Components used:** `ModalBottomSheet` (phone), `Dialog` (tablet), `AlertDialog` + `OptionChipFlow`, pill `Button`, `ZbCard`, `Canvas` (`AnalyticsChart`), `AnalyticsStat`.
- **Icons (`AppIcons` → `Lucide`):** Pure typographic/chart sheet — no leading icons on pills or stat cards.
- **Capture note:** Best shot in **Dark Mode** or **Light Mode** with multi-week realistic sales/profit variance so the gradient line or pill-capped bars pop visually.

---

### Slide 3 — 20-Type Voucher Entry Wizard + On-Device Bill OCR

- **One-line header/tag:** `Twenty vouchers. Zero accounting jargon.`
- **Competes with:** Vyapar bill maker, myBillBook GST billing, TallyPrime voucher entry, receipt/bill scanners.
- **Entry route:** Home lime `Create` tile, or Vouchers lime `+` FAB (`Routes.NewVoucher` with morph transition).
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/VoucherForm.kt` (`NewVoucherScreen`, `ParsedBillItemsDialog`, `JournalLinesEditor`)
  - `app/src/main/java/com/mavo/app/ui/screens/VoucherPreview.kt` (`VoucherItemEntrySheet`, `VoucherTicketPreview`)
  - `app/src/main/java/com/mavo/app/ui/screens/Vouchers.kt` (`VoucherTypePickerPane`)
  - `app/src/main/java/com/mavo/app/data/BusinessKind.kt` (dynamic `allowedVoucherTypes`)
  - `app/src/main/java/com/mavo/app/ui/Controls.kt` (`LabeledStepProgress`)
  - `app/src/main/java/com/mavo/app/ui/Motion.kt` (`MorphOrigins.createFab`)
- **Wired feature moments to highlight:**
  - Type picker grid filtered dynamically by business/selling kind (products vs. services, retailer/wholesaler/manufacturer).
  - Guided 3-step `LabeledStepProgress` (`Details` → `Items` → `Review`) with autosaving drafts.
  - **On-device ML Kit text recognition** (`play-services-mlkit-text-recognition` in `app/build.gradle.kts:132`): upload a purchase bill photo → `Extract Items from Bill` → review & edit extracted rows in `ParsedBillItemsDialog` before importing.
  - Auto CGST/SGST vs. IGST detection, `Apply Same GST to All Items`, `Part Payment` + credit due dates, receipt/payment bill allocation, additional charges + transport/E-Way Bill fields, and `VoucherItemEntrySheet` (discounts, godown, batch/expiry/serial).
- **Exact text sizes & weights:**
  - Type picker header: `20.sp` Bold (`Vouchers.kt:1084`); tile label: `13.sp`; search hint: `13.sp`.
  - Step progress labels, item rows, and inline controls follow `Theme.kt` (`13.sp` captions / `16.sp` body & labels).
- **Exact spacing, dimensions, shapes:**
  - Voucher type picker tile (`VoucherForm.kt:2112`): `108.dp` height phone / `152.dp` tablet; `VoucherTypePickerPane` tile (`Vouchers.kt:1132-1138`): `120.dp` height, `16.dp` corner radius, `8.dp` icon-to-label gap; search pill `32.dp` radius.
  - `LabeledStepProgress`: card with `ShapeTokens.card` (`16.dp`), `16.dp` horizontal outer margin, `1.dp` `Surface.cardBorder`, `ElevationTokens.card` (`1.dp`).
  - Tablet landscape shows draggable split with live ticket review beside the form.
- **Components used:** `LabeledStepProgress`, `OptionChipFlow`, `VoucherItemEntrySheet`, `ParsedBillItemsDialog`, `JournalLinesEditor`, `VoucherTicketPreview`, `CircleIconButton`.
- **Icons (`AppIcons` → `Lucide`):**
  - Type cards (`Vouchers.kt:1196-1208`): `RequestQuote -> FileText`, `ArrowsLeftRight -> ArrowLeftRight`, `Truck -> Truck`, `ReceiptLong -> Receipt`, `Description -> FileText`, `Store -> Store`, `Money -> Banknote`, `Card -> CreditCard`, `Items -> Package`, `Edit -> Pencil` (`30.dp` in `VoucherTypePickerPane`).
  - Navigation: `Back -> ArrowLeft`.
- **Capture note:** **Shoot in Light Mode.** `VoucherForm.kt` contains hardcoded `Color(0xFFFFFFFF)` backgrounds on pending-invoice / charge inputs (`lines 3866, 4680, 4683, 4762, 4765, 4829, 4832, 4877, 4880`), so Light Mode keeps contrast clean. Best visual hero frame: either Step 2 (`Items` with `Extract Items from Bill` / `ParsedBillItemsDialog`) or the 3-column Type Picker grid.

---

### Slide 4 — Scalloped Ticket Preview, PDF Viewer & 1-Tap Conversion

- **One-line header/tag:** `Quote once. Convert to invoice in one tap.`
- **Competes with:** Zoho Invoice PDF templates, Vyapar quotation/challan conversion.
- **Entry route:** Tap any voucher row → `Routes.VoucherDetail` → tap `PDF` → `Routes.Invoice`.
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Vouchers.kt` (`VoucherDetailScreen`, `DetailHeader`, `DetailAction`)
  - `app/src/main/java/com/mavo/app/ui/screens/VoucherPreview.kt` (`TicketShape`, `VoucherTicketPreview`, `TableRowLayout`)
  - `app/src/main/java/com/mavo/app/ui/screens/InvoiceViewer.kt` (`InvoiceScreen`)
  - `app/src/main/java/com/mavo/app/services/InvoicePdf.kt`
  - `app/src/main/java/com/mavo/app/services/InvoiceTemplates.kt` (`TaxInvoiceGenerator`, `QuotationGenerator`, `ProFormaInvoiceGenerator`, `SalesOrderGenerator`, `DeliveryChallanGenerator`, `CreditNoteGenerator`, `DebitNoteGenerator`)
  - `app/src/main/java/com/mavo/app/MainActivity.kt` (conversion routing at lines 1403–1423)
- **Wired feature moments to highlight:**
  - Signature **scalloped `TicketShape` voucher receipt** (`VoucherTicketPreview`) with side punch cutouts, sawtooth bottom edge, `inverseSurface` header strip with vertical accent bar, bordered line-item table, and lime-tinted `Net Total` highlight band (`AppColors.goldLight`).
  - Five-action bottom bar: `Edit`, `Share`, `PDF`, `Print`, `Delete`.
  - Full `InvoiceScreen` WebView PDF preview powered by 7 generator classes in `InvoiceTemplates.kt`, with zoom out/in, `Share`, `Save As`, `Print`, `Edit`, `Close`.
  - **1-tap document conversion button** (`InvoiceViewer.kt:407-411`): `Convert to Invoice` (`QUOTATION`, `SALES_ORDER`), `Convert Challan to Invoice` (`DELIVERY_CHALLAN`), `Convert to Tax Invoice` (`PROFORMA`), `Convert to Purchase` (`PURCHASE_ORDER`, and `GOODS_RECEIPT_NOTE` mapped in `MainActivity.kt:1407-1410`).
- **Exact text sizes & weights:**
  - `DetailHeader` title: `20.sp` phone / `25.sp` tablet, Bold.
  - Ticket header title: `16.sp`; secondary line: `13.sp`; party/meta labels: `13.sp`; values: `16.sp`.
  - Line-item table header, rows, and tax summary rows: `13.sp`.
  - `Net Total` label: `16.sp`; `Net Total` amount: `20.sp` Bold.
  - Bottom `DetailAction` labels: `13.sp`.
- **Exact spacing, dimensions, shapes:**
  - `TicketShape` (`VoucherPreview.kt:692-695`): `sideCutoutRadius = 13.dp`, `cornerRadius = 16.dp`, `toothWidth = 14.dp`, `toothDepth = 10.dp` (step = `toothWidth * 1.6f`).
  - Ticket header accent bar: `24.dp` tall (secondary band `20.dp`); metadata gap `8.dp`.
  - `DetailHeader`: `padding(horizontal = 16.dp, vertical = 16.dp)`, back button `48.dp` phone / `56.dp` tablet.
  - `DetailAction` icon box: `48.dp × 48.dp`, `16.dp` radius, `Surface.sectionHeaderBg` fill, `1.dp` `Surface.cardBorder`, `8.dp` gap to label.
  - `InvoiceScreen` WebView card: `16.dp` corner radius.
- **Components used:** Custom `Shape` (`TicketShape`), `VoucherTicketPreview`, `TableRowLayout`, `DetailHeader`, `DetailAction`, `CircleIconButton`, WebView PDF viewer, `VoucherDeleteSheet`.
- **Icons (`AppIcons` → `Lucide`):**
  - `VoucherDetailScreen`: `Back -> ArrowLeft`, `Edit -> Pencil`, `Share -> Share2`, `FilePdf -> FileText`, `Print -> Printer`, `Delete -> Trash2` (`20.dp` inside `48.dp` boxes; `Delete` tinted `AppColors.error`).
  - `InvoiceScreen`: `Back -> ArrowLeft`, `Remove -> Minus` (zoom out), `Add -> Plus` (zoom in), `Share -> Share2`, `Download -> Download` (Save As), `Print -> Printer`, `Edit -> Pencil`, `Close -> X`.
- **Capture note:** Great split-composition frame—show the scalloped `TicketShape` (`VoucherDetailScreen`) in full, or feature the `InvoiceScreen` PDF preview displaying the crisp GST invoice and the bottom `Convert to Invoice` pill. **Do NOT claim or paste a UPI QR code on the invoice PDF** (see Exclusion Audit).

---

### Slide 5 — Vouchers Register & Chronological Batch Actions

- **One-line header/tag:** `Every bill, sorted to the second.`
- **Competes with:** Vyapar transaction list, myBillBook invoice register, Khatabook entry log.
- **Entry route:** Bottom bar `Vouchers` tab.
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Vouchers.kt` (`VouchersScreen`, `VouchersScreenContent`, `VoucherFilterSortRow`, `voucherGroupedListItems`, `VoucherListRow`, `DashedBadge`, `VoucherOptionDialog`)
  - `app/src/main/java/com/mavo/app/ui/Controls.kt` (`SegmentedTabs`, `CircleIconButton`, `UniversalSelectionTopAppBar`, `VoucherDeleteSheet`)
  - `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Wired feature moments to highlight:**
  - `SegmentedTabs`: `All` / `Posted` / `Drafts`.
  - Filter & Sort controls with 8 sort orders (`Default order`, `Newest First`, `Oldest First`, `Highest Amount`, `Lowest Amount`, `Voucher Number`, `Party Name (A–Z)`, `Party Name (Z–A)`).
  - Chronological day headers grouping rounded `card` rows with crisp type-colored icon circles, party name, subtitle, right-aligned signed `₹` amounts (`tnum`), timestamps, and dashed `DRAFT` pill badges.
  - Long-press multi-select (`UniversalSelectionTopAppBar`) for bulk CSV/Excel export and safe delete (`VoucherDeleteSheet`).
  - Tablet landscape two-pane split with persistent type picker or detail preview.
- **Exact text sizes & weights:**
  - Screen title: `20.sp` phone / `25.sp` tablet, Bold.
  - `SegmentedTabs` label: `16.sp` portrait / `13.sp` landscape.
  - Group date header: `13.sp` phone / `16.sp` tablet, Bold.
  - Row party name: `16.sp` phone / `20.sp` tablet, SemiBold.
  - Row subtitle: `13.sp`; row amount: `16.sp` phone / `20.sp` tablet, Bold.
  - `DashedBadge` (`DRAFT`): `10.sp`, SemiBold, `0.8.sp` letter spacing.
  - Empty search state: icon `44.dp`, title `16.sp`, body `13.sp`.
- **Exact spacing, dimensions, shapes:**
  - Section vertical spacers: `16.dp`.
  - Grouped cards: single/top/bottom rounded corners (`cardRadius`), middle rows `0.dp`.
  - Row leading icon circle: `36.dp` phone / `48.dp` tablet (`18.dp` / `24.dp` icon).
  - Row internal spacing: `8.dp` text gap, `16.dp` horizontal gap to amount column.
  - `DashedBadge`: `1.5.dp` dashed stroke (`10f, 8f`), pill corner radius (`size.height / 2f`), `8.dp` padding.
- **Components used:** `CircleIconButton`, `SegmentedTabs`, `VoucherFilterSortRow`, `LazyColumn` (`voucherGroupedListItems`), `VoucherListRow`, `DashedBadge`, `UniversalSelectionTopAppBar`, `VoucherDeleteSheet`, lime `+` FAB.
- **Icons (`AppIcons` → `Lucide`):**
  - `Back -> ArrowLeft`, `Filter -> Filter`, `Sort -> ArrowUpDown`, `Search -> Search`, `ReceiptLong -> Receipt`, `Add -> Plus`, plus voucher-type icons (`RequestQuote`, `ArrowsLeftRight`, `Truck`, `Description`, `Store`, `Money`, `Card`, `Items`, `Edit`).
- **Capture note:** Scroll position matters—in `brand/screenshots/ui-light-vouchers.png`, the lime `+` FAB slightly overlaps the right end of `₹10,97,382.30`. Capture at a scroll offset where the FAB rests cleanly over whitespace or card padding.

---

### Slide 6 — Parties Khata & Pinned-Header Ledger Statement

- **One-line header/tag:** `Know who owes you. Remind in one tap.`
- **Competes with:** Khatabook, OkCredit, Vyapar party ledger.
- **Entry route:** Bottom bar `Parties` tab → tap any party row (`Routes.PartyDetail`).
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Parties.kt` (`PartiesScreen`, `PartiesScreenContent`, `PartyCollectPaySummaryRow`, `GroupedPartySurface`, `PartyListRow`, `AddPartyFormContent`, `EditPartyFormContent`, `PartyDetailScreen`, `PartyDetailScreenContent`, `PartyActionButton`)
  - `app/src/main/java/com/mavo/app/ui/Controls.kt` (`SegmentedTabs`, `PartyDeleteSheet`)
  - `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Wired feature moments to highlight:**
  - `SegmentedTabs`: `All` / `Customer` / `Supplier` / `Overdue`.
  - Side-by-side `To Collect` and `To Pay` summary cards linking directly to Receivables / Payables reports.
  - Grouped party list with initials avatars and Dr/Cr-colored balances; multi-select bulk delete via `PartyDeleteSheet`.
  - `PartyDetailScreen`: centered party header, contact details, `Outstanding Balance`, 3 circular action buttons (`Call`, `Email` opening system mail chooser with pre-filled reminder, `Delete`), and a crisp bordered **`LEDGER STATEMENT`** table (`Date | Debit | Credit | Balance`).
  - `AddPartyForm` supports GSTIN checksum validation, PAN/state auto-detection, PIN auto-fill, and collapsible sections.
- **Exact text sizes & weights:**
  - Screen title: `20.sp` phone / `25.sp` tablet, Bold.
  - `To Collect` / `To Pay` summary cards: `labelSize = 11.sp` phone / `13.sp` tablet (`12.sp` landscape helper), Bold; `amountSize = 18.sp` phone / `22.sp` tablet (`19.sp` landscape helper).
  - `PartyDetailScreen` title & `Outstanding Balance`: `20.sp` phone / `25.sp` tablet, Bold.
  - `LEDGER STATEMENT` heading: `16.sp` phone / `20.sp` tablet.
- **Exact spacing, dimensions, shapes:**
  - Summary cards: `ShapeTokens.card` (`16.dp`), `1.dp` `Surface.cardBorder`, `16.dp` horizontal gap, `16.dp` inner padding, `8.dp` label-to-amount gap.
  - Grouped party viewport: `heightIn(max = 440.dp)` phone / `504.dp` tablet.
  - Party avatar circle: `40.dp` phone / `52.dp` tablet.
  - `PartyActionButton`: `52.dp` phone / `72.dp` tablet; centered detail header horizontal padding `56.dp` phone / `72.dp` tablet.
  - Form button height: `52.dp` (`Parties.kt:2151`).
- **Components used:** `SegmentedTabs`, `PartyCollectPaySummaryRow`, `GroupedPartySurface`, `PartyListRow`, `CollapsibleSectionCard`, `PartyActionButton`, `PartyDeleteSheet`.
- **Icons (`AppIcons` → `Lucide`):** `Back -> ArrowLeft`, `Phone -> Phone`, `Email -> Mail`, `Delete -> Trash2`, `Location -> MapPin`, `Business -> Building2`, `Edit -> Pencil`.
- **Capture note:** `PartyDetailScreen` with 5–8 debit/credit rows and a realistic Indian store name tells the Khatabook-killer story cleanly. Note that email reminders open Android's email chooser—do **not** claim automated scheduled WhatsApp or email reminders.

---

### Slide 7 — Reports Hub & CA-Ready GSTR-1 / GSTR-3B Suite

- **One-line header/tag:** `Audit-ready books. Ready for your CA.`
- **Competes with:** TallyPrime mobile, Zoho Invoice/Books reports, Vyapar GST reports.
- **Entry route:** Home `Reports` quick action (`Routes.Reports`).
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Reports.kt` (`ReportsScreen`, `ReportsScreenContent`, `MinimalReportsMenuContent`, `MinimalReportCard`, `BalanceSheetView`, `HsnSacSummaryView`, `DebtorsRemindersView`, `PayablesReportView`, `StockReportScreen`, `StatCard`, `StockStatusPill`, `TrialGroupHeader`, `TrialLedgerRow`, `PLColumnItem`)
  - `app/src/main/java/com/mavo/app/ui/Controls.kt` (`SegmentedTabs`)
  - `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Wired feature moments to highlight:**
  - Category tabs: `All Reports` / `Financials` / `Operations` / `Others` (`All` on compact variant).
  - Full accounting & tax report catalog (GST cards gated on GSTIN configured):
    - `Trial Balance` (shows `GRAND TOTALS (BALANCED)` badge when debits equal credits)
    - `Profit & Loss Account`
    - `Balance Sheet`
    - `GST Summary Status` with **`GSTR-1` and `GSTR-3B` export buttons**
    - `HSN/SAC Summary`
    - `Outstanding Receivables` (with system email reminder action & bill-wise collection prefill)
    - `Outstanding Payables` (bill-wise payment prefill)
    - `Stock Report` (KPI cards, search, status pills, export)
    - Direct links to `Ledger Books`, `Expenses`, and `Income`
  - **Tablet-only upgrade (`MinimalReportCard` tablet branch, `Reports.kt:3713-3840`):** 24.dp rounded cards featuring an uppercase category eyebrow, live primary figure, **80.dp 12-month bar chart** scaled from zero with month labels, and a full-width dark `VIEW REPORT` pill.
- **Exact text sizes & weights:**
  - Phone `MinimalReportCard`: title `16.sp` Bold (`min 44.dp` height), description `13.sp` (`17.sp` LH, `min 34.dp`), `View Report` `13.sp` SemiBold.
  - Tablet `MinimalReportCard`: eyebrow `13.sp` Bold uppercase (`1.sp` tracking), title `20.sp` Bold (`min 54.dp`), figure `25.sp` Bold (`min 34.dp`), description `13.5.sp` (`19.sp` LH, `min 38.dp`), month labels `10.sp`, `VIEW REPORT` pill `13.sp` Bold (`1.sp` tracking).
  - Tablet report detail headers: `16.sp` titles, `10.sp`–`11.sp` micro badges.
- **Exact spacing, dimensions, shapes:**
  - Header bar height: `64.dp` phone / `76.dp` tablet; horizontal padding `16.dp` phone / `24.dp` tablet.
  - `SegmentedTabs` max width on tablet: `720.dp`.
  - Phone card: `ShapeTokens.card` (`16.dp`), `1.dp` `Surface.cardBorder`, `16.dp` padding, `16.dp` vertical gap (`8.dp` inner), `HorizontalDivider(1.dp)` at 0.5 alpha.
  - Tablet card: `RoundedCornerShape(24.dp)`, `1.dp` `Surface.cardBorder`, `16.dp` padding, `8.dp` vertical gap, `80.dp` `Canvas` bar chart (`barWidth = slotWidth * 0.55f`), `VIEW REPORT` pill `RoundedCornerShape(999.dp)` with `16.dp` vertical padding.
- **Components used:** `SegmentedTabs`, `MinimalReportCard`, `Canvas` (tablet 12-month bar chart), `HorizontalDivider`, `StatCard`, `StockStatusPill`, `TrialGroupHeader`, `TrialLedgerRow`, `PLColumnItem`.
- **Icons (`AppIcons` → `Lucide`):** `Back -> ArrowLeft`, `ChevronRight -> ChevronRight` (`16.dp`), `Bank -> Landmark`, `ClipboardText -> ClipboardList`, `Receipt -> Receipt`, `Percent -> Percent`, `Items -> Package`, `Sale -> BadgePercent`, `Purchase -> ShoppingBag`.
- **Capture note:** **Do NOT expect a mini bar chart on the phone `MinimalReportCard`** (`Reports.kt:3655-3705` renders title, description, divider, and `View Report` row only). For the chart-rich Reports Hub visual, capture the **tablet** `MinimalReportsMenuContent`, or on phone capture the live **`GST Summary Status` (GSTR-1 / GSTR-3B)** or **`Trial Balance` (`GRAND TOTALS (BALANCED)`)** detail screen.

---

### Slide 8 — Smart Products / Services Catalog & HSN/SAC Auto-Fill

- **One-line header/tag:** `Type a name. HSN, SAC, and unit auto-fill.`
- **Competes with:** myBillBook inventory, Vyapar item catalog, Khatabook stock tracker.
- **Entry route:** Home `Products` / `Services` quick action (`Routes.Products`).
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Products.kt` (`ProductsScreen`, `ProductsScreenContent`, `ProductRow`, `ProductEditorScreen`, `ProductEditorScreenContent`, `ProductOptionalFields`, `HsnSearchDialog`, `LowStockScreen`)
  - `app/src/main/java/com/mavo/app/data/HsnCatalog.kt` (`SacLookup` for Services headings `9971–9997`)
  - `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Wired feature moments to highlight:**
  - Adapts title and fields automatically for Products vs. Services mode.
  - Inline low-stock banner linking to `LowStockScreen` (`Reorder` prefills a Purchase voucher).
  - Clean `ProductRow` cards with name, HSN/SAC & unit, `8.dp` status dot (`In Stock` / `Low Stock` / `Out of Stock`), side-by-side `Sale` / `Purchase` rates, and quick `Edit` icon.
  - `ProductEditorScreen` smart fuzzy matching (`consonantSkeleton`, `isSubsequence`, `levenshtein`) suggests HSN/SAC codes and default units as you type, plus full `HsnSearchDialog`.
  - Multi-unit conversion, GST slabs, godown assignment, low-stock threshold, and batch/expiry/serial tracking toggles.
- **Exact text sizes & weights:**
  - Header title: `20.sp` phone / `25.sp` tablet, Bold.
  - `ProductRow`: name `16.sp`; HSN/SAC & unit `13.sp`; status text `13.sp`; `Sale`/`Purchase` labels `10.sp`; rates `13.sp` phone / `16.sp` tablet.
  - Empty/search helper: `13.sp`.
- **Exact spacing, dimensions, shapes:**
  - `ProductRow` card: `ShapeTokens.card` (`16.dp`); `8.dp` internal vertical spacers; `8.dp` stock status dot circle.
  - Row action FAB: `56.dp` phone / `76.dp` tablet (`26.dp` / `36.dp` `+` icon); clear icon `20.dp`.
  - Back button: `48.dp` phone / `56.dp` tablet.
- **Components used:** `Card` (`ProductRow`), `CircleIconButton`, `SearchField`, `CollapsibleSectionCard`, `DecimalField`, `ProductOptionalFields`, `HsnSearchDialog`, `LowStockScreen`.
- **Icons (`AppIcons` → `Lucide`):** `Back -> ArrowLeft`, `Add -> Plus` (`26.dp` phone / `36.dp` tablet), `Close -> X` (`20.dp`), `Edit -> Pencil`.
- **Capture note:** Do **not** draw or mention camera barcode scanning (absent—only passive `barcode_value` text field exists in `Models.kt:132`). Feature either the clean catalog list with green/amber/red status dots or the `ProductEditorScreen` showing HSN/SAC auto-suggestion in action.

---

## Bonus Wired Slides (App Store 10-Slot Limit & Tablet Listings)

### Bonus Slide 9 — Encrypted Offline Vault, Radial Dark Mode & Backup Suite

- **One-line header/tag:** `Your books stay on your phone. Encrypted.`
- **Entry route:** Bottom bar `Settings` tab.
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Settings.kt` (`SettingsScreen`, `SettingsScreenContent`, `SettingsMenuSection`, `FinancialYearSettingsSection`, `DataManagementContent`, `AboutSettingsSection`, `AboutPanePopup`)
  - `app/src/main/java/com/mavo/app/MainActivity.kt` (radial dark-mode reveal: `steps = 34`, `tween(500, easing = FastOutSlowInEasing)` at lines 310–329)
  - `app/src/main/java/com/mavo/app/data/DatabaseSecurity.kt` (`SqlCipherSupport`, 256-bit raw key, `SQLCIPHER_KDF_ITERATIONS = 256_000`)
  - `app/src/main/java/com/mavo/app/data/storage/BackupBundleManager.kt` (`MAVOENC2` chunked `AES/GCM/NoPadding` 128-bit tag streaming backup/restore)
  - `app/src/main/java/com/mavo/app/data/storage/EncryptedFileVault.kt` (separate Keystore-wrapped 256-bit vault key, chunked `AES/GCM/NoPadding`)
  - `app/src/main/AndroidManifest.xml` (`android:allowBackup="false"`)
- **Wired highlights:** SQLCipher AES-256 encrypted local database (zero cloud dependency, `allowBackup="false"`), password-encrypted `.zip` portable backup (`MAVOENC2` AES-256-GCM), CSV/Excel bulk import/export, Financial Year switcher & locked read-only archive snapshots (`OpsDatabase.kt`), and 34-step / 500 ms radial dark-mode reveal.
- **Icons (`AppIcons` → `Lucide`):** `Moon -> Moon`, `Sun -> Sun`, `Database -> Database`, `Shield -> Shield`, `Lock -> Lock`, `History -> History`, `CalendarMonth -> CalendarDays`, `Upload -> Upload`, `Download -> Download`, `Info -> Info`, `Github -> Github`, `Linkedin -> Linkedin`, `Heart -> Heart`.
- **Capture note:** Do **not** include an App Lock PIN card—it is disabled (`Settings.kt:1380`).

### Bonus Slide 10 — Chart of Accounts & Multi-Godown Warehouses

- **One-line header/tag:** `Multi-godown stock. Tally-grade ledgers.`
- **Entry route:** Home `Chart of Accounts` quick action (`Routes.LedgerBooks`).
- **Source files:** `app/src/main/java/com/mavo/app/ui/screens/ExpensesAndLedgers.kt` (`ChartOfAccountsScreen`, plus `ExpensesScreen` and `IncomesScreen` reachable from Reports).
- **Wired highlights:** System and custom ledger accounts with DR/CR balances, plus multi-godown warehouse cards showing stock distribution and safe delete migration. Also pairs with `ExpensesScreen` / `IncomesScreen` (`EncryptedFileVault` receipt attachments and CSV/Excel export).
- **Capture note:** **Shoot in Light Mode.** `ExpensesAndLedgers.kt` uses hardcoded `tint = Color.Black` at lines `1370`, `1585`, and `2361`.

### Bonus Slide 11 — Zero-Friction Onboarding & Business Branding

- **One-line header/tag:** `Built for Indian sellers. Set up in 2 minutes.`
- **Entry route:** First launch onboarding / Settings → `Business Profile` (`Routes.Settings`, action `"business_profile"`).
- **Source files:**
  - `app/src/main/java/com/mavo/app/ui/screens/Onboarding.kt`
  - `app/src/main/java/com/mavo/app/ui/screens/BusinessProfile.kt`
- **Wired highlights:** Guided business setup tailored by business/selling kind (`BusinessKind.kt`), logo/signature cropping controls, GST/bank details, and live invoice preview.
- **Icons (`AppIcons` → `Lucide`):** `BookOpen -> BookOpen`, `ReceiptLong -> Receipt`, `Check -> Check`, `Back -> ArrowLeft`, `Edit -> Pencil`, `Close -> X`, `Remove -> Minus`, `Add -> Plus`, `ChevronDown -> ChevronDown`, `FilePdf -> FileText`.

---

## Competitor Positioning Matrix

Based on Google Play Store listings inspected via `blood-browser` (Vyapar, myBillBook, Khatabook, Zoho Invoice) vs. Mavo's verified codebase:

| Capability | Vyapar | myBillBook | Khatabook | Zoho Invoice | Mavo (Verified Wired UI) |
|---|---|---|---|---|---|
| Offline-first encrypted DB | Mobile + desktop offline sync | Cloud E2E encrypted | Cloud-backed | Cloud | **Yes — SQLCipher AES-256 + `allowBackup="false"`** |
| Ads / paywalls | Freemium / paid | Paid plans (₹399/yr+) | Contains ads | Free/tier limits | **No ads, local-first** |
| Voucher types | GST billing | GST / non-GST | GST bills | Invoicing + challans | **Yes — 20-type wizard filtered by business kind** |
| 1-tap doc conversion | Yes | Yes | Limited | Yes | **Yes — Quote / SO / Challan / ProForma / PO / GRN → Sale/Purchase** |
| On-device bill OCR | Not highlighted | Not highlighted | Not highlighted | Receipt expense tracking | **Yes — ML Kit OCR (`Extract Items from Bill`)** |
| GSTR-1 / 3B exports | Yes | Yes | No | No | **Yes — GSTR-1, GSTR-3B & HSN/SAC exports** |
| Multi-godown stock | Low stock | Multi-godown | Stock tracker | No | **Yes — Godown hub + item assignment** |
| Invoice UPI QR | Yes | Yes | QR collections | UPI/card links | **No — plain-text UPI ID only (do NOT claim)** |
| Barcode scanning | Yes | Yes | No | No | **No — text field only (do NOT claim)** |
| Multi-user / cloud sync | Yes | Yes | Yes | Yes | **No — single-device local encrypted** |

---

## Exclusion Audit — NOT Wired / Do NOT Show in Screenshots

Do **not** mock up, mention in copy, or capture any item below—each is unwired, disabled, hardcoded empty, or absent in the current codebase:

| Excluded Item | Exact Status & Evidence |
|---|---|
| `BillingScreen` (`Routes.CounterSale`, Quick Sale / POS) | Registered at `MainActivity.kt:1352` and mapped on `onQuickAction("QUICK_SALE")` (`MainActivity.kt:1145`), **no UI button invokes `"QUICK_SALE"`** anywhere in `Home.kt`. |
| `BankCashScreen` (`Routes.BankCash`) | Registered at `MainActivity.kt:1325` and mapped on `"RECEIPT"` / `"PAYMENT"` (`MainActivity.kt:1142`), **no UI button invokes those actions** from `Home.kt`. |
| Home Bell & Notifications Dropdown / Tablet Pane | Bell `Box` (`Home.kt:606-620`) has **no `.clickable` modifier**; `showNotifications` (`Home.kt:518`) is never set to `true`; `lowStockProducts` (`Home.kt:401`) and `notifications` (`Home.kt:520`) are hardcoded `emptyList()`. |
| App Lock PIN | Disabled behind `false && appLockPinHash != null` (`MainActivity.kt:559`) and `val appLockUiEnabled = false` (`Settings.kt:1380`). |
| Barcode Scanner / CameraX | Absent from `app/build.gradle.kts` and UI screens. Only passive text field `barcode_value` (`Models.kt:132-133`, `Migrations.kt:132`) exists for search/CSV. |
| Invoice / Checkout UPI QR Code | No QR bitmap/SVG generated in `InvoicePdf.kt` or `InvoiceTemplates.kt` despite legacy DB flag `showUpiQr` (`Models.kt:55`). Only plain-text `"UPI ID: $upiId"` (`VoucherForm.kt:5270`) and `"Payment through UPI."` (`InvoicePdf.kt:986`) render. |
| Automated Email / OAuth / Reminders | Comment in `Database.kt:92-93` confirms no DAO exposes `EmailAccount`, `EmailAutomationRule`, or `EmailHistory` because there is no email sender in the app. Party reminders launch Android's email chooser. |
| Voice-to-Bill (Vernacular) | Not implemented in current code. |
| Settings Search `"appearance"` item | Listed in `Overlays.kt:521-524`, missing from `when (action)` handler in `Settings.kt:248-259`. |
| Cloud Sync / Multi-Device / Staff Roles | Absent; app is strictly local-first SQLCipher SQLite. |
| Phone mini bar chart inside `MinimalReportCard` | Phone branch (`Reports.kt:3655-3705`) has **no bar chart**; only the tablet branch (`Reports.kt:3764`) renders the `80.dp` 12-month `Canvas` bar chart. |

---

## Pre-Capture Checklist

1. **Seed realistic Indian MSME FY data** (business name, GSTIN so GST KPI/report cards appear, 15–25 vouchers across today/this week/earlier months, 8–10 parties with Dr/Cr balances, 12+ products including In Stock / Low Stock / Out of Stock). Do not shoot `₹0.00` balances like `brand/screenshots/ui-light-home.png`.
2. **Dark vs. Light capture plan:**
   - Shoot **Light Mode** on Slide 3 (`VoucherForm.kt` hardcoded `0xFFFFFFFF`) and Bonus Slide 10 (`ExpensesAndLedgers.kt` hardcoded `Color.Black`).
   - Optionally shoot **Dark Mode** (`#16181D` / `#A8F542`) for Slide 1 variant, Slide 2 (`KpiAnalyticsPopup`), or Bonus Slide 9 (Settings / radial reveal) for strong store-strip contrast.
3. **Scroll & overlap check:** On Slide 5 (`VouchersScreen`), align scroll so the lime `+` FAB never obscures an amount column.
4. **Tablet bonus shots:** Capture Slide 1 (KPI sparklines), Slide 2 (wide dialog chart + inline `300.dp` stat cards), and Slide 7 (`MinimalReportCard` 3-col grid with `80.dp` 12-month bar charts) for Play Store 7"/10" tablet and iPad-parity layouts.
5. **Copy compliance check:** Before exporting final store creatives, verify headlines and callouts contain **no** mention of UPI QR codes, camera barcode scanning, voice billing, POS Counter Sale, automated email/WhatsApp bots, App Lock PIN, notification bell alerts, or cloud sync.
