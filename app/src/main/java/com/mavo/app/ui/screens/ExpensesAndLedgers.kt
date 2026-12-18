package com.mavo.app.ui.screens

import android.app.DatePickerDialog
import android.view.ContextThemeWrapper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Expense
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.data.Income
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.Utils
import com.mavo.app.R
import com.mavo.app.services.ExportStorageManager
import com.mavo.app.services.ExportTarget
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.premiumFabEntrance
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.rememberTableExporter
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.Surface
import com.mavo.app.ui.UiLoadState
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
    val save: (AppViewModel, LedgerDraft, onSuccess: () -> Unit) -> Unit,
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
    save = { viewModel, draft, onSuccess ->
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
            onSuccess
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
    save = { viewModel, draft, onSuccess ->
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
            onSuccess
        )
    },
    delete = { viewModel, id -> viewModel.deleteExpense(id) }
)

private fun Expense.toLedgerRow() = LedgerRow(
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
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = AppColors.primary,
                modifier = Modifier
                    .premiumFabEntrance()
                    .pressScale()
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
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
                        Button(
                            enabled = !readState.blocksContent(),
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
                                .pressScale(),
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
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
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
    var categoryExpanded by remember { mutableStateOf(false) }
    val attachLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            attachmentPath = uri?.toString().orEmpty()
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenBg)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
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
            OutlinedTextField(
                value = category,
                onValueChange = {},
                readOnly = true,
                label = { Text("Category") },
                trailingIcon = {
                    Icon(
                        AppIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 0.dp)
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
            OutlinedButton(
                onClick = { categoryExpanded = true },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Surface.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Surface.sectionHeaderBg,
                    contentColor = AppColors.textPrimary
                )
            ) { Text("Choose Category") }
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
                onClick = {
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
                        kind.save(
                            viewModel,
                            LedgerDraft(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                date = date,
                                category = category,
                                description = description,
                                amount = amountValue,
                                paymentMode = paymentMode,
                                referenceNo = referenceNo,
                                attachmentPath = attachmentPath,
                                voucherNo = voucherNo.trim()
                            )
                        ) {
                            onDismiss()
                        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerListScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    // Tablet scale-up (phone sizes unchanged): bigger title/rows on tablets.
    val isTabletScale = com.mavo.app.ui.LocalUseTabletScreens.current
    val ledgerAccountsReadState by viewModel.ledgerAccountsUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val ledgerAccounts = ledgerAccountsReadState.valueOrEmpty()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val contentBlocked =
        ledgerAccountsReadState.blocksContent() || ledgerEntriesReadState.blocksContent()
    var viewingLedger by remember { mutableStateOf<LedgerAccount?>(null) }
    var editingLedger by remember { mutableStateOf<LedgerAccount?>(null) }
    val openCreateLedger by viewModel.openCreateLedger.collectAsState()
    LaunchedEffect(openCreateLedger) {
        if (openCreateLedger) {
            editingLedger = LedgerAccount(
                id = java.util.UUID.randomUUID().toString(),
                name = "",
                groupName = "Current Assets",
                openingBalance = 0.0,
                balanceType = "DR",
                isSystem = 0,
                isParty = 0
            )
            viewModel.setOpenCreateLedger(false)
        }
    }

    val balanceMap = remember(ledgerEntries) {
        ledgerEntries.groupingBy { it.accountHead }
            .fold(0.0) { acc, entry -> acc + entry.debit - entry.credit }
    }

    val groupedAccounts = remember(ledgerAccounts) {
        ledgerAccounts.groupBy { it.groupName }.toSortedMap()
    }
    val showEmptyState = remember(ledgerAccounts) { ledgerAccounts.isEmpty() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.screenBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLedger = LedgerAccount(
                        id = java.util.UUID.randomUUID().toString(),
                        name = "",
                        groupName = "Current Assets",
                        openingBalance = 0.0,
                        balanceType = "DR",
                        isSystem = 0,
                        isParty = 0
                    )
                },
                containerColor = AppColors.primary,
                contentColor = AppColors.textOnPrimary,
                modifier = Modifier
                    .premiumFabEntrance()
                    .pressScale()
                    .testTag("add_ledger_fab")
            ) {
                Icon(imageVector = AppIcons.Add, contentDescription = "Add Ledger Account")
            }
        },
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
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding(),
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
                                        balance = balanceMap[account.name] ?: 0.0,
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
            onDismiss = { editingLedger = null },
            onSave = { updated ->
                viewModel.insertLedgerAccount(updated)
                editingLedger = null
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
private fun LedgerAccountRow(
    account: LedgerAccount,
    balance: Double,
    rowIndex: Int,
    onView: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDr = balance >= 0
    val absBal = kotlin.math.abs(balance)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.cardBg, RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            account.name,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = AppColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (absBal < 0.01) "Settled" else "${Utils.formatIndianCurrency(absBal)} ${if (isDr) "DR" else "CR"}",
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = when {
                absBal < 0.01 -> AppColors.credit
                isDr -> AppColors.textPrimary
                else -> AppColors.credit
            }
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
    onDismiss: () -> Unit,
    onSave: (LedgerAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var ledgerName by remember(ledger.id) { mutableStateOf(ledger.name) }
    var groupName by remember(ledger.id) { mutableStateOf(ledger.groupName) }
    var openingBalance by remember(ledger.id) { mutableStateOf(if (ledger.openingBalance == 0.0) "" else ledger.openingBalance.toString()) }
    var balanceType by remember(ledger.id) { mutableStateOf(ledger.balanceType) }
    var phone by remember(ledger.id) { mutableStateOf(ledger.phone) }
    var email by remember(ledger.id) { mutableStateOf(ledger.email) }
    var address by remember(ledger.id) { mutableStateOf(ledger.address) }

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
                "Edit Ledger",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = AppColors.textPrimary
            )

            OutlinedTextField(
                value = ledgerName,
                onValueChange = { ledgerName = it },
                label = { Text("Ledger Name", color = AppColors.textSecondary) },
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

            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it },
                label = { Text("Under Group", color = AppColors.textSecondary) },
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
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                prefix = { Text("Rs", color = AppColors.textPrimary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.inputBg,
                    unfocusedContainerColor = AppColors.inputBg,
                    focusedTextColor = AppColors.textPrimary,
                    unfocusedTextColor = AppColors.textPrimary
                )
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DR", "CR").forEach { type ->
                    FilterChip(
                        selected = balanceType == type,
                        onClick = { balanceType = type },
                        label = { Text(type, color = AppColors.textPrimary) }
                    )
                }
            }

            if (ledger.isParty == 1) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone", color = AppColors.textSecondary) },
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
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.inputBg,
                        unfocusedContainerColor = AppColors.inputBg,
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
            }

            Button(
                onClick = {
                    onSave(
                        ledger.copy(
                            name = if (ledger.isSystem == 1) ledger.name else ledgerName.ifBlank { ledger.name },
                            groupName = if (ledger.isSystem == 1) ledger.groupName else groupName.ifBlank { ledger.groupName },
                            openingBalance = openingBalance.toDoubleOrNull() ?: 0.0,
                            balanceType = balanceType,
                            phone = phone,
                            email = email,
                            address = address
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
