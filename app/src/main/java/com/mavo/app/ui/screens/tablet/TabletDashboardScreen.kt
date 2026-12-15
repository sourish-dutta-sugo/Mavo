package com.mavo.app.ui.screens.tablet

import com.mavo.app.ui.theme.AppIcons
import android.content.res.Configuration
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.animation.premiumClickable
import com.mavo.app.ui.components.ChoiceChipRow
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.ScreenBorder
import com.mavo.app.ui.components.SearchField
import com.mavo.app.ui.components.ZbCard
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.screens.AnalyticsFilter
import com.mavo.app.ui.screens.ChartType
import com.mavo.app.ui.screens.DashboardBalanceSnapshot
import com.mavo.app.ui.screens.KpiDetails
import androidx.compose.foundation.border
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.Ink
import com.mavo.app.ui.theme.ThemeColors
import com.mavo.app.ui.theme.Lime
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Full Tablet view for Dashboard screen (window width picks this screen):
 * store name top-right (no bell - Notifications are on-screen), KPI cards as
 * an enlarged sideways-scrolling strip with the sparkline inside each card,
 * quick actions on one larger row. Portrait windows flow as one column with
 * 32dp margins (Recent, then Notifications, both full-width); landscape
 * places Recent beside Notifications as main/supporting panes. Same
 * sections/functions as the phone dashboard, arranged for the tablet.
 */
@Composable
fun TabletDashboardScreen(
    viewModel: AppViewModel,
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    onQuickAction: (String) -> Unit,
    onVoucherClick: (String) -> Unit = {}
) {
    val windowWidthSizeClass = LocalAppWindowSizeClass.current
    // Portrait tablet window: its own arrangement (see below) - a flowing
    // column with wider margins, bottom navigation in the shell. Landscape /
    // expanded windows use side-by-side panes. Window aspect, not device
    // orientation, so split-screen panes follow the divider.
    val config = LocalConfiguration.current
    val isPortraitWindow = config.screenWidthDp <= config.screenHeightDp
    val pagePadding = if (isPortraitWindow) 32.dp else 24.dp
    // Landscape gets a little extra breathing room on the right only.
    val pagePaddingEnd = if (isPortraitWindow) 32.dp else 40.dp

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
            TabletDashboardVoucherSummary(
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

    // In-app notifications pane (supporting pane next to Recent): same alerts
    // the bell dropdown lists, but persistent on large screens. Tapping one
    // marks it read and opens its target; "Mark all read" clears the dot.
    val notifications = remember(lowStockProducts, balanceSnapshot) {
        buildList {
            lowStockProducts.forEach { product ->
                add(
                    TabletNotification(
                        key = "stock:${product.id}",
                        title = if (product.currentStock <= 0.0) "Out of stock: ${product.name}" else "Low stock: ${product.name}",
                        subtitle = "Stock ${product.currentStock} ${product.unit} · reorder at ${product.lowStockThreshold}",
                        action = "LOW_STOCK"
                    )
                )
            }
            if (balanceSnapshot.outstandingReceivable > 0.0) {
                add(
                    TabletNotification(
                        key = "receivables",
                        title = "Receivables outstanding",
                        subtitle = "${Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable)} to collect",
                        action = "PARTIES"
                    )
                )
            }
            if (balanceSnapshot.outstandingPayable > 0.0) {
                add(
                    TabletNotification(
                        key = "payables",
                        title = "Payables outstanding",
                        subtitle = "${Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable)} to pay",
                        action = "PARTIES"
                    )
                )
            }
        }
    }
    var readNotificationKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    val unreadNotificationCount = notifications.count { it.key !in readNotificationKeys }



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
                // Max-width cap is portrait-only: it is sized from the full
                // window (1280dp Expanded), but in landscape the shell rail
                // already took 124dp, so capping the remaining pane left a
                // dead strip on the right and sliced the KPI peek card
                // mid-air. Landscape fills the pane (24dp page padding
                // gives the right margin, like Vouchers/Parties/Settings).
                .widthIn(
                    max = if (isPortraitWindow) {
                        windowWidthSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified
                    } else {
                        Dp.Unspecified
                    }
                )
                .fillMaxWidth()
                .fillMaxHeight()
                // Landscape: hug the rail side so the rail-to-content gap
                // matches Vouchers/Parties/Settings exactly.
                .align(if (isPortraitWindow) Alignment.TopCenter else Alignment.TopStart)
                .verticalScroll(scrollState)
                .scrollBlurEffect(scrollState)
        ) {
            // Header for Tablet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = pagePadding, end = pagePaddingEnd)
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
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "FY ${headerState.fyLabel}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = currentDateText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    // Tablet header: store name top-right. No bell icon here -
                    // notifications already have their own section on screen.
                    Text(
                        text = headerState.businessName.ifBlank { "Mavo" },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Main Content Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = pagePadding, end = pagePaddingEnd)
                    .padding(top = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (hasCachedError || hasUncachedError) {
                    TabletDashboardReadStateCard(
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
                    TabletDashboardReadStateCard(
                        isLoading = isInitialLoading,
                        hasCachedValue = false,
                        onRetry = viewModel::retryFailedReads
                    )
                } else {
                    DashboardKpiHorizontalGrid(
                        cards = cardList,
                        vouchers = vouchers,
                        products = products,
                        ledgerEntries = ledgerEntries,
                        onCardClick = { selectedAnalyticsCard = it }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Same phone sections & functions, arranged per form factor:
                // - Portrait tablet: one flowing column - quick actions on one
                //   row, then full-width Recent, then full-width Notifications.
                //   Rows are long and readable; nothing is hidden behind the
                //   bell (the phone advantage: more visible at once).
                // - Landscape / expanded: Recent (main pane) beside
                //   Notifications (supporting pane).
                // Width still picks the tablet screen itself (size class);
                // window aspect only chooses the arrangement within it.
                TabletQuickAccessCard(onQuickAction = onQuickAction)

                val recentSection: @Composable () -> Unit = {
                    TabletRecentTransactionsSection(
                        recentTransactions = recentTransactions,
                        partyNameMap = partyNameMap,
                        isVoucherDataUnavailable = isVoucherDataUnavailable,
                        vouchersReadState = vouchersReadState,
                        onRetry = viewModel::retryFailedReads,
                        onSeeAll = { onQuickAction("VOUCHERS") },
                        onVoucherClick = onVoucherClick
                    )
                }
                val notificationsSection: @Composable () -> Unit = {
                    TabletNotificationsSection(
                        notifications = notifications,
                        readKeys = readNotificationKeys,
                        unreadCount = unreadNotificationCount,
                        onItemClick = { notification ->
                            readNotificationKeys = readNotificationKeys + notification.key
                            onQuickAction(notification.action)
                        },
                        onMarkAllRead = {
                            readNotificationKeys = notifications.map { it.key }.toSet()
                        }
                    )
                }

                if (isPortraitWindow) {
                    recentSection()
                    notificationsSection()
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        // Wider gutter in landscape so Recent's "View all" and
                        // the Notifications heading/tap area never collide;
                        // Recent also yields a bit of width to Notifications.
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.15f)) { recentSection() }
                        Box(modifier = Modifier.weight(1f)) { notificationsSection() }
                    }
                }
            }
        }

        // Analytics Popup for Tablet
        if (selectedAnalyticsCard != null) {
            TabletKpiAnalyticsPopup(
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
private data class TabletNotification(
    val key: String,
    val title: String,
    val subtitle: String,
    val action: String
)

@Composable
private fun TabletNotificationsSection(
    notifications: List<TabletNotification>,
    readKeys: Set<String>,
    unreadCount: Int,
    onItemClick: (TabletNotification) -> Unit,
    onMarkAllRead: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Notifications",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            if (unreadCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AppColors.error)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = unreadCount.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (unreadCount > 0) {
                Text(
                    text = "Mark all read",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onMarkAllRead)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(0.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, AppColors.border)
        ) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All caught up. No stock alerts or outstanding dues.",
                        fontSize = 15.sp,
                        color = AppColors.textTertiary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(scrollState)
                        .scrollBlurEffect(scrollState)
                ) {
                    notifications.forEachIndexed { index, notification ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = AppColors.divider,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        val isUnread = notification.key !in readKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .premiumClickable { onItemClick(notification) }
                                .padding(horizontal = 28.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isUnread) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.error)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notification.title,
                                    fontSize = 17.sp,
                                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = notification.subtitle,
                                    fontSize = 14.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletQuickAccessCard(onQuickAction: (String) -> Unit) {
    DashboardQuickActionsRow(onQuickAction = onQuickAction)
}

@Composable
private fun TabletRecentTransactionsSection(
    recentTransactions: List<Voucher>,
    partyNameMap: Map<String, String>,
    isVoucherDataUnavailable: Boolean,
    vouchersReadState: UiLoadState<List<Voucher>>,
    onRetry: () -> Unit,
    onSeeAll: () -> Unit,
    onVoucherClick: (String) -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "View all",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.textSecondary,
                modifier = Modifier.clickable { onSeeAll() }
            )
        }

        if (isVoucherDataUnavailable) {
            TabletDashboardReadStateCard(
                isLoading = vouchersReadState == UiLoadState.Loading,
                hasCachedValue = false,
                onRetry = onRetry
            )
        } else if (recentTransactions.isEmpty()) {
            ZbCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recent items yet.",
                        fontSize = 15.sp,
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(recentScrollState)
                        .scrollBlurEffect(recentScrollState)
                ) {
                    recentTransactions.forEachIndexed { index, voucher ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = AppColors.divider,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .premiumClickable { onVoucherClick(voucher.id) }
                                .padding(horizontal = 28.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = getVoucherDisplayName(voucher, partyNameMap),
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${tabletDashboardTypeLabel(voucher.type)} - ${voucher.voucherNo.ifBlank { "\u2014" }}",
                                    fontSize = 14.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "${tabletDashboardAmountSign(voucher.type)}${Utils.formatIndianCurrency(voucher.netAmount)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Immutable
private data class TabletDashboardVoucherSummary(
    val thisMonthSales: Double = 0.0,
    val thisMonthPurchases: Double = 0.0,
    val netProfit: Double = 0.0,
    val gstValue: Double = 0.0
)

@Immutable
private data class TabletDashboardSearchResults(
    val vouchers: List<Voucher> = emptyList(),
    val ledgerEntries: List<LedgerEntry> = emptyList(),
    val products: List<Product> = emptyList()
)

@Composable
private fun TabletDashboardReadStateCard(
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
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                modifier = Modifier.weight(1f),
                text = when {
                    isLoading -> "Loading your books..."
                    hasCachedValue -> "Showing saved data. Some records could not refresh."
                    else -> "Some records are unavailable. Retry to load them."
                },
                color = if (isLoading || hasCachedValue) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                style = MaterialTheme.typography.bodyLarge
            )
            if (!isLoading) {
                TextButton(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}

private fun tabletDashboardTypeLabel(type: String): String = when (type) {
    "SALE" -> "Sale"
    "PURCHASE" -> "Purchase"
    "RECEIPT" -> "Receipt"
    "PAYMENT" -> "Payment"
    "JOURNAL" -> "Journal"
    "INCOME" -> "Income"
    "EXPENSE" -> "Expense"
    else -> type.lowercase().replaceFirstChar { it.uppercase() }
}

private fun tabletDashboardAmountSign(type: String): String = when (type) {
    "SALE", "RECEIPT", "INCOME" -> "+ "
    "PURCHASE", "PAYMENT", "EXPENSE" -> "\u2212 "
    else -> ""
}

@Composable
private fun DashboardQuickActionsRow(
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // One line, four equal tiles - same order as the phone row, sized up
    // (88dp tiles >> 48dp minimum touch target).
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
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
                tint = AppColors.textPrimary,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// Tablet KPI strip: same fixed-width, sideways-scrolling cards as the phone,
// but sized up for the tablet (340dp wide, 204dp tall - the height of two
// phone-card rows) with the monthly sparkline drawn inside the card itself,
// visible from the outset. Tapping a card still opens the full analytics
// popup. The LazyRow scroll-blur fades cards at the edges as they pass.
@Composable
private fun DashboardKpiHorizontalGrid(
    cards: List<KpiDetails>,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    onCardClick: (KpiDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .lazyScrollBlurEffect(listState),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cards) { card ->
            CompactKpiCard(
                details = card,
                vouchers = vouchers,
                products = products,
                ledgerEntries = ledgerEntries,
                onClick = { onCardClick(card) }
            )
        }
    }
}

@Composable
private fun CompactKpiCard(
    modifier: Modifier = Modifier,
    details: KpiDetails,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    onClick: () -> Unit
) {
    val series = remember(details.title, vouchers, products, ledgerEntries) {
        computeTabletAnalyticsSeries(
            details.title, AnalyticsFilter.THIS_MONTH, vouchers, products, ledgerEntries
        )
    }
    Card(
        modifier = modifier
            .width(340.dp)
            .height(204.dp)
            .premiumClickable(onClick = onClick),
        shape = ShapeTokens.card,
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Surface.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = details.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "This month",
                    fontSize = 12.sp,
                    color = AppColors.textTertiary
                )
            }
            com.mavo.app.ui.screens.KpiAmountText(
                amount = details.amount,
                fontSize = 40.sp
            )
            // Smooth area chart filling the rest of the card. The chart
            // (line + area fill) takes its own per-metric colour — shades
            // of green for incoming metrics, proper red for loss/payables,
            // soft red for purchases — while the amount text above stays
            // the uniform ink colour. The value range is padded so the
            // curve floats in the area instead of sticking to the
            // baseline (an all-zero series draws a calm mid-line).
            val chartColor = when (details.title) {
                "Profit" -> if (details.amount.startsWith("-")) AppColors.error
                    else AppColors.success
                "Sales" -> androidx.compose.ui.graphics.Color(0xFF8CC084)
                "Receivables" -> androidx.compose.ui.graphics.Color(0xFF5FA85F)
                "Purchase" -> androidx.compose.ui.graphics.Color(0xFFE57373)
                "Payables" -> AppColors.error
                "Cash Account" -> androidx.compose.ui.graphics.Color(0xFF2F9E6E)
                "Bank & UPI" -> androidx.compose.ui.graphics.Color(0xFF689F38)
                "Inventory" -> androidx.compose.ui.graphics.Color(0xFFA3B18A)
                "GST" -> androidx.compose.ui.graphics.Color(0xFF9CCC65)
                else -> AppColors.textSecondary
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Faint vertical marker, like the reference card.
                    drawLine(
                        color = AppColors.divider.copy(alpha = 0.7f),
                        start = Offset(size.width * 0.62f, 0f),
                        end = Offset(size.width * 0.62f, size.height),
                        strokeWidth = 1f
                    )
                    if (series.size >= 2) {
                        val rawMin = series.minOrNull() ?: 0.0
                        val rawMax = series.maxOrNull() ?: 0.0
                        val rawRange = (rawMax - rawMin).coerceAtLeast(1.0)
                        val minValue = rawMin - rawRange * 0.35
                        val maxValue = rawMax + rawRange * 0.35
                        val valueRange = maxValue - minValue
                        val chartWidth = size.width
                        val chartHeight = size.height
                        fun yFor(value: Double): Float =
                            (chartHeight - ((value - minValue) / valueRange * chartHeight)).toFloat()
                        val points = series.mapIndexed { index, value ->
                            Offset(
                                chartWidth * index / (series.size - 1),
                                yFor(value)
                            )
                        }
                        // Catmull-Rom smoothing into cubic beziers.
                        val linePath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.size - 1) {
                                val p0 = points[(i - 1).coerceAtLeast(0)]
                                val p1 = points[i]
                                val p2 = points[i + 1]
                                val p3 = points[(i + 2).coerceAtMost(points.size - 1)]
                                cubicTo(
                                    p1.x + (p2.x - p0.x) / 6f,
                                    p1.y + (p2.y - p0.y) / 6f,
                                    p2.x - (p3.x - p1.x) / 6f,
                                    p2.y - (p3.y - p1.y) / 6f,
                                    p2.x, p2.y
                                )
                            }
                        }
                        val areaPath = androidx.compose.ui.graphics.Path().apply {
                            addPath(linePath)
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(
                            areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    chartColor.copy(alpha = 0.28f),
                                    chartColor.copy(alpha = 0.04f)
                                )
                            )
                        )
                        drawPath(linePath, chartColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletKpiAnalyticsPopup(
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
        computeTabletAnalyticsSeries(card.title, analyticsFilter, vouchers, products, ledgerEntries)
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
    // Mobile-style chip pair above the chart: "Filter: …" / "Chart: …" open
    // radio dialogs. Defaults come from the caller (Month / Line).
    var showFilterDialog by remember { mutableStateOf(false) }
    var tempFilter by remember { mutableStateOf(analyticsFilter) }
    var showChartDialog by remember { mutableStateOf(false) }
    var tempChartType by remember { mutableStateOf(chartType) }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Select Period Filter", fontSize = 19.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    periods.forEach { (filter, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tempFilter = filter }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tempFilter == filter, onClick = { tempFilter = filter })
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(label, fontSize = 17.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onFilterChange(tempFilter); showFilterDialog = false }) {
                    Text("Save", color = AppColors.primaryText, fontSize = 16.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text("Cancel", color = AppColors.textSecondary, fontSize = 16.sp)
                }
            }
        )
    }

    if (showChartDialog) {
        AlertDialog(
            onDismissRequest = { showChartDialog = false },
            title = { Text("Select Chart Type", fontSize = 19.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartType.entries.forEach { type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tempChartType = type }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tempChartType == type, onClick = { tempChartType = type })
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(type.name, fontSize = 17.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onChartTypeChange(tempChartType); showChartDialog = false }) {
                    Text("Save", color = AppColors.primaryText, fontSize = 16.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChartDialog = false }) {
                    Text("Cancel", color = AppColors.textSecondary, fontSize = 16.sp)
                }
            }
        )
    }

    // Window-level dialog, like the phone popup (a real AlertDialog
    // there): it dims and blocks the whole window — shell rail, search
    // button and bottom bar included. As an in-pane overlay those stayed
    // bright on top of the dimmed dashboard. The card fills nearly the
    // whole window, leaving only small margins (landscape 32dp sides /
    // 16dp top-bottom; portrait 24dp sides / 24dp top-bottom) so the
    // chart inside gets maximum room.
    val popupConfig = LocalConfiguration.current
    val isLandscapeWindow = popupConfig.screenWidthDp > popupConfig.screenHeightDp
    val popupSideMargin = if (isLandscapeWindow) 32.dp else 24.dp
    val popupVerticalMargin = if (isLandscapeWindow) 16.dp else 24.dp
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .padding(horizontal = popupSideMargin, vertical = popupVerticalMargin)
            .zIndex(100f),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures { } }
                .zIndex(101f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.screenBg)
        ) {
            Column(
                modifier = Modifier
                    // Wrap content (phone dialog does the same) instead of
                    // fillMaxSize, which stretched the card to 88% height
                    // with dead space under the stats.
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            card.title,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                    }
                    CircleIconButton(
                        icon = AppIcons.Close,
                        contentDescription = "Close",
                        onClick = onDismiss
                    )
                }

                Text(
                    text = Utils.formatIndianCurrency(currentValue),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                // Filter + Chart chips on one line, right-aligned above the
                // chart - same arrangement as the mobile analytics popup.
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
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text("Filter: ${analyticsFilter.label}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { tempChartType = chartType; showChartDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Surface.sectionHeaderBg, contentColor = AppColors.textPrimary),
                        shape = ShapeTokens.pillShape,
                        border = BorderStroke(1.dp, Surface.cardBorder),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text("Chart: ${chartType.name}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                ZbCard(contentPadding = 16) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                // Taller chart area (was 260dp both): the
                                // card height grows with it, shrinking the
                                // dim gaps top/bottom so the popup fills
                                // the window more prominently.
                                .height(if (isLandscapeWindow) 420.dp else 480.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (analyticsSeries.isNotEmpty()) {
                                    val minValue = minOf(0.0, analyticsSeries.minOrNull() ?: 0.0)
                                    val maxValue = maxOf(0.0, analyticsSeries.maxOrNull() ?: 1.0)
                                    val valueRange = (maxValue - minValue).coerceAtLeast(1.0)
                                    val padding = 16f
                                    val chartWidth = size.width - padding * 2
                                    val chartHeight = size.height - padding * 2
                                    fun yFor(value: Double): Float =
                                        (padding + chartHeight - ((value - minValue) / valueRange * chartHeight)).toFloat()

                                    for (i in 0..4) {
                                        val y = padding + i * (chartHeight / 4f)
                                        drawLine(AppColors.divider, Offset(padding, y), Offset(size.width - padding, y), 1f)
                                    }

                                    when (chartType) {
                                        ChartType.LINE -> {
                                            val points = analyticsSeries.mapIndexed { index, value ->
                                                val x = padding + index * (chartWidth / (analyticsSeries.size - 1).coerceAtLeast(1).toFloat())
                                                Offset(x, yFor(value))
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
                                                drawCircle(card.highlight, 6f, point)
                                                drawCircle(AppColors.cardBg, 3f, point)
                                            }
                                        }
                                        ChartType.BAR -> {
                                            val barWidth = chartWidth / analyticsSeries.size * 0.6f
                                            val gap = chartWidth / analyticsSeries.size * 0.4f
                                            analyticsSeries.forEachIndexed { index, value ->
                                                val x = padding + index * (chartWidth / analyticsSeries.size) + gap / 2
                                                val top = minOf(yFor(value), yFor(0.0))
                                                val barHeight = (kotlin.math.abs(yFor(value) - yFor(0.0))).coerceAtLeast(2f)
                                                drawRoundRect(
                                                    color = card.highlight,
                                                    topLeft = Offset(x, top),
                                                    size = Size(barWidth, barHeight),
                                                    cornerRadius = CornerRadius(6f, 6f)
                                                )
                                            }
                                        }
                                        ChartType.PIE -> {
                                            val total = analyticsSeries.sumOf { abs(it) }.coerceAtLeast(1.0)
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
                                                val sweep = (abs(value) / total * 360f).toFloat()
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
                        TabletAnalyticsStat("Highest", Utils.formatIndianCurrency(highestValue))
                    }
                    ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                        TabletAnalyticsStat("Lowest", Utils.formatIndianCurrency(lowestValue))
                    }
                    ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                        TabletAnalyticsStat("Average", Utils.formatIndianCurrency(averageValue))
                    }
                }

            }
        }
    }
    }
}

private fun computeTabletAnalyticsSeries(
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
private fun TabletAnalyticsStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, fontSize = 15.sp, color = AppColors.textSecondary)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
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
