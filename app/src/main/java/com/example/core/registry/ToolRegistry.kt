package com.example.core.registry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolStatus {
    ACTIVE,
    UPCOMING
}

/**
 * Extensible tool descriptor used by the App Shell and Drawer.
 * Adding a new tool in future versions only requires appending a [DevTool]
 * entry to [ToolRegistry.tools] and wiring its route in the ToolHost.
 */
data class DevTool(
    val id: String,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val status: ToolStatus,
    val versionTag: String
)

object ToolIds {
    const val HTML_PREVIEWER = "html_previewer"
    const val JSON_INSPECTOR = "json_inspector"
    const val COLOR_CONTRAST = "color_contrast"
    const val REGEX_LAB = "regex_lab"
    const val CSS_GRID_SANDBOX = "css_grid_sandbox"
}

object ToolRegistry {
    val tools: List<DevTool> = listOf(
        DevTool(
            id = ToolIds.HTML_PREVIEWER,
            name = "HTML Previewer",
            description = "Responsive viewport & live HTML stage",
            icon = Icons.Outlined.Code,
            status = ToolStatus.ACTIVE,
            versionTag = "v1.0"
        ),
        DevTool(
            id = ToolIds.JSON_INSPECTOR,
            name = "JSON Formatter",
            description = "Validate, minify & inspect trees",
            icon = Icons.Outlined.DataObject,
            status = ToolStatus.UPCOMING,
            versionTag = "Slot 02"
        ),
        DevTool(
            id = ToolIds.COLOR_CONTRAST,
            name = "Contrast Checker",
            description = "WCAG AA/AAA ratio audit",
            icon = Icons.Outlined.Palette,
            status = ToolStatus.UPCOMING,
            versionTag = "Slot 03"
        ),
        DevTool(
            id = ToolIds.REGEX_LAB,
            name = "Regex Tester",
            description = "Live match groups & flags",
            icon = Icons.Outlined.Terminal,
            status = ToolStatus.UPCOMING,
            versionTag = "Slot 04"
        ),
        DevTool(
            id = ToolIds.CSS_GRID_SANDBOX,
            name = "Grid Blueprint",
            description = "Visual CSS Grid track generator",
            icon = Icons.Outlined.GridView,
            status = ToolStatus.UPCOMING,
            versionTag = "Slot 05"
        )
    )

    val activeTools: List<DevTool>
        get() = tools.filter { it.status == ToolStatus.ACTIVE }

    val upcomingTools: List<DevTool>
        get() = tools.filter { it.status == ToolStatus.UPCOMING }

    fun findById(id: String): DevTool =
        tools.firstOrNull { it.id == id } ?: activeTools.first()
}
