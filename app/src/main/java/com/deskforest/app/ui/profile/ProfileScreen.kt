package com.deskforest.app.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.data.Categories
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.common.formatMinutes
import com.deskforest.app.ui.theme.*

// 个人中心：全维度数据可视化 + 免费个性化装扮 + 基础设置
@Composable
fun ProfileScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 头部
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFB8E0B8)), contentAlignment = Alignment.Center) {
                Text("😊", fontSize = 28.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(state.nickname, style = MaterialTheme.typography.titleLarge)
                Text("ID：${state.userId} ｜ 🔥 连续自律 ${state.streakDays} 天", style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = { nav.navigate("settings") }) { Text("⚙️ 设置") }
        }
        Spacer(Modifier.height(12.dp))

        // 核心数据
        SectionCard(title = "成长轨迹") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("今日专注", formatMinutes(state.todayFocusMinutes), "⏰")
                BigStat("累计专注", formatMinutes(state.totalFocusMinutes), "📚")
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("种树总数", "${state.plots.count { it.tree != null }} 棵", "🌳")
                BigStat("互助次数", "${state.helpCount} 次", "💗")
                BigStat("结伴学习", "${state.companionSessions} 次", "🎧")
            }
        }
        Spacer(Modifier.height(12.dp))

        // 学习分类占比（卡通环形图）
        SectionCard(title = "学习分类时长占比") {
            CategoryPie(state.focusByCategory)
            Spacer(Modifier.height(8.dp))
            if (state.focusByCategory.isEmpty()) {
                Text("开启专注前选择学习类型，就会自动生成分类报表啦", style = MaterialTheme.typography.bodyMedium)
            } else {
                val total = state.focusByCategory.values.sum().coerceAtLeast(1)
                val colors = pieColors()
                Categories.all.forEachIndexed { i, c ->
                    val v = state.focusByCategory[c] ?: return@forEachIndexed
                    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(colors[i % colors.size]))
                        Spacer(Modifier.width(6.dp))
                        Text("$c ${formatMinutes(v)}（${v * 100 / total}%）", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 近7天专注柱状图
        SectionCard(title = "近7天专注时长") {
            WeekBarChart(state.focusByDate)
        }
        Spacer(Modifier.height(12.dp))

        // 装扮 & 勋章入口
        SectionCard(title = "免费个性化装扮") {
            Text("教室背景、森林皮肤、课桌样式、穿搭，全部免费解锁", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { nav.navigate("customize") },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0)),
                modifier = Modifier.fillMaxWidth()
            ) { Text("🎀 打扮我的小人 & 场景（已解锁 ${state.unlockedDecos.size} 件）") }
        }
        Spacer(Modifier.height(12.dp))
        SectionCard(title = "我的勋章墙") {
            if (state.badges.isEmpty()) {
                Text("完成专注、互助、打卡即可点亮卡通勋章", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(state.badges.mapNotNull { id -> com.deskforest.app.data.BadgeDefs.all.firstOrNull { it.id == id }?.emoji }
                    .joinToString(" "), fontSize = 26.sp, lineHeight = 36.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BigStat(label: String, value: String, emoji: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$emoji $value", style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun pieColors() = listOf(
    Color(0xFF7FBFA0), Color(0xFFF3A9B8), Color(0xFF9BB7E8), Color(0xFFFFD97A),
    Color(0xFFB39DDB), Color(0xFFA5D6A7), Color(0xFFFFAB91)
)

@Composable
private fun CategoryPie(byCategory: Map<String, Int>) {
    val colors = pieColors()
    val entries = Categories.all.mapNotNull { c -> byCategory[c]?.let { c to it } }.filter { it.second > 0 }
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val total = entries.sumOf { it.second }.toFloat()
        if (total <= 0f) return@Canvas
        var start = -90f
        val r = size.minDimension / 2 - 8f
        val c = Offset(size.width / 2, size.height / 2)
        entries.forEachIndexed { i, (_, v) ->
            val sweep = v / total * 360f
            drawArc(
                color = colors[i % colors.size], startAngle = start, sweepAngle = sweep, useCenter = true,
                topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2)
            )
            start += sweep
        }
        // 卡通甜甜圈中心
        drawCircle(Color.White, radius = r * 0.55f, center = c)
        drawCircle(Color(0xFFEDF5EC), radius = r * 0.55f, center = c, style = Stroke(width = 3f))
    }
}

@Composable
private fun WeekBarChart(focusByDate: Map<String, Int>) {
    val days = (6 downTo 0).map { offset ->
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -offset) }
        val key = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(cal.time)
        key to (focusByDate[key] ?: 0)
    }
    val max = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30)
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val w = size.width
        val h = size.height - 20f
        days.forEachIndexed { i, (_, v) ->
            val barW = w / 7f * 0.5f
            val x = w / 7f * i + w / 7f * 0.25f
            val bh = h * v / max
            drawRoundRect(
                Color(0xFF7FBFA0),
                Offset(x, h - bh),
                Size(barW, bh.coerceAtLeast(3f)), 8f
            )
            drawCircle(if (v > 0) Color(0xFF7FBFA0) else Color(0xFFD8D0C4), 3f, Offset(x + barW / 2, h + 8f))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        days.forEach { (_, v) -> Text("${v}m", style = MaterialTheme.typography.labelSmall ?: MaterialTheme.typography.bodyMedium) }
    }
}
