package com.mavo.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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

/** False for pre-mounted top-level tabs hidden behind the active tab. */
val LocalTabActive = compositionLocalOf { true }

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
fun rememberDividerWidth(
    key: String,
    initialDp: Float
): androidx.compose.runtime.MutableFloatState {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(DIVIDER_PREFS, android.content.Context.MODE_PRIVATE)
    }
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    return remember(key, prefs) {
        val stored = prefs.getFloat(key, initialDp)
        // A width saved on a wider window must not exceed this window.
        val maxDp = (config.screenWidthDp - 280).coerceAtLeast(320).toFloat()
        val clamped = if (stored.isFinite()) stored.coerceIn(200f, maxDp) else initialDp
        androidx.compose.runtime.mutableFloatStateOf(clamped)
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

/**
 * Clean Mavo Navigation Bar: Floating Pill Design with 24dp bottom spacing,
 * single translating selection indicator, and smooth button scale motion.
 */
@Composable
fun AdaptiveNavigationBar(
    destinations: List<AppNavigationDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    usePadding: Boolean = true,
    // Tablet portrait: taller bar with bigger icons/labels (phone default off).
    large: Boolean = false
) {
    val itemHeight = if (large) 64.dp else 52.dp
    val navIconSize = if (large) 30.dp else IconTokens.medium
    val navLabelSize = if (large) TextSizeTokens.bodyMedium else TextSizeTokens.caption
    if (destinations.isEmpty()) return
    val selectedIndex = remember(currentRoute, destinations) {
        destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    }
    // Same springs as SegmentedTabs: the indicator slides with the shared
    // nav spring (still animated when the in-app Animations toggle is off,
    // snapped only when system animations are disabled, stiffer under
    // reduced motion).
    val motionPrefs = rememberPremiumMotionPrefs()

    Box(
        modifier = if (usePadding) {
            modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .padding(horizontal = 24.dp)
                .padding(bottom = 8.dp)
        } else {
            modifier.background(Color.Transparent)
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 3.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Surface.shadowDeep.copy(alpha = 0.08f),
                    spotColor = Surface.shadowDeep.copy(alpha = 0.10f)
                )
                .clip(CircleShape)
                .background(Ink.borderDark)
                .border(DimensionTokens.borderThin, Ink.slate, CircleShape)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            val count = destinations.size
            val itemWidth = this.maxWidth / count
            // Wider white selection indicator with a clean 4dp gap top & bottom
            val indicatorWidth = (itemWidth - 4.dp).coerceAtLeast(32.dp)
            val indicatorHeight = itemHeight
            // Float-index animation, exactly like SegmentedTabs
            val indicatorIndex by animateFloatAsState(
                targetValue = selectedIndex.toFloat(),
                animationSpec = premiumNavSpringSpec(motionPrefs),
                label = "nav_indicator_index"
            )

            // Outer ends (Home and More) imitate pill circle caps; middle tabs are squerical
            val pillRadius = if (large) 28.dp else 24.dp
            val squareRadius = if (large) 16.dp else 12.dp

            val startProgress = (1f - indicatorIndex.coerceIn(0f, 1f))
            val startCornerRadius = squareRadius + (pillRadius - squareRadius) * startProgress

            val lastIndex = (count - 1).toFloat().coerceAtLeast(1f)
            val endProgress = (indicatorIndex - (lastIndex - 1f)).coerceIn(0f, 1f)
            val endCornerRadius = squareRadius + (pillRadius - squareRadius) * endProgress

            Box(
                modifier = Modifier
                    .offset(
                        x = itemWidth * indicatorIndex + (itemWidth - indicatorWidth) / 2,
                        y = 0.dp
                    )
                    .width(indicatorWidth)
                    .height(indicatorHeight)
                    .clip(
                        RoundedCornerShape(
                            topStart = startCornerRadius,
                            bottomStart = startCornerRadius,
                            topEnd = endCornerRadius,
                            bottomEnd = endCornerRadius
                        )
                    )
                    .background(Color.White)
            )

            // Navigation items layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val iconColor by animateColorAsState(
                        targetValue = if (selected) Ink.jet else Surface.navInactive,
                        animationSpec = tween(durationMillis = 200),
                        label = "nav_icon_color"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Ink.jet else Surface.navInactive,
                        animationSpec = tween(durationMillis = 200),
                        label = "nav_text_color"
                    )
                    // Selected-item pop, same as the rail: uses the nav spring
                    // (not premiumSpringSpec) so it still animates in settle
                    // mode, exactly like the sliding SegmentedTabs pill.
                    val itemScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = premiumNavSpringSpec(motionPrefs),
                        label = "nav_item_scale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(itemHeight)
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .pressScale(interactionSource = interactionSource)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (!selected) onNavigate(destination.route)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                                tint = iconColor,
                                modifier = Modifier.size(navIconSize)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = destination.label,
                                fontSize = navLabelSize,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdaptiveNavigationRail(
    destinations: List<AppNavigationDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    // Phone landscape: same pill, squeezed to fit a ~411dp-tall viewport.
    compact: Boolean = false
) {
    if (destinations.isEmpty()) return
    val selectedIndex = remember(currentRoute, destinations) {
        destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    }
    // Same shared springs as the bottom bar / SegmentedTabs (see above).
    val motionPrefs = rememberPremiumMotionPrefs()

    // Floating vertical pill (the bottom bar rotated): dark pill container,
    // white selected segment, no create button (Create lives on the
    // dashboard quick actions / screen FABs). Search sits separately below.
    // Compact (phone landscape): the container itself is squarish
    // (24dp corners) to match the squarish selection segment.
    val containerShape = if (compact) RoundedCornerShape(24.dp) else RoundedCornerShape(999.dp)
    Column(
        modifier = modifier
            .clip(containerShape)
            .background(Ink.borderDark)
            .border(DimensionTokens.borderThin, Ink.slate, containerShape)
            .padding(
                horizontal = if (compact) 8.dp else 8.dp,
                vertical = if (compact) 8.dp else 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val itemHeight = if (compact) 54.dp else 88.dp
        val spacing = if (compact) 4.dp else 6.dp
        Box {
            val indicatorIndex by animateFloatAsState(
                targetValue = selectedIndex.toFloat(),
                animationSpec = premiumNavSpringSpec(motionPrefs),
                label = "rail_indicator_index"
            )

            // Squarish indicator matching the bottom bar: finite corner
            // radii on a near-square block centred on the item column.
            val indicatorWidth = if (compact) 54.dp else 60.dp
            val indicatorHeight = itemHeight - if (compact) 8.dp else 20.dp
            Box(
                modifier = Modifier
                    // Centred on the item column: (58-54)/2 compact, (72-60)/2 regular.
                    .offset(
                        x = if (compact) 2.dp else 6.dp,
                        y = (itemHeight + spacing) * indicatorIndex + (itemHeight - indicatorHeight) / 2
                    )
                    .width(indicatorWidth)
                    .height(indicatorHeight)
                    .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
                    .background(Color.White)
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                destinations.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        // Nav spring: animates even when the Animations toggle
                        // is off, like the sliding SegmentedTabs pill.
                        animationSpec = premiumNavSpringSpec(motionPrefs),
                        label = "rail_item_scale"
                    )
                    val iconColor by animateColorAsState(
                        targetValue = if (selected) Ink.jet else Surface.navInactive,
                        animationSpec = tween(durationMillis = 200),
                        label = "rail_icon_color"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Ink.jet else Surface.navInactive,
                        animationSpec = tween(durationMillis = 200),
                        label = "rail_text_color"
                    )

                    Box(
                        modifier = Modifier
                            .width(if (compact) 58.dp else 72.dp)
                            .height(itemHeight)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!selected) onNavigate(destination.route)
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                                tint = iconColor,
                                modifier = Modifier.size(if (compact) 24.dp else 30.dp)
                            )
                            Spacer(modifier = Modifier.height(LayoutTokens.micro))
                            Text(
                                text = destination.label,
                                fontSize = if (compact) TextSizeTokens.caption else TextSizeTokens.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}
