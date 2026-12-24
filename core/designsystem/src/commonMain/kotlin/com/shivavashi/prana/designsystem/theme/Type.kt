package com.shivavashi.prana.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The app's text sizes, in the phone's own font. */
internal val PranaTypography = Typography().run {
    copy(
        headlineLarge = headlineLarge.sized(34, 41, FontWeight.Bold),
        headlineMedium = headlineMedium.sized(28, 34, FontWeight.Normal),
        headlineSmall = headlineSmall.sized(24, 30, FontWeight.Normal),
        titleLarge = titleLarge.sized(22, 28, FontWeight.SemiBold),
        titleMedium = titleMedium.sized(17, 22, FontWeight.SemiBold),
        titleSmall = titleSmall.sized(15, 20, FontWeight.SemiBold),
        bodyLarge = bodyLarge.sized(17, 22, FontWeight.Normal),
        bodyMedium = bodyMedium.sized(15, 20, FontWeight.Normal),
        bodySmall = bodySmall.sized(13, 18, FontWeight.Normal),
        labelLarge = labelLarge.sized(17, 22, FontWeight.Normal),
        labelMedium = labelMedium.sized(13, 18, FontWeight.Normal),
        labelSmall = labelSmall.sized(11, 13, FontWeight.Normal),
    )
}

private fun TextStyle.sized(size: Int, lineHeight: Int, weight: FontWeight) =
    copy(fontSize = size.sp, lineHeight = lineHeight.sp, fontWeight = weight, letterSpacing = 0.sp)
