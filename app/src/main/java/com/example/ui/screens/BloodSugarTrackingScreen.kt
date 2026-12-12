package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BloodSugarContext
import com.example.data.local.BloodSugarEntity
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AccentRoseBottom
import com.example.ui.theme.AccentRoseTop
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlin.math.roundToInt

private enum class SugarLevel { LOW, IN_RANGE, HIGH }

private fun classifyBloodSugar(valueMgDl: Double, context: String): SugarLevel {
    if (valueMgDl < 70.0) return SugarLevel.LOW
    val upperLimit = when (context) {
        BloodSugarContext.FASTING -> 125.0
        BloodSugarContext.POST_MEAL -> 180.0
        BloodSugarContext.BEDTIME -> 140.0
        else -> 140.0
    }
    return if (valueMgDl <= upperLimit) SugarLevel.IN_RANGE else SugarLevel.HIGH
}

private fun sugarContextLabel(context: String, isArabic: Boolean): String = when (context) {
    BloodSugarContext.FASTING -> if (isArabic) "صائم" else "Fasting"
    BloodSugarContext.POST_MEAL -> if (isArabic) "بعد الأكل" else "After meal"
    BloodSugarContext.BEDTIME -> if (isArabic) "قبل النوم" else "Before sleep"
    else -> if (isArabic) "عشوائي" else "Random"
}

private fun sugarLevelLabel(level: SugarLevel, isArabic: Boolean): String = when (level) {
    SugarLevel.LOW -> if (isArabic) "منخفض" else "Low"
    SugarLevel.IN_RANGE -> if (isArabic) "في النطاق" else "In range"
    SugarLevel.HIGH -> if (isArabic) "مرتفع" else "High"
}

private fun sugarLevelColor(level: SugarLevel): Color = when (level) {
    SugarLevel.LOW -> StatusWarning
    SugarLevel.IN_RANGE -> StatusSuccess
    SugarLevel.HIGH -> StatusError
}

@Composable
fun BloodSugarTrackingScreen(
    readings: List<BloodSugarEntity>,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onAdd: (valueMgDl: Double, context: String, timestampMillis: Long, note: String) -> Unit,
    onUpdate: (BloodSugarEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(7) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingReading by remember { mutableStateOf<BloodSugarEntity?>(null) }
    var deletingReading by remember { mutableStateOf<BloodSugarEntity?>(null) }

    val nowMillis = System.currentTimeMillis()
    val cutoffMillis = nowMillis - selectedDays * 24L * 60L * 60L * 1000L
    val periodReadings = remember(readings, selectedDays) {
        readings.filter { it.timestampMillis >= cutoffMillis }
    }
    val averageValue = remember(periodReadings) {
        if (periodReadings.isEmpty()) null else periodReadings.map { it.valueMgDl }.average()
    }
    val chartPoints = remember(periodReadings) {
        periodReadings
            .sortedBy { it.timestampMillis }
            .map {
                TrackingChartPoint(
                    label = formatDayMonth(it.timestampMillis),
                    primaryValue = it.valueMgDl
                )
            }
    }

    val latestReading = readings.firstOrNull()
    val latestNeedsAttention = latestReading != null &&
        (latestReading.valueMgDl < 70.0 || latestReading.valueMgDl > 250.0)

    if (showAddDialog || editingReading != null) {
        BloodSugarEntryDialog(
            initial = editingReading,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showAddDialog = false
                editingReading = null
            },
            onSave = { value, context, ts, note ->
                val existing = editingReading
                if (existing != null) {
                    onUpdate(
                        existing.copy(
                            valueMgDl = value,
                            context = context,
                            timestampMillis = ts,
                            note = note
                        )
                    )
                } else {
                    onAdd(value, context, ts, note)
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
                    if (isArabic) "هل تريد حذف قراءة ${formatDecimalClean(target.valueMgDl)} mg/dL؟"
                    else "Delete the reading of ${formatDecimalClean(target.valueMgDl)} mg/dL?"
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
            .testTag("blood_sugar_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DailyTrackingSubHeader(
                title = if (isArabic) "السكر" else "Blood Sugar",
                icon = Icons.Filled.Bloodtype,
                topColor = AccentRoseTop,
                bottomColor = AccentRoseBottom,
                addButtonLabel = if (isArabic) "إضافة" else "Add",
                isArabic = isArabic,
                isDark = isDark,
                onBackToHub = onBackToHub,
                onAddClick = { showAddDialog = true },
                addTestTag = "sugar_add_button"
            )
        }

        if (latestNeedsAttention) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.24f else 0.12f),
                    border = BorderStroke(1.5.dp, StatusError.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sugar_attention_card")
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
                                "هذه قراءة تحتاج انتباه، تواصل مع طبيبك أو الصيدلي"
                            } else {
                                "This reading needs attention. Please contact your doctor or pharmacist."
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
                accentColor = AccentRoseTop,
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
                        firstTestTag = "sugar_range_7d",
                        secondTestTag = "sugar_range_30d"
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
                                text = averageValue?.let { "${it.roundToInt()} mg/dL" } ?: "—",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AccentRoseTop.copy(alpha = if (isDark) 0.22f else 0.12f)
                        ) {
                            Text(
                                text = if (isArabic) "${periodReadings.size} قراءة" else "${periodReadings.size} readings",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) DawakWhite else AccentRoseBottom,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    DailyTrackingLineChart(
                        points = chartPoints,
                        primaryColor = AccentRoseTop,
                        unit = "mg/dL",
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
                    icon = Icons.Filled.Bloodtype,
                    title = if (isArabic) "لا توجد قراءات بعد" else "No readings yet",
                    subtitle = if (isArabic) "اضغط على «إضافة» لتسجيل أول قراءة للسكر" else "Tap 'Add' to log your first blood sugar reading",
                    isDark = isDark
                )
            }
        } else {
            items(readings, key = { it.id }) { item ->
                val level = classifyBloodSugar(item.valueMgDl, item.context)
                val badgeColor = sugarLevelColor(level)
                val itemNeedsAttention = item.valueMgDl < 70.0 || item.valueMgDl > 250.0

                RoyalGlassCard(
                    cornerRadius = 18.dp,
                    accentColor = badgeColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sugar_item_${item.id}")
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
                                    text = "${formatDecimalClean(item.valueMgDl)} mg/dL",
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
                                        text = sugarLevelLabel(level, isArabic),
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
                                        .testTag("sugar_edit_${item.id}")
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
                                        .testTag("sugar_delete_${item.id}")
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
                            Text(
                                text = sugarContextLabel(item.context, isArabic),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = dawakBodyColor(isDark)
                            )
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

                        if (itemNeedsAttention) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusError.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "هذه قراءة تحتاج انتباه، تواصل مع طبيبك أو الصيدلي"
                                    } else {
                                        "This reading needs attention. Contact your doctor or pharmacist."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BloodSugarEntryDialog(
    initial: BloodSugarEntity?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (valueMgDl: Double, context: String, timestampMillis: Long, note: String) -> Unit
) {
    var valueText by remember(initial) {
        mutableStateOf(initial?.let { formatDecimalClean(it.valueMgDl) } ?: "")
    }
    var selectedContext by remember(initial) {
        mutableStateOf(initial?.context ?: BloodSugarContext.FASTING)
    }
    var timestampMillis by remember(initial) {
        mutableLongStateOf(initial?.timestampMillis ?: System.currentTimeMillis())
    }
    var noteText by remember(initial) {
        mutableStateOf(initial?.note ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val contexts = listOf(
        BloodSugarContext.FASTING,
        BloodSugarContext.POST_MEAL,
        BloodSugarContext.BEDTIME,
        BloodSugarContext.RANDOM
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة قراءة سكر" else "Add Blood Sugar"
                } else {
                    if (isArabic) "تعديل قراءة السكر" else "Edit Blood Sugar"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMsg = null
                    },
                    label = { Text(if (isArabic) "القيمة (mg/dL)" else "Value (mg/dL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sugar_value_input")
                )

                Text(
                    text = if (isArabic) "التوقيت" else "Context",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contexts.forEach { ctx ->
                        val selected = selectedContext == ctx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) DawakBrightBlue else if (isDark) DawakDarkNavy else DawakWhite,
                            border = BorderStroke(
                                1.dp,
                                if (selected) DawakBrightBlue else DawakBrightBlue.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedContext = ctx }
                                .testTag("sugar_ctx_$ctx")
                        ) {
                            Text(
                                text = sugarContextLabel(ctx, isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) DawakWhite else dawakHeadingColor(isDark),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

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
                        .testTag("sugar_note_input")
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
                    val parsed = valueText.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0 || parsed > 1000.0) {
                        errorMsg = if (isArabic) "أدخل قيمة صحيحة بين 1 و 1000" else "Enter a valid value between 1 and 1000"
                    } else {
                        onSave(parsed, selectedContext, timestampMillis, noteText)
                    }
                },
                modifier = Modifier.testTag("sugar_save_button")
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
