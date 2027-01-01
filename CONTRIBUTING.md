# Contributing to Mavo

Thank you for your interest in improving Mavo.

Mavo is a **proprietary, source-available** project. Contributions are welcome through GitHub, but they are accepted only on the terms below. The project owner has final authority over all changes.

## 1. Who Can Contribute

Anyone outside the owner may contribute by:
- reporting issues,
- suggesting improvements,
- proposing documentation fixes,
- submitting pull requests,
- helping with testing or translations.

By contributing, you agree that the owner may use, modify, accept, reject, or remove your contribution at any time.

## 2. Important Legal Notice

This project is licensed under restrictive terms described in `LICENSE.md`.

By submitting an issue, suggestion, patch, or pull request, you agree that:

- your contribution is given voluntarily;
- the owner receives a perpetual, worldwide, royalty-free right to use, modify, reproduce, and distribute your contribution as part of Mavo;
- you do not gain ownership of the project or any part of it;
- you will not claim the contribution as a separate open-source work;
- you will not submit code, text, images, or assets that you do not have the right to provide.

If you do not agree, please do not contribute.

## 3. Ways to Contribute

### Issues
Use GitHub Issues for:
- bugs and crashes,
- incorrect calculations or data behavior,
- UI/UX problems,
- missing documentation,
- feature suggestions.

A good issue includes:
- clear title,
- steps to reproduce,
- expected vs actual behavior,
- Android version/device,
- screenshots/logs if safe to share,
- app version or commit hash.

Do **not** post sensitive business data, personal data, or security vulnerabilities in public issues. For security issues, follow `SECURITY.md`.

### Pull Requests
Use pull requests for small, focused changes.

Good PRs:
- fix one clear problem,
- include a short description of what changed and why,
- link the related issue if one exists,
- avoid unrelated formatting or large rewrites,
- keep code style consistent with the existing project,
- do not add dependencies unless truly necessary.

## 4. Branching Workflow

1. Fork the repository or create a branch from `master`.
2. Make a focused change.
3. Test it locally.
4. Open a pull request against `master`.
5. Describe the change clearly and wait for review.

Suggested branch names:
- `fix/gst-calculation`
- `docs/readme-cleanup`
- `feat/stock-alert`
- `test/ledger-rollback`

## 5. Development Guidelines

- Keep changes minimal and purposeful.
- Prefer existing helpers/patterns over new abstractions.
- Do not add unnecessary dependencies.
- Follow Kotlin/Compose conventions used in the codebase.
- Keep documentation in sync with behaviour changes: update `CHANGELOG.md` (Unreleased) and the
  relevant files under `docs/engineering/` / `docs/product/` in the same PR. Do not edit
  `README.md`, `LICENSE.md`, `SECURITY.md`, `DESIGN.md`, `docs/design/*` or `brand/*` unless the
  owner asks — those are owner-maintained.
- Do not weaken license, copyright, or security notices.
- Do not commit generated/build output unless explicitly requested.
- Avoid committing local secrets, credentials, keystores, or private business data.

## 6. Testing

Before opening a PR:
- make sure the project builds,
- test the affected flow on a device/emulator,
- verify no data-loss or migration regression,
- include screenshots for visible UI changes when useful.

```bash
# Windows: .\gradlew.bat ...

./gradlew testDebugUnitTest   # JVM unit tests (Robolectric + JUnit 4)
./gradlew assembleDebug       # debug APK
./gradlew lintDebug           # lint
./gradlew connectedDebugAndroidTest   # instrumented EndToEndFlowTest (device/emulator required)
```

Run the narrowest relevant test class while iterating (see `docs/engineering/TESTING.md` for the
test-file map), then the full `testDebugUnitTest` suite before opening the PR.

## 7. Review & Decision

The owner may:
- approve and merge,
- request changes,
- close the PR without merging,
- rewrite or reimplement the idea.

Contributors should expect that acceptance is not guaranteed.

## 8. Code of Conduct

Be respectful and constructive.

Not allowed:
- harassment or personal attacks,
- spam or low-quality PRs,
- misleading claims,
- unauthorized sharing of private data,
- attempts to bypass licensing/copyright restrictions.

## 9. License & Rights Reference

See:
- `LICENSE.md` for source-use restrictions,
- `SECURITY.md` for vulnerability reporting,
- `README.md` for project overview.

All rights not expressly granted are reserved by the owner.
