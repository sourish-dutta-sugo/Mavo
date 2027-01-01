# DECISIONS.md — Mavo

> Last updated: 2026-12-30  
> Purpose: Document architectural decisions and technical trade-offs so future development stays aligned.

## D1: Single Activity + Jetpack Navigation Compose

**Chose:** Single `MainActivity` with `NavHost` and route-based Compose navigation.  
**Over:** Multiple Activities or Fragment-based navigation.  
**Why:** Jetpack Compose Navigation is the modern Android standard. Single Activity avoids Activity lifecycle overhead. Bottom navigation bar and navigation rail map cleanly to top-level composable routes. Custom slide transitions (`PremiumMotion`) apply uniformly across routes.

---

## D2: Single AppRepository (Central Repository Pattern)

**Chose:** One central repository (`AccountingRepository.kt`, class `AppRepository`) handling
business logic across all domains.  
**Over:** Multiple feature-isolated repositories.  
**Why:** Retail accounting operations are tightly coupled (posting a single voucher updates parties, ledgers, stock, bank/cash, and receivables in a single database transaction). A central repository avoids circular dependency overhead and guarantees atomic transactional integrity across Room DAOs.

---

## D3: Room (SQLite) Local-Only Storage

**Chose:** Room database (`Mavo.db`), offline-first local storage.  
**Over:** Cloud-only or cloud-synced databases (Firebase, Supabase).  
**Why:** Target Indian retail shop owners frequently experience unreliable internet connectivity. Offline-first local SQLite operation guarantees zero-latency responsiveness and total data privacy.

---

## D4: Defensive Database Schema Execution (`Migrations.kt`)

**Chose:** `ensureColumn` helpers checking `PRAGMA table_info` before performing `ALTER TABLE`.  
**Over:** Standard destructive Room migrations (`fallbackToDestructiveMigration()`).  
**Why:** Destructive migrations erase user financial records. Defensive schema verification runs on both `onCreate` and `onOpen`, ensuring database tables and columns exist safely without data loss across app upgrades.

---

## D5: Financial Year Scoping on All Data

**Chose:** `financialYearCode` column on vouchers, items, ledger entries, bank transactions, expenses, incomes, and bills.  
**Over:** Global data with date-range filtering alone.  
**Why:** Indian accounting is legally FY-scoped (01 April to 31 March). Year closing, balance carry-forward, and FY locking require explicit scoping per record. Date filtering alone fails to represent carried-forward opening balances accurately.

---

## D6: Cross-Platform 60:30:10 Canonical Theme System (Electric Lime)

**Chose:** A single canonical light theme (`MAVO`) built on the **Cross-Platform 60:30:10** color system (`color_design_system_specification.md`) with Samsung One UI component polish (flat canvas, 20dp focus-block cards, pill controls, hairline borders, near-flat elevation):
- **60% Soft Off-White canvas** (`#F9F9F6`), Elev-1 cards (`#F8F9FA`), Elev-2 nested (`#F1F3F5`), Elev-3 inputs (`#E9ECEF`)
- **30% Structural Deep Blacks** (`#121212` icons, `#1A1D20` headings 16.2:1, `#2B3035` body, `#495057` secondary 7.7:1, `#0B0E11` utility buttons)
- **10% Electric Lime** — Lime-400 `#A8F542` hero creation, Lime-500 `#8CE025` flow CTAs (Material primary), Lime-600 `#74C119` pressed/focus, Lime-700 `#5C9E10` accent text/icons. Lime always carries Jet Black text (12.5:1), never white. One focal lime action per screen.

Supersedes the previous Mavo Loop peach/aubergine/mango palette (2026-12-13). Two deliberate deviations from the spec hex table, documented in `docs/design/DESIGN_SYSTEM.md`: Lime-200 is not used as the input focus border (below 1.5:1 on Elev surfaces; Lime-600 used instead), and warning/error badge text uses the darker paired shades of the spec tints (bright primaries fail 4.5:1 on their own tints). Typography moved to bundled Manrope (display) + Inter with tabular figures (body/numerics) in `res/font/` — downloadable Google Fonts silently fell back to the device system font on real devices, destroying hierarchy.

**Over:** Dynamic wallpaper colors (Material You) or multi-accent dark themes.  
**Why:** Brand consistency and contrast are critical for accounting applications. Dynamic colors can produce low-contrast combinations that conflict with debit (red `#DC3545`) and credit (green `#198754`) semantic indicators. All theme selections (`ZERO`, `SAFFRON`, `SLATE`, `LEDGER`, `NIGHT`) resolve to `AppTheme.MAVO`.

---

## D7: HTML → WebView → PDF Invoice Generation

**Chose:** Building responsive HTML templates in Kotlin → rendering in Android WebView → printing to PDF via `WebViewPdfWriter.java`.  
**Over:** Heavy third-party PDF libraries (iText, PDFBox) or cloud rendering services.  
**Why:** WebViews are built into Android (zero APK size increase), support rich responsive CSS styling (tables, barcode SVGs, logo images), and preserve complete offline capability.

---

## D8: No In-App Email Sending (supersedes the original JavaMail/OAuth plan)

**Chose:** System share intents for invoice delivery (`emailInvoicePdf` opens the mail/chooser app
with the PDF attached). There is no JavaMail sender, no OAuth linking and no WorkManager reminder
job in the app; the `email_accounts`, `email_automation_rules` and `email_history` tables and the
SMTP columns on `business_profile` are legacy schema kept for compatibility only.  
**Over:** Direct SMTP transport via JavaMail + Google OAuth 2.0 (the original plan).  
**Why:** Unattended background sending needs stored credentials and a scheduler the app does not
ship; the share-sheet route works offline, needs no permissions, and keeps credential handling out
of the app. Revisit only with a dedicated email-automation milestone.

---

## D9: Material 3 Window-Size Adaptive Navigation

**Chose:** Material 3 `WindowWidthSizeClass` adaptive layouts:
- **Compact (`width < 600dp`):** Bottom navigation bar.
- **Medium / Expanded (`width >= 600dp`):** Navigation rail (88dp width) with split-pane product/cart billing layouts (`ResponsivePaneLayout`).  
**Over:** Fixed phone layout scaling or screen height hardcoding.  
**Why:** Leverages official Material 3 adaptive breakpoints to maximize usable canvas area on tablets and foldables while retaining intuitive touch navigation on phones.

---

## D10: Process-Local Read Cache (`UiDataCache`)

**Chose:** Typed UI read snapshot caching in process memory, keyed by dataset and financial year.  
**Over:** Disk-based intermediate caching or uncached Room queries on every recomposition.  
**Why:** Provides instantaneous UI rendering upon screen navigation while keeping Room as the single source of truth. Room emissions replace snapshots instantly; read failures preserve cached UI data and present a retry banner.

---

## D11: Device-Class Screen Selection (Phone vs Tablet) — supersedes the screen-choice half of D9

**Chose:** Phone-vs-tablet screen implementations and top-level navigation follow the **device class** (`LocalUseTabletScreens` = `smallestScreenWidthDp >= 600` **and** window not Compact), provided once in `MainActivity`. Window width (`WindowWidthSizeClass`) still drives in-screen adaptation *within* an implementation (two-pane splits on tablets, pane layouts, max-width caps).
**Over:** Choosing implementations by window width alone (the pre-2026-12-15 rule: every router used `usesNavigationRail()` = window ≥600dp).
**Why:** A phone in landscape is an Expanded-width window (≈891dp wide, 411dp smallest width) — window width alone routed it to the tablet screens, the pill rail, and two-pane branches, with tablet-sized cards/spacing squeezed into a ~411dp-tall viewport. Device class keeps phones on phone screens at phone sizes in both orientations and keeps narrow tablet split-screen panes on phone screens. Verified on Galaxy A34 (SM-A346E) over wireless ADB: landscape Dashboard/Vouchers/Parties/Settings/Products/New Voucher/Reports all render their mobile implementations; portrait is unchanged.

---

## D12: Room Schema Versioning With Registered Migrations, No Destructive Fallback

**Chose:** `@Database(version = 19, exportSchema = true)` (bumped 16 → 17 → … → 19 as columns/tables
were added, including the `godowns` table) with every migration registered, and
`fallbackToDestructiveMigration` removed. The defensive `ensure*` helpers still run on open for
columns they own.  
**Over:** The previous `version = 1` + destructive fallback, which would drop all tables on any
schema mismatch and never ran the written migrations.  
**Why:** A mismatch must fail loudly instead of erasing books. The migrations reuse the idempotent
`ensure*` helpers, so older databases gain missing columns/tables without data loss. Schema JSON is
exported to `app/schemas/` for review. **Verified:** `testDebugUnitTest` passes (2026-12-30).
Real-device upgrade verification from the oldest databases remains a pre-ship check.

---

## D13: Godowns Are Business Data for Delete-All, With a Seeded Default on Fresh Install

**Chose:** `deleteAllBusinessData` deletes every row in `godowns` along with all other business
tables. A fresh install (and each launch via `ensureDefaultGodown()`) seeds one "Main Godown" marked
default when the table is empty; saving any godown as default clears the flag on all others.
`hasBusinessData()` does not count godowns, so the seeded default alone never makes the app report
"has data" (which would block the sample-data guard and the delete-all "no data to clear" check).  
**Over:** Excluding godowns from delete-all (the previous behaviour — user godowns silently survived
a full data wipe).  
**Why:** "Delete app data" must leave no user-created locations behind, while the seeded-default
behaviour keeps first-run product/voucher godown fields functional without setup.

---

## D14: Reports Card Analytics Show All 12 Financial-Year Months

**Chose:** The monthly series behind the tablet report cards (`MinimalReportsMenuContent` in
`Reports.kt`) buckets posted vouchers into the 12 months of the current financial year (Apr–Mar),
zero-filled. Phone report cards deliberately show **no analytics** (title, description, View Report
only) — corrected 2026-12-31 after briefly shipping the chart on phones too.  
**Over:** The previous rolling last-6-months series.  
**Why:** The tablet card figure is a yearly total; a full-year monthly breakdown (some months
legitimately ₹0) is the honest companion to it. On phones the compact 2-column cards have no room
for a legible 12-bar chart, so they stay analytics-free.

---

## D15: Scrollbars Draw On Top and Are Draggable — currently unwired from the UI (2026-12-31)

**Update (2026-12-31):** By owner instruction the scrollbar is no longer shown anywhere in the UI.
All screen call sites of `lazyListScrollbar` / `lazyGridScrollbar` / `verticalListScrollbar` were
removed; the implementations below stay in `Controls.kt` unwired, ready to re-wire. The decision
record below is the implementation history.

**Chose:** The shared scrollbar modifiers (`lazyListScrollbar`, `lazyGridScrollbar`,
`verticalListScrollbar` in `ui/Controls.kt`) draw with `drawWithContent` **after** the content, stay
visible whenever the surface is scrollable (no fade-out timer), and handle pointer input in the
Initial pass on the right-edge hot zone: dragging the thumb scrolls proportionally
(`ScrollableState.scroll { scrollBy(...) }` fed by a channel, since pointer scopes are
restricted-suspend), tapping the track pages toward the tap. Presses outside the hot zone are
untouched.  
**Over:** The previous `drawBehind` thumb, which cards/content painted over (e.g. the voucher
scrollbar sat under the list), faded after 800ms on voucher lists, and could not be dragged.  
**Why:** A scrollbar hidden under opaque rows reads as broken; an always-visible, draggable thumb
matches desktop/web expectations and was verified on a Galaxy A34 (SM-A346E) with screenshots +
simulated thumb drags on Vouchers, Reports grid, Home and ledgers.

---

## D16: Chart of Accounts Menu Cards Use the Report Grid; Inner Screens Stay Lists

**Chose:** The two Chart of Accounts entry cards ("Ledger accounts" and "Godowns / Warehouses") are
report-style cards in a fixed 2-column grid (`LazyVerticalGrid`, like the Reports menu). Inside,
*Ledger accounts* is its own screen (heading "Ledger accounts", grouped list of ledger rows) and
*Godowns / Warehouses* keeps its row list.  
**Over:** Gridding the ledger/godown items themselves (shipped briefly on 2026-12-30 and reverted
2026-12-31).  
**Why:** The grid belongs to the menu level, matching Reports; dense account/godown rows scan and
edit better as full-width lists.
