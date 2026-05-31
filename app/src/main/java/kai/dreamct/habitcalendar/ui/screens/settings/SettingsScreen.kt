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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kai.dreamct.habitcalendar.models.COMMON_COLORS
import kai.dreamct.habitcalendar.models.COMMON_ICONS
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kai.dreamct.habitcalendar.R

@Preview(showBackground = true)
@Composable
fun SettingsScreen() {
    val scrollState = rememberScrollState()
    var showManageHabits by remember { mutableStateOf(false) }
    var showMakeUpCheckIn by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // 0. 打卡管理 (新)
        SettingsSectionTitle("打卡管理")
        ElevatedCard(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingListItem(
                    title = "管理打卡项目",
                    subtitle = "增加、删除或修改图标颜色",
                    icon = Icons.Default.EditCalendar,
                    onClick = { showManageHabits = true }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                SettingListItem(
                    title = "补录打卡",
                    subtitle = "补录遗漏的打卡记录",
                    icon = Icons.Default.AddTask,
                    onClick = { showMakeUpCheckIn = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 1. 个性化设置
        SettingsSectionTitle("个性化")
        ElevatedCard(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingListItem(
                    title = "主题颜色",
                    subtitle = "默认",
                    icon = Icons.Default.Palette
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                SettingListItem(
                    title = "字体设置",
                    subtitle = "标准",
                    icon = Icons.Default.TextFields
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 2. 提醒与通知
        SettingsSectionTitle("通知")
        ElevatedCard(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                var reminderEnabled by remember { mutableStateOf(true) }
                SettingSwitchItem(
                    title = "每日提醒",
                    subtitle = "20:00",
                    icon = Icons.Default.Notifications,
                    checked = reminderEnabled,
                    onCheckedChange = { reminderEnabled = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 3. 数据与安全
        SettingsSectionTitle("数据")
        ElevatedCard(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingListItem(
                    title = "数据备份",
                    subtitle = "未开启",
                    icon = Icons.Default.CloudUpload
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                SettingListItem(
                    title = "清除缓存",
                    icon = Icons.Default.DeleteSweep
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 4. 关于
        SettingsSectionTitle("关于")
        ElevatedCard(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingListItem(
                    title = "版本信息",
                    subtitle = "v1.0.0",
                    icon = Icons.Default.Info
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                SettingListItem(
                    title = "反馈问题",
                    icon = Icons.Default.Feedback
                )
            }
        }

        Spacer(modifier = Modifier.height(112.dp)) // 增加高度避让
    }

    if (showManageHabits) {
        ManageHabitsDialog(onDismiss = { showManageHabits = false })
    }

    if (showMakeUpCheckIn) {
        MakeUpCheckInDialog(onDismiss = { showMakeUpCheckIn = false })
    }
}

@Preview(showBackground = true)
@Composable
fun ManageHabitsDialogPreview() {
    MaterialTheme {
        ManageHabitsDialog(onDismiss = {})
    }
}

@Composable
fun ManageHabitsDialog(onDismiss: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("管理项目", "新增项目")

    // 新增项目的状态
    var newName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(COMMON_COLORS.first()) }
    var selectedIcon by remember { mutableStateOf(COMMON_ICONS.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("打卡项目管理")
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
                            onClick = { selectedTab = index },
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
                        // 管理现有项目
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
                                        leadingContent = {
                                            Icon(habit.icon, contentDescription = null, tint = habit.color)
                                        },
                                        trailingContent = {
                                            IconButton(onClick = { MOCK_HABITS.remove(habit) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "删除",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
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
                    1 -> {
                        // 新增打卡项目
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text("项目名称") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(Modifier.height(16.dp))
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
                                            .clickable { selectedColor = color }
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text("选择图标", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(8.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(40.dp),
                                modifier = Modifier.height(100.dp)
                            ) {
                                items(COMMON_ICONS) { icon ->
                                    IconButton(
                                        onClick = { selectedIcon = icon },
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
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedTab == 1) {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            MOCK_HABITS.add(
                                HabitType(
                                    id = (MOCK_HABITS.size + 1).toString(),
                                    name = newName,
                                    color = selectedColor,
                                    icon = selectedIcon
                                )
                            )
                            newName = "" // 重置
                            selectedTab = 0 // 返回管理页
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("添加")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("关闭") }
            }
        },
        dismissButton = {
            if (selectedTab == 1) {
                TextButton(onClick = { selectedTab = 0 }) { Text("取消") }
            }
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
                    onClick = { showDatePicker = true },//弹出DatePicker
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
                        showTimePicker = true // 选择完日期后弹出时间选择
                    }
                }) { Text("下一步") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
    //时间选择器Time Picker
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

/**
 * 补卡逻辑处理函数
 * // TODO: 这个方法以后可能会被改到其他地方被调用，目前暂时加在设置界面里面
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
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

