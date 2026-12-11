# Mavo Responsive Compose Design

## Direction

Mavo uses a quiet ledger-inspired surface built on the **60:30:10 Mavo Loop** color system:
- **60% Peach Paper canvas** (`#F6E0CF`) with high-contrast financial numbers
- **30% Aubergine Ink** (`#3A263A`) for crisp structure, text, and headings
- **10% Mango Punch** (`#F2A83B`) as the primary accent color
- **Accounting Statuses:** Distinct green (`#386641` credit/paid) and red (`#9E2A2B` debit/overdue)

The mobile counter is deliberately dense enough for speed; expanded layouts
open into a calm two-pane workspace (`ResponsivePaneLayout`) rather than stretching mobile controls.

## Responsive structure

```text
Compact (width < 600dp)
+------------------------------+
| Counter title / back         |
| Search + filters             |
| Product results              |
| Cart summary / checkout CTA  |
+------------------------------+

Expanded (width >= 600dp)
+--------+----------------------+------------------+
| Rail   | Product workspace    | Cart + payment   |
| (88dp) | Search / filters     | Customer         |
|        | Product results      | Totals / save    |
+--------+----------------------+------------------+
```

The structure is responsive, not duplicated: both modes render the same
product and cart content functions and receive the same state callbacks.

## Token rules

- Use semantic theme tokens (`DesignTokens.kt`, `Surface`, `TextColors`, `Semantic`), never raw hex values in a composable.
- Use `LayoutTokens`, `ShapeTokens`, and `DimensionTokens` for geometry.
- Use `MaterialTheme.typography` for all text (`TomorrowFontFamily` for headings/titles, `DynaPuffFontFamily` for body/numerics).
- Use `AppIcons` icons already present in the project.
- Prefer `weight`, `fillMaxWidth`, `widthIn`, and `heightIn` to fixed sizes.

## Required UI States

| Surface | Required states |
|---|---|
| Product results | loading (`LoadingIndicator`), populated, empty search, error/retry (`UiLoadStateNotice`) |
| Cart | empty, populated, quantity update, clear confirmation |
| Checkout | ready, saving, success, failure with draft preserved |
| Split pane | product scroll independent from cart scroll |
