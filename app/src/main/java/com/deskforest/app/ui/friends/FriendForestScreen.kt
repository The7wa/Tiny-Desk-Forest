package com.deskforest.app.ui.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.deskforest.app.data.*
import com.deskforest.app.ui.art.ForestCanvas
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 访问好友森林：互助浇水施肥（双方得积分与随机道具）+ 留言板
@Composable
fun FriendForestScreen(nav: NavHostController, vm: MainViewModel, friendId: String) {
    val state by vm.state.collectAsState()
    val friend = state.friends.firstOrNull { it.id == friendId }
    var boardInput by remember { mutableStateOf("") }
    var actionPlot by remember { mutableStateOf<Int?>(null) }

    if (friend == null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("好友不存在或已被移除", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    val treeCount = friend.forest.count { it.tree != null }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("${friend.name} 的森林", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(8.dp))

        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(Color(friend.color)), contentAlignment = Alignment.Center) {
                    Text(friend.emoji, fontSize = 22.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(friend.bio, style = MaterialTheme.typography.bodyLarge)
                    Text("🌳 $treeCount 棵树 · 累计专注 ${friend.focusMinutes / 60} 小时 · 互助 ${friend.mutualCount} 次", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        // 好友森林场景（可点选互助）
        Box(
            Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            ForestCanvas(
                modifier = Modifier.fillMaxSize(),
                plots = friend.forest,
                season = currentSeason(),
                skinId = "skin_grass",
                showAnimals = true,
                onPlotTap = { actionPlot = it }
            )
            Column(Modifier.fillMaxSize()) {
                repeat(5) { r ->
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        repeat(4) { c ->
                            val idx = r * 4 + c
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { actionPlot = idx }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "💧 用自己的道具为好友树木浇水施肥，双方均可获得积分与随机道具",
            style = MaterialTheme.typography.bodyMedium, color = TextSoft
        )
        Spacer(Modifier.height(12.dp))

        // 留言板
        SectionCard(title = "留言板 · 打气与陪伴") {
            friend.board.takeLast(5).forEach { msg ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(
                        if (msg.mine) state.nickname else friend.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (msg.mine) Color(0xFF5FA57F) else TextBrown
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(msg.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = boardInput, onValueChange = { boardInput = it },
                    placeholder = { Text("为TA打打气…") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { vm.postToBoard(friendId, boardInput); boardInput = "" },
                    enabled = boardInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0))
                ) { Text("发送") }
            }
        }
        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { vm.blacklistFriend(friendId); nav.popBackStack() },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373)),
            modifier = Modifier.fillMaxWidth()
        ) { Text("拉黑该好友") }
        Spacer(Modifier.height(24.dp))
    }

    // 互助操作
    actionPlot?.let { idx ->
        val plot = friend.forest.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { actionPlot = null },
            title = { Text("帮助 ${friend.name} 的树木") },
            text = {
                Column {
                    val tree = plot?.tree
                    if (tree == null) Text("这块地还没有树哦")
                    else {
                        Text("${Saplings.byId(tree.speciesId).name} · ${STAGE_NAMES[tree.stage]}")
                        Text(
                            if (tree.thirst < 20) "⚠️ 缺水枯萎中" else "💧 水分 ${tree.thirst}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (tree.thirst < 20) Color(0xFFE57373) else TextSoft
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.helpFriend(friendId, idx, true); actionPlot = null },
                                enabled = state.inventory.water > 0
                            ) { Text("浇水 💧×${state.inventory.water}") }
                            OutlinedButton(
                                onClick = { vm.helpFriend(friendId, idx, false); actionPlot = null },
                                enabled = state.inventory.fertilizer > 0
                            ) { Text("施肥 🌿×${state.inventory.fertilizer}") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { actionPlot = null }) { Text("关闭") } }
        )
    }
}
