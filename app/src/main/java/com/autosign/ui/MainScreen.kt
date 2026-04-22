@file:OptIn(ExperimentalLayoutApi::class)

package com.autosign.ui

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.autosign.model.SignTask
import com.autosign.model.TapStep
import com.autosign.model.TaskRunRecord
import com.autosign.model.TaskRunStatus
import com.autosign.model.TimeRange
import com.autosign.model.WeekdayMask
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel) {
    val tasks by vm.tasks.collectAsState()
    val status by vm.status.collectAsState()
    val apps by vm.apps.collectAsState()
    val records by vm.records.collectAsState()
    var editingTask by remember { mutableStateOf<SignTask?>(null) }
    var currentTab by remember { mutableStateOf(HomeTab.Tasks) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appLabelByPackage = remember(apps) { apps.associate { it.packageName to it.label } }

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                when (currentTab) {
                    HomeTab.Tasks -> ListHeader(onAddTask = { editingTask = SignTask(name = "新任务") })
                    HomeTab.Schedule -> SimpleHeader(title = "计划")
                    HomeTab.Settings -> SimpleHeader(title = "设置")
                }
            },
            bottomBar = {
                if (editingTask == null) {
                    HomeBottomBar(currentTab = currentTab, onTabChange = { currentTab = it })
                }
            },
        ) { padding ->
            when (currentTab) {
                HomeTab.Tasks -> TaskListPane(
                    modifier = Modifier.padding(padding),
                    tasks = tasks,
                    records = records,
                    onAddTask = { editingTask = SignTask(name = "新任务") },
                    onEdit = { editingTask = it },
                    onToggle = { task, enabled -> vm.save(task.copy(enabled = enabled)) },
                    onRun = { vm.runNow(it.id) },
                    onDelete = { vm.delete(it.id) },
                )
                HomeTab.Schedule -> SchedulePane(
                    modifier = Modifier.padding(padding),
                    tasks = tasks,
                    records = records,
                    appLabelByPackage = appLabelByPackage,
                    status = status,
                )
                HomeTab.Settings -> SettingsPane(
                    modifier = Modifier.padding(padding),
                    status = status,
                    onOpenAccessibility = { openAccessibility(context) },
                    onOpenOverlay = { openOverlayPerm(context) },
                )
            }
        }
    }

    editingTask?.let { editing ->
        val liveTask = tasks.find { it.id == editing.id } ?: editing
        TaskEditDialog(
            task = liveTask,
            apps = apps,
            isRecording = vm.isRecording,
            onSave = { vm.save(it); editingTask = null },
            onDelete = { vm.delete(liveTask.id); editingTask = null },
            onDismiss = { editingTask = null },
            onStartRecord = { vm.startRecording(it) },
            onStopRecord = { vm.stopRecording() },
            onTestRun = { vm.runNow(liveTask.id) },
        )
    }
}

enum class HomeTab { Tasks, Schedule, Settings }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListHeader(onAddTask: () -> Unit) {
    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "任务列表",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(onClick = onAddTask) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("添加任务", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        navigationIcon = {},
        actions = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleHeader(title: String) {
    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        title = {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        navigationIcon = {},
        actions = {},
    )
}

@Composable
private fun HomeBottomBar(currentTab: HomeTab, onTabChange: (HomeTab) -> Unit) {
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeBottomItem("任务", Icons.Default.TaskAlt, currentTab == HomeTab.Tasks) { onTabChange(HomeTab.Tasks) }
            HomeBottomItem("计划", Icons.Default.Schedule, currentTab == HomeTab.Schedule) { onTabChange(HomeTab.Schedule) }
            HomeBottomItem("设置", Icons.Default.Settings, currentTab == HomeTab.Settings) { onTabChange(HomeTab.Settings) }
        }
    }
}

@Composable
private fun HomeBottomItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun TaskListPane(
    modifier: Modifier = Modifier,
    tasks: List<SignTask>,
    records: List<TaskRunRecord>,
    onAddTask: () -> Unit,
    onEdit: (SignTask) -> Unit,
    onToggle: (SignTask, Boolean) -> Unit,
    onRun: (SignTask) -> Unit,
    onDelete: (SignTask) -> Unit,
) {
    val latestRecordByTask = remember(records) {
        records.groupBy { it.taskId }.mapValues { (_, items) -> items.maxByOrNull { it.runAt } }
    }
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tasks.isEmpty()) {
            Spacer(modifier = Modifier.heightIn(min = 8.dp))
            EmptyTaskCard(onCreate = onAddTask)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskSummaryCard(
                        task = task,
                        latestRecord = latestRecordByTask[task.id],
                        onEdit = { onEdit(task) },
                        onToggle = { onToggle(task, it) },
                        onRun = { onRun(task) },
                        onDelete = { onDelete(task) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SchedulePane(
    modifier: Modifier = Modifier,
    tasks: List<SignTask>,
    records: List<TaskRunRecord>,
    appLabelByPackage: Map<String, String>,
    status: String,
) {
    val today = remember { Calendar.getInstance() }
    val todayRecords = records.filter { isSameDay(it.runAt, today) }.sortedByDescending { it.runAt }
    val yesterdayRecords = records.filter { isYesterday(it.runAt, today) }.sortedByDescending { it.runAt }
    val todayRecordByTask = todayRecords.associateBy { it.taskId }
    val pendingTasks = tasks.filter { it.enabled && it.id !in todayRecordByTask.keys }
    val successCount = todayRecords.count { it.status == TaskRunStatus.Success }
    val executedCount = todayRecords.count { it.status != TaskRunStatus.Pending }
    val totalToday = todayRecords.size + pendingTasks.size
    val successRate = if (executedCount > 0) ((successCount * 100f) / executedCount).toInt() else 0

    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScheduleStatCard("今日任务", totalToday.toString(), modifier = Modifier.weight(1f))
            ScheduleStatCard("已完成", successCount.toString(), modifier = Modifier.weight(1f), accent = ScheduleAccent.Success)
            ScheduleStatCard("成功率", if (executedCount > 0) "$successRate%" else "--", modifier = Modifier.weight(1f), accent = ScheduleAccent.Purple)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 24.dp),
        ) {
            item {
                ScheduleSection(
                    title = "今天",
                    items = buildList {
                        addAll(todayRecords.map { record ->
                            ScheduleUiItem.RecordItem(record, appLabelByPackage[record.packageName].orEmpty())
                        })
                        addAll(pendingTasks.map { task ->
                            ScheduleUiItem.PendingTask(task, appLabelByPackage[task.packageName].orEmpty())
                        })
                    },
                    fallbackTitle = if (status.isBlank()) "暂无今日任务" else status,
                    fallbackSubtitle = "启用任务后会显示在这里",
                )
            }
            item {
                ScheduleSection(
                    title = "昨天",
                    items = yesterdayRecords.map { record ->
                        ScheduleUiItem.RecordItem(record, appLabelByPackage[record.packageName].orEmpty())
                    },
                    fallbackTitle = "暂无历史计划",
                    fallbackSubtitle = "执行过任务后会显示在这里",
                )
            }
        }
    }
}

enum class ScheduleAccent { Default, Success, Purple }
enum class ScheduleState { Success, Failed, Pending }

private sealed interface ScheduleUiItem {
    data class RecordItem(val record: TaskRunRecord, val appLabel: String) : ScheduleUiItem
    data class PendingTask(val task: SignTask, val appLabel: String) : ScheduleUiItem
}

@Composable
private fun ScheduleStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: ScheduleAccent = ScheduleAccent.Default,
) {
    val container = when (accent) {
        ScheduleAccent.Default -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ScheduleAccent.Success -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ScheduleAccent.Purple -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    }
    val content = when (accent) {
        ScheduleAccent.Default -> MaterialTheme.colorScheme.primary
        ScheduleAccent.Success -> MaterialTheme.colorScheme.secondary
        ScheduleAccent.Purple -> MaterialTheme.colorScheme.tertiary
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = container,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = content)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = content)
        }
    }
}

@Composable
private fun ScheduleSection(
    title: String,
    items: List<ScheduleUiItem>,
    fallbackTitle: String,
    fallbackSubtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title,
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Surface(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
        ) {
            if (items.isEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(fallbackTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(fallbackSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column {
                    items.forEachIndexed { index, item ->
                        ScheduleItemCard(item = item)
                        if (index != items.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleItemCard(item: ScheduleUiItem) {
    val title = when (item) {
        is ScheduleUiItem.RecordItem -> item.record.taskName.ifBlank { "未命名任务" }
        is ScheduleUiItem.PendingTask -> item.task.name.ifBlank { "未命名任务" }
    }
    val appName = when (item) {
        is ScheduleUiItem.RecordItem -> item.appLabel.ifBlank { item.record.packageName.ifBlank { "未选择应用" } }
        is ScheduleUiItem.PendingTask -> item.appLabel.ifBlank { item.task.packageName.ifBlank { "未选择应用" } }
    }
    val timeLabel = when (item) {
        is ScheduleUiItem.RecordItem -> formatRunTime(item.record.runAt)
        is ScheduleUiItem.PendingTask -> item.task.timeRange.format().substringBefore(" - ")
    }
    val state = when (item) {
        is ScheduleUiItem.RecordItem -> item.record.status.toScheduleState()
        is ScheduleUiItem.PendingTask -> ScheduleState.Pending
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    appName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("·", color = MaterialTheme.colorScheme.outline)
                Text(timeLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        ScheduleStateBadge(state)
    }
}

@Composable
private fun ScheduleStateBadge(state: ScheduleState) {
    val background = when (state) {
        ScheduleState.Success -> MaterialTheme.colorScheme.secondary
        ScheduleState.Failed -> MaterialTheme.colorScheme.error
        ScheduleState.Pending -> MaterialTheme.colorScheme.tertiary
    }
    val text = when (state) {
        ScheduleState.Success -> "✓"
        ScheduleState.Failed -> "✕"
        ScheduleState.Pending -> "◷"
    }
    Surface(
        shape = CircleShape,
        color = background,
        modifier = Modifier.size(26.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

private fun TaskRunStatus.toScheduleState(): ScheduleState = when (this) {
    TaskRunStatus.Success -> ScheduleState.Success
    TaskRunStatus.Failed -> ScheduleState.Failed
    TaskRunStatus.Pending -> ScheduleState.Pending
}

private fun describeRecordStatus(record: TaskRunRecord): String = when (record.status) {
    TaskRunStatus.Success -> "上次成功"
    TaskRunStatus.Failed -> "上次失败"
    TaskRunStatus.Pending -> "待执行"
}

private fun canDrawOverlays(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

private fun areNotificationsEnabled(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true
    } else {
        true
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
    } else {
        true
    }
}

private fun openBatterySettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    } else {
        Intent(Settings.ACTION_SETTINGS)
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun formatRunTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

private fun isSameDay(timestamp: Long, compare: Calendar): Boolean {
    val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
    return calendar.get(Calendar.YEAR) == compare.get(Calendar.YEAR) &&
        calendar.get(Calendar.DAY_OF_YEAR) == compare.get(Calendar.DAY_OF_YEAR)
}

private fun isYesterday(timestamp: Long, today: Calendar): Boolean {
    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    return isSameDay(timestamp, yesterday)
}

@Composable
private fun SettingsPane(
    modifier: Modifier = Modifier,
    status: String,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
) {
    val context = LocalContext.current
    val accessibilityEnabled = remember(status) { status.contains("无障碍") && !status.contains("未连接") }
    val overlayEnabled = remember { canDrawOverlays(context) }
    val notificationsEnabled = remember { areNotificationsEnabled(context) }
    val batteryIgnored = remember { isIgnoringBatteryOptimizations(context) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    ) {
        item { StatusCard(status = status, onOpenAccessibility = onOpenAccessibility, onOpenOverlay = onOpenOverlay) }
        item {
            SectionCard(title = "权限与运行", subtitle = "把关键权限状态集中展示，便于逐项检查。") {
                SettingsActionRow("无障碍服务", if (accessibilityEnabled) "已开启" else "未开启") {
                    onOpenAccessibility()
                }
                SettingsActionRow("悬浮窗权限", if (overlayEnabled) "已开启" else "未开启") {
                    onOpenOverlay()
                }
                SettingsActionRow("通知权限", if (notificationsEnabled) "已开启" else "去系统设置") {
                    openAppSettings(context)
                }
                SettingsActionRow("忽略电池优化", if (batteryIgnored) "已忽略" else "建议开启") {
                    openBatterySettings(context)
                }
                SettingsActionRow("开机自启", "按机型手动设置") {
                    openAppSettings(context)
                }
            }
        }
        item {
            SectionCard(title = "关于", subtitle = "应用信息") {
                SettingsActionRow("版本信息", "v1.0.0") {}
                SettingsActionRow("使用帮助", "录制前先开启无障碍和悬浮窗") {}
                SettingsActionRow("隐私政策", "仅保存在本地") {}
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("重要提示", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "如果签到执行不稳定，优先检查：无障碍服务、悬浮窗权限、系统电池优化和开机自启白名单。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(title: String, value: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatPill(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    hint: String,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.28f),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun RecentRecordCard(status: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("最近执行记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("更多", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RecordRow(title = status.ifBlank { "暂无执行记录" }, time = "刚刚")
            RecordRow(title = "安装后可在这里查看最近结果", time = "记录入口预留")
        }
    }
}

@Composable
private fun RecordRow(title: String, time: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SummaryTag("成功")
        }
    }
}

@Composable
private fun StatusCard(
    status: String,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
) {
    SectionCard(title = "当前状态", subtitle = "先确认权限，录制和执行会更稳定。") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("最近状态", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.TaskAlt,
                title = "无障碍设置",
                subtitle = "启用后才能模拟点击",
                onClick = onOpenAccessibility,
            )
            ActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.AppShortcut,
                title = "悬浮窗权限",
                subtitle = "录制坐标需要此权限",
                onClick = onOpenOverlay,
            )
        }
    }
}

@Composable
private fun ActionTile(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecordingBanner(onStop: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.RadioButtonChecked, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "正在录制坐标",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "请切换到目标 App，并依次点击要录制的位置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.86f),
                )
            }
            TextButton(onClick = onStop) { Text("停止录制", color = MaterialTheme.colorScheme.onErrorContainer) }
        }
    }
}

@Composable
private fun EmptyTaskCard(onCreate: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Text("暂无任务", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "点击右上角添加第一个任务",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onCreate, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("创建任务")
            }
        }
    }
}

@Composable
private fun TaskSummaryCard(
    task: SignTask,
    latestRecord: TaskRunRecord?,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRun: () -> Unit,
    onDelete: () -> Unit,
) {
    val recentStatus = latestRecord?.let { describeRecordStatus(it) } ?: "尚未执行"
    val scheduleText = buildString {
        append(task.timeRange.format())
        append(if (task.randomTime) " 范围内随机执行" else " 按开始时间执行")
    }
    var menuExpanded by remember(task.id) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        task.name.ifBlank { "未命名任务" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        scheduleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier.clickable { onToggle(!task.enabled) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (task.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                    ) {
                        Text(
                            if (task.enabled) "启用" else "已暂停",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (task.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "更多操作", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("编辑任务") },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("立即执行") },
                                onClick = {
                                    menuExpanded = false
                                    onRun()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (task.enabled) "暂停任务" else "启用任务") },
                                onClick = {
                                    menuExpanded = false
                                    onToggle(!task.enabled)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("删除任务") },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryTag(task.weekdays.label())
                SummaryTag("${task.steps.size} 步操作")
                SummaryTag(recentStatus)
            }
        }
    }
}

@Composable
private fun SummaryTag(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditDialog(
    task: SignTask,
    apps: List<AppInfo>,
    isRecording: Boolean,
    onSave: (SignTask) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onStartRecord: (SignTask) -> Unit,
    onStopRecord: () -> Unit,
    onTestRun: () -> Unit,
) {
    var name by remember(task.id) { mutableStateOf(task.name) }
    var pkg by remember(task.id) { mutableStateOf(task.packageName) }
    var sh by remember(task.id) { mutableStateOf(task.timeRange.startHour.toString()) }
    var sm by remember(task.id) { mutableStateOf(task.timeRange.startMinute.toString().padStart(2, '0')) }
    var eh by remember(task.id) { mutableStateOf(task.timeRange.endHour.toString()) }
    var em by remember(task.id) { mutableStateOf(task.timeRange.endMinute.toString().padStart(2, '0')) }
    var random by remember(task.id) { mutableStateOf(task.randomTime) }
    var weekMask by remember(task.id) { mutableStateOf(task.weekdays) }
    var delay by remember(task.id) { mutableStateOf((task.launchDelay / 1000).toString()) }
    var steps by remember(task.id) { mutableStateOf(task.steps.filterIsInstance<TapStep>().ifEmpty { listOf(TapStep(label = "点击1")) }) }
    LaunchedEffect(task.steps) {
        val incoming = task.steps.filterIsInstance<TapStep>()
        if (incoming.size > steps.size) {
            steps = incoming
        }
    }
    var showAppPicker by remember { mutableStateOf(false) }
    val selectedApp = remember(apps, pkg) { apps.firstOrNull { it.packageName == pkg } }

    fun buildDraftTask(): SignTask = task.copy(
        name = name.trim(),
        packageName = pkg.trim(),
        timeRange = TimeRange(
            sh.toIntOrNull() ?: 9,
            sm.toIntOrNull() ?: 0,
            eh.toIntOrNull() ?: 9,
            em.toIntOrNull() ?: 30,
        ),
        randomTime = random,
        weekdays = weekMask,
        launchDelay = (delay.toLongOrNull() ?: 3) * 1000,
        steps = steps.filter { it.x > 0 || it.y > 0 },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                Text(if (task.name.isBlank()) "新建任务" else "编辑任务", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = {
                        onSave(buildDraftTask())
                    }
                ) { Text("完成", fontWeight = FontWeight.SemiBold) }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isRecording) {
                    RecordingBanner(onStop = onStopRecord)
                }

                SectionCard(title = "基本信息", subtitle = "先确定任务名和目标 App。") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("任务名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                    )

                    AppInfoCard(
                        packageName = pkg,
                        appLabel = selectedApp?.label.orEmpty(),
                        onChooseApp = { showAppPicker = true },
                    )
                }

                SectionCard(title = "执行时间", subtitle = "这里仍然是时间范围配置，不是固定单点时间。") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        NumField(sh, { sh = it }, "开始时", Modifier.weight(1f))
                        NumField(sm, { sm = it }, "开始分", Modifier.weight(1f))
                        NumField(eh, { eh = it }, "结束时", Modifier.weight(1f))
                        NumField(em, { em = it }, "结束分", Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("随机执行", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Text("开启后会在开始和结束时间之间随机执行", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = random, onCheckedChange = { random = it })
                            }
                        }
                        NumField(delay, { delay = it }, "启动等待(秒)", Modifier.weight(1f))
                    }

                    Text(
                        text = if (random) "将在该时间范围内随机执行" else "将按开始时间执行",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { i, d ->
                            FilterChip(
                                selected = weekMask.isSelected(i),
                                onClick = { weekMask = weekMask.toggle(i) },
                                label = { Text(d) },
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                    }
                }

                SectionCard(title = "操作序列", subtitle = "沿用原有录制逻辑，把步骤映射到新的页面样式。") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        steps.forEachIndexed { i, step ->
                            StepEditorCard(
                                index = i,
                                step = step,
                                onLabelChange = { l ->
                                    steps = steps.toMutableList().also { it[i] = it[i].copy(label = l) }
                                },
                                onXChange = { x ->
                                    steps = steps.toMutableList().also { it[i] = it[i].copy(x = x.toIntOrNull() ?: 0) }
                                },
                                onYChange = { y ->
                                    steps = steps.toMutableList().also { it[i] = it[i].copy(y = y.toIntOrNull() ?: 0) }
                                },
                                onDelayChange = { d ->
                                    steps = steps.toMutableList().also { it[i] = it[i].copy(delayAfter = (d.toLongOrNull() ?: 2) * 1000) }
                                },
                                onDelete = {
                                    steps = steps.toMutableList().also { it.removeAt(i) }
                                },
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("如何录制", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "点击开始录制后，切换到目标 App，依次点击要签到的位置。录制完成后回到这里可继续微调坐标。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { steps = steps + TapStep(label = "点击${steps.size + 1}") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text("添加步骤")
                        }
                        if (isRecording) {
                            Button(
                                onClick = onStopRecord,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Default.RadioButtonChecked, contentDescription = null)
                                Text("停止录制")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onStartRecord(buildDraftTask()) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Default.Gesture, contentDescription = null)
                                Text("开始录制")
                            }
                        }
                    }

                    Button(
                        onClick = onTestRun,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Text("测试当前配置")
                    }

                    if (steps.any { it.x <= 0 || it.y <= 0 }) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    "还有步骤未填写完整坐标，可以手动输入或继续录制。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("删除任务")
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(apps, onDismiss = { showAppPicker = false }) { app ->
            pkg = app.packageName
            showAppPicker = false
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
            content()
        }
    }
}

@Composable
private fun AppInfoCard(
    packageName: String,
    appLabel: String,
    onChooseApp: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Android, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    appLabel.ifBlank { "尚未选择目标 App" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    packageName.ifBlank { "点击右侧按钮，从已安装应用中选择" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(onClick = onChooseApp, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.AppShortcut, contentDescription = null)
                Text(if (packageName.isBlank()) "选择" else "更换")
            }
        }
    }
}

@Composable
private fun StepEditorCard(
    index: Int,
    step: TapStep,
    onLabelChange: (String) -> Unit,
    onXChange: (String) -> Unit,
    onYChange: (String) -> Unit,
    onDelayChange: (String) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SummaryTag("步骤 ${index + 1}")
                    SummaryTag(if (step.x > 0 && step.y > 0) "已录制" else "待补坐标")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "删除步骤")
                }
            }

            OutlinedTextField(
                value = step.label,
                onValueChange = onLabelChange,
                label = { Text("标签") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NumField(step.x.toString().takeIf { step.x > 0 } ?: "", onXChange, "X", Modifier.weight(1f))
                NumField(step.y.toString().takeIf { step.y > 0 } ?: "", onYChange, "Y", Modifier.weight(1f))
                NumField((step.delayAfter / 1000).toString(), onDelayChange, "等待秒", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AppPickerDialog(apps: List<AppInfo>, onDismiss: () -> Unit, onSelect: (AppInfo) -> Unit) {
    var q by remember { mutableStateOf("") }
    val filtered = remember(apps, q) {
        val s = q.trim().lowercase()
        if (s.isEmpty()) apps.take(80)
        else apps.filter { it.label.lowercase().contains(s) || it.packageName.contains(s) }.take(80)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("选择应用")
                Text("可按应用名或包名搜索", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    label = { Text("搜索") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(app) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Android, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(app.label, fontWeight = FontWeight.SemiBold)
                                    Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun NumField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { c -> c.isDigit() }) },
        label = { Text(label) },
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

private fun openAccessibility(context: Context) {
    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun openOverlayPerm(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
