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

    val Sankalpa: ImageVector by lazy {
        icon("Sankalpa", 48f) {
            fill(Halo.over(3f, 2.99f, 45f, 45.01f), "M3 24a21 21 0 1 1 42 0a21 21 0 1 1 -42 0z")
            fill(Saffron.over(8f, 8f, 40f, 40f), "M8 24a16 16 0 1 1 32 0a16 16 0 1 1 -32 0z")
            fill(Color(0xFFFFF3E0), "M12 24a12 12 0 1 1 24 0a12 12 0 1 1 -24 0z")
            fill(Gold.over(16f, 16f, 32f, 32f), "M16 24a8 8 0 1 1 16 0a8 8 0 1 1 -16 0z")
            fill(Vermilion.over(20f, 20f, 28f, 28f), "M20 24a4 4 0 1 1 8 0a4 4 0 1 1 -8 0z")
            fill(Color(0xFFFFE082), "M22.6 24a1.4 1.4 0 1 1 2.8 0a1.4 1.4 0 1 1 -2.8 0z")
            fill(
                Vermilion.over(4f, 4f, 44f, 44f),
                "M24 4l1.8 4.2h-3.6L24 4zM24 44l1.8-4.2h-3.6L24 44zM4 24l4.2 1.8v-3.6L4 24zM44 " +
                    "24l-4.2 1.8v-3.6L44 24z",
            )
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
            fill(Indigo.over(5f, 5f, 43f, 43f), "M5 24a19 19 0 1 1 38 0a19 19 0 1 1 -38 0z", alpha = 0.14f)
            fill(Indigo.over(6.5f, 10f, 22f, 38f), "M22 10l-9 7.8H6.5v12.4H13l9 7.8V10z")
            line(Color(0xFFC5CAE9), "M22 14v20", width = 1.4f, join = StrokeJoin.Miter, alpha = 0.7f)
            fill(
                LotusPink.over(27f, 16.5f, 42f, 31.5f),
                "M27 24a7.5 7.5 0 1 1 15 0a7.5 7.5 0 1 1 -15 0z",
                alpha = 0.18f,
            )
            line(
                LotusPink.over(30.5f, 20f, 38.5f, 28f),
                "M30.5 20l8 8M38.5 20l-8 8",
                width = 3f,
                join = StrokeJoin.Miter,
            )
            fill(Color(0xFFFFE082), "M12.7 24a1.8 1.8 0 1 1 3.6 0a1.8 1.8 0 1 1 -3.6 0z")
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
            fill(
                Saffron.over(8f, 8f, 21.5f, 21.5f),
                "M12 8h5.5a4 4 0 0 1 4 4v5.5a4 4 0 0 1 -4 4h-5.5a4 4 0 0 1 -4 -4v-5.5a4 4 0 0 1 4 -4z",
            )
            fill(
                Peacock.over(26.5f, 8f, 40f, 21.5f),
                "M30.5 8h5.5a4 4 0 0 1 4 4v5.5a4 4 0 0 1 -4 4h-5.5a4 4 0 0 1 -4 -4v-5.5a4 4 0 0 1 4 " +
                    "-4z",
            )
            fill(
                LotusPink.over(8f, 26.5f, 21.5f, 40f),
                "M12 26.5h5.5a4 4 0 0 1 4 4v5.5a4 4 0 0 1 -4 4h-5.5a4 4 0 0 1 -4 -4v-5.5a4 4 0 0 1 4 " +
                    "-4z",
            )
            fill(
                Gold.over(26.5f, 26.5f, 40f, 40f),
                "M30.5 26.5h5.5a4 4 0 0 1 4 4v5.5a4 4 0 0 1 -4 4h-5.5a4 4 0 0 1 -4 -4v-5.5a4 4 0 0 1 " +
                    "4 -4z",
            )
            fill(Color(0xFFFFF3E0), "M12.45 14.75a2.3 2.3 0 1 1 4.6 0a2.3 2.3 0 1 1 -4.6 0z")
            fill(Color(0xFFE0F7FA), "M30.95 14.75a2.3 2.3 0 1 1 4.6 0a2.3 2.3 0 1 1 -4.6 0z")
            fill(Color(0xFFFCE4EC), "M12.45 33.25a2.3 2.3 0 1 1 4.6 0a2.3 2.3 0 1 1 -4.6 0z")
            fill(Color(0xFFFFF8E1), "M30.95 33.25a2.3 2.3 0 1 1 4.6 0a2.3 2.3 0 1 1 -4.6 0z")
        }
    }
}
