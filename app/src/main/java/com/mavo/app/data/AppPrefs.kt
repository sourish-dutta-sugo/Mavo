package com.mavo.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "mavo_prefs")

private fun Context.safePreferencesFlow(): Flow<Preferences> =
    dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

object AppPreferences {
    private val fyLastCheckedDateKey = stringPreferencesKey("fy_last_checked_date")
    private val lastSeenChangelogVersionKey = stringPreferencesKey("last_seen_changelog_version")
    private val appLockPinKey = stringPreferencesKey("app_lock_pin_hash")
    private val onlineLookupConsentKey = booleanPreferencesKey("online_lookup_consent")

    suspend fun getFyLastCheckedDate(context: Context): LocalDate? =
        context.safePreferencesFlow().first()[fyLastCheckedDateKey]?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        }

    suspend fun setFyLastCheckedDate(context: Context, date: LocalDate) {
        context.dataStore.edit { prefs ->
            prefs[fyLastCheckedDateKey] = date.toString()
        }
    }

    suspend fun getLastSeenChangelogVersion(context: Context): String? =
        context.safePreferencesFlow().first()[lastSeenChangelogVersionKey]

    suspend fun setLastSeenChangelogVersion(context: Context, version: String) {
        context.dataStore.edit { prefs ->
            prefs[lastSeenChangelogVersionKey] = version
        }
    }

    suspend fun getAppLockPinHash(context: Context): String? =
        context.safePreferencesFlow().first()[appLockPinKey]?.takeIf { it.isNotBlank() }

    suspend fun setAppLockPinHash(context: Context, pinHash: String?) {
        context.dataStore.edit { prefs ->
            if (pinHash.isNullOrBlank()) prefs.remove(appLockPinKey)
            else prefs[appLockPinKey] = pinHash
        }
    }

    suspend fun getOnlineLookupConsent(context: Context): Boolean =
        context.safePreferencesFlow().first()[onlineLookupConsentKey] == true

    suspend fun setOnlineLookupConsent(context: Context, granted: Boolean) {
        context.dataStore.edit { prefs -> prefs[onlineLookupConsentKey] = granted }
    }

    /** Legacy single-round hash, kept only to verify (and upgrade) old installs. */
    fun hashPin(pin: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("mavo_pin_v1:${pin.trim()}".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private const val PBKDF2_ITERATIONS = 100_000
    private const val PBKDF2_KEY_BITS = 256
    private const val PIN_SALT_BYTES = 16

    fun newPinHash(pin: String): String {
        val salt = ByteArray(PIN_SALT_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        return hashPinWithSalt(pin, salt, PBKDF2_ITERATIONS)
    }

    fun hashPinWithSalt(pin: String, salt: ByteArray, iterations: Int): String {
        val spec = javax.crypto.spec.PBEKeySpec(
            pin.trim().toCharArray(),
            salt,
            iterations,
            PBKDF2_KEY_BITS
        )
        val hash = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec).encoded
        return "pbkdf2\$$iterations\$${salt.toHexString()}\$${hash.toHexString()}"
    }

    fun verifyPin(pin: String, stored: String): Boolean {
        if (!stored.startsWith("pbkdf2$")) {
            return java.security.MessageDigest.isEqual(
                hashPin(pin).toByteArray(Charsets.UTF_8),
                stored.toByteArray(Charsets.UTF_8)
            )
        }
        val parts = stored.split("$")
        if (parts.size != 4) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations !in 1..1_000_000) return false
        val salt = parts[2].fromHexString() ?: return false
        val expected = parts[3].fromHexString() ?: return false
        val recomputed = hashPinWithSalt(pin, salt, iterations).split("$")[3].fromHexString()
            ?: return false
        return java.security.MessageDigest.isEqual(recomputed, expected)
    }

    suspend fun setAppLockPin(context: Context, pin: String) {
        setAppLockPinHash(context, newPinHash(pin))
    }

    /** Returns true when [pin] matches; upgrades a legacy hash in place on success. */
    suspend fun verifyAppLockPin(context: Context, pin: String): Boolean {
        val stored = getAppLockPinHash(context) ?: return false
        val matches = verifyPin(pin, stored)
        if (matches && !stored.startsWith("pbkdf2$")) {
            setAppLockPinHash(context, newPinHash(pin))
        }
        return matches
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    private fun String.fromHexString(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { index ->
                ((Character.digit(this[2 * index], 16) shl 4) +
                        Character.digit(this[2 * index + 1], 16)).toByte()
            }
        } catch (e: Exception) {
            null
        }
    }
}

data class ChangelogData(
    val version: String,
    val changes: List<String>,
    val history: List<ChangelogEntry>
)

data class ChangelogEntry(
    val version: String,
    val changes: List<String>
)

object ChangelogLoader {
    fun load(context: Context): ChangelogData? = runCatching {
        val raw = context.assets.open("changelog.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val historyArray = root.optJSONArray("history")
        val history = buildList {
            if (historyArray != null) {
                for (index in 0 until historyArray.length()) {
                    val entry = historyArray.optJSONObject(index) ?: continue
                    val changes = buildList {
                        val changesArray = entry.optJSONArray("changes")
                        if (changesArray != null) {
                            for (changeIndex in 0 until changesArray.length()) {
                                add(changesArray.optString(changeIndex))
                            }
                        }
                    }.filter { it.isNotBlank() }

                    add(
                        ChangelogEntry(
                            version = entry.optString("version"),
                            changes = changes
                        )
                    )
                }
            }
        }.filter { it.version.isNotBlank() || it.changes.isNotEmpty() }

        val latestEntry = history.firstOrNull()
        val fallbackChanges = buildList {
            val changesArray = root.optJSONArray("changes")
            if (changesArray != null) {
                for (index in 0 until changesArray.length()) {
                    add(changesArray.optString(index))
                }
            }
        }.filter { it.isNotBlank() }

        ChangelogData(
            version = latestEntry?.version ?: root.optString("version"),
            changes = latestEntry?.changes ?: fallbackChanges,
            history = if (history.isNotEmpty()) {
                history
            } else {
                listOf(
                    ChangelogEntry(
                        version = root.optString("version"),
                        changes = fallbackChanges
                    )
                ).filter { it.version.isNotBlank() || it.changes.isNotEmpty() }
            }
        )
    }.getOrNull()
}
