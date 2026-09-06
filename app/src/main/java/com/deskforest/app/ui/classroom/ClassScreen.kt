package com.deskforest.app.ui.classroom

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.StudyMode
import com.deskforest.app.data.Bots
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 班级社群：创建/加入班级、集体结伴自习、班级公共森林、周打卡排行
@Composable
fun ClassScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
    var className by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var joinMsg by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("班级社群", style = MaterialTheme.typography.titleLarge)
        Text("全班集体自律 · 共建班级森林", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))

        if (state.classes.isEmpty()) {
            SectionCard(title = "还没有加入班级") {
                Text("创建属于你们的班级，或输入同学分享的班级码加入", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showCreate = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0)),
                        modifier = Modifier.weight(1f)
                    ) { Text("🏫 创建班级") }
                    OutlinedButton(onClick = { showJoin = true }, modifier = Modifier.weight(1f)) {
                        Text("🔑 输码加入")
                    }
                }
            }
        } else {
            state.classes.forEachIndexed { idx, cls ->
                SectionCard(title = "🏫 ${cls.name}", trailing = {
                    Text(
                        "班级码 ${cls.code}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFF3D6)).padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }) {
                    Text("成员 ${cls.members.size + 1} 人（含我） · 我是${if (cls.isOwner) "班主任/创建者" else "班级成员"}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    // 班级总专注
                    val total = cls.members.sumOf { it.weekMinutes } + state.todayFocusMinutes
                    Text("📖 本周班级总专注：${total / 60} 小时 ${total % 60} 分钟", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(10.dp))
                    // 班级周排行
                    Text("📊 班级周打卡排行", style = MaterialTheme.typography.labelLarge)
                    val ranking = (cls.members.map { it.name to it.weekMinutes } + (state.nickname + "（我）" to state.todayFocusMinutes))
                        .sortedByDescending { it.second }
                    ranking.take(5).forEachIndexed { i, (name, min) ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}." }, fontSize = 14.sp, modifier = Modifier.width(30.dp))
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                                color = if (name.contains("我")) Color(0xFF5FA57F) else TextBrown)
                            Text("${min / 60}h${min % 60}m", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val roomName = "${cls.name}·集体自习"
                                vm.startSession(25, 5, 1, "其他", StudyMode.COMPANION, roomName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0)),
                            modifier = Modifier.weight(1f)
                        ) { Text("🎧 全班结伴自习") }
                        OutlinedButton(onClick = { nav.navigate("classforest/$idx") }, modifier = Modifier.weight(1f)) {
                            Text("🌲 班级公共森林")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            TextButton(onClick = { showJoin = true }) { Text("➕ 加入其他班级") }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("创建班级") },
            text = {
                OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("班级名称（如：高三2班）") })
            },
            confirmButton = {
                TextButton(onClick = {
                    if (className.isNotBlank()) { vm.createClass(className.trim()); showCreate = false; className = "" }
                }) { Text("创建并生成班级码") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("取消") } }
        )
    }

    if (showJoin) {
        AlertDialog(
            onDismissRequest = { showJoin = false; joinMsg = "" },
            title = { Text("输入班级码加入") },
            text = {
                Column {
                    OutlinedTextField(value = joinCode, onValueChange = { joinCode = it; joinMsg = "" }, label = { Text("6位班级码") })
                    if (joinMsg.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(joinMsg, color = Color(0xFFE57373), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (!vm.joinClass(joinCode.trim())) joinMsg = "班级码无效，请检查后重试"
                    else { showJoin = false; joinCode = "" }
                }) { Text("加入") }
            },
            dismissButton = { TextButton(onClick = { showJoin = false }) { Text("取消") } }
        )
    }
}
