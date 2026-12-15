package com.mavo.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Spacing and gap design tokens for consistent component layouts.
 * Change values here to update spacing, gaps, and margins globally.
 * Samsung One UI-inspired rhythm: 20dp screen/card inset, 16dp card gap,
 * 24dp section gap (all on the 4dp grid).
 */
object LayoutTokens {
    val hairline: Dp = 1.dp
    val micro: Dp = 4.dp
    val small: Dp = 8.dp
    val medium: Dp = 12.dp
    val large: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 48.dp
    val minTouchTarget: Dp = 48.dp

    val paneGap: Dp = 16.dp
    val compactPaneGap: Dp = 12.dp

    val screenPadding: Dp = 20.dp
    val cardPadding: Dp = 20.dp
    val cardCompactPadding: Dp = 16.dp
    val cardGap: Dp = 16.dp
    val itemGap: Dp = 8.dp
    val iconGap: Dp = 8.dp
    val rowGap: Dp = 8.dp
    val sectionGap: Dp = 24.dp
    val dialogPadding: Dp = 24.dp
}

object SpacingTokens {
    val zero: Dp = 0.dp
    val micro: Dp = LayoutTokens.micro
    val small: Dp = LayoutTokens.small
    val medium: Dp = LayoutTokens.medium
    val large: Dp = LayoutTokens.large
    val xl: Dp = LayoutTokens.xl
    val xxl: Dp = LayoutTokens.xxl
    val xxxl: Dp = LayoutTokens.xxxl

    val screenPadding: Dp = LayoutTokens.screenPadding
    val cardPadding: Dp = LayoutTokens.cardPadding
    val cardGap: Dp = LayoutTokens.cardGap
    val itemGap: Dp = LayoutTokens.itemGap
    val iconGap: Dp = LayoutTokens.iconGap
}

/**
 * Corner radii and shape design tokens.
 * One UI scale: small controls stay tight (8/12), cards open up to 20dp,
 * dialogs/sheets to 28dp, and pressable controls (buttons, chips, nav
 * indicators) are fully-rounded pills.
 */
object ShapeTokens {
    val none: Dp = 0.dp
    val xs: Dp = 4.dp
    val small: Dp = 8.dp
    val medium: Dp = 12.dp
    val navItem: Dp = 999.dp
    val large: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 28.dp
    val pill: Dp = 999.dp

    val cardRadius: Dp = large
    val buttonRadius: Dp = pill
    val inputRadius: Dp = 16.dp
    val chipRadius: Dp = pill
    val badgeRadius: Dp = pill
    val dialogRadius: Dp = xxl
    val sheetRadius: Dp = xxl
    val barRadius: Dp = xxl

    val card: Shape = RoundedCornerShape(cardRadius)
    val button: Shape = RoundedCornerShape(buttonRadius)
    val input: Shape = RoundedCornerShape(inputRadius)
    val chip: Shape = RoundedCornerShape(chipRadius)
    val badge: Shape = RoundedCornerShape(badgeRadius)
    val dialog: Shape = RoundedCornerShape(dialogRadius)
    val sheet: Shape = RoundedCornerShape(topStart = sheetRadius, topEnd = sheetRadius)
    val pillShape: Shape = RoundedCornerShape(pill)
}

/**
 * Icon size tokens across the app.
 */
object IconTokens {
    val micro: Dp = 12.dp
    val small: Dp = 16.dp
    val medium: Dp = 20.dp
    val standard: Dp = 24.dp
    val large: Dp = 32.dp
    val xl: Dp = 40.dp
    val xxl: Dp = 48.dp
    val hero: Dp = 64.dp
}

/**
 * Dimension tokens for heights, widths, borders, touch targets.
 * Primary controls are 56dp (One UI / Material large-button height);
 * nothing interactive sits below the 48dp touch-target floor except
 * compact 40dp toolbar actions.
 */
object DimensionTokens {
    val borderThin: Dp = 1.dp
    val borderThick: Dp = 2.dp
    val buttonHeightSmall: Dp = 40.dp
    val buttonHeightMedium: Dp = 48.dp
    val buttonHeightLarge: Dp = 56.dp
    val buttonHeightHero: Dp = 60.dp
    val inputHeight: Dp = 56.dp
    val minTouchTarget: Dp = 48.dp
    val barHeight: Dp = 56.dp
    val railWidth: Dp = 88.dp
    val avatarSmall: Dp = 32.dp
    val avatarMedium: Dp = 40.dp
    val avatarLarge: Dp = 48.dp
    val fabSize: Dp = 56.dp
}

/**
 * Elevation tokens. Samsung polish is near-flat: cards lift 1dp with a
 * soft deep-shadow tint, sheets/dialogs lift further. Never stack a
 * heavy shadow on a bordered card.
 */
object ElevationTokens {
    val none: Dp = 0.dp
    val card: Dp = 1.dp
    val raised: Dp = 3.dp
    val modal: Dp = 6.dp
    val spotShadowAlpha: Float = 0.10f
}

/**
 * Font size and line height design tokens for text hierarchy.
 */
object TextSizeTokens {
    val micro: TextUnit = 10.sp
    val caption: TextUnit = 11.sp
    val bodySmall: TextUnit = 12.sp
    val bodyMedium: TextUnit = 14.sp
    val bodyLarge: TextUnit = 16.sp
    val titleSmall: TextUnit = 14.sp
    val titleMedium: TextUnit = 16.sp
    val titleLarge: TextUnit = 18.sp
    val headlineSmall: TextUnit = 18.sp
    val headlineMedium: TextUnit = 20.sp
    val headlineLarge: TextUnit = 24.sp
    val displaySmall: TextUnit = 24.sp
    val displayMedium: TextUnit = 28.sp
    val displayLarge: TextUnit = 32.sp

    val microLineHeight: TextUnit = 14.sp
    val captionLineHeight: TextUnit = 16.sp
    val bodySmallLineHeight: TextUnit = 16.sp
    val bodyMediumLineHeight: TextUnit = 20.sp
    val bodyLargeLineHeight: TextUnit = 24.sp
    val titleSmallLineHeight: TextUnit = 20.sp
    val titleMediumLineHeight: TextUnit = 22.sp
    val titleLargeLineHeight: TextUnit = 28.sp
    val headlineSmallLineHeight: TextUnit = 24.sp
    val headlineMediumLineHeight: TextUnit = 28.sp
    val headlineLargeLineHeight: TextUnit = 32.sp
    val displaySmallLineHeight: TextUnit = 32.sp
    val displayMediumLineHeight: TextUnit = 36.sp
    val displayLargeLineHeight: TextUnit = 40.sp
}

/**
 * Unified Master Tokens object bundling all variable design tokens.
 */
object MavoTokens {
    val Spacing = SpacingTokens
    val Layout = LayoutTokens
    val Shapes = ShapeTokens
    val Icons = IconTokens
    val Dimensions = DimensionTokens
    val TextSizes = TextSizeTokens
    val Elevations = ElevationTokens
}

// ---------------------------------------------------------------------------
// Cross-Platform Color System (60-30-10), spec: color_design_system_specification.md
// 60% Dominant: Soft Off-White #F9F9F6 canvas, elevating light neutrals
// 30% Structural: Jet/Charcoal/Slate blacks for text, icons, dark buttons
// 10% Accent: Electric Lime / Acid Green #A8F542 — one focal action per screen
// Lime always pairs with Jet Black text (#121212), never white.
// ---------------------------------------------------------------------------

private fun isDarkMode(): Boolean = ThemeRuntime.currentTheme.value.isDark

/** Electric Lime accent ramp. 400 = hero CTA, 500 = flow CTA, 600 = pressed/focus.
 * 50/100/700 have dark-mode variants per the dark spec (deep tints, luminous text). */
object Lime {
    val lime50 get() = if (isDarkMode()) Color(0xFF19240D) else Color(0xFFF6FFE6)
    val lime100 get() = if (isDarkMode()) Color(0xFF263B11) else Color(0xFFE7FFB8)
    val lime200 = Color(0xFFD3FF85)
    val lime300 = Color(0xFFBEFF52)
    val lime400 = Color(0xFFA8F542)
    val lime500 = Color(0xFF8CE025)
    val lime600 = Color(0xFF74C119)
    val lime700 get() = if (isDarkMode()) Color(0xFFB5F75E) else Color(0xFF5C9E10)
    val lime800 = Color(0xFF44770B)
    val lime900 = Color(0xFF2C5204)
}

/** Structural deep-black ramp for typography, icons, and utility (dark) actions. */
object Ink {
    val jet = Color(0xFF121212)
    val charcoal = Color(0xFF1A1D20)
    val slate = Color(0xFF2B3035)
    val neutralDark = Color(0xFF495057)
    val muted = Color(0xFF6C757D)
    val darkAccent = Color(0xFF0B0E11)
    val borderDark = Color(0xFF212529)
}

// ponytail: legacy token names kept so existing call sites compile unchanged;
// values now point at the Lime system above. New code should use Lime/Ink/Surface.
object BrandColors {
    val peachPaper get() = Surface.paperBackground
    val peachSurface get() = Surface.card
    val peachDarker get() = Surface.sectionHeaderBg
    val aubergineInk = Color(0xFF121212)
    val mangoPunch get() = Lime.lime400
}

// Accounting status colors remain separate utility tokens paired with text/icons.
// Foregrounds are the spec primaries; badge text uses the darker paired shade
// from the same tint families because the bright primaries fail 4.5:1 on their tints.
object Semantic {
    // Foregrounds stay identical in both modes (developer instruction, DESIGN_SYSTEM.md);
    // only the background tints go theme-aware so banners/pills stay readable on obsidian.
    val success = Color(0xFF198754)
    val successBg get() = if (isDarkMode()) Color(0xFF0F2B1E) else Color(0xFFD1E7DD)
    val error = Color(0xFFDC3545)
    val errorBg get() = if (isDarkMode()) Color(0xFF33161B) else Color(0xFFF8D7DA)
    val warning = Color(0xFF8A6100)
    val warningBg get() = if (isDarkMode()) Color(0xFF2E230E) else Color(0xFFFFF3CD)
    val info = Color(0xFF0D6EFD)
    val infoBg get() = if (isDarkMode()) Color(0xFF152A4A) else Color(0xFFCFE2FF)

    val debit = Color(0xFFDC3545)
    val debitBg get() = errorBg
    val credit = Color(0xFF198754)
    val creditBg get() = successBg

    val balancePositive = Color(0xFF198754)
    val balanceNegative = Color(0xFFDC3545)
    val balanceNeutral = Color(0xFF1A1D20)

    val chartIncome = Color(0xFF198754)
    val chartExpense = Color(0xFFDC3545)
    val chartPending = Color(0xFF8A6100)
    val chartNeutral = Color(0xFF495057)
}

object Surface {
    // 60% Dominant — elevation ladder, theme-aware.
    // Light: Soft Off-White canvas -> white card -> Elev-2 wells -> Elev-3 inputs.
    // Dark (spec): Deep Obsidian canvas -> Elev-1 card -> Elev-2 nested -> Elev-3 inputs,
    // lightness increases with elevation instead of drop shadows.
    val background get() = if (isDarkMode()) Color(0xFF16181D) else Color(0xFFF9F9F6)
    val paperBackground get() = background
    val card get() = if (isDarkMode()) Color(0xFF1F2228) else Color(0xFFFFFFFF)
    val cardBorder get() = if (isDarkMode()) Color(0xFF2E343D) else Color(0xFFDEE2E6)
    val input get() = if (isDarkMode()) Color(0xFF2E343E) else Color(0xFFF1F3F5)
    val inputDisabled get() = if (isDarkMode()) Color(0xFF2E343E) else Color(0xFFE9ECEF)
    // Inactive tint on the charcoal navigation bar/rail (both themes)
    val navInactive get() = if (isDarkMode()) Color(0xFFB9C0C8) else Color(0xFFE9ECEF)
    val inputBorder get() = if (isDarkMode()) Color(0xFF2E343D) else Color(0xFFDEE2E6)
    // Light: lime-600 (lime-200 is <1.5:1 there). Dark: spec lime-200 focus border.
    val inputBorderFocus get() = if (isDarkMode()) Color(0xFFD3FF85) else Color(0xFF74C119)
    val divider get() = if (isDarkMode()) Color(0xFF2E343D) else Color(0xFFDEE2E6)
    val border get() = if (isDarkMode()) Color(0xFF3B424D) else Color(0xFFCED4DA)
    val borderLight get() = if (isDarkMode()) Color(0xFF2E343D) else Color(0xFFDEE2E6)
    val shimmer get() = if (isDarkMode()) Color(0xFF272C33) else Color(0xFFE9ECEF)

    val sectionHeaderBg get() = if (isDarkMode()) Color(0xFF272B33) else Color(0xFFF1F3F5)
    val sectionHeaderText get() = if (isDarkMode()) Color(0xFFD8DBDF) else Color(0xFF1A1D20)
    val tableHeaderText get() = if (isDarkMode()) Color(0xFF868E99) else Color(0xFF495057)
    val tableRowEven get() = if (isDarkMode()) Color(0xFF1F2228) else Color(0xFFFFFFFF)
    val tableRowOdd get() = if (isDarkMode()) Color(0xFF272B33) else Color(0xFFF1F3F5)

    // Lime-tinted surfaces for active/selected states (use sparingly, 10% rule)
    val tinted get() = if (isDarkMode()) Color(0xFF161D13) else Color(0xFFF4F8F0)
    val tintedStrong get() = if (isDarkMode()) Color(0xFF1E2918) else Color(0xFFEBF3E3)

    val shadowDeep get() = if (isDarkMode()) Color(0xFF0B0D0F) else Color(0xFF151515)
}

object TextColors {
    // 30% Structural hierarchy, theme-aware getters.
    val primary get() = if (isDarkMode()) Color(0xFFD8DBDF) else Color(0xFF1A1D20)
    val secondary get() = if (isDarkMode()) Color(0xFF868E99) else Color(0xFF495057)
    val tertiary get() = if (isDarkMode()) Color(0xFF5D646E) else Color(0xFF6C757D)
    val onPrimary get() = if (isDarkMode()) Color(0xFF0E1012) else Color(0xFF121212)
    val onDark get() = if (isDarkMode()) Color(0xFFE3E6EA) else Color(0xFFF9F9F6)
    val disabled get() = if (isDarkMode()) Color(0xFF5D646E) else Color(0xFFADB5BD)
    val label get() = if (isDarkMode()) Color(0xFFB9C0C8) else Color(0xFF2B3035)
}

/**
 * Theme-aware action colours. Utility buttons invert per mode (dark pill with
 * white text in light, light-accent pill with obsidian text in dark — spec
 * §3.3.1); delete buttons keep a dark ground with red text in both modes;
 * progress uses Jet in light and Crisp White in dark.
 */
object ThemeColors {
    val utilityBg get() = if (isDarkMode()) Color(0xFFD8DBDF) else Ink.darkAccent
    val utilityContent get() = if (isDarkMode()) Color(0xFF0E1012) else Color(0xFFFFFFFF)
    // Dark-slate ground with red text in both modes (light mode matches
    // the dark-mode ground): deeper than the Cancel button's section-header
    // grey, lighter than the old near-black ground.
    val deleteBg get() = Color(0xFF39404A)
    val deleteContent get() = Semantic.error
    val progressActive get() = if (isDarkMode()) Color(0xFFE3E6EA) else Ink.jet
    val chipSelectedBg get() = if (isDarkMode()) Color(0xFF2E343E) else Ink.darkAccent
    val chipSelectedContent get() = if (isDarkMode()) Color(0xFFD8DBDF) else Color(0xFFFFFFFF)
}

// Retain CafePalette for backwards compat with components transitioning to BrandColors
object CafePalette {
    val creamBase get() = Surface.paperBackground
    val cardSurface get() = Surface.card
    val coffeeStructure = Color(0xFF121212)
    val espressoDeep = Color(0xFF0B0E11)
    val caramelAccent get() = Lime.lime400
    val caramelGlow get() = Lime.lime500
    val latteParchment get() = Surface.sectionHeaderBg
}

object Badge {
    val saleBg = Color(0xFFD1E7DD)
    val saleText = Color(0xFF146C43)
    val purchaseBg = Color(0xFFF8D7DA)
    val purchaseText = Color(0xFF842029)
    val receiptBg = Color(0xFFFFF3CD)
    val receiptText = Color(0xFF664D03)
    val paymentBg = Color(0xFFF1F3F5)
    val paymentText = Color(0xFF1A1D20)
    val returnBg = Color(0xFFF8D7DA)
    val returnText = Color(0xFF842029)
    val overdueBg = Color(0xFFF8D7DA)
    val overdueText = Color(0xFF842029)
    val partialBg = Color(0xFFFFF3CD)
    val partialText = Color(0xFF664D03)
    val paidBg = Color(0xFFD1E7DD)
    val paidText = Color(0xFF146C43)
}

object ThemeNames {
    const val MAVO = "MAVO"
    const val ZERO = "MAVO"
    const val SAFFRON = "MAVO"
    const val SLATE = "MAVO"
    const val LEDGER = "MAVO"
    const val NIGHT = "MAVO"
}
