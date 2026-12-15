package com.mavo.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass

@Immutable
data class AppNavigationDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val LocalAppWindowSizeClass = staticCompositionLocalOf {
    WindowWidthSizeClass.Compact
}

/**
 * True only when the tablet screen implementations should be used: a
 * tablet-class device (smallest width >= 600dp) shown in a non-compact
 * window. A phone in landscape is Expanded-width but its smallest width
 * is ~411dp, so it must stay on the phone screens (phone spacing/sizing);
 * a narrow split-screen pane on a tablet likewise stays phone.
 */
val LocalUseTabletScreens = staticCompositionLocalOf { false }

// Window at least medium width. NOTE: no longer used to pick screens or
// navigation - that follows LocalUseTabletScreens (device class), so a
// phone in landscape (Expanded window, ~411dp smallest width) stays phone.
// Kept as a pure window-width helper (covered by AdaptiveLayoutTest).
fun WindowWidthSizeClass.usesNavigationRail(): Boolean =
    this != WindowWidthSizeClass.Compact

fun WindowWidthSizeClass.usesTwoPaneLayout(): Boolean =
    this == WindowWidthSizeClass.Expanded

fun WindowWidthSizeClass.dashboardMaxWidthDp(): Int? = when (this) {
    WindowWidthSizeClass.Compact -> null
    WindowWidthSizeClass.Medium -> 960
    else -> 1280
}

/**
 * Persisted landscape divider widths: a dragged divider position survives
 * navigation, rotation and app restart until the user drags it again.
 * Stored in plain SharedPreferences (no async write race on drag end).
 */
private const val DIVIDER_PREFS = "tablet_prefs"

@Composable
fun rememberDividerWidth(key: String, initialDp: Float): androidx.compose.runtime.MutableFloatState {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(DIVIDER_PREFS, android.content.Context.MODE_PRIVATE)
    }
    return remember(key, prefs) {
        androidx.compose.runtime.mutableFloatStateOf(prefs.getFloat(key, initialDp))
    }
}

fun saveDividerWidth(
    context: android.content.Context,
    key: String,
    valueDp: Float
) {
    context.getSharedPreferences(DIVIDER_PREFS, android.content.Context.MODE_PRIVATE)
        .edit().putFloat(key, valueDp).apply()
}

