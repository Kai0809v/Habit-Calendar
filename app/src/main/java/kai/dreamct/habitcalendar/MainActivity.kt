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
import androidx.compose.ui.unit.dp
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
import kai.dreamct.habitcalendar.ui.theme.naturalShadow


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyAppTheme(
                dynamicColor = false
            ) {
                HabitCalendarApp()
            }
        }
    }
}

@Composable
fun HabitCalendarApp() {
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val isCalendarExpanded by homeViewModel.isCalendarExpanded.collectAsState()
    val isHome = currentRoute == "home"
    val showFab = isHome && !isCalendarExpanded

    val density = LocalDensity.current
    var showWheel by remember { mutableStateOf(false) }
    var touchPosition by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {

        // 1. 内容层：Scaffold (仅用于状态栏控制)
        Scaffold(
            contentWindowInsets = WindowInsets.systemBars
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() },
                popEnterTransition = { fadeIn() },
                popExitTransition = { fadeOut() }
            ) {
                composable("home") {
                    HomeScreen(viewModel = homeViewModel)
                }
                composable("stats") {
                    BackHandler { navController.navigate("home") }
                    StatsScreen()
                }
                composable("settings") {
                    BackHandler { navController.navigate("home") }
                    SettingsScreen()
                }
            }
        }

        // 2. 遮罩层 (打卡轮盘激活时)
        if (showWheel) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) {}
            )
        }

        // 3. 悬浮按钮 + 轮盘 (Z-10 实体层)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 160.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = showFab,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                FloatingWheelFab(
                    isWheelVisible = showWheel,
                    touchOffset = touchPosition,
                    onDragStart = {
                        showWheel = true
                        touchPosition = Offset.Zero
                    },
                    onDragEnd = {
                        val selected = calculateSelectedHabit(touchPosition, MOCK_HABITS, density)
                        if (selected != null) {
                            homeViewModel.addCheckIn(selected)
                        }
                        showWheel = false
                    },
                    onDragCancel = { showWheel = false },
                    onDragUpdate = { dragAmount -> touchPosition += dragAmount }
                )
            }
        }

        // 4. 底部 Floating Deco 导航栏 (方案要求：Z-10 实体层)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp) // 调整位置：稍微抬高
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            FloatingNavBar(
                currentRoute = currentRoute,
                onNavigate = { route ->
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun FloatingWheelFab(
    isWheelVisible: Boolean,
    touchOffset: Offset,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDragUpdate: (Offset) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(96.dp)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragUpdate(dragAmount)
                    }
                )
            }
    ) {
        val wheelScale by animateFloatAsState(
            targetValue = if (isWheelVisible) 1f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        )

        if (isWheelVisible || wheelScale > 0.1f) {
            WheelPicker(
                habits = MOCK_HABITS,
                touchPosition = touchOffset,
                modifier = Modifier.scale(wheelScale)
            )
        }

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

@Composable
fun FloatingNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    // 使其垂直对称，使用 32.dp 创建完美的胶囊形状 (高度为 64.dp)
    val navShape = RoundedCornerShape(32.dp)
    
    Surface(
        modifier = Modifier
            .padding(horizontal = 56.dp) // 进一步缩小宽度
            .height(64.dp)
            .fillMaxWidth()
            .naturalShadow(elevation = 12.dp, shape = navShape, alpha = 0.1f)
            .clip(navShape),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NavBarItem(Icons.Default.BarChart, "统计", currentRoute == "stats") { onNavigate("stats") }
            NavBarItem(Icons.Default.CalendarToday, "日历", currentRoute == "home") { onNavigate("home") }
            NavBarItem(Icons.Default.Settings, "设置", currentRoute == "settings") { onNavigate("settings") }
        }
    }
}

@Composable
fun NavBarItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    // 增强选中态：使用更显著的 PrimaryContainer 颜色
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val iconColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp)) // 更圆润的点击效果
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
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
