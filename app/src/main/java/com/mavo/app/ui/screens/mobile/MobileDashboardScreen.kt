package com.mavo.app.ui.screens.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.animation.premiumClickable
import com.mavo.app.ui.components.ChoiceChipRow
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.ScreenBorder
import com.mavo.app.ui.components.SearchField
import com.mavo.app.ui.components.ZbCard
import com.mavo.app.ui.screens.AnalyticsFilter
import com.mavo.app.ui.screens.ChartType
import com.mavo.app.ui.screens.DashboardBalanceSnapshot
import com.mavo.app.ui.screens.KpiDetails
import com.mavo.app.ui.theme.AppColors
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
    onQuickAction: (String) -> Unit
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

    var searchQuery by remember { mutableStateOf("") }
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

    val balanceSnapshot by remember(ledgerEntries) {
        derivedStateOf {
            var cash = 0.0
            var bank = 0.0
            val partyBalances = mutableMapOf<String, Double>()
            ledgerEntries.forEach { entry ->
                val change = entry.debit - entry.credit
                when {
                    entry.accountHead == "Cash" -> cash += change
                    entry.accountHead == "Bank" -> bank += change
                    entry.accountHead.startsWith("Party:") -> {
                        partyBalances[entry.accountHead] = (partyBalances[entry.accountHead] ?: 0.0) + change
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



    val recentTransactions by remember(vouchers) {
        derivedStateOf { vouchers.sortedByDescending { it.date }.take(25) }
    }

    val searchResults by remember(searchQuery, vouchers, ledgerEntries, products) {
        derivedStateOf {
            if (searchQuery.isBlank()) MobileDashboardSearchResults()
            else {
                val q = searchQuery.lowercase()
                MobileDashboardSearchResults(
                    vouchers = vouchers.filter {
                        it.voucherNo.lowercase().contains(q) ||
                            (it.partyId?.lowercase()?.contains(q) == true) ||
                            it.type.lowercase().contains(q) ||
                            Utils.formatDate(it.date).lowercase().contains(q)
                    }.take(5),
                    ledgerEntries = ledgerEntries.filter {
                        it.id.lowercase().contains(q) ||
                            it.accountHead.lowercase().contains(q) ||
                            (it.narration?.lowercase()?.contains(q) == true) ||
                            Utils.formatDate(it.date).lowercase().contains(q)
                    }.take(5),
                    products = products.filter {
                        it.id.lowercase().contains(q) ||
                            it.name.lowercase().contains(q) ||
                            (it.hsnCode?.lowercase()?.contains(q) == true)
                    }.take(5)
                )
            }
        }
    }

    val showGstCard by remember(profile) { derivedStateOf { profile?.gstin?.isNotBlank() == true } }
    val inventoryValue by remember(products) {
        derivedStateOf { products.sumOf { it.currentStock * it.saleRate } }
    }

    BackHandler(enabled = searchQuery.isNotBlank()) { searchQuery = "" }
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AppColors.primary)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Notification,
                            contentDescription = "Notifications",
                            tint = AppColors.textOnPrimary,
                            modifier = Modifier.size(20.dp)
                        )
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
                SearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search vouchers, items, contacts",
                    shape = RoundedCornerShape(28.dp)
                )

                if (hasCachedError || hasUncachedError) {
                    MobileDashboardReadStateCard(
                        isLoading = false,
                        hasCachedValue = hasCachedError,
                        onRetry = viewModel::retryFailedReads
                    )
                }

                val cardList = buildList {
                    add(KpiDetails("Sales", Utils.formatIndianCurrency(voucherSummary.thisMonthSales), AppColors.success))
                    add(KpiDetails("Purchase", Utils.formatIndianCurrency(voucherSummary.thisMonthPurchases), AppColors.error))
                    add(KpiDetails("Profit", Utils.formatIndianCurrency(voucherSummary.netProfit), if (voucherSummary.netProfit >= 0) AppColors.success else AppColors.error))
                    add(KpiDetails("Receivables", Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable), AppColors.warning))
                    add(KpiDetails("Payables", Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable), AppColors.error))
                    add(KpiDetails("Cash Account", Utils.formatIndianCurrency(balanceSnapshot.cashBalance), Color(0xFF1A5C4B)))
                    add(KpiDetails("Bank & UPI", Utils.formatIndianCurrency(balanceSnapshot.bankBalance), Color(0xFF22755F)))
                    add(KpiDetails("Inventory", Utils.formatIndianCurrency(inventoryValue), AppColors.gold))
                    if (showGstCard) {
                        add(KpiDetails("GST", Utils.formatIndianCurrency(voucherSummary.gstValue), AppColors.success))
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

                // Search Results
                if (searchQuery.isNotBlank()) {
                    val foundVouchers = searchResults.vouchers
                    val foundLedger = searchResults.ledgerEntries
                    val foundProducts = searchResults.products

                    if (foundVouchers.isEmpty() && foundLedger.isEmpty() && foundProducts.isEmpty()) {
                        Text("No results found.", fontSize = 12.sp, color = AppColors.textTertiary, modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (foundVouchers.isNotEmpty()) {
                                    Text("Vouchers", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppColors.primary)
                                    foundVouchers.forEach { v ->
                                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${v.voucherNo} . ${v.type}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
                                                Text("${getVoucherDisplayName(v, partyNameMap)} · ${Utils.formatDate(v.date)}", fontSize = 10.sp, color = AppColors.textTertiary)
                                            }
                                            Text(Utils.formatIndianCurrency(v.netAmount), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                        }
                                        HorizontalDivider(color = AppColors.divider)
                                    }
                                }
                                if (foundLedger.isNotEmpty()) {
                                    if (foundVouchers.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                                    Text("Ledger Entries", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppColors.primary)
                                    foundLedger.forEach { l ->
                                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(l.accountHead, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
                                                Text(l.narration ?: "No Narration", fontSize = 10.sp, color = AppColors.textTertiary)
                                            }
                                            val amt = if (l.debit > 0) "Dr. ${Utils.formatIndianCurrency(l.debit)}" else "Cr. ${Utils.formatIndianCurrency(l.credit)}"
                                            Text(amt, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (l.debit > 0) AppColors.debit else AppColors.credit)
                                        }
                                        HorizontalDivider(color = AppColors.divider)
                                    }
                                }
                                if (foundProducts.isNotEmpty()) {
                                    if (foundVouchers.isNotEmpty() || foundLedger.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                                    Text("Stock Items", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppColors.primary)
                                    foundProducts.forEach { p ->
                                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
                                                Text("HSN: ${p.hsnCode ?: "N/A"} . Stock: ${p.openingStock}", fontSize = 10.sp, color = AppColors.textTertiary)
                                            }
                                            Text(Utils.formatIndianCurrency(p.saleRate), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                        }
                                        HorizontalDivider(color = AppColors.divider)
                                    }
                                }
                            }
                        }
                    }
                }

                if (searchQuery.isBlank()) {
                    // Quick Access Panel
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.primary),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MobileHomeQuickAction("Products", AppIcons.Items, contentColor = AppColors.textOnPrimary) { onQuickAction("PRODUCTS") }
                            MobileHomeQuickAction("Chart of Accounts", AppIcons.BookOpen, contentColor = AppColors.textOnPrimary) { onQuickAction("LEDGER_BOOKS") }
                            MobileHomeQuickAction("Reports", AppIcons.ClipboardText, contentColor = AppColors.textOnPrimary) { onQuickAction("REPORTS") }
                        }
                    }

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
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, AppColors.border)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight()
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
                                                    text = "${mobileDashboardTypeLabel(voucher.type)} · ${voucher.voucherNo.ifBlank { "\u2014" }}",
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
                                            .padding(end = 6.dp, top = 24.dp, bottom = 24.dp)
                                            .fillMaxHeight()
                                            .width(4.dp)
                                            .clip(CircleShape)
                                            .background(AppColors.border.copy(alpha = 0.3f))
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
                                                .background(AppColors.primary)
                                        )
                                    }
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
                    isLoading -> "Loading your books…"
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
private fun RowScope.MobileHomeQuickAction(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    contentColor: Color = AppColors.textPrimary,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .weight(1f)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
            .height(82.dp)
            .premiumClickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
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
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                ) {
                    val strokeWidth = 1.dp.toPx()
                    val dashLength = 4.dp.toPx()
                    val gapLength = 3.dp.toPx()
                    val pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(dashLength, gapLength), 0f)
                    drawLine(
                        color = AppColors.border,
                        start = Offset(0f, size.height / 2),
                        end = Offset(size.width, size.height / 2),
                        strokeWidth = strokeWidth,
                        pathEffect = pathEffect
                    )
                }
            }
            Text(
                text = details.amount,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
    val analyticsSeries = remember(card.title, analyticsFilter, vouchers, products, ledgerEntries) {
        computeMobileAnalyticsSeries(card.title, analyticsFilter, vouchers, products, ledgerEntries)
    }

    val currentValue = analyticsSeries.lastOrNull() ?: 0.0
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
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showChartDialog) {
        AlertDialog(
            onDismissRequest = { showChartDialog = false },
            title = { Text("Select Chart Type (Sort)") },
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
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showChartDialog = false }) { Text("Cancel") }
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
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.cardBg),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Filter: ${analyticsFilter.label}", color = AppColors.textPrimary, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { tempChartType = chartType; showChartDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.cardBg),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Sort: ${chartType.name}", color = AppColors.textPrimary, fontSize = 12.sp)
                    }
                }

                ZbCard(contentPadding = 12) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (analyticsSeries.isNotEmpty() && chartType != ChartType.PIE) {
                                    val maxValue = (analyticsSeries.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                                    val padding = 16f
                                    val chartWidth = size.width - padding * 2
                                    val chartHeight = size.height - padding * 2

                                    for (i in 0..4) {
                                        val y = padding + i * (chartHeight / 4f)
                                        drawLine(AppColors.divider, Offset(padding, y), Offset(size.width - padding, y), 1f)
                                    }

                                    when (chartType) {
                                        ChartType.LINE -> {
                                            val points = analyticsSeries.mapIndexed { index, value ->
                                                val x = padding + index * (chartWidth / (analyticsSeries.size - 1).coerceAtLeast(1).toFloat())
                                                val y = padding + chartHeight - (value / maxValue * chartHeight).toFloat()
                                                Offset(x, y)
                                            }
                                            if (points.size >= 2) {
                                                val path = androidx.compose.ui.graphics.Path().apply {
                                                    moveTo(points.first().x, size.height - padding)
                                                    points.forEach { lineTo(it.x, it.y) }
                                                    lineTo(points.last().x, size.height - padding)
                                                    close()
                                                }
                                                drawPath(
                                                    path,
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(card.highlight.copy(alpha = 0.2f), Color.Transparent)
                                                    )
                                                )
                                            }
                                            points.windowed(2).forEach { (start, end) ->
                                                drawLine(card.highlight, start, end, 3f)
                                            }
                                            points.forEach { point ->
                                                drawCircle(card.highlight, 5f, point)
                                                drawCircle(AppColors.cardBg, 3f, point)
                                            }
                                        }
                                        ChartType.BAR -> {
                                            val barWidth = chartWidth / analyticsSeries.size * 0.6f
                                            val gap = chartWidth / analyticsSeries.size * 0.4f
                                            analyticsSeries.forEachIndexed { index, value ->
                                                val barHeight = (value / maxValue * chartHeight).toFloat()
                                                val x = padding + index * (chartWidth / analyticsSeries.size) + gap / 2
                                                val y = padding + chartHeight - barHeight
                                                drawRoundRect(
                                                    color = card.highlight,
                                                    topLeft = Offset(x, y),
                                                    size = Size(barWidth, barHeight.coerceAtLeast(2f)),
                                                    cornerRadius = CornerRadius(6f, 6f)
                                                )
                                            }
                                        }
                                        ChartType.PIE -> {
                                            val total = analyticsSeries.sum().coerceAtLeast(1.0)
                                            val centerX = size.width / 2f
                                            val centerY = size.height / 2f
                                            val radius = minOf(centerX, centerY) - 20f
                                            var startAngle = -90f
                                            val colors = listOf(
                                                card.highlight,
                                                AppColors.success,
                                                AppColors.warning,
                                                AppColors.error,
                                                AppColors.gold,
                                                Color(0xFF1A5C4B)
                                            )
                                            analyticsSeries.forEachIndexed { index, value ->
                                                val sweep = (value / total * 360f).toFloat()
                                                drawArc(
                                                    color = colors[index % colors.size],
                                                    startAngle = startAngle,
                                                    sweepAngle = sweep,
                                                    useCenter = true,
                                                    topLeft = Offset(centerX - radius, centerY - radius),
                                                    size = Size(radius * 2, radius * 2)
                                                )
                                                startAngle += sweep
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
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

private fun computeMobileAnalyticsSeries(
    title: String,
    filter: AnalyticsFilter,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>
): List<Double> {
    val now = System.currentTimeMillis()
    val dayMs = 24 * 3600 * 1000L
    val (bucketCount, getBucketStart, getBucketEnd) = when (filter) {
        AnalyticsFilter.TODAY -> Triple(6,
            { i: Int -> now - (5 - i) * dayMs },
            { i: Int -> now - (5 - i - 1) * dayMs }
        )
        AnalyticsFilter.THIS_WEEK -> Triple(7,
            { i: Int ->
                val cal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -(6 - i))
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            },
            { i: Int ->
                val cal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -(6 - i - 1))
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            }
        )
        AnalyticsFilter.THIS_MONTH -> Triple(6,
            { i: Int ->
                Calendar.getInstance().apply {
                    add(Calendar.MONTH, -i)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            },
            { i: Int ->
                Calendar.getInstance().apply {
                    add(Calendar.MONTH, -i)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    add(Calendar.MONTH, 1)
                }.timeInMillis
            }
        )
        AnalyticsFilter.THIS_QUARTER -> Triple(6,
            { i: Int ->
                Calendar.getInstance().apply {
                    set(Calendar.MONTH, (get(Calendar.MONTH) / 3) * 3 - i)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            },
            { i: Int ->
                Calendar.getInstance().apply {
                    set(Calendar.MONTH, (get(Calendar.MONTH) / 3) * 3 - i)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    add(Calendar.MONTH, 3)
                }.timeInMillis
            }
        )
        AnalyticsFilter.THIS_YEAR -> Triple(6,
            { i: Int ->
                Calendar.getInstance().apply {
                    set(Calendar.MONTH, get(Calendar.MONTH) - i)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            },
            { i: Int ->
                Calendar.getInstance().apply {
                    set(Calendar.MONTH, get(Calendar.MONTH) - i)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    add(Calendar.MONTH, 1)
                }.timeInMillis
            }
        )
    }

    val buckets = mutableListOf<Double>()
    repeat(bucketCount) { index ->
        val bucketStart = getBucketStart(index)
        val bucketEnd = getBucketEnd(index)
        val value = when (title) {
            "Sales" -> vouchers.filter { it.type == "SALE" && it.date in bucketStart until bucketEnd }.sumOf { it.netAmount }
            "Purchase" -> vouchers.filter { it.type == "PURCHASE" && it.date in bucketStart until bucketEnd }.sumOf { it.netAmount }
            "Profit" -> vouchers.filter { it.type == "SALE" && it.date in bucketStart until bucketEnd }.sumOf { it.taxableAmount } -
                vouchers.filter { it.type == "PURCHASE" && it.date in bucketStart until bucketEnd }.sumOf { it.taxableAmount }
            "Receivables" -> vouchers.filter { it.type == "SALE" && it.date in bucketStart until bucketEnd }.sumOf { it.netAmount } * 0.35
            "Payables" -> vouchers.filter { it.type == "PURCHASE" && it.date in bucketStart until bucketEnd }.sumOf { it.netAmount } * 0.32
            "Cash Account" -> ledgerEntries.filter { it.accountHead == "Cash" && it.date in bucketStart until bucketEnd }.sumOf { it.debit - it.credit }
            "Bank & UPI" -> ledgerEntries.filter { it.accountHead == "Bank" && it.date in bucketStart until bucketEnd }.sumOf { it.debit - it.credit }
            "Inventory" -> products.filter { it.createdAt in bucketStart until bucketEnd }.sumOf { it.currentStock * it.saleRate }
            "GST" -> vouchers.filter { it.date in bucketStart until bucketEnd }.sumOf { it.cgst + it.sgst + it.igst }
            else -> 0.0
        }
        buckets.add(value)
    }
    return buckets.reversed()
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

private fun getVoucherDisplayName(voucher: Voucher, partyNameMap: Map<String, String>): String {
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
