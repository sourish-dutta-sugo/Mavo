package com.mavo.app.ui

import android.app.Application
import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.composables.icons.lucide.*
import com.mavo.app.R
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
            name = ThemeNames.MAVO,
            backgroundPrimary = Color(0xFFF9F9F6),
            backgroundSecondary = Color(0xFFFFFFFF),
            backgroundTertiary = Color(0xFFF1F3F5),
            accentPrimary = Color(0xFF8CE025),
            accentLight = Color(0xFFE7FFB8),
            textPrimary = Color(0xFF1A1D20),
            textSecondary = Color(0xFF495057),
            textTertiary = Color(0xFF6C757D),
            statusBarColor = Color(0xFFF9F9F6),
            statusBarDarkIcons = true
        )

        // Dark-mode twin (same MAJOR scheme, inverted neutrals per dark spec).
        // Selected only via the Appearance toggle, never via legacy theme names.
        val DARK = AppTheme(
            name = ThemeNames.MAVO,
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

        val ZERO = MAVO
        val SAFFRON = MAVO
        val SLATE = MAVO
        val LEDGER = MAVO
        val NIGHT = MAVO

        fun fromName(themeName: String): AppTheme = MAVO

        fun forMode(dark: Boolean): AppTheme = if (dark) DARK else MAVO
    }
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.MAVO }
val LocalMavoSpacing = staticCompositionLocalOf { SpacingTokens }
val LocalMavoShapes = staticCompositionLocalOf { ShapeTokens }
val LocalMavoIcons = staticCompositionLocalOf { IconTokens }
val LocalMavoDimensions = staticCompositionLocalOf { DimensionTokens }
val LocalMavoTextSizes = staticCompositionLocalOf { TextSizeTokens }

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

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            prefs.edit().putString("selected_theme", AppTheme.MAVO.name).apply()
            val modeTheme = AppTheme.forMode(prefs.getBoolean("dark_mode", false))
            ThemeRuntime.currentTheme.value = modeTheme
            _currentTheme.value = modeTheme
        }
    }

    fun setTheme(themeName: String) {
        setTheme(AppTheme.MAVO)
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
            error = Color(0xFFDC3545),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF8D7DA),
            onErrorContainer = Color(0xFF842029),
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
            error = Color(0xFFDC3545),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF8D7DA),
            onErrorContainer = Color(0xFF842029),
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
        LocalMavoSpacing provides SpacingTokens,
        LocalMavoShapes provides ShapeTokens,
        LocalMavoIcons provides IconTokens,
        LocalMavoDimensions provides DimensionTokens,
        LocalMavoTextSizes provides TextSizeTokens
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
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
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
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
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
