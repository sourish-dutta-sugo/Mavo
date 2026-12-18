package com.mavo.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mavo.app.data.*
import com.mavo.app.data.Party
import com.mavo.app.ui.m3SpringPress
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.premiumCombinedClickable
import com.mavo.app.ui.premiumFabEntrance
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.GstinValidationFeedback
import com.mavo.app.ui.LoadingCard
import com.mavo.app.ui.LoadingListItem
import com.mavo.app.ui.LoadingText
import com.mavo.app.ui.PartyDeleteSheet
import com.mavo.app.ui.parseGstinInput
import com.mavo.app.ui.PinAutoFillEffect
import com.mavo.app.ui.RetailTextField
import com.mavo.app.ui.ScreenBorder
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.SegmentedTabs
import com.mavo.app.ui.StateDropdownMenu
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.UniversalSelectionController
import com.mavo.app.ui.UniversalSelectionIndicator
import com.mavo.app.ui.UniversalSelectionTopAppBar
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.*
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.mavoInputColors
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val partiesReadState by viewModel.partiesUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val parties = partiesReadState.valueOrEmpty()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val partyContentBlocked =
        partiesReadState.blocksContent() || ledgerEntriesReadState.blocksContent()
    val partiesById by remember(parties) {
        derivedStateOf { parties.associateBy { it.id } }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") } // "ALL", "CUSTOMER", "SUPPLIER"
    var showAddPartyForm by remember { mutableStateOf(false) }
    var editingPartyId by remember { mutableStateOf<String?>(null) }
    val openCreateParty by viewModel.openCreateParty.collectAsState()
    LaunchedEffect(openCreateParty) {
        if (openCreateParty) {
            showAddPartyForm = true
            viewModel.setOpenCreateParty(false)
        }
    }
    val selectionController = remember { UniversalSelectionController() }
    LaunchedEffect(selectionController.isSelectionActive) {
        viewModel.shellSelectionActive.value = selectionController.isSelectionActive
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.shellSelectionActive.value = false }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var deleteConfirmPartyIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeReceivablesPayablesScreen by remember { mutableStateOf<String?>(null) }

    // Computes dynamic balances per party (party entries keyed by current party name via partyId)
    val ledgerBalancesByAccountHead by remember(parties, ledgerEntries) {
        derivedStateOf {
            val partyNameById = parties.associate { it.id to it.name }
            ledgerEntries
                .groupBy { entry ->
                    entry.partyId?.let { partyNameById[it] }?.let { "Party: $it" }
                        ?: entry.accountHead
                }
                .mapValues { (_, entries) -> entries.sumOf { it.debit - it.credit } }
        }
    }

    val partyBalances by remember(parties, ledgerBalancesByAccountHead) {
        derivedStateOf {
            parties.associate { party ->
                val openingBalance =
                    if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
                val ledgerBalance = ledgerBalancesByAccountHead["Party: ${party.name}"] ?: 0.0
                party.id to (openingBalance + ledgerBalance)
            }
        }
    }

    val filteredParties by remember(parties, searchQuery, selectedTypeFilter) {
        derivedStateOf {
            parties.filter { p ->
                val matchesSearch = p.name.contains(searchQuery, ignoreCase = true) ||
                        (p.phone.contains(searchQuery)) ||
                        (p.gstin?.contains(searchQuery, ignoreCase = true) ?: false)
                val matchesType =
                    selectedTypeFilter == "ALL" || p.type == selectedTypeFilter || p.type == "BOTH" ||
                            (selectedTypeFilter == "OVERDUE" && (partyBalances[p.id]
                                ?: 0.0) > 0.005)
                matchesSearch && matchesType
            }
        }
    }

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
                        .padding(horizontal = 20.dp, vertical = 12.dp),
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
                        fontSize = if (isTablet) 24.sp else 20.sp,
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
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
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
                                    if (isDesktop) {
                                        selectedPartyId = pId
                                    } else {
                                        onPartySelected(pId)
                                    }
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
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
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
                                    fontSize = if (isTablet) 24.sp else 20.sp,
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
                                    top = 12.dp,
                                    bottom = 100.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    fontSize = if (isTablet) 13.sp else 14.sp
                                )
                            }

                            val totalReceivables = partyBalances.values.filter { it > 0.005 }.sum()
                            val totalPayables =
                                partyBalances.values.filter { it < -0.005 }.sumOf { -it }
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
                            UiLoadStateNotice(ledgerEntriesReadState, viewModel::retryFailedReads)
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
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            AppColors.border
                                        ),
                                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                                    ) {
                                        Text(
                                            "No matching parties found.",
                                            color = AppColors.textSecondary,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(
                                                horizontal = 20.dp,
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
                    EditPartyFormContent(
                        viewModel = viewModel,
                        party = editingPartyId?.let { partiesById[it] },
                        isTablet = isTablet,
                        onDismiss = { editingPartyId = null },
                        embedded = true
                    )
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
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Select a party to see its details here.",
                                fontSize = 14.sp,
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
            EditPartyFormContent(
                viewModel = viewModel,
                party = editingPartyId?.let { partiesById[it] },
                isTablet = isTablet,
                onDismiss = { editingPartyId = null }
            )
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
                                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                                fontSize = if (isTablet) 24.sp else 20.sp,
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isTablet) {
                                    Modifier.padding(
                                        start = 24.dp,
                                        end = 24.dp,
                                        top = 20.dp,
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
                            .verticalScroll(rememberScrollState()),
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
                            fontSize = if (isTablet) 16.sp else 14.sp
                        )

                        val totalReceivables = partyBalances.values.filter { it > 0.005 }.sum()
                        val totalPayables =
                            partyBalances.values.filter { it < -0.005 }.sumOf { -it }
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
                        UiLoadStateNotice(ledgerEntriesReadState, viewModel::retryFailedReads)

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
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        AppColors.border
                                    ),
                                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                                ) {
                                    Text(
                                        "No matching parties found.",
                                        color = AppColors.textSecondary,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(
                                            horizontal = 20.dp,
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
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UniversalSelectionIndicator(
                                        isSelected = selectionController.isAllSelected(
                                            filteredParties.size
                                        )
                                    )
                                    Text(
                                        text = if (selectionController.isAllSelected(filteredParties.size)) "Deselect all" else "Select all",
                                        fontSize = 14.sp,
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
        val deleteNames =
            deleteConfirmPartyIds.mapNotNull { id -> parties.firstOrNull { it.id == id }?.name }
                .toSet()
        PartyDeleteSheet(
            visible = true,
            count = deleteCount,
            totalOutstanding = deleteConfirmPartyIds.sumOf {
                kotlin.math.abs(
                    partyBalances[it] ?: 0.0
                )
            },
            ledgerEntryCount = ledgerEntries.count { entry ->
                entry.partyId in deleteConfirmPartyIds ||
                        deleteNames.any { entry.accountHead == "Party: $it" }
            },
            onConfirm = {
                deleteConfirmPartyIds.forEach { id -> viewModel.deleteParty(id) }
                selectionController.exitSelection()
                deleteConfirmPartyIds = emptyList()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(if (deleteCount == 1) "Party deleted." else "$deleteCount parties deleted.")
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
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        listOf(
            Triple("To Collect", totalReceivables, onOpenReceivables),
            Triple("To Pay", totalPayables, onOpenPayables)
        ).forEach { (label, amount, onClick) ->
            Card(
                modifier = Modifier
                    .weight(1f)
                    .premiumClickable(onClick = onClick),
                shape = ShapeTokens.card,
                border = BorderStroke(1.dp, Surface.cardBorder),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = labelSize,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textTertiary,
                        letterSpacing = 0.5.sp
                    )
                    if (!ellipsizeAmount) {
                        Spacer(modifier = Modifier.height(2.dp))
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
    partiesGroup: List<Party>,
    partyBalances: Map<String, Double>,
    selectionController: UniversalSelectionController,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier,
    selectedPartyId: String? = null,
    onPartySelected: (String) -> Unit,
    onAddPartyClick: () -> Unit = {}
) {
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UniversalSelectionIndicator(
                    isSelected = selectionController.isAllSelected(partiesGroup.size)
                )
                Text(
                    text = if (selectionController.isAllSelected(partiesGroup.size)) "Deselect all" else "Select all",
                    fontSize = 14.sp,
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (isTablet) 504.dp else 440.dp),
            contentPadding = PaddingValues(bottom = 0.dp)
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
                            fontSize = 14.sp,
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
                    Column(modifier = Modifier.animateItem()) {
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
    party: Party,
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
            .premiumCombinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(
                horizontal = if (isTablet) 20.dp else 16.dp,
                vertical = if (isTablet) 16.dp else 12.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 12.dp),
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
                fontSize = if (isTablet) 18.sp else 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = party.type.lowercase().replaceFirstChar { it.uppercase() } +
                        if (party.phone.isNotBlank()) " · ${party.phone}" else "",
                fontSize = if (isTablet) 14.sp else 12.sp,
                color = AppColors.textSecondary
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            val settled = Math.abs(currentBal) < 0.005
            val displayBal = Utils.formatIndianCurrency(Math.abs(currentBal))
            val balLabel = if (currentBal >= 0) "Dr" else "Cr"
            Text(
                text = if (settled) "Settled" else "$displayBal $balLabel",
                fontSize = if (isTablet) 16.sp else 14.sp,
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
                            .clip(RoundedCornerShape(10.dp))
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
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
                Text(
                    text = if (isExpanded) "−" else "+",
                    fontSize = 22.sp,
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
    if (embedded) {
        AddPartyFormBody(viewModel, modifier, isTablet, onDismiss)
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AddPartyFormBody(viewModel, modifier, isTablet, onDismiss)
        }
    }
}

@Composable
private fun AddPartyFormBody(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("CUSTOMER") } // "CUSTOMER", "SUPPLIER", "BOTH"
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var stateInput by remember { mutableStateOf("") }
    var stateCode by remember { mutableStateOf("") }
    var gstin by remember { mutableStateOf("") }
    var gstinValid by remember { mutableStateOf<Boolean?>(null) }
    var pan by remember { mutableStateOf("") }
    var openingBalStr by remember { mutableStateOf("0") }
    var balanceType by remember { mutableStateOf("DR") } // "DR", "CR"
    var creditLimitStr by remember { mutableStateOf("0") }
    var creditDaysStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var isBasicInfoExpanded by remember { mutableStateOf(true) }
    var isBusinessDetailsExpanded by remember { mutableStateOf(false) }
    var isFinancialDetailsExpanded by remember { mutableStateOf(false) }
    var isAdditionalDetailsExpanded by remember { mutableStateOf(false) }
    var isAdvancedOptionsExpanded by remember { mutableStateOf(false) }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var pinLookupMessage by remember { mutableStateOf("") }
    var pinLookupSuccess by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    PinAutoFillEffect(
        pin = pin,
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

    val saveAction = {
        if (name.isBlank()) {
            showError = true
            Toast.makeText(context, "Party name is required", Toast.LENGTH_SHORT).show()
            isBasicInfoExpanded = true
        } else {
            val partyObj = Party(
                id = UUID.randomUUID().toString(),
                name = name,
                type = type,
                phone = phone,
                email = email,
                address = address,
                city = city,
                state = stateInput,
                stateCode = stateCode,
                pin = pin,
                gstin = if (gstin.isBlank()) null else gstin,
                pan = if (pan.isBlank()) null else pan,
                openingBalance = openingBalStr.toDoubleOrNull() ?: 0.0,
                balanceType = balanceType,
                creditLimit = creditLimitStr.toDoubleOrNull() ?: 0.0,
                creditDays = creditDaysStr.toIntOrNull() ?: 0,
                notes = notes
            )
            viewModel.saveParty(partyObj) {
                onDismiss()
            }
        }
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
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onDismiss
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Add New Party",
                        fontSize = if (isTablet) 24.sp else 20.sp,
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
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Type Selection Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Type:",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    val typeOptions =
                        listOf("CUSTOMER" to "Customer", "SUPPLIER" to "Supplier", "BOTH" to "Both")
                    typeOptions.forEach { (code, label) ->
                        val isSelected = type == code
                        Card(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clickable { type = code },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) AppColors.textPrimary else AppColors.cardBg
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
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else AppColors.textSecondary
                                )
                            }
                        }
                    }
                }

                // 1. Basic Information (Expanded by default)
                CollapsibleSectionCard(
                    title = "Basic Information",
                    subtitle = "Name and contact details",
                    icon = AppIcons.User,
                    isExpanded = isBasicInfoExpanded,
                    onToggle = { isBasicInfoExpanded = !isBasicInfoExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; if (it.isNotBlank()) showError = false },
                            label = { Text("Party Name *") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        val focusManager = LocalFocusManager.current
                        val stateSuggestions = remember(stateInput) {
                            if (stateInput.isBlank() || Utils.INDIAN_STATES.any {
                                    it.first.equals(
                                        stateInput,
                                        ignoreCase = true
                                    )
                                }) {
                                emptyList()
                            } else {
                                Utils.INDIAN_STATES.filter {
                                    it.first.contains(
                                        stateInput,
                                        ignoreCase = true
                                    )
                                }.take(5)
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = stateInput,
                                onValueChange = { input ->
                                    val matched = resolveIndianStateInfo(input)
                                    stateInput = input
                                    stateCode = matched?.second ?: ""
                                },
                                label = { Text("State") },
                                leadingIcon = {
                                    Icon(
                                        AppIcons.Map,
                                        contentDescription = null,
                                        tint = AppColors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp), colors = mavoInputColors(),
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
                            if (stateSuggestions.isNotEmpty()) {
                                DropdownMenu(
                                    expanded = true,
                                    onDismissRequest = {},
                                    properties = androidx.compose.ui.window.PopupProperties(
                                        focusable = false
                                    ),
                                    modifier = Modifier.fillMaxWidth(0.92f)
                                ) {
                                    stateSuggestions.forEach { suggestion ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    suggestion.first,
                                                    color = AppColors.textPrimary
                                                )
                                            },
                                            onClick = {
                                                stateInput = suggestion.first
                                                stateCode = suggestion.second
                                                focusManager.clearFocus()
                                            }
                                        )
                                    }
                                }
                            }
                            StateDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                onStateSelected = { pair ->
                                    stateInput = pair.first
                                    stateCode = pair.second
                                    dropdownExpanded = false
                                    focusManager.clearFocus()
                                }
                            )
                        }

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Address") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                // 2. Business Details (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Business Details",
                    subtitle = "Business related information",
                    icon = AppIcons.Business,
                    isExpanded = isBusinessDetailsExpanded,
                    onToggle = { isBusinessDetailsExpanded = !isBusinessDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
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
                            label = { Text("GSTIN (Optional)") },
                            leadingIcon = {
                                Icon(
                                    AppIcons.Receipt,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            placeholder = {
                                Text(
                                    "15-digit GSTIN",
                                    color = AppColors.inputPlaceholder
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                        GstinValidationFeedback(gstin, gstinValid, pan, stateInput, stateCode)

                        OutlinedTextField(
                            value = pan,
                            onValueChange = { pan = it.uppercase() },
                            label = { Text("PAN Number (Optional)") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                // 3. Financial Details (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Financial Details",
                    subtitle = "Accounts and billing info",
                    icon = AppIcons.Calculator,
                    isExpanded = isFinancialDetailsExpanded,
                    onToggle = { isFinancialDetailsExpanded = !isFinancialDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = creditLimitStr,
                            onValueChange = { creditLimitStr = filterDecimalInput(it) },
                            label = { Text("Credit Limit (Optional)") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        OutlinedTextField(
                            value = creditDaysStr,
                            onValueChange = { creditDaysStr = it.filter(Char::isDigit) },
                            label = { Text("Payment Terms / Credit Days") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = openingBalStr,
                                onValueChange = { openingBalStr = filterDecimalInput(it) },
                                label = { Text("Opening Balance") },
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
                                shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                            )

                            Row(
                                modifier = Modifier
                                    .weight(0.8f)
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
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

                // 4. Advanced Options (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Advanced Options",
                    subtitle = "Taxes, ledger and more",
                    icon = AppIcons.Settings,
                    isExpanded = isAdvancedOptionsExpanded,
                    onToggle = { isAdvancedOptionsExpanded = !isAdvancedOptionsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                            label = { Text("PIN Code") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                        if (pinLookupMessage.isNotBlank()) {
                            Text(
                                text = pinLookupMessage,
                                color = if (pinLookupSuccess) AppColors.success else AppColors.error,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedTextField(
                            value = city,
                            onValueChange = { newCity ->
                                city = newCity
                                val matched = resolveIndianStateInfo(newCity)
                                if (matched != null) {
                                    stateInput = matched.first
                                    stateCode = matched.second
                                }
                            },
                            label = { Text("City") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                // 5. Additional Details (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Additional Details",
                    subtitle = "Extra information",
                    icon = AppIcons.Description,
                    isExpanded = isAdditionalDetailsExpanded,
                    onToggle = { isAdditionalDetailsExpanded = !isAdditionalDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes (Optional)") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                if (showError) {
                    Text(
                        "Please fill in all mandatory (*) fields correctly.",
                        color = Color.Red,
                        fontSize = 12.sp
                    )
                }
            }

            // Fixed bottom CTA container pinned above soft keyboard
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.screenBg,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = saveAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_party_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.mangoPunch)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Create Party",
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
    if (embedded) {
        EditPartyFormBody(viewModel, party, modifier, isTablet, onDismiss)
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            EditPartyFormBody(viewModel, party, modifier, isTablet, onDismiss)
        }
    }
}

@Composable
private fun EditPartyFormBody(
    viewModel: AppViewModel,
    party: Party?,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    if (party == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Party not found", color = AppColors.textSecondary)
        }
        return
    }
    var name by remember(party.id) { mutableStateOf(party.name) }
    var type by remember(party.id) { mutableStateOf(party.type) }
    var phone by remember(party.id) { mutableStateOf(party.phone) }
    var email by remember(party.id) { mutableStateOf(party.email) }
    var address by remember(party.id) { mutableStateOf(party.address) }
    var pin by remember(party.id) { mutableStateOf(party.pin) }
    var city by remember(party.id) { mutableStateOf(party.city) }
    var stateInput by remember(party.id) { mutableStateOf(party.state) }
    var stateCode by remember(party.id) { mutableStateOf(party.stateCode) }
    var gstin by remember(party.id) { mutableStateOf(party.gstin.orEmpty()) }
    var gstinValid by remember { mutableStateOf<Boolean?>(null) }
    var pan by remember(party.id) { mutableStateOf(party.pan.orEmpty()) }
    var openingBalStr by remember(party.id) { mutableStateOf(party.openingBalance.toString()) }
    var balanceType by remember(party.id) { mutableStateOf(party.balanceType) }
    var creditLimitStr by remember(party.id) { mutableStateOf(party.creditLimit.toString()) }
    var creditDaysStr by remember(party.id) {
        mutableStateOf(party.creditDays.takeIf { it > 0 }?.toString().orEmpty())
    }
    var notes by remember(party.id) { mutableStateOf(party.notes) }

    var isBasicInfoExpanded by remember { mutableStateOf(true) }
    var isBusinessDetailsExpanded by remember { mutableStateOf(false) }
    var isFinancialDetailsExpanded by remember { mutableStateOf(false) }
    var isAdvancedOptionsExpanded by remember { mutableStateOf(false) }
    var isAdditionalDetailsExpanded by remember { mutableStateOf(false) }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var pinLookupMessage by remember(party.id) { mutableStateOf("") }
    var pinLookupSuccess by remember(party.id) { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    PinAutoFillEffect(
        pin = pin,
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

    val saveAction = {
        if (name.isBlank()) {
            showError = true
            Toast.makeText(context, "Party name is required", Toast.LENGTH_SHORT).show()
            isBasicInfoExpanded = true
        } else {
            viewModel.updateParty(
                party.copy(
                    name = name.trim(),
                    type = type,
                    phone = phone.trim(),
                    email = email.trim(),
                    address = address.trim(),
                    pin = pin.trim(),
                    city = city.trim(),
                    state = stateInput,
                    stateCode = stateCode,
                    gstin = gstin.trim().ifBlank { null },
                    pan = pan.trim().ifBlank { null },
                    openingBalance = openingBalStr.toDoubleOrNull() ?: 0.0,
                    balanceType = balanceType,
                    creditLimit = creditLimitStr.toDoubleOrNull() ?: 0.0,
                    creditDays = creditDaysStr.toIntOrNull() ?: 0,
                    notes = notes.trim()
                )
            ) {
                onDismiss()
            }
        }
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
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onDismiss
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Edit Party",
                        fontSize = if (isTablet) 24.sp else 20.sp,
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
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Type Selection Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Type:",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    val typeOptions =
                        listOf("CUSTOMER" to "Customer", "SUPPLIER" to "Supplier", "BOTH" to "Both")
                    typeOptions.forEach { (code, label) ->
                        val isSelected = type == code
                        Card(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clickable { type = code },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) AppColors.textPrimary else AppColors.cardBg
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
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else AppColors.textSecondary
                                )
                            }
                        }
                    }
                }

                // 1. Basic Information (Expanded by default)
                CollapsibleSectionCard(
                    title = "Basic Information",
                    subtitle = "Name and contact details",
                    icon = AppIcons.User,
                    isExpanded = isBasicInfoExpanded,
                    onToggle = { isBasicInfoExpanded = !isBasicInfoExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; if (it.isNotBlank()) showError = false },
                            label = { Text("Party Name *") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        val focusManager = LocalFocusManager.current
                        val stateSuggestions = remember(stateInput) {
                            if (stateInput.isBlank() || Utils.INDIAN_STATES.any {
                                    it.first.equals(
                                        stateInput,
                                        ignoreCase = true
                                    )
                                }) {
                                emptyList()
                            } else {
                                Utils.INDIAN_STATES.filter {
                                    it.first.contains(
                                        stateInput,
                                        ignoreCase = true
                                    )
                                }.take(5)
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = stateInput,
                                onValueChange = { input ->
                                    val matched = resolveIndianStateInfo(input)
                                    stateInput = input
                                    stateCode = matched?.second ?: ""
                                },
                                label = { Text("State") },
                                leadingIcon = {
                                    Icon(
                                        AppIcons.Map,
                                        contentDescription = null,
                                        tint = AppColors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp), colors = mavoInputColors(),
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
                            if (stateSuggestions.isNotEmpty()) {
                                DropdownMenu(
                                    expanded = true,
                                    onDismissRequest = {},
                                    properties = androidx.compose.ui.window.PopupProperties(
                                        focusable = false
                                    ),
                                    modifier = Modifier.fillMaxWidth(0.92f)
                                ) {
                                    stateSuggestions.forEach { suggestion ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    suggestion.first,
                                                    color = AppColors.textPrimary
                                                )
                                            },
                                            onClick = {
                                                stateInput = suggestion.first
                                                stateCode = suggestion.second
                                                focusManager.clearFocus()
                                            }
                                        )
                                    }
                                }
                            }
                            StateDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                onStateSelected = { pair ->
                                    stateInput = pair.first
                                    stateCode = pair.second
                                    dropdownExpanded = false
                                    focusManager.clearFocus()
                                }
                            )
                        }

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Address") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                // 2. Business Details (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Business Details",
                    subtitle = "Business related information",
                    icon = AppIcons.Business,
                    isExpanded = isBusinessDetailsExpanded,
                    onToggle = { isBusinessDetailsExpanded = !isBusinessDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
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
                            label = { Text("GSTIN (Optional)") },
                            leadingIcon = {
                                Icon(
                                    AppIcons.Receipt,
                                    contentDescription = null,
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            placeholder = {
                                Text(
                                    "15-digit GSTIN",
                                    color = AppColors.inputPlaceholder
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                        GstinValidationFeedback(gstin, gstinValid, pan, stateInput, stateCode)

                        OutlinedTextField(
                            value = pan,
                            onValueChange = { pan = it.uppercase() },
                            label = { Text("PAN Number (Optional)") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                // 3. Financial Details (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Financial Details",
                    subtitle = "Accounts and billing info",
                    icon = AppIcons.Calculator,
                    isExpanded = isFinancialDetailsExpanded,
                    onToggle = { isFinancialDetailsExpanded = !isFinancialDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = creditLimitStr,
                            onValueChange = { creditLimitStr = filterDecimalInput(it) },
                            label = { Text("Credit Limit (Optional)") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        OutlinedTextField(
                            value = creditDaysStr,
                            onValueChange = { creditDaysStr = it.filter(Char::isDigit) },
                            label = { Text("Payment Terms / Credit Days") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = openingBalStr,
                                onValueChange = { openingBalStr = filterDecimalInput(it) },
                                label = { Text("Opening Balance") },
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
                                shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                            )

                            Row(
                                modifier = Modifier
                                    .weight(0.8f)
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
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

                // 4. Advanced Options (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Advanced Options",
                    subtitle = "Taxes, ledger and more",
                    icon = AppIcons.Settings,
                    isExpanded = isAdvancedOptionsExpanded,
                    onToggle = { isAdvancedOptionsExpanded = !isAdvancedOptionsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                            label = { Text("PIN Code") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                        if (pinLookupMessage.isNotBlank()) {
                            Text(
                                text = pinLookupMessage,
                                color = if (pinLookupSuccess) AppColors.success else AppColors.error,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedTextField(
                            value = city,
                            onValueChange = { newCity ->
                                city = newCity
                                val matched = resolveIndianStateInfo(newCity)
                                if (matched != null) {
                                    stateInput = matched.first
                                    stateCode = matched.second
                                }
                            },
                            label = { Text("City") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                // 5. Additional Details (Collapsed by default)
                CollapsibleSectionCard(
                    title = "Additional Details",
                    subtitle = "Extra information",
                    icon = AppIcons.Description,
                    isExpanded = isAdditionalDetailsExpanded,
                    onToggle = { isAdditionalDetailsExpanded = !isAdditionalDetailsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes (Optional)") },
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
                            shape = RoundedCornerShape(12.dp), colors = mavoInputColors()
                        )
                    }
                }

                if (showError) {
                    Text(
                        "Please fill in all mandatory (*) fields correctly.",
                        color = Color.Red,
                        fontSize = 12.sp
                    )
                }
            }

            // Fixed bottom CTA container pinned above soft keyboard
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.screenBg,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = saveAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_party_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.mangoPunch)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Update Party",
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
            Spacer(modifier = Modifier.height(if (isTablet) 10.dp else 8.dp))
            Text(
                text = label,
                fontSize = if (isTablet) 16.sp else 12.sp,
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
    val parties by viewModel.parties.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()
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
                    .padding(horizontal = 20.dp, vertical = 12.dp)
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
                    fontSize = if (isTablet) 24.sp else 20.sp,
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
        if (party == null) {
            PartyDetailSkeleton(innerPadding = innerPadding, isTablet = isTablet)
        } else {
            val p = party!!
            val pName = p.name

            var headerVisible by remember { mutableStateOf(!com.mavo.app.ui.MotionSettings.immersive) }
            LaunchedEffect(Unit) { headerVisible = true }

            // Computes dynamic ledger flow statements (match by partyId so renamed
            // parties keep history; fall back to the legacy "Party: <name>" head)
            val matchedEntries = remember(ledgerEntries, p.id, pName) {
                ledgerEntries.filter { it.partyId == p.id || it.accountHead == "Party: $pName" }
                    .sortedBy { it.date }
            }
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
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            p.phone,
                                            fontSize = 15.sp,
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
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            p.email,
                                            fontSize = 15.sp,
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
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            p.gstin!!,
                                            fontSize = 15.sp,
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
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            partyLocation,
                                            fontSize = 15.sp,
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
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Outstanding Balance",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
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
                                            fontSize = 22.sp,
                                            color = color
                                        )
                                    }
                                }
                            }
                            PartyActionButton(
                                icon = AppIcons.Edit,
                                label = "Edit",
                                onClick = { showEditParty = true },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 20.dp, end = 20.dp),
                                showLabel = false
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PartyActionButton(
                        icon = AppIcons.Phone,
                        label = "Call",
                        onClick = {
                            if (p.phone.isBlank()) {
                                Toast.makeText(context, "No phone number saved", Toast.LENGTH_SHORT)
                                    .show()
                            } else {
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
                            }
                        },
                        isTablet = isTablet,
                        modifier = Modifier.weight(1f)
                    )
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
                                        finalOutstanding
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
                        viewModel.deleteParty(p.id)
                        onNavigateBack()
                    },
                    onDismiss = { showDeleteParty = false }
                )

                val tableFontSize = if (isTablet) 16.sp else 13.sp

                // Statement Header
                Text(
                    "LEDGER STATEMENT",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTablet) 19.sp else 16.sp,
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
                                .padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Text(
                                "Date",
                                fontSize = tableFontSize,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .padding(horizontal = 6.dp)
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
                                    .padding(horizontal = 6.dp)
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
                                    .padding(horizontal = 6.dp)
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
                                    .padding(horizontal = 6.dp)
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
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .imePadding(),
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
                                            .padding(horizontal = 12.dp, vertical = 14.dp)
                                    ) {
                                        Text(
                                            Utils.formatDate(row.entry.date),
                                            fontSize = tableFontSize,
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .padding(horizontal = 6.dp)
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
                                                .padding(horizontal = 6.dp)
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
                                                .padding(horizontal = 6.dp)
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
                                                .padding(horizontal = 6.dp)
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
                                                .padding(horizontal = 12.dp, vertical = 14.dp)
                                        ) {
                                            Text(
                                                "Opening Balance",
                                                fontSize = tableFontSize,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .weight(0.9f)
                                                    .padding(horizontal = 6.dp)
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
                                                    .padding(horizontal = 6.dp)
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
                                                    .padding(horizontal = 6.dp)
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
                                                    .padding(horizontal = 6.dp)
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
            .padding(start = 16.dp, end = 16.dp, bottom = 100.dp),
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
