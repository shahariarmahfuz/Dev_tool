package com.example.tools.htmlpreviewer

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.registry.ToolIds
import com.example.core.storage.WorkspaceStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class WorkspaceShellState(
    val activeToolId: String = ToolIds.HTML_PREVIEWER,
    val darkMode: Boolean = false
)

class HtmlPreviewerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val storage = WorkspaceStorage(appContext)

    private val _shellState = MutableStateFlow(WorkspaceShellState())
    val shellState: StateFlow<WorkspaceShellState> = _shellState.asStateFlow()

    // Active HTML text lives strictly in ViewModel memory (never in SavedStateHandle or Bundles)
    private val _uiState = MutableStateFlow(HtmlPreviewerUiState())
    val uiState: StateFlow<HtmlPreviewerUiState> = _uiState.asStateFlow()

    private var saveDraftJob: Job? = null
    private var metricsJob: Job? = null
    private var clearStatusJob: Job? = null

    init {
        hydrateFromStorage()
    }

    private fun hydrateFromStorage() {
        viewModelScope.launch {
            val saved = storage.loadWorkspaceData()
            _shellState.update { it.copy(darkMode = saved.darkMode) }

            val restoredPreset = saved.presetName
                ?.let { name -> DevicePreset.entries.firstOrNull { it.name == name } }
                ?: DevicePreset.PHONE

            val restoredWidth = (saved.customWidth ?: restoredPreset.defaultWidth ?: 390)
                .coerceIn(HtmlPreviewerUiState.MIN_DIMENSION, HtmlPreviewerUiState.MAX_DIMENSION)
            val restoredHeight = (saved.customHeight ?: restoredPreset.defaultHeight ?: 844)
                .coerceIn(HtmlPreviewerUiState.MIN_DIMENSION, HtmlPreviewerUiState.MAX_DIMENSION)

            val restoredZoom = if (saved.isZoomActual100) ZoomMode.ACTUAL_100 else ZoomMode.FIT
            val restoredHtml = saved.htmlCode ?: SampleHtml.DEFAULT_RESPONSIVE_PAGE
            val lineCount = withContext(Dispatchers.Default) { countLinesFast(restoredHtml) }

            _uiState.update {
                it.copy(
                    htmlCode = restoredHtml,
                    lineCount = lineCount,
                    charCount = restoredHtml.length,
                    isFastMode = restoredHtml.length > HtmlCssJsHighlighter.FAST_MODE_CHAR_THRESHOLD,
                    preset = restoredPreset,
                    viewportWidth = restoredWidth,
                    viewportHeight = restoredHeight,
                    widthInputText = restoredWidth.toString(),
                    heightInputText = restoredHeight.toString(),
                    zoomMode = restoredZoom,
                    isHydrated = true
                )
            }
        }
    }

    fun selectTool(toolId: String) {
        _shellState.update { it.copy(activeToolId = toolId) }
    }

    fun toggleDarkMode() {
        val next = !_shellState.value.darkMode
        _shellState.update { it.copy(darkMode = next) }
        viewModelScope.launch {
            storage.saveDarkMode(next)
        }
    }

    fun setMode(mode: WorkspaceMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun updateHtml(newHtml: String) {
        val fastMode = newHtml.length > HtmlCssJsHighlighter.FAST_MODE_CHAR_THRESHOLD
        _uiState.update {
            it.copy(
                htmlCode = newHtml,
                charCount = newHtml.length,
                isFastMode = fastMode,
                isSavingDraft = true,
                loadedFileName = if (newHtml.isEmpty()) null else it.loadedFileName
            )
        }
        scheduleAsyncLineCount(newHtml, debounceMs = 120L)
        scheduleDraftAutoSave(newHtml)
    }

    fun pasteFromSystemClipboard() {
        viewModelScope.launch {
            val result = runCatching {
                val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = cm?.primaryClip
                if (clip == null || clip.itemCount <= 0) {
                    null
                } else {
                    val item = clip.getItemAt(0)
                    withContext(Dispatchers.IO) {
                        val text = item.coerceToText(appContext)?.toString()
                        if (text != null && text.length > MAX_PASTE_CHARS) {
                            throw IllegalStateException("CLIPBOARD_TOO_LARGE")
                        }
                        text
                    }
                }
            }

            result.onFailure { error ->
                val msg = if (error.message == "CLIPBOARD_TOO_LARGE") {
                    appContext.getString(R.string.status_file_too_large)
                } else {
                    appContext.getString(R.string.status_clipboard_error)
                }
                showSnackbar(msg)
                showTransientStatus(msg)
                return@launch
            }

            val clipboardText = result.getOrNull()
            if (clipboardText.isNullOrBlank()) {
                val emptyMsg = appContext.getString(R.string.status_clipboard_empty)
                showTransientStatus(emptyMsg)
                return@launch
            }

            applyDocumentReplacement(
                newHtml = clipboardText,
                fileName = null,
                statusMessage = appContext.getString(R.string.status_pasted)
            )
        }
    }

    fun importHtmlUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingFile = true,
                    statusMessage = appContext.getString(R.string.status_loading_file)
                )
            }

            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveDisplayName(uri) ?: "document.html"
                    val text = readUriWithSizeLimit(uri, MAX_IMPORT_BYTES)
                    fileName to text
                }
            }

            _uiState.update { it.copy(isLoadingFile = false) }

            outcome.onSuccess { (fileName, content) ->
                val loadedMsg = appContext.getString(R.string.status_file_loaded, fileName)
                applyDocumentReplacement(
                    newHtml = content,
                    fileName = fileName,
                    statusMessage = loadedMsg
                )
            }.onFailure { error ->
                val msg = if (error is FileTooLargeException) {
                    appContext.getString(R.string.status_file_too_large)
                } else {
                    appContext.getString(R.string.status_file_error)
                }
                showSnackbar(msg)
                showTransientStatus(msg)
            }
        }
    }

    fun clearHtml() {
        applyDocumentReplacement(
            newHtml = "",
            fileName = null,
            statusMessage = appContext.getString(R.string.status_cleared)
        )
    }

    fun loadSampleHtml() {
        applyDocumentReplacement(
            newHtml = SampleHtml.DEFAULT_RESPONSIVE_PAGE,
            fileName = null,
            statusMessage = appContext.getString(R.string.status_sample_loaded)
        )
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun selectPreset(preset: DevicePreset) {
        _uiState.update { current ->
            when (preset) {
                DevicePreset.NATIVE -> current.copy(
                    preset = DevicePreset.NATIVE,
                    zoomMode = ZoomMode.FIT
                )
                DevicePreset.PHONE,
                DevicePreset.TABLET,
                DevicePreset.DESKTOP -> {
                    val w = preset.defaultWidth ?: current.viewportWidth
                    val h = preset.defaultHeight ?: current.viewportHeight
                    current.copy(
                        preset = preset,
                        viewportWidth = w,
                        viewportHeight = h,
                        widthInputText = w.toString(),
                        heightInputText = h.toString()
                    )
                }
                DevicePreset.CUSTOM -> current.copy(preset = DevicePreset.CUSTOM)
            }
        }
        persistViewportConfig()
    }

    fun toggleOrientation() {
        _uiState.update { current ->
            if (current.isNative) return@update current
            val nextWidth = current.viewportHeight
            val nextHeight = current.viewportWidth
            current.copy(
                viewportWidth = nextWidth,
                viewportHeight = nextHeight,
                widthInputText = nextWidth.toString(),
                heightInputText = nextHeight.toString(),
                preset = detectMatchingPreset(nextWidth, nextHeight)
            )
        }
        persistViewportConfig()
    }

    fun onWidthTextChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(4)
        val parsed = filtered.toIntOrNull()
        _uiState.update { current ->
            if (parsed != null && parsed in HtmlPreviewerUiState.MIN_DIMENSION..HtmlPreviewerUiState.MAX_DIMENSION) {
                current.copy(
                    widthInputText = filtered,
                    viewportWidth = parsed,
                    preset = detectMatchingPreset(parsed, current.viewportHeight)
                )
            } else {
                current.copy(widthInputText = filtered)
            }
        }
        if (parsed != null && parsed in HtmlPreviewerUiState.MIN_DIMENSION..HtmlPreviewerUiState.MAX_DIMENSION) {
            persistViewportConfig()
        }
    }

    fun onHeightTextChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(4)
        val parsed = filtered.toIntOrNull()
        _uiState.update { current ->
            if (parsed != null && parsed in HtmlPreviewerUiState.MIN_DIMENSION..HtmlPreviewerUiState.MAX_DIMENSION) {
                current.copy(
                    heightInputText = filtered,
                    viewportHeight = parsed,
                    preset = detectMatchingPreset(current.viewportWidth, parsed)
                )
            } else {
                current.copy(heightInputText = filtered)
            }
        }
        if (parsed != null && parsed in HtmlPreviewerUiState.MIN_DIMENSION..HtmlPreviewerUiState.MAX_DIMENSION) {
            persistViewportConfig()
        }
    }

    fun commitDimensionInputs() {
        _uiState.update { current ->
            val clampedW = (current.widthInputText.toIntOrNull() ?: current.viewportWidth)
                .coerceIn(HtmlPreviewerUiState.MIN_DIMENSION, HtmlPreviewerUiState.MAX_DIMENSION)
            val clampedH = (current.heightInputText.toIntOrNull() ?: current.viewportHeight)
                .coerceIn(HtmlPreviewerUiState.MIN_DIMENSION, HtmlPreviewerUiState.MAX_DIMENSION)
            current.copy(
                viewportWidth = clampedW,
                viewportHeight = clampedH,
                widthInputText = clampedW.toString(),
                heightInputText = clampedH.toString(),
                preset = if (current.isNative) DevicePreset.NATIVE else detectMatchingPreset(clampedW, clampedH)
            )
        }
        persistViewportConfig()
    }

    fun scrubWidthSlider(widthPx: Int) {
        val clamped = widthPx.coerceIn(
            HtmlPreviewerUiState.SLIDER_MIN_WIDTH,
            HtmlPreviewerUiState.SLIDER_MAX_WIDTH
        )
        _uiState.update { current ->
            val targetHeight = if (current.isNative) 900 else current.viewportHeight
            current.copy(
                viewportWidth = clamped,
                viewportHeight = targetHeight,
                widthInputText = clamped.toString(),
                heightInputText = targetHeight.toString(),
                preset = detectMatchingPreset(clamped, targetHeight)
            )
        }
    }

    fun onWidthSliderFinished() {
        persistViewportConfig()
    }

    fun setZoomMode(zoomMode: ZoomMode) {
        _uiState.update { it.copy(zoomMode = zoomMode) }
        persistViewportConfig()
    }

    fun toggleToolbarExpanded() {
        _uiState.update { it.copy(isToolbarExpanded = !it.isToolbarExpanded) }
    }

    fun triggerRefresh() {
        _uiState.update { it.copy(refreshToken = it.refreshToken + 1) }
    }

    fun updateStageMetrics(width: Int, height: Int, scalePercent: Int) {
        _uiState.update { current ->
            if (current.metrics.renderedWidth == width &&
                current.metrics.renderedHeight == height &&
                current.metrics.scalePercent == scalePercent
            ) {
                current
            } else {
                current.copy(
                    metrics = ViewportMetrics(
                        renderedWidth = width,
                        renderedHeight = height,
                        scalePercent = scalePercent
                    )
                )
            }
        }
    }

    private fun applyDocumentReplacement(
        newHtml: String,
        fileName: String?,
        statusMessage: String
    ) {
        val fastMode = newHtml.length > HtmlCssJsHighlighter.FAST_MODE_CHAR_THRESHOLD
        _uiState.update {
            it.copy(
                htmlCode = newHtml,
                charCount = newHtml.length,
                isFastMode = fastMode,
                isSavingDraft = true,
                loadedFileName = fileName
            )
        }
        scheduleAsyncLineCount(newHtml, debounceMs = 0L)
        persistDraftImmediately(newHtml)
        showTransientStatus(statusMessage)
    }

    private fun scheduleAsyncLineCount(html: String, debounceMs: Long) {
        metricsJob?.cancel()
        metricsJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val lines = withContext(Dispatchers.Default) { countLinesFast(html) }
            _uiState.update { current ->
                if (current.htmlCode === html || current.charCount == html.length) {
                    current.copy(lineCount = lines)
                } else {
                    current
                }
            }
        }
    }

    private fun scheduleDraftAutoSave(html: String) {
        saveDraftJob?.cancel()
        saveDraftJob = viewModelScope.launch {
            delay(DRAFT_AUTOSAVE_DEBOUNCE_MS)
            storage.saveHtmlDraft(html)
            _uiState.update { it.copy(isSavingDraft = false) }
        }
    }

    private fun persistDraftImmediately(html: String) {
        saveDraftJob?.cancel()
        saveDraftJob = viewModelScope.launch {
            storage.saveHtmlDraft(html)
            _uiState.update { it.copy(isSavingDraft = false) }
        }
    }

    private fun persistViewportConfig() {
        val state = _uiState.value
        viewModelScope.launch {
            storage.saveViewportConfig(
                presetName = state.preset.name,
                width = state.viewportWidth,
                height = state.viewportHeight,
                isLandscape = state.isLandscape,
                isZoomActual100 = state.zoomMode == ZoomMode.ACTUAL_100
            )
        }
    }

    private fun showTransientStatus(message: String) {
        clearStatusJob?.cancel()
        _uiState.update { it.copy(statusMessage = message) }
        clearStatusJob = viewModelScope.launch {
            delay(2600)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    private fun showSnackbar(message: String) {
        _uiState.update {
            it.copy(
                snackbarEventId = it.snackbarEventId + 1L,
                snackbarMessage = message
            )
        }
    }

    private fun detectMatchingPreset(width: Int, height: Int): DevicePreset {
        return when {
            (width == 390 && height == 844) || (width == 844 && height == 390) -> DevicePreset.PHONE
            (width == 768 && height == 1024) || (width == 1024 && height == 768) -> DevicePreset.TABLET
            (width == 1440 && height == 900) || (width == 900 && height == 1440) -> DevicePreset.DESKTOP
            else -> DevicePreset.CUSTOM
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) cursor.getString(index) else null
                    } else {
                        null
                    }
                }
        }.getOrNull()
    }

    private fun readUriWithSizeLimit(uri: Uri, maxBytes: Int): String {
        val stream = appContext.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open stream")
        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw FileTooLargeException()
                }
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

    private fun countLinesFast(text: String): Int {
        if (text.isEmpty()) return 0
        var count = 1
        for (i in text.indices) {
            if (text[i] == '\n') count++
        }
        return count
    }

    private class FileTooLargeException : Exception("File exceeds limit")

    companion object {
        private const val DRAFT_AUTOSAVE_DEBOUNCE_MS = 600L
        private const val MAX_IMPORT_BYTES = 8 * 1024 * 1024 // 8 MB
        private const val MAX_PASTE_CHARS = 5 * 1024 * 1024 // 5M chars
    }
}
