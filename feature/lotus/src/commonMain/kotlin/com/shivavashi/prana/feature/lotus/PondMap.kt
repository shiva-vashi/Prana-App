package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.math.min

// The pond has its own units; [PondCamera] turns them into pixels.
internal val POND_SIZE = Size(3_400f, 4_340f)

/** The part of the pond in view: [center] is a point in the pond, and at [zoom] 1 all of it fits. */
internal data class PondCamera(val zoom: Float = 1f, val center: Offset = POND_SIZE.center) {

    /** Pixels per pond unit. */
    fun scale(view: Size): Float = zoom * min(view.width / POND_SIZE.width, view.height / POND_SIZE.height)

    fun toPond(point: Offset, view: Size): Offset = center + (point - view.center) / scale(view)

    /** The part of the pond, and of what is around it, that a [view] of this size shows. */
    fun seen(view: Size): Rect = Rect(toPond(Offset.Zero, view), view / scale(view))

    /** After two fingers around [centroid] moved by [pan] and spread by [spread]. */
    fun moved(centroid: Offset, pan: Offset, spread: Float, view: Size): PondCamera {
        val held = toPond(centroid, view)
        val zoomed = copy(zoom = (zoom * spread).coerceIn(1f, MAX_ZOOM))
        return zoomed.copy(center = held - (centroid + pan - view.center) / zoomed.scale(view)).within(view)
    }

    fun zoomed(by: Float, view: Size): PondCamera = moved(view.center, Offset.Zero, by, view)

    /** After a double tap on [point]: closer to it or, from as close as it gets, back out. */
    fun doubleTapped(point: Offset, view: Size): PondCamera {
        val by = if (zoom < MAX_ZOOM) CLOSER else FIRST_ZOOM / zoom
        return moved(point, Offset.Zero, by, view)
    }

    /** On the way to [other]. */
    fun towards(other: PondCamera, share: Float) = PondCamera(
        zoom = zoom + (other.zoom - zoom) * share,
        center = center + (other.center - center) * share,
    )

    /** Never looks past the pond's edge, as far as the pond is larger than the view. */
    private fun within(view: Size): PondCamera {
        val halfWidth = min(view.width / scale(view), POND_SIZE.width) / 2
        val halfHeight = min(view.height / scale(view), POND_SIZE.height) / 2
        return copy(
            center = Offset(
                center.x.coerceIn(halfWidth, POND_SIZE.width - halfWidth),
                center.y.coerceIn(halfHeight, POND_SIZE.height - halfHeight),
            ),
        )
    }

    companion object {
        const val MAX_ZOOM = 16f
        private const val CLOSER = 2.5f

        /** The first view: the middle of the pond, with more to discover around it. */
        const val FIRST_ZOOM = 1.6f
    }
}
