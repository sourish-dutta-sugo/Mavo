package com.mavo.app.ui

import android.app.Application
import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.BadgePercent
import com.composables.icons.lucide.Banknote
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Building2
import com.composables.icons.lucide.Calculator
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Filter
import com.composables.icons.lucide.Github
import com.composables.icons.lucide.Hash
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.History
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Linkedin
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.composables.icons.lucide.Map
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Paperclip
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Percent
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Printer
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.ScrollText
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.User
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Zap
import com.mavo.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppTheme(
    val name: String,
    val backgroundPrimary: Color,
    val backgroundSecondary: Color,
    val backgroundTertiary: Color,
    val accentPrimary: Color,
    val accentLight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val statusBarColor: Color,
    val statusBarDarkIcons: Boolean,
    val isDark: Boolean = false
) {
    companion object {
        // Cross-Platform 60:30:10 Single Canonical Theme (Electric Lime)
        // 60% Soft Off-White canvas (#F9F9F6), elev-1 card (#F8F9FA), elev-2 (#F1F3F5)
        // 30% Structural Deep Blacks (#1A1D20 headings, #2B3035 body, #121212 icons)
        // 10% Electric Lime: primary = lime-500 flow CTA (#8CE025);
        //     hero creation FABs use lime-400 (#A8F542) via Lime.lime400.
        val MAVO = AppTheme(
            name = "MAVO",
            backgroundPrimary = Color(0xFFF9F9F6),
            backgroundSecondary = Color(0xFFFFFFFF),
            backgroundTertiary = Color(0xFFF1F3F5),
            accentPrimary = Color(0xFF8CE025),
            accentLight = Color(0xFFE7FFB8),
            textPrimary = Color(0xFF1A1D20),
            textSecondary = Color(0xFF495057),
            textTertiary = Color(0xFF5C636A),
            statusBarColor = Color(0xFFF9F9F6),
            statusBarDarkIcons = true
        )

        // Dark-mode twin (same MAJOR scheme, inverted neutrals per dark spec).
        // Selected only via the Appearance toggle, never via legacy theme names.
        val DARK = AppTheme(
            name = "MAVO",
            // One shade step lighter than pure-black obsidian (canvas reads
            // as deep charcoal, not a black hole); whites dimmed one step
            // so text sits with the background instead of shouting.
            backgroundPrimary = Color(0xFF16181D),
            backgroundSecondary = Color(0xFF1F2228),
            backgroundTertiary = Color(0xFF272B33),
            accentPrimary = Color(0xFF8CE025),
            accentLight = Color(0xFF263B11),
            textPrimary = Color(0xFFD8DBDF),
            textSecondary = Color(0xFF868E99),
            textTertiary = Color(0xFF5D646E),
            statusBarColor = Color(0xFF16181D),
            statusBarDarkIcons = false,
            isDark = true
        )

        fun forMode(dark: Boolean): AppTheme = if (dark) DARK else MAVO
    }
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.MAVO }

object ThemeRuntime {
    val currentTheme = mutableStateOf(AppTheme.MAVO)
}

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("app_theme_prefs", Context.MODE_PRIVATE)

    private val _currentTheme = MutableStateFlow(loadTheme())
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()

    private fun loadTheme(): AppTheme {
        val dark = prefs.getBoolean("dark_mode", false)
        val theme = AppTheme.forMode(dark)
        ThemeRuntime.currentTheme.value = theme
        return theme
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch {
            prefs.edit().putBoolean("dark_mode", dark).apply()
            // ThemeRuntime (read by design tokens) is deliberately NOT flipped
            // here: MainActivity flips it as the circular reveal from the
            // toggle runs under the content.
            _currentTheme.value = AppTheme.forMode(dark)
        }
    }
}

@Composable
fun MavoTheme(
    appTheme: AppTheme = LocalAppTheme.current,
    content: @Composable () -> Unit
) {
    val colorScheme = if (appTheme.isDark) {
        darkColorScheme(
            primary = appTheme.accentPrimary,
            onPrimary = Color(0xFF0E1012),
            primaryContainer = appTheme.accentLight,
            onPrimaryContainer = Color(0xFFB5F75E),
            secondary = Color(0xFFD8DBDF),
            onSecondary = Color(0xFF0E1012),
            secondaryContainer = Color(0xFF272B33),
            onSecondaryContainer = Color(0xFFD8DBDF),
            tertiary = Color(0xFFB5F75E),
            onTertiary = Color(0xFF0E1012),
            tertiaryContainer = Color(0xFF1E2918),
            onTertiaryContainer = Color(0xFFD3FF85),
            background = appTheme.backgroundPrimary,
            onBackground = appTheme.textPrimary,
            surface = appTheme.backgroundSecondary,
            onSurface = appTheme.textPrimary,
            surfaceVariant = appTheme.backgroundTertiary,
            onSurfaceVariant = appTheme.textSecondary,
            surfaceContainerLowest = Color(0xFF1F2228),
            surfaceContainerLow = Color(0xFF16181D),
            surfaceContainer = Color(0xFF1F2228),
            surfaceContainerHigh = Color(0xFF272B33),
            surfaceContainerHighest = Color(0xFF30363F),
            surfaceBright = Color(0xFF1F2228),
            surfaceDim = Color(0xFF16181D),
            surfaceTint = appTheme.backgroundSecondary,
            outline = Color(0xFF3B424D),
            outlineVariant = Color(0xFF2E343D),
            error = Warning.red,
            onError = Warning.onRed,
            errorContainer = Warning.red,
            onErrorContainer = Warning.onRed,
            scrim = Color(0xFF0B0D0F),
            inverseSurface = Color(0xFFE3E6EA),
            inverseOnSurface = Color(0xFF121212),
            inversePrimary = Color(0xFFA8F542)
        )
    } else {
        lightColorScheme(
            primary = appTheme.accentPrimary,              // Lime-500 flow CTA
            onPrimary = Color(0xFF121212),                 // Jet on Lime — never white
            primaryContainer = appTheme.accentLight,       // Lime-100
            onPrimaryContainer = Color(0xFF2C5204),        // Lime-900
            secondary = Color(0xFF0B0E11),                 // Dark Accent utility actions
            onSecondary = Color(0xFFF9F9F6),
            secondaryContainer = Color(0xFFF1F3F5),        // Elev-2 tonal fills / selected chips base
            onSecondaryContainer = Color(0xFF121212),
            tertiary = Color(0xFF5C9E10),                  // Lime-700 links & icons on light
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFEBF3E3),         // Neutral Tint 100
            onTertiaryContainer = Color(0xFF2C5204),
            background = appTheme.backgroundPrimary,       // 60% Soft Off-White
            onBackground = appTheme.textPrimary,           // Charcoal headings
            surface = appTheme.backgroundSecondary,        // Elev-1 cards
            onSurface = appTheme.textPrimary,
            surfaceVariant = appTheme.backgroundTertiary,  // Elev-2 nested panels
            onSurfaceVariant = appTheme.textSecondary,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF9F9F6),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFF1F3F5),
            surfaceContainerHighest = Color(0xFFE9ECEF),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFF9F9F6),
            surfaceTint = appTheme.backgroundSecondary,    // kill lime tonal tint on elevation
            outline = Color(0xFFCED4DA),                   // Border Subtle
            outlineVariant = Color(0xFFDEE2E6),            // Border Light
            error = Warning.red,
            onError = Warning.onRed,
            errorContainer = Warning.red,
            onErrorContainer = Warning.onRed,
            scrim = Color(0xFF121212),
            inverseSurface = Color(0xFF121212),
            inverseOnSurface = Color(0xFFF9F9F6),
            inversePrimary = Color(0xFFA8F542)
        )
    }

    // One UI shape scale for components that take the Material shape (cards,
    // dialogs, menus) instead of ShapeTokens directly.
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(ShapeTokens.xs),
        small = RoundedCornerShape(ShapeTokens.small),
        medium = RoundedCornerShape(ShapeTokens.cardRadius),
        large = RoundedCornerShape(ShapeTokens.xl),
        extraLarge = RoundedCornerShape(ShapeTokens.xxl)
    )

    CompositionLocalProvider(
        LocalAppTheme provides appTheme,
        // Every Material 3 component (icon buttons, chips, tabs, switches)
        // gets a touch target of at least 48dp — larger than the 44dp
        // platform minimum, and independent of the glyph size inside it.
        LocalMinimumInteractiveComponentSize provides DimensionTokens.minTouchTarget
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}

object MavoTextFieldDefaults {
    @Composable
    fun colors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = AppColors.textPrimary,
        unfocusedTextColor = AppColors.textPrimary,
        focusedContainerColor = Surface.input,
        unfocusedContainerColor = Surface.input,
        disabledContainerColor = Surface.inputDisabled,
        focusedBorderColor = Surface.inputBorderFocus,
        unfocusedBorderColor = Surface.inputBorder,
        disabledBorderColor = Surface.inputBorder,
        focusedLabelColor = AppColors.textPrimary,
        unfocusedLabelColor = AppColors.textSecondary,
        focusedPlaceholderColor = AppColors.textTertiary,
        unfocusedPlaceholderColor = AppColors.textTertiary,
        cursorColor = AppColors.primaryText,
        errorBorderColor = Semantic.error,
        errorLabelColor = Semantic.error,
        errorCursorColor = Semantic.error
    )
}

@Composable
fun mavoInputColors(): TextFieldColors = MavoTextFieldDefaults.colors()

/**
 * Spacing and gap design tokens for consistent component layouts.
 * Change values here to update spacing, gaps, and margins globally.
 *
 * 8pt spacing theory (single scale for the whole app):
 * - Every margin, padding and gap is a multiple of 8: 8 / 16 / 24 / 32 / 48.
 * - 8dp inside a group (related elements), 24dp between groups.
 * - ONE outer screen margin (16dp) so every surface lines up on the same edge.
 * - Cards get equal padding on every side (16dp).
 * - Primary actions sit low / large for thumbs; touch targets >= 48dp
 *   (see DimensionTokens.minTouchTarget — the target, not the icon glyph).
 * Only exception: [hairline] 1dp, used for borders, never for spacing.
 */
object LayoutTokens {
    val hairline: Dp = 1.dp
    val micro: Dp = 8.dp
    val small: Dp = 8.dp
    val medium: Dp = 16.dp
    val large: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 48.dp
    val minTouchTarget: Dp = 48.dp

    val paneGap: Dp = 24.dp
    val compactPaneGap: Dp = 16.dp

    val screenPadding: Dp = 16.dp
    val cardPadding: Dp = 16.dp
    val cardCompactPadding: Dp = 16.dp
    val cardGap: Dp = 24.dp
    val itemGap: Dp = 8.dp
    val iconGap: Dp = 8.dp
    val rowGap: Dp = 8.dp
    val sectionGap: Dp = 24.dp
    val dialogPadding: Dp = 16.dp
}

/**
 * Corner radii and shape design tokens. Radii sit on the same 8pt grid
 * as spacing (8 / 16 / 24 / 32, plus fully-rounded pills).
 * Concentric rule: inner radius = outer radius − padding, so nested
 * corners stay parallel — card 24 with 16 padding → inner 8 ([xs]);
 * dialog/sheet 32 with 16 padding → inner 16 ([inputRadius]).
 * Pressable controls (buttons, chips, nav indicators) are pills.
 */
object ShapeTokens {
    val none: Dp = 0.dp
    val xs: Dp = 8.dp
    val small: Dp = 8.dp
    val medium: Dp = 16.dp
    val navItem: Dp = 999.dp
    val large: Dp = 24.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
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
 * Primary controls are 56dp (One UI / Material large-button height).
 * Every interactive element has a touch target of at least 48dp —
 * the target is the full tappable area (and takes the component's own
 * shape), never just the icon glyph inside it.
 */
object DimensionTokens {
    val borderThin: Dp = 1.dp
    val borderThick: Dp = 2.dp
    val buttonHeightSmall: Dp = 48.dp
    val buttonHeightMedium: Dp = 48.dp
    val buttonHeightLarge: Dp = 56.dp
    val buttonHeightHero: Dp = 64.dp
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
 * Type scale grows by a fixed ratio of 1.25 per step:
 * 10 → 13 → 16 → 20 → 25 → 31 → 39 sp (rounded).
 * Line height is ~1.5× the font size at every step.
 * Body text colours elsewhere in this file meet WCAG AA 4.5:1.
 */
object TextSizeTokens {
    val micro: TextUnit = 10.sp
    val caption: TextUnit = 13.sp
    val bodySmall: TextUnit = 13.sp
    val bodyMedium: TextUnit = 16.sp
    val bodyLarge: TextUnit = 16.sp
    val titleSmall: TextUnit = 16.sp
    val titleMedium: TextUnit = 20.sp
    val titleLarge: TextUnit = 20.sp
    val headlineSmall: TextUnit = 20.sp
    val headlineMedium: TextUnit = 25.sp
    val headlineLarge: TextUnit = 25.sp
    val displaySmall: TextUnit = 31.sp
    val displayMedium: TextUnit = 31.sp
    val displayLarge: TextUnit = 39.sp

    val microLineHeight: TextUnit = 15.sp
    val captionLineHeight: TextUnit = 20.sp
    val bodySmallLineHeight: TextUnit = 20.sp
    val bodyMediumLineHeight: TextUnit = 24.sp
    val bodyLargeLineHeight: TextUnit = 24.sp
    val titleSmallLineHeight: TextUnit = 24.sp
    val titleMediumLineHeight: TextUnit = 30.sp
    val titleLargeLineHeight: TextUnit = 30.sp
    val headlineSmallLineHeight: TextUnit = 30.sp
    val headlineMediumLineHeight: TextUnit = 38.sp
    val headlineLargeLineHeight: TextUnit = 38.sp
    val displaySmallLineHeight: TextUnit = 47.sp
    val displayMediumLineHeight: TextUnit = 47.sp
    val displayLargeLineHeight: TextUnit = 59.sp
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
    val muted = Color(0xFF5C636A)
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

/**
 * The only non-neutral hues allowed in the app: one solid colour per warning
 * level. No light/dark variants, no tints, no extra shades — the same solid
 * value is used everywhere, in both themes.
 *
 * - [red]    proper red     (error / danger / negative)
 * - [yellow] darker yellow  (warning / pending / attention)
 * - [green]  proper green   (success / positive / paid)
 *
 * Each fill pairs with a fixed readable foreground ([onRed] / [onYellow] /
 * [onGreen]); the warning colours are never used as a background without it.
 */
object Warning {
    val red = Color(0xFFD32F2F)
    val yellow = Color(0xFFB8860B)
    val green = Color(0xFF2E7D32)

    val onRed = Color(0xFFFFFFFF)
    val onYellow = Color(0xFF000000)
    val onGreen = Color(0xFFFFFFFF)
}

// Accounting status colors: one solid warning colour each, always paired with
// a neutral (white/black shade) background so text and icons stay readable in
// both themes. No tinted backgrounds and no per-mode shade variants.
object Semantic {
    val success get() = Warning.green
    val successBg get() = Surface.sectionHeaderBg
    val error get() = Warning.red
    val errorBg get() = Surface.sectionHeaderBg
    val warning get() = Warning.yellow
    val warningBg get() = Surface.sectionHeaderBg
    val info get() = Lime.lime700
    val infoBg get() = Surface.tintedStrong

    val debit get() = error
    val debitBg get() = errorBg
    val credit get() = success
    val creditBg get() = successBg

    val balancePositive get() = success
    val balanceNegative get() = error
    val balanceNeutral get() = TextColors.primary

    val chartIncome get() = success
    val chartExpense get() = error
    val chartPending get() = warning
    val chartNeutral get() = TextColors.secondary
}

/**
 * Centralized overlay, scrim, and print-ticket tokens so zero inline hex colors
 * live outside Theme.kt.
 */
object OverlayTokens {
    val darkScrimTop = Color(0xFF0A0A0E)
    val darkScrimMid = Color(0xFF14141A)
    val backupButtonBg = Color(0xFF16181D)
    val backupButtonContent = Color(0xFFFFFFFF)
    val ticketMutedLight = Color(0xFF666666)
    val onAccentDark = Color(0xFF121212)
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
    val tertiary get() = if (isDarkMode()) Color(0xFF9AA2AC) else Color(0xFF5C636A)
    val onPrimary get() = if (isDarkMode()) Color(0xFF0E1012) else Color(0xFF121212)
    val onDark get() = if (isDarkMode()) Color(0xFFE3E6EA) else Color(0xFFF9F9F6)
    val disabled get() = if (isDarkMode()) Color(0xFF9AA2AC) else Color(0xFFADB5BD)
    val label get() = if (isDarkMode()) Color(0xFFB9C0C8) else Color(0xFF2B3035)
}

/**
 * Theme-aware action colours. Utility buttons invert per mode (dark pill with
 * white text in light, light-accent pill with obsidian text in dark — spec
 * §3.3.1); delete buttons use the solid warning red with white content;
 * progress uses Jet in light and Crisp White in dark.
 */
object ThemeColors {
    val utilityBg get() = if (isDarkMode()) Color(0xFFD8DBDF) else Ink.darkAccent
    val utilityContent get() = if (isDarkMode()) Color(0xFF0E1012) else Color(0xFFFFFFFF)

    // Solid warning red ground with white content: the one red, no shades.
    val deleteBg get() = Warning.red
    val deleteContent get() = Warning.onRed
    val progressActive get() = if (isDarkMode()) Color(0xFFE3E6EA) else Ink.jet
    val chipSelectedBg get() = if (isDarkMode()) Color(0xFF2E343E) else Ink.darkAccent
    val chipSelectedContent get() = if (isDarkMode()) Color(0xFFD8DBDF) else Color(0xFFFFFFFF)
}

// Neutral chip ground + one solid warning colour for the label. The colour is
// never duplicated into a background tint, so a badge text token also reads
// correctly when used on its own over a neutral surface.
object Badge {
    private val chipBg get() = Surface.sectionHeaderBg

    val saleBg get() = chipBg
    val saleText get() = Warning.green
    val purchaseBg get() = chipBg
    val purchaseText get() = Warning.red
    val receiptBg get() = chipBg
    val receiptText get() = Warning.yellow
    val paymentBg get() = chipBg
    val paymentText get() = TextColors.primary
    val returnBg get() = chipBg
    val returnText get() = Warning.red
    val overdueBg get() = chipBg
    val overdueText get() = Warning.red
    val partialBg get() = chipBg
    val partialText get() = Warning.yellow
    val paidBg get() = chipBg
    val paidText get() = Warning.green
}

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

    // KPI amount colours: the same solid warning colours in both themes.
    val kpiPositive get() = success
    val kpiNegative get() = error
    val kpiWarning get() = warning
    val kpiCash get() = TextColors.primary
    val kpiBank get() = TextColors.secondary

    // Filled-container accent (buttons, FABs, tracks): Lime-500 flow CTA.
    // For text/icons/links on light surfaces use primaryText (Lime-700) —
    // Lime-400/500 as text on the off-white canvas fall below 2:1 contrast.
    val primary get() = theme.accentPrimary
    val primaryDark get() = Color(0xFF44770B)
    val primaryLight get() = theme.accentLight
    val primaryText get() = if (theme.isDark) Color(0xFFB5F75E) else Color(0xFF44770B)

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

object AppIcons {
    val Home: ImageVector get() = Lucide.House
    val Vouchers: ImageVector get() = Lucide.ReceiptText
    val Parties: ImageVector get() = Lucide.Users
    val Settings: ImageVector get() = Lucide.Settings
    val Add: ImageVector get() = Lucide.Plus
    val Moon: ImageVector get() = Lucide.Moon
    val Sun: ImageVector get() = Lucide.Sun
    val Bolt: ImageVector get() = Lucide.Zap
    val Back: ImageVector get() = Lucide.ArrowLeft
    val Clear: ImageVector get() = Lucide.X
    val User: ImageVector get() = Lucide.User
    val Check: ImageVector get() = Lucide.Check
    val Search: ImageVector get() = Lucide.Search
    val ShoppingCart: ImageVector get() = Lucide.ShoppingCart
    val Remove: ImageVector get() = Lucide.Minus
    val PointOfSale: ImageVector get() = Lucide.ShoppingCart
    val Close: ImageVector get() = Lucide.X
    val Edit: ImageVector get() = Lucide.Pencil
    val ChevronDown: ImageVector get() = Lucide.ChevronDown
    val BookOpen: ImageVector get() = Lucide.BookOpen
    val ReceiptLong: ImageVector get() = Lucide.Receipt
    val Tag: ImageVector get() = Lucide.Tag
    val Items: ImageVector get() = Lucide.Package
    val CheckCircle: ImageVector get() = Lucide.CircleCheck
    val Error: ImageVector get() = Lucide.CircleAlert
    val AddPhoto: ImageVector get() = Lucide.ImagePlus
    val Image: ImageVector get() = Lucide.Image
    val FilePdf: ImageVector get() = Lucide.FileText
    val Warning: ImageVector get() = Lucide.TriangleAlert
    val Delete: ImageVector get() = Lucide.Trash2
    val ClipboardText: ImageVector get() = Lucide.ClipboardList
    val Share: ImageVector get() = Lucide.Share2
    val Print: ImageVector get() = Lucide.Printer
    val MoreHoriz: ImageVector get() = Lucide.EllipsisVertical
    val RequestQuote: ImageVector get() = Lucide.FileText
    val ArrowsLeftRight: ImageVector get() = Lucide.ArrowLeftRight
    val Truck: ImageVector get() = Lucide.Truck
    val Money: ImageVector get() = Lucide.Banknote
    val Description: ImageVector get() = Lucide.FileText
    val Card: ImageVector get() = Lucide.CreditCard
    val Lock: ImageVector get() = Lucide.Lock
    val Store: ImageVector get() = Lucide.Store
    val Download: ImageVector get() = Lucide.Download
    val Calendar: ImageVector get() = Lucide.Calendar
    val Paperclip: ImageVector get() = Lucide.Paperclip
    val Upload: ImageVector get() = Lucide.Upload
    val ArrowDown: ImageVector get() = Lucide.ArrowDown
    val ArrowUp: ImageVector get() = Lucide.ArrowUp
    val Notification: ImageVector get() = Lucide.Bell
    val Email: ImageVector get() = Lucide.Mail

    val Phone: ImageVector get() = Lucide.Phone
    val Location: ImageVector get() = Lucide.MapPin
    val Business: ImageVector get() = Lucide.Building2
    val Receipt: ImageVector get() = Lucide.Receipt
    val Calculator: ImageVector get() = Lucide.Calculator
    val CurrencyRupee: ImageVector get() = Lucide.IndianRupee
    val Clock: ImageVector get() = Lucide.Clock
    val Wallet: ImageVector get() = Lucide.Wallet
    val Hash: ImageVector get() = Lucide.Hash
    val Map: ImageVector get() = Lucide.Map
    val ArrowRight: ImageVector get() = Lucide.ArrowRight
    val Refresh: ImageVector get() = Lucide.RefreshCw
    val Send: ImageVector get() = Lucide.Send
    val ChevronRight: ImageVector get() = Lucide.ChevronRight
    val History: ImageVector get() = Lucide.History
    val CalendarMonth: ImageVector get() = Lucide.CalendarDays
    val Database: ImageVector get() = Lucide.Database
    val Info: ImageVector get() = Lucide.Info
    val ChartLine: ImageVector get() = Lucide.TrendingUp
    val ChartBar: ImageVector get() = Lucide.ChartColumn
    val Bank: ImageVector get() = Lucide.Landmark
    val Percent: ImageVector get() = Lucide.Percent
    val Sale: ImageVector get() = Lucide.BadgePercent
    val Purchase: ImageVector get() = Lucide.ShoppingBag
    val Filter: ImageVector get() = Lucide.Filter
    val Sort: ImageVector get() = Lucide.ArrowUpDown
    val ArrowDownward: ImageVector get() = Lucide.ArrowDown
    val ArrowUpward: ImageVector get() = Lucide.ArrowUp
    val Shield: ImageVector get() = Lucide.Shield
    val ScrollText: ImageVector get() = Lucide.ScrollText
    val Github: ImageVector get() = Lucide.Github
    val Linkedin: ImageVector get() = Lucide.Linkedin
    val Heart: ImageVector get() = Lucide.Heart
}

// SamsungOne-like pairing, bundled as static TTFs in res/font so type renders
// identically offline and on first frame (downloadable Google Fonts silently
// fell back to the device system font on some devices):
// Manrope (geometric, open apertures) carries display and headings;
// Inter carries body, labels, inputs and figures with tabular numerals.
val ManropeFontFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val NumericFontFamily = InterFontFamily

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 39.sp,
        lineHeight = 59.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 47.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 47.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 25.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)

val TextDark @Composable get() = AppColors.textPrimary
val TextGray @Composable get() = AppColors.textSecondary
val TextHint @Composable get() = AppColors.textTertiary

@Composable
fun darkDropdownItemColors(): MenuItemColors = MenuDefaults.itemColors(
    textColor = AppColors.textPrimary,
    leadingIconColor = AppColors.textPrimary,
    trailingIconColor = AppColors.textPrimary,
    disabledTextColor = AppColors.textTertiary
)
