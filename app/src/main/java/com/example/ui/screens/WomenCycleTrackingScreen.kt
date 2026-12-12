package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.womenhealth.CyclePredictionInfo
import com.example.data.womenhealth.PeriodCycleRecord
import com.example.data.womenhealth.WomenCycleCalendarMath
import com.example.data.womenhealth.WomenDailyLogRecord
import com.example.data.womenhealth.WomenHealthSnapshot
import com.example.notifications.WomenCycleReminderScheduler
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class SymptomTagSpec(
    val id: String,
    val labelAr: String,
    val labelEn: String
)

private val SYMPTOM_AND_MOOD_TAGS = listOf(
    SymptomTagSpec("cramps", "تقلصات", "Cramps"),
    SymptomTagSpec("headache", "صداع", "Headache"),
    SymptomTagSpec("fatigue", "تعب", "Fatigue"),
    SymptomTagSpec("mood_swings", "تقلب مزاج", "Mood swings"),
    SymptomTagSpec("bloating", "انتفاخ", "Bloating"),
    SymptomTagSpec("back_pain", "ألم الظهر", "Back pain"),
    SymptomTagSpec("nausea", "غثيان", "Nausea"),
    SymptomTagSpec("calm", "هدوء", "Calm"),
    SymptomTagSpec("energetic", "نشاط", "Energetic"),
    SymptomTagSpec("anxious", "قلق", "Anxious")
)

private const val CALENDAR_PAGER_TOTAL_MONTHS = 240
private const val CALENDAR_PAGER_CENTER = 120

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WomenCycleTrackingScreen(
    snapshot: WomenHealthSnapshot,
    prediction: CyclePredictionInfo?,
    isLoading: Boolean,
    isSaving: Boolean,
    loadError: String?,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onSaveInitialSetup: (lastStart: String, avgCycleLen: Int, periodLen: Int, reminderEnabled: Boolean) -> Unit,
    onUpdateSettings: (avgCycleLen: Int, periodLen: Int, reminderEnabled: Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSaveCycle: (existingId: String?, startDate: String, endDate: String, note: String) -> Unit,
    onDeleteCycle: (cycleId: String) -> Unit,
    onSaveDailyLog: (date: String, symptoms: List<String>, note: String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val todayIso = remember { WomenCycleCalendarMath.todayIsoDate() }
    var selectedDateIso by remember { mutableStateOf(todayIso) }

    var showCycleDialog by remember { mutableStateOf(false) }
    var editingCycle by remember { mutableStateOf<PeriodCycleRecord?>(null) }
    var deletingCycle by remember { mutableStateOf<PeriodCycleRecord?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Runtime notification permission launcher for Android 13+ when enabling the 2-day reminder
    var pendingEnableReminder by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingEnableReminder) {
            pendingEnableReminder = false
            onToggleReminder(granted)
        }
    }

    val handleReminderSwitch: (Boolean) -> Unit = { wantEnabled ->
        if (!wantEnabled) {
            onToggleReminder(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WomenCycleReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingEnableReminder = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onToggleReminder(true)
        }
    }

    if (showCycleDialog || editingCycle != null) {
        PeriodCycleDialog(
            initial = editingCycle,
            defaultPeriodLength = snapshot.config?.periodLength ?: 5,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showCycleDialog = false
                editingCycle = null
            },
            onSave = { startDate, endDate, note ->
                onSaveCycle(editingCycle?.id, startDate, endDate, note)
                showCycleDialog = false
                editingCycle = null
            }
        )
    }

    if (deletingCycle != null) {
        val target = deletingCycle!!
        AlertDialog(
            onDismissRequest = { deletingCycle = null },
            title = { Text(if (isArabic) "حذف الدورة" else "Delete Cycle", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريدين حذف تسجيل الدورة بتاريخ ${WomenCycleCalendarMath.formatDisplayDate(target.startDate)}؟"
                    else "Delete the logged period starting ${WomenCycleCalendarMath.formatDisplayDate(target.startDate)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCycle(target.id)
                        deletingCycle = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCycle = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (showSettingsDialog) {
        CycleSettingsDialog(
            currentAverageCycle = snapshot.config?.averageCycleLength ?: 28,
            currentPeriodLength = snapshot.config?.periodLength ?: 5,
            currentReminderEnabled = snapshot.config?.reminderEnabled ?: false,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = { showSettingsDialog = false },
            onSave = { avgLen, periodLen, remOn ->
                onUpdateSettings(avgLen, periodLen, remOn)
                showSettingsDialog = false
            }
        )
    }

    val config = snapshot.config
    val needsSetup = !isLoading && (config == null || !config.setupCompleted)

    val loggedDates = remember(snapshot.cycles, config?.periodLength) {
        WomenCycleCalendarMath.loggedPeriodDates(snapshot.cycles, config?.periodLength ?: 5)
    }
    val predictedDates = remember(prediction) {
        WomenCycleCalendarMath.predictedPeriodDates(prediction)
    }
    val cycleLengthsById = remember(snapshot.cycles) {
        WomenCycleCalendarMath.computeCycleLengthsById(snapshot.cycles)
    }

    // Selected day's daily log editor state
    val savedLogForSelectedDay = snapshot.dailyLogsByDate[selectedDateIso]
    var selectedSymptoms by remember(selectedDateIso, savedLogForSelectedDay) {
        mutableStateOf(savedLogForSelectedDay?.symptoms.orEmpty().toSet())
    }
    var dailyNoteText by remember(selectedDateIso, savedLogForSelectedDay) {
        mutableStateOf(savedLogForSelectedDay?.note.orEmpty())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("women_cycle_tracking_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header bar
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = WomenHealthColors.SoftRoseTop,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBackToHub()
                        },
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("women_cycle_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }

                    Icon3DBadge(
                        icon = Icons.Filled.CalendarMonth,
                        topColor = WomenHealthColors.SoftRoseTop,
                        bottomColor = WomenHealthColors.SoftRoseBottom,
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 13.dp
                    )

                    Text(
                        text = if (isArabic) "الدورة الشهرية" else "Cycle Tracking",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!needsSetup && !isLoading) {
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier
                                .defaultMinSize(48.dp, 48.dp)
                                .testTag("women_cycle_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = if (isArabic) "إعدادات الدورة" else "Cycle settings",
                                tint = if (isDark) WomenHealthColors.SoftRoseTop else DawakPrimaryBlue
                            )
                        }
                    }
                }
            }
        }

        if (!loadError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.22f else 0.12f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = loadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakHeadingColor(isDark),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = WomenHealthColors.SoftRoseTop)
                }
            }
        } else if (needsSetup) {
            // First-time setup card
            item {
                FirstTimeCycleSetupCard(
                    isArabic = isArabic,
                    isDark = isDark,
                    isSaving = isSaving,
                    onSaveSetup = onSaveInitialSetup
                )
            }
        } else {
            // 1. Prediction Countdown Card + Quick Log Action
            item {
                PredictionCountdownCard(
                    prediction = prediction,
                    isArabic = isArabic,
                    isDark = isDark,
                    onLogPeriodClick = { showCycleDialog = true }
                )
            }

            // 2. Optional 2-day Pre-Period Reminder Toggle
            item {
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = DawakBrightBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (isDark) WomenHealthColors.SoftRoseTop else DawakPrimaryBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تذكير قبل الدورة بيومين" else "Reminder 2 days before period",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = if (isArabic) {
                                    "إشعار اختياري قبل الموعد المتوقع بيومين"
                                } else {
                                    "Optional notification 2 days ahead of predicted start"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                        Switch(
                            checked = config?.reminderEnabled == true,
                            onCheckedChange = handleReminderSwitch,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DawakWhite,
                                checkedTrackColor = WomenHealthColors.SoftRoseBottom
                            ),
                            modifier = Modifier.testTag("women_cycle_reminder_switch")
                        )
                    }
                }
            }

            // 3. Swipeable Month Calendar
            item {
                SwipeableCycleCalendarCard(
                    todayIso = todayIso,
                    selectedDateIso = selectedDateIso,
                    loggedDates = loggedDates,
                    predictedDates = predictedDates,
                    loggedSymptomDates = snapshot.dailyLogsByDate.keys,
                    isArabic = isArabic,
                    isDark = isDark,
                    onSelectDate = { selectedDateIso = it }
                )
            }

            // 4. Daily Log (Symptoms, Mood Tags & Note) for selected day
            item {
                DailyLogEditorCard(
                    dateIso = selectedDateIso,
                    isToday = selectedDateIso == todayIso,
                    selectedSymptoms = selectedSymptoms,
                    noteText = dailyNoteText,
                    isSaving = isSaving,
                    isArabic = isArabic,
                    isDark = isDark,
                    onToggleSymptom = { id ->
                        selectedSymptoms = if (id in selectedSymptoms) {
                            selectedSymptoms - id
                        } else {
                            selectedSymptoms + id
                        }
                    },
                    onNoteChange = { dailyNoteText = it.take(500) },
                    onSave = {
                        onSaveDailyLog(selectedDateIso, selectedSymptoms.toList(), dailyNoteText)
                    }
                )
            }

            // 5. History of Past Cycles
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "سجل الدورات السابقة" else "Cycle History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    TextButton(
                        onClick = { showCycleDialog = true },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("women_history_add_cycle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isArabic) "تسجيل دورة" else "Log period",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (snapshot.cycles.isEmpty()) {
                item {
                    DailyTrackingEmptyState(
                        icon = Icons.Filled.CalendarMonth,
                        title = if (isArabic) "لا توجد دورات مسجلة بعد" else "No cycles logged yet",
                        subtitle = if (isArabic) {
                            "اضغطي «تسجيل دورة» لإضافة بداية ونهاية الدورة"
                        } else {
                            "Tap 'Log period' to record a period start and end date"
                        },
                        isDark = isDark
                    )
                }
            } else {
                items(snapshot.cycles, key = { it.id }) { cycle ->
                    val cycleLengthDays = cycleLengthsById[cycle.id]
                    val bleedingDays = if (WomenCycleCalendarMath.isValidIsoDate(cycle.endDate)) {
                        WomenCycleCalendarMath.daysBetween(cycle.startDate, cycle.endDate)?.plus(1)
                    } else null

                    RoyalGlassCard(
                        cornerRadius = 18.dp,
                        accentColor = WomenHealthColors.SoftRoseTop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("women_cycle_item_${cycle.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val dateRangeText = if (cycle.endDate.isNotBlank()) {
                                        "${WomenCycleCalendarMath.formatDisplayDate(cycle.startDate)}  —  ${WomenCycleCalendarMath.formatDisplayDate(cycle.endDate)}"
                                    } else {
                                        "${WomenCycleCalendarMath.formatDisplayDate(cycle.startDate)}  (${if (isArabic) "جارية" else "Ongoing"})"
                                    }
                                    Text(
                                        text = dateRangeText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (bleedingDays != null && bleedingDays > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = WomenHealthColors.SoftRoseTop.copy(alpha = if (isDark) 0.22f else 0.14f)
                                            ) {
                                                Text(
                                                    text = if (isArabic) "المدة: $bleedingDays يوم" else "Period: $bleedingDays d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDark) DawakWhite else WomenHealthColors.SoftRoseBottom,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (cycleLengthDays != null) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = DawakBrightBlue.copy(alpha = if (isDark) 0.22f else 0.14f)
                                            ) {
                                                Text(
                                                    text = if (isArabic) "طول الدورة: $cycleLengthDays يوم" else "Cycle: $cycleLengthDays d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDark) AccentCyan else DawakPrimaryBlue,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { editingCycle = cycle },
                                        modifier = Modifier
                                            .defaultMinSize(48.dp, 48.dp)
                                            .testTag("women_cycle_edit_${cycle.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = if (isArabic) "تعديل" else "Edit",
                                            tint = DawakBrightBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { deletingCycle = cycle },
                                        modifier = Modifier
                                            .defaultMinSize(48.dp, 48.dp)
                                            .testTag("women_cycle_delete_${cycle.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = if (isArabic) "حذف" else "Delete",
                                            tint = StatusError,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (cycle.note.isNotBlank()) {
                                Text(
                                    text = cycle.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakBodyColor(isDark)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Persistent note always shown
        item {
            WomenHealthPersistentNote(isArabic = isArabic, isDark = isDark)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun FirstTimeCycleSetupCard(
    isArabic: Boolean,
    isDark: Boolean,
    isSaving: Boolean,
    onSaveSetup: (lastStart: String, avgCycleLen: Int, periodLen: Int, reminderEnabled: Boolean) -> Unit
) {
    val context = LocalContext.current
    var lastStartIso by remember { mutableStateOf(WomenCycleCalendarMath.todayIsoDate()) }
    var avgCycleLength by remember { mutableIntStateOf(28) }
    var periodLength by remember { mutableIntStateOf(5) }
    var reminderEnabled by remember { mutableStateOf(false) }

    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftRoseTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_cycle_setup_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isArabic) "الإعداد الأولي للدورة الشهرية" else "First-Time Cycle Setup",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = if (isArabic) {
                        "أدخلي بيانات آخر دورة لحساب الموعد التقديري للدورة القادمة"
                    } else {
                        "Enter your last period details to estimate upcoming dates"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }

            // First day of last period
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isArabic) "أول يوم في آخر دورة" else "First day of last period",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                IsoDatePickerField(
                    isoDate = lastStartIso,
                    placeholder = if (isArabic) "اختاري التاريخ" else "Select date",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = { lastStartIso = it },
                    modifier = Modifier.testTag("women_setup_last_date")
                )
            }

            // Average cycle length (default 28, editable)
            NumberStepperRow(
                label = if (isArabic) "متوسط طول الدورة (يوم)" else "Average cycle length (days)",
                value = avgCycleLength,
                minVal = 15,
                maxVal = 60,
                isDark = isDark,
                onValueChange = { avgCycleLength = it },
                testTagPrefix = "women_setup_avg_cycle"
            )

            // Period length (default 5, editable)
            NumberStepperRow(
                label = if (isArabic) "مدة الدورة (أيام)" else "Period length (days)",
                value = periodLength,
                minVal = 1,
                maxVal = 15,
                isDark = isDark,
                onValueChange = { periodLength = it },
                testTagPrefix = "women_setup_period_len"
            )

            // Optional reminder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "تذكير قبل الدورة بيومين" else "Remind 2 days before",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakHeadingColor(isDark)
                )
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { reminderEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DawakWhite,
                        checkedTrackColor = WomenHealthColors.SoftRoseBottom
                    )
                )
            }

            Button(
                onClick = {
                    onSaveSetup(lastStartIso, avgCycleLength, periodLength, reminderEnabled)
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WomenHealthColors.SoftRoseBottom,
                    contentColor = DawakWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("women_setup_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = DawakWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = if (isArabic) "حفظ والبدء" else "Save & Start",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionCountdownCard(
    prediction: CyclePredictionInfo?,
    isArabic: Boolean,
    isDark: Boolean,
    onLogPeriodClick: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                WomenHealthColors.SoftRoseBottom.copy(alpha = 0.42f),
                DawakPrimaryBlue.copy(alpha = 0.55f)
            )
        } else {
            listOf(
                WomenHealthColors.SoftRoseTop.copy(alpha = 0.22f),
                DawakSkyBlue.copy(alpha = 0.72f)
            )
        }
    )

    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftRoseTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_prediction_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (prediction != null) {
                val days = prediction.daysUntilNextPeriod
                val headlineText = when {
                    days > 0 -> if (isArabic) {
                        "الدورة القادمة متوقعة بعد $days يوم"
                    } else {
                        "Next period expected in $days days"
                    }
                    days == 0 -> if (isArabic) {
                        "الدورة القادمة متوقعة اليوم"
                    } else {
                        "Next period expected today"
                    }
                    else -> if (isArabic) {
                        "الدورة القادمة متوقعة منذ ${-days} يوم"
                    } else {
                        "Expected period was ${-days} days ago"
                    }
                }

                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )

                Text(
                    text = if (isArabic) {
                        "التاريخ التقديري: ${WomenCycleCalendarMath.formatDisplayDate(prediction.nextPeriodStartDate)}"
                    } else {
                        "Estimated date: ${WomenCycleCalendarMath.formatDisplayDate(prediction.nextPeriodStartDate)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (isArabic) "متوسط الدورة" else "Avg cycle",
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                            Text(
                                text = if (isArabic) "${prediction.effectiveAverageCycleLength} يوم" else "${prediction.effectiveAverageCycleLength} days",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (isArabic) "مدة الدورة" else "Period length",
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                            Text(
                                text = if (isArabic) "${prediction.periodLength} يوم" else "${prediction.periodLength} days",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onLogPeriodClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WomenHealthColors.SoftRoseBottom,
                    contentColor = DawakWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("women_log_period_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "تسجيل بداية أو نهاية دورة" else "Log Period Start / End",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SwipeableCycleCalendarCard(
    todayIso: String,
    selectedDateIso: String,
    loggedDates: Set<String>,
    predictedDates: Set<String>,
    loggedSymptomDates: Set<String>,
    isArabic: Boolean,
    isDark: Boolean,
    onSelectDate: (String) -> Unit
) {
    val pagerState = rememberPagerState(
        initialPage = CALENDAR_PAGER_CENTER,
        pageCount = { CALENDAR_PAGER_TOTAL_MONTHS }
    )
    val scope = rememberCoroutineScope()

    val baseMonthCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    val currentPageCal = remember(pagerState.currentPage) {
        (baseMonthCal.clone() as Calendar).apply {
            add(Calendar.MONTH, pagerState.currentPage - CALENDAR_PAGER_CENTER)
        }
    }
    val monthHeaderFormatter = remember(isArabic) {
        SimpleDateFormat("MMMM yyyy", if (isArabic) Locale("ar") else Locale.US)
    }

    val weekdayHeaders = remember(isArabic) {
        if (isArabic) listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")
        else listOf("S", "M", "T", "W", "T", "F", "S")
    }

    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = WomenHealthColors.SoftRoseTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_cycle_calendar_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month switcher header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("women_calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = if (isArabic) "الشهر السابق" else "Previous month",
                        tint = if (isDark) DawakWhite else DawakPrimaryBlue
                    )
                }

                Text(
                    text = monthHeaderFormatter.format(currentPageCal.time),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )

                IconButton(
                    onClick = {
                        if (pagerState.currentPage < CALENDAR_PAGER_TOTAL_MONTHS - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("women_calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = if (isArabic) "الشهر التالي" else "Next month",
                        tint = if (isDark) DawakWhite else DawakPrimaryBlue
                    )
                }
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayHeaders.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakSecondaryTextColor(isDark),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Swipeable month pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val monthCal = (baseMonthCal.clone() as Calendar).apply {
                    add(Calendar.MONTH, page - CALENDAR_PAGER_CENTER)
                }
                val year = monthCal.get(Calendar.YEAR)
                val month = monthCal.get(Calendar.MONTH)
                val firstDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
                val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

                val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7
                val weeks = totalCells / 7

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (week in 0 until weeks) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (dow in 0 until 7) {
                                val cellIndex = week * 7 + dow
                                val dayNum = cellIndex - firstDayOfWeek + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                                    val isLogged = iso in loggedDates
                                    val isPredicted = !isLogged && iso in predictedDates
                                    val isToday = iso == todayIso
                                    val isSelected = iso == selectedDateIso
                                    val hasDailyLog = iso in loggedSymptomDates

                                    val bgColor = when {
                                        isLogged -> WomenHealthColors.SoftRoseFill
                                        isPredicted -> WomenHealthColors.SoftRoseTop.copy(alpha = if (isDark) 0.25f else 0.18f)
                                        isSelected -> DawakBrightBlue.copy(alpha = if (isDark) 0.3f else 0.16f)
                                        else -> Color.Transparent
                                    }
                                    val borderColor = when {
                                        isToday -> DawakBrightBlue
                                        isSelected -> WomenHealthColors.SoftRoseTop
                                        isPredicted -> WomenHealthColors.SoftRoseTop.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    }
                                    val textColor = when {
                                        isLogged -> DawakWhite
                                        isToday -> if (isDark) AccentCyan else DawakPrimaryBlue
                                        else -> dawakHeadingColor(isDark)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(bgColor)
                                            .then(
                                                if (borderColor != Color.Transparent) {
                                                    Modifier.border(
                                                        width = if (isToday || isSelected) 2.dp else 1.2.dp,
                                                        color = borderColor,
                                                        shape = CircleShape
                                                    )
                                                } else Modifier
                                            )
                                            .clickable { onSelectDate(iso) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isToday || isLogged || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = textColor,
                                                fontSize = 12.sp
                                            )
                                            if (hasDailyLog) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isLogged) DawakWhite else DawakBrightBlue)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendChip(
                    fillColor = WomenHealthColors.SoftRoseFill,
                    borderColor = WomenHealthColors.SoftRoseFill,
                    label = if (isArabic) "أيام مسجلة" else "Logged",
                    isDark = isDark
                )
                CalendarLegendChip(
                    fillColor = WomenHealthColors.SoftRoseTop.copy(alpha = 0.22f),
                    borderColor = WomenHealthColors.SoftRoseTop,
                    label = if (isArabic) "متوقعة" else "Predicted",
                    isDark = isDark
                )
                CalendarLegendChip(
                    fillColor = Color.Transparent,
                    borderColor = DawakBrightBlue,
                    label = if (isArabic) "اليوم" else "Today",
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun CalendarLegendChip(
    fillColor: Color,
    borderColor: Color,
    label: String,
    isDark: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(fillColor)
                .border(1.5.dp, borderColor, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dawakSecondaryTextColor(isDark)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLogEditorCard(
    dateIso: String,
    isToday: Boolean,
    selectedSymptoms: Set<String>,
    noteText: String,
    isSaving: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onToggleSymptom: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit
) {
    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = DawakBrightBlue,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_daily_log_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "السجل اليومي للأعراض والمزاج" else "Daily Symptoms & Mood",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DawakBrightBlue.copy(alpha = if (isDark) 0.24f else 0.14f)
                ) {
                    Text(
                        text = if (isToday) {
                            if (isArabic) "اليوم" else "Today"
                        } else {
                            WomenCycleCalendarMath.formatDisplayDate(dateIso)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) AccentCyan else DawakPrimaryBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SYMPTOM_AND_MOOD_TAGS.forEach { tag ->
                    val active = tag.id in selectedSymptoms
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            active -> WomenHealthColors.SoftRoseBottom
                            isDark -> DawakDarkNavy.copy(alpha = 0.65f)
                            else -> DawakWhite.copy(alpha = 0.9f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (active) WomenHealthColors.SoftRoseBottom else WomenHealthColors.SoftRoseTop.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleSymptom(tag.id) }
                            .testTag("women_symptom_${tag.id}")
                    ) {
                        Text(
                            text = if (isArabic) tag.labelAr else tag.labelEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) DawakWhite else dawakHeadingColor(isDark),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = onNoteChange,
                label = { Text(if (isArabic) "ملاحظة يومية (اختياري)" else "Daily note (optional)") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("women_daily_log_note_input")
            )

            Button(
                onClick = onSave,
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DawakBrightBlue,
                    contentColor = DawakWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("women_daily_log_save_button")
            ) {
                Text(
                    text = if (isArabic) "حفظ السجل اليومي" else "Save Daily Log",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NumberStepperRow(
    label: String,
    value: Int,
    minVal: Int,
    maxVal: Int,
    isDark: Boolean,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = dawakHeadingColor(isDark),
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { if (value > minVal) onValueChange(value - 1) },
                enabled = value > minVal,
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("${testTagPrefix}_minus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "-",
                    tint = if (isDark) DawakWhite else DawakPrimaryBlue
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.Center
            )
            IconButton(
                onClick = { if (value < maxVal) onValueChange(value + 1) },
                enabled = value < maxVal,
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("${testTagPrefix}_plus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "+",
                    tint = if (isDark) DawakWhite else DawakPrimaryBlue
                )
            }
        }
    }
}

@Composable
private fun IsoDatePickerField(
    isoDate: String,
    placeholder: String,
    isArabic: Boolean,
    isDark: Boolean,
    onDatePicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, WomenHealthColors.SoftRoseTop.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                val cal = WomenCycleCalendarMath.isoDateToCalendar(isoDate) ?: Calendar.getInstance()
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        val picked = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                        onDatePicked(picked)
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = if (isArabic) "التاريخ" else "Date",
                tint = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isoDate.isNotBlank()) WomenCycleCalendarMath.formatDisplayDate(isoDate) else placeholder,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isoDate.isNotBlank()) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark)
            )
        }
    }
}

@Composable
private fun PeriodCycleDialog(
    initial: PeriodCycleRecord?,
    defaultPeriodLength: Int,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (startDate: String, endDate: String, note: String) -> Unit
) {
    var startDate by remember(initial) {
        mutableStateOf(initial?.startDate ?: WomenCycleCalendarMath.todayIsoDate())
    }
    var endDate by remember(initial) {
        mutableStateOf(
            initial?.endDate ?: WomenCycleCalendarMath.addDays(
                WomenCycleCalendarMath.todayIsoDate(),
                (defaultPeriodLength - 1).coerceAtLeast(0)
            )
        )
    }
    var hasEndDate by remember(initial) {
        mutableStateOf(initial == null || initial.endDate.isNotBlank())
    }
    var note by remember(initial) {
        mutableStateOf(initial?.note ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "تسجيل دورة" else "Log Period"
                } else {
                    if (isArabic) "تعديل الدورة" else "Edit Period"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isArabic) "تاريخ البداية" else "Start Date",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                IsoDatePickerField(
                    isoDate = startDate,
                    placeholder = if (isArabic) "اختاري البداية" else "Select start",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = {
                        startDate = it
                        if (hasEndDate && endDate < it) {
                            endDate = WomenCycleCalendarMath.addDays(it, (defaultPeriodLength - 1).coerceAtLeast(0))
                        }
                        errorMsg = null
                    },
                    modifier = Modifier.testTag("women_cycle_start_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "تحديد تاريخ النهاية" else "Include end date",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = hasEndDate,
                        onCheckedChange = {
                            hasEndDate = it
                            if (it && endDate < startDate) {
                                endDate = WomenCycleCalendarMath.addDays(startDate, (defaultPeriodLength - 1).coerceAtLeast(0))
                            }
                            errorMsg = null
                        }
                    )
                }

                if (hasEndDate) {
                    IsoDatePickerField(
                        isoDate = endDate,
                        placeholder = if (isArabic) "اختاري النهاية" else "Select end",
                        isArabic = isArabic,
                        isDark = isDark,
                        onDatePicked = {
                            endDate = it
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("women_cycle_end_input")
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("women_cycle_note_input")
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = StatusError,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalEnd = if (hasEndDate) endDate else ""
                    if (finalEnd.isNotBlank() && finalEnd < startDate) {
                        errorMsg = if (isArabic) {
                            "يجب أن يكون تاريخ النهاية بعد أو مساويًا لتاريخ البداية"
                        } else {
                            "End date must be on or after start date"
                        }
                    } else {
                        onSave(startDate, finalEnd, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WomenHealthColors.SoftRoseBottom),
                modifier = Modifier.testTag("women_cycle_save_button")
            ) {
                Text(if (isArabic) "حفظ" else "Save", color = DawakWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
private fun CycleSettingsDialog(
    currentAverageCycle: Int,
    currentPeriodLength: Int,
    currentReminderEnabled: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (avgLen: Int, periodLen: Int, reminderEnabled: Boolean) -> Unit
) {
    var avgLen by remember(currentAverageCycle) { mutableIntStateOf(currentAverageCycle.coerceIn(15, 60)) }
    var periodLen by remember(currentPeriodLength) { mutableIntStateOf(currentPeriodLength.coerceIn(1, 15)) }
    var remEnabled by remember(currentReminderEnabled) { mutableStateOf(currentReminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "إعدادات الدورة" else "Cycle Settings",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberStepperRow(
                    label = if (isArabic) "متوسط طول الدورة" else "Avg cycle length",
                    value = avgLen,
                    minVal = 15,
                    maxVal = 60,
                    isDark = isDark,
                    onValueChange = { avgLen = it },
                    testTagPrefix = "women_settings_avg"
                )
                NumberStepperRow(
                    label = if (isArabic) "مدة الدورة" else "Period length",
                    value = periodLen,
                    minVal = 1,
                    maxVal = 15,
                    isDark = isDark,
                    onValueChange = { periodLen = it },
                    testTagPrefix = "women_settings_len"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(avgLen, periodLen, remEnabled) },
                colors = ButtonDefaults.buttonColors(containerColor = WomenHealthColors.SoftRoseBottom)
            ) {
                Text(if (isArabic) "حفظ" else "Save", color = DawakWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
