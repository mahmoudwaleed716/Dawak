package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.MonitorWeight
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyTrackingPrefsEntity
import com.example.data.local.WeightEntryEntity
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class BmiCategory { UNDERWEIGHT, NORMAL, OVERWEIGHT, OBESITY }

private fun classifyBmi(bmi: Double): BmiCategory = when {
    bmi < 18.5 -> BmiCategory.UNDERWEIGHT
    bmi < 25.0 -> BmiCategory.NORMAL
    bmi < 30.0 -> BmiCategory.OVERWEIGHT
    else -> BmiCategory.OBESITY
}

private fun bmiCategoryLabel(category: BmiCategory, isArabic: Boolean): String = when (category) {
    BmiCategory.UNDERWEIGHT -> if (isArabic) "أقل من المعدل" else "Underweight"
    BmiCategory.NORMAL -> if (isArabic) "طبيعي" else "Normal"
    BmiCategory.OVERWEIGHT -> if (isArabic) "زيادة وزن" else "Overweight"
    BmiCategory.OBESITY -> if (isArabic) "سمنة" else "Obesity"
}

private fun bmiCategoryColor(category: BmiCategory): Color = when (category) {
    BmiCategory.UNDERWEIGHT -> AccentCyan
    BmiCategory.NORMAL -> StatusSuccess
    BmiCategory.OVERWEIGHT -> StatusWarning
    BmiCategory.OBESITY -> StatusError
}

private fun formatSignedDelta(delta: Double, unit: String): String {
    val sign = when {
        delta > 0.04 -> "+"
        delta < -0.04 -> "-"
        else -> ""
    }
    val absFormatted = formatDecimalClean(abs(delta))
    return "$sign$absFormatted $unit"
}

@Composable
fun WeightTrackingScreen(
    entries: List<WeightEntryEntity>,
    prefs: DailyTrackingPrefsEntity?,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onAddWeight: (weightKg: Double, dateMillis: Long, note: String) -> Unit,
    onUpdateWeight: (WeightEntryEntity) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onSaveHeightCm: (Double?) -> Unit,
    onSaveGoalWeightKg: (Double?) -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(30) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WeightEntryEntity?>(null) }
    var deletingEntry by remember { mutableStateOf<WeightEntryEntity?>(null) }
    var showHeightDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val unitKg = if (isArabic) "كجم" else "kg"
    val unitCm = if (isArabic) "سم" else "cm"

    val chronological = remember(entries) {
        entries.sortedWith(compareBy<WeightEntryEntity> { it.dateMillis }.thenBy { it.id })
    }
    val latestEntry = chronological.lastOrNull()
    val previousEntry = if (chronological.size >= 2) chronological[chronological.size - 2] else null
    val firstEntry = chronological.firstOrNull()

    val changeFromPrevious = if (latestEntry != null && previousEntry != null) {
        latestEntry.weightKg - previousEntry.weightKg
    } else null
    val changeFromFirst = if (latestEntry != null && firstEntry != null && chronological.size >= 2) {
        latestEntry.weightKg - firstEntry.weightKg
    } else null

    val heightCm = prefs?.heightCm
    val goalWeightKg = prefs?.goalWeightKg

    val bmiValue = remember(latestEntry, heightCm) {
        if (latestEntry != null && heightCm != null && heightCm > 0.0) {
            val hMeters = heightCm / 100.0
            latestEntry.weightKg / (hMeters * hMeters)
        } else null
    }

    val nowMillis = System.currentTimeMillis()
    val cutoffMillis = nowMillis - selectedDays * 24L * 60L * 60L * 1000L
    val periodEntries = remember(chronological, selectedDays) {
        chronological.filter { it.dateMillis >= cutoffMillis }
    }
    val chartPoints = remember(periodEntries) {
        periodEntries.map {
            TrackingChartPoint(
                label = formatDayMonth(it.dateMillis),
                primaryValue = it.weightKg
            )
        }
    }

    if (showAddDialog || editingEntry != null) {
        WeightEntryDialog(
            initial = editingEntry,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showAddDialog = false
                editingEntry = null
            },
            onSave = { weightKg, dateMillis, note ->
                val existing = editingEntry
                if (existing != null) {
                    onUpdateWeight(
                        existing.copy(
                            weightKg = weightKg,
                            dateMillis = dateMillis,
                            note = note
                        )
                    )
                } else {
                    onAddWeight(weightKg, dateMillis, note)
                }
                showAddDialog = false
                editingEntry = null
            }
        )
    }

    if (deletingEntry != null) {
        val target = deletingEntry!!
        AlertDialog(
            onDismissRequest = { deletingEntry = null },
            title = { Text(if (isArabic) "حذف القراءة" else "Delete Entry", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريد حذف قراءة الوزن ${formatDecimalClean(target.weightKg)} $unitKg؟"
                    else "Delete the weight entry of ${formatDecimalClean(target.weightKg)} $unitKg?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWeight(target.id)
                        deletingEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isArabic) "حذف" else "Delete", color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEntry = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (showHeightDialog) {
        SingleNumberPrefDialog(
            title = if (isArabic) "الطول (سم)" else "Height (cm)",
            label = if (isArabic) "الطول بالسنتيمتر" else "Height in cm",
            initialValue = heightCm,
            minVal = 50.0,
            maxVal = 260.0,
            errorText = if (isArabic) "أدخل طولًا صحيحًا بين 50 و 260 سم" else "Enter a valid height between 50 and 260 cm",
            allowClear = heightCm != null,
            isArabic = isArabic,
            inputTestTag = "weight_height_input",
            saveTestTag = "weight_height_save_button",
            onDismiss = { showHeightDialog = false },
            onSave = { value ->
                onSaveHeightCm(value)
                showHeightDialog = false
            }
        )
    }

    if (showGoalDialog) {
        SingleNumberPrefDialog(
            title = if (isArabic) "الوزن المستهدف (اختياري)" else "Goal Weight (optional)",
            label = if (isArabic) "الوزن المستهدف ($unitKg)" else "Goal weight ($unitKg)",
            initialValue = goalWeightKg,
            minVal = 15.0,
            maxVal = 350.0,
            errorText = if (isArabic) "أدخل وزنًا صحيحًا بين 15 و 350 كجم" else "Enter a valid weight between 15 and 350 kg",
            allowClear = goalWeightKg != null,
            isArabic = isArabic,
            inputTestTag = "weight_goal_input",
            saveTestTag = "weight_goal_save_button",
            onDismiss = { showGoalDialog = false },
            onSave = { value ->
                onSaveGoalWeightKg(value)
                showGoalDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("weight_tracking_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DailyTrackingSubHeader(
                title = if (isArabic) "الوزن" else "Weight",
                icon = Icons.Filled.MonitorWeight,
                topColor = AccentTurquoise,
                bottomColor = AccentTealDeep,
                addButtonLabel = if (isArabic) "إضافة" else "Add",
                isArabic = isArabic,
                isDark = isDark,
                onBackToHub = onBackToHub,
                onAddClick = { showAddDialog = true },
                addTestTag = "weight_add_button"
            )
        }

        // Latest Weight + Changes + BMI Card
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = AccentTurquoise,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isArabic) "آخر وزن مسجّل" else "Latest Weight",
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                            Text(
                                text = latestEntry?.let { "${formatDecimalClean(it.weightKg)} $unitKg" } ?: "—",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                modifier = Modifier.testTag("weight_latest_value")
                            )
                            if (latestEntry != null) {
                                Text(
                                    text = formatDateShort(latestEntry.dateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }

                        // Height badge / button
                        Surface(
                            onClick = { showHeightDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("weight_height_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Height,
                                    contentDescription = if (isArabic) "الطول" else "Height",
                                    tint = if (isDark) AccentTurquoise else AccentTealDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = heightCm?.let {
                                        "${formatDecimalClean(it)} $unitCm"
                                    } ?: if (isArabic) "إدخال الطول" else "Set height",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dawakHeadingColor(isDark)
                                )
                            }
                        }
                    }

                    // Changes Row (Since previous & Since first)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WeightMetricPill(
                            label = if (isArabic) "من القراءة السابقة" else "Since previous",
                            value = changeFromPrevious?.let { formatSignedDelta(it, unitKg) } ?: "—",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        WeightMetricPill(
                            label = if (isArabic) "من أول قراءة" else "Since first",
                            value = changeFromFirst?.let { formatSignedDelta(it, unitKg) } ?: "—",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // BMI Row
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isArabic) "مؤشر كتلة الجسم (BMI)" else "Body Mass Index (BMI)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                                if (bmiValue != null) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f", bmiValue),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        modifier = Modifier.testTag("weight_bmi_value")
                                    )
                                } else {
                                    Text(
                                        text = if (heightCm == null) {
                                            if (isArabic) "أدخل طولك لحساب المؤشر" else "Enter height to compute BMI"
                                        } else {
                                            if (isArabic) "أضف قراءة وزن لحساب المؤشر" else "Add a weight entry to compute BMI"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = dawakSecondaryTextColor(isDark)
                                    )
                                }
                            }

                            if (bmiValue != null) {
                                val category = classifyBmi(bmiValue)
                                val color = bmiCategoryColor(category)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = color.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = bmiCategoryLabel(category, isArabic),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            } else if (heightCm == null) {
                                TextButton(
                                    onClick = { showHeightDialog = true },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "إدخال الطول" else "Add height",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional Goal Weight Card
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = DawakBrightBlue,
                modifier = Modifier.fillMaxWidth()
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
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isArabic) "الوزن المستهدف" else "Goal Weight",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }

                        TextButton(
                            onClick = { showGoalDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("weight_goal_button")
                        ) {
                            Text(
                                text = if (goalWeightKg == null) {
                                    if (isArabic) "تحديد (اختياري)" else "Set (optional)"
                                } else {
                                    if (isArabic) "تعديل" else "Edit"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (goalWeightKg != null) {
                        val currentWeight = latestEntry?.weightKg
                        val startWeight = firstEntry?.weightKg
                        val rawProgress = if (currentWeight != null && startWeight != null) {
                            val totalDistance = startWeight - goalWeightKg
                            if (abs(totalDistance) < 0.05) {
                                if (abs(currentWeight - goalWeightKg) < 0.1) 1f else 0f
                            } else {
                                ((startWeight - currentWeight) / totalDistance).toFloat().coerceIn(0f, 1f)
                            }
                        } else 0f

                        val animatedProgress by animateFloatAsState(
                            targetValue = rawProgress,
                            animationSpec = tween(durationMillis = 550),
                            label = "weightGoalProgress"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatDecimalClean(goalWeightKg)} $unitKg",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            val diffText = if (currentWeight != null) {
                                val remaining = abs(currentWeight - goalWeightKg)
                                if (remaining < 0.1) {
                                    if (isArabic) "تم الوصول للهدف" else "Goal reached"
                                } else {
                                    if (isArabic) "متبقي ${formatDecimalClean(remaining)} $unitKg"
                                    else "${formatDecimalClean(remaining)} $unitKg remaining"
                                }
                            } else {
                                if (isArabic) "سجّل وزنك لمتابعة التقدم" else "Log weight to see progress"
                            }
                            Text(
                                text = diffText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isDark) DawakDarkNavy.copy(alpha = 0.7f)
                                    else DawakSkyBlue.copy(alpha = 0.75f)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(AccentTurquoise, DawakBrightBlue)
                                        )
                                    )
                            )
                        }

                        if (currentWeight != null) {
                            Text(
                                text = "${(rawProgress * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AccentTurquoise else AccentTealDeep,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    } else {
                        Text(
                            text = if (isArabic) {
                                "يمكنك تحديد وزن مستهدف اختياريًا لمتابعة تقدمك"
                            } else {
                                "Optionally set a goal weight to track your progress"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }
            }
        }

        // Line Chart Card (30 days / 90 days)
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = AccentTurquoise,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RangeToggleRow(
                        firstLabel = if (isArabic) "30 يوم" else "30 Days",
                        secondLabel = if (isArabic) "90 يوم" else "90 Days",
                        isFirstSelected = selectedDays == 30,
                        onSelectFirst = { selectedDays = 30 },
                        onSelectSecond = { selectedDays = 90 },
                        isDark = isDark,
                        firstTestTag = "weight_range_30d",
                        secondTestTag = "weight_range_90d"
                    )

                    DailyTrackingLineChart(
                        points = chartPoints,
                        primaryColor = AccentTurquoise,
                        unit = unitKg,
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

        if (entries.isEmpty()) {
            item {
                DailyTrackingEmptyState(
                    icon = Icons.Filled.MonitorWeight,
                    title = if (isArabic) "لا توجد قراءات وزن بعد" else "No weight entries yet",
                    subtitle = if (isArabic) "اضغط على «إضافة» لتسجيل أول وزن" else "Tap 'Add' to log your first weight entry",
                    isDark = isDark
                )
            }
        } else {
            items(entries, key = { it.id }) { item ->
                RoyalGlassCard(
                    cornerRadius = 18.dp,
                    accentColor = AccentTurquoise,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_item_${item.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${formatDecimalClean(item.weightKg)} $unitKg",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    text = formatDateShort(item.dateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingEntry = item },
                                    modifier = Modifier
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("weight_edit_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = if (isArabic) "تعديل" else "Edit",
                                        tint = DawakBrightBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingEntry = item },
                                    modifier = Modifier
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("weight_delete_${item.id}")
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

                        if (item.note.isNotBlank()) {
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakBodyColor(isDark)
                            )
                        }
                    }
                }
            }
        }

        item {
            DailyTrackingFooterNote(
                text = if (isArabic) {
                    "هذه المتابعة لأغراض التسجيل فقط ولا تغني عن استشارة الطبيب أو أخصائي التغذية"
                } else {
                    "This tracking is for logging purposes only and does not replace advice from a doctor or nutritionist."
                },
                isDark = isDark
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeightMetricPill(
    label: String,
    value: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                fontSize = 11.sp
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        }
    }
}

@Composable
private fun WeightEntryDialog(
    initial: WeightEntryEntity?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (weightKg: Double, dateMillis: Long, note: String) -> Unit
) {
    var weightText by remember(initial) {
        mutableStateOf(initial?.let { formatDecimalClean(it.weightKg) } ?: "")
    }
    var dateMillis by remember(initial) {
        mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis())
    }
    var noteText by remember(initial) {
        mutableStateOf(initial?.note ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة وزن" else "Add Weight"
                } else {
                    if (isArabic) "تعديل الوزن" else "Edit Weight"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMsg = null
                    },
                    label = { Text(if (isArabic) "الوزن (كجم)" else "Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_value_input")
                )

                DailyDateTimePickerRow(
                    timestampMillis = dateMillis,
                    includeTime = false,
                    isArabic = isArabic,
                    isDark = isDark,
                    onTimestampChange = { dateMillis = it }
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_note_input")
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
                    val parsed = weightText.toDoubleOrNull()
                    if (parsed == null || parsed < 10.0 || parsed > 400.0) {
                        errorMsg = if (isArabic) {
                            "أدخل وزنًا صحيحًا بين 10 و 400 كجم"
                        } else {
                            "Enter a valid weight between 10 and 400 kg"
                        }
                    } else {
                        onSave(parsed, dateMillis, noteText)
                    }
                },
                modifier = Modifier.testTag("weight_save_button")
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

@Composable
private fun SingleNumberPrefDialog(
    title: String,
    label: String,
    initialValue: Double?,
    minVal: Double,
    maxVal: Double,
    errorText: String,
    allowClear: Boolean,
    isArabic: Boolean,
    inputTestTag: String,
    saveTestTag: String,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var valueText by remember(initialValue) {
        mutableStateOf(initialValue?.let { formatDecimalClean(it) } ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMsg = null
                    },
                    label = { Text(label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(inputTestTag)
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = StatusError,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (allowClear) {
                    TextButton(
                        onClick = { onSave(null) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = if (isArabic) "مسح القيمة" else "Clear value",
                            color = StatusError
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = valueText.toDoubleOrNull()
                    if (parsed == null || parsed < minVal || parsed > maxVal) {
                        errorMsg = errorText
                    } else {
                        onSave(parsed)
                    }
                },
                modifier = Modifier.testTag(saveTestTag)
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
