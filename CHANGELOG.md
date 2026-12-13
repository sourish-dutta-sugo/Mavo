# CHANGELOG.md — Mavo

> Last updated: 2026-10-05  
> Version source of truth: `app/build.gradle.kts` → `versionName`  
> In-app source: `app/src/main/assets/changelog.json`

---

## [Unreleased]

### Added
- Dark mode (Settings → Dark Mode toggle, light remains default) built from the dark-mode design-system spec: Deep Obsidian canvas, elevated dark surfaces, crisp off-white typography/icons, lime focus borders and luminous accent text. Semantic status colours (red/green/yellow, debit/credit, badges) are unchanged between modes.

### Changed
- Rebuilt the visual system on the Cross-Platform 60:30:10 Electric Lime palette (Soft Off-White canvas, Deep Charcoal structure, Lime-400 hero / Lime-500 flow actions with Jet text) with Samsung One UI polish: flat canvas, 20dp focus-block cards with hairline borders and soft shadows, pill buttons/chips/search at 56dp, tonal utility actions, and one lime focal point per screen.
- Typography: bundled Manrope (display/headings) + Inter with tabular figures (body/numerics) in `res/font/`, replacing downloadable Google Fonts that silently fell back to the device system font on real devices.
- Dashboard quick actions, notification button, KPI cards, and recent-list scrollbar restyled to the new hierarchy (only Create is lime; all other tiles are flat Elev-1 cards).
- Invoice PDF template headers neutralised to the Elev-2/3 greys to match the app palette.
- Visual hierarchy pass from a full on-device click-through audit: typed field values now render in Inter everywhere (explicit `TextStyle`s were falling back to the device font), secondary in-form actions demoted from lime to tonal pills so each screen keeps one lime focal point, missing card/button definitions restored (borders on summary/product/form cards, status pill tints, bottom action-bar definition), section/group headers demoted from lime to charcoal, Trial Balance totals moved to clipped tints, report cards compacted, KPI amounts use their semantic colours, ledger amounts Indian-formatted with ₹ column headers, and back/title chrome unified (tonal circle buttons, 20sp titles).
- Contrast inversion pass: bottom navigation inverted to a Deep Charcoal bar (not pure black) with lime selection and a matching dark search button with white icon, selected chips dark with white text, utility buttons (Add Party/Item, Create New, Preview, Select Logo/Signature) black with white text, wizard progress bars black, icons black, initials avatar back to lime, and product popup Edit black/white with Close in red. Follow-up refinement: canvas restored to the lighter Soft Off-White (`#F9F9F6`) with white cards, segmented tabs returned to a light Elev-2 track with white selected segment (Reports style), and tonal icon buttons deepened to Elev-3 so back/close controls stay visible on the light canvas.

DB migration: no

---

## [0.0.01]

### Added
- Initial release of Mavo.
- Core accounting, ledger, voucher, and inventory management features.

### Changed
- Replaced legacy UI colors with the Mavo Loop semantic color system.
- Added branded dark-mode and increased-contrast color schemes.
- Flattened ordinary UI content onto the shared canvas; retained surfaces only for controls and explicit interaction states.

DB migration: no
