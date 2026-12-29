package com.mavo.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Utils
import com.mavo.app.ui.screens.resolveIndianStateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import androidx.compose.material3.Surface as MaterialSurface

val ScreenBorder: Color = Color.Transparent
val FieldBorder: Color get() = Surface.inputBorder

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 48,
    tint: Color = AppColors.textPrimary
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier
            .size(size.coerceAtLeast(DimensionTokens.minTouchTarget.value.toInt()).dp)
            .border(DimensionTokens.borderThin, Surface.borderLight, CircleShape),
        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Surface.inputDisabled,
            contentColor = tint
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(IconTokens.medium)
        )
    }
}

/** Lime create (+) button that sits on a screen's header line (same row as
 * the back arrow + title), replacing the old floating shell FAB. */
@Composable
fun HeaderCreateButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    sizeDp: Int = 56
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            // Layer 1: every header create button (Vouchers/Parties/Products/
            // Expenses) is a morph origin for the screen/form it opens.
            .captureMorphOrigin { MorphOrigins.createFab = it }
            .clip(RoundedCornerShape(24.dp))
            .background(BrandColors.mangoPunch)
            .border(1.dp, BrandColors.aubergineInk.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Add,
            contentDescription = contentDescription,
            tint = BrandColors.aubergineInk,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun StepProgress(
    step: Int,
    total: Int = 3,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LayoutTokens.micro)
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(LayoutTokens.micro)
                    .clip(ShapeTokens.badge)
                    .background(if (index < step) ThemeColors.progressActive else FieldBorder)
            )
        }
    }
}

@Composable
fun LabeledStepProgress(
    step: Int,
    total: Int = 3,
    stepLabels: List<String> = listOf("Details", "Items", "Review"),
    modifier: Modifier = Modifier
) {
    MaterialSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = ShapeTokens.card,
        color = AppColors.cardBg,
        tonalElevation = 0.dp,
        shadowElevation = ElevationTokens.card,
        border = BorderStroke(DimensionTokens.borderThin, Surface.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step",
                    fontSize = TextSizeTokens.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                Text(
                    text = "$step of $total",
                    fontSize = TextSizeTokens.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(LayoutTokens.small))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LayoutTokens.medium)
            ) {
                repeat(total) { index ->
                    val currentStepIndex = index + 1
                    val isCompletedOrActive = currentStepIndex <= step
                    val isActive = currentStepIndex == step
                    val label = stepLabels.getOrNull(index) ?: ""

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(ShapeTokens.badge)
                                .background(
                                    if (isCompletedOrActive) ThemeColors.progressActive else FieldBorder
                                )
                        )
                        if (label.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = label,
                                fontSize = TextSizeTokens.caption,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) ThemeColors.progressActive else if (isCompletedOrActive) AppColors.textPrimary else AppColors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WizardHeader(
    stepLabel: String = "",
    title: String = "",
    onBack: (() -> Unit)?,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = LayoutTokens.large, vertical = LayoutTokens.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onBack
            )
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        val displayText = title.ifBlank { stepLabel }
        if (displayText.isNotBlank()) {
            // Leading-edge aligned (resolves to Start in RTL): long titles
            // wrap/ellipsis inside the remaining width instead of pushing
            // the close button off narrow screens.
            Text(
                text = displayText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                textAlign = TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.width(16.dp))
        if (onClose != null) {
            CircleIconButton(
                icon = AppIcons.Close,
                contentDescription = "Close",
                onClick = onClose
            )
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
fun WizardTitle(
    text: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.displaySmall,
            color = AppColors.textPrimary,
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(LayoutTokens.small))
            Text(
                text = subtitle,
                fontSize = TextSizeTokens.bodyLarge,
                lineHeight = TextSizeTokens.bodyLargeLineHeight,
                color = AppColors.textSecondary
            )
        }
    }
}

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    // Intermediate steps (Continue/Review) pass the dark utility colours;
    // the final committing action (Post/Save) keeps the default lime.
    containerColor: Color = Lime.lime500,
    contentColor: Color = LimeTextOnAccent
) {
    val interactionSource = remember { MutableInteractionSource() }
    // isLoading forces disabled so a pending save cannot double-submit;
    // callers still pass their own enabled = !isSaving as the source of truth.
    val effectiveEnabled = enabled && !isLoading
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(DimensionTokens.buttonHeightLarge)
            .pressScale(enabled = effectiveEnabled, interactionSource = interactionSource),
        interactionSource = interactionSource,
        enabled = effectiveEnabled,
        shape = ShapeTokens.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = Surface.inputDisabled,
            disabledContentColor = AppColors.textTertiary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                // Loading forces the disabled (grey) container, so spin in
                // onSurface — contentColor (white on utility buttons) would
                // vanish on grey.
                color = MaterialTheme.colorScheme.onSurface,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(LayoutTokens.medium))
        }
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

private val LimeTextOnAccent = OverlayTokens.onAccentDark

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    // Utility action: flat tonal Elev-2 pill (Samsung secondary-button pattern).
    val interactionSource = remember { MutableInteractionSource() }
    val effectiveEnabled = enabled && !isLoading
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(DimensionTokens.buttonHeightLarge)
            .pressScale(enabled = effectiveEnabled, interactionSource = interactionSource),
        interactionSource = interactionSource,
        enabled = effectiveEnabled,
        shape = ShapeTokens.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = Surface.sectionHeaderBg,
            contentColor = AppColors.textPrimary,
            disabledContainerColor = Surface.inputDisabled,
            disabledContentColor = AppColors.textTertiary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onSurface,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(LayoutTokens.medium))
        }
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

private fun DrawScope.drawInCardScrollbar(
    frac: Float,
    thumbFrac: Float,
    trackColor: Color,
    thumbColor: Color
) {
    val thumbWidth = 5.dp.toPx()
    val inset = 3.dp.toPx()
    val vInset = 8.dp.toPx()
    val trackHeight = (size.height - vInset * 2).coerceAtLeast(0f)
    if (trackHeight <= 0f) return
    // Capped well under full height so the thumb always reads as a moving
    // pill, never as a full-height bar on short lists.
    val thumbHeight = trackHeight * thumbFrac.coerceIn(0.10f, 0.55f)
    val thumbY = vInset + (trackHeight - thumbHeight) * frac.coerceIn(0f, 1f)
    val x = size.width - inset - thumbWidth
    val radius = CornerRadius(thumbWidth / 2, thumbWidth / 2)
    // Hairline track centred under the thumb, barely there.
    val trackWidth = 1.dp.toPx()
    drawRoundRect(
        color = trackColor.copy(alpha = trackColor.alpha * 0.45f),
        topLeft = Offset(x + thumbWidth / 2 - trackWidth / 2, vInset),
        size = Size(trackWidth, trackHeight),
        cornerRadius = CornerRadius(trackWidth / 2, trackWidth / 2)
    )
    drawRoundRect(
        color = thumbColor,
        topLeft = Offset(x, thumbY),
        size = Size(thumbWidth, thumbHeight),
        cornerRadius = radius
    )
}

/**
 * In-card scrollbar for a `verticalScroll` list: drawn at the right edge
 * only while the content actually overflows, so short lists show nothing.
 * Call sites add matching end padding to rows while scrollable so text
 * shifts left, clear of the thumb.
 */
@Composable
fun Modifier.verticalListScrollbar(state: ScrollState): Modifier {
    val trackColor = AppColors.border.copy(alpha = 0.35f)
    val thumbColor = AppColors.textTertiary.copy(alpha = 0.55f)
    return drawBehind {
        if (state.maxValue <= 0) return@drawBehind
        val viewport = state.viewportSize.toFloat()
        val thumbFrac = viewport / (viewport + state.maxValue)
        val frac = state.value.toFloat() / state.maxValue
        drawInCardScrollbar(frac, thumbFrac, trackColor, thumbColor)
    }
}

private fun boundedListScrollBlocker(
    canScrollBackward: () -> Boolean,
    canScrollForward: () -> Boolean
): NestedScrollConnection = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val canConsume = if (available.y > 0f) canScrollBackward() else canScrollForward()
        return if (canConsume) Offset.Zero else available
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset = available

    // Claim leftover fling too, or a fast swipe at either end flings the
    // sheet/page behind instead of stopping at this list.
    override suspend fun onPreFling(available: Velocity): Velocity {
        val canConsume = if (available.y > 0f) canScrollBackward() else canScrollForward()
        return if (canConsume) Velocity.Zero else available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/**
 * Nested-scroll trap for a bounded list living inside a scrolling page or
 * sheet: scroll the list itself cannot use (overscroll at either end,
 * leftover fling) is claimed here, so the page/sheet behind never moves
 * while the user scrolls inside the list. Touches outside the list still
 * scroll the parent. The one blocker everywhere (dashboard Recent, party/
 * product/unit pickers, ledger groups, stock list) — pair with
 * [verticalListScrollbar]/[lazyListScrollbar] and [verticalFadeEdges] for
 * the identical Parties-list treatment on every bounded list.
 */
@Composable
fun rememberBoundedListScrollBlocker(state: ScrollState): NestedScrollConnection =
    remember(state) {
        boundedListScrollBlocker(
            { state.canScrollBackward },
            { state.canScrollForward })
    }

@Composable
fun rememberBoundedListScrollBlocker(state: LazyListState): NestedScrollConnection =
    remember(state) {
        boundedListScrollBlocker(
            { state.canScrollBackward },
            { state.canScrollForward })
    }

/** Same in-card scrollbar for a `LazyColumn` list. */
@Composable
fun Modifier.lazyListScrollbar(state: LazyListState): Modifier {
    val trackColor = AppColors.border.copy(alpha = 0.35f)
    val thumbColor = AppColors.textTertiary.copy(alpha = 0.55f)
    return drawBehind {
        if (!state.canScrollForward && !state.canScrollBackward) return@drawBehind
        val info = state.layoutInfo
        val total = info.totalItemsCount
        val visible = info.visibleItemsInfo.size
        if (total <= 0 || visible <= 0) return@drawBehind
        val thumbFrac = visible.toFloat() / total
        val denom = (total - visible).coerceAtLeast(1).toFloat()
        val frac = state.firstVisibleItemIndex.toFloat() / denom
        drawInCardScrollbar(frac, thumbFrac, trackColor, thumbColor)
    }
}

// ---------------------------------------------------------------------------
// Fades only — no chevron/arrow hints anywhere (removed by design; the
// fade itself is the indicator). Applied on every screen/tab scroll surface
// and bounded list/picker; popups/sheets keep only their bounded-list fades.
// Samsung One UI-style scroll edge polish: instead of a solid bar/strip
// behind the nav or list edge, content fades into the surface colour under
// the top/bottom (or start/end) edge — the travelling rows dissolve rather
// than cut against a hard surface. A small chevron hint bobs gently toward
// the scroll direction while more content remains that way; it is never
// drawn when the content fits. Colours read the live theme, so the same
// modifier behaves in light and dark mode.
// ponytail: gradient fade, not a real backdrop blur — Compose has no stable
// backdrop-blur API, and on a solid theme surface the two are visually
// identical while the gradient costs one drawRect per edge.
// ---------------------------------------------------------------------------

/** Fading top/bottom edges for a `verticalScroll` column. */
@Composable
fun Modifier.verticalFadeEdges(
    state: ScrollState,
    fadeColor: Color = AppColors.screenBg,
    topFadeHeight: Dp = 36.dp,
    bottomFadeHeight: Dp = 36.dp
): Modifier {
    val topAlpha by animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "fade_edge_top"
    )
    val bottomAlpha by animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "fade_edge_bottom"
    )
    return drawWithContent {
        drawContent()
        // This node sits inside verticalScroll, so size here is the full
        // content height and (0,0) is the content top — the viewport edges
        // are at the current scroll offset. Drawing at 0/size.height put
        // both fades at the content ends, i.e. never visible.
        val scrollY = state.value.toFloat()
        val viewportH = if (state.viewportSize > 0) state.viewportSize.toFloat() else size.height
        val topFadeH = topFadeHeight.toPx()
        val bottomFadeH = bottomFadeHeight.toPx()
        if (topAlpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0.92f * topAlpha),
                        fadeColor.copy(alpha = 0f)
                    ),
                    startY = scrollY,
                    endY = scrollY + topFadeH
                ),
                topLeft = Offset(0f, scrollY),
                size = Size(size.width, topFadeH)
            )
        }
        if (bottomAlpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0f),
                        fadeColor.copy(alpha = 0.92f * bottomAlpha)
                    ),
                    startY = scrollY + viewportH - bottomFadeH,
                    endY = scrollY + viewportH
                ),
                topLeft = Offset(0f, scrollY + viewportH - bottomFadeH),
                size = Size(size.width, bottomFadeH)
            )
        }
    }
}

/** Fading top/bottom edges for a `LazyColumn`. */
@Composable
fun Modifier.verticalFadeEdges(
    state: LazyListState,
    fadeColor: Color = AppColors.screenBg,
    topFadeHeight: Dp = 36.dp,
    bottomFadeHeight: Dp = 36.dp
): Modifier {
    val topAlpha by animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "lazy_fade_edge_top"
    )
    val bottomAlpha by animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "lazy_fade_edge_bottom"
    )
    return drawWithContent {
        drawContent()
        val topFadeH = topFadeHeight.toPx()
        val bottomFadeH = bottomFadeHeight.toPx()
        if (topAlpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0.92f * topAlpha),
                        fadeColor.copy(alpha = 0f)
                    ),
                    startY = 0f,
                    endY = topFadeH
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, topFadeH)
            )
        }
        if (bottomAlpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0f),
                        fadeColor.copy(alpha = 0.92f * bottomAlpha)
                    ),
                    startY = size.height - bottomFadeH,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - bottomFadeH),
                size = Size(size.width, bottomFadeH)
            )
        }
    }
}

/** Fading top/bottom edges for a `LazyVerticalGrid` (type picker, tablet grids). */
@Composable
fun Modifier.verticalFadeEdges(
    state: LazyGridState,
    fadeColor: Color = AppColors.screenBg,
    topFadeHeight: Dp = 36.dp,
    bottomFadeHeight: Dp = 36.dp
): Modifier {
    val topAlpha by animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "grid_fade_edge_top"
    )
    val bottomAlpha by animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "grid_fade_edge_bottom"
    )
    return drawWithContent {
        drawContent()
        val topFadeH = topFadeHeight.toPx()
        val bottomFadeH = bottomFadeHeight.toPx()
        if (topAlpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0.92f * topAlpha),
                        fadeColor.copy(alpha = 0f)
                    ),
                    startY = 0f,
                    endY = topFadeH
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, topFadeH)
            )
        }
        if (bottomAlpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0f),
                        fadeColor.copy(alpha = 0.92f * bottomAlpha)
                    ),
                    startY = size.height - bottomFadeH,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - bottomFadeH),
                size = Size(size.width, bottomFadeH)
            )
        }
    }
}

/** Fading start/end edges for a `LazyRow` (KPI cards). */
@Composable
fun Modifier.horizontalFadeEdges(
    state: LazyListState,
    fadeColor: Color = AppColors.screenBg
): Modifier {
    val startAlpha by animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "fade_edge_start"
    )
    val endAlpha by animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "fade_edge_end"
    )
    return drawWithContent {
        drawContent()
        val fadeW = 32.dp.toPx()
        if (startAlpha > 0.01f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0.92f * startAlpha),
                        fadeColor.copy(alpha = 0f)
                    ),
                    startX = 0f,
                    endX = fadeW
                ),
                topLeft = Offset.Zero,
                size = Size(fadeW, size.height)
            )
        }
        if (endAlpha > 0.01f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0f),
                        fadeColor.copy(alpha = 0.92f * endAlpha)
                    ),
                    startX = size.width - fadeW,
                    endX = size.width
                ),
                topLeft = Offset(size.width - fadeW, 0f),
                size = Size(fadeW, size.height)
            )
        }
    }
}

/** Fading start/end edges for a `horizontalScroll` row. */
@Composable
fun Modifier.horizontalFadeEdges(
    state: ScrollState,
    fadeColor: Color = AppColors.screenBg
): Modifier {
    val startAlpha by animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "scroll_fade_edge_start"
    )
    val endAlpha by animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "scroll_fade_edge_end"
    )
    return drawWithContent {
        drawContent()
        // Same inside-horizontalScroll offsetting as verticalFadeEdges above.
        val scrollX = state.value.toFloat()
        val viewportW = if (state.viewportSize > 0) state.viewportSize.toFloat() else size.width
        val fadeW = 32.dp.toPx()
        if (startAlpha > 0.01f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0.92f * startAlpha),
                        fadeColor.copy(alpha = 0f)
                    ),
                    startX = scrollX,
                    endX = scrollX + fadeW
                ),
                topLeft = Offset(scrollX, 0f),
                size = Size(fadeW, size.height)
            )
        }
        if (endAlpha > 0.01f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0f),
                        fadeColor.copy(alpha = 0.92f * endAlpha)
                    ),
                    startX = scrollX + viewportW - fadeW,
                    endX = scrollX + viewportW
                ),
                topLeft = Offset(scrollX + viewportW - fadeW, 0f),
                size = Size(fadeW, size.height)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZbField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    fieldModifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isImeVisible) {
        if (!isImeVisible) {
            focusManager.clearFocus()
        }
    }

    val mergedKeyboardActions = remember(keyboardActions, focusManager) {
        KeyboardActions(
            onDone = {
                keyboardActions.onDone?.invoke(this)
                focusManager.clearFocus()
            },
            onNext = {
                keyboardActions.onNext?.invoke(this)
            },
            onSearch = {
                keyboardActions.onSearch?.invoke(this)
                focusManager.clearFocus()
            },
            onSend = {
                keyboardActions.onSend?.invoke(this)
                focusManager.clearFocus()
            },
            onGo = {
                keyboardActions.onGo?.invoke(this)
                focusManager.clearFocus()
            },
            onPrevious = {
                keyboardActions.onPrevious?.invoke(this)
            }
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = TextSizeTokens.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.labelText
        )
        Spacer(modifier = Modifier.height(LayoutTokens.small))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier
                .fillMaxWidth()
                .heightIn(min = DimensionTokens.inputHeight),
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        fontSize = TextSizeTokens.bodyLarge,
                        color = AppColors.inputPlaceholder
                    )
                }
            },
            readOnly = readOnly,
            singleLine = singleLine,
            textStyle = TextStyle(
                color = AppColors.inputText,
                fontFamily = InterFontFamily,
                fontSize = TextSizeTokens.bodyLarge,
                fontFeatureSettings = "tnum"
            ),
            trailingIcon = trailingIcon,
            keyboardOptions = keyboardOptions,
            keyboardActions = mergedKeyboardActions,
            shape = ShapeTokens.input,
            isError = isError,
            supportingText = supportingText,
            colors = mavoInputColors()
        )
    }
}

/**
 * Outlined box with an inset floating label: the label starts inside the
 * field like a placeholder and, once focused or filled, animates up to a
 * small heading *inside* the box (not into a notch on the border line).
 * Same border, shape, container and label tokens as the outlined fields.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MavoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    supportingText: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isImeVisible) {
        if (!isImeVisible) {
            focusManager.clearFocus()
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> Semantic.error
            focused -> Surface.inputBorderFocus
            else -> Surface.inputBorder
        },
        label = "mavo_field_border"
    )
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, shape),
        label = {
            // Resting (empty + unfocused): larger, but medium weight in the
            // secondary (grey) colour — reads as a hint/placeholder, never
            // like text that's already filled in.
            // Floated up inside the field once focused or filled: drops to
            // normal weight, same secondary colour, like the Parties/Product
            // creation fields. Weight animates over the label's slide up so
            // it never stays bold while the field is live.
            val floated = focused || value.isNotEmpty()
            val labelColor by animateColorAsState(
                targetValue = when {
                    isError -> Semantic.error
                    else -> AppColors.textSecondary
                },
                animationSpec = tween(durationMillis = 160),
                label = "mavo_label_color"
            )
            val labelWeight by animateFloatAsState(
                targetValue = if (floated) 400f else 500f,
                animationSpec = tween(durationMillis = 160),
                label = "mavo_label_weight"
            )
            Text(
                text = label,
                modifier = Modifier.padding(bottom = 4.dp),
                fontWeight = FontWeight(
                    (labelWeight / 100f).toInt().coerceIn(4, 5) * 100
                ),
                color = labelColor
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    fontSize = TextSizeTokens.bodyLarge,
                    color = AppColors.inputPlaceholder
                )
            }
        },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        visualTransformation = visualTransformation,
        supportingText = supportingText,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interactionSource,
        shape = shape,
        textStyle = TextStyle(
            color = AppColors.inputText,
            fontFamily = InterFontFamily,
            fontSize = TextSizeTokens.bodyLarge,
            fontFeatureSettings = "tnum"
        ),
        colors = TextFieldDefaults.colors(
            focusedTextColor = AppColors.textPrimary,
            unfocusedTextColor = AppColors.textPrimary,
            disabledTextColor = AppColors.textTertiary,
            focusedContainerColor = Surface.input,
            unfocusedContainerColor = Surface.input,
            disabledContainerColor = Surface.inputDisabled,
            errorContainerColor = Surface.input,
            cursorColor = AppColors.primaryText,
            errorCursorColor = Semantic.error,
            // Hide the filled-field underline; the Modifier.border is our outline.
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            // Label keeps one colour whether resting inside or floated up,
            // so only its position/size changes, never its colour.
            focusedLabelColor = AppColors.textSecondary,
            unfocusedLabelColor = AppColors.textSecondary,
            disabledLabelColor = AppColors.textTertiary,
            errorLabelColor = Semantic.error,
            focusedPlaceholderColor = AppColors.textTertiary,
            unfocusedPlaceholderColor = AppColors.textTertiary,
            errorPlaceholderColor = AppColors.inputPlaceholder
        )
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    readOnly: Boolean = false,
    shape: Shape = ShapeTokens.pillShape,
    onClick: (() -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val field: @Composable () -> Unit = {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(modifier),
            placeholder = {
                Text(
                    text = placeholder,
                    fontSize = TextSizeTokens.bodyLarge,
                    color = AppColors.inputPlaceholder
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = AppIcons.Search,
                    contentDescription = "Search",
                    tint = AppColors.textTertiary,
                    modifier = Modifier.size(IconTokens.standard)
                )
            },
            readOnly = readOnly,
            singleLine = true,
            trailingIcon = trailingIcon,
            enabled = onClick == null,
            textStyle = TextStyle(
                color = AppColors.inputText,
                fontFamily = InterFontFamily,
                fontSize = TextSizeTokens.bodyLarge,
                fontFeatureSettings = "tnum"
            ),
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Surface.inputBorderFocus,
                unfocusedBorderColor = Surface.borderLight,
                // Grayish input surface (not white cardBg) so the field
                // stands out from the light background; dark stays gray.
                focusedContainerColor = Surface.input,
                unfocusedContainerColor = Surface.input,
                disabledContainerColor = Surface.inputDisabled,
                cursorColor = Lime.lime700
            )
        )
    }
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick
                )
        ) { field() }
    } else {
        field()
    }
}

@Composable
fun ZbCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Int = LayoutTokens.cardPadding.value.toInt(),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = ElevationTokens.card,
                shape = ShapeTokens.card,
                clip = false,
                ambientColor = Surface.shadowDeep.copy(alpha = ElevationTokens.spotShadowAlpha),
                spotColor = Surface.shadowDeep.copy(alpha = ElevationTokens.spotShadowAlpha)
            )
            .clip(ShapeTokens.card)
            .background(Surface.card)
            .border(DimensionTokens.borderThin, Surface.cardBorder, ShapeTokens.card)
            .then(onClick?.let { Modifier.cardExpandClickable(onClick = it) } ?: Modifier)
            .padding(contentPadding.dp),
        content = content
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = TextSizeTokens.caption,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = AppColors.textSecondary
        )
        Spacer(modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun ChoiceChipRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LayoutTokens.small)
    ) {
        options.forEachIndexed { index, option ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                label = { Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Surface.card,
                    labelColor = AppColors.textSecondary,
                    selectedContainerColor = ThemeColors.chipSelectedBg,
                    selectedLabelColor = ThemeColors.chipSelectedContent
                )
            )
        }
    }
}

/**
 * Filter/sort/chart options as side-by-side wrapping pills (like the
 * Customer/Supplier/Both picker); selection is shown by the filled pill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptionChipFlow(
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val selected = value == selectedValue
            val shape = RoundedCornerShape(999.dp)
            val bg = if (selected) ThemeColors.chipSelectedBg else Surface.card
            val fg = if (selected) ThemeColors.chipSelectedContent else AppColors.textSecondary
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(bg)
                    .border(1.dp, if (selected) bg else Surface.cardBorder, shape)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg
                )
            }
        }
    }
}

@Composable
fun ChipRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val chipRowState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.foundation.lazy.LazyRow(
        state = chipRowState,
        modifier = modifier
            .fillMaxWidth()
            .horizontalFadeEdges(chipRowState),
        horizontalArrangement = Arrangement.spacedBy(LayoutTokens.small),
        contentPadding = PaddingValues(horizontal = LayoutTokens.large)
    ) {
        items(options.size) { index ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                label = { Text(options[index], maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Surface.card,
                    labelColor = AppColors.textSecondary,
                    selectedContainerColor = ThemeColors.chipSelectedBg,
                    selectedLabelColor = ThemeColors.chipSelectedContent
                )
            )
        }
    }
}

/** Wrapping neighbour index for arrow-key moves in [SegmentedTabs]; -1 when there are no segments. */
internal fun segmentNeighborIndex(current: Int, delta: Int, count: Int): Int {
    if (count <= 0) return -1
    val from = current.coerceIn(0, count - 1)
    return ((from + delta) % count + count) % count
}

@Composable
fun SegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // Compact variants for narrow panes (e.g. the tablet Parties list pane,
    // ~88dp per tab) where the default label padding ellipsises "Customer".
    // Defaults preserve the phone look exactly.
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified
) {
    if (options.isEmpty()) return
    val prefs = rememberPremiumMotionPrefs()
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    // Light Elev-2 track (same treatment as the Reports tabs) with a dark
    // selected segment (chipSelected tokens) — selection never reads as a
    // bright white pill, and never lime. The track and labels stay anchored;
    // only the selected pill slides between segments (Dropset pattern), and
    // the tapped segment press-scales first (Airbnb tactile pattern). The
    // shared nav spring settles it: snapped off when animations are disabled,
    // stiffer/less bouncy under reduced motion.
    MaterialSurface(
        modifier = modifier.fillMaxWidth(),
        shape = ShapeTokens.pillShape,
        color = Surface.sectionHeaderBg
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                // Flush 4dp shape inset (half the 8pt step): segment pill radius
                // = track pill radius - inset, so the corners stay concentric.
                .padding(4.dp)
        ) {
            val segmentWidth = maxWidth / options.size
            val indicatorIndex by animateFloatAsState(
                targetValue = safeIndex.toFloat(),
                animationSpec = premiumNavSpringSpec(prefs),
                label = "segment_indicator_index"
            )
            Box(
                modifier = Modifier
                    .offset(x = segmentWidth * indicatorIndex)
                    .width(segmentWidth)
                    .height(40.dp)
                    .clip(ShapeTokens.pillShape)
                    .background(ThemeColors.chipSelectedBg)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                options.forEachIndexed { index, option ->
                    val selected = index == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) ThemeColors.chipSelectedContent else AppColors.textSecondary,
                        animationSpec = tween(durationMillis = 200),
                        label = "segment_text_color"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    val focused by interactionSource.collectIsFocusedAsState()
                    val focusRequester = focusRequesters.getOrPut(index) { FocusRequester() }
                    fun moveTo(target: Int) {
                        onSelect(target)
                        focusRequesters[target]?.requestFocus()
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .pressScale(interactionSource = interactionSource)
                            .clip(ShapeTokens.pillShape)
                            .then(
                                if (focused) Modifier.border(
                                    2.dp,
                                    Surface.inputBorderFocus,
                                    ShapeTokens.pillShape
                                )
                                else Modifier
                            )
                            .focusRequester(focusRequester)
                            .onPreviewKeyEvent { event ->
                                event.type == KeyEventType.KeyDown && when (event.key) {
                                    Key.DirectionRight, Key.DirectionLeft -> {
                                        val raw = if (event.key == Key.DirectionRight) 1 else -1
                                        moveTo(
                                            segmentNeighborIndex(
                                                index,
                                                if (rtl) -raw else raw,
                                                options.size
                                            )
                                        )
                                        true
                                    }

                                    Key.MoveHome -> {
                                        moveTo(0)
                                        true
                                    }

                                    Key.MoveEnd -> {
                                        moveTo(options.lastIndex)
                                        true
                                    }

                                    else -> false
                                }
                            }
                            .selectable(
                                selected = selected,
                                interactionSource = interactionSource,
                                role = Role.Tab
                            ) {
                                if (!selected) onSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            option,
                            color = textColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = fontSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LayoutTokens.xxl, vertical = LayoutTokens.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(IconTokens.hero)
                .clip(CircleShape)
                .background(AppColors.sectionHeaderBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Ink.jet,
                modifier = Modifier.size(IconTokens.standard)
            )
        }
        Spacer(modifier = Modifier.height(LayoutTokens.large))
        Text(
            text = title,
            fontSize = TextSizeTokens.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.textPrimary
        )
        Spacer(modifier = Modifier.height(LayoutTokens.small))
        Text(
            text = message,
            fontSize = TextSizeTokens.bodyMedium,
            lineHeight = TextSizeTokens.bodyMediumLineHeight,
            color = AppColors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(LayoutTokens.large))
            TextButton(
                onClick = onAction,
                colors = ButtonDefaults.textButtonColors(contentColor = Lime.lime700)
            ) {
                Text(actionLabel)
            }
        }
    }
}

object LoadingDefaults {
    val placeholderColor: Color
        @Composable get() = AppColors.shimmerBg

    val highlightColor: Color
        @Composable get() = AppColors.shimmerBg.copy(alpha = 0.75f)

    val shape: Shape = ShapeTokens.input
    val avatarShape: Shape = CircleShape
    val lineHeight: Dp = LayoutTokens.large
    val textSpacing: Dp = LayoutTokens.medium
    val tileSpacing: Dp = LayoutTokens.medium
    val tileCornerRadius: Dp = ShapeTokens.cardRadius
    val cardCornerRadius: Dp = ShapeTokens.cardRadius
}

@Composable
fun LoadingPlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = LoadingDefaults.shape,
    color: Color = LoadingDefaults.placeholderColor,
    highlightColor: Color = LoadingDefaults.highlightColor,
    animate: Boolean = true
) {
    if (!animate) {
        Box(modifier = modifier.background(color = color, shape = shape))
        return
    }
    val transition = rememberInfiniteTransition(label = "loading_shimmer")
    val progressState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val startX = -200f + 400f * progressState.value
                val endX = startX + 250f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(color, highlightColor, color),
                        start = Offset(startX, 0f),
                        end = Offset(endX, 0f)
                    )
                )
            }
    )
}

@Composable
fun LoadingText(
    modifier: Modifier = Modifier,
    width: Dp = Dp.Unspecified,
    height: Dp = LoadingDefaults.lineHeight,
    shape: Shape = ShapeTokens.chip,
    animate: Boolean = true
) {
    LoadingPlaceholder(
        modifier = if (width != Dp.Unspecified) {
            modifier
                .width(width)
                .height(height)
        } else {
            modifier
                .fillMaxWidth()
                .height(height)
        },
        shape = shape,
        animate = animate
    )
}

@Composable
fun LoadingAvatar(
    modifier: Modifier = Modifier,
    size: Dp = DimensionTokens.avatarMedium,
    animate: Boolean = true
) {
    LoadingPlaceholder(
        modifier = modifier
            .width(size)
            .height(size),
        shape = LoadingDefaults.avatarShape,
        animate = animate
    )
}

@Composable
fun LoadingRoundedPlaceholder(
    modifier: Modifier = Modifier,
    width: Dp = Dp.Unspecified,
    height: Dp = LayoutTokens.large,
    cornerRadius: Dp = ShapeTokens.xl,
    animate: Boolean = true
) {
    LoadingPlaceholder(
        modifier = if (width != Dp.Unspecified) {
            modifier
                .width(width)
                .height(height)
        } else {
            modifier
                .fillMaxWidth()
                .height(height)
        },
        shape = RoundedCornerShape(cornerRadius),
        animate = animate
    )
}

@Composable
fun LoadingCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = ShapeTokens.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(LayoutTokens.cardPadding), content = content)
    }
}

@Composable
fun LoadingListItem(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    lineCount: Int = 2
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = LayoutTokens.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LoadingAvatar(animate = animate)
        Spacer(modifier = Modifier.width(LayoutTokens.medium))
        Column(modifier = Modifier.fillMaxWidth()) {
            repeat(lineCount) { index ->
                LoadingText(
                    modifier = Modifier.fillMaxWidth(if (index == 0) 0.65f else 0.5f),
                    animate = animate
                )
                if (index < lineCount - 1) {
                    Spacer(modifier = Modifier.height(LayoutTokens.small))
                }
            }
        }
    }
}

@Composable
fun LoadingTile(
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    LoadingCard(modifier = modifier) {
        LoadingText(height = LayoutTokens.large, animate = animate)
        Spacer(modifier = Modifier.height(LayoutTokens.medium))
        LoadingText(width = 120.dp, height = LayoutTokens.large, animate = animate)
    }
}

@Preview(showBackground = true)
@Composable
private fun LoadingPreview() {
    MavoTheme {
        Column(modifier = Modifier.padding(LayoutTokens.large)) {
            LoadingText(height = LayoutTokens.xl, animate = false)
            Spacer(modifier = Modifier.height(LayoutTokens.large))
            LoadingListItem(animate = false)
            Spacer(modifier = Modifier.height(LayoutTokens.large))
            LoadingTile(animate = false)
        }
    }
}

fun UiLoadState<*>.blocksContent(): Boolean = when (this) {
    UiLoadState.Loading -> true
    is UiLoadState.Error -> !hasCachedValue
    else -> false
}

fun <T> UiLoadState<List<T>>.valueOrEmpty(): List<T> = when (this) {
    is UiLoadState.Content -> value
    is UiLoadState.Empty -> value
    is UiLoadState.Error -> cachedValue.orEmpty()
    UiLoadState.Loading -> emptyList()
}

@Composable
fun UiLoadStateNotice(
    state: UiLoadState<*>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loadingLabel: String = "Loading records..."
) {
    val error = state as? UiLoadState.Error<*>
    val loading = state == UiLoadState.Loading
    // Avoid flashing a spinner on fast local DB reads; errors always show immediately.
    var showLoading by remember(loading) { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(200)
            showLoading = true
        }
    }
    if (!showLoading && error == null) return
    val cached = error?.hasCachedValue == true
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                loading -> MaterialTheme.colorScheme.surfaceContainerLow
                cached -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.errorContainer
            }
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                modifier = Modifier.weight(1f),
                text = when {
                    loading -> loadingLabel
                    cached -> "Showing saved data. Some records could not refresh."
                    else -> error?.cause?.localizedMessage ?: "Some records are unavailable."
                },
                color = when {
                    loading -> MaterialTheme.colorScheme.onSurface
                    cached -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onErrorContainer
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (!loading) {
                TextButton(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}

@Stable
data class UniversalSelectionSnapshot(
    val isActive: Boolean = false,
    val selectedIds: List<String> = emptyList()
)

@Stable
class UniversalSelectionController(initialState: UniversalSelectionSnapshot = UniversalSelectionSnapshot()) {
    private val selectedIds = mutableStateMapOf<String, Boolean>()

    var isSelectionActive by mutableStateOf(initialState.isActive)
        private set

    init {
        initialState.selectedIds.forEach { id -> selectedIds[id] = true }
    }

    val selectedCount: Int get() = selectedIds.size

    fun isSelected(id: String): Boolean = selectedIds.containsKey(id)

    fun enterSelection(id: String) {
        if (!isSelectionActive) {
            isSelectionActive = true
        }
        selectedIds[id] = true
    }

    fun exitSelection() {
        selectedIds.clear()
        isSelectionActive = false
    }

    fun toggleSelection(id: String) {
        if (!isSelectionActive) {
            isSelectionActive = true
        }
        if (selectedIds.containsKey(id)) {
            selectedIds.remove(id)
            if (selectedIds.isEmpty()) {
                isSelectionActive = false
            }
        } else {
            selectedIds[id] = true
        }
    }

    fun selectAll(visibleIds: List<String>) {
        if (visibleIds.isEmpty()) {
            return
        }
        visibleIds.forEach { id -> selectedIds[id] = true }
        isSelectionActive = true
    }

    fun toggleSelectAll(visibleIds: List<String>) {
        if (visibleIds.isEmpty()) {
            return
        }
        val allVisibleSelected = visibleIds.all { selectedIds.containsKey(it) }
        if (allVisibleSelected) {
            visibleIds.forEach { id -> selectedIds.remove(id) }
            if (selectedIds.isEmpty()) {
                isSelectionActive = false
            }
        } else {
            visibleIds.forEach { id -> selectedIds[id] = true }
            isSelectionActive = true
        }
    }

    fun selectedIdsSnapshot(): Set<String> = selectedIds.keys.toSet()

    fun isAllSelected(visibleIds: Collection<String>): Boolean =
        visibleIds.isNotEmpty() && visibleIds.all { selectedIds.containsKey(it) }

    fun snapshot(): UniversalSelectionSnapshot = UniversalSelectionSnapshot(
        isActive = isSelectionActive,
        selectedIds = selectedIds.keys.toList()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalSelectionTopAppBar(
    controller: UniversalSelectionController,
    visibleItemCount: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onExport: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!controller.isSelectionActive) return

    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = "${controller.selectedCount} selected",
                color = AppColors.textPrimary,
                maxLines = 1
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(AppIcons.Close, contentDescription = "Close selection")
            }
        },
        actions = {
            if (visibleItemCount > 0) {
                IconButton(onClick = onSelectAll) {
                    Icon(
                        AppIcons.CheckCircle,
                        contentDescription = "Select all",
                        tint = AppColors.textPrimary
                    )
                }
            }
            if (controller.selectedCount > 0 && onExport != null) {
                IconButton(onClick = onExport) {
                    Icon(
                        AppIcons.Download,
                        contentDescription = "Export",
                        tint = AppColors.textPrimary
                    )
                }
            }
            if (controller.selectedCount == 1 && onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(AppIcons.Edit, contentDescription = "Edit", tint = AppColors.textPrimary)
                }
            }
            if (onDelete != null && controller.selectedCount > 0) {
                IconButton(onClick = onDelete) {
                    Icon(AppIcons.Delete, contentDescription = "Delete", tint = AppColors.error)
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.cardBg)
    )
}

@Composable
fun UniversalSelectionIndicator(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    selectedColor: Color = AppColors.primary,
    // Ink on lime (white on lime is ~1.6:1 and nearly invisible).
    contentColor: Color = Ink.jet
) {
    val animatedBackground by animateColorAsState(
        targetValue = if (isSelected) selectedColor else Color.Transparent,
        animationSpec = tween(220),
        label = "selection_indicator_background"
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (isSelected) selectedColor else AppColors.border,
        animationSpec = tween(220),
        label = "selection_indicator_border"
    )

    Box(
        modifier = modifier
            .size(24.dp)
            .border(2.dp, animatedBorder, CircleShape)
            .background(animatedBackground, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                AppIcons.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

data class PinLookupResult(
    val city: String,
    val state: String,
    val stateCode: String
)

/**
 * Debounced PIN auto-fill: runs [fetchPinLookup] once `pin` is 6 digits.
 * Callbacks: [onStart]/[onFinish] wrap the fetch (for loading flags),
 * [onResolved] on success, [onFailed] on lookup miss, [onInvalid] for
 * non-6-digit input (also use to clear stale flags/messages).
 */
@Composable
fun PinAutoFillEffect(
    pin: String,
    debounceMs: Long = 300L,
    onResolved: (PinLookupResult) -> Unit,
    onFailed: () -> Unit = {},
    onInvalid: () -> Unit = {},
    onStart: () -> Unit = {},
    onFinish: () -> Unit = {},
    viewModel: AppViewModel? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(pin) {
        if (pin.length == 6 && pin.all(Char::isDigit)) {
            delay(debounceMs)
            suspend fun runLookup() {
                onStart()
                val result = try {
                    fetchPinLookup(pin)
                } finally {
                    onFinish()
                }
                if (result != null) onResolved(result) else onFailed()
            }
            // No consent popup: online lookups are already disclosed in the
            // privacy policy accepted during onboarding.
            runLookup()
        } else {
            onInvalid()
        }
    }
}

/**
 * Normalize an IFSC code: uppercase, strip whitespace.
 */
fun normalizeIfsc(input: String): String =
    input.uppercase(java.util.Locale.ROOT).replace("\\s".toRegex(), "")

fun ifscVerifiedMessage(bankName: String, branchName: String): String = buildString {
    append("Bank verified: ")
    append(bankName)
    if (branchName.isNotBlank()) {
        append(", ")
        append(branchName)
    }
}

/**
 * Auto-verify an 11-character IFSC via [AppViewModel.fetchIfscDetails].
 */
@Composable
fun IfscVerifyEffect(
    viewModel: AppViewModel,
    ifsc: String,
    onResolved: (bankName: String, branchName: String, message: String) -> Unit,
    onStart: () -> Unit = {},
    onFinish: () -> Unit = {}
) {
    val currentIfsc by androidx.compose.runtime.rememberUpdatedState(ifsc)
    LaunchedEffect(ifsc) {
        if (Utils.isValidIfsc(ifsc)) {
            onStart()
            viewModel.fetchIfscDetails(ifsc) { bankName, branchName ->
                // Ignore a response for a value the user has already replaced.
                if (currentIfsc != ifsc) return@fetchIfscDetails
                onFinish()
                if (!bankName.isNullOrBlank()) {
                    val branch = branchName.orEmpty()
                    onResolved(bankName, branch, ifscVerifiedMessage(bankName, branch))
                }
            }
        }
    }
}

suspend fun httpGetWithRetry(
    urlString: String,
    maxAttempts: Int = 3,
    initialDelayMs: Long = 400L,
    timeoutMs: Int = 5000,
    maxResponseBytes: Int = 1024 * 1024
): String? = withContext(Dispatchers.IO) {
    val parsedUrl = runCatching { java.net.URL(urlString) }.getOrNull() ?: return@withContext null
    if (!parsedUrl.protocol.equals("https", ignoreCase = true)) return@withContext null
    var delayMs = initialDelayMs
    for (attempt in 1..maxAttempts) {
        var connection: java.net.HttpURLConnection? = null
        try {
            connection = (parsedUrl.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
            }
            val code = connection.responseCode
            if (code in 200..299) {
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(4096)
                connection.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        if (out.size() + read > maxResponseBytes) return@withContext null
                        out.write(buf, 0, read)
                    }
                }
                return@withContext out.toString(Charsets.UTF_8.name())
            }
            if (code !in 500..599 && code != 429) {
                return@withContext null
            }
        } catch (e: java.io.IOException) {
            if (attempt == maxAttempts) return@withContext null
        } finally {
            connection?.disconnect()
        }
        if (attempt < maxAttempts) {
            delay(delayMs)
            delayMs *= 2
        }
    }
    null
}

suspend fun fetchPinLookup(pinCode: String): PinLookupResult? = withContext(Dispatchers.IO) {
    val sanitized = pinCode.trim()
    if (!sanitized.matches(Regex("^[1-9][0-9]{5}$"))) return@withContext null
    runCatching {
        val response = httpGetWithRetry("https://api.postalpincode.in/pincode/$sanitized")
            ?: return@runCatching null
        val root = JSONArray(response).optJSONObject(0) ?: return@runCatching null
        if (!root.optString("Status").equals("Success", ignoreCase = true)) return@runCatching null
        val postOffice =
            root.optJSONArray("PostOffice")?.optJSONObject(0) ?: return@runCatching null
        val city = postOffice.optString("District").trim()
        val state = postOffice.optString("State").trim()
        if (city.isBlank() || state.isBlank()) return@runCatching null
        val stateCode = resolveIndianStateInfo(state)?.second.orEmpty()
        PinLookupResult(city = city, state = state, stateCode = stateCode)
    }.getOrNull()
}

@Composable
fun StateDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onStateSelected: (Pair<String, String>) -> Unit,
    modifier: Modifier = Modifier
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .fillMaxWidth(0.92f)
            .height(280.dp)
    ) {
        Utils.INDIAN_STATES.forEach { statePair ->
            DropdownMenuItem(
                text = {
                    Text(
                        "${statePair.first} (Code ${statePair.second})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                onClick = { onStateSelected(statePair) }
            )
        }
    }
}

@Composable
fun RetailTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    fieldModifier: Modifier = Modifier
) = ZbField(
    value = value,
    onValueChange = onValueChange,
    label = label,
    modifier = modifier,
    placeholder = placeholder,
    readOnly = readOnly,
    singleLine = singleLine,
    trailingIcon = trailingIcon,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    isError = isError,
    supportingText = supportingText,
    fieldModifier = fieldModifier
)

/**
 * Shared chrome for the first-run wizard: header, scrollable body, pinned footer button.
 * Used by every onboarding / terms / permission / setup step so back-stack, spacing and
 * the primary action read the same on all of them.
 */
@Composable
fun WizardScaffold(
    title: String,
    onNext: () -> Unit,
    nextLabel: String = "Continue",
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    stepLabel: String? = null,
    stepProgress: Int? = null,
    onBack: (() -> Unit)? = null,
    nextEnabled: Boolean = true,
    hint: String? = null,
    secondary: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (onBack != null || stepLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
                if (stepLabel != null) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stepLabel,
                        fontSize = 16.sp,
                        color = AppColors.textSecondary
                    )
                }
            }
        }

        val wizardScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(wizardScroll)
                .verticalFadeEdges(wizardScroll)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            if (stepProgress != null) {
                StepProgress(step = stepProgress)
                Spacer(modifier = Modifier.height(24.dp))
            }
            WizardTitle(text = title, subtitle = subtitle)
            content()
            Spacer(modifier = Modifier.height(24.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (hint != null) {
                Text(
                    text = hint,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textSecondary
                )
            }
            secondary?.invoke()
            Button(
                onClick = onNext,
                enabled = nextEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = nextLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

val STATE_CODE_TO_NAME = Utils.STATE_NAME_BY_CODE

data class GstinParseResult(
    val gstin: String,
    val valid: Boolean?,
    val stateCode: String,
    val pan: String,
    val stateName: String?
)

fun parseGstinInput(
    value: String,
    currentPan: String,
    currentState: String,
    currentStateCode: String
): GstinParseResult {
    val v = value.uppercase(java.util.Locale.ROOT).filter { it.isLetterOrDigit() }.take(15)
    if (v.length != 15) {
        return GstinParseResult(v, null, currentStateCode, currentPan, null)
    }
    val valid = Utils.isValidGstin(v)
    if (!valid) {
        return GstinParseResult(v, false, currentStateCode, currentPan, null)
    }
    val code = v.substring(0, 2)
    val extractedPan = v.substring(2, 12)
    val stateName = STATE_CODE_TO_NAME[code]
        ?: return GstinParseResult(v, false, currentStateCode, currentPan, null)
    return GstinParseResult(
        gstin = v,
        valid = true,
        stateCode = code,
        pan = extractedPan,
        stateName = stateName
    )
}

@Composable
fun GstinValidationFeedback(
    gstin: String,
    gstinValid: Boolean?,
    pan: String,
    state: String,
    stateCode: String,
    modifier: Modifier = Modifier
) {
    when {
        gstin.length == 15 && gstinValid == true -> {
            Column(modifier = modifier.padding(top = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .background(AppColors.successBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = "Valid",
                        tint = AppColors.success,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        "Valid GSTIN",
                        color = AppColors.success,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (pan.isNotBlank()) {
                    Text(
                        "PAN: $pan (auto-extracted)",
                        color = AppColors.textSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (state.isNotBlank()) {
                    Text(
                        "State: $state (Code: $stateCode)",
                        color = AppColors.textSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        gstin.length == 15 && gstinValid == false -> {
            Column(modifier = modifier.padding(top = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .background(AppColors.errorBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "Invalid",
                        tint = AppColors.error,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        "Invalid GSTIN format",
                        color = AppColors.error,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "Check: 2 digits + 5 letters + 4 digits + letter + digit/letter + Z + digit/letter",
                    color = AppColors.textTertiary,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteConfirmSheet(
    visible: Boolean,
    title: String,
    body: String,
    stats: List<Pair<String, String>>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = AppColors.cardBg
    ) {
        // Scrollable so Cancel/Delete stay reachable in phone landscape,
        // where the sheet content is taller than the short window.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Semantic.errorBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Delete,
                    contentDescription = null,
                    tint = Semantic.error,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                fontSize = 13.sp,
                color = AppColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            ZbCard(modifier = Modifier.fillMaxWidth()) {
                stats.forEachIndexed { index, (label, value) ->
                    DeleteStatRow(label = label, value = value)
                    if (index != stats.lastIndex) {
                        HorizontalDivider(color = AppColors.border)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SecondaryButton(
                    label = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                val deleteInteractionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .pressScale(interactionSource = deleteInteractionSource),
                    interactionSource = deleteInteractionSource,
                    shape = ShapeTokens.pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeColors.deleteBg,
                        contentColor = ThemeColors.deleteContent
                    )
                ) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun VoucherDeleteSheet(
    visible: Boolean,
    count: Int,
    totalValue: Double,
    ledgerEntryCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this voucher?" else "Delete $count vouchers?",
        body = "This will permanently remove the selected vouchers and reverse their ledger postings. This action cannot be undone.",
        stats = listOf(
            "Vouchers" to count.toString(),
            "Ledger entries reversed" to ledgerEntryCount.toString(),
            "Total value" to Utils.formatIndianCurrency(totalValue)
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun PartyDeleteSheet(
    visible: Boolean,
    count: Int,
    totalOutstanding: Double,
    ledgerEntryCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this party?" else "Delete $count parties?",
        body = "This will permanently remove the selected parties. A party with voucher or ledger history cannot be deleted. This action cannot be undone.",
        stats = listOf(
            "Parties" to count.toString(),
            "Ledger entries" to ledgerEntryCount.toString(),
            "Total outstanding" to Utils.formatIndianCurrency(kotlin.math.abs(totalOutstanding))
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun ProductDeleteSheet(
    visible: Boolean,
    count: Int,
    stockUnits: Double,
    stockValue: Double,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this product?" else "Delete $count products?",
        body = "This will permanently remove the selected products from your catalog. This action cannot be undone.",
        stats = listOf(
            "Products" to count.toString(),
            "Stock units removed" to (if (stockUnits % 1.0 == 0.0) stockUnits.toLong()
                .toString() else stockUnits.toString()),
            "Stock value removed" to Utils.formatIndianCurrency(stockValue)
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun DeleteStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = AppColors.textSecondary)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.textPrimary
        )
    }
}
