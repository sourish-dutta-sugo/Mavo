package com.mavo.app.data.storage

import android.content.Context
import com.mavo.app.data.DatabaseKeyManager
import com.mavo.app.data.toLowerHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class VaultBlobRef(
    val token: String,
    val blobId: String,
    val logicalPath: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String
)

data class VaultIntegrityReport(
    val totalBlobs: Int,
    val validBlobs: Int,
    val corruptedBlobs: List<String>
)

/**
 * Chunked AES-256-GCM streaming cipher for vault blobs and large files.
 * Header: `MAVOVLT1` (8B) + chunkSize (4B big-endian).
 * Chunks: iv (12B) + cipherLen (4B BE) + ciphertext + tag (16B).
 * EOF sentinel: iv (12B zero) + cipherLen (0). Truncation fails decryption.
 */
object VaultCipher {
    private val MAGIC = "MAVOVLT1".toByteArray(Charsets.US_ASCII)
    const val DEFAULT_CHUNK_SIZE = 64 * 1024
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun isEncryptedStream(file: File): Boolean = try {
        file.exists() && file.length() >= MAGIC.size && FileInputStream(file).use { input ->
            val header = ByteArray(MAGIC.size)
            input.read(header) == MAGIC.size && header.contentEquals(MAGIC)
        }
    } catch (_: Exception) {
        false
    }

    /** Encrypts [input] to [output], returning `(plaintextSizeBytes, plaintextSha256Hex)`. */
    fun encryptStream(
        input: InputStream,
        output: OutputStream,
        key: SecretKey,
        chunkSize: Int = DEFAULT_CHUNK_SIZE
    ): Pair<Long, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        val random = SecureRandom()
        val dataOut = DataOutputStream(output)
        dataOut.write(MAGIC)
        dataOut.writeInt(chunkSize)

        val buf = ByteArray(chunkSize)
        var totalPlain = 0L
        var chunkIndex = 0L
        while (true) {
            val read = readUpTo(input, buf)
            if (read <= 0) break
            digest.update(buf, 0, read)
            totalPlain += read

            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(chunkAad(chunkIndex))
            val encrypted = cipher.doFinal(buf, 0, read)

            dataOut.write(iv)
            dataOut.writeInt(encrypted.size)
            dataOut.write(encrypted)
            chunkIndex++
        }
        // End sentinel: 12 zero bytes + length 0 + chunkIndex bound tag-free marker
        dataOut.write(ByteArray(IV_BYTES))
        dataOut.writeInt(0)
        dataOut.flush()
        return totalPlain to digest.digest().toLowerHex()
    }

    /** Decrypts [input] to [output], returning `(plaintextSizeBytes, plaintextSha256Hex)`. */
    fun decryptStream(
        input: InputStream,
        output: OutputStream,
        key: SecretKey
    ): Pair<Long, String> {
        val dataIn = DataInputStream(input)
        val magic = ByteArray(MAGIC.size)
        dataIn.readFully(magic)
        if (!magic.contentEquals(MAGIC)) {
            throw IOException("Invalid encrypted vault header.")
        }
        val chunkSize = dataIn.readInt()
        if (chunkSize <= 0 || chunkSize > 16 * 1024 * 1024) {
            throw IOException("Invalid encrypted vault chunk size: $chunkSize")
        }

        val digest = MessageDigest.getInstance("SHA-256")
        var totalPlain = 0L
        var chunkIndex = 0L
        while (true) {
            val iv = ByteArray(IV_BYTES)
            dataIn.readFully(iv)
            val cipherLen = dataIn.readInt()
            if (cipherLen == 0) {
                break
            }
            if (cipherLen < 16 || cipherLen > chunkSize + 64) {
                throw IOException("Invalid encrypted vault chunk length: $cipherLen")
            }
            val encrypted = ByteArray(cipherLen)
            dataIn.readFully(encrypted)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(chunkAad(chunkIndex))
            val plain = cipher.doFinal(encrypted)
            digest.update(plain)
            totalPlain += plain.size
            output.write(plain)
            plain.fill(0)
            chunkIndex++
        }
        output.flush()
        return totalPlain to digest.digest().toLowerHex()
    }

    private fun chunkAad(index: Long): ByteArray =
        ByteBuffer.allocate(8).putLong(index).array()

    private fun readUpTo(input: InputStream, buf: ByteArray): Int {
        var offset = 0
        while (offset < buf.size) {
            val n = input.read(buf, offset, buf.size - offset)
            if (n < 0) return if (offset == 0) -1 else offset
            offset += n
        }
        return offset
    }
}

/**
 * Encrypted file vault ("cabinet") stored under `filesDir/vault/blobs/`.
 *
 * Uses a dedicated 256-bit AES data key wrapped by Android Keystore in
 * `mavo_security_prefs` (separate from the SQLCipher database passphrase).
 * Transparently reads legacy plaintext files under `filesDir/Mavo/` and
 * supports lazy migration to `vault://<relative-path>` tokens.
 */
object EncryptedFileVault {
    const val VAULT_URI_PREFIX = "vault://"
    private const val PREFS_NAME = "mavo_security_prefs"
    private const val KEY_VAULT_WRAPPED = "vault_data_key_wrapped"
    private const val KEY_VAULT_IV = "vault_data_key_iv"
    private const val VAULT_DIR_NAME = "vault"
    private const val BLOBS_DIR_NAME = "blobs"
    private const val LEGACY_DIR_NAME = "Mavo"
    private const val KEY_BYTES = 32

    private val keyLock = Any()

    @Volatile
    internal var testKeyProvider: ((Context) -> SecretKey)? = null

    fun vaultDir(context: Context): File = File(context.filesDir, VAULT_DIR_NAME)

    fun blobsDir(context: Context): File =
        File(vaultDir(context), BLOBS_DIR_NAME).apply { if (!exists()) mkdirs() }

    fun legacyAssetsDir(context: Context): File = File(context.filesDir, LEGACY_DIR_NAME)

    fun isVaultToken(pathOrToken: String?): Boolean =
        !pathOrToken.isNullOrBlank() && pathOrToken.startsWith(VAULT_URI_PREFIX)

    fun normalizeLogicalPath(raw: String): String {
        val stripped = raw.removePrefix(VAULT_URI_PREFIX)
            .replace('\\', '/')
            .trimStart('/')
        require(stripped.isNotBlank() && !stripped.contains("..")) {
            "Invalid vault logical path: $raw"
        }
        return stripped
    }

    fun blobIdFor(logicalPath: String): String {
        val normalized = normalizeLogicalPath(logicalPath)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.toLowerHex()
    }

    fun blobFileFor(context: Context, logicalPath: String): File =
        File(blobsDir(context), "${blobIdFor(logicalPath)}.enc")

    fun displayName(pathOrToken: String?): String {
        if (pathOrToken.isNullOrBlank()) return ""
        return pathOrToken.removePrefix(VAULT_URI_PREFIX)
            .replace('\\', '/')
            .substringAfterLast('/')
    }

    /** Returns the Keystore-wrapped 256-bit vault data key (separate from SQLCipher passphrase). */
    fun getOrCreateVaultKey(context: Context): SecretKey {
        testKeyProvider?.let { return it(context) }
        val appContext = context.applicationContext
        return synchronized(keyLock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val wrapped = prefs.getString(KEY_VAULT_WRAPPED, null)
            val iv = prefs.getString(KEY_VAULT_IV, null)
            if (!wrapped.isNullOrBlank() && !iv.isNullOrBlank()) {
                val raw = DatabaseKeyManager.unwrapWithMasterKey(appContext, wrapped, iv)
                return@synchronized try {
                    SecretKeySpec(raw.copyOf(), "AES")
                } finally {
                    raw.fill(0)
                }
            }
            val raw = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
            val (wrappedB64, ivB64) = DatabaseKeyManager.wrapWithMasterKey(appContext, raw)
            val saved = prefs.edit()
                .putString(KEY_VAULT_WRAPPED, wrappedB64)
                .putString(KEY_VAULT_IV, ivB64)
                .commit()
            if (!saved) {
                raw.fill(0)
                throw IOException("Failed to persist wrapped vault key.")
            }
            try {
                SecretKeySpec(raw.copyOf(), "AES")
            } finally {
                raw.fill(0)
            }
        }
    }

    /**
     * Encrypts [input] into `filesDir/vault/blobs/<blobId>.enc` atomically
     * (`.tmp` + `flush()` + `fd.sync()` + `renameTo`) and returns metadata.
     */
    fun store(
        context: Context,
        logicalPath: String,
        input: InputStream,
        originalName: String = displayName(logicalPath),
        mimeType: String = "application/octet-stream"
    ): VaultBlobRef {
        val normalized = normalizeLogicalPath(logicalPath)
        val blobId = blobIdFor(normalized)
        val dir = blobsDir(context)
        val destFile = File(dir, "$blobId.enc")
        val tmpFile = File(dir, "$blobId.enc.tmp")
        val key = getOrCreateVaultKey(context)

        val (sizeBytes, sha256) = try {
            FileOutputStream(tmpFile).use { fos ->
                val result = VaultCipher.encryptStream(input, fos, key)
                fos.flush()
                fos.fd.sync()
                result
            }
        } catch (e: Exception) {
            tmpFile.delete()
            throw e
        }
        if (destFile.exists()) destFile.delete()
        if (!tmpFile.renameTo(destFile)) {
            tmpFile.copyTo(destFile, overwrite = true)
            tmpFile.delete()
        }
        // Store logical path sidecar only as encrypted metadata? Actually we keep
        // the mapping in vault_index inside mavo_ops.db, and keep a tiny encrypted
        // manifest sidecar so BackupBundleManager can export portable relative paths
        // even if mavo_ops.db was cleared/corrupted.
        saveLogicalPathMapping(
            context,
            blobId,
            normalized,
            originalName,
            mimeType,
            sizeBytes,
            sha256
        )

        return VaultBlobRef(
            token = "$VAULT_URI_PREFIX$normalized",
            blobId = blobId,
            logicalPath = normalized,
            originalName = originalName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            sha256 = sha256
        )
    }

    fun storeBytes(
        context: Context,
        logicalPath: String,
        bytes: ByteArray,
        originalName: String = displayName(logicalPath),
        mimeType: String = "application/octet-stream"
    ): VaultBlobRef = store(context, logicalPath, bytes.inputStream(), originalName, mimeType)

    fun exists(context: Context, pathOrToken: String?): Boolean {
        if (pathOrToken.isNullOrBlank()) return false
        if (isVaultToken(pathOrToken)) {
            val normalized =
                runCatching { normalizeLogicalPath(pathOrToken) }.getOrNull() ?: return false
            return blobFileFor(context, normalized).exists() || File(legacyAssetsDir(context), normalized).exists()
        }
        val clean = pathOrToken.removePrefix("file://")
        return File(clean).exists()
    }

    /** Reads decrypted bytes for either a `vault://` token or a legacy plaintext file path. */
    fun readBytes(context: Context, pathOrToken: String?): ByteArray? {
        if (pathOrToken.isNullOrBlank()) return null
        return try {
            val out = ByteArrayOutputStream()
            val ok = decryptToStream(context, pathOrToken, out)
            if (ok) out.toByteArray() else null
        } catch (_: Exception) {
            null
        }
    }

    /** Decrypts a `vault://` blob or reads a legacy plaintext file into [output]. */
    fun decryptToStream(
        context: Context,
        pathOrToken: String?,
        output: OutputStream
    ): Boolean {
        if (pathOrToken.isNullOrBlank()) return false
        if (isVaultToken(pathOrToken)) {
            val normalized = normalizeLogicalPath(pathOrToken)
            val blob = blobFileFor(context, normalized)
            if (blob.exists()) {
                val key = getOrCreateVaultKey(context)
                FileInputStream(blob).use { input ->
                    VaultCipher.decryptStream(input, output, key)
                }
                return true
            }
            val legacy = File(legacyAssetsDir(context), normalized)
            if (legacy.exists()) {
                FileInputStream(legacy).use { input -> input.copyTo(output) }
                return true
            }
            return false
        }
        val file = File(pathOrToken.removePrefix("file://"))
        if (!file.exists()) return false
        FileInputStream(file).use { input -> input.copyTo(output) }
        return true
    }

    /**
     * Decrypts [pathOrToken] into `cacheDir/<cacheSubDir>/<fileName>` so WebView/PDF
     * renderers can read it via `file://`. Caller must call [cleanupCacheDir] after render.
     */
    fun materializeToCacheFile(
        context: Context,
        pathOrToken: String?,
        cacheSubDir: String = "mavo-invoice-render",
        fileNameHint: String? = null
    ): File? {
        if (pathOrToken.isNullOrBlank()) return null
        if (!isVaultToken(pathOrToken)) {
            val direct = File(pathOrToken.removePrefix("file://"))
            return direct.takeIf { it.exists() }
        }
        val normalized =
            runCatching { normalizeLogicalPath(pathOrToken) }.getOrNull() ?: return null
        val renderDir = File(context.cacheDir, cacheSubDir).apply { if (!exists()) mkdirs() }
        val ext = displayName(normalized).substringAfterLast('.', "").takeIf { it.isNotBlank() }
        val safeName = (fileNameHint ?: "blob_${blobIdFor(normalized).take(12)}") +
                if (ext != null && (fileNameHint == null || !fileNameHint.endsWith(".$ext"))) ".$ext" else ""
        val target = File(renderDir, safeName)
        return try {
            val tmp = File(renderDir, "$safeName.tmp")
            val ok = FileOutputStream(tmp).use { fos ->
                val decrypted = decryptToStream(context, pathOrToken, fos)
                fos.flush()
                decrypted
            }
            if (!ok) {
                tmp.delete()
                return null
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target
        } catch (_: Exception) {
            target.delete()
            null
        }
    }

    fun cleanupCacheDir(context: Context, cacheSubDir: String = "mavo-invoice-render") {
        val renderDir = File(context.cacheDir, cacheSubDir)
        if (renderDir.exists()) renderDir.deleteRecursively()
    }

    fun delete(context: Context, pathOrToken: String?): Boolean {
        if (pathOrToken.isNullOrBlank()) return false
        if (isVaultToken(pathOrToken)) {
            val normalized =
                runCatching { normalizeLogicalPath(pathOrToken) }.getOrNull() ?: return false
            val blobId = blobIdFor(normalized)
            val blobDeleted = File(blobsDir(context), "$blobId.enc").delete()
            File(blobsDir(context), "$blobId.meta").delete()
            val legacyDeleted = File(legacyAssetsDir(context), normalized).delete()
            return blobDeleted || legacyDeleted
        }
        return File(pathOrToken.removePrefix("file://")).delete()
    }

    /**
     * If [pathOrToken] points to an existing plaintext file under `filesDir/Mavo/`,
     * encrypts it into the vault, verifies SHA-256 readback, removes the plaintext file,
     * and returns the new `vault://<relative-path>` token.
     */
    fun migrateLegacyFileIfNeeded(context: Context, pathOrToken: String?): String? {
        if (pathOrToken.isNullOrBlank()) return null
        if (isVaultToken(pathOrToken)) return pathOrToken
        val file = File(pathOrToken.removePrefix("file://"))
        val legacyRoot = legacyAssetsDir(context).canonicalPath + File.separator
        if (!file.exists()) return pathOrToken
        if (!file.canonicalPath.startsWith(legacyRoot)) return pathOrToken

        val relative = file.canonicalPath.removePrefix(legacyRoot).replace(File.separatorChar, '/')
        val ref = FileInputStream(file).use { input ->
            store(context, relative, input, originalName = file.name)
        }
        val verifyOut = ByteArrayOutputStream()
        val verifiedSha = try {
            val ok = decryptToStream(context, ref.token, verifyOut)
            if (!ok) null else sha256Hex(verifyOut.toByteArray())
        } catch (_: Exception) {
            null
        }
        if (verifiedSha == ref.sha256) {
            file.delete()
        }
        return ref.token
    }

    /** Lists every stored vault entry using encrypted `.meta` sidecars + legacy fallback files. */
    fun listEntries(context: Context): List<VaultBlobRef> {
        val result = mutableListOf<VaultBlobRef>()
        val seenPaths = mutableSetOf<String>()
        val dir = blobsDir(context)
        val key = getOrCreateVaultKey(context)
        dir.listFiles { f -> f.isFile && f.extension == "meta" }?.forEach { metaFile ->
            runCatching {
                val out = ByteArrayOutputStream()
                FileInputStream(metaFile).use { input ->
                    VaultCipher.decryptStream(
                        input,
                        out,
                        key
                    )
                }
                val lines = out.toString(Charsets.UTF_8.name()).lines()
                if (lines.size >= 6) {
                    val blobId = lines[0]
                    val logicalPath = lines[1]
                    val originalName = lines[2]
                    val mimeType = lines[3]
                    val sizeBytes = lines[4].toLongOrNull() ?: 0L
                    val sha256 = lines[5]
                    if (File(dir, "$blobId.enc").exists()) {
                        seenPaths += logicalPath
                        result += VaultBlobRef(
                            token = "$VAULT_URI_PREFIX$logicalPath",
                            blobId = blobId,
                            logicalPath = logicalPath,
                            originalName = originalName,
                            mimeType = mimeType,
                            sizeBytes = sizeBytes,
                            sha256 = sha256
                        )
                    }
                }
            }
        }
        val legacyDir = legacyAssetsDir(context)
        if (legacyDir.exists()) {
            val prefix = legacyDir.absolutePath.trimEnd(File.separatorChar) + File.separatorChar
            legacyDir.walkTopDown().filter { it.isFile }.forEach { f ->
                val rel = f.absolutePath.removePrefix(prefix).replace(File.separatorChar, '/')
                if (rel !in seenPaths) {
                    val sha = FileInputStream(f).use { sha256Hex(it) }
                    result += VaultBlobRef(
                        token = f.absolutePath,
                        blobId = blobIdFor(rel),
                        logicalPath = rel,
                        originalName = f.name,
                        mimeType = "application/octet-stream",
                        sizeBytes = f.length(),
                        sha256 = sha
                    )
                }
            }
        }
        return result
    }

    /** Verifies every encrypted blob in `filesDir/vault/blobs/` decrypts cleanly. */
    fun verifyIntegrity(context: Context): VaultIntegrityReport {
        val dir = blobsDir(context)
        val encFiles = dir.listFiles { f -> f.isFile && f.extension == "enc" }.orEmpty()
        val key = getOrCreateVaultKey(context)
        var valid = 0
        val corrupted = mutableListOf<String>()
        val sink = object : OutputStream() {
            override fun write(b: Int) {}
            override fun write(b: ByteArray, off: Int, len: Int) {}
        }
        for (file in encFiles) {
            val ok = runCatching {
                FileInputStream(file).use { input -> VaultCipher.decryptStream(input, sink, key) }
                true
            }.getOrDefault(false)
            if (ok) valid++ else corrupted += file.name
        }
        return VaultIntegrityReport(
            totalBlobs = encFiles.size,
            validBlobs = valid,
            corruptedBlobs = corrupted
        )
    }

    /** Clears all vault blobs and metadata (used during atomic restore swap). */
    fun clearAllBlobs(context: Context) {
        val dir = blobsDir(context)
        if (dir.exists()) dir.deleteRecursively()
        dir.mkdirs()
    }

    private fun saveLogicalPathMapping(
        context: Context,
        blobId: String,
        logicalPath: String,
        originalName: String,
        mimeType: String,
        sizeBytes: Long,
        sha256: String
    ) {
        val dir = blobsDir(context)
        val metaFile = File(dir, "$blobId.meta")
        val tmpFile = File(dir, "$blobId.meta.tmp")
        val key = getOrCreateVaultKey(context)
        val payload =
            listOf(blobId, logicalPath, originalName, mimeType, sizeBytes.toString(), sha256)
                .joinToString("\n")
                .toByteArray(Charsets.UTF_8)
        try {
            FileOutputStream(tmpFile).use { fos ->
                VaultCipher.encryptStream(payload.inputStream(), fos, key)
                fos.flush()
                fos.fd.sync()
            }
            if (metaFile.exists()) metaFile.delete()
            if (!tmpFile.renameTo(metaFile)) {
                tmpFile.copyTo(metaFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (_: Exception) {
            tmpFile.delete()
        }
    }

    suspend fun indexIntoOpsDatabase(
        context: Context,
        ref: VaultBlobRef,
        legacyPlaintext: Boolean = false
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                OpsDatabase.getDatabase(context).vaultIndexDao().upsert(
                    VaultIndexEntity(
                        blobId = ref.blobId,
                        logicalPath = ref.logicalPath,
                        originalName = ref.originalName,
                        mimeType = ref.mimeType,
                        sizeBytes = ref.sizeBytes,
                        sha256 = ref.sha256,
                        createdAt = System.currentTimeMillis(),
                        lastVerifiedAt = System.currentTimeMillis(),
                        legacyPlaintext = legacyPlaintext
                    )
                )
            }
        }
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toLowerHex()

    fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            digest.update(buf, 0, n)
        }
        return digest.digest().toLowerHex()
    }
}
