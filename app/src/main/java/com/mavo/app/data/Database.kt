package com.mavo.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.io.File

// ponytail: "ZeroBook.db" is the pre-rebrand on-disk name — the string must stay to FIND old installs' data; the files are retired after a successful copy. Upgrade path: delete once min supported install predates the rebrand.
internal fun migrateLegacyDbFiles(databasesDir: File) {
    val newDb = File(databasesDir, "Mavo.db")
    val oldDb = File(databasesDir, "ZeroBook.db")
    if (newDb.exists() || !oldDb.exists()) return
    val tmpDb = File(databasesDir, "Mavo.db.tmp")
    try {
        tmpDb.delete()
        listOf("wal", "shm").forEach { s ->
            val targetSidecar = File(databasesDir, "Mavo.db-$s")
            if (targetSidecar.isFile) targetSidecar.delete()
            File(databasesDir, "ZeroBook.db-$s").takeIf { it.exists() }
                ?.copyTo(targetSidecar, overwrite = false)
        }
        oldDb.copyTo(tmpDb, overwrite = true)
        if (!tmpDb.renameTo(newDb)) {
            throw java.io.IOException("Failed to finalize Mavo.db rename")
        }
        listOf("ZeroBook.db", "ZeroBook.db-shm", "ZeroBook.db-wal").forEach {
            File(databasesDir, it).delete()
        }
    } catch (_: Exception) {
        // partial copy must never reach Room; legacy files stay put so the next launch retries
        listOf("Mavo.db.tmp", "Mavo.db", "Mavo.db-shm", "Mavo.db-wal").forEach {
            File(databasesDir, it).delete()
        }
    }
}

@Database(
    entities = [
        FinancialYear::class,
        BusinessProfile::class,
        Party::class,
        PartyFinancialYearBalance::class,
        Product::class,
        ProductFinancialYearBalance::class,
        Voucher::class,
        VoucherItem::class,
        JournalDraftLine::class,
        LedgerEntry::class,
        BankCashTransaction::class,
        ReceiptAllocation::class,
        LedgerAccount::class,
        LedgerAccountFinancialYearBalance::class,
        BillReceivable::class,
        FinancialYearAuditLog::class,
        Expense::class,
        Income::class,
        EmailAccount::class,
        EmailAutomationRule::class,
        EmailHistory::class,
        Godown::class
    ],
    version = 19,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun financialYearDao(): FinancialYearDao
    abstract fun businessProfileDao(): BusinessProfileDao
    abstract fun partyDao(): PartyDao
    abstract fun partyFinancialYearBalanceDao(): PartyFinancialYearBalanceDao
    abstract fun productDao(): ProductDao
    abstract fun productFinancialYearBalanceDao(): ProductFinancialYearBalanceDao
    abstract fun voucherDao(): VoucherDao
    abstract fun voucherItemDao(): VoucherItemDao
    abstract fun journalDraftLineDao(): JournalDraftLineDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun bankCashDao(): BankCashDao
    abstract fun receiptAllocationDao(): ReceiptAllocationDao
    abstract fun ledgerAccountDao(): LedgerAccountDao
    abstract fun ledgerAccountFinancialYearBalanceDao(): LedgerAccountFinancialYearBalanceDao
    abstract fun billReceivableDao(): BillReceivableDao
    abstract fun financialYearAuditLogDao(): FinancialYearAuditLogDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun incomeDao(): IncomeDao
    abstract fun godownDao(): GodownDao
    // Email entities stay in the schema for database compatibility, but no
    // DAO exposes them: there is no email sender in the app.

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Single source of truth for all Room schema migrations.
         * When bumping @Database(version = N) to N+1 (e.g., 18 -> 19), append
         * MIGRATION_18_19 here so both production upgrades and automated tests
         * apply the exact same migration chain without losing user data.
         */
        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_1_16,
            MIGRATION_2_16,
            MIGRATION_3_16,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19
        )

        fun closeAndReset() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }

        /**
         * Fold the WAL back into the main DB file without blocking readers
         * (PASSIVE). Called when the app leaves the foreground so a later
         * process kill leaves a small, fully-checkpointed file behind.
         * No-op when the DB was never opened — never opens it just to checkpoint.
         */
        fun checkpointWalIfOpen() {
            val db = INSTANCE ?: return
            Thread {
                runCatching {
                    db.openHelper.writableDatabase
                        .query("PRAGMA wal_checkpoint(PASSIVE)").use { it.moveToFirst() }
                }
            }.start()
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val dbFile = context.getDatabasePath("Mavo.db")
                dbFile.parentFile?.let { migrateLegacyDbFiles(it) }
                // Upgrade existing unencrypted Mavo.db (or migrated ZeroBook.db) to SQLCipher
                // transparently in place using the hardware-backed Keystore key.
                SqlCipherSupport.encryptPlaintextDatabaseIfNeeded(context, dbFile)
                val factory = SqlCipherSupport.createOpenHelperFactory(context, dbFile)
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "Mavo.db"
                )
                    .openHelperFactory(factory)
                    // AUTOMATIC = WAL on every supported API (minSdk 24): committed
                    // transactions live in the -wal file and survive a process
                    // kill/crash (replayed on next open); a rollback journal can
                    // never leave a half-written main file.
                    .setJournalMode(JournalMode.AUTOMATIC)
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            ensureVoucherNoUniqueIndex(db)
                            ensureVoucherExtensionColumns(db)
                            ensureReminderScheduleTable(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            ensureExtensionColumnsIfMissing(db)
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

    }
}

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE id = 1 LIMIT 1")
    fun getProfile(): Flow<BusinessProfile?>

    @Query("SELECT * FROM business_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileSync(): BusinessProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: BusinessProfile)
}

@Dao
interface FinancialYearDao {
    @Query("SELECT * FROM financial_years ORDER BY startDate DESC")
    fun getAllFinancialYears(): Flow<List<FinancialYear>>

    @Query("SELECT * FROM financial_years ORDER BY startDate DESC")
    suspend fun getAllFinancialYearsSync(): List<FinancialYear>

    @Query("SELECT * FROM financial_years WHERE code = :code LIMIT 1")
    suspend fun getFinancialYearByCode(code: String): FinancialYear?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialYear(financialYear: FinancialYear)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialYears(financialYears: List<FinancialYear>)

    @Query(
        "UPDATE financial_years SET isClosed = :isClosed, isLocked = :isLocked, closedAt = :closedAt, lockedAt = :lockedAt WHERE code = :code"
    )
    suspend fun updateYearStatus(
        code: String,
        isClosed: Boolean,
        isLocked: Boolean,
        closedAt: Long?,
        lockedAt: Long?
    )
}

data class DashboardVoucherMetrics(
    val sales: Double,
    val purchases: Double,
    val taxableSales: Double,
    val taxablePurchases: Double,
    val gst: Double
)

data class DashboardLedgerAmount(
    val accountHead: String,
    val partyId: String?,
    val amount: Double
)

data class DashboardLowStockProduct(
    val id: String,
    val name: String,
    val unit: String,
    val currentStock: Double,
    val lowStockThreshold: Double
)

data class PartySummary(
    val id: String,
    val name: String,
    val type: String,
    val phone: String,
    val openingBalance: Double,
    val balanceType: String
)

@Dao
interface PartyDao {
    @Query("SELECT * FROM parties ORDER BY name ASC")
    fun getAllParties(): Flow<List<Party>>

    @Query(
        """
        SELECT p.id, p.name, p.type, p.phone,
               COALESCE(b.openingBalance, p.openingBalance) AS openingBalance,
               COALESCE(b.balanceType, p.balanceType) AS balanceType
        FROM parties AS p
        LEFT JOIN party_financial_year_balances AS b
          ON b.partyId = p.id AND b.financialYearCode = :financialYearCode
        ORDER BY p.name ASC
    """
    )
    fun getPartySummaries(financialYearCode: String): Flow<List<PartySummary>>

    @Query(
        """
        SELECT p.id, p.name, p.type, p.phone,
               COALESCE(b.openingBalance, p.openingBalance) AS openingBalance,
               COALESCE(b.balanceType, p.balanceType) AS balanceType
        FROM parties AS p
        LEFT JOIN party_financial_year_balances AS b
          ON b.partyId = p.id AND b.financialYearCode = :financialYearCode
        WHERE (:typeFilter = 'ALL' OR p.type = :typeFilter OR p.type = 'BOTH')
        ORDER BY p.name ASC
        LIMIT :limit
    """
    )
    fun getPartiesPage(
        financialYearCode: String,
        typeFilter: String,
        limit: Int
    ): Flow<List<PartySummary>>

    @Query("SELECT * FROM parties ORDER BY name ASC")
    suspend fun getAllPartiesSync(): List<Party>

    @Query("SELECT * FROM parties WHERE id = :id LIMIT 1")
    suspend fun getPartyById(id: String): Party?

    @Query("SELECT * FROM parties WHERE id IN (:ids)")
    suspend fun getPartiesByIdsSync(ids: List<String>): List<Party>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParty(party: Party)

    @Query("DELETE FROM parties WHERE id = :id")
    suspend fun deleteParty(id: String)
}

@Dao
interface PartyFinancialYearBalanceDao {
    @Query("SELECT * FROM party_financial_year_balances WHERE financialYearCode = :financialYearCode")
    fun getBalancesForYear(financialYearCode: String): Flow<List<PartyFinancialYearBalance>>

    @Query("SELECT * FROM party_financial_year_balances WHERE financialYearCode = :financialYearCode")
    suspend fun getBalancesForYearSync(financialYearCode: String): List<PartyFinancialYearBalance>

    @Query("SELECT * FROM party_financial_year_balances WHERE partyId = :partyId AND financialYearCode = :financialYearCode LIMIT 1")
    suspend fun getBalance(partyId: String, financialYearCode: String): PartyFinancialYearBalance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalance(balance: PartyFinancialYearBalance)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalances(balances: List<PartyFinancialYearBalance>)

    @Query("DELETE FROM party_financial_year_balances WHERE partyId = :partyId")
    suspend fun deleteBalancesForParty(partyId: String)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query(
        """
        SELECT id, name, unit, current_stock AS currentStock, low_stock_threshold AS lowStockThreshold
        FROM products
        WHERE current_stock <= 0
           OR (enable_stock_alert = 1 AND current_stock <= low_stock_threshold)
        ORDER BY name ASC
    """
    )
    fun getDashboardLowStockProducts(): Flow<List<DashboardLowStockProduct>>

    @Query(
        """
        SELECT COALESCE(SUM(p.current_stock * CASE
            WHEN b.openingStock > 0 THEN b.openingStockValue / b.openingStock
            ELSE p.purchaseRate
        END), 0)
        FROM products AS p
        LEFT JOIN product_financial_year_balances AS b
          ON b.productId = p.id AND b.financialYearCode = :financialYearCode
    """
    )
    fun getDashboardInventoryValue(financialYearCode: String): Flow<Double>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProductsSync(): List<Product>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): Product?

    @Query("SELECT * FROM products WHERE id IN (:ids)")
    suspend fun getProductsByIdsSync(ids: List<String>): List<Product>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: String)
}

@Dao
interface ProductFinancialYearBalanceDao {
    @Query("SELECT * FROM product_financial_year_balances WHERE financialYearCode = :financialYearCode")
    fun getBalancesForYear(financialYearCode: String): Flow<List<ProductFinancialYearBalance>>

    @Query("SELECT * FROM product_financial_year_balances WHERE financialYearCode = :financialYearCode")
    suspend fun getBalancesForYearSync(financialYearCode: String): List<ProductFinancialYearBalance>

    @Query("SELECT * FROM product_financial_year_balances WHERE financialYearCode = :financialYearCode AND productId IN (:productIds)")
    suspend fun getBalancesForProductsSync(
        financialYearCode: String,
        productIds: List<String>
    ): List<ProductFinancialYearBalance>

    @Query("SELECT * FROM product_financial_year_balances WHERE productId = :productId AND financialYearCode = :financialYearCode LIMIT 1")
    suspend fun getBalance(
        productId: String,
        financialYearCode: String
    ): ProductFinancialYearBalance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalance(balance: ProductFinancialYearBalance)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalances(balances: List<ProductFinancialYearBalance>)

    @Query("DELETE FROM product_financial_year_balances WHERE productId = :productId")
    suspend fun deleteBalancesForProduct(productId: String)
}

@Dao
interface VoucherDao {
    @Query("SELECT * FROM vouchers WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getAllVouchersForYear(financialYearCode: String): Flow<List<Voucher>>

    @Query("SELECT * FROM vouchers WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC LIMIT 25")
    fun getRecentVouchersForYear(financialYearCode: String): Flow<List<Voucher>>

    @Query(
        """
        SELECT * FROM vouchers
        WHERE financialYearCode = :financialYearCode
          AND (:statusFilter = '' OR status = :statusFilter)
          AND (:typeFilter = '' OR type = :typeFilter)
        ORDER BY date DESC, createdAt DESC
        LIMIT :limit
    """
    )
    fun getVouchersPageForYear(
        financialYearCode: String,
        statusFilter: String,
        typeFilter: String,
        limit: Int
    ): Flow<List<Voucher>>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'SALE' THEN netAmount WHEN type = 'SALE_RETURN' THEN -netAmount ELSE 0 END), 0) AS sales,
            COALESCE(SUM(CASE WHEN type = 'PURCHASE' THEN netAmount WHEN type = 'PURCHASE_RETURN' THEN -netAmount ELSE 0 END), 0) AS purchases,
            COALESCE(SUM(CASE WHEN type = 'SALE' THEN taxableAmount WHEN type = 'SALE_RETURN' THEN -taxableAmount ELSE 0 END), 0) AS taxableSales,
            COALESCE(SUM(CASE WHEN type = 'PURCHASE' THEN taxableAmount WHEN type = 'PURCHASE_RETURN' THEN -taxableAmount ELSE 0 END), 0) AS taxablePurchases,
            COALESCE(SUM(CASE
                WHEN type IN ('SALE', 'PURCHASE_RETURN') THEN cgst + sgst + igst
                WHEN type IN ('SALE_RETURN', 'PURCHASE') THEN -(cgst + sgst + igst)
                ELSE 0
            END), 0) AS gst
        FROM vouchers
        WHERE financialYearCode = :financialYearCode
          AND status = 'POSTED'
          AND date >= :fromDate
          AND date < :toDate
    """
    )
    fun getDashboardVoucherMetrics(
        financialYearCode: String,
        fromDate: Long,
        toDate: Long
    ): Flow<DashboardVoucherMetrics>

    @Query("SELECT COUNT(*) FROM vouchers WHERE financialYearCode = :financialYearCode")
    suspend fun countVouchersForYear(financialYearCode: String): Int

    @Query("SELECT * FROM vouchers WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    suspend fun getAllVouchersForYearSync(financialYearCode: String): List<Voucher>

    @Query("SELECT * FROM vouchers WHERE id = :id LIMIT 1")
    suspend fun getVoucherById(id: String): Voucher?

    @Query("SELECT * FROM vouchers WHERE type = :type AND financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getVouchersByType(type: String, financialYearCode: String): Flow<List<Voucher>>

    @Query("SELECT voucherNo FROM vouchers WHERE type = :type AND financialYearCode = :financialYearCode AND voucherNo LIKE :pattern")
    suspend fun getVoucherNumbersByPattern(
        type: String,
        financialYearCode: String,
        pattern: String
    ): List<String>

    @Query("UPDATE vouchers SET outstandingAmount = :outstandingAmount WHERE id = :id")
    suspend fun updateOutstandingAmount(id: String, outstandingAmount: Double)

    @Query("SELECT COUNT(*) FROM vouchers WHERE type = :type AND financialYearCode = :financialYearCode AND voucherNo = :voucherNo")
    suspend fun countDuplicateVoucherNo(
        type: String,
        financialYearCode: String,
        voucherNo: String
    ): Int

    @Query("SELECT COUNT(*) FROM vouchers WHERE partyId = :partyId")
    suspend fun countByPartyId(partyId: String): Int

    @Query("SELECT id FROM vouchers WHERE partyId = :partyId")
    suspend fun getIdsByPartyId(partyId: String): List<String>

    @Query("SELECT * FROM vouchers WHERE id IN (:ids)")
    suspend fun getVouchersByIdsSync(ids: List<String>): List<Voucher>

    @Query("SELECT * FROM vouchers WHERE financialYearCode = :financialYearCode AND type = 'SALE' AND status = 'POSTED' AND partyId IN (:partyIds)")
    suspend fun getPostedSalesForPartiesSync(
        financialYearCode: String,
        partyIds: List<String>
    ): List<Voucher>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoucher(voucher: Voucher)

    @Query("DELETE FROM vouchers WHERE id = :id")
    suspend fun deleteVoucher(id: String)
}

@Dao
interface VoucherItemDao {
    @Query("SELECT * FROM voucher_items WHERE voucherId = :voucherId")
    fun getItemsForVoucher(voucherId: String): Flow<List<VoucherItem>>

    @Query("SELECT * FROM voucher_items WHERE voucherId = :voucherId")
    suspend fun getItemsForVoucherSync(voucherId: String): List<VoucherItem>

    @Query("SELECT * FROM voucher_items WHERE financialYearCode = :financialYearCode")
    suspend fun getAllItemsForYearSync(financialYearCode: String): List<VoucherItem>

    @Query("SELECT * FROM voucher_items WHERE financialYearCode = :financialYearCode")
    fun getAllItemsForYear(financialYearCode: String): Flow<List<VoucherItem>>

    @Query("SELECT * FROM voucher_items WHERE financialYearCode = :financialYearCode AND productId IN (:productIds)")
    suspend fun getItemsForProductsForYearSync(
        financialYearCode: String,
        productIds: List<String>
    ): List<VoucherItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<VoucherItem>)

    @Query("DELETE FROM voucher_items WHERE voucherId = :voucherId")
    suspend fun deleteItemsForVoucher(voucherId: String)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM ledger_entries WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getAllLedgerEntriesForYear(financialYearCode: String): Flow<List<LedgerEntry>>

    @Query(
        """
        SELECT accountHead, partyId, SUM(debit - credit) AS amount
        FROM ledger_entries
        WHERE financialYearCode = :financialYearCode
        GROUP BY accountHead, partyId
    """
    )
    fun getDashboardBalances(financialYearCode: String): Flow<List<DashboardLedgerAmount>>

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE financialYearCode = :financialYearCode")
    suspend fun countLedgerEntriesForYear(financialYearCode: String): Int

    /** Net (debit - credit) for one party up to [date], excluding one voucher — in SQL, not by loading the year's ledger into RAM. */
    @Query(
        """SELECT COALESCE(SUM(debit - credit), 0) FROM ledger_entries
           WHERE partyId = :partyId AND voucherId != :excludeVoucherId
             AND date <= :date AND financialYearCode = :financialYearCode"""
    )
    suspend fun sumPartyBalanceUpTo(
        partyId: String,
        excludeVoucherId: String,
        date: Long,
        financialYearCode: String
    ): Double

    @Query("SELECT * FROM ledger_entries WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    suspend fun getAllLedgerEntriesForYearSync(financialYearCode: String): List<LedgerEntry>

    @Query("SELECT * FROM ledger_entries WHERE accountHead = :accountHead AND financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getLedgerEntriesByAccount(
        accountHead: String,
        financialYearCode: String
    ): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries WHERE voucherId = :voucherId")
    suspend fun getLedgerEntriesByVoucherId(voucherId: String): List<LedgerEntry>

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE voucherId IN (:voucherIds)")
    suspend fun countByVoucherIds(voucherIds: List<String>): Int

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE partyId IN (:partyIds) OR accountHead IN (:legacyHeads)")
    suspend fun countByParties(partyIds: List<String>, legacyHeads: List<String>): Int

    @Query(
        """
        SELECT * FROM ledger_entries
        WHERE partyId = :partyId OR (partyId IS NULL AND accountHead = :legacyHead)
        ORDER BY date ASC, createdAt DESC
        """
    )
    fun getEntriesForParty(partyId: String, legacyHead: String): Flow<List<LedgerEntry>>

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE partyId = :partyId")
    suspend fun countByPartyId(partyId: String): Int

    @Query("SELECT * FROM ledger_entries WHERE partyId IS NULL AND accountHead LIKE 'Party: %'")
    suspend fun getEntriesWithNullPartyIdAndPartyPrefix(): List<LedgerEntry>

    @Query("UPDATE ledger_entries SET partyId = :partyId WHERE id = :entryId")
    suspend fun updatePartyId(entryId: String, partyId: String)

    @Query("UPDATE ledger_entries SET partyId = :partyId WHERE id IN (:entryIds)")
    suspend fun updatePartyIdBulk(entryIds: List<String>, partyId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<LedgerEntry>)

    @Query("DELETE FROM ledger_entries WHERE voucherId = :voucherId")
    suspend fun deleteLedgerEntriesForVoucher(voucherId: String)

    @Query("DELETE FROM ledger_entries WHERE partyId = :partyId")
    suspend fun deleteEntriesByPartyId(partyId: String)

    @Query("DELETE FROM ledger_entries WHERE partyId IS NULL AND accountHead = :legacyHead")
    suspend fun deleteLegacyEntriesByHead(legacyHead: String)
}

@Dao
interface JournalDraftLineDao {
    @Query("SELECT * FROM journal_draft_lines WHERE voucherId = :voucherId ORDER BY position ASC")
    suspend fun getLinesForVoucher(voucherId: String): List<JournalDraftLine>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLines(lines: List<JournalDraftLine>)

    @Query("DELETE FROM journal_draft_lines WHERE voucherId = :voucherId")
    suspend fun deleteLinesForVoucher(voucherId: String)
}

@Dao
interface BankCashDao {
    @Query("SELECT * FROM bank_cash_transactions WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getAllTransactionsForYear(financialYearCode: String): Flow<List<BankCashTransaction>>

    @Query("SELECT * FROM bank_cash_transactions WHERE financialYearCode = :financialYearCode ORDER BY date DESC, createdAt DESC")
    suspend fun getAllTransactionsForYearSync(financialYearCode: String): List<BankCashTransaction>

    @Query("SELECT * FROM bank_cash_transactions WHERE financialYearCode = :financialYearCode AND mode = 'CASH' ORDER BY date DESC, createdAt DESC")
    fun getCashTransactions(financialYearCode: String): Flow<List<BankCashTransaction>>

    @Query("SELECT * FROM bank_cash_transactions WHERE financialYearCode = :financialYearCode AND mode != 'CASH' ORDER BY date DESC, createdAt DESC")
    fun getBankTransactions(financialYearCode: String): Flow<List<BankCashTransaction>>

    @Query("SELECT * FROM bank_cash_transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): BankCashTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: BankCashTransaction)

    @Query("DELETE FROM bank_cash_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    @Query("DELETE FROM bank_cash_transactions WHERE sourceVoucherId = :voucherId")
    suspend fun deleteTransactionsByVoucher(voucherId: String)
}

@Dao
interface ReceiptAllocationDao {
    @Query("SELECT * FROM receipt_allocations WHERE receiptId = :receiptId")
    fun getAllocationsForReceipt(receiptId: String): Flow<List<ReceiptAllocation>>

    @Query("SELECT * FROM receipt_allocations WHERE financialYearCode = :financialYearCode")
    fun getAllReceiptAllocations(financialYearCode: String): Flow<List<ReceiptAllocation>>

    @Query("SELECT * FROM receipt_allocations WHERE invoiceId = :invoiceId")
    suspend fun getAllocationsForInvoiceSync(invoiceId: String): List<ReceiptAllocation>

    @Query("SELECT * FROM receipt_allocations WHERE receiptId = :receiptId")
    suspend fun getAllocationsForReceiptSync(receiptId: String): List<ReceiptAllocation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllocation(allocation: ReceiptAllocation)

    @Query("DELETE FROM receipt_allocations WHERE receiptId = :receiptId")
    suspend fun deleteAllocationsByReceipt(receiptId: String)

    @Query("DELETE FROM receipt_allocations WHERE invoiceId = :invoiceId")
    suspend fun deleteAllocationsByInvoice(invoiceId: String)
}

@Dao
interface LedgerAccountDao {
    @Query("SELECT * FROM ledger_accounts ORDER BY name ASC")
    fun getAllLedgerAccounts(): Flow<List<LedgerAccount>>

    @Query("SELECT * FROM ledger_accounts ORDER BY name ASC")
    suspend fun getAllLedgerAccountsSync(): List<LedgerAccount>

    @Query("SELECT 1 FROM ledger_accounts LIMIT 1")
    suspend fun hasAnyLedgerAccount(): Int?

    @Query(
        """
        SELECT a.name AS accountHead, NULL AS partyId,
               CASE WHEN COALESCE(b.balanceType, a.balanceType) = 'DR'
                    THEN COALESCE(b.openingBalance, a.openingBalance)
                    ELSE -COALESCE(b.openingBalance, a.openingBalance)
               END AS amount
        FROM ledger_accounts AS a
        LEFT JOIN ledger_account_financial_year_balances AS b
          ON b.accountId = a.id AND b.financialYearCode = :financialYearCode
        WHERE a.name IN ('Cash', 'Bank')
    """
    )
    fun getCashBankOpeningBalances(financialYearCode: String): Flow<List<DashboardLedgerAmount>>

    @Query("SELECT * FROM ledger_accounts WHERE id = :id LIMIT 1")
    suspend fun getLedgerAccountById(id: String): LedgerAccount?

    @Query("SELECT * FROM ledger_accounts WHERE name = :name LIMIT 1")
    suspend fun getLedgerAccountByName(name: String): LedgerAccount?

    @Query("SELECT * FROM ledger_accounts WHERE partyId = :partyId LIMIT 1")
    suspend fun getLedgerAccountByPartyId(partyId: String): LedgerAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerAccount(account: LedgerAccount)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerAccounts(accounts: List<LedgerAccount>)

    @Query("UPDATE ledger_accounts SET openingBalance = :balance WHERE id = :id")
    suspend fun updateOpeningBalance(id: String, balance: Double)

    @Query("DELETE FROM ledger_accounts WHERE id = :id")
    suspend fun deleteLedgerAccount(id: String)

    @Query("DELETE FROM ledger_accounts WHERE partyId = :partyId")
    suspend fun deleteLedgerAccountByParty(partyId: String)
}

@Dao
interface LedgerAccountFinancialYearBalanceDao {
    @Query("SELECT * FROM ledger_account_financial_year_balances WHERE financialYearCode = :financialYearCode")
    fun getBalancesForYear(financialYearCode: String): Flow<List<LedgerAccountFinancialYearBalance>>

    @Query("SELECT * FROM ledger_account_financial_year_balances WHERE financialYearCode = :financialYearCode")
    suspend fun getBalancesForYearSync(financialYearCode: String): List<LedgerAccountFinancialYearBalance>

    @Query("SELECT * FROM ledger_account_financial_year_balances WHERE accountId = :accountId AND financialYearCode = :financialYearCode LIMIT 1")
    suspend fun getBalance(
        accountId: String,
        financialYearCode: String
    ): LedgerAccountFinancialYearBalance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalance(balance: LedgerAccountFinancialYearBalance)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalances(balances: List<LedgerAccountFinancialYearBalance>)

    @Query("DELETE FROM ledger_account_financial_year_balances WHERE accountId = :accountId")
    suspend fun deleteBalancesForAccount(accountId: String)
}

@Dao
interface BillReceivableDao {
    @Query("SELECT * FROM bills_receivable WHERE financialYearCode = :financialYearCode ORDER BY billDate DESC")
    fun getAllBills(financialYearCode: String): Flow<List<BillReceivable>>

    @Query("SELECT * FROM bills_receivable WHERE financialYearCode = :financialYearCode ORDER BY billDate DESC")
    suspend fun getAllBillsSync(financialYearCode: String): List<BillReceivable>

    @Query("SELECT * FROM bills_receivable WHERE voucherId = :voucherId LIMIT 1")
    suspend fun getBillByVoucherId(voucherId: String): BillReceivable?

    @Query("SELECT COUNT(*) FROM bills_receivable WHERE partyId = :partyId")
    suspend fun countByPartyId(partyId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillReceivable)

    @Query("DELETE FROM bills_receivable WHERE voucherId = :voucherId")
    suspend fun deleteBillByVoucherId(voucherId: String)

    @Query("DELETE FROM bills_receivable WHERE partyId = :partyId")
    suspend fun deleteBillsByPartyId(partyId: String)
}

@Dao
interface FinancialYearAuditLogDao {
    @Query("SELECT * FROM financial_year_audit_logs WHERE financialYearCode = :financialYearCode ORDER BY createdAt DESC")
    fun getLogsForYear(financialYearCode: String): Flow<List<FinancialYearAuditLog>>

    @Query("SELECT * FROM financial_year_audit_logs WHERE financialYearCode = :financialYearCode AND targetFinancialYearCode = :targetFinancialYearCode AND action = :action LIMIT 1")
    suspend fun getLog(
        financialYearCode: String,
        targetFinancialYearCode: String?,
        action: String
    ): FinancialYearAuditLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: FinancialYearAuditLog)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE fyLabel = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getExpenses(financialYearCode: String): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE fyLabel = :financialYearCode ORDER BY date DESC, createdAt DESC")
    suspend fun getExpensesSync(financialYearCode: String): List<Expense>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: String): Expense?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: String)
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes WHERE fyLabel = :financialYearCode ORDER BY date DESC, createdAt DESC")
    fun getIncomes(financialYearCode: String): Flow<List<Income>>

    @Query("SELECT * FROM incomes WHERE fyLabel = :financialYearCode ORDER BY date DESC, createdAt DESC")
    suspend fun getIncomesSync(financialYearCode: String): List<Income>

    @Query("SELECT * FROM incomes WHERE id = :id LIMIT 1")
    suspend fun getIncomeById(id: String): Income?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncome(income: Income)

    @Query("DELETE FROM incomes WHERE id = :id")
    suspend fun deleteIncome(id: String)
}

@Dao
interface GodownDao {
    @Query("SELECT * FROM godowns ORDER BY is_default DESC, name ASC")
    fun getGodowns(): Flow<List<Godown>>

    @Query("SELECT * FROM godowns ORDER BY is_default DESC, name ASC")
    suspend fun getGodownsSync(): List<Godown>

    @Query("SELECT * FROM godowns WHERE id = :id LIMIT 1")
    suspend fun getGodownById(id: String): Godown?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGodown(godown: Godown)

    @Query("DELETE FROM godowns WHERE id = :id")
    suspend fun deleteGodown(id: String)
}
