package com.shivavashi.prana.feature.widget

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.core.graphics.createBitmap

/** One of `PageIcons` as a picture of [size] by [size] pixels, because a widget can't draw an [ImageVector]. */
internal fun ImageVector.toBitmap(size: Int): Bitmap {
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap.asImageBitmap()).apply { scale(size / viewportWidth, size / viewportHeight) }
    val grid = Size(viewportWidth, viewportHeight)
    root.filterIsInstance<VectorPath>().forEach { shape ->
        val path = shape.pathData.toPath()
        shape.fill?.let { brush ->
            canvas.drawPath(path, Paint().also { brush.applyTo(grid, it, shape.fillAlpha) })
        }
        shape.stroke?.let { brush ->
            val paint = Paint().apply {
                style = PaintingStyle.Stroke
                strokeWidth = shape.strokeLineWidth
                strokeCap = shape.strokeLineCap
                strokeJoin = shape.strokeLineJoin
            }
            brush.applyTo(grid, paint, shape.strokeAlpha)
            canvas.drawPath(path, paint)
        }
    }
    return bitmap
}
