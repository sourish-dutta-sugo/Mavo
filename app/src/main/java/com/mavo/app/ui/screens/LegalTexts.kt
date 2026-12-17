package com.mavo.app.ui.screens

/**
 * Single source of truth for the Terms & Conditions and Privacy Policy
 * texts. Used by both the onboarding agreement screen (FirstRunFlow) and
 * the About Mavo screen popups, so updating the wording in one place
 * updates it everywhere.
 */
object LegalTexts {
    const val TERMS =
        "1. Acceptance of Terms: By using Mavo, you agree to comply with and be bound by these terms.\n\n2. Usage: Mavo is an offline-first accounting companion. You are responsible for maintaining the security of your device and data.\n\n3. Liability: Mavo is provided as-is without warranty of any kind."

    const val PRIVACY =
        "1. Data Privacy: Mavo operates primarily offline. Your financial data stays securely on your local device.\n\n2. Cloud Backup: Cloud backups are optional and encrypted.\n\n3. No Tracking: We do not sell or share your personal business data with third parties."
}
