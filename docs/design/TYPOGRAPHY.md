# TYPOGRAPHY.md — Mavo

> Last updated: 2026-11-04  
> Source of truth: `app/src/main/java/com/mavo/app/ui/theme/Type.kt` & `DesignTokens.kt`

## Typography System

Mavo enforces a clean two-family typography system designed for financial readability on touch screens:
- **Display, Screen Titles & Headings (`display*`, `headline*`, `title*`):** `Tomorrow` (`TomorrowFontFamily`).
- **Body, Labels, Inputs, Tables & Numerics (`body*`, `label*`, `NumericFontFamily`):** `DynaPuff` (`DynaPuffFontFamily`).
- **Numeric Font Family (`NumericFontFamily`):** Assigned to `DynaPuffFontFamily`.
- **Accessible Scaling:** Font scale follows system settings freely without locking or clipping.

---

## Type Scale Specification

| Style | Font Size | Line Height | Font Family | Weight | Letter Spacing | Primary Usage |
|-------|-----------|-------------|-------------|--------|----------------|---------------|
| `displayLarge` | 32 sp | 40 sp | Tomorrow | Bold | -0.5 sp | Splash brand title, major hero headers |
| `displayMedium` | 28 sp | 36 sp | Tomorrow | Bold | -0.3 sp | Key total amounts in hero summary cards |
| `displaySmall` | 24 sp | 32 sp | Tomorrow | Bold | 0 sp | Secondary hero metrics, modal page headers |
| `headlineLarge` | 24 sp | 32 sp | Tomorrow | Bold | -0.3 sp | Top bar titles on primary screens |
| `headlineMedium` | 20 sp | 28 sp | Tomorrow | SemiBold | 0 sp | Section headers, modal sheet titles |
| `headlineSmall` | 18 sp | 24 sp | Tomorrow | SemiBold | 0 sp | Card headers, dialog titles |
| `titleLarge` | 20 sp | 28 sp | Tomorrow | SemiBold | 0 sp | Screen titles, party/voucher list titles |
| `titleMedium` | 16 sp | 22 sp | Tomorrow | SemiBold | 0 sp | List item row headers, group titles |
| `titleSmall` | 14 sp | 20 sp | Tomorrow | SemiBold | 0 sp | Sub-headers, badge text |
| `bodyLarge` | 16 sp | 24 sp | DynaPuff | Normal | 0.5 sp | Primary reading copy, descriptions |
| `bodyMedium` | 14 sp | 20 sp | DynaPuff | Normal | 0.2 sp | Default input text, table row contents |
| `bodySmall` | 12 sp | 16 sp | DynaPuff | Normal | 0 sp | Helper text, secondary timestamps |
| `labelLarge` | 14 sp | 20 sp | DynaPuff | SemiBold | 0 sp | Primary CTA buttons, action chips |
| `labelMedium` | 12 sp | 16 sp | DynaPuff | Medium | 0 sp | Filter chips, table column headers |
| `labelSmall` | 11 sp | 16 sp | DynaPuff | Medium | 0.5 sp | Micro-labels, tax breakdown sub-rows |

---

## Financial & Form Numeric Formatting Rules

- **Currency figures:** Formatted with Indian numbering format (`₹XX,XXX.XX`).
- **GSTIN & PAN Code Formatting:** Displayed in uppercase with standard letter spacing to prevent misreading ambiguous characters (`0` vs `O`, `1` vs `I`).
- **Tabular figures:** Right-aligned (`TextAlign.End`) in financial tables (Trial Balance, P&L, Ledger books).
- **No uppercase tracking on labels:** Labels use natural sentence case. Uppercase is restricted to input code normalization (PAN, GSTIN, IFSC, HSN).
