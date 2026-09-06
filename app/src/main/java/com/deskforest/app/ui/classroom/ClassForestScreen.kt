package com.deskforest.app.ui.classroom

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
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.data.Saplings
import com.deskforest.app.data.Tree
import com.deskforest.app.data.currentSeason
import com.deskforest.app.ui.art.ForestCanvas
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.forest.speciesEmoji
import com.deskforest.app.ui.theme.*

// 班级公共森林：全员共同种树，打造班级专属景观
@Composable
fun ClassForestScreen(nav: NavHostController, vm: MainViewModel, classIndex: Int) {
    val state by vm.state.collectAsState()
    val cls = state.classes.getOrNull(classIndex)
    var plantAt by remember { mutableStateOf<Int?>(null) }

    if (cls == null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("班级不存在", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("「${cls.name}」公共森林", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(8.dp))
        val treeCount = cls.publicForest.count { it.tree != null }
        SectionCard {
            Text("🌳 班级树木 $treeCount 棵 ｜ 全班共同种树、共同养护，打造班级专属景观", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(6.dp))
            Text("种树消耗普通肥料×1，浇水消耗清水×1（道具来自日常专注奖励）", style = MaterialTheme.typography.bodyMedium, color = TextSoft)
        }
        Spacer(Modifier.height(12.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(400.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            ForestCanvas(
                modifier = Modifier.fillMaxSize(),
                plots = cls.publicForest,
                season = currentSeason(),
                skinId = "skin_grass",
                showAnimals = true,
                onPlotTap = { plantAt = it }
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
                                    .clickable { plantAt = idx }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    plantAt?.let { idx ->
        val plot = cls.publicForest.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { plantAt = null },
            title = { Text("第 ${idx + 1} 号班级地块") },
            text = {
                Column {
                    val tree = plot?.tree
                    when {
                        !plot!!.unlocked -> Text("🔒 地块未解锁")
                        tree == null -> {
                            Text("空地块，消耗普通肥料×1 种上班级之树", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("tree", "sakura", "maple", "star").forEach { sp ->
                                    OutlinedButton(
                                        onClick = { vm.plantClassTree(classIndex, idx, sp); plantAt = null },
                                        enabled = state.unlockedSaplings.contains(sp) && state.inventory.fertilizer > 0
                                    ) { Text(speciesEmoji(sp)) }
                                }
                            }
                        }
                        else -> {
                            Text("${Saplings.byId(tree.speciesId).name} · 成长值 ${tree.growth}")
                            Text("💧 水分 ${tree.thirst}%", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { vm.waterClassTree(classIndex, idx); plantAt = null },
                                enabled = state.inventory.water > 0
                            ) { Text("浇水 💧×${state.inventory.water}") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { plantAt = null }) { Text("关闭") } }
        )
    }
}
