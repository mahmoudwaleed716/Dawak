package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CalorieEntryEntity
import com.example.data.local.CalorieMealType
import com.example.data.local.DailyTrackingPrefsEntity
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentOrangeBottom
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakDividerColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Calendar
import kotlin.math.roundToInt

private val MEAL_ORDER = listOf(
    CalorieMealType.BREAKFAST,
    CalorieMealType.LUNCH,
    CalorieMealType.DINNER,
    CalorieMealType.SNACK
)

private fun mealLabel(mealType: String, isArabic: Boolean): String = when (mealType) {
    CalorieMealType.BREAKFAST -> if (isArabic) "فطار" else "Breakfast"
    CalorieMealType.LUNCH -> if (isArabic) "غداء" else "Lunch"
    CalorieMealType.DINNER -> if (isArabic) "عشاء" else "Dinner"
    else -> if (isArabic) "سناك" else "Snack"
}

private fun mealIcon(mealType: String): ImageVector = when (mealType) {
    CalorieMealType.BREAKFAST -> Icons.Filled.Coffee
    CalorieMealType.LUNCH -> Icons.Filled.LunchDining
    CalorieMealType.DINNER -> Icons.Filled.DinnerDining
    else -> Icons.Filled.Cookie
}

private fun mealAccentColor(mealType: String): Color = when (mealType) {
    CalorieMealType.BREAKFAST -> AccentOrangeTop
    CalorieMealType.LUNCH -> DawakBrightBlue
    CalorieMealType.DINNER -> AccentPurpleTop
    else -> AccentTurquoise
}

private data class DailyCalorieBarPoint(
    val dateStr: String,
    val shortLabel: String,
    val totalCalories: Int
)

@Composable
fun CaloriesTrackingScreen(
    entries: List<CalorieEntryEntity>,
    prefs: DailyTrackingPrefsEntity?,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onSaveDailyGoal: (Int?) -> Unit,
    onAddEntry: (mealType: String, foodName: String, calories: Int, dateStr: String, timestampMillis: Long) -> Unit,
    onUpdateEntry: (CalorieEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<CalorieEntryEntity?>(null) }
    var deletingEntry by remember { mutableStateOf<CalorieEntryEntity?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var expandedHistoryDay by remember { mutableStateOf<String?>(null) }

    val unitKcal = if (isArabic) "سعرة" else "kcal"
    val todayStr = remember { toDateStr(System.currentTimeMillis()) }
    val dailyGoal = prefs?.dailyCalorieGoal

    val todayEntries = remember(entries, todayStr) {
        entries.filter { it.dateStr == todayStr }
    }
    val todayTotal = remember(todayEntries) {
        todayEntries.sumOf { it.calories }
    }
    val todayByMeal = remember(todayEntries) {
        MEAL_ORDER.map { meal ->
            meal to todayEntries.filter { it.mealType == meal }
        }.filter { it.second.isNotEmpty() }
    }

    val last7DaysBars = remember(entries, todayStr) {
        val totalsByDate = entries.groupBy { it.dateStr }.mapValues { (_, list) -> list.sumOf { it.calories } }
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        (6 downTo 0).map { daysAgo ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val millis = dayCal.timeInMillis
            val dStr = toDateStr(millis)
            DailyCalorieBarPoint(
                dateStr = dStr,
                shortLabel = formatDayMonth(millis),
                totalCalories = totalsByDate[dStr] ?: 0
            )
        }
    }

    val historyByDay = remember(entries) {
        entries.groupBy { it.dateStr }
            .entries
            .sortedByDescending { it.key }
            .map { (dateStr, dayEntries) ->
                Triple(dateStr, dayEntries.sumOf { it.calories }, dayEntries)
            }
    }

    if (showAddDialog || editingEntry != null) {
        CalorieEntryDialog(
            initial = editingEntry,
            isArabic = isArabic,
            isDark = isDark,
            onDismiss = {
                showAddDialog = false
                editingEntry = null
            },
            onSave = { mealType, foodName, calories, dateStr, timestampMillis ->
                val existing = editingEntry
                if (existing != null) {
                    onUpdateEntry(
                        existing.copy(
                            mealType = mealType,
                            foodName = foodName,
                            calories = calories,
                            dateStr = dateStr,
                            timestampMillis = timestampMillis
                        )
                    )
                } else {
                    onAddEntry(mealType, foodName, calories, dateStr, timestampMillis)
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
            title = { Text(if (isArabic) "حذف الوجبة" else "Delete Entry", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريد حذف «${target.foodName}» (${target.calories} $unitKcal)؟"
                    else "Delete '${target.foodName}' (${target.calories} $unitKcal)?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target.id)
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

    if (showGoalDialog) {
        CalorieGoalDialog(
            currentGoal = dailyGoal,
            isArabic = isArabic,
            onDismiss = { showGoalDialog = false },
            onSave = { newGoal ->
                onSaveDailyGoal(newGoal)
                showGoalDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calories_tracking_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DailyTrackingSubHeader(
                title = if (isArabic) "السعرات" else "Calories",
                icon = Icons.Filled.LocalFireDepartment,
                topColor = AccentOrangeTop,
                bottomColor = AccentOrangeBottom,
                addButtonLabel = if (isArabic) "إضافة" else "Add",
                isArabic = isArabic,
                isDark = isDark,
                onBackToHub = onBackToHub,
                onAddClick = { showAddDialog = true },
                addTestTag = "calories_add_button"
            )
        }

        // Today's Ring vs Goal Card
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = AccentOrangeTop,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "ملخص اليوم" else "Today's Total",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = formatDateShort(System.currentTimeMillis()),
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }

                        TextButton(
                            onClick = { showGoalDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("calories_goal_button")
                        ) {
                            Text(
                                text = if (dailyGoal == null) {
                                    if (isArabic) "تحديد الهدف اليومي" else "Set daily goal"
                                } else {
                                    if (isArabic) "تعديل الهدف" else "Edit goal"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    CalorieProgressRing(
                        todayTotal = todayTotal,
                        dailyGoal = dailyGoal,
                        unitLabel = unitKcal,
                        isArabic = isArabic,
                        isDark = isDark
                    )
                }
            }
        }

        // Today's Entries Grouped by Meal
        item {
            Text(
                text = if (isArabic) "وجبات اليوم" else "Today's Meals",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (todayEntries.isEmpty()) {
            item {
                DailyTrackingEmptyState(
                    icon = Icons.Filled.LocalFireDepartment,
                    title = if (isArabic) "لم يتم تسجيل وجبات اليوم" else "No entries logged today",
                    subtitle = if (isArabic) "اضغط على «إضافة» لتسجيل وجبة يدويًا" else "Tap 'Add' to log a food entry manually",
                    isDark = isDark
                )
            }
        } else {
            items(todayByMeal, key = { "today_meal_${it.first}" }) { (mealType, mealItems) ->
                val mealTotal = mealItems.sumOf { it.calories }
                val accent = mealAccentColor(mealType)

                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calories_meal_group_$mealType")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    imageVector = mealIcon(mealType),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = mealLabel(mealType, isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = if (isDark) 0.22f else 0.14f)
                            ) {
                                Text(
                                    text = "$mealTotal $unitKcal",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) DawakWhite else accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = dawakDividerColor(isDark))

                        mealItems.forEachIndexed { idx, entry ->
                            CalorieEntryRow(
                                entry = entry,
                                unitLabel = unitKcal,
                                showMealTag = false,
                                isArabic = isArabic,
                                isDark = isDark,
                                onEdit = { editingEntry = entry },
                                onDelete = { deletingEntry = entry }
                            )
                            if (idx < mealItems.lastIndex) {
                                HorizontalDivider(
                                    color = dawakDividerColor(isDark).copy(alpha = 0.55f),
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Bar Chart
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = AccentOrangeTop,
                modifier = Modifier.fillMaxWidth()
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
                            text = if (isArabic) "آخر 7 أيام" else "Last 7 Days",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        Text(
                            text = unitKcal,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }

                    CaloriesSevenDayBarChart(
                        bars = last7DaysBars,
                        dailyGoal = dailyGoal,
                        todayStr = todayStr,
                        isDark = isDark
                    )
                }
            }
        }

        // Day-by-Day History
        item {
            Text(
                text = if (isArabic) "السجل اليومي" else "Day-by-Day History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (historyByDay.isEmpty()) {
            item {
                DailyTrackingEmptyState(
                    icon = Icons.Filled.LocalFireDepartment,
                    title = if (isArabic) "لا يوجد سجل بعد" else "No history yet",
                    subtitle = if (isArabic) "ستظهر الأيام المسجلة هنا تلقائيًا" else "Logged days will appear here automatically",
                    isDark = isDark
                )
            }
        } else {
            items(historyByDay, key = { "history_day_${it.first}" }) { (dateStr, dayTotal, dayEntries) ->
                val isExpanded = expandedHistoryDay == dateStr
                val isToday = dateStr == todayStr
                val displayDate = formatDateShort(fromDateStr(dateStr))

                RoyalGlassCard(
                    cornerRadius = 18.dp,
                    accentColor = if (isToday) AccentOrangeTop else DawakBrightBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calories_day_$dateStr")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedHistoryDay = if (isExpanded) null else dateStr
                                }
                                .defaultMinSize(minHeight = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = displayDate,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                    if (isToday) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = AccentOrangeTop.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = if (isArabic) "اليوم" else "Today",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AccentOrangeTop,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isArabic) "${dayEntries.size} وجبة" else "${dayEntries.size} entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$dayTotal $unitKcal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) AccentCyan else DawakPrimaryBlue
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (isExpanded) {
                                        if (isArabic) "إخفاء التفاصيل" else "Collapse"
                                    } else {
                                        if (isArabic) "عرض التفاصيل" else "Expand"
                                    },
                                    tint = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = dawakDividerColor(isDark))
                                dayEntries.forEachIndexed { idx, entry ->
                                    CalorieEntryRow(
                                        entry = entry,
                                        unitLabel = unitKcal,
                                        showMealTag = true,
                                        isArabic = isArabic,
                                        isDark = isDark,
                                        onEdit = { editingEntry = entry },
                                        onDelete = { deletingEntry = entry }
                                    )
                                    if (idx < dayEntries.lastIndex) {
                                        HorizontalDivider(
                                            color = dawakDividerColor(isDark).copy(alpha = 0.55f),
                                            thickness = 0.5.dp
                                        )
                                    }
                                }
                            }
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
private fun CalorieProgressRing(
    todayTotal: Int,
    dailyGoal: Int?,
    unitLabel: String,
    isArabic: Boolean,
    isDark: Boolean
) {
    val rawRatio = if (dailyGoal != null && dailyGoal > 0) {
        (todayTotal.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedSweep by animateFloatAsState(
        targetValue = rawRatio * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "calorieRingSweep"
    )

    val trackColor = if (isDark) DawakDarkNavy.copy(alpha = 0.7f) else DawakSkyBlue.copy(alpha = 0.75f)
    val arcBrush = Brush.sweepGradient(
        colors = listOf(AccentOrangeTop, DawakBrightBlue, AccentOrangeTop)
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(172.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (animatedSweep > 0.5f) {
                    drawArc(
                        brush = arcBrush,
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$todayTotal",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    modifier = Modifier.testTag("calories_today_total")
                )
                Text(
                    text = if (dailyGoal != null) {
                        "/ $dailyGoal $unitLabel"
                    } else {
                        unitLabel
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = dawakSecondaryTextColor(isDark)
                )
                if (dailyGoal != null && dailyGoal > 0) {
                    val percent = ((todayTotal.toDouble() / dailyGoal.toDouble()) * 100.0).roundToInt()
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) AccentOrangeTop else AccentOrangeBottom
                    )
                }
            }
        }

        if (dailyGoal == null) {
            Text(
                text = if (isArabic) {
                    "لم يتم تحديد هدف يومي بعد"
                } else {
                    "No daily goal set yet"
                },
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CaloriesSevenDayBarChart(
    bars: List<DailyCalorieBarPoint>,
    dailyGoal: Int?,
    todayStr: String,
    isDark: Boolean
) {
    var animStarted by remember { mutableStateOf(false) }
    LaunchedEffect(bars) { animStarted = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "caloriesBarChartProgress"
    )

    val maxBar = bars.maxOfOrNull { it.totalCalories } ?: 0
    val maxScale = maxOf(maxBar, dailyGoal ?: 0, 100).toFloat()
    val gridColor = if (isDark) DawakSkyBlue.copy(alpha = 0.14f) else DawakPrimaryBlue.copy(alpha = 0.12f)
    val goalLineColor = if (isDark) AccentCyan.copy(alpha = 0.55f) else DawakPrimaryBlue.copy(alpha = 0.45f)
    val barInactiveColor = if (isDark) DawakBrightBlue.copy(alpha = 0.65f) else DawakPrimaryBlue.copy(alpha = 0.72f)
    val barTodayColor = AccentOrangeTop

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Numeric values above bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bars.forEach { bar ->
                Text(
                    text = if (bar.totalCalories > 0) "${bar.totalCalories}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (bar.dateStr == todayStr) FontWeight.Bold else FontWeight.Normal,
                    color = if (bar.dateStr == todayStr) barTodayColor else dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / bars.size.coerceAtLeast(1)
            val barW = (slotW * 0.48f).coerceAtMost(28.dp.toPx())

            // Subtle baseline & mid grid
            drawLine(
                color = gridColor,
                start = Offset(0f, h),
                end = Offset(w, h),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = gridColor,
                start = Offset(0f, h / 2f),
                end = Offset(w, h / 2f),
                strokeWidth = 1.dp.toPx()
            )

            // Optional neutral dashed goal reference line
            if (dailyGoal != null && dailyGoal > 0) {
                val goalY = h - ((dailyGoal.toFloat() / maxScale).coerceIn(0f, 1f) * (h - 8.dp.toPx()))
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(w, goalY),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            bars.forEachIndexed { idx, bar ->
                val ratio = (bar.totalCalories.toFloat() / maxScale).coerceIn(0f, 1f)
                val barH = if (bar.totalCalories > 0) {
                    (ratio * (h - 8.dp.toPx()) * animProgress).coerceAtLeast(4.dp.toPx())
                } else {
                    2.dp.toPx()
                }
                val x = idx * slotW + (slotW - barW) / 2f
                val y = h - barH
                val color = if (bar.dateStr == todayStr) barTodayColor else barInactiveColor
                drawRoundRect(
                    color = if (bar.totalCalories > 0) color else gridColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        // Date labels below bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bars.forEach { bar ->
                Text(
                    text = bar.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (bar.dateStr == todayStr) FontWeight.Bold else FontWeight.Normal,
                    color = if (bar.dateStr == todayStr) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CalorieEntryRow(
    entry: CalorieEntryEntity,
    unitLabel: String,
    showMealTag: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calorie_entry_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.foodName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${entry.calories} $unitLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) AccentOrangeTop else AccentOrangeBottom
                )
                if (showMealTag) {
                    Text(
                        text = "• ${mealLabel(entry.mealType, isArabic)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakBodyColor(isDark)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("calorie_edit_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = if (isArabic) "تعديل" else "Edit",
                    tint = DawakBrightBlue,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("calorie_delete_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = if (isArabic) "حذف" else "Delete",
                    tint = StatusError,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalorieEntryDialog(
    initial: CalorieEntryEntity?,
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (mealType: String, foodName: String, calories: Int, dateStr: String, timestampMillis: Long) -> Unit
) {
    var selectedMeal by remember(initial) {
        mutableStateOf(initial?.mealType ?: CalorieMealType.BREAKFAST)
    }
    var foodName by remember(initial) {
        mutableStateOf(initial?.foodName ?: "")
    }
    var caloriesText by remember(initial) {
        mutableStateOf(initial?.calories?.toString() ?: "")
    }
    var dateMillis by remember(initial) {
        mutableLongStateOf(initial?.let { fromDateStr(it.dateStr) } ?: System.currentTimeMillis())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة وجبة" else "Add Food Entry"
                } else {
                    if (isArabic) "تعديل الوجبة" else "Edit Food Entry"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isArabic) "نوع الوجبة" else "Meal Type",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MEAL_ORDER.forEach { meal ->
                        val selected = selectedMeal == meal
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) DawakBrightBlue else if (isDark) DawakDarkNavy else DawakWhite,
                            border = BorderStroke(
                                1.dp,
                                if (selected) DawakBrightBlue else DawakBrightBlue.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMeal = meal }
                                .testTag("calorie_meal_$meal")
                        ) {
                            Text(
                                text = mealLabel(meal, isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) DawakWhite else dawakHeadingColor(isDark),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = foodName,
                    onValueChange = {
                        foodName = it
                        errorMsg = null
                    },
                    label = { Text(if (isArabic) "اسم الطعام" else "Food name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calorie_food_input")
                )

                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = {
                        caloriesText = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text(if (isArabic) "السعرات" else "Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calorie_value_input")
                )

                DailyDateTimePickerRow(
                    timestampMillis = dateMillis,
                    includeTime = false,
                    isArabic = isArabic,
                    isDark = isDark,
                    onTimestampChange = { dateMillis = it }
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
                    val trimmedName = foodName.trim()
                    val parsedCalories = caloriesText.toIntOrNull()
                    when {
                        trimmedName.isEmpty() -> {
                            errorMsg = if (isArabic) "أدخل اسم الطعام" else "Enter the food name"
                        }
                        parsedCalories == null || parsedCalories <= 0 || parsedCalories > 20000 -> {
                            errorMsg = if (isArabic) "أدخل عدد سعرات صحيحًا" else "Enter a valid calorie amount"
                        }
                        else -> {
                            val dStr = toDateStr(dateMillis)
                            val ts = initial?.timestampMillis ?: System.currentTimeMillis()
                            onSave(selectedMeal, trimmedName, parsedCalories, dStr, ts)
                        }
                    }
                },
                modifier = Modifier.testTag("calorie_save_button")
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
private fun CalorieGoalDialog(
    currentGoal: Int?,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit
) {
    // No default value is suggested by the app — starts blank unless user already saved one
    var goalText by remember(currentGoal) {
        mutableStateOf(currentGoal?.toString() ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "الهدف اليومي للسعرات" else "Daily Calorie Goal",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = {
                        goalText = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text(if (isArabic) "الهدف اليومي (سعرة)" else "Daily goal (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = errorMsg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calories_goal_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = StatusError,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (currentGoal != null) {
                    TextButton(
                        onClick = { onSave(null) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = if (isArabic) "مسح الهدف" else "Clear goal",
                            color = StatusError
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = goalText.toIntOrNull()
                    if (parsed == null || parsed <= 0 || parsed > 20000) {
                        errorMsg = if (isArabic) "أدخل رقمًا صحيحًا" else "Enter a valid number"
                    } else {
                        onSave(parsed)
                    }
                },
                modifier = Modifier.testTag("calories_goal_save_button")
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
