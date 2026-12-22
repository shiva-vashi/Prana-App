package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A lamp for every completed sankalpa, afloat where the four sections meet. */
internal fun DrawScope.drawDiyas(count: Int) {
    val drawn = min(count, MAX_DIYAS)
    repeat(drawn) {
        val out = if (drawn == 1) 0f else sqrt((it + HALF) / drawn) * (POOL - DIYA)
        val turn = it * DIYA_TURN
        drawDiya(POND_SIZE.center + Offset(cos(turn), sin(turn)) * out)
    }
}

private fun DrawScope.drawDiya(at: Offset) {
    drawCircle(Brush.radialGradient(listOf(Glow, Glow.copy(alpha = 0f)), at, DIYA * 3), DIYA * 3, at)
    drawArc(Clay, 0f, 180f, useCenter = true, at - Offset(DIYA, DIYA * HALF), Size(DIYA * 2, DIYA * 1.5f))
    drawOval(Oil, at + Offset(-DIYA, -DIYA * 0.05f), Size(DIYA * 2, DIYA * 0.6f))
    val flame = Path().apply {
        moveTo(at.x, at.y - DIYA * 1.4f)
        quadraticTo(at.x + DIYA * 0.65f, at.y - DIYA * 0.1f, at.x, at.y + DIYA * 0.25f)
        quadraticTo(at.x - DIYA * 0.65f, at.y - DIYA * 0.1f, at.x, at.y - DIYA * 1.4f)
        close()
    }
    drawPath(flame, Brush.verticalGradient(listOf(FlameTip, Flame), at.y - DIYA * 1.4f, at.y))
}

private val Glow = Color(0x99FFC04D)
private val Clay = Color(0xFFA9562B)
private val Oil = Color(0xFF6E3215)
private val Flame = Color(0xFFFFF0B0)
private val FlameTip = Color(0xFFFFA726)

private const val HALF = 0.5f
private const val POOL = 130f

/** Only so many fit; the summary has the number. */
private const val MAX_DIYAS = 24
private const val DIYA = 17f
private const val DIYA_TURN = (PI * 0.7639320225).toFloat()
