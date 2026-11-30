package com.example.tools.htmlpreviewer

import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Bolt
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DevKitMonoText
import com.example.ui.theme.DevKitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun CodeEditorView(
    state: HtmlPreviewerUiState,
    onHtmlChange: (String) -> Unit,
    onPasteClipboard: () -> Unit,
    onClear: () -> Unit,
    onLoadSample: () -> Unit,
    onImportUri: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    var softWrapEnabled by remember { mutableStateOf(true) }

    // Zero-permission Storage Access Framework file picker (read happens safely on Dispatchers.IO)
    val htmlFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportUri(uri)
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
                onClick = onPasteClipboard,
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
                onClick = onLoadSample,
                modifier = Modifier.testTag("editor_sample_button")
            )

            EditorActionButton(
                label = stringResource(R.string.action_clear),
                icon = Icons.Outlined.DeleteOutline,
                onClick = onClear,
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

        // Subtle metadata, Fast Mode pill, & auto-save indicator strip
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

                if (state.isFastMode) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.panel)
                            .border(1.dp, palette.borderStrong, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("editor_fast_mode_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = stringResource(R.string.badge_fast_mode),
                            style = DevKitMonoText.micro,
                            color = palette.inkPrimary
                        )
                    }
                }
            }

            val statusLabel = when {
                state.statusMessage != null -> state.statusMessage
                state.isSavingDraft -> stringResource(R.string.status_saving)
                else -> stringResource(R.string.status_autosaved)
            }
            Text(
                text = statusLabel,
                style = DevKitMonoText.badge,
                color = if (state.statusMessage != null) palette.inkPrimary else palette.inkSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("editor_status_text")
            )
        }

        HorizontalDivider(thickness = 1.dp, color = palette.border)

        // Non-blocking syntax-highlighted HTML/CSS/JS editor with O(log N) viewport-only line gutter
        SyntaxHighlightedCodeSurface(
            code = state.htmlCode,
            isFastMode = state.isFastMode,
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
    isFastMode: Boolean,
    softWrap: Boolean,
    isDarkTheme: Boolean,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    // Async non-blocking syntax highlighting on Dispatchers.Default (~150ms debounce)
    var highlightedAnnotated by remember { mutableStateOf<AnnotatedString?>(null) }
    var lastHighlightedTheme by remember { mutableStateOf(isDarkTheme) }

    LaunchedEffect(code, isDarkTheme, isFastMode) {
        if (isFastMode || code.isEmpty()) {
            highlightedAnnotated = null
            lastHighlightedTheme = isDarkTheme
            return@LaunchedEffect
        }
        val themeChanged = lastHighlightedTheme != isDarkTheme
        if (!themeChanged && highlightedAnnotated != null) {
            delay(150)
        }
        val colors = if (isDarkTheme) DarkSyntaxColors else LightSyntaxColors
        val computed = withContext(Dispatchers.Default) {
            HtmlCssJsHighlighter.highlight(code, colors)
        }
        highlightedAnnotated = computed
        lastHighlightedTheme = isDarkTheme
    }

    // Async line-start offsets on Dispatchers.Default so large pastes never scan on Main Thread
    var lineStartOffsets by remember { mutableStateOf(intArrayOf(0)) }
    LaunchedEffect(code) {
        val offsets = withContext(Dispatchers.Default) {
            computeLineStartOffsets(code)
        }
        lineStartOffsets = offsets
    }

    val visualTransformation = remember(highlightedAnnotated, isFastMode) {
        if (isFastMode) {
            androidx.compose.ui.text.input.VisualTransformation.None
        } else {
            PrecomputedHighlightVisualTransformation(highlightedAnnotated)
        }
    }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val verticalPad = 14.dp
    val gutterWidth: Dp = when {
        lineStartOffsets.size >= 10000 -> 52.dp
        lineStartOffsets.size >= 1000 -> 46.dp
        lineStartOffsets.size >= 100 -> 38.dp
        else -> 32.dp
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        // Viewport-height-only Canvas gutter (never grows to document height) using O(log N) binary search
        ViewportLineNumberGutter(
            lineStartOffsets = lineStartOffsets,
            textLength = code.length,
            textLayoutResult = textLayoutResult,
            scrollOffsetProvider = { verticalScroll.value },
            topPadding = verticalPad,
            gutterWidth = gutterWidth
        )

        // Main code editing surface (soft-wrapped or horizontally scrollable)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(verticalScroll)
        ) {
            val minFieldWidth = maxWidth
            val minFieldHeight = maxHeight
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
                        .heightIn(min = (minFieldHeight - verticalPad * 2).coerceAtLeast(320.dp))
                } else {
                    Modifier
                        .widthIn(min = (minFieldWidth - 24.dp).coerceAtLeast(200.dp))
                        .heightIn(min = (minFieldHeight - verticalPad * 2).coerceAtLeast(320.dp))
                }

                BasicTextField(
                    value = code,
                    onValueChange = onCodeChange,
                    textStyle = DevKitMonoText.code.copy(color = palette.inkPrimary),
                    cursorBrush = SolidColor(palette.inkPrimary),
                    visualTransformation = visualTransformation,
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

@Composable
private fun ViewportLineNumberGutter(
    lineStartOffsets: IntArray,
    textLength: Int,
    textLayoutResult: TextLayoutResult?,
    scrollOffsetProvider: () -> Int,
    topPadding: Dp,
    gutterWidth: Dp
) {
    val palette = DevKitTheme.palette
    val textMeasurer = rememberTextMeasurer(cacheSize = 96)
    val lineNumStyle = DevKitMonoText.lineNumber.copy(color = palette.inkSubtle)

    Canvas(
        modifier = Modifier
            .width(gutterWidth)
            .fillMaxHeight()
            .background(palette.panel)
            .clipToBounds()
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

        val scrollY = scrollOffsetProvider().toFloat()
        val viewportBottom = size.height + 40f
        val safeMaxOffset = textLength.coerceAtLeast(0)

        // Binary search the first logical line whose visual yTop >= scrollY - 60px (O(log N))
        val firstVisibleIndex = findFirstVisibleLineIndex(
            lineStartOffsets = lineStartOffsets,
            safeMaxOffset = safeMaxOffset,
            layout = layout,
            topPadPx = topPadPx,
            targetY = (scrollY - 60f).coerceAtLeast(0f)
        )

        for (lineIdx in firstVisibleIndex until lineStartOffsets.size) {
            val charOffset = lineStartOffsets[lineIdx].coerceIn(0, safeMaxOffset)
            val visualLine = layout.getLineForOffset(charOffset)
            val yOnScreen = layout.getLineTop(visualLine) + topPadPx - scrollY

            if (yOnScreen > viewportBottom) break
            if (yOnScreen < -40f) continue

            val measured = textMeasurer.measure((lineIdx + 1).toString(), lineNumStyle)
            val x = (size.width - rightPadPx - measured.size.width).coerceAtLeast(2f)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(x, yOnScreen)
            )
        }
    }
}

private fun findFirstVisibleLineIndex(
    lineStartOffsets: IntArray,
    safeMaxOffset: Int,
    layout: TextLayoutResult,
    topPadPx: Float,
    targetY: Float
): Int {
    var low = 0
    var high = lineStartOffsets.lastIndex
    var result = 0
    while (low <= high) {
        val mid = (low + high) ushr 1
        val offset = lineStartOffsets[mid].coerceIn(0, safeMaxOffset)
        val visualLine = layout.getLineForOffset(offset)
        val lineY = layout.getLineTop(visualLine) + topPadPx
        if (lineY < targetY) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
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
