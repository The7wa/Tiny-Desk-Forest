package com.deskforest.app.ui.profile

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
import com.deskforest.app.data.DecoDefs
import com.deskforest.app.ui.art.ClassroomScene
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 免费个性化装扮：教室背景 / 课桌样式 / Q版小人穿搭 / 森林皮肤
@Composable
fun CustomizeScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("个性化装扮（全部免费）", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(10.dp))

        // 预览
        ClassroomScene(
            modifier = Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(20.dp)),
            night = state.settings.eyeCare || state.equippedBg == "bg_night",
            season = com.deskforest.app.data.currentSeason(),
            bgId = state.equippedBg,
            deskId = state.equippedDesk,
            outfitId = state.equippedOutfit,
            characterState = 0,
            remainingText = ""
        )
        Spacer(Modifier.height(12.dp))

        DecoGroup(vm, state, "🏫 教室背景", "bg")
        DecoGroup(vm, state, "🪑 课桌样式", "desk")
        DecoGroup(vm, state, "🎽 Q版小人穿搭", "outfit")
        DecoGroup(vm, state, "🌿 森林皮肤", "skin")
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DecoGroup(vm: MainViewModel, state: com.deskforest.app.data.AppState, title: String, kind: String) {
    val equipped = when (kind) {
        "bg" -> state.equippedBg; "desk" -> state.equippedDesk
        "outfit" -> state.equippedOutfit; else -> state.equippedSkin
    }
    SectionCard(title = title) {
        DecoDefs.all.filter { it.kind == kind }.forEach { deco ->
            val unlocked = deco.id in state.unlockedDecos
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (equipped == deco.id) Mint.copy(alpha = 0.4f) else Color(0xFFF7F4EE))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(deco.emoji, fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(deco.name, style = MaterialTheme.typography.labelLarge)
                    Text(if (unlocked) "已解锁" else "🔒 ${deco.unlockDesc}", style = MaterialTheme.typography.bodyMedium)
                }
                if (equipped == deco.id) {
                    Text("使用中 ✓", color = Color(0xFF5FA57F), style = MaterialTheme.typography.labelLarge)
                } else {
                    TextButton(onClick = { if (unlocked) vm.equipDeco(kind, deco.id) }, enabled = unlocked) {
                        Text(if (unlocked) "穿戴" else "未解锁")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
}
