package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import com.example.i18n.Strings
import com.example.ui.MyHealthUiState
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.DoseSchedulerEngine
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DoseScheduleScreen(
    healthState: MyHealthUiState,
    language: AppLanguage,
    strings: Strings,
    onMarkDoseTaken: (DoseLogEntity) -> Unit,
    onLogAsNeededTaken: (MedicationEntity) -> Unit,
    onSkipDose: (DoseLogEntity) -> Unit,
    onSnoozeDose: (DoseLogEntity, Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val reducedMotion = rememberPrefersReducedMotion()
    val now = System.currentTimeMillis()
    val todayStr = remember(now / 60_000L) { DoseSchedulerEngine.todayDateStr(now) }
    var selectedDate by remember { mutableStateOf(todayStr) }
    var snoozeTargetLog by remember { mutableStateOf<DoseLogEntity?>(null) }

    val dateStrip = remember(todayStr) {
        val labelSdf = SimpleDateFormat("EEE", if (isArabic) Locale("ar") else Locale.ENGLISH)
        val numSdf = SimpleDateFormat("dd", Locale.US)
        (-3..3).map { offset ->
            val dayMs = DoseSchedulerEngine.addDaysToDateMillis(now, offset)
            val dateKey = DoseSchedulerEngine.formatDateYyyyMmDd(dayMs)
            Triple(dateKey, labelSdf.format(dayMs), numSdf.format(dayMs))
        }
    }

    val medsById = remember(healthState.medications) {
        healthState.medications.associateBy { it.id }
    }
    val graceMinutes = healthState.healthSettings?.missedGraceMinutes ?: 120

    val selectedDayLogs = remember(healthState.doseLogs, selectedDate) {
        healthState.doseLogs
            .filter { it.scheduledDate == selectedDate }
            .sortedBy { it.scheduledTime }
    }

    val prnMeds = remember(healthState.medications) {
        healthState.medications.filter {
            it.status == MedStatus.ACTIVE && it.frequencyType == MedFrequency.AS_NEEDED
        }
    }

    if (snoozeTargetLog != null) {
        val log = snoozeTargetLog!!
        AlertDialog(
            onDismissRequest = { snoozeTargetLog = null },
            title = { Text(strings.snoozeAction, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 30, 60).forEach { mins ->
                        OutlinedButton(
                            onClick = {
                                snoozeTargetLog = null
                                onSnoozeDose(log, mins)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = if (isArabic) "$mins دقيقة" else "$mins minutes",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { snoozeTargetLog = null }) { Text(strings.cancel) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dose_schedule_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 7-Day Adherence Chart Card
        item {
            val weekly = healthState.weeklyAdherence
            RoyalGlassCard(
                cornerRadius = 22.dp,
                isHighlighted = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.weeklyAdherenceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${weekly.overallPercent}%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusSuccess
                            )
                        }
                    }
                    // 7-Bar Mini Chart
                    val barTrack = if (isDark) DawakWhite.copy(alpha = 0.12f) else DawakSkyBlue
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                    ) {
                        val days = weekly.days
                        if (days.isNotEmpty()) {
                            val slotWidth = size.width / days.size
                            val barWidth = (slotWidth * 0.44f).coerceAtMost(24.dp.toPx())
                            days.forEachIndexed { idx, pt ->
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = barTrack,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                                val fillH = (size.height * (pt.percent / 100f)).coerceAtLeast(if (pt.scheduledCount > 0) 4.dp.toPx() else 0f)
                                if (fillH > 0f) {
                                    val barColor = when {
                                        pt.percent >= 80 -> StatusSuccess
                                        pt.percent >= 50 -> StatusWarning
                                        else -> DawakBrightBlue
                                    }
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, size.height - fillH),
                                        size = Size(barWidth, fillH),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekly.days.forEach { pt ->
                            Text(
                                text = shortIsoDayLabel(pt.isoDayOfWeek, isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Day Selector Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dateStrip, key = { it.first }) { (dateKey, dayName, dayNum) ->
                    val selected = dateKey == selectedDate
                    val isToday = dateKey == todayStr
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) DawakBrightBlue else if (isDark) DawakDarkNavy.copy(alpha = 0.72f) else DawakWhite,
                        border = BorderStroke(
                            1.2.dp,
                            when {
                                selected -> DawakBrightBlue
                                isToday -> StatusSuccess
                                isDark -> DawakTokens.DarkGlassBorder
                                else -> DawakTokens.LightGlassBorder
                            }
                        ),
                        modifier = Modifier
                            .width(64.dp)
                            .defaultMinSize(minHeight = 68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedDate = dateKey }
                            .testTag("schedule_day_$dateKey")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) DawakWhite else dawakSecondaryTextColor(isDark),
                                maxLines = 1
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = dayNum,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) DawakWhite else dawakHeadingColor(isDark)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedDayLogs.isEmpty()) {
            item {
                RoyalGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = DawakBrightBlue, modifier = Modifier.size(34.dp))
                        Text(
                            text = strings.noScheduleDosesToday,
                            style = MaterialTheme.typography.bodyLarge,
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val grouped = selectedDayLogs.groupBy { periodBucket(it.scheduledTime) }
            val periods = listOf(
                0 to strings.todayPeriodMorning,
                1 to strings.todayPeriodNoon,
                2 to strings.todayPeriodEvening,
                3 to strings.todayPeriodNight
            )
            periods.forEach { (bucket, periodTitle) ->
                val list = grouped[bucket].orEmpty()
                if (list.isNotEmpty()) {
                    item(key = "period_$bucket") {
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                    items(list, key = { it.id }) { log ->
                        val med = medsById[log.medicationId]
                        if (med != null) {
                            val effStatus = DoseSchedulerEngine.effectiveStatus(log, now, graceMinutes)
                            DoseTimelineCard(
                                log = log,
                                med = med,
                                effectiveStatus = effStatus,
                                isArabic = isArabic,
                                isDark = isDark,
                                strings = strings,
                                reducedMotion = reducedMotion,
                                onTaken = { onMarkDoseTaken(log) },
                                onSkip = { onSkipDose(log) },
                                onSnooze = { snoozeTargetLog = log }
                            )
                        }
                    }
                }
            }
        }

        // As-needed (PRN) quick log section
        if (prnMeds.isNotEmpty()) {
            item {
                Text(
                    text = strings.freqAsNeeded,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            }
            items(prnMeds, key = { "prn_${it.id}" }) { med ->
                RoyalGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Medication, contentDescription = null, tint = DawakBrightBlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = "${DoseSchedulerEngine.formatDoseQuantity(med.doseAmount)} ${
                                    DoseSchedulerEngine.doseUnitLabel(med.doseUnit, isArabic)
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                        Button(
                            onClick = { onLogAsNeededTaken(med) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(strings.logAsNeededDose, color = DawakWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoseTimelineCard(
    log: DoseLogEntity,
    med: MedicationEntity,
    effectiveStatus: String,
    isArabic: Boolean,
    isDark: Boolean,
    strings: Strings,
    reducedMotion: Boolean,
    onTaken: () -> Unit,
    onSkip: () -> Unit,
    onSnooze: () -> Unit
) {
    val isTaken = effectiveStatus == DoseStatus.TAKEN
    val pulseScale by animateFloatAsState(
        targetValue = if (isTaken && !reducedMotion) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "doseTakenPulse_${log.id}"
    )

    val (statusLabel, statusColor) = when (effectiveStatus) {
        DoseStatus.TAKEN -> strings.statusDoseTaken to StatusSuccess
        DoseStatus.MISSED -> strings.statusMissed to StatusError
        DoseStatus.SKIPPED -> strings.statusSkipped to dawakSecondaryTextColor(isDark)
        DoseStatus.SNOOZED -> strings.statusSnoozed to StatusWarning
        else -> strings.statusUpcoming to DawakBrightBlue
    }

    RoyalGlassCard(
        cornerRadius = 20.dp,
        accentColor = statusColor,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .testTag("dose_timeline_card_${log.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = log.scheduledTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DawakBrightBlue
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = listOf(med.name, med.strength).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )

            Text(
                text = "${DoseSchedulerEngine.formatDoseQuantity(med.doseAmount)} ${
                    DoseSchedulerEngine.doseUnitLabel(med.doseUnit, isArabic)
                } • ${mealRelationText(med.mealRelation, strings)}",
                style = MaterialTheme.typography.bodyLarge,
                color = dawakSecondaryTextColor(isDark)
            )

            if (effectiveStatus == DoseStatus.UPCOMING || effectiveStatus == DoseStatus.SNOOZED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTaken,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.takenAction, color = DawakWhite, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.snoozeAction, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.skipAction, modifier = Modifier.size(18.dp))
                    }
                }
            } else if (effectiveStatus == DoseStatus.MISSED || effectiveStatus == DoseStatus.SKIPPED) {
                OutlinedButton(
                    onClick = onTaken,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.markPastTakenAction, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun periodBucket(hhmm: String): Int {
    val hour = hhmm.split(":").firstOrNull()?.toIntOrNull() ?: 8
    return when {
        hour in 5..11 -> 0
        hour in 12..16 -> 1
        hour in 17..20 -> 2
        else -> 3
    }
}

private fun shortIsoDayLabel(isoDay: Int, isArabic: Boolean): String = if (isArabic) {
    when (isoDay) {
        1 -> "إث"
        2 -> "ثل"
        3 -> "أر"
        4 -> "خم"
        5 -> "جم"
        6 -> "سب"
        else -> "أح"
    }
} else {
    when (isoDay) {
        1 -> "M"
        2 -> "T"
        3 -> "W"
        4 -> "T"
        5 -> "F"
        6 -> "S"
        else -> "S"
    }
}
