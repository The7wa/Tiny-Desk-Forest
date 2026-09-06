package com.deskforest.app.ui.forest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 森林日记：每日学习心得 + 当日森林成长快照，长期沉淀
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    var text by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("😊") }
    val today = state.diary.firstOrNull { it.date == com.deskforest.app.data.todayString() }
    val treeCount = state.plots.count { it.tree != null }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("森林日记", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(8.dp))

        SectionCard(title = "今日记录 ${com.deskforest.app.data.todayString()}") {
            if (today != null) {
                Text("今日已记录：${today.text}", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Text("心情 ${today.mood} ｜ 森林快照：🌳×${today.treeCount}", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text("今天想对森林说些什么？", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("😊", "💪", "🌧", "🌟", "😴").forEach { m ->
                        FilterChip(
                            selected = mood == m, onClick = { mood = m },
                            label = { Text(m) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Mint)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    placeholder = { Text("记录学习心得 / 今日目标 / 复盘总结…") },
                    modifier = Modifier.fillMaxWidth().height(110.dp)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.addDiary(text, mood); text = "" },
                    enabled = text.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FBFA0)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("保存日记（自动搭配当日森林快照 🌳×$treeCount）") }
            }
        }
        Spacer(Modifier.height(12.dp))

        Text("历史日记（永久保存）", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(state.diary) { entry ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .padding(12.dp)
                ) {
                    Row {
                        Text(entry.date, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.weight(1f))
                        Text("${entry.mood} 🌳×${entry.treeCount}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(entry.text, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
