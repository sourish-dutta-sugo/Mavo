package com.mavo.app.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.ZoneId

fun ensureVoucherExtensionColumns(db: SupportSQLiteDatabase) {
    val voucherColumns = db.query("PRAGMA table_info(vouchers)").use { cursor ->
        buildSet {
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                add(cursor.getString(nameIndex))
            }
        }
    }

    fun ensureColumn(name: String, sql: String) {
        if (name !in voucherColumns) {
            db.execSQL(sql)
        }
    }

    ensureColumn("payment_mode", "ALTER TABLE vouchers ADD COLUMN payment_mode TEXT DEFAULT ''")
    ensureColumn("partial_amount_paid", "ALTER TABLE vouchers ADD COLUMN partial_amount_paid REAL DEFAULT 0")
    ensureColumn("partial_payment_submode", "ALTER TABLE vouchers ADD COLUMN partial_payment_submode TEXT DEFAULT ''")
    ensureColumn("credit_due_date", "ALTER TABLE vouchers ADD COLUMN credit_due_date TEXT DEFAULT ''")
    ensureColumn("reference_no", "ALTER TABLE vouchers ADD COLUMN reference_no TEXT DEFAULT ''")
    ensureColumn("other_references", "ALTER TABLE vouchers ADD COLUMN other_references TEXT DEFAULT ''")
    ensureColumn("remaining_credit_amount", "ALTER TABLE vouchers ADD COLUMN remaining_credit_amount REAL DEFAULT 0")
    ensureColumn("is_advance", "ALTER TABLE vouchers ADD COLUMN is_advance INTEGER DEFAULT 0")
    ensureColumn("advance_for", "ALTER TABLE vouchers ADD COLUMN advance_for TEXT DEFAULT ''")
    ensureColumn("transport_name", "ALTER TABLE vouchers ADD COLUMN transport_name TEXT DEFAULT ''")
    ensureColumn("transport_vehicle", "ALTER TABLE vouchers ADD COLUMN transport_vehicle TEXT DEFAULT ''")
    ensureColumn("transport_lr_no", "ALTER TABLE vouchers ADD COLUMN transport_lr_no TEXT DEFAULT ''")
    ensureColumn("transport_gstin", "ALTER TABLE vouchers ADD COLUMN transport_gstin TEXT DEFAULT ''")
    ensureColumn("transport_destination", "ALTER TABLE vouchers ADD COLUMN transport_destination TEXT DEFAULT ''")
}

fun ensureBusinessProfileExtensionColumns(db: SupportSQLiteDatabase) {
    val profileColumns = db.query("PRAGMA table_info(business_profile)").use { cursor ->
        buildSet {
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                add(cursor.getString(nameIndex))
            }
        }
    }

    fun ensureColumn(name: String, sql: String) {
        if (name !in profileColumns) {
            db.execSQL(sql)
        }
    }

    ensureColumn("bank_branch", "ALTER TABLE business_profile ADD COLUMN bank_branch TEXT NOT NULL DEFAULT ''")
    ensureColumn("upiId", "ALTER TABLE business_profile ADD COLUMN upiId TEXT NOT NULL DEFAULT ''")
    ensureColumn("upiPhone", "ALTER TABLE business_profile ADD COLUMN upiPhone TEXT NOT NULL DEFAULT ''")
    ensureColumn("logoPath", "ALTER TABLE business_profile ADD COLUMN logoPath TEXT")
    ensureColumn("signaturePath", "ALTER TABLE business_profile ADD COLUMN signaturePath TEXT")
    ensureColumn("invoiceTitleDefault", "ALTER TABLE business_profile ADD COLUMN invoiceTitleDefault TEXT NOT NULL DEFAULT 'TAX INVOICE'")
    ensureColumn("invoiceFooterText", "ALTER TABLE business_profile ADD COLUMN invoiceFooterText TEXT NOT NULL DEFAULT 'Thank you for your business!'")
    ensureColumn("showLogo", "ALTER TABLE business_profile ADD COLUMN showLogo INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showSignature", "ALTER TABLE business_profile ADD COLUMN showSignature INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showBankDetails", "ALTER TABLE business_profile ADD COLUMN showBankDetails INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showUpiQr", "ALTER TABLE business_profile ADD COLUMN showUpiQr INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showTransportDetails", "ALTER TABLE business_profile ADD COLUMN showTransportDetails INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showGstBreakup", "ALTER TABLE business_profile ADD COLUMN showGstBreakup INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showHsnColumn", "ALTER TABLE business_profile ADD COLUMN showHsnColumn INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showAmountInWords", "ALTER TABLE business_profile ADD COLUMN showAmountInWords INTEGER NOT NULL DEFAULT 1")
    ensureColumn("showTaxAmountInWords", "ALTER TABLE business_profile ADD COLUMN showTaxAmountInWords INTEGER NOT NULL DEFAULT 1")
    ensureColumn("fyLabel", "ALTER TABLE business_profile ADD COLUMN fyLabel TEXT NOT NULL DEFAULT '2025-26'")
    ensureColumn("termsAndConditions", "ALTER TABLE business_profile ADD COLUMN termsAndConditions TEXT NOT NULL DEFAULT '1. Delay in payment beyond the agreed credit period will attract interest @ 24% p.a.\n2. Goods once sold will not be taken back.\n3. Subject to local jurisdiction only.'")
    ensureColumn("terms_and_conditions", "ALTER TABLE business_profile ADD COLUMN terms_and_conditions TEXT DEFAULT ''")
    ensureColumn("smtp_email", "ALTER TABLE business_profile ADD COLUMN smtp_email TEXT NOT NULL DEFAULT ''")
    ensureColumn("smtp_password", "ALTER TABLE business_profile ADD COLUMN smtp_password TEXT NOT NULL DEFAULT ''")
    ensureColumn("smtp_host", "ALTER TABLE business_profile ADD COLUMN smtp_host TEXT NOT NULL DEFAULT 'smtp.gmail.com'")
    ensureColumn("smtp_port", "ALTER TABLE business_profile ADD COLUMN smtp_port TEXT NOT NULL DEFAULT '587'")
    ensureColumn("createdAt", "ALTER TABLE business_profile ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
    ensureColumn("alt_phone", "ALTER TABLE business_profile ADD COLUMN alt_phone TEXT NOT NULL DEFAULT ''")
    ensureColumn("business_type", "ALTER TABLE business_profile ADD COLUMN business_type TEXT NOT NULL DEFAULT ''")
    ensureColumn("selling_type", "ALTER TABLE business_profile ADD COLUMN selling_type TEXT NOT NULL DEFAULT ''")
}

fun ensurePartyExtensionColumns(db: SupportSQLiteDatabase) {
    val partyColumns = db.query("PRAGMA table_info(parties)").use { cursor ->
        buildSet {
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                add(cursor.getString(nameIndex))
            }
        }
    }

    fun ensureColumn(name: String, sql: String) {
        if (name !in partyColumns) {
            db.execSQL(sql)
        }
    }

    ensureColumn("credit_limit", "ALTER TABLE parties ADD COLUMN credit_limit REAL NOT NULL DEFAULT 0")
    ensureColumn("credit_days", "ALTER TABLE parties ADD COLUMN credit_days INTEGER NOT NULL DEFAULT 0")
    ensureColumn("notes", "ALTER TABLE parties ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
    ensureColumn("total_purchases_amount", "ALTER TABLE parties ADD COLUMN total_purchases_amount REAL NOT NULL DEFAULT 0")
    ensureColumn("total_transactions", "ALTER TABLE parties ADD COLUMN total_transactions INTEGER NOT NULL DEFAULT 0")
    ensureColumn("first_transaction_date", "ALTER TABLE parties ADD COLUMN first_transaction_date TEXT NOT NULL DEFAULT ''")
    ensureColumn("last_transaction_date", "ALTER TABLE parties ADD COLUMN last_transaction_date TEXT NOT NULL DEFAULT ''")
    ensureColumn("loyalty_points", "ALTER TABLE parties ADD COLUMN loyalty_points INTEGER NOT NULL DEFAULT 0")
    ensureColumn("birthday", "ALTER TABLE parties ADD COLUMN birthday TEXT NOT NULL DEFAULT ''")
    ensureColumn("anniversary", "ALTER TABLE parties ADD COLUMN anniversary TEXT NOT NULL DEFAULT ''")
}

fun ensureProductExtensionColumns(db: SupportSQLiteDatabase) {
    val productColumns = db.query("PRAGMA table_info(products)").use { cursor ->
        buildSet {
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                add(cursor.getString(nameIndex))
            }
        }
    }

    fun ensureColumn(name: String, sql: String) {
        if (name !in productColumns) {
            db.execSQL(sql)
        }
    }

    ensureColumn("current_stock", "ALTER TABLE products ADD COLUMN current_stock REAL NOT NULL DEFAULT 0")
    ensureColumn("enable_stock_alert", "ALTER TABLE products ADD COLUMN enable_stock_alert INTEGER NOT NULL DEFAULT 0")
    ensureColumn("low_stock_threshold", "ALTER TABLE products ADD COLUMN low_stock_threshold REAL NOT NULL DEFAULT 5")
    ensureColumn("stock_unit", "ALTER TABLE products ADD COLUMN stock_unit TEXT NOT NULL DEFAULT 'PCS'")
    ensureColumn("barcode_value", "ALTER TABLE products ADD COLUMN barcode_value TEXT NOT NULL DEFAULT ''")
    ensureColumn("secondary_unit", "ALTER TABLE products ADD COLUMN secondary_unit TEXT NOT NULL DEFAULT ''")
    ensureColumn("conversion_factor", "ALTER TABLE products ADD COLUMN conversion_factor REAL NOT NULL DEFAULT 1.0")
    db.execSQL("UPDATE products SET stock_unit = unit WHERE stock_unit IS NULL OR stock_unit = ''")
}

fun ensureBankCashSourceVoucherColumn(db: SupportSQLiteDatabase) {
    val cursor = db.query("PRAGMA table_info(bank_cash_transactions)")
    var hasColumn = false
    cursor.use {
        val nameIndex = it.getColumnIndex("name")
        while (it.moveToNext()) {
            if (it.getString(nameIndex) == "sourceVoucherId") {
                hasColumn = true
            }
        }
    }
    if (!hasColumn) {
        db.execSQL("ALTER TABLE bank_cash_transactions ADD COLUMN sourceVoucherId TEXT")
    }
}

fun ensureLedgerEntryPartyIdColumn(db: SupportSQLiteDatabase) {
    val cursor = db.query("PRAGMA table_info(ledger_entries)")
    var hasColumn = false
    cursor.use {
        val nameIndex = it.getColumnIndex("name")
        while (it.moveToNext()) {
            if (it.getString(nameIndex) == "partyId") {
                hasColumn = true
            }
        }
    }
    if (!hasColumn) {
        db.execSQL("ALTER TABLE ledger_entries ADD COLUMN partyId TEXT")
    }
}

fun ensureReminderScheduleTable(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS reminder_schedules (
            id TEXT PRIMARY KEY,
            party_id TEXT,
            party_name TEXT,
            reminder_type TEXT,
            scheduled_date TEXT,
            scheduled_time TEXT,
            interval_days INTEGER DEFAULT 0,
            is_active INTEGER DEFAULT 1,
            last_sent TEXT DEFAULT '',
            created_at INTEGER DEFAULT 0
        )
        """.trimIndent()
    )
}

fun ensureExpenseTable(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS expenses (
            id TEXT NOT NULL PRIMARY KEY,
            date INTEGER NOT NULL,
            category TEXT NOT NULL,
            description TEXT NOT NULL DEFAULT '',
            amount REAL NOT NULL,
            paymentMode TEXT NOT NULL DEFAULT 'CASH',
            referenceNo TEXT NOT NULL DEFAULT '',
            attachmentPath TEXT NOT NULL DEFAULT '',
            voucherNo TEXT NOT NULL DEFAULT '',
            fyLabel TEXT NOT NULL DEFAULT '',
            createdAt INTEGER NOT NULL DEFAULT 0
        )
        """.trimIndent()
    )
}

fun ensureIncomeTable(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS incomes (
            id TEXT NOT NULL PRIMARY KEY,
            date INTEGER NOT NULL,
            category TEXT NOT NULL,
            description TEXT NOT NULL DEFAULT '',
            amount REAL NOT NULL,
            paymentMode TEXT NOT NULL DEFAULT 'CASH',
            referenceNo TEXT NOT NULL DEFAULT '',
            attachmentPath TEXT NOT NULL DEFAULT '',
            voucherNo TEXT NOT NULL DEFAULT '',
            fyLabel TEXT NOT NULL DEFAULT '',
            createdAt INTEGER NOT NULL DEFAULT 0
        )
        """.trimIndent()
    )
}

fun ensureEmailAutomationTables(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS email_accounts (
            accountId TEXT NOT NULL PRIMARY KEY,
            gmailAddress TEXT NOT NULL,
            oauthStatus TEXT NOT NULL DEFAULT 'ACTIVE',
            tokenReference TEXT NOT NULL DEFAULT '',
            createdAt INTEGER NOT NULL DEFAULT 0
        )
        """.trimIndent()
    )
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS email_automation_rules (
            id TEXT NOT NULL PRIMARY KEY,
            customerId TEXT NOT NULL,
            customerName TEXT NOT NULL,
            customerEmail TEXT NOT NULL,
            schedule TEXT NOT NULL DEFAULT '09:00',
            frequency TEXT NOT NULL DEFAULT 'DAILY',
            template TEXT NOT NULL DEFAULT '',
            enabled INTEGER NOT NULL DEFAULT 1,
            subject TEXT NOT NULL DEFAULT '',
            sendMode TEXT NOT NULL DEFAULT 'IMMEDIATELY',
            sendHour INTEGER NOT NULL DEFAULT 9,
            sendMinute INTEGER NOT NULL DEFAULT 0,
            sendAmPm TEXT NOT NULL DEFAULT 'AM',
            dueAmount REAL NOT NULL DEFAULT 0,
            dueDateLabel TEXT NOT NULL DEFAULT '',
            invoiceReference TEXT NOT NULL DEFAULT '',
            transactionReference TEXT NOT NULL DEFAULT '',
            createdAt INTEGER NOT NULL DEFAULT 0
        )
        """.trimIndent()
    )
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS email_history (
            id TEXT NOT NULL PRIMARY KEY,
            recipient TEXT NOT NULL,
            subject TEXT NOT NULL,
            timestamp INTEGER NOT NULL,
            status TEXT NOT NULL,
            attachment TEXT,
            details TEXT NOT NULL DEFAULT '',
            createdAt INTEGER NOT NULL DEFAULT 0
        )
        """.trimIndent()
    )
}

fun ensureVoucherNoUniqueIndex(db: SupportSQLiteDatabase) {
    try {
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_vouchers_type_fy_no ON vouchers(type, financialYearCode, voucherNo)"
        )
    } catch (_: Exception) {
        // Pre-existing duplicate voucher numbers block index creation; the repository
        // duplicate check still prevents new ones. Never block database open for this.
    }
}

fun ensureFinancialYearColumnsAndIndexes(db: SupportSQLiteDatabase) {
    val currentFinancialYear = FinancialYearUtils.currentFinancialYearCode(ZoneId.systemDefault())

    fun tableExists(name: String): Boolean =
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name = ?", arrayOf(name)).use { it.moveToFirst() }

    fun tableColumns(tableName: String): Set<String> =
        db.query("PRAGMA table_info($tableName)").use { cursor ->
            buildSet {
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    add(cursor.getString(nameIndex))
                }
            }
        }

    fun ensureColumn(tableName: String, columnName: String, sql: String) {
        if (tableExists(tableName) && columnName !in tableColumns(tableName)) {
            db.execSQL(sql)
        }
    }

    ensureColumn(
        tableName = "vouchers",
        columnName = "financialYearCode",
        sql = "ALTER TABLE vouchers ADD COLUMN financialYearCode TEXT NOT NULL DEFAULT '$currentFinancialYear'"
    )
    ensureColumn(
        tableName = "voucher_items",
        columnName = "financialYearCode",
        sql = "ALTER TABLE voucher_items ADD COLUMN financialYearCode TEXT NOT NULL DEFAULT '$currentFinancialYear'"
    )
    ensureColumn(
        tableName = "ledger_entries",
        columnName = "financialYearCode",
        sql = "ALTER TABLE ledger_entries ADD COLUMN financialYearCode TEXT NOT NULL DEFAULT '$currentFinancialYear'"
    )
    ensureColumn(
        tableName = "bank_cash_transactions",
        columnName = "financialYearCode",
        sql = "ALTER TABLE bank_cash_transactions ADD COLUMN financialYearCode TEXT NOT NULL DEFAULT '$currentFinancialYear'"
    )
    ensureColumn(
        tableName = "receipt_allocations",
        columnName = "financialYearCode",
        sql = "ALTER TABLE receipt_allocations ADD COLUMN financialYearCode TEXT NOT NULL DEFAULT '$currentFinancialYear'"
    )
    ensureColumn(
        tableName = "bills_receivable",
        columnName = "financialYearCode",
        sql = "ALTER TABLE bills_receivable ADD COLUMN financialYearCode TEXT NOT NULL DEFAULT '$currentFinancialYear'"
    )

    if (!tableExists("financial_years")) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS financial_years (
                code TEXT NOT NULL PRIMARY KEY,
                startDate INTEGER NOT NULL,
                endDate INTEGER NOT NULL,
                isClosed INTEGER NOT NULL DEFAULT 0,
                isLocked INTEGER NOT NULL DEFAULT 0,
                sourceFinancialYearCode TEXT,
                createdAt INTEGER NOT NULL,
                closedAt INTEGER,
                lockedAt INTEGER
            )
            """.trimIndent()
        )
    }

    if (!tableExists("party_financial_year_balances")) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS party_financial_year_balances (
                partyId TEXT NOT NULL,
                financialYearCode TEXT NOT NULL,
                openingBalance REAL NOT NULL DEFAULT 0,
                balanceType TEXT NOT NULL DEFAULT 'DR',
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY(partyId, financialYearCode)
            )
            """.trimIndent()
        )
    }

    if (!tableExists("product_financial_year_balances")) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS product_financial_year_balances (
                productId TEXT NOT NULL,
                financialYearCode TEXT NOT NULL,
                openingStock REAL NOT NULL DEFAULT 0,
                openingStockValue REAL NOT NULL DEFAULT 0,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY(productId, financialYearCode)
            )
            """.trimIndent()
        )
    }

    if (!tableExists("ledger_account_financial_year_balances")) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ledger_account_financial_year_balances (
                accountId TEXT NOT NULL,
                financialYearCode TEXT NOT NULL,
                openingBalance REAL NOT NULL DEFAULT 0,
                balanceType TEXT NOT NULL DEFAULT 'DR',
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY(accountId, financialYearCode)
            )
            """.trimIndent()
        )
    }

    if (!tableExists("financial_year_audit_logs")) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS financial_year_audit_logs (
                id TEXT NOT NULL PRIMARY KEY,
                action TEXT NOT NULL,
                financialYearCode TEXT NOT NULL,
                targetFinancialYearCode TEXT,
                detailsJson TEXT NOT NULL DEFAULT '',
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    val financialYearSql =
        """
        CASE
            WHEN CAST(strftime('%m', COLUMN / 1000, 'unixepoch', 'localtime') AS INTEGER) >= 4 THEN
                printf(
                    '%04d-%02d',
                    CAST(strftime('%Y', COLUMN / 1000, 'unixepoch', 'localtime') AS INTEGER),
                    (CAST(strftime('%Y', COLUMN / 1000, 'unixepoch', 'localtime') AS INTEGER) + 1) % 100
                )
            ELSE
                printf(
                    '%04d-%02d',
                    CAST(strftime('%Y', COLUMN / 1000, 'unixepoch', 'localtime') AS INTEGER) - 1,
                    CAST(strftime('%Y', COLUMN / 1000, 'unixepoch', 'localtime') AS INTEGER) % 100
                )
        END
        """.trimIndent()

    // Legacy codes were written as "2026 to 2027"; canonical format is "2026-27".
    // Preserve flags/rows and never blindly delete non-PK rows like vouchers.
    fun normalizeFinancialYearCode(tableName: String, columnName: String) {
        if (!tableExists(tableName) || columnName !in tableColumns(tableName)) return
        val hasLegacy = db.query("SELECT 1 FROM $tableName WHERE $columnName LIKE '% to %' LIMIT 1")
            .use { it.moveToFirst() }
        if (!hasLegacy) return

        if (tableName == "financial_years") {
            db.execSQL(
                """
                UPDATE financial_years
                SET isClosed = MAX(
                        isClosed,
                        COALESCE((SELECT MAX(l.isClosed) FROM financial_years l WHERE l.code LIKE '% to %' AND (substr(l.code, 1, 4) || '-' || substr(l.code, 11, 2)) = financial_years.code), 0)
                    ),
                    isLocked = MAX(
                        isLocked,
                        COALESCE((SELECT MAX(l.isLocked) FROM financial_years l WHERE l.code LIKE '% to %' AND (substr(l.code, 1, 4) || '-' || substr(l.code, 11, 2)) = financial_years.code), 0)
                    ),
                    closedAt = COALESCE(
                        closedAt,
                        (SELECT MAX(l.closedAt) FROM financial_years l WHERE l.code LIKE '% to %' AND (substr(l.code, 1, 4) || '-' || substr(l.code, 11, 2)) = financial_years.code)
                    ),
                    lockedAt = COALESCE(
                        lockedAt,
                        (SELECT MAX(l.lockedAt) FROM financial_years l WHERE l.code LIKE '% to %' AND (substr(l.code, 1, 4) || '-' || substr(l.code, 11, 2)) = financial_years.code)
                    )
                WHERE code IN (SELECT substr(l.code, 1, 4) || '-' || substr(l.code, 11, 2) FROM financial_years l WHERE l.code LIKE '% to %')
                """.trimIndent()
            )
        }

        db.execSQL(
            "UPDATE OR IGNORE $tableName SET $columnName = substr($columnName, 1, 4) || '-' || substr($columnName, 11, 2) " +
                "WHERE $columnName LIKE '% to %'"
        )

        when (tableName) {
            "financial_years" -> {
                db.execSQL(
                    "DELETE FROM financial_years WHERE code LIKE '% to %' AND EXISTS (SELECT 1 FROM financial_years c WHERE c.code = substr(financial_years.code, 1, 4) || '-' || substr(financial_years.code, 11, 2))"
                )
            }

            "party_financial_year_balances" -> {
                db.execSQL(
                    "DELETE FROM party_financial_year_balances WHERE financialYearCode LIKE '% to %' AND EXISTS (SELECT 1 FROM party_financial_year_balances c WHERE c.partyId = party_financial_year_balances.partyId AND c.financialYearCode = substr(party_financial_year_balances.financialYearCode, 1, 4) || '-' || substr(party_financial_year_balances.financialYearCode, 11, 2))"
                )
            }

            "product_financial_year_balances" -> {
                db.execSQL(
                    "DELETE FROM product_financial_year_balances WHERE financialYearCode LIKE '% to %' AND EXISTS (SELECT 1 FROM product_financial_year_balances c WHERE c.productId = product_financial_year_balances.productId AND c.financialYearCode = substr(product_financial_year_balances.financialYearCode, 1, 4) || '-' || substr(product_financial_year_balances.financialYearCode, 11, 2))"
                )
            }

            "ledger_account_financial_year_balances" -> {
                db.execSQL(
                    "DELETE FROM ledger_account_financial_year_balances WHERE financialYearCode LIKE '% to %' AND EXISTS (SELECT 1 FROM ledger_account_financial_year_balances c WHERE c.accountId = ledger_account_financial_year_balances.accountId AND c.financialYearCode = substr(ledger_account_financial_year_balances.financialYearCode, 1, 4) || '-' || substr(ledger_account_financial_year_balances.financialYearCode, 11, 2))"
                )
            }
        }
    }

    normalizeFinancialYearCode("vouchers", "financialYearCode")
    normalizeFinancialYearCode("voucher_items", "financialYearCode")
    normalizeFinancialYearCode("ledger_entries", "financialYearCode")
    normalizeFinancialYearCode("bank_cash_transactions", "financialYearCode")
    normalizeFinancialYearCode("receipt_allocations", "financialYearCode")
    normalizeFinancialYearCode("bills_receivable", "financialYearCode")
    normalizeFinancialYearCode("financial_years", "code")
    normalizeFinancialYearCode("party_financial_year_balances", "financialYearCode")
    normalizeFinancialYearCode("product_financial_year_balances", "financialYearCode")
    normalizeFinancialYearCode("ledger_account_financial_year_balances", "financialYearCode")
    normalizeFinancialYearCode("expenses", "fyLabel")
    normalizeFinancialYearCode("incomes", "fyLabel")
    normalizeFinancialYearCode("business_profile", "fyLabel")

    // Blank legacy codes only; valid rows are never rewritten here.
    if (tableExists("vouchers")) {
        db.execSQL("UPDATE vouchers SET financialYearCode = ${financialYearSql.replace("COLUMN", "date")} WHERE date > 0 AND (financialYearCode IS NULL OR financialYearCode = '')")
    }
    if (tableExists("voucher_items")) {
        db.execSQL(
            """
            UPDATE voucher_items
            SET financialYearCode = COALESCE(
                (SELECT v.financialYearCode FROM vouchers v WHERE v.id = voucher_items.voucherId),
                financialYearCode,
                '$currentFinancialYear'
            )
            WHERE financialYearCode IS NULL OR financialYearCode = ''
            """.trimIndent()
        )
    }
    if (tableExists("ledger_entries")) {
        db.execSQL("UPDATE ledger_entries SET financialYearCode = ${financialYearSql.replace("COLUMN", "date")} WHERE date > 0 AND (financialYearCode IS NULL OR financialYearCode = '')")
    }
    if (tableExists("bank_cash_transactions")) {
        db.execSQL("UPDATE bank_cash_transactions SET financialYearCode = ${financialYearSql.replace("COLUMN", "date")} WHERE date > 0 AND (financialYearCode IS NULL OR financialYearCode = '')")
    }
    if (tableExists("receipt_allocations")) {
        db.execSQL(
            """
            UPDATE receipt_allocations
            SET financialYearCode = COALESCE(
                (SELECT v.financialYearCode FROM vouchers v WHERE v.id = receipt_allocations.receiptId),
                (SELECT v.financialYearCode FROM vouchers v WHERE v.id = receipt_allocations.invoiceId),
                financialYearCode,
                '$currentFinancialYear'
            )
            WHERE financialYearCode IS NULL OR financialYearCode = ''
            """.trimIndent()
        )
    }
    if (tableExists("bills_receivable")) {
        db.execSQL("UPDATE bills_receivable SET financialYearCode = ${financialYearSql.replace("COLUMN", "billDate")} WHERE billDate > 0 AND (financialYearCode IS NULL OR financialYearCode = '')")
    }

    if (tableExists("financial_years")) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO financial_years(code, startDate, endDate, isClosed, isLocked, sourceFinancialYearCode, createdAt, closedAt, lockedAt)
            SELECT fy.code,
                   fy.startDate,
                   fy.endDate,
                   0,
                   0,
                   NULL,
                   CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                   NULL,
                   NULL
            FROM (
                SELECT DISTINCT
                    financialYearCode AS code,
                    CASE
                        WHEN financialYearCode IS NULL OR financialYearCode = '' THEN 0
                        ELSE CAST(strftime('%s', substr(financialYearCode, 1, 4) || '-04-01 00:00:00') AS INTEGER) * 1000
                    END AS startDate,
                    CASE
                        WHEN financialYearCode IS NULL OR financialYearCode = '' THEN 0
                        ELSE CAST(strftime('%s', (CAST(substr(financialYearCode, 1, 4) AS INTEGER) + 1) || '-03-31 23:59:59') AS INTEGER) * 1000
                    END AS endDate
                FROM vouchers
                WHERE financialYearCode IS NOT NULL AND financialYearCode != ''
            ) fy
            """.trimIndent()
        )
    }

    val businessProfileColumns = if (tableExists("business_profile")) tableColumns("business_profile") else emptySet()
    val rawProfileFy = if ("fyLabel" in businessProfileColumns) {
        db.query("SELECT fyLabel FROM business_profile WHERE id = 1 LIMIT 1").use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0).orEmpty().trim() else ""
        }
    } else {
        ""
    }
    val defaultYearCode = rawProfileFy.takeIf {
        it.isNotBlank() && runCatching { FinancialYearUtils.startDateFor(it) }.isSuccess
    } ?: currentFinancialYear
    val defaultStart = FinancialYearUtils.startMillisFor(defaultYearCode)
    val defaultEnd = FinancialYearUtils.endMillisFor(defaultYearCode)
    val now = System.currentTimeMillis()
    db.execSQL(
        """
        INSERT OR IGNORE INTO financial_years(code, startDate, endDate, isClosed, isLocked, sourceFinancialYearCode, createdAt, closedAt, lockedAt)
        VALUES(?, ?, ?, 0, 0, NULL, ?, NULL, NULL)
        """.trimIndent(),
        arrayOf<Any?>(defaultYearCode, defaultStart, defaultEnd, now)
    )

    if (tableExists("party_financial_year_balances")) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO party_financial_year_balances(partyId, financialYearCode, openingBalance, balanceType, createdAt, updatedAt)
            SELECT id, ?, openingBalance, balanceType, createdAt, ?
            FROM parties
            """.trimIndent(),
            arrayOf<Any?>(defaultYearCode, now)
        )
    }

    if (tableExists("product_financial_year_balances")) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO product_financial_year_balances(productId, financialYearCode, openingStock, openingStockValue, createdAt, updatedAt)
            SELECT id, ?, openingStock, openingStock * purchaseRate, createdAt, ?
            FROM products
            """.trimIndent(),
            arrayOf<Any?>(defaultYearCode, now)
        )
    }

    if (tableExists("ledger_account_financial_year_balances")) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO ledger_account_financial_year_balances(accountId, financialYearCode, openingBalance, balanceType, createdAt, updatedAt)
            SELECT id, ?, openingBalance, balanceType, createdAt, ?
            FROM ledger_accounts
            """.trimIndent(),
            arrayOf<Any?>(defaultYearCode, now)
        )
    }

    db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_financialYearCode ON vouchers(financialYearCode)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_items_financialYearCode ON voucher_items(financialYearCode)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_financialYearCode ON ledger_entries(financialYearCode)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_bank_cash_transactions_financialYearCode ON bank_cash_transactions(financialYearCode)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_receipt_allocations_financialYearCode ON receipt_allocations(financialYearCode)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_bills_receivable_financialYearCode ON bills_receivable(financialYearCode)")
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE parties ADD COLUMN pin TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE products ADD COLUMN batch_enabled INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE products ADD COLUMN batch_number TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE products ADD COLUMN expiry_enabled INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE products ADD COLUMN expiry_date TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE products ADD COLUMN serial_enabled INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE vouchers ADD COLUMN attachment_path TEXT DEFAULT ''")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val businessProfileColumns = db.query("PRAGMA table_info(business_profile)").use { cursor ->
            buildSet {
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    add(cursor.getString(nameIndex))
                }
            }
        }
        if ("fyLabel" !in businessProfileColumns && "fy_label" !in businessProfileColumns) {
            db.execSQL("ALTER TABLE business_profile ADD COLUMN fyLabel TEXT NOT NULL DEFAULT '2025-26'")
        }

        val voucherColumns = db.query("PRAGMA table_info(vouchers)").use { cursor ->
            buildSet {
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    add(cursor.getString(nameIndex))
                }
            }
        }
        if ("additionalChargesJson" !in voucherColumns && "additional_charges_json" !in voucherColumns) {
            db.execSQL("ALTER TABLE vouchers ADD COLUMN additionalChargesJson TEXT NOT NULL DEFAULT '[]'")
        }
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensureFinancialYearColumnsAndIndexes(db)
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureProductExtensionColumns(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureProductExtensionColumns(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
        ensureExpenseTable(db)
        ensureIncomeTable(db)
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureProductExtensionColumns(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
        ensureExpenseTable(db)
        ensureIncomeTable(db)
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureProductExtensionColumns(db)
        ensureBankCashSourceVoucherColumn(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
        ensureExpenseTable(db)
        ensureIncomeTable(db)
        ensureEmailAutomationTables(db)
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureProductExtensionColumns(db)
        ensureBankCashSourceVoucherColumn(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
        ensureExpenseTable(db)
        ensureIncomeTable(db)
        ensureEmailAutomationTables(db)
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS journal_draft_lines (
                voucherId TEXT NOT NULL,
                position INTEGER NOT NULL,
                accountHead TEXT NOT NULL,
                debit REAL NOT NULL,
                credit REAL NOT NULL,
                PRIMARY KEY(voucherId, position)
            )
            """.trimIndent()
        )
    }
}

// Databases created while the schema version was pinned at 1 (the defensive
// ensure* helpers in onOpen evolved the schema without a version bump) jump
// straight to 16 through the same idempotent helpers.
val MIGRATION_1_16 = object : Migration(1, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureVoucherExtensionColumns(db)
        ensureBusinessProfileExtensionColumns(db)
        ensurePartyExtensionColumns(db)
        ensureProductExtensionColumns(db)
        ensureBankCashSourceVoucherColumn(db)
        ensureLedgerEntryPartyIdColumn(db)
        ensureFinancialYearColumnsAndIndexes(db)
        ensureReminderScheduleTable(db)
        ensureExpenseTable(db)
        ensureIncomeTable(db)
        ensureEmailAutomationTables(db)
        MIGRATION_15_16.migrate(db)
    }
}

val MIGRATION_2_16 = object : Migration(2, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_1_16.migrate(db)
    }
}

val MIGRATION_3_16 = object : Migration(3, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_1_16.migrate(db)
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        ensureFinancialYearColumnsAndIndexes(db)
        ensureVoucherExtensionColumns(db)

        // Recreate vouchers so its columns match the entity exactly (Room validates
        // column maps + index sets after migration). The raw extension columns are
        // now declared fields; copy them across with defaults for any NULLs left by
        // the old ALTER-TABLE era. Duplicate (type, FY, voucherNo) rows are renamed
        // first so the unique index can be created.
        val duplicateKeys = mutableListOf<Triple<String, String, String>>()
        db.query(
            """
            SELECT type, financialYearCode, voucherNo FROM vouchers
            GROUP BY type, financialYearCode, voucherNo HAVING COUNT(*) > 1
            """.trimIndent()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                duplicateKeys += Triple(
                    cursor.getString(0) ?: "",
                    cursor.getString(1) ?: "",
                    cursor.getString(2) ?: ""
                )
            }
        }
        duplicateKeys.forEach { (type, fy, voucherNo) ->
            val ids = mutableListOf<String>()
            db.query(
                "SELECT id FROM vouchers WHERE type = ? AND financialYearCode = ? AND voucherNo = ? ORDER BY createdAt ASC, id ASC",
                arrayOf(type, fy, voucherNo)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    cursor.getString(0)?.let { ids += it }
                }
            }
            ids.drop(1).forEach { dupId ->
                db.execSQL(
                    "UPDATE vouchers SET voucherNo = ? WHERE id = ?",
                    arrayOf<Any?>("$voucherNo-DUP-${dupId.take(8)}", dupId)
                )
            }
        }
        db.execSQL(
            """
            CREATE TABLE vouchers_new (
                id TEXT NOT NULL PRIMARY KEY,
                voucherNo TEXT NOT NULL,
                type TEXT NOT NULL,
                date INTEGER NOT NULL,
                partyId TEXT,
                narration TEXT NOT NULL,
                taxableAmount REAL NOT NULL,
                cgst REAL NOT NULL,
                sgst REAL NOT NULL,
                igst REAL NOT NULL,
                roundOff REAL NOT NULL,
                netAmount REAL NOT NULL,
                paymentMode TEXT NOT NULL,
                chequeNo TEXT,
                chequeDate INTEGER,
                bankName TEXT,
                isIgst INTEGER NOT NULL,
                documentType TEXT NOT NULL,
                additionalChargesJson TEXT NOT NULL,
                transport_name TEXT NOT NULL,
                transport_lr_no TEXT NOT NULL,
                lrDate INTEGER NOT NULL,
                transport_vehicle TEXT NOT NULL,
                transport_gstin TEXT NOT NULL,
                dispatchDocNo TEXT NOT NULL,
                dispatchDocDate INTEGER NOT NULL,
                transport_destination TEXT NOT NULL,
                termsOfDelivery TEXT NOT NULL,
                buyerOrderNo TEXT NOT NULL,
                buyerOrderDate INTEGER NOT NULL,
                referenceNo TEXT NOT NULL,
                status TEXT NOT NULL,
                receiptImagePath TEXT,
                attachmentPath TEXT,
                bankIfsc TEXT,
                bankAccountHolder TEXT,
                bankNameDetail TEXT,
                memoNumber TEXT,
                branchName TEXT,
                outstandingAmount REAL NOT NULL,
                financialYearCode TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                payment_mode TEXT NOT NULL,
                partial_amount_paid REAL NOT NULL,
                partial_payment_submode TEXT NOT NULL,
                credit_due_date TEXT NOT NULL,
                reference_no TEXT NOT NULL,
                other_references TEXT NOT NULL,
                remaining_credit_amount REAL NOT NULL,
                is_advance INTEGER NOT NULL,
                advance_for TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO vouchers_new (
                id, voucherNo, type, date, partyId, narration, taxableAmount, cgst, sgst, igst,
                roundOff, netAmount, paymentMode, chequeNo, chequeDate, bankName, isIgst,
                documentType, additionalChargesJson, transport_name, transport_lr_no, lrDate,
                transport_vehicle, transport_gstin, dispatchDocNo, dispatchDocDate,
                transport_destination, termsOfDelivery, buyerOrderNo, buyerOrderDate, referenceNo,
                status, receiptImagePath, attachmentPath, bankIfsc, bankAccountHolder, bankNameDetail,
                memoNumber, branchName, outstandingAmount, financialYearCode, createdAt,
                payment_mode, partial_amount_paid, partial_payment_submode, credit_due_date,
                reference_no, other_references, remaining_credit_amount, is_advance, advance_for
            )
            SELECT
                id, COALESCE(voucherNo, ''), COALESCE(type, ''), COALESCE(date, 0), partyId,
                COALESCE(narration, ''), COALESCE(taxableAmount, 0), COALESCE(cgst, 0),
                COALESCE(sgst, 0), COALESCE(igst, 0), COALESCE(roundOff, 0), COALESCE(netAmount, 0),
                COALESCE(paymentMode, ''), chequeNo, chequeDate, bankName, COALESCE(isIgst, 0),
                COALESCE(documentType, ''), COALESCE(additionalChargesJson, '[]'),
                COALESCE(transport_name, ''), COALESCE(transport_lr_no, ''), COALESCE(lrDate, 0),
                COALESCE(transport_vehicle, ''), COALESCE(transport_gstin, ''),
                COALESCE(dispatchDocNo, ''), COALESCE(dispatchDocDate, 0),
                COALESCE(transport_destination, ''), COALESCE(termsOfDelivery, ''),
                COALESCE(buyerOrderNo, ''), COALESCE(buyerOrderDate, 0), COALESCE(referenceNo, ''),
                COALESCE(status, ''), receiptImagePath, attachmentPath, bankIfsc, bankAccountHolder,
                bankNameDetail, memoNumber, branchName, COALESCE(outstandingAmount, 0),
                COALESCE(financialYearCode, ''), COALESCE(createdAt, 0),
                COALESCE(payment_mode, ''), COALESCE(partial_amount_paid, 0),
                COALESCE(partial_payment_submode, ''), COALESCE(credit_due_date, ''),
                COALESCE(reference_no, ''), COALESCE(other_references, ''),
                COALESCE(remaining_credit_amount, 0), COALESCE(is_advance, 0),
                COALESCE(advance_for, '')
            FROM vouchers
            """.trimIndent()
        )
        db.execSQL("DROP TABLE vouchers")
        db.execSQL("ALTER TABLE vouchers_new RENAME TO vouchers")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_financialYearCode ON vouchers(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_partyId ON vouchers(partyId)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_vouchers_type_fy_no ON vouchers(type, financialYearCode, voucherNo)")

        // Recreate business_profile without the dead smtp_password credential column.
        val hasSmtpPassword = db.query("PRAGMA table_info(business_profile)").use { cursor ->
            val idx = cursor.getColumnIndex("name")
            var found = false
            while (cursor.moveToNext()) {
                if (cursor.getString(idx) == "smtp_password") found = true
            }
            found
        }
        if (hasSmtpPassword) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS business_profile_new (
                    id INTEGER NOT NULL PRIMARY KEY,
                    businessName TEXT NOT NULL,
                    ownerName TEXT NOT NULL,
                    address TEXT NOT NULL,
                    city TEXT NOT NULL,
                    state TEXT NOT NULL,
                    pin TEXT NOT NULL,
                    phone TEXT NOT NULL,
                    alt_phone TEXT NOT NULL,
                    email TEXT NOT NULL,
                    gstin TEXT NOT NULL,
                    pan TEXT NOT NULL,
                    stateCode TEXT NOT NULL,
                    business_type TEXT NOT NULL,
                    selling_type TEXT NOT NULL,
                    bankName TEXT NOT NULL,
                    accountNo TEXT NOT NULL,
                    ifsc TEXT NOT NULL,
                    bank_branch TEXT NOT NULL,
                    upiId TEXT NOT NULL,
                    upiPhone TEXT NOT NULL,
                    logoPath TEXT,
                    signaturePath TEXT,
                    invoiceTitleDefault TEXT NOT NULL,
                    invoiceFooterText TEXT NOT NULL,
                    showLogo INTEGER NOT NULL,
                    showSignature INTEGER NOT NULL,
                    showBankDetails INTEGER NOT NULL,
                    showUpiQr INTEGER NOT NULL,
                    showTransportDetails INTEGER NOT NULL,
                    showGstBreakup INTEGER NOT NULL,
                    showHsnColumn INTEGER NOT NULL,
                    showAmountInWords INTEGER NOT NULL,
                    showTaxAmountInWords INTEGER NOT NULL,
                    fyLabel TEXT NOT NULL,
                    termsAndConditions TEXT NOT NULL,
                    smtp_email TEXT NOT NULL,
                    smtp_host TEXT NOT NULL,
                    smtp_port TEXT NOT NULL,
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO business_profile_new (
                    id, businessName, ownerName, address, city, state, pin, phone, alt_phone,
                    email, gstin, pan, stateCode, business_type, selling_type, bankName, accountNo,
                    ifsc, bank_branch, upiId, upiPhone, logoPath, signaturePath, invoiceTitleDefault,
                    invoiceFooterText, showLogo, showSignature, showBankDetails, showUpiQr,
                    showTransportDetails, showGstBreakup, showHsnColumn, showAmountInWords,
                    showTaxAmountInWords, fyLabel, termsAndConditions, smtp_email, smtp_host,
                    smtp_port, createdAt
                )
                SELECT
                    id, businessName, ownerName, address, city, state, pin, phone, alt_phone,
                    email, gstin, pan, stateCode, business_type, selling_type, bankName, accountNo,
                    ifsc, bank_branch, upiId, upiPhone, logoPath, signaturePath, invoiceTitleDefault,
                    invoiceFooterText, showLogo, showSignature, showBankDetails, showUpiQr,
                    showTransportDetails, showGstBreakup, showHsnColumn, showAmountInWords,
                    showTaxAmountInWords, fyLabel, termsAndConditions, smtp_email, smtp_host,
                    smtp_port, createdAt
                FROM business_profile
                """.trimIndent()
            )
            db.execSQL("DROP TABLE business_profile")
            db.execSQL("ALTER TABLE business_profile_new RENAME TO business_profile")
        }

        // Create Room-declared hot FK and FY indices.
        db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_financialYearCode ON vouchers(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_partyId ON vouchers(partyId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_items_voucherId ON voucher_items(voucherId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_items_productId ON voucher_items(productId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_items_financialYearCode ON voucher_items(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_voucherId ON ledger_entries(voucherId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_partyId ON ledger_entries(partyId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_financialYearCode ON ledger_entries(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bank_cash_transactions_sourceVoucherId ON bank_cash_transactions(sourceVoucherId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bank_cash_transactions_financialYearCode ON bank_cash_transactions(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_receipt_allocations_receiptId ON receipt_allocations(receiptId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_receipt_allocations_invoiceId ON receipt_allocations(invoiceId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_receipt_allocations_financialYearCode ON receipt_allocations(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bills_receivable_voucherId ON bills_receivable(voucherId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bills_receivable_partyId ON bills_receivable(partyId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bills_receivable_financialYearCode ON bills_receivable(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_party_financial_year_balances_financialYearCode ON party_financial_year_balances(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_product_financial_year_balances_financialYearCode ON product_financial_year_balances(financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_account_financial_year_balances_financialYearCode ON ledger_account_financial_year_balances(financialYearCode)")
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_financialYearCode_date ON vouchers(financialYearCode, date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_vouchers_type_financialYearCode_date ON vouchers(type, financialYearCode, date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_financialYearCode_date ON ledger_entries(financialYearCode, date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_accountHead_financialYearCode ON ledger_entries(accountHead, financialYearCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bank_cash_transactions_financialYearCode_mode_date ON bank_cash_transactions(financialYearCode, mode, date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_accounts_partyId ON ledger_accounts(partyId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_accounts_name ON ledger_accounts(name)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_fyLabel_date ON expenses(fyLabel, date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_incomes_fyLabel_date ON incomes(fyLabel, date)")
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS godowns (id TEXT NOT NULL, name TEXT NOT NULL, address TEXT NOT NULL DEFAULT '', is_default INTEGER NOT NULL DEFAULT 0, createdAt INTEGER NOT NULL, PRIMARY KEY(id))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_godowns_name ON godowns(name)")
        db.execSQL("INSERT OR IGNORE INTO godowns(id, name, address, is_default, createdAt) VALUES('default-godown', 'Main Godown', '', 1, 0)")
        fun addColumn(table: String, column: String, ddl: String) {
            val found = db.query("PRAGMA table_info($table)").use { c ->
                val idx = c.getColumnIndex("name")
                var f = false
                while (c.moveToNext()) if (c.getString(idx) == column) f = true
                f
            }
            if (!found) db.execSQL("ALTER TABLE $table ADD COLUMN $column $ddl")
        }
        addColumn("business_profile", "composition_scheme", "INTEGER NOT NULL DEFAULT 0")
        addColumn("business_profile", "previous_fy_aggregate_turnover", "REAL NOT NULL DEFAULT 0")
        addColumn("products", "godown_id", "TEXT NOT NULL DEFAULT ''")
        addColumn("vouchers", "eway_bill_no", "TEXT NOT NULL DEFAULT ''")
        addColumn("vouchers", "source_voucher_id", "TEXT NOT NULL DEFAULT ''")
        addColumn("voucher_items", "godown_id", "TEXT NOT NULL DEFAULT ''")
        addColumn("voucher_items", "source_item_id", "TEXT NOT NULL DEFAULT ''")
        addColumn("voucher_items", "batch_number", "TEXT NOT NULL DEFAULT ''")
        addColumn("voucher_items", "expiry_date", "TEXT NOT NULL DEFAULT ''")
        addColumn("voucher_items", "serial_number", "TEXT NOT NULL DEFAULT ''")
    }
}

/** Fast onOpen guard: runs only missing raw extension columns or empty FY seed. */
fun ensureExtensionColumnsIfMissing(db: SupportSQLiteDatabase) {
    // Check sqlite_master with a read query instead of executing DDL on every launch.
    val hasUniqueIndex = db.query(
        "SELECT 1 FROM sqlite_master WHERE type='index' AND name='index_vouchers_type_fy_no' LIMIT 1"
    ).use { it.moveToFirst() }
    if (!hasUniqueIndex) {
        ensureVoucherNoUniqueIndex(db)
    }
    if (db.version < 17) {
        val hasPaymentMode = db.query("PRAGMA table_info(vouchers)").use { cursor ->
            val idx = cursor.getColumnIndex("name")
            var found = false
            while (cursor.moveToNext()) {
                if (cursor.getString(idx) == "payment_mode") found = true
            }
            found
        }
        if (!hasPaymentMode) {
            ensureVoucherExtensionColumns(db)
        }
    }
    val hasReminderTable = db.query(
        "SELECT 1 FROM sqlite_master WHERE type='table' AND name='reminder_schedules' LIMIT 1"
    ).use { it.moveToFirst() }
    if (!hasReminderTable) {
        ensureReminderScheduleTable(db)
    }
    val hasFinancialYears = db.query("SELECT 1 FROM financial_years LIMIT 1")
        .use { it.moveToFirst() }
    if (!hasFinancialYears) {
        ensureFinancialYearColumnsAndIndexes(db)
    }
}
