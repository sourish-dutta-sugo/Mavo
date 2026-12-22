package com.mavo.app.ui.screens

import android.app.DatePickerDialog
import android.view.ContextThemeWrapper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.R
import com.mavo.app.data.Expense
import com.mavo.app.data.Income
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.Utils
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.services.ExportTarget
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.BrandColors
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.HeaderCreateButton
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.horizontalFadeEdges
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.premiumFabEntrance
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.rememberTableExporter
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import com.mavo.app.ui.verticalListScrollbar
import java.io.File
import java.util.Calendar
import java.util.UUID

@Composable
fun ExpensesScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExpensesScreenContent(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current
    )
}

private data class LedgerRow(
    val id: String,
    val date: Long,
    val category: String,
    val description: String,
    val amount: Double,
    val paymentMode: String,
    val referenceNo: String,
    val voucherNo: String = "",
    val attachmentPath: String = ""
)

private data class LedgerDraft(
    val id: String,
    val date: Long,
    val category: String,
    val description: String,
    val amount: Double,
    val paymentMode: String,
    val referenceNo: String,
    val attachmentPath: String,
    val voucherNo: String
)

private class LedgerKind(
    val title: String,
    val entryTitle: String,
    val noLabel: String,
    val missingNoMessage: String,
    val saveButtonLabel: String,
    val fabDescription: String,
    val csvFileName: String,
    val voucherType: String,
    val categories: List<String>,
    val save: (AppViewModel, LedgerDraft, onSuccess: () -> Unit, onError: (Throwable) -> Unit) -> Unit,
    val delete: (AppViewModel, String) -> Unit
)

private val IncomeKind = LedgerKind(
    title = "Income",
    entryTitle = "Add Income",
    noLabel = "Income No",
    missingNoMessage = "Cannot save: Income No is missing",
    saveButtonLabel = "Save Income",
    fabDescription = "Add income",
    csvFileName = "Mavo_Income.csv",
    voucherType = "INCOME",
    categories = incomeCategories,
    save = { viewModel, draft, onSuccess, onError ->
        viewModel.saveIncome(
            Income(
                id = draft.id,
                date = draft.date,
                category = draft.category,
                description = draft.description,
                amount = draft.amount,
                paymentMode = draft.paymentMode,
                referenceNo = draft.referenceNo,
                attachmentPath = draft.attachmentPath,
                voucherNo = draft.voucherNo
            ),
            onSuccess = onSuccess,
            onError = onError
        )
    },
    delete = { viewModel, id -> viewModel.deleteIncome(id) }
)

private val ExpenseKind = LedgerKind(
    title = "Expenses",
    entryTitle = "Add Expense",
    noLabel = "Expense No",
    missingNoMessage = "Cannot save: Expense No is missing",
    saveButtonLabel = "Save Expense",
    fabDescription = "Add expense",
    csvFileName = "Mavo_Expenses.csv",
    voucherType = "EXPENSE",
    categories = expenseCategories,
    save = { viewModel, draft, onSuccess, onError ->
        viewModel.saveExpense(
            Expense(
                id = draft.id,
                date = draft.date,
                category = draft.category,
                description = draft.description,
                amount = draft.amount,
                paymentMode = draft.paymentMode,
                referenceNo = draft.referenceNo,
                attachmentPath = draft.attachmentPath,
                voucherNo = draft.voucherNo
            ),
            onSuccess = onSuccess,
            onError = onError
        )
    },
    delete = { viewModel, id -> viewModel.deleteExpense(id) }
)

private fun deleteAttachmentFile(path: String) {
    if (path.isNotBlank()) {
        runCatching { File(path).delete() }
    }
}

private fun Expense.toLedgerRow() = LedgerRow(
    id, date, category, description, amount, paymentMode, referenceNo,
    voucherNo = voucherNo, attachmentPath = attachmentPath
)

private fun Income.toLedgerRow() = LedgerRow(
    id, date, category, description, amount, paymentMode, referenceNo,
    voucherNo = voucherNo, attachmentPath = attachmentPath
)

@Composable
fun ExpensesScreenContent(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val expenseReadState by viewModel.expensesUiState.collectAsState()
    val expenses = expenseReadState.valueOrEmpty()
    ExpenseIncomeListScreen(
        ExpenseKind,
        expenses.map { it.toLedgerRow() },
        expenseReadState,
        viewModel,
        onNavigateBack,
        modifier,
        isTablet
    )
}

@Composable
fun IncomesScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    IncomesScreenContent(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current
    )
}

@Composable
fun IncomesScreenContent(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val incomeReadState by viewModel.incomesUiState.collectAsState()
    val incomes = incomeReadState.valueOrEmpty()
    ExpenseIncomeListScreen(
        IncomeKind,
        incomes.map { it.toLedgerRow() },
        incomeReadState,
        viewModel,
        onNavigateBack,
        modifier,
        isTablet
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseIncomeListScreen(
    kind: LedgerKind,
    rows: List<LedgerRow>,
    readState: UiLoadState<*>,
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    val exportRegister = rememberTableExporter(viewModel.getApplication(), ExportTarget.Reports)
    var showForm by remember { mutableStateOf(false) }
    var editingRow by remember { mutableStateOf<LedgerRow?>(null) }
    var selectedRow by remember { mutableStateOf<LedgerRow?>(null) }
    var deleteTargetRow by remember { mutableStateOf<LedgerRow?>(null) }
    var activeFilter by remember { mutableStateOf("ALL") }
    val filteredRows = remember(rows, activeFilter) {
        rows.filter { activeFilter == "ALL" || it.category == activeFilter }
    }

    if (showForm || editingRow != null) {
        LedgerEntryScreen(
            kind = kind,
            viewModel = viewModel,
            initial = editingRow,
            onDismiss = {
                showForm = false
                editingRow = null
            },
            modifier = modifier
        )
        return
    }

    selectedRow?.let { row ->
        AlertDialog(
            onDismissRequest = { selectedRow = null },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Text(
                    row.category,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (row.voucherNo.isNotBlank()) Text(row.voucherNo)
                    if (row.description.isNotBlank()) Text(row.description)
                    Text("${Utils.formatDate(row.date)} | ${row.paymentMode}")
                    if (row.referenceNo.isNotBlank()) Text("Ref: ${row.referenceNo}")
                    Text(
                        Utils.formatIndianCurrency(row.amount),
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editingRow = row
                    selectedRow = null
                }) { Text("Edit", color = AppColors.primaryText) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        deleteTargetRow = row
                        selectedRow = null
                    }) { Text("Delete", color = AppColors.error) }
                    TextButton(onClick = { selectedRow = null }) {
                        Text(
                            "Close",
                            color = AppColors.textSecondary
                        )
                    }
                }
            }
        )
    }

    deleteTargetRow?.let { row ->
        AlertDialog(
            onDismissRequest = { deleteTargetRow = null },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = { Text("Delete this ${kind.title.removeSuffix("s").lowercase()}?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    kind.delete(viewModel, row.id)
                    deleteAttachmentFile(row.attachmentPath)
                    deleteTargetRow = null
                }) { Text("Delete", color = AppColors.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetRow = null }) {
                    Text(
                        "Cancel",
                        color = AppColors.textSecondary
                    )
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = AppColors.screenBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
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
                    text = kind.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            }
        },
        floatingActionButton = {
            val fabInteractionSource =
                remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            FloatingActionButton(
                onClick = { showForm = true },
                interactionSource = fabInteractionSource,
                containerColor = AppColors.primary,
                modifier = Modifier
                    .premiumFabEntrance()
                    .pressScale(interactionSource = fabInteractionSource)
            ) {
                Icon(
                    AppIcons.Add,
                    contentDescription = kind.fabDescription,
                    tint = AppColors.textOnPrimary
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .widthIn(max = windowSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .align(Alignment.TopCenter)
                    .background(AppColors.screenBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    elevation = CardDefaults.cardElevation(if (isTablet) 1.dp else 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filterChipScroll = rememberScrollState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(filterChipScroll)
                                .horizontalFadeEdges(
                                    filterChipScroll,
                                    fadeColor = AppColors.cardBg
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = activeFilter == "ALL",
                                onClick = { activeFilter = "ALL" },
                                label = { Text("All") },
                                shape = RoundedCornerShape(12.dp)
                            )
                            kind.categories.take(4).forEach { category ->
                                FilterChip(
                                    selected = activeFilter == category,
                                    onClick = { activeFilter = category },
                                    label = { Text(category) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                        val exportInteractionSource =
                            remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Button(
                            enabled = !readState.blocksContent(),
                            interactionSource = exportInteractionSource,
                            onClick = {
                                if (filteredRows.isEmpty()) {
                                    Toast.makeText(
                                        viewModel.getApplication(),
                                        "No records to export",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                exportRegister(
                                    kind.csvFileName.removeSuffix(".csv"),
                                    kind.title,
                                    listOf(
                                        "date",
                                        "category",
                                        "description",
                                        "amount",
                                        "payment_mode",
                                        "reference"
                                    ),
                                    filteredRows.map { row ->
                                        listOf(
                                            java.time.LocalDate.ofInstant(
                                                java.time.Instant.ofEpochMilli(
                                                    row.date
                                                ), java.time.ZoneId.systemDefault()
                                            ).toString(),
                                            row.category, row.description,
                                            String.format(java.util.Locale.US, "%.2f", row.amount),
                                            row.paymentMode, row.referenceNo
                                        )
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(
                                    enabled = !readState.blocksContent(),
                                    interactionSource = exportInteractionSource
                                ),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Surface.sectionHeaderBg,
                                contentColor = AppColors.textPrimary
                            ),
                            border = BorderStroke(1.dp, Surface.cardBorder)
                        ) {
                            Text("Export")
                        }
                    }
                }
                UiLoadStateNotice(readState, viewModel::retryFailedReads)
                if (readState.blocksContent()) {
                    Spacer(modifier = Modifier.weight(1f))
                } else if (filteredRows.isEmpty()) {
                    Text(
                        "No ${kind.title.lowercase()} records yet.",
                        color = AppColors.textSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    val rowsListState = rememberLazyListState()
                    LazyColumn(
                        state = rowsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalFadeEdges(rowsListState),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 120.dp)
                    ) {
                        items(filteredRows, key = { it.id }) { row ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .then(
                                        if (isTablet) Modifier.border(
                                            1.dp,
                                            AppColors.border,
                                            RoundedCornerShape(16.dp)
                                        )
                                        else Modifier
                                    )
                                    .premiumClickable { selectedRow = row },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                elevation = CardDefaults.cardElevation(if (isTablet) 1.dp else 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(row.category, fontWeight = FontWeight.Bold)
                                        Text(
                                            row.description.ifBlank { "No description" },
                                            color = AppColors.textSecondary
                                        )
                                        Text(
                                            "${Utils.formatDate(row.date)} | ${row.paymentMode}",
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .background(
                                                AppColors.primaryLight,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            Utils.formatIndianCurrency(row.amount),
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.primaryText
                                        )
                                        if (row.referenceNo.isNotBlank()) Text(
                                            row.referenceNo,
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedgerEntryScreen(
    kind: LedgerKind,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initial: LedgerRow? = null
) {
    val context = LocalContext.current
    var date by remember(initial?.id) {
        mutableStateOf(
            initial?.date ?: System.currentTimeMillis()
        )
    }
    var dateText by remember(initial?.id) {
        mutableStateOf(
            Utils.formatDate(
                initial?.date ?: System.currentTimeMillis()
            )
        )
    }
    var isDateEditing by remember { mutableStateOf(false) }
    var voucherNo by remember(initial?.id) { mutableStateOf(initial?.voucherNo.orEmpty()) }
    var voucherNoTouched by remember(initial?.id) { mutableStateOf(initial != null) }
    var category by remember(initial?.id) {
        mutableStateOf(
            initial?.category ?: kind.categories.first()
        )
    }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var amount by remember(initial?.id) {
        mutableStateOf(
            initial?.let { row ->
                if (row.amount % 1.0 == 0.0) row.amount.toLong()
                    .toString() else row.amount.toString()
            }.orEmpty()
        )
    }
    var paymentMode by remember(initial?.id) { mutableStateOf(initial?.paymentMode ?: "CASH") }
    var amountError by remember { mutableStateOf(false) }
    var referenceNo by remember(initial?.id) { mutableStateOf(initial?.referenceNo.orEmpty()) }
    var attachmentPath by remember(initial?.id) { mutableStateOf(initial?.attachmentPath.orEmpty()) }
    var isSaving by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    val attachLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val copied = com.mavo.app.data.copyUriToInternalStorage(
                    context,
                    uri,
                    "receipt_${System.currentTimeMillis()}_${
                        uri.lastPathSegment?.takeLast(20)
                            ?.replace(Regex("[^a-zA-Z0-9._-]"), "_") ?: "file"
                    }"
                )
                if (!copied.isNullOrBlank()) {
                    attachmentPath = copied
                } else {
                    Toast.makeText(context, "Could not copy receipt attachment", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }

    LaunchedEffect(date, voucherNoTouched) {
        if (!voucherNoTouched) {
            voucherNo = viewModel.generateNextVoucherNo(kind.voucherType, date)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = AppColors.screenBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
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
                    text = if (initial == null) kind.entryTitle else kind.entryTitle.replace(
                        "Add",
                        "Edit"
                    ),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            }
        }
    ) { innerPadding ->
        val entryFormScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenBg)
                .padding(innerPadding)
                .verticalScroll(entryFormScroll)
                .verticalFadeEdges(entryFormScroll)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isDateEditing) {
                val dateFocusReq = remember { FocusRequester() }
                val focusMgr = LocalFocusManager.current
                LaunchedEffect(Unit) { dateFocusReq.requestFocus() }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { newText ->
                        dateText = newText
                        val parsed = Utils.parseShorthandDate(newText)
                        if (parsed != null) {
                            date = parsed
                        }
                    },
                    label = { Text("Date") },
                    trailingIcon = {
                        Icon(
                            AppIcons.Calendar,
                            contentDescription = "Pick date",
                            modifier = Modifier.clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = date }
                                DatePickerDialog(
                                    ContextThemeWrapper(context, R.style.Theme_Mavo_DatePicker),
                                    { _, year, month, day ->
                                        val picked = Calendar.getInstance().apply {
                                            set(year, month, day, 0, 0, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        date = picked.timeInMillis
                                        dateText = Utils.formatDate(picked.timeInMillis)
                                        isDateEditing = false
                                        focusMgr.clearFocus()
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val parsed = Utils.parseShorthandDate(dateText)
                            if (parsed != null) {
                                date = parsed
                                dateText = Utils.formatDate(parsed)
                            } else {
                                dateText = Utils.formatDate(date)
                            }
                            isDateEditing = false
                            focusMgr.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(dateFocusReq)
                        .onFocusChanged { focusState ->
                            if (!focusState.isFocused && !isDateEditing) {
                                val parsed = Utils.parseShorthandDate(dateText)
                                if (parsed != null) {
                                    date = parsed
                                    dateText = Utils.formatDate(parsed)
                                } else {
                                    dateText = Utils.formatDate(date)
                                }
                            }
                        }
                )
            } else {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date") },
                    trailingIcon = {
                        Icon(
                            AppIcons.Calendar,
                            contentDescription = "Pick date",
                            modifier = Modifier.clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = date }
                                DatePickerDialog(
                                    ContextThemeWrapper(context, R.style.Theme_Mavo_DatePicker),
                                    { _, year, month, day ->
                                        val picked = Calendar.getInstance().apply {
                                            set(year, month, day, 0, 0, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        date = picked.timeInMillis
                                        dateText = Utils.formatDate(picked.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDateEditing = true }
                )
            }
            OutlinedTextField(
                value = voucherNo,
                onValueChange = {
                    voucherNoTouched = true
                    voucherNo = it
                },
                label = { Text(kind.noLabel) },
                modifier = Modifier.fillMaxWidth()
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = {
                        Icon(
                            AppIcons.ChevronDown,
                            contentDescription = "Choose Category",
                            modifier = Modifier.padding(8.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { categoryExpanded = true }
                )
                DropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }) {
                    kind.categories.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = { category = option; categoryExpanded = false })
                    }
                }
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = filterDecimalInput(it)
                    if (it.isNotBlank()) amountError = false
                },
                label = { Text("Amount") },
                isError = amountError,
                supportingText = if (amountError) {
                    { Text("Enter an amount greater than zero", color = AppColors.error) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("CASH", "BANK", "UPI", "CHEQUE").forEach { mode ->
                    FilterChip(
                        selected = paymentMode == mode,
                        onClick = { paymentMode = mode },
                        label = { Text(mode) })
                }
            }
            OutlinedTextField(
                value = referenceNo,
                onValueChange = { referenceNo = it },
                label = { Text("Reference No") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { attachLauncher.launch(arrayOf("image/*", "application/pdf")) },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Surface.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Surface.sectionHeaderBg,
                    contentColor = AppColors.textPrimary
                )
            ) {
                Icon(AppIcons.Paperclip, contentDescription = null, tint = AppColors.textPrimary)
                Text(if (attachmentPath.isBlank()) "Upload Receipt" else File(attachmentPath).name)
            }
            Button(
                enabled = !isSaving,
                onClick = save@{
                    if (isSaving) return@save
                    val parsedDate = Utils.parseShorthandDate(dateText)
                    val resolvedDate = if (dateText.isNotBlank()) {
                        if (parsedDate == null) {
                            Toast.makeText(
                                viewModel.getApplication(),
                                "Enter a valid date (DD/MM/YYYY)",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@save
                        }
                        date = parsedDate
                        dateText = Utils.formatDate(parsedDate)
                        isDateEditing = false
                        parsedDate
                    } else date
                    val amountValue = amount.toDoubleOrNull() ?: 0.0
                    if (amountValue <= 0.0) {
                        amountError = true
                        Toast.makeText(
                            viewModel.getApplication(),
                            "Enter a valid amount",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (voucherNo.trim().isBlank()) {
                        Toast.makeText(
                            viewModel.getApplication(),
                            kind.missingNoMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        isSaving = true
                        kind.save(
                            viewModel,
                            LedgerDraft(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                date = resolvedDate,
                                category = category,
                                description = description,
                                amount = amountValue,
                                paymentMode = paymentMode,
                                referenceNo = referenceNo,
                                attachmentPath = attachmentPath,
                                voucherNo = voucherNo.trim()
                            ),
                            {
                                isSaving = false
                                val replacedAttachment = initial?.attachmentPath.orEmpty()
                                if (replacedAttachment.isNotBlank() &&
                                    replacedAttachment != attachmentPath
                                ) {
                                    deleteAttachmentFile(replacedAttachment)
                                }
                                onDismiss()
                            },
                            { error ->
                                isSaving = false
                                Toast.makeText(
                                    viewModel.getApplication(),
                                    error.message ?: "Could not save. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
            ) {
                Text(
                    kind.saveButtonLabel,
                    color = AppColors.textOnPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Signed balance per ledger account id: FY opening plus ledger movements.
 * Party accounts match entries by partyId (their entries are headed
 * "Party: <name>"); legacy entries with no partyId fall back to the name
 * only when that party name is unambiguous.
 */
internal fun computeLedgerAccountBalances(
    accounts: List<LedgerAccount>,
    entries: List<com.mavo.app.data.LedgerEntry>
): Map<String, Double> {
    val balances = mutableMapOf<String, Double>()
    accounts.forEach { account ->
        val opening =
            if (account.balanceType == "DR") account.openingBalance else -account.openingBalance
        balances[account.id] = (balances[account.id] ?: 0.0) + opening
    }
    val partyAccountIdByPartyId = accounts.mapNotNull { account ->
        account.partyId?.let { it to account.id }
    }.toMap()
    val nonPartyAccountByName = accounts
        .filter { it.partyId == null }
        .associateBy { it.name }
    val unambiguousLegacyPartyAccountIdByName = accounts
        .filter { it.partyId != null }
        .groupBy { it.name }
        .filterValues { it.size == 1 }
        .mapValues { (_, list) -> list.first().id }
    entries.forEach { entry ->
        val accountId = when {
            entry.partyId != null -> partyAccountIdByPartyId[entry.partyId]
            entry.accountHead.startsWith("Party: ") ->
                unambiguousLegacyPartyAccountIdByName[entry.accountHead.removePrefix("Party: ")]

            else -> nonPartyAccountByName[entry.accountHead]?.id
        } ?: return@forEach
        balances[accountId] = (balances[accountId] ?: 0.0) + (entry.debit - entry.credit)
    }
    return balances
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerListScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    // Tablet scale-up (phone sizes unchanged): bigger title/rows on tablets.
    val isTabletScale = LocalUseTabletScreens.current
    val ledgerAccountsReadState by viewModel.ledgerAccountsUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val ledgerAccounts = ledgerAccountsReadState.valueOrEmpty()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val contentBlocked =
        ledgerAccountsReadState.blocksContent() || ledgerEntriesReadState.blocksContent()
    var viewingLedger by remember { mutableStateOf<LedgerAccount?>(null) }
    var editingLedger by remember { mutableStateOf<LedgerAccount?>(null) }
    var deletingLedger by remember { mutableStateOf<LedgerAccount?>(null) }
    val partiesForLedgerEdit by viewModel.parties.collectAsState(initial = emptyList())
    val openCreateLedger by viewModel.openCreateLedger.collectAsState()
    LaunchedEffect(openCreateLedger) {
        if (openCreateLedger) {
            editingLedger = LedgerAccount(
                id = UUID.randomUUID().toString(),
                name = "",
                groupName = "",
                openingBalance = 0.0,
                balanceType = "DR",
                isSystem = 0,
                isParty = 0
            )
            viewModel.setOpenCreateLedger(false)
        }
    }

    val balanceMap = remember(ledgerAccounts, ledgerEntries) {
        computeLedgerAccountBalances(ledgerAccounts, ledgerEntries)
    }

    val groupedAccounts = remember(ledgerAccounts) {
        ledgerAccounts.groupBy { it.groupName }.toSortedMap()
    }
    val showEmptyState = remember(ledgerAccounts) { ledgerAccounts.isEmpty() }
    val isLandscapeWindow =
        LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val startCreateLedger = {
        editingLedger = LedgerAccount(
            id = UUID.randomUUID().toString(),
            name = "",
            groupName = "",
            openingBalance = 0.0,
            balanceType = "DR",
            isSystem = 0,
            isParty = 0
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.screenBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = AppIcons.Back,
                    contentDescription = "Back",
                    onClick = onNavigateBack,
                    size = if (isTabletScale) 56 else 48
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Chart of Accounts",
                    fontSize = if (isTabletScale) 24.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                if (isLandscapeWindow) {
                    Spacer(modifier = Modifier.weight(1f))
                    HeaderCreateButton(
                        onClick = startCreateLedger,
                        contentDescription = "Add Ledger Account",
                        testTag = "add_ledger_fab"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenBg)
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = windowSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp)
            ) {
                UiLoadStateNotice(ledgerAccountsReadState, viewModel::retryFailedReads)
                UiLoadStateNotice(ledgerEntriesReadState, viewModel::retryFailedReads)

                if (contentBlocked) {
                    Spacer(modifier = Modifier.weight(1f))
                } else if (showEmptyState) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No ledger accounts configured yet.", color = AppColors.textSecondary)
                    }
                } else {
                    val ledgerListState = rememberLazyListState()
                    LazyColumn(
                        state = ledgerListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .verticalFadeEdges(ledgerListState, bottomFadeHeight = 80.dp),
                        contentPadding = PaddingValues(start = 0.dp, end = 0.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groupedAccounts.forEach { (groupName, accounts) ->
                            item(key = "header_$groupName") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            AppColors.sectionHeaderBg,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        groupName,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (isTabletScale) 15.sp else 13.sp,
                                        color = AppColors.textPrimary
                                    )
                                }
                            }
                            accounts.forEachIndexed { rowIndex, account ->
                                item(key = account.id) {
                                    EditableLedgerAccountRow(
                                        account = account,
                                        balance = balanceMap[account.id] ?: 0.0,
                                        rowIndex = rowIndex,
                                        onView = { viewingLedger = account },
                                        onEdit = { editingLedger = account },
                                        large = isTabletScale
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Same lime squircle create button and BottomEnd offsets as the
            // shell FAB on Vouchers/Parties; landscape uses the header button.
            if (!isLandscapeWindow) {
                val ledgerFabInteractionSource =
                    remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = if (isTabletScale) 24.dp else 20.dp,
                            bottom = if (isTabletScale) 36.dp else 28.dp
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isTabletScale) 76.dp else 56.dp)
                            .premiumFabEntrance()
                            .pressScale(interactionSource = ledgerFabInteractionSource)
                            .clip(RoundedCornerShape(20.dp))
                            .background(BrandColors.mangoPunch)
                            .border(
                                1.dp,
                                BrandColors.aubergineInk.copy(alpha = 0.12f),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable(
                                interactionSource = ledgerFabInteractionSource,
                                indication = null
                            ) { startCreateLedger() }
                            .testTag("add_ledger_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.Add,
                            contentDescription = "Add Ledger Account",
                            tint = BrandColors.aubergineInk,
                            modifier = Modifier.size(if (isTabletScale) 36.dp else 26.dp)
                        )
                    }
                }
            }
        }
    }

    viewingLedger?.let { account ->
        AlertDialog(
            onDismissRequest = { viewingLedger = null },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Text(
                    account.name,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgerInfoRow("Group", account.groupName)
                    LedgerInfoRow(
                        "Opening Balance",
                        Utils.formatIndianCurrency(account.openingBalance)
                    )
                    LedgerInfoRow("Balance Type", account.balanceType)
                    if (account.isParty == 1) {
                        if (account.phone.isNotBlank()) LedgerInfoRow("Phone", account.phone)
                        if (account.email.isNotBlank()) LedgerInfoRow("Email", account.email)
                        if (account.address.isNotBlank()) LedgerInfoRow("Address", account.address)
                    }
                    if (account.isSystem == 1) {
                        Text(
                            "System account - name cannot be changed",
                            color = AppColors.textTertiary,
                            fontSize = 12.sp
                        )
                    }
                    if (account.isSystem == 0 && account.isParty == 0) {
                        TextButton(onClick = {
                            viewingLedger = null
                            deletingLedger = account
                        }) {
                            Text("Delete ledger", color = AppColors.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewingLedger = null
                    editingLedger = account
                }) {
                    Text("Edit", color = AppColors.primaryText)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingLedger = null }) {
                    Text("Close", color = AppColors.textPrimary)
                }
            }
        )
    }

    editingLedger?.let { account ->
        EditLedgerSheet(
            ledger = account,
            existingAccounts = ledgerAccounts,
            onDismiss = { editingLedger = null },
            onSave = { updated ->
                val partyId = updated.partyId
                val party =
                    partyId?.let { pid -> partiesForLedgerEdit.firstOrNull { it.id == pid } }
                if (party != null) {
                    // Party ledgers are owned by the Party row: edit that, and
                    // the ledger account syncs from it.
                    viewModel.saveParty(
                        party.copy(
                            name = updated.name,
                            phone = updated.phone,
                            email = updated.email,
                            address = updated.address,
                            gstin = updated.gstin.ifBlank { null },
                            openingBalance = updated.openingBalance,
                            balanceType = updated.balanceType
                        )
                    )
                } else {
                    viewModel.insertLedgerAccount(updated)
                }
                editingLedger = null
            }
        )
    }

    deletingLedger?.let { account ->
        AlertDialog(
            onDismissRequest = { deletingLedger = null },
            containerColor = AppColors.cardBg,
            title = { Text("Delete ledger?", color = AppColors.textPrimary) },
            text = {
                Text(
                    "Delete the \"${account.name}\" ledger account? Its opening balance row is removed; past ledger entries keep their history.",
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteLedgerAccount(account.id)
                    deletingLedger = null
                }) { Text("Delete", color = AppColors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingLedger = null }) {
                    Text("Cancel", color = AppColors.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun LedgerInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = AppColors.textSecondary,
            modifier = Modifier.width(130.dp)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EditableLedgerAccountRow(
    account: LedgerAccount,
    balance: Double,
    rowIndex: Int,
    onView: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    val isDr = balance >= 0
    val absBal = kotlin.math.abs(balance)
    val rowBg = if (rowIndex % 2 == 0) AppColors.tableRowEven else AppColors.tableRowOdd

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (rowIndex % 2 == 0) AppColors.cardBg else rowBg,
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
            .premiumClickable(onClick = onView)
            .padding(
                horizontal = if (large) 20.dp else 16.dp,
                vertical = if (large) 16.dp else 12.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                account.name,
                fontWeight = FontWeight.Normal,
                fontSize = if (large) 16.sp else 13.sp,
                color = AppColors.textPrimary
            )
            if (account.isSystem == 1) {
                Text(
                    "System account",
                    fontSize = if (large) 13.sp else 11.sp,
                    color = AppColors.textTertiary
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (absBal < 0.01) "Settled" else "${Utils.formatIndianCurrency(absBal)} ${if (isDr) "DR" else "CR"}",
                fontWeight = FontWeight.SemiBold,
                fontSize = if (large) 15.sp else 12.sp,
                color = when {
                    absBal < 0.01 -> AppColors.credit
                    isDr -> AppColors.textPrimary
                    else -> AppColors.credit
                }
            )
            IconButton(onClick = onEdit) {
                Icon(
                    AppIcons.Edit,
                    contentDescription = "Edit ledger",
                    tint = AppColors.textPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditLedgerSheet(
    ledger: LedgerAccount,
    existingAccounts: List<LedgerAccount> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (LedgerAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var ledgerName by remember(ledger.id) { mutableStateOf(ledger.name) }
    var groupName by remember(ledger.id) { mutableStateOf(ledger.groupName) }
    var groupDropdownExpanded by remember(ledger.id) { mutableStateOf(false) }
    // Standard accounting groups, matching the ones used across the books.
    val ledgerGroups = listOf(
        "Capital Account",
        "Current Assets",
        "Current Liabilities",
        "Bank Accounts",
        "Cash-in-Hand",
        "Fixed Assets",
        "Investments",
        "Loans (Liability)",
        "Loans & Advances (Asset)",
        "Sundry Debtors",
        "Sundry Creditors",
        "Duties & Taxes",
        "Sales Accounts",
        "Purchase Accounts",
        "Direct Expenses",
        "Indirect Expenses",
        "Direct Income",
        "Indirect Income",
        "Suspense Account"
    )
    var openingBalance by remember(ledger.id) { mutableStateOf(if (ledger.openingBalance == 0.0) "" else ledger.openingBalance.toString()) }
    var balanceType by remember(ledger.id) { mutableStateOf(ledger.balanceType) }
    var phone by remember(ledger.id) { mutableStateOf(ledger.phone) }
    var email by remember(ledger.id) { mutableStateOf(ledger.email) }
    var address by remember(ledger.id) { mutableStateOf(ledger.address) }
    var validationError by remember(ledger.id) { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        modifier = modifier,
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = AppColors.cardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (ledger.isSystem == 0 && ledger.name.isBlank()) "New Ledger" else "Edit Ledger",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = AppColors.textPrimary
            )

            OutlinedTextField(
                value = ledgerName,
                onValueChange = { ledgerName = it },
                label = { Text("Ledger Name", color = AppColors.textSecondary) },
                shape = ShapeTokens.input,
                modifier = Modifier.fillMaxWidth(),
                enabled = ledger.isSystem == 0,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.inputBg,
                    unfocusedContainerColor = AppColors.inputBg,
                    focusedTextColor = AppColors.textPrimary,
                    unfocusedTextColor = AppColors.textPrimary
                )
            )

            // Inline group list (not a popup): keyboard stays visible, light-grey
            // surface like the item/party pickers, max 5 rows then it scrolls itself
            // (with scrollbar) without moving the sheet behind it.
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = {
                        groupName = it
                        groupDropdownExpanded = true
                    },
                    label = { Text("Under Group", color = AppColors.textSecondary) },
                    placeholder = { Text("Select group", color = AppColors.textTertiary) },
                    shape = ShapeTokens.input,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = ledger.isSystem == 0,
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = { groupDropdownExpanded = !groupDropdownExpanded },
                            enabled = ledger.isSystem == 0
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronDown,
                                contentDescription = "Select group",
                                tint = AppColors.textSecondary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.inputBg,
                        unfocusedContainerColor = AppColors.inputBg,
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
                val filteredGroups = ledgerGroups.filter {
                    it.contains(groupName, ignoreCase = true)
                }
                if (groupDropdownExpanded && filteredGroups.isNotEmpty()) {
                    val groupListScroll = rememberScrollState()
                    // Same blocker as the Product unit picker: claim scroll the
                    // group list itself cannot use (incl. overscroll at either
                    // end) so the sheet/chart behind never moves while the
                    // user scrolls inside this list.
                    val groupScrollBlocker = remember(groupListScroll) {
                        object : NestedScrollConnection {
                            override fun onPreScroll(
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                val canConsume = if (available.y > 0f) {
                                    groupListScroll.canScrollBackward
                                } else {
                                    groupListScroll.canScrollForward
                                }
                                return if (canConsume) Offset.Zero else available
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset = available

                            // Claim leftover fling too, or a fast swipe at either
                            // end flings the sheet away instead of stopping here.
                            override suspend fun onPreFling(
                                available: androidx.compose.ui.unit.Velocity
                            ): androidx.compose.ui.unit.Velocity {
                                val canConsume = if (available.y > 0f) {
                                    groupListScroll.canScrollBackward
                                } else {
                                    groupListScroll.canScrollForward
                                }
                                return if (canConsume) androidx.compose.ui.unit.Velocity.Zero else available
                            }

                            override suspend fun onPostFling(
                                consumed: androidx.compose.ui.unit.Velocity,
                                available: androidx.compose.ui.unit.Velocity
                            ): androidx.compose.ui.unit.Velocity = available
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp) // 5 rows x 48dp; scrolls beyond that
                            .clip(ShapeTokens.input)
                            .background(AppColors.inputBg)
                            .border(1.dp, AppColors.border, ShapeTokens.input)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .nestedScroll(groupScrollBlocker)
                                .verticalListScrollbar(groupListScroll)
                                .verticalScroll(groupListScroll)
                                .verticalFadeEdges(groupListScroll, fadeColor = AppColors.inputBg)
                        ) {
                            filteredGroups.forEach { groupOpt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clickable {
                                            groupName = groupOpt
                                            groupDropdownExpanded = false
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = groupOpt,
                                        color = AppColors.textPrimary,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (ledger.isSystem == 1) {
                Text(
                    "System account - name cannot be changed",
                    color = AppColors.textTertiary,
                    fontSize = 12.sp
                )
            }

            if (ledger.name == "Capital Account") {
                Text(
                    "Enter your total opening capital",
                    color = AppColors.textTertiary,
                    fontSize = 12.sp
                )
            }

            OutlinedTextField(
                value = openingBalance,
                onValueChange = { openingBalance = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Opening Balance", color = AppColors.textSecondary) },
                shape = ShapeTokens.input,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                prefix = { Text("Rs", color = AppColors.textPrimary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.inputBg,
                    unfocusedContainerColor = AppColors.inputBg,
                    focusedTextColor = AppColors.textPrimary,
                    unfocusedTextColor = AppColors.textPrimary
                )
            )

            Text(
                "Opening balance type",
                color = AppColors.textSecondary,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DR" to "Debit (DR)", "CR" to "Credit (CR)").forEach { (type, label) ->
                    FilterChip(
                        selected = balanceType == type,
                        onClick = { balanceType = type },
                        label = { Text(label, color = AppColors.textPrimary) }
                    )
                }
            }

            if (ledger.isParty == 1) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone", color = AppColors.textSecondary) },
                    shape = ShapeTokens.input,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.inputBg,
                        unfocusedContainerColor = AppColors.inputBg,
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email", color = AppColors.textSecondary) },
                    shape = ShapeTokens.input,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.inputBg,
                        unfocusedContainerColor = AppColors.inputBg,
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address", color = AppColors.textSecondary) },
                    shape = ShapeTokens.input,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.inputBg,
                        unfocusedContainerColor = AppColors.inputBg,
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = AppColors.error,
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = saveLedger@{
                    val finalName = if (ledger.isSystem == 1) ledger.name else ledgerName.trim()
                    if (finalName.isBlank()) {
                        validationError = "Ledger name is required."
                        return@saveLedger
                    }
                    val duplicateName = ledger.isSystem == 0 && existingAccounts.any {
                        it.id != ledger.id && it.name.trim().equals(finalName, ignoreCase = true)
                    }
                    if (duplicateName) {
                        validationError = "A ledger named \"$finalName\" already exists."
                        return@saveLedger
                    }
                    if (ledger.isSystem == 0 && groupName.trim().isBlank()) {
                        validationError = "Select an under group."
                        return@saveLedger
                    }
                    val parsedOpening = if (openingBalance.isBlank()) {
                        0.0
                    } else {
                        openingBalance.trim().toDoubleOrNull()
                    }
                    if (parsedOpening == null || parsedOpening < 0.0) {
                        validationError = "Enter a valid non-negative opening balance."
                        return@saveLedger
                    }
                    validationError = null
                    onSave(
                        ledger.copy(
                            name = finalName,
                            groupName = if (ledger.isSystem == 1) ledger.groupName else groupName.trim()
                                .ifBlank { ledger.groupName },
                            openingBalance = parsedOpening,
                            balanceType = balanceType,
                            phone = phone.trim(),
                            email = email.trim(),
                            address = address.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
            ) {
                Text("Save", color = AppColors.textOnPrimary)
            }
        }
    }
}
