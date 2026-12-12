package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import com.example.data.preferences.WellnessNotificationSettings
import com.example.data.staff.StaffIdentityUtils
import com.example.data.staff.StaffMember
import com.example.i18n.Strings
import com.example.ui.components.DawakTextField
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.notifications.HealthTipLibrary
import com.example.ui.components.DailyTipTimePickerDialog
import com.example.ui.components.Drawer3DSquircleIcon
import com.example.ui.components.Drawer3DTokens
import com.example.ui.components.WaterHoursPickerDialog
import com.example.ui.components.dawakSettingsSwitchColors
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.perf.VisualQualityMode
import com.example.ui.theme.dawakDividerColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import kotlinx.coroutines.launch

/**
 * Calm full-screen "Settings / الإعدادات" page rendered over the app's existing animated 4D background.
 * Contains:
 * 1. Language segmented control ("العربية" / "English") in one glass card.
 * 2. Visual quality row ("جودة العرض" / "Visual quality") with active choice on the end side.
 * 3. Notifications card with the 3 notification switches (Medication, Daily Tip, Water)
 *    and smooth expandable time chips that appear ONLY while their corresponding switch is ON.
 */
@Composable
fun SettingsScreen(
    language: AppLanguage,
    medicationRemindersEnabled: Boolean,
    wellnessSettings: WellnessNotificationSettings,
    strings: Strings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleMedicationReminders: (Boolean) -> Unit,
    onToggleDailyTip: (Boolean) -> Unit,
    onUpdateDailyTipTime: (hour: Int, minute: Int) -> Unit,
    onToggleWaterReminder: (Boolean) -> Unit,
    onUpdateWaterWindow: (startHour: Int, endHour: Int) -> Unit,
    onBack: () -> Unit,
    visualQualityMode: VisualQualityMode = VisualQualityMode.AUTO,
    onOpenVisualQuality: () -> Unit = {},
    activeStaff: StaffMember? = null,
    isChangingStaffPassword: Boolean = false,
    changeStaffPasswordError: String? = null,
    changeStaffPasswordSuccess: Boolean = false,
    onChangeStaffPassword: (currentPassword: String, newPassword: String) -> Unit = { _, _ -> },
    onClearChangePasswordState: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var showTipTimeDialog by remember { mutableStateOf(false) }
    var showWaterHoursDialog by remember { mutableStateOf(false) }
    var showChangeStaffPasswordDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = !showTipTimeDialog && !showWaterHoursDialog && !showChangeStaffPasswordDialog) {
        onBack()
    }

    val entryAlpha = remember { Animatable(0f) }
    val entryShiftPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 14.dp.toPx() }) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entryShiftPx.snapTo(0f)
            entryAlpha.animateTo(1f, tween(180))
        } else {
            launch { entryAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
            launch { entryShiftPx.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
        }
    }

    val topBarBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val topBarDivider = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    val cardBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurface
        seniorMode -> DawakTokens.SeniorLightSurface
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassTop
    }
    val cardBorder = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) {
        // Glass Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(topBarBg)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (seniorMode) 64.dp else 58.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .defaultMinSize(
                            minWidth = if (seniorMode) 56.dp else 48.dp,
                            minHeight = if (seniorMode) 56.dp else 48.dp
                        )
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.searchBack,
                        tint = if (isDark) DawakWhite else DawakPrimaryBlue,
                        modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                    )
                }

                Text(
                    text = strings.drawerSettingsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )

                Spacer(modifier = Modifier.size(if (seniorMode) 56.dp else 48.dp))
            }

            HorizontalDivider(
                thickness = if (seniorMode) 2.dp else 1.dp,
                color = topBarDivider
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .navigationBarsPadding()
                .graphicsLayer {
                    alpha = entryAlpha.value
                    translationY = entryShiftPx.value
                },
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Section 1: Language segmented control
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.settingsLanguageSection,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakSubheadingColor(isDark),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(cardBg)
                        .border(if (seniorMode) 2.dp else 1.dp, cardBorder, cardShape)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LanguageSegmentOption(
                            label = "العربية",
                            selected = language == AppLanguage.AR,
                            isDark = isDark,
                            reducedMotion = reducedMotion,
                            onClick = {
                                if (language != AppLanguage.AR) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectLanguage(AppLanguage.AR)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_arabic")
                        )

                        LanguageSegmentOption(
                            label = "English",
                            selected = language == AppLanguage.EN,
                            isDark = isDark,
                            reducedMotion = reducedMotion,
                            onClick = {
                                if (language != AppLanguage.EN) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectLanguage(AppLanguage.EN)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_english")
                        )
                    }
                }
            }

            // Section 1b: Visual quality row (opens dedicated VisualQualityScreen)
            val activeQualityLabel = when (visualQualityMode) {
                VisualQualityMode.AUTO -> strings.visualQualityAutoTitle
                VisualQualityMode.HIGH -> strings.visualQualityHighTitle
                VisualQualityMode.MEDIUM -> strings.visualQualityMediumTitle
                VisualQualityMode.LOW -> strings.visualQualityLowTitle
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (seniorMode) 72.dp else 64.dp)
                    .clip(cardShape)
                    .background(cardBg)
                    .border(if (seniorMode) 2.dp else 1.dp, cardBorder, cardShape)
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenVisualQuality()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("settings_visual_quality_row"),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Drawer3DSquircleIcon(
                        icon = Icons.Filled.Tune,
                        topColor = Drawer3DTokens.CalmTealTop,
                        bottomColor = DawakPrimaryBlue,
                        size = if (seniorMode) 48.dp else 42.dp,
                        cornerRadius = 13.dp
                    )
                    Text(
                        text = strings.drawerVisualQualityTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeQualityLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = dawakSecondaryTextColor(isDark),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Section 2: Notifications (3 switches + expandable time chips when ON)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.notificationsSettingsGroup,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakSubheadingColor(isDark),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(cardBg)
                        .border(if (seniorMode) 2.dp else 1.dp, cardBorder, cardShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("settings_notifications_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // 1. Medication reminders
                        SettingsNotificationRow(
                            title = strings.notifMedicationRemindersTitle,
                            subtitle = strings.notifMedicationRemindersSub,
                            icon = Icons.Filled.Alarm,
                            topColor = Drawer3DTokens.IndigoTop,
                            bottomColor = Drawer3DTokens.IndigoBottom,
                            isDark = isDark,
                            checked = medicationRemindersEnabled,
                            switchTestTag = "notif_switch_medication",
                            onCheckedChange = onToggleMedicationReminders
                        )

                        HorizontalDivider(
                            thickness = if (seniorMode) 1.5.dp else 0.8.dp,
                            color = dawakDividerColor(isDark),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        // 2. Daily medical tip + expandable time chip (visible ONLY when ON)
                        SettingsNotificationRow(
                            title = strings.notifDailyTipTitle,
                            subtitle = strings.notifDailyTipSub,
                            icon = Icons.Filled.Lightbulb,
                            topColor = Drawer3DTokens.AmberTop,
                            bottomColor = Drawer3DTokens.AmberBottom,
                            isDark = isDark,
                            checked = wellnessSettings.dailyTipEnabled,
                            switchTestTag = "notif_switch_daily_tip",
                            onCheckedChange = onToggleDailyTip
                        )

                        AnimatedVisibility(
                            visible = wellnessSettings.dailyTipEnabled,
                            enter = expandVertically(
                                animationSpec = tween(if (reducedMotion) 120 else 240, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(if (reducedMotion) 100 else 200)),
                            exit = shrinkVertically(
                                animationSpec = tween(if (reducedMotion) 100 else 200, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(140))
                        ) {
                            NotificationTimeChipRow(
                                label = strings.notifDailyTipTimeLabel,
                                timeText = HealthTipLibrary.formatHourMinuteWestern(
                                    wellnessSettings.dailyTipHour,
                                    wellnessSettings.dailyTipMinute
                                ),
                                isDark = isDark,
                                testTag = "notif_tip_time_button",
                                onClick = { showTipTimeDialog = true }
                            )
                        }

                        HorizontalDivider(
                            thickness = if (seniorMode) 1.5.dp else 0.8.dp,
                            color = dawakDividerColor(isDark),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        // 3. Water reminder + expandable hours chip (visible ONLY when ON)
                        SettingsNotificationRow(
                            title = strings.notifWaterReminderTitle,
                            subtitle = strings.notifWaterReminderSub,
                            icon = Icons.Filled.WaterDrop,
                            topColor = Drawer3DTokens.TealTop,
                            bottomColor = Drawer3DTokens.TealBottom,
                            isDark = isDark,
                            checked = wellnessSettings.waterReminderEnabled,
                            switchTestTag = "notif_switch_water",
                            onCheckedChange = onToggleWaterReminder
                        )

                        AnimatedVisibility(
                            visible = wellnessSettings.waterReminderEnabled,
                            enter = expandVertically(
                                animationSpec = tween(if (reducedMotion) 120 else 240, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(if (reducedMotion) 100 else 200)),
                            exit = shrinkVertically(
                                animationSpec = tween(if (reducedMotion) 100 else 200, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(140))
                        ) {
                            val slots = remember(wellnessSettings.waterStartHour, wellnessSettings.waterEndHour) {
                                HealthTipLibrary.computeWaterReminderSlots(
                                    wellnessSettings.waterStartHour,
                                    wellnessSettings.waterEndHour
                                )
                            }
                            val slotsText = remember(slots) {
                                slots.joinToString(" · ") {
                                    HealthTipLibrary.formatHourMinuteWestern(it, 0)
                                }
                            }
                            NotificationTimeChipRow(
                                label = strings.notifWaterWindowLabel,
                                timeText = slotsText,
                                isDark = isDark,
                                testTag = "notif_water_hours_button",
                                onClick = { showWaterHoursDialog = true }
                            )
                        }
                    }
                }
            }

            // Section 3: Staff self-service password change (only when logged in as staff)
            if (activeStaff != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (language == AppLanguage.AR) "حساب العاملين" else "Staff Account",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakSubheadingColor(isDark),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(cardBg)
                            .border(if (seniorMode) 2.dp else 1.dp, cardBorder, cardShape)
                            .clickable {
                                onClearChangePasswordState()
                                showChangeStaffPasswordDialog = true
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("settings_staff_change_password_row")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Drawer3DSquircleIcon(
                                icon = Icons.Filled.Key,
                                topColor = Drawer3DTokens.IndigoTop,
                                bottomColor = Drawer3DTokens.IndigoBottom,
                                size = 40.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.changePasswordTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    text = strings.changePasswordSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTipTimeDialog) {
        DailyTipTimePickerDialog(
            initialHour = wellnessSettings.dailyTipHour,
            initialMinute = wellnessSettings.dailyTipMinute,
            isDark = isDark,
            strings = strings,
            onDismiss = { showTipTimeDialog = false },
            onConfirm = { hour, minute ->
                showTipTimeDialog = false
                onUpdateDailyTipTime(hour, minute)
            }
        )
    }

    if (showWaterHoursDialog) {
        WaterHoursPickerDialog(
            initialStartHour = wellnessSettings.waterStartHour,
            initialEndHour = wellnessSettings.waterEndHour,
            isDark = isDark,
            strings = strings,
            onDismiss = { showWaterHoursDialog = false },
            onConfirm = { startHour, endHour ->
                showWaterHoursDialog = false
                onUpdateWaterWindow(startHour, endHour)
            }
        )
    }

    if (showChangeStaffPasswordDialog && activeStaff != null) {
        StaffChangeOwnPasswordDialog(
            isArabic = language == AppLanguage.AR,
            isDark = isDark,
            isSaving = isChangingStaffPassword,
            errorMessage = changeStaffPasswordError,
            isSuccess = changeStaffPasswordSuccess,
            onDismiss = {
                if (!isChangingStaffPassword) {
                    onClearChangePasswordState()
                    showChangeStaffPasswordDialog = false
                }
            },
            onSubmit = onChangeStaffPassword
        )
    }
}

@Composable
private fun StaffChangeOwnPasswordDialog(
    isArabic: Boolean,
    isDark: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    isSuccess: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val strength = remember(newPw) { StaffIdentityUtils.evaluatePasswordStrength(newPw) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else Color(0xFFF6FAFF),
        icon = { Icon(Icons.Filled.Key, contentDescription = null, tint = DawakBrightBlue) },
        title = {
            Text(
                text = if (isArabic) "تغيير كلمة المرور" else "Change Password",
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isSuccess) {
                    Text(
                        text = if (isArabic) "تم تغيير كلمة المرور بنجاح." else "Your password was updated successfully.",
                        color = StatusSuccess,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    DawakTextField(
                        value = currentPw,
                        onValueChange = { currentPw = it; localError = null },
                        label = if (isArabic) "كلمة المرور الحالية" else "Current Password",
                        placeholder = "••••••••",
                        leadingIcon = Icons.Filled.Lock,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        inputTestTag = "staff_change_pw_current",
                        modifier = Modifier.fillMaxWidth()
                    )
                    DawakTextField(
                        value = newPw,
                        onValueChange = { newPw = it; localError = null },
                        label = if (isArabic) "كلمة المرور الجديدة (8 أحرف على الأقل)" else "New Password (min 8 chars)",
                        placeholder = "••••••••",
                        leadingIcon = Icons.Filled.Lock,
                        trailingContent = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(
                                    imageVector = if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = DawakBrightBlue
                                )
                            }
                        },
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        inputTestTag = "staff_change_pw_new",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (newPw.isNotEmpty()) {
                        PasswordStrengthIndicator(strength = strength, isArabic = isArabic, isDark = isDark)
                    }
                    DawakTextField(
                        value = confirmPw,
                        onValueChange = { confirmPw = it; localError = null },
                        label = if (isArabic) "تأكيد كلمة المرور الجديدة" else "Confirm New Password",
                        placeholder = "••••••••",
                        leadingIcon = Icons.Filled.Lock,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        inputTestTag = "staff_change_pw_confirm",
                        modifier = Modifier.fillMaxWidth()
                    )
                    val shownError = localError ?: errorMessage
                    if (!shownError.isNullOrBlank()) {
                        Text(
                            text = shownError,
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isSuccess) {
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "تم" else "Done", fontWeight = FontWeight.Bold, color = DawakBrightBlue)
                }
            } else {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        when {
                            currentPw.isBlank() -> localError = if (isArabic) "أدخل كلمة المرور الحالية" else "Enter current password"
                            newPw.length < 8 -> localError = if (isArabic) "كلمة المرور الجديدة يجب أن تكون 8 أحرف على الأقل" else "New password must be at least 8 characters"
                            newPw != confirmPw -> localError = if (isArabic) "كلمتا المرور غير متطابقتين" else "Passwords do not match"
                            else -> onSubmit(currentPw, newPw)
                        }
                    },
                    modifier = Modifier.testTag("staff_change_pw_submit")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold, color = DawakBrightBlue)
                    }
                }
            }
        },
        dismissButton = {
            if (!isSuccess) {
                TextButton(enabled = !isSaving, onClick = onDismiss) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        }
    )
}

@Composable
private fun LanguageSegmentOption(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = tween(140),
        label = "langSegmentScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> DawakBrightBlue
            isDark -> DawakDarkNavy.copy(alpha = 0.55f)
            else -> DawakSkyBlue.copy(alpha = 0.55f)
        },
        animationSpec = tween(220),
        label = "langSegmentBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) DawakWhite else dawakHeadingColor(isDark),
        animationSpec = tween(220),
        label = "langSegmentText"
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = if (seniorMode) 60.dp else 52.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsNotificationRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    isDark: Boolean,
    checked: Boolean,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val seniorMode = LocalSeniorMode.current
    val rowShape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (seniorMode) 68.dp else 60.dp)
            .clip(rowShape)
            .clickable(role = Role.Switch) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Drawer3DSquircleIcon(
            icon = icon,
            topColor = topColor,
            bottomColor = bottomColor,
            size = if (seniorMode) 48.dp else 42.dp,
            cornerRadius = 13.dp,
            selected = checked
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                maxLines = if (seniorMode) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                maxLines = if (seniorMode) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(next)
            },
            colors = dawakSettingsSwitchColors(isDark),
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Composable
private fun NotificationTimeChipRow(
    label: String,
    timeText: String,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    val haptic = LocalHapticFeedback.current
    val chipShape = RoundedCornerShape(14.dp)
    val chipBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakSkyBlue
        isDark -> DawakPrimaryBlue.copy(alpha = 0.28f)
        else -> DawakSkyBlue.copy(alpha = 0.65f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 8.dp)
            .defaultMinSize(minHeight = if (seniorMode) 56.dp else 48.dp)
            .clip(chipShape)
            .background(chipBg)
            .clickable(role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                modifier = Modifier.size(if (seniorMode) 22.dp else 18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isDark) DawakWhite else DawakPrimaryBlue,
                maxLines = 1
            )
        }
    }
}
