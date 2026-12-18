package com.mavo.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.SearchContext
import com.mavo.app.ui.screens.androidscreens.getVoucherDisplayName
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.AppIcons
import com.mavo.app.ui.theme.BrandColors
import com.mavo.app.ui.theme.DimensionTokens
import com.mavo.app.ui.theme.Lime
import com.mavo.app.ui.theme.Surface
import kotlinx.coroutines.delay

/**
 * Standalone floating search icon button that sits beside the navigation bar.
 */
@Composable
fun FloatingSearchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    // Phone landscape rail: squarish button matching the squircle pill.
    squircle: Boolean = false
) {
    val shape = if (squircle) RoundedCornerShape(20.dp) else CircleShape
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(shape)
            .background(com.mavo.app.ui.theme.Ink.borderDark)
            .border(DimensionTokens.borderThin, com.mavo.app.ui.theme.Ink.slate, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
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

/**
 * Universal Morphing Search Overlay.
 * Animated full-screen edge-to-edge blur backdrop, dedicated outer X close button,
 * bottom-anchored search input field, auto-focus keyboard management,
 * and results area.
 */
@Composable
fun UniversalSearchOverlay(
    active: Boolean,
    onClose: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search vouchers, items, contacts...",
    modifier: Modifier = Modifier,
    resultsContent: @Composable () -> Unit = {},
    // Tablet portrait: bigger close (X) target.
    large: Boolean = false
) {
    AnimatedVisibility(
        visible = active,
        enter = fadeIn(animationSpec = tween(220)) +
            slideInVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                initialOffsetY = { it / 4 }
            ) +
            scaleIn(
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                initialScale = 0.98f
            ),
        exit = fadeOut(animationSpec = tween(180)) +
            slideOutVertically(
                animationSpec = tween(180),
                targetOffsetY = { it / 6 }
            ),
        modifier = modifier
    ) {
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusRequester = remember { FocusRequester() }

        val animatedScale by animateFloatAsState(
            targetValue = if (active) 1f else 0.92f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "search_overlay_scale"
        )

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
                .pointerInput(Unit) {
                    // Absorb clicks so underlying UI is non-interactive
                }
        ) {
            // Full-Screen Edge-to-Edge Dark Frosted Glass Blur Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(64.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A0A0E).copy(alpha = 0.88f),
                                Color(0xFF14141A).copy(alpha = 0.85f),
                                Color(0xFF0A0A0E).copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                    }
            ) {
                // Top Header with Outer Close (X) Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = active,
                        enter = scaleIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeIn(),
                        exit = scaleOut() + fadeOut()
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

                // Results Area (positioned ABOVE bottom search field)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    resultsContent()
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom-Anchored Search Field
                AnimatedVisibility(
                    visible = active,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(180)
                    ) + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(Surface.card)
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

                            Spacer(modifier = Modifier.width(12.dp))

                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = placeholder,
                                        fontSize = 15.sp,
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
                                        fontFamily = com.mavo.app.ui.theme.InterFontFamily,
                                        fontSize = 15.sp,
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

                            // Inner Clear (X) Button inside search field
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
    SettingsSearchItem("Business Profile", "Business Name & Details", "Appears on invoice header & documents", "business_profile"),
    SettingsSearchItem("Business Profile", "GSTIN & Tax Number", "Registered GSTIN and state code", "business_profile"),
    SettingsSearchItem("Business Profile", "Business Address & Phone", "Billing address, phone, email", "business_profile"),
    SettingsSearchItem("Bank & Tax", "Bank Account Details", "Account number, IFSC, bank name", "bank_tax"),
    SettingsSearchItem("Bank & Tax", "Default Tax Rates", "GST rate and tax configuration", "bank_tax"),
    SettingsSearchItem("Financial Year", "Active Financial Year", "Switch or manage financial year (e.g. 2025-26)", "financial_year"),
    SettingsSearchItem("Appearance", "Theme & Dark Mode", "Switch between light, dark, or system theme", "appearance"),
    SettingsSearchItem("Data & Backup", "Export Data (CSV)", "Export vouchers, parties, products, ledger to CSV or Excel", "export_csv"),
    SettingsSearchItem("Data & Backup", "Import Data (CSV)", "Import financial records from a CSV or Excel file", "import_csv"),
    SettingsSearchItem("About", "App Version & Changelog", "View Mavo version and release notes", "changelog")
)

/**
 * Reusable Dashboard Search Results Content component.
 * Displays formatted results for Vouchers, Ledger Entries, and Stock Items.
 */
@Composable
fun DashboardSearchResultsContent(
    query: String,
    vouchers: List<Voucher>,
    ledgerEntries: List<LedgerEntry>,
    products: List<Product>,
    partyNameMap: Map<String, String>,
    modifier: Modifier = Modifier
) {
    UniversalSearchResultsContent(
        searchContext = SearchContext.DASHBOARD,
        query = query,
        vouchers = vouchers,
        parties = emptyList(),
        products = products,
        ledgerEntries = ledgerEntries,
        partyNameMap = partyNameMap,
        settingsItems = defaultSettingsSearchItems,
        onSelectVoucher = {},
        onSelectParty = {},
        onSelectProduct = {},
        onSelectSettings = {},
        modifier = modifier
    )
}

/**
 * Universal Context-Aware Search Results Content component.
 * Handles DASHBOARD (everything), VOUCHERS (vouchers only), PARTIES (parties only), and SETTINGS (settings only).
 */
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
            modifier = modifier.fillMaxWidth().padding(32.dp),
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

    val q = query.lowercase().trim()

    val foundVouchers = remember(vouchers, q, searchContext, partyNameMap) {
        if (searchContext == SearchContext.DASHBOARD || searchContext == SearchContext.VOUCHERS) {
            vouchers.filter {
                it.voucherNo.lowercase().contains(q) ||
                    (partyNameMap[it.partyId]?.lowercase()?.contains(q) == true) ||
                    it.type.lowercase().contains(q) ||
                    Utils.formatDate(it.date).lowercase().contains(q)
            }.take(if (searchContext == SearchContext.VOUCHERS) 10 else 5)
        } else emptyList()
    }

    val foundParties = remember(parties, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD || searchContext == SearchContext.PARTIES) {
            parties.filter {
                it.name.lowercase().contains(q) ||
                    it.phone.contains(q) ||
                    (it.gstin?.lowercase()?.contains(q) == true) ||
                    (it.city?.lowercase()?.contains(q) == true)
            }.take(if (searchContext == SearchContext.PARTIES) 10 else 5)
        } else emptyList()
    }

    val foundProducts = remember(products, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD) {
            products.filter {
                it.id.lowercase().contains(q) ||
                    it.name.lowercase().contains(q) ||
                    (it.hsnCode?.lowercase()?.contains(q) == true)
            }.take(5)
        } else emptyList()
    }

    val foundLedger = remember(ledgerEntries, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD) {
            ledgerEntries.filter {
                it.id.lowercase().contains(q) ||
                    it.accountHead.lowercase().contains(q) ||
                    (it.narration?.lowercase()?.contains(q) == true) ||
                    Utils.formatDate(it.date).lowercase().contains(q)
            }.take(5)
        } else emptyList()
    }

    val foundSettings = remember(settingsItems, q, searchContext) {
        if (searchContext == SearchContext.DASHBOARD || searchContext == SearchContext.SETTINGS) {
            settingsItems.filter {
                it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.description.lowercase().contains(q)
            }.take(if (searchContext == SearchContext.SETTINGS) 10 else 5)
        } else emptyList()
    }

    val isEmpty = foundVouchers.isEmpty() && foundParties.isEmpty() && foundProducts.isEmpty() && foundLedger.isEmpty() && foundSettings.isEmpty()

    if (isEmpty) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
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
            modifier = modifier.fillMaxWidth().heightIn(max = 420.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (foundVouchers.isNotEmpty()) {
                    Text("Vouchers", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textSecondary)
                    foundVouchers.forEach { v ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectVoucher(v.id) }
                                .padding(vertical = 6.dp),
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
                                    text = "${getVoucherDisplayName(v, partyNameMap)} · ${Utils.formatDate(v.date)}",
                                    fontSize = 11.sp,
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
                    if (foundVouchers.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                    Text("Parties & Contacts", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textSecondary)
                    foundParties.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectParty(p.id) }
                                .padding(vertical = 6.dp),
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
                                    fontSize = 11.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                            if (!p.gstin.isNullOrBlank()) {
                                Text(
                                    text = p.gstin,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.textSecondary
                                )
                            }
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }

                if (foundSettings.isNotEmpty()) {
                    if (foundVouchers.isNotEmpty() || foundParties.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                    Text("Settings Options", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textSecondary)
                    foundSettings.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSettings(s.actionKey) }
                                .padding(vertical = 6.dp),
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
                                    fontSize = 11.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                        }
                        HorizontalDivider(color = AppColors.divider)
                    }
                }

                if (foundLedger.isNotEmpty()) {
                    if (foundVouchers.isNotEmpty() || foundParties.isNotEmpty() || foundSettings.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                    Text("Ledger Entries", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textSecondary)
                    foundLedger.forEach { l ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                                    text = l.narration ?: "No Narration",
                                    fontSize = 11.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                            val amt = if (l.debit > 0) "Dr. ${Utils.formatIndianCurrency(l.debit)}" else "Cr. ${Utils.formatIndianCurrency(l.credit)}"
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
                    if (foundVouchers.isNotEmpty() || foundParties.isNotEmpty() || foundSettings.isNotEmpty() || foundLedger.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                    Text("Stock Items", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textSecondary)
                    foundProducts.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProduct(p.id) }
                                .padding(vertical = 6.dp),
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
                                    text = "HSN: ${p.hsnCode ?: "N/A"} · Stock: ${p.openingStock}",
                                    fontSize = 11.sp,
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
