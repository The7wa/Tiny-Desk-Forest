package com.deskforest.app.ui.forest

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.data.*
import com.deskforest.app.ui.art.ForestCanvas
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 我的森林：种树养成 / 道具 / 季节系统 / 彩蛋小动物
@Composable
fun ForestScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val season = currentSeason()
    var selectedPlot by remember { mutableStateOf<Int?>(null) }
    var plantTarget by remember { mutableIntStateOf(-1) }
    var showPlantPicker by remember { mutableStateOf(false) }

    val unlockedPlots = vm.canUnlockMorePlots(state)
    val treeCount = state.plots.count { it.tree != null }
    val matureCount = state.plots.count { it.tree?.stage == 4 }
    val nextUnlockAt = (unlockedPlots + 1) * 120 // 下一块地所需累计分钟

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("我的森林", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(8.dp))
            Text(
                "${seasonName(season)}季 🌸".replace("🌸", seasonEmoji(season)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Mint).padding(horizontal = 10.dp, vertical = 3.dp)
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { nav.navigate("diary") }) { Text("📖 森林日记") }
        }
        Spacer(Modifier.height(8.dp))

        // 道具栏
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.92f)).padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PropCount("清水", state.inventory.water, "💧")
            PropCount("普通肥料", state.inventory.fertilizer, "🌿")
            PropCount("高级肥料", state.inventory.premiumFertilizer, "✨")
            PropCount("互助积分", state.inventory.points, "🪙")
        }
        Spacer(Modifier.height(12.dp))

        // 森林场景
        Box(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            ForestCanvas(
                modifier = Modifier.fillMaxSize(),
                plots = state.plots,
                season = season,
                skinId = state.equippedSkin,
                showAnimals = state.streakDays >= 7,
                onPlotTap = { selectedPlot = it }
            )
            // 点击处理层：Canvas不支持手势，叠加透明网格按钮
            Column(Modifier.fillMaxSize()) {
                val cols = 4
                val rows = 5
                repeat(rows) { r ->
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        repeat(cols) { c ->
                            val idx = r * cols + c
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { selectedPlot = idx }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "森林成长概况") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("🌳 种树：$treeCount 棵", style = MaterialTheme.typography.bodyLarge)
                Text("🌲 成熟景观树：$matureCount 棵", style = MaterialTheme.typography.bodyLarge)
                Text("🗺 土地：$unlockedPlots/20", style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(8.dp))
            when {
                !vm.plantingEnabled(state) -> Text(
                    "🔒 累计有效专注满30分钟，自动解锁种树板块（还差 ${30 - state.totalFocusMinutes} 分钟）",
                    style = MaterialTheme.typography.bodyMedium, color = TextSoft
                )
                unlockedPlots < 20 -> Text(
                    "💡 累计专注每满2小时解锁一块新土地（下一块还需 ${nextUnlockAt - state.totalFocusMinutes} 分钟）",
                    style = MaterialTheme.typography.bodyMedium, color = TextSoft
                )
                else -> Text("🎉 全部20块土地已解锁！", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF5FA57F))
            }
            if (state.streakDays >= 7) {
                Text("🐰 连续自律7天：林间小动物已入住你的森林！", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE5A56F))
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    // 地块操作弹窗
    selectedPlot?.let { idx ->
        val plot = state.plots.getOrNull(idx) ?: return@let
        AlertDialog(
            onDismissRequest = { selectedPlot = null },
            title = { Text("第 ${idx + 1} 号地块") },
            text = {
                Column {
                    when {
                        !plot.unlocked -> {
                            Text("🔒 该地块尚未解锁")
                            Spacer(Modifier.height(6.dp))
                            Text("累计专注每满2小时解锁一块新土地", style = MaterialTheme.typography.bodyMedium)
                        }
                        plot.tree == null -> {
                            if (!vm.plantingEnabled(state)) {
                                Text("🌱 累计有效专注满30分钟解锁种树功能")
                            } else {
                                Text("空地块 · 点击下方选择树苗", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { plantTarget = idx; showPlantPicker = true; selectedPlot = null },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0))
                                ) { Text("选择树苗 🌱") }
                            }
                        }
                        else -> {
                            val t = plot.tree!!
                            val sp = Saplings.byId(t.speciesId)
                            Text("${sp.name} · ${STAGE_NAMES[t.stage]}", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text("成长值 ${t.growth}（下一阶段还需 ${maxOf(0, (STAGE_THRESHOLDS.getOrNull(t.stage + 1) ?: t.growth) - t.growth)}）", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (t.thirst < 20) "⚠️ 缺水枯萎中：停止生长，快浇水！" else "💧 水分 ${t.thirst}%",
                                color = if (t.thirst < 20) Color(0xFFE57373) else TextSoft,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (t.stage == 4 && t.effectUnlocked) Text("✨ 专属动态特效已解锁", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.waterPlot(idx) }, enabled = state.inventory.water > 0) {
                                    Text("浇水 💧×${state.inventory.water}")
                                }
                                OutlinedButton(onClick = { vm.fertilize(idx, false) }, enabled = state.inventory.fertilizer > 0) {
                                    Text("施肥 🌿×${state.inventory.fertilizer}")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { vm.fertilize(idx, true) },
                                enabled = state.inventory.premiumFertilizer > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB39DDB)),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("高级肥料 ✨×${state.inventory.premiumFertilizer}（大幅提速）") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedPlot = null }) { Text("关闭") } }
        )
    }

    // 树苗选择
    if (showPlantPicker && plantTarget >= 0) {
        AlertDialog(
            onDismissRequest = { showPlantPicker = false },
            title = { Text("选择树苗（种在第 ${plantTarget + 1} 号地）") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Saplings.all.forEach { sp ->
                        val unlocked = sp.id in state.unlockedSaplings
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (unlocked) Color(0xFFF2F8F0) else Color(0xFFF0EDE6))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(speciesEmoji(sp.id), fontSize = 24.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(sp.name + rarityTag(sp.rarity), style = MaterialTheme.typography.labelLarge)
                                Text(if (unlocked) "可种植" else "🔒 ${sp.unlockDesc}", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(
                                onClick = {
                                    if (unlocked && plantTarget >= 0) vm.plant(plantTarget, sp.id)
                                    showPlantPicker = false
                                },
                                enabled = unlocked
                            ) { Text("种下") }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPlantPicker = false }) { Text("取消") } }
        )
    }
}

// 种树弹窗的目标地块（selectedPlot 关闭前暂存）
@Composable
private fun PropCount(label: String, count: Int, emoji: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$emoji$count", fontSize = 17.sp, color = TextBrown)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

fun seasonEmoji(s: Season) = when (s) {
    Season.SPRING -> "🌸"; Season.SUMMER -> "🌞"; Season.AUTUMN -> "🍂"; Season.WINTER -> "❄️"
}

fun rarityTag(r: Rarity) = when (r) {
    Rarity.NORMAL -> " · 普通"
    Rarity.RARE -> " · 稀有🌟"
    Rarity.LIMITED -> " · 限定✨"
    Rarity.SEASON -> " · 季节限定"
}

fun speciesEmoji(id: String) = when (id) {
    "grass" -> "🌱"; "daisy" -> "🌼"; "tree" -> "🌳"; "sakura" -> "🌸"; "maple" -> "🍁"; "peach" -> "🍑";
    "star" -> "🌠"; "rainbow" -> "🌈"; "nightbush" -> "🌌"; "springtree" -> "🌺"; "summertree" -> "🌴";
    "autumntree" -> "🍂"; "wintertree" -> "🌲"; else -> "🌳"
}
