# DECISIONS.md — Mavo

> Last updated: 2026-11-04  
> Purpose: Document architectural decisions and technical trade-offs so future development stays aligned.

## D1: Single Activity + Jetpack Navigation Compose

**Chose:** Single `MainActivity` with `NavHost` and route-based Compose navigation.  
**Over:** Multiple Activities or Fragment-based navigation.  
**Why:** Jetpack Compose Navigation is the modern Android standard. Single Activity avoids Activity lifecycle overhead. Bottom navigation bar and navigation rail map cleanly to top-level composable routes. Custom slide transitions (`PremiumMotion`) apply uniformly across routes.

---

## D2: Single AppRepository (Central Repository Pattern)

**Chose:** One central `AppRepository.kt` handling business logic across all domains.  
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

## D6: Mavo Loop 60:30:10 Canonical Theme System

**Chose:** A single canonical light theme (`MAVO`) built on the **60:30:10 Mavo Loop** color system:
- **60% Peach Paper canvas** (`#F6E0CF`) & light peach cards (`#FAF0E6`)
- **30% Aubergine Ink** (`#3A263A`) for structure, text, and headings (10.8:1 contrast)
- **10% Mango Punch** (`#F2A83B`) as the primary accent color (6.9:1 text contrast)  
**Over:** Dynamic wallpaper colors (Material You) or multi-accent dark themes.  
**Why:** Brand consistency and contrast are critical for accounting applications. Dynamic colors can produce low-contrast combinations that conflict with debit (red `#9E2A2B`) and credit (green `#386641`) semantic indicators. All theme selections (`ZERO`, `SAFFRON`, `SLATE`, `LEDGER`, `NIGHT`) resolve to `AppTheme.MAVO`.

---

## D7: HTML → WebView → PDF Invoice Generation

**Chose:** Building responsive HTML templates in Kotlin → rendering in Android WebView → printing to PDF via `WebViewPdfWriter.java`.  
**Over:** Heavy third-party PDF libraries (iText, PDFBox) or cloud rendering services.  
**Why:** WebViews are built into Android (zero APK size increase), support rich responsive CSS styling (tables, barcode SVGs, logo images), and preserve complete offline capability.

---

## D8: Direct JavaMail SMTP & OAuth for Email Dispatch

**Chose:** Direct SMTP transport via JavaMail (`com.sun.mail:android-mail`) + Google OAuth 2.0.  
**Over:** Delegating email sending to external mail apps via `Intent.ACTION_SEND`.  
**Why:** Background email automation (scheduled customer statement reminders via WorkManager) requires unattended sending without interactive user intervention.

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
