# SCREENS.md — Mavo

> Last updated: 2026-11-04

All screens share the flat 60% Soft Off-White canvas (`#F9F9F6`). Content sits on Elev-1 cards (`#F8F9FA`, 20dp radius, hairline border + soft shadow) with Deep Charcoal text (`#1A1D20`) and a single 10% Electric Lime focal action per screen (Lime-400 hero / Lime-500 flow, Jet text). Theme selection uses the canonical Cross-Platform 60:30:10 theme system with Samsung One UI polish.

---

## Navigation Structure

```
App Launch
  ├─ SplashScreen (Mavo logo & wordmark on Soft Off-White canvas)
  ├─ Initialising (Database migration check & setup status verification)
  ├─ (no profile) → FirstRunFlow wizard
  │     Onboarding 1 → Onboarding 2 (pager dots, pill Next)
  │       → Terms & Privacy page (agree checkbox + document rows) → Location permission
  │       → Setup 1 "Basic details" → Setup 2 "Where you are" → Setup 3 "Tax & bank"
  │       → Dashboard
  └─ (has profile) → PIN lock (if enabled) → Dashboard
```

The setup wizard is executed inline in `MainActivity.kt` based on profile availability. System Back navigates backward through wizard steps.

---

## Adaptive Top-Level Navigation

| Window Size Class | Navigation Pattern | Destinations |
|-------------------|--------------------|--------------|
| Compact (`width < 600dp`) | Material 3 Bottom Navigation Bar | Home, Vouchers, Parties, More, New Sale |
| Medium / Expanded, landscape window on a **tablet device** (`smallestWidth >= 600dp`, width > height) | Floating vertical **pill rail** on the left (dark pill, white selected segment, Home/Vouchers/Parties/More) + separate search circle below it; **no create button in the rail** (Create stays on dashboard quick actions / screen FABs). Phones in landscape never get the rail — they keep the bottom pill bar below | Home, Vouchers, Parties, More + search |
| Medium, portrait tablet window (`smallestWidth >= 600dp`, width ≤ height) | Bottom Navigation Bar + search button (same shell as phone); tablet screens | Home, Vouchers, Parties, More, New Sale + search |
| Phone landscape (`smallestWidth < 600dp`, width > height) | **Compact pill rail on the right** (same pill format squeezed: 54dp items sitting lower with a proper gap above the search button at the bottom; squarish throughout — outer container 24dp corners, selection segment rounded-rect, and the slightly larger search button (62dp) squircle to match; Home at top, then Vouchers, Parties, More); **no bottom bar**. Whole shell padded by the display-cutout insets so nothing slides under a punch-hole/notch camera — the padded side flips with rotation direction. The Vouchers/Parties create button differs by **orientation** (2026-12-15): in **landscape** it sits on the header line (right side of the back-arrow + title row — tablets via each screen's own `HeaderCreateButton`, including the left pane in landscape two-pane; phones via the shell FAB pinned top-end); in **portrait** it is the floating shell FAB at the bottom-right above the pill bar on both phones (56dp) and tablets (bigger 76dp version), and the tablet screens show no header-line button in portrait. In tablet landscape two-pane, tapping + on Parties opens the Add/Edit Party form **embedded in the right pane** (list stays constant on the left; portrait/phone keep the full-screen form), and tapping + on Vouchers opens the voucher **type picker in the right pane** — selecting a type then opens the full-screen 60/40 create flow with that type preselected, and going back from that create flow (in-app or system back, discard included) returns one step to the Vouchers two-pane with the picker restored in the right pane (the launch is origin-tagged `fromPicker`; from Dashboard the picker remains full-screen and back behaves as before). The parties list viewport is one row taller on tablet (504dp vs phone 440dp) before it scrolls. | Home, Vouchers, Parties, More + search |

Screen *implementation* (phone vs tablet files) follows the **device class**, not the window width alone (`LocalUseTabletScreens`, set in `MainActivity`): a tablet-class device (`smallestWidth >= 600dp`) in a non-compact window gets the tablet implementations; everything else gets the phone implementations at phone sizes. A phone in landscape is Expanded-width (≈891dp on a 411dp-smallest-width phone) but stays on phone screens — phone spacing, phone headings, pill bottom bar — in both orientations (fixed 2026-12-15; previously the ≥600dp window rule wrongly gave phones the tablet screens + rail in landscape). A narrow Samsung split-screen pane is Compact and likewise behaves as a phone. Navigation follows the same device class: phone portrait gets the bottom pill bar + search circle, phone landscape gets the compact pill rail on the right (search at the bottom) with the whole shell padded clear of the camera cutout on whichever side edge it sits; tablet portrait windows keep the bottom bar + search button, tablet landscape windows get the same pill rotated onto the left edge (floating vertical pill + separate search circle below). The old full-height rail (with its create button) is gone. Content is never capped to a phone column: sections spread to fill the width (feed grid, supporting pane). The tablet dashboard's window-based max-width cap (960/1280dp) applies in portrait only — in landscape the rail already reserves its 124dp column, so capping the remaining pane left a dead strip at the right edge and sliced the KPI peek card mid-air; landscape fills the pane; the right margin is 40dp in landscape (a little extra breathing room on the right only, left stays 24dp; portrait stays 32dp both sides) (fixed 2026-12-15). The tablet KPI analytics popup is a window-level dialog like the phone's AlertDialog — it dims/blocks the whole window including the rail, search button and bottom bar, is centred on the window, and wraps its content height (fixed 2026-12-15; as an in-pane overlay the shell bars stayed bright on top and the card stretched to 88% height). The card fills nearly the whole window width (no 760dp cap) leaving only small margins — landscape 96dp sides / 32dp top-bottom (sides pulled in 2026-12-16 so the chart is not stretched edge-to-edge; height unchanged), portrait 24dp sides / 24dp top-bottom — so the chart gets maximum width; the chart area height is 420dp in landscape / 480dp in portrait (was 260dp), which also makes the card fill the landscape height properly (2026-12-15). In landscape the three stat cards sit together in one row on the Sales/✕ title line (Highest, Lowest, Average left to right, 300dp wide each, 24dp gaps, the group offset 48dp right of dead-center so the leftmost card has more spacing from Sales on the left while keeping clear space before the ✕; same card height and internal padding as before), amount below on the left, and the chart card fills the remaining height down to the 24dp bottom padding (2026-12-16); portrait keeps full-width stats under the chart with 12dp gaps. The popup chart is the shared interactive `AnalyticsChart` on phone and tablet in both orientations (2026-12-16): real hour/date labels on the time axis only (Today hourly, Week daily, Month every day of the month, Quarter weekly buckets, Year monthly), a money axis spanning negatives below a stronger zero line to positives above (zero pinned to the bottom edge for all-positive data, top for all-negative), pinch zoom around the fingers, two-finger pan, one-finger drag crosshair with a date + exact ₹ tooltip (defaults to the latest bucket), and double-tap/Reset to restore the full range; the headline amount is the selected period's total. Polish pass (2026-12-16): no hint line under the chart (the plot uses the space), background gridlines and the zero line are stronger with a marker at each zero crossing, points are inset from both plot edges so the crosshair never clips, the tooltip pill sits in the top-right corner without a year, Bar far ends are pill-shaped, the phone plot padding is sized from the widest ₹ label so the axis text sits ~8dp from the card border (tablet unchanged at 58dp/10dp), X-axis dates are vertical and as dense as point spacing allows, a one-finger drag pans when zoomed in, zoomed edges clip cleanly at the plot border with neighbour segments included, zoomed date ticks no longer overlap at the right edge, and the Pie chart type is removed entirely — the Chart dialog now offers only Line and Bar. Phone landscape uses a 150dp chart (220dp portrait) so the plot stays visible in the short window.

### Landscape two-pane screens

Landscape-only splits, each with a **draggable divider** (16dp handle, single line; drag to resize the master pane). All three use the same initial width (46% of window width, clamped 340–560dp, drag clamped 300–620dp — the Vouchers formula) and the adjusted position **persists** in SharedPreferences (`tablet_prefs`) across navigation, rotation and app restart until dragged again. The rail column is a fixed 124dp and every screen's content starts 24dp after it (dashboard aligns TopStart in landscape), so the rail-to-content gap is identical on Dashboard/Vouchers/Parties/Settings. The pill rail itself is slim (88dp wide, aligned with the 84dp search circle) with a vertical capsule selection indicator:

- **Parties:** list (with To Collect/To Pay cards) left, party detail right; empty right pane shows "No party selected" until a row is tapped (no auto-select). Portrait stays single-column. The party detail (phone + tablet share the layout): party name dead-centered in the header; contact rows are icon + value only (phone/email/GSTIN/city·state, no text labels, no dividers, only rows with data); outstanding balance is large and green when receivable (DR) / red when payable (CR); the Edit pencil button sits at the top-right of that same contact card (grey boxed, icon-only), and the action row below holds only Call / Email (payment reminder) / Delete (red) — 52dp boxes on phone, 72dp on tablet with proportionally larger icons/labels. Add/Edit Party forms: type chips selected = dark fill + white text (border unchanged), section icons sit on grey with dark ink icons, all fields use the shared input colors (grey container, dark text/label — never green text on focus), and the PIN lookup message renders 13sp semi-bold (green success / red failure) instead of barely-visible 11sp tertiary text; the ledger statement keeps its Date/Debit/Credit/Balance header row permanently pinned while the list scrolls inside the remaining screen height, with vertical column dividers, enlarged type (13sp phone / 16sp tablet, heading 16sp/19sp) and the Opening Balance row last. The list's "Names & Details / Amount" header strip is grey (`sectionHeaderBg`) as a permanent placeholder.
- **Vouchers:** list + segmented tabs + Filter/Sort left, voucher detail right (full `VoucherDetailScreen` inline; Edit opens the editor, PDF opens the detail route); empty until a row is tapped. Portrait navigates to detail as before.
- **Settings:** menu left, detail right, same draggable divider.
- **Create/Edit Voucher (tablet landscape):** left pane (starts at 60% of window width, draggable only between 40% and 80% so neither pane is crushed; position persists in `tablet_prefs` as `voucher_form_master`) holds the step indicator plus Step 1 Details / Step 2 Items; the right pane **always** shows the Step 3 Review ticket, updating live as the user types. Continue (Step 1) and Post/Update live in the Scaffold bottom bar split to the same widths with the divider line continuing through the bar between them, flush to the physical bottom edge (the shell releases its bottom inset on editor routes so no dead band sits under the bar); Post is enabled only when the voucher number is present, a required party is selected, and (for item vouchers) at least one item is added — otherwise a hint under the button says what is missing. Edit reuses the same three-step wizard as create (2026-12-17): Details → Items → Review, with Update in place of Post. Portrait tablet and phone keep the single-column pager with its bottom Continue/Review/Post bar.
- **Products:** two cards per row (grid) in landscape instead of one full-width card per row.
- **Dashboard:** Recent yields width (1.15) to Notifications with a 28dp gutter so "View all" and the Notifications heading/taps never collide.

### Tablet dashboard (unfolded phone sections)

Same sections/order as the phone dashboard, sized for width: KPI cards keep the phone's fixed-width sideways-scrolling strip but larger (300dp × 176dp), styled like the reference stat cards — title top-left with a grey period label top-right, big ink amount, and a smooth Catmull-Rom area chart drawn inside the card from the outset, coloured per metric (Sales light green, Receivables medium green, Profit deep green / loss proper red, Purchase soft red, Payables proper red — line and gradient fill only; the amount text stays uniform ink) with a padded value range so the curve floats instead of hugging the baseline; tap still opens the full analytics popup (period chips, chart-type chips, Highest/Lowest/Average; no "Metric" label or % vs-comparison line, neither exists on mobile). Products / Chart of Accounts / Reports / Create on one full-width row with larger tiles (76dp, 32dp icons, 14sp labels). Portrait windows (32dp margins) flow as one column — full-width **Recent** (~6 rows visible, scrolls internally, "View all" → Vouchers), then full-width **Notifications**; landscape places Recent beside Notifications as main/supporting panes. Notifications (low-stock / receivables / payables, unread dot + count badge, tap marks read and opens the target, "Mark all read") are always visible on tablet, so the tablet header has **no bell** — the store name sits top-right instead (phone keeps its bell + big store-name heading). Tablet-only stray labels removed to match mobile: no "N ledgers" count on Parties, no FY label on Vouchers, no "Application Settings" bar in Settings, no "Reports Menu (FY)" strip in Reports.

### Tablet reports hub

Reports on tablet is a **full-screen hub**, not a two-pane layout: a Pinterest-style masonry grid (3 columns, cards pack by their own height) of tall insight cards — category eyebrow, report name, headline figure (real balances: total debits, net profit, total assets, net GST, receivables/payables, stock value, account count, expenses), one-line description, a violet **vertical bar-waveform** chart (thin bars tracing the last six months' voucher totals, gold pin on the peak — deliberately different from the KPI cards' smooth area chart, which is unchanged), and a full-width dark **VIEW REPORT** pill (≥48dp tall). Tapping a card/button opens that report full-screen (with back to the hub). The old two-pane desktop branch is no longer routed to on tablet (`ReportsScreen` passes `isDesktop = false`). The hub header has a prominent 56dp back button.

### Tablet scale (touch targets & type)

Per Android accessibility guidance (≥48dp touch targets, larger is better; type/contrast scale up with screen size), tablet elements are scaled ~25% over phone, not a literal 2× (which would break every row): KPI cards 340dp × 204dp with 40sp amounts, quick-action tiles 88dp (38dp icons, 16sp labels), header logo 60dp with 22/20sp FY/date and 26sp store name, Recent/Notification rows with 14–16dp vertical padding and 17–18sp type. The same pass covers the other tablet screens: Vouchers (24sp title, 48dp row icons, 20sp rows, 16sp segmented tabs), Parties (52dp avatars, 18sp names), Products (18sp names, 16sp rates, wider header→search→list spacing), Settings menu (30dp icons, 19sp rows, 60dp avatar), Chart of Accounts (size-class-gated: 24sp title, 16sp rows on medium+; phone unchanged). Dashboard Recent/Notification rows and their internal scroll areas were enlarged further (480dp) so list content competes with the KPI/quick-action blocks. Header back buttons on tablet screens are 56dp. The Vouchers/Parties create button is a 56dp lime squircle on the header line (right side of the back-arrow + title row) in landscape on tablets (phone landscape pins the same-size shell FAB there); in portrait the shell FAB floats at the bottom-right above the bar on both — 56dp on phones, a bigger 76dp version (36dp icon) on tablets. The Products create button follows the same rule (2026-12-16): a 56dp phone / 76dp tablet lime squircle floating above the bottom search bar in portrait, and the 56dp header-line button in landscape on both form factors. Products search is a Samsung-style bottom bar (same pill `SearchField` on phone and tablet, pinned above the navigation bar and riding above the keyboard via a single IME∪navigation inset — the content column carries no `imePadding` of its own, so no keyboard-height blank gap opens or hides cards while typing); list bottom padding (96dp phone / 112dp tablet portrait, 24dp landscape) keeps the last card clear of the floating button. The bottom bar is inset from both sides (36dp phone / 48dp tablet) and carries a trailing clear (✕) button while a query is entered; product rows end in a pencil edit icon (same button that was the chevron, still opens the editor); the tablet landscape grid draws a vertical divider in the gap between its two columns.

Parties on tablet is a **single column** (no permanent two-pane): segmented filter, **To Collect / To Pay** summary cards (same as mobile, tapping opens the receivables/payables lists), then the full-width party list; tapping a party opens its detail screen full-screen.

Settings (both form factors): the "Customization" group heading was removed — the Dark Mode/Animations card sits like the other groups with no label. On tablet its rows now match the other groups' metrics (24dp/20dp padding, 30dp icons, 19sp titles). The create-voucher type picker grows in both dimensions on tablet (152dp tiles, 38dp icons, 17sp labels, 20dp gaps). The portrait-tablet bottom bar is enlarged (64dp items, 30dp icons, body-size labels; search button 84dp/34dp icon, overlay close 64dp/32dp) via `large` params, phone defaults untouched. KPI analytics popup now mirrors mobile: `Filter: …` and `Chart: …` pill buttons on one right-aligned line above the chart, opening radio dialogs (Today/Week/Month/Quarter/Year, Month default; Line/Bar/Pie), with enlarged Highest/Lowest/Average stats.

The navigation shell is visible only on top-level destinations. It is hidden during onboarding, PIN entry, and full-screen document editors.

---

## Full Screen Map & File Hierarchy

Each major feature screen uses a thin router file in `ui/screens/` that delegates based on window width to dedicated `mobile/Mobile<Screen>.kt` or `tablet/Tablet<Screen>.kt` implementations, sharing state and models in `common/`.

| Screen Router File | Mobile Implementation | Tablet Implementation | Route | Purpose | Entry From |
|--------------------|-----------------------|-----------------------|-------|---------|------------|
| `SplashScreen.kt` | `mobile/MobileSplashScreen.kt` | `tablet/TabletSplashScreen.kt` | (initial) | App logo & brand splash screen | App launch |
| `DashboardScreen.kt` | `mobile/MobileDashboardScreen.kt` | `tablet/TabletDashboardScreen.kt` | `dashboard` | Action-first daily workspace with bento metrics (scroll dots), stock alerts, notification bell (alerts sheet: low/out stock + outstanding dues), and tappable recent vouchers | Shell (Home) |
| `VouchersScreen.kt` | `mobile/MobileVouchersScreen.kt` | `tablet/TabletVouchersScreen.kt` | `vouchers` | Searchable, filterable list of vouchers with multi-select, export, and delete | Shell (Vouchers) |
| `PartiesScreen.kt` | `mobile/MobilePartiesScreen.kt` | `tablet/TabletPartiesScreen.kt` | `parties` | Customer & supplier directory with CRUD and outstanding balance tracking | Shell (Parties) |
| `SettingsScreen.kt` | `mobile/MobileSettingsScreen.kt` | `tablet/TabletSettingsScreen.kt` | `settings` | More menu hub for Products, Reports, Ledger, Bank & Cash, Expenses, and Settings | Shell (More) |
| `ProductsScreen.kt` | `mobile/MobileProductsScreen.kt` | `tablet/TabletProductsScreen.kt` | `products` | Inventory product catalog with stock status, low-stock alerts, and CRUD | Settings → Products |
| `ReportsScreen.kt` | `mobile/MobileReportsScreen.kt` | `tablet/TabletReportsScreen.kt` | `reports` | Financial & business reports (Trial Balance, P&L, Balance Sheet, Aged Receivables) | Settings → Reports |
| `BankCashScreen.kt` | `mobile/MobileBankCashScreen.kt` | `tablet/TabletBankCashScreen.kt` | `bank_cash` | Cash & bank registers, transaction logs, and entry dialogs | Settings → Bank & Cash |
| `LedgerScreens.kt` | `mobile/MobileLedgerScreens.kt` | `tablet/TabletLedgerScreens.kt` | `expenses` | Expense & Income ledger tracking and category breakdowns | Settings → Expenses |
| `InvoiceScreen.kt` | `mobile/MobileInvoiceScreen.kt` | `tablet/TabletInvoiceScreen.kt` | `invoice/{voucherId}` | Printable invoice preview with PDF export, share, and print. Bottom bar: Share, Save As, Print, Edit, Close. Top bar: back + zoom out/in only. | Vouchers / NewVoucher |
| `BillingScreen.kt` | (feature/billing package) | (feature/billing package) | `counter_sale` | Material 3 counter sale with product search and split product/cart pane on tablets | Dashboard quick action |
| `VoucherCreationScreen.kt` (`NewVoucherScreen`) | (shared, adapts internally) | (shared, adapts internally) | `new_voucher?voucherId={id}` | 3-step wizard for creating or editing vouchers of any type (Sale, Purchase, Receipt, etc.); preview/print/journal/transport/bill-parse helpers in `VoucherPreviewHelpers.kt` | Dashboard / Vouchers |
| `LowStockScreen.kt` | `lowstock` | `lowstock` | `lowstock` | Inventory alert screen listing products below low-stock threshold | Products / Dashboard |
| `StockReportScreen.kt` | (inline in Reports) | (inline in Reports) | `stock_report` | Detailed SKU stock value summary, low/out chips, and CSV/Excel export | ReportsScreen |
| `VoucherDetailScreen.kt` | `voucher_detail/{voucherId}` | `voucher_detail/{voucherId}` | `voucher_detail/{voucherId}` | Ticket preview (same `VoucherTicketPreview` as create-flow Review: scalloped perforation top/bottom edges, rounded corners, side tear cut-outs) extended below the tear line with an in-ticket details box first (posting status, party/business GSTIN + one-line address, payment mode, round-off, transport details when present — values ellipsized to one line) and the Description section always last (falls back to "Thank you for your business!" when no narration); header is a transparent row with back button only and a heading-sized centered title (20sp phone / 24sp tablet); bottom actions Edit/Share/PDF/Print/Delete (red) | Vouchers row tap |
| `LedgerListScreen.kt` | `ledger_books` | `ledger_books` | `ledger_books` | Chart of accounts list and FY-scoped ledger balances | Settings → Ledger |

---

## Navigation Flow Diagram

```mermaid
graph TD
    A["App Launch"] --> B["SplashScreen"]
    B --> I["Initialising (DB & Setup Status)"]
    I -->|no profile| W1["FirstRunFlow: Onboarding 1-2"]
    W1 --> W2["Terms & Privacy Page"]
    W2 --> W3["Location Permission"]
    W3 --> W4["Setup 1: Basic Business Details"]
    W4 --> W5["Setup 2: Location & GST Toggle"]
    W5 --> W6["Setup 3: Tax & Bank Details"]
    W6 --> D["DashboardScreen"]
    I -->|has profile| P["PIN Lock (if enabled)"]
    P --> D
    D --> E["VouchersScreen"]
    D --> F["PartiesScreen"]
    D --> G["SettingsScreen"]
    G --> H["ProductsScreen"]
    H --> LS["LowStockScreen"]
    D -->|stock alert| LS
    D --> I2["ReportsScreen"]
    D --> J["BankCashScreen"]
    D --> K["LedgerScreens (Expenses/Income)"]
    D --> L["LedgerListScreen"]
    D --> M["BillingScreen (Counter Sale)"]
    E --> VD["VoucherDetailScreen"]
    VD --> N["NewVoucherScreen"]
    VD --> O["InvoiceScreen"]
    N --> O
```
