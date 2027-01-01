package com.mavo.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Utils
import com.mavo.app.ui.screens.resolveIndianStateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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
    containerColor: Color = Lime.lime500,
    contentColor: Color = LimeTextOnAccent
) {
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
            containerColor = containerColor,
            contentColor = contentColor,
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

private val LimeTextOnAccent = OverlayTokens.onAccentDark

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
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

private fun scrollbarThumbRect(
    widthPx: Float,
    heightPx: Float,
    thumbWidthPx: Float,
    insetPx: Float,
    vInsetPx: Float,
    frac: Float,
    thumbFrac: Float
): Pair<Offset, Size> {
    val trackHeight = (heightPx - vInsetPx * 2).coerceAtLeast(0f)
    val thumbHeight = trackHeight * thumbFrac.coerceIn(0.08f, 0.6f)
    val thumbY = vInsetPx + (trackHeight - thumbHeight) * frac.coerceIn(0f, 1f)
    val x = widthPx - insetPx - thumbWidthPx
    return Offset(x, thumbY) to Size(thumbWidthPx, thumbHeight)
}

private fun DrawScope.drawInCardScrollbar(
    frac: Float,
    thumbFrac: Float,
    trackColor: Color,
    thumbColor: Color
) {
    val thumbWidth = 6.dp.toPx()
    val inset = 4.dp.toPx()
    val vInset = 8.dp.toPx()
    val trackHeight = (size.height - vInset * 2).coerceAtLeast(0f)
    if (trackHeight <= 0f) return
    val (thumbPos, thumbSize) = scrollbarThumbRect(
        size.width, size.height, thumbWidth, inset, vInset, frac, thumbFrac
    )
    val radius = CornerRadius(thumbWidth / 2, thumbWidth / 2)
    val trackWidth = 1.dp.toPx()
    drawRoundRect(
        color = trackColor.copy(alpha = trackColor.alpha * 0.45f),
        topLeft = Offset(thumbPos.x + thumbWidth / 2 - trackWidth / 2, vInset),
        size = Size(trackWidth, trackHeight),
        cornerRadius = CornerRadius(trackWidth / 2, trackWidth / 2)
    )
    drawRoundRect(
        color = thumbColor,
        topLeft = thumbPos,
        size = thumbSize,
        cornerRadius = radius
    )
}

/**
 * Draggable scrollbar interaction shared by the lazy-list and scroll-state
 * scrollbar modifiers. Runs in the Initial pass so a drag starting on the
 * thumb/track is claimed before the list's own scrolling sees it; presses
 * outside the right-edge hot zone are left completely alone (rows/buttons
 * keep working). Dragging the thumb scrolls proportionally; tapping the
 * track outside the thumb pages toward the tap.
 */
private fun Modifier.scrollbarPointerDrag(
    scrollKey: Any,
    fracAndThumbFrac: () -> Pair<Float, Float>?,
    viewportPx: () -> Float,
    maxScrollPx: () -> Float,
    sendScrollPx: (Float) -> Unit
): Modifier = pointerInput(scrollKey) {
    val hotzonePx = 20.dp.toPx()
    val vInsetPx = 8.dp.toPx()
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                ?: continue
            if (down.position.x < size.width - hotzonePx) continue
            val (frac, thumbFrac) = fracAndThumbFrac() ?: continue
            val (thumbPos, thumbSize) = scrollbarThumbRect(
                size.width.toFloat(), size.height.toFloat(),
                6.dp.toPx(), 4.dp.toPx(), vInsetPx, frac, thumbFrac
            )
            val expand = 10.dp.toPx()
            val onThumb = down.position.y in
                    (thumbPos.y - expand)..(thumbPos.y + thumbSize.height + expand)
            down.consume()
            if (onThumb) {
                var lastY = down.position.y
                var dragging = true
                while (dragging) {
                    val moveEvent = awaitPointerEvent(PointerEventPass.Initial)
                    val change = moveEvent.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        dragging = false
                    } else if (change.changedToUpIgnoreConsumed()) {
                        change.consume()
                        dragging = false
                    } else {
                        val dy = change.position.y - lastY
                        lastY = change.position.y
                        val trackTravelPx =
                            (size.height - vInsetPx * 2 - thumbSize.height).coerceAtLeast(1f)
                        val maxScroll = maxScrollPx()
                        if (maxScroll > 0f) {
                            sendScrollPx(dy * maxScroll / trackTravelPx)
                        }
                        change.consume()
                    }
                }
            } else {
                val dir = if (down.position.y < thumbPos.y) -1f else 1f
                sendScrollPx(dir * viewportPx() * 0.9f)
                var waiting = true
                while (waiting) {
                    val upEvent = awaitPointerEvent(PointerEventPass.Initial)
                    val change = upEvent.changes.firstOrNull { it.id == down.id }
                    if (change == null || change.changedToUpIgnoreConsumed()) {
                        change?.consume()
                        waiting = false
                    } else {
                        change.consume()
                    }
                }
            }
        }
    }
}

@Composable
fun Modifier.verticalListScrollbar(state: ScrollState): Modifier {
    val trackColor = AppColors.border.copy(alpha = 0.35f)
    val thumbColor = AppColors.textTertiary.copy(alpha = 0.65f)
    fun fracThumb(): Pair<Float, Float>? {
        if (state.maxValue <= 0) return null
        val viewport = state.viewportSize.toFloat()
        val thumbFrac = viewport / (viewport + state.maxValue)
        val frac = state.value.toFloat() / state.maxValue
        return frac to thumbFrac
    }
    // Pointer-input scopes are restricted-suspend, so scrollbar drag deltas are
    // handed to this effect, which applies them via the state's scroll block.
    val scrollChannel = remember(state) { Channel<Float>(Channel.BUFFERED) }
    LaunchedEffect(state) {
        for (delta in scrollChannel) {
            state.scroll { scrollBy(delta) }
        }
    }
    return this
        .drawWithContent {
            drawContent()
            fracThumb()?.let { (frac, thumbFrac) ->
                drawInCardScrollbar(frac, thumbFrac, trackColor, thumbColor)
            }
        }
        .scrollbarPointerDrag(
            scrollKey = state,
            fracAndThumbFrac = { fracThumb() },
            viewportPx = { state.viewportSize.toFloat() },
            maxScrollPx = { state.maxValue.toFloat() },
            sendScrollPx = { scrollChannel.trySend(it) }
        )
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

    override suspend fun onPreFling(available: Velocity): Velocity {
        val canConsume = if (available.y > 0f) canScrollBackward() else canScrollForward()
        return if (canConsume) Velocity.Zero else available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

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

@Composable
fun Modifier.lazyListScrollbar(
    state: LazyListState,
    onlyWhileScrolling: Boolean = false
): Modifier {
    // Always visible while the list is scrollable (onlyWhileScrolling kept for
    // call-site compatibility; fading it out hid the thumb mid-read).
    // Smooth the thumb position/size: row heights vary (headers vs vouchers) and
    // paged lists grow while scrolling, so raw index fractions jump up/down.
    // Height-based fraction + a short tween keeps the thumb steady.
    val thumbFracAnim = remember(state) { Animatable(1f) }
    val thumbPosAnim = remember(state) { Animatable(0f) }
    fun estimatedTotalHeight(): Float {
        val info = state.layoutInfo
        val total = info.totalItemsCount
        val visibleItems = info.visibleItemsInfo
        val viewport = info.viewportSize.height.toFloat()
        if (total <= 0 || visibleItems.isEmpty() || viewport <= 0f) return viewport
        val avgItemHeight = visibleItems.map { it.size }
            .average().toFloat().coerceAtLeast(1f)
        return (avgItemHeight * total).coerceAtLeast(viewport)
    }
    LaunchedEffect(state) {
        snapshotFlow {
            val info = state.layoutInfo
            val total = info.totalItemsCount
            val visibleItems = info.visibleItemsInfo
            val viewport = info.viewportSize.height.toFloat()
            if (total <= 0 || visibleItems.isEmpty() || viewport <= 0f) {
                null
            } else {
                val first = visibleItems.first()
                val avgItemHeight = visibleItems.map { it.size }
                    .average().toFloat().coerceAtLeast(1f)
                val totalHeight = (avgItemHeight * total).coerceAtLeast(viewport)
                val scrolled = first.index * avgItemHeight - first.offset
                val frac = if (totalHeight > viewport) {
                    (scrolled / (totalHeight - viewport)).coerceIn(0f, 1f)
                } else {
                    0f
                }
                frac to (viewport / totalHeight).coerceIn(0.02f, 1f)
            }
        }.collectLatest { target ->
            if (target != null) {
                val (frac, thumbFrac) = target
                thumbPosAnim.animateTo(frac, tween(120))
                thumbFracAnim.animateTo(thumbFrac, tween(120))
            }
        }
    }
    val trackColor = AppColors.border.copy(alpha = 0.35f)
    val thumbColor = AppColors.textTertiary.copy(alpha = 0.65f)
    // See verticalListScrollbar: deltas go through a channel to a scroll effect.
    val scrollChannel = remember(state) { Channel<Float>(Channel.BUFFERED) }
    LaunchedEffect(state) {
        for (delta in scrollChannel) {
            state.scroll { scrollBy(delta) }
        }
    }
    return this
        .drawWithContent {
            drawContent()
            if (state.canScrollForward || state.canScrollBackward) {
                if (state.layoutInfo.totalItemsCount > 0) {
                    drawInCardScrollbar(
                        thumbPosAnim.value,
                        thumbFracAnim.value,
                        trackColor,
                        thumbColor
                    )
                }
            }
        }
        .scrollbarPointerDrag(
            scrollKey = state,
            fracAndThumbFrac = {
                if (!state.canScrollForward && !state.canScrollBackward) null
                else thumbPosAnim.value to thumbFracAnim.value
            },
            viewportPx = { state.layoutInfo.viewportSize.height.toFloat() },
            maxScrollPx = {
                (estimatedTotalHeight() - state.layoutInfo.viewportSize.height.toFloat())
                    .coerceAtLeast(0f)
            },
            sendScrollPx = { scrollChannel.trySend(it) }
        )
}

@Composable
fun Modifier.lazyGridScrollbar(state: LazyGridState): Modifier {
    val thumbFracAnim = remember(state) { Animatable(1f) }
    val thumbPosAnim = remember(state) { Animatable(0f) }

    // (frac, thumbFrac, maxScrollPx) estimated from the grid layout: items are
    // grouped into rows by their y offset; row count derives from the column
    // count of the first visible row.
    fun metrics(): Triple<Float, Float, Float>? {
        val info = state.layoutInfo
        val total = info.totalItemsCount
        val visible = info.visibleItemsInfo
        val viewport = info.viewportSize.height.toFloat()
        if (total <= 0 || visible.isEmpty() || viewport <= 0f) return null
        val first = visible.first()
        val cols = visible.count { it.offset.y == first.offset.y }.coerceAtLeast(1)
        val rowYs = visible.map { it.offset.y }.distinct().sorted()
        val avgRowHeight = if (rowYs.size > 1) {
            rowYs.zipWithNext { a, b -> b - a }.average().toFloat()
        } else {
            first.size.height.toFloat()
        }.coerceAtLeast(1f)
        val rowCount = ((total + cols - 1) / cols).toFloat()
        val totalHeight = (avgRowHeight * rowCount).coerceAtLeast(viewport)
        val firstRow = (first.index / cols).toFloat()
        val scrolled = (firstRow * avgRowHeight - first.offset.y).coerceAtLeast(0f)
        val maxScroll = (totalHeight - viewport).coerceAtLeast(0f)
        val frac = if (maxScroll > 0f) (scrolled / maxScroll).coerceIn(0f, 1f) else 0f
        return Triple(frac, (viewport / totalHeight).coerceIn(0.02f, 1f), maxScroll)
    }

    LaunchedEffect(state) {
        snapshotFlow { metrics() }.collectLatest { target ->
            if (target != null) {
                thumbPosAnim.animateTo(target.first, tween(120))
                thumbFracAnim.animateTo(target.second, tween(120))
            }
        }
    }
    val trackColor = AppColors.border.copy(alpha = 0.35f)
    val thumbColor = AppColors.textTertiary.copy(alpha = 0.65f)
    val scrollChannel = remember(state) { Channel<Float>(Channel.BUFFERED) }
    LaunchedEffect(state) {
        for (delta in scrollChannel) {
            state.scroll { scrollBy(delta) }
        }
    }
    return this
        .drawWithContent {
            drawContent()
            val m = metrics()
            if (m != null && m.third > 0f) {
                drawInCardScrollbar(thumbPosAnim.value, thumbFracAnim.value, trackColor, thumbColor)
            }
        }
        .scrollbarPointerDrag(
            scrollKey = state,
            fracAndThumbFrac = {
                val m = metrics()
                if (m == null || m.third <= 0f) null
                else thumbPosAnim.value to thumbFracAnim.value
            },
            viewportPx = { state.layoutInfo.viewportSize.height.toFloat() },
            maxScrollPx = { metrics()?.third ?: 0f },
            sendScrollPx = { scrollChannel.trySend(it) }
        )
}
/** Pill-shaped dark snackbar matching the app chrome; used instead of the stock square one. */
@Composable
fun AppSnackbarHost(
    hostState: androidx.compose.material3.SnackbarHostState,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        androidx.compose.material3.Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(percent = 50),
            containerColor = BrandColors.aubergineInk,
            contentColor = Color.White
        )
    }
}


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
    // No IME-visibility focus effect here (deliberately): see MavoTextField —
    // reacting to inset flicker with a global clearFocus() races focus hops.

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
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    // No IME-visibility focus effect here (deliberately): reacting to inset
    // flicker with a global clearFocus() races every focus change — it killed
    // the target field on IME Next hops and ate the first tap on any field.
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
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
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
            trailingIcon = trailingIcon ?: if (value.isNotEmpty() && !readOnly && onClick == null) {
                {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = "Clear search",
                            tint = AppColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else null,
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
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified
) {
    if (options.isEmpty()) return
    val prefs = rememberPremiumMotionPrefs()
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    MaterialSurface(
        modifier = modifier.fillMaxWidth(),
        shape = ShapeTokens.pillShape,
        color = Surface.sectionHeaderBg
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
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
                AppProgressBar(progress = null, label = loadingLabel, size = 64.dp)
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
            runLookup()
        } else {
            onInvalid()
        }
    }
}

fun normalizeIfsc(input: String): String =
    input.uppercase(java.util.Locale.ROOT).replace("\\s".toRegex(), "")

/**
 * Wraps [text] into lines of at most [charsPerLine] characters (spaces and
 * dashes count). Breaks at the last space inside the limit; a continuous
 * word longer than the limit is hard-broken mid-word.
 */
fun wrapAtCharLimit(text: String, charsPerLine: Int = 18): String {
    require(charsPerLine > 0)
    val lines = mutableListOf<String>()
    var rest = text.trim()
    while (rest.length > charsPerLine) {
        val window = rest.take(charsPerLine + 1)
        val breakAt = window.lastIndexOf(' ')
        if (breakAt > 0) {
            lines += rest.substring(0, breakAt).trimEnd()
            rest = rest.substring(breakAt + 1).trimStart()
        } else {
            lines += rest.take(charsPerLine)
            rest = rest.drop(charsPerLine).trimStart()
        }
    }
    if (rest.isNotEmpty()) lines += rest
    return lines.joinToString("\n")
}

fun ifscVerifiedMessage(bankName: String, branchName: String): String = buildString {
    append("Bank verified: ")
    append(bankName)
    if (branchName.isNotBlank()) {
        append(", ")
        append(branchName)
    }
}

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
        if (onBack != null || stepLabel != null || stepProgress != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    Box(modifier = Modifier.staggeredEntrance(0)) {
                        CircleIconButton(
                            icon = AppIcons.Back,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
                if (stepProgress != null) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .staggeredEntrance(50)
                    ) {
                        StepProgress(step = stepProgress)
                    }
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
            Box(modifier = Modifier.staggeredEntrance(90)) {
                WizardTitle(text = title, subtitle = subtitle)
            }
            content()
            Spacer(modifier = Modifier.height(24.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp, top = 8.dp)
                .staggeredEntrance(440),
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
        body = "This will permanently remove the selected parties along with their vouchers and ledger history. This action cannot be undone.",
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
fun GodownDeleteSheet(
    visible: Boolean,
    count: Int,
    itemCount: Int,
    includesDefault: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this godown?" else "Delete $count godowns?",
        body = if (includesDefault) {
            "Goods in the selected godowns will move to the Main / Default godown. The Main / Default godown itself cannot be deleted and will be kept. This action cannot be undone."
        } else {
            "Goods stored in the selected godowns will move to the Main / Default godown. This action cannot be undone."
        },
        stats = listOf(
            "Godowns" to count.toString(),
            "Items moved to default" to itemCount.toString()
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

