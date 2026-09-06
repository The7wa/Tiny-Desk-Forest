package com.deskforest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.deskforest.app.ui.classroom.ClassScreen
import com.deskforest.app.ui.classroom.ClassForestScreen
import com.deskforest.app.ui.forest.DiaryScreen
import com.deskforest.app.ui.common.EyeCareOverlay
import com.deskforest.app.ui.friends.FriendForestScreen
import com.deskforest.app.ui.friends.FriendsScreen
import com.deskforest.app.ui.profile.CustomizeScreen
import com.deskforest.app.ui.profile.ProfileScreen
import com.deskforest.app.ui.profile.SettingsScreen
import com.deskforest.app.ui.study.CompanionRoomScreen
import com.deskforest.app.ui.study.StudyRoomScreen
import com.deskforest.app.ui.tasks.TasksScreen
import com.deskforest.app.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DeskForestTheme { DeskForestApp() }
        }
    }
}

data class Tab(val route: String, val label: String, val icon: ImageVector)

val mainTabs = listOf(
    Tab("study", "自习教室", Icons.Filled.School),
    Tab("forest", "我的森林", Icons.Filled.Park),
    Tab("friends", "好友", Icons.Filled.Group),
    Tab("myclass", "班级", Icons.Filled.Apartment),
    Tab("tasks", "任务", Icons.Filled.EmojiEvents),
    Tab("profile", "我的", Icons.Filled.Person)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeskForestApp(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // 防作弊：监听前后台切换
    val activity = androidx.compose.ui.platform.LocalContext.current as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> vm.onAppPause()
                Lifecycle.Event.ON_RESUME -> vm.onAppResume()
                else -> {}
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    // 全局事件提示
    LaunchedEffect(Unit) {
        vm.events.collect { msg ->
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val settings by vm.state.collectAsState()

    Box {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = { ForestBottomBar(nav) }
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = "study",
                modifier = Modifier
                    .fillMaxSize()
                    .background(WarmWhite)
                    .padding(bottom = padding.calculateBottomPadding())
            ) {
                composable("study") { StudyRoomScreen(nav, vm) }
                composable("companion") { CompanionRoomScreen(nav, vm) }
                composable("forest") { com.deskforest.app.ui.forest.ForestScreen(nav, vm) }
                composable("diary") { DiaryScreen(nav, vm) }
                composable("friends") { FriendsScreen(nav, vm) }
                composable("friendforest/{fid}") {
                    FriendForestScreen(nav, vm, it.arguments?.getString("fid") ?: "")
                }
                composable("rank") { com.deskforest.app.ui.friends.RankScreen(nav, vm) }
                composable("myclass") { ClassScreen(nav, vm) }
                composable("classforest/{idx}") {
                    ClassForestScreen(nav, vm, (it.arguments?.getString("idx") ?: "0").toIntOrNull() ?: 0)
                }
                composable("tasks") { TasksScreen(nav, vm) }
                composable("profile") { ProfileScreen(nav, vm) }
                composable("settings") { SettingsScreen(nav, vm) }
                composable("customize") { CustomizeScreen(nav, vm) }
            }
        }
        // 护眼模式暖色滤镜
        EyeCareOverlay(settings.settings.eyeCare)
    }
}

@Composable
fun ForestBottomBar(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    if (current == null || current !in mainTabs.map { it.route }) return
    NavigationBar(containerColor = Color(0xFFFFFBF2), tonalElevation = 6.dp) {
        mainTabs.forEach { tab ->
            NavigationBarItem(
                selected = current == tab.route,
                onClick = {
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF5FA57F),
                    selectedTextColor = Color(0xFF5FA57F),
                    indicatorColor = Mint
                )
            )
        }
    }
}
