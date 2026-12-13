# Mavo UX Laws

Rules for every Android screen. These rules turn platform guidance into testable
product behavior for shop owners working quickly on touch devices.

## Laws

1. **Show system status.** After save, export, backup, restore, sync, or retry,
   show a visible loading, success, empty, or error state (`UiLoadStateNotice`). Never leave the user
   guessing.
2. **Use shop language.** Prefer Sales, Purchase, Stock, Customer, Supplier,
   Save draft, and Review. Do not expose internal class, database, or API terms.
3. **Keep an exit.** Every wizard, sheet, dialog, and picker has Back, Cancel,
   Close, or Android back behavior. Preserve draft input when leaving.
4. **Prevent costly mistakes.** Before posting, deleting, restoring, closing a
   financial year, or sending a document, provide review and confirmation.
   Show affected records and totals.
5. **Make errors recoverable.** State what failed, why it matters, and the next
   action. Keep entered values. Do not hide failures in logs or blank states.
6. **Prefer recognition.** Keep labels, current selections, progress, totals,
   units, tax mode, and party context visible at the point of action.
7. **Keep one meaning per control.** Same label, icon, order, and result across
   screens. Do not use color alone to communicate status.
8. **Respect touch.** Make important controls at least 48 dp where practical (`DimensionTokens.minTouchTarget`).
   Never place adjacent destructive actions without clear separation.
9. **Respect readable contrast.** Normal text targets at least 4.5:1 contrast.
   Important icons, borders, focus states, and control states target at least
   3:1. Mavo's 60:30:10 palette provides 16.2:1 contrast for Deep Charcoal headings on the Soft Off-White canvas, 7.7:1 for secondary text, and 12.5:1 for Jet Black text on any Lime fill (never white on Lime).
10. **Support assistive technology.** Every meaningful icon has a content
    description (`AppIcons`). Custom controls expose role, state, value, and action through
    Compose semantics.
11. **Support text growth.** Do not lock layout to one line or fixed height
    when text can wrap. Test at 200% font scale where Android permits it.
12. **Reduce motion safely.** Motion communicates state or hierarchy only (`PremiumMotion`).
    Respect Android animator scale and provide no-motion equivalents.

## Required states

Each screen with data or a network-adjacent operation must define:

- Loading: what is being loaded (`LoadingIndicator` shimmer).
- Empty: why no data exists and the next useful action (`ZeroUi` empty state).
- Error: plain-language cause, retry action, and preserved input (`UiLoadStateNotice`).
- Success: visible result and next action.
- Disabled: reason, not only a muted control.

## Financial-action checklist

Before final implementation, verify:

- User can review party, date, line items, tax, payment mode, and grand total.
- Invalid GSTIN, quantity, rate, discount, and payment values are identified
  beside their fields.
- Delete and restore actions name the records affected.
- Draft save and Android back do not lose entered values.
- PDF, print, share, and export show a result or an actionable failure.
