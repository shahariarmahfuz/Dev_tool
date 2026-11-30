package com.example.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.registry.DevTool
import com.example.core.registry.ToolRegistry
import com.example.ui.theme.DevKitMonoText
import com.example.ui.theme.DevKitTheme

@Composable
fun WorkspaceDrawerContent(
    activeToolId: String,
    onSelectTool: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette

    ModalDrawerSheet(
        modifier = modifier
            .width(292.dp)
            .fillMaxHeight(),
        drawerShape = RectangleShape,
        drawerContainerColor = palette.canvas,
        drawerContentColor = palette.inkPrimary,
        drawerTonalElevation = 0.dp
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Workspace Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.activeFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "</>",
                            style = DevKitMonoText.micro,
                            color = palette.onActiveFill
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.workspace_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.workspace_subtitle),
                            style = DevKitMonoText.micro,
                            color = palette.inkMuted
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // Scrollable Registry List
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.drawer_section_active),
                        style = DevKitMonoText.micro,
                        color = palette.inkSubtle,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    ToolRegistry.activeTools.forEach { tool ->
                        ActiveToolRow(
                            tool = tool,
                            selected = tool.id == activeToolId,
                            onClick = { onSelectTool(tool.id) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = palette.border)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.drawer_section_upcoming),
                        style = DevKitMonoText.micro,
                        color = palette.inkSubtle,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    ToolRegistry.upcomingTools.forEach { slot ->
                        UpcomingToolSlotRow(tool = slot)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Extensibility architecture note
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.panel)
                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.drawer_extensible_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // Footer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.drawer_footer_offline),
                        style = DevKitMonoText.micro,
                        color = palette.inkMuted
                    )
                }
            }

            // Crisp right-edge hairline border separating drawer from canvas
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(palette.border)
            )
        }
    }
}

@Composable
private fun ActiveToolRow(
    tool: DevTool,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = DevKitTheme.palette
    val shape = RoundedCornerShape(6.dp)
    val bg = if (selected) palette.panel else palette.canvas
    val border = if (selected) palette.inkPrimary else palette.border

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("drawer_tool_${tool.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = palette.inkPrimary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tool.name,
                style = MaterialTheme.typography.titleSmall,
                color = palette.inkPrimary
            )
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(palette.activeFill)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = stringResource(R.string.badge_active),
                style = DevKitMonoText.micro,
                color = palette.onActiveFill
            )
        }
    }
}

@Composable
private fun UpcomingToolSlotRow(tool: DevTool) {
    val palette = DevKitTheme.palette
    val shape = RoundedCornerShape(6.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.canvas)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = palette.inkSubtle,
            modifier = Modifier.size(17.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tool.name,
                style = MaterialTheme.typography.titleSmall,
                color = palette.inkMuted
            )
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSubtle
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(palette.panel)
                .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = tool.versionTag,
                style = DevKitMonoText.micro,
                color = palette.inkSubtle
            )
        }
    }
}
