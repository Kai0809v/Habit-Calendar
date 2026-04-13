package kai.dreamct.habitcalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.ui.components.WheelPicker
import kai.dreamct.habitcalendar.ui.components.calculateSelectedHabit
import kai.dreamct.habitcalendar.ui.screens.home.HomeScreen
import kai.dreamct.habitcalendar.ui.screens.settings.SettingsScreen
import kai.dreamct.habitcalendar.ui.screens.stats.StatsScreen

import androidx.lifecycle.viewmodel.compose.viewModel
import kai.dreamct.habitcalendar.ui.screens.home.HomeViewModel
import kai.dreamct.habitcalendar.ui.theme.MyAppTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // 关键：这里必须是你从Theme Builder导出的Theme函数名（比如MyAppTheme）
            MyAppTheme( // 替换成导出的Theme函数名（比如AppTheme/YourAppNameTheme）
                // darkTheme = false, // 按需设置深色/浅色主题
                dynamicColor = false // 若不需要系统动态颜色，设为false
            ) {
                HabitCalendarApp()
            }
        }
    }
}
@Composable
fun HabitCalendarApp() {
    val navController = rememberNavController()
    // 获取 ViewModel 实例 (它会自动初始化数据库)
    val homeViewModel: HomeViewModel = viewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isHome = currentRoute == "home"
    val density = LocalDensity.current // 获取屏幕密度用于计算

    // 状态
    var showWheel by remember { mutableStateOf(false) }
    var touchPosition by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {

        // 1. 底层：Scaffold (内容 + 导航栏)
        Scaffold(
            contentWindowInsets = WindowInsets.systemBars,
            bottomBar = {
                FloatingNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(innerPadding)
            ) {
                composable("home") {
                    // 传递 ViewModel 实例到 HomeScreen
                    HomeScreen(viewModel = homeViewModel)
                }
                composable("stats") { BackHandler { navController.navigate("home") }; StatsScreen() }
                composable("settings") { BackHandler { navController.navigate("home") }; SettingsScreen() }
            }
        }

        // 2. 遮罩层
        if (showWheel) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) {} // 拦截点击
            )
        }

        // 3. 悬浮按钮 + 轮盘 (位置固定)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 160.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = isHome,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                FloatingWheelFab(
                    isWheelVisible = showWheel,
                    touchOffset = touchPosition,
                    onDragStart = {
                        showWheel = true
                        touchPosition = Offset.Zero // 重置
                    },
                    onDragEnd = {
                        // 使用新的计算函数，包含 maxDistance 逻辑
                        val selected = calculateSelectedHabit(touchPosition, MOCK_HABITS, density)
                        if (selected != null) {
                            println("记录事件: ${selected.name}")
                            // 调用 ViewModel 保存数据
                            homeViewModel.addCheckIn(selected)
                        }
                        showWheel = false
                    },
                    onDragCancel = { showWheel = false },
                    // 这里的 update 只更新数据，不改变 UI 位置
                    onDragUpdate = { dragAmount -> touchPosition += dragAmount }
                )
            }
        }
    }
}
/** 悬浮按钮，图标为+ */
@Composable
fun FloatingWheelFab(
    isWheelVisible: Boolean,
    touchOffset: Offset, // 这只是手指相对于中心的距离数据
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDragUpdate: (Offset) -> Unit
) {
    // 外层 Box 负责监听手势，并且绝对居中
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(96.dp) // 设置触摸区域大小与按钮一致或稍大,B-surface中修改size参数
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        // 累加拖拽量，用于计算角度和距离，但不要把这个 offset 应用到布局上！
                        onDragUpdate(dragAmount)
                    }
                )
            }
    ) {
        // A. 轮盘 (Wheel)
        // 注意：轮盘根据 isWheelVisible 缩放显示，位置始终居中
        val wheelScale by animateFloatAsState(
            targetValue = if (isWheelVisible) 1f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        )

        // 只有需要显示时才渲染，或者一直渲染但透明度为0
        if (isWheelVisible || wheelScale > 0.1f) {
            WheelPicker(
                habits = MOCK_HABITS,
                touchPosition = touchOffset, // 传入触摸偏移量用于高亮计算
                modifier = Modifier
                    // 这里不设置 size，由 WheelOverlay 内部控制 (200.dp)
                    .scale(wheelScale)
            )
        }

        // B. 按钮"+"区域(Fab)
        // 按钮一直显示，长按时稍微变小一点作为反馈
        val fabScale by animateFloatAsState(if (isWheelVisible) 0.8f else 1f)

        Surface(
            modifier = Modifier
                .size(86.dp)
                .scale(fabScale)
                .shadow(8.dp, CircleShape),
            shape = CircleShape,
            color = if (isWheelVisible) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "打卡",
                    modifier = Modifier.size(32.dp),
                    tint = Color.White
                )
            }
        }
    }
}
// 导航栏 (稍微调整，去掉中间的Spacer，因为按钮已经去上面了)
@Composable
fun FloatingNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 48.dp, vertical = 24.dp) // 左右缩进多一点，显得更像悬浮胶囊
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(64.dp)
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(32.dp)) // 增加阴影
            .clip(RoundedCornerShape(32.dp)),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly // 均匀分布三个图标
        ) {
            NavBarItem(Icons.Default.BarChart, "统计", currentRoute == "stats") { onNavigate("stats") }
            NavBarItem(Icons.Default.CalendarToday, "日历", currentRoute == "home") { onNavigate("home") }
            NavBarItem(Icons.Default.Settings, "设置", currentRoute == "settings") { onNavigate("settings") }
        }
    }
}

// 别忘了把 NavBarItem 辅助函数保留在文件底部
@Composable
fun NavBarItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val iconColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp), // 增大点击区域
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
    }
}