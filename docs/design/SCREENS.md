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
| Medium / Expanded, landscape window (`width >= 600dp`, width > height) | Floating vertical **pill rail** on the left (dark pill, white selected segment, Home/Vouchers/Parties/More) + separate search circle below it; **no create button in the rail** (Create stays on dashboard quick actions / screen FABs) | Home, Vouchers, Parties, More + search |
| Medium, portrait tablet window (`smallestWidth >= 600dp`, width ≤ height) | Bottom Navigation Bar + search button (same shell as phone); tablet screens | Home, Vouchers, Parties, More, New Sale + search |

Screen choice follows the *window* width only (Android adaptive guidance) — every router picks its tablet implementation at ≥600dp in any orientation; a narrow Samsung split-screen pane is Compact and behaves as a phone. Navigation is the one orientation-aware choice, and both orientations use the pill design: portrait gets the bottom pill bar + search circle; landscape gets the same pill rotated onto the left edge (floating vertical pill + separate search circle below). The old full-height rail (with its create button) is gone. Content is never capped to a phone column: sections spread to fill the width (feed grid, supporting pane).

### Landscape two-pane screens

Landscape-only splits, each with a **draggable divider** (16dp handle, single line; drag to resize the master pane). All three use the same initial width (46% of window width, clamped 340–560dp, drag clamped 300–620dp — the Vouchers formula) and the adjusted position **persists** in SharedPreferences (`tablet_prefs`) across navigation, rotation and app restart until dragged again. The rail column is a fixed 124dp and every screen's content starts 24dp after it (dashboard aligns TopStart in landscape), so the rail-to-content gap is identical on Dashboard/Vouchers/Parties/Settings. The pill rail itself is slim (88dp wide, aligned with the 84dp search circle) with a vertical capsule selection indicator:

- **Parties:** list (with To Collect/To Pay cards) left, party detail right; empty right pane shows "No party selected" until a row is tapped (no auto-select). Portrait stays single-column.
- **Vouchers:** list + segmented tabs + Filter/Sort left, voucher detail right (full `VoucherDetailScreen` inline; Edit opens the editor, PDF opens the detail route); empty until a row is tapped. Portrait navigates to detail as before.
- **Settings:** menu left, detail right, same draggable divider.
- **Products:** two cards per row (grid) in landscape instead of one full-width card per row.
- **Dashboard:** Recent yields width (1.15) to Notifications with a 28dp gutter so "View all" and the Notifications heading/taps never collide.

### Tablet dashboard (unfolded phone sections)

Same sections/order as the phone dashboard, sized for width: KPI cards keep the phone's fixed-width sideways-scrolling strip but larger (300dp × 176dp), styled like the reference stat cards — title top-left with a grey period label top-right, big ink amount, and a smooth Catmull-Rom area chart (highlight-tinted gradient fill, padded value range so the curve floats instead of hugging the baseline) drawn inside the card from the outset; tap still opens the full analytics popup (period chips, chart-type chips, Highest/Lowest/Average; no "Metric" label or % vs-comparison line, neither exists on mobile). Products / Chart of Accounts / Reports / Create on one full-width row with larger tiles (76dp, 32dp icons, 14sp labels). Portrait windows (32dp margins) flow as one column — full-width **Recent** (~6 rows visible, scrolls internally, "View all" → Vouchers), then full-width **Notifications**; landscape places Recent beside Notifications as main/supporting panes. Notifications (low-stock / receivables / payables, unread dot + count badge, tap marks read and opens the target, "Mark all read") are always visible on tablet, so the tablet header has **no bell** — the store name sits top-right instead (phone keeps its bell + big store-name heading). Tablet-only stray labels removed to match mobile: no "N ledgers" count on Parties, no FY label on Vouchers, no "Application Settings" bar in Settings, no "Reports Menu (FY)" strip in Reports.

### Tablet reports hub

Reports on tablet is a **full-screen hub**, not a two-pane layout: a Pinterest-style masonry grid (3 columns, cards pack by their own height) of tall insight cards — category eyebrow, report name, headline figure (real balances: total debits, net profit, total assets, net GST, receivables/payables, stock value, account count, expenses), one-line description, a violet **vertical bar-waveform** chart (thin bars tracing the last six months' voucher totals, gold pin on the peak — deliberately different from the KPI cards' smooth area chart, which is unchanged), and a full-width dark **VIEW REPORT** pill (≥48dp tall). Tapping a card/button opens that report full-screen (with back to the hub). The old two-pane desktop branch is no longer routed to on tablet (`ReportsScreen` passes `isDesktop = false`). The hub header has a prominent 56dp back button.

### Tablet scale (touch targets & type)

Per Android accessibility guidance (≥48dp touch targets, larger is better; type/contrast scale up with screen size), tablet elements are scaled ~25% over phone, not a literal 2× (which would break every row): KPI cards 340dp × 204dp with 40sp amounts, quick-action tiles 88dp (38dp icons, 16sp labels), header logo 60dp with 22/20sp FY/date and 26sp store name, Recent/Notification rows with 14–16dp vertical padding and 17–18sp type. The same pass covers the other tablet screens: Vouchers (24sp title, 48dp row icons, 20sp rows, 16sp segmented tabs), Parties (52dp avatars, 18sp names), Products (18sp names, 16sp rates, wider header→search→list spacing), Settings menu (30dp icons, 19sp rows, 60dp avatar), Chart of Accounts (size-class-gated: 24sp title, 16sp rows on medium+; phone unchanged). Dashboard Recent/Notification rows and their internal scroll areas were enlarged further (480dp) so list content competes with the KPI/quick-action blocks. Header back buttons on tablet screens are 56dp. The shell create FAB on tablet is 76dp and lifted 36dp clear of the bottom bar/search button (56dp/16dp on phone); the Products FAB is 76dp.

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
| `InvoiceScreen.kt` | `mobile/MobileInvoiceScreen.kt` | `tablet/TabletInvoiceScreen.kt` | `invoice/{voucherId}` | Printable invoice preview with PDF export, email, and print capabilities | Vouchers / NewVoucher |
| `BillingScreen.kt` | (feature/billing package) | (feature/billing package) | `counter_sale` | Material 3 counter sale with product search and split product/cart pane on tablets | Dashboard quick action |
| `VoucherCreationScreen.kt` (`NewVoucherScreen`) | (shared, adapts internally) | (shared, adapts internally) | `new_voucher?voucherId={id}` | 3-step wizard for creating or editing vouchers of any type (Sale, Purchase, Receipt, etc.); preview/print/journal/transport/bill-parse helpers in `VoucherPreviewHelpers.kt` | Dashboard / Vouchers |
| `LowStockScreen.kt` | `lowstock` | `lowstock` | `lowstock` | Inventory alert screen listing products below low-stock threshold | Products / Dashboard |
| `StockReportScreen.kt` | (inline in Reports) | (inline in Reports) | `stock_report` | Detailed SKU stock value summary, low/out chips, and CSV export | ReportsScreen |
| `VoucherDetailScreen.kt` | `voucher_detail/{voucherId}` | `voucher_detail/{voucherId}` | `voucher_detail/{voucherId}` | Complete summary of a posted or draft voucher with line items and actions | Vouchers row tap |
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
