# ROADMAP.md — Mavo Product Roadmap & Milestones

> Last updated: 2026-12-30
> Single source of truth for active development phases, prioritized tasks, and platform evolution.

---

## 🧭 Strategic Vision & Phases

Mavo is evolving from a single-device native Android billing app into an omnichannel MSME ERP engine. Development is organized into clear progressive phases:

```
[ Phase 0: Android Baseline ] ──▶ [ Phase 1: Rapid Invoicing & Quote Flow ]
                                                  │
                                                  ▼
[ Phase 3: KMP Cross-Platform ] ◀── [ Phase 2: Dynamic Business Modes ]
                │
                ▼
[ Phase 4: Multi-Device Cloud & Departments ]
```

---

## 📍 Phase 0: Core Foundation (Current State — v0.0.01)

- [x] Complete 16+ voucher accounting engine (Tax Invoices, Purchases, Orders, Challans, Returns, Debit/Credit Notes, GRN, Day Book)
- [x] Automated GST tax engine (CGST/SGST/IGST detection, HSN lookup, round-off)
- [x] Double-entry ledger posting, party running balances, and FY carry-forward
- [x] Local Room SQLite database with multi-version schema migrations
- [x] In-app PDF generation with system share/print (no email sender implemented — see DECISIONS D8)
- [x] Godowns/warehouses with a single default location; services mode with auto-filled SAC codes
- [x] Tablet reports cards with full financial-year monthly analytics (phone cards show none); Chart
  of Accounts menu entry cards as a 2-column report-style grid (inner ledger/godown screens stay
  lists) — corrected 2026-12-31

---

## ⚡ Phase 1: Rapid Invoicing & Workflow Accelerators (Next Up)

| Feature / Milestone | Priority | Scope & Notes |
|---|---|---|
| **1-Tap Quotation-to-Sale Conversion** | **P0 (Immediate)** | Convert Quotation vouchers directly into Tax Invoices. Includes interactive item selector to drop/edit unpurchased items when a customer buys only part of the quote. |
| **Quick Sale Counter UI** | **P0 (Immediate)** | Complete high-speed counter sale UI for rush-hour retail checkouts with minimum keystrokes. |
| **Vernacular Voice-to-Bill (Mobile)** | **P1 (High)** | Voice input on Android supporting Indian languages (Hindi, Bengali, English). Transcribe spoken item lists (e.g. "2 kg sugar, 5 packets biscuits") directly into invoice line items. |
| **OCR Purchase Bill Ingestion** | **P1 (High)** | Parse printed vendor invoices via ML Kit text recognition to auto-fill purchase voucher line items. |
| **Batch & Expiry Inventory Logic** | **P2 (Medium)** | Utilize existing batch/expiry database fields for FIFO inventory valuation and expiring item alerts. |

---

## 🏢 Phase 2: Dynamic Business Mode Engine

| Feature / Milestone | Priority | Scope & Notes |
|---|---|---|
| **Adaptive Setup Wizard** | **P1 (High)** | ✅ Business type selector ships in the first-run wizard (`SetupBasicScreen`). Still pending: per-type adaptation of screens and voucher defaults (Service Provider not offered yet). |
| **Adaptive Voucher UI Filtering** | **P1 (High)** | Tailor visible voucher types based on business mode (e.g., conceal raw-material GRN for Kirana; emphasize SAC codes and transit challans for Transporters/Services). |
| **Manufacturing Raw Material Flow** | **P2 (Medium)** | Dedicated purchase-to-raw-material tracking and bill-of-materials (BOM) inventory consumption. |
| **Services & SAC Code Catalog** | **P2 (Medium)** | Native support for Service Accounting Codes (SAC), time/service billing, and non-inventory challans. |

---

## 💻 Phase 3: Cross-Platform KMP Rebuild (Desktop & Web)

| Feature / Milestone | Priority | Scope & Notes |
|---|---|---|
| **SQLDelight Multiplatform Database** | **P1 (High)** | Migrate database schema and business logic to Kotlin Multiplatform (KMP) shared repository. |
| **Desktop Keyboard-First Navigation** | **P1 (High)** | Ultra-fast desktop client (Windows, macOS, Linux) with Tally-style keyboard shortcuts (`Alt+F1`, `F8` for Sales, `F9` for Purchase, Enter-to-advance). |
| **Compose Multiplatform UI** | **P2 (Medium)** | Shared UI layer across Android, iOS, and Desktop. |

---

## ☁️ Phase 4: Multi-Device Cloud & Department Workspace

| Feature / Milestone | Priority | Scope & Notes |
|---|---|---|
| **Unified Business Account** | **P1 (High)** | Connect multiple staff devices to a single business ID / email login. |
| **Department Role Workflows** | **P1 (High)** | Real-time separation of roles: receiving dock logs inward Purchases/GRN while sales counters ring up customer invoices. |
| **Conflict-Free Real-Time Sync** | **P2 (Medium)** | Local-first offline capability with CRDT or server-assisted synchronization for multi-counter shops. |

---

## 🐛 Known Issues & Backlog

- **Known Bugs:** Zero active bugs blocking v0.0.01. Shared API and BillingScreen compilation errors are fixed. Voucher bill types (Quotation, Challan, Orders, Proforma, GRN, Debit/Credit/Material/Rejection notes) were unsavable - validation demanded line items but no Add Item UI existed for them; fixed 2026-10-05 with the all-types 3-step wizard. Journal drafts now retain separate DR/CR rows, and Android animator scale 0 disables custom motion. Email sending/automation is planned, not implemented (see FEATURES).
- **2026-12-15 phone landscape fix (Galaxy A34, wireless ADB):** phones in landscape were getting the tablet screens, pill rail, and two-pane branches because screen choice followed window width (≥600dp = Expanded on a rotated phone). Screen/nav selection now follows the device class (`LocalUseTabletScreens`, smallest width ≥600dp — see DECISIONS D11): phones keep phone screens/sizes in both orientations; tablets unchanged (portrait bottom bar, landscape rail); narrow split panes stay phone. Verified on-device in landscape (Dashboard, Vouchers, Parties, Settings, Products, New Voucher, Reports); portrait unchanged. Follow-up same day: phone landscape replaces the bottom bar with a compact right-edge pill rail (Home top → Vouchers/Parties/More, search at bottom) and pads the shell by the display-cutout insets so content never slides under the punch-hole camera in either landscape rotation; verified in both rotations on the A34. Final pass same day: pill lowered with a proper gap above search, squarish (rounded-rect) selection segment, Vouchers/Parties FAB fixed on the header line in phone landscape, and `android:configChanges` + saveable splash state so portrait ⇄ landscape rotations cross over in place (no splash replay, screen/tab preserved both ways); verified on-device.
- **2026-12-14 device QA fixes:** on-device click-through (214 screenshots, light+dark) found and fixed: broken Print (all entry points), unbalanced Trial Balance (hardcoded capital + stock injection + missing expense heads), P&L opening-stock/indirect-expense gaps, party ledger statement matching/opening row, dashboard receivables basis, dead notification bell and Recent rows, GSTIN setup bypass, wizard step gates, back-stack navigation + discard confirmation, expense edit/delete, FY switch range/View All, dark semantic tints + nav-inactive contrast + teal date pickers, invoice titles/GSTIN/discount/itemless types, sample-data timestamps/units. Counter Sale, Bank & Cash, PIN lock and barcode entry points were explicitly excluded by the developer for this pass.
- **Voucher edit wizard (2026-12-17):** editing a voucher from its detail screen now reuses the create flow's three-step wizard (Details → Items → Review) on phone and tablet portrait, and the tablet-landscape two-pane layout with the live Review ticket, instead of one long flat form. Journal edit keeps its dedicated entry screen.
- **Verification Checklist:** Unit tests (`./gradlew testDebugUnitTest`) pass with 0 warnings.
- **2026-12-30 shipped:** Godown long-press multi-select with Select all + Edit + sliding-up delete
  sheet with bulk progress (matching party/voucher/product flows); add-godown dialog with "make
  default" checkbox on both the godowns screen and the product editor; app-wide search clear (✕)
  buttons and godown search pinned above the keyboard; Business Profile field grouping (no cards)
  and Bank & Tax grouped cards (previous-FY turnover + composition scheme hidden from UI, still
  stored); plain New Service form (name/SAC auto-fill/sale price); mobile voucher
  header/tabs/Filter-Sort pinned while the list scrolls; Chart of Accounts menu cards as a 2-column
  report-style grid on phone + tablet (inner screens remain lists — corrected 2026-12-31); "Delete
  app data" now also deletes godowns; tablet report-card analytics expanded from a rolling 6 months
  to all 12 financial-year months (phone cards show no analytics). **2026-12-31:** scrollbars fixed
  app-wide — drawn on top of content, always visible while scrollable, and draggable (thumb drag
  scrolls, track tap pages), verified on a Galaxy A34 with screenshots and simulated drags.
