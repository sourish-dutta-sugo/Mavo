package com.mavo.app.ui.theme

import android.app.Application
import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
