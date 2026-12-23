package com.shivavashi.prana.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand palette — saffron/maroon, a calm devotional feel. Tune freely.
private val Saffron = Color(0xFFFF9933)
private val SaffronDark = Color(0xFFE07B1A)
private val Maroon = Color(0xFF7B1E1E)
private val Sand = Color(0xFFFFF4E6)
private val Charcoal = Color(0xFF1C1B1A)
private val OffWhite = Color(0xFFF5F0EA)

/** The background of a page for closed eyes, in every theme, so that it doesn't light up a dark room. */
val DarkRoom = Color(0xFF050505)

internal val LightColors = lightColorScheme(
    primary = Saffron,
    onPrimary = Color.White,
    secondary = Maroon,
    onSecondary = Color.White,
    background = Sand,
    onBackground = Charcoal,
    surface = OffWhite,
    onSurface = Charcoal,
)

internal val DarkColors = darkColorScheme(
    primary = SaffronDark,
    onPrimary = Color.Black,
    secondary = Maroon,
    onSecondary = Color.White,
    background = Charcoal,
    onBackground = OffWhite,
    surface = Color(0xFF26231F),
    onSurface = OffWhite,
)
