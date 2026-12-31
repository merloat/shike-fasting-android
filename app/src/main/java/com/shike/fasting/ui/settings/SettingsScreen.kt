package com.shike.fasting.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shike.fasting.core.brand.BrandConfig
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.core.healthconnect.HealthConnectAvailability
import com.shike.fasting.core.security.BiometricLockManager
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.entity.ReminderSettingEntity
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.data.repository.BackupImportPreview
import com.shike.fasting.data.repository.BackupParseResult
import com.shike.fasting.data.repository.RestoreMode
import com.shike.fasting.designSystem.components.ConnectedSegmentedGroup
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.components.ShikeBrandEmblem
import com.shike.fasting.designSystem.theme.BrandPalette
import com.shike.fasting.designSystem.theme.ThemeMode
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.domain.model.ReminderType
import com.shike.fasting.domain.model.RepeatPattern
import com.shike.fasting.domain.model.VolumeUnit
import com.shike.fasting.domain.model.WeightUnit
import com.shike.fasting.notification.NotificationChannels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(
    container: AppContainer,
    focusNotifications: Boolean = false,
    onBack: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenWater: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val profile by container.healthRepository.profileFlow.collectAsState(initial = UserProfileEntity())
    val prefs by container.preferencesStore.prefsFlow.collectAsState(initial = QuickPrefsSnapshot())
    val reminders by container.healthRepository.remindersFlow.collectAsState(initial = emptyList())
    val sessions by container.fastingRepository.allSessionsFlow.collectAsState(initial = emptyList())
    val weights by container.healthRepository.allWeightsFlow.collectAsState(initial = emptyList())

    val currentProfile = profile ?: UserProfileEntity()

    var showProfileDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var clearStep by remember { mutableStateOf(0) } // 0 = closed, 1 = first confirm, 2 = second confirm
    var importPreview by remember { mutableStateOf<BackupImportPreview?>(null) }
    var pendingReminderToEnable by remember { mutableStateOf<ReminderSettingEntity?>(null) }

    // Runtime notification permission — ONLY requested when user enables a reminder
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminderToEnable
        pendingReminderToEnable = null
        scope.launch {
            if (granted && pending != null) {
                container.healthRepository.saveReminderSetting(pending.copy(enabled = true))
                container.syncRemindersAndWidgets()
                snackbar.showSnackbar("已开启提醒并完成调度")
            } else if (!granted) {
                snackbar.showSnackbar("未授予通知权限，应用其余功能仍可正常使用，你可随时在系统设置中开启。")
            }
        }
    }

    // SAF JSON Backup Exporter
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val jsonText = container.backupRepository.exportJsonString()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开输出文件")
                }
            }
            snackbar.showSnackbar(if (result.isSuccess) "已导出 JSON 完整备份" else "导出失败：${result.exceptionOrNull()?.message}")
        }
    }

    // SAF CSV Exporter
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csvText = container.backupRepository.exportCsvString()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csvText.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开 CSV 文件")
                }
            }
            snackbar.showSnackbar(if (result.isSuccess) "已导出 CSV 健康记录" else "导出失败：${result.exceptionOrNull()?.message}")
        }
    }

    // SAF JSON Restore Picker (with format validation & conflict preview)
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                snackbar.showSnackbar("未能读取所选文件")
                return@launch
            }
            when (val parsed = container.backupRepository.inspectBackupJson(raw)) {
                is BackupParseResult.Valid -> importPreview = parsed.preview
                is BackupParseResult.Invalid -> snackbar.showSnackbar(parsed.reason)
            }
        }
    }

    fun toggleReminder(setting: ReminderSettingEntity, enable: Boolean) {
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationChannels.hasNotificationPermission(context)) {
            pendingReminderToEnable = setting
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        scope.launch {
            container.healthRepository.saveReminderSetting(setting.copy(enabled = enable))
            container.syncRemindersAndWidgets()
            snackbar.showSnackbar(if (enable) "已开启该项提醒" else "已关闭该项提醒")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (focusNotifications) "提醒与通知设置" else "个人中心与设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Personal Profile Card
            if (!focusNotifications) {
                item {
                    Surface(
                        onClick = { showProfileDialog = true },
                        shape = RoundedCornerShape(30.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentProfile.nickname.firstOrNull()?.toString() ?: "食",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = currentProfile.nickname.ifBlank { "点击设置个人资料" },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                val latestW = weights.firstOrNull()?.weightKg
                                val heightPart = currentProfile.heightCm?.let { "${it.toInt()}cm · " } ?: ""
                                val weightPart = if (prefs.hideWeightNumbers) "体重已隐藏"
                                else latestW?.let { UnitConverter.formatWeight(it, prefs.weightUnit) } ?: "未记录体重"
                                Text(
                                    "$heightPart$weightPart · 已完成 ${sessions.count { it.endEpochMillis != null }} 次断食",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Appearance Settings right near top when opened from Settings (below Profile)
            if (!focusNotifications) {
                item {
                    SettingsSectionCard(title = "外观与动态体验") {
                        Text("深浅外观模式", style = MaterialTheme.typography.labelMedium)
                        ConnectedSegmentedGroup(
                            items = ThemeMode.entries,
                            selectedItem = prefs.themeMode,
                            itemLabel = { it.displayName },
                            onSelect = { m -> scope.launch { container.preferencesStore.update { it.copy(themeMode = m) } } }
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            SettingSwitchRow(
                                title = "Material You 系统动态取色",
                                subtitle = "Android 12+ 跟随壁纸色系自动生成配色",
                                checked = prefs.useDynamicColor,
                                onCheckedChange = { v -> scope.launch { container.preferencesStore.update { it.copy(useDynamicColor = v) } } }
                            )
                        }

                        Text("品牌主题配色", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            BrandPalette.entries.forEach { pal ->
                                val picked = prefs.brandPalette == pal && !prefs.useDynamicColor
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            scope.launch {
                                                container.preferencesStore.update {
                                                    it.copy(brandPalette = pal, useDynamicColor = false)
                                                }
                                            }
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(pal.previewHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (picked) {
                                            Icon(Icons.Rounded.Check, contentDescription = "已选", tint = Color.White)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(pal.displayName, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Text("应用内字号缩放：${(prefs.fontScaleMultiplier * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = prefs.fontScaleMultiplier,
                            onValueChange = { v ->
                                scope.launch { container.preferencesStore.update { it.copy(fontScaleMultiplier = v) } }
                            },
                            valueRange = 0.9f..1.3f,
                            steps = 7
                        )

                        SettingSwitchRow(
                            title = "减少动态效果",
                            subtitle = "关闭弹性过渡与图表绘制动画，更省电且减少视觉干扰",
                            checked = prefs.reducedMotion,
                            onCheckedChange = { v -> scope.launch { container.preferencesStore.update { it.copy(reducedMotion = v) } } }
                        )
                    }
                }
            }

            // Notifications Section (first when opened from header bell)
            item {
                SettingsSectionCard(title = "智能提醒与通知") {
                    SettingSwitchRow(
                        title = "断食进行中常驻计时通知",
                        subtitle = "在通知栏显示已过时间并提供快捷操作（使用系统计时器，无后台轮询）",
                        checked = prefs.ongoingTimerNotificationEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationChannels.hasNotificationPermission(context)) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            scope.launch {
                                container.preferencesStore.update { it.copy(ongoingTimerNotificationEnabled = enable) }
                                container.syncRemindersAndWidgets()
                            }
                        }
                    )

                    SettingSwitchRow(
                        title = "夜间免打扰（${UnitConverter.formatMinuteOfDay(prefs.dndStartMinute, prefs.clockFormat)} — ${UnitConverter.formatMinuteOfDay(prefs.dndEndMinute, prefs.clockFormat)}）",
                        subtitle = "免打扰时段内自动静默普通健康提醒",
                        checked = prefs.dndEnabled,
                        onCheckedChange = { v ->
                            scope.launch { container.preferencesStore.update { it.copy(dndEnabled = v) } }
                        }
                    )

                    reminders.forEach { setting ->
                        val type = runCatching { ReminderType.valueOf(setting.reminderType) }.getOrNull() ?: return@forEach
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingSwitchRow(
                                title = type.title,
                                subtitle = "${type.subtitle} · ${String.format("%02d:%02d", setting.hour, setting.minute)}",
                                checked = setting.enabled,
                                onCheckedChange = { toggleReminder(setting, it) }
                            )
                            if (setting.enabled) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (type == ReminderType.FAST_UPCOMING || type == ReminderType.EATING_WINDOW_ENDING) {
                                        items(listOf(5, 15, 30, 45)) { lead ->
                                            FilterChip(
                                                selected = setting.leadTimeMinutes == lead,
                                                onClick = {
                                                    scope.launch {
                                                        container.healthRepository.saveReminderSetting(setting.copy(leadTimeMinutes = lead))
                                                        container.syncRemindersAndWidgets()
                                                    }
                                                },
                                                label = { Text("提前${lead}分") }
                                            )
                                        }
                                    }
                                    items(RepeatPattern.entries) { rp ->
                                        FilterChip(
                                            selected = setting.repeatPattern == rp.name,
                                            onClick = {
                                                scope.launch {
                                                    container.healthRepository.saveReminderSetting(setting.copy(repeatPattern = rp.name))
                                                    container.syncRemindersAndWidgets()
                                                }
                                            },
                                            label = { Text(rp.label) }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = setting.soundEnabled,
                                            onClick = {
                                                scope.launch {
                                                    container.healthRepository.saveReminderSetting(setting.copy(soundEnabled = !setting.soundEnabled))
                                                }
                                            },
                                            label = { Text(if (setting.soundEnabled) "提示音开" else "静音") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = setting.vibrationEnabled,
                                            onClick = {
                                                scope.launch {
                                                    container.healthRepository.saveReminderSetting(setting.copy(vibrationEnabled = !setting.vibrationEnabled))
                                                }
                                            },
                                            label = { Text(if (setting.vibrationEnabled) "振动开" else "无振动") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationChannels.hasNotificationPermission(context)) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val ok = container.reminderScheduler.sendTestNotification(prefs.hideSensitiveNotifications)
                                scope.launch {
                                    snackbar.showSnackbar(if (ok) "已发送一条测试通知" else "通知权限未开启")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Text(" 发送测试通知")
                    }
                }
            }

            // Fasting & Hydration quick links
            item {
                SettingsSectionCard(title = "断食与饮水设置") {
                    SettingSwitchRow(
                        title = "仅记录健康数据模式",
                        subtitle = "关闭断食计时入口，专注记录饮水、体重、作息与科普学习",
                        checked = currentProfile.trackOnlyMode,
                        onCheckedChange = { trackOnly ->
                            scope.launch {
                                container.healthRepository.saveProfile(currentProfile.copy(trackOnlyMode = trackOnly))
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenPlans, modifier = Modifier.weight(1f)) { Text("断食方案与休息日") }
                        OutlinedButton(onClick = onOpenWater, modifier = Modifier.weight(1f)) { Text("饮水目标与杯量") }
                    }
                }
            }

            // Units Settings
            item {
                SettingsSectionCard(title = "单位与时间格式") {
                    Text("体重单位（内部统一按公斤存储并精确换算）", style = MaterialTheme.typography.labelMedium)
                    ConnectedSegmentedGroup(
                        items = WeightUnit.entries,
                        selectedItem = prefs.weightUnit,
                        itemLabel = { it.label },
                        onSelect = { u -> scope.launch { container.preferencesStore.update { it.copy(weightUnit = u) } } }
                    )
                    Text("饮水容量单位", style = MaterialTheme.typography.labelMedium)
                    ConnectedSegmentedGroup(
                        items = VolumeUnit.entries,
                        selectedItem = prefs.volumeUnit,
                        itemLabel = { it.label },
                        onSelect = { u -> scope.launch { container.preferencesStore.update { it.copy(volumeUnit = u) } } }
                    )
                    Text("时间制式", style = MaterialTheme.typography.labelMedium)
                    ConnectedSegmentedGroup(
                        items = ClockFormat.entries,
                        selectedItem = prefs.clockFormat,
                        itemLabel = { it.label },
                        onSelect = { f -> scope.launch { container.preferencesStore.update { it.copy(clockFormat = f) } } }
                    )
                }
            }

            // Privacy Settings
            item {
                val biometricReady = remember { BiometricLockManager.canAuthenticate(context) }
                SettingsSectionCard(title = "隐私与安全保护") {
                    SettingSwitchRow(
                        title = "隐藏体重数字",
                        subtitle = "在首页、日历和体重页隐藏具体体重数值，减少数字焦虑",
                        checked = prefs.hideWeightNumbers,
                        onCheckedChange = { v -> scope.launch { container.preferencesStore.update { it.copy(hideWeightNumbers = v) } } }
                    )
                    SettingSwitchRow(
                        title = "锁屏隐藏敏感通知内容",
                        subtitle = "锁屏状态不展示体重与具体健康详情",
                        checked = prefs.hideSensitiveNotifications,
                        onCheckedChange = { v ->
                            scope.launch {
                                container.preferencesStore.update { it.copy(hideSensitiveNotifications = v) }
                                container.syncRemindersAndWidgets()
                            }
                        }
                    )
                    SettingSwitchRow(
                        title = "生物识别应用锁",
                        subtitle = if (biometricReady) "进入应用时使用指纹、面部或设备锁屏验证" else "当前设备未设置可用的生物识别或锁屏凭据",
                        checked = prefs.biometricLockEnabled,
                        enabled = biometricReady,
                        onCheckedChange = { v -> scope.launch { container.preferencesStore.update { it.copy(biometricLockEnabled = v) } } }
                    )
                }
            }

            // Health Connect Readiness (opt-in only, never reads/writes without consent)
            item {
                val hcStatus = remember { container.healthConnectBridge.checkAvailability() }
                SettingsSectionCard(title = "Health Connect 同步预留") {
                    Text(
                        text = when (hcStatus) {
                            HealthConnectAvailability.AVAILABLE -> "系统已支持 Health Connect。当前未请求任何授权，不会读取或写入你的系统健康数据；应用所有功能均可纯本地离线使用。"
                            HealthConnectAvailability.NOT_INSTALLED -> "设备尚未安装 Health Connect。首版完全不依赖 Health Connect，所有记录保存在本地。"
                            HealthConnectAvailability.NOT_SUPPORTED -> "当前系统版本不支持 Health Connect，应用全部功能默认本地运行。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Data Management (SAF JSON Backup/Restore + CSV Export + Double-Confirmed Clear)
            item {
                SettingsSectionCard(title = "本地数据管理（SAF 安全导出与恢复）") {
                    Text(
                        "健康数据库默认排除在系统自动云备份之外，你可以随时导出 JSON 完整备份或 CSV 表格。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ExpressivePillButton(
                            text = "导出 JSON 备份",
                            onClick = { exportJsonLauncher.launch("shike_backup_${LocalDate.now()}.json") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("导入恢复 JSON") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("shike_health_${LocalDate.now()}.csv") },
                            modifier = Modifier.weight(1f)
                        ) { Text("导出 CSV 表格") }
                        OutlinedButton(
                            onClick = { clearStep = 1 },
                            modifier = Modifier.weight(1f)
                        ) { Text("清空本地数据", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            // About Section
            item {
                SettingsSectionCard(title = "关于 ${BrandConfig.APP_NAME_ZH}") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ShikeBrandEmblem(size = 48.dp)
                        Column {
                            Text("${BrandConfig.APP_NAME_ZH} (${BrandConfig.APP_NAME_EN}) v${BrandConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall)
                            Text(BrandConfig.TAGLINE_ZH, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { showAboutDialog = true }) {
                        Text("查看隐私说明、健康免责声明、权威资料来源与开源许可")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Profile Edit Dialog
    if (showProfileDialog) {
        var nick by remember { mutableStateOf(currentProfile.nickname) }
        var heightStr by remember { mutableStateOf(currentProfile.heightCm?.toString().orEmpty()) }
        var targetStr by remember {
            mutableStateOf(
                currentProfile.targetWeightKg?.let {
                    String.format("%.1f", UnitConverter.kgToDisplay(it, prefs.weightUnit))
                }.orEmpty()
            )
        }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("编辑个人资料") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nick, onValueChange = { nick = it }, label = { Text("昵称") }, singleLine = true)
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("身高 (cm)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("可选目标体重 (${prefs.weightUnit.symbol})") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showProfileDialog = false
                    scope.launch {
                        val tKg = targetStr.toDoubleOrNull()?.let { UnitConverter.displayToKg(it, prefs.weightUnit) }
                        container.healthRepository.saveProfile(
                            currentProfile.copy(
                                nickname = nick.trim(),
                                heightCm = heightStr.toDoubleOrNull()?.coerceIn(100.0, 230.0),
                                targetWeightKg = tKg
                            )
                        )
                        snackbar.showSnackbar("个人资料已更新")
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("取消") } }
        )
    }

    // Import Conflict Preview & Confirmation Dialog
    importPreview?.let { prev ->
        AlertDialog(
            onDismissRequest = { importPreview = null },
            title = { Text("备份导入预览与冲突检查") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("已通过格式与数据合理性校验：", style = MaterialTheme.typography.labelLarge)
                    Text("• 断食记录：${prev.totalIncomingSessions} 条（其中 ${prev.duplicateSessions} 条与本机 ID 重复）")
                    Text("• 体重记录：${prev.totalIncomingWeights} 条（其中 ${prev.duplicateWeights} 条重复）")
                    Text("• 饮水记录：${prev.totalIncomingWaters} 条（其中 ${prev.duplicateWaters} 条重复）")
                    Text("• 每日打卡：${prev.totalIncomingCheckIns} 条")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("「合并去重」会保留本机其余记录并按唯一 ID 去重；「覆盖恢复」将用备份替换现有历史。", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val b = prev.bundle
                    importPreview = null
                    scope.launch {
                        container.backupRepository.applyBackup(b, RestoreMode.MERGE_DEDUPLICATE)
                        container.syncRemindersAndWidgets()
                        snackbar.showSnackbar("已完成合并去重恢复")
                    }
                }) { Text("合并去重恢复") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val b = prev.bundle
                        importPreview = null
                        scope.launch {
                            container.backupRepository.applyBackup(b, RestoreMode.REPLACE_ALL)
                            container.syncRemindersAndWidgets()
                            snackbar.showSnackbar("已使用备份覆盖恢复")
                        }
                    }) { Text("覆盖恢复") }
                    TextButton(onClick = { importPreview = null }) { Text("取消") }
                }
            }
        )
    }

    // Double confirmation for clearing all local data
    if (clearStep == 1) {
        AlertDialog(
            onDismissRequest = { clearStep = 0 },
            title = { Text("确认清空全部本地健康数据？") },
            text = { Text("此操作将清空你的断食历史、体重、饮水、打卡与个人资料。建议先导出 JSON 备份。") },
            confirmButton = {
                TextButton(onClick = { clearStep = 2 }) { Text("继续清空", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { clearStep = 0 }) { Text("取消") } }
        )
    } else if (clearStep == 2) {
        AlertDialog(
            onDismissRequest = { clearStep = 0 },
            title = { Text("二次确认：操作无法撤销") },
            text = { Text("确认永久删除本机所有健康记录并重置为初始空状态？") },
            confirmButton = {
                TextButton(onClick = {
                    clearStep = 0
                    scope.launch {
                        container.backupRepository.clearAllUserHealthData()
                        container.syncRemindersAndWidgets()
                        snackbar.showSnackbar("已清空本地健康数据")
                    }
                }) { Text("确认永久清空", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { clearStep = 0 }) { Text("取消") } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("关于与合规说明") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("隐私说明", style = MaterialTheme.typography.titleSmall)
                    Text(BrandConfig.PRIVACY_STATEMENT, style = MaterialTheme.typography.bodySmall)
                    Text("健康免责声明", style = MaterialTheme.typography.titleSmall)
                    Text(BrandConfig.HEALTH_DISCLAIMER, style = MaterialTheme.typography.bodySmall)
                    Text("主要科普参考来源", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Johns Hopkins Medicine · Mayo Clinic · NHS · NIH · PubMed (PMC5783752, PMC12829361, PMID 39348690)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("开源组件许可", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "AndroidX / Jetpack Compose / Material 3 / Room / DataStore / Glance / WorkManager / Kotlinx Serialization (Apache License 2.0)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text("知道了") } }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
