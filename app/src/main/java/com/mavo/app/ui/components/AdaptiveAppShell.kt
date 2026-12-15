package com.mavo.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.mavo.app.ui.theme.AppIcons
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mavo.app.ui.AppNavigationDestination
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.BrandColors
import com.mavo.app.ui.theme.DimensionTokens
import com.mavo.app.ui.theme.IconTokens
import com.mavo.app.ui.theme.LayoutTokens
import com.mavo.app.ui.theme.Ink
import com.mavo.app.ui.theme.Lime
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import com.mavo.app.ui.theme.TextSizeTokens

fun Modifier.topHeaderBlurEffect(
    baseColor: Color = Surface.card,
    blurRadius: Dp = 8.dp
): Modifier = this
    .blur(radius = blurRadius)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(alpha = 0.88f),
                baseColor.copy(alpha = 0.45f),
                Color.Transparent
            )
        )
    )

fun Modifier.bottomHeaderBlurEffect(
    baseColor: Color = Surface.card,
    blurRadius: Dp = 8.dp
): Modifier = this
    .blur(radius = blurRadius)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                baseColor.copy(alpha = 0.45f),
                baseColor.copy(alpha = 0.88f),
                baseColor
            )
        )
    )

fun Modifier.horizontalStartHeaderBlurEffect(
    baseColor: Color = Surface.card,
    blurRadius: Dp = 8.dp
): Modifier = this
    .blur(radius = blurRadius)
    .background(
        brush = Brush.horizontalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(alpha = 0.88f),
                baseColor.copy(alpha = 0.45f),
                Color.Transparent
            )
        )
    )

fun Modifier.horizontalEndHeaderBlurEffect(
    baseColor: Color = Surface.card,
    blurRadius: Dp = 8.dp
): Modifier = this
    .blur(radius = blurRadius)
    .background(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                baseColor.copy(alpha = 0.45f),
                baseColor.copy(alpha = 0.88f),
                baseColor
            )
        )
    )

@Composable
fun TopHeaderCard(
    modifier: Modifier = Modifier,
    baseColor: Color = Surface.card,
    blurHeight: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        content()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(blurHeight)
                .align(Alignment.BottomCenter)
                .bottomHeaderBlurEffect(baseColor = baseColor, blurRadius = 8.dp)
        )
    }
}

@Composable
fun BottomHeaderCard(
    modifier: Modifier = Modifier,
    baseColor: Color = Surface.card,
    blurHeight: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        content()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(blurHeight)
                .align(Alignment.TopCenter)
                .topHeaderBlurEffect(baseColor = baseColor, blurRadius = 8.dp)
        )
    }
}

@Composable
fun HorizontalStartHeaderCard(
    modifier: Modifier = Modifier,
    baseColor: Color = Surface.card,
    blurWidth: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        content()
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(blurWidth)
                .align(Alignment.CenterEnd)
                .horizontalEndHeaderBlurEffect(baseColor = baseColor, blurRadius = 8.dp)
        )
    }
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
    onNewSale: () -> Unit = {},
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

    Box(
        modifier = if (usePadding) {
            modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .padding(horizontal = 24.dp)
                .padding(bottom = 6.dp)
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
                .padding(horizontal = LayoutTokens.small, vertical = LayoutTokens.small)
        ) {
            val count = destinations.size
            val itemWidth = this.maxWidth / count
            val indicatorOffsetHorizontal by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "nav_indicator_offset"
            )

            // Single translating selection indicator pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetHorizontal)
                    .width(itemWidth)
                    .height(itemHeight)
                    .padding(horizontal = LayoutTokens.micro)
                    .clip(CircleShape)
                    .background(Color.White)
            )

            // Navigation items layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "nav_item_scale"
                    )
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

                    Box(
                        modifier = Modifier
                            .weight(1f)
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
                            Spacer(modifier = Modifier.height(3.dp))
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
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 10.dp else 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val itemHeight = if (compact) 54.dp else 88.dp
        val spacing = if (compact) 4.dp else 6.dp
        BoxWithConstraints {
            val indicatorOffsetVertical by animateDpAsState(
                targetValue = (itemHeight + spacing) * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "rail_indicator_offset"
            )

            // Vertical indicator (inverted from the bottom bar's horizontal
            // pill): narrower than the item, centred on it. Compact (phone
            // landscape) uses a squarish rounded rect instead of a full
            // circle so neighbouring items don't read as touching circles.
            Box(
                modifier = Modifier
                    .offset(x = if (compact) 2.dp else 6.dp, y = indicatorOffsetVertical)
                    .width(if (compact) 54.dp else 60.dp)
                    .height(itemHeight)
                    .clip(if (compact) RoundedCornerShape(16.dp) else RoundedCornerShape(999.dp))
                    .background(Color.White)
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                destinations.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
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
