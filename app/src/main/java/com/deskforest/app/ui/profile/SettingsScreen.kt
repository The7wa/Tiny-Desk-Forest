package com.deskforest.app.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.deskforest.app.MainViewModel
import com.deskforest.app.ui.common.SectionCard
import com.deskforest.app.ui.theme.*

// 基础设置：铃声/护眼/隐私/数据备份/账号
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: NavHostController, vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var showRename by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(state.nickname) }
    var showReset by remember { mutableStateOf(false) }

    // 导出备份
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val json = vm.exportBackup()
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            android.widget.Toast.makeText(context, "备份已导出 ✓", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    // 导入备份
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            if (text != null) vm.importBackup(text)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← 返回") }
            Text("设置", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(8.dp))

        SectionCard(title = "账号管理") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("昵称：${state.nickname}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { nameInput = state.nickname; showRename = true }) { Text("修改") }
            }
            Text("用户ID：${state.userId}（唯一身份，用于添加好友）", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "提示音") {
            Text("专注结束轻柔动漫铃声（无刺耳噪音）", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = state.settings.chimeVolume,
                onValueChange = { vm.updateSettings { s -> s.copy(chimeVolume = it) } },
                colors = SliderDefaults.colors(thumbColor = Color(0xFF7FBFA0))
            )
        }
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "显示与护眼") {
            ToggleRow("护眼模式（暖色底）", state.settings.eyeCare) {
                vm.updateSettings { s -> s.copy(eyeCare = !s.eyeCare) }
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "隐私") {
            ToggleRow("森林公开（好友可访问互助）", state.settings.forestPublic) { vm.toggleForestPublic() }
        }
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "数据备份与恢复") {
            Text("导出全部专注记录、森林、日记为JSON文件，支持恢复", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { exportLauncher.launch("deskforest_backup.json") }, modifier = Modifier.weight(1f)) {
                    Text("导出备份")
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.weight(1f)) {
                    Text("导入恢复")
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionCard(title = "关于") {
            Text("课桌森林 v1.0.0", style = MaterialTheme.typography.labelLarge)
            Text(
                "纯公益自律工具：全程无充值、无内购、无广告、无弹窗推广。\n专注每一刻，种出属于自己的整片森林。",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showReset = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373)),
            modifier = Modifier.fillMaxWidth()
        ) { Text("重置全部数据（演示用）") }
        Spacer(Modifier.height(24.dp))
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("修改昵称") },
            text = { OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("新昵称") }) },
            confirmButton = { TextButton(onClick = { vm.rename(nameInput); showRename = false }) { Text("保存") } },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("取消") } }
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("确认重置？") },
            text = { Text("将清空全部森林、专注记录与好友数据，且无法恢复。") },
            confirmButton = { TextButton(onClick = { vm.resetAll(); showReset = false }) { Text("确认重置", color = Color(0xFFE57373)) } },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { onChange() })
    }
}
