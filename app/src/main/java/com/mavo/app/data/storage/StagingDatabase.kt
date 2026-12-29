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
import com.mavo.app.data.SqlCipherSupport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ImportBatchStatus {
    const val PARSED = "PARSED"
    const val VALIDATED = "VALIDATED"
    const val FAILED = "FAILED"
    const val COMMITTED = "COMMITTED"
}

object ImportRowStatus {
    const val PENDING = "PENDING"
    const val VALID = "VALID"
    const val ERROR = "ERROR"
    const val COMMITTED = "COMMITTED"
}

@Entity(tableName = "import_batches")
data class ImportBatchEntity(
    @PrimaryKey val batchId: String,
    val sourceFileName: String,
    val sourceSha256: String,
    val format: String,
    val financialYearCode: String,
    val status: String,
    val totalRows: Int,
    val validRows: Int,
    val errorRows: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "import_rows")
data class ImportRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: String,
    val sheetName: String,
    val rowIndex: Int,
    val rawJson: String,
    val validationError: String? = null,
    val status: String = ImportRowStatus.PENDING
)

@Entity(tableName = "export_jobs")
data class ExportJobEntity(
    @PrimaryKey val jobId: String,
    val targetType: String,
    val displayName: String,
    val status: String,
    val sha256: String? = null,
    val createdAt: Long,
    val completedAt: Long? = null,
    val errorMessage: String? = null
)

@Entity(tableName = "ocr_drafts")
data class OcrDraftEntity(
    @PrimaryKey val id: String,
    val vaultRef: String,
    val extractedJson: String,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "restore_checks")
data class RestoreCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bundleName: String,
    val bundleSha256: String,
    val schemaVersion: Int,
    val integrityOk: Boolean,
    val checkedAt: Long
)

@Dao
interface ImportBatchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(batch: ImportBatchEntity)

    @Query("SELECT * FROM import_batches WHERE batchId = :batchId LIMIT 1")
    suspend fun getById(batchId: String): ImportBatchEntity?

    @Query("SELECT * FROM import_batches ORDER BY createdAt DESC")
    suspend fun listAll(): List<ImportBatchEntity>

    @Query("UPDATE import_batches SET status = :status, validRows = :validRows, errorRows = :errorRows, updatedAt = :updatedAt WHERE batchId = :batchId")
    suspend fun updateStatus(
        batchId: String,
        status: String,
        validRows: Int,
        errorRows: Int,
        updatedAt: Long
    )

    @Query("DELETE FROM import_batches WHERE batchId = :batchId")
    suspend fun deleteById(batchId: String)
}

@Dao
interface ImportRowDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<ImportRowEntity>)

    @Query("SELECT * FROM import_rows WHERE batchId = :batchId ORDER BY sheetName, rowIndex")
    suspend fun getRowsForBatch(batchId: String): List<ImportRowEntity>

    @Query("SELECT * FROM import_rows WHERE batchId = :batchId AND status = :status ORDER BY sheetName, rowIndex")
    suspend fun getRowsByStatus(batchId: String, status: String): List<ImportRowEntity>

    @Query("UPDATE import_rows SET status = :status, validationError = :validationError WHERE id = :id")
    suspend fun updateRowStatus(id: Long, status: String, validationError: String?)

    @Query("DELETE FROM import_rows WHERE batchId = :batchId")
    suspend fun deleteForBatch(batchId: String)
}

@Dao
interface ExportJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: ExportJobEntity)

    @Query("SELECT * FROM export_jobs ORDER BY createdAt DESC LIMIT :limit")
    suspend fun listRecent(limit: Int = 50): List<ExportJobEntity>

    @Query("DELETE FROM export_jobs WHERE jobId = :jobId")
    suspend fun deleteById(jobId: String)
}

@Dao
interface OcrDraftDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(draft: OcrDraftEntity)

    @Query("SELECT * FROM ocr_drafts ORDER BY createdAt DESC")
    suspend fun listAll(): List<OcrDraftEntity>

    @Query("DELETE FROM ocr_drafts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface RestoreCheckDao {
    @Insert
    suspend fun insert(check: RestoreCheckEntity): Long

    @Query("SELECT * FROM restore_checks ORDER BY checkedAt DESC LIMIT :limit")
    suspend fun listRecent(limit: Int = 20): List<RestoreCheckEntity>
}

/**
 * Secondary local store (`mavo_staging.db`) — crash-safe waiting room for
 * imports, export queues, OCR drafts, and restore checks.
 *
 * Opened lazily on first use. Never blocks startup and never modifies `Mavo.db`.
 * If `mavo_staging.db` ever fails integrity check, it is recreated cleanly.
 */
@Database(
    entities = [
        ImportBatchEntity::class,
        ImportRowEntity::class,
        ExportJobEntity::class,
        OcrDraftEntity::class,
        RestoreCheckEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class StagingDatabase : RoomDatabase() {
    abstract fun importBatchDao(): ImportBatchDao
    abstract fun importRowDao(): ImportRowDao
    abstract fun exportJobDao(): ExportJobDao
    abstract fun ocrDraftDao(): OcrDraftDao
    abstract fun restoreCheckDao(): RestoreCheckDao

    companion object {
        const val DB_NAME = "mavo_staging.db"

        @Volatile
        private var INSTANCE: StagingDatabase? = null

        fun getDatabase(context: Context): StagingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: openOrRecreate(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun openOrRecreate(context: Context): StagingDatabase {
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
                                "mavo_staging.db failed integrity check"
                            }
                        }
                }
            } catch (_: Exception) {
                deleteDatabaseFiles(dbFile)
                buildDatabase(context, dbFile)
            }
        }

        private fun buildDatabase(context: Context, dbFile: File): StagingDatabase {
            val factory = SqlCipherSupport.createOpenHelperFactory(context, dbFile)
            return Room.databaseBuilder(context, StagingDatabase::class.java, DB_NAME)
                .openHelperFactory(factory)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
        }

        fun deleteDatabaseFiles(dbFile: File) {
            val dir = dbFile.parentFile ?: return
            listOf(dbFile.name, "${dbFile.name}-wal", "${dbFile.name}-shm").forEach { name ->
                File(dir, name).delete()
            }
        }

        /** Checkpoints WAL and reclaims free pages when staging is idle. */
        suspend fun checkpointAndVacuum(context: Context) = withContext(Dispatchers.IO) {
            runCatching {
                val db = getDatabase(context).openHelper.writableDatabase
                db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                db.execSQL("VACUUM")
            }
        }

        fun closeAndReset() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }

        /** Force-recreates `mavo_staging.db` cleanly without touching `Mavo.db`. */
        fun recreateCleanly(context: Context): StagingDatabase = synchronized(this) {
            runCatching { INSTANCE?.close() }
            INSTANCE = null
            val app = context.applicationContext
            deleteDatabaseFiles(app.getDatabasePath(DB_NAME))
            buildDatabase(app, app.getDatabasePath(DB_NAME)).also { INSTANCE = it }
        }
    }
}
