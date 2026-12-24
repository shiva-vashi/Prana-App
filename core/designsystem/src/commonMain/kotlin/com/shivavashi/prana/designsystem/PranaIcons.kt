package com.shivavashi.prana.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The icons on the app's controls, the same on every phone, which characters such as "⚙" are not. Draw them with
 * Material's `Icon`, which gives them the colour of the text around them. The control says its name to screen
 * readers, so the icon's own `contentDescription` is null. Those that point back or forward turn around in
 * right-to-left layouts.
 */
object PranaIcons {
    val Back: ImageVector by lazy {
        icon("Back", isDirectional = true) {
            stroke {
                line(20f, 12f, 5f, 12f)
                line(12f, 5f, 5f, 12f, 12f, 19f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        icon("ArrowUp") {
            stroke {
                line(12f, 20f, 12f, 5f)
                line(5f, 12f, 12f, 5f, 19f, 12f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        icon("ArrowDown") {
            stroke {
                line(12f, 4f, 12f, 19f)
                line(5f, 12f, 12f, 19f, 19f, 12f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", isDirectional = true) { stroke { line(9f, 6f, 15f, 12f, 9f, 18f) } }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") { stroke { line(6f, 9f, 12f, 15f, 18f, 9f) } }
    }

    /** Three lines: the More page, and the handle to drag a row by. */
    val Bars: ImageVector by lazy {
        icon("Bars") {
            stroke {
                line(4f, 6f, 20f, 6f)
                line(4f, 12f, 20f, 12f)
                line(4f, 18f, 20f, 18f)
            }
        }
    }

    /** Three dots, for a menu. */
    val More: ImageVector by lazy {
        icon("More") {
            stroke {
                circle(12f, 5f, radius = 1f)
                circle(12f, 12f, radius = 1f)
                circle(12f, 19f, radius = 1f)
            }
        }
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            stroke {
                line(12f, 5f, 12f, 19f)
                line(5f, 12f, 19f, 12f)
            }
        }
    }

    /** A minus: one less. */
    val Remove: ImageVector by lazy {
        icon("Remove") { stroke { line(5f, 12f, 19f, 12f) } }
    }

    /** A bin: takes something away for good. */
    val Delete: ImageVector by lazy {
        icon("Delete") {
            stroke {
                line(4f, 7f, 20f, 7f)
                line(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f)
                line(6f, 7f, 7f, 20f, 17f, 20f, 18f, 7f)
                line(10f, 11f, 10f, 16f)
                line(14f, 11f, 14f, 16f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            stroke {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }
        }
    }

    /** An arrow up next to one down. */
    val Sort: ImageVector by lazy {
        icon("Sort") {
            stroke {
                line(7f, 20f, 7f, 4f)
                line(3f, 8f, 7f, 4f, 11f, 8f)
                line(17f, 4f, 17f, 20f)
                line(13f, 16f, 17f, 20f, 21f, 16f)
            }
        }
    }

    /** An arrow that runs back around a circle. */
    val Reset: ImageVector by lazy {
        icon("Reset") {
            stroke {
                moveTo(3.5f, 12f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 2.8f, -6.3f)
                lineTo(3.5f, 8.2f)
                line(3.5f, 3.5f, 3.5f, 8.2f, 8.2f, 8.2f)
            }
        }
    }

    /** A closed eye: a lid with four lashes. */
    val EyesClosed: ImageVector by lazy {
        icon("EyesClosed") {
            stroke {
                moveTo(3f, 8f)
                quadTo(12f, 18f, 21f, 8f)
                line(6f, 10.8f, 4f, 13.2f)
                line(10f, 12.8f, 9.3f, 16f)
                line(14f, 12.8f, 14.7f, 16f)
                line(18f, 10.8f, 20f, 13.2f)
            }
        }
    }

    /** A gear: a ring with eight teeth. */
    val Settings: ImageVector by lazy {
        icon("Settings") {
            stroke(width = 3f) { circle(12f, 12f, radius = 5.5f) }
            stroke(width = 3.5f, cap = StrokeCap.Butt) {
                line(12f, 6f, 12f, 2f)
                line(16.2f, 7.8f, 19.1f, 4.9f)
                line(18f, 12f, 22f, 12f)
                line(16.2f, 16.2f, 19.1f, 19.1f)
                line(12f, 18f, 12f, 22f)
                line(7.8f, 16.2f, 4.9f, 19.1f)
                line(6f, 12f, 2f, 12f)
                line(7.8f, 7.8f, 4.9f, 4.9f)
            }
        }
    }
}

private fun icon(name: String, isDirectional: Boolean = false, draw: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = isDirectional).apply(draw).build()

/** Black, because `Icon` puts its own colour over it. */
private fun ImageVector.Builder.stroke(
    width: Float = 2f,
    cap: StrokeCap = StrokeCap.Round,
    draw: PathBuilder.() -> Unit,
) {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = cap,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = draw,
    )
}

/** From one point to the next, each an x and a y. */
private fun PathBuilder.line(vararg points: Float) {
    moveTo(points[0], points[1])
    for (i in 2..<points.size step 2) lineTo(points[i], points[i + 1])
}

private fun PathBuilder.circle(x: Float, y: Float, radius: Float) {
    moveTo(x - radius, y)
    arcToRelative(radius, radius, 0f, isMoreThanHalf = true, isPositiveArc = true, 2 * radius, 0f)
    arcToRelative(radius, radius, 0f, isMoreThanHalf = true, isPositiveArc = true, -2 * radius, 0f)
    close()
}
