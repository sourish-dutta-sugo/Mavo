package com.mavo.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.BankCashTransaction
import com.mavo.app.data.Party
import com.mavo.app.data.Utils
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.MavoTextField
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.premiumFabEntrance
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankCashScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BankCashScreenContent(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankCashScreenContent(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    val transactionsReadState by viewModel.transactionsUiState.collectAsState()
    val ledgerTotalsReadState by viewModel.dashboardBalancesUiState.collectAsState()
    val ledgerAccounts by viewModel.ledgerAccounts.collectAsState()
    val partiesReadState by viewModel.partiesUiState.collectAsState()
    val transactions = transactionsReadState.valueOrEmpty()
    val ledgerTotals = ledgerTotalsReadState.valueOrEmpty()
    val parties = partiesReadState.valueOrEmpty()

    var activeTab by remember { mutableStateOf("CASH") }
    var showAddForm by remember { mutableStateOf(false) }
    var deleteTargetTx by remember { mutableStateOf<BankCashTransaction?>(null) }

    val (cashTotal, bankTotal) = remember(ledgerAccounts, ledgerTotals) {
        var cash = ledgerAccounts.filter { it.name == "Cash" }.sumOf {
            if (it.balanceType == "DR") it.openingBalance else -it.openingBalance
        }
        var bank = ledgerAccounts.filter { it.name == "Bank" }.sumOf {
            if (it.balanceType == "DR") it.openingBalance else -it.openingBalance
        }
        ledgerTotals.forEach { total ->
            when (total.accountHead) {
                "Cash" -> cash += total.amount
                "Bank" -> bank += total.amount
            }
        }
        cash to bank
    }

    val matchedTransactions = remember(transactions, activeTab) {
        transactions.filter { tx ->
            if (activeTab == "CASH") tx.mode == "CASH" else tx.mode != "CASH"
        }
    }

    deleteTargetTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { deleteTargetTx = null },
            containerColor = AppColors.cardBg,
            title = { Text("Delete this transaction?", color = AppColors.textPrimary) },
            text = {
                Text(
                    "This removes the entry and its ledger posting. This action cannot be undone.",
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTransaction(tx.id)
                    deleteTargetTx = null
                }) { Text("Delete", color = AppColors.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetTx = null }) {
                    Text("Cancel", color = AppColors.textSecondary)
                }
            }
        )
    }

    if (showAddForm) {
        BackHandler { showAddForm = false }
        AddTransactionForm(
            viewModel = viewModel,
            parties = parties,
            partiesReadState = partiesReadState,
            onDismiss = { showAddForm = false },
            modifier = modifier,
            isTablet = isTablet
        )
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = AppColors.screenBg,
            topBar = {
                TopAppBar(
                    title = { Text("Bank & Cash Register", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(AppIcons.Back, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AppColors.cardBg,
                        titleContentColor = AppColors.textPrimary
                    )
                )
            },
            floatingActionButton = {
                val fabInteractionSource =
                    remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                FloatingActionButton(
                    onClick = { showAddForm = true },
                    interactionSource = fabInteractionSource,
                    containerColor = AppColors.primary,
                    contentColor = AppColors.textOnPrimary,
                    modifier = Modifier
                        .testTag("add_manual_tx_fab")
                        .premiumFabEntrance()
                        .pressScale(interactionSource = fabInteractionSource)
                ) {
                    Icon(AppIcons.Add, contentDescription = "Add Transaction")
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .then(
                            if (isTablet) Modifier.widthIn(
                                max = windowSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified
                            )
                            else Modifier
                        )
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isTablet) 24.dp else 16.dp,
                            vertical = if (isTablet) 16.dp else 8.dp
                        )
                ) {
                    // Two Account Summary Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .premiumClickable { activeTab = "CASH" },
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            elevation = CardDefaults.cardElevation(0.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(if (isTablet) 16.dp else 16.dp)) {
                                Text(
                                    "Cash Account",
                                    fontSize = if (isTablet) 13.sp else 13.sp,
                                    color = AppColors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(if (isTablet) 8.dp else 8.dp))
                                Text(
                                    Utils.formatIndianCurrency(cashTotal),
                                    fontSize = if (isTablet) 20.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cashTotal >= 0) AppColors.success else AppColors.error
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .premiumClickable { activeTab = "BANK" },
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            elevation = CardDefaults.cardElevation(0.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(if (isTablet) 16.dp else 16.dp)) {
                                Text(
                                    "Bank & Online",
                                    fontSize = if (isTablet) 13.sp else 13.sp,
                                    color = AppColors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(if (isTablet) 8.dp else 8.dp))
                                Text(
                                    Utils.formatIndianCurrency(bankTotal),
                                    fontSize = if (isTablet) 20.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bankTotal >= 0) AppColors.success else AppColors.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isTablet) 16.dp else 16.dp))

                    Text(
                        text = if (activeTab == "CASH") "Recent Cash Movements" else "Bank & Online Transactions",
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTablet) 16.sp else 16.sp,
                        color = AppColors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(if (isTablet) 8.dp else 8.dp))

                    UiLoadStateNotice(transactionsReadState, viewModel::retryFailedReads)
                    UiLoadStateNotice(ledgerTotalsReadState, viewModel::retryFailedReads)
                    if (transactionsReadState.blocksContent() && matchedTransactions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AppColors.primaryText)
                        }
                    } else if (matchedTransactions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No transactions logged in this tab yet",
                                color = AppColors.textHint,
                                fontSize = if (isTablet) 16.sp else 13.sp
                            )
                        }
                    } else {
                        val txListState = rememberLazyListState()
                        LazyColumn(
                            state = txListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalFadeEdges(txListState),
                            verticalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 8.dp)
                        ) {
                            items(matchedTransactions) { tx ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { deleteTargetTx = tx },
                                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                    elevation = CardDefaults.cardElevation(0.dp),
                                    shape = RoundedCornerShape(if (isTablet) 8.dp else 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (isTablet) 16.dp else 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isTablet) 42.dp else 36.dp)
                                                    .background(
                                                        if (tx.type == "RECEIPT") AppColors.successBg
                                                        else AppColors.errorBg,
                                                        shape = RoundedCornerShape(if (isTablet) 8.dp else 8.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (tx.type == "RECEIPT") AppIcons.ArrowDown else AppIcons.ArrowUp,
                                                    contentDescription = null,
                                                    tint = if (tx.type == "RECEIPT") AppColors.success else AppColors.error,
                                                    modifier = Modifier.size(if (isTablet) 20.dp else 18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(if (isTablet) 16.dp else 8.dp))
                                            Column {
                                                Text(
                                                    tx.partyName ?: "Generic / Direct",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = if (isTablet) 16.sp else 13.sp,
                                                    color = AppColors.textPrimary
                                                )
                                                Text(
                                                    "${Utils.formatDate(tx.date)}  ·  ${tx.mode}",
                                                    fontSize = if (isTablet) 13.sp else 10.sp,
                                                    color = AppColors.textSecondary
                                                )
                                                if (!tx.narration.isNullOrBlank()) {
                                                    Text(
                                                        tx.narration,
                                                        fontSize = if (isTablet) 13.sp else 10.sp,
                                                        color = AppColors.textHint
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            "${if (tx.type == "RECEIPT") "+" else "-"}${
                                                Utils.formatIndianCurrency(
                                                    tx.amount
                                                )
                                            }",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (isTablet) 16.sp else 16.sp,
                                            color = if (tx.type == "RECEIPT") AppColors.success else AppColors.error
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
private fun AddTransactionForm(
    viewModel: AppViewModel,
    parties: List<Party>,
    partiesReadState: UiLoadState<List<Party>>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    var type by remember { mutableStateOf("PAYMENT") }
    var mode by remember { mutableStateOf("CASH") }
    var amountStr by remember { mutableStateOf("") }
    var selectedParty by remember { mutableStateOf<Party?>(null) }
    var partyDropdownExpanded by remember { mutableStateOf(false) }
    var narration by remember { mutableStateOf("") }
    var chequeNo by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(Utils.formatDate(System.currentTimeMillis())) }
    val formScrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.screenBg,
        topBar = {
            TopAppBar(
                title = { Text("Log Transaction", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(AppIcons.Back, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.cardBg,
                    titleContentColor = AppColors.textPrimary
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .then(
                        if (isTablet) Modifier.widthIn(
                            max = windowSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified
                        )
                        else Modifier
                    )
                    .fillMaxSize()
                    .verticalScroll(formScrollState)
                    .verticalFadeEdges(formScrollState)
                    .padding(if (isTablet) 24.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
            ) {
                // Transaction Type (Payment or Receipt)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 8.dp)
                ) {
                    OutlinedButton(
                        onClick = { type = "PAYMENT" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (type == "PAYMENT") AppColors.errorBg else Color.Transparent
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (type == "PAYMENT") 2.dp else if (isTablet) 1.dp else 0.dp,
                            color = if (type == "PAYMENT") AppColors.error else if (isTablet) AppColors.border else Color.Transparent
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "Money Out (Payment)",
                            color = if (type == "PAYMENT") AppColors.error else AppColors.textSecondary
                        )
                    }

                    OutlinedButton(
                        onClick = { type = "RECEIPT" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (type == "RECEIPT") AppColors.successBg else Color.Transparent
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (type == "RECEIPT") 2.dp else if (isTablet) 1.dp else 0.dp,
                            color = if (type == "RECEIPT") AppColors.success else if (isTablet) AppColors.border else Color.Transparent
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "Money In (Receipt)",
                            color = if (type == "RECEIPT") AppColors.success else AppColors.textSecondary
                        )
                    }
                }

                // Payment Mode
                Text(
                    "Payment Method",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isTablet) 13.sp else 13.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 8.dp)
                ) {
                    listOf("CASH", "BANK", "UPI", "CHEQUE").forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }

                MavoTextField(
                    value = amountStr,
                    onValueChange = { amountStr = filterDecimalInput(it) },
                    label = "Transaction Amount",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_tx_amount"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(8.dp)
                )

                MavoTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = "Date (DD/MM/YYYY)",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                UiLoadStateNotice(partiesReadState, viewModel::retryFailedReads)
                Box(modifier = Modifier.fillMaxWidth()) {
                    MavoTextField(
                        value = selectedParty?.name ?: "No party (Direct Cash / Generic expense)",
                        onValueChange = {},
                        label = "Linked Party Account",
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        trailingIcon = {
                            Icon(
                                imageVector = AppIcons.ChevronDown,
                                contentDescription = null,
                                modifier = Modifier.clickable { partyDropdownExpanded = true }
                            )
                        }
                    )
                    DropdownMenu(
                        expanded = partyDropdownExpanded,
                        onDismissRequest = { partyDropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(240.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Direct Transaction)") },
                            onClick = {
                                selectedParty = null
                                partyDropdownExpanded = false
                            }
                        )
                        parties.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = {
                                    selectedParty = p
                                    partyDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (mode == "CHEQUE") {
                    MavoTextField(
                        value = chequeNo,
                        onValueChange = { chequeNo = it },
                        label = "Cheque / draft Number",
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    MavoTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = "Cleared Bank Name",
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                MavoTextField(
                    value = narration,
                    onValueChange = { narration = it },
                    label = "Memo Narration",
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                if (showError) {
                    Text(
                        "Please fill in the amount with valid number values.",
                        color = AppColors.error,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(if (isTablet) 16.dp else 16.dp))
                var isSaving by remember { mutableStateOf(false) }
                val saveCtx = androidx.compose.ui.platform.LocalContext.current
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val amt = amountStr.toDoubleOrNull()
                        val resolvedDate = Utils.parseShorthandDate(dateText)
                        if (amt == null || amt <= 0 || resolvedDate == null) {
                            showError = true
                        } else if (!isSaving) {
                            isSaving = true
                            val transactionObj = BankCashTransaction(
                                id = UUID.randomUUID().toString(),
                                type = type,
                                mode = mode,
                                amount = amt,
                                date = resolvedDate,
                                partyId = selectedParty?.id,
                                partyName = selectedParty?.name ?: "Generic Account Direct",
                                sourceVoucherId = null,
                                narration = narration,
                                chequeNo = if (mode == "CHEQUE") chequeNo else null,
                                chequeDate = if (mode == "CHEQUE") resolvedDate else null,
                                bankName = if (mode == "CHEQUE") bankName else null
                            )
                            viewModel.saveTransaction(
                                tx = transactionObj,
                                onSuccess = {
                                    isSaving = false
                                    onDismiss()
                                },
                                onError = { err ->
                                    isSaving = false
                                    android.widget.Toast.makeText(
                                        saveCtx,
                                        err.message ?: "Failed to save transaction",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTablet) 52.dp else 48.dp)
                        .testTag("save_manual_tx_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(20.dp)
                                .padding(end = if (isTablet) 8.dp else 8.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.padding(end = if (isTablet) 8.dp else 8.dp)
                        )
                    }
                    Text(
                        if (isSaving) "Saving..." else "Commit Transaction",
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTablet) 16.sp else MaterialTheme.typography.labelLarge.fontSize
                    )
                }
            }
        }
    }
}
