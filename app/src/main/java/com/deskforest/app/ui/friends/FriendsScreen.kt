package com.deskforest.app.ui.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.data.Bots
import com.deskforest.app.data.Friend
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 好友社交：ID添加 / 推荐 / 森林互助 / 榜单入口
@Composable
fun FriendsScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var idInput by remember { mutableStateOf("") }
    var addMsg by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    val recommended = remember(state.friends.size) {
        Bots.recommendedFriends(exclude = state.friends.map { it.id }.toSet()).take(3)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("好友", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { nav.navigate("rank") }) { Text("🏆 社交榜单") }
        }
        Spacer(Modifier.height(8.dp))

        // 我的ID卡片
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFB8E0B8)), contentAlignment = Alignment.Center) {
                    Text("😊", fontSize = 26.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(state.nickname, style = MaterialTheme.typography.titleMedium)
                    Text("我的ID：${state.userId}", style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = { clipboard.setText(AnnotatedString(state.userId)) }) { Text("复制ID") }
            }
            Text(
                if (state.settings.forestPublic) "🌿 我的森林：公开（好友可访问互助）" else "🔒 我的森林：私密",
                style = MaterialTheme.typography.bodyMedium, color = TextSoft
            )
        }
        Spacer(Modifier.height(12.dp))

        // 好友列表
        SectionCard(title = "我的好友（${state.friends.size}）", trailing = {
            Text("➕ 添加好友", color = Color(0xFF5FA57F), style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable { showAdd = true })
        }) {
            if (state.friends.isEmpty()) {
                Text("还没有好友，用ID添加或从推荐里认识自律小伙伴吧", style = MaterialTheme.typography.bodyMedium)
            }
            state.friends.forEach { f ->
                FriendRow(f) { nav.navigate("friendforest/${f.id}") }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(12.dp))

        // 推荐
        SectionCard(title = "同自律节奏的小伙伴（推荐）") {
            recommended.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF7F4EE)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(f.color)), contentAlignment = Alignment.Center) {
                        Text(f.emoji, fontSize = 18.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, style = MaterialTheme.typography.labelLarge)
                        Text("专注 ${f.focusMinutes / 60} 小时 · ${f.bio}", style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { vm.addRecommendedFriend(f) }) { Text("添加") }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false; addMsg = "" },
            title = { Text("通过ID添加好友") },
            text = {
                Column {
                    OutlinedTextField(value = idInput, onValueChange = { idInput = it; addMsg = "" }, label = { Text("对方用户ID（如 DF12345678）") })
                    if (addMsg.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(addMsg, color = Color(0xFFE57373), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (idInput.isBlank()) addMsg = "请输入ID"
                    else { vm.addFriendById(idInput); showAdd = false; idInput = "" }
                }) { Text("发送申请") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun FriendRow(f: Friend, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF2F8F0))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Color(f.color)), contentAlignment = Alignment.Center) {
            Text(f.emoji, fontSize = 20.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.labelLarge)
            Text("累计专注 ${f.focusMinutes / 60}h · 互助 ${f.mutualCount} 次", style = MaterialTheme.typography.bodyMedium)
        }
        Text("访问森林 →", color = Color(0xFF5FA57F), style = MaterialTheme.typography.labelLarge)
    }
}
