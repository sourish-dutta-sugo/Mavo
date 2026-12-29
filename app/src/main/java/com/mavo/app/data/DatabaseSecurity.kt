package com.mavo.app.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.room.Room
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Hardware-backed key management for Mavo's SQLCipher database.
 *
 * Generates a random 256-bit database passphrase once per install and wraps it
 * with an Android Keystore AES-256-GCM master key (StrongBox when available,
 * hardware TEE fallback). Only the wrapped blob and IV are persisted in
 * `mavo_security_prefs`, which is excluded from Android backups and transfers.
 */
object DatabaseKeyManager {
    private const val PREFS_NAME = "mavo_security_prefs"
    private const val KEY_WRAPPED_PASSPHRASE = "db_passphrase_wrapped"
    private const val KEY_WRAP_IV = "db_passphrase_iv"
    private const val KEY_WRAPPED_RAW_KEY = "db_raw_key_wrapped"
    private const val KEY_RAW_KEY_IV = "db_raw_key_iv"
    private const val KEY_RAW_KEY_SALT = "db_raw_key_salt"
    private const val KEY_RAW_KEY_WRAPPED_PREFIX = "db_raw_key_wrapped_"
    private const val KEY_RAW_KEY_IV_PREFIX = "db_raw_key_iv_"
    private const val KEY_RAW_KEY_SALT_PREFIX = "db_raw_key_salt_"
    private const val PRIMARY_DB_NAME = "Mavo.db"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "mavo_db_master_key_v1"
    private const val KEY_BYTES = 32
    private const val SALT_BYTES = 16
    private const val SQLCIPHER_KDF_ITERATIONS = 256_000
    private const val GCM_TAG_BITS = 128

    private val lock = Any()

    /** Returns the UTF-8 passphrase bytes for SQLCipher (caller should wipe when done). */
    fun getOrCreatePassphraseBytes(context: Context): ByteArray =
        getOrCreatePassphraseString(context).toByteArray(Charsets.UTF_8)

    internal fun rawKeyPrefKeys(dbFileName: String): Triple<String, String, String> {
        val safeName = dbFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return Triple(
            "$KEY_RAW_KEY_SALT_PREFIX$safeName",
            "$KEY_RAW_KEY_WRAPPED_PREFIX$safeName",
            "$KEY_RAW_KEY_IV_PREFIX$safeName"
        )
    }

    internal fun wrapWithMasterKey(context: Context, plainBytes: ByteArray): Pair<String, String> =
        synchronized(lock) {
            val masterKey = getOrCreateMasterKey(context.applicationContext)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, masterKey)
            val encrypted = cipher.doFinal(plainBytes)
            Base64.encodeToString(encrypted, Base64.NO_WRAP) to
                    Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        }

    internal fun unwrapWithMasterKey(
        context: Context,
        wrappedB64: String,
        ivB64: String
    ): ByteArray = synchronized(lock) {
        val masterKey = getOrCreateMasterKey(context.applicationContext)
        decryptWithMasterKey(masterKey, wrappedB64, ivB64)
    }

    /**
     * Returns SQLCipher's exact derived 256-bit raw key (`x'<64-hex>'`) wrapped in
     * the same Keystore AES-256-GCM master key so pooled WAL connections skip
     * repeating 256k PBKDF2-HMAC-SHA512 iterations on every cold start.
     * Cached per database filename so secondary/tertiary/archive DBs never thrash.
     * Falls back to the passphrase whenever the DB is new, unverified, or its salt changed.
     */
    internal fun getOpenKeyBytes(context: Context, dbFile: File?): ByteArray {
        if (dbFile == null || !dbFile.exists() || dbFile.length() < SALT_BYTES ||
            SqlCipherSupport.isPlaintextSqlite(dbFile)
        ) {
            return getOrCreatePassphraseBytes(context)
        }
        val salt = readDbSalt(dbFile) ?: return getOrCreatePassphraseBytes(context)
        val saltHex = salt.toLowerHex()
        val appContext = context.applicationContext
        val (saltKey, wrappedKey, ivKey) = rawKeyPrefKeys(dbFile.name)
        val isPrimaryDb = dbFile.name == PRIMARY_DB_NAME
        synchronized(lock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val masterKey = getOrCreateMasterKey(appContext)
            val cachedSalt = prefs.getString(saltKey, null)
            val cachedWrapped = prefs.getString(wrappedKey, null)
            val cachedIv = prefs.getString(ivKey, null)
            if (cachedSalt == saltHex && !cachedWrapped.isNullOrBlank() && !cachedIv.isNullOrBlank()) {
                val cached = runCatching {
                    decryptWithMasterKey(masterKey, cachedWrapped, cachedIv)
                }.getOrNull()
                if (cached != null && isValidRawKeySpec(cached)) {
                    return cached
                }
                cached?.fill(0)
            }

            // Legacy single-slot migration for Mavo.db.
            if (isPrimaryDb) {
                val legacySalt = prefs.getString(KEY_RAW_KEY_SALT, null)
                val legacyWrapped = prefs.getString(KEY_WRAPPED_RAW_KEY, null)
                val legacyIv = prefs.getString(KEY_RAW_KEY_IV, null)
                if (legacySalt == saltHex && !legacyWrapped.isNullOrBlank() && !legacyIv.isNullOrBlank()) {
                    val legacy = runCatching {
                        decryptWithMasterKey(masterKey, legacyWrapped, legacyIv)
                    }.getOrNull()
                    if (legacy != null && isValidRawKeySpec(legacy)) {
                        runCatching {
                            prefs.edit()
                                .putString(saltKey, legacySalt)
                                .putString(wrappedKey, legacyWrapped)
                                .putString(ivKey, legacyIv)
                                .remove(KEY_RAW_KEY_SALT)
                                .remove(KEY_WRAPPED_RAW_KEY)
                                .remove(KEY_RAW_KEY_IV)
                                .apply()
                        }
                        return legacy
                    }
                    legacy?.fill(0)
                }
            }

            val passphrase = getOrCreatePassphraseStringLocked(appContext, prefs, masterKey)
            val derived = deriveRawKeySpec(passphrase, salt)
            if (derived != null && verifyRawKeyOpensDb(dbFile, derived)) {
                runCatching {
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.ENCRYPT_MODE, masterKey)
                    val encrypted = cipher.doFinal(derived)
                    val editor = prefs.edit()
                        .putString(saltKey, saltHex)
                        .putString(
                            wrappedKey,
                            Base64.encodeToString(encrypted, Base64.NO_WRAP)
                        )
                        .putString(ivKey, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                    if (isPrimaryDb) {
                        editor.remove(KEY_RAW_KEY_SALT)
                            .remove(KEY_WRAPPED_RAW_KEY)
                            .remove(KEY_RAW_KEY_IV)
                    }
                    editor.apply()
                }
                return derived
            }
            derived?.fill(0)
            return passphrase.toByteArray(Charsets.UTF_8)
        }
    }

    internal fun clearCachedRawKey(context: Context, dbFileName: String) = synchronized(lock) {
        val prefs =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val (saltKey, wrappedKey, ivKey) = rawKeyPrefKeys(dbFileName)
        prefs.edit()
            .remove(saltKey)
            .remove(wrappedKey)
            .remove(ivKey)
            .apply()
    }

    internal fun getOrCreatePassphraseString(context: Context): String = synchronized(lock) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val masterKey = getOrCreateMasterKey(appContext)
        getOrCreatePassphraseStringLocked(appContext, prefs, masterKey)
    }

    private fun getOrCreatePassphraseStringLocked(
        appContext: Context,
        prefs: android.content.SharedPreferences,
        masterKey: SecretKey
    ): String {
        val wrappedB64 = prefs.getString(KEY_WRAPPED_PASSPHRASE, null)
        val ivB64 = prefs.getString(KEY_WRAP_IV, null)
        if (!wrappedB64.isNullOrBlank() && !ivB64.isNullOrBlank()) {
            val plain = decryptWithMasterKey(masterKey, wrappedB64, ivB64)
            return try {
                plain.toString(Charsets.UTF_8)
            } finally {
                plain.fill(0)
            }
        }

        val rawSecret = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
        val passphrase = rawSecret.toLowerHex()
        rawSecret.fill(0)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val encrypted = cipher.doFinal(passphrase.toByteArray(Charsets.UTF_8))
        val saved = prefs.edit()
            .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_WRAP_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .commit()
        if (!saved) {
            throw IOException("Failed to persist wrapped database key.")
        }
        return passphrase
    }

    private fun decryptWithMasterKey(
        masterKey: SecretKey,
        wrappedB64: String,
        ivB64: String
    ): ByteArray {
        val wrapped = Base64.decode(wrappedB64, Base64.NO_WRAP)
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(wrapped)
    }

    private fun readDbSalt(dbFile: File): ByteArray? = try {
        FileInputStream(dbFile).use { input ->
            val salt = ByteArray(SALT_BYTES)
            if (input.read(salt) == SALT_BYTES) salt else null
        }
    } catch (_: Exception) {
        null
    }

    private fun isValidRawKeySpec(bytes: ByteArray): Boolean =
        bytes.size == 67 &&
                bytes[0] == 'x'.code.toByte() &&
                bytes[1] == '\''.code.toByte() &&
                bytes[66] == '\''.code.toByte()

    private fun deriveRawKeySpec(passphrase: String, salt: ByteArray): ByteArray? {
        val chars = passphrase.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, SQLCIPHER_KDF_ITERATIONS, KEY_BYTES * 8)
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")
                .generateSecret(spec).encoded
            try {
                "x'${keyBytes.toLowerHex()}'".toByteArray(Charsets.US_ASCII)
            } finally {
                keyBytes.fill(0)
            }
        } catch (_: Exception) {
            // Older Android API levels without PBKDF2WithHmacSHA512 fall back to passphrase mode.
            null
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun verifyRawKeyOpensDb(dbFile: File, rawKeyBytes: ByteArray): Boolean = try {
        val db = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            rawKeyBytes,
            null,
            SQLiteDatabase.OPEN_READONLY,
            null,
            null
        )
        try {
            db.rawQuery("SELECT 1 FROM sqlite_master LIMIT 1", null).use { c ->
                c.moveToFirst()
                true
            }
        } finally {
            db.close()
        }
    } catch (_: Exception) {
        false
    }

    private fun getOrCreateMasterKey(context: Context): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(MASTER_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val useStrongBox = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)

        return try {
            generateMasterKey(useStrongBox)
        } catch (_: Exception) {
            // Some devices advertise StrongBox but fail key generation under load or firmware bugs.
            if (useStrongBox) generateMasterKey(false) else throw IOException("Unable to create Keystore key.")
        }
    }

    private fun generateMasterKey(useStrongBox: Boolean): SecretKey {
        val keyGenerator =
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val builder = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && useStrongBox) {
            builder.setIsStrongBoxBacked(true)
        }
        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }
}

/**
 * SQLCipher runtime helpers: native loading, atomic plaintext->encrypted migration,
 * and portable snapshot export/import so backups stay cross-device and cross-OS.
 */
object SqlCipherSupport {
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    @Volatile
    private var loaded = false

    fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (!loaded) {
                System.loadLibrary("sqlcipher")
                loaded = true
            }
        }
    }

    fun createOpenHelperFactory(context: Context, dbFile: File? = null): SupportOpenHelperFactory {
        ensureLoaded()
        val keyBytes = DatabaseKeyManager.getOpenKeyBytes(context, dbFile)
        return SupportOpenHelperFactory(keyBytes)
    }

    /** True when [file] starts with the standard unencrypted SQLite 3 magic header. */
    internal fun isPlaintextSqlite(file: File): Boolean = try {
        !(!file.exists() || file.length() < SQLITE_MAGIC.size) && FileInputStream(file).use { input ->
            val header = ByteArray(SQLITE_MAGIC.size)
            input.read(header) == SQLITE_MAGIC.size && header.contentEquals(SQLITE_MAGIC)
        }
    } catch (_: Exception) {
        false
    }

    /**
     * Converts an existing unencrypted SQLite database at [dbFile] into a
     * SQLCipher-encrypted database in place without losing rows or schema version.
     * Uses a temporary file + integrity check + `.bak` rollback for crash safety.
     */
    fun encryptPlaintextDatabaseIfNeeded(context: Context, dbFile: File) {
        val dbDir = dbFile.parentFile ?: throw IOException("Database directory unavailable.")
        recoverInterruptedEncryptionIfNeeded(context, dbDir, dbFile)
        if (!dbFile.exists() || !isPlaintextSqlite(dbFile)) return
        ensureLoaded()
        val passphrase = DatabaseKeyManager.getOrCreatePassphraseString(context)
        val passphraseBytes = passphrase.toByteArray(Charsets.UTF_8)
        val tempEncrypted = File(dbDir, "${dbFile.name}.enc_tmp")

        try {
            // Checkpoint WAL into main plaintext file so the migration captures every write.
            checkpointPlaintextWalIfPresent(dbFile)
            tempEncrypted.delete()
            val expectedVersion = encryptFile(
                sourcePlaintext = dbFile,
                targetEncrypted = tempEncrypted,
                passphrase = passphrase
            )
            verifyEncryptedDatabase(tempEncrypted, passphraseBytes, expectedVersion)
            replaceDatabaseAtomically(dbDir = dbDir, liveDb = dbFile, replacement = tempEncrypted)
        } catch (e: Exception) {
            tempEncrypted.delete()
            throw e
        } finally {
            passphraseBytes.fill(0)
        }
    }

    /**
     * Recovers from a crash during the plaintext->SQLCipher swap before Room opens
     * `dbFile`, so an interrupted replacement never causes Room to create an empty DB.
     */
    internal fun recoverInterruptedEncryptionIfNeeded(
        context: Context,
        dbDir: File,
        dbFile: File
    ) {
        val names = listOf(dbFile.name, "${dbFile.name}-wal", "${dbFile.name}-shm")
        val dbBak = File(dbDir, "${dbFile.name}.pre_enc_bak")
        val encTmp = File(dbDir, "${dbFile.name}.enc_tmp")

        if (!dbFile.exists()) {
            if (dbBak.exists()) {
                names.forEach { name ->
                    val bak = File(dbDir, "$name.pre_enc_bak")
                    val target = File(dbDir, name)
                    if (bak.exists() && !target.exists()) {
                        bak.renameTo(target)
                    }
                }
                encTmp.delete()
            } else if (encTmp.exists()) {
                val passphraseBytes = DatabaseKeyManager.getOrCreatePassphraseBytes(context)
                try {
                    ensureLoaded()
                    verifyEncryptedDatabase(encTmp, passphraseBytes)
                    encTmp.renameTo(dbFile)
                } catch (_: Exception) {
                    // Leave encTmp untouched if verification fails due to transient error.
                } finally {
                    passphraseBytes.fill(0)
                }
            }
        } else if (encTmp.exists()) {
            encTmp.delete()
        }
    }

    /**
     * Exports a portable, single-file unencrypted SQLite snapshot from the live
     * encrypted database so backups can be wrapped in AES-256-GCM (`.zip.enc`)
     * and restored on any new device, iOS, macOS, Windows, or Linux install.
     */
    fun exportPortableSnapshot(context: Context, outputFile: File) {
        exportPortableSnapshot(context, context.getDatabasePath("Mavo.db"), outputFile)
    }

    /**
     * Exports a portable, single-file unencrypted SQLite snapshot from any
     * SQLCipher-encrypted database file (e.g. `Mavo.db`, `mavo_ops.db`, `archive_<FY>.db`).
     */
    fun exportPortableSnapshot(context: Context, dbFile: File, outputFile: File) {
        ensureLoaded()
        if (!dbFile.exists()) throw IOException("Database file not found: ${dbFile.name}")
        val keyBytes = DatabaseKeyManager.getOpenKeyBytes(context, dbFile)
        outputFile.delete()
        try {
            if (isPlaintextSqlite(dbFile)) {
                dbFile.copyTo(outputFile, overwrite = true)
                return
            }
            val encryptedDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                keyBytes,
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null,
                null
            )
            val userVersion = try {
                val version = encryptedDb.rawQuery("PRAGMA user_version", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
                val escapedOut = outputFile.absolutePath.replace("'", "''")
                encryptedDb.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c ->
                    c.moveToFirst()
                }
                encryptedDb.execSQL("ATTACH DATABASE '$escapedOut' AS plaintext KEY ''")
                try {
                    encryptedDb.rawQuery("SELECT sqlcipher_export('plaintext')", null).use { c ->
                        c.moveToFirst()
                    }
                    encryptedDb.execSQL("PRAGMA plaintext.user_version = $version")
                } finally {
                    encryptedDb.execSQL("DETACH DATABASE plaintext")
                }
                version
            } finally {
                encryptedDb.close()
            }
            verifyPlaintextVersion(outputFile, userVersion)
        } finally {
            keyBytes.fill(0)
        }
    }

    /**
     * Verifies `PRAGMA integrity_check == "ok"` on a SQLCipher-encrypted database file
     * using this device's [DatabaseKeyManager].
     */
    fun verifyEncryptedDatabaseReadable(context: Context, dbFile: File): Boolean {
        if (!dbFile.exists() || dbFile.length() == 0L) return false
        return try {
            ensureLoaded()
            val keyBytes = DatabaseKeyManager.getOpenKeyBytes(context, dbFile)
            try {
                val db = SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    keyBytes,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                    null,
                    null
                )
                try {
                    db.rawQuery("PRAGMA integrity_check", null).use { c ->
                        c.count == 1 && c.moveToFirst() &&
                                c.getString(0).equals("ok", ignoreCase = true)
                    }
                } finally {
                    db.close()
                }
            } finally {
                keyBytes.fill(0)
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Stages a restored backup file into [targetEncrypted], encrypting it with this
     * device's SQLCipher key if the backup is a portable plaintext SQLite snapshot.
     */
    fun prepareRestoredDatabase(context: Context, sourceFile: File, targetEncrypted: File) {
        ensureLoaded()
        val passphrase = DatabaseKeyManager.getOrCreatePassphraseString(context)
        val passphraseBytes = passphrase.toByteArray(Charsets.UTF_8)
        try {
            targetEncrypted.delete()
            val expectedVersion = if (isPlaintextSqlite(sourceFile)) {
                encryptFile(
                    sourcePlaintext = sourceFile,
                    targetEncrypted = targetEncrypted,
                    passphrase = passphrase
                )
            } else {
                sourceFile.copyTo(targetEncrypted, overwrite = true)
                null
            }
            verifyEncryptedDatabase(targetEncrypted, passphraseBytes, expectedVersion)
        } finally {
            passphraseBytes.fill(0)
        }
    }

    /**
     * Validates a staged SQLCipher database against [AppDatabase]'s Room schema and
     * migration chain BEFORE replacing the live database. Throws on any failure.
     */
    fun validateStagedRoomDatabase(context: Context, stagedFile: File) {
        ensureLoaded()
        val factory = createOpenHelperFactory(context)
        val stagedDb = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            stagedFile.absolutePath
        )
            .openHelperFactory(factory)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .build()
        try {
            stagedDb.openHelper.writableDatabase
                .query("PRAGMA integrity_check")
                .use { cursor ->
                    check(
                        cursor.moveToFirst() && cursor.getString(0).equals("ok", ignoreCase = true)
                    ) {
                        "Staged database failed integrity check."
                    }
                }
        } finally {
            stagedDb.close()
        }
    }

    private fun encryptFile(sourcePlaintext: File, targetEncrypted: File, passphrase: String): Int {
        val plainDb = SQLiteDatabase.openDatabase(
            sourcePlaintext.absolutePath,
            ByteArray(0),
            null,
            SQLiteDatabase.OPEN_READWRITE,
            null,
            null
        )
        return try {
            val userVersion = plainDb.rawQuery("PRAGMA user_version", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            val escapedTarget = targetEncrypted.absolutePath.replace("'", "''")
            val escapedKey = passphrase.replace("'", "''")
            plainDb.execSQL("ATTACH DATABASE '$escapedTarget' AS encrypted KEY '$escapedKey'")
            try {
                plainDb.rawQuery("SELECT sqlcipher_export('encrypted')", null).use { c ->
                    c.moveToFirst()
                }
                plainDb.execSQL("PRAGMA encrypted.user_version = $userVersion")
            } finally {
                plainDb.execSQL("DETACH DATABASE encrypted")
            }
            userVersion
        } finally {
            plainDb.close()
        }
    }

    private fun verifyPlaintextVersion(file: File, expectedVersion: Int) {
        android.database.sqlite.SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY
        ).use { sqlite ->
            val actualVersion = sqlite.rawQuery("PRAGMA user_version", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            if (actualVersion != expectedVersion) {
                throw IOException("Snapshot schema version mismatch: expected $expectedVersion, got $actualVersion.")
            }
        }
    }

    private fun verifyEncryptedDatabase(
        file: File,
        passphraseBytes: ByteArray,
        expectedVersion: Int? = null
    ) {
        val db = SQLiteDatabase.openDatabase(
            file.absolutePath,
            passphraseBytes,
            null,
            SQLiteDatabase.OPEN_READONLY,
            null,
            null
        )
        try {
            val ok = db.rawQuery("PRAGMA integrity_check", null).use { c ->
                c.count == 1 && c.moveToFirst() && c.getString(0).equals("ok", ignoreCase = true)
            }
            if (!ok) throw IOException("Encrypted database integrity check failed.")
            if (expectedVersion != null) {
                val actualVersion = db.rawQuery("PRAGMA user_version", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
                if (actualVersion != expectedVersion) {
                    throw IOException("Encrypted database schema version mismatch: expected $expectedVersion, got $actualVersion.")
                }
            }
        } finally {
            db.close()
        }
    }

    private fun checkpointPlaintextWalIfPresent(dbFile: File) {
        val walFile = File(dbFile.parentFile, "${dbFile.name}-wal")
        if (!walFile.exists()) return
        android.database.sqlite.SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
        ).use { sqlite ->
            sqlite.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c ->
                c.moveToFirst()
            }
        }
    }

    internal fun replaceDatabaseAtomically(dbDir: File, liveDb: File, replacement: File) {
        val names = listOf(liveDb.name, "${liveDb.name}-wal", "${liveDb.name}-shm")
        val backedUp = mutableListOf<File>()
        var replacementInstalled = false
        try {
            names.forEach { name ->
                val f = File(dbDir, name)
                if (f.exists()) {
                    val bak = File(dbDir, "$name.pre_enc_bak")
                    bak.delete()
                    if (!f.renameTo(bak)) {
                        throw IOException("Could not move $name aside for encryption.")
                    }
                    backedUp += bak
                }
            }
            if (!replacement.renameTo(liveDb)) {
                replacement.copyTo(liveDb, overwrite = true)
                replacement.delete()
            }
            replacementInstalled = true
            backedUp.forEach { it.delete() }
        } catch (e: Exception) {
            // Only remove liveDb/sidecars if this attempt actually wrote a replacement.
            if (replacementInstalled) {
                names.forEach { File(dbDir, it).delete() }
            }
            backedUp.forEach { bak ->
                val target = File(dbDir, bak.name.removeSuffix(".pre_enc_bak"))
                if (!target.exists()) bak.renameTo(target)
            }
            throw e
        }
    }
}

internal fun ByteArray.toLowerHex(): String =
    joinToString("") { "%02x".format(it) }
