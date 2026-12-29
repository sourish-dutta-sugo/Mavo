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
import com.mavo.app.data.FinancialYearAuditLog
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
import java.io.FileOutputStream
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

    /** True while a list screen is in multi-select mode; the shell hides its
     *  bottom navigation, search button and add FAB so they cannot be used
     *  mid-selection. Owned here because selection state lives in screens. */
    val shellSelectionActive = MutableStateFlow(false)

    /** True while the vouchers list is scrolling down (away from the top):
     *  the shell shrinks the bottom navigation pill away and moves the
     *  create FAB to the header; scrolling back up restores both. Written
     *  only by the vouchers screen, reset on dispose. */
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

    /** True when an online lookup (PIN/IFSC/GSTIN) is waiting for consent. */
    val onlineLookupConsentRequested = MutableStateFlow(false)
    private var pendingOnlineLookupRetry: (() -> Unit)? = null
    private var pendingOnlineLookupDenied: (() -> Unit)? = null

    fun requestOnlineLookupConsent(retry: () -> Unit, onDenied: () -> Unit) {
        pendingOnlineLookupRetry = retry
        pendingOnlineLookupDenied = onDenied
        onlineLookupConsentRequested.value = true
    }

    fun grantOnlineLookupConsent() {
        val retry = pendingOnlineLookupRetry
        pendingOnlineLookupRetry = null
        pendingOnlineLookupDenied = null
        onlineLookupConsentRequested.value = false
        viewModelScope.launch(Dispatchers.IO) {
            AppPreferences.setOnlineLookupConsent(getApplication(), true)
        }
        retry?.invoke()
    }

    fun denyOnlineLookupConsent() {
        val denied = pendingOnlineLookupDenied
        pendingOnlineLookupRetry = null
        pendingOnlineLookupDenied = null
        onlineLookupConsentRequested.value = false
        denied?.invoke()
    }

    /** Set when the stored FY has ended; the UI asks before closing/carrying. */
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
            // Avoid touching the lazy repository until its IO initializer has
            // opened the database. Then combine states so an early profile
            // emission is replayed when DB initialization completes.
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
        // Start after every StateFlow exists; initializer now warms the small
        // dashboard read model before releasing the startup splash.
        initializeDatabaseAsync()
    }

    private fun recoverOrphanedRestoreBackupIfNeeded(context: Context) {
        val dbDir = context.getDatabasePath("Mavo.db").parentFile ?: return
        val dbFile = File(dbDir, "Mavo.db")
        val bakFile = File(dbDir, "Mavo.db.bak")
        if (!bakFile.exists()) return
        val dbValid = dbFile.exists() && validateBackupDatabase(dbFile)
        val bakValid = validateBackupDatabase(bakFile)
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
        // If neither validates, leave both files alone: Room reports the error
        // instead of us silently discarding either copy.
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
                repository.seedLedgersIfEmpty()
                // Read the single profile row directly and seed profileCache so
                // startupReady opens Home without a second StateFlow/Main hop.
                val initialProfile = repository.getProfileSync()
                profileCache.update(UiDataKey("profile", null), initialProfile) { it == null }
                val initialFy = initialProfile?.fyLabel?.takeIf { it.isNotBlank() }
                    ?: FinancialYearUtils.currentFinancialYearCode()
                financialYear.value = initialFy
                repository.ensureFinancialYearExists(initialFy)
                isSetupCompleted.value = initialProfile != null
                setupStatusResolved.value = true

                if (initialProfile == null) {
                    // First launch has no business data to preload.
                    dashboardDataReady.value = true
                } else {
                    // Warm compact Home data and first list pages in parallel;
                    // full vouchers/products/ledger rows stay lazy.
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
                            // Warm list datasets after Home is ready so opening Vouchers,
                            // Products, Ledgers, Reports, Bank/Cash, or Expenses shows rows on frame 1.
                            coroutineScope {
                                launch { vouchersFirstPageUiState.first { it !is UiLoadState.Loading } }
                                launch { productsUiState.first { it !is UiLoadState.Loading } }
                                launch { ledgerAccountsUiState.first { it !is UiLoadState.Loading } }
                                launch { transactionsUiState.first { it !is UiLoadState.Loading } }
                                launch { expensesUiState.first { it !is UiLoadState.Loading } }
                                launch { incomesUiState.first { it !is UiLoadState.Loading } }
                                launch { billsReceivableUiState.first { it !is UiLoadState.Loading } }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            dashboardDataReady.value = true
                        }
                    }
                }

                dbInitState.value = DbInitState.Success
                // Legacy ID cleanup is not required to open the app. Run it
                // after first content can render; its marker makes retries safe.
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
                    // One emission per query result. The old progressive
                    // chunking re-emitted 250/500/1000... rows, forcing every
                    // collecting screen to recompose and recompute its
                    // filtering/grouping/sorting on each chunk - the list
                    // looked like it was still loading long after the data
                    // had arrived. Room has already loaded the full result
                    // before the first emission, so chunking never saved
                    // any query time; LazyColumn only composes visible rows.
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
                        // Carry balances into the new year instead of silently
                        // starting it at zero. Not locked here so the user can
                        // still switch back to view the old year.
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

    /** On-demand counts for delete confirmations - screens must not subscribe
     *  to the full ledger just to show "N entries will be removed". */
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

    /** Batch delete in the ViewModel scope so leaving the screen cannot cancel it halfway. */
    fun deleteVouchersBatch(
        voucherIds: List<String>,
        onDone: (deletedCount: Int, failures: List<String>) -> Unit
    ) {
        viewModelScope.launch {
            var deletedCount = 0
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
        // Raw-SQL deletes do not reliably invalidate Room flows: restart the
        // dashboard/data reads so every screen shows the empty state at once.
        retryFailedReads()
    }

    suspend fun hasBusinessData(): Boolean = withContext(Dispatchers.IO) {
        repository.hasBusinessData()
    }

    fun backupDatabase(
        context: Context,
        password: String? = null
    ): ExportStorageManager.ExportResult? {
        val snapshotFile = File(context.cacheDir, "mavo_backup_snapshot.db")
        val zipFile = File(context.cacheDir, "mavo_backup_${System.currentTimeMillis()}.zip")
        return try {
            // Flush the write-ahead log into the main file so the copy includes recent writes.
            // Busy (first result column = 1) means the WAL was not fully checkpointed:
            // exporting without a clean checkpoint could miss newest writes, so fail.
            val checkpointed = AppDatabase.getDatabase(context).openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { it.moveToFirst() && it.getInt(0) == 0 }
            if (!checkpointed) return null
            val dbFile = context.getDatabasePath("Mavo.db")
                .let { if (it.exists()) it else context.getDatabasePath("ZeroBook.db") }
            if (!dbFile.exists()) return null
            // Export a portable single-file SQLite snapshot from the live SQLCipher DB.
            // When the user sets a backup password, the outer `.zip.enc` is AES-256-GCM encrypted,
            // keeping the backup strongly protected AND restorable on any new device/OS.
            snapshotFile.delete()
            com.mavo.app.data.SqlCipherSupport.exportPortableSnapshot(context, snapshotFile)
            if (!isSqliteFile(snapshotFile)) return null
            // One archive: the database plus user assets (logos, signatures,
            // receipt images, attachments) under filesDir/Mavo.
            // Enforce the same limits restoreDatabase checks so exported archives
            // are always restorable.
            val assetsDir = File(context.filesDir, "Mavo")
            val assetFiles = if (assetsDir.exists()) {
                assetsDir.walkTopDown().filter { it.isFile }.toList()
            } else {
                emptyList()
            }
            val dbBytes = snapshotFile.length()
            if (dbBytes > BACKUP_MAX_ENTRY_BYTES) {
                throw IllegalStateException("Backup exceeds the 100 MiB per-file restore limit.")
            }
            var entryCount = 1
            var totalBytes = dbBytes
            for (asset in assetFiles) {
                entryCount++
                if (entryCount > BACKUP_MAX_ENTRIES) {
                    throw IllegalStateException("Backup exceeds the $BACKUP_MAX_ENTRIES file restore limit.")
                }
                val assetBytes = asset.length()
                if (assetBytes > BACKUP_MAX_ENTRY_BYTES) {
                    throw IllegalStateException("Backup asset '${asset.name}' exceeds the 100 MiB per-file restore limit.")
                }
                totalBytes += assetBytes
                if (totalBytes > BACKUP_MAX_TOTAL_BYTES) {
                    throw IllegalStateException("Backup exceeds the 250 MiB total restore limit.")
                }
            }
            java.util.zip.ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                zip.putNextEntry(java.util.zip.ZipEntry("Mavo.db"))
                FileInputStream(snapshotFile).use { input -> input.copyTo(zip) }
                zip.closeEntry()
                assetFiles.forEach { asset ->
                    val relative = asset.absolutePath
                        .removePrefix(assetsDir.absolutePath.trimEnd(File.separatorChar) + File.separatorChar)
                        .replace(File.separatorChar, '/')
                    zip.putNextEntry(java.util.zip.ZipEntry("Mavo/$relative"))
                    FileInputStream(asset).use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            if (password.isNullOrBlank()) {
                ExportStorageManager.exportFile(
                    context = context,
                    sourceFile = zipFile,
                    displayName = "Mavo_Backup_${System.currentTimeMillis()}.zip",
                    mimeType = "application/zip",
                    target = ExportTarget.Backups
                )
            } else {
                val encryptedFile =
                    File(context.cacheDir, "mavo_backup_${System.currentTimeMillis()}.zip.enc")
                try {
                    FileInputStream(zipFile).use { input ->
                        FileOutputStream(encryptedFile).use { output ->
                            encryptBackupStream(input, output, password)
                        }
                    }
                    ExportStorageManager.exportFile(
                        context = context,
                        sourceFile = encryptedFile,
                        displayName = "Mavo_Backup_${System.currentTimeMillis()}.zip.enc",
                        mimeType = "application/octet-stream",
                        target = ExportTarget.Backups
                    )
                } finally {
                    encryptedFile.delete()
                }
            }
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            snapshotFile.delete()
            zipFile.delete()
        }
    }

    fun restoreDatabase(context: Context, backupFile: File, password: String? = null): Boolean {
        val dbDir = context.getDatabasePath("Mavo.db").parentFile ?: return false
        val workDir = File(dbDir, "restore_work")
        return try {
            workDir.deleteRecursively()
            workDir.mkdirs()
            var effectiveBackupFile = backupFile
            if (isEncryptedBackupFile(backupFile)) {
                if (password.isNullOrBlank()) return false
                val decryptedZip = File(workDir, "restored.zip")
                val decryptedOk = FileInputStream(backupFile).use { input ->
                    FileOutputStream(decryptedZip).use { output ->
                        decryptBackupStream(input, output, password)
                    }
                }
                if (!decryptedOk) return false
                effectiveBackupFile = decryptedZip
            }
            val isZip = isZipFile(effectiveBackupFile)
            if (!isZip && !isSqliteFile(effectiveBackupFile)) return false
            var assetStagingDir: File? = null
            val sourceDb: File
            if (isZip) {
                val assetsDir = File(workDir, "assets")
                val workDirCanonical = workDir.canonicalPath + File.separator
                val assetsDirCanonical = assetsDir.canonicalPath + File.separator
                val maxEntries = BACKUP_MAX_ENTRIES
                val maxEntryBytes = BACKUP_MAX_ENTRY_BYTES
                val maxTotalBytes = BACKUP_MAX_TOTAL_BYTES
                var entryCount = 0
                var totalBytes = 0L
                val copyBuf = ByteArray(16 * 1024)
                java.util.zip.ZipInputStream(FileInputStream(effectiveBackupFile)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        entryCount++
                        require(entryCount <= maxEntries) { "Backup archive has too many entries." }
                        val entryName = entry.name.replace('\\', '/')
                        if (!entry.isDirectory) {
                            val outFile = when {
                                entryName == "Mavo.db" -> File(workDir, "Mavo.db")
                                entryName.startsWith("Mavo/") && !entryName.contains("..") -> {
                                    val dest = File(assetsDir, entryName.removePrefix("Mavo/"))
                                    if (dest.canonicalPath.startsWith(assetsDirCanonical)) dest else null
                                }

                                else -> null
                            }
                            if (outFile != null && (outFile.canonicalPath.startsWith(
                                    workDirCanonical
                                ))
                            ) {
                                outFile.parentFile?.mkdirs()
                                var entryBytes = 0L
                                FileOutputStream(outFile).use { output ->
                                    while (true) {
                                        val read = zip.read(copyBuf)
                                        if (read <= 0) break
                                        entryBytes += read
                                        totalBytes += read
                                        require(entryBytes <= maxEntryBytes && totalBytes <= maxTotalBytes) {
                                            "Backup archive exceeds safe uncompressed size limit."
                                        }
                                        output.write(copyBuf, 0, read)
                                    }
                                }
                            }
                        }
                        entry = zip.nextEntry
                    }
                }
                sourceDb = File(workDir, "Mavo.db")
                if (!sourceDb.exists()) return false
                assetStagingDir =
                    assetsDir.takeIf { it.exists() && it.listFiles()?.isNotEmpty() == true }
            } else {
                sourceDb = effectiveBackupFile
            }
            // Full standalone validation before touching the live database.
            if (!validateBackupDatabase(sourceDb)) return false

            val dbFile = File(dbDir, "Mavo.db")
            val tempFile = File(dbDir, "Mavo_restore_tmp.db")
            // Re-encrypt the portable backup snapshot with this device's Keystore-backed SQLCipher key,
            // then validate and migrate the staged file against AppDatabase BEFORE touching the live DB.
            com.mavo.app.data.SqlCipherSupport.prepareRestoredDatabase(context, sourceDb, tempFile)
            try {
                com.mavo.app.data.SqlCipherSupport.validateStagedRoomDatabase(context, tempFile)
            } catch (validationError: Exception) {
                listOf(
                    tempFile,
                    File(dbDir, "${tempFile.name}-wal"),
                    File(dbDir, "${tempFile.name}-shm")
                )
                    .forEach { it.delete() }
                throw validationError
            }

            AppDatabase.closeAndReset()
            // Keep the current database as .bak until the restored file is
            // verified; abort (and roll back) if any file cannot be moved aside.
            val currentNames = listOf("Mavo.db", "Mavo.db-wal", "Mavo.db-shm")
            val backedUp = mutableListOf<File>()
            var moveFailed = false
            currentNames.forEach { name ->
                val file = File(dbDir, name)
                if (file.exists()) {
                    val bak = File(dbDir, "$name.bak")
                    bak.delete()
                    if (file.renameTo(bak)) backedUp += bak else moveFailed = true
                }
            }
            if (moveFailed) {
                backedUp.forEach { bak ->
                    val target = File(dbDir, bak.name.removeSuffix(".bak"))
                    if (!target.exists()) bak.renameTo(target)
                }
                tempFile.delete()
                return false
            }
            try {
                if (!tempFile.renameTo(dbFile)) {
                    FileInputStream(tempFile).use { input ->
                        FileOutputStream(dbFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    tempFile.delete()
                }
                AppDatabase.getDatabase(context).openHelper.writableDatabase
                    .query("PRAGMA integrity_check").use { cursor ->
                        require(cursor.moveToFirst() && cursor.getString(0) == "ok") { "Restored database failed integrity check." }
                    }
            } catch (restoreFailure: Exception) {
                AppDatabase.closeAndReset()
                currentNames.forEach { File(dbDir, it).delete() }
                backedUp.forEach { bak ->
                    val target = File(dbDir, bak.name.removeSuffix(".bak"))
                    if (!target.exists()) bak.renameTo(target)
                }
                if (tempFile.exists()) tempFile.delete()
                throw restoreFailure
            }
            // Database is verified: swap in any archived user assets.
            if (assetStagingDir != null) {
                val assetsTarget = File(context.filesDir, "Mavo")
                assetsTarget.deleteRecursively()
                assetStagingDir.copyRecursively(assetsTarget, overwrite = true)
            }
            backedUp.forEach { it.delete() }
            listOf(
                "ZeroBook.db", "ZeroBook.db-wal", "ZeroBook.db-shm"
            ).forEach { File(dbDir, it).delete() }
            if (backupFile.parentFile == File(
                    context.filesDir,
                    "Mavo"
                ) || backupFile.name.startsWith("restore_backup")
            ) {
                backupFile.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            workDir.deleteRecursively()
        }
    }

    fun auditLogsForYear(financialYearCode: String): Flow<List<FinancialYearAuditLog>> =
        AppDatabase.getDatabase(getApplication()).financialYearAuditLogDao()
            .getLogsForYear(financialYearCode)

    fun fetchIfscDetails(ifsc: String, onResult: (bankName: String?, branchName: String?) -> Unit) {
        // No consent popup: online lookups are already disclosed in the
        // privacy policy accepted during onboarding.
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
                // Do not switch silently: the old FY must be closed and its
                // balances carried first. The UI prompts the user to close.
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

private val backupCryptoMagic = "MAVOENC1".toByteArray(Charsets.US_ASCII)

/** True when [file] starts with the encrypted-backup magic header. */
internal fun isEncryptedBackupFile(file: File): Boolean = try {
    FileInputStream(file).use { input ->
        val header = ByteArray(backupCryptoMagic.size)
        input.read(header) == header.size && header.contentEquals(backupCryptoMagic)
    }
} catch (e: Exception) {
    false
}

private fun backupKey(password: String, salt: ByteArray): javax.crypto.SecretKey {
    val spec = javax.crypto.spec.PBEKeySpec(
        password.toCharArray(), salt, 100_000, 256
    )
    val keyBytes = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(spec).encoded
    return javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
}

/** Encrypts [input] to [output]: magic + salt + IV header, then AES-GCM ciphertext. */
internal fun encryptBackupStream(
    input: java.io.InputStream,
    output: java.io.OutputStream,
    password: String
) {
    val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
    val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
    val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(
        javax.crypto.Cipher.ENCRYPT_MODE, backupKey(password, salt),
        javax.crypto.spec.GCMParameterSpec(128, iv)
    )
    output.write(backupCryptoMagic)
    output.write(salt)
    output.write(iv)
    javax.crypto.CipherOutputStream(output, cipher).use { encrypted ->
        input.copyTo(encrypted)
    }
}

/** Decrypts a stream written by [encryptBackupStream]; null on wrong password/corruption. */
internal fun decryptBackupStream(
    input: java.io.InputStream,
    output: java.io.OutputStream,
    password: String
): Boolean {
    return try {
        val magic = ByteArray(backupCryptoMagic.size)
        if (input.read(magic) != magic.size || !magic.contentEquals(backupCryptoMagic)) return false
        val salt = ByteArray(16)
        val iv = ByteArray(12)
        if (input.read(salt) != salt.size || input.read(iv) != iv.size) return false
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.DECRYPT_MODE, backupKey(password, salt),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        javax.crypto.CipherInputStream(input, cipher).use { decrypted ->
            decrypted.copyTo(output)
        }
        true
    } catch (e: Exception) {
        false
    }
}

/** Shared backup archive safety limits enforced during both export and restore. */
private const val BACKUP_MAX_ENTRIES = 1000
private const val BACKUP_MAX_ENTRY_BYTES = 100L * 1024L * 1024L
private const val BACKUP_MAX_TOTAL_BYTES = 250L * 1024L * 1024L

/** Standalone backup validation: integrity, expected tables, schema version. */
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

/** Pure header checks (unit-testable without Android). */
internal fun isSqliteFile(file: File): Boolean = try {
    FileInputStream(file).use { input ->
        val header = ByteArray(16)
        input.read(header) == 16 && header.decodeToString().startsWith("SQLite format 3")
    }
} catch (e: Exception) {
    false
}

internal fun isZipFile(file: File): Boolean = try {
    FileInputStream(file).use { input ->
        val header = ByteArray(4)
        input.read(header) == 4 &&
                header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte() &&
                header[2] == 3.toByte() && header[3] == 4.toByte()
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

class UiDataCache<T>(private val maxEntries: Int = 3) {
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
