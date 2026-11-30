package com.example.ui.shell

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.tools.htmlpreviewer.WorkspaceMode
import com.example.ui.theme.DevKitTheme

@Composable
fun TopNavBar(
    toolTitle: String,
    mode: WorkspaceMode,
    supportsSplit: Boolean,
    darkMode: Boolean,
    onOpenDrawer: () -> Unit,
    onModeSelect: (WorkspaceMode) -> Unit,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Drawer button + active tool title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenDrawer)
                        .testTag("nav_drawer_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = stringResource(R.string.cd_open_drawer),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = toolTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Center/Right: Fast Mode Switcher (Code | [Split] | Preview)
            ModeSegmentedControl(
                selected = mode,
                supportsSplit = supportsSplit,
                onSelect = onModeSelect
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Right: Dark Mode toggle
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleDarkMode)
                    .testTag("theme_toggle_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.border)
    }
}

@Composable
private fun ModeSegmentedControl(
    selected: WorkspaceMode,
    supportsSplit: Boolean,
    onSelect: (WorkspaceMode) -> Unit
) {
    val palette = DevKitTheme.palette
    val outerShape = RoundedCornerShape(6.dp)
    val itemShape = RoundedCornerShape(4.dp)

    val effectiveSelected = if (!supportsSplit && selected == WorkspaceMode.SPLIT) {
        WorkspaceMode.PREVIEW
    } else {
        selected
    }

    val modes = if (supportsSplit) {
        listOf(
            WorkspaceMode.CODE to stringResource(R.string.mode_code),
            WorkspaceMode.SPLIT to stringResource(R.string.mode_split),
            WorkspaceMode.PREVIEW to stringResource(R.string.mode_preview)
        )
    } else {
        listOf(
            WorkspaceMode.CODE to stringResource(R.string.mode_code),
            WorkspaceMode.PREVIEW to stringResource(R.string.mode_preview)
        )
    }

    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(outerShape)
            .background(palette.panel)
            .border(1.dp, palette.border, outerShape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { (itemMode, label) ->
            val isActive = itemMode == effectiveSelected
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(itemShape)
                    .background(if (isActive) palette.activeFill else palette.panel)
                    .clickable { onSelect(itemMode) }
                    .padding(horizontal = 11.dp)
                    .testTag("mode_${itemMode.name.lowercase()}_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) palette.onActiveFill else palette.inkMuted,
                    maxLines = 1
                )
            }
        }
    }
}
