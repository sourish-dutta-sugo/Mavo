package com.mavo.app.ui

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.AppPreferences
import com.mavo.app.data.AppRepository
import com.mavo.app.data.BankCashTransaction
import com.mavo.app.data.BillReceivable
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DashboardLedgerAmount
import com.mavo.app.data.DashboardLowStockProduct
import com.mavo.app.data.DashboardVoucherMetrics
import com.mavo.app.data.Expense
import com.mavo.app.data.FinancialYear
import com.mavo.app.data.FinancialYearUtils
import com.mavo.app.data.Income
import com.mavo.app.data.JournalLine
import com.mavo.app.data.LedgerAccount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.PartySummary
import com.mavo.app.data.Product
import com.mavo.app.data.ReceiptAllocation
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.VoucherSaveExtras
import com.mavo.app.services.ExportStorageManager
import com.mavo.app.services.ExportTarget
import com.mavo.app.services.InvoiceGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.time.LocalDate

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
    data class VoucherPrefillRequest(
        val voucherType: String,
        val partyId: String?,
        val invoiceId: String?,
        val amount: Double?,
        val sourceVoucherId: String? = null
    )

    sealed class DbInitState {
        data object Loading : DbInitState()
        data object Success : DbInitState()
        data class Error(val message: String) : DbInitState()
    }

    val dbInitState = MutableStateFlow<DbInitState>(DbInitState.Loading)

    val shellSelectionActive = MutableStateFlow(false)

    val vouchersChromeCollapsed = MutableStateFlow(false)

    private lateinit var repository: AppRepository

    val profile: StateFlow<BusinessProfile?>
    val profileUiState: StateFlow<UiLoadState<BusinessProfile?>>
    val availableFinancialYears: StateFlow<List<String>>
    val availableFinancialYearsUiState: StateFlow<UiLoadState<List<String>>>
    val financialYearRecords: StateFlow<List<FinancialYear>>
    val parties: StateFlow<List<Party>>
    val partiesUiState: StateFlow<UiLoadState<List<Party>>>
    val products: StateFlow<List<Product>>
    val productsUiState: StateFlow<UiLoadState<List<Product>>>
    val godowns: StateFlow<List<com.mavo.app.data.Godown>>
    val vouchers: StateFlow<List<Voucher>>
    val vouchersUiState: StateFlow<UiLoadState<List<Voucher>>>
    val ledgerEntries: StateFlow<List<LedgerEntry>>
    val ledgerEntriesUiState: StateFlow<UiLoadState<List<LedgerEntry>>>
    val voucherItemsUiState: StateFlow<UiLoadState<List<VoucherItem>>>
    val transactions: StateFlow<List<BankCashTransaction>>
    val transactionsUiState: StateFlow<UiLoadState<List<BankCashTransaction>>>
    val receiptAllocations: StateFlow<List<ReceiptAllocation>>
    val receiptAllocationsUiState: StateFlow<UiLoadState<List<ReceiptAllocation>>>
    val ledgerAccounts: StateFlow<List<LedgerAccount>>
    val ledgerAccountsUiState: StateFlow<UiLoadState<List<LedgerAccount>>>
    val billsReceivable: StateFlow<List<BillReceivable>>
    val billsReceivableUiState: StateFlow<UiLoadState<List<BillReceivable>>>
    val expenses: StateFlow<List<Expense>>
    val expensesUiState: StateFlow<UiLoadState<List<Expense>>>
    val incomes: StateFlow<List<Income>>
    val incomesUiState: StateFlow<UiLoadState<List<Income>>>
    val dashboardRecentVouchersUiState: StateFlow<UiLoadState<List<Voucher>>>
    val dashboardVoucherMetricsUiState: StateFlow<UiLoadState<DashboardVoucherMetrics>>
    val dashboardBalancesUiState: StateFlow<UiLoadState<List<DashboardLedgerAmount>>>
    val dashboardCashBankOpeningsUiState: StateFlow<UiLoadState<List<DashboardLedgerAmount>>>
    val dashboardPartySummariesUiState: StateFlow<UiLoadState<List<PartySummary>>>
    val partyNameMap: StateFlow<Map<String, String>>
    val vouchersFirstPageUiState: StateFlow<UiLoadState<List<Voucher>>>
    val dashboardLowStockUiState: StateFlow<UiLoadState<List<DashboardLowStockProduct>>>
    val dashboardInventoryValueUiState: StateFlow<UiLoadState<Double>>

    private val retryGeneration = MutableStateFlow(0)
    private val profileCache = UiDataCache<BusinessProfile?>()
    private val financialYearsCache = UiDataCache<List<String>>()
    private val financialYearRecordsCache = UiDataCache<List<FinancialYear>>()
    private val partiesCache = UiDataCache<List<Party>>()
    private val productsCache = UiDataCache<List<Product>>()
    private val vouchersCache = UiDataCache<List<Voucher>>()
    private val ledgerEntriesCache = UiDataCache<List<LedgerEntry>>()
    private val voucherItemsCache = UiDataCache<List<VoucherItem>>()
    private val transactionsCache = UiDataCache<List<BankCashTransaction>>()
    private val receiptAllocationsCache = UiDataCache<List<ReceiptAllocation>>()
    private val ledgerAccountsCache = UiDataCache<List<LedgerAccount>>()
    private val billsReceivableCache = UiDataCache<List<BillReceivable>>()
    private val expensesCache = UiDataCache<List<Expense>>()
    private val incomesCache = UiDataCache<List<Income>>()
    private val dashboardRecentVouchersCache = UiDataCache<List<Voucher>>()
    private val dashboardVoucherMetricsCache = UiDataCache<DashboardVoucherMetrics>()
    private val dashboardBalancesCache = UiDataCache<List<DashboardLedgerAmount>>()
    private val dashboardCashBankOpeningsCache = UiDataCache<List<DashboardLedgerAmount>>()
    private val dashboardPartySummariesCache = UiDataCache<List<PartySummary>>()
    private val vouchersFirstPageCache = UiDataCache<List<Voucher>>()
    private val dashboardLowStockCache = UiDataCache<List<DashboardLowStockProduct>>()
    private val dashboardInventoryValueCache = UiDataCache<Double>()

    val isSetupCompleted = MutableStateFlow(false)
    val setupStatusResolved = MutableStateFlow(false)
    val dashboardDataReady = MutableStateFlow(false)
    val financialYear = MutableStateFlow(FinancialYearUtils.currentFinancialYearCode())

    val pendingFinancialYearAdvance = MutableStateFlow<String?>(null)

    fun dismissPendingFinancialYearAdvance() {
        pendingFinancialYearAdvance.value = null
    }

    val voucherPrefillRequest = MutableStateFlow<VoucherPrefillRequest?>(null)
    val openCreateParty = MutableStateFlow(false)
    val openCreateProduct = MutableStateFlow(false)
    val openCreateLedger = MutableStateFlow(false)

    fun setOpenCreateParty(open: Boolean) {
        openCreateParty.value = open
    }

    fun setOpenCreateProduct(open: Boolean) {
        openCreateProduct.value = open
    }

    fun setOpenCreateLedger(open: Boolean) {
        openCreateLedger.value = open
    }

    init {
        val monthStartCalendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val monthStart = monthStartCalendar.timeInMillis
        val monthEnd = java.util.Calendar.getInstance().apply {
            timeInMillis = monthStart
            add(java.util.Calendar.MONTH, 1)
        }.timeInMillis

        profileUiState = cachedReadState(
            dataset = "profile",
            keyFlow = flowOf<String?>(null),
            source = { repository.profile },
            cache = profileCache,
            isEmpty = { it == null }
        )
        profile = profileUiState.asCompatibilityState(null)

        availableFinancialYearsUiState = cachedReadState(
            dataset = "financial-years",
            keyFlow = flowOf<String?>(null),
            source = { repository.observeAvailableFinancialYearCodes() },
            cache = financialYearsCache,
            isEmpty = { it.isEmpty() }
        )
        availableFinancialYears = availableFinancialYearsUiState.asCompatibilityState(
            FinancialYearUtils.buildGeneratedYears()
        )
        financialYearRecords = cachedReadState(
            dataset = "financial-year-records",
            keyFlow = flowOf<String?>(null),
            source = { repository.financialYears },
            cache = financialYearRecordsCache,
            isEmpty = { it.isEmpty() }
        ).asCompatibilityState(emptyList())

        partiesUiState = cachedReadState(
            "parties", financialYear.asCacheKeyFlow(),
            { repository.observeParties(checkNotNull(it)) }, partiesCache
        ) { it.isEmpty() }
        parties = partiesUiState.asCompatibilityState(emptyList())
        productsUiState = cachedReadState(
            "products", financialYear.asCacheKeyFlow(),
            { repository.observeProducts(checkNotNull(it)) }, productsCache
        ) { it.isEmpty() }
        products = productsUiState.asCompatibilityState(emptyList())
        godowns = flow {
            dbInitState.first { it is DbInitState.Success }
            emitAll(repository.observeGodowns())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        vouchersUiState = cachedReadState(
            "vouchers", financialYear.asCacheKeyFlow(),
            { repository.observeVouchers(checkNotNull(it)) }, vouchersCache
        ) { it.isEmpty() }
        vouchers = vouchersUiState.asCompatibilityState(emptyList())
        ledgerEntriesUiState = cachedReadState(
            "ledger-entries", financialYear.asCacheKeyFlow(),
            { repository.observeLedgerEntries(checkNotNull(it)) }, ledgerEntriesCache
        ) { it.isEmpty() }
        ledgerEntries = ledgerEntriesUiState.asCompatibilityState(emptyList())
        voucherItemsUiState = cachedReadState(
            "voucher-items", financialYear.asCacheKeyFlow(),
            { repository.observeVoucherItems(checkNotNull(it)) }, voucherItemsCache
        ) { it.isEmpty() }
        transactionsUiState = cachedReadState(
            "transactions", financialYear.asCacheKeyFlow(),
            { repository.observeTransactions(checkNotNull(it)) }, transactionsCache
        ) { it.isEmpty() }
        transactions = transactionsUiState.asCompatibilityState(emptyList())
        receiptAllocationsUiState = cachedReadState(
            "receipt-allocations", financialYear.asCacheKeyFlow(),
            { repository.observeReceiptAllocations(checkNotNull(it)) }, receiptAllocationsCache
        ) { it.isEmpty() }
        receiptAllocations = receiptAllocationsUiState.asCompatibilityState(emptyList())
        ledgerAccountsUiState = cachedReadState(
            "ledger-accounts", financialYear.asCacheKeyFlow(),
            { repository.observeLedgerAccounts(checkNotNull(it)) }, ledgerAccountsCache
        ) { it.isEmpty() }
        ledgerAccounts = ledgerAccountsUiState.asCompatibilityState(emptyList())
        billsReceivableUiState = cachedReadState(
            "bills-receivable", financialYear.asCacheKeyFlow(),
            { repository.observeBillsReceivable(checkNotNull(it)) }, billsReceivableCache
        ) { it.isEmpty() }
        billsReceivable = billsReceivableUiState.asCompatibilityState(emptyList())
        expensesUiState = cachedReadState(
            "expenses", financialYear.asCacheKeyFlow(),
            { repository.observeExpenses(checkNotNull(it)) }, expensesCache
        ) { it.isEmpty() }
        expenses = expensesUiState.asCompatibilityState(emptyList())
        incomesUiState = cachedReadState(
            "incomes", financialYear.asCacheKeyFlow(),
            { repository.observeIncomes(checkNotNull(it)) }, incomesCache
        ) { it.isEmpty() }
        incomes = incomesUiState.asCompatibilityState(emptyList())
        dashboardRecentVouchersUiState = cachedReadState(
            "dashboard-recent-vouchers", financialYear.asCacheKeyFlow(),
            { repository.observeRecentVouchers(checkNotNull(it)) }, dashboardRecentVouchersCache
        ) { it.isEmpty() }
        dashboardVoucherMetricsUiState = cachedReadState(
            "dashboard-voucher-metrics-$monthStart", financialYear.asCacheKeyFlow(),
            { repository.observeDashboardVoucherMetrics(checkNotNull(it), monthStart, monthEnd) },
            dashboardVoucherMetricsCache
        ) { false }
        dashboardBalancesUiState = cachedReadState(
            "dashboard-balances", financialYear.asCacheKeyFlow(),
            { repository.observeDashboardBalances(checkNotNull(it)) }, dashboardBalancesCache
        ) { it.isEmpty() }
        dashboardCashBankOpeningsUiState = cachedReadState(
            "dashboard-cash-bank-openings", financialYear.asCacheKeyFlow(),
            { repository.observeCashBankOpeningBalances(checkNotNull(it)) },
            dashboardCashBankOpeningsCache
        ) { it.isEmpty() }
        dashboardPartySummariesUiState = cachedReadState(
            "dashboard-party-summaries", financialYear.asCacheKeyFlow(),
            { repository.observePartySummaries(checkNotNull(it)) },
            dashboardPartySummariesCache
        ) { it.isEmpty() }
        partyNameMap = dashboardPartySummariesUiState
            .map { state ->
                val list = when (state) {
                    is UiLoadState.Content -> state.value
                    is UiLoadState.Empty -> state.value
                    is UiLoadState.Error -> state.cachedValue.orEmpty()
                    UiLoadState.Loading -> emptyList()
                }
                list.associate { it.id to it.name }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyMap()
            )
        vouchersFirstPageUiState = cachedReadState(
            "vouchers-page-$LIST_PAGE_SIZE", financialYear.asCacheKeyFlow(),
            { repository.observeVouchersPage(checkNotNull(it), limit = LIST_PAGE_SIZE) },
            vouchersFirstPageCache
        ) { it.isEmpty() }
        dashboardLowStockUiState = cachedReadState(
            "dashboard-low-stock", flowOf(null),
            { repository.observeDashboardLowStockProducts() }, dashboardLowStockCache
        ) { it.isEmpty() }
        dashboardInventoryValueUiState = cachedReadState(
            "dashboard-inventory-value",
            financialYear.asCacheKeyFlow(),
            { repository.observeDashboardInventoryValue(checkNotNull(it)) },
            dashboardInventoryValueCache
        ) { false }

        viewModelScope.launch {
            dbInitState.first { it is DbInitState.Success }
            combine(profileUiState, dbInitState) { state, initState -> state to initState }
                .collect { (state, initState) ->
                    if (initState !is DbInitState.Success) return@collect
                    if (state == UiLoadState.Loading ||
                        state is UiLoadState.Error && !state.hasCachedValue
                    ) {
                        return@collect
                    }
                    val prof = when (state) {
                        is UiLoadState.Content -> state.value
                        is UiLoadState.Empty -> state.value
                        is UiLoadState.Error -> state.cachedValue
                        UiLoadState.Loading -> null
                    }
                    setupStatusResolved.value = true
                    isSetupCompleted.value = prof != null
                    val resolvedFy = prof?.fyLabel?.takeIf { it.isNotBlank() }
                        ?: FinancialYearUtils.currentFinancialYearCode()
                    val previousFy = financialYear.value
                    financialYear.value = resolvedFy
                    if (previousFy != resolvedFy) {
                        repository.ensureFinancialYearExists(resolvedFy)
                    }
                }
        }
        initializeDatabaseAsync()
    }

    private fun recoverOrphanedRestoreBackupIfNeeded(context: Context) {
        val dbDir = context.getDatabasePath("Mavo.db").parentFile ?: return
        val dbFile = File(dbDir, "Mavo.db")
        val bakFile = File(dbDir, "Mavo.db.bak")
        if (!bakFile.exists()) return
        val dbValid = dbFile.exists() && isDatabaseReadable(context, dbFile)
        val bakValid = isDatabaseReadable(context, bakFile)
        if (bakValid && !dbValid) {
            listOf("Mavo.db", "Mavo.db-wal", "Mavo.db-shm").forEach { name ->
                val bak = File(dbDir, "$name.bak")
                val target = File(dbDir, name)
                if (bak.exists()) {
                    target.delete()
                    bak.renameTo(target)
                }
            }
        } else if (dbValid) {
            listOf("Mavo.db", "Mavo.db-wal", "Mavo.db-shm").forEach { name ->
                File(dbDir, "$name.bak").delete()
            }
        }
        val vaultBlobsDir = com.mavo.app.data.storage.EncryptedFileVault.blobsDir(context)
        val vaultBlobsBak = File(context.filesDir, "vault/blobs.bak")
        if (vaultBlobsBak.exists()) {
            val hasBlobs = vaultBlobsDir.exists() &&
                    vaultBlobsDir.listFiles()?.isNotEmpty() == true
            if (!hasBlobs) {
                vaultBlobsDir.deleteRecursively()
                vaultBlobsBak.renameTo(vaultBlobsDir)
            } else {
                vaultBlobsBak.deleteRecursively()
            }
        }
    }

    private fun isDatabaseReadable(context: Context, file: File): Boolean =
        if (com.mavo.app.data.SqlCipherSupport.isPlaintextSqlite(file)) {
            validateBackupDatabase(file)
        } else {
            com.mavo.app.data.SqlCipherSupport.verifyEncryptedDatabaseReadable(context, file)
        }

    private fun initializeDatabaseAsync() {
        dbInitState.value = DbInitState.Loading
        setupStatusResolved.value = false
        dashboardDataReady.value = false
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                recoverOrphanedRestoreBackupIfNeeded(app)
                val db = AppDatabase.getDatabase(app)
                db.openHelper.writableDatabase
                repository = AppRepository(db)
                repository.ensureDefaultGodown()
                repository.seedLedgersIfEmpty()
                val initialProfile = repository.getProfileSync()
                profileCache.update(UiDataKey("profile", null), initialProfile) { it == null }
                val initialFy = initialProfile?.fyLabel?.takeIf { it.isNotBlank() }
                    ?: FinancialYearUtils.currentFinancialYearCode()
                financialYear.value = initialFy
                repository.ensureFinancialYearExists(initialFy)
                isSetupCompleted.value = initialProfile != null
                setupStatusResolved.value = true

                if (initialProfile == null) {
                    dashboardDataReady.value = true
                } else {
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            coroutineScope {
                                launch { dashboardRecentVouchersUiState.first { it !is UiLoadState.Loading } }
                                launch { dashboardVoucherMetricsUiState.first { it !is UiLoadState.Loading } }
                                launch { dashboardBalancesUiState.first { it !is UiLoadState.Loading } }
                                launch { dashboardCashBankOpeningsUiState.first { it !is UiLoadState.Loading } }
                                launch { dashboardPartySummariesUiState.first { it !is UiLoadState.Loading } }
                                launch { dashboardInventoryValueUiState.first { it !is UiLoadState.Loading } }
                            }
                            dashboardDataReady.value = true
                            coroutineScope {
                                launch { vouchersFirstPageUiState.first { it !is UiLoadState.Loading } }
                                launch { ledgerAccountsUiState.first { it !is UiLoadState.Loading } }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            dashboardDataReady.value = true
                        }
                    }
                }

                dbInitState.value = DbInitState.Success
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching { repository.backfillLedgerEntryPartyIds() }
                        .onFailure { it.printStackTrace() }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                dbInitState.value =
                    DbInitState.Error(e.localizedMessage ?: "Failed to initialize SQLite Database.")
            }
        }
    }

    fun retryDbInit() {
        AppDatabase.closeAndReset()
        retryGeneration.value += 1
        initializeDatabaseAsync()
    }

    private fun <T> cachedReadState(
        dataset: String,
        keyFlow: Flow<String?>,
        source: (String?) -> Flow<T>,
        cache: UiDataCache<T>,
        isEmpty: (T) -> Boolean
    ): StateFlow<UiLoadState<T>> =
        combine(keyFlow, retryGeneration) { financialYearCode, _ -> financialYearCode }
            .flatMapLatest { financialYearCode ->
                val key = UiDataKey(dataset, financialYearCode)
                flow { emitAll(source(financialYearCode)) }
                    .map { value -> cache.update(key, value, isEmpty) }
                    .onStart { emit(cache.currentState(key, isEmpty)) }
                    .catch { cause -> emit(cache.error(key, cause)) }
                    .flowOn(Dispatchers.IO)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = UiLoadState.Loading
            )

    private fun <T> StateFlow<UiLoadState<T>>.asCompatibilityState(
        initialValue: T
    ): StateFlow<T> =
        map { state ->
            when (state) {
                is UiLoadState.Content -> state.value
                is UiLoadState.Empty -> state.value
                is UiLoadState.Error ->
                    if (state.hasCachedValue) state.cachedValue ?: initialValue else initialValue

                UiLoadState.Loading -> initialValue
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = initialValue
        )

    fun retryFailedReads() {
        retryGeneration.value += 1
    }

    fun insertAllocation(allocation: ReceiptAllocation) {
        viewModelScope.launch {
            runCatching {
                repository.insertAllocation(allocation.copy(financialYearCode = financialYear.value))
            }.onFailure(::showDefaultError)
        }
    }

    fun insertLedgerAccount(account: LedgerAccount) {
        viewModelScope.launch {
            runCatching {
                repository.insertLedgerAccount(account, financialYear.value)
            }.onFailure(::showDefaultError)
        }
    }

    fun deleteLedgerAccount(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteLedgerAccount(id) }.onFailure(::showDefaultError)
        }
    }

    private fun showDefaultError(error: Throwable) {
        Toast.makeText(
            getApplication(),
            error.message ?: "Operation failed.",
            Toast.LENGTH_LONG
        ).show()
    }

    fun saveProfile(
        profile: BusinessProfile,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.insertProfile(profile.copy(fyLabel = financialYear.value))
            }.onSuccess {
                setupStatusResolved.value = true
                isSetupCompleted.value = true
                onSuccess()
            }.onFailure(onError)
        }
    }

    fun updateProfile(
        profile: BusinessProfile,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.insertProfile(profile)
            }.onSuccess {
                setupStatusResolved.value = true
                onSuccess()
            }.onFailure(onError)
        }
    }

    fun switchFinancialYear(financialYearCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val targetRecord = repository.getFinancialYearRecord(financialYearCode)
                require(targetRecord?.isLocked != true) {
                    "Financial year $financialYearCode is locked and cannot be opened."
                }
                val currentFinancialYearCode = financialYear.value
                if (currentFinancialYearCode != financialYearCode) {
                    val currentRecord = repository.getFinancialYearRecord(currentFinancialYearCode)
                    val movingForward = runCatching {
                        FinancialYearUtils.startDateFor(financialYearCode)
                            .isAfter(FinancialYearUtils.startDateFor(currentFinancialYearCode))
                    }.getOrDefault(false)
                    if (
                        movingForward &&
                        currentRecord?.isClosed != true &&
                        repository.hasFinancialYearData(currentFinancialYearCode)
                    ) {
                        repository.closeFinancialYear(
                            sourceFinancialYearCode = currentFinancialYearCode,
                            targetFinancialYearCode = financialYearCode,
                            lockSourceYear = false
                        )
                    }
                }
                repository.ensureFinancialYearExists(financialYearCode)
                financialYear.value = financialYearCode
                profile.value?.let { repository.insertProfile(it.copy(fyLabel = financialYearCode)) }
            }.onSuccess {
                onSuccess()
            }.onFailure(::showDefaultError)
        }
    }

    fun saveParty(
        party: Party,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.insertParty(party, financialYear.value)
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun updateParty(
        party: Party,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateParty(party, financialYear.value)
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun getPartyById(partyId: String): Party? = parties.value.find { it.id == partyId }

    suspend fun getPartyByIdSync(partyId: String): Party? = repository.getPartyById(partyId)

    fun observeVouchersPage(
        statusFilter: String,
        typeFilter: String,
        limit: Int
    ): Flow<List<Voucher>> =
        financialYear.flatMapLatest { fy ->
            repository.observeVouchersPage(fy, statusFilter, typeFilter, limit)
        }.flowOn(Dispatchers.IO)

    fun observePartiesPage(
        typeFilter: String,
        limit: Int
    ): Flow<List<PartySummary>> =
        financialYear.flatMapLatest { fy ->
            repository.observePartiesPage(fy, typeFilter, limit)
        }.flowOn(Dispatchers.IO)

    companion object {
        const val LIST_PAGE_SIZE = 60
    }

    fun deleteParty(partyId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteParty(partyId, financialYear.value) }
                .onFailure(::showDefaultError)
        }
    }

    suspend fun deletePartyAndAwait(partyId: String): Result<Unit> =
        runCatching { repository.deleteParty(partyId, financialYear.value) }

    fun saveProduct(
        product: Product,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.insertProduct(product, financialYear.value)
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun saveGodown(godown: com.mavo.app.data.Godown) {
        viewModelScope.launch {
            runCatching { repository.insertGodown(godown) }.onFailure(::showDefaultError)
        }
    }

    fun deleteGodown(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteGodown(id) }.onFailure(::showDefaultError)
        }
    }

    suspend fun deleteGodownAndAwait(id: String): Result<Unit> =
        runCatching { repository.deleteGodown(id) }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteProduct(productId) }.onFailure(::showDefaultError)
        }
    }

    suspend fun deleteProductAndAwait(productId: String): Result<Unit> =
        runCatching { repository.deleteProduct(productId) }

    private fun financialYearForDate(timestamp: Long): String =
        if (timestamp > 0) FinancialYearUtils.financialYearCodeFor(timestamp) else financialYear.value

    fun saveExpense(
        expense: Expense,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.insertExpense(expense.copy(fyLabel = financialYearForDate(expense.date)))
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteExpense(expenseId) }.onFailure(::showDefaultError)
        }
    }

    fun saveIncome(
        income: Income,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.insertIncome(income.copy(fyLabel = financialYearForDate(income.date)))
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun deleteIncome(incomeId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteIncome(incomeId) }.onFailure(::showDefaultError)
        }
    }

    suspend fun generateNextVoucherNo(type: String, timestamp: Long): String =
        repository.generateNextVoucherNo(type, timestamp)

    suspend fun getVoucherSaveExtras(voucherId: String): VoucherSaveExtras =
        repository.getVoucherSaveExtras(voucherId)

    suspend fun getJournalLinesForVoucher(voucherId: String) =
        repository.getJournalLinesForVoucher(voucherId)

    suspend fun countLedgerEntriesForVouchers(voucherIds: List<String>): Int =
        repository.countLedgerEntriesForVouchers(voucherIds)

    suspend fun countLedgerEntriesForParties(
        partyIds: List<String>,
        legacyHeads: List<String>
    ): Int = repository.countLedgerEntriesForParties(partyIds, legacyHeads)

    fun ledgerEntriesForParty(partyId: String, legacyHead: String) =
        repository.observeEntriesForParty(partyId, legacyHead)

    fun saveVoucher(
        voucher: Voucher,
        items: List<VoucherItem>,
        partyName: String?,
        extras: VoucherSaveExtras = VoucherSaveExtras(),
        allocations: List<ReceiptAllocation> = emptyList(),
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                val voucherFinancialYear = financialYearForDate(voucher.date)
                repository.saveAndPostVoucher(
                    voucher = voucher.copy(financialYearCode = voucherFinancialYear),
                    items = items.map { it.copy(financialYearCode = voucherFinancialYear) },
                    partyName = partyName,
                    extras = extras,
                    allocations = allocations.map {
                        it.copy(financialYearCode = voucherFinancialYear)
                    }
                )
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun saveJournalVoucher(
        voucher: Voucher,
        lines: List<JournalLine>,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveJournalVoucher(
                    voucher = voucher.copy(financialYearCode = financialYearForDate(voucher.date)),
                    lines = lines
                )
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun closeFinancialYear(
        sourceFinancialYearCode: String,
        targetFinancialYearCode: String = FinancialYearUtils.nextFinancialYear(
            sourceFinancialYearCode
        ),
        lockSourceYear: Boolean,
        onSuccess: (AppRepository.FinancialYearCloseResult) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.closeFinancialYear(
                    sourceFinancialYearCode = sourceFinancialYearCode,
                    targetFinancialYearCode = targetFinancialYearCode,
                    lockSourceYear = lockSourceYear
                )
            }.onSuccess(onSuccess).onFailure(onError)
        }
    }

    fun deleteVoucher(voucherId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteVoucher(voucherId) }.onFailure(::showDefaultError)
        }
    }

    suspend fun deleteVoucherAndAwait(voucherId: String): Result<Unit> =
        runCatching { repository.deleteVoucher(voucherId) }

    fun deleteVouchersBatch(
        voucherIds: List<String>,
        onDone: (deletedCount: Int, failures: List<String>) -> Unit,
        onProgress: (doneCount: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            var deletedCount = 0
            var doneCount = 0
            val failures = mutableListOf<String>()
            voucherIds.forEach { id ->
                try {
                    repository.deleteVoucher(id)
                    deletedCount++
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failures += (e.message ?: "Delete failed")
                }
                doneCount++
                onProgress(doneCount, voucherIds.size)
            }
            onDone(deletedCount, failures)
        }
    }

    fun getVoucherById(voucherId: String): Voucher? = vouchers.value.find { it.id == voucherId }

    suspend fun getVoucherByIdSync(voucherId: String): Voucher? =
        repository.getVoucherById(voucherId)

    suspend fun getAllocationsForReceiptSync(receiptId: String): List<ReceiptAllocation> =
        withContext(Dispatchers.IO) {
            AppDatabase.getDatabase(getApplication()).receiptAllocationDao()
                .getAllocationsForReceiptSync(receiptId)
        }

    fun getItemsForVoucher(voucherId: String) = repository.getItemsForVoucher(voucherId)

    suspend fun getInvoiceRenderBundle(voucherId: String): InvoiceGenerator.InvoiceRenderBundle? =
        InvoiceGenerator.buildRenderBundleWithTypeAware(getApplication(), voucherId)

    suspend fun getSaleVoucherReferenceFields(voucherId: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(getApplication())
            val cursor = db.openHelper.readableDatabase.query(
                """
                SELECT COALESCE(NULLIF(reference_no, ''), NULLIF(referenceNo, ''), ''),
                       COALESCE(NULLIF(other_references, ''), '')
                FROM vouchers
                WHERE id = ?
                """.trimIndent(),
                arrayOf(voucherId)
            )
            cursor.use {
                if (it.moveToFirst()) {
                    it.getString(0).orEmpty() to it.getString(1).orEmpty()
                } else {
                    "" to ""
                }
            }
        }

    fun syncSaleVoucherReferenceFields(
        voucherId: String,
        referenceNo: String,
        otherReferences: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(getApplication())
            db.openHelper.writableDatabase.execSQL(
                """
                UPDATE vouchers
                SET reference_no = ?,
                    other_references = ?
                WHERE id = ?
                """.trimIndent(),
                arrayOf(referenceNo, otherReferences, voucherId)
            )
        }
    }

    fun saveTransaction(
        tx: BankCashTransaction,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = ::showDefaultError
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveBankCashTransaction(
                    tx.copy(
                        financialYearCode = financialYearForDate(
                            tx.date
                        )
                    )
                )
            }.onSuccess { onSuccess() }.onFailure(onError)
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteTransaction(txId) }.onFailure(::showDefaultError)
        }
    }

    fun setVoucherPrefillRequest(request: VoucherPrefillRequest?) {
        voucherPrefillRequest.value = request
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.insertSampleData()
        }
    }

    suspend fun deleteAllBusinessData() = withContext(Dispatchers.IO) {
        repository.deleteAllBusinessData(financialYear.value)
        retryFailedReads()
    }

    suspend fun hasBusinessData(): Boolean = withContext(Dispatchers.IO) {
        repository.hasBusinessData()
    }

    fun backupDatabase(
        context: Context,
        password: String? = null
    ): ExportStorageManager.ExportResult? {
        val ts = System.currentTimeMillis()
        val isEncrypted = !password.isNullOrBlank()
        val ext = if (isEncrypted) "zip.enc" else "zip"
        val displayName = "Mavo_Backup_$ts.$ext"
        val bundleFile = File(context.cacheDir, "mavo_backup_$ts.$ext")
        return try {
            val checkpointed = AppDatabase.getDatabase(context).openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { it.moveToFirst() && it.getInt(0) == 0 }
            if (!checkpointed) return null
            val dbFile = context.getDatabasePath("Mavo.db")
                .let { if (it.exists()) it else context.getDatabasePath("ZeroBook.db") }
            if (!dbFile.exists()) return null

            val bundleResult = com.mavo.app.data.storage.BackupBundleManager.exportBundle(
                context = context,
                outputFile = bundleFile,
                password = password
            )
            val exported = ExportStorageManager.exportFile(
                context = context,
                sourceFile = bundleResult.file,
                displayName = displayName,
                mimeType = if (isEncrypted) "application/octet-stream" else "application/zip",
                target = ExportTarget.Backups
            )
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    com.mavo.app.data.storage.OpsDatabase.getDatabase(context)
                        .backupHistoryDao()
                        .insert(
                            com.mavo.app.data.storage.BackupHistoryEntity(
                                direction = com.mavo.app.data.storage.BackupDirection.EXPORT,
                                provider = com.mavo.app.data.storage.BackupProvider.LOCAL_SAF,
                                bundleName = displayName,
                                remoteFileId = exported.uri.toString(),
                                bundleSha256 = bundleResult.sha256,
                                sizeBytes = bundleResult.sizeBytes,
                                dbSchemaVersion = bundleResult.schemaVersion,
                                status = "SUCCESS"
                            )
                        )
                }
            }
            exported
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            bundleFile.delete()
        }
    }

    fun restoreDatabase(context: Context, backupFile: File, password: String? = null): Boolean {
        return try {
            val result = com.mavo.app.data.storage.BackupBundleManager.restoreBundle(
                context = context,
                backupFile = backupFile,
                password = password
            )
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    com.mavo.app.data.storage.OpsDatabase.getDatabase(context)
                        .backupHistoryDao()
                        .insert(
                            com.mavo.app.data.storage.BackupHistoryEntity(
                                direction = com.mavo.app.data.storage.BackupDirection.RESTORE,
                                provider = com.mavo.app.data.storage.BackupProvider.LOCAL_SAF,
                                bundleName = backupFile.name,
                                sizeBytes = backupFile.length(),
                                dbSchemaVersion = result.schemaVersion,
                                status = if (result.success) "SUCCESS" else "FAILED",
                                errorMessage = result.errorMessage
                            )
                        )
                }
            }
            if (result.success && (
                        backupFile.parentFile == File(context.filesDir, "Mavo") ||
                                backupFile.name.startsWith("restore_backup")
                        )
            ) {
                backupFile.delete()
            }
            result.success
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun fetchIfscDetails(ifsc: String, onResult: (bankName: String?, branchName: String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val responseText = httpGetWithRetry("https://ifsc.razorpay.com/$ifsc")
                    ?: run {
                        withContext(Dispatchers.Main) { onResult(null, null) }
                        return@launch
                    }
                val bankRegex = """"BANK"\s*:\s*"([^"]+)"""".toRegex()
                val branchRegex = """"BRANCH"\s*:\s*"([^"]+)"""".toRegex()
                val bank = bankRegex.find(responseText)?.groupValues?.get(1)
                val branch = branchRegex.find(responseText)?.groupValues?.get(1)

                withContext(Dispatchers.Main) {
                    onResult(bank, branch)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onResult(null, null)
                }
            }
        }
    }

    fun fetchGstinDetails(
        gstin: String,
        onResult: (tradeName: String?, legalName: String?) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val responseText = httpGetWithRetry("https://api.copreco.com/gstin/$gstin")
                    ?: run {
                        withContext(Dispatchers.Main) { onResult(null, null) }
                        return@launch
                    }
                val tradeNameRegex = """"tradeNam"\s*:\s*"([^"]+)"""".toRegex()
                val legalNameRegex = """"lgnm"\s*:\s*"([^"]+)"""".toRegex()
                val legalNameAltRegex = """"legalName"\s*:\s*"([^"]+)"""".toRegex()

                val trade = tradeNameRegex.find(responseText)?.groupValues?.get(1)
                val legal = legalNameRegex.find(responseText)?.groupValues?.get(1)
                    ?: legalNameAltRegex.find(responseText)?.groupValues?.get(1)

                withContext(Dispatchers.Main) {
                    onResult(trade, legal)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onResult(null, null)
                }
            }
        }
    }

    suspend fun autoAdvanceFinancialYearIfNeeded(context: Context): String? {
        val today = LocalDate.now()
        val lastCheckedDate = AppPreferences.getFyLastCheckedDate(context)
        if (lastCheckedDate == today) return null

        val activeProfile = profile.value ?: repository.getProfileSync()
        val currentFyCode =
            activeProfile?.fyLabel?.ifBlank { FinancialYearUtils.currentFinancialYearCode() }
                ?: FinancialYearUtils.currentFinancialYearCode()
        val fyEndDate = FinancialYearUtils.endDateFor(currentFyCode)
        val updatedLabel = if (today.isAfter(fyEndDate)) {
            val newFyCode = FinancialYearUtils.financialYearCodeFor(today)
            if (newFyCode != currentFyCode) {
                pendingFinancialYearAdvance.value = newFyCode
                newFyCode
            } else {
                null
            }
        } else {
            null
        }

        AppPreferences.setFyLastCheckedDate(context, today)
        return updatedLabel
    }
}

private fun MutableStateFlow<String>.asCacheKeyFlow(): Flow<String?> = map { it }

data class DashboardHeaderState(
    val fyLabel: String = FinancialYearUtils.currentFinancialYearCode(),
    val businessName: String = "",
    val gstin: String = ""
)

enum class SearchContext {
    DASHBOARD,
    VOUCHERS,
    PARTIES,
    SETTINGS
}

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchContext = MutableStateFlow(SearchContext.DASHBOARD)
    val searchContext: StateFlow<SearchContext> = _searchContext.asStateFlow()

    private val _pendingProductFocusId = MutableStateFlow<String?>(null)
    val pendingProductFocusId: StateFlow<String?> = _pendingProductFocusId.asStateFlow()

    private val _pendingSettingsAction = MutableStateFlow<String?>(null)
    val pendingSettingsAction: StateFlow<String?> = _pendingSettingsAction.asStateFlow()

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) {
            _searchQuery.value = ""
        }
    }

    fun setSearchContext(context: SearchContext) {
        _searchContext.value = context
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setPendingProductFocusId(productId: String?) {
        _pendingProductFocusId.value = productId
    }

    fun setPendingSettingsAction(actionKey: String?) {
        _pendingSettingsAction.value = actionKey
    }
}

internal fun isEncryptedBackupFile(file: File): Boolean =
    com.mavo.app.data.storage.BundleCrypto.isEncryptedFile(file)

internal fun validateBackupDatabase(file: File): Boolean {
    return !(!file.exists() || !isSqliteFile(file)) && try {
        android.database.sqlite.SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY
        ).use { sqlite ->
            val integrityOk = sqlite.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                cursor.count == 1 && cursor.moveToFirst() &&
                        cursor.getString(0).equals("ok", ignoreCase = true)
            }
            if (!integrityOk) return false
            val tables = mutableSetOf<String>()
            sqlite.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    cursor.getString(0)?.let { tables += it }
                }
            }
            if (!tables.containsAll(setOf("vouchers", "business_profile"))) return false
            val version = sqlite.rawQuery("PRAGMA user_version", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            val currentVersion =
                AppDatabase::class.java.getAnnotation(androidx.room.Database::class.java)?.version
                    ?: 18
            version in 1..currentVersion
        }
    } catch (e: Exception) {
        false
    }
}

internal fun isSqliteFile(file: File): Boolean = try {
    FileInputStream(file).use { input ->
        val header = ByteArray(16)
        input.read(header) == 16 && header.decodeToString().startsWith("SQLite format 3")
    }
} catch (e: Exception) {
    false
}

data class UiDataKey(
    val dataset: String,
    val financialYearCode: String?
)

sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Content<T>(val value: T) : UiLoadState<T>
    data class Empty<T>(val value: T) : UiLoadState<T>
    data class Error<T>(
        val cause: Throwable,
        val cachedValue: T?,
        val hasCachedValue: Boolean
    ) : UiLoadState<T>
}

class UiDataCache<T>(private val maxEntries: Int = 1) {
    private data class Snapshot<T>(val value: T)

    private val lock = Any()
    private val snapshots = object : LinkedHashMap<UiDataKey, Snapshot<T>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<UiDataKey, Snapshot<T>>?): Boolean =
            size > maxEntries
    }

    fun currentState(
        key: UiDataKey,
        isEmpty: (T) -> Boolean
    ): UiLoadState<T> = synchronized(lock) {
        val snapshot = snapshots[key] ?: return@synchronized UiLoadState.Loading
        if (isEmpty(snapshot.value)) UiLoadState.Empty(snapshot.value)
        else UiLoadState.Content(snapshot.value)
    }

    fun update(
        key: UiDataKey,
        value: T,
        isEmpty: (T) -> Boolean
    ): UiLoadState<T> = synchronized(lock) {
        snapshots[key] = Snapshot(value)
        if (isEmpty(value)) UiLoadState.Empty(value) else UiLoadState.Content(value)
    }

    fun error(key: UiDataKey, cause: Throwable): UiLoadState.Error<T> = synchronized(lock) {
        val snapshot = snapshots[key]
        UiLoadState.Error(
            cause = cause,
            cachedValue = snapshot?.value,
            hasCachedValue = snapshot != null
        )
    }
}

