# Security Policy

## 1. Purpose

This document explains the security posture of **Mavo** (Android app), what data the project handles, what protections exist in the current codebase, known limitations, and how to report vulnerabilities responsibly.

Mavo is a **local-first** business app for Indian sellers (billing, stock, parties, payments, and records). This repository does **not** include a hosted backend server or cloud database managed by this project.

## 2. Scope (What This Repository Contains)

- Native Android application source code (Kotlin + Jetpack Compose).
- Local data layer using Room (SQLite) on-device storage.
- Business/document features such as invoices/vouchers, party records, product/stock data, and reports.
- App configuration files (manifest, backup rules, build config, resources).
- Documentation and project metadata.

### Out of Scope
- Security of a user’s device (rooted/jailbroken device, malware, compromised OS).
- Third-party services/devices the user chooses to use (email providers, printers, networks, other apps).
- User-managed backups/exports after they leave the app (PDF/CSV/XLSX files shared by the user).

## 3. Security Model (Local-First)

### How Mavo works
- Business data is stored **locally on the user’s device** in an app database (`Mavo.db`, Room/SQLite).
- Core business operations (billing, inventory, ledgers/reports) are designed to work on-device.
- Because there is no project-hosted backend, there is no central Mavo user-account server to breach.

### Practical security implication
- This reduces online attack surface (no public API server/database managed by this repo).
- Security depends heavily on **device security** (screen lock, OS updates, app permissions, physical control).

## 4. Current Security Controls (Based on Repository)

| Area | Current control in repo | Security benefit |
|---|---|---|
| App backup exposure | `android:allowBackup="false"` in `AndroidManifest.xml` | Prevents Android auto-backup from copying app data by default |
| Cloud backup / device transfer rules | `data_extraction_rules.xml` and `backup_rules.xml` exclude `Mavo.db`/legacy `ZeroBook.db` (+ `-shm`, `-wal`) from cloud backup and device transfer | Reduces risk of business/PII/financial data leaking via backup/transfer channels |
| Exported components | Only launcher `MainActivity` is exported (`exported="true"`); `FileProvider` is not exported (`exported="false"`) | Minimizes externally reachable app entry points |
| File sharing | Uses `FileProvider` with `grantUriPermissions="true"` and provider paths | Uses scoped URI sharing instead of exposing raw file paths |
| Storage permission scope | `WRITE_EXTERNAL_STORAGE` limited with `maxSdkVersion="28"` | Reduces legacy broad-storage permission use on newer Android versions |
| Database migrations | Room migrations are versioned (`exportSchema=true`, migration path present) | Helps preserve data integrity across upgrades |
| Sensitive credential cleanup | Migration removes legacy `smtp_password` column from `business_profile` (v16->17) | Reduces stored credential exposure in local DB schema |
| Network transport | Observed external lookups use HTTPS endpoints (e.g., PIN/IFSC/GST lookup helpers) | Protects data in transit with TLS (better than plaintext HTTP) |
| XML parsing hardening (where used) | XLSX import path disables external DTD/entity resolution features in XML reader (`disallow-doctype-decl`, no external entities) | Reduces XXE/XML entity attack risk during file import parsing |

## 5. Data the App May Handle

Depending on usage, Mavo may store/process:
- Business profile details (name, address, GST-related details, contact info)
- Customer/supplier (party) details and balances
- Product/inventory details and pricing
- Invoices/vouchers, payments/receipts, ledger and report data
- Optional user-entered configuration values (including SMTP settings fields, if used)

This can include **personal and financial business information**. Treat device access and exported files as sensitive.

## 6. Network & Permissions (Security-Relevant)

### Permissions observed
- `INTERNET` — required for network features (e.g., online lookup/verification utilities and any user-configured network actions)
- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` — location-related functionality (only grant if needed)
- `WRITE_EXTERNAL_STORAGE` (max SDK 28) — legacy storage compatibility

### Network behavior note
- The app is local-first, but **not fully offline-only** in every feature. Some optional/utility features may make external requests.
- Users should review permissions and only use trusted networks/devices when handling sensitive business data.

## 7. Security Limitations / Residual Risks (Important)

No app is “100% secure.” Current important limitations include:

- **No built-in app lock/encryption layer is declared in this repo** (e.g., no SQLCipher/DB-at-rest encryption dependency observed).
- **Local DB protection depends on Android OS/device security**. On a rooted/compromised device, local data may be accessible.
- **No centralized server-side authentication** (by design, local-first app). Access control is primarily device-level.
- **Exported/shared files (PDF/CSV/XLSX)** are outside app control after sharing.
- **Third-party API availability/security** (for lookup features) is outside this project’s control.
- **User configuration mistakes** (weak device PIN, unsafe sharing, malware, outdated OS) can expose data.

### Overall security posture (honest assessment)
- **Good for a local-first Android app**: reduced remote attack surface, backup exclusions, minimal exported components, and some parsing hardening.
- **Not a substitute for enterprise managed security**: if you need strong compliance controls (MDM, enforced encryption policies, centralized audit/access controls), additional controls and operational processes are required.

## 8. Secure Use Recommendations (For Users / Deployers)

- Use a device screen lock (PIN/biometric) and keep Android OS updated.
- Do not install the app on rooted/compromised devices.
- Grant only necessary permissions.
- Use trusted networks when using online lookup features.
- Protect exported invoices/reports/backups and share them only with trusted recipients.
- Keep regular business backups using a secure process you control.

## 9. Supported Versions

Versioning in this repository is currently early-stage (`VERSION` file / app version). Security fixes are provided on a **best-effort** basis.

| Version | Security Support |
|---|---|
| Latest `master` / latest release build | Best effort |
| Older/unreleased local builds | Not guaranteed |

If you are reporting an issue, please include the exact app version/commit hash and device/Android version.

## 10. Reporting a Vulnerability (Responsible Disclosure)

Please **do not open a public GitHub issue** for suspected security vulnerabilities.

### How to report
- Contact the repository owner privately via GitHub: https://github.com/sourish-dutta-sugo
- If GitHub private vulnerability reporting/security advisories are enabled for the repository, use that channel.

### What to include
- A clear description of the issue and affected component/file
- Steps to reproduce (PoC if safe)
- Impact assessment (what data/action is exposed)
- App version/commit, Android version, device model
- Any suggested fix/mitigation

### Response targets (best effort)
- **Acknowledgement:** within 7 business days
- **Initial triage/update:** within 14 business days
- **Fix timeline:** depends on severity and reproducibility

Please allow reasonable time for investigation and remediation before public disclosure.

## 11. Disclosure, Rights, and Legal/Policy References

### Responsible disclosure & rights
- Good-faith security research and private reporting are appreciated.
- Do **not** access, modify, destroy, or exfiltrate data that does not belong to you.
- Do **not** perform testing that disrupts other users or violates applicable law.

### Project rights / repository terms
- Source visibility does **not** grant reuse rights. See `LICENSE.md` and `COPYRIGHT.md`.
- Unauthorized copying/modification/redistribution may lead to takedown and legal action.

### Relevant GitHub sections/policies (for reporting/enforcement context)
- **GitHub Terms of Service — Section D (User-Generated Content)**: defines platform-level permissions for public repository content (e.g., viewing/forking functionality) and user responsibilities; it does not grant rights beyond the owner’s stated license.
- **GitHub Security Advisories / Private Vulnerability Reporting (if enabled)**: preferred private channel for coordinated disclosure.
- **GitHub DMCA Takedown Policy**: for copyright infringement reports.
- **GitHub Acceptable Use Policies**: for platform misuse/abuse.

### Legal/regulatory context (may apply depending on use/jurisdiction)
- **India: Information Technology Act, 2000** (and applicable rules), including provisions related to unauthorized access/computer-related offenses.
- **India: Digital Personal Data Protection Act, 2023 (DPDP Act)** principles/obligations may be relevant when handling personal data in business operations.
- Other local data-protection, consumer, tax, or record-keeping laws may apply based on how the business uses the app.

*This section is informational and not legal advice.*
