package com.mavo.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.AppRepository
import com.mavo.app.data.FinancialYearUtils
import com.mavo.app.data.Party
import com.mavo.app.data.ReceiptAllocation
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.ui.isSqliteFile
import com.mavo.app.ui.validateBackupDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditRoomRepositoryTests {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val fy = "2026-27"
    private val saleDate: Long get() = FinancialYearUtils.startMillisFor(fy) + 86_400_000L

    private fun party() = Party(
        id = "p1",
        name = "Ramesh",
        type = "CUSTOMER",
        phone = "",
        email = "",
        address = "",
        city = "",
        state = "",
        stateCode = "",
        gstin = null,
        pan = null,
        openingBalance = 0.0,
        balanceType = "DR"
    )

    private fun creditSale() = Voucher(
        id = "s1",
        voucherNo = "SAL/2026-27/0001",
        type = "SALE",
        date = saleDate,
        partyId = "p1",
        narration = "credit sale",
        taxableAmount = 1000.0,
        cgst = 90.0,
        sgst = 90.0,
        igst = 0.0,
        roundOff = 0.0,
        netAmount = 1180.0,
        paymentMode = "CREDIT",
        chequeNo = null,
        chequeDate = null,
        bankName = null,
        isIgst = false,
        status = "POSTED",
        financialYearCode = fy
    )

    private fun creditSaleItems() = listOf(
        VoucherItem(
            id = "i1",
            voucherId = "s1",
            productId = "pr1",
            productName = "Widget",
            hsnCode = "",
            qty = 1.0,
            unit = "PCS",
            rate = 1000.0,
            discount = 0.0,
            discountType = "PERCENT",
            taxableAmount = 1000.0,
            gstRate = 18.0,
            cgstAmount = 90.0,
            sgstAmount = 90.0,
            igstAmount = 0.0,
            totalAmount = 1180.0,
            financialYearCode = fy
        )
    )

    private fun receiptAllocs(amount: Double) = listOf(
        ReceiptAllocation(
            id = "a1",
            receiptId = "r1",
            invoiceId = "s1",
            allocatedAmount = amount,
            financialYearCode = fy
        )
    )

    private fun createInMemoryDb(): AppDatabase {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        // The app database callbacks create this raw table on open (see
        // AppDatabase.getDatabase); in-memory test DBs have no callbacks.
        com.mavo.app.data.ensureReminderScheduleTable(db.openHelper.writableDatabase)
        return db
    }

    @Test
    fun importer_summarySplitsDuplicatesAndInvalidRows() = runBlocking {
        val db = createInMemoryDb()
        try {
            val headers = listOf(
                "voucherNo", "type", "date", "partyName", "netAmount", "paymentMode", "status"
            )
            val rows = listOf(
                headers,
                listOf("SAL/1", "SALE", "2026-12-01", "Acme", "118", "CASH", "POSTED"),
                listOf("SAL/1", "SALE", "2026-12-01", "Acme", "118", "CASH", "POSTED"),
                listOf("SAL/2", "SALE", "not-a-date", "Acme", "118", "CASH", "POSTED"),
                listOf("SAL/3", "SALE", "2026-12-02", "Acme", "abc", "CASH", "POSTED")
            )
            val summary = com.mavo.app.services.CsvTransferManager.Importer(
                db, fy, { _, _, _ -> }, emptyList(), "CSV file"
            ).importAll(listOf(com.mavo.app.services.XlsxSupport.SheetData("Vouchers", rows)))

            assertEquals("CSV file", summary.typeLabel)
            assertEquals(1, db.voucherDao().getAllVouchersForYearSync(fy).size)
            assertTrue("duplicates=${summary.duplicateCount}", summary.duplicateCount >= 1)
            assertTrue("invalid=${summary.invalidCount}", summary.invalidCount >= 2)
            assertTrue(summary.invalidItems.any { it.contains("SAL/2") })
            assertTrue(summary.invalidItems.any { it.contains("SAL/3") })
            assertTrue(summary.invalidItems.none { it.contains("SAL/1") })
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteAllBusinessData_clearsEveryBusinessTable() = runBlocking {
        val db = createInMemoryDb()
        try {
            val repo = AppRepository(db)
            repo.insertParty(party(), fy)
            repo.saveAndPostVoucher(creditSale(), creditSaleItems(), "Ramesh")
            repo.insertGodown(
                com.mavo.app.data.Godown(id = "g1", name = "Warehouse 2", isDefault = false)
            )
            assertTrue(db.voucherDao().getAllVouchersForYearSync(fy).isNotEmpty())
            assertTrue(db.godownDao().getGodownsSync().isNotEmpty())

            repo.deleteAllBusinessData(fy)

            assertTrue(db.godownDao().getGodownsSync().isEmpty())
            assertTrue(db.voucherDao().getAllVouchersForYearSync(fy).isEmpty())
            assertTrue(db.partyDao().getAllPartiesSync().isEmpty())
            assertTrue(db.ledgerDao().getAllLedgerEntriesForYearSync(fy).isEmpty())
            assertTrue(db.voucherItemDao().getAllItemsForYearSync(fy).isEmpty())
            assertTrue(db.billReceivableDao().getAllBillsSync(fy).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun receiptAllocation_survivesEditAndDeleteRestoresOutstanding() = runBlocking {
        val db = createInMemoryDb()
        try {
            val repo = AppRepository(db)
            repo.insertParty(party(), fy)
            repo.saveAndPostVoucher(creditSale(), creditSaleItems(), "Ramesh")

            val bill = db.billReceivableDao().getBillByVoucherId("s1")
            assertNotNull(bill)
            assertEquals(1180.0, bill!!.outstandingAmount, 0.001)
            val entries = db.ledgerDao().getLedgerEntriesByVoucherId("s1")
            assertEquals(
                entries.sumOf { it.debit },
                entries.sumOf { it.credit },
                0.001
            )
            assertTrue(entries.any { it.accountHead == "Party: Ramesh" && it.debit == 1180.0 })

            val receipt = Voucher(
                id = "r1",
                voucherNo = "RCP/2026-27/0001",
                type = "RECEIPT",
                date = saleDate + 1000L,
                partyId = "p1",
                narration = "receipt",
                taxableAmount = 0.0,
                cgst = 0.0,
                sgst = 0.0,
                igst = 0.0,
                roundOff = 0.0,
                netAmount = 1180.0,
                paymentMode = "CASH",
                chequeNo = null,
                chequeDate = null,
                bankName = null,
                isIgst = false,
                status = "POSTED",
                financialYearCode = fy
            )
            repo.saveAndPostVoucher(
                receipt, emptyList(), "Ramesh", allocations = receiptAllocs(1180.0)
            )
            assertEquals(
                0.0,
                db.voucherDao().getVoucherById("s1")!!.outstandingAmount,
                0.001
            )

            // Edit the receipt (narration only) keeping the loaded allocation.
            repo.saveAndPostVoucher(
                receipt.copy(narration = "edited"),
                emptyList(),
                "Ramesh",
                allocations = receiptAllocs(1180.0)
            )
            assertEquals(
                "invoice must stay settled after a receipt edit",
                0.0,
                db.voucherDao().getVoucherById("s1")!!.outstandingAmount,
                0.001
            )

            // Deleting a party also deletes its vouchers and ledger history.
            repo.deleteParty("p1", fy)
            assertEquals(null, db.partyDao().getPartyById("p1"))
            assertEquals(null, db.voucherDao().getVoucherById("s1"))
            assertEquals(null, db.voucherDao().getVoucherById("r1"))
            assertTrue(db.ledgerDao().countByPartyId("p1") == 0)
            // Restore the scenario below: deleting an already-deleted party is a no-op.
            repo.insertParty(party(), fy)
            repo.saveAndPostVoucher(
                creditSale(), creditSaleItems(), "Ramesh"
            )
            repo.saveAndPostVoucher(
                receipt, emptyList(), "Ramesh", allocations = receiptAllocs(1180.0)
            )

            repo.deleteVoucher("r1")
            assertEquals(
                1180.0,
                db.voucherDao().getVoucherById("s1")!!.outstandingAmount,
                0.001
            )

            repo.deleteVoucher("s1")
            repo.deleteParty("p1", fy)
            assertEquals(null, db.partyDao().getPartyById("p1"))
        } finally {
            db.close()
        }
    }

    @Test
    fun chequeSale_postsToBankNotParty() = runBlocking {
        val db = createInMemoryDb()
        try {
            val repo = AppRepository(db)
            repo.insertParty(party(), fy)
            repo.saveAndPostVoucher(
                creditSale().copy(
                    voucherNo = "SAL/2026-27/0002",
                    paymentMode = "CHEQUE",
                    netAmount = 590.0,
                    taxableAmount = 500.0,
                    cgst = 45.0,
                    sgst = 45.0
                ),
                creditSaleItems().map {
                    it.copy(
                        rate = 500.0,
                        taxableAmount = 500.0,
                        cgstAmount = 45.0,
                        sgstAmount = 45.0,
                        totalAmount = 590.0
                    )
                },
                "Ramesh"
            )
            val entries = db.ledgerDao().getLedgerEntriesByVoucherId("s1")
            assertTrue(entries.any { it.accountHead == "Bank" && it.debit == 590.0 })
            assertTrue(entries.none { it.accountHead.startsWith("Party:") && it.debit > 0.0 })
            val transactions = db.bankCashDao().getAllTransactionsForYearSync(fy)
            assertTrue(transactions.any { it.mode == "CHEQUE" && it.amount == 590.0 })
        } finally {
            db.close()
        }
    }

    @Test
    fun migration16To17_preservesRawVoucherColumnsAndCreatesUniqueIndex() {
        val schemaFile = listOf(
            File("schemas/com.mavo.app.data.AppDatabase/16.json"),
            File("app/schemas/com.mavo.app.data.AppDatabase/16.json"),
            File("../app/schemas/com.mavo.app.data.AppDatabase/16.json")
        ).firstOrNull { it.exists() }
        assertNotNull("schema 16.json not found", schemaFile)
        val schema17Text = listOf(
            File("schemas/com.mavo.app.data.AppDatabase/17.json"),
            File("app/schemas/com.mavo.app.data.AppDatabase/17.json"),
            File("../app/schemas/com.mavo.app.data.AppDatabase/17.json")
        ).firstOrNull { it.exists() }?.readText().orEmpty()
        assertTrue(schema17Text.contains("payment_mode"))
        assertTrue(schema17Text.contains("index_vouchers_type_fy_no"))

        val root = JSONObject(schemaFile!!.readText())
        val database = root.getJSONObject("database")
        val identityHash = database.getString("identityHash")
        val dbFile = context.getDatabasePath("migtest.db")
        dbFile.parentFile?.mkdirs()
        listOf(
            dbFile,
            File(dbFile.path + "-wal"),
            File(dbFile.path + "-shm")
        ).forEach { it.delete() }

        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            val entities = database.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val tableName = entity.getString("tableName")
                val createSql = entity.optString("createSql")
                if (createSql.isNotBlank()) {
                    sqlite.execSQL(createSql.replace("\${TABLE_NAME}", tableName))
                }
                val indices = entity.optJSONArray("indices")
                if (indices != null) {
                    for (j in 0 until indices.length()) {
                        val indexSql = indices.getJSONObject(j).optString("createSql")
                        if (indexSql.isNotBlank()) {
                            sqlite.execSQL(indexSql.replace("\${TABLE_NAME}", tableName))
                        }
                    }
                }
            }
            val setupQueries = database.optJSONArray("setupQueries")
            if (setupQueries != null) {
                for (i in 0 until setupQueries.length()) {
                    sqlite.execSQL(setupQueries.getString(i))
                }
            }
            // Legacy raw extension columns as added by ensureVoucherExtensionColumns.
            listOf(
                "ALTER TABLE vouchers ADD COLUMN payment_mode TEXT DEFAULT ''",
                "ALTER TABLE vouchers ADD COLUMN partial_amount_paid REAL DEFAULT 0",
                "ALTER TABLE vouchers ADD COLUMN partial_payment_submode TEXT DEFAULT ''",
                "ALTER TABLE vouchers ADD COLUMN credit_due_date TEXT DEFAULT ''",
                "ALTER TABLE vouchers ADD COLUMN reference_no TEXT DEFAULT ''",
                "ALTER TABLE vouchers ADD COLUMN other_references TEXT DEFAULT ''",
                "ALTER TABLE vouchers ADD COLUMN remaining_credit_amount REAL DEFAULT 0",
                "ALTER TABLE vouchers ADD COLUMN is_advance INTEGER DEFAULT 0",
                "ALTER TABLE vouchers ADD COLUMN advance_for TEXT DEFAULT ''"
            ).forEach { sqlite.execSQL(it) }

            val values = ContentValues().apply {
                put("id", "s1")
                put("voucherNo", "SAL/2026-27/0001")
                put("type", "SALE")
                put("date", saleDate)
                putNull("partyId")
                put("narration", "")
                put("taxableAmount", 100.0)
                put("cgst", 0.0)
                put("sgst", 0.0)
                put("igst", 0.0)
                put("roundOff", 0.0)
                put("netAmount", 100.0)
                put("paymentMode", "CASH")
                put("isIgst", 0)
                put("documentType", "")
                put("additionalChargesJson", "[]")
                put("transport_name", "")
                put("transport_lr_no", "")
                put("lrDate", 0)
                put("transport_vehicle", "")
                put("transport_gstin", "")
                put("dispatchDocNo", "")
                put("dispatchDocDate", 0)
                put("transport_destination", "")
                put("termsOfDelivery", "")
                put("buyerOrderNo", "")
                put("buyerOrderDate", 0)
                put("referenceNo", "")
                put("status", "POSTED")
                put("outstandingAmount", 0.0)
                put("financialYearCode", fy)
                put("createdAt", 1L)
                put("payment_mode", "BANK")
                put("partial_amount_paid", 40.0)
                put("partial_payment_submode", "CASH")
                put("credit_due_date", "")
                put("reference_no", "")
                put("other_references", "")
                put("remaining_credit_amount", 60.0)
                put("is_advance", 0)
                put("advance_for", "")
            }
            sqlite.insertOrThrow("vouchers", null, values)
            sqlite.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, ?)",
                arrayOf(identityHash)
            )
            sqlite.version = 16
        } finally {
            sqlite.close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, "migtest.db")
            .allowMainThreadQueries()
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .build()
        try {
            db.openHelper.writableDatabase
            val voucher = runBlocking { db.voucherDao().getVoucherById("s1") }
            assertNotNull(voucher)
            assertEquals("BANK", voucher!!.rawPaymentMode)
            assertEquals(40.0, voucher.partialAmountPaid, 0.001)
            assertEquals(60.0, voucher.remainingCreditAmount, 0.001)
            val indexCount = db.openHelper.readableDatabase.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = 'index_vouchers_type_fy_no'"
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            assertEquals(1, indexCount)
            val newIndexes = listOf(
                "index_vouchers_financialYearCode_date",
                "index_vouchers_type_financialYearCode_date",
                "index_ledger_entries_financialYearCode_date",
                "index_ledger_entries_accountHead_financialYearCode",
                "index_bank_cash_transactions_financialYearCode_mode_date",
                "index_ledger_accounts_partyId",
                "index_ledger_accounts_name",
                "index_expenses_fyLabel_date",
                "index_incomes_fyLabel_date"
            )
            newIndexes.forEach { name ->
                val count = db.openHelper.readableDatabase.query(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = ?",
                    arrayOf(name)
                ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
                assertEquals("Missing index $name", 1, count)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun restoreValidation_rejectsTruncatedAndTextFiles() {
        val truncated = File.createTempFile("truncated", ".db").apply {
            writeBytes("SQLite format 3\u0000".toByteArray() + ByteArray(64) { 7 })
        }
        assertTrue(isSqliteFile(truncated))
        assertFalse(validateBackupDatabase(truncated))

        val text = File.createTempFile("text", ".db").apply {
            writeText("this is not a database at all, just text")
        }
        assertFalse(isSqliteFile(text))
        assertFalse(validateBackupDatabase(text))

    }

    @Test
    fun sqlCipherRecovery_restoresPreEncBakWhenLiveDbMissing() {
        val dir = java.nio.file.Files.createTempDirectory("mavo_rec_").toFile()
        try {
            val liveDb = File(dir, "Mavo.db")
            val bakDb = File(dir, "Mavo.db.pre_enc_bak")
            val encTmp = File(dir, "Mavo.db.enc_tmp")
            bakDb.writeText("original-data")
            encTmp.writeText("partial-enc")

            com.mavo.app.data.SqlCipherSupport.recoverInterruptedEncryptionIfNeeded(
                context,
                dir,
                liveDb
            )

            assertTrue(liveDb.exists())
            assertEquals("original-data", liveDb.readText())
            assertFalse(bakDb.exists())
            assertFalse(encTmp.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun pagedQueriesAndStartupHelpers_returnExpectedSlices() = runBlocking {
        val db = createInMemoryDb()
        try {
            val repo = AppRepository(db)
            assertEquals(null, db.ledgerAccountDao().hasAnyLedgerAccount())
            repo.seedLedgersIfEmpty()
            assertEquals(1, db.ledgerAccountDao().hasAnyLedgerAccount())

            val p1 = party().copy(
                id = "p1",
                name = "Alpha",
                type = "CUSTOMER",
                openingBalance = 100.0,
                balanceType = "DR"
            )
            val p2 = party().copy(
                id = "p2",
                name = "Beta",
                type = "SUPPLIER",
                openingBalance = 50.0,
                balanceType = "CR"
            )
            val p3 = party().copy(
                id = "p3",
                name = "Gamma",
                type = "BOTH",
                openingBalance = 25.0,
                balanceType = "DR"
            )
            repo.insertParty(p1, fy)
            repo.insertParty(p2, fy)
            repo.insertParty(p3, fy)

            val cash = db.ledgerAccountDao().getLedgerAccountByName("Cash")!!
            repo.insertLedgerAccount(cash.copy(openingBalance = 500.0, balanceType = "DR"), fy)
            val openings = repo.observeCashBankOpeningBalances(fy).first()
            assertEquals(500.0, openings.first { it.accountHead == "Cash" }.amount, 0.001)
            assertEquals(0.0, openings.first { it.accountHead == "Bank" }.amount, 0.001)

            assertEquals(
                listOf("Alpha", "Beta"),
                repo.observePartiesPage(fy, "ALL", 2).first().map { it.name })
            assertEquals(
                listOf("Alpha", "Gamma"),
                repo.observePartiesPage(fy, "CUSTOMER", 10).first().map { it.name })
            assertEquals(3, repo.observePartySummaries(fy).first().size)

            repo.saveAndPostVoucher(
                creditSale().copy(
                    id = "v1",
                    voucherNo = "SAL/2026-27/0001",
                    date = saleDate
                ), emptyList(), "Alpha"
            )
            repo.saveAndPostVoucher(
                creditSale().copy(
                    id = "v2",
                    voucherNo = "SAL/2026-27/0002",
                    date = saleDate + 1000L,
                    status = "DRAFT"
                ), emptyList(), "Alpha"
            )
            repo.saveAndPostVoucher(
                creditSale().copy(
                    id = "v3",
                    voucherNo = "PUR/2026-27/0001",
                    type = "PURCHASE",
                    date = saleDate + 2000L
                ), emptyList(), "Beta"
            )

            assertEquals(
                listOf("v3", "v2"),
                repo.observeVouchersPage(fy, "", "", 2).first().map { it.id })
            assertEquals(
                listOf("v2"),
                repo.observeVouchersPage(fy, "DRAFT", "", 10).first().map { it.id })
            assertEquals(
                listOf("v3"),
                repo.observeVouchersPage(fy, "POSTED", "PURCHASE", 10).first().map { it.id })
        } finally {
            db.close()
        }
    }
}


