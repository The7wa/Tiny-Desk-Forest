package com.deskforest.app.ui.friends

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 三大社交榜单：专注时长榜 / 森林美观榜 / 暖心互助榜（每日更新）
@Composable
fun RankScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()

    // 以当天日期为种子，让榜单每日变化
    val daySeed = SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date()).toInt()
    val bots = remember(daySeed) {
        com.deskforest.app.data.Bots.defaultFriends(daySeed)
    }

    val focusRank = remember(daySeed) {
        (bots.map { Triple(it.name, it.emoji, it.focusMinutes) } +
                Triple(state.nickname + "（我）", "😊", state.totalFocusMinutes))
            .sortedByDescending { it.third }
    }
    val beautyRank = remember(daySeed) {
        (bots.map { Triple(it.name, it.emoji, it.forest.count { p -> p.tree != null } * 10 + it.forest.count { p -> (p.tree?.stage ?: 0) == 4 } * 5) } +
                Triple(state.nickname + "（我）", "😊", state.plots.count { it.tree != null } * 10 + state.plots.count { it.tree?.stage == 4 } * 5))
            .sortedByDescending { it.third }
    }
    val helpRank = remember(daySeed) {
        (bots.map { Triple(it.name, it.emoji, it.mutualCount * 7 + (daySeed % 13)) } +
                Triple(state.nickname + "（我）", "😊", state.helpCount))
            .sortedByDescending { it.third }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("社交榜单", style = MaterialTheme.typography.titleLarge)
        }
        Text("每日更新 · 榜单靠前解锁专属限定皮肤与树种", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "⏰ 专注时长榜") { RankList(focusRank, format = { "${it / 60} 小时" }) }
        Spacer(Modifier.height(12.dp))
        SectionCard(title = "🌸 森林美观榜") { RankList(beautyRank, format = { "美观值 $it" }) }
        Spacer(Modifier.height(12.dp))
        SectionCard(title = "💗 暖心互助榜") { RankList(helpRank, format = { "互助 $it 次" }) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RankList(items: List<Triple<String, String, Int>>, format: (Int) -> String) {
    items.take(8).forEachIndexed { i, (name, emoji, value) ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (name.contains("我")) Mint.copy(alpha = 0.5f) else Color(0xFFF7F4EE))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}" },
                fontSize = 16.sp, modifier = Modifier.width(34.dp)
            )
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFBDE3F0)), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 15.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(format(value), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(6.dp))
    }
}
