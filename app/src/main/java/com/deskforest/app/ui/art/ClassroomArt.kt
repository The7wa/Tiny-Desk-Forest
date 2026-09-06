package com.deskforest.app.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin

// ============ 卡通教室场景 ============
// bgId: bg_classic/bg_night/bg_sakura/bg_winter; deskId: desk_wood/desk_rainbow/desk_star
// outfit: outfit_blue/outfit_pink/outfit_green; state: 0写作 1托腮休息 2空闲

@Composable
fun ClassroomScene(
    modifier: Modifier,
    night: Boolean,
    season: com.deskforest.app.data.Season,
    bgId: String,
    deskId: String,
    outfitId: String,
    characterState: Int,
    remainingText: String
) {
    val transition = rememberInfiniteTransition(label = "room")
    val t by transition.animateFloat(0f, 1000f, infiniteRepeatable(tween(30000, easing = LinearEasing)), label = "t")
    val writePhase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "wp")
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawClassroom(w, h, t, writePhase, night, season, bgId, deskId, outfitId, characterState, remainingText)
    }
}

private fun DrawScope.drawClassroom(
    w: Float, h: Float, t: Float, writePhase: Float,
    night: Boolean, season: com.deskforest.app.data.Season,
    bgId: String, deskId: String, outfitId: String, state: Int, remainingText: String
) {
    // 墙面
    val wall = when {
        bgId == "bg_night" || night -> Color(0xFF5E6B8C)
        bgId == "bg_sakura" -> Color(0xFFFDEEF2)
        bgId == "bg_winter" -> Color(0xFFE3ECF2)
        else -> Color(0xFFD6EADF)
    }
    val floor = when {
        bgId == "bg_night" || night -> Color(0xFF8A7B6B)
        else -> Color(0xFFC9A87C)
    }
    drawRect(wall, Offset.Zero, Size(w, h * 0.62f))
    drawRect(floor, Offset(0f, h * 0.62f), Size(w, h * 0.38f))
    drawLine(Color(0xFF8A7A6D).copy(alpha = 0.3f), Offset(0f, h * 0.62f), Offset(w, h * 0.62f), 3f)

    // 窗户（窗外天空随季节变化）
    val winX = w * 0.62f
    val winY = h * 0.10f
    val winW = w * 0.30f
    val winH = h * 0.24f
    val sky = when (season) {
        com.deskforest.app.data.Season.SPRING -> Color(0xFFBDE8F5)
        com.deskforest.app.data.Season.SUMMER -> Color(0xFF9FD4EF)
        com.deskforest.app.data.Season.AUTUMN -> Color(0xFFFFE0B2)
        com.deskforest.app.data.Season.WINTER -> Color(0xFFDCE9F2)
    }
    val nightSky = Color(0xFF3B3F66)
    drawRoundRect(Color(0xFFB98A5A), Offset(winX - 8f, winY - 8f), Size(winW + 16f, winH + 16f), 8f)
    drawRect(if (night) nightSky else sky, Offset(winX, winY), Size(winW, winH))
    if (night) {
        repeat(5) { i ->
            drawCircle(Color(0xFFFFF59D), 1.6f, Offset(winX + winW * (0.15f + i * 0.17f), winY + winH * (0.2f + (i % 2) * 0.3f)))
        }
        drawCircle(Color(0xFFFFF3C0), 8f, Offset(winX + winW * 0.75f, winY + winH * 0.25f))
    } else {
        drawCircle(Color(0xFFFFF176), winH * 0.14f, Offset(winX + winW * 0.72f, winY + winH * 0.22f))
        // 云朵
        val cloudX = winX + ((t * 0.4f) % (winW + 40f)) - 30f
        drawCircle(Color.White.copy(alpha = 0.85f), 9f, Offset(cloudX, winY + winH * 0.35f))
        drawCircle(Color.White.copy(alpha = 0.85f), 7f, Offset(cloudX + 12f, winY + winH * 0.32f))
    }
    // 窗外季节树剪影
    drawCircle(
        when (season) {
            com.deskforest.app.data.Season.SPRING -> Color(0xFFF8BBD0)
            com.deskforest.app.data.Season.SUMMER -> Color(0xFF81C784)
            com.deskforest.app.data.Season.AUTUMN -> Color(0xFFFFAB5C)
            com.deskforest.app.data.Season.WINTER -> Color(0xFFECEFF1)
        }, 12f, Offset(winX + winW * 0.2f, winY + winH * 0.75f)
    )
    drawRect(Color(0xFF7A5230), Offset(winX + winW * 0.2f - 2f, winY + winH * 0.75f), Size(4f, winH * 0.25f))
    // 窗框
    drawRect(Color(0xFFB98A5A), Offset(winX + winW / 2 - 3f, winY), Size(6f, winH))
    drawRect(Color(0xFFB98A5A), Offset(winX, winY + winH / 2 - 3f), Size(winW, 6f))
    // 窗帘（微动）
    val sway = sin(t / 9f) * 4f
    drawRoundRect(Color(0xFFF9C6D0).copy(alpha = 0.95f), Offset(winX - 14f + sway * 0.3f, winY - 12f), Size(18f, winH + 20f), 6f)
    drawRoundRect(Color(0xFFF9C6D0).copy(alpha = 0.95f), Offset(winX + winW - 4f - sway * 0.3f, winY - 12f), Size(18f, winH + 20f), 6f)

    // 黑板
    val bbX = w * 0.06f
    val bbY = h * 0.09f
    val bbW = w * 0.48f
    val bbH = h * 0.22f
    drawRoundRect(Color(0xFF8D6E63), Offset(bbX - 8f, bbY - 8f), Size(bbW + 16f, bbH + 16f), 10f)
    drawRoundRect(if (night) Color(0xFF37505C) else Color(0xFF3D6B5C), Offset(bbX, bbY), Size(bbW, bbH), 8f)
    // 黑板粉笔字
    drawCircle(Color.White.copy(alpha = 0.85f), 2.2f, Offset(bbX + 24f, bbY + 26f))
    drawLine(Color.White.copy(alpha = 0.7f), Offset(bbX + 34f, bbY + 26f), Offset(bbX + 90f, bbY + 26f), 3f)
    drawLine(Color(0xFFFFF176).copy(alpha = 0.8f), Offset(bbX + 24f, bbY + 48f), Offset(bbX + bbW - 24f, bbY + 48f), 2.5f)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(bbX + 24f, bbY + 66f), Offset(bbX + bbW * 0.6f, bbY + 66f), 2.5f)
    // 粉笔槽
    drawRoundRect(Color(0xFF8D6E63), Offset(bbX, bbY + bbH + 8f), Size(bbW, 8f), 3f)
    drawRoundRect(Color.White.copy(alpha = 0.8f), Offset(bbX + 20f, bbY + bbH + 9f), Size(14f, 4f), 2f)

    // 微动时钟
    val clockX = w * 0.06f
    val clockY = h * 0.42f
    drawCircle(Color.White, 18f, Offset(clockX, clockY))
    drawCircle(Color(0xFF5D4E42), 18f, Offset(clockX, clockY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
    val secAng = (t * 3.6f) % 360f
    rotate(degrees = secAng, pivot = Offset(clockX, clockY)) {
        drawLine(Color(0xFFE57373), Offset(clockX, clockY), Offset(clockX, clockY - 12f), 2f)
    }
    rotate(degrees = secAng / 12f, pivot = Offset(clockX, clockY)) {
        drawLine(Color(0xFF5D4E42), Offset(clockX, clockY), Offset(clockX, clockY - 9f), 2.5f)
    }

    // 窗边绿植
    val plantX = w * 0.94f
    val plantY = h * 0.55f
    drawRoundRect(Color(0xFFE57373), Offset(plantX - 12f, plantY - 6f), Size(24f, 22f), 4f)
    drawCircle(Color(0xFF66BB6A), 10f, Offset(plantX - 6f, plantY - 16f))
    drawCircle(Color(0xFF81C784), 8f, Offset(plantX + 6f, plantY - 20f))
    drawCircle(Color(0xFF66BB6A), 7f, Offset(plantX, plantY - 26f))

    // 课桌 + Q版小人（伏案写字/托腮放松）
    val deskY = h * 0.66f
    val deskColor = when (deskId) {
        "desk_rainbow" -> Color(0xFFB39DDB)
        "desk_star" -> Color(0xFF90A8D0)
        else -> Color(0xFFB98A5A)
    }
    val topColor = when (deskId) {
        "desk_rainbow" -> Color(0xFFD1C4E9)
        "desk_star" -> Color(0xFFB3C7E6)
        else -> Color(0xFFD2A86E)
    }
    // 小人（在桌子后面）
    drawCharacter(w * 0.5f, deskY - 8f, night, outfitId, state, writePhase)
    // 桌面
    drawRoundRect(deskColor, Offset(w * 0.5f - w * 0.20f, deskY), Size(w * 0.40f, 12f), 5f)
    drawRect(topColor, Offset(w * 0.5f - w * 0.19f, deskY - 4f), Size(w * 0.38f, 6f))
    drawRect(deskColor, Offset(w * 0.5f - w * 0.16f, deskY + 12f), Size(10f, h * 0.14f))
    drawRect(deskColor, Offset(w * 0.5f + w * 0.16f - 10f, deskY + 12f), Size(10f, h * 0.14f))
    // 桌上书本+铅笔
    drawRoundRect(if (night) Color(0xFF90A8C0) else Color(0xFF64B5F6), Offset(w * 0.5f - 44f, deskY - 12f), Size(30f, 9f), 2f)
    drawRoundRect(Color(0xFFFFF3D6), Offset(w * 0.5f - 42f, deskY - 18f), Size(26f, 6f), 2f)
    drawLine(Color(0xFFE57373), Offset(w * 0.5f + 14f, deskY - 14f), Offset(w * 0.5f + 26f, deskY - 20f), 3.5f)

    // 黑板上方的标语
    if (!night) {
        drawRoundRect(Color(0xFFFFF3D6), Offset(w * 0.5f - 60f, h * 0.03f), Size(120f, 18f), 9f)
    }
}

private fun DrawScope.drawCharacter(cx: Float, baseY: Float, night: Boolean, outfitId: String, state: Int, writePhase: Float) {
    val skin = Color(0xFFFFE0C2)
    val hair = if (night) Color(0xFF4A3B55) else Color(0xFF6D4C41)
    val outfit = when (outfitId) {
        "outfit_pink" -> Color(0xFFF8BBD0)
        "outfit_green" -> Color(0xFFA5D6A7)
        else -> Color(0xFF90CAF9)
    }
    val bob = if (state == 0) writePhase * 2f else sin(writePhase * 6f) * 2f
    // 身体
    drawRoundRect(outfit, Offset(cx - 20f, baseY - 52f + bob), Size(40f, 46f), 14f)
    // 手臂
    when (state) {
        0 -> { // 伏案写字：一只手臂随节拍微动
            drawLine(outfit, Offset(cx - 16f, baseY - 34f), Offset(cx - 26f + writePhase * 3f, baseY - 8f), 8f)
            drawLine(outfit, Offset(cx + 16f, baseY - 34f), Offset(cx + 24f, baseY - 8f), 8f)
        }
        1 -> { // 托腮
            drawLine(outfit, Offset(cx - 16f, baseY - 34f), Offset(cx - 26f, baseY - 50f), 8f)
            drawLine(outfit, Offset(cx + 16f, baseY - 34f), Offset(cx + 26f, baseY - 8f), 8f)
        }
        else -> {
            drawLine(outfit, Offset(cx - 16f, baseY - 34f), Offset(cx - 24f, baseY - 10f), 8f)
            drawLine(outfit, Offset(cx + 16f, baseY - 34f), Offset(cx + 24f, baseY - 10f), 8f)
        }
    }
    // 头
    val headY = baseY - 68f + bob
    drawCircle(skin, 24f, Offset(cx, headY))
    // 头发
    drawArc(hair, 180f, 180f, useCenter = true, topLeft = Offset(cx - 24f, headY - 26f), size = Size(48f, 44f))
    // 腮红
    drawCircle(Color(0xFFF8BBD0).copy(alpha = 0.7f), 4f, Offset(cx - 13f, headY + 6f))
    drawCircle(Color(0xFFF8BBD0).copy(alpha = 0.7f), 4f, Offset(cx + 13f, headY + 6f))
    // 眼睛
    if (state == 0) {
        drawCircle(Color(0xFF4E342E), 2.6f, Offset(cx - 8f, headY + 2f))
        drawCircle(Color(0xFF4E342E), 2.6f, Offset(cx + 8f, headY + 2f))
    } else {
        // 眯眼放松
        drawLine(Color(0xFF4E342E), Offset(cx - 11f, headY + 2f), Offset(cx - 5f, headY + 2f), 2.2f)
        drawLine(Color(0xFF4E342E), Offset(cx + 5f, headY + 2f), Offset(cx + 11f, headY + 2f), 2.2f)
    }
    // 微笑
    drawArc(Color(0xFF4E342E), 20f, 140f, false, topLeft = Offset(cx - 7f, headY + 3f), size = Size(14f, 12f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
}
