package com.mavo.app.ui.screens.tablet
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures

import com.mavo.app.ui.theme.AppIcons
import com.mavo.app.ui.components.CircleIconButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.mavo.app.ui.animation.premiumFabEntrance
import com.mavo.app.ui.animation.pressScale
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.animation.premiumCombinedClickable
import com.mavo.app.ui.components.ChipRow
import com.mavo.app.ui.components.EmptyState
import com.mavo.app.ui.components.ScreenBorder
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import com.mavo.app.ui.components.SearchField
import com.mavo.app.ui.screens.orderedVoucherTypeTiles
import com.mavo.app.ui.components.SegmentedTabs
import com.mavo.app.ui.components.UiLoadStateNotice
import com.mavo.app.ui.components.blocksContent
import com.mavo.app.ui.components.valueOrEmpty
import com.mavo.app.ui.selection.UniversalSelectionController
import com.mavo.app.ui.selection.UniversalSelectionIndicator
import com.mavo.app.ui.selection.UniversalSelectionTopAppBar
import com.mavo.app.services.ExportStorageManager
import com.mavo.app.services.ExportTarget

import com.mavo.app.ui.screens.common.applyVoucherSorting
import com.mavo.app.ui.screens.common.voucherBadgeColor
import com.mavo.app.ui.screens.common.voucherFilterLabel
import com.mavo.app.ui.screens.common.voucherFilterOptions
import com.mavo.app.ui.screens.common.voucherTypeLabel
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.screens.VoucherDeleteSheet
import com.mavo.app.ui.screens.VoucherDetailScreen
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch

/**
 * Full Tablet screen view for Vouchers screen.
 * Accommodates wider grids, multi-column filters, and side-by-side voucher lists.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TabletVouchersScreen(
    viewModel: AppViewModel,
    navigateToNewVoucher: (String?) -> Unit,
    navigateToNewVoucherType: (String) -> Unit = {},
    navigateToVoucherDetail: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val vouchersReadState by viewModel.vouchersUiState.collectAsState()
    val partiesReadState by viewModel.partiesUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val vouchers = vouchersReadState.valueOrEmpty()
    val parties = partiesReadState.valueOrEmpty()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val cachedVoucherError = (vouchersReadState as? UiLoadState.Error<*>)?.hasCachedValue == true
    val context = LocalContext.current
    val partyNameById by remember(parties) {
        derivedStateOf { parties.associate { it.id to it.name } }
    }

    var searchQuery by remember { mutableStateOf("") }
    var showTypePicker by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var appliedSortOption by remember { mutableStateOf(SORT_DEFAULT) }
    var pendingSortOption by remember { mutableStateOf(SORT_DEFAULT) }

    var showFilterSheet by remember { mutableStateOf(false) }
    var appliedFilterOption by remember { mutableStateOf("ALL") }
    var pendingFilterOption by remember { mutableStateOf("ALL") }

    val selectionController = remember { UniversalSelectionController() }
    LaunchedEffect(selectionController.isSelectionActive) {
        viewModel.shellSelectionActive.value = selectionController.isSelectionActive
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.shellSelectionActive.value = false }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var deleteConfirmVoucherIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var statusTab by remember { mutableStateOf(0) }
    val profileReadState by viewModel.profileUiState.collectAsState()
    val financialYear by viewModel.financialYear.collectAsState()
    val profile = when (val state = profileReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue
        UiLoadState.Loading -> null
    }

    val filteredVouchers by remember(vouchers, searchQuery, partyNameById, appliedFilterOption) {
        derivedStateOf {
            val normalizedQuery = searchQuery.trim()
            val typeFiltered = if (appliedFilterOption == "ALL") {
                vouchers
            } else {
                vouchers.filter { it.type == appliedFilterOption }
            }
            if (normalizedQuery.isBlank()) {
                typeFiltered
            } else {
                typeFiltered.filter { voucher ->
                    val partyName = voucher.partyId?.let { partyNameById[it] } ?: "Cash / Bank"
                    voucher.voucherNo.contains(normalizedQuery, ignoreCase = true) ||
                        partyName.contains(normalizedQuery, ignoreCase = true) ||
                        voucher.referenceNo.contains(normalizedQuery, ignoreCase = true) ||
                        voucher.narration.contains(normalizedQuery, ignoreCase = true)
                }
            }
        }
    }

    val displayedVouchers by remember(filteredVouchers, appliedSortOption, partyNameById, statusTab) {
        derivedStateOf {
            val byStatus = when (statusTab) {
                1 -> filteredVouchers.filter { it.status == "POSTED" }
                2 -> filteredVouchers.filter { it.status == "DRAFT" }
                else -> filteredVouchers
            }
            applyVoucherSorting(byStatus, appliedSortOption, partyNameById)
        }
    }

    val groupedVouchers by remember(displayedVouchers) {
        derivedStateOf {
            displayedVouchers.groupBy { voucher ->
                formatChronologicalHeader(voucher.date)
            }
        }
    }

    var selectedVoucherId by remember { mutableStateOf<String?>(null) }
    val mobileVoucherListState = rememberLazyListState()

    // Landscape detail pane stays empty until the user taps a voucher
    // (like Parties); only clear a selection that filtered out.
    LaunchedEffect(displayedVouchers, selectedVoucherId) {
        if (selectedVoucherId != null && displayedVouchers.none { it.id == selectedVoucherId }) {
            selectedVoucherId = null
        }
    }



    if (showFilterSheet) {
        AlertDialog(
            onDismissRequest = { showFilterSheet = false },
            confirmButton = {},
            dismissButton = {},
            title = {
                Text("Filter vouchers", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    voucherFilterOptions.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { pendingFilterOption = option.value }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(option.label, color = AppColors.textPrimary)
                            if (pendingFilterOption == option.value) {
                                Icon(AppIcons.Check, contentDescription = null, tint = AppColors.textPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showFilterSheet = false }) { Text("Cancel", color = AppColors.textSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            appliedFilterOption = pendingFilterOption
                            showFilterSheet = false
                        }) { Text("Apply") }
                    }
                }
            },
            containerColor = AppColors.cardBg,
            textContentColor = AppColors.textPrimary,
            titleContentColor = AppColors.textPrimary
        )
    }

    if (showSortSheet) {
        AlertDialog(
            onDismissRequest = { showSortSheet = false },
            confirmButton = {},
            dismissButton = {},
            title = {
                Text("Sort vouchers", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = AppColors.textPrimary)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    voucherSortOptions.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { pendingSortOption = option.value }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(option.label, color = AppColors.textPrimary)
                            if (pendingSortOption == option.value) {
                                Icon(AppIcons.Check, contentDescription = null, tint = AppColors.textPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showSortSheet = false }) { Text("Cancel", color = AppColors.textSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            appliedSortOption = pendingSortOption
                            showSortSheet = false
                        }) { Text("Apply") }
                    }
                }
            },
            containerColor = AppColors.cardBg,
            textContentColor = AppColors.textPrimary,
            titleContentColor = AppColors.textPrimary
        )
    }



    // Landscape: list left, voucher detail right (tap a row to fill the
    // pane). Portrait: single column, tap navigates as before.
    val vouchersConfig = LocalConfiguration.current
    val isLandscapeWindow = vouchersConfig.screenWidthDp > vouchersConfig.screenHeightDp
    var voucherMasterWidthDp by com.mavo.app.ui.rememberDividerWidth(
        "vouchers_master",
        (vouchersConfig.screenWidthDp * 0.46f).coerceIn(340f, 560f)
    )

    val voucherListPane: @Composable () -> Unit = {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (selectionController.isSelectionActive) {
                UniversalSelectionTopAppBar(
                    controller = selectionController,
                    visibleItemCount = displayedVouchers.size,
                    onClose = { selectionController.exitSelection() },
                    onSelectAll = { selectionController.toggleSelectAll(displayedVouchers.map { it.id }) },
                    onDelete = { deleteConfirmVoucherIds = selectionController.selectedIdsSnapshot().toList() },
                    onExport = {
                        val ids = selectionController.selectedIdsSnapshot()
                        val rows = buildString {
                            append("voucher_no,type,party,date,amount,status\n")
                            vouchers.filter { it.id in ids }.forEach { v ->
                                append(
                                    listOf(
                                        v.voucherNo,
                                        v.type,
                                        v.partyId?.let { pid -> partyNameById[pid] } ?: "Cash / Bank Account",
                                        java.time.LocalDate.ofInstant(java.time.Instant.ofEpochMilli(v.date), java.time.ZoneId.systemDefault()).toString(),
                                        String.format(java.util.Locale.US, "%.2f", v.netAmount),
                                        v.status
                                    ).joinToString(",")
                                )
                                append('\n')
                            }
                        }
                        val result = ExportStorageManager.exportBytes(
                            context = context,
                            bytes = rows.toByteArray(),
                            displayName = "vouchers_export_${System.currentTimeMillis()}.csv",
                            mimeType = "text/csv",
                            target = ExportTarget.Exports
                        )
                        android.widget.Toast.makeText(context, "Exported to ${result.locationLabel}", android.widget.Toast.LENGTH_LONG).show()
                        selectionController.exitSelection()
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onNavigateBack,
                        size = 56
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Vouchers",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // Header-line create button is landscape-only; in
                    // portrait the shell FAB sits at the bottom (bigger
                    // on tablet), same rule as phones.
                    if (isLandscapeWindow) {
                        com.mavo.app.ui.components.HeaderCreateButton(
                            onClick = { showTypePicker = true },
                            contentDescription = "New Voucher",
                            testTag = "add_voucher_fab"
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(innerPadding)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            SegmentedTabs(
                options = listOf("All", "Posted", "Drafts"),
                selectedIndex = statusTab,
                onSelect = { statusTab = it },
                modifier = Modifier.padding(horizontal = 20.dp),
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        pendingFilterOption = appliedFilterOption
                        showFilterSheet = true
                    }
                ) {
                    Icon(
                        imageVector = AppIcons.Filter,
                        contentDescription = "Filter",
                        tint = AppColors.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (appliedFilterOption == "ALL") {
                            "Filter \u00B7 All"
                        } else {
                            "Filter \u00B7 ${voucherFilterLabel(appliedFilterOption)}"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        pendingSortOption = appliedSortOption
                        showSortSheet = true
                    }
                ) {
                    Icon(
                        imageVector = AppIcons.Sort,
                        contentDescription = "Sort",
                        tint = AppColors.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (appliedSortOption == SORT_DEFAULT) {
                            "Sort \u00B7 Date"
                        } else {
                            "Sort \u00B7 ${voucherSortLabel(appliedSortOption)}"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }

            if (selectionController.isSelectionActive) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectionController.toggleSelectAll(displayedVouchers.map { it.id }) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UniversalSelectionIndicator(
                        isSelected = selectionController.isAllSelected(displayedVouchers.size)
                    )
                    Text(
                        text = if (selectionController.isAllSelected(displayedVouchers.size)) "Deselect all" else "Select all",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = ScreenBorder)
            Spacer(modifier = Modifier.height(12.dp))
            UiLoadStateNotice(partiesReadState, viewModel::retryFailedReads)
            UiLoadStateNotice(ledgerEntriesReadState, viewModel::retryFailedReads)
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
                    modifier = Modifier.weight(1f).fillMaxWidth(),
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
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AppColors.border),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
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
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Try adjusting your search query.",
                                color = AppColors.textSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                TextButton(onClick = {
                                    searchQuery = ""
                                }) { Text("Clear Search") }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = mobileVoucherListState,
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 100.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    groupedVouchers.forEach { (headerTitle, vouchersInGroup) ->
                        item(key = "header_$headerTitle") {
                            Text(
                                text = headerTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textSecondary,
                                modifier = Modifier.animateItem().padding(start = 4.dp, top = 16.dp, bottom = 8.dp)
                            )
                        }

                        item(key = "group_$headerTitle") {
                            Surface(
                                modifier = Modifier.fillMaxWidth().animateItem(),
                                shape = RoundedCornerShape(20.dp),
                                color = AppColors.cardBg,
                                border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    vouchersInGroup.forEachIndexed { index, voucher ->
                                        VoucherListRow(
                                            voucher = voucher,
                                            partyName = voucher.partyId?.let { partyNameById[it] } ?: "Cash / Bank Account",
                                            selected = if (isLandscapeWindow && !selectionController.isSelectionActive) {
                                                selectedVoucherId == voucher.id
                                            } else {
                                                selectionController.isSelected(voucher.id)
                                            },
                                            selectionActive = selectionController.isSelectionActive,
                                            onClick = {
                                                if (selectionController.isSelectionActive) {
                                                    selectionController.toggleSelection(voucher.id)
                                                } else if (isLandscapeWindow) {
                                                    showTypePicker = false
                                                    selectedVoucherId = voucher.id
                                                } else {
                                                    navigateToVoucherDetail(voucher.id)
                                                }
                                            },
                                            onLongClick = { selectionController.enterSelection(voucher.id) }
                                        )
                                        if (index < vouchersInGroup.lastIndex) {
                                            HorizontalDivider(
                                                color = AppColors.border.copy(alpha = 0.4f),
                                                thickness = 0.8.dp,
                                                modifier = Modifier.padding(horizontal = 16.dp)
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

    if (isLandscapeWindow) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.width(voucherMasterWidthDp.dp).fillMaxHeight()) {
                voucherListPane()
            }
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                com.mavo.app.ui.saveDividerWidth(context, "vouchers_master", voucherMasterWidthDp)
                            }
                        ) { change, drag ->
                            change.consume()
                            voucherMasterWidthDp = (voucherMasterWidthDp + drag).coerceIn(300f, 620f)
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
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Select a voucher to see its details here.",
                                fontSize = 15.sp,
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
        ledgerEntryCount = ledgerEntries.count { it.voucherId in deleteConfirmVoucherIds },
        onConfirm = {
            val ids = deleteConfirmVoucherIds
            val deleteCount = ids.size
            ids.forEach { id -> viewModel.deleteVoucher(id) }
            selectionController.exitSelection()
            deleteConfirmVoucherIds = emptyList()
            coroutineScope.launch {
                snackbarHostState.showSnackbar(if (deleteCount == 1) "Voucher deleted." else "$deleteCount vouchers deleted.")
            }
        },
        onDismiss = { deleteConfirmVoucherIds = emptyList() }
    )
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onBack,
                size = 56
            )
            Spacer(modifier = Modifier.width(12.dp))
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
                shape = RoundedCornerShape(28.dp)
            )
        }
        if (tiles.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching voucher types found",
                    fontSize = 14.sp,
                    color = AppColors.textTertiary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tiles.size) { index ->
                    val type = tiles[index]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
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
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            type.title,
                            fontSize = 14.sp,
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

private val voucherChipTypes = listOf<String?>(null, "SALE", "PURCHASE", "RECEIPT", "PAYMENT", "JOURNAL")

private fun voucherChipIndex(type: String?): Int =
    voucherChipTypes.indexOf(type).coerceAtLeast(0)

private fun voucherShortDate(timestamp: Long): String =
    java.text.SimpleDateFormat("dd MMM", java.util.Locale.ENGLISH)
        .format(java.util.Date(timestamp))

private fun formatChronologicalHeader(timestamp: Long): String {
    val nowCal = java.util.Calendar.getInstance()
    val dateCal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }

    val isSameYear = nowCal.get(java.util.Calendar.YEAR) == dateCal.get(java.util.Calendar.YEAR)
    val dayOfYearNow = nowCal.get(java.util.Calendar.DAY_OF_YEAR)
    val dayOfYearDate = dateCal.get(java.util.Calendar.DAY_OF_YEAR)

    return if (isSameYear && dayOfYearNow == dayOfYearDate) {
        "Today"
    } else if (isSameYear && dayOfYearNow - dayOfYearDate == 1) {
        "Yesterday"
    } else if (isSameYear) {
        java.text.SimpleDateFormat("d MMMM", java.util.Locale.ENGLISH).format(java.util.Date(timestamp))
    } else {
        java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale.ENGLISH).format(java.util.Date(timestamp))
    }
}

private fun voucherTime(timestamp: Long): String =
    java.text.SimpleDateFormat("h:mm a", java.util.Locale.ENGLISH)
        .format(java.util.Date(timestamp)).lowercase()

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

private fun voucherBadgeColor(type: String): Color = when (type) {
    "SALE", "RECEIPT", "INCOME", "BILLS_RECEIVABLE" -> AppColors.success
    "PURCHASE", "PAYMENT", "EXPENSE", "BILLS_PAYABLE" -> AppColors.error
    "QUOTATION", "SALES_ORDER", "PURCHASE_ORDER", "PROFORMA", "INQUIRY" -> AppColors.warning
    "SALE_RETURN", "PURCHASE_RETURN", "CREDIT_NOTE", "DEBIT_NOTE", "REJECTION_NOTE", "JOURNAL" -> Color(0xFF0F766E)
    "DELIVERY_CHALLAN", "GOODS_RECEIPT_NOTE", "MATERIAL_NOTE" -> AppColors.textSecondary
    "PETTY_CASH" -> AppColors.primaryText
    else -> AppColors.primaryText
}

@Composable
private fun VoucherListRow(
    voucher: Voucher,
    partyName: String,
    selected: Boolean,
    selectionActive: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val typeIcon = voucherTypeIcon(voucher.type)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) AppColors.primary.copy(alpha = 0.08f) else Color.Transparent)
            .premiumCombinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionActive) {
            UniversalSelectionIndicator(isSelected = selected)
            Spacer(modifier = Modifier.width(12.dp))
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(AppColors.border.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = typeIcon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = AppColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = partyName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (voucher.status == "DRAFT") {
                    Spacer(modifier = Modifier.width(6.dp))
                    DashedBadge(text = "DRAFT")
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${voucherTypeLabel(voucher.type)} \u00B7 ${voucher.voucherNo}",
                fontSize = 14.sp,
                color = AppColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Utils.formatIndianCurrency(voucher.netAmount),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = voucherTime(voucher.date),
                fontSize = 13.sp,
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
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = AppColors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// These types use financial rows or one amount instead of inventory product rows.
private val itemlessVoucherTypes = setOf("RECEIPT", "PAYMENT", "INCOME", "EXPENSE", "JOURNAL", "PETTY_CASH", "INQUIRY")

private const val SORT_DEFAULT = "DEFAULT"
private const val SORT_NEWEST_FIRST = "NEWEST_FIRST"
private const val SORT_OLDEST_FIRST = "OLDEST_FIRST"
private const val SORT_HIGHEST_AMOUNT = "HIGHEST_AMOUNT"
private const val SORT_LOWEST_AMOUNT = "LOWEST_AMOUNT"
private const val SORT_VOUCHER_NUMBER = "VOUCHER_NUMBER"
private const val SORT_PARTY_NAME_AZ = "PARTY_NAME_AZ"
private const val SORT_PARTY_NAME_ZA = "PARTY_NAME_ZA"

private val voucherSortOptions = listOf(
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_DEFAULT, "Default order"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_NEWEST_FIRST, "Newest First"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_OLDEST_FIRST, "Oldest First"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_HIGHEST_AMOUNT, "Highest Amount"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_LOWEST_AMOUNT, "Lowest Amount"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_VOUCHER_NUMBER, "Voucher Number"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_PARTY_NAME_AZ, "Party Name (A–Z)"),
    com.mavo.app.ui.screens.common.VoucherSortOption(SORT_PARTY_NAME_ZA, "Party Name (Z–A)")
)

private fun voucherSortLabel(sortOption: String): String =
    voucherSortOptions.firstOrNull { it.value == sortOption }?.label ?: "Default order"
