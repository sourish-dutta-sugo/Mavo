# TESTING.md — Mavo

> Last updated: 2026-12-30

## Testing Infrastructure & Tooling

| Tool | Purpose |
|------|---------|
| **JUnit 4** | Standard unit test runner (the only JVM test dependency) |
| **UIAutomator** | The single instrumented test (`EndToEndFlowTest`) drives the real app |

---

## Build Environment & Execution Commands

```bash
# Run all JVM unit tests (Robolectric + JUnit) — Windows: .\gradlew.bat
./gradlew testDebugUnitTest

# Unit test files (app/src/test/java/com/mavo/app/):
#   AccountingCoreTests.kt        — posting, balances, FY close
#   AuditFixesPureTests.kt        — pure-logic regression tests for past audit fixes
#   AuditRoomRepositoryTests.kt   — Room-backed repository tests (incl. deleteAllBusinessData incl. godowns)
#   BillingAndChartTests.kt       — counter billing, GST split, KPI chart bucketing
#   BusinessKindTest.kt           — products-vs-services business-kind rules
#   DataAndTransferTests.kt       — CSV/Excel import/export, XlsxSupport
#   DraftStoreTest.kt             — voucher draft persistence
#   MultiStoreStorageTests.kt     — encrypted vault / backup bundle / multi-store storage
#   ReportAndConversionTests.kt   — reports, quote-to-sale & type conversions
#   UiStateAndThemeTests.kt       — UiDataCache, selection controller, adaptive layout, theme tokens

./gradlew :app:testDebugUnitTest --tests "com.mavo.app.UiStateAndThemeTests"
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.AuditRoomRepositoryTests"
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.DataAndTransferTests"

# Run connected Android instrumentation tests (requires connected device/emulator)
#   app/src/androidTest/java/com/mavo/app/EndToEndFlowTest.kt (UIAutomator, drives the real app)
./gradlew connectedDebugAndroidTest

# Assemble debug APK
./gradlew assembleDebug

# Run Android Lint check
./gradlew lintDebug
```

---

## Pre-Completion Verification Checklist

Before completing any development task or marking documentation in sync:

- [ ] `./gradlew testDebugUnitTest` runs with zero failures.
- [ ] `./gradlew assembleDebug` builds the APK successfully.
- [ ] App launches cleanly on device/emulator without runtime crashes.
- [ ] Key user flows (Voucher posting, Stock update, Party creation, PDF preview) function properly.
- [ ] UI states (Loading, Content, Empty, Error) are verified.
- [ ] All updated documentation (`docs/engineering/`, `docs/product/`, `CHANGELOG.md`) matches the
  codebase. (Excluded by owner instruction: `README.md`, `LICENSE.md`, `SECURITY.md`, `DESIGN.md`,
  `docs/design/*`, `brand/*`.)

---

## Critical Test Paths

1. **Voucher Posting & Double-Entry Accounting:** Create Sale / Purchase / Receipt vouchers → verify `ledger_entries`, stock level changes, and bank/cash transaction creation.
2. **Draft Saving:** Save partial voucher draft → verify status is `DRAFT` and no ledger, stock, or financial side-effects occur.
3. **Journal Draft & Posting:** Create Journal draft with DR/CR lines → verify draft line order → post balanced Journal → verify double-entry postings.
4. **Financial Year Close:** Execute FY close → verify balance carry-forward to the target FY and locking of the source FY.
5. **Database Migration & Safety:** Verify `migrateLegacyDbFiles()` safely moves `ZeroBook.db` to `Mavo.db` without data loss.
6. **First-Run Setup Wizard:** Fresh install → step through onboarding, terms, location check, and setup steps 1–3 → verify Dashboard transition.
7. **Adaptive Layout Verification:** Verify bottom bar navigation on compact screens and rail navigation with split-pane billing on expanded screens.
8. **Delete All App Data:** Settings → Data Management danger zone → 4s hold → verify every business
   table is emptied, **including `godowns`**, while the business profile and settings survive
   (`AuditRoomRepositoryTests.deleteAllBusinessData_clearsEveryBusinessTable` covers this at repo
   level).
9. **Reports Monthly Analytics:** Open Reports on a tablet → cards show the yearly figure plus a
   12-bar monthly chart (Apr–Mar of the current FY, zero-filled months included). On phone → cards
   show no analytics. Scrollbar thumbs are unwired from the UI (2026-12-31) — confirm no scrollbar
   appears on Vouchers/Reports/Home while normal touch scrolling still works.
