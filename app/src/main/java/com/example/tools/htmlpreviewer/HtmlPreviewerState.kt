package com.example.tools.htmlpreviewer

enum class WorkspaceMode {
    CODE,
    SPLIT,
    PREVIEW
}

enum class DevicePreset(
    val label: String,
    val defaultWidth: Int?,
    val defaultHeight: Int?
) {
    NATIVE("Native", null, null),
    PHONE("Phone", 390, 844),
    TABLET("Tablet", 768, 1024),
    DESKTOP("PC", 1440, 900),
    CUSTOM("Custom", null, null)
}

enum class ZoomMode {
    FIT,
    ACTUAL_100
}

data class ViewportMetrics(
    val renderedWidth: Int = 390,
    val renderedHeight: Int = 844,
    val scalePercent: Int = 100
)

data class HtmlPreviewerUiState(
    val htmlCode: String = SampleHtml.DEFAULT_RESPONSIVE_PAGE,
    val lineCount: Int = 0,
    val charCount: Int = SampleHtml.DEFAULT_RESPONSIVE_PAGE.length,
    val isFastMode: Boolean = false,
    val isSavingDraft: Boolean = false,
    val isLoadingFile: Boolean = false,
    val mode: WorkspaceMode = WorkspaceMode.PREVIEW,
    val preset: DevicePreset = DevicePreset.PHONE,
    val viewportWidth: Int = 390,
    val viewportHeight: Int = 844,
    val widthInputText: String = "390",
    val heightInputText: String = "844",
    val zoomMode: ZoomMode = ZoomMode.FIT,
    val isToolbarExpanded: Boolean = true,
    val refreshToken: Int = 0,
    val metrics: ViewportMetrics = ViewportMetrics(390, 844, 100),
    val loadedFileName: String? = null,
    val statusMessage: String? = null,
    val snackbarEventId: Long = 0L,
    val snackbarMessage: String? = null,
    val isHydrated: Boolean = false
) {
    val isNative: Boolean
        get() = preset == DevicePreset.NATIVE

    val isLandscape: Boolean
        get() = viewportWidth > viewportHeight

    val sliderWidth: Float
        get() = viewportWidth.coerceIn(SLIDER_MIN_WIDTH, SLIDER_MAX_WIDTH).toFloat()

    companion object {
        const val MIN_DIMENSION = 240
        const val MAX_DIMENSION = 3840
        const val SLIDER_MIN_WIDTH = 320
        const val SLIDER_MAX_WIDTH = 1920
    }
}
