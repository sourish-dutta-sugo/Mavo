package com.mavo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.mavo.app.ui.animation.cardExpandClickable
import com.mavo.app.ui.animation.pressScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.mavo.app.ui.theme.AppIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.BrandColors
import com.mavo.app.ui.theme.DimensionTokens
import com.mavo.app.ui.theme.ElevationTokens
import com.mavo.app.ui.theme.IconTokens
import com.mavo.app.ui.theme.Ink
import com.mavo.app.ui.theme.Lime
import com.mavo.app.ui.theme.ThemeColors
import com.mavo.app.ui.theme.LayoutTokens
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import com.mavo.app.ui.theme.TextSizeTokens
import com.mavo.app.ui.theme.mavoInputColors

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
            .clip(RoundedCornerShape(20.dp))
            .background(BrandColors.mangoPunch)
            .border(1.dp, BrandColors.aubergineInk.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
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
    Surface(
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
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
                            Spacer(modifier = Modifier.height(6.dp))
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
            Spacer(modifier = Modifier.width(44.dp))
        }
        Spacer(modifier = Modifier.weight(1f))
        val displayText = title.ifBlank { stepLabel }
        if (displayText.isNotBlank()) {
            Text(
                text = displayText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (onClose != null) {
            CircleIconButton(
                icon = AppIcons.Close,
                contentDescription = "Close",
                onClick = onClose
            )
        } else {
            Spacer(modifier = Modifier.width(44.dp))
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
    enabled: Boolean = true
) {
    // Flow progression action (Save / Continue): Lime-500 with Jet text, pill, 56dp.
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(DimensionTokens.buttonHeightLarge)
            .pressScale(enabled = enabled, interactionSource = interactionSource),
        interactionSource = interactionSource,
        enabled = enabled,
        shape = ShapeTokens.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = Lime.lime500,
            contentColor = LimeTextOnAccent,
            disabledContainerColor = Surface.inputDisabled,
            disabledContentColor = AppColors.textTertiary
        )
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

private val LimeTextOnAccent = Color(0xFF121212)

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    // Utility action: flat tonal Elev-2 pill (Samsung secondary-button pattern).
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(DimensionTokens.buttonHeightLarge)
            .pressScale(enabled = enabled, interactionSource = interactionSource),
        interactionSource = interactionSource,
        enabled = enabled,
        shape = ShapeTokens.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = Surface.sectionHeaderBg,
            contentColor = AppColors.textPrimary,
            disabledContainerColor = Surface.inputDisabled,
            disabledContentColor = AppColors.textTertiary
        )
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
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
            modifier = fieldModifier.fillMaxWidth().heightIn(min = DimensionTokens.inputHeight),
            placeholder = placeholder?.let {
                { Text(text = it, fontSize = TextSizeTokens.bodyLarge, color = AppColors.inputPlaceholder) }
            },
            readOnly = readOnly,
            singleLine = singleLine,
            textStyle = TextStyle(
                color = AppColors.inputText,
                fontFamily = com.mavo.app.ui.theme.InterFontFamily,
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
            modifier = Modifier.fillMaxWidth().then(modifier),
            placeholder = {
                Text(text = placeholder, fontSize = TextSizeTokens.bodyLarge, color = AppColors.inputPlaceholder)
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
                fontFamily = com.mavo.app.ui.theme.InterFontFamily,
                fontSize = TextSizeTokens.bodyLarge,
                fontFeatureSettings = "tnum"
            ),
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Surface.inputBorderFocus,
                unfocusedBorderColor = Surface.borderLight,
                focusedContainerColor = AppColors.cardBg,
                unfocusedContainerColor = AppColors.cardBg,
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
                .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick)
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

@Composable
fun ChipRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier.fillMaxWidth(),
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
    // Light Elev-2 track (same treatment as the Reports tabs) with a dark
    // selected segment (chipSelected tokens) — selection never reads as a
    // bright white pill, and never lime.
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ShapeTokens.pillShape,
        color = Surface.sectionHeaderBg,
        border = BorderStroke(DimensionTokens.borderThin, Surface.cardBorder)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(2.dp)) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    border = BorderStroke(0.dp, Color.Transparent),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = ThemeColors.chipSelectedBg,
                        activeContentColor = ThemeColors.chipSelectedContent,
                        inactiveContainerColor = Color.Transparent,
                        inactiveContentColor = AppColors.textSecondary
                    )
                ) {
                    Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = fontSize)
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
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = Lime.lime700)
            ) {
                Text(actionLabel)
            }
        }
    }
}
