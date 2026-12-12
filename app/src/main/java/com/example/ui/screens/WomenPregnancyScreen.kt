package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.womenhealth.PregnancyAppointmentRecord
import com.example.data.womenhealth.PregnancyConfigRecord
import com.example.data.womenhealth.PregnancyKickSessionRecord
import com.example.data.womenhealth.PregnancyMath
import com.example.data.womenhealth.PregnancyProgressInfo
import com.example.data.womenhealth.PregnancySymptomRecord
import com.example.data.womenhealth.PregnancyWeightRecord
import com.example.data.womenhealth.WomenCycleCalendarMath
import com.example.data.womenhealth.WomenHealthSnapshot
import com.example.notifications.WomenCycleReminderScheduler
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Locale

private enum class PregnancyToolTab {
    APPOINTMENTS,
    LOGS,
    KICKS
}

@Composable
fun WomenPregnancyScreen(
    snapshot: WomenHealthSnapshot,
    progress: PregnancyProgressInfo?,
    isLoading: Boolean,
    isSaving: Boolean,
    loadError: String?,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onOpenDoseSchedule: () -> Unit,
    onSavePregnancyConfig: (entryMode: String, lmpDate: String, dueDate: String) -> Unit,
    onEndTracking: () -> Unit,
    onSaveAppointment: (existingId: String?, date: String, time: String, doctorOrPlace: String, note: String) -> Unit,
    onDeleteAppointment: (appointmentId: String) -> Unit,
    onSaveWeight: (existingId: String?, date: String, weightKg: Double, note: String) -> Unit,
    onDeleteWeight: (weightId: String) -> Unit,
    onSaveSymptom: (existingId: String?, date: String, note: String) -> Unit,
    onDeleteSymptom: (symptomId: String) -> Unit,
    onSaveKickSession: (date: String, startedAtMillis: Long, durationSeconds: Int, kickCount: Int) -> Unit,
    onDeleteKickSession: (sessionId: String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val todayIso = remember { WomenCycleCalendarMath.todayIsoDate() }

    var activeTab by remember { mutableStateOf(PregnancyToolTab.APPOINTMENTS) }

    // Dialog states
    var showEditConfigDialog by remember { mutableStateOf(false) }
    var showEndTrackingConfirm by remember { mutableStateOf(false) }

    var showApptDialog by remember { mutableStateOf(false) }
    var editingAppt by remember { mutableStateOf<PregnancyAppointmentRecord?>(null) }
    var deletingAppt by remember { mutableStateOf<PregnancyAppointmentRecord?>(null) }

    var showWeightDialog by remember { mutableStateOf(false) }
    var editingWeight by remember { mutableStateOf<PregnancyWeightRecord?>(null) }
    var deletingWeight by remember { mutableStateOf<PregnancyWeightRecord?>(null) }

    var showSymptomDialog by remember { mutableStateOf(false) }
    var editingSymptom by remember { mutableStateOf<PregnancySymptomRecord?>(null) }
    var deletingSymptom by remember { mutableStateOf<PregnancySymptomRecord?>(null) }

    var deletingKick by remember { mutableStateOf<PregnancyKickSessionRecord?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* appointment reminder alarm still syncs automatically when permission is granted */ }

    val requestNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WomenCycleReminderScheduler.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // ---- Dialogs ----
    if (showEditConfigDialog) {
        EditPregnancyConfigDialog(
            currentConfig = snapshot.pregnancyConfig,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = { showEditConfigDialog = false },
            onSave = { mode, lmp, due ->
                onSavePregnancyConfig(mode, lmp, due)
                showEditConfigDialog = false
            },
            onRequestEndTracking = {
                showEditConfigDialog = false
                showEndTrackingConfirm = true
            }
        )
    }

    if (showEndTrackingConfirm) {
        AlertDialog(
            onDismissRequest = { showEndTrackingConfirm = false },
            title = { Text(if (isArabic) "إنهاء متابعة الحمل" else "End Pregnancy Tracking", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريدين إنهاء متابعة الحمل الحالية وإيقاف تذكيرات المواعيد؟"
                    else "Stop active pregnancy tracking and cancel upcoming appointment reminders?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEndTracking()
                        showEndTrackingConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "إنهاء المتابعة" else "End Tracking", color = DawakWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndTrackingConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (showApptDialog || editingAppt != null) {
        PregnancyAppointmentDialog(
            initial = editingAppt,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showApptDialog = false
                editingAppt = null
            },
            onSave = { date, time, place, note ->
                requestNotificationPermissionIfNeeded()
                onSaveAppointment(editingAppt?.id, date, time, place, note)
                showApptDialog = false
                editingAppt = null
            }
        )
    }

    if (deletingAppt != null) {
        val target = deletingAppt!!
        AlertDialog(
            onDismissRequest = { deletingAppt = null },
            title = { Text(if (isArabic) "حذف الموعد" else "Delete Checkup", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريدين حذف موعد «${target.doctorOrPlace}» بتاريخ ${WomenCycleCalendarMath.formatDisplayDate(target.date)}؟"
                    else "Delete checkup at '${target.doctorOrPlace}' on ${WomenCycleCalendarMath.formatDisplayDate(target.date)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAppointment(target.id)
                        deletingAppt = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAppt = null }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }

    if (showWeightDialog || editingWeight != null) {
        PregnancyWeightDialog(
            initial = editingWeight,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showWeightDialog = false
                editingWeight = null
            },
            onSave = { date, kg, note ->
                onSaveWeight(editingWeight?.id, date, kg, note)
                showWeightDialog = false
                editingWeight = null
            }
        )
    }

    if (deletingWeight != null) {
        val target = deletingWeight!!
        AlertDialog(
            onDismissRequest = { deletingWeight = null },
            title = { Text(if (isArabic) "حذف قياس الوزن" else "Delete Weight Entry", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "حذف قياس الوزن بتاريخ ${WomenCycleCalendarMath.formatDisplayDate(target.date)}؟"
                    else "Delete weight entry on ${WomenCycleCalendarMath.formatDisplayDate(target.date)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWeight(target.id)
                        deletingWeight = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingWeight = null }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }

    if (showSymptomDialog || editingSymptom != null) {
        PregnancySymptomDialog(
            initial = editingSymptom,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showSymptomDialog = false
                editingSymptom = null
            },
            onSave = { date, note ->
                onSaveSymptom(editingSymptom?.id, date, note)
                showSymptomDialog = false
                editingSymptom = null
            }
        )
    }

    if (deletingSymptom != null) {
        val target = deletingSymptom!!
        AlertDialog(
            onDismissRequest = { deletingSymptom = null },
            title = { Text(if (isArabic) "حذف الملاحظة" else "Delete Symptom Note", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "حذف ملاحظة الأعراض بتاريخ ${WomenCycleCalendarMath.formatDisplayDate(target.date)}؟"
                    else "Delete symptom note on ${WomenCycleCalendarMath.formatDisplayDate(target.date)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSymptom(target.id)
                        deletingSymptom = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSymptom = null }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }

    if (deletingKick != null) {
        val target = deletingKick!!
        AlertDialog(
            onDismissRequest = { deletingKick = null },
            title = { Text(if (isArabic) "حذف الجلسة" else "Delete Session", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "حذف جلسة عداد الحركة بتاريخ ${WomenCycleCalendarMath.formatDisplayDate(target.date)}؟"
                    else "Delete kick counter session on ${WomenCycleCalendarMath.formatDisplayDate(target.date)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteKickSession(target.id)
                        deletingKick = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingKick = null }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }

    val isTrackingActive = !isLoading && progress != null
    val upcomingAppointments = remember(snapshot.pregnancyAppointments, todayIso) {
        snapshot.pregnancyAppointments.filter { it.date >= todayIso }
    }
    val pastAppointments = remember(snapshot.pregnancyAppointments, todayIso) {
        snapshot.pregnancyAppointments.filter { it.date < todayIso }.reversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("women_pregnancy_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = WomenHealthColors.SoftPeriwinkleTop,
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
                            .testTag("women_pregnancy_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }

                    Icon3DBadge(
                        icon = Icons.Filled.ChildFriendly,
                        topColor = WomenHealthColors.SoftPeriwinkleTop,
                        bottomColor = WomenHealthColors.SoftPeriwinkleBottom,
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 13.dp
                    )

                    Text(
                        text = if (isArabic) "الحمل" else "Pregnancy",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (isTrackingActive) {
                        IconButton(
                            onClick = { showEditConfigDialog = true },
                            modifier = Modifier
                                .defaultMinSize(48.dp, 48.dp)
                                .testTag("women_pregnancy_edit_config_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = if (isArabic) "تعديل بيانات الحمل" else "Edit pregnancy setup",
                                tint = if (isDark) WomenHealthColors.SoftPeriwinkleTop else DawakPrimaryBlue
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
                    CircularProgressIndicator(color = WomenHealthColors.SoftPeriwinkleTop)
                }
            }
        } else if (!isTrackingActive) {
            // Setup Card
            item {
                PregnancySetupCard(
                    existingConfig = snapshot.pregnancyConfig,
                    isSaving = isSaving,
                    isArabic = isArabic,
                    isDark = isDark,
                    onSaveSetup = onSavePregnancyConfig
                )
            }

            // Always visible warning card on the main page
            item {
                PregnancyWarningCard(isArabic = isArabic, isDark = isDark)
            }
        } else {
            val info = progress!!

            // 1. Main Card (Week + Day, Trimester, Due Date, Days Left, 40-Week Progress Bar)
            item {
                PregnancyMainProgressCard(
                    info = info,
                    isArabic = isArabic,
                    isDark = isDark,
                    onEditClick = { showEditConfigDialog = true },
                    onEndTrackingClick = { showEndTrackingConfirm = true }
                )
            }

            // 2. Warning Card (ALWAYS visible on the main page)
            item {
                PregnancyWarningCard(isArabic = isArabic, isDark = isDark)
            }

            // 3. Vitamins & Medicines Shortcut -> opens existing "جدول الجرعات"
            item {
                PregnancyVitaminsShortcutCard(
                    isArabic = isArabic,
                    isDark = isDark,
                    onOpenDoseSchedule = onOpenDoseSchedule
                )
            }

            // 4. Tool Tabs (Appointments / Logs / Kick Counter)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PregnancyTabChip(
                        label = if (isArabic) "المواعيد" else "Checkups",
                        selected = activeTab == PregnancyToolTab.APPOINTMENTS,
                        isDark = isDark,
                        onClick = { activeTab = PregnancyToolTab.APPOINTMENTS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pregnancy_tab_appointments")
                    )
                    PregnancyTabChip(
                        label = if (isArabic) "السجلات" else "Logs",
                        selected = activeTab == PregnancyToolTab.LOGS,
                        isDark = isDark,
                        onClick = { activeTab = PregnancyToolTab.LOGS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pregnancy_tab_logs")
                    )
                    PregnancyTabChip(
                        label = if (isArabic) "الحركة" else "Kicks",
                        selected = activeTab == PregnancyToolTab.KICKS,
                        isDark = isDark,
                        onClick = { activeTab = PregnancyToolTab.KICKS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pregnancy_tab_kicks")
                    )
                }
            }

            // 5. Active Tab Content
            when (activeTab) {
                PregnancyToolTab.APPOINTMENTS -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "مواعيد المتابعة" else "Checkup Appointments",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            TextButton(
                                onClick = { showApptDialog = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pregnancy_add_appt_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "إضافة موعد" else "Add", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (upcomingAppointments.isEmpty() && pastAppointments.isEmpty()) {
                        item {
                            DailyTrackingEmptyState(
                                icon = Icons.Filled.Event,
                                title = if (isArabic) "لا توجد مواعيد مسجلة بعد" else "No appointments yet",
                                subtitle = if (isArabic) "أضيفي مواعيد المتابعة ليتم تذكيرك قبل الموعد بيوم"
                                else "Add your checkups to get a local reminder the day before",
                                isDark = isDark
                            )
                        }
                    } else {
                        if (upcomingAppointments.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isArabic) "القادمة" else "Upcoming",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) WomenHealthColors.SoftPeriwinkleTop else DawakPrimaryBlue,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            items(upcomingAppointments, key = { it.id }) { appt ->
                                PregnancyAppointmentCardItem(
                                    appt = appt,
                                    isUpcoming = true,
                                    isArabic = isArabic,
                                    isDark = isDark,
                                    onEdit = { editingAppt = appt },
                                    onDelete = { deletingAppt = appt }
                                )
                            }
                        }

                        if (pastAppointments.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isArabic) "السابقة" else "Past",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakSecondaryTextColor(isDark),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            items(pastAppointments, key = { it.id }) { appt ->
                                PregnancyAppointmentCardItem(
                                    appt = appt,
                                    isUpcoming = false,
                                    isArabic = isArabic,
                                    isDark = isDark,
                                    onEdit = { editingAppt = appt },
                                    onDelete = { deletingAppt = appt }
                                )
                            }
                        }
                    }
                }

                PregnancyToolTab.LOGS -> {
                    // Small Weight Chart
                    item {
                        PregnancyWeightChartCard(
                            weights = snapshot.pregnancyWeights,
                            isArabic = isArabic,
                            isDark = isDark
                        )
                    }

                    // Weight entries header + list
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "سجل الوزن" else "Weight Entries",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            TextButton(
                                onClick = { showWeightDialog = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pregnancy_add_weight_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "إضافة وزن" else "Add weight", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (snapshot.pregnancyWeights.isEmpty()) {
                        item {
                            DailyTrackingEmptyState(
                                icon = Icons.Filled.MonitorWeight,
                                title = if (isArabic) "لا توجد قياسات وزن مسجلة" else "No weight entries yet",
                                subtitle = if (isArabic) "اضغطي «إضافة وزن» لتسجيل وزنك بالتاريخ"
                                else "Tap 'Add weight' to record a weight entry",
                                isDark = isDark
                            )
                        }
                    } else {
                        items(snapshot.pregnancyWeights, key = { it.id }) { wt ->
                            RoyalGlassCard(
                                cornerRadius = 16.dp,
                                accentColor = WomenHealthColors.SoftRoseTop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pregnancy_weight_item_${wt.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "%.1f %s",
                                                    wt.weightKg,
                                                    if (isArabic) "كجم" else "kg"
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = dawakHeadingColor(isDark)
                                            )
                                            Text(
                                                text = WomenCycleCalendarMath.formatDisplayDate(wt.date),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = dawakSecondaryTextColor(isDark)
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { editingWeight = wt },
                                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = if (isArabic) "تعديل" else "Edit",
                                                    tint = DawakBrightBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { deletingWeight = wt },
                                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = if (isArabic) "حذف" else "Delete",
                                                    tint = StatusError,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (wt.note.isNotBlank()) {
                                        Text(
                                            text = wt.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = dawakBodyColor(isDark)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Symptom notes header + list
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "ملاحظات الأعراض" else "Symptom Notes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            TextButton(
                                onClick = { showSymptomDialog = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pregnancy_add_symptom_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "إضافة ملاحظة" else "Add note", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (snapshot.pregnancySymptoms.isEmpty()) {
                        item {
                            DailyTrackingEmptyState(
                                icon = Icons.Filled.Edit,
                                title = if (isArabic) "لا توجد ملاحظات أعراض بعد" else "No symptom notes yet",
                                subtitle = if (isArabic) "دوّني ملاحظاتك اليومية بالتاريخ لمراجعتها مع طبيبتك"
                                else "Record your dated symptom notes to share with your doctor",
                                isDark = isDark
                            )
                        }
                    } else {
                        items(snapshot.pregnancySymptoms, key = { it.id }) { sym ->
                            RoyalGlassCard(
                                cornerRadius = 16.dp,
                                accentColor = DawakBrightBlue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pregnancy_symptom_item_${sym.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = WomenCycleCalendarMath.formatDisplayDate(sym.date),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) WomenHealthColors.SoftPeriwinkleTop else DawakPrimaryBlue
                                        )
                                        Text(
                                            text = sym.note,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = dawakHeadingColor(isDark)
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { editingSymptom = sym },
                                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = if (isArabic) "تعديل" else "Edit",
                                                tint = DawakBrightBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { deletingSymptom = sym },
                                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = if (isArabic) "حذف" else "Delete",
                                                tint = StatusError,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PregnancyToolTab.KICKS -> {
                    item {
                        PregnancyKickCounterCard(
                            isSaving = isSaving,
                            isArabic = isArabic,
                            isDark = isDark,
                            onSaveSession = onSaveKickSession
                        )
                    }

                    item {
                        Text(
                            text = if (isArabic) "سجل جلسات الحركة" else "Saved Sessions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    if (snapshot.pregnancyKickSessions.isEmpty()) {
                        item {
                            DailyTrackingEmptyState(
                                icon = Icons.Filled.Favorite,
                                title = if (isArabic) "لا توجد جلسات محفوظة بعد" else "No saved sessions yet",
                                subtitle = if (isArabic) "ابدئي جلسة جديدة لحساب حركات الجنين وحفظها"
                                else "Start a session above to count kicks and save history",
                                isDark = isDark
                            )
                        }
                    } else {
                        items(snapshot.pregnancyKickSessions, key = { it.id }) { session ->
                            PregnancyKickHistoryItem(
                                session = session,
                                isArabic = isArabic,
                                isDark = isDark,
                                onDelete = { deletingKick = session }
                            )
                        }
                    }
                }
            }
        }

        // Persistent note ALWAYS shown
        item {
            PregnancyPersistentNote(isArabic = isArabic, isDark = isDark)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PregnancySetupCard(
    existingConfig: PregnancyConfigRecord?,
    isSaving: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onSaveSetup: (entryMode: String, lmpDate: String, dueDate: String) -> Unit
) {
    val todayIso = remember { WomenCycleCalendarMath.todayIsoDate() }
    var entryMode by remember(existingConfig) {
        mutableStateOf(existingConfig?.entryMode?.takeIf { it == "due_date" } ?: "lmp")
    }
    var lmpDate by remember(existingConfig) {
        mutableStateOf(
            existingConfig?.lmpDate?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) }
                ?: WomenCycleCalendarMath.addDays(todayIso, -56)
        )
    }
    var dueDate by remember(existingConfig) {
        mutableStateOf(
            existingConfig?.dueDate?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) }
                ?: PregnancyMath.computeDueDateFromLmp(WomenCycleCalendarMath.addDays(todayIso, -56))
        )
    }

    val computedDue = if (entryMode == "lmp") PregnancyMath.computeDueDateFromLmp(lmpDate) else dueDate
    val computedLmp = if (entryMode == "due_date") PregnancyMath.computeLmpFromDueDate(dueDate) else lmpDate

    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftPeriwinkleTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_pregnancy_setup_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isArabic) "إعداد متابعة الحمل" else "Pregnancy Tracking Setup",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = if (isArabic) {
                        "أدخلي أول يوم في آخر دورة (لحساب تاريخ الولادة +280 يومًا) أو أدخلي تاريخ الولادة المتوقع مباشرة."
                    } else {
                        "Enter the first day of your last period (due date = +280 days) or enter your due date directly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }

            // Mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PregnancyTabChip(
                    label = if (isArabic) "آخر دورة" else "Last period",
                    selected = entryMode == "lmp",
                    isDark = isDark,
                    onClick = { entryMode = "lmp" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pregnancy_setup_mode_lmp")
                )
                PregnancyTabChip(
                    label = if (isArabic) "تاريخ الولادة" else "Due date",
                    selected = entryMode == "due_date",
                    isDark = isDark,
                    onClick = { entryMode = "due_date" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pregnancy_setup_mode_due")
                )
            }

            if (entryMode == "lmp") {
                PregnancyIsoDatePickerRow(
                    isoDate = lmpDate,
                    label = if (isArabic) "أول يوم في آخر دورة" else "First day of last period",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = { picked ->
                        lmpDate = picked
                        dueDate = PregnancyMath.computeDueDateFromLmp(picked)
                    },
                    modifier = Modifier.testTag("pregnancy_setup_lmp_picker")
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WomenHealthColors.SoftPeriwinkleTop.copy(alpha = if (isDark) 0.22f else 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isArabic) "تاريخ الولادة المحسوب: ${WomenCycleCalendarMath.formatDisplayDate(computedDue)}"
                        else "Calculated due date: ${WomenCycleCalendarMath.formatDisplayDate(computedDue)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakWhite else DawakPrimaryBlue,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                PregnancyIsoDatePickerRow(
                    isoDate = dueDate,
                    label = if (isArabic) "تاريخ الولادة المتوقع" else "Estimated due date",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = { picked ->
                        dueDate = picked
                        lmpDate = PregnancyMath.computeLmpFromDueDate(picked)
                    },
                    modifier = Modifier.testTag("pregnancy_setup_due_picker")
                )
            }

            Button(
                onClick = { onSaveSetup(entryMode, computedLmp, computedDue) },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WomenHealthColors.SoftPeriwinkleBottom,
                    contentColor = DawakWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("pregnancy_setup_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = DawakWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = if (isArabic) "حفظ وبدء المتابعة" else "Save & Start Tracking",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EditPregnancyConfigDialog(
    currentConfig: PregnancyConfigRecord?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (entryMode: String, lmpDate: String, dueDate: String) -> Unit,
    onRequestEndTracking: () -> Unit
) {
    val todayIso = remember { WomenCycleCalendarMath.todayIsoDate() }
    var entryMode by remember(currentConfig) {
        mutableStateOf(currentConfig?.entryMode?.takeIf { it == "due_date" } ?: "lmp")
    }
    var lmpDate by remember(currentConfig) {
        mutableStateOf(currentConfig?.lmpDate?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) } ?: todayIso)
    }
    var dueDate by remember(currentConfig) {
        mutableStateOf(
            currentConfig?.dueDate?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) }
                ?: PregnancyMath.computeDueDateFromLmp(lmpDate)
        )
    }

    val computedDue = if (entryMode == "lmp") PregnancyMath.computeDueDateFromLmp(lmpDate) else dueDate
    val computedLmp = if (entryMode == "due_date") PregnancyMath.computeLmpFromDueDate(dueDate) else lmpDate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "تعديل بيانات الحمل" else "Edit Pregnancy Dates",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PregnancyTabChip(
                        label = if (isArabic) "آخر دورة" else "Last period",
                        selected = entryMode == "lmp",
                        isDark = isDark,
                        onClick = { entryMode = "lmp" },
                        modifier = Modifier.weight(1f)
                    )
                    PregnancyTabChip(
                        label = if (isArabic) "تاريخ الولادة" else "Due date",
                        selected = entryMode == "due_date",
                        isDark = isDark,
                        onClick = { entryMode = "due_date" },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (entryMode == "lmp") {
                    PregnancyIsoDatePickerRow(
                        isoDate = lmpDate,
                        label = if (isArabic) "أول يوم في آخر دورة" else "First day of last period",
                        isArabic = isArabic,
                        isDark = isDark,
                        onDatePicked = {
                            lmpDate = it
                            dueDate = PregnancyMath.computeDueDateFromLmp(it)
                        }
                    )
                } else {
                    PregnancyIsoDatePickerRow(
                        isoDate = dueDate,
                        label = if (isArabic) "تاريخ الولادة المتوقع" else "Estimated due date",
                        isArabic = isArabic,
                        isDark = isDark,
                        onDatePicked = {
                            dueDate = it
                            lmpDate = PregnancyMath.computeLmpFromDueDate(it)
                        }
                    )
                }

                Text(
                    text = if (isArabic) "تاريخ الولادة: ${WomenCycleCalendarMath.formatDisplayDate(computedDue)}"
                    else "Due date: ${WomenCycleCalendarMath.formatDisplayDate(computedDue)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = dawakSecondaryTextColor(isDark)
                )

                OutlinedButton(
                    onClick = onRequestEndTracking,
                    border = BorderStroke(1.dp, StatusError),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pregnancy_end_tracking_button")
                ) {
                    Text(
                        text = if (isArabic) "إنهاء المتابعة" else "End Tracking",
                        color = StatusError,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(entryMode, computedLmp, computedDue) },
                colors = ButtonDefaults.buttonColors(containerColor = DawakPrimaryBlue)
            ) {
                Text(if (isArabic) "حفظ" else "Save", color = DawakWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isArabic) "إلغاء" else "Cancel") }
        }
    )
}

@Composable
private fun PregnancyMainProgressCard(
    info: PregnancyProgressInfo,
    isArabic: Boolean,
    isDark: Boolean,
    onEditClick: () -> Unit,
    onEndTrackingClick: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                WomenHealthColors.SoftPeriwinkleBottom.copy(alpha = 0.50f),
                WomenHealthColors.SoftRoseBottom.copy(alpha = 0.35f)
            )
        } else {
            listOf(
                WomenHealthColors.SoftPeriwinkleTop.copy(alpha = 0.22f),
                WomenHealthColors.SoftRoseTop.copy(alpha = 0.16f)
            )
        }
    )

    val weekAndDayText = if (isArabic) {
        val dayLabel = if (info.currentDay == 1) "يوم" else "أيام"
        "الأسبوع ${info.currentWeek} + ${info.currentDay} $dayLabel"
    } else {
        val dayLabel = if (info.currentDay == 1) "day" else "days"
        "Week ${info.currentWeek} + ${info.currentDay} $dayLabel"
    }

    val trimesterLabel = when (info.trimester) {
        1 -> if (isArabic) "الثلث الأول" else "1st Trimester"
        2 -> if (isArabic) "الثلث الثاني" else "2nd Trimester"
        else -> if (isArabic) "الثلث الثالث" else "3rd Trimester"
    }

    val daysLeftText = when {
        info.daysLeft > 0 -> if (isArabic) "متبقي ${info.daysLeft} يوم" else "${info.daysLeft} days left"
        info.daysLeft == 0 -> if (isArabic) "تاريخ الولادة اليوم" else "Due today"
        else -> if (isArabic) "تجاوز الموعد بـ ${-info.daysLeft} يوم" else "${-info.daysLeft} days past"
    }

    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftPeriwinkleTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pregnancy_main_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = WomenHealthColors.SoftPeriwinkleTop.copy(alpha = if (isDark) 0.32f else 0.18f),
                    border = BorderStroke(1.dp, WomenHealthColors.SoftPeriwinkleTop)
                ) {
                    Text(
                        text = trimesterLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakWhite else DawakPrimaryBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = daysLeftText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom
                )
            }

            Text(
                text = weekAndDayText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = dawakHeadingColor(isDark)
            )

            // 40-week progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "التقدم خلال 40 أسبوعًا" else "40-week progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    Text(
                        text = if (isArabic) "${info.currentWeek.coerceAtMost(40)} / 40 أسبوع"
                        else "${info.currentWeek.coerceAtMost(40)} / 40 wks",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }
                LinearProgressIndicator(
                    progress = { info.progressFraction },
                    color = WomenHealthColors.SoftRoseBottom,
                    trackColor = if (isDark) DawakWhite.copy(alpha = 0.16f) else DawakPrimaryBlue.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            // Due date & action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.85f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = if (isArabic) "تاريخ الولادة المتوقع" else "Estimated due date",
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = WomenCycleCalendarMath.formatDisplayDate(info.dueDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onEditClick,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = if (isArabic) "تعديل" else "Edit",
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }
                    TextButton(
                        onClick = onEndTrackingClick,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = if (isArabic) "إنهاء" else "End",
                            fontWeight = FontWeight.Bold,
                            color = StatusError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PregnancyWarningCard(
    isArabic: Boolean,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StatusError.copy(alpha = if (isDark) 0.20f else 0.10f),
        border = BorderStroke(1.3.dp, StatusError.copy(alpha = if (isDark) 0.65f else 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pregnancy_warning_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = StatusError,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isArabic) "تنبيه مهم" else "Important Warning",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = StatusError
                )
                Text(
                    text = if (isArabic) {
                        "اتصلي بطبيبتك فورًا أو توجهي لأقرب طوارئ لو حصل: نزيف، ألم شديد في البطن، صداع شديد مستمر، نقص واضح في حركة الجنين، أو تسريب سوائل."
                    } else {
                        "Call your doctor immediately or go to the nearest emergency room if you experience: bleeding, severe abdominal pain, severe persistent headache, a noticeable decrease in fetal movement, or fluid leakage."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = dawakHeadingColor(isDark),
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun PregnancyVitaminsShortcutCard(
    isArabic: Boolean,
    isDark: Boolean,
    onOpenDoseSchedule: () -> Unit
) {
    RoyalGlassCard(
        cornerRadius = 20.dp,
        accentColor = DawakBrightBlue,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenDoseSchedule)
            .testTag("women_pregnancy_open_schedule_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon3DBadge(
                icon = Icons.Filled.Medication,
                topColor = DawakBrightBlue,
                bottomColor = DawakPrimaryBlue,
                size = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 14.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isArabic) "الفيتامينات والأدوية" else "Vitamins & Medicines",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = if (isArabic) "فتح «جدول الجرعات» لمتابعة الفيتامينات والأدوية"
                    else "Open Dose Schedule to manage vitamins and medicines",
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isDark) DawakWhite else DawakPrimaryBlue,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PregnancyTabChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            WomenHealthColors.SoftPeriwinkleBottom
        } else {
            if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.48f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) WomenHealthColors.SoftPeriwinkleTop else DawakBrightBlue.copy(alpha = 0.25f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) DawakWhite else dawakHeadingColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PregnancyPersistentNote(
    isArabic: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) {
            DawakDarkNavy.copy(alpha = 0.6f)
        } else {
            DawakSkyBlue.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = WomenHealthColors.SoftPeriwinkleTop.copy(alpha = if (isDark) 0.35f else 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("women_pregnancy_persistent_note")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = if (isDark) WomenHealthColors.SoftPeriwinkleTop else DawakPrimaryBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isArabic) {
                    "هذه الأداة للمتابعة والتنظيم فقط ولا تغني عن متابعة طبيبتك"
                } else {
                    "This tool is for tracking and organization only and does not replace follow-up with your doctor."
                },
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                lineHeight = 18.sp
            )
        }
    }
}
