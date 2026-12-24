package com.shivavashi.prana.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The app's colours, in variants with more contrast where text or signs are drawn in them. Keep text
// easy to read (`ColorTest`).
private val Blue = Color(0xFF0040DD)
private val BlueNight = Color(0xFF409CFF)
private val Green = Color(0xFF1B7A34)
private val GreenNight = Color(0xFF30DB5B)
private val Red = Color(0xFFC4000F)
private val RedNight = Color(0xFFFF6961)
private val PageGrey = Color(0xFFF2F2F7)
private val CardNight = Color(0xFF1C1C1E)
private val RaisedNight = Color(0xFF2C2C2E)
private val BlueTint = Color(0xFFDCE6FF)
private val BlueTintNight = Color(0xFF1B2B4A)

/** Of a switch that is on, in both themes. */
internal val SwitchGreen = Color(0xFF34C759)

/** The background of a page for closed eyes, in every theme, so that it doesn't light up a dark room. */
val DarkRoom = Color(0xFF050505)

/**
 * `background` and `surface` are the page, `surfaceContainerHighest` a card, `surfaceContainerHigh` a dialog,
 * `surfaceContainer` a menu, `surfaceVariant` the see-through grey of fields, soft buttons and tracks, and
 * `surfaceBright` the chosen part of a [com.shivavashi.prana.designsystem.ChoiceBar].
 */
internal val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = BlueTint,
    onPrimaryContainer = Color.Black,
    secondary = Blue,
    onSecondary = Color.White,
    secondaryContainer = BlueTint,
    onSecondaryContainer = Color.Black,
    tertiary = Green,
    onTertiary = Color.White,
    tertiaryContainer = BlueTint,
    onTertiaryContainer = Color.Black,
    error = Red,
    onError = Color.White,
    errorContainer = Red,
    onErrorContainer = Color.White,
    background = PageGrey,
    onBackground = Color.Black,
    surface = PageGrey,
    onSurface = Color.Black,
    surfaceVariant = Color(0x1F767680),
    onSurfaceVariant = Color(0xFF5C5C61),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFFD1D1D6),
)

internal val DarkColors = darkColorScheme(
    primary = BlueNight,
    onPrimary = Color.Black,
    primaryContainer = BlueTintNight,
    onPrimaryContainer = Color.White,
    secondary = BlueNight,
    onSecondary = Color.Black,
    secondaryContainer = BlueTintNight,
    onSecondaryContainer = Color.White,
    tertiary = GreenNight,
    onTertiary = Color.Black,
    tertiaryContainer = BlueTintNight,
    onTertiaryContainer = Color.White,
    error = RedNight,
    onError = Color.Black,
    errorContainer = Red,
    onErrorContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0x3D767680),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceBright = Color(0xFF636366),
    surfaceContainerLowest = CardNight,
    surfaceContainerLow = CardNight,
    surfaceContainer = RaisedNight,
    surfaceContainerHigh = RaisedNight,
    surfaceContainerHighest = CardNight,
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFF48484A),
)
