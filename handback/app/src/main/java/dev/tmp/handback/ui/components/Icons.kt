package dev.tmp.handback.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Original line icons drawn on a 24-unit grid (no icon font or third-party icon set). Directional icons
 * set autoMirror so they flip in right-to-left layouts.
 */
object HIcons {
    private fun stroke(name: String, vararg paths: String, mirror: Boolean = false, filled: List<String> = emptyList()): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).apply {
            paths.forEach {
                addPath(addPathNodes(it), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }
            filled.forEach { addPath(addPathNodes(it), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) }
        }.build()

    val Back = stroke("back", "M20 12H5", "M11 5l-7 7 7 7", mirror = true)
    val Undo = stroke("undo", "M9 6L4.5 10.5 9 15", "M4.5 10.5H15a5 5 0 0 1 0 10h-3", mirror = true)
    val More = stroke("more", filled = listOf("M12 4.5a1.8 1.8 0 1 0 0 3.6a1.8 1.8 0 1 0 0-3.6z M12 10.2a1.8 1.8 0 1 0 0 3.6a1.8 1.8 0 1 0 0-3.6z M12 15.9a1.8 1.8 0 1 0 0 3.6a1.8 1.8 0 1 0 0-3.6z"))
    val Add = stroke("add", "M12 5v14", "M5 12h14")
    val Check = stroke("check", "M5 12.5l4.5 4.5L19 7.5")
    val Close = stroke("close", "M6 6l12 12", "M18 6L6 18")
    val Camera = stroke("camera", "M3 8.5A1.5 1.5 0 0 1 4.5 7H7l1.8-2.5h6.4L17 7h2.5A1.5 1.5 0 0 1 21 8.5v9A1.5 1.5 0 0 1 19.5 19h-15A1.5 1.5 0 0 1 3 17.5z", "M12 9.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z")
    val Image = stroke("image", "M4 5h16v14H4z", "M4 16l4.5-5 4 4.5 2.5-2.5L20 17", "M15.5 8.5h0.01")
    val Search = stroke("search", "M10.5 4a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13z", "M15.5 15.5L20 20")
    val Settings = stroke("settings", "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z",
        "M12 2.5v2.5 M12 19v2.5 M2.5 12H5 M19 12h2.5 M5.3 5.3l1.8 1.8 M16.9 16.9l1.8 1.8 M5.3 18.7l1.8-1.8 M16.9 7.1l1.8-1.8")
    val Help = stroke("help", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M9.5 9.5a2.5 2.5 0 1 1 3.6 2.2c-.7.4-1.1 1-1.1 1.8v.5", "M12 17h0.01")
    val Cube = stroke("cube", "M12 3l8 4.5v9L12 21l-8-4.5v-9z", "M4 7.5l8 4.5 8-4.5", "M12 12v9")
    val ListView = stroke("list", "M9 6h11", "M9 12h11", "M9 18h11", "M4.5 6h0.01", "M4.5 12h0.01", "M4.5 18h0.01", mirror = true)
    val Eye = stroke("eye", "M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z", "M12 9.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z")
    val Crop = stroke("crop", "M6.5 2.5v15h15", "M2.5 6.5h15v15")
    val Mask = stroke("mask", "M4 6h16v12H4z", filled = listOf("M6 8h12v8H6z"))
    val Box = stroke("box", "M3.5 7.5L12 3l8.5 4.5v9L12 21l-8.5-4.5z", "M3.5 7.5L12 12l8.5-4.5", "M12 12v9")
    val Flag = stroke("flag", "M5.5 21V4", "M5.5 4.5h11.5l-2.5 4 2.5 4H5.5")
    val Doc = stroke("doc", "M6 2.5h8.5l4.5 4.5v14.5H6z", "M14.5 2.5V7H19", "M9 12h7", "M9 16h7")
    val Text = stroke("text", "M5 6h14", "M5 10h14", "M5 14h10", "M5 18h7", mirror = true)
    val File = stroke("file", "M4 7.5V19a1.5 1.5 0 0 0 1.5 1.5h13A1.5 1.5 0 0 0 20 19V9.5A1.5 1.5 0 0 0 18.5 8H12l-2-3H5.5A1.5 1.5 0 0 0 4 6.5z")
    val Share = stroke("share", "M17.5 3.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z", "M6.5 9.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z", "M17.5 15.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z", "M8.7 10.8l6.6-3.6", "M8.7 13.2l6.6 3.6")
    val Moon = stroke("moon", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
    val Delete = stroke("delete", "M4.5 6.5h15", "M9.5 6.5V4h5v2.5", "M6.5 6.5l1 14h9l1-14", "M10 10.5v6", "M14 10.5v6")
    val Edit = stroke("edit", "M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4")
    val Lock = stroke("lock", "M6 10.5h12V20H6z", "M8.5 10.5V7.5a3.5 3.5 0 0 1 7 0v3")
    val Rotate = stroke("rotate", "M19 12a7 7 0 1 1-2.1-5", "M19 4v4.5h-4.5")
    val RotateLeft = stroke("rotate_left", "M5 12a7 7 0 1 0 2.1-5", "M5 4v4.5h4.5")
    val ZoomIn = stroke("zoom_in", "M10.5 4a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13z", "M15.5 15.5L20 20", "M10.5 8v5", "M8 10.5h5")
    val ZoomOut = stroke("zoom_out", "M10.5 4a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13z", "M15.5 15.5L20 20", "M8 10.5h5")
    /** Magic wand: automatic detection and suggestions. */
    val Auto = stroke("auto", "M4 20L14 10", "M16 3v3", "M16 9v3", "M12.5 7.5h3", "M16.5 7.5h3", "M19 3.5l-1.2 1.2", "M19 11.5l-1.2-1.2")
    val Area = stroke("area", "M4 9V4h5", "M15 4h5v5", "M20 15v5h-5", "M9 20H4v-5")
    val Point = stroke("point", "M12 4a6 6 0 0 1 6 6c0 4.5-6 10-6 10S6 14.5 6 10a6 6 0 0 1 6-6z", "M12 8.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z")
    val Link = stroke("link", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")
    val Home = stroke("home", "M4 11l8-7 8 7", "M6 9.5V20h12V9.5")
    val Note = stroke("note", "M5 4h14v11l-5 5H5z", "M14 20v-5h5")
}
