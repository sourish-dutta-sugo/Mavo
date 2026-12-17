package com.mavo.app.ui.screens.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.mavo.app.ui.theme.AppIcons
import com.mavo.app.ui.animation.lazyScrollBlurEffect
import com.mavo.app.ui.animation.scrollBlurEffect
import androidx.compose.material3.*
import androidx.compose.runtime.*
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import com.mavo.app.ui.animation.m3SpringPress
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.mavo.app.R
import com.mavo.app.data.AppPreferences
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.DashboardViewModel
import com.mavo.app.ui.theme.InterFontFamily
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.animation.premiumClickable
import com.mavo.app.ui.components.ChoiceChipRow
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.ScreenBorder
import com.mavo.app.ui.components.SearchField
import com.mavo.app.ui.components.ZbCard
import com.mavo.app.ui.screens.AnalyticsChart
import com.mavo.app.ui.screens.AnalyticsFilter
import com.mavo.app.ui.screens.ChartType
import com.mavo.app.ui.screens.computeAnalyticsPoints
import com.mavo.app.ui.screens.DashboardBalanceSnapshot
import com.mavo.app.ui.screens.KpiDetails
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.Lime
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Full Mobile view for Dashboard screen.
 * Optimized specifically for phone viewport: single-column layouts, 16dp horizontal padding.
 */
@Composable
fun MobileDashboardScreen(
    viewModel: AppViewModel,
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    onQuickAction: (String) -> Unit,
    onVoucherClick: (String) -> Unit = {}
) {
    val vouchersReadState by viewModel.vouchersUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val productsReadState by viewModel.productsUiState.collectAsState()
    val profileReadState by viewModel.profileUiState.collectAsState()
    val vouchers = when (val state = vouchersReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue.orEmpty()
        UiLoadState.Loading -> emptyList()
    }
    val ledgerEntries = when (val state = ledgerEntriesReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue.orEmpty()
        UiLoadState.Loading -> emptyList()
    }
    val products = when (val state = productsReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue.orEmpty()
        UiLoadState.Loading -> emptyList()
    }
    val profile = when (val state = profileReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue
        UiLoadState.Loading -> null
    }
    val parties by viewModel.parties.collectAsState(initial = emptyList())
    val partyNameMap = remember(parties) { parties.associate { it.id to it.name } }
    val readStates = listOf(
        vouchersReadState,
        ledgerEntriesReadState,
        productsReadState,
        profileReadState
    )
    val isInitialLoading = readStates.any { it == UiLoadState.Loading }
    val hasUncachedError = readStates.any {
        it is UiLoadState.Error && !it.hasCachedValue
    }
    val hasCachedError = readStates.any {
        it is UiLoadState.Error && it.hasCachedValue
    }
    val isVoucherDataUnavailable = when (val state = vouchersReadState) {
        UiLoadState.Loading -> true
        is UiLoadState.Error -> !state.hasCachedValue
        else -> false
    }
    val headerState by dashboardViewModel.headerState.collectAsState()

    var currentDateText by remember {
        mutableStateOf(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            currentDateText = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())
            delay(60_000L)
        }
    }

    var selectedAnalyticsCard by remember { mutableStateOf<KpiDetails?>(null) }
    var analyticsFilterByCard by remember { mutableStateOf(mapOf<String, AnalyticsFilter>()) }
    var analyticsChartTypeByCard by remember { mutableStateOf(mapOf<String, ChartType>()) }

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val todayStart = calendar.timeInMillis

    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val firstDayOfMonth = calendar.timeInMillis

    val voucherSummary by remember(vouchers, todayStart, firstDayOfMonth) {
        derivedStateOf {
            var thisMonthSales = 0.0
            var thisMonthPurchases = 0.0
            var monthlyTaxableSales = 0.0
            var monthlyTaxablePurchases = 0.0
            var gstValue = 0.0

            vouchers.forEach { voucher ->
                gstValue += voucher.cgst + voucher.sgst + voucher.igst
                when (voucher.type) {
                    "SALE" -> {
                        if (voucher.date >= firstDayOfMonth) {
                            thisMonthSales += voucher.netAmount
                            monthlyTaxableSales += voucher.taxableAmount
                        }
                    }
                    "PURCHASE" -> {
                        if (voucher.date >= firstDayOfMonth) {
                            thisMonthPurchases += voucher.netAmount
                            monthlyTaxablePurchases += voucher.taxableAmount
                        }
                    }
                }
            }
            MobileDashboardVoucherSummary(
                thisMonthSales = thisMonthSales,
                thisMonthPurchases = thisMonthPurchases,
                netProfit = monthlyTaxableSales - monthlyTaxablePurchases,
                gstValue = gstValue
            )
        }
    }

    val balanceSnapshot by remember(ledgerEntries, parties) {
        derivedStateOf {
            var cash = 0.0
            var bank = 0.0
            // Same basis as Parties/Reports: FY opening balance + party ledger
            // entries (matched by partyId, legacy "Party: <name>" heads included).
            val partyBalances = mutableMapOf<String, Double>()
            parties.forEach { party ->
                val opening = if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
                partyBalances["Party: ${party.name}"] = opening
            }
            val nameById = parties.associate { it.id to it.name }
            ledgerEntries.forEach { entry ->
                val change = entry.debit - entry.credit
                val partyHead = entry.partyId?.let { nameById[it] }?.let { "Party: $it" } ?: entry.accountHead
                when {
                    entry.accountHead == "Cash" -> cash += change
                    entry.accountHead == "Bank" -> bank += change
                    partyHead.startsWith("Party:") -> {
                        partyBalances[partyHead] = (partyBalances[partyHead] ?: 0.0) + change
                    }
                }
            }
            var rec = 0.0
            var pay = 0.0
            partyBalances.values.forEach { netBalance ->
                if (netBalance > 0) rec += netBalance
                else if (netBalance < 0) pay += abs(netBalance)
            }
            DashboardBalanceSnapshot(cash, bank, rec, pay)
        }
    }

    val lowStockProducts = remember(products) {
        products.filter { it.currentStock <= it.lowStockThreshold }
    }
    var showNotifications by remember { mutableStateOf(false) }



    val recentTransactions by remember(vouchers) {
        derivedStateOf { vouchers.sortedByDescending { it.date }.take(25) }
    }

    val showGstCard by remember(profile) { derivedStateOf { profile?.gstin?.isNotBlank() == true } }
    val inventoryValue by remember(products) {
        derivedStateOf { products.sumOf { it.currentStock * it.purchaseRate } }
    }

    BackHandler(enabled = selectedAnalyticsCard != null) { selectedAnalyticsCard = null }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .scrollBlurEffect(scrollState)
        ) {
            // Header for Phone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_mavo_logo),
                        contentDescription = "Mavo Logo",
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "FY ${headerState.fyLabel}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = currentDateText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Surface.sectionHeaderBg)
                                .border(1.dp, Surface.borderLight, CircleShape)
                                .clickable { showNotifications = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Notification,
                                contentDescription = "Notifications",
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            if (lowStockProducts.isNotEmpty() || balanceSnapshot.outstandingReceivable > 0.0 || balanceSnapshot.outstandingPayable > 0.0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 12.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.error)
                                )
                            }
                        }
                        // Origin-anchored popup: grows out of the bell itself.
                        DropdownMenu(
                            expanded = showNotifications,
                            onDismissRequest = { showNotifications = false },
                            modifier = Modifier.background(AppColors.cardBg, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Notifications", fontWeight = FontWeight.Bold, color = AppColors.textPrimary) },
                                onClick = {}
                            )
                            if (lowStockProducts.isEmpty() && balanceSnapshot.outstandingReceivable <= 0.0 && balanceSnapshot.outstandingPayable <= 0.0) {
                                DropdownMenuItem(
                                    text = { Text("All caught up. No stock alerts or outstanding dues.", color = AppColors.textSecondary) },
                                    onClick = { showNotifications = false }
                                )
                            }
                            lowStockProducts.forEach { product ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = if (product.currentStock <= 0.0) "Out of stock: ${product.name}" else "Low stock: ${product.name}",
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppColors.textPrimary
                                            )
                                            Text("Stock ${product.currentStock} ${product.unit} Ã‚Â· reorder at ${product.lowStockThreshold}", fontSize = 12.sp, color = AppColors.textSecondary)
                                        }
                                    },
                                    onClick = {
                                        showNotifications = false
                                        onQuickAction("LOW_STOCK")
                                    }
                                )
                            }
                            if (balanceSnapshot.outstandingReceivable > 0.0) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("Receivables outstanding", fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
                                            Text("${Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable)} to collect", fontSize = 12.sp, color = AppColors.textSecondary)
                                        }
                                    },
                                    onClick = {
                                        showNotifications = false
                                        onQuickAction("PARTIES")
                                    }
                                )
                            }
                            if (balanceSnapshot.outstandingPayable > 0.0) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("Payables outstanding", fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
                                            Text("${Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable)} to pay", fontSize = 12.sp, color = AppColors.textSecondary)
                                        }
                                    },
                                    onClick = {
                                        showNotifications = false
                                        onQuickAction("PARTIES")
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = headerState.businessName.ifBlank { "Mavo" },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            }

            // Main Content Body (Stacked vertically for Mobile)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (hasCachedError || hasUncachedError) {
                    MobileDashboardReadStateCard(
                        isLoading = false,
                        hasCachedValue = hasCachedError,
                        onRetry = viewModel::retryFailedReads
                    )
                }

                val cardList = buildList {
                    add(KpiDetails("Sales", Utils.formatIndianCurrency(voucherSummary.thisMonthSales), AppColors.kpiPositive))
                    add(KpiDetails("Purchase", Utils.formatIndianCurrency(voucherSummary.thisMonthPurchases), AppColors.kpiNegative))
                    add(KpiDetails("Profit", Utils.formatIndianCurrency(voucherSummary.netProfit), if (voucherSummary.netProfit >= 0) AppColors.kpiPositive else AppColors.kpiNegative))
                    add(KpiDetails("Receivables", Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable), AppColors.kpiWarning))
                    add(KpiDetails("Payables", Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable), AppColors.kpiNegative))
                    add(KpiDetails("Cash Account", Utils.formatIndianCurrency(balanceSnapshot.cashBalance), AppColors.kpiCash))
                    add(KpiDetails("Bank & UPI", Utils.formatIndianCurrency(balanceSnapshot.bankBalance), AppColors.kpiBank))
                    add(KpiDetails("Inventory", Utils.formatIndianCurrency(inventoryValue), AppColors.primaryText))
                    if (showGstCard) {
                        add(KpiDetails("GST", Utils.formatIndianCurrency(voucherSummary.gstValue), AppColors.kpiPositive))
                    }
                }

                if (isInitialLoading || hasUncachedError) {
                    MobileDashboardReadStateCard(
                        isLoading = isInitialLoading,
                        hasCachedValue = false,
                        onRetry = viewModel::retryFailedReads
                    )
                } else {
                    DashboardKpiHorizontalGrid(
                        cards = cardList,
                        onCardClick = { selectedAnalyticsCard = it }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Quick Access Panel
                DashboardQuickActionsRow(
                    onQuickAction = onQuickAction
                )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Recent Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "View all",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.textSecondary,
                            modifier = Modifier.clickable { onQuickAction("VOUCHERS") }
                        )
                    }

                    if (isVoucherDataUnavailable) {
                        MobileDashboardReadStateCard(
                            isLoading = vouchersReadState == UiLoadState.Loading,
                            hasCachedValue = false,
                            onRetry = viewModel::retryFailedReads
                        )
                    } else if (recentTransactions.isEmpty()) {
                        ZbCard {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No recent items yet.",
                                    fontSize = 14.sp,
                                    color = AppColors.textTertiary
                                )
                            }
                        }
                    } else {
                        val recentScrollState = rememberScrollState()
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            elevation = CardDefaults.cardElevation(0.dp),
                            shape = ShapeTokens.card,
                            border = BorderStroke(1.dp, Surface.cardBorder)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 380.dp)
                                        .verticalScroll(recentScrollState)
                                        .scrollBlurEffect(recentScrollState)
                                ) {
                                    recentTransactions.forEachIndexed { index, voucher ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = AppColors.divider,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .premiumClickable { onVoucherClick(voucher.id) }
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = getVoucherDisplayName(voucher, partyNameMap),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppColors.textPrimary
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${mobileDashboardTypeLabel(voucher.type)} - ${voucher.voucherNo.ifBlank { "\u2014" }}",
                                                    fontSize = 12.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "${mobileDashboardAmountSign(voucher.type)}${Utils.formatIndianCurrency(voucher.netAmount)}",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.textPrimary
                                            )
                                        }
                                    }
                                }

                                val maxValue = recentScrollState.maxValue.toFloat()
                                val value = recentScrollState.value.toFloat()
                                if (maxValue > 0f) {
                                    val scrollFraction = (value / maxValue).coerceIn(0f, 1f)
                                    val viewportHeight = recentScrollState.viewportSize.toFloat()
                                    val contentHeight = viewportHeight + maxValue
                                    val thumbHeightFraction = (viewportHeight / contentHeight).coerceIn(0.15f, 0.8f)

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 6.dp, top = 12.dp, bottom = 12.dp)
                                            .fillMaxHeight()
                                            .width(3.dp)
                                            .clip(CircleShape)
                                            .background(AppColors.border.copy(alpha = 0.18f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(thumbHeightFraction)
                                                .align(
                                                    BiasAlignment(
                                                        horizontalBias = 0f,
                                                        verticalBias = (scrollFraction * 2f - 1f).coerceIn(-1f, 1f)
                                                    )
                                                )
                                                .clip(CircleShape)
                                                .background(AppColors.textTertiary.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Analytics Popup
            if (selectedAnalyticsCard != null) {
                MobileKpiAnalyticsPopup(
                    card = selectedAnalyticsCard!!,
                    vouchers = vouchers,
                    products = products,
                    ledgerEntries = ledgerEntries,
                    analyticsFilter = analyticsFilterByCard[selectedAnalyticsCard?.title] ?: AnalyticsFilter.THIS_MONTH,
                    chartType = analyticsChartTypeByCard[selectedAnalyticsCard?.title] ?: ChartType.LINE,
                    onFilterChange = { analyticsFilterByCard = analyticsFilterByCard + (selectedAnalyticsCard?.title.orEmpty() to it) },
                    onChartTypeChange = { analyticsChartTypeByCard = analyticsChartTypeByCard + (selectedAnalyticsCard?.title.orEmpty() to it) },
                    onDismiss = { selectedAnalyticsCard = null }
                )
            }

        }
    }

@Immutable
private data class MobileDashboardVoucherSummary(
    val thisMonthSales: Double = 0.0,
    val thisMonthPurchases: Double = 0.0,
    val netProfit: Double = 0.0,
    val gstValue: Double = 0.0
)

@Immutable
private data class MobileDashboardSearchResults(
    val vouchers: List<Voucher> = emptyList(),
    val ledgerEntries: List<LedgerEntry> = emptyList(),
    val products: List<Product> = emptyList()
)

@Composable
private fun MobileDashboardReadStateCard(
    isLoading: Boolean,
    hasCachedValue: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isLoading -> MaterialTheme.colorScheme.surfaceContainerLow
                hasCachedValue -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.errorContainer
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                modifier = Modifier.weight(1f),
                text = when {
                    isLoading -> "Loading your booksÃ¢â‚¬Â¦"
                    hasCachedValue -> "Showing saved data. Some records could not refresh."
                    else -> "Some records are unavailable. Retry to load them."
                },
                color = if (isLoading || hasCachedValue) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (!isLoading) {
                TextButton(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}

private fun mobileDashboardTypeLabel(type: String): String = when (type) {
    "SALE" -> "Sale"
    "PURCHASE" -> "Purchase"
    "RECEIPT" -> "Receipt"
    "PAYMENT" -> "Payment"
    "JOURNAL" -> "Journal"
    "INCOME" -> "Income"
    "EXPENSE" -> "Expense"
    else -> type.lowercase().replaceFirstChar { it.uppercase() }
}

private fun mobileDashboardAmountSign(type: String): String = when (type) {
    "SALE", "RECEIPT", "INCOME" -> "+ "
    "PURCHASE", "PAYMENT", "EXPENSE" -> "\u2212 "
    else -> ""
}

@Composable
private fun DashboardQuickActionsRow(
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        DashboardQuickActionItem(
            label = "Products",
            icon = AppIcons.Items,
            onClick = { onQuickAction("PRODUCTS") },
            modifier = Modifier.weight(1f)
        )
        DashboardQuickActionItem(
            label = "Chart of Accounts",
            icon = AppIcons.BookOpen,
            maxLines = 2,
            onClick = { onQuickAction("LEDGER_BOOKS") },
            modifier = Modifier.weight(1f)
        )
        DashboardQuickActionItem(
            label = "Reports",
            icon = AppIcons.ClipboardText,
            onClick = { onQuickAction("REPORTS") },
            modifier = Modifier.weight(1f)
        )
        DashboardQuickActionItem(
            label = "Create",
            icon = AppIcons.Add,
            hero = true,
            onClick = { onQuickAction("NEW_VOUCHER") },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DashboardQuickActionItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    hero: Boolean = false
) {
    // Hero (Create) tile guides the eye: its + rotates toward × and the tile
    // springs down before the create menu opens, instead of jumping straight
    // to the next screen.
    val heroInteractionSource = remember { MutableInteractionSource() }
    val heroScope = rememberCoroutineScope()
    val heroPressed by heroInteractionSource.collectIsPressedAsState()
    val heroRotation by animateFloatAsState(
        targetValue = if (hero && heroPressed) 45f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "heroPlusRotation"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(
                if (hero) {
                    Modifier
                        .m3SpringPress(interactionSource = heroInteractionSource)
                        .clickable(interactionSource = heroInteractionSource, indication = ripple()) {
                            heroScope.launch {
                                delay(130)
                                onClick()
                            }
                        }
                } else {
                    Modifier.premiumClickable(onClick = onClick)
                }
            )
            .padding(vertical = 4.dp)
    ) {
        // One focal point rule: only the hero Create tile is Lime-400;
        // shortcut tiles are flat Elev-1 cards with Jet icons.
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(ShapeTokens.card)
                .background(if (hero) Lime.lime400 else Surface.card)
                .then(
                    if (hero) Modifier
                    else Modifier.border(1.dp, Surface.cardBorder, ShapeTokens.card)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (hero) Color(0xFF121212) else AppColors.textPrimary,
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = heroRotation }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DashboardKpiHorizontalGrid(
    cards: List<KpiDetails>,
    onCardClick: (KpiDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .lazyScrollBlurEffect(listState),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        items(cards) { card ->
            CompactKpiCard(
                details = card,
                onClick = { onCardClick(card) }
            )
        }
    }
}

@Composable
private fun CompactKpiCard(
    modifier: Modifier = Modifier,
    details: KpiDetails,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .width(165.dp)
            .height(88.dp)
            .premiumClickable(onClick = onClick),
        shape = ShapeTokens.card,
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, Surface.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = details.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = AppColors.divider)
            }
            com.mavo.app.ui.screens.KpiAmountText(
                amount = details.amount,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun MobileKpiAnalyticsPopup(
    card: KpiDetails,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    analyticsFilter: AnalyticsFilter,
    chartType: ChartType,
    onFilterChange: (AnalyticsFilter) -> Unit,
    onChartTypeChange: (ChartType) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val analyticsPoints = remember(card.title, analyticsFilter, vouchers, products, ledgerEntries) {
        computeAnalyticsPoints(card.title, analyticsFilter, vouchers, products, ledgerEntries)
    }
    val analyticsSeries = analyticsPoints.map { it.value }

    // Headline = total over the selected period's buckets (matches the KPI
    // card amount on the default This Month filter).
    val currentValue = analyticsSeries.sum()
    val highestValue = analyticsSeries.maxOrNull() ?: 0.0
    val lowestValue = analyticsSeries.minOrNull() ?: 0.0
    val averageValue = if (analyticsSeries.isNotEmpty()) analyticsSeries.average() else 0.0

    val periods = listOf(
        AnalyticsFilter.TODAY to "Today",
        AnalyticsFilter.THIS_WEEK to "Week",
        AnalyticsFilter.THIS_MONTH to "Month",
        AnalyticsFilter.THIS_QUARTER to "Quarter",
        AnalyticsFilter.THIS_YEAR to "Year"
    )

    var showFilterDialog by remember { mutableStateOf(false) }
    var tempFilter by remember { mutableStateOf(analyticsFilter) }
    var showChartDialog by remember { mutableStateOf(false) }
    var tempChartType by remember { mutableStateOf(chartType) }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Select Period Filter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    periods.forEach { (filter, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tempFilter = filter }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = tempFilter == filter,
                                onClick = { tempFilter = filter }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onFilterChange(tempFilter)
                    showFilterDialog = false
                }) { Text("Save", color = AppColors.primaryText) }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Cancel", color = AppColors.textSecondary) }
            }
        )
    }

    if (showChartDialog) {
        AlertDialog(
            onDismissRequest = { showChartDialog = false },
            title = { Text("Select Chart Type") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartType.entries.forEach { type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tempChartType = type }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = tempChartType == type,
                                onClick = { tempChartType = type }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(type.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChartTypeChange(tempChartType)
                    showChartDialog = false
                }) { Text("Save", color = AppColors.primaryText) }
            },
            dismissButton = {
                TextButton(onClick = { showChartDialog = false }) { Text("Cancel", color = AppColors.textSecondary) }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        containerColor = AppColors.screenBg,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = modifier.fillMaxWidth(0.92f),
        text = {
            val popupScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(popupScrollState)
                    .scrollBlurEffect(popupScrollState)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        card.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    CircleIconButton(
                        icon = AppIcons.Close,
                        contentDescription = "Close",
                        onClick = onDismiss
                    )
                }

                Text(
                    Utils.formatIndianCurrency(currentValue),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { tempFilter = analyticsFilter; showFilterDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Surface.sectionHeaderBg, contentColor = AppColors.textPrimary),
                        shape = ShapeTokens.pillShape,
                        border = BorderStroke(1.dp, Surface.cardBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Filter: ${analyticsFilter.label}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { tempChartType = chartType; showChartDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Surface.sectionHeaderBg, contentColor = AppColors.textPrimary),
                        shape = ShapeTokens.pillShape,
                        border = BorderStroke(1.dp, Surface.cardBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Chart: ${chartType.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Tight 6dp card padding: with the chart's dynamic phone left
                // pad, the ₹ axis text sits ~8dp from the card border.
                ZbCard(contentPadding = 6) {
                    // Landscape phone windows are short: a shorter chart keeps
                    // the plot visible without scrolling the dialog first.
                    val chartHeight = if (LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp) 150.dp else 220.dp
                    AnalyticsChart(
                        points = analyticsPoints,
                        chartType = chartType,
                        highlight = card.highlight,
                        modifier = Modifier.fillMaxWidth().height(chartHeight)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                        MobileAnalyticsStat("Highest", Utils.formatIndianCurrency(highestValue))
                    }
                    ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                        MobileAnalyticsStat("Lowest", Utils.formatIndianCurrency(lowestValue))
                    }
                    ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                        MobileAnalyticsStat("Average", Utils.formatIndianCurrency(averageValue))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.End
                ) {
                }
            }
        }
    )
}


@Composable
private fun MobileAnalyticsStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, fontSize = 12.sp, color = AppColors.textSecondary)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
    }
}

fun getVoucherDisplayName(voucher: Voucher, partyNameMap: Map<String, String>): String {
    val partyName = voucher.partyId?.let { partyNameMap[it] }?.ifBlank { null }
    if (partyName != null) return partyName
    if (voucher.narration.isNotBlank()) return voucher.narration.trim()
    return when (voucher.type.uppercase(java.util.Locale.getDefault())) {
        "SALE" -> "Cash Sale"
        "PURCHASE" -> "Cash Purchase"
        "PAYMENT" -> "Cash Payment"
        "RECEIPT" -> "Cash Receipt"
        "JOURNAL" -> "Journal Entry"
        else -> "Cash Transaction"
    }
}
