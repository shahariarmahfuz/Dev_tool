package com.example.tools.htmlpreviewer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.WrapText
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DevKitMonoText
import com.example.ui.theme.DevKitTheme

@Composable
fun CodeEditorView(
    state: HtmlPreviewerUiState,
    onHtmlChange: (String) -> Unit,
    onPaste: (String?, String, String) -> Unit,
    onClear: (String) -> Unit,
    onLoadSample: (String) -> Unit,
    onImportFile: (fileName: String, content: String, status: String) -> Unit,
    onFileError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val pastedMsg = stringResource(R.string.status_pasted)
    val clipboardEmptyMsg = stringResource(R.string.status_clipboard_empty)
    val clearedMsg = stringResource(R.string.status_cleared)
    val sampleLoadedMsg = stringResource(R.string.status_sample_loaded)
    val fileErrorMsg = stringResource(R.string.status_file_error)

    var softWrapEnabled by rememberSaveable { mutableStateOf(true) }

    // Zero-permission Storage Access Framework file picker for local .html/.htm files
    val htmlFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val fileName = resolveDisplayName(context, uri) ?: "document.html"
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
                val status = context.getString(R.string.status_file_loaded, fileName)
                onImportFile(fileName, content, status)
            }.onFailure {
                onFileError(fileErrorMsg)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .imePadding()
    ) {
        // Editor utility strip (Paste, Upload .html, Sample, Clear, Soft Wrap toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorActionButton(
                label = stringResource(R.string.action_paste),
                icon = Icons.Outlined.ContentPaste,
                onClick = {
                    val clipText = clipboard.getText()?.text
                    onPaste(clipText, pastedMsg, clipboardEmptyMsg)
                },
                modifier = Modifier.testTag("editor_paste_button")
            )

            EditorActionButton(
                label = stringResource(R.string.action_upload),
                icon = Icons.Outlined.FileUpload,
                onClick = {
                    htmlFileLauncher.launch(arrayOf("text/html", "text/plain", "application/xhtml+xml"))
                },
                modifier = Modifier.testTag("editor_upload_button")
            )

            EditorActionButton(
                label = stringResource(R.string.action_sample),
                icon = Icons.Outlined.Restore,
                onClick = { onLoadSample(sampleLoadedMsg) },
                modifier = Modifier.testTag("editor_sample_button")
            )

            EditorActionButton(
                label = stringResource(R.string.action_clear),
                icon = Icons.Outlined.DeleteOutline,
                onClick = { onClear(clearedMsg) },
                modifier = Modifier.testTag("editor_clear_button")
            )

            EditorActionButton(
                label = stringResource(R.string.action_wrap),
                icon = Icons.AutoMirrored.Outlined.WrapText,
                selected = softWrapEnabled,
                onClick = { softWrapEnabled = !softWrapEnabled },
                modifier = Modifier.testTag("editor_wrap_toggle")
            )
        }

        HorizontalDivider(thickness = 1.dp, color = palette.border)

        // Subtle metadata & auto-save indicator strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.canvas)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (state.loadedFileName != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.panel)
                            .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = state.loadedFileName,
                            style = DevKitMonoText.micro,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "${state.lineCount} ln · ${state.charCount} ch",
                    style = DevKitMonoText.badge,
                    color = palette.inkMuted,
                    modifier = Modifier.testTag("editor_metrics_text")
                )
            }

            Text(
                text = state.statusMessage ?: stringResource(R.string.status_autosaved),
                style = DevKitMonoText.badge,
                color = if (state.statusMessage != null) palette.inkPrimary else palette.inkSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("editor_status_text")
            )
        }

        HorizontalDivider(thickness = 1.dp, color = palette.border)

        // Syntax-highlighted HTML/CSS/JS editor with compact line-number gutter
        SyntaxHighlightedCodeSurface(
            code = state.htmlCode,
            softWrap = softWrapEnabled,
            isDarkTheme = palette.isDark,
            onCodeChange = onHtmlChange,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun SyntaxHighlightedCodeSurface(
    code: String,
    softWrap: Boolean,
    isDarkTheme: Boolean,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val density = LocalDensity.current
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val syntaxTransformation = remember(isDarkTheme) {
        SyntaxHighlightVisualTransformation(isDarkTheme = isDarkTheme)
    }

    val lineStartOffsets = remember(code) { computeLineStartOffsets(code) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    val verticalPad = 14.dp
    val gutterWidth: Dp = when {
        lineStartOffsets.size >= 1000 -> 46.dp
        lineStartOffsets.size >= 100 -> 38.dp
        else -> 32.dp
    }

    val contentHeightDp = with(density) {
        val measuredTextHeight = textLayoutResult?.size?.height ?: 0
        val minViewportHeight = viewportHeightPx
        maxOf(measuredTextHeight + (verticalPad * 2).roundToPx(), minViewportHeight).toDp()
    }

    Box(
        modifier = modifier
            .background(palette.canvas)
            .onSizeChanged { viewportHeightPx = it.height }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
        ) {
            // Compact left line-number gutter aligned to TextLayoutResult visual rows
            LineNumberGutter(
                lineStartOffsets = lineStartOffsets,
                textLength = code.length,
                textLayoutResult = textLayoutResult,
                scrollOffsetPx = verticalScroll.value,
                viewportHeightPx = viewportHeightPx,
                topPadding = verticalPad,
                gutterWidth = gutterWidth,
                totalHeight = contentHeightDp
            )

            // Main code editing surface (soft-wrapped or horizontally scrollable)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = contentHeightDp)
            ) {
                val minFieldWidth = maxWidth
                val editorContainerModifier = if (softWrap) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScroll)
                }

                Box(
                    modifier = editorContainerModifier.padding(
                        horizontal = 12.dp,
                        vertical = verticalPad
                    )
                ) {
                    val fieldModifier = if (softWrap) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 360.dp)
                    } else {
                        Modifier
                            .widthIn(min = (minFieldWidth - 24.dp).coerceAtLeast(200.dp))
                            .heightIn(min = 360.dp)
                    }

                    BasicTextField(
                        value = code,
                        onValueChange = onCodeChange,
                        textStyle = DevKitMonoText.code.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.inkPrimary),
                        visualTransformation = syntaxTransformation,
                        onTextLayout = { result -> textLayoutResult = result },
                        modifier = fieldModifier.testTag("html_code_input"),
                        decorationBox = { innerTextField ->
                            if (code.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.editor_placeholder),
                                    style = DevKitMonoText.code,
                                    color = palette.inkSubtle
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LineNumberGutter(
    lineStartOffsets: IntArray,
    textLength: Int,
    textLayoutResult: TextLayoutResult?,
    scrollOffsetPx: Int,
    viewportHeightPx: Int,
    topPadding: Dp,
    gutterWidth: Dp,
    totalHeight: Dp
) {
    val palette = DevKitTheme.palette
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val lineNumStyle = DevKitMonoText.lineNumber.copy(color = palette.inkSubtle)

    Canvas(
        modifier = Modifier
            .width(gutterWidth)
            .height(totalHeight.coerceAtLeast(360.dp))
            .background(palette.panel)
            .testTag("editor_line_gutter")
    ) {
        val topPadPx = topPadding.toPx()
        val rightPadPx = 7.dp.toPx()
        val borderWidth = 1.dp.toPx()

        // Crisp 1px hairline border separating gutter from code canvas
        drawLine(
            color = palette.border,
            start = Offset(size.width - borderWidth / 2f, 0f),
            end = Offset(size.width - borderWidth / 2f, size.height),
            strokeWidth = borderWidth
        )

        val layout = textLayoutResult
        if (layout == null || lineStartOffsets.isEmpty()) {
            val first = textMeasurer.measure("1", lineNumStyle)
            drawText(
                textLayoutResult = first,
                topLeft = Offset(size.width - rightPadPx - first.size.width, topPadPx)
            )
            return@Canvas
        }

        // Cull off-screen lines so 500–2000+ lines render smoothly at 60fps
        val visibleTop = (scrollOffsetPx - 120).coerceAtLeast(0).toFloat()
        val visibleBottom = if (viewportHeightPx > 0) {
            (scrollOffsetPx + viewportHeightPx + 120).toFloat()
        } else {
            size.height
        }

        val safeMaxOffset = textLength.coerceAtLeast(0)
        for (lineIdx in lineStartOffsets.indices) {
            val charOffset = lineStartOffsets[lineIdx].coerceIn(0, safeMaxOffset)
            val visualLine = layout.getLineForOffset(charOffset)
            val yTop = layout.getLineTop(visualLine) + topPadPx

            if (yTop < visibleTop) continue
            if (yTop > visibleBottom) break

            val measured = textMeasurer.measure((lineIdx + 1).toString(), lineNumStyle)
            val x = (size.width - rightPadPx - measured.size.width).coerceAtLeast(2f)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(x, yTop)
            )
        }
    }
}

private fun computeLineStartOffsets(code: String): IntArray {
    if (code.isEmpty()) return intArrayOf(0)
    var count = 1
    for (i in code.indices) {
        if (code[i] == '\n') count++
    }
    val offsets = IntArray(count)
    offsets[0] = 0
    var idx = 1
    for (i in code.indices) {
        if (code[i] == '\n') {
            offsets[idx++] = i + 1
        }
    }
    return offsets
}

@Composable
private fun EditorActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val shape = RoundedCornerShape(6.dp)
    val bg = if (selected) palette.activeFill else palette.canvas
    val fg = if (selected) palette.onActiveFill else palette.inkPrimary
    val borderColor = if (selected) palette.activeFill else palette.border

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
}
