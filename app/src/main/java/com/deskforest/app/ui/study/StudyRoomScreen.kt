package com.deskforest.app.ui.study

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.Phase
import com.deskforest.app.StudyMode
import com.deskforest.app.data.Categories
import com.deskforest.app.ui.art.ClassroomScene
import com.deskforest.app.ui.common.formatTime
import com.deskforest.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyRoomScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val timer by vm.timer.collectAsState()
    val season = com.deskforest.app.data.currentSeason()

    var focusMin by remember { mutableIntStateOf(25) }
    var breakMin by remember { mutableIntStateOf(5) }
    var cycles by remember { mutableIntStateOf(1) }
    var category by remember { mutableStateOf("刷题") }
    var showAbandon by remember { mutableStateOf(false) }
    var customFocus by remember { mutableStateOf(false) }
    var customBreak by remember { mutableStateOf(false) }

    val night = state.settings.eyeCare || state.equippedBg == "bg_night"
    val running = timer.phase != Phase.IDLE

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("自习教室", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            Text(
                if (state.settings.eyeCare) "护眼中" else "护眼模式",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { vm.updateSettings { it.copy(eyeCare = !it.eyeCare) } }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        // 动态卡通教室场景
        ClassroomScene(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.5f)
                .clip(RoundedCornerShape(20.dp)),
            night = night,
            season = season,
            bgId = state.equippedBg,
            deskId = state.equippedDesk,
            outfitId = state.equippedOutfit,
            characterState = if (running && timer.phase == Phase.FOCUS) 0 else if (timer.phase == Phase.BREAK) 1 else 2,
            remainingText = ""
        )

        Spacer(Modifier.height(16.dp))

        if (!running) {
            // ---------- 番茄钟配置 ----------
            SectionCard(title = "番茄钟设置") {
                Text("专注时长", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 25, 30, 40, 60).forEach { m ->
                        FilterChip(
                            selected = focusMin == m && !customFocus,
                            onClick = { focusMin = m; customFocus = false },
                            label = { Text("${m}min") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Mint)
                        )
                    }
                    FilterChip(
                        selected = customFocus,
                        onClick = { customFocus = true },
                        label = { Text("自定义") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Mint)
                    )
                }
                if (customFocus) {
                    Text("自定义专注时长：${focusMin}min（10–120）", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = focusMin.toFloat(), onValueChange = { focusMin = it.toInt().coerceIn(10, 120) },
                        valueRange = 10f..120f, steps = 109,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF7FBFA0))
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("休息时长", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { m ->
                        FilterChip(
                            selected = breakMin == m && !customBreak,
                            onClick = { breakMin = m; customBreak = false },
                            label = { Text("${m}min") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PeachPink)
                        )
                    }
                    FilterChip(
                        selected = customBreak,
                        onClick = { customBreak = true },
                        label = { Text("自定义") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PeachPink)
                    )
                }
                if (customBreak) {
                    Text("自定义休息时长：${breakMin}min", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = breakMin.toFloat(), onValueChange = { breakMin = it.toInt().coerceIn(1, 30) },
                        valueRange = 1f..30f, steps = 28,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFF3A9B8))
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("循环模式", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "单次", 3 to "3轮", 5 to "5轮", 0 to "无限").forEach { (c, label) ->
                        FilterChip(
                            selected = cycles == c,
                            onClick = { cycles = c },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lavender)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            SectionCard(title = "学习分类（沉淀你的专属报表）") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Categories.all.take(4).forEach { c ->
                        FilterChip(
                            selected = category == c, onClick = { category = c },
                            label = { Text(c) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Mint)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Categories.all.drop(4).forEach { c ->
                        FilterChip(
                            selected = category == c, onClick = { category = c },
                            label = { Text(c) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Mint)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // 双模式入口
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { vm.startSession(focusMin, breakMin, cycles, category, StudyMode.SOLO) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("单人自习", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { nav.navigate("companion") },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF5FA57F))
                ) {
                    Text("🎧 结伴自习室", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "🔒 专注保护已开启：中途切出将不计入有效时长、不发放道具奖励\n💧 每10分钟得清水×1 ｜ 🌿 每30分钟得肥料×1 ｜ ✨ 满60分钟得高级肥料",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        } else {
            // ---------- 计时进行中（锁定界面） ----------
            SectionCard {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (timer.mode == StudyMode.COMPANION) "🎧 结伴自习 · ${timer.roomName}" else "📖 单人自习",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (timer.phase == Phase.FOCUS) "专注中 · ${timer.category}" else "休息一下 · 托腮放松",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        formatTime(timer.remainingSec),
                        fontSize = 58.sp, fontWeight = FontWeight.Bold, color = if (timer.phase == Phase.FOCUS) Color(0xFF5FA57F) else Color(0xFFF3A9B8)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when (timer.totalCycles) {
                            0 -> "第 ${timer.cycle} 轮 · 无限循环"
                            else -> "第 ${timer.cycle}/${timer.totalCycles} 轮"
                        } + " ｜ 本session已专注 ${timer.focusedMinutesThisSession} 分钟",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "🔒 专注保护中：界面已锁定，请安心学习",
                        style = MaterialTheme.typography.bodyMedium, color = TextSoft
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { showAbandon = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373))
                        ) { Text("放弃本次专注") }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showAbandon) {
        AlertDialog(
            onDismissRequest = { showAbandon = false },
            title = { Text("确定放弃吗？") },
            text = { Text("中途退出不计入有效时长，也不会获得任何道具奖励哦。") },
            confirmButton = {
                TextButton(onClick = { showAbandon = false; vm.abandonSession() }) { Text("狠心放弃", color = Color(0xFFE57373)) }
            },
            dismissButton = { TextButton(onClick = { showAbandon = false }) { Text("继续专注") } }
        )
    }
}
