package com.shivavashi.prana.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Colours that run into each other. */
internal fun interface Shade {
    /** Over a shape with these bounds, on the icon's grid. */
    fun over(left: Float, top: Float, right: Float, bottom: Float): Brush
}

internal val Gold = Shade { _, top, _, bottom ->
    Brush.verticalGradient(
        0f to Color(0xFFFFE082),
        0.6f to Color(0xFFF9A825),
        1f to Color(0xFFE65100),
        startY = top,
        endY = bottom,
    )
}
internal val Halo = Shade { left, top, right, bottom ->
    Brush.radialGradient(
        0f to Color(0xFFFFE082).copy(alpha = 0.55f),
        0.65f to Color(0xFFFFB74D).copy(alpha = 0.18f),
        1f to Color(0xFFF57C00).copy(alpha = 0f),
        center = Offset((left + right) / 2, (top + bottom) / 2),
        radius = (right - left) / 2,
    )
}
internal val HaloPink = Shade { left, top, right, bottom ->
    Brush.radialGradient(
        0f to Color(0xFFF48FB1).copy(alpha = 0.5f),
        0.7f to Color(0xFFEC407A).copy(alpha = 0.15f),
        1f to Color(0xFFAD1457).copy(alpha = 0f),
        center = Offset((left + right) / 2, (top + bottom) / 2),
        radius = (right - left) / 2,
    )
}
internal val HaloTeal = Shade { left, top, right, bottom ->
    Brush.radialGradient(
        0f to Color(0xFF80DEEA).copy(alpha = 0.5f),
        0.7f to Color(0xFF00897B).copy(alpha = 0.12f),
        1f to Color(0xFF004D40).copy(alpha = 0f),
        center = Offset((left + right) / 2, (top + bottom) / 2),
        radius = (right - left) / 2,
    )
}
internal val Indigo = Shade { left, top, right, bottom ->
    Brush.linearGradient(
        0f to Color(0xFF7986CB),
        1f to Color(0xFF283593),
        start = Offset(left, top),
        end = Offset(right, bottom),
    )
}
internal val LotusPink = Shade { _, top, _, bottom ->
    Brush.verticalGradient(
        0f to Color(0xFFF8BBD0),
        0.55f to Color(0xFFEC407A),
        1f to Color(0xFFAD1457),
        startY = top,
        endY = bottom,
    )
}
internal val Peacock = Shade { left, top, right, bottom ->
    Brush.linearGradient(
        0f to Color(0xFF4DD0E1),
        0.55f to Color(0xFF00897B),
        1f to Color(0xFF004D40),
        start = Offset(left, top),
        end = Offset(right, bottom),
    )
}
internal val Plum = Shade { left, top, right, bottom ->
    Brush.linearGradient(
        0f to Color(0xFFBA68C8),
        1f to Color(0xFF6A1B9A),
        start = Offset(left, top),
        end = Offset(right, bottom),
    )
}
internal val Saffron = Shade { left, top, right, bottom ->
    Brush.linearGradient(
        0f to Color(0xFFFFB74D),
        0.55f to Color(0xFFF57C00),
        1f to Color(0xFFD84315),
        start = Offset(left, top),
        end = Offset(right, bottom),
    )
}
internal val Sandal = Shade { _, top, _, bottom ->
    Brush.verticalGradient(
        0f to Color(0xFFFFF3E0),
        1f to Color(0xFFFFCC80),
        startY = top,
        endY = bottom,
    )
}
internal val Tulsi = Shade { left, top, right, bottom ->
    Brush.linearGradient(
        0f to Color(0xFF81C784),
        1f to Color(0xFF2E7D32),
        start = Offset(left, top),
        end = Offset(right, bottom),
    )
}
internal val Vermilion = Shade { left, top, right, bottom ->
    Brush.linearGradient(
        0f to Color(0xFFFF7043),
        1f to Color(0xFFB71C1C),
        start = Offset(left, top),
        end = Offset(right, bottom),
    )
}

/** An icon on a square grid of [grid] units. */
internal fun icon(name: String, grid: Float, draw: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(name, grid.dp, grid.dp, grid, grid).apply(draw).build()

/** A filled shape from SVG path data. */
internal fun ImageVector.Builder.fill(brush: Brush, pathData: String, alpha: Float = 1f) {
    addPath(addPathNodes(pathData), fill = brush, fillAlpha = alpha)
}

internal fun ImageVector.Builder.fill(color: Color, pathData: String, alpha: Float = 1f) =
    fill(SolidColor(color), pathData, alpha)

/** A line from SVG path data. */
internal fun ImageVector.Builder.line(
    brush: Brush,
    pathData: String,
    width: Float,
    cap: StrokeCap = StrokeCap.Round,
    join: StrokeJoin = StrokeJoin.Round,
    alpha: Float = 1f,
) {
    addPath(
        addPathNodes(pathData),
        stroke = brush,
        strokeAlpha = alpha,
        strokeLineWidth = width,
        strokeLineCap = cap,
        strokeLineJoin = join,
    )
}

internal fun ImageVector.Builder.line(
    color: Color,
    pathData: String,
    width: Float,
    cap: StrokeCap = StrokeCap.Round,
    join: StrokeJoin = StrokeJoin.Round,
    alpha: Float = 1f,
) = line(SolidColor(color), pathData, width, cap, join, alpha)
