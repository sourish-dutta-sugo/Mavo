package com.mavo.app.ui.theme

import androidx.compose.ui.graphics.Color

object AppColors {
    private val theme: AppTheme
        get() = ThemeRuntime.currentTheme.value

    val screenBg get() = theme.backgroundPrimary
    val cardBg get() = theme.backgroundSecondary
    val inputBg get() = Surface.input
    val sectionHeaderBg get() = theme.backgroundTertiary
    val tableHeaderBg get() = theme.backgroundTertiary
    val tableRowEven get() = theme.backgroundSecondary
    val tableRowOdd get() = theme.backgroundPrimary
    val bottomBarBg get() = theme.backgroundSecondary
    val topBarBg get() = theme.backgroundPrimary
    val divider get() = Surface.divider
    val shimmerBg get() = Surface.shimmer

    val textPrimary get() = theme.textPrimary
    val textSecondary get() = theme.textSecondary
    val textTertiary get() = theme.textTertiary
    val textHint get() = theme.textTertiary
    // Jet Black on Lime (12.5:1). Never white text on Lime!
    val textOnPrimary get() = if (theme.isDark) Color(0xFF0E1012) else Color(0xFF121212)
    val textOnDark get() = if (theme.isDark) Color(0xFFE3E6EA) else Color(0xFFF9F9F6)
    val textDisabled get() = if (theme.isDark) Color(0xFF5D646E) else Color(0xFFADB5BD)

    // KPI amount colours: light mode keeps the saturated semantic hues;
    // dark mode tones them down (positive reads white, negative/warning
    // soft muted shades) so they don't scream against the dark canvas.
    // Lime accent is unaffected.
    val kpiPositive get() = if (theme.isDark) Color(0xFFF0F1F3) else success
    val kpiNegative get() = if (theme.isDark) Color(0xFFE2959B) else error
    val kpiWarning get() = if (theme.isDark) Color(0xFFDCC084) else warning
    val kpiCash get() = if (theme.isDark) kpiPositive else Color(0xFF1A5C4B)
    val kpiBank get() = if (theme.isDark) kpiPositive else Color(0xFF22755F)

    // Filled-container accent (buttons, FABs, tracks): Lime-500 flow CTA.
    // For text/icons/links on light surfaces use primaryText (Lime-700) —
    // Lime-400/500 as text on the off-white canvas fall below 2:1 contrast.
    val primary get() = theme.accentPrimary
    val primaryDark get() = Color(0xFF44770B)
    val primaryLight get() = theme.accentLight
    val primaryText get() = if (theme.isDark) Color(0xFFB5F75E) else Color(0xFF5C9E10)

    val border get() = Surface.borderLight
    val borderFocus get() = Surface.inputBorderFocus
    val borderLight get() = Surface.borderLight

    val debit = Semantic.debit
    val debitBg get() = Semantic.debitBg
    val credit = Semantic.credit
    val creditBg get() = Semantic.creditBg

    val gold get() = Lime.lime400
    val goldLight get() = Lime.lime100

    val badgeSaleBg = Badge.saleBg
    val badgeSaleText = Badge.saleText
    val badgePurchaseBg = Badge.purchaseBg
    val badgePurchaseText = Badge.purchaseText
    val badgeReceiptBg = Badge.receiptBg
    val badgeReceiptText = Badge.receiptText
    val badgePaymentBg = Badge.paymentBg
    val badgePaymentText = Badge.paymentText
    val badgeReturnBg = Badge.returnBg
    val badgeReturnText = Badge.returnText
    val badgeOverdueBg = Badge.overdueBg
    val badgeOverdueText = Badge.overdueText
    val badgePartialBg = Badge.partialBg
    val badgePartialText = Badge.partialText
    val badgePaidBg = Badge.paidBg
    val badgePaidText = Badge.paidText

    val inputText get() = theme.textPrimary
    val inputPlaceholder get() = theme.textTertiary
    val inputBorder get() = border
    val inputBorderFocus get() = Surface.inputBorderFocus
    val labelText get() = TextColors.label

    val success = Semantic.success
    val successBg get() = Semantic.successBg
    val error = Semantic.error
    val errorBg get() = Semantic.errorBg
    val warning = Semantic.warning
    val warningBg get() = Semantic.warningBg
    val info = Semantic.info
    val infoBg get() = Semantic.infoBg
}
