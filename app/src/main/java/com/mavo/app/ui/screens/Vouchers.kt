package com.mavo.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.services.printInvoice
import com.mavo.app.services.shareInvoicePdf
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.EmptyState
import com.mavo.app.ui.HeaderCreateButton
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.OptionChipFlow
import com.mavo.app.ui.ScreenBorder
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.SegmentedTabs
import com.mavo.app.ui.Surface
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.UniversalSelectionController
import com.mavo.app.ui.UniversalSelectionIndicator
import com.mavo.app.ui.UniversalSelectionTopAppBar
import com.mavo.app.ui.VoucherDeleteSheet
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.premiumCombinedClickable
import com.mavo.app.ui.rememberDividerWidth
import com.mavo.app.ui.rememberTableExporter
import com.mavo.app.ui.saveDividerWidth
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * Dispatcher router for VouchersScreen.
 * Delegates to [VouchersScreenContent] in `screens/androidscreens/VouchersScreen.kt`.
 * Voucher creation lives in VoucherCreationScreen.kt; preview/print helpers in VoucherPreviewHelpers.kt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VouchersScreen(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    navigateToNewVoucher: (String?) -> Unit,
    navigateToNewVoucherType: (String) -> Unit = {},
    navigateToVoucherDetail: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop

    VouchersScreenContent(
        viewModel = viewModel,
        navigateToNewVoucher = navigateToNewVoucher,
        navigateToNewVoucherType = navigateToNewVoucherType,
        navigateToVoucherDetail = navigateToVoucherDetail,
        onNavigateBack = onNavigateBack,
        isTablet = isTablet
    )
}

/**
 * Scroll-direction decision for the shell chrome on this screen:
 * Scroll chrome collapsing disabled; bottom navigation and FAB stay at the bottom.
 */
internal fun nextVoucherChromeCollapsed(
    previousPosition: Int,
    newPosition: Int,
    firstItemIndex: Int,
    firstItemOffset: Int,
    currentlyCollapsed: Boolean
): Boolean = false

/**
 * Unified Android screen view for Vouchers (phone and tablet).
 * Adapts layout, type scale, and landscape two-pane detail/picker based on [isTablet].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VouchersScreenContent(
    viewModel: AppViewModel,
    navigateToNewVoucher: (String?) -> Unit,
    navigateToNewVoucherType: (String) -> Unit = {},
    navigateToVoucherDetail: (String) -> Unit,
    onNavigateBack: () -> Unit = {},
    isTablet: Boolean = false
) {
    val partySummariesReadState by viewModel.dashboardPartySummariesUiState.collectAsStateWithLifecycle()
    val partyNameById by viewModel.partyNameMap.collectAsStateWithLifecycle()
    // Delete-confirmation entry count is fetched on demand (SQL COUNT);
    // this screen must not subscribe to the full ledger list for it.
    var ledgerDeleteCount by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    var showTypePicker by rememberSaveable { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var appliedSortOption by remember { mutableStateOf("DEFAULT") }
    var pendingSortOption by remember { mutableStateOf("DEFAULT") }

    var showFilterSheet by remember { mutableStateOf(false) }
    var appliedFilterOption by remember { mutableStateOf("ALL") }
    var pendingFilterOption by remember { mutableStateOf("ALL") }

    val tabActive = com.mavo.app.ui.LocalTabActive.current
    val selectionController = remember { UniversalSelectionController() }
    LaunchedEffect(tabActive, selectionController.isSelectionActive) {
        if (tabActive) {
            viewModel.shellSelectionActive.value = selectionController.isSelectionActive
        }
    }
    BackHandler(enabled = tabActive && selectionController.isSelectionActive) {
        selectionController.exitSelection()
    }
    BackHandler(enabled = tabActive && showTypePicker) {
        showTypePicker = false
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.shellSelectionActive.value = false }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val exportSelectedVouchers =
        rememberTableExporter(context) { selectionController.exitSelection() }
    var deleteConfirmVoucherIds by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(deleteConfirmVoucherIds) {
        ledgerDeleteCount = if (deleteConfirmVoucherIds.isEmpty()) 0
        else viewModel.countLedgerEntriesForVouchers(deleteConfirmVoucherIds)
    }
    var statusTab by remember { mutableStateOf(0) }

    val statusFilter = when (statusTab) {
        1 -> "POSTED"
        2 -> "DRAFT"
        else -> ""
    }
    val typeFilter = if (appliedFilterOption == "ALL") "" else appliedFilterOption
    val usePagedVouchers = !selectionController.isSelectionActive &&
            (appliedSortOption == "DEFAULT" || appliedSortOption == "NEWEST_FIRST")
    var voucherLimit by remember(statusFilter, typeFilter) {
        mutableIntStateOf(AppViewModel.LIST_PAGE_SIZE)
    }
    val firstPageReadState by viewModel.vouchersFirstPageUiState.collectAsStateWithLifecycle()
    val isDefaultFirstPage = usePagedVouchers && statusFilter.isEmpty() &&
            typeFilter.isEmpty() && voucherLimit == AppViewModel.LIST_PAGE_SIZE
    val pagedVouchersFlow =
        remember(usePagedVouchers, isDefaultFirstPage, statusFilter, typeFilter, voucherLimit) {
            if (usePagedVouchers && !isDefaultFirstPage) {
                viewModel.observeVouchersPage(statusFilter, typeFilter, voucherLimit)
            } else {
                null
            }
        }
    val pagedVouchers by (pagedVouchersFlow?.collectAsStateWithLifecycle(initialValue = null)
        ?: remember { mutableStateOf<List<Voucher>?>(null) })
    val fullVouchersReadState by (if (!usePagedVouchers) viewModel.vouchersUiState.collectAsStateWithLifecycle()
    else remember { mutableStateOf<UiLoadState<List<Voucher>>>(UiLoadState.Empty(emptyList())) })
    // Retain the last displayed slice while a new filter/limit query runs so tabs
    // never flash unfiltered page 1 or blank rows mid-switch.
    var lastStableVouchers by remember { mutableStateOf<List<Voucher>?>(null) }
    val vouchersReadState: UiLoadState<List<Voucher>> = when {
        isDefaultFirstPage -> firstPageReadState
        usePagedVouchers -> pagedVouchers?.let {
            if (it.isEmpty()) UiLoadState.Empty(it) else UiLoadState.Content(it)
        } ?: lastStableVouchers?.let {
            if (it.isEmpty()) UiLoadState.Empty(it) else UiLoadState.Content(it)
        } ?: firstPageReadState

        else -> fullVouchersReadState
    }
    val vouchers = vouchersReadState.valueOrEmpty()
    LaunchedEffect(vouchersReadState) {
        if (vouchersReadState is UiLoadState.Content || vouchersReadState is UiLoadState.Empty) {
            lastStableVouchers = vouchersReadState.valueOrEmpty()
        }
    }
    val cachedVoucherError = (vouchersReadState as? UiLoadState.Error<*>)?.hasCachedValue == true
    val hasMoreVouchers = usePagedVouchers && vouchers.size >= voucherLimit

    val filteredVouchers by remember(vouchers, appliedFilterOption, usePagedVouchers) {
        derivedStateOf {
            if (usePagedVouchers || appliedFilterOption == "ALL") {
                vouchers
            } else {
                vouchers.filter { it.type == appliedFilterOption }
            }
        }
    }

    val displayedVouchers by remember(
        filteredVouchers,
        appliedSortOption,
        partyNameById,
        statusTab,
        usePagedVouchers
    ) {
        derivedStateOf {
            if (usePagedVouchers) {
                filteredVouchers
            } else {
                val byStatus = when (statusTab) {
                    1 -> filteredVouchers.filter { it.status == "POSTED" }
                    2 -> filteredVouchers.filter { it.status == "DRAFT" }
                    else -> filteredVouchers
                }
                applyVoucherSorting(byStatus, appliedSortOption, partyNameById)
            }
        }
    }

    val groupedVouchers by remember(displayedVouchers) {
        derivedStateOf {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val yesterday = today.minusDays(1)
            displayedVouchers.groupBy { voucher ->
                formatChronologicalHeader(voucher.date, zone, today, yesterday)
            }
        }
    }

    var selectedVoucherId by remember { mutableStateOf<String?>(null) }
    val voucherListState = rememberLazyListState()
    val shouldLoadMoreVouchers by remember(hasMoreVouchers) {
        derivedStateOf {
            if (!hasMoreVouchers) return@derivedStateOf false
            val layoutInfo = voucherListState.layoutInfo
            val lastVisible =
                layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= (layoutInfo.totalItemsCount - 10).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMoreVouchers) {
        if (shouldLoadMoreVouchers) {
            voucherLimit += AppViewModel.LIST_PAGE_SIZE
        }
    }

    val vouchersConfig = LocalConfiguration.current
    val isLandscapeWindow = vouchersConfig.screenWidthDp > vouchersConfig.screenHeightDp
    val isTwoPane = isTablet && isLandscapeWindow

    LaunchedEffect(displayedVouchers, selectedVoucherId, isTablet) {
        if (!isTablet) return@LaunchedEffect
        // Landscape detail pane stays empty until the user taps a voucher;
        // only clear a selection that was filtered out.
        if (selectedVoucherId != null && displayedVouchers.none { it.id == selectedVoucherId }) {
            selectedVoucherId = null
        }
    }

    if (showFilterSheet) {
        VoucherOptionDialog(
            title = "Filter vouchers",
            options = voucherFilterOptions.map { it.value to it.label },
            selectedValue = pendingFilterOption,
            onSelect = { pendingFilterOption = it },
            onDismiss = { showFilterSheet = false },
            onApply = {
                appliedFilterOption = pendingFilterOption
                showFilterSheet = false
            }
        )
    }

    if (showSortSheet) {
        VoucherOptionDialog(
            title = "Sort vouchers",
            options = voucherSortOptions.map { it.value to it.label },
            selectedValue = pendingSortOption,
            onSelect = { pendingSortOption = it },
            onDismiss = { showSortSheet = false },
            onApply = {
                appliedSortOption = pendingSortOption
                showSortSheet = false
            }
        )
    }

    var voucherMasterWidthDp by rememberDividerWidth(
        "vouchers_master",
        (vouchersConfig.screenWidthDp * 0.46f).coerceIn(340f, 560f)
    )

    val voucherListPane: @Composable () -> Unit = {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (selectionController.isSelectionActive) {
                    UniversalSelectionTopAppBar(
                        controller = selectionController,
                        visibleItemCount = displayedVouchers.size,
                        onClose = { selectionController.exitSelection() },
                        onSelectAll = { selectionController.toggleSelectAll(displayedVouchers.map { it.id }) },
                        onDelete = {
                            deleteConfirmVoucherIds =
                                selectionController.selectedIdsSnapshot().toList()
                        },
                        onExport = {
                            val ids = selectionController.selectedIdsSnapshot()
                            val rows = vouchers.filter { it.id in ids }.map { v ->
                                listOf(
                                    v.voucherNo,
                                    v.type,
                                    v.partyId?.let { pid -> partyNameById[pid] }
                                        ?: "Cash / Bank Account",
                                    LocalDate.ofInstant(
                                        Instant.ofEpochMilli(v.date),
                                        ZoneId.systemDefault()
                                    ).toString(),
                                    String.format(Locale.US, "%.2f", v.netAmount),
                                    v.status
                                )
                            }
                            exportSelectedVouchers(
                                "vouchers_export_${System.currentTimeMillis()}",
                                "Vouchers",
                                listOf("voucher_no", "type", "party", "date", "amount", "status"),
                                rows
                            )
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 16.dp),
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
                            text = "Vouchers",
                            fontSize = if (isTablet) 25.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        if (isTwoPane) {
                            Spacer(modifier = Modifier.weight(1f))
                            HeaderCreateButton(
                                onClick = { showTypePicker = true },
                                contentDescription = "New Voucher",
                                testTag = "add_voucher_fab"
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (isTablet) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                        .padding(innerPadding)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    SegmentedTabs(
                        options = listOf("All", "Posted", "Drafts"),
                        selectedIndex = statusTab,
                        onSelect = { statusTab = it },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        fontSize = if (isLandscapeWindow) 13.sp else 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    VoucherFilterSortRow(
                        appliedFilterOption = appliedFilterOption,
                        appliedSortOption = appliedSortOption,
                        isTablet = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        onOpenFilter = {
                            pendingFilterOption = appliedFilterOption
                            showFilterSheet = true
                        },
                        onOpenSort = {
                            pendingSortOption = appliedSortOption
                            showSortSheet = true
                        }
                    )
                    if (selectionController.isSelectionActive) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val visibleVoucherIds = displayedVouchers.map { it.id }
                        VoucherSelectionToggleRow(
                            isAllSelected = selectionController.isAllSelected(visibleVoucherIds),
                            onToggle = { selectionController.toggleSelectAll(visibleVoucherIds) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = ScreenBorder)
                    Spacer(modifier = Modifier.height(16.dp))
                    if (partySummariesReadState is UiLoadState.Error) {
                        UiLoadStateNotice(partySummariesReadState, viewModel::retryFailedReads)
                    }
                    if (cachedVoucherError) {
                        UiLoadStateNotice(vouchersReadState, viewModel::retryFailedReads)
                    }

                    if (vouchersReadState.blocksContent()) {
                        UiLoadStateNotice(
                            state = vouchersReadState,
                            onRetry = viewModel::retryFailedReads,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp)
                        )
                    } else if (vouchers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyState(
                                icon = AppIcons.ReceiptLong,
                                title = "No vouchers yet",
                                message = "Tap + to create your first voucher"
                            )
                        }
                    } else if (displayedVouchers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            VoucherEmptySearchCard()
                        }
                    } else {
                        LazyColumn(
                            state = voucherListState,
                            contentPadding = PaddingValues(
                                start = 24.dp,
                                end = 24.dp,
                                top = 8.dp,
                                bottom = 96.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            voucherGroupedListItems(
                                groupedVouchers = groupedVouchers,
                                partyNameById = partyNameById,
                                selectionController = selectionController,
                                isTablet = true,
                                isTwoPane = isTwoPane,
                                selectedVoucherId = selectedVoucherId,
                                onRowClick = { voucher ->
                                    if (selectionController.isSelectionActive) {
                                        selectionController.toggleSelection(voucher.id)
                                    } else if (isLandscapeWindow) {
                                        showTypePicker = false
                                        selectedVoucherId = voucher.id
                                    } else {
                                        navigateToVoucherDetail(voucher.id)
                                    }
                                },
                                onRowLongClick = { voucher ->
                                    selectionController.enterSelection(
                                        voucher.id
                                    )
                                }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = voucherListState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 120.dp
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                        .padding(innerPadding)
                ) {
                    item(key = "segmented_tabs") {
                        Spacer(modifier = Modifier.height(16.dp))
                        SegmentedTabs(
                            options = listOf("All", "Posted", "Drafts"),
                            selectedIndex = statusTab,
                            onSelect = { statusTab = it },
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 13.sp
                        )
                    }

                    item(key = "filter_sort_row") {
                        Spacer(modifier = Modifier.height(16.dp))
                        VoucherFilterSortRow(
                            appliedFilterOption = appliedFilterOption,
                            appliedSortOption = appliedSortOption,
                            isTablet = false,
                            modifier = Modifier.fillMaxWidth(),
                            onOpenFilter = {
                                pendingFilterOption = appliedFilterOption
                                showFilterSheet = true
                            },
                            onOpenSort = {
                                pendingSortOption = appliedSortOption
                                showSortSheet = true
                            }
                        )
                    }

                    if (selectionController.isSelectionActive) {
                        item(key = "selection_toggle_row") {
                            Spacer(modifier = Modifier.height(16.dp))
                            val visibleVoucherIds = displayedVouchers.map { it.id }
                            VoucherSelectionToggleRow(
                                isAllSelected = selectionController.isAllSelected(visibleVoucherIds),
                                onToggle = { selectionController.toggleSelectAll(visibleVoucherIds) },
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }

                    item(key = "divider_and_notices") {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = ScreenBorder)
                        Spacer(modifier = Modifier.height(16.dp))
                        if (partySummariesReadState is UiLoadState.Error) {
                            UiLoadStateNotice(partySummariesReadState, viewModel::retryFailedReads)
                        }
                        if (cachedVoucherError) {
                            UiLoadStateNotice(vouchersReadState, viewModel::retryFailedReads)
                        }
                    }

                    if (vouchersReadState.blocksContent()) {
                        item(key = "voucher_blocks_notice") {
                            UiLoadStateNotice(
                                state = vouchersReadState,
                                onRetry = viewModel::retryFailedReads,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if (vouchers.isEmpty()) {
                        item(key = "empty_vouchers") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyState(
                                    icon = AppIcons.ReceiptLong,
                                    title = "No vouchers yet",
                                    message = "Tap + to create your first voucher"
                                )
                            }
                        }
                    } else if (displayedVouchers.isEmpty()) {
                        item(key = "empty_filtered_vouchers") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                VoucherEmptySearchCard()
                            }
                        }
                    } else {
                        voucherGroupedListItems(
                            groupedVouchers = groupedVouchers,
                            partyNameById = partyNameById,
                            selectionController = selectionController,
                            isTablet = false,
                            isTwoPane = false,
                            selectedVoucherId = selectedVoucherId,
                            onRowClick = { voucher ->
                                if (selectionController.isSelectionActive) {
                                    selectionController.toggleSelection(voucher.id)
                                } else {
                                    navigateToVoucherDetail(voucher.id)
                                }
                            },
                            onRowLongClick = { voucher -> selectionController.enterSelection(voucher.id) }
                        )
                    }
                }
            }
        }
    }

    if (isTwoPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(voucherMasterWidthDp.dp)
                    .fillMaxHeight()
            ) {
                voucherListPane()
            }
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                saveDividerWidth(context, "vouchers_master", voucherMasterWidthDp)
                            }
                        ) { change, drag ->
                            change.consume()
                            voucherMasterWidthDp =
                                (voucherMasterWidthDp + drag).coerceIn(300f, 620f)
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(8.dp)
            ) {
                val selectedId = selectedVoucherId
                if (showTypePicker) {
                    VoucherTypePickerPane(
                        onTypeSelected = { code ->
                            // Keep showTypePicker=true (saveable): back from
                            // the create flow restores the picker pane.
                            navigateToNewVoucherType(code)
                        },
                        onBack = { showTypePicker = false }
                    )
                } else if (selectedId != null) {
                    VoucherDetailScreen(
                        viewModel = viewModel,
                        voucherId = selectedId,
                        onBack = { selectedVoucherId = null },
                        onEdit = { navigateToNewVoucher(selectedId) },
                        onOpenInvoice = { navigateToVoucherDetail(selectedId) }
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No voucher selected",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Select a voucher to see its details here.",
                                fontSize = 16.sp,
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    } else {
        voucherListPane()
    }

    VoucherDeleteSheet(
        visible = deleteConfirmVoucherIds.isNotEmpty(),
        count = deleteConfirmVoucherIds.size,
        totalValue = vouchers.filter { it.id in deleteConfirmVoucherIds }.sumOf { it.netAmount },
        ledgerEntryCount = ledgerDeleteCount,
        onConfirm = {
            val ids = deleteConfirmVoucherIds
            val deleteCount = ids.size
            deleteConfirmVoucherIds = emptyList()
            viewModel.deleteVouchersBatch(ids) { deletedCountDone, failures ->
                selectionController.exitSelection()
                coroutineScope.launch {
                    val message = when {
                        failures.isNotEmpty() && deletedCountDone == 0 -> failures.first()
                        failures.isNotEmpty() -> "Deleted $deletedCountDone; ${failures.size} failed: ${failures.first()}"
                        deleteCount == 1 -> "Voucher deleted."
                        else -> "$deleteCount vouchers deleted."
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        },
        onDismiss = { deleteConfirmVoucherIds = emptyList() }
    )
}

@Composable
private fun VoucherOptionDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {},
        title = {
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OptionChipFlow(
                    options = options,
                    selectedValue = selectedValue,
                    onSelect = onSelect
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            "Cancel",
                            color = AppColors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onApply) { Text("Apply") }
                }
            }
        },
        containerColor = AppColors.cardBg,
        textContentColor = AppColors.textPrimary,
        titleContentColor = AppColors.textPrimary
    )
}

@Composable
private fun VoucherFilterSortRow(
    appliedFilterOption: String,
    appliedSortOption: String,
    isTablet: Boolean,
    modifier: Modifier = Modifier,
    onOpenFilter: () -> Unit,
    onOpenSort: () -> Unit
) {
    val iconSize = if (isTablet) 24.dp else 20.dp
    val iconGap = if (isTablet) 10.dp else 8.dp
    val textSize = if (isTablet) 17.sp else 15.sp

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onOpenFilter)
        ) {
            Icon(
                imageVector = AppIcons.Filter,
                contentDescription = "Filter",
                tint = AppColors.textSecondary,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.width(iconGap))
            Text(
                text = if (appliedFilterOption == "ALL") {
                    "Filter \u00B7 All"
                } else {
                    "Filter \u00B7 ${voucherFilterLabel(appliedFilterOption)}"
                },
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                color = AppColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onOpenSort)
        ) {
            Icon(
                imageVector = AppIcons.Sort,
                contentDescription = "Sort",
                tint = AppColors.textSecondary,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.width(iconGap))
            Text(
                text = if (appliedSortOption == "DEFAULT") {
                    "Sort \u00B7 Date"
                } else {
                    "Sort \u00B7 ${voucherSortLabel(appliedSortOption)}"
                },
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                color = AppColors.textPrimary
            )
        }
    }
}

@Composable
private fun VoucherSelectionToggleRow(
    isAllSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        UniversalSelectionIndicator(isSelected = isAllSelected)
        Text(
            text = if (isAllSelected) "Deselect all" else "Select all",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.textPrimary
        )
    }
}

// Flat empty state: a card here added no grouping or interaction — the
// message itself stays centered (short standalone message, correct use).
@Composable
private fun VoucherEmptySearchCard() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Icon(
            imageVector = AppIcons.Search,
            contentDescription = null,
            tint = AppColors.textTertiary,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "No vouchers found.",
            color = AppColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Try adjusting your filters.",
            color = AppColors.textSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

private fun LazyListScope.voucherGroupedListItems(
    groupedVouchers: Map<String, List<Voucher>>,
    partyNameById: Map<String, String>,
    selectionController: UniversalSelectionController,
    isTablet: Boolean,
    isTwoPane: Boolean,
    selectedVoucherId: String?,
    onRowClick: (Voucher) -> Unit,
    onRowLongClick: (Voucher) -> Unit
) {
    val cardRadius = 24.dp
    val fullShape = RoundedCornerShape(cardRadius)
    val topShape = RoundedCornerShape(topStart = cardRadius, topEnd = cardRadius)
    val bottomShape = RoundedCornerShape(bottomStart = cardRadius, bottomEnd = cardRadius)
    val midShape = RoundedCornerShape(0.dp)
    groupedVouchers.forEach { (headerTitle, vouchersInGroup) ->
        item(key = "header_$headerTitle") {
            Text(
                text = headerTitle,
                fontSize = if (isTablet) 16.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textSecondary,
                modifier = Modifier
                    .padding(
                        start = 8.dp,
                        top = if (isTablet) 16.dp else 8.dp,
                        bottom = if (isTablet) 8.dp else 8.dp
                    )
            )
        }

        items(
            count = vouchersInGroup.size,
            key = { index -> vouchersInGroup[index].id }
        ) { index ->
            val voucher = vouchersInGroup[index]
            val rowShape = when {
                vouchersInGroup.size == 1 -> fullShape
                index == 0 -> topShape
                index == vouchersInGroup.lastIndex -> bottomShape
                else -> midShape
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.cardBg, rowShape)
                    .clip(rowShape)
            ) {
                VoucherListRow(
                    voucher = voucher,
                    partyName = voucher.partyId?.let { partyNameById[it] } ?: "Cash / Bank Account",
                    selected = if (isTwoPane && !selectionController.isSelectionActive) {
                        selectedVoucherId == voucher.id
                    } else {
                        selectionController.isSelected(voucher.id)
                    },
                    selectionActive = selectionController.isSelectionActive,
                    isTablet = isTablet,
                    onClick = { onRowClick(voucher) },
                    onLongClick = { onRowLongClick(voucher) }
                )
                if (index < vouchersInGroup.lastIndex) {
                    HorizontalDivider(
                        color = if (isTablet) AppColors.border.copy(alpha = 0.4f) else AppColors.divider,
                        thickness = if (isTablet) 0.8.dp else 1.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Type picker shown in the right pane when the Vouchers header + is tapped
 * in landscape two-pane. Picking a type opens the full-screen create flow
 * (60/40) with that type preselected; from Dashboard it stays full-screen.
 */
@Composable
private fun VoucherTypePickerPane(
    onTypeSelected: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val tiles = remember(query) {
        val all = orderedVoucherTypeTiles()
        if (query.isBlank()) all else {
            val q = query.lowercase().trim()
            all.filter {
                it.title.lowercase().contains(q) ||
                        it.description.lowercase().contains(q) ||
                        it.key.lowercase().contains(q)
            }
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onBack,
                size = 56
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "Create new entries",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search voucher types...",
                shape = RoundedCornerShape(32.dp)
            )
        }
        if (tiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching voucher types found",
                    fontSize = 13.sp,
                    color = AppColors.textTertiary
                )
            }
        } else {
            val typeTilesGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
            LazyVerticalGrid(
                state = typeTilesGridState,
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalFadeEdges(typeTilesGridState),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(tiles.size) { index ->
                    val type = tiles[index]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onTypeSelected(type.key) }
                            .padding(vertical = 16.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            type.icon,
                            contentDescription = type.title,
                            tint = AppColors.textPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            type.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// SimpleDateFormat construction parses the pattern + builds a calendar per
// call, and the list grouping called this once per voucher. Reuse instances
// per thread (grouping/renders run on the main thread; thread-local keeps
// any background caller safe too - SimpleDateFormat is not thread-safe).
private val headerDayFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("d MMMM", Locale.ENGLISH)
}
private val headerFullFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH)
}
private val voucherTimeFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("h:mm a", Locale.ENGLISH)
}

private fun formatChronologicalHeader(
    timestamp: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone),
    yesterday: LocalDate = today.minusDays(1)
): String {
    val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    return when {
        date == today -> "Today"
        date == yesterday -> "Yesterday"
        date.year == today.year -> headerDayFormatter.get().format(Date(timestamp))
        else -> headerFullFormatter.get().format(Date(timestamp))
    }
}

private fun voucherTime(timestamp: Long): String =
    voucherTimeFormatter.get().format(Date(timestamp)).lowercase()

private fun voucherTypeIcon(type: String): ImageVector = when (type) {
    "QUOTATION", "INQUIRY" -> AppIcons.RequestQuote
    "SALES_ORDER", "REJECTION_NOTE" -> AppIcons.ArrowsLeftRight
    "DELIVERY_CHALLAN" -> AppIcons.Truck
    "SALE" -> AppIcons.ReceiptLong
    "CREDIT_NOTE", "DEBIT_NOTE" -> AppIcons.Description
    "PURCHASE_ORDER", "PURCHASE", "GOODS_RECEIPT_NOTE" -> AppIcons.Store
    "RECEIPT", "INCOME", "PETTY_CASH" -> AppIcons.Money
    "PAYMENT" -> AppIcons.Card
    "EXPENSE" -> AppIcons.Items
    "JOURNAL" -> AppIcons.Edit
    else -> AppIcons.ReceiptLong
}

@Composable
private fun VoucherListRow(
    voucher: Voucher,
    partyName: String,
    selected: Boolean,
    selectionActive: Boolean = false,
    isTablet: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val typeIcon = remember(voucher.type) { voucherTypeIcon(voucher.type) }
    val subtitle = remember(voucher.type, voucher.voucherNo) {
        "${voucherTypeLabel(voucher.type)} \u00B7 ${voucher.voucherNo}"
    }
    val amountText = remember(voucher.netAmount) { Utils.formatIndianCurrency(voucher.netAmount) }
    val timeText = remember(voucher.date) { voucherTime(voucher.date) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) AppColors.primary.copy(alpha = 0.08f) else Color.Transparent)
            .premiumCombinedClickable(
                animatePress = false,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(
                horizontal = if (isTablet) 24.dp else 16.dp,
                vertical = if (isTablet) 24.dp else 16.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionActive) {
            UniversalSelectionIndicator(isSelected = selected)
            Spacer(modifier = Modifier.width(16.dp))
        }

        Box(
            modifier = Modifier
                .size(if (isTablet) 48.dp else 36.dp)
                .clip(CircleShape)
                .background(AppColors.border.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = typeIcon,
                contentDescription = null,
                modifier = Modifier.size(if (isTablet) 24.dp else 18.dp),
                tint = AppColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = partyName,
                    fontSize = if (isTablet) 20.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (voucher.status == "DRAFT") {
                    Spacer(modifier = Modifier.width(8.dp))
                    DashedBadge(text = "DRAFT")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                fontSize = if (isTablet) 13.sp else 13.sp,
                color = AppColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                fontSize = if (isTablet) 20.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = timeText,
                fontSize = if (isTablet) 13.sp else 10.sp,
                color = AppColors.textTertiary
            )
        }
    }
}

@Composable
private fun DashedBadge(text: String) {
    Box {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = AppColors.textTertiary,
                cornerRadius = CornerRadius(size.height / 2f),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = AppColors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}

// Share and Print render the PDF and act on it directly; PDF opens the
// invoice preview (Save As / zoom / convert actions live there).
@Composable
fun VoucherDetailScreen(
    viewModel: AppViewModel,
    voucherId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenInvoice: () -> Unit
) {
    val voucherState by androidx.compose.runtime.produceState<Pair<Boolean, Voucher?>>(
        initialValue = false to null,
        key1 = voucherId
    ) {
        value = true to viewModel.getVoucherByIdSync(voucherId)
    }
    val voucherLoaded = voucherState.first
    val voucher = voucherState.second
    val party by androidx.compose.runtime.produceState<com.mavo.app.data.Party?>(
        initialValue = null,
        key1 = voucher?.partyId
    ) {
        value = voucher?.partyId?.let { viewModel.getPartyByIdSync(it) }
    }
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val itemsFlow = remember(voucherId) { viewModel.getItemsForVoucher(voucherId) }
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var showDeleteSheet by remember { mutableStateOf(false) }
    var ledgerDeleteCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(showDeleteSheet, voucherId) {
        ledgerDeleteCount = if (showDeleteSheet)
            viewModel.countLedgerEntriesForVouchers(listOf(voucherId)) else 0
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun runPdfDocumentAction(action: (InvoiceGenerator.InvoiceRenderBundle, java.io.File) -> Unit) {
        scope.launch {
            val bundle = viewModel.getInvoiceRenderBundle(voucherId)
            if (bundle == null) {
                Toast.makeText(context, "Failed to load invoice data", Toast.LENGTH_LONG).show()
                return@launch
            }
            runCatching {
                val pdfFile = InvoiceGenerator.renderBundleToPdf(context, bundle)
                action(bundle, pdfFile)
            }.onFailure {
                Toast.makeText(context, it.message ?: "Invoice action failed", Toast.LENGTH_LONG)
                    .show()
            }
        }
    }

    if (!voucherLoaded) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    if (voucher == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            DetailHeader(title = "", onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = AppIcons.ClipboardText,
                    title = "Voucher not found",
                    message = "It may have been deleted."
                )
            }
        }
        return
    }

    Scaffold(
        modifier = Modifier,
        containerColor = Color.Transparent,
        topBar = {
            DetailHeader(
                title = voucherTypeLabel(voucher.type),
                onBack = onBack
            )
        },
        bottomBar = {
            Column(modifier = Modifier.background(AppColors.cardBg)) {
                HorizontalDivider(color = AppColors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailAction(
                        icon = AppIcons.Edit,
                        label = "Edit",
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    )
                    DetailAction(
                        icon = AppIcons.Share,
                        label = "Share",
                        onClick = {
                            runPdfDocumentAction { _, pdfFile ->
                                shareInvoicePdf(
                                    context,
                                    pdfFile
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DetailAction(
                        icon = AppIcons.FilePdf,
                        label = "PDF",
                        onClick = onOpenInvoice,
                        modifier = Modifier.weight(1f)
                    )
                    DetailAction(
                        icon = AppIcons.Print,
                        label = "Print",
                        onClick = {
                            runPdfDocumentAction { bundle, pdfFile ->
                                printInvoice(
                                    context,
                                    pdfFile,
                                    bundle.document.invoiceNumber
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DetailAction(
                        icon = AppIcons.Delete,
                        label = "Delete",
                        onClick = { showDeleteSheet = true },
                        modifier = Modifier.weight(1f),
                        accent = true
                    )
                }
            }
        }
    ) { innerPadding ->
        val detailScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(detailScroll)
                .verticalFadeEdges(detailScroll)
                .padding(horizontal = 16.dp)
        ) {
            // Ticket preview (same as the create-flow Review ticket) with
            // the extra details carried inside it, below the tear line.
            Spacer(modifier = Modifier.height(16.dp))
            val extraDetails = buildList {
                add("Status" to if (voucher.status == "DRAFT") "Draft" else "Posted")
                party?.gstin?.takeIf { it.isNotBlank() }?.let { add("Party GSTIN" to it) }
                val partyAddress = listOfNotNull(
                    party?.address?.takeIf { it.isNotBlank() },
                    party?.city?.takeIf { it.isNotBlank() },
                    party?.state?.takeIf { it.isNotBlank() }
                ).joinToString(", ")
                if (partyAddress.isNotBlank()) add("Party Address" to partyAddress)
                profile?.gstin?.takeIf { it.isNotBlank() }?.let { add("Business GSTIN" to it) }
                if (voucher.paymentMode.isNotBlank()) add("Payment Mode" to voucher.paymentMode)
                if (voucher.roundOff != 0.0) {
                    add("Round Off" to Utils.formatIndianCurrency(voucher.roundOff))
                }
                if (voucher.transporterName.isNotBlank()) add("Transporter" to voucher.transporterName)
                if (voucher.vehicleNo.isNotBlank()) add("Vehicle No." to voucher.vehicleNo)
                if (voucher.lrNo.isNotBlank()) add("LR No." to voucher.lrNo)
                if (voucher.destination.isNotBlank()) add("Destination" to voucher.destination)
                if (voucher.transportGstin.isNotBlank()) add("Transporter GSTIN" to voucher.transportGstin)
            }
            VoucherTicketPreview(
                profile = profile,
                party = party,
                voucherNo = voucher.voucherNo,
                voucherDate = voucher.date,
                lineItems = items,
                additionalCharges = InvoiceGenerator.parseAdditionalCharges(voucher.additionalChargesJson),
                taxableAmount = voucher.taxableAmount,
                cgst = voucher.cgst,
                sgst = voucher.sgst,
                igst = voucher.igst,
                netAmount = voucher.netAmount,
                selectedType = voucher.type,
                narration = voucher.narration.orEmpty(),
                extraDetails = extraDetails
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    VoucherDeleteSheet(
        visible = showDeleteSheet,
        count = 1,
        totalValue = voucher.netAmount,
        ledgerEntryCount = ledgerDeleteCount,
        onConfirm = {
            showDeleteSheet = false
            scope.launch {
                viewModel.deleteVoucherAndAwait(voucher.id).fold(
                    onSuccess = { onBack() },
                    onFailure = { error ->
                        Toast.makeText(
                            context,
                            error.message ?: "Could not delete voucher",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        },
        onDismiss = { showDeleteSheet = false }
    )
}

@Composable
private fun DetailHeader(
    title: String,
    onBack: () -> Unit
) {
    // Same chrome as the Vouchers/Parties headers: no strip background
    // (only the back button carries its own circle background), and a
    // heading-sized title optically centered in the row.
    val isTablet = LocalUseTabletScreens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        CircleIconButton(
            icon = AppIcons.Back,
            contentDescription = "Back",
            onClick = onBack,
            size = if (isTablet) 56 else 48
        )
        Text(
            text = title,
            fontSize = if (isTablet) 25.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun DetailAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Surface.sectionHeaderBg)
                .border(1.dp, Surface.cardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) AppColors.error else AppColors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (accent) AppColors.error else AppColors.textSecondary
        )
    }
}

val defaultIncomeCategories = listOf(
    "Sales Commission", "Interest Received", "Rental Income", "Freelance Services",
    "Consulting Fees", "Investment Returns", "Grants", "Donations",
    "Refunds Received", "Other Income"
)

val defaultExpenseCategories = listOf(
    "Rent", "Electricity", "Water", "Telephone", "Internet",
    "Staff Salary", "Transport", "Packaging", "Maintenance",
    "Office Supplies", "Advertising", "Insurance", "Bank Charges",
    "Miscellaneous", "Other"
)

val incomeCategories: List<String> get() = defaultIncomeCategories
val expenseCategories: List<String> get() = defaultExpenseCategories

data class VoucherTypeCardData(
    val key: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color
)

data class VoucherTabGroup(
    val name: String,
    val icon: ImageVector,
    val types: List<VoucherTypeCardData>
)

data class VoucherSortOption(val value: String, val label: String)

internal val voucherSortOptions = listOf(
    VoucherSortOption("DEFAULT", "Default order"),
    VoucherSortOption("NEWEST_FIRST", "Newest First"),
    VoucherSortOption("OLDEST_FIRST", "Oldest First"),
    VoucherSortOption("HIGHEST_AMOUNT", "Highest Amount"),
    VoucherSortOption("LOWEST_AMOUNT", "Lowest Amount"),
    VoucherSortOption("VOUCHER_NUMBER", "Voucher Number"),
    VoucherSortOption("PARTY_NAME_AZ", "Party Name (A\u2013Z)"),
    VoucherSortOption("PARTY_NAME_ZA", "Party Name (Z\u2013A)")
)

internal fun voucherSortLabel(sortOption: String): String =
    voucherSortOptions.firstOrNull { it.value == sortOption }?.label ?: "Default order"

fun voucherTypeLabel(type: String): String = when (type) {
    "SALE" -> "Tax Invoice"
    "PURCHASE" -> "Purchase Invoice"
    "RECEIPT" -> "Receipt"
    "PAYMENT" -> "Payment"
    "JOURNAL" -> "Journal"
    "SALE_RETURN" -> "Sales Return"
    "PURCHASE_RETURN" -> "Purchase Return"
    "BILLS_RECEIVABLE" -> "Bills Receivable"
    "BILLS_PAYABLE" -> "Bills Payable"
    "DEBIT_NOTE" -> "Debit Note"
    "CREDIT_NOTE" -> "Credit Note"
    "QUOTATION" -> "Quotation"
    "DELIVERY_CHALLAN" -> "Delivery Challan"
    "INCOME" -> "Income"
    "EXPENSE" -> "Expense"
    "INQUIRY" -> "Inquiry / RFQ"
    "SALES_ORDER" -> "Sales Order"
    "PURCHASE_ORDER" -> "Purchase Order"
    "GOODS_RECEIPT_NOTE" -> "Goods Receipt Note"
    "MATERIAL_NOTE" -> "Material In/Out"
    "REJECTION_NOTE" -> "Rejection In/Out"
    "PETTY_CASH" -> "Petty Cash"
    "PROFORMA" -> "Proforma Invoice"
    else -> type.replace('_', ' ')
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}

fun voucherBadgeColor(type: String): Color = when (type) {
    "SALE", "RECEIPT", "INCOME", "BILLS_RECEIVABLE" -> AppColors.success
    "PURCHASE", "PAYMENT", "EXPENSE", "BILLS_PAYABLE" -> AppColors.error
    "QUOTATION", "SALES_ORDER", "PURCHASE_ORDER", "PROFORMA", "INQUIRY" -> AppColors.warning
    "SALE_RETURN", "PURCHASE_RETURN", "CREDIT_NOTE", "DEBIT_NOTE", "REJECTION_NOTE", "JOURNAL" -> AppColors.primaryText

    "DELIVERY_CHALLAN", "GOODS_RECEIPT_NOTE", "MATERIAL_NOTE" -> AppColors.badgePaymentText
    "PETTY_CASH" -> AppColors.primaryText
    else -> AppColors.primaryText
}

fun applyVoucherSorting(
    vouchers: List<Voucher>,
    sortOption: String,
    partyNameById: Map<String, String>
): List<Voucher> = when (sortOption) {
    "NEWEST_FIRST" -> vouchers.sortedByDescending { it.date }
    "OLDEST_FIRST" -> vouchers.sortedBy { it.date }
    "HIGHEST_AMOUNT" -> vouchers.sortedByDescending { it.netAmount }
    "LOWEST_AMOUNT" -> vouchers.sortedBy { it.netAmount }
    "VOUCHER_NUMBER" -> vouchers.sortedBy { it.voucherNo.lowercase(Locale.getDefault()) }
    "PARTY_NAME_AZ" -> vouchers.sortedBy {
        (it.partyId?.let { partyId -> partyNameById[partyId] }
            ?: "Cash / Bank").lowercase(Locale.getDefault())
    }

    "PARTY_NAME_ZA" -> vouchers.sortedByDescending {
        (it.partyId?.let { partyId -> partyNameById[partyId] }
            ?: "Cash / Bank").lowercase(Locale.getDefault())
    }

    else -> vouchers
}

data class VoucherFilterOption(val value: String, val label: String)

val voucherFilterOptions = listOf(
    VoucherFilterOption("ALL", "All types"),
    VoucherFilterOption("SALE", "Tax Invoice"),
    VoucherFilterOption("PURCHASE", "Purchase Invoice"),
    VoucherFilterOption("RECEIPT", "Receipt"),
    VoucherFilterOption("PAYMENT", "Payment"),
    VoucherFilterOption("QUOTATION", "Quotation"),
    VoucherFilterOption("SALES_ORDER", "Sales Order"),
    VoucherFilterOption("PURCHASE_ORDER", "Purchase Order"),
    VoucherFilterOption("EXPENSE", "Expense"),
    VoucherFilterOption("JOURNAL", "Journal")
)

fun voucherFilterLabel(filterOption: String): String =
    voucherFilterOptions.firstOrNull { it.value == filterOption }?.label ?: "All types"
