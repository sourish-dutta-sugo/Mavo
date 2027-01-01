package com.mavo.app.data.storage

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.mavo.app.BuildConfig
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.SqlCipherSupport
import com.mavo.app.data.toLowerHex
import com.mavo.app.services.ExportStorageManager
import com.mavo.app.services.ExportTarget
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable, WhatsApp-style encrypted backup bundle format (`MAVOENC2` / legacy `MAVOENC1`).
 *
 * Inside the outer passphrase-encrypted archive, all files are stored in portable form
 * (unencrypted SQLite snapshots + decrypted vault bytes) so **no Android Keystore keys**
 * are required to restore on a new device or operating system.
 */
object BundleCrypto {
    val MAGIC_V1 = "MAVOENC1".toByteArray(Charsets.US_ASCII)
    val MAGIC_V2 = "MAVOENC2".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val V1_ITERATIONS = 100_000
    private const val V2_ITERATIONS = 256_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun isEncryptedFile(file: File): Boolean = try {
        FileInputStream(file).use { input ->
            val header = ByteArray(MAGIC_V1.size)
            input.read(header) == header.size &&
                    (header.contentEquals(MAGIC_V1) || header.contentEquals(MAGIC_V2))
        }
    } catch (_: Exception) {
        false
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKey {
        val chars = password.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            try {
                SecretKeySpec(keyBytes, "AES")
            } finally {
                keyBytes.fill(0)
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    /** Encrypts [input] to [output] using `MAVOENC2` chunked AES-256-GCM streaming. */
    fun encryptV2(input: InputStream, output: OutputStream, password: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt, V2_ITERATIONS)
        output.write(MAGIC_V2)
        output.write(salt)
        VaultCipher.encryptStream(input, output, key)
    }

    /** Encrypts [input] using legacy `MAVOENC1` format (used for backward-compat testing). */
    internal fun encryptV1Legacy(input: InputStream, output: OutputStream, password: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            deriveKey(password, salt, V1_ITERATIONS),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        output.write(MAGIC_V1)
        output.write(salt)
        output.write(iv)
        javax.crypto.CipherOutputStream(output, cipher).use { encrypted ->
            input.copyTo(encrypted)
        }
    }

    /** Decrypts either `MAVOENC2` or legacy `MAVOENC1` stream. Returns false on bad password/tamper. */
    fun decrypt(input: InputStream, output: OutputStream, password: String): Boolean {
        return try {
            val magic = ByteArray(MAGIC_V1.size)
            if (input.read(magic) != magic.size) return false
            val salt = ByteArray(SALT_BYTES)
            if (input.read(salt) != salt.size) return false
            when {
                magic.contentEquals(MAGIC_V2) -> {
                    val key = deriveKey(password, salt, V2_ITERATIONS)
                    VaultCipher.decryptStream(input, output, key)
                    true
                }

                magic.contentEquals(MAGIC_V1) -> {
                    val iv = ByteArray(IV_BYTES)
                    if (input.read(iv) != iv.size) return false
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(
                        Cipher.DECRYPT_MODE,
                        deriveKey(password, salt, V1_ITERATIONS),
                        GCMParameterSpec(GCM_TAG_BITS, iv)
                    )
                    CipherInputStream(input, cipher).use { decrypted ->
                        decrypted.copyTo(output)
                    }
                    true
                }

                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }
}

data class BundleExportResult(
    val file: File,
    val sha256: String,
    val sizeBytes: Long,
    val schemaVersion: Int,
    val includedStores: List<String>
)

data class BundleRestoreResult(
    val success: Boolean,
    val schemaVersion: Int = 0,
    val restoredVaultCount: Int = 0,
    val errorMessage: String? = null
)

/**
 * Orchestrates creation and atomic restoration of self-contained Mavo backup bundles.
 *
 * Security invariant: cloud uploads MUST provide a user passphrase or recovery key.
 * Passwordless exports are strictly for local offline use and must not be uploaded to cloud drives.
 */
object BackupBundleManager {
    const val MANIFEST_NAME = "manifest.json"
    const val FORMAT_VERSION = 2
    const val MAX_ENTRIES = 1_000
    const val MAX_ENTRY_BYTES = 100L * 1024L * 1024L
    const val MAX_TOTAL_BYTES = 250L * 1024L * 1024L

    /** Optional hook for tests to simulate mid-restore failure and verify `.bak` rollback. */
    @Volatile
    internal var testFailAfterDbSwap: Boolean = false

    fun currentSchemaVersion(): Int =
        AppDatabase::class.java.getAnnotation(androidx.room.Database::class.java)?.version ?: 18

    /**
     * Packages `Mavo.db`, optional `mavo_ops.db`, optional `archive_*.db`, and
     * decrypted-from-vault `Mavo/<relative>` blobs with `manifest.json` SHA-256 digests.
     *
     * When [password] is supplied, wraps the zip in `MAVOENC2` AES-256-GCM streaming encryption.
     */
    fun exportBundle(
        context: Context,
        outputFile: File,
        password: String? = null,
        includeOps: Boolean = true,
        includeArchives: Boolean = true,
        dbSnapshotProvider: ((Context, File) -> Unit)? = null
    ): BundleExportResult {
        val workDir = File(context.cacheDir, "mavo_bundle_export_${System.currentTimeMillis()}")
        val zipFile = File(workDir, "bundle.zip")
        val primarySnapshot = File(workDir, "Mavo.db")
        val opsSnapshot = File(workDir, "mavo_ops.db")
        val includedStores = mutableListOf<String>()
        val manifestFiles = JSONObject()
        val schemaVersion = currentSchemaVersion()
        var entryCount = 0
        var totalBytes = 0L

        fun recordManifest(entryPath: String, sizeBytes: Long, sha256: String) {
            entryCount++
            if (entryCount > MAX_ENTRIES) {
                throw IllegalStateException("Backup exceeds the $MAX_ENTRIES file restore limit.")
            }
            if (sizeBytes > MAX_ENTRY_BYTES) {
                throw IllegalStateException("Backup entry '$entryPath' exceeds the 100 MiB per-file restore limit.")
            }
            totalBytes += sizeBytes
            if (totalBytes > MAX_TOTAL_BYTES) {
                throw IllegalStateException("Backup exceeds the 250 MiB total restore limit.")
            }
            manifestFiles.put(
                entryPath,
                JSONObject()
                    .put("sizeBytes", sizeBytes)
                    .put("sha256", sha256)
            )
        }

        try {
            workDir.mkdirs()

            // 1. Primary accounting DB snapshot
            if (dbSnapshotProvider != null) {
                dbSnapshotProvider(context, primarySnapshot)
            } else {
                SqlCipherSupport.exportPortableSnapshot(
                    context = context,
                    dbFile = context.getDatabasePath("Mavo.db").let {
                        if (it.exists()) it else context.getDatabasePath("ZeroBook.db")
                    },
                    outputFile = primarySnapshot
                )
            }
            if (!primarySnapshot.exists() || primarySnapshot.length() == 0L) {
                throw IOException("Primary database snapshot missing or empty.")
            }
            includedStores += "Mavo.db"

            // 2. Optional ops DB snapshot
            val liveOpsFile = context.getDatabasePath(OpsDatabase.DB_NAME)
            val hasOps =
                includeOps && dbSnapshotProvider == null && liveOpsFile.exists() && runCatching {
                    SqlCipherSupport.exportPortableSnapshot(context, liveOpsFile, opsSnapshot)
                    opsSnapshot.exists() && opsSnapshot.length() > 0L
                }.getOrDefault(false)
            if (hasOps) includedStores += "ops/${OpsDatabase.DB_NAME}"

            // 3. Optional closed-FY archives
            val archiveSnapshots = mutableListOf<Pair<String, File>>()
            if (includeArchives && dbSnapshotProvider == null) {
                FinancialYearArchiveManager.listArchives(context).forEach { archiveFile ->
                    val snap = File(workDir, archiveFile.name)
                    val ok = runCatching {
                        SqlCipherSupport.exportPortableSnapshot(context, archiveFile, snap)
                        snap.exists() && snap.length() > 0L
                    }.getOrDefault(false)
                    if (ok) {
                        archiveSnapshots += "archives/${archiveFile.name}" to snap
                        includedStores += "archives/${archiveFile.name}"
                    }
                }
            }

            // 4. Vault blobs (plus legacy plaintext assets) in portable form inside outer encrypted zip
            val vaultEntries = EncryptedFileVault.listEntries(context)
            if (vaultEntries.isNotEmpty()) includedStores += "vault"

            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                // Mavo.db
                val dbSha = writeZipEntryAndHash(zip, "Mavo.db", primarySnapshot)
                recordManifest("Mavo.db", primarySnapshot.length(), dbSha)

                // ops/mavo_ops.db
                if (hasOps) {
                    val opsSha =
                        writeZipEntryAndHash(zip, "ops/${OpsDatabase.DB_NAME}", opsSnapshot)
                    recordManifest("ops/${OpsDatabase.DB_NAME}", opsSnapshot.length(), opsSha)
                }

                // archives/archive_*.db
                archiveSnapshots.forEach { (entryPath, file) ->
                    val sha = writeZipEntryAndHash(zip, entryPath, file)
                    recordManifest(entryPath, file.length(), sha)
                }

                // Mavo/<relative> (decrypted vault bytes)
                vaultEntries.forEach { ref ->
                    val entryPath = "Mavo/${ref.logicalPath}"
                    val tempPlain = File(workDir, "blob_${ref.blobId}.tmp")
                    try {
                        val ok = FileOutputStream(tempPlain).use { fos ->
                            EncryptedFileVault.decryptToStream(context, ref.token, fos)
                        }
                        if (ok) {
                            val sha = writeZipEntryAndHash(zip, entryPath, tempPlain)
                            recordManifest(entryPath, tempPlain.length(), sha)
                        }
                    } finally {
                        tempPlain.delete()
                    }
                }

                // manifest.json written last with exact SHA-256 of every entry
                val manifestJson = JSONObject()
                    .put("formatVersion", FORMAT_VERSION)
                    .put("appVersion", BuildConfig.VERSION_NAME)
                    .put("dbSchemaVersion", schemaVersion)
                    .put("createdAtUtc", Instant.now().toString())
                    .put("includedStores", JSONArray(includedStores))
                    .put("files", manifestFiles)
                    .toString(2)
                    .toByteArray(Charsets.UTF_8)
                zip.putNextEntry(ZipEntry(MANIFEST_NAME))
                zip.write(manifestJson)
                zip.closeEntry()
            }

            outputFile.parentFile?.mkdirs()
            val tmpOutput = File(outputFile.parentFile, "${outputFile.name}.tmp")
            try {
                if (password.isNullOrBlank()) {
                    FileInputStream(zipFile).use { input ->
                        FileOutputStream(tmpOutput).use { out ->
                            input.copyTo(out)
                            out.flush()
                            out.fd.sync()
                        }
                    }
                } else {
                    FileInputStream(zipFile).use { input ->
                        FileOutputStream(tmpOutput).use { out ->
                            BundleCrypto.encryptV2(input, out, password)
                            out.flush()
                            out.fd.sync()
                        }
                    }
                }
                if (outputFile.exists()) outputFile.delete()
                if (!tmpOutput.renameTo(outputFile)) {
                    tmpOutput.copyTo(outputFile, overwrite = true)
                    tmpOutput.delete()
                }
            } catch (e: Exception) {
                tmpOutput.delete()
                throw e
            }

            val bundleSha = FileInputStream(outputFile).use { EncryptedFileVault.sha256Hex(it) }
            return BundleExportResult(
                file = outputFile,
                sha256 = bundleSha,
                sizeBytes = outputFile.length(),
                schemaVersion = schemaVersion,
                includedStores = includedStores
            )
        } finally {
            workDir.deleteRecursively()
        }
    }

    /**
     * Restores a backup bundle (`.zip.enc` v1/v2, `.zip` with or without `manifest.json`,
     * or standalone `.db`), verifies SHA-256 checksums, re-encrypts DB & vault blobs with
     * THIS device's Keystore keys, and swaps atomically with `.bak` rollback.
     */
    fun restoreBundle(
        context: Context,
        backupFile: File,
        password: String? = null,
        dbInstaller: ((Context, File, File) -> Unit)? = null,
        dbValidator: ((File) -> Boolean)? = null
    ): BundleRestoreResult {
        val dbDir = context.getDatabasePath("Mavo.db").parentFile
            ?: return BundleRestoreResult(false, errorMessage = "Database directory unavailable.")
        val workDir = File(dbDir, "restore_work_${System.currentTimeMillis()}")
        var restoredVaultCount = 0
        var schemaVersion = 0

        return try {
            workDir.mkdirs()
            var effectiveFile = backupFile
            if (BundleCrypto.isEncryptedFile(backupFile)) {
                if (password.isNullOrBlank()) {
                    return BundleRestoreResult(
                        false,
                        errorMessage = "Password required for encrypted backup."
                    )
                }
                val decryptedZip = File(workDir, "restored.zip")
                val ok = FileInputStream(backupFile).use { input ->
                    FileOutputStream(decryptedZip).use { out ->
                        BundleCrypto.decrypt(input, out, password)
                    }
                }
                if (!ok) {
                    return BundleRestoreResult(
                        false,
                        errorMessage = "Wrong password or corrupted backup."
                    )
                }
                effectiveFile = decryptedZip
            }

            val isZip = isZipHeader(effectiveFile)
            val isSqlite = isSqliteHeader(effectiveFile)
            if (!isZip && !isSqlite) {
                return BundleRestoreResult(false, errorMessage = "Unsupported backup file format.")
            }

            val assetsDir = File(workDir, "assets")
            val opsSource = File(workDir, "ops_mavo_ops.db")
            val archivesDir = File(workDir, "archives")
            val sourceDb: File
            var manifest: JSONObject? = null
            val extractedHashes = mutableMapOf<String, Pair<Long, String>>()

            if (isZip) {
                val workDirCanonical = workDir.canonicalPath + File.separator
                val assetsDirCanonical = assetsDir.canonicalPath + File.separator
                val archivesDirCanonical = archivesDir.canonicalPath + File.separator
                var entryCount = 0
                var totalBytes = 0L
                val buf = ByteArray(16 * 1024)

                ZipInputStream(FileInputStream(effectiveFile)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        entryCount++
                        require(entryCount <= MAX_ENTRIES) { "Backup archive has too many entries." }
                        val entryName = entry.name.replace('\\', '/')
                        if (!entry.isDirectory) {
                            val outFile = when {
                                entryName == MANIFEST_NAME -> File(workDir, MANIFEST_NAME)
                                entryName == "Mavo.db" -> File(workDir, "Mavo.db")
                                entryName == "ops/${OpsDatabase.DB_NAME}" -> opsSource
                                entryName.startsWith("archives/") && !entryName.contains("..") && entryName.endsWith(
                                    ".db"
                                ) -> {
                                    val dest =
                                        File(archivesDir, entryName.removePrefix("archives/"))
                                    if (dest.canonicalPath.startsWith(archivesDirCanonical)) dest else null
                                }

                                entryName.startsWith("Mavo/") && !entryName.contains("..") -> {
                                    val dest = File(assetsDir, entryName.removePrefix("Mavo/"))
                                    if (dest.canonicalPath.startsWith(assetsDirCanonical)) dest else null
                                }

                                else -> null
                            }
                            if (outFile != null && outFile.canonicalPath.startsWith(workDirCanonical)) {
                                outFile.parentFile?.mkdirs()
                                val digest = MessageDigest.getInstance("SHA-256")
                                var entryBytes = 0L
                                FileOutputStream(outFile).use { out ->
                                    while (true) {
                                        val read = zip.read(buf)
                                        if (read <= 0) break
                                        entryBytes += read
                                        totalBytes += read
                                        require(entryBytes <= MAX_ENTRY_BYTES && totalBytes <= MAX_TOTAL_BYTES) {
                                            "Backup archive exceeds safe uncompressed size limit."
                                        }
                                        digest.update(buf, 0, read)
                                        out.write(buf, 0, read)
                                    }
                                }
                                if (entryName != MANIFEST_NAME) {
                                    extractedHashes[entryName] =
                                        entryBytes to digest.digest().toLowerHex()
                                }
                            }
                        }
                        entry = zip.nextEntry
                    }
                }

                // Verify manifest.json SHA-256 digests when present
                val manifestFile = File(workDir, MANIFEST_NAME)
                if (manifestFile.exists()) {
                    manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
                    schemaVersion = manifest.optInt("dbSchemaVersion", 0)
                    val filesObj = manifest.optJSONObject("files") ?: JSONObject()
                    val keys = filesObj.keys()
                    while (keys.hasNext()) {
                        val rel = keys.next()
                        val meta = filesObj.getJSONObject(rel)
                        val expectedSize = meta.getLong("sizeBytes")
                        val expectedSha = meta.getString("sha256")
                        val actual = extractedHashes[rel]
                            ?: return BundleRestoreResult(
                                false,
                                errorMessage = "Missing file in backup: $rel"
                            )
                        if (actual.first != expectedSize || !actual.second.equals(
                                expectedSha,
                                ignoreCase = true
                            )
                        ) {
                            return BundleRestoreResult(
                                false,
                                errorMessage = "Checksum mismatch for $rel"
                            )
                        }
                    }
                }

                sourceDb = File(workDir, "Mavo.db")
                if (!sourceDb.exists()) {
                    return BundleRestoreResult(false, errorMessage = "Backup is missing Mavo.db")
                }
            } else {
                sourceDb = effectiveFile
            }

            // Validate standalone Mavo.db snapshot before touching live files
            val dbValid = if (dbValidator != null) dbValidator(sourceDb) else {
                validatePlaintextMavoDb(sourceDb)
            }
            if (!dbValid) {
                return BundleRestoreResult(
                    false,
                    errorMessage = "Database snapshot failed validation."
                )
            }

            val dbFile = File(dbDir, "Mavo.db")
            val tempDb = File(dbDir, "Mavo_restore_tmp.db")
            if (dbInstaller != null) {
                dbInstaller(context, sourceDb, tempDb)
            } else {
                SqlCipherSupport.prepareRestoredDatabase(context, sourceDb, tempDb)
                try {
                    SqlCipherSupport.validateStagedRoomDatabase(context, tempDb)
                } catch (e: Exception) {
                    listOf(
                        tempDb,
                        File(dbDir, "${tempDb.name}-wal"),
                        File(dbDir, "${tempDb.name}-shm")
                    )
                        .forEach { it.delete() }
                    throw e
                }
                AppDatabase.closeAndReset()
            }

            // Atomic .bak swap for Mavo.db AND vault/blobs/ (plus legacy Mavo/ dir)
            val currentNames = listOf("Mavo.db", "Mavo.db-wal", "Mavo.db-shm")
            val backedUpDb = mutableListOf<File>()
            val vaultBlobsDir = EncryptedFileVault.blobsDir(context)
            val vaultBlobsBak = File(context.filesDir, "vault/blobs.bak")
            val legacyDir = EncryptedFileVault.legacyAssetsDir(context)
            val legacyBak = File(context.filesDir, "Mavo.bak")
            var dbMoveFailed = false

            currentNames.forEach { name ->
                val f = File(dbDir, name)
                if (f.exists()) {
                    val bak = File(dbDir, "$name.bak")
                    bak.delete()
                    if (f.renameTo(bak)) backedUpDb += bak else dbMoveFailed = true
                }
            }
            if (dbMoveFailed) {
                rollbackDb(dbDir, backedUpDb, currentNames, removeLive = false)
                tempDb.delete()
                return BundleRestoreResult(false, errorMessage = "Failed to back up live database.")
            }

            var vaultSwapped = false
            var legacySwapped = false
            try {
                // Swap Mavo.db
                if (!tempDb.renameTo(dbFile)) {
                    tempDb.copyTo(dbFile, overwrite = true)
                    tempDb.delete()
                }
                if (dbInstaller == null) {
                    AppDatabase.getDatabase(context).openHelper.writableDatabase
                        .query("PRAGMA integrity_check").use { c ->
                            check(
                                c.moveToFirst() && c.getString(0).equals("ok", ignoreCase = true)
                            ) {
                                "Restored database failed integrity check."
                            }
                        }
                }

                // Swap vault blobs atomically (.bak + rollback)
                if (assetsDir.exists() && assetsDir.walkTopDown().any { it.isFile }) {
                    vaultBlobsBak.deleteRecursively()
                    if (vaultBlobsDir.exists()) {
                        if (!vaultBlobsDir.renameTo(vaultBlobsBak)) {
                            vaultBlobsDir.copyRecursively(vaultBlobsBak, overwrite = true)
                            vaultBlobsDir.deleteRecursively()
                        }
                        vaultSwapped = true
                    }
                    vaultBlobsDir.mkdirs()

                    val assetsPrefix =
                        assetsDir.absolutePath.trimEnd(File.separatorChar) + File.separatorChar
                    assetsDir.walkTopDown().filter { it.isFile }.forEach { asset ->
                        val rel = asset.absolutePath.removePrefix(assetsPrefix)
                            .replace(File.separatorChar, '/')
                        FileInputStream(asset).use { input ->
                            EncryptedFileVault.store(context, rel, input, originalName = asset.name)
                        }
                        restoredVaultCount++
                    }

                    // Also keep legacy Mavo/ backed up and clear plaintext copies if any
                    if (legacyDir.exists()) {
                        legacyBak.deleteRecursively()
                        if (legacyDir.renameTo(legacyBak)) {
                            legacySwapped = true
                        }
                    }
                }

                if (testFailAfterDbSwap) {
                    throw IOException("Simulated mid-restore failure.")
                }

                // Optional: restore mavo_ops.db & archives re-encrypted with this device's key
                if (opsSource.exists() && dbInstaller == null) {
                    runCatching {
                        OpsDatabase.closeAndReset()
                        val targetOps = context.getDatabasePath(OpsDatabase.DB_NAME)
                        val tmpOps = File(dbDir, "${OpsDatabase.DB_NAME}.restore_tmp")
                        SqlCipherSupport.prepareRestoredDatabase(context, opsSource, tmpOps)
                        OpsDatabase.deleteDatabaseFiles(targetOps)
                        tmpOps.renameTo(targetOps)
                    }
                }
                if (archivesDir.exists() && dbInstaller == null) {
                    archivesDir.listFiles { f -> f.isFile && f.extension == "db" }
                        ?.forEach { arch ->
                            runCatching {
                                val targetArch = File(dbDir, arch.name)
                                val tmpArch = File(dbDir, "${arch.name}.restore_tmp")
                                SqlCipherSupport.prepareRestoredDatabase(context, arch, tmpArch)
                                if (targetArch.exists()) targetArch.delete()
                                tmpArch.renameTo(targetArch)
                            }
                        }
                }

                // Commit: remove .bak files
                backedUpDb.forEach { it.delete() }
                vaultBlobsBak.deleteRecursively()
                legacyBak.deleteRecursively()
                listOf("ZeroBook.db", "ZeroBook.db-wal", "ZeroBook.db-shm").forEach {
                    File(dbDir, it).delete()
                }
                BundleRestoreResult(
                    success = true,
                    schemaVersion = if (schemaVersion > 0) schemaVersion else currentSchemaVersion(),
                    restoredVaultCount = restoredVaultCount
                )
            } catch (e: Exception) {
                if (dbInstaller == null) AppDatabase.closeAndReset()
                rollbackDb(dbDir, backedUpDb, currentNames, removeLive = true)
                if (vaultSwapped) {
                    vaultBlobsDir.deleteRecursively()
                    if (vaultBlobsBak.exists()) vaultBlobsBak.renameTo(vaultBlobsDir)
                }
                if (legacySwapped) {
                    legacyDir.deleteRecursively()
                    if (legacyBak.exists()) legacyBak.renameTo(legacyDir)
                }
                if (tempDb.exists()) tempDb.delete()
                BundleRestoreResult(false, errorMessage = e.message ?: "Restore failed.")
            }
        } catch (e: Exception) {
            BundleRestoreResult(false, errorMessage = e.message ?: "Restore failed.")
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun rollbackDb(
        dbDir: File,
        backedUp: List<File>,
        currentNames: List<String>,
        removeLive: Boolean
    ) {
        if (removeLive) {
            currentNames.forEach { File(dbDir, it).delete() }
        }
        backedUp.forEach { bak ->
            val target = File(dbDir, bak.name.removeSuffix(".bak"))
            if (!target.exists()) bak.renameTo(target)
        }
    }

    private fun writeZipEntryAndHash(zip: ZipOutputStream, entryName: String, file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        zip.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
                zip.write(buf, 0, read)
            }
        }
        zip.closeEntry()
        return digest.digest().toLowerHex()
    }

    private fun validatePlaintextMavoDb(file: File): Boolean {
        return !(!file.exists() || !isSqliteHeader(file)) && try {
            android.database.sqlite.SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            ).use { sqlite ->
                val ok = sqlite.rawQuery("PRAGMA integrity_check", null).use { c ->
                    c.count == 1 && c.moveToFirst() && c.getString(0)
                        .equals("ok", ignoreCase = true)
                }
                if (!ok) return false
                val tables = mutableSetOf<String>()
                sqlite.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null)
                    .use { c ->
                        while (c.moveToNext()) c.getString(0)?.let { tables += it }
                    }
                if (!tables.containsAll(setOf("vouchers", "business_profile"))) return false
                val version = sqlite.rawQuery("PRAGMA user_version", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
                version in 1..currentSchemaVersion()
            }
        } catch (_: Exception) {
            false
        }
    }

    internal fun isSqliteHeader(file: File): Boolean = try {
        FileInputStream(file).use { input ->
            val header = ByteArray(16)
            input.read(header) == 16 && header.decodeToString().startsWith("SQLite format 3")
        }
    } catch (_: Exception) {
        false
    }

    internal fun isZipHeader(file: File): Boolean = try {
        FileInputStream(file).use { input ->
            val header = ByteArray(4)
            input.read(header) == 4 &&
                    header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte() &&
                    header[2] == 3.toByte() && header[3] == 4.toByte()
        }
    } catch (_: Exception) {
        false
    }
}

/** Remote backup descriptor returned by any [CloudBackupTransport]. */
data class RemoteBackupInfo(
    val remoteFileId: String,
    val remoteName: String,
    val sizeBytes: Long,
    val modifiedAtEpochMs: Long,
    val sha256: String? = null
)

/**
 * Pluggable transport contract for uploading/downloading self-contained encrypted
 * Mavo backup bundles. Cloud transports MUST only upload passphrase-encrypted bundles.
 */
interface CloudBackupTransport {
    val providerId: String // "LOCAL_SAF", "GOOGLE_DRIVE", "ONEDRIVE", "ICLOUD"
    suspend fun uploadBackup(
        localBundle: File,
        remoteName: String,
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Result<RemoteBackupInfo>

    suspend fun listBackups(): Result<List<RemoteBackupInfo>>

    suspend fun downloadBackup(
        remoteFileId: String,
        destination: File,
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Result<File>

    suspend fun deleteBackup(remoteFileId: String): Result<Unit>
}

/**
 * Default offline transport backed by Android Storage Access Framework / `ExportStorageManager`.
 * Works end-to-end without network, login, or cloud SDK dependencies.
 */
class LocalSafBackupTransport(
    private val context: Context,
    private val treeUri: Uri? = null
) : CloudBackupTransport {
    override val providerId: String = BackupProvider.LOCAL_SAF

    override suspend fun uploadBackup(
        localBundle: File,
        remoteName: String,
        onProgress: (Long, Long) -> Unit
    ): Result<RemoteBackupInfo> = runCatching {
        val total = localBundle.length()
        val mime =
            if (remoteName.endsWith(".enc")) "application/octet-stream" else "application/zip"
        val result = ExportStorageManager.exportFile(
            context = context,
            sourceFile = localBundle,
            displayName = remoteName,
            mimeType = mime,
            target = ExportTarget.Backups
        )
        onProgress(total, total)
        val sha = FileInputStream(localBundle).use { EncryptedFileVault.sha256Hex(it) }
        RemoteBackupInfo(
            remoteFileId = result.uri.toString(),
            remoteName = result.fileName,
            sizeBytes = total,
            modifiedAtEpochMs = System.currentTimeMillis(),
            sha256 = sha
        )
    }

    override suspend fun listBackups(): Result<List<RemoteBackupInfo>> = runCatching {
        val root = treeUri ?: return@runCatching emptyList()
        val docId = DocumentsContract.getTreeDocumentId(root)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(root, docId)
        val items = mutableListOf<RemoteBackupInfo>()
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null,
            null,
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                if (!name.endsWith(".zip") && !name.endsWith(".zip.enc")) continue
                val uri = DocumentsContract.buildDocumentUriUsingTree(root, id)
                items += RemoteBackupInfo(
                    remoteFileId = uri.toString(),
                    remoteName = name,
                    sizeBytes = c.getLong(2),
                    modifiedAtEpochMs = c.getLong(3)
                )
            }
        }
        items.sortedByDescending { it.modifiedAtEpochMs }
    }

    override suspend fun downloadBackup(
        remoteFileId: String,
        destination: File,
        onProgress: (Long, Long) -> Unit
    ): Result<File> = runCatching {
        val uri = Uri.parse(remoteFileId)
        destination.parentFile?.mkdirs()
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open backup URI: $remoteFileId")
        var copied = 0L
        val buf = ByteArray(16 * 1024)
        input.use { src ->
            FileOutputStream(destination).use { out ->
                while (true) {
                    val read = src.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    copied += read
                    onProgress(copied, -1L)
                }
                out.flush()
                out.fd.sync()
            }
        }
        destination
    }

    override suspend fun deleteBackup(remoteFileId: String): Result<Unit> = runCatching {
        val uri = Uri.parse(remoteFileId)
        val deleted = DocumentsContract.deleteDocument(context.contentResolver, uri)
        if (!deleted) throw IOException("Could not delete document: $remoteFileId")
    }
}

/**
 * Future extension point: Google Drive `appDataFolder` transport.
 * Must require a passphrase-encrypted `.zip.enc` bundle before upload.
 */
object GoogleDriveAppDataTransportStub {
    const val PROVIDER_ID = BackupProvider.GOOGLE_DRIVE
    fun requireEncryptedForCloud(bundleFile: File) {
        require(BundleCrypto.isEncryptedFile(bundleFile)) {
            "Cloud backups require a user passphrase or recovery key. Unencrypted bundles cannot be uploaded."
        }
    }
}

/**
 * Future extension point: OneDrive AppFolder transport.
 * Must require a passphrase-encrypted `.zip.enc` bundle before upload.
 */
object OneDriveAppFolderTransportStub {
    const val PROVIDER_ID = BackupProvider.ONEDRIVE
    fun requireEncryptedForCloud(bundleFile: File) =
        GoogleDriveAppDataTransportStub.requireEncryptedForCloud(bundleFile)
}
