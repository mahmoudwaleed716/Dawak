package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.womenhealth.CyclePredictionInfo
import com.example.data.womenhealth.OvulationPredictionInfo
import com.example.data.womenhealth.TodayFertilityStatus
import com.example.data.womenhealth.WomenCycleCalendarMath
import com.example.data.womenhealth.WomenHealthSnapshot
import com.example.data.womenhealth.WomenOvulationLogRecord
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
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val OVUL_CALENDAR_TOTAL_MONTHS = 240
private const val OVUL_CALENDAR_CENTER = 120

private object OvulationPalette {
    val FertileTeal = Color(0xFF14B8A6)
    val FertileTealDeep = Color(0xFF0F766E)
    val OvulationViolet = Color(0xFF8B5CF6)
    val OvulationVioletDeep = Color(0xFF6D28D9)
    val TempLineColor = Color(0xFFA855F7)
}

private val MUCUS_QUICK_SUGGESTIONS_AR = listOf("جاف", "لزج", "كريمي", "شفاف مطاطي")
private val MUCUS_QUICK_SUGGESTIONS_EN = listOf("Dry", "Sticky", "Creamy", "Egg-white")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WomenOvulationScreen(
    snapshot: WomenHealthSnapshot,
    prediction: CyclePredictionInfo?,
    ovulationPrediction: OvulationPredictionInfo?,
    isLoading: Boolean,
    isSaving: Boolean,
    loadError: String?,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onOpenCycleSetup: () -> Unit,
    onToggleFertileReminder: (Boolean) -> Unit,
    onSaveOvulationLog: (
        date: String,
        lhResult: String,
        basalTempC: Double?,
        cervicalMucusNote: String,
        note: String
    ) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val todayIso = remember { WomenCycleCalendarMath.todayIsoDate() }
    var selectedDateIso by remember { mutableStateOf(todayIso) }

    // Runtime notification permission launcher for Android 13+ when enabling the fertile window reminder
    var pendingEnableFertileReminder by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingEnableFertileReminder) {
            pendingEnableFertileReminder = false
            onToggleFertileReminder(granted)
        }
    }

    val handleFertileReminderSwitch: (Boolean) -> Unit = { wantEnabled ->
        if (!wantEnabled) {
            onToggleFertileReminder(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WomenCycleReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingEnableFertileReminder = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onToggleFertileReminder(true)
        }
    }

    val config = snapshot.config
    val needsCycleSetup = !isLoading && (config == null || !config.setupCompleted || ovulationPrediction == null)

    val loggedPeriodDates = remember(snapshot.cycles, config?.periodLength) {
        WomenCycleCalendarMath.loggedPeriodDates(snapshot.cycles, config?.periodLength ?: 5)
    }
    val predictedPeriodDates = remember(prediction) {
        WomenCycleCalendarMath.predictedPeriodDates(prediction)
    }

    // Current cycle basal body temperature points
    val currentCycleTemps = remember(snapshot.ovulationLogsByDate, ovulationPrediction) {
        if (ovulationPrediction == null) {
            emptyList()
        } else {
            val start = ovulationPrediction.currentCycleStartDate
            val end = ovulationPrediction.currentCycleEndDate
            snapshot.ovulationLogsByDate.values
                .filter { it.basalTempC != null && it.date in start..end }
                .sortedBy { it.date }
        }
    }

    // Selected day's ovulation log editor state
    val savedOvulLog = snapshot.ovulationLogsByDate[selectedDateIso]
    var lhResult by remember(selectedDateIso, savedOvulLog) {
        mutableStateOf(savedOvulLog?.lhResult.orEmpty())
    }
    var tempText by remember(selectedDateIso, savedOvulLog) {
        mutableStateOf(
            savedOvulLog?.basalTempC?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') }.orEmpty()
        )
    }
    var mucusText by remember(selectedDateIso, savedOvulLog) {
        mutableStateOf(savedOvulLog?.cervicalMucusNote.orEmpty())
    }
    var noteText by remember(selectedDateIso, savedOvulLog) {
        mutableStateOf(savedOvulLog?.note.orEmpty())
    }
    var tempValidationError by remember(selectedDateIso, savedOvulLog) {
        mutableStateOf<String?>(null)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("women_ovulation_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header bar
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = WomenHealthColors.SoftLavenderTop,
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
                            .testTag("women_ovulation_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }

                    Icon3DBadge(
                        icon = Icons.Filled.Spa,
                        topColor = WomenHealthColors.SoftLavenderTop,
                        bottomColor = WomenHealthColors.SoftLavenderBottom,
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 13.dp
                    )

                    Text(
                        text = if (isArabic) "التبويض" else "Ovulation",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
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
                    CircularProgressIndicator(color = WomenHealthColors.SoftLavenderTop)
                }
            }
        } else if (needsCycleSetup) {
            // Friendly card opening Cycle Tracking setup first
            item {
                OvulationNeedsCycleSetupCard(
                    isArabic = isArabic,
                    isDark = isDark,
                    onOpenCycleSetup = onOpenCycleSetup
                )
            }
        } else {
            val ovul = ovulationPrediction!!

            // 1. Hero Card: "اليوم المتوقع للتبويض" + Today's Fertility Status
            item {
                OvulationHeroCard(
                    ovulation = ovul,
                    nextPeriodDate = prediction?.nextPeriodStartDate,
                    isArabic = isArabic,
                    isDark = isDark
                )
            }

            // 2. Optional Reminder When Fertile Window Starts
            item {
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = OvulationPalette.FertileTeal,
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
                            tint = if (isDark) OvulationPalette.FertileTeal else OvulationPalette.FertileTealDeep,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تذكير ببداية الفترة الخصبة" else "Fertile window start reminder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = if (isArabic) {
                                    "إشعار اختياري عند بداية الفترة الخصبة المتوقعة"
                                } else {
                                    "Optional notification when your estimated fertile window starts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                        Switch(
                            checked = config?.fertileReminderEnabled == true,
                            onCheckedChange = handleFertileReminderSwitch,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DawakWhite,
                                checkedTrackColor = OvulationPalette.OvulationViolet
                            ),
                            modifier = Modifier.testTag("women_ovulation_reminder_switch")
                        )
                    }
                }
            }

            // 3. Swipeable Combined Calendar (Logged Period, Predicted Period, Fertile Window, Ovulation Day, Today)
            item {
                SwipeableOvulationCalendarCard(
                    todayIso = todayIso,
                    selectedDateIso = selectedDateIso,
                    loggedPeriodDates = loggedPeriodDates,
                    predictedPeriodDates = predictedPeriodDates,
                    fertileWindowDates = ovul.fertileWindowDates,
                    ovulationDates = ovul.ovulationDates,
                    ovulationLogsByDate = snapshot.ovulationLogsByDate,
                    isArabic = isArabic,
                    isDark = isDark,
                    onSelectDate = { selectedDateIso = it }
                )
            }

            // 4. Current Cycle Basal Body Temperature Chart
            item {
                CurrentCycleBbtChartCard(
                    tempLogs = currentCycleTemps,
                    predictedOvulationDate = ovul.nextOvulationDate,
                    cycleStartDate = ovul.currentCycleStartDate,
                    isArabic = isArabic,
                    isDark = isDark
                )
            }

            // 5. Daily Ovulation Log Editor (LH test, BBT, Cervical Mucus, Free Note)
            item {
                DailyOvulationLogCard(
                    dateIso = selectedDateIso,
                    isToday = selectedDateIso == todayIso,
                    lhResult = lhResult,
                    tempText = tempText,
                    tempValidationError = tempValidationError,
                    mucusText = mucusText,
                    noteText = noteText,
                    hasExistingLog = savedOvulLog != null,
                    isSaving = isSaving,
                    isArabic = isArabic,
                    isDark = isDark,
                    onLhResultChange = { lhResult = it },
                    onTempChange = { raw ->
                        val cleaned = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 5) {
                            tempText = cleaned
                            tempValidationError = null
                        }
                    },
                    onMucusChange = { mucusText = it.take(200) },
                    onNoteChange = { noteText = it.take(500) },
                    onClearDay = {
                        lhResult = ""
                        tempText = ""
                        mucusText = ""
                        noteText = ""
                        tempValidationError = null
                        onSaveOvulationLog(selectedDateIso, "", null, "", "")
                    },
                    onSave = {
                        val parsedTemp = if (tempText.isBlank()) {
                            null
                        } else {
                            tempText.toDoubleOrNull()
                        }
                        if (tempText.isNotBlank() && (parsedTemp == null || parsedTemp !in 34.0..42.0)) {
                            tempValidationError = if (isArabic) {
                                "أدخلي درجة حرارة صالحة بين 34.0 و 42.0 °م"
                            } else {
                                "Enter a valid temperature between 34.0 and 42.0 °C"
                            }
                        } else {
                            tempValidationError = null
                            onSaveOvulationLog(
                                selectedDateIso,
                                lhResult,
                                parsedTemp,
                                mucusText,
                                noteText
                            )
                        }
                    }
                )
            }
        }

        // Persistent Ovulation Disclaimer Note
        item {
            OvulationPersistentNote(isArabic = isArabic, isDark = isDark)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun OvulationNeedsCycleSetupCard(
    isArabic: Boolean,
    isDark: Boolean,
    onOpenCycleSetup: () -> Unit
) {
    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftLavenderTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_ovulation_needs_setup_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon3DBadge(
                icon = Icons.Filled.CalendarMonth,
                topColor = WomenHealthColors.SoftLavenderTop,
                bottomColor = WomenHealthColors.SoftRoseBottom,
                size = 64.dp,
                iconSize = 30.dp,
                cornerRadius = 20.dp
            )
            Text(
                text = if (isArabic) "ابدئي بإعداد الدورة الشهرية أولاً" else "Set Up Your Cycle First",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isArabic) {
                    "تعتمد تقديرات يوم التبويض والفترة الخصبة على بيانات دورتك الشهرية. أكملي الإعداد البسيط في «الدورة الشهرية» لتظهر التوقعات تلقائيًا."
                } else {
                    "Ovulation and fertile window estimates build on your cycle data. Complete the quick setup in Cycle Tracking to get started."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = dawakSecondaryTextColor(isDark),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onOpenCycleSetup,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WomenHealthColors.SoftLavenderBottom,
                    contentColor = DawakWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("women_ovulation_open_cycle_setup_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "فتح إعداد الدورة الشهرية" else "Open Cycle Setup",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OvulationHeroCard(
    ovulation: OvulationPredictionInfo,
    nextPeriodDate: String?,
    isArabic: Boolean,
    isDark: Boolean
) {
    val gradient = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                OvulationPalette.OvulationVioletDeep.copy(alpha = 0.45f),
                DawakPrimaryBlue.copy(alpha = 0.52f)
            )
        } else {
            listOf(
                WomenHealthColors.SoftLavenderTop.copy(alpha = 0.24f),
                DawakSkyBlue.copy(alpha = 0.72f)
            )
        }
    )

    val (statusLabel, statusBg, statusBorder, statusText) = when (ovulation.todayStatus) {
        TodayFertilityStatus.OVULATION_DAY -> QuadStyle(
            label = if (isArabic) "يوم التبويض المتوقع" else "Expected ovulation day",
            bg = OvulationPalette.OvulationViolet.copy(alpha = if (isDark) 0.34f else 0.18f),
            border = OvulationPalette.OvulationViolet,
            text = if (isDark) DawakWhite else OvulationPalette.OvulationVioletDeep
        )

        TodayFertilityStatus.FERTILE_WINDOW -> QuadStyle(
            label = if (isArabic) "فترة خصبة" else "Fertile window",
            bg = OvulationPalette.FertileTeal.copy(alpha = if (isDark) 0.30f else 0.16f),
            border = OvulationPalette.FertileTeal,
            text = if (isDark) DawakWhite else OvulationPalette.FertileTealDeep
        )

        TodayFertilityStatus.OUTSIDE_FERTILE -> QuadStyle(
            label = if (isArabic) "خارج الفترة الخصبة" else "Outside fertile window",
            bg = DawakBrightBlue.copy(alpha = if (isDark) 0.22f else 0.12f),
            border = DawakBrightBlue.copy(alpha = 0.55f),
            text = if (isDark) AccentCyan else DawakPrimaryBlue
        )
    }

    val daysRemainingText = when (ovulation.daysUntilOvulation) {
        0 -> if (isArabic) "اليوم" else "Today"
        1 -> if (isArabic) "متبقي يوم واحد" else "1 day remaining"
        else -> if (isArabic) "متبقي ${ovulation.daysUntilOvulation} يوم" else "${ovulation.daysUntilOvulation} days remaining"
    }

    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftLavenderTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_ovulation_prediction_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Today's clear status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "حالة اليوم" else "Today's status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakSecondaryTextColor(isDark)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusBorder),
                    modifier = Modifier.testTag("women_ovulation_today_status")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusBorder)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusText
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isArabic) "اليوم المتوقع للتبويض" else "Expected Ovulation Day",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = WomenCycleCalendarMath.formatDisplayDate(ovulation.nextOvulationDate),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationVioletDeep
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = OvulationPalette.OvulationViolet.copy(alpha = if (isDark) 0.28f else 0.14f)
                    ) {
                        Text(
                            text = daysRemainingText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else OvulationPalette.OvulationVioletDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Fertile window & next period summary chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isArabic) "الفترة الخصبة" else "Fertile window",
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = "${WomenCycleCalendarMath.formatDisplayDate(ovulation.fertileWindowStartDate).drop(5)} — ${WomenCycleCalendarMath.formatDisplayDate(ovulation.fertileWindowEndDate).drop(5)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) OvulationPalette.FertileTeal else OvulationPalette.FertileTealDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!nextPeriodDate.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (isArabic) "الدورة القادمة" else "Next period",
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                            Text(
                                text = WomenCycleCalendarMath.formatDisplayDate(nextPeriodDate).drop(5),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class QuadStyle(
    val label: String,
    val bg: Color,
    val border: Color,
    val text: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwipeableOvulationCalendarCard(
    todayIso: String,
    selectedDateIso: String,
    loggedPeriodDates: Set<String>,
    predictedPeriodDates: Set<String>,
    fertileWindowDates: Set<String>,
    ovulationDates: Set<String>,
    ovulationLogsByDate: Map<String, WomenOvulationLogRecord>,
    isArabic: Boolean,
    isDark: Boolean,
    onSelectDate: (String) -> Unit
) {
    val pagerState = rememberPagerState(
        initialPage = OVUL_CALENDAR_CENTER,
        pageCount = { OVUL_CALENDAR_TOTAL_MONTHS }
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
            add(Calendar.MONTH, pagerState.currentPage - OVUL_CALENDAR_CENTER)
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
        accentColor = WomenHealthColors.SoftLavenderTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_ovulation_calendar_card")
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
                        .testTag("women_ovul_calendar_prev_month")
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
                        if (pagerState.currentPage < OVUL_CALENDAR_TOTAL_MONTHS - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("women_ovul_calendar_next_month")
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
                    add(Calendar.MONTH, page - OVUL_CALENDAR_CENTER)
                }
                val year = monthCal.get(Calendar.YEAR)
                val month = monthCal.get(Calendar.MONTH)
                val firstDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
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
                                    val isLoggedPeriod = iso in loggedPeriodDates
                                    val isPredictedPeriod = !isLoggedPeriod && iso in predictedPeriodDates
                                    val isOvulationDay = !isLoggedPeriod && iso in ovulationDates
                                    val isFertileDay = !isLoggedPeriod && !isOvulationDay && iso in fertileWindowDates
                                    val isToday = iso == todayIso
                                    val isSelected = iso == selectedDateIso
                                    val ovulLog = ovulationLogsByDate[iso]
                                    val hasOvulLog = ovulLog != null

                                    val bgColor = when {
                                        isLoggedPeriod -> WomenHealthColors.SoftRoseFill
                                        isOvulationDay -> OvulationPalette.OvulationViolet
                                        isFertileDay -> OvulationPalette.FertileTeal.copy(alpha = if (isDark) 0.30f else 0.20f)
                                        isPredictedPeriod -> WomenHealthColors.SoftRoseTop.copy(alpha = if (isDark) 0.25f else 0.18f)
                                        isSelected -> DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f)
                                        else -> Color.Transparent
                                    }
                                    val borderColor = when {
                                        isToday -> DawakBrightBlue
                                        isSelected -> OvulationPalette.OvulationViolet
                                        isFertileDay -> OvulationPalette.FertileTeal.copy(alpha = 0.85f)
                                        isPredictedPeriod -> WomenHealthColors.SoftRoseTop.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    }
                                    val textColor = when {
                                        isLoggedPeriod || isOvulationDay -> DawakWhite
                                        isFertileDay -> if (isDark) DawakWhite else OvulationPalette.FertileTealDeep
                                        isToday -> if (isDark) AccentCyan else DawakPrimaryBlue
                                        else -> dawakHeadingColor(isDark)
                                    }
                                    val dotColor = when {
                                        ovulLog?.lhResult == "positive" -> WomenHealthColors.SoftRoseTop
                                        isLoggedPeriod || isOvulationDay -> DawakWhite
                                        else -> OvulationPalette.OvulationViolet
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
                                                fontWeight = if (isToday || isLoggedPeriod || isOvulationDay || isSelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = textColor,
                                                fontSize = 12.sp
                                            )
                                            if (hasOvulLog) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.5.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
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

            // Legend (all 5 indicators)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OvulationLegendItem(
                    fillColor = OvulationPalette.OvulationViolet,
                    borderColor = OvulationPalette.OvulationViolet,
                    label = if (isArabic) "يوم التبويض" else "Ovulation",
                    isDark = isDark
                )
                OvulationLegendItem(
                    fillColor = OvulationPalette.FertileTeal.copy(alpha = 0.25f),
                    borderColor = OvulationPalette.FertileTeal,
                    label = if (isArabic) "فترة خصبة" else "Fertile",
                    isDark = isDark
                )
                OvulationLegendItem(
                    fillColor = WomenHealthColors.SoftRoseFill,
                    borderColor = WomenHealthColors.SoftRoseFill,
                    label = if (isArabic) "دورة مسجلة" else "Period",
                    isDark = isDark
                )
                OvulationLegendItem(
                    fillColor = WomenHealthColors.SoftRoseTop.copy(alpha = 0.22f),
                    borderColor = WomenHealthColors.SoftRoseTop,
                    label = if (isArabic) "دورة متوقعة" else "Predicted",
                    isDark = isDark
                )
                OvulationLegendItem(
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
private fun OvulationLegendItem(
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
                .border(1.4.dp, borderColor, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dawakSecondaryTextColor(isDark)
        )
    }
}

@Composable
private fun CurrentCycleBbtChartCard(
    tempLogs: List<WomenOvulationLogRecord>,
    predictedOvulationDate: String,
    cycleStartDate: String,
    isArabic: Boolean,
    isDark: Boolean
) {
    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = OvulationPalette.TempLineColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_ovulation_bbt_chart")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ShowChart,
                        contentDescription = null,
                        tint = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationVioletDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isArabic) "حرارة الجسم الأساسية (الدورة الحالية)" else "Basal Temp (Current Cycle)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val latestTemp = tempLogs.lastOrNull()?.basalTempC
                if (latestTemp != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = OvulationPalette.TempLineColor.copy(alpha = if (isDark) 0.25f else 0.14f)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f °C", latestTemp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else OvulationPalette.OvulationVioletDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (tempLogs.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isDark) DawakDarkNavy.copy(alpha = 0.45f)
                            else DawakSkyBlue.copy(alpha = 0.35f)
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeviceThermostat,
                        contentDescription = null,
                        tint = dawakSecondaryTextColor(isDark),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isArabic) {
                            "لا توجد قراءات حرارة في الدورة الحالية بعد. سجّلي درجة الحرارة الأساسية من الأسفل لظهور المنحنى."
                        } else {
                            "No basal temperature readings logged in the current cycle yet. Add a reading below to view the trend."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            } else {
                val values = tempLogs.mapNotNull { it.basalTempC }
                val rawMin = values.minOrNull() ?: 36.0
                val rawMax = values.maxOrNull() ?: 37.0
                val minY = (rawMin - 0.3).coerceAtLeast(34.0)
                val maxY = (rawMax + 0.3).coerceAtMost(42.0).let { if (it - minY < 0.6) minY + 0.6 else it }
                val midY = (minY + maxY) / 2.0

                val gridColor = if (isDark) DawakWhite.copy(alpha = 0.14f) else DawakPrimaryBlue.copy(alpha = 0.14f)
                val lineColor = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationViolet
                val fillTopColor = lineColor.copy(alpha = if (isDark) 0.32f else 0.22f)
                val pointInner = if (isDark) DawakDarkNavy else DawakWhite
                val ovulMarkerColor = WomenHealthColors.SoftRoseTop

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Y-axis labels
                    Column(
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxSize()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f°", maxY),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f°", midY),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f°", minY),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        val padH = 10.dp.toPx()
                        val padV = 10.dp.toPx()
                        val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                        val plotH = (size.height - padV * 2f).coerceAtLeast(1f)

                        // Horizontal gridlines
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = padV + plotH * frac
                            drawLine(
                                color = gridColor,
                                start = Offset(padH, y),
                                end = Offset(padH + plotW, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        }

                        val firstDate = tempLogs.first().date
                        val lastDate = tempLogs.last().date
                        val spanDays = (WomenCycleCalendarMath.daysBetween(firstDate, lastDate) ?: 0).coerceAtLeast(1)

                        fun xForDate(dateIso: String): Float {
                            if (tempLogs.size == 1) return padH + plotW / 2f
                            val dayOffset = WomenCycleCalendarMath.daysBetween(firstDate, dateIso) ?: 0
                            val fraction = (dayOffset.toFloat() / spanDays.toFloat()).coerceIn(0f, 1f)
                            return padH + plotW * fraction
                        }

                        fun yForTemp(temp: Double): Float {
                            val norm = ((temp - minY) / (maxY - minY)).toFloat().coerceIn(0f, 1f)
                            return padV + plotH * (1f - norm)
                        }

                        // Draw subtle vertical marker if predicted ovulation falls within logged date range
                        if (tempLogs.size >= 2 && predictedOvulationDate in firstDate..lastDate) {
                            val ovX = xForDate(predictedOvulationDate)
                            drawLine(
                                color = ovulMarkerColor.copy(alpha = 0.65f),
                                start = Offset(ovX, padV),
                                end = Offset(ovX, padV + plotH),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }

                        val points = tempLogs.mapNotNull { record ->
                            val t = record.basalTempC ?: return@mapNotNull null
                            Offset(xForDate(record.date), yForTemp(t))
                        }

                        if (points.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    lineTo(points[i].x, points[i].y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, padV + plotH)
                                lineTo(points.first().x, padV + plotH)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(fillTopColor, Color.Transparent),
                                    startY = padV,
                                    endY = padV + plotH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        points.forEach { pt ->
                            drawCircle(
                                color = lineColor,
                                radius = 4.5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = pointInner,
                                radius = 2.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                // Bottom date range caption
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = WomenCycleCalendarMath.formatDisplayDate(tempLogs.first().date).drop(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    Text(
                        text = if (isArabic) {
                            "${tempLogs.size} قراءة منذ ${WomenCycleCalendarMath.formatDisplayDate(cycleStartDate).drop(5)}"
                        } else {
                            "${tempLogs.size} readings since ${WomenCycleCalendarMath.formatDisplayDate(cycleStartDate).drop(5)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    if (tempLogs.size > 1) {
                        Text(
                            text = WomenCycleCalendarMath.formatDisplayDate(tempLogs.last().date).drop(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyOvulationLogCard(
    dateIso: String,
    isToday: Boolean,
    lhResult: String,
    tempText: String,
    tempValidationError: String?,
    mucusText: String,
    noteText: String,
    hasExistingLog: Boolean,
    isSaving: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onLhResultChange: (String) -> Unit,
    onTempChange: (String) -> Unit,
    onMucusChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onClearDay: () -> Unit,
    onSave: () -> Unit
) {
    val suggestions = if (isArabic) MUCUS_QUICK_SUGGESTIONS_AR else MUCUS_QUICK_SUGGESTIONS_EN

    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = WomenHealthColors.SoftLavenderTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("women_ovulation_daily_log_card")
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
                Column {
                    Text(
                        text = if (isArabic) "تسجيلات اليوم الاختيارية" else "Optional Daily Ovulation Log",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = if (isToday) {
                            if (isArabic) "اليوم • ${WomenCycleCalendarMath.formatDisplayDate(dateIso)}"
                            else "Today • ${WomenCycleCalendarMath.formatDisplayDate(dateIso)}"
                        } else {
                            WomenCycleCalendarMath.formatDisplayDate(dateIso)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationVioletDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (hasExistingLog) {
                    IconButton(
                        onClick = onClearDay,
                        enabled = !isSaving,
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("women_ovulation_clear_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = if (isArabic) "مسح سجل اليوم" else "Clear day log",
                            tint = StatusError,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 1. LH Test Result (سلبي / إيجابي)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Science,
                        contentDescription = null,
                        tint = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationVioletDeep,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "نتيجة اختبار LH (اختياري)" else "LH Test Result (optional)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isNegative = lhResult == "negative"
                    val isPositive = lhResult == "positive"

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isNegative) {
                            DawakBrightBlue.copy(alpha = if (isDark) 0.34f else 0.18f)
                        } else {
                            if (isDark) DawakDarkNavy.copy(alpha = 0.5f) else DawakSkyBlue.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = if (isNegative) 1.6.dp else 1.dp,
                            color = if (isNegative) DawakBrightBlue else dawakSecondaryTextColor(isDark).copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLhResultChange(if (isNegative) "" else "negative") }
                            .testTag("women_ovulation_lh_negative")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isNegative) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (isArabic) "سلبي" else "Negative",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isNegative) FontWeight.Bold else FontWeight.Medium,
                                color = if (isNegative) {
                                    if (isDark) DawakWhite else DawakPrimaryBlue
                                } else {
                                    dawakHeadingColor(isDark)
                                }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPositive) {
                            OvulationPalette.OvulationViolet.copy(alpha = if (isDark) 0.38f else 0.20f)
                        } else {
                            if (isDark) DawakDarkNavy.copy(alpha = 0.5f) else DawakSkyBlue.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = if (isPositive) 1.6.dp else 1.dp,
                            color = if (isPositive) OvulationPalette.OvulationViolet else dawakSecondaryTextColor(isDark).copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLhResultChange(if (isPositive) "" else "positive") }
                            .testTag("women_ovulation_lh_positive")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPositive) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationVioletDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (isArabic) "إيجابي" else "Positive",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isPositive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPositive) {
                                    if (isDark) DawakWhite else OvulationPalette.OvulationVioletDeep
                                } else {
                                    dawakHeadingColor(isDark)
                                }
                            )
                        }
                    }
                }
            }

            // 2. Basal Body Temperature (°C)
            OutlinedTextField(
                value = tempText,
                onValueChange = onTempChange,
                label = {
                    Text(
                        if (isArabic) "درجة حرارة الجسم الأساسية (°م)" else "Basal body temperature (°C)"
                    )
                },
                placeholder = { Text("36.5") },
                singleLine = true,
                isError = tempValidationError != null,
                supportingText = tempValidationError?.let { err ->
                    { Text(err, color = StatusError) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("women_ovulation_temp_input")
            )

            // 3. Cervical Mucus Note + Quick tap suggestions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mucusText,
                    onValueChange = onMucusChange,
                    label = {
                        Text(
                            if (isArabic) "ملاحظة مخاط عنق الرحم (اختياري)" else "Cervical mucus note (optional)"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("women_ovulation_mucus_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { option ->
                        val isSelected = mucusText.trim() == option
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                OvulationPalette.FertileTeal.copy(alpha = if (isDark) 0.34f else 0.18f)
                            } else {
                                if (isDark) DawakDarkNavy.copy(alpha = 0.5f) else DawakSkyBlue.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) OvulationPalette.FertileTeal else OvulationPalette.FertileTeal.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onMucusChange(if (isSelected) "" else option) }
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    if (isDark) DawakWhite else OvulationPalette.FertileTealDeep
                                } else {
                                    dawakSecondaryTextColor(isDark)
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 4. Free Note
            OutlinedTextField(
                value = noteText,
                onValueChange = onNoteChange,
                label = { Text(if (isArabic) "ملاحظة حرة (اختياري)" else "Free note (optional)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("women_ovulation_note_input")
            )

            // Save button
            Button(
                onClick = onSave,
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OvulationPalette.OvulationVioletDeep,
                    contentColor = DawakWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("women_ovulation_save_log_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = DawakWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = if (isArabic) "حفظ سجل اليوم" else "Save Daily Log",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun OvulationPersistentNote(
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
            color = WomenHealthColors.SoftLavenderTop.copy(alpha = if (isDark) 0.35f else 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("women_ovulation_persistent_note")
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
                tint = if (isDark) WomenHealthColors.SoftLavenderTop else OvulationPalette.OvulationVioletDeep,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isArabic) {
                    "هذه التقديرات ليست وسيلة لمنع الحمل ولا تشخيصًا، وقد تكون أقل دقة مع الدورات غير المنتظمة. استشيري طبيبتك"
                } else {
                    "These estimates are not a method of contraception or a diagnosis, and may be less accurate with irregular cycles. Consult your doctor."
                },
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                lineHeight = 18.sp
            )
        }
    }
}
