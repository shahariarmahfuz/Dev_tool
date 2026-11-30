package com.example.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workspaceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "devkit_workspace_storage"
)

data class PersistedWorkspaceData(
    val htmlCode: String?,
    val darkMode: Boolean,
    val presetName: String?,
    val customWidth: Int?,
    val customHeight: Int?,
    val isLandscape: Boolean,
    val isZoomActual100: Boolean
)

/**
 * 100% client-side local persistence (Android DataStore equivalent of browser localStorage)
 * so closing or restarting the app never loses the user's HTML code or workspace settings.
 */
class WorkspaceStorage(private val context: Context) {

    private object Keys {
        val HTML_CODE = stringPreferencesKey("html_previewer_code")
        val DARK_MODE = booleanPreferencesKey("workspace_dark_mode")
        val PRESET_NAME = stringPreferencesKey("viewport_preset")
        val CUSTOM_WIDTH = intPreferencesKey("viewport_custom_width")
        val CUSTOM_HEIGHT = intPreferencesKey("viewport_custom_height")
        val IS_LANDSCAPE = booleanPreferencesKey("viewport_is_landscape")
        val IS_ZOOM_100 = booleanPreferencesKey("viewport_zoom_actual")
    }

    val workspaceData: Flow<PersistedWorkspaceData> = context.workspaceDataStore.data.map { prefs ->
        PersistedWorkspaceData(
            htmlCode = prefs[Keys.HTML_CODE],
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            presetName = prefs[Keys.PRESET_NAME],
            customWidth = prefs[Keys.CUSTOM_WIDTH],
            customHeight = prefs[Keys.CUSTOM_HEIGHT],
            isLandscape = prefs[Keys.IS_LANDSCAPE] ?: false,
            isZoomActual100 = prefs[Keys.IS_ZOOM_100] ?: false
        )
    }

    suspend fun saveHtmlCode(html: String) {
        context.workspaceDataStore.edit { prefs ->
            prefs[Keys.HTML_CODE] = html
        }
    }

    suspend fun saveDarkMode(enabled: Boolean) {
        context.workspaceDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun saveViewportConfig(
        presetName: String,
        width: Int,
        height: Int,
        isLandscape: Boolean,
        isZoomActual100: Boolean
    ) {
        context.workspaceDataStore.edit { prefs ->
            prefs[Keys.PRESET_NAME] = presetName
            prefs[Keys.CUSTOM_WIDTH] = width
            prefs[Keys.CUSTOM_HEIGHT] = height
            prefs[Keys.IS_LANDSCAPE] = isLandscape
            prefs[Keys.IS_ZOOM_100] = isZoomActual100
        }
    }
}
