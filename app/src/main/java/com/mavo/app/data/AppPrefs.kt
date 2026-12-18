package com.mavo.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "mavo_prefs")

object AppPreferences {
    private val fyLastCheckedDateKey = stringPreferencesKey("fy_last_checked_date")
    private val lastSeenChangelogVersionKey = stringPreferencesKey("last_seen_changelog_version")

    suspend fun getFyLastCheckedDate(context: Context): LocalDate? =
        context.dataStore.data.first()[fyLastCheckedDateKey]?.let(LocalDate::parse)

    suspend fun setFyLastCheckedDate(context: Context, date: LocalDate) {
        context.dataStore.edit { prefs ->
            prefs[fyLastCheckedDateKey] = date.toString()
        }
    }

    suspend fun getLastSeenChangelogVersion(context: Context): String? =
        context.dataStore.data.first()[lastSeenChangelogVersionKey]

    suspend fun setLastSeenChangelogVersion(context: Context, version: String) {
        context.dataStore.edit { prefs ->
            prefs[lastSeenChangelogVersionKey] = version
        }
    }
}

data class ChangelogData(
    val version: String,
    val showOnce: Boolean,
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
            showOnce = root.optBoolean("show_once", true),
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
