package com.mavo.app.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.services.CsvTransferManager
import com.mavo.app.services.ExportTarget
import com.mavo.app.services.TransferFormat
import com.mavo.app.ui.screens.getVoucherDisplayName
import io.github.zainkhalid91.loaders.LoaderConfig
import io.github.zainkhalid91.loaders.SlidingBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FloatingSearchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    squircle: Boolean = false
) {
    val shape = if (squircle) RoundedCornerShape(24.dp) else CircleShape
    val searchPrefs = rememberPremiumMotionPrefs()
    val searchInteractionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(52.dp)
            .captureMorphOrigin { MorphOrigins.searchButton = it }
            .pressScale(
                enabled = searchPrefs.immersive,
                interactionSource = searchInteractionSource
            )
            .clip(shape)
            .background(Ink.borderDark)
            .border(DimensionTokens.borderThin, Ink.slate, shape)
            .clickable(
                interactionSource = searchInteractionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Search,
            contentDescription = "Search",
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun UniversalSearchOverlay(
    active: Boolean,
    onClose: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search vouchers, items, contacts...",
    modifier: Modifier = Modifier,
    resultsContent: @Composable () -> Unit = {},
    large: Boolean = false
) {
    val motionPrefs = rememberPremiumMotionPrefs()
    val immersiveSearch = motionPrefs.immersive && motionPrefs.animationsEnabled
    AnimatedVisibility(
        visible = active,
        enter = if (!immersiveSearch) {
            fadeIn(animationSpec = tween(150))
        } else {
            fadeIn(animationSpec = tween(220)) +
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = if (motionPrefs.reducedMotion) Spring.DampingRatioNoBouncy else Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        initialOffsetY = { if (motionPrefs.reducedMotion) it / 12 else it / 4 }
                    ) +
                    scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        initialScale = if (motionPrefs.reducedMotion) 0.995f else 0.98f
                    )
        },
        exit = if (!immersiveSearch) {
            fadeOut(animationSpec = tween(150))
        } else {
            fadeOut(animationSpec = tween(180)) +
                    slideOutVertically(
                        animationSpec = tween(180),
                        targetOffsetY = { if (motionPrefs.reducedMotion) it / 12 else it / 6 }
                    )
        },
        modifier = modifier
    ) {
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusRequester = remember { FocusRequester() }

        val animatedScale by animateFloatAsState(
            targetValue = if (active) 1f else 0.92f,
            animationSpec = premiumSpringSpec(motionPrefs),
            label = "search_overlay_scale"
        )

        val morphOrigin = MorphOrigins.searchButton
        val useMorph = immersiveSearch && morphOrigin != null && !motionPrefs.reducedMotion
        var overlayWindowPos by remember { mutableStateOf(Offset.Zero) }
        val morphProgress = remember { Animatable(0f) }
        LaunchedEffect(active) {
            if (active) {
                if (useMorph) {
                    morphProgress.animateTo(
                        1f,
                        tween(MavoMotion.DurationContainerMs, easing = FastOutSlowInEasing)
                    )
                } else {
                    morphProgress.snapTo(1f)
                }
            } else if (useMorph) {
                morphProgress.animateTo(
                    0f,
                    tween(MavoMotion.DurationBaseMs, easing = FastOutSlowInEasing)
                )
            }
        }

        BackHandler(enabled = active) {
            keyboardController?.hide()
            onClose()
        }

        LaunchedEffect(active) {
            if (active) {
                delay(120)
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { overlayWindowPos = it.positionInWindow() }
                .pointerInput(Unit) {
                    detectTapGestures {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                }
        ) {
            val overlayDark = LocalAppTheme.current.isDark
            val backdropBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = if (overlayDark) {
                    listOf(
                        OverlayTokens.darkScrimTop.copy(alpha = 0.88f),
                        OverlayTokens.darkScrimMid.copy(alpha = 0.85f),
                        OverlayTokens.darkScrimTop.copy(alpha = 0.90f)
                    )
                } else {
                    listOf(
                        AppColors.screenBg.copy(alpha = 0.92f),
                        AppColors.screenBg.copy(alpha = 0.88f),
                        AppColors.screenBg.copy(alpha = 0.94f)
                    )
                }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (useMorph && morphProgress.value < 1f) {
                            Modifier.drawBehind {
                                val eased = FastOutSlowInEasing.transform(
                                    morphProgress.value.coerceIn(
                                        0f,
                                        1f
                                    )
                                )
                                val originTopLeft = morphOrigin.topLeft - overlayWindowPos
                                val rect = Rect(
                                    left = originTopLeft.x + (0f - originTopLeft.x) * eased,
                                    top = originTopLeft.y + (0f - originTopLeft.y) * eased,
                                    right = (originTopLeft.x + morphOrigin.size.width) +
                                            (size.width - (originTopLeft.x + morphOrigin.size.width)) * eased,
                                    bottom = (originTopLeft.y + morphOrigin.size.height) +
                                            (size.height - (originTopLeft.y + morphOrigin.size.height)) * eased
                                )
                                val corner = (morphOrigin.size.minDimension / 2f) * (1f - eased)
                                val clip = Path().apply {
                                    addRoundRect(RoundRect(rect, CornerRadius(corner)))
                                }
                                clipPath(clip) {
                                    drawRect(
                                        brush = backdropBrush,
                                        topLeft = rect.topLeft,
                                        size = rect.size
                                    )
                                }
                            }
                        } else {
                            Modifier.background(backdropBrush)
                        }
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                        alpha = if (useMorph) 0.35f + 0.65f * morphProgress.value else 1f
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = active,
                        enter = if (immersiveSearch) {
                            scaleIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeIn()
                        } else {
                            fadeIn(animationSpec = tween(150))
                        },
                        exit = if (immersiveSearch) scaleOut() + fadeOut() else fadeOut(
                            animationSpec = tween(150)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (large) 64.dp else 48.dp)
                                .clip(CircleShape)
                                .background(Surface.card)
                                .border(DimensionTokens.borderThin, Surface.cardBorder, CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    keyboardController?.hide()
                                    onClose()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "Close search",
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(if (large) 32.dp else 24.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    resultsContent()
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = active,
                    enter = if (!immersiveSearch) {
                        fadeIn(animationSpec = tween(150))
                    } else {
                        slideInVertically(
                            initialOffsetY = { if (motionPrefs.reducedMotion) it / 4 else it },
                            animationSpec = spring(
                                dampingRatio = if (motionPrefs.reducedMotion) Spring.DampingRatioNoBouncy else Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn()
                    },
                    exit = if (!immersiveSearch) {
                        fadeOut(animationSpec = tween(150))
                    } else {
                        slideOutVertically(
                            targetOffsetY = { if (motionPrefs.reducedMotion) it / 4 else it },
                            animationSpec = tween(180)
                        ) + fadeOut()
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(Surface.input)
                            .border(DimensionTokens.borderThin, Surface.cardBorder, CircleShape)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Search,
                                contentDescription = null,
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = placeholder,
                                        fontSize = 16.sp,
                                        color = AppColors.textTertiary
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = onQueryChange,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester),
                                    textStyle = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppColors.textPrimary
                                    ),
                                    cursorBrush = SolidColor(Lime.lime700),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        keyboardController?.hide()
                                    })
                                )
                            }

                            if (query.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.border.copy(alpha = 0.5f))
                                        .clickable { onQueryChange("") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "Clear query",
                                        tint = AppColors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class SettingsSearchItem(
    val category: String,
    val title: String,
    val description: String,
    val actionKey: String
)

val defaultSettingsSearchItems = listOf(
    SettingsSearchItem(
        "Business Profile",
        "Business Name & Details",
        "Appears on invoice header & documents",
        "business_profile"
    ),
    SettingsSearchItem(
        "Business Profile",
        "GSTIN & Tax Number",
        "Registered GSTIN and state code",
        "business_profile"
    ),
    SettingsSearchItem(
        "Business Profile",
        "Business Address & Phone",
        "Billing address, phone, email",
        "business_profile"
    ),
    SettingsSearchItem(
        "Bank & Tax",
        "Bank Account Details",
        "Account number, IFSC, bank name",
        "bank_tax"
    ),
    SettingsSearchItem(
        "Bank & Tax",
        "Default Tax Rates",
        "GST rate and tax configuration",
        "bank_tax"
    ),
    SettingsSearchItem(
        "Financial Year",
        "Active Financial Year",
        "Switch or manage financial year (e.g. 2025-26)",
        "financial_year"
    ),
    SettingsSearchItem(
        "Appearance",
        "Theme & Dark Mode",
        "Switch between light, dark, or system theme",
        "appearance"
    ),
    SettingsSearchItem(
        "Data & Backup",
        "Export Data (CSV)",
        "Export vouchers, parties, products, ledger to CSV or Excel",
        "export_csv"
    ),
    SettingsSearchItem(
        "Data & Backup",
        "Import Data (CSV)",
        "Import financial records from a CSV or Excel file",
        "import_csv"
    ),
    SettingsSearchItem(
        "About",
        "App Version & Changelog",
        "View Mavo version and release notes",
        "changelog"
    )
)

@Composable
fun UniversalSearchResultsContent(
    searchContext: SearchContext,
    query: String,
    vouchers: List<Voucher>,
    parties: List<Party>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    partyNameMap: Map<String, String>,
    settingsItems: List<SettingsSearchItem> = defaultSettingsSearchItems,
    onSelectVoucher: (String) -> Unit = {},
    onSelectParty: (String) -> Unit = {},
    onSelectProduct: (String) -> Unit = {},
    onSelectSettings: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val promptText = when (searchContext) {
        SearchContext.DASHBOARD -> "Type to search vouchers, items, contacts, settings..."
        SearchContext.VOUCHERS -> "Type to search vouchers and types..."
        SearchContext.PARTIES -> "Type to search customers and suppliers..."
        SearchContext.SETTINGS -> "Type to search settings and options..."
    }

    if (query.isBlank()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = promptText,
                fontSize = 13.sp,
                color = AppColors.textTertiary
            )
        }
        return
    }

    val q = query.lowercase(java.util.Locale.ROOT).trim()

    val foundVouchers = remember(vouchers, q, searchContext, partyNameMap) {
        if (searchContext == SearchContext.DASHBOARD || searchContext == SearchContext.VOUCHERS) {
            vouchers.filter {
                it.voucherNo.lowercase(java.util.Locale.ROOT).contains(q) ||
                        (partyNameMap[it.partyId]?.lowercase(java.util.Locale.ROOT)
                            ?.contains(q) == true) ||
                        it.type.lowercase(java.util.Locale.ROOT).contains(q) ||
                        Utils.formatDate(it.date).lowercase(java.util.Locale.ROOT).contains(q)
            }.take(if (searchContext == SearchContext.VOUCHERS) 10 else 5)
        } else emptyList()
    }

    val foundParties = remember(parties, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD || searchContext == SearchContext.PARTIES) {
            parties.filter {
                it.name.lowercase(java.util.Locale.ROOT).contains(q) ||
                        it.phone.contains(q) ||
                        (it.gstin?.lowercase(java.util.Locale.ROOT)?.contains(q) == true) ||
                        (it.city.lowercase(java.util.Locale.ROOT).contains(q) == true)
            }.take(if (searchContext == SearchContext.PARTIES) 10 else 5)
        } else emptyList()
    }

    val foundProducts = remember(products, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD) {
            products.filter {
                it.id.lowercase(java.util.Locale.ROOT).contains(q) ||
                        it.name.lowercase(java.util.Locale.ROOT).contains(q) ||
                        (it.hsnCode.lowercase(java.util.Locale.ROOT).contains(q) == true)
            }.take(5)
        } else emptyList()
    }

    val foundLedger = remember(ledgerEntries, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD) {
            ledgerEntries.filter {
                it.id.lowercase(java.util.Locale.ROOT).contains(q) ||
                        it.accountHead.lowercase(java.util.Locale.ROOT).contains(q) ||
                        (it.narration.lowercase(java.util.Locale.ROOT).contains(q) == true) ||
                        Utils.formatDate(it.date).lowercase(java.util.Locale.ROOT).contains(q)
            }.take(5)
        } else emptyList()
    }

    val foundSettings = remember(settingsItems, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD || searchContext == SearchContext.SETTINGS) {
            settingsItems.filter {
                it.title.lowercase(java.util.Locale.ROOT).contains(q) ||
                        it.category.lowercase(java.util.Locale.ROOT).contains(q) ||
                        it.description.lowercase(java.util.Locale.ROOT).contains(q)
            }.take(if (searchContext == SearchContext.SETTINGS) 10 else 5)
        } else emptyList()
    }

    val isEmpty =
        foundVouchers.isEmpty() && foundParties.isEmpty() && foundProducts.isEmpty() && foundLedger.isEmpty() && foundSettings.isEmpty()

    if (isEmpty) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching results found.",
                    fontSize = 13.sp,
                    color = AppColors.textTertiary
                )
            }
        }
    } else {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (foundVouchers.isNotEmpty()) {
                    Text(
                        "Vouchers",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textSecondary
                    )
                    foundVouchers.forEach { v ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectVoucher(v.id) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${v.voucherNo} · ${v.type}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = "${
                                        getVoucherDisplayName(
                                            v,
                                            partyNameMap
                                        )
                                    } · ${Utils.formatDate(v.date)}",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                            Text(
                                text = Utils.formatIndianCurrency(v.netAmount),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }

                if (foundParties.isNotEmpty()) {
                    if (foundVouchers.isNotEmpty()) Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Parties & Contacts",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textSecondary
                    )
                    foundParties.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectParty(p.id) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = "${p.type} · ${p.phone.ifBlank { "No Phone" }}",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                            if (!p.gstin.isNullOrBlank()) {
                                Text(
                                    text = p.gstin,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.textSecondary
                                )
                            }
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }

                if (foundSettings.isNotEmpty()) {
                    if (foundVouchers.isNotEmpty() || foundParties.isNotEmpty()) Spacer(
                        modifier = Modifier.height(
                            4.dp
                        )
                    )
                    Text(
                        "Settings Options",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textSecondary
                    )
                    foundSettings.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSettings(s.actionKey) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = "Category: ${s.category} · ${s.description}",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }

                if (foundLedger.isNotEmpty()) {
                    if (foundVouchers.isNotEmpty() || foundParties.isNotEmpty() || foundSettings.isNotEmpty()) Spacer(
                        modifier = Modifier.height(4.dp)
                    )
                    Text(
                        "Ledger Entries",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textSecondary
                    )
                    foundLedger.forEach { l ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = l.accountHead,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = l.narration,
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                            val amt =
                                if (l.debit > 0) "Dr. ${Utils.formatIndianCurrency(l.debit)}" else "Cr. ${
                                    Utils.formatIndianCurrency(l.credit)
                                }"
                            Text(
                                text = amt,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (l.debit > 0) AppColors.debit else AppColors.credit
                            )
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }

                if (foundProducts.isNotEmpty()) {
                    if (foundVouchers.isNotEmpty() || foundParties.isNotEmpty() || foundSettings.isNotEmpty() || foundLedger.isNotEmpty()) Spacer(
                        modifier = Modifier.height(4.dp)
                    )
                    Text(
                        "Stock Items",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textSecondary
                    )
                    foundProducts.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProduct(p.id) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = "HSN: ${p.hsnCode.ifBlank { "N/A" }} · Stock: ${p.openingStock}",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                            Text(
                                text = Utils.formatIndianCurrency(p.saleRate),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }
            }
        }
    }
}

@Composable
fun ExportFormatDialog(
    title: String,
    subtitle: String = "",
    onDismiss: () -> Unit,
    onChoose: (TransferFormat) -> Unit,
    inPane: Boolean = false,
    onChooseFormats: ((List<TransferFormat>) -> Unit)? = null
) {
    var selected by remember { mutableStateOf(TransferFormat.EXCEL) }
    var selectedFormats by remember { mutableStateOf(setOf(TransferFormat.EXCEL)) }
    val body: @Composable () -> Unit = {
        Column {
            if (subtitle.isNotBlank()) {
                Text(subtitle)
                Spacer(Modifier.height(8.dp))
            }
            TransferFormat.values().forEach { format ->
                val checked =
                    if (onChooseFormats != null) format in selectedFormats else selected == format
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (checked) Color.Black else Color.Transparent)
                        .clickable {
                            if (onChooseFormats != null) {
                                selectedFormats =
                                    if (checked) selectedFormats - format else selectedFormats + format
                            } else selected = format
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (onChooseFormats != null) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checkedNow ->
                                selectedFormats =
                                    if (checkedNow) selectedFormats + format else selectedFormats - format
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = if (checked) Color.White else Color.Black,
                                checkmarkColor = Color.Black
                            )
                        )
                    } else {
                        RadioButton(
                            selected = checked,
                            onClick = { selected = format },
                            colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                selectedColor = Color.White
                            )
                        )
                    }
                    Text(
                        text = when (format) {
                            TransferFormat.CSV -> "CSV (.csv)"
                            TransferFormat.EXCEL -> "Excel (.xlsx)"
                        },
                        color = if (checked) Color.White else AppColors.textPrimary
                    )
                }
            }
        }
    }
    val confirm: @Composable () -> Unit = {
        Button(
            enabled = onChooseFormats == null || selectedFormats.isNotEmpty(),
            onClick = {
                if (onChooseFormats != null) onChooseFormats(selectedFormats.toList()) else onChoose(
                    selected
                )
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black,
                contentColor = Color.White
            )
        ) { Text("Continue", color = Color.White) }
    }
    val dismiss: @Composable () -> Unit = {
        TextButton(
            onClick = onDismiss,
            colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
        ) { Text("Cancel", color = Color.Black) }
    }
    if (inPane) {
        PaneDialog(title, onDismiss, body, confirm, dismiss)
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = { body() },
            confirmButton = { confirm() },
            dismissButton = { dismiss() }
        )
    }
}

/**
 * App-wide operation progress: repo SlidingBar in app primary color.
 * Determinate [progress] 0f..1f draws a filled track matching the percent;
 * null runs the SlidingBar indeterminate segment.
 */
@Composable
fun AppProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    label: String = "Loading",
    size: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified
) {
    val barColor = AppColors.primaryText
    if (progress != null) {
        val fraction = progress.coerceIn(0f, 1f)
        BoxWithConstraints(
            modifier = (if (size == androidx.compose.ui.unit.Dp.Unspecified) {
                modifier.fillMaxWidth()
            } else {
                modifier.size(size, 8.dp)
            })
                .height(8.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(barColor.copy(alpha = 0.22f))
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                }
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .size(maxWidth * fraction, 8.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(barColor)
                )
            }
        }
    } else {
        SlidingBar(
            modifier = modifier,
            color = barColor,
            width = if (size == androidx.compose.ui.unit.Dp.Unspecified) 160.dp else size,
            height = 8.dp,
            progress = null,
            config = LoaderConfig(label = label)
        )
    }
}

private fun transferDialogTitle(label: String, explicitTitle: String?): String {
    explicitTitle?.let { return it }
    val clean = label.trim().trimEnd('…', '.')
    return when {
        clean.startsWith("Deleting", ignoreCase = true) -> clean
        clean.contains("import", ignoreCase = true) ||
                clean.equals("Reading file", ignoreCase = true) -> "Importing file"

        clean.contains("export", ignoreCase = true) -> "Exporting file"
        clean.isBlank() -> "Please wait"
        else -> clean
    }
}

@Composable
fun TransferProgressDialog(
    label: String,
    processed: Int,
    total: Int,
    inPane: Boolean = false,
    title: String? = null
) {
    val dialogTitle = transferDialogTitle(label, title)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (total > 0) {
                val fraction = (processed.toFloat() / total).coerceIn(0f, 1f)
                AppProgressBar(progress = fraction, label = label)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$processed of $total records")
                    Text(
                        "${(fraction * 100).toInt()}%",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                AppProgressBar(progress = null, label = label)
                Spacer(Modifier.height(12.dp))
                Text(label, textAlign = TextAlign.Center)
            }
        }
    }
    if (inPane) {
        PaneDialog(dialogTitle, onDismiss = {}, content = body)
    } else {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(dialogTitle) },
            text = { body() },
            confirmButton = {},
            dismissButton = {}
        )
    }
}

private data class PendingTableExport(
    val baseName: String,
    val sheetName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val target: ExportTarget,
    val format: TransferFormat
)

@Composable
fun rememberTableExporter(
    context: Context,
    target: ExportTarget = ExportTarget.Exports,
    onDone: () -> Unit = {}
): (baseName: String, sheetName: String, headers: List<String>, rows: List<List<String>>) -> Unit {
    var pending by remember { mutableStateOf<List<PendingTableExport>?>(null) }
    var awaitingFormat by remember { mutableStateOf<PendingTableExport?>(null) }
    var progress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    val currentOnDone by rememberUpdatedState(onDone)

    LaunchedEffect(pending) {
        val jobs = pending ?: return@LaunchedEffect
        var allSucceeded = true
        for (job in jobs) {
            progress = Triple("Preparing ${job.format.label} export", 0, 0)
            runCatching {
                withContext(Dispatchers.IO) {
                    CsvTransferManager.exportTable(
                        context = context,
                        baseName = job.baseName,
                        sheetName = job.sheetName,
                        headers = job.headers,
                        rows = job.rows,
                        format = job.format,
                        target = job.target
                    ) { processed, total, label ->
                        if (processed % 50 == 0 || processed == total) progress =
                            Triple(label, processed, total)
                    }
                }
            }.onSuccess { result ->
                Toast.makeText(context, "Saved to ${result.locationLabel}", Toast.LENGTH_LONG)
                    .show()
            }.onFailure { error ->
                allSucceeded = false
                Toast.makeText(
                    context,
                    "${job.format.label} export failed: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        progress = null
        if (allSucceeded) currentOnDone()
        pending = null
    }

    awaitingFormat?.let { job ->
        ExportFormatDialog(
            title = "Export ${job.sheetName.lowercase(java.util.Locale.ROOT)}",
            onDismiss = { awaitingFormat = null },
            onChoose = { format ->
                awaitingFormat = null
                pending = listOf(job.copy(format = format))
            },
            onChooseFormats = { formats ->
                awaitingFormat = null
                pending = formats.map { format -> job.copy(format = format) }
            }
        )
    }
    progress?.let { (label, processed, total) ->
        TransferProgressDialog(label, processed, total, title = "Exporting file")
    }

    return remember {
        { baseName: String, sheetName: String, headers: List<String>, rows: List<List<String>> ->
            awaitingFormat = PendingTableExport(
                baseName = baseName, sheetName = sheetName, headers = headers, rows = rows,
                target = target, format = TransferFormat.EXCEL
            )
        }
    }
}

@Composable
fun ImportSummaryDialog(
    summary: CsvTransferManager.ImportSummary,
    onDismiss: () -> Unit,
    inPane: Boolean = false
) {
    val sourceText = when {
        summary.typeLabel.contains("Excel", ignoreCase = true) -> "from Excel file"
        summary.typeLabel.contains("CSV", ignoreCase = true) -> "from CSV file"
        else -> "from ${summary.typeLabel}"
    }
    val title = "Import complete — $sourceText"
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Imported: ${summary.importedCount}", fontWeight = FontWeight.SemiBold)
            if (summary.mergedCount > 0) {
                Text("Merged with existing: ${summary.mergedCount}")
            }
            if (summary.skippedCount > 0) {
                Spacer(Modifier.height(8.dp))
                Text("Skipped: ${summary.skippedCount}", fontWeight = FontWeight.SemiBold)
                Text(
                    "Duplicates: ${summary.duplicateCount}",
                    modifier = Modifier.padding(start = 16.dp)
                )
                Text(
                    "Invalid: ${summary.invalidCount}",
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
            if (summary.invalidItems.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Invalid rows", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                summary.invalidItems.forEachIndexed { index, item ->
                    Text("${index + 1}. $item", fontSize = 13.sp)
                }
                val remaining = summary.invalidCount - summary.invalidItems.size
                if (remaining > 0) {
                    Text("…and $remaining more invalid row(s)", fontSize = 13.sp)
                }
            }
        }
    }
    val done: @Composable () -> Unit = {
        Button(onClick = onDismiss) { Text("Done") }
    }
    if (inPane) {
        PaneDialog(title, onDismiss, body, done)
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = { body() },
            confirmButton = { done() }
        )
    }
}

private const val HOLD_TO_DELETE_MS = 4000

@Stable
class DeleteAllDataState {
    var armed by mutableStateOf(false)
    var deleting by mutableStateOf(false)
    var done by mutableStateOf(false)
    var showWarning by mutableStateOf(false)
    var showNoData by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
}

@Composable
fun rememberDeleteAllDataState(): DeleteAllDataState = remember { DeleteAllDataState() }

@Composable
fun DeleteAllDataCard(
    state: DeleteAllDataState,
    onDelete: suspend () -> Unit,
    hasData: suspend () -> Boolean = { true },
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.done) {
        if (state.done) {
            delay(3500)
            state.done = false
            state.armed = false
        }
    }

    ZbCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Warning,
                contentDescription = null,
                tint = AppColors.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Danger zone",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.textPrimary
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Deletes every voucher, item, party, product, ledger entry, bill, expense and income in all financial years. Business profile and settings stay.",
            fontSize = 13.sp,
            color = AppColors.textSecondary
        )
        Spacer(Modifier.height(16.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!state.done) {
                HoldToDeleteButton(
                    armed = state.armed,
                    deleting = state.deleting,
                    onTap = {
                        state.errorMessage = null
                        scope.launch {
                            if (hasData()) state.showWarning = true else state.showNoData = true
                        }
                    },
                    onIdleTimeout = { if (!state.deleting) state.armed = false },
                    onHoldComplete = {
                        scope.launch {
                            state.deleting = true
                            state.errorMessage = null
                            runCatching { onDelete() }
                                .onSuccess {
                                    state.deleting = false
                                    state.armed = false
                                    state.done = true
                                }
                                .onFailure { err ->
                                    state.deleting = false
                                    state.errorMessage = err.message
                                        ?: "Failed to delete business data. Please try again."
                                }
                        }
                    }
                )
            }
            DeletedSuccessBanner(state.done)
        }
        state.errorMessage?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = msg,
                color = AppColors.error,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun DeleteAllDataDialogs(
    state: DeleteAllDataState,
    onBackup: () -> Unit,
    inPane: Boolean = false
) {
    val warningBody: @Composable () -> Unit = {
        Column {
            Text(
                "Back up or export your data first. This permanently deletes every voucher, party, product, " +
                        "ledger entry, bill, expense and income in all financial years. Business profile and app " +
                        "settings stay. This cannot be undone."
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Button(
                    onClick = {
                        state.showWarning = false
                        onBackup()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OverlayTokens.backupButtonBg,
                        contentColor = OverlayTokens.backupButtonContent
                    )
                ) { Text("Backup my data first") }
            }
        }
    }
    val warningConfirm: @Composable () -> Unit = {
        Button(
            onClick = {
                state.showWarning = false
                state.armed = true
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.error,
                contentColor = Color.White
            )
        ) { Text("Continue") }
    }
    val warningDismiss: @Composable () -> Unit = {
        TextButton(onClick = { state.showWarning = false }) {
            Text("Cancel", color = AppColors.textPrimary)
        }
    }

    if (state.showWarning) {
        if (inPane) {
            PaneDialog(
                title = "Delete all app data?",
                onDismiss = { state.showWarning = false },
                content = warningBody,
                confirmButton = warningConfirm,
                dismissButton = warningDismiss
            )
        } else {
            AlertDialog(
                onDismissRequest = { state.showWarning = false },
                icon = {
                    Icon(
                        AppIcons.Warning,
                        contentDescription = null,
                        tint = AppColors.error
                    )
                },
                title = { Text("Delete all app data?") },
                text = { warningBody() },
                confirmButton = { warningConfirm() },
                dismissButton = { warningDismiss() }
            )
        }
    }

    if (state.showNoData) {
        val noDataBody: @Composable () -> Unit = { Text("There is no data to clear.") }
        val okButton: @Composable () -> Unit = {
            Button(onClick = { state.showNoData = false }) { Text("OK") }
        }
        if (inPane) {
            PaneDialog(
                title = "Nothing to delete",
                onDismiss = { state.showNoData = false },
                content = noDataBody,
                confirmButton = okButton
            )
        } else {
            AlertDialog(
                onDismissRequest = { state.showNoData = false },
                title = { Text("Nothing to delete") },
                text = { noDataBody() },
                confirmButton = { okButton() }
            )
        }
    }
}

@Composable
private fun DeletedSuccessBanner(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = spring(dampingRatio = 0.55f)
        ) + fadeIn(),
        exit = fadeOut()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AppColors.successBg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(16.dp))
            AnimatedSuccessCheck(
                visible = visible,
                modifier = Modifier.size(20.dp),
                color = AppColors.success
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "All app data deleted successfully",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.success
            )
        }
    }
}

@Composable
private fun HoldToDeleteButton(
    armed: Boolean,
    deleting: Boolean,
    onTap: () -> Unit,
    onIdleTimeout: () -> Unit,
    onHoldComplete: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val currentOnHoldComplete by rememberUpdatedState(onHoldComplete)
    val currentOnIdleTimeout by rememberUpdatedState(onIdleTimeout)
    val isHolding by remember { derivedStateOf { progress.value > 0f } }
    val tenthsRemaining by remember {
        derivedStateOf {
            (((1f - progress.value) * HOLD_TO_DELETE_MS) / 100f).toInt().coerceAtLeast(0)
        }
    }

    LaunchedEffect(armed, deleting) {
        if (!armed || deleting) progress.snapTo(0f)
    }

    LaunchedEffect(armed, deleting, isHolding) {
        if (armed && !deleting && !isHolding) {
            delay(4000)
            currentOnIdleTimeout()
        }
    }

    val fillErrorColor = AppColors.error
    val isDark = LocalAppTheme.current.isDark
    val armedIdleBg = if (isDark) Ink.armedIdleDark else AppColors.errorBg
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (armed && !deleting) armedIdleBg else AppColors.error)
            .drawBehind {
                val p = progress.value
                if (armed && !deleting && p > 0f) {
                    drawRect(
                        color = fillErrorColor,
                        size = Size(width = size.width * p, height = size.height)
                    )
                }
            }
            .then(
                if (armed && !deleting) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                if (progress.value >= 1f) return@detectTapGestures
                                var fired = false
                                val job = scope.launch {
                                    progress.animateTo(
                                        1f,
                                        animationSpec = tween(
                                            HOLD_TO_DELETE_MS,
                                            easing = LinearEasing
                                        )
                                    )
                                    if (!fired) {
                                        fired = true
                                        currentOnHoldComplete()
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                                if (progress.value >= 1f && !fired) {
                                    fired = true
                                    currentOnHoldComplete()
                                }
                                if (progress.value < 1f) {
                                    scope.launch { progress.snapTo(0f) }
                                }
                            }
                        )
                    }
                } else {
                    Modifier.clickable(enabled = !deleting) { onTap() }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when {
                deleting -> "Deleting…"
                !armed -> "Delete app data"
                isHolding -> "Keep holding… ${tenthsRemaining / 10}.${tenthsRemaining % 10}s"
                else -> "Press and hold for 4 seconds to delete data"
            },
            color = if (armed && !deleting) {
                if (progress.value >= 0.5f || isDark) Color.White else AppColors.error
            } else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun PaneDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: @Composable () -> Unit = {}
) {
    BackHandler { onDismiss() }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight * 0.9f)
                .pointerInput(Unit) { detectTapGestures { } },
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    content()
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    dismissButton()
                    Spacer(Modifier.width(8.dp))
                    confirmButton()
                }
            }
        }
    }
}
