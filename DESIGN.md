# DESIGN.md — Mavo

- **Status:** AS-IS audit + PROPOSED target system
- **Audited:** 2026-12-22 · repo `Mavo` · version `0.0.01` (`VERSION`, `app/build.gradle.kts:29`)
- **Primary runtime source of truth:** `app/src/main/java/com/mavo/app/ui/Theme.kt`
- **Motion source of truth:** `app/src/main/java/com/mavo/app/ui/Motion.kt`
- **Design docs audited:** `docs/design/*.md`, `README.md`, `CHANGELOG.md`, `R.md`, `PONYTAIL_REVIEW.md`, `Stock.md`, `docs/engineering/DECISIONS.md`, `docs/product/PRODUCT.md`, `docs/product/ROADMAP.md`

**How to read this document**

| Label | Meaning |
|---|---|
| **AS-IS** | Confirmed in source code, with file and symbol/line citation. |
| **DOC** | Claimed by existing documentation; may be stale or contradicted by code. |
| **PROPOSED** | Target-state recommendation. Not implemented. No new hex values are invented: proposals reuse existing palette values or are marked `TODO(verify)`. |
| **TODO(verify)** | Unknown or unverifiable from this repository; must be checked on device / with the design owner. |

Paths are repo-relative. `ui/` means `app/src/main/java/com/mavo/app/ui/`; `res/` means `app/src/main/res/`.

---

## 0. Drift & Refactor Brief

The design system is **unusually coherent at the token layer** and **drifting at the call-site layer**. Colours, type styles, spacing, shapes and motion all have real tokens in `ui/Theme.kt` and `ui/Motion.kt`. But screens routinely bypass them with literals, and the documentation describes a codebase that no longer exists.

Quantified drift (AS-IS, counted across `app/src/main/java`):

| Measure | Count | Notes |
|---|---:|---|
| Literal `.dp` values outside `Theme.kt` | **~2,097** | Top values: 16dp (362), 12dp (317), 8dp (284), 1dp (160), 20dp (136), 4dp (118), 24dp (98). Source: regex count over `ui/**/*.kt`. |
| Literal `.sp` values outside `Theme.kt` | **~717** | 32 distinct sizes. Top: 12sp (145), 13sp (111), 11sp (101), 14sp (94). |
| Literal `RoundedCornerShape(n.dp)` | **187** | vs ~62 uses of named `ShapeTokens.*`. 16dp is the most common literal radius (62), then 12dp (45), 8dp (29). |
| Raw `Color(0x…)` occurrences | **227** | 205 in `Theme.kt`; 22 outside: `Home.kt` 8, `VoucherForm.kt` 7, `Overlays.kt` 4, `VoucherPreview.kt` 1, `Reports.kt` 1, `Controls.kt` 1. |
| Direct `OutlinedTextField(` | **63** | vs 22 `ZbField` call sites (23 occurrences including its definition). |
| `AlertDialog(` call sites | **36** | plus 7 `ModalBottomSheet`, 9 `DropdownMenu`, 1 custom search overlay, 1 `PaneDialog` family. |
| `TopAppBar(` call sites | **12** | across 7 files; plus many hand-rolled header rows. |
| UI strings in `strings.xml` | **1** (`app_name`) | `stringResource(` is used **0** times. All other copy is hardcoded Kotlin literals. |
| Web/desktop/KMP UI code | **0 files** | Android-only repository today. |

### Priority queue (impact vs. effort)

| # | Priority | Where | Drift | Target fix | Impact | Effort |
|---|---|---|---|---|---|---|
| 1 | **P0** | `ui/screens/Billing.kt:501-515` | Cart-count badge: white text on Lime-500 = **1.64:1**; violates the project's own "never white on lime" rule (`docs/design/DESIGN_SYSTEM.md:133`) | Use `fg.on-accent` (`#121212`) on lime, or a dark pill | High | ~5 min |
| 2 | **P0** | `ui/screens/Billing.kt:683-703` | "NET PAYABLE TOTAL" in Lime-500 on Lime-100 = **1.51:1** | Ink text (`#1A1D20`) on the tint; reserve lime for fill | High | ~10 min |
| 3 | **P0** | `ui/Theme.kt:68, 87, 512, 527` | Three "tertiary" values; `AppTheme.DARK.textTertiary #5D646E` on card = **2.67:1** (fails 4.5:1). `TextColors.tertiary` already has a passing dark value `#9AA2AC` (6.18:1) | Unify on `#9AA2AC` for dark tertiary; for light small text use `#495057` (7.75:1) or restrict `#6C757D` to ≥18sp | High | ~30 min |
| 4 | **P0** | `ui/Theme.kt:615`; call sites of `AppColors.primaryText` | Lime-700 as small text = **3.13:1** on canvas, **2.97:1** on Elev-2, **3.31:1** on card — large-text only | For <18sp use Lime-800 `#44770B` (5.12:1 canvas / 4.85:1 Elev-2 / 5.40:1 card) or ink | High | ~1 h |
| 5 | **P0** | `res/values/themes.xml:19-33`, `res/values/ic_launcher_background.xml:3`, `res/mipmap-anydpi-v26/ic_launcher.xml` | Three off-whites (`#FAF8F5`, `#F7F6F3`, `#F9F9F6`); **no legacy launcher mipmaps for API 24-25** despite `minSdk 24`; no monochrome adaptive layer; no web favicon | Align splash to `bg.canvas`; add legacy mipmaps + `<monochrome>`; export favicon/SVG when web exists | High | ~2 h |
| 6 | **P0** | `res/values/colors.xml`, `res/values/font_certs.xml` | Dead template colours (purple/teal) and Google Fonts certs (fonts are bundled; no references) | Delete both files | Low | ~5 min |
| 7 | **P0** | Design docs | Docs cite non-existent `ui/theme/` package, `AppTheme.fromName`, `EmailAutomationSection.kt`, `FirstRunFlow.kt`, Lime-100 selection pill, `#F8F9FA` cards, 300×176 KPI cards, Tomorrow/DynaPuff aliases | Regenerate docs from code or patch the claims (see Appendix B) | High | ~3 h |
| 8 | **P1** | All screens | 187 literal radii: 16dp used as a de-facto "compact card" radius (62×), 12dp (45×) | Add component tokens `radius.compact = 12`, `radius.cardCompact = 16` (PROPOSED, same values) or reuse `ShapeTokens` | High | ~1 day |
| 9 | **P1** | `Reports.kt` 124sp/217dp, `VoucherForm.kt` 77sp/241dp, `VoucherPreview.kt` 65sp/200dp, `Parties.kt` 64sp/231dp, `Home.kt` 59sp/150dp, `Settings.kt` 52sp/137dp | Typography bypasses M3 roles | Migrate to `MaterialTheme.typography.*`; add a documented dense-table role if 13sp survives review | High | ~2-3 days |
| 10 | **P1** | 63 direct `OutlinedTextField` vs 22 `ZbField` call sites | Input look/feel and a11y diverge | Make `ZbField` the only generic text input; keep specialised amount/search/dropdown fields | High | ~2 days |
| 11 | **P1** | `ui/Controls.kt` + screens | Duplicate components: `CollapsibleSectionCard` ×2, `ChoiceRow` ×2, `SetupCard` ×2, `ChoiceChipRow`/`ChipRow`, `pressScale`/`m3SpringPress`/`cardExpandPress`, `LoadingText`/`LoadingRoundedPlaceholder`, `StepProgress`/`LabeledStepProgress` | Keep one of each in `Controls.kt`/`Motion.kt` and delete the copies | Medium | ~1 day |
| 12 | **P1** | `ui/Navigation.kt:133-147, 169-213, 275-289` | Nav sizes/animations hardcoded in the component (`52/64dp`, `24dp`, `6dp`, `3dp`, `200ms`) | Promote to `navBar.*` / `motion.*` tokens | Medium | ~2 h |
| 13 | **P1** | `ui/screens/Billing.kt` | Off-system POS: 12/16dp radii, 2dp `ElevatedCard` elevation, 52dp CTA, 28dp qty buttons, uppercase labels | Rebuild on `ZbCard`/`PrimaryButton`/`ShapeTokens` | High | ~1 day |
| 14 | **P1** | `ui/Theme.kt:577-587` | `topBarBg`, `bottomBarBg`, `tableHeaderBg` defined but unused; `AppColors.tableRowOdd` (`#F9F9F6`) ≠ `Surface.tableRowOdd` (`#F1F3F5`); `AppColors.border` = weak border while `Surface.border` = strong | One semantic namespace; delete dead accessors | Medium | ~2 h |
| 15 | **P2** | All screens | ~2,097 literal dp | Migrate to `LayoutTokens`/component tokens, file by file | Medium | ~1-2 weeks |
| 16 | **P2** | All UI copy | No localisation resources (`resourceConfigurations += "en"`, one string) | Extract to `strings.xml` before multi-language / web reuse | Medium | ~1-2 weeks |
| 17 | **P2** | Build/tooling | No token export, no CSS/Tailwind consumer, no design-tool file, no visual regression tests | Token JSON → Compose + CSS codegen; contrast unit tests; screenshot tests | High (future) | ~1-2 weeks |

> **Do not do yet:** rename runtime objects (`Surface`, `AppColors`, `Lime`) before a codegen pipeline exists. It would churn every screen for no user-visible gain.

---

## 1. Overview & Surfaces

**Product** (AS-IS): Mavo is "Simple business software for Indian sellers" (`README.md:3`) and a retail accounting / GST invoicing app. Tagline: "Record. Transact. Grow." (`metadata.json:3`). Product principles documented in `docs/product/PRODUCT.md:51-57`: plain shop language, zero-friction onboarding, speed first (<3 taps for high-frequency actions), offline-first, Indian GST compliance.

| Surface | Status | Evidence |
|---|---|---|
| **Android app** | AS-IS | Single `:app` module; Kotlin + Jetpack Compose + Material 3; `minSdk 24`, `targetSdk 35`, `compileSdk 37` (`app/build.gradle.kts:20-33`); one `MainActivity` hosting a `NavHost` (`MainActivity.kt:186-352, 994-1239`). |
| **iOS / Desktop** | PROPOSED / planned | `docs/product/PRODUCT.md:14` states the Android app is the "stable Android native reference implementation" for a product spanning Android/iOS/desktop/web. `docs/product/ROADMAP.md:57-63` lists KMP + Compose Multiplatform + SQLDelight as Phase 3. No KMP source sets, shared module, or desktop target exist in this repo. |
| **Marketing / docs web** | PROPOSED / planned | Mentioned as product vision (`docs/product/PRODUCT.md:14`, `ROADMAP.md:57-63`). No web code, CSS, Tailwind config, or site assets in this repository. `TODO(verify)` where the companion site lives. |
| **Print / PDF documents** | AS-IS | A third visual surface: HTML invoice/challan/report templates rendered in a WebView to PDF (`services/InvoiceTemplates.kt`, `services/InvoicePdf.kt`, `ui/screens/InvoiceViewer.kt`). |

**Ergonomics intent (AS-IS, from code):** dense counter workflows, thumb-reachable primary actions at the bottom (floating nav pill, bottom-anchored search on Products, sticky save bars, bottom-right create FAB), two-pane tablet layouts, and large 48dp+ controls. See §8.

---

## 2. Brand & Logo Rules

### 2.1 AS-IS inventory

| Asset | Path | Facts |
|---|---|---|
| Primary mark | `res/drawable/ic_mavo_logo.xml` | 44dp × 44dp vector, 440 viewport. Two paths: ink `#0E0F0D`, paper `#F7F6F3`. |
| Adaptive launcher background | `res/values/ic_launcher_background.xml:3` | `#F7F6F3` |
| Adaptive launcher foreground | `res/drawable/ic_launcher_foreground.xml` | `layer-list` centring `ic_mavo_logo` at 64dp. |
| Adaptive launcher | `res/mipmap-anydpi-v26/ic_launcher.xml` | background + foreground only. **No `<monochrome>` layer, no round icon.** |
| Splash window background | `res/values/themes.xml:19-33` (`Theme.Mavo.Splash`) | `#FAF8F5`; animated icon = `ic_mavo_logo`; transparent icon background. |
| Compose splash | `ui/screens/Onboarding.kt:112-164` (`SplashScreen`) | Canvas `AppColors.screenBg` (`#F9F9F6` light), mark 72dp, wordmark text "Mavo" 28sp Bold, letterSpacing −0.5sp. |
| In-app mark | `ui/screens/Home.kt:499-503` | 52dp phone / 60dp tablet in the dashboard header. |

**Missing assets (confirmed):** no monochrome or reverse logo variant, no vector wordmark (the wordmark is live text), no web/brand SVG export in a brand asset location (one 440×440 SVG copy exists at `.idea/icon.svg`, an IDE project icon with the paper background and mark), no favicon or web manifest, no app-store icon or feature graphic, no round launcher icon, no legacy launcher mipmaps for API 24-25 (only `mipmap-anydpi-v26`), no design-tool source file (`.fig`/`.penpot`/`.sketch`) in the repo. `TODO(verify)` externally.

**Missing rules (confirmed):** no clearspace, minimum size, dark/light/mono behaviour, or prohibited-alteration rules exist anywhere in the repo.

**Dark-mode behaviour (AS-IS, measured):** the mark is always drawn untinted. On the dark canvas `#16181D`, the ink path `#0E0F0D` is **1.08:1** (effectively invisible) while the paper path `#F7F6F3` is **16.43:1**; on the light canvas the reverse happens (ink 18.22:1, paper 1.02:1). The mark therefore reads as a light silhouette in dark mode by accident of its two-tone construction, not by a designed variant. `TODO(verify)` whether this is acceptable.

**User-supplied brand marks (AS-IS):** Settings → Business Profile lets the owner upload a logo and an authorised signature (PNG/PDF or image), crop them as a circle or rectangle (`BusinessProfile.kt:1261-1544`), and stores them under `filesDir/Mavo` (`BusinessProfile.kt:388-462`). The app does not enforce aspect ratio, min size, or background contrast on these uploads.

### 2.2 PROPOSED brand rules

> These are proposals, not current facts. Values marked `TODO(verify)` need owner approval.

- **Mark variants:** `logo-primary` (ink + paper), `logo-mono-ink` (single `fg.primary`), `logo-mono-reverse` (single `bg.canvas`/white), `app-icon` (adaptive + monochrome + legacy), `favicon`, `wordmark`.
- **Clearspace:** `TODO(verify)`; proposed 25% of mark height on all sides.
- **Minimum size:** `TODO(verify)`; proposed 24dp in-app, 32px web, 48dp launcher.
- **Dark mode:** use the reverse/mono variant, not the two-tone mark; keep the paper path only on light surfaces.
- **Prohibited:** recolour outside the approved variants, rotate, crop, outline, add shadows/gradients, place on busy photography, stretch.
- **File naming:** `brand/logo-primary.svg`, `brand/logo-mono-ink.svg`, `brand/logo-mono-reverse.svg`, `brand/app-icon-*.png`. None exist yet.

---

## 3. Token Architecture & Multi-Platform Parity

### 3.1 AS-IS

All runtime tokens live in one Kotlin file, `ui/Theme.kt` (894 lines), mixed with Material mapping, icons and typography:

| Layer (current) | Objects / symbols | Notes |
|---|---|---|
| Primitive palette | `Lime`, `Ink`, `Semantic`, `Badge` | Hex values inline. Some are theme-aware `get()` properties. |
| Surface / ink | `Surface`, `TextColors`, `ThemeColors`, `AppColors` | Overlapping roles; several contradictions (see §4.6). |
| Geometry | `LayoutTokens`, `ShapeTokens`, `IconTokens`, `DimensionTokens`, `ElevationTokens`, `TextSizeTokens` | 4dp grid. |
| Material mapping | `MavoTheme` → `lightColorScheme` / `darkColorScheme`, `Shapes`, `Typography` | `ui/Theme.kt:127-232`. |
| Theme runtime | `AppTheme.MAVO`, `AppTheme.DARK`, `ThemeRuntime.currentTheme` (global `mutableStateOf`), `LocalAppTheme` | Most colour objects read `ThemeRuntime` directly via `isDarkMode()` (`ui/Theme.kt:419`), not `LocalAppTheme`. |
| Motion | `MotionSettings`, `PremiumMotionPrefs`, spring/tween helpers | `ui/Motion.kt`. |

**Persistence:** dark mode is a manual toggle stored in SharedPreferences `app_theme_prefs` → `dark_mode`, default `false` (`ui/Theme.kt:103-125`). Animations are stored in `motion_prefs` → `immersive_animations`, default `true` (`MainActivity.kt:196-197`). There is no system-dark-mode following and no Material You dynamic colour (`isSystemInDarkTheme` / `dynamicColorScheme` are not used anywhere).

### 3.2 PROPOSED naming contract (platform-agnostic)

`{category}.{role}.{variant}` in JSON, with platform casing rules:

| Canonical token | Compose | CSS custom property | Tailwind key |
|---|---|---|---|
| `color.bg.canvas` | `MavoTheme.colors.bgCanvas` | `--mavo-color-bg-canvas` | `bg-canvas` |
| `color.bg.surface` | `colors.bgSurface` | `--mavo-color-bg-surface` | `bg-surface` |
| `color.fg.primary` | `colors.fgPrimary` | `--mavo-color-fg-primary` | `text-primary` |
| `color.border.subtle` | `colors.borderSubtle` | `--mavo-color-border-subtle` | `border-subtle` |
| `color.status.success.fg` | `colors.statusSuccessFg` | `--mavo-color-status-success-fg` | `text-success` |
| `space.4` | `MavoSpacing.s4` | `--mavo-space-4` | `p-1` (4px) |
| `radius.card` | `MavoRadius.card` | `--mavo-radius-card` | `rounded-card` |
| `type.body.md.size` | `MavoType.bodyMd` | `--mavo-type-body-md-size` | `text-body-md` |
| `motion.duration.fast` | `MavoMotion.fast` | `--mavo-motion-duration-fast` | `duration-fast` |
| `elevation.card` | `MavoElevation.card` | `--mavo-elevation-card` | `shadow-card` |

- **Android/Compose unit:** `dp` / `sp`.
- **Web unit:** `px` for 1:1 parity with dp at mdpi, or `rem` = dp ÷ 16. Document one basis; do not mix.
- **KMP:** keep token names identical in `commonMain`; only the consumer changes (`Modifier` vs. CSS).
- **Do not encode platform or brand-history names** (`peachPaper`, `mangoPunch`, `aubergineInk`) in the shared contract. They are legacy aliases (`ui/Theme.kt:449-455`) still used by `MainActivity.kt`, `Controls.kt`, `Parties.kt`, `ExpensesAndLedgers.kt`, `Products.kt`.

### 3.3 Multi-platform architecture path

```
Android (AS-IS)                      KMP / CMP (PROPOSED)                  Web (PROPOSED)
:app (Compose + Room)        →        shared/designsystem (tokens +        →   tokens.css + Tailwind preset
  ui/Theme.kt                          common composables)
  ui/Controls.kt                     androidApp / iosApp / desktopApp          marketing site
  ui/Motion.kt                       shared business logic (SQLDelight)         docs / web app
```

- **AS-IS:** one Android application module. No `commonMain`, no expect/actual, no JS/Wasm target.
- **PROPOSED:** extract `Theme.kt` tokens into a KMP `commonMain` module first (pure data, no Android imports); keep `MavoTheme` as a thin platform wrapper. Roadmap reference: `docs/product/ROADMAP.md:57-63`.
- **Web parity:** publish the same token JSON as CSS variables and a Tailwind preset; web-specific editorial spacing is a layout layer, not a new palette.
- **Versioning:** token package semver; a breaking token rename bumps major and ships a migration table.

---

## 4. Color System

### 4.1 60-30-10, kept honest

The project documents a "Cross-Platform 60:30:10" palette (`docs/design/DESIGN_SYSTEM.md:7-21`, `docs/engineering/DECISIONS.md:47-57`). Treat 60-30-10 as a **loose intent metric**, not a measured ratio: there is no instrumentation, and the real UI is overwhelmingly neutral. The accent is intended for fills, with Lime-700 as the only text accent — though several call sites use Lime-500 as text (see §4.5). No social-media-style palette myths are applied here.

- **60% surfaces:** canvas `#F9F9F6`, card `#FFFFFF`, Elev-2 `#F1F3F5`, Elev-3 `#E9ECEF`.
- **30% structure:** ink `#121212` / charcoal `#1A1D20` / slate `#2B3035` / secondary `#495057` / muted `#6C757D` / utility `#0B0E11`.
- **10% accent:** Lime-400 `#A8F542` (hero), Lime-500 `#8CE025` (flow), Lime-600 `#74C119` (pressed/focus border), Lime-700 `#5C9E10` (accent text on light).

### 4.2 Tier 1 — primitive palette (source-verified)

**Lime** (`Lime`, `ui/Theme.kt:423-434`):

| Primitive | Light | Dark override | Role |
|---|---|---|---|
| `lime.50` | `#F6FFE6` | `#19240D` | hover wash / ultra tint |
| `lime.100` | `#E7FFB8` | `#263B11` | selected tint (light) |
| `lime.200` | `#D3FF85` | — | soft highlight; dark focus border |
| `lime.300` | `#BEFF52` | — | highlight |
| `lime.400` | `#A8F542` | — | hero CTA / create FAB |
| `lime.500` | `#8CE025` | — | flow CTA / Material `primary` |
| `lime.600` | `#74C119` | — | pressed / focus border (light) |
| `lime.700` | `#5C9E10` | `#B5F75E` | accent text / links (light); luminous text (dark) |
| `lime.800` | `#44770B` | — | deep lime text on tints |
| `lime.900` | `#2C5204` | — | deepest lime |

**Ink** (`Ink`, `ui/Theme.kt:436-445`): `jet #121212`, `charcoal #1A1D20`, `slate #2B3035`, `neutralDark #495057`, `muted #6C757D`, `darkAccent #0B0E11`, `borderDark #212529`.

**Neutral ladder** (`AppTheme.MAVO`/`DARK`, `Surface`, `TextColors`):

| Role | Light | Dark | Source |
|---|---|---|---|
| canvas | `#F9F9F6` | `#16181D` | `Theme.kt:61, 80, 492` |
| surface / card | `#FFFFFF` | `#1F2228` | `Theme.kt:62, 81, 494` |
| sunken / Elev-2 | `#F1F3F5` | `#272B33` | `Theme.kt:63, 82, 510` |
| input / Elev-3 | `#F1F3F5` | `#2E343E` | `Theme.kt:496` |
| disabled | `#E9ECEF` | `#2E343E` | `Theme.kt:497` |
| border light | `#DEE2E6` | `#2E343D` | `Theme.kt:507` |
| border strong | `#CED4DA` | `#3B424D` | `Theme.kt:506` |
| text primary | `#1A1D20` | `#D8DBDF` | `Theme.kt:66, 85, 525` |
| text secondary | `#495057` | `#868E99` | `Theme.kt:67, 86, 526` |
| text tertiary (theme) | `#6C757D` | `#5D646E` | `Theme.kt:68, 87` |
| text tertiary (`TextColors`) | `#6C757D` | `#9AA2AC` | `Theme.kt:527` |
| disabled text | `#ADB5BD` | `#9AA2AC` | `Theme.kt:530` |
| label | `#2B3035` | `#B9C0C8` | `Theme.kt:531` |

**Status** (`Semantic`, `ui/Theme.kt:460-485`):

| Status | Light fg / bg | Dark fg / bg |
|---|---|---|
| success / credit | `#198754` / `#D1E7DD` | `#63D69B` / `#0F2B1E` |
| error / debit | `#DC3545` / `#F8D7DA` | `#FF8A94` / `#33161B` |
| warning | `#8A6100` / `#FFF3CD` | `#FFC94D` / `#4D3D12` |
| info | `#0D6EFD` / `#CFE2FF` | `#6EA8FE` / `#152A4A` |

**Badges** (`Badge`, `ui/Theme.kt:554-571`; static, not theme-aware): sale `#146C43` on `#D1E7DD`; purchase/return/overdue `#842029` on `#F8D7DA`; receipt/partial `#664D03` on `#FFF3CD`; payment `#1A1D20` on `#F1F3F5`; paid `#146C43` on `#D1E7DD`.

**KPI / chart extras:** light cash `#1A5C4B`, bank `#22755F` (`AppColors.kpiCash/kpiBank`); dark KPI positive `#F0F1F3`, negative `#E2959B`, warning `#DCC084` (`ui/Theme.kt:603-607`). Dashboard sparkline chart colours in `ui/screens/Home.kt:1486-1497`: Sales `#8CC084`, Receivables `#5FA85F`, Purchase `#E57373`, Cash `#2F9E6E`, Bank `#689F38`, Inventory `#A3B18A`, GST `#9CCC65`. Reports hub waveform violet `#7A68B8` (`Reports.kt:3452`). WhatsApp action `#25D366` (`VoucherForm.kt:5015`). Search overlay dark gradient `#0A0A0E` → `#14141A` (`Overlays.kt:219-224`).

### 4.3 Tier 2 — semantic tokens (PROPOSED names, AS-IS values)

| Proposed token | Current source | Light | Dark |
|---|---|---|---|
| `bg.canvas` | `Surface.background` / `AppColors.screenBg` | `#F9F9F6` | `#16181D` |
| `bg.surface` | `Surface.card` / `AppColors.cardBg` | `#FFFFFF` | `#1F2228` |
| `bg.surface.sunken` | `Surface.sectionHeaderBg` | `#F1F3F5` | `#272B33` |
| `bg.surface.disabled` | `Surface.inputDisabled` | `#E9ECEF` | `#2E343E` |
| `bg.input` | `Surface.input` | `#F1F3F5` | `#2E343E` |
| `bg.accent.solid` | `Lime.lime500` / `primary` | `#8CE025` | `#8CE025` |
| `bg.accent.hero` | `Lime.lime400` | `#A8F542` | `#A8F542` |
| `bg.accent.soft` | `Lime.lime100` | `#E7FFB8` | `#263B11` |
| `bg.accent.tint` | `Surface.tinted` | `#F4F8F0` | `#161D13` |
| `bg.accent.tint.strong` | `Surface.tintedStrong` | `#EBF3E3` | `#1E2918` |
| `bg.utility` | `ThemeColors.utilityBg` | `#0B0E11` | `#D8DBDF` |
| `bg.nav` | `Ink.borderDark` | `#212529` | `#212529` |
| `bg.overlay.scrim` | Material `scrim` | `#121212` | `#0B0D0F` |
| `fg.primary` | `TextColors.primary` | `#1A1D20` | `#D8DBDF` |
| `fg.secondary` | `TextColors.secondary` | `#495057` | `#868E99` |
| `fg.tertiary` | ambiguous (see §4.6) | `#6C757D` | `#5D646E` or `#9AA2AC` |
| `fg.disabled` | `TextColors.disabled` | `#ADB5BD` | `#9AA2AC` |
| `fg.on-accent` | `TextColors.onPrimary` | `#121212` | `#0E1012` |
| `fg.on-dark` | `TextColors.onDark` | `#F9F9F6` | `#E3E6EA` |
| `fg.label` | `TextColors.label` | `#2B3035` | `#B9C0C8` |
| `fg.accent-text` | `AppColors.primaryText` | `#5C9E10` | `#B5F75E` |
| `border.subtle` | `Surface.borderLight` | `#DEE2E6` | `#2E343D` |
| `border.strong` | `Surface.border` | `#CED4DA` | `#3B424D` |
| `border.focus` | `Surface.inputBorderFocus` | `#74C119` | `#D3FF85` |
| `status.success.fg/bg` | `Semantic.success/Bg` | `#198754` / `#D1E7DD` | `#63D69B` / `#0F2B1E` |
| `status.warning.fg/bg` | `Semantic.warning/Bg` | `#8A6100` / `#FFF3CD` | `#FFC94D` / `#4D3D12` |
| `status.danger.fg/bg` | `Semantic.error/Bg` | `#DC3545` / `#F8D7DA` | `#FF8A94` / `#33161B` |
| `status.info.fg/bg` | `Semantic.info/Bg` | `#0D6EFD` / `#CFE2FF` | `#6EA8FE` / `#152A4A` |
| `status.debit` / `credit` | aliases of error/success | — | — |
| `chart.income/expense/pending/neutral` | `Semantic.chart*` | success/error/warning/`#495057` | success/error/warning/`#9AA2AC` |

### 4.4 Tier 3 — component tokens

| Token | Value | Source |
|---|---:|---|
| `topBar.height` | 56dp | `DimensionTokens.barHeight` |
| `navRail.columnWidth` | 124dp | `MainActivity.kt:664` |
| `navRail.width` | 88dp | rail container (`Navigation.kt:276-289`) |
| `navBar.itemHeight` / `large` | 52dp / 64dp | `Navigation.kt:133` |
| `navBar.icon` / `large` | 20dp / 30dp | `Navigation.kt:134` |
| `navBar.label` / `large` | 11sp / 14sp | `Navigation.kt:135` |
| `navBar.insetH` / `insetBottom` | 24dp / 6dp | `Navigation.kt:146-147` (shell uses 16dp instead, `MainActivity.kt:605-607`) |
| `button.height.sm/md/lg/hero` | 40 / 48 / 56 / 60dp | `DimensionTokens` |
| `input.height` | 56dp | `DimensionTokens.inputHeight` |
| `card.radius` / `card.padding` | 20dp / 20dp (compact 16dp) | `ShapeTokens.cardRadius`, `LayoutTokens.cardPadding` |
| `sheet.radius` / `dialog.radius` | 28dp / 28dp | `ShapeTokens.sheetRadius/dialogRadius` |
| `chip.radius` / `button.radius` | 999dp | `ShapeTokens.pill` |
| `kpiCard.compact` | 165 × 88dp | `Home.kt:1567-1569` |
| `kpiCard.regular` | 340 × 204dp | `Home.kt:1454-1455` |
| `fab.size` | 56dp token; shell 56/76dp | `DimensionTokens.fabSize`, `MainActivity.kt:757` |
| `searchButton.size` | 52dp internal; callers 62/68/84dp | `Overlays.kt:113-115`, `MainActivity.kt:624, 684, 814` |
| `ticket.radius` / cutout / tooth | 16dp / 13dp / 14×10dp | `VoucherPreview.kt:695-698` |
| `divider.handle` | 16dp; 28dp in Settings | `VoucherForm.kt:4641`, `Settings.kt:395` |
| `content.maxWidth.medium/expanded` | 960dp / 1280dp | `Navigation.kt:78-82`, tested in `UiStateAndThemeTests.kt:141-146` |

### 4.5 Contrast audit (WCAG 2.x, computed from the hexes above)

Formula: relative luminance per WCAG 2.x; AA normal text 4.5:1, large text 3:1, non-text UI 3:1.

| Pair | Ratio | Verdict |
|---|---:|---|
| `fg.primary` / canvas (light) | 16.05:1 | Pass |
| `fg.secondary` / canvas (light) | 7.75:1 | Pass |
| `fg.tertiary` `#6C757D` / canvas (light) | 4.45:1 | **Marginal fail** (normal text) |
| Lime-700 / canvas (light) | 3.13:1 | **Fail** normal; pass large only |
| Lime-700 / Elev-2 | 2.97:1 | **Fail** normal |
| Lime-700 / card | 3.31:1 | **Fail** normal |
| Lime-800 `#44770B` / canvas | 5.12:1 | Pass (recommended small-text fix) |
| Lime-800 / Elev-2 | 4.85:1 | Pass |
| Lime-500 / canvas | 1.55:1 | **Never text** (documented rule holds) |
| White / Lime-500 | 1.64:1 | **Fail** — violated in `Billing.kt:501-515` |
| Lime-500 / Lime-100 | 1.51:1 | **Fail** — violated in `Billing.kt:683-703` |
| Jet `#121212` / Lime-500 | 11.42:1 | Pass |
| Jet / Lime-400 | 14.10:1 | Pass |
| Success / success tint | 3.49:1 | **Fail** normal text on tint; badge uses `#146C43` (4.97:1) |
| Error / error tint | 3.39:1 | **Fail** normal text on tint; badge uses `#842029` (7.08:1) |
| Info / info tint | 3.42:1 | **Fail** normal text on tint |
| Warning / warning tint | 5.00:1 | Pass |
| Success / canvas | 4.30:1 | **Marginal fail** |
| Error / canvas | 4.29:1 | **Marginal fail** |
| Info / canvas | 4.27:1 | **Marginal fail** |
| Warning / canvas | 5.25:1 | Pass |
| Nav inactive `#E9ECEF` / nav `#212529` | 13.01:1 | Pass |
| White icon / nav `#212529` | 15.43:1 | Pass |
| `fg.primary` / canvas (dark) | 12.78:1 | Pass |
| `fg.secondary` / canvas (dark) | 5.36:1 | Pass |
| `fg.tertiary` `#5D646E` / canvas (dark) | 2.97:1 | **Fail** |
| `TextColors.tertiary` `#9AA2AC` / canvas (dark) | 6.88:1 | Pass (recommended fix) |
| `#9AA2AC` / card (dark) | 6.18:1 | Pass |
| Nav inactive `#B9C0C8` / nav | 8.40:1 | Pass |
| Dark success / tint | 8.39:1 | Pass |
| Dark error / tint | 7.33:1 | Pass |
| Dark warning / tint | 6.89:1 | Pass |
| Dark info / tint | 5.95:1 | Pass |
| Disabled `#ADB5BD` / canvas | 1.97:1 | Exempt (disabled), but very faint |

### 4.6 Colour drift findings

- **Three tertiaries:** `AppTheme.DARK.textTertiary #5D646E` (`Theme.kt:87`), `TextColors.tertiary #9AA2AC` (`:527`), `Surface.tableHeaderText #868E99` (`:512`). They disagree on which grey "tertiary" means.
- **Two odd table rows:** `AppColors.tableRowOdd = #F9F9F6` (`:583`) vs `Surface.tableRowOdd = #F1F3F5` (`:514`).
- **Two "border" meanings:** `AppColors.border = Surface.borderLight #DEE2E6` (`:617`) vs `Surface.border #CED4DA` (`:506`).
- **Input and disabled input are identical in dark mode** (`#2E343E`, `:496-497`); disabled state relies on text colour only.
- **Semantic colours are theme-aware in code** (`Theme.kt:463-470`) although `docs/design/DESIGN_SYSTEM.md:72` claims they are "identical in both modes by developer instruction". The code has moved on.
- **Badges are static light tints** in both modes (`Theme.kt:554-571`); they do not invert. `TODO(verify)` dark-mode glare.
- **Dead accessors:** `AppColors.topBarBg`, `bottomBarBg`, `tableHeaderBg` have no call sites (`Theme.kt:581-585`).
- **Legacy brand names** (`peachPaper`, `mangoPunch`, `aubergineInk`) remain in active use in five files (`Theme.kt:449-455` + call sites listed in §3.2).

---

## 5. Typography

### 5.1 Families (AS-IS)

| Role | Family | Source |
|---|---|---|
| Display, headline, title | **Manrope** (`ManropeFontFamily`) | bundled TTFs `res/font/manrope_*.ttf` (regular/medium/semibold/bold/extrabold); `ui/Theme.kt:753-759` |
| Body, label, numerics | **Inter** (`InterFontFamily`, `NumericFontFamily`) | bundled TTFs `res/font/inter_*.ttf` (regular/medium/semibold/bold); `ui/Theme.kt:761-768` |

Downloadable Google Fonts were deliberately removed because they silently fell back to the device font (comments at `ui/Theme.kt:748-752`, `docs/design/TYPOGRAPHY.md:13`). The stale `res/values/font_certs.xml` is a leftover from that era.

### 5.2 Material 3 type scale (AS-IS, `ui/Theme.kt:770-882`)

| Role | Size / line | Ratio | Family | Weight | Tracking | `tnum` |
|---|---|---|---|---:|---:|---|
| `displayLarge` | 32 / 40sp | 1.25 | Manrope | ExtraBold | −0.5sp | — |
| `displayMedium` | 28 / 36sp | 1.286 | Manrope | Bold | −0.3sp | — |
| `displaySmall` | 24 / 32sp | 1.333 | Manrope | Bold | 0 | — |
| `headlineLarge` | 24 / 32sp | 1.333 | Manrope | Bold | −0.3sp | — |
| `headlineMedium` | 20 / 28sp | 1.400 | Manrope | SemiBold | 0 | — |
| `headlineSmall` | 18 / 24sp | 1.333 | Manrope | SemiBold | 0 | — |
| `titleLarge` | 20 / 28sp | 1.400 | Manrope | SemiBold | 0 | — |
| `titleMedium` | 16 / 22sp | 1.375 | Manrope | SemiBold | −0.1sp | — |
| `titleSmall` | 14 / 20sp | 1.429 | Manrope | SemiBold | 0 | — |
| `bodyLarge` | 16 / 24sp | 1.500 | Inter | Normal | 0 | **yes** |
| `bodyMedium` | 14 / 20sp | 1.429 | Inter | Normal | 0 | **yes** |
| `bodySmall` | 12 / 16sp | 1.333 | Inter | Normal | 0 | **yes** |
| `labelLarge` | 16 / 22sp | 1.375 | Inter | SemiBold | 0 | **yes** |
| `labelMedium` | 12 / 16sp | 1.333 | Inter | Medium | 0 | **yes** |
| `labelSmall` | 11 / 16sp | 1.455 | Inter | Medium | 0.2sp | **yes** |

`TextSizeTokens` duplicates the scale with two mismatches: `titleLarge = 18sp` (vs 20sp above) and `caption = 11sp` (matches `labelSmall`). See `ui/Theme.kt:379-409`.

### 5.3 Call-site reality (AS-IS)

32 distinct literal `.sp` sizes are used outside `Theme.kt` (~717 occurrences):

| Size | Count | Typical use |
|---:|---:|---|
| 11sp | 101 | helper text, table headers, badge text |
| 12sp | 145 | labels, chips, meta |
| 13sp | 111 | dense rows, report rows, dialog copy |
| 14sp | 94 | body, form labels, list titles |
| 15sp | 52 | list titles, dialog titles |
| 16sp | 48 | section titles, inputs |
| 20sp | 34 | section headers |
| 10sp | 29 | HSN/GST micro-labels, errors |

`Reports.kt` alone has 124 literal sizes; `VoucherForm.kt` 77; `VoucherPreview.kt` 65; `Parties.kt` 64; `Home.kt` 59; `Settings.kt` 52. No 13sp, 15sp or 17sp role exists in the M3 scale, which is why the dense table screens bypass it.

### 5.4 Numeric / financial rules

- **AS-IS:** `bodyLarge`, `bodyMedium`, `bodySmall`, `labelLarge`, `labelMedium`, `labelSmall` carry `fontFeatureSettings = "tnum"` (`ui/Theme.kt:840-880`). Explicit `tnum` also appears in `ZbField` (`Controls.kt:837`), `SearchField` (`:891`), `DecimalInputField` (`VoucherPreview.kt:2535`), one ticket amount (`:2234`), and `Products.DecimalField` (`Products.kt:1990`).
- **Gap:** display/headline/title styles have no `tnum`; many amounts are rendered with `fontSize = …sp` and no explicit style, relying on the default text style. There is no repository-wide guarantee that every currency figure is tabular.
- **Formatting (AS-IS):** `Utils.formatIndianCurrency` → `₹` prefix, 3-2-2 grouping, 2 decimals, negative as `-₹` (`data/Formatters.kt:108-143`). `formatQtyCompact` → integer or up to 3 decimals (`:145-147`). Dates `dd/MM/yyyy` (`:149-151`), with several other date renderers in reports/PDF (`R.md:70`).
- **GSTIN / PAN:** uppercase normalisation and validation (`Formatters.kt:202-231`); display is plain text, not letter-spaced (contradicting `docs/design/TYPOGRAPHY.md:44`).
- **PROPOSED:** every amount, quantity, tax %, HSN, invoice number and GSTIN uses a `type.numeric.*` role with `font-variant-numeric: tabular-nums lining-nums` on web and `fontFeatureSettings = "tnum"` in Compose; amounts right-aligned (`TextAlign.End`) with a reserved min-width.

### 5.5 Platform equivalents

| Purpose | Compose | Web (PROPOSED) |
|---|---|---|
| Display | `MaterialTheme.typography.displayLarge` (Manrope ExtraBold) | `font-family: Manrope; font-weight: 800; font-size: 2rem; line-height: 2.5rem; letter-spacing: -0.031rem` |
| Body | `bodyMedium` (Inter 14/20) | `font: 400 0.875rem/1.25rem Inter` |
| Numeric | `bodyMedium` + `tnum` | `font-variant-numeric: tabular-nums lining-nums` |
| Label | `labelLarge` (Inter 16/22 SemiBold) | `font-weight: 600; text-transform: none` |

Rules: never uppercase labels except input-code normalisation (PAN/GSTIN/IFSC/HSN) and compact table headers; no all-caps tracking on body copy (`docs/design/TYPOGRAPHY.md:45`).

### 5.6 Voice & copy (AS-IS + rules)

- **Intent (DOC):** plain shop language ("Sales", "Purchase", "Stock", "Customer", "Supplier", "Save draft", "Review"), no accounting or database jargon (`docs/product/PRODUCT.md:53`, `docs/design/UX_LAWS.md:11`).
- **AS-IS drift:** most app copy is sentence case, but the POS and some badges shout: `"NET PAYABLE TOTAL"`, `"GENERATE BILL"`, `"Incl. GST Taxes"` (`Billing.kt:685-692, 801`), `"DRAFT"` (`Vouchers.kt:1172`). Currency and GSTIN labels mix `₹`, `Rs`, and bare numbers.
- **PROPOSED:** sentence case everywhere except compact table headers and input-code normalisation; `₹` only (no `Rs`); one label per concept (`To Collect` / `To Pay` in Parties, `Receivables` / `Payables` in KPI cards — pick one pair).

---

## 6. Spacing, Radii, Borders, Elevation & Motion

### 6.1 Spacing (AS-IS)

`LayoutTokens` (`ui/Theme.kt:265-288`) is a 4dp grid: `hairline 1`, `micro 4`, `small 8`, `medium 12`, `large 16`, `xl 24`, `xxl 32`, `xxxl 48`, `minTouchTarget 48`, `screenPadding 20`, `cardPadding 20`, `cardCompactPadding 16`, `cardGap 16`, `sectionGap 24`, `paneGap 16`, `compactPaneGap 12`, `dialogPadding 24`, `itemGap 8`, `iconGap 8`, `rowGap 8`.

Reality: 2,097 literal dp values outside the token file. The dominant rhythm is still 4/8-based (16, 12, 8, 20, 24), but 2dp-step optical values (6, 10, 14, 18, 22, 26, 28, 30) are common in rows, chips and avatars. Screen insets vary by screen: phone 16dp (Home `Home.kt:331-332`), 20dp (Settings `Settings.kt:1074`, wizard `Controls.kt:1848`), tablet 24/32dp (Home portrait 32 / landscape 24 + end 40), 28dp (voucher picker tablet `VoucherForm.kt:1737`).

**PROPOSED:** keep the 4dp base. Name a 2dp half-step `space.0-5` only if optical corrections are needed; otherwise snap rows to 4dp. Component tokens own the exceptions (`listRow.paddingV = 14dp`), not screens.

### 6.2 Radii (AS-IS)

`ShapeTokens` (`ui/Theme.kt:296-324`): `xs 4`, `small 8`, `medium 12`, `inputRadius 16`, `large/cardRadius 20`, `xl 24`, `xxl/sheet/dialog/bar 28`, `pill/button/chip/badge/nav 999`.

Call-site counts: 16dp (62), 12dp (45), 8dp (29), 20dp (15), 999dp (9), 4dp (7), 28dp (6), 24dp (4), 6dp (4), others 1-2. Named token calls: `ShapeTokens.card` 24, `pillShape` 18, `input` 15, `button` 2, `chip` 1, `badge` 2, `sheet`/`dialog` 0.

**Finding:** 16dp is the de-facto card radius for dense surfaces, but `ShapeTokens.cardRadius` is 20dp. 16dp is also `inputRadius`, so the same number means "input" and "small card" depending on call site.

### 6.3 Borders & elevation (AS-IS)

- `borderThin 1dp`, `borderThick 2dp` (`DimensionTokens`). Cards: 1dp border + 1dp shadow at 10% alpha (`ElevationTokens.card = 1`, `spotShadowAlpha = 0.10`, `ZbCard` `Controls.kt:927-943`).
- Elevation ladder: `none 0`, `card 1`, `raised 3`, `modal 6` (`ui/Theme.kt:368-374`). Navigation pill uses 3dp shadow at 8-10% (`Navigation.kt:155-160`). Billing uses `ElevatedCard` at 2dp (`Billing.kt:218, 673`) — off-system.
- Material container roles map to the surface ladder; `surfaceTint` is pinned to the surface so elevation never tints lime (`Theme.kt:198`; `docs/design/DESIGN_SYSTEM.md:125`).
- Dark mode separates by elevation (`#16181D` → `#1F2228` → `#272B33`), not shadows.

**PROPOSED rule:** dense financial views use border + tonal separation; shadow only on floating layers (nav pill, FAB, sheets, dialogs). Cap app shadows at `elevation.card`/`raised`; reserve `modal` for overlays.

### 6.4 Motion (AS-IS, `ui/Motion.kt`)

| Token / behaviour | Value | Source |
|---|---|---|
| Button press scale | 0.97 | `Motion.kt:61` |
| Card press expand | 1.03 | `:267-283` |
| M3 spring press | 0.96 | `:322-338` |
| Press spring | damping 0.8, stiffness 320; reduced 0.92 / 420 | `:132-136` |
| Nav spring | 0.82 / 300; reduced 0.94 / 360 | `:138-142` |
| Offset spring | 0.84 / 360; reduced 0.92 / 400 | `:144-148` |
| Fade | 120ms FastOutSlowIn | `:150-155` |
| Screen enter | full-width slide + scale 0.985→1 + 150ms fade | `:167-203` |
| Screen exit | 1/3-width slide + scale 0.99 + 150ms fade | `:205-237` |
| Dialog enter/exit | 1/6 slide + scale 0.96 + fade from 0.3; exit 1/8 + 0.985 | `:378-404` |
| FAB entrance | scale 0.82, rotation −12°, alpha fade | `:406-430` |
| Scroll-edge fade | 180ms | `Controls.kt:505-511` |
| Shimmer | 1100ms loop | `Controls.kt:1203-1212` |
| Nav indicator | spring NoBouncy / Low stiffness; icon scale 1.08; colour 200ms | `Navigation.kt:169-213` |
| Dark-mode reveal | 500ms circular (or 34×16ms ≈ 544ms, flip at 55%) | `MainActivity.kt:259-285` |
| Splash crossfade | 240ms | `MainActivity.kt:486` |

**Reduced motion (AS-IS):** reduced when system animator scale = 0, screen width ≤360dp or height ≤640dp, or density <2.1 (`Motion.kt:95-103`); durations shrink to 60% with a 90ms floor (`:123-130`); the in-app "Animations" toggle switches immersive motion to basic crossfades (`MotionSettings.immersive`). There are **no haptics** anywhere in the app (grep for `HapticFeedback` returns nothing).

**PROPOSED motion tokens:** `motion.duration.instant 0`, `fast 120`, `base 150`, `medium 180`, `slow 220`, `reveal 500`; `motion.spring.press`, `.nav`, `.offset`; `motion.scale.press 0.97`, `.card 1.03`, `.fab 0.82`; `motion.rotate.fab −12°`. Web: `cubic-bezier(0.4, 0, 0.2, 1)` approximates `FastOutSlowInEasing`; `@media (prefers-reduced-motion: reduce)` mirrors the reduced-motion branch.

---

## 7. Component Inventory

> Status: **Canonical** = intended shared component; **Variant** = same job, different implementation; **Duplicate** = same name/role defined twice; **Off-system** = bypasses tokens.

### 7.1 Shell & navigation

| Component | Implementation | Confirmed specs | Status |
|---|---|---|---|
| Bottom navigation pill | `Navigation.kt:123-254` `AdaptiveNavigationBar` | Dark `#212529` pill, `CircleShape`, white translating indicator, selected icon/label jet, unselected `#E9ECEF` light / `#B9C0C8` dark. Item 52dp phone / 64dp tablet (`large`), icon 20/30dp, label 11/14sp. Shadow 3dp at 8-10%. | Canonical |
| Navigation rail | `Navigation.kt:256-371` `AdaptiveNavigationRail` | Floating vertical dark pill; 88dp wide; items 88dp tall (54 compact), 72dp wide (58 compact); indicator 60×88 circle (54×54, r16 compact); container r999 (r24 compact); padding 8/24 (6/10 compact). | Canonical |
| Shell layout | `MainActivity.kt:449-992` | Device-class gate `smallestScreenWidthDp >= 600` (`:321-323`); bottom bar for phone portrait + tablet portrait; rail for tablet landscape; compact right rail for phone landscape (`:794-819`) with display-cutout insets (`:571-590`). Rail column 124dp (`:664`). | Canonical |
| Search button | `Overlays.kt:104-133` `FloatingSearchButton` | Dark pill/circle, white icon, 52dp internal size; callers pass 62dp (phone landscape), 68dp (phone bottom), 84dp (tablet rail). | Variant / size override via modifier |
| Universal search overlay | `Overlays.kt:141-390` | Full-screen scrim (light canvas 88-94% or dark `#0A0A0E`→`#14141A`), close 48dp (64 tablet), bottom-anchored 56dp pill field, `imePadding`, auto-focus, results card max 420dp. | Canonical |
| Selection top bar | `Controls.kt:1515-1573` `UniversalSelectionTopAppBar` | `TopAppBar` with count, close, select-all, export, edit (single), delete. | Canonical |
| Selection controller | `Controls.kt:1431-1511` `UniversalSelectionController` | Multi-select state, select-all, snapshot; tested in `UiStateAndThemeTests.kt:171-201`. | Canonical |

### 7.2 Bars & headers

| Component | Where | Notes | Status |
|---|---|---|---|
| `TopAppBar` | 12 call sites in `BankAndCash.kt`, `Billing.kt`, `BusinessProfile.kt`, `InvoiceViewer.kt`, `Reports.kt` (3), `VoucherForm.kt` (3), `Controls.kt` | Material defaults; colours vary between `cardBg` and transparent; titles 18-24sp. | Variant |
| Hand-rolled header row | `Home.kt`, `Parties.kt`, `Vouchers.kt`, `Products.kt`, `Settings.kt`, `ExpensesAndLedgers.kt` | `CircleIconButton` 48dp + title 20-28sp + spacer; inconsistent horizontal padding (16/20/24dp). | Variant |
| Sticky save bar | `VoucherPreview.kt:1668-1729` | Card surface, nav-bar padding, 20dp H / 16dp V, primary 2:1 + secondary 1:1 for sale; 56dp buttons. | Canonical |
| Products bottom search bar | `Products.kt:769-779` | `SearchField` pinned to `WindowInsets.ime.union(WindowInsets.navigationBars)`. | Canonical |
| Contextual bulk bar | `UniversalSelectionTopAppBar`; `Vouchers.kt:830-851` selection toggle row; `Products.kt` select-all row | Two different patterns for the same job. | Variant |

### 7.3 Cards & surfaces

| Component | Implementation | Specs | Status |
|---|---|---|---|
| `ZbCard` | `Controls.kt:921-944` | 20dp radius, 1dp border, 1dp shadow @10%, 20dp padding, optional press. | Canonical |
| KPI card | `Home.kt:1437-1600` `CompactKpiCard` | Phone 165×88dp, 20dp radius, 1dp border, 0 elevation, 16dp padding, 16sp amount. Tablet 340×204dp, 24/20dp padding, 40sp amount, area chart. | Canonical (two layouts) |
| Summary card | `Parties.kt:863-916` `PartyCollectPaySummaryRow` | 20dp radius, 1dp border, 16dp padding, label + amount. | Canonical |
| Report menu card | `Reports.kt:2681-2775` | 12dp radius, min 110dp, 12dp padding, selected lime border + 8% fill. | Variant |
| Report insight card | `Reports.kt:3314-3433` `MinimalReportCard` | Phone 20dp card, 16dp padding; tablet 20dp radius, 20dp padding, 26sp figure, violet waveform. | Variant |
| Ticket preview | `VoucherPreview.kt:628-...` `VoucherTicketPreview` | Custom `TicketShape` (16dp corners, 13dp side cutouts, 14×10dp teeth), 12/8dp outer, 16/22dp inner, 8dp header pill, 16sp title, 18sp party. | Canonical |
| Billing cards | `Billing.kt:215-219, 401-404, 529-532, 668-674` | `ElevatedCard`/`OutlinedCard`, 12/16dp radii, 1-2dp elevation. | Off-system |

### 7.4 Lists, tables & registers

| Component | Where | Specs | Status |
|---|---|---|---|
| Voucher list row | `Vouchers.kt:1114-1202` | 16/14dp padding phone, 24/22dp tablet; avatar 36/48dp; title 15/20sp; meta 12/14sp; amount 15/20sp bold; draft dashed badge 10sp. | Canonical |
| Party list row | `Parties.kt:1050-1120` | 16/12dp phone, 20/16 tablet; avatar 40/52dp; title 15/18sp; meta 12/14sp; balance 14/16sp with Dr/Cr. | Canonical |
| Product row | `Products.kt:1067-...` | Card 16dp radius, 16/14dp padding, title 15/18sp, status dot 8dp + text. | Variant |
| Recent transactions table | `Home.kt:1097-1200` | Header `#F1F3F5` 13sp bold; rows 16/10dp phone, 28/18 tablet; amount 15/20sp bold; max height 380/480dp; 5dp in-card scrollbar. | Canonical |
| Ledger rows | `ExpensesAndLedgers.kt:1433-1501` | 16dp radius rows, alternating background, 16/12dp padding, name 13sp, balance 12sp. | Variant |
| Report rows | `Reports.kt:2502-2516` `ReportRow` | 11sp label + amount in `NumericFontFamily`, divider. | Canonical for reports |
| Bank register | `BankAndCash.kt:82-...` | Summary cards 12dp radius, 14/18dp padding, amounts 18/22sp; tabbed cash/bank. | Variant |
| Party ledger statement | `Parties.kt` detail | DOC: pinned Date/Debit/Credit/Balance header with vertical dividers, 13sp phone / 16sp tablet, opening balance last (`docs/design/SCREENS.md:42`); sizes `TODO(verify)` in code. | Canonical |

### 7.5 Forms & inputs

| Component | Where | Specs | Status |
|---|---|---|---|
| `ZbField` | `Controls.kt:758-848` | Label above (14sp SemiBold, `fg.label`), 8dp gap, 56dp min input, 16dp radius, Inter 16sp with `tnum`, focus border Lime-600 light / Lime-200 dark, cursor Lime-700, IME-aware focus clearing. | Canonical |
| `SearchField` | `Controls.kt:851-918` | Pill, card container, 24dp leading icon, focus border, optional read-only click wrapper. | Canonical |
| Direct `OutlinedTextField` | 63 occurrences (61 outside the two wrappers) | Mixed custom colour sets, shapes and sizes. | Drift |
| `RetailTextField` | `Controls.kt:1757-1785` | Thin delegate to `ZbField`. | Alias |
| `DecimalInputField` | `VoucherPreview.kt:2466-...` | Amount input with prefix/suffix. | Canonical |
| `DecimalField` | `Products.kt:1959-...` | Same job, different name/size. | Duplicate concept |
| GST rate picker | `VoucherPreview.kt:2326-2380` | Exposed dropdown, fixed options 0/5/12/18/28. | Canonical |
| Date field | `VoucherForm.kt:341-413` | Shorthand date parsing, platform date picker (`Theme.Mavo.DatePicker` accent `#74C119`). | Canonical |
| GSTIN feedback | `Controls.kt:1899-2015` | Valid/invalid badge 11sp, extraction hints, state code. | Canonical |
| PIN / IFSC autofill | `Controls.kt:1618-1754` | Debounced lookup, state dropdown, manual override. | Canonical |

### 7.6 Chips, tabs & segmented controls

| Component | Where | Notes | Status |
|---|---|---|---|
| `FilterChip` direct | Billing, Products, Vouchers, Reports, etc. | Selected = lime fill in Billing, dark fill in shared chips. | Variant |
| `ChoiceChipRow` | `Controls.kt:969-994` | Equal-weight chips. | Duplicate role |
| `ChipRow` | `Controls.kt:1039-1068` | Lazy horizontally scrolling chips with fade edges. | Duplicate role |
| `OptionChipFlow` | `Controls.kt:1001-1036` | Wrapping pill chips, 10dp gaps, 14/10dp padding, 14sp. | Variant |
| `SegmentedTabs` | `Controls.kt:1071-1117` | Pill track `#F1F3F5`, 2dp inset, dark selected segment (`chipSelectedBg`), 1dp border. | Canonical |
| `AssistChip` | Billing GST rate, etc. | Material defaults. | Variant |

**Rule conflict:** `docs/design/DESIGN_SYSTEM.md:45` says segmented tabs use a white selected segment, while `Controls.kt:1081-1105` uses a dark selected segment. Code wins.

### 7.7 Sheets, dialogs & overlays

| Component | Where | Notes | Status |
|---|---|---|---|
| Item entry sheet | `VoucherPreview.kt:1791-2442` | `ModalBottomSheet`, 800dp max tablet, 16dp side padding, 12/18dp gaps, live net total card (16dp radius), pinned Add button (bottom 32dp / 12dp with IME). | Canonical |
| Delete confirm sheet | `Controls.kt:2019-2112` | Scrollable, 56dp error disc, 22sp title, stats card, Cancel + Delete (dark slate + red text `#39404A`). | Canonical |
| `AlertDialog` | 36 call sites | Material defaults with per-call container/text colours; no shared wrapper. | Drift |
| `PaneDialog` | `Overlays.kt:1358-...` | Tablet right-pane dialog. | Canonical (adaptive) |
| `DropdownMenu` | 9 call sites | Mixed shapes and backgrounds. | Variant |
| `AboutPanePopup` | `Settings.kt:1602-1644` | Custom scrim + 28dp card + 24dp padding; duplicates dialog behaviour. | Duplicate |
| Changelog / FY / delete-all dialogs | `MainActivity.kt`, `Overlays.kt`, `Settings.kt` | Mixed `AlertDialog` + `AnimatedVisibility` + custom. | Variant |

### 7.8 States & feedback

| State | Implementation | Notes |
|---|---|---|
| Load state model | `UiLoadState` sealed interface: `Loading`, `Content`, `Empty`, `Error(cause, cachedValue, hasCachedValue)` (`AppState.kt:1297-1306`) | Solid model. |
| Read-state notice | `Controls.kt:1373-1429` `UiLoadStateNotice` | Loading spinner, cached-error warning, uncached error, Retry. |
| Skeletons | `Controls.kt:1175-1358` (`LoadingPlaceholder`, `LoadingCard`, `LoadingText`, `LoadingAvatar`, `LoadingTile`, `LoadingListItem`) | 1100ms shimmer. |
| Empty state | `Controls.kt:1119-1173` `EmptyState` | 64dp Elev-2 disc, 24dp icon (ink), title 18sp, body 14sp, optional text action Lime-700. |
| Search empty | `Vouchers.kt:852-...` `VoucherEmptySearchCard` | Local variant. |
| Dashboard read error | `Home.kt:1205-...` `DashboardReadStateCard` | Local variant. |
| Inline errors | Many `Text(color = AppColors.error, fontSize = 10-12sp)` | No shared error field style. |
| Success banner | `Overlays.kt:1212-1246` | 56dp green tint row. |
| Hold-to-delete | `Overlays.kt:1248-...` | 4s hold, animated fill, countdown. |
| Selection indicator | `Controls.kt:1575-1610` | 24dp circle, 2dp border, lime fill, **jet check** (fixed from the white-on-lime finding in `R.md:21`). |

### 7.9 Duplicates and competing implementations

| Role | Implementations |
|---|---|
| Collapsible section | `Parties.kt:1123` and `Products.kt:1873` both define `CollapsibleSectionCard`. |
| Choice row | `Onboarding.kt:585` and `BusinessProfile.kt:117` both define `ChoiceRow`. |
| Setup card | `Onboarding.kt:612` and `BusinessProfile.kt:157` both define `SetupCard`. |
| Chip row | `ChoiceChipRow` vs `ChipRow` (`Controls.kt:969, 1039`). |
| Press feedback | `pressScale` vs `m3SpringPress` vs `cardExpandPress` (`Motion.kt:267-338`). |
| Loading placeholder | `LoadingText` vs `LoadingRoundedPlaceholder` (`Controls.kt:1230-1289`). |
| Wizard progress | `StepProgress` (0-based `index < step`) vs `LabeledStepProgress` (1-based `currentStepIndex <= step`) (`Controls.kt:173-274`). |
| Dialog | `AlertDialog` ×36, `ModalBottomSheet` ×7, `PaneDialog`, `AboutPanePopup`, search overlay. |
| Create FAB | `Controls.kt:146-171` `HeaderCreateButton` vs the inline shell FAB `MainActivity.kt:755-784`. |
| Text input | `ZbField` vs 63 direct `OutlinedTextField`. |

---

## 8. Layout & Ergonomics

### 8.1 Breakpoints & adaptation (AS-IS)

- **Window width classes** from Material 3 `calculateWindowSizeClass` (`MainActivity.kt:202`). `usesNavigationRail()` = not Compact (`Navigation.kt:72-73`); `usesTwoPaneLayout()` = Expanded only (`:75-76`); dashboard max widths 960dp (Medium) / 1280dp (Expanded) (`:78-82`, tested in `UiStateAndThemeTests.kt:141-146`).
- **Device-class gate:** `LocalUseTabletScreens` = smallest width ≥600dp **and** window not Compact (`MainActivity.kt:321-323`; `docs/engineering/DECISIONS.md:95-99`). A phone in landscape stays on phone screens even at Expanded width.
- **Compact:** single column, floating bottom nav pill + separate search circle, bottom-right FAB, 16dp page padding.
- **Medium/Expanded on tablet:** 88dp rail inside a 124dp column, 24-32dp content margins, width caps, two-pane splits at Expanded (master 46% clamped 340-560dp, draggable 300-620dp; VoucherForm 60/40 clamped 40-80%).
- **Phone landscape:** compact right-edge rail (80dp column), no bottom bar, display-cutout side padding, header-line create FAB.
- **Desktop:** `isDesktop` parameters exist across screens, but `MainActivity.kt:1019` passes `false` for the dashboard and most screens default to false. `R.md:70` lists desktop branches as unreachable. `TODO(verify)` before claiming desktop support.

### 8.2 Thumb-reach rules (observed)

- Primary actions are bottom-anchored: nav pill (bottom 6dp), FAB (bottom 28-36dp), sticky save bars, bottom search on Products.
- Back buttons sit top-left (standard Android), not thumb-reachable; destructive actions appear in top selection bars and detail screens. Recommendation (PROPOSED): keep destructive confirmation in the bottom sheet/dialog, not the top-right corner.
- Minimum interactive target token is 48dp (`DimensionTokens.minTouchTarget`). Nav items 52-88dp, buttons 56dp, rows ≥48dp. Explicit 28dp icon buttons exist in `Billing.kt:575-606` and `VoucherForm.kt:2725`; Material's `minimumInteractiveComponentSize` may still expand their touch area — `TODO(verify)` on device.

### 8.3 Tablet & desktop (AS-IS)

- Tablet portrait: bottom pill bar + search button, tablet screens, 32dp dashboard margins.
- Tablet landscape: left rail, two-pane lists (Vouchers, Parties, Settings), 60/40 voucher form with live Review pane, draggable dividers persisted in `tablet_prefs`.
- `ResponsivePaneLayout` (`Billing.kt:850-896`) splits product/cart only at Expanded, 50/50 with 16dp gap; stacked vertically otherwise.
- Divider widths persist across navigation/rotation/restart (`Navigation.kt:84-117`).

### 8.4 Web landing alignment (PROPOSED)

No web code exists. When the companion site starts:
- Reuse `bg.canvas`, `fg.primary`, `accent.solid`, `radius.card`, the Manrope/Inter pairing and the logo variants.
- Use the same 4/8px rhythm for product screenshots and UI cards, but looser editorial spacing for marketing sections (the “editorial layer” may differ; the palette and type may not).
- Keep product screenshots honest: no invented UI, no lime text on white, no recoloured screens.
- Provide `prefers-reduced-motion` and 200% text zoom from day one.

---

## 9. Accessibility & India/GST Formatting

### 9.1 Touch & target sizes

- Token floor: 48dp (`DimensionTokens.minTouchTarget`, `LayoutTokens.minTouchTarget`; `docs/design/UX_LAWS.md:24`).
- Passing: nav items 52-88dp, primary/secondary buttons 56dp, inputs 56dp, list rows ≥48dp, FAB 56/76dp.
- To verify: 28dp icon buttons in Billing quantity steppers and voucher delete; 24dp selection indicator (row itself is clickable); 32dp "Create new" button in the item sheet (`VoucherPreview.kt:1990`); chip heights (10dp vertical padding + 14sp text, `Controls.kt:1024`) rely on Material's minimum touch target.
- No haptic feedback anywhere; motion is visual only.

### 9.2 Contrast

See §4.5. Summary: primary/secondary text and navigation pass in both modes; tertiary dark, Lime-700 small text, white-on-lime, lime-on-lime, and semantic foregrounds on their own tints need work. Status is never conveyed by colour alone in the audited components (badges carry text; KPI negatives carry a `(−)` marker, `Home.kt:263-270`; stock status carries a label).

### 9.3 Text scaling, semantics, RTL

- All type is in `sp`; no font-scale lock is configured. `android:configChanges` includes `fontScale` (`AndroidManifest.xml:23`), so the activity handles the change itself. Fixed-height surfaces (88dp KPI cards, 52dp nav items, 56dp buttons) are a clipping risk at 200%: `TODO(verify)`.
- Many decorative icons use `contentDescription = null` (correct for decoration). Icon-only actions generally pass a description; audit for the exceptions before claiming full coverage.
- Manifest declares `android:supportsRtl="true"` (`:19`), but there is no RTL resource or test. `TODO(verify)`.
- Only English resources are packaged (`resourceConfigurations += listOf("en")`, `app/build.gradle.kts:32`); all UI copy is Kotlin literals.

### 9.4 India / GST formatting (AS-IS)

- **INR:** `₹` prefix, Indian 3-2-2 grouping, two decimals, negative `-₹` (`data/Formatters.kt:108-143`). Examples: `₹1,00,000.00`, `-₹500.00`.
- **Quantities:** integer or up to 3 decimals (`:145-147`).
- **GSTIN:** 15 chars, state code + PAN + entity + Z + checksum; regex + checksum validation (`:202-231`), uppercase normalisation (Turkish-locale risk in some call sites, `R.md:26`).
- **PAN / IFSC / PIN / phone / email:** regex validators (`:204-245`).
- **State codes:** 01-38 incl. legacy "Andhra Pradesh (old) 28" and Telangana 36 (`:21-60`); aliases for Orissa/Pondicherry/J&K etc. (`:67-84`).
- **Financial year:** April-March, code `YYYY-YY`, start/end millis, next/previous, display “2026 to 2027” (`FinancialYearUtils`, `:249-313`).
- **Tax split:** intra-state CGST + SGST (half each), inter-state IGST; line item sheet writes `cgstAmount`/`sgstAmount`/`igstAmount` (`VoucherPreview.kt:2405-2422`); round-off only for non-financial vouchers (`VoucherForm.kt:863-874`).
- **Alignment:** report amounts are right-aligned in financial tables per `docs/design/TYPOGRAPHY.md:43`, and the PDF uses a nowrap `.num` class (9.4px) for amounts (`InvoicePdf.kt:700`). Many in-app rows use `SpaceBetween` rather than a fixed numeric column; `TODO(verify)` on mixed-digit-length ledgers.
- **Overflow:** list rows use `maxLines` + ellipsis; PDF table cells use `overflow-wrap:anywhere` / `word-break:break-word` (`InvoicePdf.kt:698`). Long party names and GSTINs should be tested with the `break-ui` skill.

---

## 10. Web Companion Alignment

No web companion exists in this repository (AS-IS). `docs/product/PRODUCT.md:14` and `ROADMAP.md:57-63` describe cross-platform ambitions. The following is PROPOSED:

- **Shared:** semantic tokens, logo, Manrope/Inter, 4/8px rhythm, tabular numerals, GSTIN/number formatting rules, validation copy.
- **Different:** marketing spacing can be editorial (larger section gaps, wider line lengths), while product screenshots and embedded app views keep the app's density.
- **Do not:** introduce a second accent hue, gradient text, neon glows, or social-media-style 60-30-10 myths. Keep the single lime accent and ink structure.
- **Implementation:** `tokens.css` generated from the same token source; Tailwind preset; a `DESIGN.md` section per surface; visual regression on both.

---

## 11. Governance & Token Sync

### 11.1 AS-IS

- **Single runtime source:** `ui/Theme.kt`; no export, no style dictionary, no CSS, no design-tool file.
- **Docs:** six overlapping design documents (`DESIGN_SYSTEM.md`, `TYPOGRAPHY.md`, `COMPONENTS.md`, `SCREENS.md`, `design.md`, `UX_LAWS.md`) maintained by hand. They already contradict code (Appendix B).
- **Process:** `CHANGELOG.md` is the release log; `docs/changes/` holds dated change notes; `graphify-out/` holds a knowledge graph of the repo; `AGENTS.md` at the user level asks agents to run `graphify update .` after code changes.
- **Tests:** unit tests cover theme mode selection and adaptive layout (`UiStateAndThemeTests.kt:203-214, 122-147`), not colours, type, shapes or screenshots. One instrumented E2E test exists (`EndToEndFlowTest.kt`).
- **Review culture:** `R.md`, `PONYTAIL_REVIEW.md` and `docs/changes/*` show deep code review with exact line citations; the design-system issues are known but not yet systematically fixed.

### 11.2 PROPOSED governance

1. **Token source of truth:** `design/tokens.json` (new path) with `$type`/`$value`, light/dark groups, and deprecation metadata. Until it exists, `ui/Theme.kt` remains the source and DESIGN.md documents it.
2. **Codegen:** tokens → `ui/Theme.kt` (or a generated `MavoThemeTokens.kt`) + `web/tokens.css` + Tailwind preset + docs tables. Never hand-edit generated files.
3. **Naming:** platform-agnostic `category.role.variant`; no brand-history names in new tokens.
4. **Enforcement:** a lint/detekt rule banning `Color(0x` outside the theme package and raw `RoundedCornerShape(<literal>)` in `ui/screens`; a contrast unit test for every fg/bg pair; screenshot tests for light/dark/large-font.
5. **Versioning:** token changes are reviewed like API changes; breaking renames need a migration table and a major version.
6. **Multi-platform propagation:** publish the token artifact; Android/KMP/Web consume the same version. A web-only colour is a system change, not a site change.
7. **Docs:** `DESIGN.md` is living; per-domain docs are generated or clearly marked as policy vs. reference. Delete stale duplicates (see Appendix B).
8. **Accessibility gate:** every new component ships with contrast numbers, touch target, 200% font-scale check, and a reduced-motion path.

---

## 12. As-Is Audit & Refactor Queue

- [ ] `Billing.kt:501-515` — white on Lime-500 (1.64:1); use `fg.on-accent`.
- [ ] `Billing.kt:683-703` — Lime-500 on Lime-100 (1.51:1); use ink.
- [ ] `Billing.kt` — rebuild on shared tokens: 12/16dp radii, 2dp elevations, 52dp CTA, 28dp steppers, uppercase labels.
- [ ] `Theme.kt:87, 512, 527` — unify tertiary; dark `#5D646E` fails 2.97:1.
- [ ] `Theme.kt:615` + `primaryText` call sites — restrict Lime-700 to large text; small text → Lime-800 `#44770B`.
- [ ] `Theme.kt:463-470` — semantic fg on own tints 3.39-3.49:1; define a paired-text rule.
- [ ] `Theme.kt:496-497` — input vs disabled identical in dark.
- [ ] `Theme.kt:554-571` — badges static in dark; verify glare and add dark variants if needed.
- [ ] `Theme.kt:581-585` — delete unused `topBarBg`/`bottomBarBg`/`tableHeaderBg`.
- [ ] `Theme.kt:449-455` + five call-site files — deprecate `BrandColors` legacy names.
- [ ] `Theme.kt:419` + global objects — migrate colour reads to `LocalAppTheme`/a single `MavoColors` CompositionLocal.
- [ ] `Navigation.kt:133-147, 169-213, 275-289` — nav sizes/durations → tokens.
- [ ] `Navigation.kt:146-147` vs `MainActivity.kt:605-607` — two horizontal insets (24dp vs 16dp) for the same bar.
- [ ] `Controls.kt:969-1068` — merge `ChoiceChipRow`/`ChipRow`.
- [ ] `Controls.kt:1071-1117` — segmented tab selected segment is dark, not white (fix docs).
- [ ] `Controls.kt:173-274` — unify `StepProgress`/`LabeledStepProgress` indexing.
- [ ] `Controls.kt:1230-1289` — merge loading text/rounded placeholder.
- [ ] `Motion.kt:267-338` — consolidate press modifiers.
- [ ] `Parties.kt:1123` / `Products.kt:1873` — one `CollapsibleSectionCard`.
- [ ] `Onboarding.kt:585, 612` / `BusinessProfile.kt:117, 157` — one `ChoiceRow`, one `SetupCard`.
- [ ] 63 direct `OutlinedTextField` — route generic inputs through `ZbField`.
- [ ] 36 `AlertDialog` — introduce a shared `MavoDialog` wrapper.
- [ ] 187 literal radii — add `radius.compact (12)` and `radius.cardCompact (16)` or use `ShapeTokens`.
- [ ] ~717 literal sp — migrate per file, starting with `Reports.kt`, `VoucherForm.kt`, `VoucherPreview.kt`.
- [ ] ~2,097 literal dp — migrate per file after the radius/type pass.
- [ ] `res/values/colors.xml` — delete purple/teal template colours.
- [ ] `res/values/font_certs.xml` — delete (fonts are bundled).
- [ ] `res/values/themes.xml:19-33` — splash `#FAF8F5` vs canvas `#F9F9F6`.
- [ ] `res/mipmap-anydpi-v26/ic_launcher.xml` — add `<monochrome>`; add legacy mipmaps for API 24-25; add round icon.
- [ ] `res/drawable/ic_mavo_logo.xml` — add mono/reverse variants and web exports.
- [ ] `app/build.gradle.kts:32` + all UI copy — extract strings for future Indian languages and web reuse.
- [ ] Docs: patch/regenerate `DESIGN_SYSTEM.md`, `TYPOGRAPHY.md`, `COMPONENTS.md`, `SCREENS.md`, `design.md`, `DECISIONS.md` D6, `Stock.md`, `CHANGELOG.md` header.
- [ ] Add contrast unit tests + screenshot tests (light/dark/200%).
- [ ] Add haptic feedback decision (currently none) and reduced-motion audit.
- [ ] KMP/web token pipeline when those surfaces begin.

---

## Appendix A — Source Map

| Concern | File | Key symbols |
|---|---|---|
| Colours, type, spacing, shapes, elevation, icons | `app/src/main/java/com/mavo/app/ui/Theme.kt` | `Lime`, `Ink`, `Semantic`, `Surface`, `TextColors`, `ThemeColors`, `Badge`, `AppColors`, `LayoutTokens`, `ShapeTokens`, `DimensionTokens`, `ElevationTokens`, `TextSizeTokens`, `Typography`, `ManropeFontFamily`, `InterFontFamily` |
| Motion | `ui/Motion.kt` | `MotionSettings`, `rememberPremiumMotionPrefs`, `pressScale`, `m3SpringPress`, `cardExpandPress`, `enterTransition`, `exitTransition`, `dialogEnter`, `dialogExit` |
| Shared controls | `ui/Controls.kt` | `CircleIconButton`, `HeaderCreateButton`, `PrimaryButton`, `SecondaryButton`, `ZbField`, `SearchField`, `ZbCard`, `ChoiceChipRow`, `ChipRow`, `SegmentedTabs`, `EmptyState`, `Loading*`, `UniversalSelection*` |
| Navigation | `ui/Navigation.kt` | `AdaptiveNavigationBar`, `AdaptiveNavigationRail`, `usesNavigationRail`, `usesTwoPaneLayout`, `dashboardMaxWidthDp`, `rememberDividerWidth` |
| Overlays | `ui/Overlays.kt` | `FloatingSearchButton`, `UniversalSearchOverlay`, `UniversalSearchResultsContent`, `PaneDialog`, `DeleteAllDataCard` |
| App shell | `MainActivity.kt` | `MainActivity`, `AppContent`, `MavoNavHost`, `Routes`, `topLevelDestinations`, theme reveal |
| Dashboard | `ui/screens/Home.kt` | `DashboardScreenContent`, `CompactKpiCard`, `KpiAmountText`, `DashboardQuickActionsRow` |
| Voucher editor | `ui/screens/VoucherForm.kt` | `NewVoucherScreen`, `VoucherDateField` |
| Voucher preview / line sheet | `ui/screens/VoucherPreview.kt` | `VoucherTicketPreview`, `StickyBottomBar`, `VoucherItemEntrySheet`, `DecimalInputField`, `JournalLinesEditor` |
| POS | `ui/screens/Billing.kt` | `BillingScreen`, `ResponsivePaneLayout`, `withBillingTax` |
| Lists | `ui/screens/Vouchers.kt`, `Parties.kt`, `Products.kt` | `VoucherListRow`, `PartyListRow`, `ProductRow` |
| Reports | `ui/screens/Reports.kt` | `ReportsScreen`, `ReportMenuCard`, `MinimalReportCard`, `ReportRow`, `StockReportScreen` |
| Settings | `ui/screens/Settings.kt` | `SettingsScreenContent`, `SettingsRow`, `AboutPanePopup` |
| Onboarding | `ui/screens/Onboarding.kt` | `SplashScreen`, `FirstRunFlow`, `SetupBasicScreen`, `SetupLocationScreen`, `SetupTaxBankScreen` |
| Profile / logo crop | `ui/screens/BusinessProfile.kt` | `BusinessProfileSettingsSection`, `ImageCropDialog`, `CropShape` |
| Documents | `services/InvoiceTemplates.kt`, `services/InvoicePdf.kt` | HTML/CSS templates, WebView → PDF |
| Formatting | `data/Formatters.kt` | `Utils.formatIndianCurrency`, `isValidGstin`, `FinancialYearUtils` |
| Assets | `res/drawable/ic_mavo_logo.xml`, `res/drawable/ic_launcher_foreground.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`, `res/values/themes.xml`, `res/values/ic_launcher_background.xml`; `.idea/icon.svg` | logo + splash + launcher |
| Fonts | `res/font/manrope_*.ttf`, `res/font/inter_*.ttf` | bundled static TTFs |

## Appendix B — Documentation Drift Ledger

| Doc claim | Code reality | Verdict |
|---|---|---|
| `docs/design/DESIGN_SYSTEM.md:4` source of truth is `ui/theme/` with `DesignTokens.kt`, `AppTheme.kt`, `AppColors.kt`, `Type.kt` | Everything lives in `ui/Theme.kt`; those files do not exist | Stale |
| `DESIGN_SYSTEM.md:20` `AppTheme.fromName(themeName)` returns MAVO | No `fromName`; `AppTheme.forMode(dark)` (`Theme.kt:93`) | Stale |
| `DESIGN_SYSTEM.md:45` segmented tabs use a white selected segment | `Controls.kt:1081-1105` uses a dark selected segment | Contradicted |
| `DESIGN_SYSTEM.md:72` semantic status colours identical in both modes | `Theme.kt:463-470` defines dark variants | Contradicted |
| `DESIGN_SYSTEM.md:9` five theme names resolve to MAVO | No theme-name resolution remains; only light/dark mode | Stale |
| `docs/design/design.md:6` Elev-1 cards `#F8F9FA` | `Surface.card` = `#FFFFFF` (`Theme.kt:494`) | Stale |
| `docs/design/COMPONENTS.md:21` nav = Lime-100 selection pill, Lime-900 labels, Lime-400 New Sale FAB | White indicator, jet labels, no rail FAB | Stale |
| `COMPONENTS.md:55-56` selected chips Lime-100, `ZbCard` `#F8F9FA` | Selected chips dark (`chipSelectedBg`), `ZbCard` `#FFFFFF` | Stale |
| `COMPONENTS.md:59` empty-state icon Lime-700 | `Ink.jet` (`Controls.kt:1144`) | Stale |
| `COMPONENTS.md:114` focused label Lime-700 | `focusedLabelColor = AppColors.textPrimary` (`Theme.kt:245`) | Stale |
| `docs/design/SCREENS.md:5` cards `#F8F9FA`; `:51` KPI 300×176dp | Cards `#FFFFFF`; KPI 340×204dp (`Home.kt:1454-1455`) | Stale |
| `docs/design/TYPOGRAPHY.md:13` Tomorrow/DynaPuff aliases remain | No such symbols in the tree | Stale |
| `TYPOGRAPHY.md:44` GSTIN/PAN displayed letter-spaced | Only uppercased input; no letter-spacing on display | Stale |
| `docs/engineering/DECISIONS.md:50` cards `#F8F9FA` | `#FFFFFF` | Stale |
| `Stock.md:54-60` `ui/theme/` and peach/aubergine/mango palette | Old palette removed 2026-12-13; single `ui/Theme.kt` | Obsolete (March 2025) |
| `CHANGELOG.md:3` last updated 2026-10-05 | Entries dated 2026-12-20 | Stale header |
| `docs/design/COMPONENTS.md:68, 91` references `FirstRunFlow.kt`, `SetupScreen.kt`, `EmailAutomationSection.kt` | `FirstRunFlow` lives in `Onboarding.kt`; `SetupScreen.kt` and `EmailAutomationSection.kt` do not exist | Stale |
| `README.md` says docs in `docs/product`, `docs/engineering`, `docs/changes` | True, but `docs/design` is not listed | Incomplete |

## Appendix C — Contrast Method

Ratios use the WCAG 2.x relative-luminance formula on sRGB hex values: linearise each channel (`c/12.92` if `c ≤ 0.03928`, else `((c+0.055)/1.055)^2.4`), then `L = 0.2126R + 0.7152G + 0.0722B`, and `(Lmax + 0.05) / (Lmin + 0.05)`. All values in §4.5 were computed from the hexes cited in §4.2-4.3. They are design-time estimates; verify on device with the actual display and font rendering. AA thresholds: 4.5:1 normal text, 3:1 large text (≥18pt or ≥14pt bold) and non-text UI.
