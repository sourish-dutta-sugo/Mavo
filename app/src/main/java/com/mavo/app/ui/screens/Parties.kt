package com.mavo.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.data.DashboardLedgerAmount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.PartySummary
import com.mavo.app.data.Utils
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.BrandColors
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.GstinValidationFeedback
import com.mavo.app.ui.LoadingCard
import com.mavo.app.ui.LoadingListItem
import com.mavo.app.ui.LoadingText
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.MavoTextField
import com.mavo.app.ui.MorphOrigins
import com.mavo.app.ui.PartyDeleteSheet
import com.mavo.app.ui.PinAutoFillEffect
import com.mavo.app.ui.SegmentedTabs
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.StateDropdownMenu
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.UniversalSelectionController
import com.mavo.app.ui.UniversalSelectionIndicator
import com.mavo.app.ui.UniversalSelectionTopAppBar
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.createMorphEnter
import com.mavo.app.ui.lazyListScrollbar
import com.mavo.app.ui.parseGstinInput
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.premiumCombinedClickable
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Per-party signed balance (FY opening + ledger movements) keyed strictly by
 * party.id, computed from SQL-grouped ledger totals
 * (GROUP BY accountHead, partyId) instead of every ledger row. Legacy
 * entries with no partyId fall back to the "Party: <name>" head only when
 * that name is unambiguous - a deleted party's entries must not re-attach
 * to a new party sharing the name.
 */
internal fun computePartyBalancesFromTotals(
    parties: List<Party>,
    totals: List<DashboardLedgerAmount>
): Map<String, Double> = computePartyBalancesFromSummaries(
    parties = parties.map {
        PartySummary(
            it.id,
            it.name,
            it.type,
            it.phone,
            it.openingBalance,
            it.balanceType
        )
    },
    totals = totals
)

internal fun computePartyBalancesFromSummaries(
    parties: List<PartySummary>,
    totals: List<DashboardLedgerAmount>
): Map<String, Double> {
    val validPartyIds = parties.mapTo(HashSet()) { it.id }
    val unambiguousLegacyHeadToId = parties
        .groupBy { "Party: ${it.name}" }
        .filterValues { it.size == 1 }
        .mapValues { (_, list) -> list.first().id }
    val movementsById = mutableMapOf<String, Double>()
    totals.forEach { total ->
        val resolvedId = when {
            total.partyId != null && total.partyId in validPartyIds -> total.partyId
            total.partyId == null -> unambiguousLegacyHeadToId[total.accountHead]
            else -> null
        } ?: return@forEach
        movementsById[resolvedId] = (movementsById[resolvedId] ?: 0.0) + total.amount
    }
    return parties.associate { party ->
        val openingBalance =
            if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
        party.id to (openingBalance + (movementsById[party.id] ?: 0.0))
    }
}

/**
 * Dispatcher router for PartiesScreen.
 * Delegates to [PartiesScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesScreen(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    modifier: Modifier = Modifier,
    onPartySelected: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscapeWindow = config.screenWidthDp > config.screenHeightDp

    PartiesScreenContent(
        viewModel = viewModel,
        // Portrait: single-column list, tap opens detail. Landscape tablet only:
        // two-pane (list + detail side by side).
        isDesktop = isDesktop && (!isTablet || isLandscapeWindow),
        isTablet = isTablet,
        modifier = modifier,
        onPartySelected = onPartySelected,
        onNavigateBack = onNavigateBack
    )
}

@Composable
fun PartyDetailScreen(
    viewModel: AppViewModel,
    partyId: String,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit
) {
    PartyDetailScreenContent(
        viewModel = viewModel,
        partyId = partyId,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current,
        onNavigateBack = onNavigateBack
    )
}

@Composable
fun AddPartyForm(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    AddPartyFormContent(
        viewModel = viewModel,
        isTablet = LocalUseTabletScreens.current,
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesScreenContent(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier,
    onPartySelected: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val partySummariesReadState by viewModel.dashboardPartySummariesUiState.collectAsStateWithLifecycle()
    // Balances come from the SQL-grouped totals (already warmed for Home),
    // never from subscribing to the full-year ledger entry list.
    val ledgerTotalsReadState by viewModel.dashboardBalancesUiState.collectAsStateWithLifecycle()
    val parties = partySummariesReadState.valueOrEmpty()
    val ledgerTotals = ledgerTotalsReadState.valueOrEmpty()
    var ledgerDeleteCount by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    var selectedTypeFilter by remember { mutableStateOf("ALL") } // "ALL", "CUSTOMER", "SUPPLIER"
    var partyLimit by remember(selectedTypeFilter) {
        mutableIntStateOf(AppViewModel.LIST_PAGE_SIZE)
    }
    var showAddPartyForm by remember { mutableStateOf(false) }
    var editingPartyId by remember { mutableStateOf<String?>(null) }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    LaunchedEffect(editingPartyId) {
        editingParty = null
        editingParty = editingPartyId?.let { viewModel.getPartyByIdSync(it) }
    }
    val openCreateParty by viewModel.openCreateParty.collectAsStateWithLifecycle()
    LaunchedEffect(openCreateParty) {
        if (openCreateParty) {
            showAddPartyForm = true
            viewModel.setOpenCreateParty(false)
        }
    }
    val tabActive = com.mavo.app.ui.LocalTabActive.current
    val selectionController = remember { UniversalSelectionController() }
    LaunchedEffect(tabActive, selectionController.isSelectionActive) {
        if (tabActive) {
            viewModel.shellSelectionActive.value = selectionController.isSelectionActive
        }
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.shellSelectionActive.value = false }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var deleteConfirmPartyIds by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(deleteConfirmPartyIds, parties) {
        ledgerDeleteCount = if (deleteConfirmPartyIds.isEmpty()) 0 else {
            val legacyHeads = deleteConfirmPartyIds.mapNotNull { id ->
                parties.firstOrNull { it.id == id }?.let { "Party: ${it.name}" }
            }
            viewModel.countLedgerEntriesForParties(deleteConfirmPartyIds, legacyHeads)
        }
    }
    var activeReceivablesPayablesScreen by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = tabActive && selectionController.isSelectionActive) {
        selectionController.exitSelection()
    }
    BackHandler(enabled = tabActive && activeReceivablesPayablesScreen != null) {
        activeReceivablesPayablesScreen = null
    }
    BackHandler(enabled = tabActive && (showAddPartyForm || editingPartyId != null)) {
        showAddPartyForm = false
        editingPartyId = null
    }

    // Reuse the warmed compact PartySummary list for filtering and totals so tab/filter
    // switches run in memory with zero SQL flash or duplicate queries.
    val partiesReadState = partySummariesReadState
    val partyContentBlocked = partiesReadState.blocksContent()

    // Computes dynamic balances keyed strictly by party.id (avoids same-name
    // collisions) from SQL-grouped ledger totals - same result as summing
    // every ledger row, without loading them all.
    val partyBalances by remember(parties, ledgerTotals) {
        derivedStateOf { computePartyBalancesFromSummaries(parties, ledgerTotals) }
    }
    val partyTotals by remember(partyBalances) {
        derivedStateOf {
            var receivables = 0.0
            var payables = 0.0
            partyBalances.values.forEach { bal ->
                if (bal > 0.005) receivables += bal
                else if (bal < -0.005) payables += -bal
            }
            receivables to payables
        }
    }
    val totalReceivables = partyTotals.first
    val totalPayables = partyTotals.second

    val matchingParties by remember(parties, selectedTypeFilter, partyBalances) {
        derivedStateOf {
            when (selectedTypeFilter) {
                "ALL" -> parties
                "OVERDUE" -> parties.filter { (partyBalances[it.id] ?: 0.0) > 0.005 }
                else -> parties.filter { it.type == selectedTypeFilter || it.type == "BOTH" }
            }
        }
    }
    val usePagedParties = !selectionController.isSelectionActive && selectedTypeFilter != "OVERDUE"
    val filteredParties by remember(matchingParties, partyLimit, usePagedParties) {
        derivedStateOf {
            if (usePagedParties) matchingParties.take(partyLimit) else matchingParties
        }
    }
    val hasMoreParties = usePagedParties && matchingParties.size > filteredParties.size

    var selectedPartyId by remember { mutableStateOf<String?>(null) }
    // Landscape two-pane master width, adjustable via the divider drag handle
    // and persisted until dragged again (same formula as Vouchers).
    val partiesConfig = androidx.compose.ui.platform.LocalConfiguration.current
    var masterWidthDp by com.mavo.app.ui.rememberDividerWidth(
        "parties_master",
        (partiesConfig.screenWidthDp * 0.46f).coerceIn(340f, 560f)
    )

    if (activeReceivablesPayablesScreen != null) {
        val isReceivables = activeReceivablesPayablesScreen == "RECEIVABLES"
        val title = if (isReceivables) "Outstanding Receivables" else "Outstanding Payables"
        val targetParties = remember(parties, partyBalances, isReceivables) {
            parties.filter { p ->
                val bal = partyBalances[p.id] ?: 0.0
                if (isReceivables) bal > 0.005 else bal < -0.005
            }
        }
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = { activeReceivablesPayablesScreen = null }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = title,
                        fontSize = if (isTablet) 25.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                if (targetParties.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                        ) {
                            Text(
                                text = if (isReceivables) "No receivables found." else "No payables found.",
                                color = AppColors.textSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                            )
                        }
                    }
                } else {
                    val targetPartiesListState = rememberLazyListState()
                    LazyColumn(
                        state = targetPartiesListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalFadeEdges(targetPartiesListState),
                        contentPadding = PaddingValues(bottom = 120.dp)
                    ) {
                        item(key = "target_parties_list") {
                            GroupedPartySurface(
                                partiesGroup = targetParties,
                                partyBalances = partyBalances,
                                selectionController = selectionController,
                                isTablet = isTablet,
                                selectedPartyId = selectedPartyId,
                                onPartySelected = { pId ->
                                    onPartySelected(pId)
                                }
                            )
                        }
                    }
                }
            }
        }
        return
    }
    if (isDesktop) {
        Row(modifier = modifier.fillMaxSize()) {
            // Master Pane (Parties List)
            Box(modifier = Modifier
                .width(masterWidthDp.dp)
                .fillMaxHeight()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (selectionController.isSelectionActive) {
                            UniversalSelectionTopAppBar(
                                controller = selectionController,
                                visibleItemCount = filteredParties.size,
                                onClose = { selectionController.exitSelection() },
                                onSelectAll = { selectionController.toggleSelectAll(filteredParties.map { it.id }) },
                                onDelete = {
                                    deleteConfirmPartyIds =
                                        selectionController.selectedIdsSnapshot().toList()
                                },
                                onEdit = {
                                    val selectedId =
                                        selectionController.selectedIdsSnapshot().firstOrNull()
                                    if (selectedId != null) {
                                        editingPartyId = selectedId
                                        selectionController.exitSelection()
                                    }
                                }
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircleIconButton(
                                    icon = AppIcons.Back,
                                    contentDescription = "Back",
                                    onClick = onNavigateBack
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "Parties",
                                    fontSize = if (isTablet) 25.sp else 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                com.mavo.app.ui.HeaderCreateButton(
                                    onClick = { showAddPartyForm = true },
                                    contentDescription = "Add Party",
                                    testTag = "add_party_fab"
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                            .padding(innerPadding)
                            .imePadding()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = if (isTablet) 24.dp else 16.dp,
                                    end = 16.dp,
                                    top = 16.dp,
                                    bottom = 96.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Filter Segmented Tabs (compact: list pane is ~350dp wide)
                            SegmentedTabs(
                                options = listOf("All", "Customer", "Supplier", "Overdue"),
                                selectedIndex = when (selectedTypeFilter) {
                                    "CUSTOMER" -> 1
                                    "SUPPLIER" -> 2
                                    "OVERDUE" -> 3
                                    else -> 0
                                },
                                onSelect = { index ->
                                    selectedTypeFilter =
                                        listOf("ALL", "CUSTOMER", "SUPPLIER", "OVERDUE")[index]
                                },
                                modifier = Modifier.fillMaxWidth(),
                                fontSize = if (isTablet) 13.sp else 13.sp
                            )

                            PartyCollectPaySummaryRow(
                                totalReceivables = totalReceivables,
                                totalPayables = totalPayables,
                                labelSize = 12.sp,
                                amountSize = 19.sp,
                                ellipsizeAmount = true,
                                onOpenReceivables = {
                                    activeReceivablesPayablesScreen = "RECEIVABLES"
                                },
                                onOpenPayables = { activeReceivablesPayablesScreen = "PAYABLES" }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            UiLoadStateNotice(partiesReadState, viewModel::retryFailedReads)
                            if (ledgerTotalsReadState is com.mavo.app.ui.UiLoadState.Error) {
                                UiLoadStateNotice(
                                    ledgerTotalsReadState,
                                    viewModel::retryFailedReads
                                )
                            }
                            if (partyContentBlocked) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else if (filteredParties.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                                    ) {
                                        Text(
                                            "No matching parties found.",
                                            color = AppColors.textSecondary,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(
                                                horizontal = 16.dp,
                                                vertical = 16.dp
                                            )
                                        )
                                    }
                                }
                            } else {
                                GroupedPartySurface(
                                    partiesGroup = filteredParties,
                                    partyBalances = partyBalances,
                                    selectionController = selectionController,
                                    isTablet = isTablet,
                                    selectedPartyId = selectedPartyId,
                                    modifier = Modifier.weight(1f),
                                    hasMore = hasMoreParties,
                                    onLoadMore = { partyLimit += AppViewModel.LIST_PAGE_SIZE },
                                    onPartySelected = { pId ->
                                        selectedPartyId = pId
                                        showAddPartyForm = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Draggable divider between list and detail.
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                com.mavo.app.ui.saveDividerWidth(
                                    context,
                                    "parties_master",
                                    masterWidthDp
                                )
                            }
                        ) { change, drag ->
                            change.consume()
                            masterWidthDp = (masterWidthDp + drag).coerceIn(300f, 620f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(AppColors.border)
                )
            }

            // Detail Pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(8.dp)
            ) {
                if (showAddPartyForm) {
                    AddPartyFormContent(
                        viewModel = viewModel,
                        isTablet = isTablet,
                        onDismiss = { showAddPartyForm = false },
                        embedded = true
                    )
                } else if (editingPartyId != null) {
                    val partyToEdit = editingParty
                    if (partyToEdit != null) {
                        EditPartyFormContent(
                            viewModel = viewModel,
                            party = partyToEdit,
                            isTablet = isTablet,
                            onDismiss = { editingPartyId = null },
                            embedded = true
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                } else {
                    selectedPartyId?.let { pId ->
                        PartyDetailScreenContent(
                            viewModel = viewModel,
                            partyId = pId,
                            isTablet = isTablet,
                            onNavigateBack = { selectedPartyId = null },
                            embedded = true
                        )
                    } ?: Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No party selected",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Select a party to see its details here.",
                                fontSize = 13.sp,
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    } else {
        if (showAddPartyForm) {
            AddPartyFormContent(
                viewModel = viewModel,
                isTablet = isTablet,
                onDismiss = { showAddPartyForm = false }
            )
        } else if (editingPartyId != null) {
            val partyToEdit = editingParty
            if (partyToEdit != null) {
                EditPartyFormContent(
                    viewModel = viewModel,
                    party = partyToEdit,
                    isTablet = isTablet,
                    onDismiss = { editingPartyId = null }
                )
            } else {
                Box(modifier = Modifier
                    .fillMaxSize()
                    .background(AppColors.screenBg))
            }
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (selectionController.isSelectionActive) {
                        UniversalSelectionTopAppBar(
                            controller = selectionController,
                            visibleItemCount = filteredParties.size,
                            onClose = { selectionController.exitSelection() },
                            onSelectAll = { selectionController.toggleSelectAll(filteredParties.map { it.id }) },
                            onDelete = {
                                deleteConfirmPartyIds =
                                    selectionController.selectedIdsSnapshot().toList()
                            },
                            onEdit = {
                                val selectedId =
                                    selectionController.selectedIdsSnapshot().firstOrNull()
                                if (selectedId != null) {
                                    editingPartyId = selectedId
                                    selectionController.exitSelection()
                                }
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleIconButton(
                                icon = AppIcons.Back,
                                contentDescription = "Back",
                                onClick = onNavigateBack,
                                size = if (isTablet) 56 else 48
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Parties",
                                fontSize = if (isTablet) 25.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            // Header-line create button is tablet-landscape-only;
                            // portrait and phone use the shell FAB.
                            if (isTablet && partiesConfig.screenWidthDp > partiesConfig.screenHeightDp) {
                                com.mavo.app.ui.HeaderCreateButton(
                                    onClick = { showAddPartyForm = true },
                                    contentDescription = "Add Party",
                                    testTag = "add_party_fab"
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    val partiesMainScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isTablet) {
                                    Modifier.padding(
                                        start = 24.dp,
                                        end = 24.dp,
                                        top = 16.dp,
                                        bottom = 120.dp
                                    )
                                } else {
                                    Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 16.dp,
                                        bottom = 16.dp
                                    )
                                }
                            )
                            .verticalScroll(partiesMainScroll),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Filter Buttons Row
                        SegmentedTabs(
                            options = listOf("All", "Customer", "Supplier", "Overdue"),
                            selectedIndex = when (selectedTypeFilter) {
                                "CUSTOMER" -> 1
                                "SUPPLIER" -> 2
                                "OVERDUE" -> 3
                                else -> 0
                            },
                            onSelect = { index ->
                                selectedTypeFilter =
                                    listOf("ALL", "CUSTOMER", "SUPPLIER", "OVERDUE")[index]
                            },
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = if (isTablet) 16.sp else 13.sp
                        )

                        PartyCollectPaySummaryRow(
                            totalReceivables = totalReceivables,
                            totalPayables = totalPayables,
                            labelSize = if (isTablet) 13.sp else 11.sp,
                            amountSize = if (isTablet) 22.sp else 18.sp,
                            ellipsizeAmount = false,
                            onOpenReceivables = { activeReceivablesPayablesScreen = "RECEIVABLES" },
                            onOpenPayables = { activeReceivablesPayablesScreen = "PAYABLES" }
                        )

                        UiLoadStateNotice(partiesReadState, viewModel::retryFailedReads)
                        if (ledgerTotalsReadState is com.mavo.app.ui.UiLoadState.Error) {
                            UiLoadStateNotice(ledgerTotalsReadState, viewModel::retryFailedReads)
                        }

                        if (partyContentBlocked) {
                            Box(modifier = Modifier.fillMaxWidth())
                        } else if (parties.isNotEmpty() && filteredParties.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                                ) {
                                    Text(
                                        "No matching parties found.",
                                        color = AppColors.textSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 16.dp
                                        )
                                    )
                                }
                            }
                        } else {
                            if (selectionController.isSelectionActive) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectionController.toggleSelectAll(
                                                filteredParties.map { it.id })
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    UniversalSelectionIndicator(
                                        isSelected = selectionController.isAllSelected(
                                            filteredParties.map { it.id }
                                        )
                                    )
                                    Text(
                                        text = if (selectionController.isAllSelected(filteredParties.map { it.id })) "Deselect all" else "Select all",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppColors.textPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            GroupedPartySurface(
                                partiesGroup = filteredParties,
                                partyBalances = partyBalances,
                                selectionController = selectionController,
                                isTablet = isTablet,
                                modifier = Modifier.fillMaxWidth(),
                                hasMore = hasMoreParties,
                                onLoadMore = { partyLimit += AppViewModel.LIST_PAGE_SIZE },
                                onPartySelected = { onPartySelected(it) },
                                onAddPartyClick = { showAddPartyForm = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (deleteConfirmPartyIds.isNotEmpty()) {
        val deleteCount = deleteConfirmPartyIds.size
        PartyDeleteSheet(
            visible = true,
            count = deleteCount,
            totalOutstanding = deleteConfirmPartyIds.sumOf {
                kotlin.math.abs(
                    partyBalances[it] ?: 0.0
                )
            },
            ledgerEntryCount = ledgerDeleteCount,
            onConfirm = {
                val idsToDelete = deleteConfirmPartyIds
                selectionController.exitSelection()
                deleteConfirmPartyIds = emptyList()
                coroutineScope.launch {
                    var failures = 0
                    var firstError: String? = null
                    idsToDelete.forEach { id ->
                        viewModel.deletePartyAndAwait(id).onFailure { error ->
                            failures++
                            if (firstError == null) firstError = error.message
                        }
                    }
                    if (failures == 0) {
                        snackbarHostState.showSnackbar(
                            if (deleteCount == 1) "Party deleted." else "$deleteCount parties deleted."
                        )
                    } else {
                        snackbarHostState.showSnackbar(
                            "Could not delete $failures party/parties" +
                                    (firstError?.let { ": $it" } ?: ""),
                            duration = SnackbarDuration.Long
                        )
                    }
                }
            },
            onDismiss = { deleteConfirmPartyIds = emptyList() }
        )
    }
}


@Composable
private fun PartyCollectPaySummaryRow(
    totalReceivables: Double,
    totalPayables: Double,
    labelSize: TextUnit,
    amountSize: TextUnit,
    ellipsizeAmount: Boolean,
    onOpenReceivables: () -> Unit,
    onOpenPayables: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        listOf(
            Triple("To Collect", totalReceivables, onOpenReceivables),
            Triple("To Pay", totalPayables, onOpenPayables)
        ).forEach { (label, amount, onClick) ->
            Card(
                modifier = Modifier
                    .weight(1f)
                    .premiumClickable(onClick = onClick, shape = ShapeTokens.card),
                shape = ShapeTokens.card,
                border = BorderStroke(1.dp, Surface.cardBorder),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = labelSize,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textTertiary,
                        letterSpacing = 0.5.sp
                    )
                    if (!ellipsizeAmount) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = Utils.formatIndianCurrency(amount),
                        fontSize = amountSize,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary,
                        maxLines = if (ellipsizeAmount) 1 else Int.MAX_VALUE,
                        overflow = if (ellipsizeAmount) TextOverflow.Ellipsis else TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupedPartySurface(
    partiesGroup: List<PartySummary>,
    partyBalances: Map<String, Double>,
    selectionController: UniversalSelectionController,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier,
    selectedPartyId: String? = null,
    hasMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    onPartySelected: (String) -> Unit,
    onAddPartyClick: () -> Unit = {}
) {
    val partyListState = rememberLazyListState()
    val partyListScrollable by remember {
        derivedStateOf {
            partyListState.canScrollForward || partyListState.canScrollBackward
        }
    }
    val shouldLoadMore by remember(hasMore) {
        derivedStateOf {
            if (!hasMore) return@derivedStateOf false
            val layoutInfo = partyListState.layoutInfo
            val lastVisible =
                layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= (layoutInfo.totalItemsCount - 10).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }
    ZbCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 0
    ) {
        if (selectionController.isSelectionActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectionController.toggleSelectAll(partiesGroup.map { it.id }) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val visibleGroupIds = partiesGroup.map { it.id }
                UniversalSelectionIndicator(
                    isSelected = selectionController.isAllSelected(visibleGroupIds)
                )
                Text(
                    text = if (selectionController.isAllSelected(visibleGroupIds)) "Deselect all" else "Select all",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textPrimary
                )
            }
            HorizontalDivider(color = AppColors.divider)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface.sectionHeaderBg)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Names & Details",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textSecondary
            )
            Text(
                text = "Amount",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textSecondary
            )
        }
        HorizontalDivider(color = AppColors.divider)

        LazyColumn(
            state = partyListState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (isTablet) 504.dp else 440.dp)
                .verticalFadeEdges(partyListState, fadeColor = AppColors.cardBg)
                .lazyListScrollbar(partyListState),
            // Shift clear of the scrollbar thumb while it shows.
            contentPadding = PaddingValues(
                end = if (partyListScrollable) 16.dp else 0.dp,
                bottom = 0.dp
            )
        ) {
            if (partiesGroup.isEmpty()) {
                item(key = "__placeholder__") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTablet) "Add party to appear here...." else "Add parties to appear here....",
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = partiesGroup,
                    key = { _, party -> party.id }
                ) { index, party ->
                    val currentBal = partyBalances[party.id] ?: 0.0
                    val isSelected =
                        selectedPartyId == party.id || selectionController.isSelected(party.id)
                    Column {
                        PartyListRow(
                            party = party,
                            currentBal = currentBal,
                            isSelected = isSelected,
                            selectionActive = selectionController.isSelectionActive,
                            isTablet = isTablet,
                            onClick = {
                                if (selectionController.isSelectionActive) {
                                    selectionController.toggleSelection(party.id)
                                } else {
                                    onPartySelected(party.id)
                                }
                            },
                            onLongClick = { selectionController.enterSelection(party.id) }
                        )
                        if (index < partiesGroup.lastIndex) {
                            HorizontalDivider(
                                color = AppColors.divider,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyListRow(
    party: PartySummary,
    currentBal: Double,
    isSelected: Boolean,
    selectionActive: Boolean,
    isTablet: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) AppColors.primary.copy(alpha = 0.08f) else Color.Transparent)
            .premiumCombinedClickable(
                animatePress = false,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(
                horizontal = if (isTablet) 16.dp else 16.dp,
                vertical = if (isTablet) 16.dp else 16.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionActive) {
            UniversalSelectionIndicator(
                isSelected = isSelected,
                modifier = Modifier.clickable { onClick() }
            )
        }
        Box(
            modifier = Modifier
                .size(if (isTablet) 52.dp else 40.dp)
                .clip(CircleShape)
                .background(AppColors.border.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.User,
                contentDescription = null,
                modifier = Modifier.size(if (isTablet) 26.dp else 20.dp),
                tint = AppColors.textPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = party.name,
                fontSize = if (isTablet) 16.sp else 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = party.type.lowercase().replaceFirstChar { it.uppercase() } +
                        if (party.phone.isNotBlank()) " · ${party.phone}" else "",
                fontSize = if (isTablet) 13.sp else 13.sp,
                color = AppColors.textSecondary
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            val settled = Math.abs(currentBal) < 0.005
            val displayBal = Utils.formatIndianCurrency(Math.abs(currentBal))
            val balLabel = if (currentBal >= 0) "Dr" else "Cr"
            Text(
                text = if (settled) "Settled" else "$displayBal $balLabel",
                fontSize = if (isTablet) 16.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (settled) AppColors.textSecondary else (if (currentBal >= 0) AppColors.debit else AppColors.credit)
            )
        }
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Surface.sectionHeaderBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = AppColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = subtitle,
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
                Text(
                    text = if (isExpanded) "−" else "+",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPartyFormContent(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit,
    embedded: Boolean = false
) {
    PartyFormContent(
        viewModel = viewModel,
        existingParty = null,
        modifier = modifier,
        isTablet = isTablet,
        onDismiss = onDismiss,
        embedded = embedded
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPartyFormContent(
    viewModel: AppViewModel,
    party: Party?,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit,
    embedded: Boolean = false
) {
    if (party == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Party not found", color = AppColors.textSecondary)
        }
        return
    }
    PartyFormContent(
        viewModel = viewModel,
        existingParty = party,
        modifier = modifier,
        isTablet = isTablet,
        onDismiss = onDismiss,
        embedded = embedded
    )
}

@Composable
private fun PartyFormContent(
    viewModel: AppViewModel,
    existingParty: Party?,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit,
    embedded: Boolean = false
) {
    if (embedded) {
        PartyFormBody(viewModel, existingParty, modifier, isTablet, onDismiss)
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            // Layer 1: Add Party grows out of the tapped create FAB/button
            // (edit mode opens from a row tap, so it keeps the plain dialog).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .createMorphEnter(
                        if (existingParty == null) MorphOrigins.createFab else null
                    )
            ) {
                PartyFormBody(viewModel, existingParty, modifier, isTablet, onDismiss)
            }
        }
    }
}

@Composable
private fun PartyFormBody(
    viewModel: AppViewModel,
    existingParty: Party?,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEdit = existingParty != null
    val stateKey = existingParty?.id ?: "ADD"
    val existingParties by viewModel.parties.collectAsStateWithLifecycle()

    var name by remember(stateKey) { mutableStateOf(existingParty?.name.orEmpty()) }
    var type by remember(stateKey) { mutableStateOf(existingParty?.type ?: "CUSTOMER") }
    var phone by remember(stateKey) { mutableStateOf(existingParty?.phone.orEmpty()) }
    var email by remember(stateKey) { mutableStateOf(existingParty?.email.orEmpty()) }
    var address by remember(stateKey) { mutableStateOf(existingParty?.address.orEmpty()) }
    var pin by remember(stateKey) { mutableStateOf(existingParty?.pin.orEmpty()) }
    var city by remember(stateKey) { mutableStateOf(existingParty?.city.orEmpty()) }
    var stateInput by remember(stateKey) { mutableStateOf(existingParty?.state.orEmpty()) }
    var stateCode by remember(stateKey) { mutableStateOf(existingParty?.stateCode.orEmpty()) }
    var gstin by remember(stateKey) { mutableStateOf(existingParty?.gstin.orEmpty()) }
    var gstinValid by remember(stateKey) {
        mutableStateOf(
            existingParty?.gstin?.takeIf { it.length == 15 }?.let { Utils.isValidGstin(it) }
        )
    }
    var pan by remember(stateKey) { mutableStateOf(existingParty?.pan.orEmpty()) }
    var openingBalStr by remember(stateKey) {
        mutableStateOf(existingParty?.openingBalance?.toString() ?: "0")
    }
    var balanceType by remember(stateKey) { mutableStateOf(existingParty?.balanceType ?: "DR") }
    var creditLimitStr by remember(stateKey) {
        mutableStateOf(existingParty?.creditLimit?.toString() ?: "0")
    }
    var creditDaysStr by remember(stateKey) {
        mutableStateOf(existingParty?.creditDays?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var notes by remember(stateKey) { mutableStateOf(existingParty?.notes.orEmpty()) }

    var isBasicInfoExpanded by remember { mutableStateOf(true) }
    var isBusinessDetailsExpanded by remember { mutableStateOf(false) }
    var isFinancialDetailsExpanded by remember { mutableStateOf(false) }
    var isAdvancedOptionsExpanded by remember { mutableStateOf(false) }
    var isAdditionalDetailsExpanded by remember { mutableStateOf(false) }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var suggestionsDismissed by remember(stateKey) { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showDuplicateConfirm by remember { mutableStateOf(false) }
    var pinLookupMessage by remember(stateKey) { mutableStateOf("") }
    var pinLookupSuccess by remember(stateKey) { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val trimmedName = name.trim()
    val duplicateNameMatch = remember(trimmedName, existingParties, existingParty?.id) {
        trimmedName.isNotEmpty() && existingParties.any {
            it.id != existingParty?.id && it.name.trim().equals(trimmedName, ignoreCase = true)
        }
    }

    PinAutoFillEffect(
        pin = pin,
        viewModel = viewModel,
        onInvalid = {
            pinLookupMessage = ""
            pinLookupSuccess = false
        },
        onResolved = { result ->
            city = result.city
            val matched = resolveIndianStateInfo(result.state)
            stateInput = matched?.first ?: result.state
            stateCode = matched?.second ?: ""
            pinLookupMessage = "Auto-filled city and state from PIN"
            pinLookupSuccess = true
        },
        onFailed = {
            pinLookupMessage = "PIN lookup failed. You can enter city and state manually."
            pinLookupSuccess = false
        }
    )

    val performSave = {
        if (!isSaving) {
            isSaving = true
            val resolvedState = resolveIndianStateInfo(stateInput.trim())
            val finalState = resolvedState?.first ?: stateInput.trim()
            val finalStateCode = resolvedState?.second ?: stateCode.trim()
            val partyObj = (existingParty ?: Party(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                type = type,
                phone = "",
                email = "",
                address = "",
                city = "",
                state = "",
                stateCode = "",
                gstin = null,
                pan = null,
                openingBalance = 0.0,
                balanceType = "DR"
            )).copy(
                name = trimmedName,
                type = type,
                phone = phone.trim(),
                email = email.trim(),
                address = address.trim(),
                pin = pin.trim(),
                city = city.trim(),
                state = finalState,
                stateCode = finalStateCode,
                gstin = gstin.trim().ifBlank { null },
                pan = pan.trim().ifBlank { null },
                openingBalance = openingBalStr.toDoubleOrNull() ?: 0.0,
                balanceType = balanceType,
                creditLimit = creditLimitStr.toDoubleOrNull() ?: 0.0,
                creditDays = creditDaysStr.toIntOrNull() ?: 0,
                notes = notes.trim()
            )
            val onDone = {
                isSaving = false
                onDismiss()
            }
            val onErr: (Throwable) -> Unit = { err ->
                isSaving = false
                Toast.makeText(context, err.message ?: "Failed to save party", Toast.LENGTH_LONG)
                    .show()
            }
            if (isEdit) {
                viewModel.updateParty(partyObj, onSuccess = onDone, onError = onErr)
            } else {
                viewModel.saveParty(partyObj, onSuccess = onDone, onError = onErr)
            }
        }
    }

    val saveAction = {
        if (trimmedName.isBlank()) {
            showError = true
            Toast.makeText(context, "Party name is required", Toast.LENGTH_SHORT).show()
            isBasicInfoExpanded = true
        } else if (duplicateNameMatch && !showDuplicateConfirm) {
            showDuplicateConfirm = true
        } else {
            performSave()
        }
    }

    if (showDuplicateConfirm) {
        AlertDialog(
            onDismissRequest = { showDuplicateConfirm = false },
            title = { Text("Similar party name") },
            text = { Text("A party named \"$trimmedName\" already exists. Save anyway?") },
            confirmButton = {
                Button(onClick = {
                    showDuplicateConfirm = false
                    performSave()
                }) { Text("Save anyway") }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.screenBg,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.screenBg)
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onDismiss
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = if (isEdit) "Edit Party" else "Add New Party",
                        fontSize = if (isTablet) 25.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenBg)
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .verticalFadeEdges(scrollState, topFadeHeight = 48.dp, bottomFadeHeight = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Type:",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    val typeOptions =
                        listOf("CUSTOMER" to "Customer", "SUPPLIER" to "Supplier", "BOTH" to "Both")
                    typeOptions.forEach { (code, label) ->
                        val isSelected = type == code
                        Card(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clickable { type = code },
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                // Paired selected tokens, not textPrimary as a
                                // background: textPrimary flips near-white in
                                // dark mode, which made the white label land
                                // on a near-white pill (invisible).
                                containerColor = if (isSelected) ThemeColors.chipSelectedBg else AppColors.cardBg
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) AppColors.primary else AppColors.border
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) ThemeColors.chipSelectedContent else AppColors.textSecondary
                                )
                            }
                        }
                    }
                }

                CollapsibleSectionCard(
                    title = "Basic Information",
                    subtitle = "Name and contact details",
                    icon = AppIcons.User,
                    isExpanded = isBasicInfoExpanded,
                    onToggle = { isBasicInfoExpanded = !isBasicInfoExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MavoTextField(
                            value = name,
                            onValueChange = { name = it; if (it.isNotBlank()) showError = false },
                            label = "Party Name",
                            leadingIcon = {
                                Icon(
                                    AppIcons.User,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("party_name_input"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp)
                        )

                        MavoTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = "Phone Number",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Phone,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )

                        MavoTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email Address",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Email,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )

                        val focusManager = LocalFocusManager.current
                        val stateSuggestions = remember(stateInput) {
                            if (stateInput.isBlank() || Utils.INDIAN_STATES.any {
                                    it.first.equals(stateInput, ignoreCase = true)
                                }) {
                                emptyList()
                            } else {
                                Utils.INDIAN_STATES.filter {
                                    it.first.contains(stateInput, ignoreCase = true)
                                }.take(5)
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            MavoTextField(
                                value = stateInput,
                                onValueChange = { input ->
                                    val matched = resolveIndianStateInfo(input)
                                    stateInput = input
                                    stateCode = matched?.second ?: ""
                                    suggestionsDismissed = false
                                },
                                label = "State",
                                leadingIcon = {
                                    Icon(
                                        AppIcons.Map,
                                        contentDescription = null,
                                        tint = AppColors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged {
                                        if (!it.isFocused) suggestionsDismissed = true
                                    },
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                trailingIcon = {
                                    Icon(
                                        imageVector = AppIcons.ChevronDown,
                                        contentDescription = "Browse States",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable { dropdownExpanded = true }
                                    )
                                }
                            )
                            if (!suggestionsDismissed && stateSuggestions.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = AppColors.cardBg,
                                    border = BorderStroke(1.dp, AppColors.border),
                                    shadowElevation = 4.dp
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Suggestions",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppColors.textSecondary
                                            )
                                            Text(
                                                "Dismiss",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppColors.primaryText,
                                                modifier = Modifier.clickable {
                                                    suggestionsDismissed = true
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = AppColors.divider)
                                        stateSuggestions.forEach { suggestion ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        stateInput = suggestion.first
                                                        stateCode = suggestion.second
                                                        suggestionsDismissed = true
                                                        focusManager.clearFocus()
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    suggestion.first,
                                                    fontSize = 13.sp,
                                                    color = AppColors.textPrimary
                                                )
                                                Text(
                                                    suggestion.second,
                                                    fontSize = 13.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            StateDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                onStateSelected = { pair ->
                                    stateInput = pair.first
                                    stateCode = pair.second
                                    suggestionsDismissed = true
                                    dropdownExpanded = false
                                    focusManager.clearFocus()
                                }
                            )
                        }

                        MavoTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = "Address",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Location,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                CollapsibleSectionCard(
                    title = "Business Details",
                    subtitle = "Business related information",
                    icon = AppIcons.Business,
                    isExpanded = isBusinessDetailsExpanded,
                    onToggle = { isBusinessDetailsExpanded = !isBusinessDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MavoTextField(
                            value = gstin,
                            onValueChange = { value ->
                                val result = parseGstinInput(value, pan, stateInput, stateCode)
                                gstin = result.gstin
                                gstinValid = result.valid
                                if (result.valid == true) {
                                    pan = result.pan
                                    result.stateName?.let { n ->
                                        val matched = resolveIndianStateInfo(n)
                                        if (matched != null) {
                                            stateInput = matched.first
                                            stateCode = matched.second
                                        }
                                    }
                                }
                            },
                            label = "GSTIN (Optional)",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Receipt,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            placeholder = "15-digit GSTIN",
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                        GstinValidationFeedback(gstin, gstinValid, pan, stateInput, stateCode)

                        MavoTextField(
                            value = pan,
                            onValueChange = { pan = it.uppercase() },
                            label = "PAN Number (Optional)",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Card,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                CollapsibleSectionCard(
                    title = "Financial Details",
                    subtitle = "Accounts and billing info",
                    icon = AppIcons.Calculator,
                    isExpanded = isFinancialDetailsExpanded,
                    onToggle = { isFinancialDetailsExpanded = !isFinancialDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MavoTextField(
                            value = creditLimitStr,
                            onValueChange = { creditLimitStr = filterDecimalInput(it) },
                            label = "Credit Limit (Optional)",
                            leadingIcon = {
                                Icon(
                                    AppIcons.CurrencyRupee,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(16.dp)
                        )

                        MavoTextField(
                            value = creditDaysStr,
                            onValueChange = { creditDaysStr = it.filter(Char::isDigit) },
                            label = "Payment Terms / Credit Days",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Clock,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MavoTextField(
                                value = openingBalStr,
                                onValueChange = { openingBalStr = filterDecimalInput(it) },
                                label = "Opening Balance",
                                leadingIcon = {
                                    Icon(
                                        AppIcons.Wallet,
                                        contentDescription = null,
                                        tint = AppColors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused && (openingBalStr == "0" || openingBalStr == "0.0" || openingBalStr == "0.00")) {
                                            openingBalStr = ""
                                        } else if (!focusState.isFocused && openingBalStr.isBlank()) {
                                            openingBalStr = "0"
                                        }
                                    },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .weight(0.8f)
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("DR", "CR").forEach { bType ->
                                    FilterChip(
                                        selected = balanceType == bType,
                                        onClick = { balanceType = bType },
                                        label = { Text(bType) },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                CollapsibleSectionCard(
                    title = "Advanced Options",
                    subtitle = "Taxes, ledger and more",
                    icon = AppIcons.Settings,
                    isExpanded = isAdvancedOptionsExpanded,
                    onToggle = { isAdvancedOptionsExpanded = !isAdvancedOptionsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MavoTextField(
                            value = pin,
                            onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                            label = "PIN Code",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Hash,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        if (pinLookupMessage.isNotBlank()) {
                            Text(
                                text = pinLookupMessage,
                                color = if (pinLookupSuccess) AppColors.success else AppColors.error,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        MavoTextField(
                            value = city,
                            onValueChange = { newCity ->
                                city = newCity
                                val matched = resolveIndianStateInfo(newCity)
                                if (matched != null) {
                                    stateInput = matched.first
                                    stateCode = matched.second
                                }
                            },
                            label = "City",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Store,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                CollapsibleSectionCard(
                    title = "Additional Details",
                    subtitle = "Extra information",
                    icon = AppIcons.Description,
                    isExpanded = isAdditionalDetailsExpanded,
                    onToggle = { isAdditionalDetailsExpanded = !isAdditionalDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MavoTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "Notes (Optional)",
                            leadingIcon = {
                                Icon(
                                    AppIcons.Description,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                if (showError) {
                    Text(
                        "Please fill in all mandatory fields correctly.",
                        color = AppColors.error,
                        fontSize = 13.sp
                    )
                }
            }

            // No shadow line: the scroll bottom fade above must melt into
            // this bar (same screenBg), not stop at a hard shadow edge.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.screenBg,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    if (duplicateNameMatch) {
                        Text(
                            text = "A party named \"$trimmedName\" already exists.",
                            fontSize = 13.sp,
                            color = AppColors.warning,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = saveAction,
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_party_button"),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.mangoPunch)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = when {
                                    isSaving -> "Saving..."
                                    isEdit -> "Update Party"
                                    else -> "Create Party"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandColors.aubergineInk
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = AppIcons.ArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = BrandColors.aubergineInk
                            )
                        }
                    }
                }
            }
        }
    }
}

// Party Detailed General Ledger Statement/Reminder screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartyActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    showLabel: Boolean = true,
    isTablet: Boolean = false
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val boxCorner = if (isTablet) 24.dp else 16.dp
        Box(
            modifier = Modifier
                .size(if (isTablet) 72.dp else 52.dp)
                .clip(RoundedCornerShape(boxCorner))
                .background(Surface.sectionHeaderBg)
                .border(1.dp, Surface.cardBorder, RoundedCornerShape(boxCorner)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) AppColors.error else AppColors.textPrimary,
                modifier = Modifier.size(if (isTablet) 32.dp else 22.dp)
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(if (isTablet) 8.dp else 8.dp))
            Text(
                text = label,
                fontSize = if (isTablet) 16.sp else 13.sp,
                color = if (accent) AppColors.error else AppColors.textSecondary
            )
        }
    }
}

@Composable
fun PartyDetailScreenContent(
    viewModel: AppViewModel,
    partyId: String,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false
) {
    val context = LocalContext.current
    val partiesReadState by viewModel.partiesUiState.collectAsStateWithLifecycle()
    val parties = partiesReadState.valueOrEmpty()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val party = remember(parties, partyId) {
        parties.firstOrNull { it.id == partyId }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            // Party name dead-centered in the header row (back button left).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                CircleIconButton(
                    icon = AppIcons.Back,
                    contentDescription = "Back",
                    onClick = onNavigateBack,
                    size = if (isTablet) 56 else 48
                )
                Text(
                    text = party?.name ?: "Party Ledger",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTablet) 25.sp else 20.sp,
                    color = AppColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = if (isTablet) 72.dp else 56.dp)
                )
            }
        }
    ) { innerPadding ->
        if (party == null && partiesReadState.blocksContent()) {
            PartyDetailSkeleton(innerPadding = innerPadding, isTablet = isTablet)
        } else if (party == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Party not found or deleted",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary
                    )
                    Button(onClick = onNavigateBack) {
                        Text("Back to Parties")
                    }
                }
            }
        } else {
            val p = party
            val pName = p.name

            var headerVisible by remember { mutableStateOf(!com.mavo.app.ui.MotionSettings.immersive) }
            LaunchedEffect(Unit) { headerVisible = true }

            // This party's statement rows only, queried by partyId (renamed
            // parties keep history); legacy "Party: <name>" head included only
            // when the name is unambiguous ("" matches nothing otherwise).
            val detailScope = rememberCoroutineScope()
            val legacyHead =
                if (parties.count { it.name == pName } == 1) "Party: $pName" else ""
            val matchedEntries by viewModel.ledgerEntriesForParty(p.id, legacyHead)
                .collectAsStateWithLifecycle(initialValue = emptyList())
            var showEditParty by remember { mutableStateOf(false) }
            var showDeleteParty by remember { mutableStateOf(false) }

            var runningBalance = p.openingBalance * (if (p.balanceType == "DR") 1 else -1)
            val statementRows = remember(matchedEntries, runningBalance) {
                var current = runningBalance
                matchedEntries.map { entry ->
                    current += (entry.debit - entry.credit)
                    LedgerStatementRow(entry, current)
                }.reversed() // descending date view
            }

            val finalOutstanding = statementRows.firstOrNull()?.runningBalance ?: runningBalance

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .padding(innerPadding)
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Party Details Box
                AnimatedVisibility(
                    visible = headerVisible,
                    enter = scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        initialScale = 0.96f
                    ) + fadeIn(animationSpec = tween(180)),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTablet) Modifier.border(
                                    1.dp,
                                    AppColors.border,
                                    RoundedCornerShape(16.dp)
                                )
                                else Modifier
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Contact rows: icon + value only (no text labels,
                                // no dividers), one row per detail that exists.
                                if (p.phone.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AppIcons.Phone,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = AppColors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            p.phone,
                                            fontSize = 16.sp,
                                            color = AppColors.textPrimary
                                        )
                                    }
                                }
                                if (p.email.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AppIcons.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = AppColors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            p.email,
                                            fontSize = 16.sp,
                                            color = AppColors.textPrimary
                                        )
                                    }
                                }
                                if (!p.gstin.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AppIcons.Receipt,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = AppColors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            p.gstin,
                                            fontSize = 16.sp,
                                            color = AppColors.textPrimary
                                        )
                                    }
                                }
                                val partyLocation = listOfNotNull(
                                    p.city.takeIf { it.isNotBlank() },
                                    p.state.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (partyLocation.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AppIcons.Map,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = AppColors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            partyLocation,
                                            fontSize = 16.sp,
                                            color = AppColors.textPrimary
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Surface.sectionHeaderBg,
                                    border = BorderStroke(1.dp, Surface.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Outstanding Balance",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            color = AppColors.textSecondary
                                        )
                                        val color = when {
                                            finalOutstanding == 0.0 -> AppColors.textPrimary
                                            finalOutstanding > 0 -> AppColors.success
                                            else -> AppColors.error
                                        }
                                        Text(
                                            text = Utils.formatIndianCurrency(
                                                Math.abs(
                                                    finalOutstanding
                                                )
                                            ) + if (finalOutstanding >= 0) " DR" else " CR",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = color
                                        )
                                    }
                                }
                            }
                            // Overlay edit only when phone exists: Edit then
                            // sits in the action row instead (see below), so
                            // a details-less party (balance box only) has no
                            // edit icon overlapping the balance amount.
                            if (p.phone.isNotBlank()) {
                                PartyActionButton(
                                    icon = AppIcons.Edit,
                                    label = "Edit",
                                    onClick = { showEditParty = true },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 16.dp, end = 16.dp),
                                    showLabel = false
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // No phone saved: no Call button — Edit takes its place
                    // in the row instead of overlaying the details card.
                    if (p.phone.isNotBlank()) {
                        PartyActionButton(
                            icon = AppIcons.Phone,
                            label = "Call",
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${p.phone}")
                                        )
                                    )
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "No dialler available",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        PartyActionButton(
                            icon = AppIcons.Edit,
                            label = "Edit",
                            onClick = { showEditParty = true },
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (p.email.isNotBlank() && finalOutstanding > 0.005) {
                        PartyActionButton(
                            icon = AppIcons.Email,
                            label = "Email",
                            onClick = {
                                val emailSubject =
                                    Uri.encode("Payment Reminder - Outstanding Balance from ${profile?.businessName ?: "Mavo"}")
                                val emailBody = Uri.encode(
                                    """
                                    Dear $pName,

                                    This is a friendly reminder that you have an outstanding balance of ${
                                        Utils.formatIndianCurrency(
                                            kotlin.math.abs(finalOutstanding)
                                        )
                                    } payable to ${profile?.businessName ?: "us"}.

                                    Please arrange a clearance transfer of the outstanding amount.

                                    Bank account details for your transfer:
                                    Bank Name: ${profile?.bankName?.takeIf { it.isNotBlank() } ?: "N/A"}
                                    Account No: ${profile?.accountNo?.takeIf { it.isNotBlank() } ?: "N/A"}
                                    IFSC: ${profile?.ifsc?.takeIf { it.isNotBlank() } ?: "N/A"}

                                    Thank you for your continued partnership.
                                    
                                    Best Regards,
                                    ${profile?.businessName ?: "Mavo Dealer"}
                                    ${profile?.phone ?: ""}
                                    """.trimIndent()
                                )
                                val mailtoUri =
                                    "mailto:${p.email}?subject=$emailSubject&body=$emailBody"
                                val mailToIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse(mailtoUri)
                                }
                                try {
                                    context.startActivity(
                                        Intent.createChooser(
                                            mailToIntent,
                                            "Send Reminder Email"
                                        )
                                    )
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "No email client configured on device.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PartyActionButton(
                        icon = AppIcons.Delete,
                        label = "Delete",
                        onClick = { showDeleteParty = true },
                        isTablet = isTablet,
                        modifier = Modifier.weight(1f),
                        accent = true
                    )
                }

                if (showEditParty) {
                    EditPartyFormContent(
                        viewModel = viewModel,
                        party = p,
                        isTablet = isTablet,
                        onDismiss = { showEditParty = false },
                        embedded = embedded
                    )
                }
                PartyDeleteSheet(
                    visible = showDeleteParty,
                    count = 1,
                    totalOutstanding = kotlin.math.abs(finalOutstanding),
                    ledgerEntryCount = matchedEntries.size,
                    onConfirm = {
                        showDeleteParty = false
                        detailScope.launch {
                            viewModel.deletePartyAndAwait(p.id).fold(
                                onSuccess = { onNavigateBack() },
                                onFailure = { error ->
                                    Toast.makeText(
                                        context,
                                        error.message ?: "Could not delete party",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            )
                        }
                    },
                    onDismiss = { showDeleteParty = false }
                )

                val tableFontSize = if (isTablet) 16.sp else 13.sp

                // Statement Header
                Text(
                    "LEDGER STATEMENT",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTablet) 20.sp else 16.sp,
                    color = AppColors.textPrimary
                )

                // Sub-statement Table Grid
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = if (isTablet) RoundedCornerShape(16.dp) else ShapeTokens.card,
                    border = BorderStroke(
                        1.dp,
                        if (isTablet) AppColors.border else Surface.cardBorder
                    ),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                                .background(AppColors.sectionHeaderBg)
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            Text(
                                "Date",
                                fontSize = tableFontSize,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .padding(horizontal = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(AppColors.border)
                            )
                            Text(
                                "Debit (₹)",
                                fontSize = tableFontSize,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(AppColors.border)
                            )
                            Text(
                                "Credit (₹)",
                                fontSize = tableFontSize,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(AppColors.border)
                            )
                            Text(
                                "Balance (₹)",
                                fontSize = tableFontSize,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .padding(horizontal = 8.dp)
                            )
                        }

                        if (statementRows.isEmpty() && runningBalance == 0.0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No ledger activities recorded",
                                    fontSize = 13.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                        } else {
                            val partyLedgerListState = rememberLazyListState()
                            LazyColumn(
                                state = partyLedgerListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .imePadding()
                                    .verticalFadeEdges(partyLedgerListState),
                                contentPadding = PaddingValues(
                                    start = 0.dp,
                                    end = 0.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                items(statementRows, key = { it.entry.id }) { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max)
                                            .padding(horizontal = 16.dp, vertical = 16.dp)
                                    ) {
                                        Text(
                                            Utils.formatDate(row.entry.date),
                                            fontSize = tableFontSize,
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .padding(horizontal = 8.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(AppColors.border)
                                        )
                                        Text(
                                            if (row.entry.debit > 0) Utils.formatIndianNumber(row.entry.debit) else "-",
                                            fontSize = tableFontSize,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 8.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(AppColors.border)
                                        )
                                        Text(
                                            if (row.entry.credit > 0) Utils.formatIndianNumber(row.entry.credit) else "-",
                                            fontSize = tableFontSize,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 8.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(AppColors.border)
                                        )

                                        val rowBal = row.runningBalance
                                        val displayStr =
                                            Utils.formatIndianCurrency(Math.abs(rowBal)) + if (rowBal >= 0) " DR" else " CR"
                                        val color =
                                            if (rowBal >= 0) AppColors.debit else AppColors.credit

                                        Text(
                                            displayStr,
                                            fontSize = tableFontSize,
                                            fontWeight = FontWeight.Bold,
                                            color = color,
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .padding(horizontal = 8.dp)
                                        )
                                    }
                                    HorizontalDivider(color = AppColors.border)
                                }
                                if (runningBalance != 0.0) {
                                    item(key = "opening_balance") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Max)
                                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                        ) {
                                            Text(
                                                "Opening Balance",
                                                fontSize = tableFontSize,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .weight(0.9f)
                                                    .padding(horizontal = 8.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .fillMaxHeight()
                                                    .background(AppColors.border)
                                            )
                                            Text(
                                                if (runningBalance > 0) Utils.formatIndianNumber(
                                                    runningBalance
                                                ) else "-",
                                                fontSize = tableFontSize,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 8.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .fillMaxHeight()
                                                    .background(AppColors.border)
                                            )
                                            Text(
                                                if (runningBalance < 0) Utils.formatIndianNumber(-runningBalance) else "-",
                                                fontSize = tableFontSize,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 8.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .fillMaxHeight()
                                                    .background(AppColors.border)
                                            )
                                            val openStr =
                                                Utils.formatIndianCurrency(Math.abs(runningBalance)) + if (runningBalance >= 0) " DR" else " CR"
                                            val openColor =
                                                if (runningBalance >= 0) AppColors.debit else AppColors.credit
                                            Text(
                                                openStr,
                                                fontSize = tableFontSize,
                                                fontWeight = FontWeight.Bold,
                                                color = openColor,
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .padding(horizontal = 8.dp)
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
    }
}


@Composable
private fun PartyDetailSkeleton(
    innerPadding: PaddingValues,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
            .padding(innerPadding)
            .padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LoadingCard(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isTablet) Modifier.border(1.dp, AppColors.border, RoundedCornerShape(8.dp))
                    else Modifier
                )
        ) {
            repeat(3) {
                LoadingListItem(
                    modifier = Modifier.fillMaxWidth(),
                    lineCount = 1
                )
            }
        }

        LoadingCard(modifier = Modifier.fillMaxWidth()) {
            LoadingText(
                modifier = Modifier.fillMaxWidth(0.45f),
                height = 20.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            repeat(5) {
                LoadingListItem(
                    modifier = Modifier.fillMaxWidth(),
                    lineCount = 2
                )
            }
        }
    }
}

data class LedgerStatementRow(val entry: LedgerEntry, val runningBalance: Double)
