package com.mavo.app.data.storage

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.SqlCipherSupport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.io.IOException

object BackupDirection {
    const val EXPORT = "EXPORT"
    const val RESTORE = "RESTORE"
    const val CLOUD_UPLOAD = "CLOUD_UPLOAD"
    const val CLOUD_DOWNLOAD = "CLOUD_DOWNLOAD"
}

object BackupProvider {
    const val LOCAL_SAF = "LOCAL_SAF"
    const val GOOGLE_DRIVE = "GOOGLE_DRIVE"
    const val ONEDRIVE = "ONEDRIVE"
    const val ICLOUD = "ICLOUD"
}

@Entity(tableName = "backup_history")
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val direction: String,
    val provider: String,
    val bundleName: String,
    val remoteFileId: String? = null,
    val bundleSha256: String? = null,
    val sizeBytes: Long = 0L,
    val dbSchemaVersion: Int = 0,
    val status: String,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_index")
data class VaultIndexEntity(
    @PrimaryKey val blobId: String,
    val logicalPath: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val createdAt: Long,
    val lastVerifiedAt: Long,
    val legacyPlaintext: Boolean = false
)

@Entity(tableName = "ops_events")
data class OpsEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val level: String,
    val message: String,
    val metadataJson: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class SearchHit(
    val entityType: String,
    val entityId: String,
    val title: String,
    val subtitle: String,
    val fyCode: String
)

@Dao
interface BackupHistoryDao {
    @Insert
    suspend fun insert(entry: BackupHistoryEntity): Long

    @Query("SELECT * FROM backup_history ORDER BY timestamp DESC LIMIT :limit")
    suspend fun listRecent(limit: Int = 50): List<BackupHistoryEntity>

    @Query("DELETE FROM backup_history")
    suspend fun clearAll()
}

@Dao
interface VaultIndexDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: VaultIndexEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<VaultIndexEntity>)

    @Query("SELECT * FROM vault_index ORDER BY logicalPath")
    suspend fun listAll(): List<VaultIndexEntity>

    @Query("SELECT * FROM vault_index WHERE logicalPath = :logicalPath LIMIT 1")
    suspend fun findByLogicalPath(logicalPath: String): VaultIndexEntity?

    @Query("DELETE FROM vault_index WHERE blobId = :blobId")
    suspend fun deleteById(blobId: String)

    @Query("DELETE FROM vault_index")
    suspend fun clearAll()
}

@Dao
interface OpsEventDao {
    @Insert
    suspend fun insert(event: OpsEventEntity): Long

    @Query("SELECT * FROM ops_events ORDER BY createdAt DESC LIMIT :limit")
    suspend fun listRecent(limit: Int = 100): List<OpsEventEntity>

    @Query("SELECT COUNT(*) FROM ops_events")
    suspend fun count(): Int

    @Query("DELETE FROM ops_events WHERE id NOT IN (SELECT id FROM ops_events ORDER BY createdAt DESC, id DESC LIMIT :maxRows)")
    suspend fun trimToRingBuffer(maxRows: Int = OpsDatabase.MAX_OPS_EVENTS)
}

/**
 * Tertiary local store (`mavo_ops.db`) — disposable operational metadata,
 * backup/sync history, vault file index, ring-buffered events, and a rebuildable
 * SQLite FTS5 search index.
 *
 * Opened lazily on first use. Never blocks startup and never holds accounting source of truth.
 * If corrupted, it is deleted and rebuilt from `Mavo.db` + `vault/` without losing data.
 */
@Database(
    entities = [
        BackupHistoryEntity::class,
        VaultIndexEntity::class,
        OpsEventEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class OpsDatabase : RoomDatabase() {
    abstract fun backupHistoryDao(): BackupHistoryDao
    abstract fun vaultIndexDao(): VaultIndexDao
    abstract fun opsEventDao(): OpsEventDao

    suspend fun logEvent(
        category: String,
        level: String,
        message: String,
        metadataJson: String? = null
    ) {
        opsEventDao().insert(
            OpsEventEntity(
                category = category,
                level = level,
                message = message,
                metadataJson = metadataJson,
                createdAt = System.currentTimeMillis()
            )
        )
        opsEventDao().trimToRingBuffer(MAX_OPS_EVENTS)
    }

    /** Rebuilds `vault_index` by scanning `filesDir/vault/blobs/` and legacy `filesDir/Mavo/`. */
    suspend fun rebuildVaultIndex(context: Context) = withContext(Dispatchers.IO) {
        val entries = EncryptedFileVault.listEntries(context).map { ref ->
            VaultIndexEntity(
                blobId = ref.blobId,
                logicalPath = ref.logicalPath,
                originalName = ref.originalName,
                mimeType = ref.mimeType,
                sizeBytes = ref.sizeBytes,
                sha256 = ref.sha256,
                createdAt = System.currentTimeMillis(),
                lastVerifiedAt = System.currentTimeMillis(),
                legacyPlaintext = !EncryptedFileVault.isVaultToken(ref.token)
            )
        }
        vaultIndexDao().clearAll()
        if (entries.isNotEmpty()) {
            vaultIndexDao().upsertAll(entries)
        }
    }

    /**
     * Rebuilds the disposable FTS5 universal search index from read-only queries
     * against `Mavo.db`. Deleting `search_index_fts` never loses user data.
     */
    suspend fun rebuildSearchIndex(context: Context) = withContext(Dispatchers.IO) {
        val opsDb = openHelper.writableDatabase
        ensureFtsTable(opsDb)
        val appDb = AppDatabase.getDatabase(context).openHelper.readableDatabase
        opsDb.beginTransaction()
        try {
            opsDb.execSQL("DELETE FROM search_index_fts")

            // Parties
            appDb.query("SELECT id, name, phone, gstin, city FROM parties").use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0).orEmpty()
                    val name = c.getString(1).orEmpty()
                    val subtitle = listOf(c.getString(2), c.getString(3), c.getString(4))
                        .filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                    opsDb.execSQL(
                        "INSERT INTO search_index_fts (entityType, entityId, title, subtitle, fyCode) VALUES (?, ?, ?, ?, ?)",
                        arrayOf("PARTY", id, name, subtitle, "")
                    )
                }
            }

            // Products
            appDb.query("SELECT id, name, hsnCode, unit FROM products").use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0).orEmpty()
                    val name = c.getString(1).orEmpty()
                    val subtitle = listOf(c.getString(2), c.getString(3))
                        .filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                    opsDb.execSQL(
                        "INSERT INTO search_index_fts (entityType, entityId, title, subtitle, fyCode) VALUES (?, ?, ?, ?, ?)",
                        arrayOf("PRODUCT", id, name, subtitle, "")
                    )
                }
            }

            // Vouchers
            appDb.query("SELECT id, voucherNo, type, narration, financialYearCode FROM vouchers")
                .use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0).orEmpty()
                        val voucherNo = c.getString(1).orEmpty()
                        val type = c.getString(2).orEmpty()
                        val narration = c.getString(3).orEmpty()
                        val fy = c.getString(4).orEmpty()
                        val subtitle =
                            listOf(type, narration).filter { it.isNotBlank() }.joinToString(" • ")
                        opsDb.execSQL(
                            "INSERT INTO search_index_fts (entityType, entityId, title, subtitle, fyCode) VALUES (?, ?, ?, ?, ?)",
                            arrayOf("VOUCHER", id, voucherNo, subtitle, fy)
                        )
                    }
                }

            opsDb.setTransactionSuccessful()
        } finally {
            opsDb.endTransaction()
        }
    }

    /** Queries the FTS5 index; returns empty list if FTS5 is unavailable on a custom ROM. */
    suspend fun search(query: String, limit: Int = 40): List<SearchHit> =
        withContext(Dispatchers.IO) {
            val sanitized = query.trim()
                .replace(Regex("[^A-Za-z0-9\\s]"), " ")
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .joinToString(" ") { "$it*" }
            if (sanitized.isBlank()) return@withContext emptyList()
            runCatching {
                val db = openHelper.readableDatabase
                ensureFtsTable(db)
                val hits = mutableListOf<SearchHit>()
                db.query(
                    "SELECT entityType, entityId, title, subtitle, fyCode FROM search_index_fts WHERE search_index_fts MATCH ? LIMIT ?",
                    arrayOf<Any>(sanitized, limit)
                ).use { c ->
                    while (c.moveToNext()) {
                        hits += SearchHit(
                            entityType = c.getString(0).orEmpty(),
                            entityId = c.getString(1).orEmpty(),
                            title = c.getString(2).orEmpty(),
                            subtitle = c.getString(3).orEmpty(),
                            fyCode = c.getString(4).orEmpty()
                        )
                    }
                }
                hits
            }.getOrDefault(emptyList())
        }

    companion object {
        const val DB_NAME = "mavo_ops.db"
        const val MAX_OPS_EVENTS = 2_000

        @Volatile
        private var INSTANCE: OpsDatabase? = null

        fun getDatabase(context: Context): OpsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: openOrRebuild(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun ensureFtsTable(db: SupportSQLiteDatabase) {
            runCatching {
                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS search_index_fts USING fts5(
                        entityType UNINDEXED,
                        entityId UNINDEXED,
                        title,
                        subtitle,
                        fyCode UNINDEXED
                    )
                    """.trimIndent()
                )
            }
        }

        private fun openOrRebuild(context: Context): OpsDatabase {
            val dbFile = context.getDatabasePath(DB_NAME)
            if (dbFile.exists() && !SqlCipherSupport.verifyEncryptedDatabaseReadable(
                    context,
                    dbFile
                )
            ) {
                deleteDatabaseFiles(dbFile)
            }
            return try {
                buildDatabase(context, dbFile).also {
                    it.openHelper.writableDatabase
                        .query("PRAGMA integrity_check")
                        .use { c ->
                            check(
                                c.moveToFirst() && c.getString(0).equals("ok", ignoreCase = true)
                            ) {
                                "mavo_ops.db failed integrity check"
                            }
                        }
                }
            } catch (_: Exception) {
                deleteDatabaseFiles(dbFile)
                buildDatabase(context, dbFile)
            }
        }

        private fun buildDatabase(context: Context, dbFile: File): OpsDatabase {
            val factory = SqlCipherSupport.createOpenHelperFactory(context, dbFile)
            return Room.databaseBuilder(context, OpsDatabase::class.java, DB_NAME)
                .openHelperFactory(factory)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        ensureFtsTable(db)
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        ensureFtsTable(db)
                    }
                })
                .build()
        }

        fun deleteDatabaseFiles(dbFile: File) {
            val dir = dbFile.parentFile ?: return
            listOf(dbFile.name, "${dbFile.name}-wal", "${dbFile.name}-shm").forEach { name ->
                File(dir, name).delete()
            }
        }

        fun closeAndReset() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }

        /** Deletes and recreates `mavo_ops.db`, rebuilding `vault_index` and FTS5 cleanly. */
        suspend fun rebuildCleanly(context: Context): OpsDatabase = withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val db = synchronized(this@Companion) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
                deleteDatabaseFiles(app.getDatabasePath(DB_NAME))
                buildDatabase(app, app.getDatabasePath(DB_NAME)).also { INSTANCE = it }
            }
            runCatching { db.rebuildVaultIndex(app) }
            runCatching { db.rebuildSearchIndex(app) }
            db
        }
    }
}

/**
 * Creates immutable, SQLCipher-encrypted snapshot databases for closed & locked
 * financial years (`databases/archive_<fyCode>.db`).
 *
 * Never deletes rows from `Mavo.db` automatically.
 */
object FinancialYearArchiveManager {
    private const val ARCHIVE_PREFIX = "archive_"

    fun sanitizeFyCode(fyCode: String): String =
        fyCode.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")

    fun archiveFileFor(context: Context, fyCode: String): File {
        val dbDir = context.getDatabasePath("Mavo.db").parentFile
            ?: File(context.applicationInfo.dataDir, "databases")
        if (!dbDir.exists()) dbDir.mkdirs()
        return File(dbDir, "$ARCHIVE_PREFIX${sanitizeFyCode(fyCode)}.db")
    }

    fun listArchives(context: Context): List<File> {
        val dbDir = context.getDatabasePath("Mavo.db").parentFile ?: return emptyList()
        return dbDir.listFiles { f ->
            f.isFile && f.name.startsWith(ARCHIVE_PREFIX) && f.name.endsWith(".db")
        }?.sortedBy { it.name }.orEmpty()
    }

    /**
     * Exports a closed and locked FY snapshot into `databases/archive_<fyCode>.db`.
     * Refuses if the FY is not both closed (`isClosed == true`) and locked (`isLocked == true`).
     */
    suspend fun createArchiveIfClosedAndLocked(
        context: Context,
        fyCode: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val appDb = AppDatabase.getDatabase(context)
            val record = appDb.financialYearDao().getFinancialYearByCode(fyCode)
                ?: throw IllegalStateException("Financial year $fyCode not found.")
            require(record.isClosed && record.isLocked) {
                "Financial year $fyCode must be both closed and locked before archiving."
            }
            exportSnapshotToArchive(context, fyCode)
        }
    }

    internal fun exportSnapshotToArchive(context: Context, fyCode: String): File {
        val target = archiveFileFor(context, fyCode)
        val tmpPlain = File(context.cacheDir, "archive_plain_${sanitizeFyCode(fyCode)}.db")
        val tmpEnc = File(target.parentFile, "${target.name}.tmp")
        try {
            SqlCipherSupport.exportPortableSnapshot(
                context = context,
                dbFile = context.getDatabasePath("Mavo.db"),
                outputFile = tmpPlain
            )
            SqlCipherSupport.prepareRestoredDatabase(context, tmpPlain, tmpEnc)
            if (target.exists()) target.delete()
            if (!tmpEnc.renameTo(target)) {
                tmpEnc.copyTo(target, overwrite = true)
                tmpEnc.delete()
            }
            if (!SqlCipherSupport.verifyEncryptedDatabaseReadable(context, target)) {
                target.delete()
                throw IOException("Archive verification failed for $fyCode")
            }
            return target
        } finally {
            tmpPlain.delete()
            tmpEnc.delete()
        }
    }

    /** Opens an existing FY archive strictly read-only via SQLCipher. */
    fun openReadOnly(context: Context, fyCode: String): SQLiteDatabase {
        val file = archiveFileFor(context, fyCode)
        if (!file.exists()) throw IOException("Archive not found for $fyCode")
        SqlCipherSupport.ensureLoaded()
        val keyBytes = com.mavo.app.data.DatabaseKeyManager.getOpenKeyBytes(context, file)
        return try {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                keyBytes,
                null,
                SQLiteDatabase.OPEN_READONLY,
                null,
                null
            )
        } finally {
            keyBytes.fill(0)
        }
    }
}
