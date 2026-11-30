package com.example.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.registry.ToolIds
import com.example.core.registry.ToolRegistry
import com.example.tools.htmlpreviewer.HtmlPreviewerScreen
import com.example.tools.htmlpreviewer.HtmlPreviewerViewModel
import com.example.ui.theme.DevKitTheme
import kotlinx.coroutines.launch

@Composable
fun AppShell(
    viewModel: HtmlPreviewerViewModel
) {
    val shellState by viewModel.shellState.collectAsStateWithLifecycle()
    val htmlState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = DevKitTheme.palette

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val activeTool = ToolRegistry.findById(shellState.activeToolId)

    LaunchedEffect(htmlState.snackbarEventId) {
        val message = htmlState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = palette.inkPrimary.copy(alpha = 0.28f),
        drawerContent = {
            WorkspaceDrawerContent(
                activeToolId = shellState.activeToolId,
                onSelectTool = { toolId ->
                    viewModel.selectTool(toolId)
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
        ) {
            val supportsSplit = maxWidth >= 720.dp

            Scaffold(
                containerColor = palette.canvas,
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(6.dp),
                            containerColor = palette.activeFill,
                            contentColor = palette.onActiveFill,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                        )
                    }
                },
                topBar = {
                    TopNavBar(
                        toolTitle = activeTool.name,
                        mode = htmlState.mode,
                        supportsSplit = supportsSplit,
                        darkMode = shellState.darkMode,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onModeSelect = viewModel::setMode,
                        onToggleDarkMode = viewModel::toggleDarkMode
                    )
                }
            ) { innerPadding ->
                // Extensible tool host: add new tool composables here as ToolRegistry grows
                when (shellState.activeToolId) {
                    ToolIds.HTML_PREVIEWER -> {
                        HtmlPreviewerScreen(
                            state = htmlState,
                            isDarkTheme = shellState.darkMode,
                            supportsSplit = supportsSplit,
                            onHtmlChange = viewModel::updateHtml,
                            onPasteClipboard = viewModel::pasteFromSystemClipboard,
                            onClear = viewModel::clearHtml,
                            onLoadSample = viewModel::loadSampleHtml,
                            onImportUri = viewModel::importHtmlUri,
                            onSelectPreset = viewModel::selectPreset,
                            onToggleOrientation = viewModel::toggleOrientation,
                            onWidthTextChange = viewModel::onWidthTextChanged,
                            onHeightTextChange = viewModel::onHeightTextChanged,
                            onCommitDimensions = viewModel::commitDimensionInputs,
                            onWidthSliderChange = viewModel::scrubWidthSlider,
                            onWidthSliderFinished = viewModel::onWidthSliderFinished,
                            onZoomModeChange = viewModel::setZoomMode,
                            onToggleToolbarExpanded = viewModel::toggleToolbarExpanded,
                            onRefresh = viewModel::triggerRefresh,
                            onMetricsChanged = viewModel::updateStageMetrics,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
