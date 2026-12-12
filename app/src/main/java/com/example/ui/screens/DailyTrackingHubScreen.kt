package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BloodPressureEntity
import com.example.data.local.BloodSugarEntity
import com.example.data.local.CalorieEntryEntity
import com.example.data.local.WeightEntryEntity
import com.example.i18n.Strings
import com.example.ui.DailyTrackingUiState
import com.example.ui.components.Drawer3DTokens
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrangeBottom
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleBottom
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentRoseBottom
import com.example.ui.theme.AccentRoseTop
import com.example.ui.theme.AccentSkyLightBottom
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DailyTrackingSubScreen {
    HUB,
    BLOOD_SUGAR,
    BLOOD_PRESSURE,
    WEIGHT,
    CALORIES,
    VACCINATIONS,
    LAB_TESTS
}

data class DailyTrackingActions(
    val onInsertBloodSugar: (valueMgDl: Double, context: String, timestampMillis: Long, note: String) -> Unit = { _, _, _, _ -> },
    val onUpdateBloodSugar: (BloodSugarEntity) -> Unit = {},
    val onDeleteBloodSugar: (Long) -> Unit = {},
    val onInsertBloodPressure: (systolic: Int, diastolic: Int, pulse: Int?, timestampMillis: Long, note: String) -> Unit = { _, _, _, _, _ -> },
    val onUpdateBloodPressure: (BloodPressureEntity) -> Unit = {},
    val onDeleteBloodPressure: (Long) -> Unit = {},
    val onInsertWeight: (weightKg: Double, dateMillis: Long, note: String) -> Unit = { _, _, _ -> },
    val onUpdateWeight: (WeightEntryEntity) -> Unit = {},
    val onDeleteWeight: (Long) -> Unit = {},
    val onSaveHeightCm: (Double?) -> Unit = {},
    val onSaveGoalWeightKg: (Double?) -> Unit = {},
    val onSaveDailyCalorieGoal: (Int?) -> Unit = {},
    val onInsertCalorie: (mealType: String, foodName: String, calories: Int, dateStr: String, timestampMillis: Long) -> Unit = { _, _, _, _, _ -> },
    val onUpdateCalorie: (CalorieEntryEntity) -> Unit = {},
    val onDeleteCalorie: (Long) -> Unit = {}
)

@Composable
fun DailyTrackingContainer(
    activeSubScreen: DailyTrackingSubScreen,
    onSelectSubScreen: (DailyTrackingSubScreen) -> Unit,
    trackingState: DailyTrackingUiState,
    actions: DailyTrackingActions,
    language: AppLanguage,
    strings: Strings,
    isDark: Boolean
) {
    val isArabic = language == AppLanguage.AR

    when (activeSubScreen) {
        DailyTrackingSubScreen.HUB -> DailyTrackingHubContent(
            trackingState = trackingState,
            isArabic = isArabic,
            strings = strings,
            isDark = isDark,
            onSelectSubScreen = onSelectSubScreen
        )

        DailyTrackingSubScreen.BLOOD_SUGAR -> BloodSugarTrackingScreen(
            readings = trackingState.bloodSugarReadings,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(DailyTrackingSubScreen.HUB) },
            onAdd = actions.onInsertBloodSugar,
            onUpdate = actions.onUpdateBloodSugar,
            onDelete = actions.onDeleteBloodSugar
        )

        DailyTrackingSubScreen.BLOOD_PRESSURE -> BloodPressureTrackingScreen(
            readings = trackingState.bloodPressureReadings,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(DailyTrackingSubScreen.HUB) },
            onAdd = actions.onInsertBloodPressure,
            onUpdate = actions.onUpdateBloodPressure,
            onDelete = actions.onDeleteBloodPressure
        )

        DailyTrackingSubScreen.WEIGHT -> WeightTrackingScreen(
            entries = trackingState.weightEntries,
            prefs = trackingState.prefs,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(DailyTrackingSubScreen.HUB) },
            onAddWeight = actions.onInsertWeight,
            onUpdateWeight = actions.onUpdateWeight,
            onDeleteWeight = actions.onDeleteWeight,
            onSaveHeightCm = actions.onSaveHeightCm,
            onSaveGoalWeightKg = actions.onSaveGoalWeightKg
        )

        DailyTrackingSubScreen.CALORIES -> CaloriesTrackingScreen(
            entries = trackingState.calorieEntries,
            prefs = trackingState.prefs,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(DailyTrackingSubScreen.HUB) },
            onSaveDailyGoal = actions.onSaveDailyCalorieGoal,
            onAddEntry = actions.onInsertCalorie,
            onUpdateEntry = actions.onUpdateCalorie,
            onDeleteEntry = actions.onDeleteCalorie
        )

        DailyTrackingSubScreen.VACCINATIONS -> DailyTrackingComingSoonScreen(
            title = if (isArabic) "اللقاحات" else "Vaccinations",
            icon = Icons.Filled.Vaccines,
            topColor = Drawer3DTokens.VioletBlueTop,
            bottomColor = Drawer3DTokens.VioletBlueBottom,
            comingSoonLabel = strings.comingSoon,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(DailyTrackingSubScreen.HUB) }
        )

        DailyTrackingSubScreen.LAB_TESTS -> DailyTrackingComingSoonScreen(
            title = if (isArabic) "التحاليل" else "Lab Tests",
            icon = Icons.Filled.Science,
            topColor = Drawer3DTokens.TealTop,
            bottomColor = Drawer3DTokens.TealBottom,
            comingSoonLabel = strings.comingSoon,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(DailyTrackingSubScreen.HUB) }
        )
    }
}

private data class DailyTileSpec(
    val subScreen: DailyTrackingSubScreen,
    val titleAr: String,
    val titleEn: String,
    val preview: String,
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color,
    val isComingSoon: Boolean,
    val testTag: String
)

@Composable
private fun DailyTrackingHubContent(
    trackingState: DailyTrackingUiState,
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onSelectSubScreen: (DailyTrackingSubScreen) -> Unit
) {
    val latestSugar = trackingState.bloodSugarReadings.firstOrNull()
    val latestBp = trackingState.bloodPressureReadings.firstOrNull()
    val latestWeight = trackingState.weightEntries.firstOrNull()
    val todayStr = remember { toDateStr(System.currentTimeMillis()) }
    val todayCalories = remember(trackingState.calorieEntries, todayStr) {
        trackingState.calorieEntries.filter { it.dateStr == todayStr }.sumOf { it.calories }
    }

    val tiles = listOf(
        DailyTileSpec(
            subScreen = DailyTrackingSubScreen.BLOOD_SUGAR,
            titleAr = "السكر",
            titleEn = "Blood Sugar",
            preview = latestSugar?.let {
                "${formatDecimalClean(it.valueMgDl)} mg/dL"
            } ?: if (isArabic) "سجّل قراءتك" else "Log reading",
            icon = Icons.Filled.Bloodtype,
            topColor = AccentRoseTop,
            bottomColor = AccentRoseBottom,
            isComingSoon = false,
            testTag = "daily_tile_blood_sugar"
        ),
        DailyTileSpec(
            subScreen = DailyTrackingSubScreen.BLOOD_PRESSURE,
            titleAr = "الضغط",
            titleEn = "Blood Pressure",
            preview = latestBp?.let {
                "${it.systolic}/${it.diastolic}"
            } ?: if (isArabic) "سجّل قياسك" else "Log reading",
            icon = Icons.Filled.MonitorHeart,
            topColor = AccentSkyLightTop,
            bottomColor = AccentSkyLightBottom,
            isComingSoon = false,
            testTag = "daily_tile_blood_pressure"
        ),
        DailyTileSpec(
            subScreen = DailyTrackingSubScreen.WEIGHT,
            titleAr = "الوزن",
            titleEn = "Weight",
            preview = latestWeight?.let {
                "${formatDecimalClean(it.weightKg)} ${if (isArabic) "كجم" else "kg"}"
            } ?: if (isArabic) "سجّل وزنك" else "Log weight",
            icon = Icons.Filled.MonitorWeight,
            topColor = AccentTurquoise,
            bottomColor = AccentTealDeep,
            isComingSoon = false,
            testTag = "daily_tile_weight"
        ),
        DailyTileSpec(
            subScreen = DailyTrackingSubScreen.CALORIES,
            titleAr = "السعرات",
            titleEn = "Calories",
            preview = if (todayCalories > 0) {
                "$todayCalories ${if (isArabic) "سعرة" else "kcal"}"
            } else {
                if (isArabic) "سجّل وجباتك" else "Log meals"
            },
            icon = Icons.Filled.LocalFireDepartment,
            topColor = AccentOrangeTop,
            bottomColor = AccentOrangeBottom,
            isComingSoon = false,
            testTag = "daily_tile_calories"
        ),
        DailyTileSpec(
            subScreen = DailyTrackingSubScreen.VACCINATIONS,
            titleAr = "اللقاحات",
            titleEn = "Vaccinations",
            preview = strings.comingSoon,
            icon = Icons.Filled.Vaccines,
            topColor = AccentPurpleTop,
            bottomColor = AccentPurpleBottom,
            isComingSoon = true,
            testTag = "daily_tile_vaccinations"
        ),
        DailyTileSpec(
            subScreen = DailyTrackingSubScreen.LAB_TESTS,
            titleAr = "التحاليل",
            titleEn = "Lab Tests",
            preview = strings.comingSoon,
            icon = Icons.Filled.Science,
            topColor = Drawer3DTokens.FreshGreenTop,
            bottomColor = Drawer3DTokens.FreshGreenBottom,
            isComingSoon = true,
            testTag = "daily_tile_lab_tests"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("daily_tracking_hub"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RoyalGlassCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.dailyTrackingItem,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = if (isArabic) {
                            "سجلّك الصحي اليومي الخاص بك وحدك"
                        } else {
                            "Your private daily health log, visible only to you"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            }
        }

        val rows = tiles.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tile ->
                    DailyTrackingTileCard(
                        title = if (isArabic) tile.titleAr else tile.titleEn,
                        preview = tile.preview,
                        icon = tile.icon,
                        topColor = tile.topColor,
                        bottomColor = tile.bottomColor,
                        isComingSoon = tile.isComingSoon,
                        isDark = isDark,
                        onClick = { onSelectSubScreen(tile.subScreen) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tile.testTag)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DailyTrackingTileCard(
    title: String,
    preview: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    isComingSoon: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dailyTilePressScale"
    )

    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = topColor,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 148.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Icon3DBadge(
                    icon = icon,
                    topColor = topColor,
                    bottomColor = bottomColor,
                    size = 48.dp,
                    iconSize = 24.dp,
                    cornerRadius = 15.dp
                )
                if (isComingSoon) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = topColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                        border = BorderStroke(1.dp, topColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else bottomColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isComingSoon) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) AccentCyan else DawakPrimaryBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DailyTrackingSubHeader(
    title: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    addButtonLabel: String?,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit,
    onAddClick: (() -> Unit)? = null,
    addTestTag: String = "daily_add_button"
) {
    val haptic = LocalHapticFeedback.current
    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = topColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackToHub()
                },
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("daily_sub_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                    tint = if (isDark) DawakWhite else DawakPrimaryBlue
                )
            }

            Icon3DBadge(
                icon = icon,
                topColor = topColor,
                bottomColor = bottomColor,
                size = 40.dp,
                iconSize = 20.dp,
                cornerRadius = 13.dp
            )

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (addButtonLabel != null && onAddClick != null) {
                RoyalGradientButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddClick()
                    },
                    modifier = Modifier.testTag(addTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = addButtonLabel,
                        color = DawakWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DailyTrackingComingSoonScreen(
    title: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    comingSoonLabel: String,
    isArabic: Boolean,
    isDark: Boolean,
    onBackToHub: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        DailyTrackingSubHeader(
            title = title,
            icon = icon,
            topColor = topColor,
            bottomColor = bottomColor,
            addButtonLabel = null,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = onBackToHub
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            RoyalGlassCard(
                cornerRadius = 24.dp,
                accentColor = topColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon3DBadge(
                        icon = icon,
                        topColor = topColor,
                        bottomColor = bottomColor,
                        size = 64.dp,
                        iconSize = 32.dp,
                        cornerRadius = 20.dp
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = topColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, topColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = comingSoonLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else bottomColor,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyTrackingFooterNote(
    text: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) DawakSkyBlue.copy(alpha = 0.18f) else DawakPrimaryBlue.copy(alpha = 0.16f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun DailyTrackingEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDark: Boolean
) {
    RoyalGlassCard(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDark) AccentCyan.copy(alpha = 0.7f) else DawakPrimaryBlue.copy(alpha = 0.7f),
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                textAlign = TextAlign.Center
            )
        }
    }
}

data class TrackingChartPoint(
    val label: String,
    val primaryValue: Double,
    val secondaryValue: Double? = null
)

@Composable
fun DailyTrackingLineChart(
    points: List<TrackingChartPoint>,
    primaryColor: Color,
    secondaryColor: Color? = null,
    primaryLegend: String? = null,
    secondaryLegend: String? = null,
    unit: String,
    isArabic: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isArabic) "لا توجد قراءات في هذه الفترة" else "No readings in this period",
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark)
            )
        }
        return
    }

    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(points) { animateTrigger = true }
    val progress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "trackingLineChartProgress"
    )

    val allValues = points.flatMap { listOfNotNull(it.primaryValue, it.secondaryValue) }
    val rawMin = allValues.minOrNull() ?: 0.0
    val rawMax = allValues.maxOrNull() ?: 100.0
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(5.0)
    val minVal = (rawMin - pad).coerceAtLeast(0.0)
    val maxVal = (rawMax + pad).coerceAtLeast(minVal + 10.0)
    val range = (maxVal - minVal).coerceAtLeast(1.0)
    val gridColor = if (isDark) DawakSkyBlue.copy(alpha = 0.14f) else DawakPrimaryBlue.copy(alpha = 0.12f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (primaryLegend != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = primaryColor, label = primaryLegend, isDark = isDark)
                if (secondaryLegend != null && secondaryColor != null) {
                    LegendDot(color = secondaryColor, label = secondaryLegend, isDark = isDark)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(155.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatDecimalClean(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark),
                    fontSize = 10.sp
                )
                Text(
                    text = formatDecimalClean((maxVal + minVal) / 2.0),
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark),
                    fontSize = 10.sp
                )
                Text(
                    text = formatDecimalClean(minVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark),
                    fontSize = 10.sp
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(155.dp)
                    .padding(vertical = 6.dp, horizontal = 6.dp)
            ) {
                val w = size.width
                val h = size.height
                for (g in 0..2) {
                    val y = h * g / 2f
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun toY(v: Double): Float {
                    val ratio = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                    return h - (ratio * h * 0.90f) - h * 0.05f
                }

                fun toX(idx: Int): Float {
                    return if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * w
                }

                val primaryCoords = points.mapIndexed { idx, pt ->
                    val targetY = toY(pt.primaryValue)
                    Offset(toX(idx), h - (h - targetY) * progress)
                }

                if (primaryCoords.size >= 2) {
                    val path = Path().apply {
                        moveTo(primaryCoords.first().x, primaryCoords.first().y)
                        for (i in 1 until primaryCoords.size) {
                            lineTo(primaryCoords[i].x, primaryCoords[i].y)
                        }
                    }
                    if (secondaryColor == null) {
                        val fillPath = Path().apply {
                            addPath(path)
                            lineTo(primaryCoords.last().x, h)
                            lineTo(primaryCoords.first().x, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent)
                            )
                        )
                    }
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                primaryCoords.forEach { pt ->
                    drawCircle(color = primaryColor.copy(alpha = 0.24f), radius = 6.5.dp.toPx(), center = pt)
                    drawCircle(color = primaryColor, radius = 3.8.dp.toPx(), center = pt)
                }

                if (secondaryColor != null) {
                    val secCoords = points.mapIndexedNotNull { idx, pt ->
                        pt.secondaryValue?.let { sv ->
                            val targetY = toY(sv)
                            Offset(toX(idx), h - (h - targetY) * progress)
                        }
                    }
                    if (secCoords.size >= 2) {
                        val secPath = Path().apply {
                            moveTo(secCoords.first().x, secCoords.first().y)
                            for (i in 1 until secCoords.size) {
                                lineTo(secCoords[i].x, secCoords[i].y)
                            }
                        }
                        drawPath(
                            path = secPath,
                            color = secondaryColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                    secCoords.forEach { pt ->
                        drawCircle(color = secondaryColor.copy(alpha = 0.24f), radius = 6.dp.toPx(), center = pt)
                        drawCircle(color = secondaryColor, radius = 3.5.dp.toPx(), center = pt)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 30.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                fontSize = 10.sp
            )
            if (points.size > 2) {
                Text(
                    text = points[points.size / 2].label,
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark),
                    fontSize = 10.sp
                )
            }
            if (points.size > 1) {
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark),
                    fontSize = 10.sp
                )
            }
        }

        if (unit.isNotBlank()) {
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, isDark: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dawakBodyColor(isDark),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun RangeToggleRow(
    firstLabel: String,
    secondLabel: String,
    isFirstSelected: Boolean,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit,
    isDark: Boolean,
    firstTestTag: String,
    secondTestTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RangeChip(
            label = firstLabel,
            selected = isFirstSelected,
            isDark = isDark,
            onClick = onSelectFirst,
            modifier = Modifier
                .weight(1f)
                .testTag(firstTestTag)
        )
        RangeChip(
            label = secondLabel,
            selected = !isFirstSelected,
            isDark = isDark,
            onClick = onSelectSecond,
            modifier = Modifier
                .weight(1f)
                .testTag(secondTestTag)
        )
    }
}

@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            selected -> DawakBrightBlue
            isDark -> DawakDarkNavy.copy(alpha = 0.7f)
            else -> DawakWhite.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) DawakBrightBlue else DawakBrightBlue.copy(alpha = 0.3f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) DawakWhite else dawakHeadingColor(isDark)
            )
        }
    }
}

@Composable
fun DailyDateTimePickerRow(
    timestampMillis: Long,
    includeTime: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onTimestampChange: (Long) -> Unit
) {
    val context = LocalContext.current
    val cal = remember(timestampMillis) {
        Calendar.getInstance().apply { timeInMillis = timestampMillis }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.35f)),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            val updated = Calendar.getInstance().apply {
                                timeInMillis = timestampMillis
                                set(Calendar.YEAR, year)
                                set(Calendar.MONTH, month)
                                set(Calendar.DAY_OF_MONTH, day)
                            }
                            onTimestampChange(updated.timeInMillis)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
                .testTag("daily_pick_date_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = if (isArabic) "التاريخ" else "Date",
                    tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = formatDateShort(timestampMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakHeadingColor(isDark)
                )
            }
        }

        if (includeTime) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                val updated = Calendar.getInstance().apply {
                                    timeInMillis = timestampMillis
                                    set(Calendar.HOUR_OF_DAY, hour)
                                    set(Calendar.MINUTE, minute)
                                }
                                onTimestampChange(updated.timeInMillis)
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            false
                        ).show()
                    }
                    .testTag("daily_pick_time_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = if (isArabic) "الوقت" else "Time",
                        tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatTimeShort(timestampMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark)
                    )
                }
            }
        }
    }
}

fun formatDecimalClean(value: Double): String {
    return if (value % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f", value)
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

fun formatDateTimeShort(millis: Long): String {
    return SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale.US).format(Date(millis))
}

fun formatDateShort(millis: Long): String {
    return SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
}

fun formatDayMonth(millis: Long): String {
    return SimpleDateFormat("MM/dd", Locale.US).format(Date(millis))
}

fun formatTimeShort(millis: Long): String {
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))
}

fun toDateStr(millis: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

fun fromDateStr(dateStr: String): Long {
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)?.time
    }.getOrNull() ?: System.currentTimeMillis()
}
