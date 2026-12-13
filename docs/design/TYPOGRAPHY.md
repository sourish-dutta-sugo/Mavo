# TYPOGRAPHY.md — Mavo

> Last updated: 2026-12-13
> Source of truth: `app/src/main/java/com/mavo/app/ui/theme/Type.kt` & `DesignTokens.kt`

## Typography System

Mavo enforces a clean two-family typography system designed for financial readability on touch screens, modelled on Samsung One UI's single-family clarity:

- **Display, Screen Titles & Headings (`display*`, `headline*`, `title*`):** `Manrope` (`ManropeFontFamily`) — geometric sans with open apertures, tight tracking at large sizes.
- **Body, Labels, Inputs, Tables & Numerics (`body*`, `label*`, `NumericFontFamily`):** `Inter` (`InterFontFamily`) — neutral text face with tabular figures enabled (`tnum`) so amount columns align.
- **Numeric Font Family (`NumericFontFamily`):** Assigned to `InterFontFamily`.
- **Bundled fonts:** Static latin-subset TTFs live in `res/font/` (`manrope_*`, `inter_*`). Downloadable Google Fonts were removed after device verification showed silent fallback to the device system font (breaking hierarchy on first launch and offline). Legacy aliases `TomorrowFontFamily` (= Manrope) and `DynaPuffFontFamily` (= Inter) remain for existing call sites.
- **Accessible Scaling:** Font scale follows system settings freely without locking or clipping.

---

## Type Scale Specification

| Style | Font Size | Line Height | Font Family | Weight | Letter Spacing | Primary Usage |
|-------|-----------|-------------|-------------|--------|----------------|---------------|
| `displayLarge` | 32 sp | 40 sp | Manrope | ExtraBold | -0.5 sp | Splash brand title, major hero headers |
| `displayMedium` | 28 sp | 36 sp | Manrope | Bold | -0.3 sp | Key total amounts in hero summary cards |
| `displaySmall` | 24 sp | 32 sp | Manrope | Bold | 0 sp | Secondary hero metrics, modal page headers |
| `headlineLarge` | 24 sp | 32 sp | Manrope | Bold | -0.3 sp | Top bar titles on primary screens |
| `headlineMedium` | 20 sp | 28 sp | Manrope | SemiBold | 0 sp | Section headers, modal sheet titles |
| `headlineSmall` | 18 sp | 24 sp | Manrope | SemiBold | 0 sp | Card headers, dialog titles |
| `titleLarge` | 20 sp | 28 sp | Manrope | SemiBold | 0 sp | Screen titles, party/voucher list titles |
| `titleMedium` | 16 sp | 22 sp | Manrope | SemiBold | -0.1 sp | List item row headers, group titles |
| `titleSmall` | 14 sp | 20 sp | Manrope | SemiBold | 0 sp | Sub-headers, badge text |
| `bodyLarge` | 16 sp | 24 sp | Inter | Normal | 0 sp | Primary reading copy, descriptions, input text |
| `bodyMedium` | 14 sp | 20 sp | Inter | Normal | 0 sp | Default input text, table row contents |
| `bodySmall` | 12 sp | 16 sp | Inter | Normal | 0 sp | Helper text, secondary timestamps |
| `labelLarge` | 16 sp | 22 sp | Inter | SemiBold | 0 sp | Primary CTA buttons, action chips |
| `labelMedium` | 12 sp | 16 sp | Inter | Medium | 0 sp | Filter chips, table column headers |
| `labelSmall` | 11 sp | 16 sp | Inter | Medium | 0.2 sp | Micro-labels, tax breakdown sub-rows |

---

## Financial & Form Numeric Formatting Rules

- **Currency figures:** Formatted with Indian numbering format (`₹XX,XXX.XX`).
- **Tabular figures:** Body/label styles carry `fontFeatureSettings = "tnum"`; amounts are right-aligned (`TextAlign.End`) in financial tables (Trial Balance, P&L, Ledger books) so digit columns stay aligned.
- **GSTIN & PAN Code Formatting:** Displayed in uppercase with standard letter spacing to prevent misreading ambiguous characters (`0` vs `O`, `1` vs `I`).
- **No uppercase tracking on labels:** Labels use natural sentence case. Uppercase is restricted to input code normalization (PAN, GSTIN, IFSC, HSN) and compact table headers.
