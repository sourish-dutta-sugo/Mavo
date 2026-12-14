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

### Changed
- Motion pass (2026-12-14, navigation bar excluded by developer instruction): screen-to-screen swaps now travel a full width with spring physics + scale/fade (back navigation mirrored); notification bell opens an origin-anchored popup menu growing from the bell instead of a centre dialog; spring press feedback (shared-source scale + ripple) on quick tiles, recent rows, expense/ledger rows, party summary cards and create-grid tiles; lazy-list items animate placement (`animateItem`) in Vouchers/Parties/Products/Expenses; wizard pager pages fade/scale with swipe offset; redundant Close (✕) removed from the Create type grid (back arrow remains).
- Follow-up (same day): party/product deletions now slide up as proper bottom sheets with summary stats (like voucher delete) instead of popups, and Products gained a visible Select-all row; KPI scroll dots removed from Dashboard; Recent rows show a clean `Type - NUMBER` separator (was mojibake) and the card height now grows with entries instead of a fixed tall box; dark-mode toggle animates a circular reveal from the switch itself (expand → flip → shrink) instead of switching instantly; search button background matches the navigation bar; Create (+) icon is black on lime in dark mode; selected segmented tabs/chips are dark in both modes instead of bright white.
- Tablet/desktop (2026-12-14, replaces the earlier same-day "bigger phone" portrait rule, which read as a pinched phone column): screen choice follows the real *window* width in every orientation per Android adaptive guidance — portrait tablets get their own tablet screens (not the phone UI), a narrow split-screen pane behaves as a phone. Navigation is orientation-aware: portrait tablet windows keep the bottom bar + search button (held like a phone), landscape/expanded windows get the rail. The tablet dashboard unfolds the phone sections to use the width: KPI cards keep the phone's sideways-scrolling strip but larger (300dp × 176dp) restyled as reference stat cards — big ink amount, smooth tinted area chart floating inside the card (tap still opens analytics; popup lost its "Metric"/% vs lines, which mobile never had), and Reports became a full-screen insight-card hub (figure + six-month mini chart + VIEW REPORT pill per report; tapping opens the report full-screen instead of a side pane), later restyled as a masonry grid of taller cards with violet bar-waveform charts (reports-only; KPI area charts unchanged) and a prominent back button, with tablet touch targets/type scaled up ~25% over phone (340×204dp KPI cards, 88dp quick tiles) per the 48dp-minimum guidance, Products / Chart of Accounts / Reports / Create on one larger row, store name top-right with no bell (Notifications are on-screen); portrait flows as one column (32dp margins, full-width Recent ≈6 rows then full-width Notifications), landscape places Recent beside Notifications (unread dot/count, tap marks read + opens target, Mark all read). Tablet-only stray labels removed to match mobile (Parties ledger count, Vouchers FY label, Settings "Application Settings" bar, Reports "Reports Menu" strip). Phone layouts unchanged.
DB migration: no
- Animation refinement (same day): Settings → Customization group now holds Dark Mode + a new Animations toggle (Immersive by default; off = basic crossfades only, persisted, applies live); inner screens (Settings sub-pages, Reports menu↔report) swap with directional transitions; dark-mode toggle animates from the switch itself (dark spreads and stays on enable, pulls off to the switch on disable) instead of flashing; Create (+) tile rotates/springs before opening the menu and Search slides up into place; list→detail headers settle in with a spring scale. True shared-element morphing needs a navigation 2.9 upgrade (current 2.8.9 lacks the Nav shared-element APIs) — follow-up.

### Fixed
- Device-QA pass (2026-12-14, Galaxy A34): printing now works (prints the generated PDF file via a file-streaming print adapter instead of a detached WebView that was destroyed immediately); Trial Balance balances (removed hardcoded ₹5,00,000 capital and closing-stock injection, capital now comes from ledger balances incl. opening-balance counterpart, expense heads included, per-account DR/CR columns); P&L uses real opening stock and indirect expenses; Balance Sheet shows real capital + net profit with a review-difference row instead of a plug.
- Party ledger statements now match entries by partyId (renamed parties keep history) and show an explicit Opening Balance row; Dashboard Receivables/Payables use the same opening+entries basis as Parties; Receivables report lists party dues (incl. openings) when no credit bills are outstanding.
- Setup Step 3 gates Finish on a valid GSTIN when GST is registered (was bypassable with an empty GSTIN); voucher wizard gates Continue on party (party-required types) and Review on at least one item; silent no-op form submits (party/product/expense) now show errors/toasts.
- Back navigation returns to the previous screen (detail/invoice/edit/party) instead of Dashboard; wizard/edit discard now asks for confirmation; voucher number is locked while editing.
- Dashboard: notification bell opens a real alerts sheet (low/out stock + outstanding dues, with badge dot), Recent rows open voucher detail, KPI cards gained scroll dots, chart dates/negatives and PIE rendering fixed ("Sort" pill relabelled "Chart", dialog Cancel no longer lime).
- Expenses: rows open details with Edit/Delete (edit form reuses the entry screen prefilled); empty export no longer silently succeeds.
- Dark mode readability: semantic background tints are theme-aware (deep variants), inactive navigation icons/labels are visible on the charcoal bar, platform date pickers use the lime accent instead of the system teal (new `Theme.Mavo.DatePicker`).
- Invoice documents: correct titles per type (Receipt/Payment/Journal/etc.), buyer GSTIN printed, itemless document types no longer render an empty items table with sales terms, discount shown as its own row (wizard Review ticket corrected to gross subtotal), column widths prevent wrapped "Unit"/vertical "Sl No.".
- Sample data: distinct voucher timestamps, detergent stock unit KG. Voucher CSV export uses ISO dates and 2-decimal amounts. Edit-screen primary action is now Update & Post (Print demoted); Add Expense secondary actions demoted from lime; FY switch list is relative to the current year and Financial History expands.
- Excluded by developer instruction (unchanged): Counter Sale, Bank & Cash, PIN lock, barcode scan reachability.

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
