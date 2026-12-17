package dev.stoa.droid.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The mockup's icons, from its SVG path data, so no icon library is needed. */
object StoaIcons {
    val Send = icon("send", "M3 20V4l19 8zm2-3 11.85-5L5 7v3.5l6 1.5-6 1.5z")
    val Down = icon("down", "M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6z")
    val Chat = icon("chat", "M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H7l-5 4V6a2 2 0 0 1 2-2zm0 2v11.2L6.3 16H20V6z")
    val Book =
        icon(
            "book",
            "M6 2h12a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V4a2 " +
                "2 0 0 1 2-2zm0 2v16h12V4h-2v7l-2.5-1.5L11 11V4z",
        )
    val Settings =
        icon(
            "settings",
            "M19.4 13a7.6 7.6 0 0 0 0-2l2.1-1.6-2-3.5-2.5 1a7 7 0 0 0-1.7-1L15 3h-4l-.4 2.9a7 7 0 0 0-1.7 1l-2.5-1-2 " +
                "3.5L6.6 11a7.6 7.6 0 0 0 0 2l-2.1 1.6 2 3.5 2.5-1a7 " +
                "7 0 0 0 1.7 1L11 21h4l.4-2.9a7 7 0 0 0 1.7-1l2.5 " +
                "1 2-3.5zM13 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z",
        )
    val Search =
        icon(
            "search",
            "M15.5 14h-.8l-.3-.3A6.5 6.5 0 1 0 14 15.5l.3.3v.8l5 5 1.5-1.5zm-6 0a4.5 4.5 0 1 1 0-9 4.5 4.5 0 0 1 0 9z",
        )
    val Back = icon("back", "M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20z")
    val Check = icon("check", "M9 16.2 4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4z")
    val Lock =
        icon(
            "lock",
            "M18 8h-1V6a5 5 0 0 0-10 0v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 " +
                "2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2zM9 6a3 3 0 0 1 " +
                "6 0v2H9zm3 11a2 2 0 1 1 0-4 2 2 0 0 1 0 4z",
        )
    val More =
        icon(
            "more",
            "M12 8a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm0 2a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm0 6a2 2 0 1 0 0 4 2 2 0 0 0 0-4z",
        )
    val Chevron = icon("chevron", "M10 6 8.6 7.4l4.6 4.6-4.6 4.6L10 18l6-6z")

    private fun icon(
        name: String,
        path: String,
    ) = ImageVector
        .Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes(path), fill = SolidColor(Color.Black))
        .build()
}
