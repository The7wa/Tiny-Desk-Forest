package com.deskforest.app.ui.study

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.data.Bots
import com.deskforest.app.MainViewModel
import com.deskforest.app.Phase
import com.deskforest.app.StudyMode
import com.deskforest.app.data.StudyRoom
import com.deskforest.app.ui.common.formatTime
import com.deskforest.app.ui.theme.*

// 结伴静音连麦自习室：公开房/密码私密房，最多6人，全员自动静音，
// 默认无声陪伴，可听轻微白噪音（雨声、翻书声），实时展示全员专注状态
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionRoomScreen(nav: NavHostController, vm: MainViewModel) {
    val timer by vm.timer.collectAsState()
    val companion by vm.companion.collectAsState()
    val state by vm.state.collectAsState()

    var selectedRoom by remember { mutableStateOf<StudyRoom?>(null) }
    var focusMin by remember { mutableIntStateOf(25) }
    var showPassword by remember { mutableStateOf<StudyRoom?>(null) }
    var pwdInput by remember { mutableStateOf("") }
    var pwdError by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }

    val inCompanion = timer.phase != Phase.IDLE && timer.mode == StudyMode.COMPANION
    val inSolo = timer.phase != Phase.IDLE && timer.mode == StudyMode.SOLO

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("结伴自习室", style = MaterialTheme.typography.titleLarge)
        Text(
            "🎧 静音连麦 · 无声陪伴 · 全员自动静音，仅支持举手简短发言",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(14.dp))

        if (inSolo) {
            SectionCardStatic {
                Text("你正在单人自习中，完成后再来结伴吧～", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { nav.popBackStack() }) { Text("返回自习教室") }
            }
            return@Column
        }

        if (inCompanion) {
            // ---------- 连麦自习进行中 ----------
            SectionCardStatic {
                Text(timer.roomName, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Row {
                    Text(
                        "🔇 全员静音中",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF3D6)).padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (timer.phase == Phase.FOCUS) "专注中 ${timer.category}" else "休息中",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Mint).padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(formatTime(timer.remainingSec), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5FA57F))
                Text("第 ${timer.cycle} 轮 ｜ 已专注 ${timer.focusedMinutesThisSession} 分钟", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                Text("房间成员专注状态", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                // 我
                ParticipantRow(
                    name = state.nickname + "（我）", emoji = "😊", color = 0xFFB8E0B8,
                    focusing = timer.phase == Phase.FOCUS, minutes = timer.focusedMinutesThisSession, me = true
                )
                companion.participants.forEach { p ->
                    ParticipantRow(p.name, p.emoji, p.color, p.focusing, p.focusMinutes)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { vm.toggleNoise(!companion.noiseOn) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (companion.noiseOn) Color(0xFF5FA57F) else TextSoft
                        )
                    ) { Text(if (companion.noiseOn) "🌧 白噪音 开" else "🌧 白噪音 关") }
                    OutlinedButton(onClick = { vm.raiseHand() }, modifier = Modifier.weight(1f)) { Text("✋ 举手发言") }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "组队完成专注，全员可获得专属结伴道具奖励（单人无法获取）",
                    style = MaterialTheme.typography.bodyMedium, color = TextSoft
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { vm.abandonSession() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("离开房间") }
            }
            return@Column
        }

        // ---------- 房间列表 ----------
        SectionCardStatic(title = "公开自习房") {
            Bots.defaultRooms().filter { !it.isPrivate }.forEach { room ->
                RoomRow(room) {
                    selectedRoom = room
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("密码私密房", style = MaterialTheme.typography.labelLarge)
            Bots.defaultRooms().filter { it.isPrivate }.forEach { room ->
                RoomRow(room, private = true) {
                    showPassword = room
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                Text("➕ 创建我的自习房")
            }
        }

        selectedRoom?.let { room ->
            Spacer(Modifier.height(12.dp))
            SectionCardStatic(title = "已选择：${room.name}") {
                Text("预计专注时长", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 30, 45, 60).forEach { m ->
                        FilterChip(
                            selected = focusMin == m, onClick = { focusMin = m },
                            label = { Text("${m}min") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Mint)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        vm.startSession(focusMin, 5, 1, "其他", StudyMode.COMPANION, room.name)
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0)),
                    shape = RoundedCornerShape(18.dp)
                ) { Text("🎧 加入并开始静音连麦自习", fontSize = 15.sp) }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { selectedRoom = null }, modifier = Modifier.fillMaxWidth()) { Text("重新选房") }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    // 密码房输入
    showPassword?.let { room ->
        AlertDialog(
            onDismissRequest = { showPassword = null; pwdInput = "" },
            title = { Text("「${room.name}」为私密房") },
            text = {
                Column {
                    Text("请输入房间密码（演示提示：1122）", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pwdInput, onValueChange = { pwdInput = it; pwdError = false },
                        label = { Text("房间密码") },
                        isError = pwdError,
                        supportingText = { if (pwdError) Text("密码错误，请重试") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pwdInput == room.password) {
                        selectedRoom = room; showPassword = null; pwdInput = ""
                    } else pwdError = true
                }) { Text("确认") }
            },
            dismissButton = { TextButton(onClick = { showPassword = null; pwdInput = "" }) { Text("取消") } }
        )
    }

    // 创建房间
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("创建自习房") },
            text = {
                Column {
                    OutlinedTextField(value = createName, onValueChange = { createName = it }, label = { Text("房间名称") })
                    Spacer(Modifier.height(8.dp))
                    Text("创建后自动进入公开房（最多6人）", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = createName.ifBlank { "我的专属自习房" }
                    val room = StudyRoom("my_${System.currentTimeMillis()}", name, online = 3)
                    Bots.defaultRooms().toMutableList().add(0, room) // 本地演示
                    selectedRoom = room
                    showCreate = false
                    createName = ""
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun SectionCardStatic(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .padding(16.dp)
    ) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

@Composable
private fun RoomRow(room: StudyRoom, private: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF2F8F0))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (private) "🔒" else "🎧", fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(room.name, style = MaterialTheme.typography.labelLarge)
            Text(if (private) "密码私密房" else "公开房 · ${room.online}/${room.capacity}人在线", style = MaterialTheme.typography.bodyMedium)
        }
        Text("进入 →", color = Color(0xFF5FA57F), style = MaterialTheme.typography.labelLarge)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ParticipantRow(name: String, emoji: String, color: Long, focusing: Boolean, minutes: Int, me: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Color(color)),
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 20.sp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.labelLarge)
            Text("已专注 $minutes 分钟", style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            if (focusing) "📝 专注中" else "☕ 休息中",
            style = MaterialTheme.typography.bodyMedium,
            color = if (focusing) Color(0xFF5FA57F) else Color(0xFFE5A56F),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (focusing) Mint.copy(alpha = 0.5f) else Color(0xFFFFF3D6))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
