package com.mavo.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DatabaseKeyManager
import com.mavo.app.data.storage.BackupBundleManager
import com.mavo.app.data.storage.BackupDirection
import com.mavo.app.data.storage.BackupHistoryEntity
import com.mavo.app.data.storage.BackupProvider
import com.mavo.app.data.storage.BundleCrypto
import com.mavo.app.data.storage.EncryptedFileVault
import com.mavo.app.data.storage.GoogleDriveAppDataTransportStub
import com.mavo.app.data.storage.ImportBatchEntity
import com.mavo.app.data.storage.ImportBatchStatus
import com.mavo.app.data.storage.ImportRowEntity
import com.mavo.app.data.storage.ImportRowStatus
import com.mavo.app.data.storage.OpsDatabase
import com.mavo.app.data.storage.OpsEventEntity
import com.mavo.app.data.storage.StagingDatabase
import com.mavo.app.data.storage.VaultCipher
import com.mavo.app.services.InvoiceGenerator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiStoreStorageTests {
    private lateinit var context: Context
    private lateinit var deviceAKey: SecretKey
    private lateinit var deviceBKey: SecretKey

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        deviceAKey = randomAesKey()
        deviceBKey = randomAesKey()
        EncryptedFileVault.testKeyProvider = { deviceAKey }
        BackupBundleManager.testFailAfterDbSwap = false
        EncryptedFileVault.clearAllBlobs(context)
        EncryptedFileVault.legacyAssetsDir(context).deleteRecursively()
        InvoiceGenerator.cleanupDecryptedRenderImages(context)
    }

    @After
    fun tearDown() {
        EncryptedFileVault.testKeyProvider = null
        BackupBundleManager.testFailAfterDbSwap = false
        EncryptedFileVault.clearAllBlobs(context)
        EncryptedFileVault.legacyAssetsDir(context).deleteRecursively()
        InvoiceGenerator.cleanupDecryptedRenderImages(context)
    }

    private fun randomAesKey(): SecretKey {
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return SecretKeySpec(raw, "AES")
    }

    // ------------------------------------------------------------
    // 1. Per-DB raw key cache isolation
    // ------------------------------------------------------------

    @Test
    fun rawKeyPrefKeys_areDistinctPerDatabase() {
        val primary = DatabaseKeyManager.rawKeyPrefKeys("Mavo.db")
        val staging = DatabaseKeyManager.rawKeyPrefKeys(StagingDatabase.DB_NAME)
        val ops = DatabaseKeyManager.rawKeyPrefKeys(OpsDatabase.DB_NAME)
        val archive = DatabaseKeyManager.rawKeyPrefKeys("archive_2024-25.db")

        val allKeys = setOf(
            primary.first, primary.second, primary.third,
            staging.first, staging.second, staging.third,
            ops.first, ops.second, ops.third,
            archive.first, archive.second, archive.third
        )
        assertEquals("All 4 DBs must have distinct salt/wrapped/iv pref keys", 12, allKeys.size)
    }

    // ------------------------------------------------------------
    // 2. VaultCipher & EncryptedFileVault
    // ------------------------------------------------------------

    @Test
    fun vault_encryptsBlobOnDisk_andDecryptsIdenticalBytes_multiChunk() {
        // > 2 chunks (150 KiB)
        val original = ByteArray(150 * 1024).also { SecureRandom().nextBytes(it) }
        val ref = EncryptedFileVault.storeBytes(
            context = context,
            logicalPath = "logos/shop_logo.png",
            bytes = original,
            mimeType = "image/png"
        )
        assertTrue(EncryptedFileVault.isVaultToken(ref.token))
        assertEquals("shop_logo.png", EncryptedFileVault.displayName(ref.token))

        val blobFile = EncryptedFileVault.blobFileFor(context, "logos/shop_logo.png")
        assertTrue(blobFile.exists())
        assertTrue(VaultCipher.isEncryptedStream(blobFile))
        assertFalse(
            "Raw blob must not equal plaintext",
            blobFile.readBytes().contentEquals(original)
        )

        val roundTrip = EncryptedFileVault.readBytes(context, ref.token)
        assertNotNull(roundTrip)
        assertArrayEquals(original, roundTrip)

        val report = EncryptedFileVault.verifyIntegrity(context)
        assertEquals(1, report.totalBlobs)
        assertEquals(1, report.validBlobs)
        assertTrue(report.corruptedBlobs.isEmpty())
    }

    @Test
    fun vault_tamperedCiphertext_failsIntegrityCheck() {
        val original = "CONFIDENTIAL_RECEIPT_BYTES".toByteArray(Charsets.UTF_8)
        EncryptedFileVault.storeBytes(context, "receipts/r1.jpg", original)
        val blobFile = EncryptedFileVault.blobFileFor(context, "receipts/r1.jpg")
        val bytes = blobFile.readBytes()
        // Flip a byte inside the ciphertext payload
        bytes[bytes.size / 2] = (bytes[bytes.size / 2].toInt() xor 0xFF).toByte()
        blobFile.writeBytes(bytes)

        val report = EncryptedFileVault.verifyIntegrity(context)
        assertEquals(1, report.totalBlobs)
        assertEquals(0, report.validBlobs)
        assertEquals(1, report.corruptedBlobs.size)
    }

    @Test
    fun vault_legacyPlaintextFallback_andMigration() {
        val legacyDir = EncryptedFileVault.legacyAssetsDir(context).apply { mkdirs() }
        val legacyFile = File(legacyDir, "old_logo.png")
        val payload = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3, 4, 5)
        legacyFile.writeBytes(payload)

        // Transparent read before migration
        assertArrayEquals(payload, EncryptedFileVault.readBytes(context, legacyFile.absolutePath))

        // Migrate into vault
        val token = EncryptedFileVault.migrateLegacyFileIfNeeded(context, legacyFile.absolutePath)
        assertTrue(EncryptedFileVault.isVaultToken(token))
        assertFalse(
            "Legacy plaintext file should be deleted after verified migration",
            legacyFile.exists()
        )
        assertArrayEquals(payload, EncryptedFileVault.readBytes(context, token))
    }

    @Test
    fun invoicePdf_materializesVaultImages_andCleansTempFiles() {
        val logoBytes = byteArrayOf(1, 2, 3, 4, 5)
        val sigBytes = byteArrayOf(9, 8, 7, 6, 5)
        val logoRef = EncryptedFileVault.storeBytes(context, "logo.png", logoBytes)
        val sigRef = EncryptedFileVault.storeBytes(context, "sig.png", sigBytes)
        val profile = BusinessProfile(
            businessName = "Mavo Test",
            ownerName = "",
            address = "",
            city = "",
            state = "",
            pin = "",
            phone = "",
            email = "",
            gstin = "",
            pan = "",
            stateCode = "",
            bankName = "",
            accountNo = "",
            ifsc = "",
            logoPath = logoRef.token,
            signaturePath = sigRef.token
        )

        val materialized = InvoiceGenerator.materializeProfileImagesForRender(context, profile)
        val logoFile = File(materialized.logoPath!!)
        val sigFile = File(materialized.signaturePath!!)
        assertTrue(logoFile.exists())
        assertTrue(sigFile.exists())
        assertArrayEquals(logoBytes, logoFile.readBytes())
        assertArrayEquals(sigBytes, sigFile.readBytes())

        InvoiceGenerator.cleanupDecryptedRenderImages(context)
        assertFalse(logoFile.exists())
        assertFalse(sigFile.exists())
    }

    // ------------------------------------------------------------
    // 3. StagingDatabase & OpsDatabase (in-memory Room verification)
    // ------------------------------------------------------------

    @Test
    fun stagingDatabase_tracksBatchRowsAndPurgesAfterCommit() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, StagingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val batch = ImportBatchEntity(
                batchId = "batch-1",
                sourceFileName = "sales.csv",
                sourceSha256 = "abc123",
                format = "CSV",
                financialYearCode = "2026-27",
                status = ImportBatchStatus.VALIDATED,
                totalRows = 2,
                validRows = 1,
                errorRows = 1,
                createdAt = 1L,
                updatedAt = 2L
            )
            db.importBatchDao().upsert(batch)
            db.importRowDao().insertAll(
                listOf(
                    ImportRowEntity(
                        batchId = "batch-1",
                        sheetName = "Vouchers",
                        rowIndex = 0,
                        rawJson = "[\"INV-1\",\"100\"]",
                        status = ImportRowStatus.VALID
                    ),
                    ImportRowEntity(
                        batchId = "batch-1",
                        sheetName = "Vouchers",
                        rowIndex = 1,
                        rawJson = "[\"INV-2\",\"bad\"]",
                        validationError = "Invalid number",
                        status = ImportRowStatus.ERROR
                    )
                )
            )
            assertEquals(
                1,
                db.importRowDao().getRowsByStatus("batch-1", ImportRowStatus.VALID).size
            )
            assertEquals(
                1,
                db.importRowDao().getRowsByStatus("batch-1", ImportRowStatus.ERROR).size
            )

            db.importBatchDao().updateStatus("batch-1", ImportBatchStatus.COMMITTED, 1, 1, 3L)
            db.importRowDao().deleteForBatch("batch-1")
            assertEquals(
                ImportBatchStatus.COMMITTED,
                db.importBatchDao().getById("batch-1")?.status
            )
            assertEquals(0, db.importRowDao().getRowsForBatch("batch-1").size)
        } finally {
            db.close()
        }
    }

    @Test
    fun opsDatabase_ringBufferTrimsAndStoresBackupHistory() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, OpsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.backupHistoryDao().insert(
                BackupHistoryEntity(
                    direction = BackupDirection.EXPORT,
                    provider = BackupProvider.LOCAL_SAF,
                    bundleName = "Mavo_Backup.zip.enc",
                    bundleSha256 = "deadbeef",
                    sizeBytes = 1024L,
                    dbSchemaVersion = 18,
                    status = "SUCCESS"
                )
            )
            assertEquals(1, db.backupHistoryDao().listRecent().size)

            repeat(5) { idx ->
                db.opsEventDao().insert(
                    OpsEventEntity(
                        category = "TEST",
                        level = "INFO",
                        message = "event-$idx",
                        createdAt = idx.toLong()
                    )
                )
            }
            db.opsEventDao().trimToRingBuffer(maxRows = 3)
            assertEquals(3, db.opsEventDao().count())
        } finally {
            db.close()
        }
    }

    // ------------------------------------------------------------
    // 4. BackupBundleManager (MAVOENC2, MAVOENC1, tamper, fresh device, rollback)
    // ------------------------------------------------------------

    private fun fakeSqliteBytes(tag: String): ByteArray =
        ("SQLite format 3\u0000" + tag).toByteArray(Charsets.US_ASCII)

    @Test
    fun backupBundle_roundTripOnFreshDevice_reencryptsWithNewKey() {
        val logoBytes = "LOGO_DATA_DEVICE_A".toByteArray(Charsets.UTF_8)
        EncryptedFileVault.storeBytes(context, "logo.png", logoBytes)
        val bundleFile = File(context.cacheDir, "test_bundle.zip.enc")
        val dbFile = context.getDatabasePath("Mavo.db").apply { parentFile?.mkdirs() }
        val dbPayload = fakeSqliteBytes("DB_V18_DATA")
        dbFile.writeBytes(dbPayload)

        try {
            val export = BackupBundleManager.exportBundle(
                context = context,
                outputFile = bundleFile,
                password = "strong-password-123",
                includeOps = false,
                includeArchives = false,
                dbSnapshotProvider = { _, out -> out.writeBytes(dbPayload) }
            )
            assertTrue(BundleCrypto.isEncryptedFile(bundleFile))
            assertTrue(export.includedStores.contains("Mavo.db"))
            assertTrue(export.includedStores.contains("vault"))

            // Simulate fresh device with brand new Keystore-backed vault key & empty storage
            EncryptedFileVault.clearAllBlobs(context)
            dbFile.delete()
            EncryptedFileVault.testKeyProvider = { deviceBKey }

            val restore = BackupBundleManager.restoreBundle(
                context = context,
                backupFile = bundleFile,
                password = "strong-password-123",
                dbValidator = { true },
                dbInstaller = { _, src, tmp -> src.copyTo(tmp, overwrite = true) }
            )
            assertTrue("Restore should succeed: ${restore.errorMessage}", restore.success)
            assertEquals(1, restore.restoredVaultCount)
            assertArrayEquals(dbPayload, dbFile.readBytes())
            assertArrayEquals(logoBytes, EncryptedFileVault.readBytes(context, "vault://logo.png"))
        } finally {
            bundleFile.delete()
        }
    }

    @Test
    fun backupBundle_tamperedManifestOrZip_failsCleanly() {
        val plainZip = File(context.cacheDir, "tampered.zip")
        try {
            ZipOutputStream(FileOutputStream(plainZip)).use { zip ->
                val dbData = fakeSqliteBytes("OK")
                zip.putNextEntry(ZipEntry("Mavo.db"))
                zip.write(dbData)
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(BackupBundleManager.MANIFEST_NAME))
                zip.write(
                    """
                    {
                      "formatVersion": 2,
                      "dbSchemaVersion": 18,
                      "files": {
                        "Mavo.db": { "sizeBytes": ${dbData.size}, "sha256": "0000000000000000000000000000000000000000000000000000000000000000" }
                      }
                    }
                    """.trimIndent().toByteArray(Charsets.UTF_8)
                )
                zip.closeEntry()
            }
            val result = BackupBundleManager.restoreBundle(
                context = context,
                backupFile = plainZip,
                dbValidator = { true },
                dbInstaller = { _, src, tmp -> src.copyTo(tmp, overwrite = true) }
            )
            assertFalse(result.success)
            assertTrue(result.errorMessage.orEmpty().contains("Checksum", ignoreCase = true))
        } finally {
            plainZip.delete()
        }
    }

    @Test
    fun bundleCrypto_legacyV1_stillDecrypts() {
        val plain = "LEGACY_MAVOENC1_ZIP_BYTES".toByteArray(Charsets.UTF_8)
        val enc = ByteArrayOutputStream()
        BundleCrypto.encryptV1Legacy(plain.inputStream(), enc, "oldpass")
        val dec = ByteArrayOutputStream()
        assertTrue(BundleCrypto.decrypt(enc.toByteArray().inputStream(), dec, "oldpass"))
        assertArrayEquals(plain, dec.toByteArray())
        assertFalse(
            BundleCrypto.decrypt(
                enc.toByteArray().inputStream(),
                ByteArrayOutputStream(),
                "wrong"
            )
        )
    }

    @Test
    fun backupBundle_midRestoreFailure_rollsBackDbAndVault() {
        val originalDbPayload = fakeSqliteBytes("ORIGINAL_DB")
        val newDbPayload = fakeSqliteBytes("NEW_DB")
        val originalLogo = "ORIGINAL_LOGO".toByteArray(Charsets.UTF_8)
        val newLogo = "NEW_LOGO".toByteArray(Charsets.UTF_8)

        val dbFile = context.getDatabasePath("Mavo.db").apply { parentFile?.mkdirs() }
        val bundleFile = File(context.cacheDir, "rollback_test.zip.enc")

        try {
            // Prepare backup containing NEW_DB and NEW_LOGO
            EncryptedFileVault.storeBytes(context, "logo.png", newLogo)
            BackupBundleManager.exportBundle(
                context = context,
                outputFile = bundleFile,
                password = "pw",
                includeOps = false,
                includeArchives = false,
                dbSnapshotProvider = { _, out -> out.writeBytes(newDbPayload) }
            )

            // Reset live state to ORIGINAL_DB and ORIGINAL_LOGO
            EncryptedFileVault.clearAllBlobs(context)
            EncryptedFileVault.storeBytes(context, "logo.png", originalLogo)
            dbFile.writeBytes(originalDbPayload)

            // Simulate failure mid-restore
            BackupBundleManager.testFailAfterDbSwap = true
            val result = BackupBundleManager.restoreBundle(
                context = context,
                backupFile = bundleFile,
                password = "pw",
                dbValidator = { true },
                dbInstaller = { _, src, tmp -> src.copyTo(tmp, overwrite = true) }
            )
            assertFalse(result.success)
            assertArrayEquals("DB must roll back", originalDbPayload, dbFile.readBytes())
            assertArrayEquals(
                "Vault must roll back",
                originalLogo,
                EncryptedFileVault.readBytes(context, "vault://logo.png")
            )
        } finally {
            BackupBundleManager.testFailAfterDbSwap = false
            bundleFile.delete()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun cloudTransportStub_rejectsUnencryptedBundle() {
        val plainZip = File(context.cacheDir, "plain_test.zip")
        plainZip.writeBytes("PK\u0003\u0004dummy".toByteArray(Charsets.ISO_8859_1))
        try {
            GoogleDriveAppDataTransportStub.requireEncryptedForCloud(plainZip)
        } finally {
            plainZip.delete()
        }
    }
}
