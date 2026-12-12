package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BloodPressureEntity
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AccentSkyLightBottom
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlin.math.roundToInt

private enum class BpCategory { NORMAL, ELEVATED, HIGH }

private fun classifyBloodPressure(systolic: Int, diastolic: Int): BpCategory {
    return when {
        systolic >= 130 || diastolic >= 80 -> BpCategory.HIGH
        systolic in 120..129 && diastolic < 80 -> BpCategory.ELEVATED
        else -> BpCategory.NORMAL
    }
}

private fun bpCategoryLabel(category: BpCategory, isArabic: Boolean): String = when (category) {
    BpCategory.NORMAL -> if (isArabic) "طبيعي" else "Normal"
    BpCategory.ELEVATED -> if (isArabic) "مرتفع قليلًا" else "Elevated"
    BpCategory.HIGH -> if (isArabic) "مرتفع" else "High"
}

private fun bpCategoryColor(category: BpCategory): Color = when (category) {
    BpCategory.NORMAL -> StatusSuccess
    BpCategory.ELEVATED -> StatusWarning
    BpCategory.HIGH -> StatusError
}

@Composable
fun BloodPressureTrackingScreen(
    readings: List<BloodPressureEntity>,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onAdd: (systolic: Int, diastolic: Int, pulse: Int?, timestampMillis: Long, note: String) -> Unit,
    onUpdate: (BloodPressureEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(7) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingReading by remember { mutableStateOf<BloodPressureEntity?>(null) }
    var deletingReading by remember { mutableStateOf<BloodPressureEntity?>(null) }

    val nowMillis = System.currentTimeMillis()
    val cutoffMillis = nowMillis - selectedDays * 24L * 60L * 60L * 1000L
    val periodReadings = remember(readings, selectedDays) {
        readings.filter { it.timestampMillis >= cutoffMillis }
    }

    val avgSystolic = remember(periodReadings) {
        if (periodReadings.isEmpty()) null else periodReadings.map { it.systolic }.average().roundToInt()
    }
    val avgDiastolic = remember(periodReadings) {
        if (periodReadings.isEmpty()) null else periodReadings.map { it.diastolic }.average().roundToInt()
    }
    val avgPulse = remember(periodReadings) {
        val pulses = periodReadings.mapNotNull { it.pulse }
        if (pulses.isEmpty()) null else pulses.average().roundToInt()
    }

    val chartPoints = remember(periodReadings) {
        periodReadings
            .sortedBy { it.timestampMillis }
            .map {
                TrackingChartPoint(
                    label = formatDayMonth(it.timestampMillis),
                    primaryValue = it.systolic.toDouble(),
                    secondaryValue = it.diastolic.toDouble()
                )
            }
    }

    val latestReading = readings.firstOrNull()
    val latestIsCrisis = latestReading != null &&
        (latestReading.systolic >= 180 || latestReading.diastolic >= 120)

    if (showAddDialog || editingReading != null) {
        BloodPressureEntryDialog(
            initial = editingReading,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showAddDialog = false
                editingReading = null
            },
            onSave = { sys, dia, pulse, ts, note ->
                val existing = editingReading
                if (existing != null) {
                    onUpdate(
                        existing.copy(
                            systolic = sys,
                            diastolic = dia,
                            pulse = pulse,
                            timestampMillis = ts,
                            note = note
                        )
                    )
                } else {
                    onAdd(sys, dia, pulse, ts, note)
                }
                showAddDialog = false
                editingReading = null
            }
        )
    }

    if (deletingReading != null) {
        val target = deletingReading!!
        AlertDialog(
            onDismissRequest = { deletingReading = null },
            title = { Text(if (isArabic) "حذف القراءة" else "Delete Reading", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريد حذف قراءة ${target.systolic}/${target.diastolic}؟"
                    else "Delete the reading of ${target.systolic}/${target.diastolic}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target.id)
                        deletingReading = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingReading = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("blood_pressure_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DailyTrackingSubHeader(
                title = if (isArabic) "الضغط" else "Blood Pressure",
                icon = Icons.Filled.MonitorHeart,
                topColor = AccentSkyLightTop,
                bottomColor = AccentSkyLightBottom,
                addButtonLabel = if (isArabic) "إضافة" else "Add",
                isArabic = isArabic,
                isDark = isDark,
                onBackToHub = onBackToHub,
                onAddClick = { showAddDialog = true },
                addTestTag = "bp_add_button"
            )
        }

        if (latestIsCrisis) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.28f else 0.14f),
                    border = BorderStroke(1.5.dp, StatusError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bp_crisis_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = if (isArabic) {
                                "قراءة مرتفعة جدًا، اطلب مساعدة طبية فورًا"
                            } else {
                                "Very high reading. Seek immediate medical help."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                }
            }
        }

        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = AccentSkyLightTop,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RangeToggleRow(
                        firstLabel = if (isArabic) "7 أيام" else "7 Days",
                        secondLabel = if (isArabic) "30 يوم" else "30 Days",
                        isFirstSelected = selectedDays == 7,
                        onSelectFirst = { selectedDays = 7 },
                        onSelectSecond = { selectedDays = 30 },
                        isDark = isDark,
                        firstTestTag = "bp_range_7d",
                        secondTestTag = "bp_range_30d"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "المتوسط ($selectedDays يوم)" else "Average ($selectedDays days)",
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                            Text(
                                text = if (avgSystolic != null && avgDiastolic != null) {
                                    "$avgSystolic / $avgDiastolic mmHg"
                                } else "—",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                        if (avgPulse != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AccentSkyLightTop.copy(alpha = if (isDark) 0.22f else 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = StatusError,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "$avgPulse bpm",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                }
                            }
                        }
                    }

                    DailyTrackingLineChart(
                        points = chartPoints,
                        primaryColor = DawakBrightBlue,
                        secondaryColor = AccentTurquoise,
                        primaryLegend = if (isArabic) "الانقباضي" else "Systolic",
                        secondaryLegend = if (isArabic) "الانبساطي" else "Diastolic",
                        unit = "mmHg",
                        isArabic = isArabic,
                        isDark = isDark
                    )
                }
            }
        }

        item {
            Text(
                text = if (isArabic) "السجل" else "History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (readings.isEmpty()) {
            item {
                DailyTrackingEmptyState(
                    icon = Icons.Filled.MonitorHeart,
                    title = if (isArabic) "لا توجد قراءات بعد" else "No readings yet",
                    subtitle = if (isArabic) "اضغط على «إضافة» لتسجيل أول قياس للضغط" else "Tap 'Add' to log your first blood pressure reading",
                    isDark = isDark
                )
            }
        } else {
            items(readings, key = { it.id }) { item ->
                val category = classifyBloodPressure(item.systolic, item.diastolic)
                val badgeColor = bpCategoryColor(category)
                val isCrisis = item.systolic >= 180 || item.diastolic >= 120

                RoyalGlassCard(
                    cornerRadius = 18.dp,
                    accentColor = badgeColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bp_item_${item.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${item.systolic}/${item.diastolic}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeColor.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = bpCategoryLabel(category, isArabic),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingReading = item },
                                    modifier = Modifier
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("bp_edit_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = if (isArabic) "تعديل" else "Edit",
                                        tint = DawakBrightBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingReading = item },
                                    modifier = Modifier
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("bp_delete_${item.id}")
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.pulse != null) {
                                Text(
                                    text = if (isArabic) "النبض: ${item.pulse} نبضة/د" else "Pulse: ${item.pulse} bpm",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            } else {
                                Spacer(modifier = Modifier.size(1.dp))
                            }
                            Text(
                                text = formatDateTimeShort(item.timestampMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }

                        if (item.note.isNotBlank()) {
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }

                        if (isCrisis) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusError.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "قراءة مرتفعة جدًا، اطلب مساعدة طبية فورًا"
                                    } else {
                                        "Very high reading. Seek immediate medical help."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusError,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            DailyTrackingFooterNote(
                text = if (isArabic) {
                    "هذه المتابعة لأغراض التسجيل فقط ولا تغني عن استشارة الطبيب"
                } else {
                    "This tracking is for logging purposes only and does not replace medical advice."
                },
                isDark = isDark
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BloodPressureEntryDialog(
    initial: BloodPressureEntity?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (systolic: Int, diastolic: Int, pulse: Int?, timestampMillis: Long, note: String) -> Unit
) {
    var sysText by remember(initial) { mutableStateOf(initial?.systolic?.toString() ?: "") }
    var diaText by remember(initial) { mutableStateOf(initial?.diastolic?.toString() ?: "") }
    var pulseText by remember(initial) { mutableStateOf(initial?.pulse?.toString() ?: "") }
    var timestampMillis by remember(initial) {
        mutableLongStateOf(initial?.timestampMillis ?: System.currentTimeMillis())
    }
    var noteText by remember(initial) { mutableStateOf(initial?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة قياس ضغط" else "Add Blood Pressure"
                } else {
                    if (isArabic) "تعديل قياس الضغط" else "Edit Blood Pressure"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = sysText,
                        onValueChange = {
                            sysText = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text(if (isArabic) "الانقباضي" else "Systolic") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bp_systolic_input")
                    )
                    OutlinedTextField(
                        value = diaText,
                        onValueChange = {
                            diaText = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text(if (isArabic) "الانبساطي" else "Diastolic") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bp_diastolic_input")
                    )
                }

                OutlinedTextField(
                    value = pulseText,
                    onValueChange = {
                        pulseText = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text(if (isArabic) "النبض (اختياري)" else "Pulse (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bp_pulse_input")
                )

                DailyDateTimePickerRow(
                    timestampMillis = timestampMillis,
                    includeTime = true,
                    isArabic = isArabic,
                    isDark = isDark,
                    onTimestampChange = { timestampMillis = it }
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bp_note_input")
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
                    val sys = sysText.toIntOrNull()
                    val dia = diaText.toIntOrNull()
                    val pulse = if (pulseText.isBlank()) null else pulseText.toIntOrNull()
                    when {
                        sys == null || sys !in 40..300 -> {
                            errorMsg = if (isArabic) "أدخل قيمة صحيحة للضغط الانقباضي" else "Enter a valid systolic value"
                        }
                        dia == null || dia !in 20..200 -> {
                            errorMsg = if (isArabic) "أدخل قيمة صحيحة للضغط الانبساطي" else "Enter a valid diastolic value"
                        }
                        pulse != null && pulse !in 25..250 -> {
                            errorMsg = if (isArabic) "أدخل قيمة صحيحة للنبض" else "Enter a valid pulse value"
                        }
                        else -> onSave(sys, dia, pulse, timestampMillis, noteText)
                    }
                },
                modifier = Modifier.testTag("bp_save_button")
            ) {
                Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
