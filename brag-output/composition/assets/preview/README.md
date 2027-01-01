# Mavo — HTML/CSS tap-through preview

A static replica of the Mavo Android UI for use inside a website: just the
Android phone (center punch-hole) and tablet frames, synced — tap one, both
update. One Dark mode toggle sits above the frames; no other page chrome.

## Open it

Open `index.html` in a browser (or serve this folder with any static server).

## What's included

- **Fonts/tokens** — bundled Manrope + Inter (`assets/fonts/`), colors/spacing/shapes from
  `brand/BRAND.md` + `website/css/brand-tokens.css` (traced to `Theme.kt`); tabular ₹ amounts.
- **Icons** — real Lucide SVGs inlined in `icons.js` (from `lucide-static`), one stroke weight.
- **Navigation** — Home · Vouchers · Parties · More: dark floating pill (phone) / rail (tablet),
  lime Create FAB, dark search button + full-screen search overlay, Android status bar.
- **Home** — FY + `dd MMM` date header, bell, business name, horizontal KPI row (phone:
  title/divider/amount only; tablet: big amount + chart), quick actions, Recent table
  (Name | Amount, signed amounts, no status badges).
- **Vouchers** — All/Posted/Drafts segmented tabs + Filter·All / Sort·Date row (both cycle);
  plain rows (type-icon circle, party, type · number, amount + date, DRAFT badge only);
  row → detail → ticket invoice.
- **Create voucher** — “Create new entries” picker with type search, plain tiles (ink icon +
  title only, 108dp phone / 152dp tablet, no descriptions) → form → Review ticket → Save.
- **Parties** — All/Customer/Supplier/Overdue tabs, To Collect/To Pay summary cards,
  plain rows (user-icon circle, Dr/Cr coloured balance, Settled); Add/Edit party with the
  real form fields; detail with ledger, Call/Email/Edit/Delete.
- **Products** — cards with HSN | Unit, Sale/Purchase rates and edit icon; search pinned
  to the bottom like the app; FAB add (phone) / header create (tablet landscape).
- **Books** — Reports, Chart of Accounts (→ ledger detail), Cash & Bank, Expenses, Incomes,
  **Quick Sale** counter billing (tap products → Generate Bill → invoice).
- **More/Settings** — the app's grouped rows: Business Profile, Bank & Tax, Financial Year
  (+history), Dark Mode (really flips the preview), Animations, Data Management
  (backup/restore/export/import/crash logs — demo toasts), About (Terms/Privacy/Change Log,
  App Lock PIN).

All data is sample data in `app.js`; edits live in memory only. **No backend, no GST math.**

## Embed in your website

Copy this whole folder (keep `assets/`, `icons.js`, `app.js`, `styles.css`).
