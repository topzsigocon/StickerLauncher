package com.stickerlauncher.feature.appdrawer

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.appDrawerDataStore by preferencesDataStore(name = "app_drawer_settings")

/** User-owned App Drawer preferences persisted transactionally with Preferences DataStore. */
class AppDrawerPreferences(context: Context) {
    private val dataStore = context.applicationContext.appDrawerDataStore

    val settings: Flow<AppDrawerSettings> = dataStore.data.map { prefs ->
        AppDrawerSettings(
            hiddenPackages = prefs[HIDDEN_PACKAGES].orEmpty(),
            recentActivityIds = decodeStringList(prefs[RECENT_ACTIVITY_IDS]),
            gridColumns = (prefs[GRID_COLUMNS] ?: DEFAULT_GRID_COLUMNS).coerceIn(3, 7),
            iconSizeDp = (prefs[ICON_SIZE_DP] ?: DEFAULT_ICON_SIZE_DP).coerceIn(40, 88),
            showLabels = prefs[SHOW_LABELS] ?: true,
            layoutStyle = AppDrawerLayoutStyle.fromStoredValue(prefs[LAYOUT_STYLE])
        )
    }

    suspend fun setHidden(packageName: String, hidden: Boolean) {
        dataStore.edit { prefs ->
            val updated = prefs[HIDDEN_PACKAGES].orEmpty().toMutableSet()
            if (hidden) updated += packageName else updated -= packageName
            prefs[HIDDEN_PACKAGES] = updated
        }
    }

    suspend fun recordLaunch(stableId: String) {
        dataStore.edit { prefs ->
            val updated = decodeStringList(prefs[RECENT_ACTIVITY_IDS])
                .filterNot { it == stableId }
                .toMutableList()
            updated.add(0, stableId)
            prefs[RECENT_ACTIVITY_IDS] = JSONArray(updated.take(MAX_RECENT_APPS)).toString()
        }
    }

    suspend fun updateGridColumns(value: Int) {
        dataStore.edit { it[GRID_COLUMNS] = value.coerceIn(3, 7) }
    }

    suspend fun updateIconSize(value: Int) {
        dataStore.edit { it[ICON_SIZE_DP] = value.coerceIn(40, 88) }
    }

    suspend fun updateShowLabels(value: Boolean) {
        dataStore.edit { it[SHOW_LABELS] = value }
    }

    suspend fun updateLayoutStyle(value: AppDrawerLayoutStyle) {
        dataStore.edit { it[LAYOUT_STYLE] = value.name }
    }

    suspend fun removeUninstalledPackages(installedPackages: Set<String>) {
        dataStore.edit { prefs ->
            prefs[HIDDEN_PACKAGES] = prefs[HIDDEN_PACKAGES].orEmpty().intersect(installedPackages)
            val validRecent = decodeStringList(prefs[RECENT_ACTIVITY_IDS])
                .filter { stableId -> stableId.substringBefore('/') in installedPackages }
            prefs[RECENT_ACTIVITY_IDS] = JSONArray(validRecent).toString()
        }
    }

    private fun decodeStringList(raw: String?): List<String> = runCatching {
        if (raw.isNullOrBlank()) emptyList() else {
            val json = JSONArray(raw)
            List(json.length()) { index -> json.getString(index) }
        }
    }.getOrDefault(emptyList())

    private companion object {
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val RECENT_ACTIVITY_IDS = stringPreferencesKey("recent_activity_ids")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val LAYOUT_STYLE = stringPreferencesKey("layout_style")
        const val DEFAULT_GRID_COLUMNS = 4
        const val DEFAULT_ICON_SIZE_DP = 56
        const val MAX_RECENT_APPS = 12
    }
}

private fun decodeStringList(raw: String?): List<String> = runCatching {
    if (raw.isNullOrBlank()) emptyList() else {
        val json = JSONArray(raw)
        List(json.length()) { index -> json.getString(index) }
    }
}.getOrDefault(emptyList())

data class AppDrawerSettings(
    val hiddenPackages: Set<String> = emptySet(),
    val recentActivityIds: List<String> = emptyList(),
    val gridColumns: Int = 4,
    val iconSizeDp: Int = 56,
    val showLabels: Boolean = true,
    val layoutStyle: AppDrawerLayoutStyle = AppDrawerLayoutStyle.STICKER_CARDS
)

enum class AppDrawerLayoutStyle {
    STICKER_CARDS,
    CLEAN_GRID,
    COMPACT_COLLECTION;

    companion object {
        fun fromStoredValue(value: String?): AppDrawerLayoutStyle =
            entries.firstOrNull { it.name == value } ?: STICKER_CARDS
    }
}
