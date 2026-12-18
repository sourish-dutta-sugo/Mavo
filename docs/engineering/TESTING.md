# TESTING.md — Mavo

> Last updated: 2026-11-04

## Testing Infrastructure & Tooling

| Tool | Purpose |
|------|---------|
| **JUnit 4** | Standard unit test runner (the only JVM test dependency) |
| **UIAutomator** | The single instrumented test (`EndToEndFlowTest`) drives the real app |

---

## Build Environment & Execution Commands

```bash
# Run all JVM unit tests (Robolectric + JUnit)
./gradlew testDebugUnitTest

# Run specific UI data cache, adaptive layout, selection & theme tests
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.UiDataCacheTest"
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.AdaptiveLayoutTest"
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.AppThemeTest"

# Run billing, chart & setup validation tests
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.BillingTaxTest"
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.AnalyticsChartTest"

# Run migration & CSV/XLSX transfer tests
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.LegacyDbMigrationTest"
./gradlew :app:testDebugUnitTest --tests "com.mavo.app.TransferFormatTest"

# Run connected Android instrumentation tests (requires connected device/emulator)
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
- [ ] All updated documentation in `docs/design/` and `docs/engineering/` matches the codebase.

---

## Critical Test Paths

1. **Voucher Posting & Double-Entry Accounting:** Create Sale / Purchase / Receipt vouchers → verify `ledger_entries`, stock level changes, and bank/cash transaction creation.
2. **Draft Saving:** Save partial voucher draft → verify status is `DRAFT` and no ledger, stock, or financial side-effects occur.
3. **Journal Draft & Posting:** Create Journal draft with DR/CR lines → verify draft line order → post balanced Journal → verify double-entry postings.
4. **Financial Year Close:** Execute FY close → verify balance carry-forward to the target FY and locking of the source FY.
5. **Database Migration & Safety:** Verify `migrateLegacyDbFiles()` safely moves `ZeroBook.db` to `Mavo.db` without data loss.
6. **First-Run Setup Wizard:** Fresh install → step through onboarding, terms, location check, and setup steps 1–3 → verify Dashboard transition.
7. **Adaptive Layout Verification:** Verify bottom bar navigation on compact screens and rail navigation with split-pane billing on expanded screens.
