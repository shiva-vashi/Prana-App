package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import com.shivavashi.prana.model.PondSection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// The pond has its own units; [PondCamera] turns them into pixels.
private const val SECTION_WIDTH = 1_000f
private const val SECTION_HEIGHT = 1_300f

/** The stone path between the sections, and the bank around them. */
internal const val PATH_WIDTH = 60f
internal val POND_SIZE = Size(2 * SECTION_WIDTH + 3 * PATH_WIDTH, 2 * SECTION_HEIGHT + 3 * PATH_WIDTH)

/** Red and yellow above, blue and violet below. */
internal val PondSection.area: Rect
    get() = Rect(
        Offset(
            PATH_WIDTH + ordinal % 2 * (SECTION_WIDTH + PATH_WIDTH),
            PATH_WIDTH + ordinal / 2 * (SECTION_HEIGHT + PATH_WIDTH),
        ),
        Size(SECTION_WIDTH, SECTION_HEIGHT),
    )

internal fun sectionAt(point: Offset): PondSection? = PondSection.entries.firstOrNull { point in it.area }

/** Where a section's flower number [index] floats: on a spiral around the growing one, like seeds in a sunflower. */
internal fun PondSection.place(index: Int): Offset {
    val share = sqrt((index + SPIRAL_START) / (MAX_DRAWN + SPIRAL_START))
    val turn = index * GOLDEN_ANGLE
    return area.center + Offset(
        cos(turn) * share * (SECTION_WIDTH / 2 - SPIRAL_MARGIN),
        sin(turn) * share * (SECTION_HEIGHT / 2 - SPIRAL_MARGIN),
    )
}

/** The part of the pond in view: [center] is a point in the pond, and at [zoom] 1 all of it fits. */
internal data class PondCamera(val zoom: Float = 1f, val center: Offset = POND_SIZE.center) {

    /** Pixels per pond unit. */
    fun scale(view: Size): Float = zoom * min(view.width / POND_SIZE.width, view.height / POND_SIZE.height)

    fun toPond(point: Offset, view: Size): Offset = center + (point - view.center) / scale(view)

    /** After two fingers around [centroid] moved by [pan] and spread by [spread]. */
    fun moved(centroid: Offset, pan: Offset, spread: Float, view: Size): PondCamera {
        val held = toPond(centroid, view)
        val zoomed = copy(zoom = (zoom * spread).coerceIn(1f, MAX_ZOOM))
        return zoomed.copy(center = held - (centroid + pan - view.center) / zoomed.scale(view)).within(view)
    }

    fun zoomed(by: Float, view: Size): PondCamera = moved(view.center, Offset.Zero, by, view)

    /** On the way to [other]. */
    fun towards(other: PondCamera, share: Float) = PondCamera(
        zoom = zoom + (other.zoom - zoom) * share,
        center = center + (other.center - center) * share,
    )

    /** Never looks past the bank, as far as the pond is larger than the view. */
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
        const val MAX_ZOOM = 8f

        /** Shows all of [section]. */
        fun on(section: PondSection, view: Size): PondCamera {
            val fit = min(view.width / section.area.width, view.height / section.area.height)
            return PondCamera(fit / PondCamera().scale(view), section.area.center).within(view)
        }
    }
}

private val GOLDEN_ANGLE = (PI * (3 - sqrt(5.0))).toFloat()

/** Leaves room in the middle for the growing flower. */
private const val SPIRAL_START = 16f
private const val SPIRAL_MARGIN = 60f
