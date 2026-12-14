package com.mavo.app.ui.screens

import com.mavo.app.ui.theme.AppIcons
import com.mavo.app.ui.components.CircleIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.testTag
import com.mavo.app.ui.animation.premiumClickable
import com.mavo.app.ui.animation.premiumFabEntrance
import com.mavo.app.ui.animation.pressScale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.Utils
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalAppWindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.mavo.app.ui.components.UiLoadStateNotice
import com.mavo.app.ui.components.blocksContent
import com.mavo.app.ui.components.valueOrEmpty
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.theme.AppColors
import androidx.compose.foundation.border

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerListScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    // Tablet scale-up (phone sizes unchanged): bigger title/rows on medium+.
    val isTabletScale = windowSizeClass != WindowWidthSizeClass.Compact
    val ledgerAccountsReadState by viewModel.ledgerAccountsUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val ledgerAccounts = ledgerAccountsReadState.valueOrEmpty()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val contentBlocked = ledgerAccountsReadState.blocksContent() || ledgerEntriesReadState.blocksContent()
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
                                    .background(AppColors.sectionHeaderBg, RoundedCornerShape(16.dp))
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
            title = { Text(account.name, fontWeight = FontWeight.Bold, color = AppColors.textPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgerInfoRow("Group", account.groupName)
                    LedgerInfoRow("Opening Balance", Utils.formatIndianCurrency(account.openingBalance))
                    LedgerInfoRow("Balance Type", account.balanceType)
                    if (account.isParty == 1) {
                        if (account.phone.isNotBlank()) LedgerInfoRow("Phone", account.phone)
                        if (account.email.isNotBlank()) LedgerInfoRow("Email", account.email)
                        if (account.address.isNotBlank()) LedgerInfoRow("Address", account.address)
                    }
                    if (account.isSystem == 1) {
                        Text("System account - name cannot be changed", color = AppColors.textTertiary, fontSize = 12.sp)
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
        Text(account.name, fontWeight = FontWeight.Normal, fontSize = 13.sp, color = AppColors.textPrimary, modifier = Modifier.weight(1f))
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
            .background(if (rowIndex % 2 == 0) AppColors.cardBg else rowBg, RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
            .premiumClickable(onClick = onView)
            .padding(horizontal = if (large) 20.dp else 16.dp, vertical = if (large) 16.dp else 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(account.name, fontWeight = FontWeight.Normal, fontSize = if (large) 16.sp else 13.sp, color = AppColors.textPrimary)
            if (account.isSystem == 1) {
                Text("System account", fontSize = if (large) 13.sp else 11.sp, color = AppColors.textTertiary)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Icon(AppIcons.Edit, contentDescription = "Edit ledger", tint = AppColors.textPrimary)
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
            Text("Edit Ledger", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.textPrimary)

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
                Text("System account - name cannot be changed", color = AppColors.textTertiary, fontSize = 12.sp)
            }

            if (ledger.name == "Capital Account") {
                Text("Enter your total opening capital", color = AppColors.textTertiary, fontSize = 12.sp)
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
