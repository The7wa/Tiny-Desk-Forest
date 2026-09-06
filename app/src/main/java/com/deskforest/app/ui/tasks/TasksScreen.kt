package com.deskforest.app.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.forest.seasonEmoji
import com.deskforest.app.ui.theme.*

// 任务与成就：每日任务 / 周月长期任务 / 季节任务 / 勋章成就
@Composable
fun TasksScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val season = currentSeason()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("任务中心", style = MaterialTheme.typography.titleLarge)
        Text("100%免费产出：道具、稀有树苗、限定装扮全部来自任务与自律打卡", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))

        // 每日任务
        SectionCard(title = "📅 每日任务（每日刷新）") {
            TaskDefs.daily.forEach { def -> TaskRow(vm, state, def, state.dailyProgress[def.id] ?: 0, id in state.claimedDaily) }
        }
        Spacer(Modifier.height(12.dp))

        // 每周任务
        SectionCard(title = "🗓 每周任务（周一刷新）") {
            TaskDefs.weekly.forEach { def -> TaskRow(vm, state, def, state.weeklyProgress[def.id] ?: 0, id in state.claimedWeekly) }
        }
        Spacer(Modifier.height(12.dp))

        // 季节任务
        SectionCard(title = "${seasonEmoji(season)} ${seasonName(season)}季任务（兑换当季限定树木）") {
            TaskDefs.season.forEach { def -> TaskRow(vm, state, def, state.seasonProgress[def.id] ?: 0, id in state.claimedSeason) }
        }
        Spacer(Modifier.height(12.dp))

        // 勋章成就
        SectionCard(title = "🏅 勋章成就（${state.badges.size}/${BadgeDefs.all.size}）") {
            BadgeDefs.all.forEach { badge ->
                val earned = badge.id in state.badges
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        badge.emoji, fontSize = 22.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (earned) Color(0xFFFFF3D6) else Color(0xFFF0EDE6))
                            .padding(6.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(badge.name, style = MaterialTheme.typography.labelLarge,
                            color = if (earned) Color(0xFF5FA57F) else TextSoft)
                        Text(badge.desc, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(if (earned) "已获得" else "未解锁", style = MaterialTheme.typography.bodyMedium,
                        color = if (earned) Color(0xFF5FA57F) else TextSoft)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TaskRow(vm: MainViewModel, state: AppState, def: TaskDef, progress: Int, claimed: Boolean) {
    val done = progress >= def.target
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(def.title, style = MaterialTheme.typography.labelLarge)
                val rewards = buildList {
                    if (def.rewardWater > 0) add("💧×${def.rewardWater}")
                    if (def.rewardFert > 0) add("🌿×${def.rewardFert}")
                    if (def.rewardPremium > 0) add("✨×${def.rewardPremium}")
                    if (def.rewardPoints > 0) add("🪙×${def.rewardPoints}")
                }.joinToString("  ")
                Text("奖励：$rewards", style = MaterialTheme.typography.bodyMedium)
            }
            if (claimed) {
                Text("已领取 ✓", style = MaterialTheme.typography.bodyMedium, color = TextSoft)
            } else if (done) {
                Button(
                    onClick = { vm.claimTask(def.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF3A9B8)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) { Text("领取", fontSize = 13.sp) }
            } else {
                Text("$progress/${def.target}", style = MaterialTheme.typography.bodyMedium, color = TextSoft)
            }
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (progress.toFloat() / def.target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = Color(0xFF7FBFA0), trackColor = Color(0xFFEDF5EC)
        )
    }
}
