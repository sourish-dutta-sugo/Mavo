package com.mavo.app.ui.animation

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.ui.theme.AppColors
import kotlin.math.roundToInt

private const val PressedScale = 0.97f
private const val SelectedNavScale = 1.02f

/**
 * Animation mode, toggled in Settings → Customization → Animations.
 * ON (default): immersive motion — full swipes, springs, morphs, stagger.
 * OFF: settle/basic — crossfades only, no slide/scale/spring excursions
 * (navigation-bar indicator motion is unaffected; it is not gated by this).
 * Persisted by MainActivity; read inside rememberPremiumMotionPrefs so a
 * toggle recomposes specs live without restarting the app.
 */
object MotionSettings {
    var immersive by mutableStateOf(true)
}

data class PremiumMotionPrefs(
    val reducedMotion: Boolean = false,
    val durationScale: Float = 1f,
    val animationScale: Float = 1f,
    val animationsEnabled: Boolean = true,
    val immersive: Boolean = true
)

@Composable
fun rememberPremiumMotionPrefs(): PremiumMotionPrefs {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val animationScale = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ).coerceAtLeast(0f)
    }
    val isCompact = configuration.screenWidthDp <= 360 || configuration.screenHeightDp <= 640
    val isLowDensity = density.density < 2.1f
    val reducedMotion = animationScale == 0f || isCompact || isLowDensity
    val durationScale = when {
        animationScale == 0f -> 0.24f
        animationScale < 0.5f -> 0.5f
        animationScale > 1.5f -> 1.5f
        else -> animationScale
    }

    val immersive = MotionSettings.immersive
    return remember(configuration.screenWidthDp, configuration.screenHeightDp, density.density, animationScale, immersive) {
        PremiumMotionPrefs(
            reducedMotion = reducedMotion,
            durationScale = durationScale,
            animationScale = animationScale,
            animationsEnabled = animationScale != 0f,
            immersive = immersive
        )
    }
}

private fun premiumDuration(baseDuration: Int, prefs: PremiumMotionPrefs): Int =
    if (!prefs.animationsEnabled) {
        0
    } else if (prefs.reducedMotion) {
        (baseDuration * 0.6f).roundToInt().coerceAtLeast(90)
    } else {
        (baseDuration * prefs.durationScale).roundToInt().coerceAtLeast(80)
    }

private fun premiumSpringSpec(prefs: PremiumMotionPrefs): FiniteAnimationSpec<Float> =
    if (!prefs.animationsEnabled || !prefs.immersive) snap() else spring(
        dampingRatio = if (prefs.reducedMotion) 0.92f else 0.8f,
        stiffness = if (prefs.reducedMotion) 420f else 320f
    )

private fun premiumNavSpringSpec(prefs: PremiumMotionPrefs): FiniteAnimationSpec<Float> =
    if (!prefs.animationsEnabled) snap() else spring(
        dampingRatio = if (prefs.reducedMotion) 0.94f else 0.82f,
        stiffness = if (prefs.reducedMotion) 360f else 300f
    )

private fun premiumOffsetSpringSpec(prefs: PremiumMotionPrefs): FiniteAnimationSpec<IntOffset> =
    if (!prefs.animationsEnabled || !prefs.immersive) snap() else spring(
        dampingRatio = if (prefs.reducedMotion) 0.92f else 0.84f,
        stiffness = if (prefs.reducedMotion) 400f else 360f
    )

private fun premiumFadeSpec(prefs: PremiumMotionPrefs) = tween<Float>(
    durationMillis = if (prefs.animationsEnabled) {
        if (prefs.reducedMotion) 80 else 120
    } else 0,
    easing = FastOutSlowInEasing
)

val PremiumSpringSpec = spring<Float>(
    dampingRatio = 0.8f,
    stiffness = 320f
)

val PremiumFadeSpec = tween<Float>(
    durationMillis = 120,
    easing = FastOutSlowInEasing
)

@Composable
fun enterTransition(navigatingBack: Boolean): AnimatedContentTransitionScope<*>.() -> EnterTransition {
    val prefs = rememberPremiumMotionPrefs()
    return {
        if (!prefs.immersive) {
            // Settle mode: plain crossfade, no travel/scale.
            fadeIn(
                animationSpec = tween(
                    durationMillis = premiumDuration(150, prefs),
                    easing = FastOutSlowInEasing
                ),
                initialAlpha = 0f
            )
        } else {
            // Screen swap: the incoming screen travels a full width in from the
            // navigation direction while scaling up from 0.985, so taps read as
            // "opening" the destination instead of cutting to it.
            slideInHorizontally(
                animationSpec = premiumOffsetSpringSpec(prefs),
                initialOffsetX = { fullWidth ->
                    if (navigatingBack) -fullWidth else fullWidth
                }
            ) +
                scaleIn(
                    animationSpec = premiumSpringSpec(prefs),
                    initialScale = if (prefs.reducedMotion) 0.995f else 0.985f
                ) +
                fadeIn(
                    animationSpec = tween(
                        durationMillis = premiumDuration(150, prefs),
                        easing = FastOutSlowInEasing
                    ),
                    initialAlpha = 0f
                )
        }
    }
}

@Composable
fun exitTransition(navigatingBack: Boolean): AnimatedContentTransitionScope<*>.() -> ExitTransition {
    val prefs = rememberPremiumMotionPrefs()
    return {
        if (!prefs.immersive) {
            fadeOut(
                animationSpec = tween(
                    durationMillis = premiumDuration(150, prefs),
                    easing = FastOutSlowInEasing
                ),
                targetAlpha = 0f
            )
        } else {
            slideOutHorizontally(
                animationSpec = premiumOffsetSpringSpec(prefs),
                targetOffsetX = { fullWidth ->
                    if (navigatingBack) fullWidth / 3 else -(fullWidth / 3)
                }
            ) +
                scaleOut(
                    animationSpec = premiumSpringSpec(prefs),
                    targetScale = if (prefs.reducedMotion) 0.997f else 0.99f
                ) +
                fadeOut(
                    animationSpec = tween(
                        durationMillis = premiumDuration(150, prefs),
                        easing = FastOutSlowInEasing
                    ),
                    targetAlpha = 0f
                )
        }
    }
}

/**
 * Swap transition for in-screen state changes (settings sub-screens, reports
 * menu → report, parties list → detail). Forward = the new page enters from
 * the right travelling a third of the width; backward mirrors it. In settle
 * mode this collapses to the same plain crossfade as the NavHost transitions.
 * Non-composable: callers pass [rememberPremiumMotionPrefs] captured in
 * their composable body, since transitionSpec lambdas are non-composable.
 */
fun screenSwapTransition(prefs: PremiumMotionPrefs, forward: Boolean): androidx.compose.animation.ContentTransform {
    return if (!prefs.immersive) {
        fadeIn(tween(premiumDuration(150, prefs), easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(premiumDuration(150, prefs), easing = FastOutSlowInEasing))
    } else {
        (slideInHorizontally(
            animationSpec = premiumOffsetSpringSpec(prefs),
            initialOffsetX = { if (forward) it / 3 else -(it / 3) }
        ) + fadeIn(tween(premiumDuration(150, prefs), easing = FastOutSlowInEasing))) togetherWith
            (slideOutHorizontally(
                animationSpec = premiumOffsetSpringSpec(prefs),
                targetOffsetX = { if (forward) -(it / 3) else it / 3 }
            ) + fadeOut(tween(premiumDuration(150, prefs), easing = FastOutSlowInEasing)))
    }
}

@Composable
fun Modifier.cardExpandPress(
    enabled: Boolean = true,
    expandScale: Float = 1.03f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) expandScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "card_expand_scale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.cardExpandClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return cardExpandPress(enabled = enabled, interactionSource = interactionSource)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
}

@Composable
fun Modifier.pressScale(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) PressedScale else 1f,
        animationSpec = premiumSpringSpec(prefs),
        label = "premium_press_scale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.m3SpringPress(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = premiumSpringSpec(prefs),
        label = "m3_spring_press_scale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.premiumClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return m3SpringPress(enabled = enabled, interactionSource = interactionSource)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.premiumCombinedClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return m3SpringPress(enabled = enabled, interactionSource = interactionSource)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick,
            onLongClick = onLongClick
        )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.clickableScale(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return pressScale(enabled = enabled, interactionSource = interactionSource)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
}

@Composable
fun dialogEnter(): EnterTransition {
    val prefs = rememberPremiumMotionPrefs()
    return slideInVertically(
        animationSpec = premiumOffsetSpringSpec(prefs),
        initialOffsetY = { it / 6 }
    ) +
        fadeIn(animationSpec = premiumFadeSpec(prefs), initialAlpha = 0.3f) +
        scaleIn(animationSpec = premiumSpringSpec(prefs), initialScale = if (prefs.reducedMotion) 0.98f else 0.96f)
}

@Composable
fun dialogExit(): ExitTransition {
    val prefs = rememberPremiumMotionPrefs()
    return slideOutVertically(
        animationSpec = premiumOffsetSpringSpec(prefs),
        targetOffsetY = { it / 8 }
    ) +
        fadeOut(animationSpec = premiumFadeSpec(prefs)) +
        scaleOut(animationSpec = premiumSpringSpec(prefs), targetScale = if (prefs.reducedMotion) 0.995f else 0.985f)
}

@Composable
fun NavBarContent(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val prefs = rememberPremiumMotionPrefs()
    val scale by animateFloatAsState(
        targetValue = if (selected) SelectedNavScale else 1f,
        animationSpec = if (prefs.animationsEnabled) {
            tween(durationMillis = premiumDuration(70, prefs), easing = FastOutSlowInEasing)
        } else snap(),
        label = "bottom_nav_scale"
    )
    val contentColor = if (selected) com.mavo.app.ui.theme.Lime.lime700 else AppColors.textTertiary

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun Modifier.premiumFabEntrance(visible: Boolean = true): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.82f,
        animationSpec = premiumSpringSpec(prefs),
        label = "fab_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (visible) 0f else if (prefs.reducedMotion) -8f else -12f,
        animationSpec = premiumNavSpringSpec(prefs),
        label = "fab_rotation"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = premiumFadeSpec(prefs),
        label = "fab_alpha"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
        rotationZ = rotation
    }
}

@Composable
fun Modifier.scrollBlurEffect(
    scrollState: ScrollState,
    maxBlur: Dp = 6.dp
): Modifier = this

@Composable
fun Modifier.lazyScrollBlurEffect(
    lazyListState: LazyListState,
    maxBlur: Dp = 6.dp
): Modifier = this

/** Doherty threshold target constraint in milliseconds (< 300ms for immediate engagement). */
const val DohertyThresholdMs = 280

/**
 * Origin for the dark-mode toggle reveal, captured by the settings Switch via
 * `onGloballyPositioned` (window coordinates of the switch centre). The app
 * root expands a circular clip of the incoming theme background from here,
 * flips the applied theme once covered, then shrinks the circle away.
 */
object ThemeRevealState {
    var origin by mutableStateOf(Offset.Zero)
}

/**
 * Origin Tap Expansion Modifier: Scales and expands menus/cards/options directly
 * from the user's tap origin coordinates, reversing back to origin on collapse.
 */
@Composable
fun Modifier.originTapExpand(
    expanded: Boolean,
    tapOffset: Offset = Offset.Unspecified,
    componentSize: IntSize = IntSize.Zero,
    animationSpec: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )
): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val pivotX = if (componentSize.width > 0 && tapOffset != Offset.Unspecified) {
        (tapOffset.x / componentSize.width).coerceIn(0f, 1f)
    } else 0.5f
    val pivotY = if (componentSize.height > 0 && tapOffset != Offset.Unspecified) {
        (tapOffset.y / componentSize.height).coerceIn(0f, 1f)
    } else 0.5f

    val scale by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (prefs.animationsEnabled) animationSpec else snap(),
        label = "origin_tap_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (prefs.animationsEnabled) {
            tween(durationMillis = premiumDuration(180, prefs))
        } else snap(),
        label = "origin_tap_alpha"
    )

    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
        transformOrigin = TransformOrigin(pivotX, pivotY)
    }
}

/**
 * Staggered Entrance Wrapper: Items arrive sequentially one after another with offset and fade.
 */
@Composable
fun StaggeredItemEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    staggerStepMs: Long = 30L,
    content: @Composable () -> Unit
) {
    val prefs = rememberPremiumMotionPrefs()
    var visible by remember { mutableStateOf(!prefs.animationsEnabled) }

    LaunchedEffect(index, prefs.animationsEnabled) {
        if (prefs.animationsEnabled) {
            val totalDelay = (index * staggerStepMs).coerceAtMost(280L)
            delay(totalDelay)
            visible = true
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = premiumDuration(180, prefs))) +
            slideInVertically(
                initialOffsetY = { it / 5 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ),
        modifier = modifier
    ) {
        content()
    }
}

/**
 * Rubber Band Overscroll: Stretches and springs back smoothly when scrolling past bounds.
 */
@Composable
fun Modifier.rubberBandOverscroll(
    scrollState: ScrollState
): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val overscroll = scrollState.value - scrollState.maxValue.coerceAtLeast(0)
    val springOffset by animateFloatAsState(
        targetValue = if (overscroll > 0) (overscroll * 0.25f).coerceAtMost(60f) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rubber_band_overscroll"
    )
    return if (prefs.animationsEnabled && springOffset > 0.5f) {
        graphicsLayer {
            translationY = -springOffset
        }
    } else {
        this
    }
}
