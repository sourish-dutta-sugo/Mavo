# Mavo Responsive Compose Design

## Direction

Mavo uses a quiet ledger-inspired surface built on the **Cross-Platform 60:30:10** color system with Samsung One UI polish:
- **60% Soft Off-White canvas** (`#F9F9F6`) with Elev-1 cards (`#F8F9FA`) and high-contrast financial numbers
- **30% Structural Deep Blacks** (`#1A1D20` headings, `#121212` icons) for crisp structure and text
- **10% Electric Lime** (`#A8F542` hero / `#8CE025` flow, always with Jet text) as the single focal accent per screen
- **Accounting Statuses:** Distinct green (`#198754` credit/paid) and red (`#DC3545` debit/overdue)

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
- Use `MaterialTheme.typography` for all text (`ManropeFontFamily` for headings/titles, `InterFontFamily` for body/numerics; bundled in `res/font/`).
- Use `AppIcons` icons already present in the project.
- Prefer `weight`, `fillMaxWidth`, `widthIn`, and `heightIn` to fixed sizes.

## Required UI States

| Surface | Required states |
|---|---|
| Product results | loading (`LoadingIndicator`), populated, empty search, error/retry (`UiLoadStateNotice`) |
| Cart | empty, populated, quantity update, clear confirmation |
| Checkout | ready, saving, success, failure with draft preserved |
| Split pane | product scroll independent from cart scroll |
