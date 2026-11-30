package com.example.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

private val Context.workspaceSettingsStore: DataStore<Preferences> by preferencesDataStore(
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
 * 100% client-side local persistence engineered for large HTML documents:
 * - Active HTML draft is stored as a plain UTF-8 file (`draft.html`) inside `context.filesDir`
 *   using atomic file writes on [Dispatchers.IO] — avoiding DataStore/SharedPreferences bloat
 *   and Android's 1 MB Binder TransactionTooLargeException limits.
 * - Lightweight workspace preferences (dark mode, viewport preset, dimensions) remain in DataStore.
 */
class WorkspaceStorage(private val context: Context) {

    private object Keys {
        val LEGACY_HTML_CODE = stringPreferencesKey("html_previewer_code")
        val DARK_MODE = booleanPreferencesKey("workspace_dark_mode")
        val PRESET_NAME = stringPreferencesKey("viewport_preset")
        val CUSTOM_WIDTH = intPreferencesKey("viewport_custom_width")
        val CUSTOM_HEIGHT = intPreferencesKey("viewport_custom_height")
        val IS_LANDSCAPE = booleanPreferencesKey("viewport_is_landscape")
        val IS_ZOOM_100 = booleanPreferencesKey("viewport_zoom_actual")
    }

    private val draftFile: File
        get() = File(context.filesDir, DRAFT_FILE_NAME)

    private val draftTempFile: File
        get() = File(context.filesDir, "$DRAFT_FILE_NAME.tmp")

    suspend fun loadWorkspaceData(): PersistedWorkspaceData = withContext(Dispatchers.IO) {
        val prefs = runCatching { context.workspaceSettingsStore.data.first() }.getOrNull()

        var htmlFromDisk: String? = readDraftFileInternal()

        // One-time migration from legacy DataStore key to file-based draft.html
        val legacyHtml = prefs?.get(Keys.LEGACY_HTML_CODE)
        if (legacyHtml != null) {
            if (htmlFromDisk == null) {
                htmlFromDisk = legacyHtml
                writeDraftFileInternal(legacyHtml)
            }
            runCatching {
                context.workspaceSettingsStore.edit { it.remove(Keys.LEGACY_HTML_CODE) }
            }
        }

        PersistedWorkspaceData(
            htmlCode = htmlFromDisk,
            darkMode = prefs?.get(Keys.DARK_MODE) ?: false,
            presetName = prefs?.get(Keys.PRESET_NAME),
            customWidth = prefs?.get(Keys.CUSTOM_WIDTH),
            customHeight = prefs?.get(Keys.CUSTOM_HEIGHT),
            isLandscape = prefs?.get(Keys.IS_LANDSCAPE) ?: false,
            isZoomActual100 = prefs?.get(Keys.IS_ZOOM_100) ?: false
        )
    }

    suspend fun saveHtmlDraft(html: String) = withContext(Dispatchers.IO) {
        writeDraftFileInternal(html)
    }

    suspend fun saveDarkMode(enabled: Boolean) {
        runCatching {
            context.workspaceSettingsStore.edit { prefs ->
                prefs[Keys.DARK_MODE] = enabled
            }
        }
    }

    suspend fun saveViewportConfig(
        presetName: String,
        width: Int,
        height: Int,
        isLandscape: Boolean,
        isZoomActual100: Boolean
    ) {
        runCatching {
            context.workspaceSettingsStore.edit { prefs ->
                prefs[Keys.PRESET_NAME] = presetName
                prefs[Keys.CUSTOM_WIDTH] = width
                prefs[Keys.CUSTOM_HEIGHT] = height
                prefs[Keys.IS_LANDSCAPE] = isLandscape
                prefs[Keys.IS_ZOOM_100] = isZoomActual100
            }
        }
    }

    private fun readDraftFileInternal(): String? {
        return runCatching {
            val file = draftFile
            if (!file.exists() || !file.isFile) return null
            if (file.length() > MAX_DRAFT_BYTES) return null
            file.readText(Charsets.UTF_8)
        }.getOrNull()
    }

    private fun writeDraftFileInternal(html: String) {
        runCatching {
            val tmp = draftTempFile
            val target = draftFile
            tmp.writeText(html, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(html, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    companion object {
        private const val DRAFT_FILE_NAME = "draft.html"
        private const val MAX_DRAFT_BYTES = 10L * 1024L * 1024L // 10 MB safety ceiling
    }
}
