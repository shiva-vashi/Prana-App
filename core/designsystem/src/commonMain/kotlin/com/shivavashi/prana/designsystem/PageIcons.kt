package com.shivavashi.prana.designsystem

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The colourful icons for the app's pages, on Home's shortcuts, the widget and the More page; [TileIcons] has larger
 * ones. The same on every phone. Draw them with [PageIcon]. The widget saves their names, and the widget module's
 * `drawable` folder has copies of three for the widget picker.
 */
object PageIcons {
    val Japa: ImageVector by lazy {
        icon("Japa", 24f) {
            fill(Halo.over(3f, 2f, 21f, 20f), "M3 11a9 9 0 1 1 18 0a9 9 0 1 1 -18 0z")
            line(
                Color(0xFFD84315),
                "M5.2 11a6.8 6.8 0 1 1 13.6 0a6.8 6.8 0 1 1 -13.6 0z",
                width = 1f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
                alpha = 0.5f,
            )
            fill(Saffron.over(10.4f, 2.6f, 13.6f, 5.8f), "M10.4 4.2a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Gold.over(15.7f, 5.2f, 18.9f, 8.4f), "M15.7 6.8a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Saffron.over(17f, 10.4f, 20.2f, 13.6f), "M17 12a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Gold.over(14.4f, 14.9f, 17.6f, 18.1f), "M14.4 16.5a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Gold.over(6.4f, 14.9f, 9.6f, 18.1f), "M6.4 16.5a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Saffron.over(3.8f, 10.4f, 7f, 13.6f), "M3.8 12a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Gold.over(5.1f, 5.2f, 8.3f, 8.4f), "M5.1 6.8a1.6 1.6 0 1 1 3.2 0a1.6 1.6 0 1 1 -3.2 0z")
            fill(Vermilion.over(10.1f, 15.9f, 13.9f, 19.7f), "M10.1 17.8a1.9 1.9 0 1 1 3.8 0a1.9 1.9 0 1 1 -3.8 0z")
            fill(Color(0xFFE65100), "M12 19.7l-1.8 2.5h3.6L12 19.7z")
        }
    }

    val Sankalpa: ImageVector by lazy {
        icon("Sankalpa", 24f) {
            fill(Halo.over(2f, 2f, 22f, 22f), "M2 12a10 10 0 1 1 20 0a10 10 0 1 1 -20 0z")
            fill(Saffron.over(4f, 4f, 20f, 20f), "M4 12a8 8 0 1 1 16 0a8 8 0 1 1 -16 0z")
            fill(Color(0xFFFFF3E0), "M7 12a5 5 0 1 1 10 0a5 5 0 1 1 -10 0z")
            fill(Vermilion.over(9.5f, 9.5f, 14.5f, 14.5f), "M9.5 12a2.5 2.5 0 1 1 5 0a2.5 2.5 0 1 1 -5 0z")
            line(
                Color(0xFFF9A825),
                "M12 2.5v2.2M12 19.3v2.2M2.5 12h2.2M19.3 12h2.2",
                width = 1.8f,
                join = StrokeJoin.Miter,
            )
        }
    }

    val Breathe: ImageVector by lazy {
        icon("Breathe", 24f) {
            fill(HaloTeal.over(2f, 2f, 22f, 22f), "M2 12a10 10 0 1 1 20 0a10 10 0 1 1 -20 0z")
            line(
                Peacock.over(3.5f, 4f, 15f, 9f),
                "M3.5 9h9a2.5 2.5 0 1 0-2.5-2.5",
                width = 2.1f,
                join = StrokeJoin.Miter,
            )
            line(Color(0xFF00897B), "M3.5 13h13.5a3 3 0 1 1-3 3", width = 2.1f, join = StrokeJoin.Miter)
            line(Color(0xFFF9A825), "M3.5 17h7.2a2 2 0 1 1-2 2", width = 2f, join = StrokeJoin.Miter)
        }
    }

    val BoxBreath: ImageVector by lazy {
        icon("BoxBreath", 24f) {
            fill(
                HaloTeal.over(4.5f, 4.5f, 19.5f, 19.5f),
                "M8 4.5h8a3.5 3.5 0 0 1 3.5 3.5v8a3.5 3.5 0 0 1 -3.5 3.5h-8a3.5 3.5 0 0 1 -3.5 " +
                    "-3.5v-8a3.5 3.5 0 0 1 3.5 -3.5z",
            )
            line(
                Peacock.over(4.5f, 4.5f, 19.5f, 19.5f),
                "M8 4.5h8a3.5 3.5 0 0 1 3.5 3.5v8a3.5 3.5 0 0 1 -3.5 3.5h-8a3.5 3.5 0 0 1 -3.5 " +
                    "-3.5v-8a3.5 3.5 0 0 1 3.5 -3.5z",
                width = 2.2f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
            )
            line(
                Color(0xFFF9A825),
                "M9.5 4.5l2.5-2 2.5 2M19.5 9.5l2 2.5-2 2.5M14.5 19.5l-2.5 2-2.5-2M4.5 14.5l-2-2.5 " +
                    "2-2.5",
                width = 1.4f,
            )
            fill(Gold.over(9.7f, 9.7f, 14.3f, 14.3f), "M9.7 12a2.3 2.3 0 1 1 4.6 0a2.3 2.3 0 1 1 -4.6 0z")
        }
    }

    val Om: ImageVector by lazy {
        icon("Om", 24f) {
            line(
                Color(0xFFB16F3D),
                "M15.42 20.90h0.01M18.43 19.16h0.01M20.66 16.50h0.01M21.85 13.24h0.01M21.85 " +
                    "9.76h0.01M20.66 6.50h0.01M18.43 3.84h0.01M15.42 2.10h0.01M12.00 1.50h0.01M8.58 " +
                    "2.10h0.01M5.57 3.84h0.01M3.34 6.50h0.01M2.15 9.76h0.01M2.15 13.24h0.01M3.34 " +
                    "16.50h0.01M5.57 19.16h0.01M8.58 20.90h0.01",
                width = 2.5f,
            )
            line(Color(0xFFA87511), "M12 21.5h0.01", width = 3.4f)
            line(
                Color(0xFFCA610E),
                "M7.6 8C8.4 6.9 11 6.9 11 8.9C11 10.2 9.7 10.5 9.1 10.5C10.5 10.5 11.8 11 11.8 " +
                    "12.7C11.8 14.9 8.7 15.4 7.3 13.6M11.4 11.3C12.7 11.6 13.2 10.5 14.5 10.5C16.2 10.5 " +
                    "17 11.6 16.7 13C16.4 14.3 14.8 14.3 14.5 13.2M12.6 7.3C13.4 8.6 15.6 8.6 16.4 " +
                    "7.3M14.5 5.6h0.01",
                width = 1.7f,
            )
        }
    }

    val Silence: ImageVector by lazy {
        icon("Silence", 24f) {
            fill(Color(0xFFEDE7F6), "M2.5 12a9.5 9.5 0 1 1 19 0a9.5 9.5 0 1 1 -19 0z")
            fill(Indigo.over(3.5f, 5.5f, 11f, 18.5f), "M11 5.5L6.5 9.2H3.5v5.6h3l4.5 3.7V5.5z")
            line(
                LotusPink.over(15.5f, 9.5f, 20.3f, 14.5f),
                "M15.5 9.5l4.8 5M20.3 9.5l-4.8 5",
                width = 2f,
                join = StrokeJoin.Miter,
            )
        }
    }

    val Lotus: ImageVector by lazy {
        icon("Lotus", 24f) {
            fill(HaloPink.over(2f, 2f, 22f, 22f), "M2 12a10 10 0 1 1 20 0a10 10 0 1 1 -20 0z")
            fill(Color(0xFFF06292), "M12 19c-4.8-.6-8.3-3.4-9-7.4 2.4.2 4.4 1.3 6 3")
            fill(Color(0xFFF06292), "M12 19c4.8-.6 8.3-3.4 9-7.4-2.4.2-4.4 1.3-6 3")
            fill(
                LotusPink.over(7.5f, 9.5f, 16.5f, 19f),
                "M12 19c-3.5-2.6-4.5-6.4-4.5-9.5 1.8.8 3.2 2.2 4.5 4 1.3-1.8 2.7-3.2 4.5-4 0 3.1-1 " +
                    "6.9-4.5 9.5z",
            )
            fill(Color(0xFFFCE4EC), "M12 13.5C10.6 10.2 10.6 6.8 12 4.2c1.4 2.6 1.4 6 0 9.3z")
            line(
                Color(0xFFAD1457),
                "M12 13.5C10.6 10.2 10.6 6.8 12 4.2c1.4 2.6 1.4 6 0 9.3z",
                width = 0.7f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
            )
            fill(Gold.over(10.6f, 14.1f, 13.4f, 16.9f), "M10.6 15.5a1.4 1.4 0 1 1 2.8 0a1.4 1.4 0 1 1 -2.8 0z")
        }
    }

    val Group: ImageVector by lazy {
        icon("Group", 24f) {
            fill(Saffron.over(6f, 5.3f, 12.4f, 11.7f), "M6 8.5a3.2 3.2 0 1 1 6.4 0a3.2 3.2 0 1 1 -6.4 0z")
            fill(Saffron.over(3.5f, 13.6f, 14.9f, 18.8f), "M3.5 18.8c0-3.2 2.5-5.2 5.7-5.2s5.7 2 5.7 5.2")
            fill(Peacock.over(13.8f, 7f, 19f, 12.2f), "M13.8 9.6a2.6 2.6 0 1 1 5.2 0a2.6 2.6 0 1 1 -5.2 0z")
            fill(Peacock.over(15.4f, 14.2f, 20.5f, 18.8f), "M15.4 14.2c2.8.3 5.1 2.2 5.1 4.6")
        }
    }

    val Insights: ImageVector by lazy {
        icon("Insights", 24f) {
            line(Color(0xFF5D4037), "M3.5 19.5h17", width = 1.6f, join = StrokeJoin.Miter)
            fill(
                Indigo.over(5f, 13f, 8.5f, 19.5f),
                "M6 13h1.5a1 1 0 0 1 1 1v4.5a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-4.5a1 1 0 0 1 1 -1z",
            )
            fill(
                Peacock.over(10.2f, 9f, 13.7f, 19.5f),
                "M11.2 9h1.5a1 1 0 0 1 1 1v8.5a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-8.5a1 1 0 0 1 1 " +
                    "-1z",
            )
            fill(
                Saffron.over(15.4f, 5.5f, 18.9f, 19.5f),
                "M16.4 5.5h1.5a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-12a1 1 0 0 1 1 " +
                    "-1z",
            )
            line(Gold.over(6f, 4f, 17f, 10.5f), "M6 10.5l5.5-4.5 5.5-2", width = 1.6f, join = StrokeJoin.Miter)
        }
    }

    val NewSankalpa: ImageVector by lazy {
        icon("NewSankalpa", 24f) {
            fill(Saffron.over(3.5f, 5f, 18.5f, 20f), "M3.5 12.5a7.5 7.5 0 1 1 15 0a7.5 7.5 0 1 1 -15 0z")
            fill(Color(0xFFFFF3E0), "M6.5 12.5a4.5 4.5 0 1 1 9 0a4.5 4.5 0 1 1 -9 0z")
            fill(Vermilion.over(8.9f, 10.4f, 13.1f, 14.6f), "M8.9 12.5a2.1 2.1 0 1 1 4.2 0a2.1 2.1 0 1 1 -4.2 0z")
            fill(Tulsi.over(13.8f, 2f, 22.2f, 10.4f), "M13.8 6.2a4.2 4.2 0 1 1 8.4 0a4.2 4.2 0 1 1 -8.4 0z")
            line(Color(0xFFFFFFFF), "M18 4.2v4M16 6.2h4", width = 1.6f, join = StrokeJoin.Miter)
        }
    }

    val Reminder: ImageVector by lazy {
        icon("Reminder", 24f) {
            fill(Halo.over(3f, 3f, 21f, 21f), "M3 12a9 9 0 1 1 18 0a9 9 0 1 1 -18 0z")
            fill(Gold.over(4.5f, 5.7f, 19.5f, 17.8f), "M17.5 15.8v-4.6a5.5 5.5 0 1 0-11 0v4.6l-2 2h15l-2-2z")
            fill(Vermilion.over(10.2f, 17.4f, 13.8f, 21f), "M10.2 19.2a1.8 1.8 0 1 1 3.6 0a1.8 1.8 0 1 1 -3.6 0z")
            fill(Color(0xFFE65100), "M10.9 4.2a1.1 1.1 0 1 1 2.2 0a1.1 1.1 0 1 1 -2.2 0z")
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings", 24f) {
            fill(
                Indigo.over(1f, 1f, 23f, 23f),
                "M19.4 15a1.6 1.6 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.6 1.6 0 0 0-1.8-.3 " +
                    "1.6 1.6 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.6 1.6 0 0 0-1-1.5 1.6 1.6 0 0 " +
                    "0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.6 1.6 0 0 0 .3-1.8 1.6 1.6 0 0 0-1.5-1H3a2 " +
                    "2 0 1 1 0-4h.1a1.6 1.6 0 0 0 1.5-1 1.6 1.6 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 " +
                    "2.8-2.8l.1.1a1.6 1.6 0 0 0 1.8.3h.1a1.6 1.6 0 0 0 .9-1.5V3a2 2 0 1 1 4 0v.1a1.6 1.6 " +
                    "0 0 0 1 1.5 1.6 1.6 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.6 1.6 0 0 0-.3 " +
                    "1.8v.1a1.6 1.6 0 0 0 1.5.9H21a2 2 0 1 1 0 4h-.1a1.6 1.6 0 0 0-1.5 1z",
            )
            fill(Gold.over(8.6f, 8.6f, 15.4f, 15.4f), "M8.6 12a3.4 3.4 0 1 1 6.8 0a3.4 3.4 0 1 1 -6.8 0z")
        }
    }

    val Shortcuts: ImageVector by lazy {
        icon("Shortcuts", 24f) {
            fill(
                Saffron.over(3.5f, 3.5f, 10f, 10f),
                "M5.3 3.5h2.9a1.8 1.8 0 0 1 1.8 1.8v2.9a1.8 1.8 0 0 1 -1.8 1.8h-2.9a1.8 1.8 0 0 1 " +
                    "-1.8 -1.8v-2.9a1.8 1.8 0 0 1 1.8 -1.8z",
            )
            fill(
                Peacock.over(13.5f, 3.5f, 20f, 10f),
                "M15.3 3.5h2.9a1.8 1.8 0 0 1 1.8 1.8v2.9a1.8 1.8 0 0 1 -1.8 1.8h-2.9a1.8 1.8 0 0 1 " +
                    "-1.8 -1.8v-2.9a1.8 1.8 0 0 1 1.8 -1.8z",
            )
            fill(
                LotusPink.over(3.5f, 13.5f, 10f, 20f),
                "M5.3 13.5h2.9a1.8 1.8 0 0 1 1.8 1.8v2.9a1.8 1.8 0 0 1 -1.8 1.8h-2.9a1.8 1.8 0 0 1 " +
                    "-1.8 -1.8v-2.9a1.8 1.8 0 0 1 1.8 -1.8z",
            )
            fill(Vermilion.over(13f, 11.54f, 21.86f, 20.8f), "M13 20.8l1.2-3.8 5-5a1.5 1.5 0 0 1 2.2 2.2l-5 5-3.4 1.6z")
        }
    }

    val Backup: ImageVector by lazy {
        icon("Backup", 24f) {
            fill(
                Peacock.over(2.3f, 5.26f, 21.72f, 18.5f),
                "M6.2 18.5h11.6a4 4 0 0 0 .8-7.9A5.6 5.6 0 0 0 7.6 9.4a3.6 3.6 0 0 0-1.4 9.1z",
            )
            line(Color(0xFFFFE082), "M12 10.8v5.8m0-5.8l-2.3 2.3m2.3-2.3l2.3 2.3", width = 2f)
        }
    }

    val Privacy: ImageVector by lazy {
        icon("Privacy", 24f) {
            fill(
                Tulsi.over(4.8f, 3f, 19.2f, 21.1f),
                "M12 3l7.2 3v5.5c0 4.7-3.1 8.5-7.2 9.6-4.1-1.1-7.2-4.9-7.2-9.6V6L12 3z",
            )
            fill(
                Gold.over(9.3f, 11f, 14.7f, 15.2f),
                "M10.4 11h3.2a1.1 1.1 0 0 1 1.1 1.1v2a1.1 1.1 0 0 1 -1.1 1.1h-3.2a1.1 1.1 0 0 1 -1.1 " +
                    "-1.1v-2a1.1 1.1 0 0 1 1.1 -1.1z",
            )
            line(Color(0xFFFFF8E1), "M10.4 11V9.3a1.6 1.6 0 0 1 3.2 0V11", width = 1.5f, join = StrokeJoin.Miter)
        }
    }

    val About: ImageVector by lazy {
        icon("About", 24f) {
            fill(Plum.over(3f, 3f, 21f, 21f), "M3 12a9 9 0 1 1 18 0a9 9 0 1 1 -18 0z")
            line(Color(0xFFFFF8E1), "M12 11v5.2", width = 2.2f, join = StrokeJoin.Miter)
            fill(Gold.over(10.7f, 6.5f, 13.3f, 9.1f), "M10.7 7.8a1.3 1.3 0 1 1 2.6 0a1.3 1.3 0 1 1 -2.6 0z")
        }
    }

    val Licences: ImageVector by lazy {
        icon("Licences", 24f) {
            fill(
                Sandal.over(4.5f, 4f, 18.5f, 21f),
                "M5.5 4h8.5l4.5 4.5v11.5a1 1 0 0 1-1 1h-12a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z",
            )
            line(
                Color(0xFFD84315),
                "M5.5 4h8.5l4.5 4.5v11.5a1 1 0 0 1-1 1h-12a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z",
                width = 1.2f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
            )
            fill(Gold.over(14f, 4f, 18.5f, 8.5f), "M14 4v4.5h4.5")
            line(Color(0xFFBF360C), "M8.5 12h7M8.5 15.5h4.8", width = 1.5f, join = StrokeJoin.Miter)
        }
    }

    val More: ImageVector by lazy {
        icon("More", 24f) {
            fill(
                Saffron.over(4f, 4f, 10.8f, 10.8f),
                "M6 4h2.8a2 2 0 0 1 2 2v2.8a2 2 0 0 1 -2 2h-2.8a2 2 0 0 1 -2 -2v-2.8a2 2 0 0 1 2 -2z",
            )
            fill(
                Peacock.over(13.2f, 4f, 20f, 10.8f),
                "M15.2 4h2.8a2 2 0 0 1 2 2v2.8a2 2 0 0 1 -2 2h-2.8a2 2 0 0 1 -2 -2v-2.8a2 2 0 0 1 2 " +
                    "-2z",
            )
            fill(
                LotusPink.over(4f, 13.2f, 10.8f, 20f),
                "M6 13.2h2.8a2 2 0 0 1 2 2v2.8a2 2 0 0 1 -2 2h-2.8a2 2 0 0 1 -2 -2v-2.8a2 2 0 0 1 2 " +
                    "-2z",
            )
            fill(
                Gold.over(13.2f, 13.2f, 20f, 20f),
                "M15.2 13.2h2.8a2 2 0 0 1 2 2v2.8a2 2 0 0 1 -2 2h-2.8a2 2 0 0 1 -2 -2v-2.8a2 2 0 0 1 " +
                    "2 -2z",
            )
        }
    }

    val CrashReport: ImageVector by lazy {
        icon("CrashReport", 24f) {
            fill(Vermilion.over(3f, 3.5f, 21f, 19.5f), "M12 3.5L3 19.5h18L12 3.5z")
            line(Color(0xFFFFF8E1), "M12 9.5v4.5", width = 2.2f, join = StrokeJoin.Miter)
            fill(Gold.over(10.8f, 15.6f, 13.2f, 18f), "M10.8 16.8a1.2 1.2 0 1 1 2.4 0a1.2 1.2 0 1 1 -2.4 0z")
        }
    }

    val Feedback: ImageVector by lazy {
        icon("Feedback", 24f) {
            fill(
                LotusPink.over(4f, 4f, 20f, 20f),
                "M4 5.5A1.5 1.5 0 0 1 5.5 4h13A1.5 1.5 0 0 1 20 5.5v9A1.5 1.5 0 0 1 18.5 16H9l-5 " +
                    "4V5.5z",
            )
            line(Color(0xFFFFF8E1), "M8 8.8h8M8 12h5", width = 1.7f, join = StrokeJoin.Miter)
        }
    }

    val Updates: ImageVector by lazy {
        icon("Updates", 24f) {
            line(Tulsi.over(4f, 3.91f, 20f, 19.91f), "M20 12a8 8 0 1 1-2.3-5.7", width = 2.4f, join = StrokeJoin.Miter)
            line(Gold.over(15f, 4.2f, 20f, 9.2f), "M20 4.2v5h-5", width = 2.2f)
            fill(Gold.over(10f, 10f, 14f, 14f), "M10 12a2 2 0 1 1 4 0a2 2 0 1 1 -4 0z")
        }
    }

    val Share: ImageVector by lazy {
        icon("Share", 24f) {
            line(
                Gold.over(8.5f, 6.8f, 15.5f, 17.2f),
                "M8.5 10.6l7-3.8M8.5 13.4l7 3.8",
                width = 2f,
                join = StrokeJoin.Miter,
            )
            fill(Saffron.over(15f, 2.7f, 20.6f, 8.3f), "M15 5.5a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(Peacock.over(3.4f, 9.2f, 9f, 14.8f), "M3.4 12a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
            fill(LotusPink.over(15f, 15.7f, 20.6f, 21.3f), "M15 18.5a2.8 2.8 0 1 1 5.6 0a2.8 2.8 0 1 1 -5.6 0z")
        }
    }

    val Language: ImageVector by lazy {
        icon("Language", 24f) {
            fill(Peacock.over(3f, 3f, 21f, 21f), "M3 12a9 9 0 1 1 18 0a9 9 0 1 1 -18 0z")
            line(Color(0xFFFFE082), "M3.2 12h17.6", width = 1.5f, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
            line(
                Color(0xFFFFF8E1),
                "M7.8 12a4.2 8.8 0 1 1 8.4 0a4.2 8.8 0 1 1 -8.4 0z",
                width = 1.5f,
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
            )
        }
    }

    val all: List<ImageVector> by lazy {
        listOf(
            Japa,
            Sankalpa,
            Breathe,
            BoxBreath,
            Om,
            Silence,
            Lotus,
            Group,
            Insights,
            NewSankalpa,
            Reminder,
            Settings,
            Shortcuts,
            Backup,
            Privacy,
            About,
            Licences,
            More,
            CrashReport,
            Feedback,
            Updates,
            Share,
            Language,
        )
    }

    /** The icon with this [name], if there is one. */
    fun named(name: String): ImageVector? = all.find { it.name == name }
}

/**
 * One of [PageIcons] or [TileIcons], in its own colours. Screen readers skip it: what it stands next to says its name.
 */
@Composable
fun PageIcon(icon: ImageVector, modifier: Modifier = Modifier) =
    Icon(icon, contentDescription = null, modifier, tint = Color.Unspecified)
