package com.mavo.app.data

import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

class AppRepository(private val db: AppDatabase) {
    data class FinancialYearCloseResult(
        val sourceFinancialYearCode: String,
        val targetFinancialYearCode: String,
        val inventoryItemsCarried: Int,
        val partyBalancesCarried: Int,
        val ledgerBalancesCarried: Int,
        val lockedSourceYear: Boolean
    )

    val profile = db.businessProfileDao().getProfile()
    val financialYears = db.financialYearDao().getAllFinancialYears()

    fun observeParties(financialYearCode: String): Flow<List<Party>> =
        combine(
            db.partyDao().getAllParties(),
            db.partyFinancialYearBalanceDao().getBalancesForYear(financialYearCode)
        ) { parties, balances ->
            val balanceMap = balances.associateBy { it.partyId }
            parties.map { party ->
                balanceMap[party.id]?.let { yearBalance ->
                    party.copy(
                        openingBalance = yearBalance.openingBalance,
                        balanceType = yearBalance.balanceType
                    )
                } ?: party
            }
        }

    fun observeProducts(financialYearCode: String): Flow<List<Product>> =
        combine(
            db.productDao().getAllProducts(),
            db.productFinancialYearBalanceDao().getBalancesForYear(financialYearCode)
        ) { products, balances ->
            val balanceMap = balances.associateBy { it.productId }
            products.map { product ->
                balanceMap[product.id]?.let { yearBalance ->
                    val derivedPurchaseRate = if (yearBalance.openingStock > 0.0) {
                        yearBalance.openingStockValue / yearBalance.openingStock
                    } else {
                        product.purchaseRate
                    }
                    product.copy(
                        openingStock = yearBalance.openingStock,
                        purchaseRate = derivedPurchaseRate,
                        stockUnit = product.stockUnit.ifBlank { product.unit }
                    )
                } ?: product.copy(stockUnit = product.stockUnit.ifBlank { product.unit })
            }
        }

    fun observeVouchers(financialYearCode: String): Flow<List<Voucher>> =
        db.voucherDao().getAllVouchersForYear(financialYearCode)

    fun observeGodowns(): Flow<List<Godown>> = db.godownDao().getGodowns()

    suspend fun ensureDefaultGodown() {
        if (db.godownDao().getGodownsSync().isEmpty()) {
            db.godownDao().insertGodown(
                Godown(id = "default-godown", name = "Main Godown", isDefault = true)
            )
        }
    }

    suspend fun insertGodown(godown: Godown) {
        if (godown.isDefault) {
            db.godownDao().getGodownsSync().filter { it.isDefault && it.id != godown.id }
                .forEach { db.godownDao().insertGodown(it.copy(isDefault = false)) }
        }
        db.godownDao().insertGodown(godown)
    }

    suspend fun deleteGodown(id: String) = db.godownDao().deleteGodown(id)

    fun observeVouchersPage(
        financialYearCode: String,
        statusFilter: String = "",
        typeFilter: String = "",
        limit: Int
    ): Flow<List<Voucher>> =
        db.voucherDao().getVouchersPageForYear(financialYearCode, statusFilter, typeFilter, limit)

    fun observePartySummaries(financialYearCode: String): Flow<List<PartySummary>> =
        db.partyDao().getPartySummaries(financialYearCode)

    fun observePartiesPage(
        financialYearCode: String,
        typeFilter: String = "ALL",
        limit: Int
    ): Flow<List<PartySummary>> =
        db.partyDao().getPartiesPage(financialYearCode, typeFilter, limit)

    fun observeCashBankOpeningBalances(financialYearCode: String): Flow<List<DashboardLedgerAmount>> =
        db.ledgerAccountDao().getCashBankOpeningBalances(financialYearCode)

    fun observeRecentVouchers(financialYearCode: String): Flow<List<Voucher>> =
        db.voucherDao().getRecentVouchersForYear(financialYearCode)

    fun observeDashboardVoucherMetrics(
        financialYearCode: String,
        fromDate: Long,
        toDate: Long
    ): Flow<DashboardVoucherMetrics> =
        db.voucherDao().getDashboardVoucherMetrics(financialYearCode, fromDate, toDate)

    fun observeDashboardBalances(financialYearCode: String): Flow<List<DashboardLedgerAmount>> =
        db.ledgerDao().getDashboardBalances(financialYearCode)

    fun observeDashboardLowStockProducts(): Flow<List<DashboardLowStockProduct>> =
        db.productDao().getDashboardLowStockProducts()

    fun observeDashboardInventoryValue(financialYearCode: String): Flow<Double> =
        db.productDao().getDashboardInventoryValue(financialYearCode)

    fun observeLedgerEntries(financialYearCode: String): Flow<List<LedgerEntry>> =
        db.ledgerDao().getAllLedgerEntriesForYear(financialYearCode)

    fun observeVoucherItems(financialYearCode: String): Flow<List<VoucherItem>> =
        db.voucherItemDao().getAllItemsForYear(financialYearCode)

    /** One party's statement rows only - never the full-year ledger. */
    fun observeEntriesForParty(partyId: String, legacyHead: String): Flow<List<LedgerEntry>> =
        db.ledgerDao().getEntriesForParty(partyId, legacyHead)

    suspend fun countLedgerEntriesForVouchers(voucherIds: List<String>): Int =
        if (voucherIds.isEmpty()) 0 else db.ledgerDao().countByVoucherIds(voucherIds)

    suspend fun countLedgerEntriesForParties(
        partyIds: List<String>,
        legacyHeads: List<String>
    ): Int =
        if (partyIds.isEmpty() && legacyHeads.isEmpty()) 0
        else db.ledgerDao().countByParties(partyIds, legacyHeads)

    fun observeTransactions(financialYearCode: String): Flow<List<BankCashTransaction>> =
        db.bankCashDao().getAllTransactionsForYear(financialYearCode)

    fun observeReceiptAllocations(financialYearCode: String): Flow<List<ReceiptAllocation>> =
        db.receiptAllocationDao().getAllReceiptAllocations(financialYearCode)

    fun observeLedgerAccounts(financialYearCode: String): Flow<List<LedgerAccount>> =
        combine(
            db.ledgerAccountDao().getAllLedgerAccounts(),
            db.ledgerAccountFinancialYearBalanceDao().getBalancesForYear(financialYearCode)
        ) { accounts, balances ->
            val balanceMap = balances.associateBy { it.accountId }
            accounts.map { account ->
                balanceMap[account.id]?.let { yearBalance ->
                    account.copy(
                        openingBalance = yearBalance.openingBalance,
                        balanceType = yearBalance.balanceType
                    )
                } ?: account
            }
        }

    fun observeBillsReceivable(financialYearCode: String): Flow<List<BillReceivable>> =
        db.billReceivableDao().getAllBills(financialYearCode)

    fun observeExpenses(financialYearCode: String): Flow<List<Expense>> =
        db.expenseDao().getExpenses(financialYearCode)

    fun observeIncomes(financialYearCode: String): Flow<List<Income>> =
        db.incomeDao().getIncomes(financialYearCode)

    fun observeAvailableFinancialYearCodes(): Flow<List<String>> =
        financialYears.map { storedYears ->
            (storedYears.map { it.code } + FinancialYearUtils.buildGeneratedYears()).distinct()
                .sortedDescending()
        }

    suspend fun ensureFinancialYearExists(
        financialYearCode: String,
        sourceFinancialYearCode: String? = null
    ) {
        val existing = db.financialYearDao().getFinancialYearByCode(financialYearCode)
        if (existing == null) {
            db.financialYearDao().insertFinancialYear(
                FinancialYear(
                    code = financialYearCode,
                    startDate = FinancialYearUtils.startMillisFor(financialYearCode),
                    endDate = FinancialYearUtils.endMillisFor(financialYearCode),
                    sourceFinancialYearCode = sourceFinancialYearCode
                )
            )
        }
    }

    suspend fun insertAllocation(allocation: ReceiptAllocation) {
        ensureFinancialYearExists(allocation.financialYearCode)
        db.withTransaction {
            db.receiptAllocationDao().insertAllocation(allocation)
            recalculateOutstandingForVoucher(allocation.invoiceId)
        }
    }

    suspend fun getFinancialYearRecord(financialYearCode: String) =
        db.financialYearDao().getFinancialYearByCode(financialYearCode)

    suspend fun hasFinancialYearData(financialYearCode: String): Boolean =
        db.voucherDao().countVouchersForYear(financialYearCode) > 0 ||
                db.ledgerDao().countLedgerEntriesForYear(financialYearCode) > 0

    private suspend fun requireFinancialYearNotLocked(financialYearCode: String) {
        val yearState = db.financialYearDao().getFinancialYearByCode(financialYearCode)
        require(yearState?.isLocked != true) { "Financial year $financialYearCode is locked." }
    }

    private suspend fun requireNoLockedFinancialYear(action: String) {
        val anyLocked = db.financialYearDao().getAllFinancialYearsSync().any { it.isLocked }
        require(!anyLocked) { "A financial year is locked, so this $action is not allowed." }
    }

    // Retrieve specific items
    fun getItemsForVoucher(voucherId: String): Flow<List<VoucherItem>> =
        db.voucherItemDao().getItemsForVoucher(voucherId)

    suspend fun getItemsForVoucherSync(voucherId: String): List<VoucherItem> =
        db.voucherItemDao().getItemsForVoucherSync(voucherId)

    suspend fun getVoucherById(id: String) = db.voucherDao().getVoucherById(id)

    suspend fun getJournalLinesForVoucher(voucherId: String): List<JournalLine> {
        val draftLines = db.journalDraftLineDao().getLinesForVoucher(voucherId)
        if (draftLines.isNotEmpty()) {
            return draftLines.map { JournalLine(it.accountHead, it.debit, it.credit) }
        }
        return db.ledgerDao().getLedgerEntriesByVoucherId(voucherId)
            .sortedBy { it.createdAt }
            .map { JournalLine(it.accountHead, it.debit, it.credit) }
    }

    suspend fun getPartyById(id: String) = db.partyDao().getPartyById(id)

    suspend fun getProductById(id: String) = db.productDao().getProductById(id)

    suspend fun getVoucherSaveExtras(voucherId: String): VoucherSaveExtras {
        val cursor = db.openHelper.readableDatabase.query(
            """
            SELECT COALESCE(partial_amount_paid, 0),
                   COALESCE(partial_payment_submode, ''),
                   COALESCE(credit_due_date, ''),
                   COALESCE(remaining_credit_amount, 0),
                   COALESCE(is_advance, 0),
                   COALESCE(advance_for, ''),
                   COALESCE(NULLIF(reference_no, ''), referenceNo, ''),
                   COALESCE(other_references, '')
            FROM vouchers WHERE id = ?
            """.trimIndent(),
            arrayOf(voucherId)
        )
        cursor.use {
            return if (it.moveToFirst()) {
                VoucherSaveExtras(
                    partialAmountPaid = it.getDouble(0),
                    partialPaymentSubmode = it.getString(1).orEmpty(),
                    creditDueDate = it.getString(2).orEmpty(),
                    remainingCreditAmount = it.getDouble(3),
                    isAdvance = it.getInt(4) == 1,
                    advanceFor = it.getString(5).orEmpty(),
                    referenceNo = it.getString(6).orEmpty(),
                    otherReferences = it.getString(7).orEmpty()
                )
            } else {
                VoucherSaveExtras()
            }
        }
    }

    // Profile Operations
    suspend fun insertProfile(profile: BusinessProfile) {
        ensureFinancialYearExists(profile.fyLabel)
        db.businessProfileDao().insertProfile(profile)
    }

    suspend fun getProfileSync(): BusinessProfile? {
        return db.businessProfileDao().getProfileSync()
    }

    // New Ledger Account Operations
    suspend fun getLedgerAccountById(id: String) = db.ledgerAccountDao().getLedgerAccountById(id)
    suspend fun getLedgerAccountByName(name: String) =
        db.ledgerAccountDao().getLedgerAccountByName(name)

    suspend fun insertLedgerAccount(account: LedgerAccount, financialYearCode: String) {
        ensureFinancialYearExists(financialYearCode)
        db.withTransaction {
            // Renaming an account must move its history with it; entries are
            // headed by name (party entries as "Party: <name>").
            val existing = db.ledgerAccountDao().getLedgerAccountById(account.id)
            if (existing != null && existing.name != account.name) {
                val sql = db.openHelper.writableDatabase
                if (existing.partyId != null) {
                    sql.execSQL(
                        "UPDATE ledger_entries SET accountHead = ? WHERE partyId = ?",
                        arrayOf<Any?>("Party: ${account.name}", existing.partyId)
                    )
                    sql.execSQL(
                        "UPDATE journal_draft_lines SET accountHead = ? WHERE accountHead = ?",
                        arrayOf<Any?>("Party: ${account.name}", "Party: ${existing.name}")
                    )
                } else {
                    sql.execSQL(
                        "UPDATE ledger_entries SET accountHead = ? WHERE accountHead = ?",
                        arrayOf<Any?>(account.name, existing.name)
                    )
                    sql.execSQL(
                        "UPDATE journal_draft_lines SET accountHead = ? WHERE accountHead = ?",
                        arrayOf<Any?>(account.name, existing.name)
                    )
                }
            }
            db.ledgerAccountDao().insertLedgerAccount(account)
            db.ledgerAccountFinancialYearBalanceDao().upsertBalance(
                LedgerAccountFinancialYearBalance(
                    accountId = account.id,
                    financialYearCode = financialYearCode,
                    openingBalance = account.openingBalance,
                    balanceType = account.balanceType
                )
            )
        }
    }

    suspend fun deleteLedgerAccount(id: String) = db.ledgerAccountDao().deleteLedgerAccount(id)

    suspend fun backfillLedgerEntryPartyIds() {
        val marker = db.financialYearAuditLogDao().getLog(
            financialYearCode = "SYSTEM",
            targetFinancialYearCode = "DONE",
            action = "LEDGER_PARTY_ID_BACKFILL"
        )
        if (marker != null) return

        val unmatchedEntries = db.ledgerDao().getEntriesWithNullPartyIdAndPartyPrefix()
        if (unmatchedEntries.isEmpty()) {
            db.financialYearAuditLogDao().insertLog(
                FinancialYearAuditLog(
                    id = UUID.randomUUID().toString(),
                    action = "LEDGER_PARTY_ID_BACKFILL",
                    financialYearCode = "SYSTEM",
                    targetFinancialYearCode = "DONE",
                    detailsJson = "{}"
                )
            )
            return
        }

        val allParties = db.partyDao().getAllPartiesSync()
        val nameToId = allParties.groupBy { it.name }
        val entryIdsByPartyId = linkedMapOf<String, MutableList<String>>()
        var ambiguousCount = 0
        var unmatchedCount = 0
        val ambiguousNames = linkedSetOf<String>()
        for (entry in unmatchedEntries) {
            val partyName = entry.accountHead.removePrefix("Party: ")
            val matches = nameToId[partyName]
            when {
                matches == null || matches.isEmpty() -> unmatchedCount++
                matches.size == 1 -> {
                    entryIdsByPartyId.getOrPut(matches.first().id) { mutableListOf() }.add(entry.id)
                }
                else -> {
                    ambiguousCount++
                    ambiguousNames.add(partyName)
                }
            }
        }
        var updatedCount = 0
        db.withTransaction {
            entryIdsByPartyId.forEach { (partyId, ids) ->
                ids.chunked(500).forEach { chunk ->
                    db.ledgerDao().updatePartyIdBulk(chunk, partyId)
                }
                updatedCount += ids.size
            }
            db.financialYearAuditLogDao().insertLog(
                FinancialYearAuditLog(
                    id = UUID.randomUUID().toString(),
                    action = "LEDGER_PARTY_ID_BACKFILL",
                    financialYearCode = "SYSTEM",
                    targetFinancialYearCode = "DONE",
                    detailsJson = "{\"updated\":$updatedCount,\"ambiguous\":$ambiguousCount,\"unmatched\":$unmatchedCount}"
                )
            )
        }
        Log.i(
            "MavoMigration",
            "Ledger partyId backfill: $updatedCount matched, $ambiguousCount ambiguous (duplicate names), $unmatchedCount unmatched."
        )
        if (ambiguousNames.isNotEmpty()) {
            Log.w(
                "MavoMigration",
                "Ledger partyId backfill ambiguous party names: ${
                    ambiguousNames.sorted().joinToString()
                }"
            )
        }
    }

    suspend fun seedLedgersIfEmpty() {
        // Avoid opening a write transaction and loading all party accounts on every launch.
        if (db.ledgerAccountDao().hasAnyLedgerAccount() != null) return
        db.withTransaction {
            if (db.ledgerAccountDao().hasAnyLedgerAccount() == null) {
                val systemLedgers = listOf(
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Cash",
                        "Cash-in-Hand",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Bank",
                        "Bank Accounts",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Sales Account",
                        "Sales Accounts",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Sales Return",
                        "Sales Accounts",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Purchase Account",
                        "Purchase Accounts",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Purchase Return",
                        "Purchase Accounts",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Bills Payable Account",
                        "Current Liabilities",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Bills Receivable Account",
                        "Current Assets",
                        0.0,
                        "DR",
                        1,
                        0
                    ),

                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "CGST Payable",
                        "Duties & Taxes",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "SGST Payable",
                        "Duties & Taxes",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "IGST Payable",
                        "Duties & Taxes",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "CGST Receivable",
                        "Duties & Taxes",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "SGST Receivable",
                        "Duties & Taxes",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "IGST Receivable",
                        "Duties & Taxes",
                        0.0,
                        "DR",
                        1,
                        0
                    ),

                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Round Off Account",
                        "Indirect Expenses",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Rent",
                        "Indirect Expenses",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Electricity",
                        "Indirect Expenses",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Discount Allowed",
                        "Indirect Expenses",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Discount Received",
                        "Indirect Income",
                        0.0,
                        "CR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Freight Charges",
                        "Direct Expenses",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Salaries",
                        "Direct Expenses",
                        0.0,
                        "DR",
                        1,
                        0
                    ),
                    LedgerAccount(
                        UUID.randomUUID().toString(),
                        "Capital Account",
                        "Capital Account",
                        0.0,
                        "CR",
                        1,
                        0
                    )
                )
                db.ledgerAccountDao().insertLedgerAccounts(systemLedgers)
            }
        }
    }

    // Party Operations (Synchronized with Ledger Accounts)
    suspend fun insertParty(party: Party, financialYearCode: String) {
        db.withTransaction {
            ensureFinancialYearExists(financialYearCode)
            requireFinancialYearNotLocked(financialYearCode)
            db.partyDao().insertParty(party)

            // Sync with LedgerAccount
            val existingAct = db.ledgerAccountDao().getLedgerAccountByPartyId(party.id)
            val group = if (party.type == "CUSTOMER") "Sundry Debtors" else "Sundry Creditors"
            val ledgerBalanceType = party.balanceType
            val act = existingAct?.copy(
                name = party.name,
                groupName = group,
                openingBalance = party.openingBalance,
                balanceType = ledgerBalanceType,
                gstin = party.gstin ?: "",
                phone = party.phone,
                email = party.email,
                address = party.address
            ) ?: LedgerAccount(
                id = UUID.randomUUID().toString(),
                name = party.name,
                groupName = group,
                openingBalance = party.openingBalance,
                balanceType = ledgerBalanceType,
                isSystem = 0,
                isParty = 1,
                partyId = party.id,
                gstin = party.gstin ?: "",
                phone = party.phone,
                email = party.email,
                address = party.address
            )
            db.ledgerAccountDao().insertLedgerAccount(act)
            db.partyFinancialYearBalanceDao().upsertBalance(
                PartyFinancialYearBalance(
                    partyId = party.id,
                    financialYearCode = financialYearCode,
                    openingBalance = party.openingBalance,
                    balanceType = party.balanceType
                )
            )
            db.ledgerAccountFinancialYearBalanceDao().upsertBalance(
                LedgerAccountFinancialYearBalance(
                    accountId = act.id,
                    financialYearCode = financialYearCode,
                    openingBalance = party.openingBalance,
                    balanceType = ledgerBalanceType
                )
            )
        }
    }

    suspend fun updateParty(party: Party, financialYearCode: String) {
        insertParty(party, financialYearCode)
    }

    suspend fun deleteParty(id: String, financialYearCode: String? = null) {
        db.withTransaction {
            if (financialYearCode != null) requireFinancialYearNotLocked(financialYearCode)
            requireNoLockedFinancialYear("party deletion")
            // Deleting a party also deletes its own vouchers and reverses their
            // postings (same cleanup as deleteVoucher), plus any orphan ledger
            // entries / bills left for this party (e.g. imported directly).
            db.voucherDao().getIdsByPartyId(id).forEach { deleteVoucherWithinTransaction(it) }
            db.ledgerDao().deleteEntriesByPartyId(id)
            db.partyDao().getPartyById(id)?.let { party ->
                db.ledgerDao().deleteLegacyEntriesByHead("Party: ${party.name}")
            }
            db.billReceivableDao().deleteBillsByPartyId(id)
            val account = db.ledgerAccountDao().getLedgerAccountByPartyId(id)
            db.partyDao().deleteParty(id)
            db.partyFinancialYearBalanceDao().deleteBalancesForParty(id)
            if (account != null) {
                db.ledgerAccountFinancialYearBalanceDao().deleteBalancesForAccount(account.id)
            }
            db.ledgerAccountDao().deleteLedgerAccountByParty(id)
            db.openHelper.writableDatabase.execSQL(
                "DELETE FROM reminder_schedules WHERE party_id = ?",
                arrayOf<Any?>(id)
            )
        }
    }

    // Product Operations
    suspend fun insertProduct(product: Product, financialYearCode: String) {
        ensureFinancialYearExists(financialYearCode)
        db.withTransaction {
            requireFinancialYearNotLocked(financialYearCode)
            val existing = db.productDao().getProductById(product.id)
            val resolvedStock = product.currentStock
            db.productDao().insertProduct(
                product.copy(
                    currentStock = resolvedStock,
                    stockUnit = product.stockUnit.ifBlank { product.unit }
                )
            )
            db.productFinancialYearBalanceDao().upsertBalance(
                ProductFinancialYearBalance(
                    productId = product.id,
                    financialYearCode = financialYearCode,
                    openingStock = product.openingStock,
                    openingStockValue = product.openingStock * product.purchaseRate
                )
            )
            if (existing != null && existing.openingStock != product.openingStock) {
                recalculateProductStocks(financialYearCode, setOf(product.id))
            }
        }
    }

    suspend fun deleteProduct(id: String) {
        db.withTransaction {
            requireNoLockedFinancialYear("product deletion")
            db.productDao().deleteProduct(id)
            db.productFinancialYearBalanceDao().deleteBalancesForProduct(id)
        }
    }

    suspend fun insertExpense(expense: Expense) {
        val fy = expense.fyLabel.ifBlank { getFinancialYear(expense.date) }
        val resolvedNo =
            expense.voucherNo.ifBlank { generateNextVoucherNo("EXPENSE", expense.date) }
        val voucher = Voucher(
            id = expense.id,
            voucherNo = resolvedNo,
            type = "EXPENSE",
            date = expense.date,
            partyId = null,
            narration = expense.description,
            taxableAmount = expense.amount,
            cgst = 0.0,
            sgst = 0.0,
            igst = 0.0,
            roundOff = 0.0,
            netAmount = expense.amount,
            paymentMode = expense.paymentMode,
            chequeNo = null,
            chequeDate = null,
            bankName = null,
            isIgst = false,
            referenceNo = expense.category,
            status = "POSTED",
            attachmentPath = expense.attachmentPath.ifBlank { null },
            financialYearCode = fy,
            createdAt = expense.createdAt
        )
        saveAndPostVoucher(
            voucher = voucher,
            items = emptyList(),
            partyName = null,
            extras = VoucherSaveExtras(referenceNo = expense.referenceNo)
        )
    }

    suspend fun deleteExpense(id: String) {
        db.withTransaction {
            val expense = db.expenseDao().getExpenseById(id) ?: return@withTransaction
            val yearState = db.financialYearDao().getFinancialYearByCode(expense.fyLabel)
            require(yearState?.isLocked != true) { "Financial year ${expense.fyLabel} is locked." }
            db.voucherDao().deleteVoucher(id)
            db.expenseDao().deleteExpense(id)
            db.ledgerDao().deleteLedgerEntriesForVoucher(id)
            db.bankCashDao().deleteTransactionsByVoucher(id)
        }
    }

    suspend fun insertIncome(income: Income) {
        val fy = income.fyLabel.ifBlank { getFinancialYear(income.date) }
        val resolvedNo = income.voucherNo.ifBlank { generateNextVoucherNo("INCOME", income.date) }
        val voucher = Voucher(
            id = income.id,
            voucherNo = resolvedNo,
            type = "INCOME",
            date = income.date,
            partyId = null,
            narration = income.description,
            taxableAmount = income.amount,
            cgst = 0.0,
            sgst = 0.0,
            igst = 0.0,
            roundOff = 0.0,
            netAmount = income.amount,
            paymentMode = income.paymentMode,
            chequeNo = null,
            chequeDate = null,
            bankName = null,
            isIgst = false,
            referenceNo = income.category,
            status = "POSTED",
            attachmentPath = income.attachmentPath.ifBlank { null },
            financialYearCode = fy,
            createdAt = income.createdAt
        )
        saveAndPostVoucher(
            voucher = voucher,
            items = emptyList(),
            partyName = null,
            extras = VoucherSaveExtras(referenceNo = income.referenceNo)
        )
    }

    suspend fun deleteIncome(id: String) {
        db.withTransaction {
            val income = db.incomeDao().getIncomeById(id) ?: return@withTransaction
            val yearState = db.financialYearDao().getFinancialYearByCode(income.fyLabel)
            require(yearState?.isLocked != true) { "Financial year ${income.fyLabel} is locked." }
            db.voucherDao().deleteVoucher(id)
            db.incomeDao().deleteIncome(id)
            db.ledgerDao().deleteLedgerEntriesForVoucher(id)
            db.bankCashDao().deleteTransactionsByVoucher(id)
        }
    }

    // Helpers
    fun getFinancialYear(timestamp: Long): String {
        return FinancialYearUtils.financialYearCodeFor(timestamp)
    }

    suspend fun generateNextVoucherNo(type: String, timestamp: Long): String {
        val fy = getFinancialYear(timestamp)
        ensureFinancialYearExists(fy)
        val prefix = when (type) {
            "SALE" -> "SAL"
            "PURCHASE" -> "PUR"
            "SALE_RETURN" -> "SRN"
            "PURCHASE_RETURN" -> "PRN"
            "RECEIPT" -> "RCP"
            "PAYMENT" -> "PMT"
            "DEBIT_NOTE" -> "DBN"
            "CREDIT_NOTE" -> "CRN"
            "QUOTATION" -> "QUO"
            "DELIVERY_CHALLAN" -> "DC"
            "JOURNAL" -> "JNL"
            "CONTRA" -> "CTR"
            "INQUIRY" -> "RFQ"
            "SALES_ORDER" -> "SOR"
            "PURCHASE_ORDER" -> "POR"
            "GOODS_RECEIPT_NOTE" -> "GRN"
            "MATERIAL_NOTE" -> "STK"
            "REJECTION_NOTE" -> "REJ"
            "PETTY_CASH" -> "PCV"
            "PROFORMA" -> "PFI"
            "INCOME" -> "INC"
            "EXPENSE" -> "EXP"
            else -> "VCH"
        }

        fun sequenceOf(no: String): Int {
            val parts = no.split("/")
            val tail = parts.lastOrNull() ?: return 0
            return tail.toIntOrNull()
                ?: tail.takeWhile { it.isDigit() }.toIntOrNull()
                ?: 0
        }

        val pattern = "$prefix/$fy/%"
        val currentNumbers = db.voucherDao().getVoucherNumbersByPattern(type, fy, pattern)
        val startYear = fy.takeWhile { it.isDigit() }.toIntOrNull()
        val legacyPattern =
            if (startYear != null) "$prefix/$startYear to ${startYear + 1}/%" else pattern
        val legacyNumbers = db.voucherDao().getVoucherNumbersByPattern(type, fy, legacyPattern)
        var sequenceNum = (currentNumbers + legacyNumbers).maxOfOrNull(::sequenceOf)?.plus(1) ?: 1
        while (true) {
            val candidate = "$prefix/$fy/${String.format(Locale.ENGLISH, "%04d", sequenceNum)}"
            if (db.voucherDao().countDuplicateVoucherNo(type, fy, candidate) == 0) {
                return candidate
            }
            sequenceNum++
        }
    }

    private fun additionalChargesTotal(voucher: Voucher): Double {
        if (voucher.additionalChargesJson.isBlank()) return 0.0
        val array = try {
            JSONArray(voucher.additionalChargesJson)
        } catch (e: Exception) {
            throw IllegalArgumentException(
                "Malformed additional charges JSON on voucher ${voucher.voucherNo}.",
                e
            )
        }
        return (0 until array.length()).sumOf { index ->
            array.optJSONObject(index)?.optDouble("amount", 0.0) ?: 0.0
        }
    }

    private fun additionalChargesEntry(
        voucher: Voucher,
        accountHead: String,
        isCredit: Boolean
    ): LedgerEntry? {
        val charges = additionalChargesTotal(voucher)
        if (charges <= 0.0) return null
        return LedgerEntry(
            id = UUID.randomUUID().toString(),
            accountHead = accountHead,
            voucherId = voucher.id,
            date = voucher.date,
            debit = if (isCredit) 0.0 else charges,
            credit = if (isCredit) charges else 0.0,
            narration = "Additional charges",
            createdAt = System.currentTimeMillis()
        )
    }

    /** CGST+SGST or IGST lines for one voucher side; narration wording stays per type. */
    private fun MutableList<LedgerEntry>.addGstEntries(
        voucher: Voucher,
        headSuffix: String,
        isDebit: Boolean,
        narration: (String) -> String
    ) {
        fun addEntry(prefix: String, amount: Double) {
            if (amount <= 0.0) return
            add(
                LedgerEntry(
                    id = UUID.randomUUID().toString(),
                    accountHead = "$prefix $headSuffix",
                    voucherId = voucher.id,
                    date = voucher.date,
                    debit = if (isDebit) amount else 0.0,
                    credit = if (isDebit) 0.0 else amount,
                    narration = narration(prefix),
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        // Post every non-zero component: a mixed row (CGST+SGST and IGST)
        // must still balance against the voucher totals.
        addEntry("CGST", voucher.cgst)
        addEntry("SGST", voucher.sgst)
        addEntry("IGST", voucher.igst)
    }

    private fun roundOffEntry(voucher: Voucher, positiveIsDebit: Boolean): LedgerEntry? {
        val amount = voucher.roundOff
        if (amount == 0.0) return null
        return LedgerEntry(
            id = UUID.randomUUID().toString(),
            accountHead = "Round Off Account",
            voucherId = voucher.id,
            date = voucher.date,
            debit = if (positiveIsDebit) maxOf(amount, 0.0) else maxOf(-amount, 0.0),
            credit = if (positiveIsDebit) maxOf(-amount, 0.0) else maxOf(amount, 0.0),
            narration = "Round Off adjust",
            createdAt = System.currentTimeMillis()
        )
    }

    // Comprehensive Voucher Post Logic
    suspend fun saveAndPostVoucher(
        voucher: Voucher,
        items: List<VoucherItem>,
        partyName: String?,
        extras: VoucherSaveExtras = VoucherSaveExtras(),
        allocations: List<ReceiptAllocation> = emptyList()
    ) {
        db.withTransaction {
            val resolvedFinancialYearCode =
                voucher.financialYearCode.ifBlank { getFinancialYear(voucher.date) }
            ensureFinancialYearExists(resolvedFinancialYearCode)
            val yearState = db.financialYearDao().getFinancialYearByCode(resolvedFinancialYearCode)
            require(yearState?.isLocked != true) { "Financial year $resolvedFinancialYearCode is locked." }
            if (voucher.status == "POSTED" && voucher.type in setOf("INCOME", "EXPENSE")) {
                require(voucher.referenceNo.isNotBlank()) { "Choose an income or expense category before posting." }
                require(voucher.netAmount > 0.0) { "Enter an amount greater than zero before posting." }
            }
            val resolvedNo = if (voucher.voucherNo.isBlank()) {
                generateNextVoucherNo(voucher.type, voucher.date)
            } else {
                voucher.voucherNo
            }
            val resolvedVoucher = voucher.copy(
                voucherNo = resolvedNo,
                financialYearCode = resolvedFinancialYearCode
            )

            // Capture affected rows before the old version is deleted, so only they are recalculated below.
            val previousVoucher = db.voucherDao().getVoucherById(resolvedVoucher.id)
            if (previousVoucher != null && previousVoucher.financialYearCode != resolvedFinancialYearCode) {
                val prevYearState =
                    db.financialYearDao().getFinancialYearByCode(previousVoucher.financialYearCode)
                require(prevYearState?.isLocked != true) { "Financial year ${previousVoucher.financialYearCode} is locked." }
            }
            val previousProductIds =
                db.voucherItemDao().getItemsForVoucherSync(resolvedVoucher.id).map { it.productId }
                    .toSet()
            // Extras live in raw columns outside the entity; a caller that
            // passes defaults must not wipe a re-saved voucher's part payment.
            val previousExtras = getVoucherSaveExtras(resolvedVoucher.id)
            val effectiveExtras = if (extras == VoucherSaveExtras()) previousExtras else extras
            if (resolvedVoucher.type == "SALE" && resolvedVoucher.paymentMode == "PART PAYMENT") {
                require(
                    effectiveExtras.partialAmountPaid >= 0.0 &&
                            effectiveExtras.partialAmountPaid <= resolvedVoucher.netAmount + 0.005
                ) {
                    "Part payment (${effectiveExtras.partialAmountPaid}) cannot exceed bill total (${resolvedVoucher.netAmount})."
                }
            }
            val previousAllocatedInvoiceIds =
                db.receiptAllocationDao().getAllocationsForReceiptSync(resolvedVoucher.id)
                    .map { it.invoiceId }.toSet()

            // 1. Delete if existing
            db.voucherDao().deleteVoucher(resolvedVoucher.id)
            db.voucherItemDao().deleteItemsForVoucher(resolvedVoucher.id)
            db.journalDraftLineDao().deleteLinesForVoucher(resolvedVoucher.id)
            db.ledgerDao().deleteLedgerEntriesForVoucher(resolvedVoucher.id)
            db.bankCashDao().deleteTransactionsByVoucher(resolvedVoucher.id)
            db.receiptAllocationDao().deleteAllocationsByReceipt(resolvedVoucher.id)
            db.billReceivableDao().deleteBillByVoucherId(resolvedVoucher.id)
            db.expenseDao().deleteExpense(resolvedVoucher.id)
            db.incomeDao().deleteIncome(resolvedVoucher.id)

            require(
                db.voucherDao().countDuplicateVoucherNo(
                    resolvedVoucher.type,
                    resolvedFinancialYearCode,
                    resolvedVoucher.voucherNo
                ) == 0
            ) { "Voucher number ${resolvedVoucher.voucherNo} already exists for this financial year." }

            // 2. Insert Voucher & Items
            db.voucherDao().insertVoucher(resolvedVoucher)
            db.voucherItemDao().insertItems(
                items.map {
                    it.copy(
                        voucherId = resolvedVoucher.id,
                        financialYearCode = resolvedFinancialYearCode
                    )
                }
            )

            // 3. Auto-generate Ledger entries
            val ledgerList = mutableListOf<LedgerEntry>()
            val partyDesc = partyName ?: "Cash/Bank Account"
            val shouldPostAccounts = resolvedVoucher.status == "POSTED" &&
                    resolvedVoucher.type !in setOf(
                "QUOTATION",
                "DELIVERY_CHALLAN",
                "SALES_ORDER",
                "PURCHASE_ORDER",
                "INQUIRY",
                "PROFORMA"
            )

            val isCompositionScheme =
                db.businessProfileDao().getProfileSync()?.compositionScheme == true
            if (shouldPostAccounts) when (resolvedVoucher.type) {
                "EXPENSE" -> {
                    val category = resolvedVoucher.referenceNo
                    val description = resolvedVoucher.narration.orEmpty()
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "$category Expense Account",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = resolvedVoucher.netAmount,
                            credit = 0.0,
                            narration = description.ifBlank { "Expense entry" },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = if (resolvedVoucher.paymentMode == "CASH") "Cash" else "Bank",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.netAmount,
                            narration = description.ifBlank { "Expense payment" },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "INCOME" -> {
                    val category = resolvedVoucher.referenceNo
                    val description = resolvedVoucher.narration.orEmpty()
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = if (resolvedVoucher.paymentMode == "CASH") "Cash" else "Bank",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = resolvedVoucher.netAmount,
                            credit = 0.0,
                            narration = description.ifBlank { "Income receipt" },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "$category Income Account",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.netAmount,
                            narration = description.ifBlank { "Income entry" },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "SALE" -> {
                    if (resolvedVoucher.paymentMode == "PART PAYMENT") {
                        val paidHead =
                            if (effectiveExtras.partialPaymentSubmode == "CASH") "Cash" else "Bank"
                        val normalizedRemaining =
                            (resolvedVoucher.netAmount - effectiveExtras.partialAmountPaid).coerceAtLeast(
                                0.0
                            )
                        if (effectiveExtras.partialAmountPaid > 0.0) {
                            ledgerList.add(
                                LedgerEntry(
                                    id = UUID.randomUUID().toString(),
                                    accountHead = paidHead,
                                    voucherId = resolvedVoucher.id,
                                    date = resolvedVoucher.date,
                                    debit = effectiveExtras.partialAmountPaid,
                                    credit = 0.0,
                                    narration = "Part payment received for voucher ${resolvedVoucher.voucherNo}",
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                        }
                        if (normalizedRemaining > 0.0) {
                            ledgerList.add(
                                LedgerEntry(
                                    id = UUID.randomUUID().toString(),
                                    accountHead = "Party: $partyDesc",
                                    partyId = resolvedVoucher.partyId,
                                    voucherId = resolvedVoucher.id,
                                    date = resolvedVoucher.date,
                                    debit = normalizedRemaining,
                                    credit = 0.0,
                                    narration = "Remaining credit for voucher ${resolvedVoucher.voucherNo}",
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                        }
                    } else {
                        val drHead =
                            if (resolvedVoucher.paymentMode == "CASH") "Cash" else if (resolvedVoucher.paymentMode in setOf(
                                    "BANK",
                                    "UPI",
                                    "CHEQUE",
                                    "NEFT",
                                    "RTGS",
                                    "IMPS"
                                )
                            ) "Bank" else "Party: $partyDesc"
                        val drPartyId =
                            if (drHead.startsWith("Party: ")) resolvedVoucher.partyId else null
                        ledgerList.add(
                            LedgerEntry(
                                id = UUID.randomUUID().toString(),
                                accountHead = drHead,
                                partyId = drPartyId,
                                voucherId = resolvedVoucher.id,
                                date = resolvedVoucher.date,
                                debit = resolvedVoucher.netAmount,
                                credit = 0.0,
                                narration = "Sales entry for voucher ${resolvedVoucher.voucherNo}",
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                    // CR: Sales
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Sales Account",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.taxableAmount,
                            narration = "Sales credit",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.addGstEntries(
                        resolvedVoucher,
                        "Payable",
                        isDebit = false
                    ) { "$it liability" }
                    // CR: Additional charges
                    additionalChargesEntry(
                        resolvedVoucher,
                        "Additional Charges Income",
                        isCredit = true
                    )?.let(ledgerList::add)
                    // CR/DR: Round Off (positive round-off means bill rounded up, so credit it)
                    roundOffEntry(resolvedVoucher, positiveIsDebit = false)?.let(ledgerList::add)
                }

                "PURCHASE" -> {
                    // DR: Purchase
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Purchase Account",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = resolvedVoucher.taxableAmount + if (isCompositionScheme) {
                                resolvedVoucher.cgst + resolvedVoucher.sgst + resolvedVoucher.igst
                            } else 0.0,
                            credit = 0.0,
                            narration = "Purchase debit",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    if (!isCompositionScheme) {
                        ledgerList.addGstEntries(
                            resolvedVoucher,
                            "Receivable",
                            isDebit = true
                        ) { "$it receivable" }
                    }
                    // DR/CR: Round off
                    if (resolvedVoucher.roundOff != 0.0) {
                        ledgerList.add(
                            LedgerEntry(
                                id = UUID.randomUUID().toString(),
                                accountHead = "Round Off Account",
                                voucherId = resolvedVoucher.id,
                                date = resolvedVoucher.date,
                                debit = if (resolvedVoucher.roundOff > 0) resolvedVoucher.roundOff else 0.0,
                                credit = if (resolvedVoucher.roundOff < 0) -resolvedVoucher.roundOff else 0.0,
                                narration = "Round Off adjust",
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                    // DR: Additional charges (part of purchase cost)
                    additionalChargesEntry(
                        resolvedVoucher,
                        "Additional Charges",
                        isCredit = false
                    )?.let(
                        ledgerList::add
                    )
                    // Paid purchases hit Cash/Bank immediately; Credit purchases credit the supplier party.
                    val crHead = when (resolvedVoucher.paymentMode) {
                        "CASH" -> "Cash"
                        "BANK", "UPI", "CHEQUE", "NEFT", "RTGS", "IMPS" -> "Bank"
                        else -> "Party: $partyDesc"
                    }
                    val crPartyId =
                        if (crHead.startsWith("Party: ")) resolvedVoucher.partyId else null
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = crHead,
                            partyId = crPartyId,
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.netAmount,
                            narration = "Purchase entry for voucher ${resolvedVoucher.voucherNo}",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "RECEIPT" -> {
                    // DR: Cash/Bank
                    val drHead = if (voucher.paymentMode == "CASH") "Cash" else "Bank"
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = drHead,
                            partyId = voucher.partyId.takeIf { drHead.startsWith("Party: ") },
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Receipt entry",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    // CR: Party
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Party: $partyDesc",
                            partyId = voucher.partyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Receipt from $partyDesc",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "PAYMENT" -> {
                    // DR: Party
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Party: $partyDesc",
                            partyId = voucher.partyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Payment to $partyDesc",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    // CR: Cash/Bank
                    val crHead = if (voucher.paymentMode == "CASH") "Cash" else "Bank"
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = crHead,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Payment entry",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "SALE_RETURN" -> {
                    // Reverse of SALE
                    // DR: Sales Return (seeded name)
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Sales Return",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = resolvedVoucher.taxableAmount,
                            credit = 0.0,
                            narration = "Sales Return debit",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.addGstEntries(
                        resolvedVoucher,
                        "Payable",
                        isDebit = true
                    ) { "$it reversal" }
                    // CR: Party / Cash / Bank
                    val crHead =
                        if (resolvedVoucher.paymentMode == "CASH") "Cash" else if (resolvedVoucher.paymentMode in setOf(
                                "BANK",
                                "UPI",
                                "CHEQUE",
                                "NEFT",
                                "RTGS",
                                "IMPS"
                            )
                        ) "Bank" else "Party: $partyDesc"
                    val crPartyId =
                        if (crHead.startsWith("Party: ")) resolvedVoucher.partyId else null
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = crHead,
                            partyId = crPartyId,
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.netAmount,
                            narration = "Sales Return entry for voucher ${resolvedVoucher.voucherNo}",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    // DR: Additional charges reversal
                    additionalChargesEntry(
                        resolvedVoucher,
                        "Additional Charges Income",
                        isCredit = false
                    )?.let(ledgerList::add)
                    roundOffEntry(resolvedVoucher, positiveIsDebit = true)?.let(ledgerList::add)
                }

                "PURCHASE_RETURN" -> {
                    // Reverse of PURCHASE
                    // DR: Party or Cash/Bank
                    val drHead =
                        if (resolvedVoucher.paymentMode == "CASH") "Cash" else if (resolvedVoucher.paymentMode == "BANK" || resolvedVoucher.paymentMode == "UPI") "Bank" else "Party: $partyDesc"
                    val drPartyId =
                        if (drHead.startsWith("Party: ")) resolvedVoucher.partyId else null
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = drHead,
                            partyId = drPartyId,
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = resolvedVoucher.netAmount,
                            credit = 0.0,
                            narration = "Purchase Return entry for ${resolvedVoucher.voucherNo}",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    // CR: Purchase Return (seeded name)
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Purchase Return",
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.taxableAmount + if (isCompositionScheme) {
                                resolvedVoucher.cgst + resolvedVoucher.sgst + resolvedVoucher.igst
                            } else 0.0,
                            narration = "Purchase Return credit",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    if (!isCompositionScheme) {
                        ledgerList.addGstEntries(
                            voucher,
                            "Receivable",
                            isDebit = false
                        ) { "$it Receivable reversal" }
                    }
                    // CR: Additional charges reversal
                    additionalChargesEntry(voucher, "Additional Charges", isCredit = true)?.let(
                        ledgerList::add
                    )
                    roundOffEntry(voucher, positiveIsDebit = false)?.let(ledgerList::add)
                }

                "CREDIT_NOTE" -> {
                    // DR: Credit Note Account
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Credit Note Account",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.taxableAmount,
                            credit = 0.0,
                            narration = "Credit Note debit",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.addGstEntries(voucher, "Payable", isDebit = true) { "$it reversal" }
                    // CR: Party / Cash / Bank
                    val crHead =
                        if (voucher.paymentMode == "CASH") "Cash" else if (voucher.paymentMode == "BANK" || voucher.paymentMode == "UPI") "Bank" else "Party: $partyDesc"
                    val crPartyId = if (crHead.startsWith("Party: ")) voucher.partyId else null
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = crHead,
                            partyId = crPartyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Credit Note entry for voucher ${voucher.voucherNo}",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    // DR: Additional charges reversal
                    additionalChargesEntry(
                        voucher,
                        "Additional Charges Income",
                        isCredit = false
                    )?.let(ledgerList::add)
                    roundOffEntry(voucher, positiveIsDebit = true)?.let(ledgerList::add)
                }

                "DEBIT_NOTE" -> {
                    // DR: Party or Cash/Bank
                    val drHead =
                        if (voucher.paymentMode == "CASH") "Cash" else if (voucher.paymentMode == "BANK" || voucher.paymentMode == "UPI") "Bank" else "Party: $partyDesc"
                    val drPartyId = if (drHead.startsWith("Party: ")) voucher.partyId else null
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = drHead,
                            partyId = drPartyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Debit Note entry for ${voucher.voucherNo}",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    // CR: Debit Note Account
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Debit Note Account",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.taxableAmount + if (isCompositionScheme) {
                                voucher.cgst + voucher.sgst + voucher.igst
                            } else 0.0,
                            narration = "Debit Note credit",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    if (!isCompositionScheme) {
                        ledgerList.addGstEntries(
                            voucher,
                            "Receivable",
                            isDebit = false
                        ) { "$it Receivable reversal" }
                    }
                    // CR: Additional charges
                    additionalChargesEntry(voucher, "Additional Charges", isCredit = true)?.let(
                        ledgerList::add
                    )
                    roundOffEntry(voucher, positiveIsDebit = false)?.let(ledgerList::add)
                }

                "BILLS_RECEIVABLE" -> {
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Bills Receivable Account",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Bills Receivable entry",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Party: $partyDesc",
                            partyId = voucher.partyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Bills Receivable from $partyDesc",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "BILLS_PAYABLE" -> {
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Party: $partyDesc",
                            partyId = voucher.partyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Bills Payable to $partyDesc",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Bills Payable Account",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Bills Payable entry",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "GOODS_RECEIPT_NOTE" -> {
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Inventory Account",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.taxableAmount,
                            credit = 0.0,
                            narration = "Goods Receipt - inventory inward",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.addGstEntries(
                        voucher,
                        "Receivable",
                        isDebit = true
                    ) { "$it receivable" }
                    // DR: Additional charges
                    additionalChargesEntry(voucher, "Additional Charges", isCredit = false)?.let(
                        ledgerList::add
                    )
                    roundOffEntry(voucher, positiveIsDebit = true)?.let(ledgerList::add)
                    val crHead = "Party: $partyDesc"
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = crHead,
                            partyId = voucher.partyId,
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Goods Receipt - unbilled liability",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "MATERIAL_NOTE" -> {
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Inventory Account (Destination)",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.taxableAmount,
                            credit = 0.0,
                            narration = "Material inward to destination",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Inventory Account (Source)",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.taxableAmount,
                            narration = "Material outward from source",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "REJECTION_NOTE" -> {
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Rejection Account",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Rejection entry",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    if (voucher.partyId != null) {
                        val crHead = "Party: $partyDesc"
                        ledgerList.add(
                            LedgerEntry(
                                id = UUID.randomUUID().toString(),
                                accountHead = crHead,
                                partyId = voucher.partyId,
                                voucherId = voucher.id,
                                date = voucher.date,
                                debit = 0.0,
                                credit = voucher.netAmount,
                                narration = "Rejection - party credit",
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                }

                "CONTRA" -> {
                    // paymentMode carries the source head, bankNameDetail the destination head.
                    val fromHead = resolvedVoucher.paymentMode.ifBlank { "Cash" }
                    val toHead = resolvedVoucher.bankNameDetail?.ifBlank {
                        if (fromHead.equals("Cash", true)) "Bank" else "Cash"
                    } ?: if (fromHead.equals("Cash", true)) "Bank" else "Cash"
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = toHead,
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = resolvedVoucher.netAmount,
                            credit = 0.0,
                            narration = resolvedVoucher.narration.ifBlank { "Contra transfer in" },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = fromHead,
                            voucherId = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            debit = 0.0,
                            credit = resolvedVoucher.netAmount,
                            narration = resolvedVoucher.narration.ifBlank { "Contra transfer out" },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                "PETTY_CASH" -> {
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Petty Cash Expenses",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = voucher.netAmount,
                            credit = 0.0,
                            narration = "Petty cash expense entry",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ledgerList.add(
                        LedgerEntry(
                            id = UUID.randomUUID().toString(),
                            accountHead = "Cash",
                            voucherId = voucher.id,
                            date = voucher.date,
                            debit = 0.0,
                            credit = voucher.netAmount,
                            narration = "Petty cash payout",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            if (shouldPostAccounts && ledgerList.isNotEmpty()) {
                db.ledgerDao().insertLedgerEntries(
                    ledgerList.map { it.copy(financialYearCode = resolvedFinancialYearCode) }
                )
            }

            if (shouldPostAccounts) {
                when (resolvedVoucher.type) {
                    "EXPENSE" -> db.expenseDao().insertExpense(
                        Expense(
                            id = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            category = resolvedVoucher.referenceNo,
                            description = resolvedVoucher.narration.orEmpty(),
                            amount = resolvedVoucher.netAmount,
                            paymentMode = resolvedVoucher.paymentMode,
                            referenceNo = effectiveExtras.referenceNo,
                            attachmentPath = resolvedVoucher.attachmentPath.orEmpty(),
                            voucherNo = resolvedVoucher.voucherNo,
                            fyLabel = resolvedFinancialYearCode
                        )
                    )

                    "INCOME" -> db.incomeDao().insertIncome(
                        Income(
                            id = resolvedVoucher.id,
                            date = resolvedVoucher.date,
                            category = resolvedVoucher.referenceNo,
                            description = resolvedVoucher.narration.orEmpty(),
                            amount = resolvedVoucher.netAmount,
                            paymentMode = resolvedVoucher.paymentMode,
                            referenceNo = effectiveExtras.referenceNo,
                            attachmentPath = resolvedVoucher.attachmentPath.orEmpty(),
                            voucherNo = resolvedVoucher.voucherNo,
                            fyLabel = resolvedFinancialYearCode
                        )
                    )
                }
            }

            saveVoucherExtras(resolvedVoucher.id, resolvedVoucher.paymentMode, effectiveExtras)

            // 4. Auto-register Cash or Bank trans
            val isReceipt =
                (resolvedVoucher.type == "RECEIPT" || resolvedVoucher.type == "SALE" || resolvedVoucher.type == "PURCHASE_RETURN" || resolvedVoucher.type == "INCOME")
            val isPayment =
                (resolvedVoucher.type == "PAYMENT" || resolvedVoucher.type == "PURCHASE" || resolvedVoucher.type == "SALE_RETURN" || resolvedVoucher.type == "PETTY_CASH" || resolvedVoucher.type == "EXPENSE")

            if (shouldPostAccounts && (isReceipt || isPayment) && resolvedVoucher.paymentMode != "CREDIT") {
                val txType = if (isReceipt) "RECEIPT" else "PAYMENT"
                val transactionMode =
                    if (resolvedVoucher.paymentMode == "PART PAYMENT") effectiveExtras.partialPaymentSubmode else resolvedVoucher.paymentMode
                val transactionAmount =
                    if (resolvedVoucher.paymentMode == "PART PAYMENT") effectiveExtras.partialAmountPaid else resolvedVoucher.netAmount
                if (transactionAmount > 0.0 && transactionMode.isNotBlank()) {
                    db.bankCashDao().insertTransaction(
                        BankCashTransaction(
                            id = UUID.randomUUID().toString(),
                            type = txType,
                            mode = transactionMode,
                            amount = transactionAmount,
                            date = resolvedVoucher.date,
                            partyId = resolvedVoucher.partyId,
                            partyName = partyDesc,
                            sourceVoucherId = resolvedVoucher.id,
                            narration = "Auto-posted for voucher ${resolvedVoucher.voucherNo}. ${resolvedVoucher.narration}",
                            chequeNo = resolvedVoucher.chequeNo,
                            chequeDate = resolvedVoucher.chequeDate,
                            bankName = resolvedVoucher.bankName,
                            receiptImagePath = resolvedVoucher.attachmentPath,
                            financialYearCode = resolvedFinancialYearCode,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            if (shouldPostAccounts && resolvedVoucher.type == "CONTRA") {
                val fromAccount = resolvedVoucher.paymentMode.ifBlank { "Cash" }
                val toAccount = resolvedVoucher.bankNameDetail ?: "Bank"
                suspend fun insertContraLeg(account: String, isReceiptLeg: Boolean) {
                    val isCash = account.equals("Cash", ignoreCase = true) ||
                            account.contains("cash-in-hand", ignoreCase = true)
                    db.bankCashDao().insertTransaction(
                        BankCashTransaction(
                            id = UUID.randomUUID().toString(),
                            type = if (isReceiptLeg) "RECEIPT" else "PAYMENT",
                            mode = if (isCash) "CASH" else "BANK",
                            amount = resolvedVoucher.netAmount,
                            date = resolvedVoucher.date,
                            partyId = null,
                            partyName = account,
                            sourceVoucherId = resolvedVoucher.id,
                            narration = "Contra ${if (isReceiptLeg) "in" else "out"}: ${resolvedVoucher.voucherNo}",
                            chequeNo = null,
                            chequeDate = null,
                            bankName = account.takeUnless { isCash },
                            financialYearCode = resolvedFinancialYearCode
                        )
                    )
                }
                insertContraLeg(fromAccount, isReceiptLeg = false)
                insertContraLeg(toAccount, isReceiptLeg = true)
            }

            // 5. Auto-register Credit Sale under BillReceivable
            if (shouldPostAccounts && resolvedVoucher.type == "SALE" && (resolvedVoucher.paymentMode == "CREDIT" || resolvedVoucher.paymentMode == "PART PAYMENT") && resolvedVoucher.partyId != null) {
                val party = db.partyDao().getPartyById(resolvedVoucher.partyId)
                val creditDays = party?.creditDays?.takeIf { it > 0 } ?: 15
                val creditPeriodMs = creditDays.toLong() * 24L * 3600L * 1000L
                val dueDateVal = effectiveExtras.creditDueDate.takeIf { it.isNotBlank() }
                    ?.let(::parseCreditDueDateToMillis)
                    ?: (resolvedVoucher.date + creditPeriodMs)
                val originalOutstanding =
                    if (resolvedVoucher.paymentMode == "PART PAYMENT") {
                        (resolvedVoucher.netAmount - effectiveExtras.partialAmountPaid).coerceAtLeast(
                            0.0
                        )
                    } else {
                        resolvedVoucher.netAmount
                    }
                val bill = BillReceivable(
                    id = UUID.randomUUID().toString(),
                    voucherId = resolvedVoucher.id,
                    voucherNo = resolvedVoucher.voucherNo,
                    partyId = resolvedVoucher.partyId,
                    partyName = partyDesc,
                    billDate = resolvedVoucher.date,
                    dueDate = dueDateVal,
                    originalAmount = resolvedVoucher.netAmount,
                    paidAmount = resolvedVoucher.netAmount - originalOutstanding,
                    outstandingAmount = originalOutstanding,
                    status = if (originalOutstanding <= 0.005) "PAID" else if (originalOutstanding < resolvedVoucher.netAmount - 0.005) "PARTIAL" else "UNPAID",
                    daysOverdue = 0,
                    lastReminderDate = null,
                    financialYearCode = resolvedFinancialYearCode,
                    createdAt = System.currentTimeMillis()
                )
                db.billReceivableDao().insertBill(bill)
            } else if (resolvedVoucher.type == "SALE" || !shouldPostAccounts) {
                // Non-credit sale or draft has no receivable bill; drop orphan invoice-side allocations.
                db.receiptAllocationDao().deleteAllocationsByInvoice(resolvedVoucher.id)
            }

            // 5b. Receipt/payment allocations, written in this transaction against
            // fresh outstanding values (after step 1 deleted the old allocations).
            val newAllocatedInvoiceIds = mutableSetOf<String>()
            if (shouldPostAccounts && resolvedVoucher.type in setOf(
                    "RECEIPT",
                    "PAYMENT"
                ) && allocations.isNotEmpty()
            ) {
                previousAllocatedInvoiceIds.forEach { recalculateOutstandingForVoucher(it) }
                var remainingReceiptAmount = resolvedVoucher.netAmount
                val mergedByInvoice = linkedMapOf<String, Double>()
                allocations.forEach { allocation ->
                    mergedByInvoice[allocation.invoiceId] =
                        (mergedByInvoice[allocation.invoiceId] ?: 0.0) + allocation.allocatedAmount
                }
                mergedByInvoice.forEach { (invoiceId, desiredAmount) ->
                    if (remainingReceiptAmount > 0.005 && desiredAmount > 0.005) {
                        val freshOutstanding =
                            db.billReceivableDao().getBillByVoucherId(invoiceId)?.outstandingAmount
                                ?: db.voucherDao().getVoucherById(invoiceId)?.outstandingAmount
                                ?: 0.0
                        val amount = minOf(desiredAmount, freshOutstanding, remainingReceiptAmount)
                        if (amount > 0.005) {
                            db.receiptAllocationDao().insertAllocation(
                                ReceiptAllocation(
                                    id = UUID.randomUUID().toString(),
                                    receiptId = resolvedVoucher.id,
                                    invoiceId = invoiceId,
                                    allocatedAmount = amount,
                                    financialYearCode = resolvedFinancialYearCode,
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                            remainingReceiptAmount -= amount
                            newAllocatedInvoiceIds += invoiceId
                        }
                    }
                }
            }

            // 6. Recalculate only affected rows
            recalculateOutstandingForVoucher(resolvedVoucher.id)
            previousAllocatedInvoiceIds.forEach { invoiceId ->
                if (invoiceId != resolvedVoucher.id) recalculateOutstandingForVoucher(invoiceId)
            }
            newAllocatedInvoiceIds.forEach { invoiceId ->
                if (invoiceId != resolvedVoucher.id && invoiceId !in previousAllocatedInvoiceIds) {
                    recalculateOutstandingForVoucher(invoiceId)
                }
            }
            if (previousVoucher != null && previousVoucher.financialYearCode != resolvedFinancialYearCode) {
                recalculateProductStocks(previousVoucher.financialYearCode, previousProductIds)
            }
            recalculateProductStocks(
                resolvedFinancialYearCode,
                previousProductIds + items.map { it.productId }.toSet()
            )
        }
    }

    suspend fun recalculateOutstandingForVoucher(voucherId: String) {
        val bill = db.billReceivableDao().getBillByVoucherId(voucherId)
        if (bill != null) {
            recalculateBillOutstanding(bill)
            return
        }
        val voucher = db.voucherDao().getVoucherById(voucherId) ?: return
        if (voucher.type in setOf("PURCHASE", "GOODS_RECEIPT_NOTE") && voucher.status == "POSTED") {
            recalculatePurchaseOutstanding(voucher)
        }
    }

    private suspend fun recalculateBillOutstanding(bill: BillReceivable) {
        val epsilon = 0.005
        val billAllocations = db.receiptAllocationDao().getAllocationsForInvoiceSync(bill.voucherId)
        val totalAllocated = billAllocations.sumOf { it.allocatedAmount }
        val sourceVoucher = db.voucherDao().getVoucherById(bill.voucherId)
        val initialPartPayment =
            if (sourceVoucher?.type == "SALE" && sourceVoucher.paymentMode == "PART PAYMENT") {
                getVoucherSaveExtras(bill.voucherId).partialAmountPaid.coerceAtLeast(0.0)
            } else {
                0.0
            }
        val totalPaid = (initialPartPayment + totalAllocated).coerceAtMost(bill.originalAmount)
        val rawOutstanding = maxOf(0.0, bill.originalAmount - totalPaid)
        val isPaid = rawOutstanding <= epsilon
        val outstanding = if (isPaid) 0.0 else rawOutstanding
        val billDueDate = bill.dueDate
        val isOverdue = !isPaid && billDueDate != null && System.currentTimeMillis() > billDueDate
        val daysOverdue =
            if (!isPaid && billDueDate != null && System.currentTimeMillis() > billDueDate) {
                ((System.currentTimeMillis() - billDueDate) / (24L * 3600L * 1000L)).toInt()
            } else {
                0
            }

        val status = when {
            isPaid -> "PAID"
            isOverdue -> "OVERDUE"
            totalPaid > epsilon -> "PARTIAL"
            else -> "UNPAID"
        }

        val updatedBill = bill.copy(
            paidAmount = if (isPaid) bill.originalAmount else totalPaid,
            outstandingAmount = outstanding,
            status = status,
            daysOverdue = daysOverdue
        )
        db.billReceivableDao().insertBill(updatedBill)

        // Targeted update so raw extension columns (reference_no, other_references, etc.) stay untouched.
        if (sourceVoucher != null) {
            db.voucherDao().updateOutstandingAmount(bill.voucherId, outstanding)
            db.openHelper.writableDatabase.execSQL(
                "UPDATE vouchers SET remaining_credit_amount = ? WHERE id = ?",
                arrayOf<Any?>(outstanding, bill.voucherId)
            )
        }
    }

    private suspend fun recalculatePurchaseOutstanding(purchaseVoucher: Voucher) {
        val epsilon = 0.005
        // GRNs are unbilled liabilities to the supplier, so they are treated
        // as credit purchases regardless of the mode recorded on the voucher.
        val isCreditPurchase = purchaseVoucher.type == "GOODS_RECEIPT_NOTE" ||
                purchaseVoucher.paymentMode == "CREDIT" || purchaseVoucher.paymentMode.isBlank()
        val allocations = db.receiptAllocationDao().getAllocationsForInvoiceSync(purchaseVoucher.id)
        val allocatedAmount = allocations.sumOf { it.allocatedAmount }
        val rawOutstanding =
            if (isCreditPurchase) maxOf(0.0, purchaseVoucher.netAmount - allocatedAmount) else 0.0
        val outstanding = if (rawOutstanding <= epsilon) 0.0 else rawOutstanding
        if (kotlin.math.abs(purchaseVoucher.outstandingAmount - outstanding) > 0.0001) {
            db.voucherDao().updateOutstandingAmount(purchaseVoucher.id, outstanding)
        }
    }

    suspend fun deleteVoucher(id: String) {
        db.withTransaction { deleteVoucherWithinTransaction(id) }
    }

    private suspend fun deleteVoucherWithinTransaction(id: String) {
        val voucher = db.voucherDao().getVoucherById(id) ?: return
            val yearState = db.financialYearDao().getFinancialYearByCode(voucher.financialYearCode)
            require(yearState?.isLocked != true) { "Financial year ${voucher.financialYearCode} is locked." }
            val deletedProductIds =
                db.voucherItemDao().getItemsForVoucherSync(id).map { it.productId }.toSet()
            val allocatedInvoiceIds =
                db.receiptAllocationDao().getAllocationsForReceiptSync(id).map { it.invoiceId }
                    .toSet()
            db.voucherDao().deleteVoucher(id)
            db.voucherItemDao().deleteItemsForVoucher(id)
            db.journalDraftLineDao().deleteLinesForVoucher(id)
            db.ledgerDao().deleteLedgerEntriesForVoucher(id)
            db.bankCashDao().deleteTransactionsByVoucher(id)
            db.expenseDao().deleteExpense(id)
            db.incomeDao().deleteIncome(id)
            db.receiptAllocationDao().deleteAllocationsByReceipt(id)
            db.receiptAllocationDao().deleteAllocationsByInvoice(id)
            db.billReceivableDao().deleteBillByVoucherId(id)
            allocatedInvoiceIds.forEach { recalculateOutstandingForVoucher(it) }
            recalculateProductStocks(voucher.financialYearCode, deletedProductIds)
    }

    suspend fun saveJournalVoucher(
        voucher: Voucher,
        lines: List<JournalLine>
    ) {
        db.withTransaction {
            val resolvedFinancialYearCode =
                voucher.financialYearCode.ifBlank { getFinancialYear(voucher.date) }
            ensureFinancialYearExists(resolvedFinancialYearCode)
            val yearState = db.financialYearDao().getFinancialYearByCode(resolvedFinancialYearCode)
            require(yearState?.isLocked != true) { "Financial year $resolvedFinancialYearCode is locked." }

            if (voucher.status == "POSTED") {
                require(lines.isNotEmpty()) { "Add at least one journal line before posting." }
                val totalDebit = lines.sumOf { it.debit }
                val totalCredit = lines.sumOf { it.credit }
                require(totalDebit > 0.0 && kotlin.math.abs(totalDebit - totalCredit) < 0.005) {
                    "Journal entry must balance (Total Debit must equal Total Credit)."
                }
            }

            db.voucherDao().deleteVoucher(voucher.id)
            db.voucherItemDao().deleteItemsForVoucher(voucher.id)
            db.journalDraftLineDao().deleteLinesForVoucher(voucher.id)
            db.ledgerDao().deleteLedgerEntriesForVoucher(voucher.id)
            db.bankCashDao().deleteTransactionsByVoucher(voucher.id)

            val resolvedVoucher =
                voucher.copy(type = "JOURNAL", financialYearCode = resolvedFinancialYearCode)
            require(
                db.voucherDao().countDuplicateVoucherNo(
                    resolvedVoucher.type,
                    resolvedFinancialYearCode,
                    resolvedVoucher.voucherNo
                ) == 0
            ) { "Voucher number ${resolvedVoucher.voucherNo} already exists for this financial year." }
            db.voucherDao().insertVoucher(resolvedVoucher)
            if (resolvedVoucher.status == "DRAFT") {
                if (lines.isNotEmpty()) {
                    db.journalDraftLineDao().insertLines(
                        lines.mapIndexed { index, line ->
                            JournalDraftLine(
                                voucherId = resolvedVoucher.id,
                                position = index,
                                accountHead = line.accountHead,
                                debit = line.debit,
                                credit = line.credit
                            )
                        }
                    )
                }
            } else {
                db.ledgerDao().insertLedgerEntries(
                    lines.flatMap { line ->
                        listOf(
                            LedgerEntry(
                                id = UUID.randomUUID().toString(),
                                accountHead = line.accountHead,
                                voucherId = resolvedVoucher.id,
                                date = resolvedVoucher.date,
                                debit = line.debit,
                                credit = line.credit,
                                narration = resolvedVoucher.narration.orEmpty()
                                    .ifBlank { "Journal Entry ${resolvedVoucher.voucherNo}" },
                                financialYearCode = resolvedFinancialYearCode,
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                )
            }
        }
    }

    private suspend fun recalculateProductStocks(
        financialYearCode: String,
        productIds: Set<String>
    ) {
        if (productIds.isEmpty()) return
        val idList = productIds.toList()
        val products = db.productDao().getProductsByIdsSync(idList)
        val items = db.voucherItemDao()
            .getItemsForProductsForYearSync(financialYearCode, idList)
        val vouchersById = if (items.isEmpty()) {
            emptyMap()
        } else {
            db.voucherDao().getVouchersByIdsSync(items.map { it.voucherId }.distinct())
                .associateBy { it.id }
        }
        val openingBalances = db.productFinancialYearBalanceDao()
            .getBalancesForProductsSync(financialYearCode, idList)
            .associateBy { it.productId }
        val movements = items
            .groupBy { it.productId }
            .mapValues { (_, productItems) ->
                productItems.sumOf { item ->
                    when (vouchersById[item.voucherId]?.takeIf { it.status == "POSTED" }?.type) {
                        "PURCHASE", "SALE_RETURN", "GOODS_RECEIPT_NOTE" -> item.qty
                        "SALE", "PURCHASE_RETURN", "DELIVERY_CHALLAN", "REJECTION_NOTE" -> -item.qty
                        else -> 0.0
                    }
                }
            }

        products.forEach { product ->
            val openingStock = openingBalances[product.id]?.openingStock ?: product.openingStock
            val currentStock = (openingStock + (movements[product.id] ?: 0.0)).coerceAtLeast(0.0)
            db.openHelper.writableDatabase.execSQL(
                """
                UPDATE products
                SET current_stock = ?,
                    stock_unit = ?
                WHERE id = ?
                """.trimIndent(),
                arrayOf<Any?>(currentStock, product.stockUnit.ifBlank { product.unit }, product.id)
            )
        }
    }

    /** Rebuilds stock for the given rows after a bulk import. */
    suspend fun refreshDerivedData(
        financialYearCode: String,
        productIds: Set<String> = emptySet(),
        partyIds: Set<String> = emptySet()
    ) {
        if (productIds.isNotEmpty()) recalculateProductStocks(financialYearCode, productIds)
        // Party analytics columns (total_purchases_amount etc.) are write-only
        // and read by no screen, so they are no longer recomputed on save.
    }

    /** True when any user-entered business row exists (system ledger accounts alone don't count). */
    suspend fun hasBusinessData(): Boolean {
        val sql = db.openHelper.readableDatabase
        return listOf(
            "vouchers", "parties", "products", "ledger_entries",
            "bank_cash_transactions", "bills_receivable", "expenses", "incomes"
        ).any { table ->
            sql.query("SELECT COUNT(*) FROM $table").use { it.moveToFirst() && it.getInt(0) > 0 }
        }
    }

    /**
     * Deletes all business data in every financial year but keeps the business
     * profile, email login and app preferences. Used by the red delete card in
     * Data Management after a 4-second hold.
     */
    suspend fun deleteAllBusinessData(currentFinancialYearCode: String) {
        db.withTransaction {
            val sql = db.openHelper.writableDatabase
            listOf(
                "receipt_allocations", "bills_receivable", "bank_cash_transactions",
                "journal_draft_lines", "voucher_items", "ledger_entries", "vouchers",
                "party_financial_year_balances", "product_financial_year_balances",
                "ledger_account_financial_year_balances", "parties", "products", "godowns",
                "ledger_accounts", "financial_year_audit_logs", "expenses", "incomes",
                "email_automation_rules", "email_history", "reminder_schedules", "financial_years"
            ).forEach { sql.execSQL("DELETE FROM $it") }
        }
        // The profile (and its FY label) survives, so the app stays set up.
        ensureFinancialYearExists(currentFinancialYearCode)
        seedLedgersIfEmpty()
        // Reclaim the freed pages now (outside any transaction): without
        // VACUUM the file keeps its old size and looks like data remains.
        // The checkpoint must actually truncate (busy = 0) before VACUUM:
        // active readers can make it a no-op, and surviving pre-delete WAL
        // frames would replay over the vacuumed file on the next checkpoint,
        // resurrecting the deleted rows. Retry briefly for readers to drain.
        val sqlDb = db.openHelper.writableDatabase
        suspend fun checkpointTruncate() {
            repeat(20) {
                val busy = sqlDb.query("PRAGMA wal_checkpoint(TRUNCATE)").use {
                    if (it.moveToFirst()) it.getInt(0) else 0
                }
                if (busy == 0) return
                kotlinx.coroutines.delay(100)
            }
        }
        checkpointTruncate()
        sqlDb.query("VACUUM").use { it.moveToFirst() }
        // VACUUM writes its rebuilt image through the WAL: fold it back and
        // truncate so the side files shrink to zero as well.
        checkpointTruncate()
    }

    private fun saveVoucherExtras(
        voucherId: String,
        paymentMode: String,
        extras: VoucherSaveExtras
    ) {
        db.openHelper.writableDatabase.execSQL(
            """
            UPDATE vouchers
            SET payment_mode = ?,
                partial_amount_paid = ?,
                partial_payment_submode = ?,
                credit_due_date = ?,
                remaining_credit_amount = ?,
                is_advance = ?,
                advance_for = ?,
                reference_no = ?,
                other_references = ?
            WHERE id = ?
            """.trimIndent(),
            arrayOf<Any?>(
                paymentMode,
                extras.partialAmountPaid,
                extras.partialPaymentSubmode,
                extras.creditDueDate,
                extras.remainingCreditAmount,
                if (extras.isAdvance) 1 else 0,
                extras.advanceFor,
                extras.referenceNo,
                extras.otherReferences,
                voucherId
            )
        )
    }

    private fun parseCreditDueDateToMillis(raw: String): Long? {
        raw.toLongOrNull()?.let { return it }
        val patterns = listOf("dd-MMM-yyyy", "dd-MMM-yy", "dd-MM-yyyy")
        return patterns.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.ENGLISH).parse(raw)?.time
            }.getOrNull()
        }?.let { parsed ->
            val calendar = java.util.Calendar.getInstance().apply {
                timeInMillis = parsed
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            calendar.timeInMillis
        }
    }

    // Direct Cash/Bank manual transaction
    suspend fun saveBankCashTransaction(transaction: BankCashTransaction) {
        db.withTransaction {
            val resolvedFinancialYearCode =
                transaction.financialYearCode.ifBlank { getFinancialYear(transaction.date) }
            ensureFinancialYearExists(resolvedFinancialYearCode)
            val yearState = db.financialYearDao().getFinancialYearByCode(resolvedFinancialYearCode)
            require(yearState?.isLocked != true) { "Financial year $resolvedFinancialYearCode is locked." }
            val resolvedTransaction =
                transaction.copy(financialYearCode = resolvedFinancialYearCode)
            db.bankCashDao().insertTransaction(resolvedTransaction)

            // Post manual bank/cash to ledger entries
            val drHead = if (resolvedTransaction.type == "RECEIPT") {
                if (resolvedTransaction.mode == "CASH") "Cash" else "Bank"
            } else {
                "Party: ${resolvedTransaction.partyName ?: "General"}"
            }
            val crHead = if (resolvedTransaction.type == "RECEIPT") {
                "Party: ${resolvedTransaction.partyName ?: "General"}"
            } else {
                if (resolvedTransaction.mode == "CASH") "Cash" else "Bank"
            }

            val drPartyId = if (drHead.startsWith("Party: ")) resolvedTransaction.partyId else null
            val crPartyId = if (crHead.startsWith("Party: ")) resolvedTransaction.partyId else null
            val ledgerEntries = listOf(
                LedgerEntry(
                    id = UUID.randomUUID().toString(),
                    accountHead = drHead,
                    partyId = drPartyId,
                    voucherId = resolvedTransaction.id,
                    date = resolvedTransaction.date,
                    debit = resolvedTransaction.amount,
                    credit = 0.0,
                    narration = resolvedTransaction.narration,
                    financialYearCode = resolvedFinancialYearCode,
                    createdAt = System.currentTimeMillis()
                ),
                LedgerEntry(
                    id = UUID.randomUUID().toString(),
                    accountHead = crHead,
                    partyId = crPartyId,
                    voucherId = resolvedTransaction.id,
                    date = resolvedTransaction.date,
                    debit = 0.0,
                    credit = resolvedTransaction.amount,
                    narration = resolvedTransaction.narration,
                    financialYearCode = resolvedFinancialYearCode,
                    createdAt = System.currentTimeMillis()
                )
            )
            db.ledgerDao().insertLedgerEntries(ledgerEntries)
        }
    }

    suspend fun deleteTransaction(id: String) {
        db.withTransaction {
            val tx = db.bankCashDao().getTransactionById(id) ?: return@withTransaction
            val yearState = db.financialYearDao().getFinancialYearByCode(tx.financialYearCode)
            require(yearState?.isLocked != true) { "Financial year ${tx.financialYearCode} is locked." }
            db.bankCashDao().deleteTransaction(id)
            db.ledgerDao().deleteLedgerEntriesForVoucher(id)
        }
    }

    suspend fun closeFinancialYear(
        sourceFinancialYearCode: String,
        targetFinancialYearCode: String = FinancialYearUtils.nextFinancialYear(
            sourceFinancialYearCode
        ),
        lockSourceYear: Boolean
    ): FinancialYearCloseResult {
        return db.withTransaction {
            ensureFinancialYearExists(sourceFinancialYearCode)
            ensureFinancialYearExists(targetFinancialYearCode, sourceFinancialYearCode)

            val sourceYear = db.financialYearDao().getFinancialYearByCode(sourceFinancialYearCode)
                ?: error("Source financial year not found")
            check(!sourceYear.isLocked) { "Financial year $sourceFinancialYearCode is already locked." }

            val parties = db.partyDao().getAllPartiesSync()
            val partyBalances =
                db.partyFinancialYearBalanceDao().getBalancesForYearSync(sourceFinancialYearCode)
                    .associateBy { it.partyId }
            val products = db.productDao().getAllProductsSync()
            val productBalances =
                db.productFinancialYearBalanceDao().getBalancesForYearSync(sourceFinancialYearCode)
                    .associateBy { it.productId }
            val ledgerAccounts = db.ledgerAccountDao().getAllLedgerAccountsSync()
            val ledgerBalanceRows = db.ledgerAccountFinancialYearBalanceDao()
                .getBalancesForYearSync(sourceFinancialYearCode)
                .associateBy { it.accountId }
            val ledgerEntries =
                db.ledgerDao().getAllLedgerEntriesForYearSync(sourceFinancialYearCode)
            val vouchers = db.voucherDao().getAllVouchersForYearSync(sourceFinancialYearCode)
            val voucherMap = vouchers.associateBy { it.id }
            val voucherItems = db.voucherItemDao().getAllItemsForYearSync(sourceFinancialYearCode)

            val mutableAccounts = ledgerAccounts.toMutableList()
            val closingLedgerBalances = mutableMapOf<String, Double>()
            mutableAccounts.forEach { account ->
                val openingRow = ledgerBalanceRows[account.id]
                val openingSigned = signedAmount(
                    amount = openingRow?.openingBalance ?: account.openingBalance,
                    balanceType = openingRow?.balanceType ?: account.balanceType
                )
                closingLedgerBalances[account.id] = openingSigned
            }
            val accountIdByName = mutableAccounts.associateBy { it.name }.toMutableMap()
            val accountIdByPartyId = mutableAccounts.mapNotNull { account ->
                account.partyId?.let { it to account.id }
            }.toMap()
            val autoCreatedAccounts = mutableListOf<LedgerAccount>()
            ledgerEntries.forEach { entry ->
                val existingId = entry.partyId?.let { accountIdByPartyId[it] }
                    ?: accountIdByName[entry.accountHead]?.id
                val accountId = existingId ?: run {
                    val head = entry.accountHead
                    val (groupName, balanceType) = when {
                        head.endsWith("Expense Account") || head == "Petty Cash Expenses" || head == "Rejection Account" ->
                            "Indirect Expenses" to "DR"

                        head.endsWith("Income Account") || head == "Additional Charges Income" ->
                            "Indirect Income" to "CR"

                        head.startsWith("Inventory Account") ->
                            "Current Assets" to "DR"

                        head == "Sales Return" || head == "Sales Return Account" || head == "Credit Note Account" ->
                            "Sales Accounts" to "DR"

                        head == "Purchase Return" || head == "Purchase Return Account" || head == "Debit Note Account" ->
                            "Purchase Accounts" to "CR"

                        head == "Additional Charges" ->
                            "Direct Expenses" to "DR"

                        else -> "Suspense Account" to "DR"
                    }
                    val created = LedgerAccount(
                        id = UUID.randomUUID().toString(),
                        name = head,
                        groupName = groupName,
                        openingBalance = 0.0,
                        balanceType = balanceType,
                        isSystem = 0,
                        isParty = 0
                    )
                    mutableAccounts += created
                    autoCreatedAccounts += created
                    accountIdByName[head] = created
                    closingLedgerBalances[created.id] = 0.0
                    created.id
                }
                closingLedgerBalances[accountId] =
                    (closingLedgerBalances[accountId] ?: 0.0) + (entry.debit - entry.credit)
            }
            if (autoCreatedAccounts.isNotEmpty()) {
                db.ledgerAccountDao().insertLedgerAccounts(autoCreatedAccounts)
            }

            val nextLedgerBalances = mutableAccounts.map { account ->
                val closingSigned = closingLedgerBalances[account.id] ?: 0.0
                LedgerAccountFinancialYearBalance(
                    accountId = account.id,
                    financialYearCode = targetFinancialYearCode,
                    openingBalance = kotlin.math.abs(closingSigned),
                    balanceType = if (closingSigned < 0) "CR" else "DR"
                )
            }
            db.ledgerAccountFinancialYearBalanceDao().upsertBalances(nextLedgerBalances)

            val entriesByParty =
                ledgerEntries.filter { it.partyId != null }.groupBy { it.partyId!! }
            val nextPartyBalances = parties.map { party ->
                val openingRow = partyBalances[party.id]
                val signedOpening = signedAmount(
                    amount = openingRow?.openingBalance ?: party.openingBalance,
                    balanceType = openingRow?.balanceType ?: party.balanceType
                )
                val movement = entriesByParty[party.id].orEmpty()
                    .sumOf { it.debit - it.credit }
                val closingSigned = signedOpening + movement
                PartyFinancialYearBalance(
                    partyId = party.id,
                    financialYearCode = targetFinancialYearCode,
                    openingBalance = kotlin.math.abs(closingSigned),
                    balanceType = if (closingSigned < 0) "CR" else "DR"
                )
            }
            db.partyFinancialYearBalanceDao().upsertBalances(nextPartyBalances)

            val itemsByProduct = voucherItems.groupBy { it.productId }
            val nextProductBalances = products.map { product ->
                val openingRow = productBalances[product.id]
                val openingStock = openingRow?.openingStock ?: product.openingStock
                val movementQty = itemsByProduct[product.id].orEmpty()
                    .filter { voucherMap[it.voucherId]?.status == "POSTED" }
                    .sumOf { item ->
                        when (voucherMap[item.voucherId]?.type) {
                            "PURCHASE", "SALE_RETURN", "GOODS_RECEIPT_NOTE" -> item.qty
                            "SALE", "PURCHASE_RETURN", "DELIVERY_CHALLAN", "REJECTION_NOTE" -> -item.qty
                            else -> 0.0
                        }
                    }
                val closingQty = (openingStock + movementQty).coerceAtLeast(0.0)
                ProductFinancialYearBalance(
                    productId = product.id,
                    financialYearCode = targetFinancialYearCode,
                    openingStock = closingQty,
                    openingStockValue = closingQty * product.purchaseRate
                )
            }
            db.productFinancialYearBalanceDao().upsertBalances(nextProductBalances)

            val completedLog = db.financialYearAuditLogDao().getLog(
                financialYearCode = sourceFinancialYearCode,
                targetFinancialYearCode = targetFinancialYearCode,
                action = "YEAR_CLOSE_COMPLETED"
            )
            if (completedLog == null) {
                db.financialYearAuditLogDao().insertLog(
                    FinancialYearAuditLog(
                        id = UUID.randomUUID().toString(),
                        action = "YEAR_CLOSE_COMPLETED",
                        financialYearCode = sourceFinancialYearCode,
                        targetFinancialYearCode = targetFinancialYearCode,
                        detailsJson = JSONObject()
                            .put("inventoryItemsCarried", nextProductBalances.count())
                            .put("partyBalancesCarried", nextPartyBalances.count())
                            .put("ledgerBalancesCarried", nextLedgerBalances.count())
                            .put("lockedSourceYear", lockSourceYear)
                            .toString()
                    )
                )
            }

            val closedAt = System.currentTimeMillis()
            db.financialYearDao().updateYearStatus(
                code = sourceFinancialYearCode,
                isClosed = true,
                isLocked = lockSourceYear,
                closedAt = closedAt,
                lockedAt = if (lockSourceYear) closedAt else null
            )

            FinancialYearCloseResult(
                sourceFinancialYearCode = sourceFinancialYearCode,
                targetFinancialYearCode = targetFinancialYearCode,
                inventoryItemsCarried = nextProductBalances.count(),
                partyBalancesCarried = nextPartyBalances.count(),
                ledgerBalancesCarried = nextLedgerBalances.count(),
                lockedSourceYear = lockSourceYear
            )
        }
    }

    private fun signedAmount(amount: Double, balanceType: String): Double =
        if (balanceType.equals("CR", ignoreCase = true)) -amount else amount

    suspend fun insertSampleData() {
        seedLedgersIfEmpty()
        if (hasBusinessData()) return
        fun daysAgoAt(days: Int, hour: Int, minute: Int): Long {
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.DAY_OF_YEAR, -days)
            cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
            cal.set(java.util.Calendar.MINUTE, minute)
            cal.set(java.util.Calendar.SECOND, 0)
            cal.set(java.util.Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
        db.withTransaction {
            val v1Date = daysAgoAt(5, 10, 30)
            val v2Date = daysAgoAt(3, 12, 15)
            val v3Date = daysAgoAt(1, 16, 45)
            val v4Date = daysAgoAt(0, 11, 0)
            val defaultFy = getFinancialYear(v4Date)

            // Customers
            val p1 = Party(
                id = UUID.randomUUID().toString(),
                name = "Agarwal Distributors",
                type = "CUSTOMER",
                phone = "9876543210",
                email = "agarwal@test.com",
                address = "12/A MG Road",
                city = "Kolkata",
                state = "West Bengal",
                stateCode = "19",
                gstin = "19AAACA1234A1Z1",
                pan = "AAACA1234A",
                openingBalance = 5000.0,
                balanceType = "DR"
            )
            val p2 = Party(
                id = UUID.randomUUID().toString(),
                name = "Sharma Electronics",
                type = "CUSTOMER",
                phone = "9870011223",
                email = "sharma@test.com",
                address = "56 Sector 18",
                city = "Gurugram",
                state = "Haryana",
                stateCode = "06",
                gstin = "06AAACT9182K2Z0",
                pan = "AAACT9182K",
                openingBalance = 0.0,
                balanceType = "DR"
            )
            // Supplier
            val p3 = Party(
                id = UUID.randomUUID().toString(),
                name = "Bharat Wholesalers",
                type = "SUPPLIER",
                phone = "9001122334",
                email = "contact@bharat.com",
                address = "Flat 4, Link Road",
                city = "Mumbai",
                state = "Maharashtra",
                stateCode = "27",
                gstin = "27AAACB3412B1Z8",
                pan = "AAACB3412B",
                openingBalance = 15000.0,
                balanceType = "CR"
            )

            insertParty(p1, defaultFy)
            insertParty(p2, defaultFy)
            insertParty(p3, defaultFy)

            // Products
            val pr1 = Product(
                id = UUID.randomUUID().toString(),
                name = "Steel Basin 18-inch",
                hsnCode = "73241000",
                unit = "PCS",
                saleRate = 1200.0,
                purchaseRate = 850.0,
                gstRate = 18.0,
                openingStock = 50.0,
                currentStock = 50.0
            )
            val pr2 = Product(
                id = UUID.randomUUID().toString(),
                name = "LED Tube Light 20W",
                hsnCode = "85395000",
                unit = "PCS",
                saleRate = 250.0,
                purchaseRate = 170.0,
                gstRate = 12.0,
                openingStock = 120.0,
                currentStock = 120.0
            )
            val pr3 = Product(
                id = UUID.randomUUID().toString(),
                name = "Organic Detergent Powder",
                hsnCode = "34022010",
                unit = "KG",
                saleRate = 180.0,
                purchaseRate = 120.0,
                gstRate = 5.0,
                openingStock = 200.0,
                currentStock = 200.0,
                stockUnit = "KG"
            )

            insertProduct(pr1, defaultFy)
            insertProduct(pr2, defaultFy)
            insertProduct(pr3, defaultFy)

            val v1Fy = getFinancialYear(v1Date)
            val v1Id = UUID.randomUUID().toString()
            val v1 = Voucher(
                id = v1Id,
                voucherNo = "SAL/$v1Fy/0001",
                type = "SALE",
                date = v1Date,
                partyId = p1.id,
                narration = "Sales to Agarwal Distributors",
                taxableAmount = 2400.0,
                cgst = 216.0,
                sgst = 216.0,
                igst = 0.0,
                roundOff = 0.0,
                netAmount = 2832.0,
                paymentMode = "BANK",
                chequeNo = null,
                chequeDate = null,
                bankName = null,
                isIgst = false,
                status = "POSTED",
                financialYearCode = v1Fy
            )
            val v1Items = listOf(
                VoucherItem(
                    id = UUID.randomUUID().toString(),
                    voucherId = v1Id,
                    productId = pr1.id,
                    productName = pr1.name,
                    hsnCode = pr1.hsnCode,
                    qty = 2.0,
                    unit = pr1.unit,
                    rate = 1200.0,
                    discount = 0.0,
                    discountType = "PERCENT",
                    taxableAmount = 2400.0,
                    gstRate = 18.0,
                    cgstAmount = 216.0,
                    sgstAmount = 216.0,
                    igstAmount = 0.0,
                    totalAmount = 2832.0,
                    financialYearCode = v1Fy
                )
            )
            saveAndPostVoucher(v1, v1Items, p1.name)

            // Add an Interstate Sale (Haryana (06) from West Bengal (19))
            val v2Fy = getFinancialYear(v2Date)
            val v2Id = UUID.randomUUID().toString()
            val v2 = Voucher(
                id = v2Id,
                voucherNo = "SAL/$v2Fy/0002",
                type = "SALE",
                date = v2Date,
                partyId = p2.id,
                narration = "Interstate sales to Sharma Electronics",
                taxableAmount = 500.0,
                cgst = 0.0,
                sgst = 0.0,
                igst = 60.0,
                roundOff = 0.0,
                netAmount = 560.0,
                paymentMode = "UPI",
                chequeNo = null,
                chequeDate = null,
                bankName = null,
                isIgst = true,
                status = "POSTED",
                financialYearCode = v2Fy
            )
            val v2Items = listOf(
                VoucherItem(
                    id = UUID.randomUUID().toString(),
                    voucherId = v2Id,
                    productId = pr2.id,
                    productName = pr2.name,
                    hsnCode = pr2.hsnCode,
                    qty = 2.0,
                    unit = pr2.unit,
                    rate = 250.0,
                    discount = 0.0,
                    discountType = "PERCENT",
                    taxableAmount = 500.0,
                    gstRate = 12.0,
                    cgstAmount = 0.0,
                    sgstAmount = 0.0,
                    igstAmount = 60.0,
                    totalAmount = 560.0,
                    financialYearCode = v2Fy
                )
            )
            saveAndPostVoucher(v2, v2Items, p2.name)

            // Add a purchase
            val v3Fy = getFinancialYear(v3Date)
            val v3Id = UUID.randomUUID().toString()
            val v3 = Voucher(
                id = v3Id,
                voucherNo = "PUR/$v3Fy/0001",
                type = "PURCHASE",
                date = v3Date,
                partyId = p3.id,
                narration = "Stock purchase from Bharat Wholesalers",
                taxableAmount = 8500.0,
                cgst = 0.0,
                sgst = 0.0,
                igst = 1530.0,
                roundOff = 0.0,
                netAmount = 10030.0,
                paymentMode = "CASH",
                chequeNo = null,
                chequeDate = null,
                bankName = null,
                isIgst = true,
                status = "POSTED",
                financialYearCode = v3Fy
            )
            val v3Items = listOf(
                VoucherItem(
                    id = UUID.randomUUID().toString(),
                    voucherId = v3Id,
                    productId = pr1.id,
                    productName = pr1.name,
                    hsnCode = pr1.hsnCode,
                    qty = 10.0,
                    unit = pr1.unit,
                    rate = 850.0,
                    discount = 0.0,
                    discountType = "PERCENT",
                    taxableAmount = 8500.0,
                    gstRate = 18.0,
                    cgstAmount = 0.0,
                    sgstAmount = 0.0,
                    igstAmount = 1530.0,
                    totalAmount = 10030.0,
                    financialYearCode = v3Fy
                )
            )
            saveAndPostVoucher(v3, v3Items, p3.name)

            // Add a Receipt
            val v4Fy = getFinancialYear(v4Date)
            val v4Id = UUID.randomUUID().toString()
            val v4 = Voucher(
                id = v4Id,
                voucherNo = "RCP/$v4Fy/0001",
                type = "RECEIPT",
                date = v4Date,
                partyId = p1.id,
                narration = "On account payment from Agarwal Distributors",
                taxableAmount = 0.0,
                cgst = 0.0,
                sgst = 0.0,
                igst = 0.0,
                roundOff = 0.0,
                netAmount = 2000.0,
                paymentMode = "UPI",
                chequeNo = null,
                chequeDate = null,
                bankName = null,
                isIgst = false,
                status = "POSTED",
                financialYearCode = v4Fy
            )
            saveAndPostVoucher(v4, emptyList(), p1.name)
        }
    }
}
