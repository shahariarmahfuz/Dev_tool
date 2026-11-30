package com.example.tools.htmlpreviewer

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DevKitTheme

@Composable
fun HtmlPreviewerScreen(
    state: HtmlPreviewerUiState,
    isDarkTheme: Boolean,
    supportsSplit: Boolean,
    onHtmlChange: (String) -> Unit,
    onPasteClipboard: () -> Unit,
    onClear: () -> Unit,
    onLoadSample: () -> Unit,
    onImportUri: (Uri) -> Unit,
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
    val effectiveMode = if (!supportsSplit && state.mode == WorkspaceMode.SPLIT) {
        WorkspaceMode.PREVIEW
    } else {
        state.mode
    }

    when (effectiveMode) {
        // Lazy preview rendering: WebView is completely unmounted while editing in Code mode
        WorkspaceMode.CODE -> {
            CodeEditorView(
                state = state,
                onHtmlChange = onHtmlChange,
                onPasteClipboard = onPasteClipboard,
                onClear = onClear,
                onLoadSample = onLoadSample,
                onImportUri = onImportUri,
                modifier = modifier
            )
        }

        WorkspaceMode.PREVIEW -> {
            PreviewPane(
                state = state,
                isDarkTheme = isDarkTheme,
                isSplitMode = false,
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
                onLoadSample = onLoadSample,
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
                    onPasteClipboard = onPasteClipboard,
                    onClear = onClear,
                    onLoadSample = onLoadSample,
                    onImportUri = onImportUri,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                )

                VerticalDivider(thickness = 1.dp, color = palette.border)

                PreviewPane(
                    state = state,
                    isDarkTheme = isDarkTheme,
                    isSplitMode = true,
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
                    onLoadSample = onLoadSample,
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
    isSplitMode: Boolean,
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
            isSplitMode = isSplitMode,
            onMetricsChanged = onMetricsChanged,
            onLoadSample = onLoadSample,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}
