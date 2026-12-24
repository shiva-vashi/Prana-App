package com.shivavashi.prana.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector

/** The icons of Home's tiles: as in [PageIcons], with more detail, for 40 dp and larger. */
object TileIcons {
    val Japa: ImageVector by lazy {
        icon("Japa", 48f) {
            fill(Halo.over(4f, 2f, 44f, 42f), "M4 22a20 20 0 1 1 40 0a20 20 0 1 1 -40 0z")
            line(
                Color(0xFFBF360C),
                "M10 21a14 14 0 1 1 28 0a14 14 0 1 1 -28 0z",
                width = 1.4f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
                alpha = 0.45f,
            )
            fill(Saffron.over(21.2f, 4.2f, 26.8f, 9.8f), "M21.2 7a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(Gold.over(28.4f, 6.3f, 33.6f, 11.5f), "M28.4 8.9a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Saffron.over(33.3f, 11.2f, 38.9f, 16.8f), "M33.3 14a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(Gold.over(35.4f, 18.4f, 40.6f, 23.6f), "M35.4 21a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Saffron.over(33.3f, 25.2f, 38.9f, 30.8f), "M33.3 28a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(Gold.over(28.4f, 30.5f, 33.6f, 35.7f), "M28.4 33.1a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Gold.over(14.4f, 30.5f, 19.6f, 35.7f), "M14.4 33.1a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Saffron.over(9.1f, 25.2f, 14.7f, 30.8f), "M9.1 28a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(Gold.over(7.4f, 18.4f, 12.6f, 23.6f), "M7.4 21a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Saffron.over(9.1f, 11.2f, 14.7f, 16.8f), "M9.1 14a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(Gold.over(14.4f, 6.3f, 19.6f, 11.5f), "M14.4 8.9a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Vermilion.over(20.6f, 31.8f, 27.4f, 38.6f), "M20.6 35.2a3.4 3.4 0 1 1 6.8 0a3.4 3.4 0 1 1 -6.8 0z")
            line(
                Color(0xFFFFE082),
                "M20.6 35.2a3.4 3.4 0 1 1 6.8 0a3.4 3.4 0 1 1 -6.8 0z",
                width = 1f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
            )
            fill(Saffron.over(20.2f, 38.6f, 27.8f, 44f), "M24 38.6l-3.8 5.4h7.6L24 38.6z")
            line(Color(0xFFFFE082), "M24 38.6v5.4", width = 1f, join = StrokeJoin.Miter)
        }
    }

    /** A target with an arrow in its centre. */
    val Sankalpa: ImageVector by lazy {
        icon("Sankalpa", 48f) {
            fill(Color(0xFFF57C00), "M5 26a17 17 0 1 1 34 0a17 17 0 1 1 -34 0z")
            fill(Color(0xFFFFF3E0), "M10.8 26a11.2 11.2 0 1 1 22.4 0a11.2 11.2 0 1 1 -22.4 0z")
            fill(Color(0xFFD84315), "M16.6 26a5.4 5.4 0 1 1 10.8 0a5.4 5.4 0 1 1 -10.8 0z")
            line(Color(0xFF5D4037), "M22 26L37 11", width = 3.4f)
            fill(Color(0xFF00897B), "M34 14V8L40 3V9H46L41 14z")
        }
    }

    val Breathe: ImageVector by lazy {
        icon("Breathe", 48f) {
            fill(HaloTeal.over(4f, 4f, 44f, 44f), "M4 24a20 20 0 1 1 40 0a20 20 0 1 1 -40 0z")
            line(Peacock.over(6f, 7f, 31f, 17f), "M6 17h20a5 5 0 1 0-5-5", width = 3.2f, join = StrokeJoin.Miter)
            line(Color(0xFF00897B), "M6 25h30a6 6 0 1 1-6 6", width = 3.2f, join = StrokeJoin.Miter)
            line(Gold.over(6f, 33f, 24f, 41f), "M6 33h14a4 4 0 1 1-4 4", width = 3f, join = StrokeJoin.Miter)
            fill(Color(0xFFFFE082), "M12.2 11a1.8 1.8 0 1 1 3.6 0a1.8 1.8 0 1 1 -3.6 0z")
            fill(Color(0xFF4DD0E1), "M36.4 18a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Color(0xFF80CBC4), "M25.5 39a1.5 1.5 0 1 1 3 0a1.5 1.5 0 1 1 -3 0z")
        }
    }

    val Silence: ImageVector by lazy {
        icon("Silence", 48f) {
            fill(Indigo.over(3f, 3f, 45f, 45f), "M3 24a21 21 0 1 1 42 0a21 21 0 1 1 -42 0z", alpha = 0.14f)
            fill(Color(0xFF7986CB), "M18.6 11a5.4 5.4 0 1 1 10.8 0a5.4 5.4 0 1 1 -10.8 0z")
            fill(Color(0xFF5C6BC0), "M24 18c-5.2 0-8 3.6-8.6 8.4L14 34h20l-1.4-7.6C32 21.6 29.2 18 24 18z")
            fill(Color(0xFF7986CB), "M7 37.2c0-3.2 4-4.4 8-4.4h18c4 0 8 1.2 8 4.4s-4 4-8 4h-18c-4 0-8-.8-8-4z")
        }
    }

    val Lotus: ImageVector by lazy {
        icon("Lotus", 48f) {
            fill(HaloPink.over(3f, 2.99f, 45f, 45.01f), "M3 24a21 21 0 1 1 42 0a21 21 0 1 1 -42 0z")
            fill(
                Tulsi.over(10f, 37.5f, 38f, 41.5f),
                "M10 38.5c4.5 2.2 9.2 3 14 3s9.5-.8 14-3c-4-.8-9-1-14-1s-10 .2-14 1z",
            )
            fill(Color(0xFFF06292), "M24 37c-9.5-1-16-6.5-17.5-14 4.5.3 8.2 2.2 11.2 5.3L24 37z")
            fill(Color(0xFFF06292), "M24 37c9.5-1 16-6.5 17.5-14-4.5.3-8.2 2.2-11.2 5.3L24 37z")
            fill(
                LotusPink.over(15f, 19.5f, 33f, 37f),
                "M24 37c-6.5-4.5-9-11.5-9-17.5 3.6 1.5 6.4 4.2 9 8 2.6-3.8 5.4-6.5 9-8 0 6-2.5 13-9 " +
                    "17.5z",
            )
            fill(Color(0xFFFCE4EC), "M24 29C21 22 21 14 24 8.5c3 5.5 3 13.5 0 20.5z")
            line(
                Color(0xFFC2185B),
                "M24 29C21 22 21 14 24 8.5c3 5.5 3 13.5 0 20.5z",
                width = 1f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
            )
            fill(Gold.over(21.4f, 28.4f, 26.6f, 33.6f), "M21.4 31a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
        }
    }

    val More: ImageVector by lazy {
        icon("More", 48f) {
            fill(Color(0xFF00897B), "M5 24a19 19 0 1 1 38 0a19 19 0 1 1 -38 0z")
            fill(
                Color(0xFFFFF8E1),
                "M12 24a3 3 0 1 1 6 0a3 3 0 1 1 -6 0zM21 24a3 3 0 1 1 6 0a3 3 0 1 1 -6 0zM30" +
                    " 24a3 3 0 1 1 6 0a3 3 0 1 1 -6 0z",
            )
        }
    }
}
