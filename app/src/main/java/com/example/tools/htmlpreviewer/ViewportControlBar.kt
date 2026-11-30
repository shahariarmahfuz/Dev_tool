package com.example.tools.htmlpreviewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotationAlt
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TabletMac
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DevKitMonoText
import com.example.ui.theme.DevKitTheme
import kotlin.math.roundToInt

private val BreakpointTicks = listOf(390, 640, 768, 1024, 1440)

@Composable
fun ViewportControlBar(
    state: HtmlPreviewerUiState,
    onSelectPreset: (DevicePreset) -> Unit,
    onToggleOrientation: () -> Unit,
    onWidthTextChange: (String) -> Unit,
    onHeightTextChange: (String) -> Unit,
    onCommitDimensions: () -> Unit,
    onWidthSliderChange: (Int) -> Unit,
    onWidthSliderFinished: () -> Unit,
    onZoomModeChange: (ZoomMode) -> Unit,
    onToggleExpanded: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.panel)
    ) {
        // Always-visible compact control header (zero overlapping toolbars)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Collapsible device summary trigger
            val summaryShape = RoundedCornerShape(6.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(36.dp)
                    .clip(summaryShape)
                    .background(palette.canvas)
                    .border(1.dp, palette.border, summaryShape)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 10.dp)
                    .testTag("viewport_toolbar_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = presetIcon(state.preset),
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (state.isNative) {
                        "${stringResource(R.string.preset_native)} · 100%"
                    } else {
                        "${state.preset.label} · ${state.viewportWidth}×${state.viewportHeight}"
                    },
                    style = DevKitMonoText.readout,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (state.isToolbarExpanded) {
                        Icons.Outlined.ExpandLess
                    } else {
                        Icons.Outlined.ExpandMore
                    },
                    contentDescription = stringResource(R.string.cd_toggle_controls),
                    tint = palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Fit / 100% zoom segmented toggle
            ZoomToggleSegment(
                zoomMode = state.zoomMode,
                enabled = !state.isNative,
                onSelect = onZoomModeChange
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Quick Refresh button
            val refreshShape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(refreshShape)
                    .background(palette.canvas)
                    .border(1.dp, palette.border, refreshShape)
                    .clickable(onClick = onRefresh)
                    .testTag("preview_refresh_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_preview),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Collapsible multi-device & custom resizer deck
        AnimatedVisibility(
            visible = state.isToolbarExpanded,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Device presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetChip(
                        label = stringResource(R.string.preset_native),
                        icon = Icons.Outlined.CropFree,
                        selected = state.preset == DevicePreset.NATIVE,
                        onClick = { onSelectPreset(DevicePreset.NATIVE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_native_button")
                    )
                    PresetChip(
                        label = stringResource(R.string.preset_phone),
                        icon = Icons.Outlined.Smartphone,
                        selected = state.preset == DevicePreset.PHONE,
                        onClick = { onSelectPreset(DevicePreset.PHONE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_phone_button")
                    )
                    PresetChip(
                        label = stringResource(R.string.preset_tablet),
                        icon = Icons.Outlined.TabletMac,
                        selected = state.preset == DevicePreset.TABLET,
                        onClick = { onSelectPreset(DevicePreset.TABLET) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_tablet_button")
                    )
                    PresetChip(
                        label = stringResource(R.string.preset_pc),
                        icon = Icons.Outlined.Computer,
                        selected = state.preset == DevicePreset.DESKTOP,
                        onClick = { onSelectPreset(DevicePreset.DESKTOP) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_pc_button")
                    )
                }

                // Row 2: Numeric Width / Height inputs + Portrait/Landscape swap
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (state.isNative) 0.48f else 1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DimensionInputField(
                        prefix = stringResource(R.string.label_width),
                        value = if (state.isNative) state.metrics.renderedWidth.toString() else state.widthInputText,
                        enabled = !state.isNative,
                        onValueChange = onWidthTextChange,
                        onDone = {
                            onCommitDimensions()
                            focusManager.clearFocus()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewport_width_input")
                    )

                    // Portrait <-> Landscape swap button
                    val swapShape = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(swapShape)
                            .background(palette.canvas)
                            .border(1.dp, palette.border, swapShape)
                            .clickable(enabled = !state.isNative, onClick = onToggleOrientation)
                            .testTag("viewport_orientation_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ScreenRotationAlt,
                            contentDescription = stringResource(R.string.cd_swap_orientation),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    DimensionInputField(
                        prefix = stringResource(R.string.label_height),
                        value = if (state.isNative) state.metrics.renderedHeight.toString() else state.heightInputText,
                        enabled = !state.isNative,
                        onValueChange = onHeightTextChange,
                        onDone = {
                            onCommitDimensions()
                            focusManager.clearFocus()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewport_height_input")
                    )
                }

                // Row 3: Smooth Width Slider (320px - 1920px) with live pixel readout & breakpoint ticks
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_width_slider),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted
                        )
                        Text(
                            text = if (state.isNative) {
                                "${state.metrics.renderedWidth}px (native)"
                            } else {
                                "${state.viewportWidth}px"
                            },
                            style = DevKitMonoText.readout,
                            color = palette.inkPrimary,
                            modifier = Modifier.testTag("slider_width_readout")
                        )
                    }

                    Slider(
                        value = state.sliderWidth,
                        onValueChange = { onWidthSliderChange(it.roundToInt()) },
                        onValueChangeFinished = onWidthSliderFinished,
                        valueRange = HtmlPreviewerUiState.SLIDER_MIN_WIDTH.toFloat()..HtmlPreviewerUiState.SLIDER_MAX_WIDTH.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.inkPrimary,
                            activeTrackColor = palette.inkPrimary,
                            inactiveTrackColor = palette.borderStrong
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("viewport_width_slider")
                    )

                    // Quick breakpoint scrub ticks
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BreakpointTicks.forEach { bp ->
                            val isNear = !state.isNative && kotlin.math.abs(state.viewportWidth - bp) <= 8
                            Text(
                                text = "${bp}px",
                                style = DevKitMonoText.micro,
                                color = if (isNear) palette.inkPrimary else palette.inkSubtle,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        onWidthSliderChange(bp)
                                        onWidthSliderFinished()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("breakpoint_tick_$bp")
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.border)
    }
}

@Composable
private fun PresetChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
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
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ZoomToggleSegment(
    zoomMode: ZoomMode,
    enabled: Boolean,
    onSelect: (ZoomMode) -> Unit
) {
    val palette = DevKitTheme.palette
    val outerShape = RoundedCornerShape(6.dp)
    val innerShape = RoundedCornerShape(4.dp)

    Row(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .height(36.dp)
            .clip(outerShape)
            .background(palette.canvas)
            .border(1.dp, palette.border, outerShape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isFit = zoomMode == ZoomMode.FIT || !enabled
        Box(
            modifier = Modifier
                .height(32.dp)
                .clip(innerShape)
                .background(if (isFit) palette.activeFill else palette.canvas)
                .clickable(enabled = enabled) { onSelect(ZoomMode.FIT) }
                .padding(horizontal = 9.dp)
                .testTag("zoom_fit_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.zoom_fit),
                style = DevKitMonoText.badge,
                color = if (isFit) palette.onActiveFill else palette.inkMuted
            )
        }

        val isActual = zoomMode == ZoomMode.ACTUAL_100 && enabled
        Box(
            modifier = Modifier
                .height(32.dp)
                .clip(innerShape)
                .background(if (isActual) palette.activeFill else palette.canvas)
                .clickable(enabled = enabled) { onSelect(ZoomMode.ACTUAL_100) }
                .padding(horizontal = 9.dp)
                .testTag("zoom_100_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.zoom_actual),
                style = DevKitMonoText.badge,
                color = if (isActual) palette.onActiveFill else palette.inkMuted
            )
        }
    }
}

@Composable
private fun DimensionInputField(
    prefix: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val shape = RoundedCornerShape(6.dp)

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(palette.canvas)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = prefix,
            style = DevKitMonoText.badge,
            color = palette.inkMuted
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = DevKitMonoText.readout.copy(
                color = palette.inkPrimary,
                textAlign = TextAlign.End
            ),
            cursorBrush = SolidColor(palette.inkPrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.label_px),
            style = DevKitMonoText.micro,
            color = palette.inkSubtle
        )
    }
}

private fun presetIcon(preset: DevicePreset): ImageVector = when (preset) {
    DevicePreset.NATIVE -> Icons.Outlined.CropFree
    DevicePreset.PHONE -> Icons.Outlined.Smartphone
    DevicePreset.TABLET -> Icons.Outlined.TabletMac
    DevicePreset.DESKTOP -> Icons.Outlined.Computer
    DevicePreset.CUSTOM -> Icons.Outlined.Tune
}
