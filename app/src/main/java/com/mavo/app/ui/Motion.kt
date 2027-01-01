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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val PressedScale = 0.97f

object MotionSettings {
    var immersive by mutableStateOf(true)
    var animationScale by mutableStateOf(1f)
        private set

    fun refreshAnimationScale(context: android.content.Context) {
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
            fadeIn(
                animationSpec = tween(
                    durationMillis = premiumDuration(120, prefs),
                    easing = FastOutSlowInEasing
                ),
                initialAlpha = 0f
            )
        } else {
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

/**
 * Wizard (first-run setup) screen swap, tuned smoother than [screenSwapTransition]:
 * tween-based with one long ease-out glide instead of springs, so steps settle
 * without spring overshoot. Same 1/3-width travel, scale and fade family.
 */
fun wizardScreenTransition(
    prefs: PremiumMotionPrefs,
    forward: Boolean
): androidx.compose.animation.ContentTransform {
    if (!prefs.immersive || !prefs.animationsEnabled) {
        return fadeIn(tween(premiumDuration(200, prefs), easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(premiumDuration(160, prefs), easing = FastOutSlowInEasing))
    }
    val enterMs = premiumDuration(420, prefs)
    val exitMs = premiumDuration(320, prefs)
    return (slideInHorizontally(
        animationSpec = tween(enterMs, easing = FastOutSlowInEasing),
        initialOffsetX = { if (forward) it / 3 else -(it / 3) }
    ) + scaleIn(
        animationSpec = tween(enterMs, easing = FastOutSlowInEasing),
        initialScale = if (prefs.reducedMotion) 0.995f else 0.985f
    ) + fadeIn(
        tween(premiumDuration(240, prefs), easing = FastOutSlowInEasing),
        initialAlpha = 0.45f
    )) togetherWith
            (slideOutHorizontally(
                animationSpec = tween(exitMs, easing = FastOutSlowInEasing),
                targetOffsetX = { if (forward) -(it / 3) else it / 3 }
            ) + scaleOut(
                animationSpec = tween(exitMs, easing = FastOutSlowInEasing),
                targetScale = if (prefs.reducedMotion) 0.997f else 0.99f
            ) + fadeOut(tween(premiumDuration(200, prefs), easing = FastOutSlowInEasing)))
}

enum class NavTransitionKind { TAB, PUSH }

private val TopLevelRoutes = setOf("dashboard", "vouchers", "parties", "settings")

fun navigationTransitionKind(route: String?): NavTransitionKind =
    if (route in TopLevelRoutes) NavTransitionKind.TAB else NavTransitionKind.PUSH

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

/**
 * One-shot staggered entry for wizard screens: after [delayMs] the element
 * slides in from the right (+64dp) while fading in, on a soft near-critically
 * damped spring. Callers pass increasing delays (back → progress → title → fields →
 * footer) so a screen assembles in hierarchy instead of snapping in whole.
 * Reduced motion gets a short fade only; animations-off snaps straight in.
 * graphicsLayer only — no measurement changes, so no scroll-column jitter.
 */
@Composable
fun Modifier.staggeredEntrance(delayMs: Int): Modifier {
    val prefs = rememberPremiumMotionPrefs()
    val density = LocalDensity.current
    val offsetPx = with(density) { 64.dp.toPx() }
    val progress = remember { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!prefs.animationsEnabled || !prefs.immersive) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (prefs.reducedMotion) {
            delay((delayMs * 0.5f).roundToInt().coerceAtMost(200).toLong())
            progress.animateTo(
                1f,
                tween(premiumDuration(120, prefs), easing = FastOutSlowInEasing)
            )
            return@LaunchedEffect
        }
        delay((delayMs * prefs.durationScale).roundToInt().toLong())
        // Smoother than the shared press spring: near-critically damped, lower
        // stiffness — a longer glide with no visible overshoot/settle bounce.
        progress.animateTo(
            1f,
            spring(
                dampingRatio = if (prefs.reducedMotion) 0.96f else 0.92f,
                stiffness = if (prefs.reducedMotion) 520f else 340f
            )
        )
    }
    if (!prefs.animationsEnabled || !prefs.immersive) return this
    val slidePx = if (prefs.reducedMotion) 0f else offsetPx
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationX = (1f - progress.value) * slidePx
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

object MavoMotion {
    const val DurationFadeMs = 120
    const val DurationBaseMs = 180
    const val DurationContainerMs = 260

    const val DurationMorphEnterMs = 340
    const val PressScale = 0.97f
    const val CardExpandScale = 1.03f
    const val FabHiddenScale = 0.82f
}

object MorphOrigins {
    @Volatile
    var searchButton: Rect? = null
    @Volatile
    var createFab: Rect? = null
}

fun Modifier.captureMorphOrigin(onCapture: (Rect) -> Unit): Modifier =
    onGloballyPositioned { coordinates ->
        val topLeft = coordinates.positionInWindow()
        if (topLeft.x < -10_000f || topLeft.x > 10_000f) return@onGloballyPositioned
        onCapture(
            Rect(
                topLeft,
                Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat())
            )
        )
    }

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

object ThemeRevealState {
    var origin by mutableStateOf(Offset.Zero)
}
