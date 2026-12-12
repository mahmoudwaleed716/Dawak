package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.womenhealth.PregnancyAppointmentRecord
import com.example.data.womenhealth.PregnancyKickSessionRecord
import com.example.data.womenhealth.PregnancyMath
import com.example.data.womenhealth.PregnancySymptomRecord
import com.example.data.womenhealth.PregnancyWeightRecord
import com.example.data.womenhealth.WomenCycleCalendarMath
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
internal fun PregnancyIsoDatePickerRow(
    isoDate: String,
    label: String,
    isArabic: Boolean,
    isDark: Boolean,
    onDatePicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, WomenHealthColors.SoftPeriwinkleTop.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                val cal = WomenCycleCalendarMath.isoDateToCalendar(isoDate) ?: Calendar.getInstance()
                DatePickerDialog(
                    context,
                    { _, y, m, d ->
                        onDatePicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark)
                )
                Text(
                    text = if (isoDate.isNotBlank()) WomenCycleCalendarMath.formatDisplayDate(isoDate)
                    else if (isArabic) "اختاري التاريخ" else "Select date",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            }
            Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = null,
                tint = if (isDark) WomenHealthColors.SoftPeriwinkleTop else DawakPrimaryBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun PregnancyTimePickerRow(
    time24: String,
    label: String,
    isDark: Boolean,
    onTimePicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, WomenHealthColors.SoftPeriwinkleTop.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                val hour = time24.take(2).toIntOrNull()?.coerceIn(0, 23) ?: 10
                val minute = time24.drop(3).take(2).toIntOrNull()?.coerceIn(0, 59) ?: 0
                TimePickerDialog(
                    context,
                    { _, h, m ->
                        onTimePicked(String.format(Locale.US, "%02d:%02d", h, m))
                    },
                    hour,
                    minute,
                    true
                ).show()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark)
                )
                Text(
                    text = time24,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            }
            Icon(
                imageVector = Icons.Filled.AccessTime,
                contentDescription = null,
                tint = if (isDark) WomenHealthColors.SoftPeriwinkleTop else DawakPrimaryBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ==================== 1. Appointments Section & Dialog ====================

@Composable
internal fun PregnancyAppointmentCardItem(
    appt: PregnancyAppointmentRecord,
    isUpcoming: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    RoyalGlassCard(
        cornerRadius = 18.dp,
        accentColor = if (isUpcoming) WomenHealthColors.SoftPeriwinkleTop else DawakBrightBlue,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pregnancy_appt_item_${appt.id}")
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
                    Text(
                        text = appt.doctorOrPlace,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (isUpcoming) WomenHealthColors.SoftPeriwinkleTop else DawakBrightBlue)
                                .copy(alpha = if (isDark) 0.24f else 0.14f)
                        ) {
                            Text(
                                text = "${WomenCycleCalendarMath.formatDisplayDate(appt.date)} • ${appt.time}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) DawakWhite else DawakPrimaryBlue,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        if (isUpcoming) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = if (isArabic) "تذكير قبل الموعد بيوم" else "Day-before reminder",
                                tint = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("pregnancy_appt_edit_${appt.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isArabic) "تعديل" else "Edit",
                            tint = DawakBrightBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("pregnancy_appt_delete_${appt.id}")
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

            if (appt.note.isNotBlank()) {
                Text(
                    text = appt.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakBodyColor(isDark)
                )
            }
        }
    }
}

@Composable
internal fun PregnancyAppointmentDialog(
    initial: PregnancyAppointmentRecord?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (date: String, time: String, doctorOrPlace: String, note: String) -> Unit
) {
    var dateIso by remember(initial) {
        mutableStateOf(initial?.date?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) } ?: WomenCycleCalendarMath.todayIsoDate())
    }
    var time24 by remember(initial) {
        mutableStateOf(initial?.time?.takeIf { PregnancyMath.isValidTime24h(it) } ?: "10:00")
    }
    var place by remember(initial) { mutableStateOf(initial?.doctorOrPlace.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة موعد متابعة" else "Add Checkup"
                } else {
                    if (isArabic) "تعديل موعد المتابعة" else "Edit Checkup"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PregnancyIsoDatePickerRow(
                    isoDate = dateIso,
                    label = if (isArabic) "التاريخ" else "Date",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = { dateIso = it }
                )
                PregnancyTimePickerRow(
                    time24 = time24,
                    label = if (isArabic) "الوقت" else "Time",
                    isDark = isDark,
                    onTimePicked = { time24 = it }
                )
                OutlinedTextField(
                    value = place,
                    onValueChange = {
                        place = it.take(150)
                        errorText = null
                    },
                    label = { Text(if (isArabic) "الطبيبة / المكان" else "Doctor / Place") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it, color = StatusError) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(400) },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isArabic) "سيتم جدولة إشعار محلي قبل الموعد بيوم تلقائيًا."
                    else "A local reminder notification will be scheduled the day before.",
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (place.trim().isEmpty()) {
                        errorText = if (isArabic) "أدخلي اسم الطبيبة أو المكان" else "Please enter doctor or place"
                    } else {
                        onSave(dateIso, time24, place.trim(), note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DawakPrimaryBlue)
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

// ==================== 2. Weight Chart + Weight/Symptom Dialogs ====================

@Composable
internal fun PregnancyWeightChartCard(
    weights: List<PregnancyWeightRecord>,
    isArabic: Boolean,
    isDark: Boolean
) {
    val chronological = remember(weights) { weights.sortedBy { it.date } }

    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = WomenHealthColors.SoftRoseTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pregnancy_weight_chart")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ShowChart,
                        contentDescription = null,
                        tint = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isArabic) "منحنى الوزن" else "Weight Chart",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }

                val latest = chronological.lastOrNull()
                if (latest != null) {
                    val delta = if (chronological.size >= 2) {
                        latest.weightKg - chronological.first().weightKg
                    } else null
                    val badgeText = if (delta != null) {
                        val sign = if (delta >= 0) "+" else ""
                        String.format(Locale.US, "%.1f kg (%s%.1f)", latest.weightKg, sign, delta)
                    } else {
                        String.format(Locale.US, "%.1f kg", latest.weightKg)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WomenHealthColors.SoftRoseTop.copy(alpha = if (isDark) 0.24f else 0.14f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else WomenHealthColors.SoftRoseBottom,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (chronological.isEmpty()) {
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
                        imageVector = Icons.Filled.MonitorWeight,
                        contentDescription = null,
                        tint = dawakSecondaryTextColor(isDark),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isArabic) "سجّلي قياسات الوزن ليظهر المنحنى هنا"
                        else "Log weight entries to display your chart here",
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            } else {
                val rawMin = chronological.minOf { it.weightKg }
                val rawMax = chronological.maxOf { it.weightKg }
                val minY = (rawMin - 1.0).coerceAtLeast(10.0)
                val maxY = (rawMax + 1.0).let { if (it - minY < 2.0) minY + 2.0 else it }
                val midY = (minY + maxY) / 2.0

                val gridColor = if (isDark) DawakWhite.copy(alpha = 0.14f) else DawakPrimaryBlue.copy(alpha = 0.14f)
                val lineColor = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom
                val fillTop = lineColor.copy(alpha = if (isDark) 0.32f else 0.20f)
                val pointInner = if (isDark) DawakDarkNavy else DawakWhite

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxSize()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(String.format(Locale.US, "%.1f", maxY), fontSize = 10.sp, color = dawakSecondaryTextColor(isDark))
                        Text(String.format(Locale.US, "%.1f", midY), fontSize = 10.sp, color = dawakSecondaryTextColor(isDark))
                        Text(String.format(Locale.US, "%.1f", minY), fontSize = 10.sp, color = dawakSecondaryTextColor(isDark))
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

                        val firstDate = chronological.first().date
                        val lastDate = chronological.last().date
                        val spanDays = (WomenCycleCalendarMath.daysBetween(firstDate, lastDate) ?: 0).coerceAtLeast(1)

                        val points = chronological.mapIndexed { idx, rec ->
                            val x = if (chronological.size == 1) {
                                padH + plotW / 2f
                            } else {
                                val offset = WomenCycleCalendarMath.daysBetween(firstDate, rec.date) ?: idx
                                val frac = (offset.toFloat() / spanDays.toFloat()).coerceIn(0f, 1f)
                                padH + plotW * frac
                            }
                            val norm = ((rec.weightKg - minY) / (maxY - minY)).toFloat().coerceIn(0f, 1f)
                            val y = padV + plotH * (1f - norm)
                            Offset(x, y)
                        }

                        if (points.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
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
                                    colors = listOf(fillTop, Color.Transparent),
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
                            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
                            drawCircle(color = pointInner, radius = 2.dp.toPx(), center = pt)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = WomenCycleCalendarMath.formatDisplayDate(chronological.first().date).drop(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    if (chronological.size > 1) {
                        Text(
                            text = WomenCycleCalendarMath.formatDisplayDate(chronological.last().date).drop(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PregnancyWeightDialog(
    initial: PregnancyWeightRecord?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (date: String, weightKg: Double, note: String) -> Unit
) {
    var dateIso by remember(initial) {
        mutableStateOf(initial?.date?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) } ?: WomenCycleCalendarMath.todayIsoDate())
    }
    var weightText by remember(initial) {
        mutableStateOf(initial?.weightKg?.let { String.format(Locale.US, "%.1f", it) }.orEmpty())
    }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة قياس وزن" else "Add Weight Entry"
                } else {
                    if (isArabic) "تعديل قياس الوزن" else "Edit Weight Entry"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PregnancyIsoDatePickerRow(
                    isoDate = dateIso,
                    label = if (isArabic) "التاريخ" else "Date",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = { dateIso = it }
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { raw ->
                        val cleaned = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) {
                            weightText = cleaned
                            errorText = null
                        }
                    },
                    label = { Text(if (isArabic) "الوزن (كجم)" else "Weight (kg)") },
                    placeholder = { Text("65.0") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it, color = StatusError) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kg = weightText.toDoubleOrNull()
                    if (kg == null || kg !in 20.0..300.0) {
                        errorText = if (isArabic) "أدخلي وزنًا صالحًا (20 – 300 كجم)"
                        else "Enter a valid weight (20 – 300 kg)"
                    } else {
                        onSave(dateIso, kg, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WomenHealthColors.SoftRoseBottom)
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
internal fun PregnancySymptomDialog(
    initial: PregnancySymptomRecord?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (date: String, note: String) -> Unit
) {
    var dateIso by remember(initial) {
        mutableStateOf(initial?.date?.takeIf { WomenCycleCalendarMath.isValidIsoDate(it) } ?: WomenCycleCalendarMath.todayIsoDate())
    }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة ملاحظة أعراض" else "Add Symptom Note"
                } else {
                    if (isArabic) "تعديل ملاحظة الأعراض" else "Edit Symptom Note"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PregnancyIsoDatePickerRow(
                    isoDate = dateIso,
                    label = if (isArabic) "التاريخ" else "Date",
                    isArabic = isArabic,
                    isDark = isDark,
                    onDatePicked = { dateIso = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it.take(500)
                        errorText = null
                    },
                    label = { Text(if (isArabic) "ملاحظة الأعراض" else "Symptom note") },
                    minLines = 3,
                    maxLines = 5,
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it, color = StatusError) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (note.trim().isEmpty()) {
                        errorText = if (isArabic) "اكتبي ملاحظتك أولاً" else "Please enter a note"
                    } else {
                        onSave(dateIso, note.trim())
                    }
                },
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

// ==================== 3. Kick Counter Live Session Card & History Item ====================

@Composable
internal fun PregnancyKickCounterCard(
    isSaving: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onSaveSession: (dateIso: String, startedAtMillis: Long, durationSeconds: Int, kickCount: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var isRunning by remember { mutableStateOf(false) }
    var startedAtMillis by remember { mutableLongStateOf(0L) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var kickCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning, startedAtMillis) {
        while (isRunning && startedAtMillis > 0L) {
            elapsedSeconds = ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
            delay(1000L)
        }
    }

    val kickInteraction = remember { MutableInteractionSource() }
    val isPressed by kickInteraction.collectIsPressedAsState()
    val kickScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "kickBtnScale"
    )

    RoyalGlassCard(
        cornerRadius = 24.dp,
        accentColor = WomenHealthColors.SoftPeriwinkleTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pregnancy_kick_counter_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isArabic) "عداد حركة الجنين" else "Kick Counter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )

            // Timer + Counter readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakSkyBlue.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isArabic) "الوقت" else "Timer",
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = PregnancyMath.formatDurationMmSs(elapsedSeconds),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) AccentCyan else DawakPrimaryBlue
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakSkyBlue.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isArabic) "عدد الحركات" else "Kicks",
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = kickCount.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom
                        )
                    }
                }
            }

            // Large circular "+1 Kick" tap target
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = kickScale
                        scaleY = kickScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                WomenHealthColors.SoftRoseTop,
                                WomenHealthColors.SoftPeriwinkleBottom
                            )
                        )
                    )
                    .clickable(
                        interactionSource = kickInteraction,
                        indication = null,
                        enabled = !isSaving
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (!isRunning) {
                            if (startedAtMillis == 0L) {
                                startedAtMillis = System.currentTimeMillis()
                            }
                            isRunning = true
                        }
                        if (kickCount < 500) {
                            kickCount += 1
                        }
                    }
                    .testTag("pregnancy_kick_tap_button"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (isArabic) "+1 حركة" else "+1 Kick",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DawakWhite
                    )
                }
            }

            // Controls: Start / Stop & Save / Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isRunning && startedAtMillis == 0L) {
                    Button(
                        onClick = {
                            startedAtMillis = System.currentTimeMillis()
                            elapsedSeconds = 0
                            kickCount = 0
                            isRunning = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DawakPrimaryBlue),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pregnancy_kick_start_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "بدء الجلسة" else "Start Session",
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            val finalDuration = if (isRunning && startedAtMillis > 0L) {
                                ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(elapsedSeconds)
                            } else {
                                elapsedSeconds
                            }
                            val startTs = if (startedAtMillis > 0L) startedAtMillis else System.currentTimeMillis()
                            val dateIso = WomenCycleCalendarMath.millisToIsoDate(startTs)
                            isRunning = false
                            onSaveSession(dateIso, startTs, finalDuration, kickCount)
                            startedAtMillis = 0L
                            elapsedSeconds = 0
                            kickCount = 0
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WomenHealthColors.SoftRoseBottom),
                        modifier = Modifier
                            .weight(1.2f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pregnancy_kick_stop_save_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "إيقاف وحفظ" else "Stop & Save",
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            startedAtMillis = 0L
                            elapsedSeconds = 0
                            kickCount = 0
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pregnancy_kick_reset_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = if (isArabic) "إلغاء" else "Reset", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PregnancyKickHistoryItem(
    session: PregnancyKickSessionRecord,
    isArabic: Boolean,
    isDark: Boolean,
    onDelete: () -> Unit
) {
    val startTimeFormatted = remember(session.startedAtMillis) {
        if (session.startedAtMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.US).format(Date(session.startedAtMillis))
        } else ""
    }

    RoyalGlassCard(
        cornerRadius = 16.dp,
        accentColor = WomenHealthColors.SoftPeriwinkleTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pregnancy_kick_item_${session.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (startTimeFormatted.isNotBlank()) {
                        "${WomenCycleCalendarMath.formatDisplayDate(session.date)} • $startTimeFormatted"
                    } else {
                        WomenCycleCalendarMath.formatDisplayDate(session.date)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WomenHealthColors.SoftRoseTop.copy(alpha = if (isDark) 0.24f else 0.14f)
                    ) {
                        Text(
                            text = if (isArabic) "${session.kickCount} حركة" else "${session.kickCount} kicks",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) DawakWhite else WomenHealthColors.SoftRoseBottom,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DawakBrightBlue.copy(alpha = if (isDark) 0.24f else 0.14f)
                    ) {
                        Text(
                            text = if (isArabic) "المدة: ${PregnancyMath.formatDurationMmSs(session.durationSeconds)}"
                            else "Duration: ${PregnancyMath.formatDurationMmSs(session.durationSeconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) AccentCyan else DawakPrimaryBlue,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("pregnancy_kick_delete_${session.id}")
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
}
