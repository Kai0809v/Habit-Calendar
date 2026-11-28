package kai.dreamct.habitcalendar.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.Config
import kai.dreamct.habitcalendar.TimeRingSpeed
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.models.CheckInType
import kai.dreamct.habitcalendar.models.COMMON_COLORS
import kai.dreamct.habitcalendar.models.COMMON_ICONS
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.HabitTypeConfig
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.models.toEntity
import kai.dreamct.habitcalendar.ui.theme.AppTheme
import kai.dreamct.habitcalendar.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Preview(showBackground = true)
@Composable
fun SettingsScreen() {
    val scrollState = rememberScrollState()
    var showManageHabits by remember { mutableStateOf(false) }
    var showMakeUpCheckIn by remember { mutableStateOf(false) }
    var showTrackedGoals by remember { mutableStateOf(false) }
    var showCalendarSettings by remember { mutableStateOf(false) }
    var showThemeSettings by remember { mutableStateOf(false) }
    var showTimeRingSettings by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val config = remember { Config.getInstance(context) }
    val calendarDisplayMode by config.calendarDisplayMode.collectAsState()
    val currentTheme by config.appTheme.collectAsState()
    val trackedHabitIds by config.trackedHabitIds.collectAsState()
    val timeRingEnabled by config.timeRingEnabled.collectAsState()
    val timeRingSpeed by config.timeRingSpeed.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "管理习惯与个性化选项",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        // 打卡管理
        SettingsSectionTitle("打卡管理")
        SettingsCard {
            SettingListItem(
                title = "管理打卡项目",
                subtitle = "增加、删除或修改图标颜色",
                icon = Icons.Default.EditCalendar,
                onClick = { showManageHabits = true }
            )
            SettingsDivider()
            SettingListItem(
                title = "补录打卡",
                subtitle = "补录遗漏的打卡记录",
                icon = Icons.Default.AddTask,
                onClick = { showMakeUpCheckIn = true }
            )
            SettingsDivider()
            SettingListItem(
                title = "追踪打卡目标",
                subtitle = if (trackedHabitIds.isEmpty()) "未设置，选择后将在首页展示进度"
                          else "已选择 ${trackedHabitIds.size} 项",
                icon = Icons.Default.TrackChanges,
                onClick = { showTrackedGoals = true }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 个性化
        SettingsSectionTitle("个性化")

        SettingsCard {
            SettingListItem(
                title = "日历设置",
                subtitle = calendarDisplayMode.displayName,
                icon = Icons.Default.EditCalendar,
                onClick = { showCalendarSettings = true }
            )
            SettingsDivider()
            SettingListItem(
                title = "主题颜色",
                subtitle = currentTheme.displayName,
                icon = Icons.Default.Palette,
                onClick = { showThemeSettings = true }
            )
            SettingsDivider()
            SettingListItem(
                title = "今日时间环",
                subtitle = if (timeRingEnabled) "已开启 · ${timeRingSpeed.displayName}" else "已关闭",
                icon = Icons.Default.Timelapse,
                onClick = { showTimeRingSettings = true }
            )
            SettingsDivider()
            SettingListItem(
                title = "字体设置",
                subtitle = "标准",
                icon = Icons.Default.TextFields
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 通知
        SettingsSectionTitle("通知")
        SettingsCard {
            var reminderEnabled by remember { mutableStateOf(true) }
            SettingSwitchItem(
                title = "每日提醒",
                subtitle = "20:00",
                icon = Icons.Default.Notifications,
                checked = reminderEnabled,
                onCheckedChange = { reminderEnabled = it }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 数据
        SettingsSectionTitle("数据")
        SettingsCard {
            SettingListItem(
                title = "数据备份",
                subtitle = "未开启",
                icon = Icons.Default.CloudUpload
            )
            SettingsDivider()
            SettingListItem(
                title = "清除缓存",
                icon = Icons.Default.DeleteSweep
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 关于
        SettingsSectionTitle("关于")
        SettingsCard {
            SettingListItem(
                title = "版本信息",
                subtitle = "v1.0.0",
                icon = Icons.Default.Info
            )
            SettingsDivider()
            SettingListItem(
                title = "反馈问题",
                icon = Icons.Default.Feedback
            )
        }

        Spacer(modifier = Modifier.height(112.dp))
    }

    if (showManageHabits) {
        ManageHabitsDialog(onDismiss = { showManageHabits = false })
    }

    if (showMakeUpCheckIn) {
        MakeUpCheckInDialog(onDismiss = { showMakeUpCheckIn = false })
    }

    if (showTrackedGoals) {
        TrackedGoalsDialog(
            trackedIds = trackedHabitIds,
            onToggle = { habitId, checked -> config.toggleTrackedHabit(habitId, checked) },
            onDismiss = { showTrackedGoals = false }
        )
    }

    if (showCalendarSettings) {
        CalendarSettingsDialog(
            currentMode = calendarDisplayMode,
            onModeSelected = { config.setCalendarDisplayMode(it) },
            onDismiss = { showCalendarSettings = false }
        )
    }

    if (showThemeSettings) {
        ThemeSettingsDialog(
            currentTheme = currentTheme,
            onThemeSelected = { config.setAppTheme(it) },
            onDismiss = { showThemeSettings = false }
        )
    }

    if (showTimeRingSettings) {
        TimeRingSettingsDialog(
            enabled = timeRingEnabled,
            speed = timeRingSpeed,
            onEnabledChange = { config.setTimeRingEnabled(it) },
            onSpeedSelected = { config.setTimeRingSpeed(it) },
            onDismiss = { showTimeRingSettings = false }
        )
    }
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Preview(showBackground = true)
@Composable
fun ManageHabitsDialogPreview() {
    MaterialTheme {
        ManageHabitsDialog(onDismiss = {})
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageHabitsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("管理项目", "新增项目")

    // 表单状态 —— "新增项目"与"编辑项目"共用同一套字段，便于复用 HabitConfigForm
    var editingHabitId by remember { mutableStateOf<String?>(null) } // 非 null 表示正在编辑该项目
    var formName by remember { mutableStateOf("") }
    var formColor by remember { mutableStateOf(COMMON_COLORS.first()) }
    var formIcon by remember { mutableStateOf(COMMON_ICONS.first()) }
    var formCheckInType by remember { mutableStateOf(CheckInType.SINGLE) }
    var formDailyTargetCount by remember { mutableStateOf("3") }
    var formDefaultDurationMinutes by remember { mutableStateOf("60") }
    var formDailyTargetMinutes by remember { mutableStateOf("120") }
    var formAllowManualDurationEdit by remember { mutableStateOf(true) }

    // 进入新增模式：重置表单为默认值
    fun enterNewMode() {
        editingHabitId = null
        formName = ""
        formColor = COMMON_COLORS.first()
        formIcon = COMMON_ICONS.first()
        formCheckInType = CheckInType.SINGLE
        formDailyTargetCount = "3"
        formDefaultDurationMinutes = "60"
        formDailyTargetMinutes = "120"
        formAllowManualDurationEdit = true
    }

    // 进入编辑模式：用已有项目的值预填表单（例如"学习"项目会加载 DURATION 配置）
    fun enterEditMode(habit: HabitType) {
        editingHabitId = habit.id
        formName = habit.name
        formColor = habit.color
        formIcon = habit.icon
        formCheckInType = habit.config.type
        formDailyTargetCount = habit.config.dailyTargetCount.toString()
        formDefaultDurationMinutes = habit.config.defaultDurationMinutes.toString()
        formDailyTargetMinutes = habit.config.dailyTargetMinutes.toString()
        formAllowManualDurationEdit = habit.config.allowManualDurationEdit
    }

    // 根据当前表单状态构建配置对象
    fun buildConfig(): HabitTypeConfig = HabitTypeConfig(
        type = formCheckInType,
        dailyTargetCount = formDailyTargetCount.toIntOrNull()?.coerceAtLeast(1) ?: 1,
        defaultDurationMinutes = formDefaultDurationMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 60,
        dailyTargetMinutes = formDailyTargetMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 120,
        allowManualDurationEdit = formAllowManualDurationEdit
    )

    val isEditing = editingHabitId != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (isEditing && selectedTab == 0) "编辑打卡项目" else "打卡项目管理")
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    divider = {},
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                // 切换到"新增项目"时重置表单为默认值
                                if (index == 1) enterNewMode()
                                // 切换到"管理项目"时退出编辑模式，回到列表
                                if (index == 0) editingHabitId = null
                            },
                            text = { Text(title) }
                        )
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                when (selectedTab) {
                    0 -> {
                        if (isEditing) {
                            // 编辑模式：显示预填好已有值的配置表单（支持修改打卡类型）
                            HabitConfigForm(
                                name = formName,
                                onNameChange = { formName = it },
                                selectedColor = formColor,
                                onColorChange = { formColor = it },
                                selectedIcon = formIcon,
                                onIconChange = { formIcon = it },
                                checkInType = formCheckInType,
                                onCheckInTypeChange = { formCheckInType = it },
                                dailyTargetCount = formDailyTargetCount,
                                onDailyTargetCountChange = { formDailyTargetCount = it },
                                defaultDurationMinutes = formDefaultDurationMinutes,
                                onDefaultDurationMinutesChange = { formDefaultDurationMinutes = it },
                                dailyTargetMinutes = formDailyTargetMinutes,
                                onDailyTargetMinutesChange = { formDailyTargetMinutes = it },
                                allowManualDurationEdit = formAllowManualDurationEdit,
                                onAllowManualDurationEditChange = { formAllowManualDurationEdit = it }
                            )
                        } else {
                            // 列表模式：展示所有项目，每项可编辑或删除
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                    MOCK_HABITS.forEach { habit ->
                                        ListItem(
                                            headlineContent = { Text(habit.name) },
                                            supportingContent = {
                                                Text(
                                                    habit.config.type.displayName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            leadingContent = {
                                                Icon(habit.icon, contentDescription = null, tint = habit.color)
                                            },
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(onClick = { enterEditMode(habit) }) {
                                                        Icon(
                                                            Icons.Default.Edit,
                                                            contentDescription = "编辑",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    IconButton(onClick = {
                                                        val habitId = habit.id
                                                        MOCK_HABITS.remove(habit)
                                                        scope.launch(Dispatchers.IO) {
                                                            AppDatabase.getDatabase(context).habitDao()
                                                                .deleteHabit(habitId)
                                                        }
                                                    }) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "删除",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            },
                                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                        )
                                        if (MOCK_HABITS.last() != habit) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        // 新增模式：显示空表单，含打卡类型选择与差异化配置
                        HabitConfigForm(
                            name = formName,
                            onNameChange = { formName = it },
                            selectedColor = formColor,
                            onColorChange = { formColor = it },
                            selectedIcon = formIcon,
                            onIconChange = { formIcon = it },
                            checkInType = formCheckInType,
                            onCheckInTypeChange = { formCheckInType = it },
                            dailyTargetCount = formDailyTargetCount,
                            onDailyTargetCountChange = { formDailyTargetCount = it },
                            defaultDurationMinutes = formDefaultDurationMinutes,
                            onDefaultDurationMinutesChange = { formDefaultDurationMinutes = it },
                            dailyTargetMinutes = formDailyTargetMinutes,
                            onDailyTargetMinutesChange = { formDailyTargetMinutes = it },
                            allowManualDurationEdit = formAllowManualDurationEdit,
                            onAllowManualDurationEditChange = { formAllowManualDurationEdit = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                // 编辑模式（管理 Tab 下）：保存修改到对应项目
                selectedTab == 0 && isEditing -> {
                    Button(
                        onClick = {
                            val targetId = editingHabitId
                            if (targetId != null && formName.isNotBlank()) {
                                /*
                                 * 历史数据兼容迁移策略（打卡类型变更时，不在保存时做物理迁移，
                                 * 由读取端按以下规则兼容展示）：
                                 * - SINGLE -> MULTIPLE：历史记录保持不变，每条记录计为 1 次
                                 * - SINGLE / MULTIPLE -> DURATION：历史记录的 durationMinutes 为 null，显示时按 0 处理
                                 * - DURATION -> SINGLE / MULTIPLE：历史 duration 数据保留但不展示
                                 */
                                val index = MOCK_HABITS.indexOfFirst { it.id == targetId }
                                if (index >= 0) {
                                    val original = MOCK_HABITS[index]
                                    val updated = original.copy(
                                        name = formName,
                                        color = formColor,
                                        icon = formIcon,
                                        config = buildConfig()
                                    )
                                    MOCK_HABITS[index] = updated
                                    // 持久化到数据库
                                    scope.launch(Dispatchers.IO) {
                                        AppDatabase.getDatabase(context).habitDao()
                                            .upsertHabit(updated.toEntity(index))
                                    }
                                }
                                editingHabitId = null // 保存后退出编辑模式，返回列表
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("保存")
                    }
                }
                // 新增模式：创建并添加新项目（含 config）
                selectedTab == 1 -> {
                    Button(
                        onClick = {
                            if (formName.isNotBlank()) {
                                val newId = ((MOCK_HABITS.maxOfOrNull { it.id.toIntOrNull() ?: 0 } ?: 0) + 1).toString()
                                val newHabit = HabitType(
                                    id = newId,
                                    name = formName,
                                    color = formColor,
                                    icon = formIcon,
                                    config = buildConfig()
                                )
                                MOCK_HABITS.add(newHabit)
                                // 持久化到数据库
                                scope.launch(Dispatchers.IO) {
                                    AppDatabase.getDatabase(context).habitDao()
                                        .upsertHabit(newHabit.toEntity(MOCK_HABITS.size - 1))
                                }
                                enterNewMode()
                                selectedTab = 0
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("添加")
                    }
                }
                // 管理列表模式：关闭对话框
                else -> {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
        },
        dismissButton = {
            when {
                // 编辑模式：取消编辑，返回列表（不切换 Tab）
                selectedTab == 0 && isEditing -> {
                    TextButton(onClick = { editingHabitId = null }) { Text("取消") }
                }
                // 新增模式：取消新增，切回管理 Tab
                selectedTab == 1 -> {
                    TextButton(onClick = { selectedTab = 0; editingHabitId = null }) { Text("取消") }
                }
            }
        }
    )
}

/**
 * 打卡项目配置表单：新增项目与编辑项目共用。
 * 包含名称、颜色、图标，以及打卡类型选择与类型相关差异化配置。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitConfigForm(
    name: String,
    onNameChange: (String) -> Unit,
    selectedColor: Color,
    onColorChange: (Color) -> Unit,
    selectedIcon: ImageVector,
    onIconChange: (ImageVector) -> Unit,
    checkInType: CheckInType,
    onCheckInTypeChange: (CheckInType) -> Unit,
    dailyTargetCount: String,
    onDailyTargetCountChange: (String) -> Unit,
    defaultDurationMinutes: String,
    onDefaultDurationMinutesChange: (String) -> Unit,
    dailyTargetMinutes: String,
    onDailyTargetMinutesChange: (String) -> Unit,
    allowManualDurationEdit: Boolean,
    onAllowManualDurationEditChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        // 项目名称
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("项目名称") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
        Spacer(Modifier.height(16.dp))

        // 选择颜色
        Text("选择颜色", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(40.dp),
            modifier = Modifier.height(100.dp)
        ) {
            items(COMMON_COLORS) { color ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selectedColor == color) 2.dp else 0.dp,
                            color = if (selectedColor == color) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onColorChange(color) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // 选择图标
        Text("选择图标", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(40.dp),
            modifier = Modifier.height(100.dp)
        ) {
            items(COMMON_ICONS) { icon ->
                IconButton(
                    onClick = { onIconChange(icon) },
                    modifier = Modifier
                        .background(
                            if (selectedIcon == icon) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            CircleShape
                        )
                ) {
                    Icon(icon, contentDescription = null, tint = selectedColor)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // 打卡类型选择：单日单次 / 单日多次 / 时长记录
        Text("打卡类型", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            CheckInType.entries.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = checkInType == type,
                    onClick = { onCheckInTypeChange(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, CheckInType.entries.size)
                ) {
                    Text(type.displayName)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // 根据选中类型显示差异化配置
        when (checkInType) {
            CheckInType.MULTIPLE -> {
                // 单日多次：每日目标次数
                OutlinedTextField(
                    value = dailyTargetCount,
                    onValueChange = { onDailyTargetCountChange(it.filter { ch -> ch.isDigit() }) },
                    label = { Text("每日目标次数") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
            CheckInType.DURATION -> {
                // 时长记录：默认单次时长、每日目标总时长、允许手动修改时长
                OutlinedTextField(
                    value = defaultDurationMinutes,
                    onValueChange = { onDefaultDurationMinutesChange(it.filter { ch -> ch.isDigit() }) },
                    label = { Text("默认单次时长（分钟）") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dailyTargetMinutes,
                    onValueChange = { onDailyTargetMinutesChange(it.filter { ch -> ch.isDigit() }) },
                    label = { Text("每日目标总时长（分钟）") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                ListItem(
                    headlineContent = { Text("允许手动修改时长") },
                    trailingContent = {
                        Switch(
                            checked = allowManualDurationEdit,
                            onCheckedChange = onAllowManualDurationEditChange
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
            CheckInType.SINGLE -> {
                // 单日单次：无额外配置
            }
        }
    }
}

/**
 * 追踪打卡目标选择对话框：从现有打卡项目中勾选要在首页展示进度的目标。
 * 点击即保存，无需额外确认。
 */
@Composable
fun TrackedGoalsDialog(
    trackedIds: Set<String>,
    onToggle: (habitId: String, checked: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("追踪打卡目标") },
        text = {
            Column {
                Text(
                    text = "勾选要在首页追踪的打卡项目",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                if (MOCK_HABITS.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "暂无打卡项目，请先在「管理打卡项目」中添加",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        MOCK_HABITS.forEach { habit ->
                            val checked = habit.id in trackedIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggle(habit.id, !checked) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Icon(habit.icon, contentDescription = null, tint = habit.color)
                                Spacer(Modifier.width(10.dp))
                                Text(habit.name)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakeUpCheckInDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedHabit by remember { mutableStateOf(MOCK_HABITS.firstOrNull()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedTime by remember { mutableStateOf(LocalTime.now()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("补录打卡") },
        text = {
            Column {
                Text("选择打卡项", style = MaterialTheme.typography.labelLarge)
                MOCK_HABITS.forEach { habit ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedHabit = habit }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(selected = selectedHabit == habit, onClick = { selectedHabit = habit })
                        Icon(habit.icon, contentDescription = null, tint = habit.color)
                        Spacer(Modifier.width(8.dp))
                        Text(habit.name)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("选择时间", style = MaterialTheme.typography.labelLarge)
                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        val formattedDateTime = LocalDateTime.of(selectedDate, selectedTime)
                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        Text(formattedDateTime)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    selectedHabit?.let { habit ->
                        val dateTime = LocalDateTime.of(selectedDate, selectedTime)
                        scope.launch {
                            makeUpCheckIn(context, habit, dateTime)
                            onDismiss()
                        }
                    }
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay().toEpochSecond(java.time.ZoneOffset.UTC) * 1000
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDate = java.time.Instant.ofEpochMilli(it)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDate()
                        showDatePicker = false
                        showTimePicker = true
                    }
                }) { Text("下一步") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            },
            title = { Text("选择具体时间") },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}

@Composable
fun ThemeSettingsDialog(
    currentTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    var isSwitching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!isSwitching) onDismiss() },
        title = { Text("主题颜色") },
        text = {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AppTheme.entries.forEach { theme ->
                        val isSelected = theme == currentTheme
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isSwitching) {
                                    if (theme == currentTheme) {
                                        onDismiss()
                                        return@clickable
                                    }
                                    isSwitching = true
                                    scope.launch {
                                        delay(600)
                                        onThemeSelected(theme)
                                        isSwitching = false
                                        onDismiss()
                                    }
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                enabled = !isSwitching
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = 56.dp, height = 32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = theme.previewColors
                                                .ifEmpty { listOf(Color.Gray) }
                                        )
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                    }
                }

                if (isSwitching) {
                    Surface(
                        modifier = Modifier.matchParentSize(),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "主题切换中...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isSwitching) { Text("关闭") }
        }
    )
}

@Composable
fun CalendarSettingsDialog(
    currentMode: CalendarDisplayMode,
    onModeSelected: (CalendarDisplayMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("日历显示样式") },
        text = {
            Column {
                CalendarDisplayMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onModeSelected(mode)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp)
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                onModeSelected(mode)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

/**
 * 今日时间环设置：开关 + 尾部流动动画速度。
 * 时间环显示在首页「今日追踪」卡片边缘，进度体现今日剩余时间。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeRingSettingsDialog(
    enabled: Boolean,
    speed: TimeRingSpeed,
    onEnabledChange: (Boolean) -> Unit,
    onSpeedSelected: (TimeRingSpeed) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("今日时间环") },
        text = {
            Column {
                Text(
                    text = "在「今日追踪」卡片边缘显示一圈今日剩余时间进度，随时间推移顺时针减少。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("显示时间环", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "关闭后卡片恢复普通边缘",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = onEnabledChange)
                }
                Spacer(Modifier.height(16.dp))
                Text("动画速度", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TimeRingSpeed.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = speed == option,
                            onClick = { onSpeedSelected(option) },
                            enabled = enabled,
                            shape = SegmentedButtonDefaults.itemShape(index, TimeRingSpeed.entries.size)
                        ) {
                            Text(option.displayName)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        }
    )
}

/**
 * 补卡逻辑处理函数
 */
suspend fun makeUpCheckIn(context: android.content.Context, habit: HabitType, dateTime: LocalDateTime) {
    try {
        withContext(Dispatchers.IO) {
            val record = RecordEntity(
                habitId = habit.id,
                checkInTime = dateTime
            )
            AppDatabase.getDatabase(context).recordDao().insertRecord(record)
        }
        withContext(Dispatchers.Main) {
            Toast.makeText(
                context,
                context.getString(R.string.makeup_check_in_success),
                Toast.LENGTH_SHORT
            ).show()
        }
    } catch (e: Exception) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "补卡失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingListItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit = {}
) {
    ListItem(
        modifier = Modifier.clickable { onClick() },
        headlineContent = {
            Text(title, style = MaterialTheme.typography.bodyLarge)
        },
        supportingContent = subtitle?.let {
            { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun SettingSwitchItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = {
            Text(title, style = MaterialTheme.typography.bodyLarge)
        },
        supportingContent = subtitle?.let {
            { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
