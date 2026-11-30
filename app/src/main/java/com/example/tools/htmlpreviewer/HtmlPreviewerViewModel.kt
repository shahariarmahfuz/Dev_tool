package com.example.tools.htmlpreviewer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.registry.ToolIds
import com.example.core.storage.WorkspaceStorage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkspaceShellState(
    val activeToolId: String = ToolIds.HTML_PREVIEWER,
    val darkMode: Boolean = false
)

class HtmlPreviewerViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = WorkspaceStorage(application.applicationContext)

    private val _shellState = MutableStateFlow(WorkspaceShellState())
    val shellState: StateFlow<WorkspaceShellState> = _shellState.asStateFlow()

    private val _uiState = MutableStateFlow(HtmlPreviewerUiState())
    val uiState: StateFlow<HtmlPreviewerUiState> = _uiState.asStateFlow()

    private var saveHtmlJob: Job? = null
    private var clearStatusJob: Job? = null

    init {
        hydrateFromStorage()
    }

    private fun hydrateFromStorage() {
        viewModelScope.launch {
            val saved = storage.workspaceData.first()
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

            _uiState.update {
                it.copy(
                    htmlCode = restoredHtml,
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
        _uiState.update {
            it.copy(
                htmlCode = newHtml,
                loadedFileName = if (newHtml.isEmpty()) null else it.loadedFileName
            )
        }
        scheduleHtmlAutoSave(newHtml)
    }

    fun pasteHtml(clipboardText: String?, pastedMessage: String, emptyMessage: String) {
        if (clipboardText.isNullOrBlank()) {
            showTransientStatus(emptyMessage)
            return
        }
        _uiState.update {
            it.copy(
                htmlCode = clipboardText,
                loadedFileName = null
            )
        }
        persistHtmlImmediately(clipboardText)
        showTransientStatus(pastedMessage)
    }

    fun clearHtml(clearedMessage: String) {
        _uiState.update {
            it.copy(
                htmlCode = "",
                loadedFileName = null
            )
        }
        persistHtmlImmediately("")
        showTransientStatus(clearedMessage)
    }

    fun loadSampleHtml(sampleMessage: String) {
        val sample = SampleHtml.DEFAULT_RESPONSIVE_PAGE
        _uiState.update {
            it.copy(
                htmlCode = sample,
                loadedFileName = null
            )
        }
        persistHtmlImmediately(sample)
        showTransientStatus(sampleMessage)
    }

    fun importHtmlFile(fileName: String, content: String, statusMessage: String) {
        _uiState.update {
            it.copy(
                htmlCode = content,
                loadedFileName = fileName
            )
        }
        persistHtmlImmediately(content)
        showTransientStatus(statusMessage)
    }

    fun showStatus(message: String) {
        showTransientStatus(message)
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

    private fun detectMatchingPreset(width: Int, height: Int): DevicePreset {
        return when {
            (width == 390 && height == 844) || (width == 844 && height == 390) -> DevicePreset.PHONE
            (width == 768 && height == 1024) || (width == 1024 && height == 768) -> DevicePreset.TABLET
            (width == 1440 && height == 900) || (width == 900 && height == 1440) -> DevicePreset.DESKTOP
            else -> DevicePreset.CUSTOM
        }
    }

    private fun scheduleHtmlAutoSave(html: String) {
        saveHtmlJob?.cancel()
        saveHtmlJob = viewModelScope.launch {
            delay(320)
            storage.saveHtmlCode(html)
        }
    }

    private fun persistHtmlImmediately(html: String) {
        saveHtmlJob?.cancel()
        viewModelScope.launch {
            storage.saveHtmlCode(html)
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
}
