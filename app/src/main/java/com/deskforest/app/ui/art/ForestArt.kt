package com.deskforest.app.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import com.deskforest.app.data.Plot
import com.deskforest.app.data.Sapling
import com.deskforest.app.data.Season
import com.deskforest.app.data.Tree
import com.deskforest.app.data.seasonName
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ============ 树木绘制：五阶段动态变化 ============

fun DrawScope.drawTree(tree: Tree, season: Season, cx: Float, groundY: Float, sizeF: Float) {
    val sp = Saplings.byIdOrNull(tree.speciesId) ?: return
    val scale = when (tree.stage) {
        0 -> 0.25f; 1 -> 0.45f; 2 -> 0.65f; 3 -> 0.85f; else -> 1.0f
    } * sizeF
    val wither = tree.thirst < 20
    fun adj(c: Color) = if (wither) Color(0xFFB0A08A) else c

    when {
        tree.stage == 0 -> {
            // 种子：小土堆
            drawCircle(Color(0xFF9B7653), radius = 10f * scale, center = Offset(cx, groundY - 4f * scale))
            drawCircle(Color(0xFFC9A87C), radius = 6f * scale, center = Offset(cx, groundY - 7f * scale))
        }
        tree.stage == 1 -> {
            // 嫩芽：两片小叶
            drawLine(Color(0xFF7CB342), Offset(cx, groundY), Offset(cx, groundY - 22f * scale), strokeWidth = 4f * scale)
            drawOval(adj(Color(0xFF9CCC65)), Offset(cx - 16f * scale, groundY - 30f * scale), Size(16f * scale, 9f * scale))
            drawOval(adj(Color(0xFFAED581)), Offset(cx + 1f * scale, groundY - 34f * scale), Size(16f * scale, 9f * scale))
        }
        else -> {
            // 小苗/成树/成熟景观树
            val trunkH = (30f + tree.stage * 12f) * scale
            drawRoundRect(
                adj(Color(sp.trunkColor)),
                Offset(cx - 4f * scale, groundY - trunkH),
                Size(8f * scale, trunkH), 4f * scale
            )
            val c1 = adj(Color(sp.canopyColors[0]))
            val c2 = adj(Color(sp.canopyColors.getOrElse(1) { sp.canopyColors[0] }))
            val c3 = adj(Color(sp.canopyColors.getOrElse(2) { sp.canopyColors[0] }))
            val topY = groundY - trunkH
            val r = (14f + tree.stage * 6f) * scale
            if (sp.id == "rainbow") {
                // 彩虹树：分层彩色树冠
                val cols = listOf(Color(0xFFEF5350), Color(0xFFFFCA28), Color(0xFF66BB6A), Color(0xFF42A5F5))
                cols.forEachIndexed { i, c ->
                    drawCircle(if (wither) Color(0xFFB0A08A) else c, radius = r * (1f - i * 0.12f),
                        center = Offset(cx + (i % 2 - 0.5f) * r * 0.5f, topY - i * r * 0.35f))
                }
            } else {
                drawCircle(c1, r, Offset(cx, topY - r * 0.7f))
                drawCircle(c2, r * 0.8f, Offset(cx - r * 0.75f, topY - r * 0.2f))
                drawCircle(c2, r * 0.8f, Offset(cx + r * 0.75f, topY - r * 0.2f))
                drawCircle(c3, r * 0.5f, Offset(cx - r * 0.3f, topY - r * 1.1f))
            }
            // 装饰特效
            if (tree.stage >= 4) when (sp.deco) {
                "FLOWER" -> {
                    for (i in 0..4) {
                        val fx = cx + (i - 2) * r * 0.5f
                        val fy = topY - r * (0.3f + (i % 2) * 0.6f)
                        drawCircle(Color(0xFFFFF9C4), 2.5f * scale, Offset(fx, fy))
                    }
                }
                "STAR" -> {
                    for (i in 0..3) {
                        val fx = cx + (i - 1.5f) * r * 0.55f
                        val fy = topY - r * (0.4f + (i % 2) * 0.7f)
                        drawStar(fx, fy, 4f * scale, Color(0xFFFFF59D))
                    }
                }
                "FRUIT" -> {
                    drawCircle(Color(0xFFFF8A80), 4f * scale, Offset(cx - r * 0.4f, topY - r * 0.5f))
                    drawCircle(Color(0xFFFF8A80), 4f * scale, Offset(cx + r * 0.5f, topY - r * 0.9f))
                }
                "SNOW" -> {
                    for (i in 0..3) {
                        drawCircle(Color.White, 2.5f * scale, Offset(cx + (i - 1.5f) * r * 0.6f, topY - r * (1.0f + (i % 2) * 0.3f)))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStar(cx: Float, cy: Float, r: Float, color: Color) {
    val path = androidx.compose.ui.graphics.Path()
    for (i in 0 until 10) {
        val ang = Math.PI / 5 * i - Math.PI / 2
        val rad = if (i % 2 == 0) r else r * 0.45f
        val x = cx + (cos(ang) * rad).toFloat()
        val y = cy + (sin(ang) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun Saplings.byIdOrNull(id: String): Sapling? =
    com.deskforest.app.data.Saplings.all.firstOrNull { it.id == id }

// ============ 森林地块网格 ============

@Composable
fun ForestCanvas(
    modifier: Modifier,
    plots: List<Plot>,
    season: Season,
    skinId: String,
    showAnimals: Boolean,
    onPlotTap: (Int) -> Unit
) {
    val transition = rememberInfiniteTransition(label = "forest")
    val t by transition.animateFloat(0f, 1000f, infiniteRepeatable(tween(20000, easing = LinearEasing)), label = "t")
    val night = skinId == "skin_star"
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // 地面
        val groundTop = h * 0.25f
        drawRect(if (night) Color(0xFF3B3F58) else when (season) {
            Season.SPRING -> Color(0xFFC8E6C0)
            Season.SUMMER -> Color(0xFFAEDC9F)
            Season.AUTUMN -> Color(0xFFF5D9A8)
            Season.WINTER -> Color(0xFFE8EEF2)
        }, Offset(0f, groundTop), Size(w, h - groundTop))
        drawRect(if (night) Color(0xFF2E3250) else Color(0xFFBDE3F0).copy(alpha = 0.6f), Offset(0f, 0f), Size(w, groundTop))
        if (night) {
            val rnd = Random(7)
            repeat(24) { i ->
                val sx = rnd.nextFloat() * w
                val sy = rnd.nextFloat() * groundTop
                drawCircle(Color(0xFFFFF59D), 1.6f, Offset(sx, sy))
            }
            drawCircle(Color(0xFFFFF3C0), 26f, Offset(w * 0.78f, h * 0.09f))
            drawCircle(if (night) Color(0xFF2E3250) else Color(0xFFBDE3F0), 20f, Offset(w * 0.81f, h * 0.075f))
        }
        // 地块
        val cols = 4
        val rows = (plots.size + cols - 1) / cols
        val cellW = w / cols
        val cellH = (h - groundTop) / rows
        plots.forEachIndexed { i, p ->
            val col = i % cols
            val row = i / cols
            val cx = cellW * col + cellW / 2
            val cy = groundTop + cellH * row + cellH / 2
            if (p.unlocked) {
                drawRoundRect(
                    if (night) Color(0xFF4A5070) else Color(0xFF9CCC8F),
                    Offset(cx - cellW * 0.36f, cy - cellH * 0.3f),
                    Size(cellW * 0.72f, cellH * 0.52f), 10f
                )
                drawRoundRect(
                    if (night) Color(0xFF565C7E) else Color(0xFF8BC77D),
                    Offset(cx - cellW * 0.33f, cy - cellH * 0.27f),
                    Size(cellW * 0.66f, cellH * 0.44f), 8f
                )
            } else {
                drawRoundRect(
                    Color(0xFFE0D8C8).copy(alpha = 0.7f),
                    Offset(cx - cellW * 0.36f, cy - cellH * 0.3f),
                    Size(cellW * 0.72f, cellH * 0.52f), 10f
                )
            }
            val tree = p.tree
            if (tree != null) drawTree(tree, season, cx, cy + cellH * 0.18f, cellH / 130f)
            else if (p.unlocked) {
                drawCircle(Color(0xFF8A7A6D).copy(alpha = 0.5f), 6f, Offset(cx, cy))
            }
        }
        // 季节粒子特效
        drawSeasonParticles(season, w, h, t)
        // 彩蛋小动物
        if (showAnimals) drawAnimals(w, h, groundTop, t)
    }
}

private fun DrawScope.drawSeasonParticles(season: Season, w: Float, h: Float, t: Float) {
    when (season) {
        Season.SPRING -> repeat(10) { i ->
            val x = ((t * 1.2f + i * 97f) % (w + 40f)) - 20f
            val y = (i * 63f + sin((t + i * 30f) / 18f) * 20f) % (h * 0.8f)
            drawCircle(Color(0xFFF8BBD0), 3.5f, Offset(w - x, y))
        }
        Season.SUMMER -> repeat(8) { i ->
            val y = (i * 71f + sin((t + i * 40f) / 15f) * 24f) % (h * 0.9f)
            val x = (i * 83f + cos((t + i * 20f) / 16f) * 20f) % w
            drawCircle(Color(0xFFFFF176).copy(alpha = 0.8f), 2.5f, Offset(x, y))
            drawCircle(Color(0xFFFFF176).copy(alpha = 0.25f), 6f, Offset(x, y))
        }
        Season.AUTUMN -> repeat(9) { i ->
            val x = ((t * 0.9f + i * 89f) % (w + 40f)) - 20f
            val y = (i * 67f + sin((t + i * 25f) / 14f) * 26f) % (h * 0.85f)
            rotate(degrees = (t + i * 40f) % 360f, pivot = Offset(w - x, y)) {
                drawRoundRect(Color(0xFFFFAB5C), Offset(w - x - 4f, y - 2.5f), Size(8f, 5f), 2f)
            }
        }
        Season.WINTER -> repeat(14) { i ->
            val x = ((t * 0.7f + i * 71f) % (w + 30f)) - 15f
            val y = (i * 53f + sin((t + i * 35f) / 20f) * 18f) % (h * 0.95f)
            drawCircle(Color.White.copy(alpha = 0.9f), 3f, Offset(w - x, y))
        }
    }
}

private fun DrawScope.drawAnimals(w: Float, h: Float, groundTop: Float, t: Float) {
    // 小兔
    val rx = w * 0.12f + sin(t / 40f) * 8f
    val ry = h * 0.86f + sin(t / 25f) * 3f
    drawCircle(Color.White, 12f, Offset(rx, ry))
    drawCircle(Color.White, 4f, Offset(rx - 5f, ry - 13f))
    drawCircle(Color.White, 4f, Offset(rx + 5f, ry - 13f))
    drawCircle(Color(0xFF5D4E42), 1.6f, Offset(rx - 4f, ry - 2f))
    drawCircle(Color(0xFF5D4E42), 1.6f, Offset(rx + 4f, ry - 2f))
    // 松鼠
    val sx = w * 0.85f
    val sy = h * 0.88f + cos(t / 30f) * 4f
    drawCircle(Color(0xFFC97B4A), 10f, Offset(sx, sy))
    drawCircle(Color(0xFFC97B4A), 6f, Offset(sx + 9f, sy - 6f))
    rotate(degrees = sin(t / 18f) * 20f, pivot = Offset(sx - 9f, sy - 4f)) {
        drawCircle(Color(0xFFB06A3B), 5f, Offset(sx - 11f, sy - 6f))
    }
    // 小鸟
    val by = h * 0.12f + sin(t / 22f) * 14f
    val bx = w * 0.55f + cos(t / 33f) * 30f
    drawCircle(Color(0xFF90CAF9), 6f, Offset(bx, by))
    drawCircle(Color(0xFF5D4037), 1.4f, Offset(bx + 2f, by - 1f))
    drawCircle(Color(0xFFFFB74D), 1.8f, Offset(bx - 5.5f, by + 1f))
}
