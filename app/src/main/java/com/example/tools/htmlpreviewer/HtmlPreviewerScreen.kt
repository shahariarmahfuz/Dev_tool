package com.example.tools.htmlpreviewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DevKitTheme

@Composable
fun HtmlPreviewerScreen(
    state: HtmlPreviewerUiState,
    isDarkTheme: Boolean,
    supportsSplit: Boolean,
    onHtmlChange: (String) -> Unit,
    onPaste: (String?, String, String) -> Unit,
    onClear: (String) -> Unit,
    onLoadSample: (String) -> Unit,
    onImportFile: (String, String, String) -> Unit,
    onFileError: (String) -> Unit,
    onSelectPreset: (DevicePreset) -> Unit,
    onToggleOrientation: () -> Unit,
    onWidthTextChange: (String) -> Unit,
    onHeightTextChange: (String) -> Unit,
    onCommitDimensions: () -> Unit,
    onWidthSliderChange: (Int) -> Unit,
    onWidthSliderFinished: () -> Unit,
    onZoomModeChange: (ZoomMode) -> Unit,
    onToggleToolbarExpanded: () -> Unit,
    onRefresh: () -> Unit,
    onMetricsChanged: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val sampleLoadedMsg = stringResource(R.string.status_sample_loaded)
    val effectiveMode = if (!supportsSplit && state.mode == WorkspaceMode.SPLIT) {
        WorkspaceMode.PREVIEW
    } else {
        state.mode
    }

    when (effectiveMode) {
        WorkspaceMode.CODE -> {
            CodeEditorView(
                state = state,
                onHtmlChange = onHtmlChange,
                onPaste = onPaste,
                onClear = onClear,
                onLoadSample = onLoadSample,
                onImportFile = onImportFile,
                onFileError = onFileError,
                modifier = modifier
            )
        }

        WorkspaceMode.PREVIEW -> {
            PreviewPane(
                state = state,
                isDarkTheme = isDarkTheme,
                onSelectPreset = onSelectPreset,
                onToggleOrientation = onToggleOrientation,
                onWidthTextChange = onWidthTextChange,
                onHeightTextChange = onHeightTextChange,
                onCommitDimensions = onCommitDimensions,
                onWidthSliderChange = onWidthSliderChange,
                onWidthSliderFinished = onWidthSliderFinished,
                onZoomModeChange = onZoomModeChange,
                onToggleToolbarExpanded = onToggleToolbarExpanded,
                onRefresh = onRefresh,
                onMetricsChanged = onMetricsChanged,
                onLoadSample = { onLoadSample(sampleLoadedMsg) },
                modifier = modifier
            )
        }

        WorkspaceMode.SPLIT -> {
            Row(
                modifier = modifier
                    .fillMaxSize()
                    .background(palette.canvas)
            ) {
                CodeEditorView(
                    state = state,
                    onHtmlChange = onHtmlChange,
                    onPaste = onPaste,
                    onClear = onClear,
                    onLoadSample = onLoadSample,
                    onImportFile = onImportFile,
                    onFileError = onFileError,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                )

                VerticalDivider(thickness = 1.dp, color = palette.border)

                PreviewPane(
                    state = state,
                    isDarkTheme = isDarkTheme,
                    onSelectPreset = onSelectPreset,
                    onToggleOrientation = onToggleOrientation,
                    onWidthTextChange = onWidthTextChange,
                    onHeightTextChange = onHeightTextChange,
                    onCommitDimensions = onCommitDimensions,
                    onWidthSliderChange = onWidthSliderChange,
                    onWidthSliderFinished = onWidthSliderFinished,
                    onZoomModeChange = onZoomModeChange,
                    onToggleToolbarExpanded = onToggleToolbarExpanded,
                    onRefresh = onRefresh,
                    onMetricsChanged = onMetricsChanged,
                    onLoadSample = { onLoadSample(sampleLoadedMsg) },
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun PreviewPane(
    state: HtmlPreviewerUiState,
    isDarkTheme: Boolean,
    onSelectPreset: (DevicePreset) -> Unit,
    onToggleOrientation: () -> Unit,
    onWidthTextChange: (String) -> Unit,
    onHeightTextChange: (String) -> Unit,
    onCommitDimensions: () -> Unit,
    onWidthSliderChange: (Int) -> Unit,
    onWidthSliderFinished: () -> Unit,
    onZoomModeChange: (ZoomMode) -> Unit,
    onToggleToolbarExpanded: () -> Unit,
    onRefresh: () -> Unit,
    onMetricsChanged: (Int, Int, Int) -> Unit,
    onLoadSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        ViewportControlBar(
            state = state,
            onSelectPreset = onSelectPreset,
            onToggleOrientation = onToggleOrientation,
            onWidthTextChange = onWidthTextChange,
            onHeightTextChange = onHeightTextChange,
            onCommitDimensions = onCommitDimensions,
            onWidthSliderChange = onWidthSliderChange,
            onWidthSliderFinished = onWidthSliderFinished,
            onZoomModeChange = onZoomModeChange,
            onToggleExpanded = onToggleToolbarExpanded,
            onRefresh = onRefresh
        )

        ScaledPreviewStage(
            state = state,
            isDarkTheme = isDarkTheme,
            onMetricsChanged = onMetricsChanged,
            onLoadSample = onLoadSample,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}
