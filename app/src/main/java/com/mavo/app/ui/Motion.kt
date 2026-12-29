package com.mavo.app.ui

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val PressedScale = 0.97f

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
    var animationScale by mutableStateOf(1f)
        private set

    fun refreshAnimationScale(context: android.content.Context) {
        // Battery saver (incl. maximum saver): treat as reduced motion. The
        // immersive paths already short-circuit on animationScale == 0, so the
        // app stays fully usable with settles/crossfades instead of springs.
        val powerSave = (context.getSystemService(android.content.Context.POWER_SERVICE)
                as? android.os.PowerManager)?.isPowerSaveMode == true
        animationScale = if (powerSave) 0f else Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ).coerceAtLeast(0f)
    }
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
    // Read cached scale instead of querying Settings.Global on every clickable row/transition.
    val animationScale = MotionSettings.animationScale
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
    return remember(
        configuration.screenWidthDp,
        configuration.screenHeightDp,
        density.density,
        animationScale,
        immersive
    ) {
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

fun premiumSpringSpec(prefs: PremiumMotionPrefs): FiniteAnimationSpec<Float> =
    if (!prefs.animationsEnabled || !prefs.immersive) snap() else spring(
        dampingRatio = if (prefs.reducedMotion) 0.92f else 0.8f,
        stiffness = if (prefs.reducedMotion) 520f else 450f
    )

fun premiumNavSpringSpec(prefs: PremiumMotionPrefs): FiniteAnimationSpec<Float> =
    if (!prefs.animationsEnabled) snap() else spring(
        dampingRatio = if (prefs.reducedMotion) 0.94f else 0.82f,
        stiffness = if (prefs.reducedMotion) 360f else 300f
    )

private fun premiumOffsetSpringSpec(prefs: PremiumMotionPrefs): FiniteAnimationSpec<IntOffset> =
    if (!prefs.animationsEnabled || !prefs.immersive) snap() else spring(
        dampingRatio = if (prefs.reducedMotion) 0.92f else 0.84f,
        stiffness = if (prefs.reducedMotion) 520f else 500f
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
                    durationMillis = premiumDuration(120, prefs),
                    easing = FastOutSlowInEasing
                ),
                initialAlpha = 0f
            )
        } else {
            // Screen swap: the incoming screen travels a full width in from the
            // navigation direction while scaling up from 0.98, so taps read as
            // "opening" the destination instead of cutting to it. The fade
            // starts partway up (0.35) and is short: fading a white screen in
            // from transparent over a light canvas reads as a washed-out
            // flash, worst in light mode.
            slideInHorizontally(
                animationSpec = premiumOffsetSpringSpec(prefs),
                initialOffsetX = { fullWidth ->
                    if (navigatingBack) -fullWidth else fullWidth
                }
            ) +
                    scaleIn(
                        animationSpec = premiumSpringSpec(prefs),
                        initialScale = if (prefs.reducedMotion) 0.995f else 0.98f
                    ) +
                    fadeIn(
                        animationSpec = tween(
                            durationMillis = premiumDuration(120, prefs),
                            easing = FastOutSlowInEasing
                        ),
                        initialAlpha = 0.35f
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
                    durationMillis = premiumDuration(120, prefs),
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
                        targetScale = if (prefs.reducedMotion) 0.997f else 0.98f
                    ) +
                    fadeOut(
                        animationSpec = tween(
                            durationMillis = premiumDuration(120, prefs),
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
fun screenSwapTransition(
    prefs: PremiumMotionPrefs,
    forward: Boolean
): androidx.compose.animation.ContentTransform {
    return if (!prefs.immersive) {
        fadeIn(tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing))
    } else {
        (slideInHorizontally(
            animationSpec = premiumOffsetSpringSpec(prefs),
            initialOffsetX = { if (forward) it / 3 else -(it / 3) }
        ) + scaleIn(
            animationSpec = premiumSpringSpec(prefs),
            initialScale = if (prefs.reducedMotion) 0.995f else 0.985f
        ) + fadeIn(
            tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing),
            initialAlpha = 0.35f
        )) togetherWith
                (slideOutHorizontally(
                    animationSpec = premiumOffsetSpringSpec(prefs),
                    targetOffsetX = { if (forward) -(it / 3) else it / 3 }
                ) + scaleOut(
                    animationSpec = premiumSpringSpec(prefs),
                    targetScale = if (prefs.reducedMotion) 0.997f else 0.99f
                ) + fadeOut(tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing)))
    }
}

/** Lateral top-level tab switch vs. a pushed sub-screen (tab → detail → deeper). */
enum class NavTransitionKind { TAB, PUSH }

private val TopLevelRoutes = setOf("dashboard", "vouchers", "parties", "settings")

fun navigationTransitionKind(route: String?): NavTransitionKind =
    if (route in TopLevelRoutes) NavTransitionKind.TAB else NavTransitionKind.PUSH

/**
 * Tab switches stay shallow — crossfade with a micro zoom (Safari/Chrome) —
 * instead of the full-width push used for sub-screens. Symmetric for
 * popEnter/popExit. Settle mode: plain crossfade, identical to a push.
 */
@Composable
fun tabEnterTransition(): AnimatedContentTransitionScope<*>.() -> EnterTransition {
    val prefs = rememberPremiumMotionPrefs()
    return {
        if (!prefs.immersive) {
            fadeIn(tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing))
        } else {
            scaleIn(
                animationSpec = premiumSpringSpec(prefs),
                initialScale = if (prefs.reducedMotion) 0.995f else 0.99f
            ) + fadeIn(
                tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing),
                initialAlpha = 0.35f
            )
        }
    }
}

@Composable
fun tabExitTransition(): AnimatedContentTransitionScope<*>.() -> ExitTransition {
    val prefs = rememberPremiumMotionPrefs()
    return {
        if (!prefs.immersive) {
            fadeOut(tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing))
        } else {
            scaleOut(
                animationSpec = premiumSpringSpec(prefs),
                targetScale = if (prefs.reducedMotion) 0.997f else 0.995f
            ) + fadeOut(tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing))
        }
    }
}

@Composable
fun Modifier.cardExpandPress(
    enabled: Boolean = true,
    expandScale: Float = 1.03f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) expandScale else 1f,
        animationSpec = premiumSpringSpec(prefs),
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
    // Layer 3 micro-interaction: tactile tick on commit (immersive only).
    val haptic = LocalHapticFeedback.current
    val hapticPrefs = rememberPremiumMotionPrefs()
    return cardExpandPress(enabled = enabled, interactionSource = interactionSource)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = {
                if (hapticPrefs.immersive && hapticPrefs.animationsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

@Composable
fun Modifier.pressScale(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource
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
    // Touch-target shape must match the component's own shape: pass the
    // card/pill shape here so the ripple is clipped to it instead of
    // spilling square over rounded corners. Full-bleed rows keep the
    // default rectangle.
    shape: Shape = RectangleShape,
    animatePress: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val hapticPrefs = rememberPremiumMotionPrefs()
    val base = if (animatePress) {
        m3SpringPress(enabled = enabled, interactionSource = interactionSource)
    } else {
        this
    }
    return base
        .clip(shape)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = {
                if (hapticPrefs.immersive && hapticPrefs.animationsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.premiumCombinedClickable(
    enabled: Boolean = true,
    role: Role? = null,
    // See premiumClickable: ripple clip shape = component shape.
    shape: Shape = RectangleShape,
    animatePress: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val hapticPrefs = rememberPremiumMotionPrefs()
    val base = if (animatePress) {
        m3SpringPress(enabled = enabled, interactionSource = interactionSource)
    } else {
        this
    }
    return base
        .clip(shape)
        .combinedClickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = {
                if (hapticPrefs.immersive && hapticPrefs.animationsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
            onLongClick = onLongClick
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
            scaleIn(
                animationSpec = premiumSpringSpec(prefs),
                initialScale = if (prefs.reducedMotion) 0.98f else 0.96f
            )
}

@Composable
fun dialogExit(): ExitTransition {
    val prefs = rememberPremiumMotionPrefs()
    return slideOutVertically(
        animationSpec = premiumOffsetSpringSpec(prefs),
        targetOffsetY = { it / 8 }
    ) +
            fadeOut(animationSpec = premiumFadeSpec(prefs)) +
            scaleOut(
                animationSpec = premiumSpringSpec(prefs),
                targetScale = if (prefs.reducedMotion) 0.995f else 0.985f
            )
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

/**
 * LAYER 0 — Mavo motion tokens (single source of truth for durations/scales).
 *
 * Frame-rate rule: every core transition here animates only composite-only
 * properties (alpha, scale, translation, clip-path) on the render thread via
 * graphicsLayer/drawBehind — never layout, shadow, blur, or size per frame.
 * Compose drives these on the display vsync clock, so on a 60/90/120/144Hz
 * panel they run at panel rate (well above the 24fps floor); there is no
 * in-app FPS cap to set, and nothing here can throttle below vsync unless
 * the device itself drops frames. Core flows stay ≤260ms so motion never
 * delays input (Layer 4 house rule).
 */
object MavoMotion {
    const val DurationFadeMs = 120
    const val DurationBaseMs = 180
    const val DurationContainerMs = 260

    // Opening morph runs a touch slower than the reverse (which stays 260ms):
    // the grow-out should just barely breathe, the shrink-back should snap.
    const val DurationMorphEnterMs = 340
    const val PressScale = 0.97f
    const val CardExpandScale = 1.03f
    const val FabHiddenScale = 0.82f
}

/** Window-space rects captured by morph origins (search button, create FAB).
 *  Plain fields so onGloballyPositioned updates never recompose NavHost. */
object MorphOrigins {
    @Volatile
    var searchButton: Rect? = null
    @Volatile
    var createFab: Rect? = null
}

/** Records this element's window-space rect for a later container transform. */
fun Modifier.captureMorphOrigin(onCapture: (Rect) -> Unit): Modifier =
    onGloballyPositioned { coordinates ->
        val topLeft = coordinates.positionInWindow()
        // Ignore pre-mounted hidden tabs shifted off-screen.
        if (topLeft.x < -10_000f || topLeft.x > 10_000f) return@onGloballyPositioned
        onCapture(
            Rect(
                topLeft,
                Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat())
            )
        )
    }

/** Pivot (as a fraction of the full screen) of a captured morph origin. */
@Composable
private fun morphPivot(origin: Rect): TransformOrigin {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    return TransformOrigin(
        pivotFractionX = (origin.center.x / screenWidthPx).coerceIn(0.05f, 0.95f),
        pivotFractionY = (origin.center.y / screenHeightPx).coerceIn(0.05f, 0.95f)
    )
}

/**
 * LAYER 1 — container-transform enter: the incoming screen scales out of the
 * tapped element's rect (e.g. the create FAB on Vouchers/Parties), so the eye
 * follows the button into the destination instead of cutting to it.
 * ponytail: pivot-scale stands in for true shared-element bounds because
 * Navigation Compose 2.8.9 has no NavHost shared-element scope; the search
 * overlay (same composition tree) uses a real rect morph instead.
 */
@Composable
fun morphEnterTransition(originProvider: () -> Rect?): AnimatedContentTransitionScope<*>.() -> EnterTransition {
    val prefs = rememberPremiumMotionPrefs()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    return {
        val origin = originProvider()
        if (origin == null || !prefs.immersive || !prefs.animationsEnabled) {
            fadeIn(
                animationSpec = tween(
                    premiumDuration(MavoMotion.DurationFadeMs, prefs),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            val pivot = TransformOrigin(
                pivotFractionX = (origin.center.x / screenWidthPx).coerceIn(0.05f, 0.95f),
                pivotFractionY = (origin.center.y / screenHeightPx).coerceIn(0.05f, 0.95f)
            )
            scaleIn(
                animationSpec = tween(
                    premiumDuration(MavoMotion.DurationMorphEnterMs, prefs),
                    easing = FastOutSlowInEasing
                ),
                initialScale = if (prefs.reducedMotion) 0.9f else 0.18f,
                transformOrigin = pivot
            ) + fadeIn(
                animationSpec = tween(
                    premiumDuration(MavoMotion.DurationFadeMs, prefs),
                    easing = FastOutSlowInEasing
                ),
                initialAlpha = 0.35f
            )
        }
    }
}

/** Layer 1 reverse: the outgoing screen shrinks back into the origin element. */
@Composable
fun morphExitTransition(originProvider: () -> Rect?): AnimatedContentTransitionScope<*>.() -> ExitTransition {
    val prefs = rememberPremiumMotionPrefs()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    return {
        val origin = originProvider()
        if (origin == null || !prefs.immersive || !prefs.animationsEnabled) {
            fadeOut(
                animationSpec = tween(
                    premiumDuration(MavoMotion.DurationFadeMs, prefs),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            val pivot = TransformOrigin(
                pivotFractionX = (origin.center.x / screenWidthPx).coerceIn(0.05f, 0.95f),
                pivotFractionY = (origin.center.y / screenHeightPx).coerceIn(0.05f, 0.95f)
            )
            scaleOut(
                animationSpec = tween(
                    premiumDuration(MavoMotion.DurationContainerMs, prefs),
                    easing = FastOutSlowInEasing
                ),
                targetScale = if (prefs.reducedMotion) 0.9f else 0.18f,
                transformOrigin = pivot
            ) + fadeOut(
                animationSpec = tween(
                    premiumDuration(MavoMotion.DurationFadeMs, prefs),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
}

/**
 * Layer 1 for non-navigation create flows (party dialog, product editor):
 * content grows out of the tapped create button's rect. GPU-only
 * (scale/alpha), runs once on appear, slower open like [morphEnterTransition].
 */
@Composable
fun Modifier.createMorphEnter(origin: Rect?): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val progress = remember { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(origin) {
        if (origin != null) {
            progress.animateTo(
                1f,
                tween(
                    premiumDuration(MavoMotion.DurationMorphEnterMs, prefs),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    if (origin == null || !prefs.immersive || !prefs.animationsEnabled || prefs.reducedMotion) {
        return this
    }
    val pivot = morphPivot(origin)
    return graphicsLayer {
        val eased = FastOutSlowInEasing.transform(progress.value.coerceIn(0f, 1f))
        val scale = 0.82f + 0.18f * eased
        scaleX = scale
        scaleY = scale
        alpha = 0.4f + 0.6f * eased
        transformOrigin = pivot
    }
}

/**
 * LAYER 3 — drawn success check: the tick draws itself in (stroke path only,
 * ~200ms, runs once per success — never a looping/decorative animation).
 */
@Composable
fun AnimatedSuccessCheck(
    visible: Boolean,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    strokeWidthFraction: Float = 0.14f
) {
    val prefs = rememberPremiumMotionPrefs()
    val progress = remember { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(visible) {
        if (visible) {
            progress.animateTo(
                1f,
                if (prefs.animationsEnabled && prefs.immersive) {
                    tween(premiumDuration(220, prefs), easing = FastOutSlowInEasing)
                } else {
                    snap()
                }
            )
        } else {
            progress.snapTo(0f)
        }
    }
    val tickColor =
        if (color == androidx.compose.ui.graphics.Color.Unspecified) AppColors.success else color
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * strokeWidthFraction
        val path = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.54f)
            lineTo(size.width * 0.42f, size.height * 0.76f)
            lineTo(size.width * 0.84f, size.height * 0.28f)
        }
        drawPath(
            path = path,
            color = tickColor,
            alpha = progress.value,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Origin for the dark-mode toggle reveal, captured by the settings Switch via
 * `onGloballyPositioned` (window coordinates of the switch centre). The app
 * root expands a circular clip of the incoming theme background from here,
 * flips the applied theme once covered, then shrinks the circle away.
 */
object ThemeRevealState {
    var origin by mutableStateOf(Offset.Zero)
}
