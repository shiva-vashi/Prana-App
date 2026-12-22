package com.shivavashi.prana.feature.lotus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A small pool where the paths cross, with a lamp for every completed sankalpa. */
internal fun DrawScope.drawDiyas(count: Int, colors: PondColors) {
    if (count == 0) return
    val middle = POND_SIZE.center
    drawCircle(colors.stone, POOL + PATH_WIDTH / 2, middle)
    drawCircle(colors.joint, POOL + PATH_WIDTH / 2, middle, style = Stroke(JOINT))
    drawCircle(colors.water, POOL, middle)
    val drawn = min(count, MAX_DIYAS)
    repeat(drawn) {
        val out = if (drawn == 1) 0f else sqrt((it + HALF) / drawn) * (POOL - DIYA * 2)
        val turn = it * DIYA_TURN
        drawDiya(middle + Offset(cos(turn), sin(turn)) * out)
    }
}

private fun DrawScope.drawDiya(at: Offset) {
    drawCircle(Glow, DIYA * 2, at)
    drawArc(Clay, 0f, 180f, useCenter = true, at - Offset(DIYA, DIYA * HALF), Size(DIYA * 2, DIYA * 1.5f))
    drawOval(Flame, at - Offset(DIYA * 0.3f, DIYA * 1.1f), Size(DIYA * 0.6f, DIYA * 1.3f))
}

private val Glow = Color(0x55FFC04D)
private val Clay = Color(0xFFA9562B)
private val Flame = Color(0xFFFFD86B)

private const val HALF = 0.5f
private const val POOL = 130f

/** Only so many fit; the summary has the number. */
private const val MAX_DIYAS = 24
private const val DIYA = 17f
private const val DIYA_TURN = (PI * 0.7639320225).toFloat()
