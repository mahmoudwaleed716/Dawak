package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.preferences.WellnessNotificationSettings
import com.example.i18n.Strings
import com.example.notifications.HealthTipLibrary
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor

@Composable
fun SolidSeniorModeRow(
    isDark: Boolean,
    seniorModeEnabled: Boolean,
    strings: Strings,
    onToggleSeniorMode: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val seniorMode = LocalSeniorMode.current
    val rowShape = RoundedCornerShape(15.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (seniorMode) 64.dp else 56.dp)
            .clip(rowShape)
            .clickable(role = Role.Switch) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleSeniorMode(!seniorModeEnabled)
            }
            .padding(horizontal = if (seniorMode) 12.dp else 10.dp, vertical = if (seniorMode) 10.dp else 8.dp)
            .testTag("drawer_senior_mode_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Drawer3DSquircleIcon(
            icon = Icons.Filled.AccessibilityNew,
            topColor = Drawer3DTokens.EmeraldTop,
            bottomColor = Drawer3DTokens.EmeraldBottom,
            size = if (seniorMode) 48.dp else 42.dp,
            cornerRadius = 13.dp,
            selected = seniorModeEnabled
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = strings.seniorModeTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (seniorMode || seniorModeEnabled) FontWeight.Bold else FontWeight.SemiBold,
                color = dawakHeadingColor(isDark),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (seniorModeEnabled) strings.seniorModeSubOn else strings.seniorModeSubOff,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = seniorModeEnabled,
            onCheckedChange = { checked ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleSeniorMode(checked)
            },
            colors = dawakSettingsSwitchColors(isDark),
            modifier = Modifier.testTag("drawer_senior_mode_toggle")
        )
    }
}

@Composable
fun DrawerNotificationsSection(
    isDark: Boolean,
    strings: Strings,
    medicationRemindersEnabled: Boolean,
    wellnessSettings: WellnessNotificationSettings,
    entranceAlpha: Float,
    entranceTranslationY: Float,
    onToggleMedicationReminders: (Boolean) -> Unit,
    onToggleDailyTip: (Boolean) -> Unit,
    onUpdateDailyTipTime: (hour: Int, minute: Int) -> Unit,
    onToggleWaterReminder: (Boolean) -> Unit,
    onUpdateWaterWindow: (startHour: Int, endHour: Int) -> Unit
) {
    var showTipTimeDialog by remember { mutableStateOf(false) }
    var showWaterHoursDialog by remember { mutableStateOf(false) }

    DrawerSectionTitle(
        title = strings.notificationsSettingsGroup,
        isDark = isDark,
        entranceAlpha = entranceAlpha,
        entranceTranslationY = entranceTranslationY
    )

    DrawerSolidGroupCard(
        isDark = isDark,
        entranceAlpha = entranceAlpha,
        entranceTranslationY = entranceTranslationY,
        modifier = Modifier.testTag("drawer_notifications_section")
    ) {
        NotificationToggleRow(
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

        DrawerGroupDivider(isDark = isDark)

        NotificationToggleRow(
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

        if (wellnessSettings.dailyTipEnabled) {
            NotificationSubSettingButton(
                label = strings.notifDailyTipTimeLabel,
                valueText = HealthTipLibrary.formatHourMinuteWestern(
                    wellnessSettings.dailyTipHour,
                    wellnessSettings.dailyTipMinute
                ),
                previewText = null,
                isDark = isDark,
                testTag = "notif_tip_time_button",
                onClick = { showTipTimeDialog = true }
            )
        }

        DrawerGroupDivider(isDark = isDark)

        NotificationToggleRow(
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

        if (wellnessSettings.waterReminderEnabled) {
            val slots = HealthTipLibrary.computeWaterReminderSlots(
                wellnessSettings.waterStartHour,
                wellnessSettings.waterEndHour
            )
            val windowText = "${HealthTipLibrary.formatHourMinuteWestern(wellnessSettings.waterStartHour, 0)} – ${HealthTipLibrary.formatHourMinuteWestern(wellnessSettings.waterEndHour, 0)}"
            val slotsText = slots.joinToString(" • ") { HealthTipLibrary.formatHourMinuteWestern(it, 0) }
            NotificationSubSettingButton(
                label = strings.notifWaterWindowLabel,
                valueText = windowText,
                previewText = slotsText,
                isDark = isDark,
                testTag = "notif_water_hours_button",
                onClick = { showWaterHoursDialog = true }
            )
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
}

@Composable
private fun NotificationToggleRow(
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
    val rowShape = RoundedCornerShape(15.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (seniorMode) 64.dp else 54.dp)
            .clip(rowShape)
            .clickable(role = Role.Switch) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = if (seniorMode) 12.dp else 10.dp, vertical = if (seniorMode) 10.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Drawer3DSquircleIcon(
            icon = icon,
            topColor = topColor,
            bottomColor = bottomColor,
            size = if (seniorMode) 48.dp else 40.dp,
            cornerRadius = 13.dp,
            selected = checked
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (seniorMode) FontWeight.Bold else FontWeight.SemiBold,
                color = dawakHeadingColor(isDark),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                maxLines = 2,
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
private fun NotificationSubSettingButton(
    label: String,
    valueText: String,
    previewText: String?,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    val shape = RoundedCornerShape(13.dp)
    val bgColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakSkyBlue
        isDark -> DawakPrimaryBlue.copy(alpha = 0.24f)
        else -> DawakSkyBlue.copy(alpha = 0.55f)
    }
    val borderColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakBrightBlue.copy(alpha = 0.45f)
        else -> DawakPrimaryBlue.copy(alpha = 0.28f)
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (seniorMode) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, bottom = 6.dp)
            .defaultMinSize(minHeight = if (seniorMode) 56.dp else 48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (seniorMode) 10.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.size(if (seniorMode) 24.dp else 18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakWhite else DawakPrimaryBlue
                    )
                }
            }
            if (!previewText.isNullOrBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyTipTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    isDark: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    val pickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        modifier = Modifier.testTag("daily_tip_time_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.notifPickTimeTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TimePicker(
                    state = pickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.5f),
                        selectorColor = DawakBrightBlue,
                        containerColor = Color.Transparent,
                        timeSelectorSelectedContainerColor = DawakBrightBlue,
                        timeSelectorUnselectedContainerColor = if (isDark) DawakDarkNavy else DawakSkyBlue,
                        timeSelectorSelectedContentColor = DawakWhite,
                        timeSelectorUnselectedContentColor = dawakHeadingColor(isDark),
                        clockDialSelectedContentColor = DawakWhite,
                        clockDialUnselectedContentColor = dawakHeadingColor(isDark)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (seniorMode) 2.dp else 1.dp,
                        if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = if (seniorMode) 56.dp else 48.dp)
                ) {
                    Text(
                        text = strings.cancel,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }
                RoyalGradientButton(
                    onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_tip_time_button")
                ) {
                    Text(
                        text = strings.save,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterHoursPickerDialog(
    initialStartHour: Int,
    initialEndHour: Int,
    isDark: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    val initialSanitized = HealthTipLibrary.sanitizeWaterWindow(initialStartHour, initialEndHour)
    var startHour by remember { mutableIntStateOf(initialSanitized.first) }
    var endHour by remember { mutableIntStateOf(initialSanitized.second) }
    val previewSlots = HealthTipLibrary.computeWaterReminderSlots(startHour, endHour)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        modifier = Modifier.testTag("water_hours_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.notifPickWaterHoursTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )

            HourStepperRow(
                label = strings.notifWaterStartLabel,
                hour = startHour,
                canDecrease = startHour > 5,
                canIncrease = startHour < 17 && startHour + 1 <= endHour,
                isDark = isDark,
                decreaseTag = "water_start_minus",
                increaseTag = "water_start_plus",
                onDecrease = { startHour = (startHour - 1).coerceAtLeast(5) },
                onIncrease = {
                    val next = (startHour + 1).coerceAtMost(17)
                    startHour = next
                    if (endHour < next) endHour = next
                }
            )

            HourStepperRow(
                label = strings.notifWaterEndLabel,
                hour = endHour,
                canDecrease = endHour > startHour && endHour > 12,
                canIncrease = endHour < 23,
                isDark = isDark,
                decreaseTag = "water_end_minus",
                increaseTag = "water_end_plus",
                onDecrease = { endHour = (endHour - 1).coerceAtLeast(maxOf(startHour, 12)) },
                onIncrease = { endHour = (endHour + 1).coerceAtMost(23) }
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.65f),
                border = BorderStroke(
                    if (seniorMode) 1.5.dp else 1.dp,
                    if (isDark) DawakSkyBlue.copy(alpha = 0.5f) else DawakPrimaryBlue.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.notifSchedulePreviewLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakSubheadingColor(isDark)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = previewSlots.joinToString(" • ") {
                                HealthTipLibrary.formatHourMinuteWestern(it, 0)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (seniorMode) 2.dp else 1.dp,
                        if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = if (seniorMode) 56.dp else 48.dp)
                ) {
                    Text(
                        text = strings.cancel,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }
                RoyalGradientButton(
                    onClick = { onConfirm(startHour, endHour) },
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_water_hours_button")
                ) {
                    Text(
                        text = strings.save,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    isDark: Boolean,
    decreaseTag: String,
    increaseTag: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (seniorMode) 56.dp else 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = dawakHeadingColor(isDark),
            modifier = Modifier.weight(1f)
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onDecrease,
                    enabled = canDecrease,
                    modifier = Modifier.testTag(decreaseTag)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = label,
                        tint = if (canDecrease) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark).copy(alpha = 0.4f),
                        modifier = Modifier.size(if (seniorMode) 28.dp else 22.dp)
                    )
                }
                Text(
                    text = HealthTipLibrary.formatHourMinuteWestern(hour, 0),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) DawakWhite else DawakPrimaryBlue
                )
                IconButton(
                    onClick = onIncrease,
                    enabled = canIncrease,
                    modifier = Modifier.testTag(increaseTag)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = label,
                        tint = if (canIncrease) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark).copy(alpha = 0.4f),
                        modifier = Modifier.size(if (seniorMode) 28.dp else 22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDialogContainer(
    isDark: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    val shape = RoundedCornerShape(DawakTokens.RadiusDialog)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .clip(shape)
            .background(
                if (seniorMode) {
                    Brush.verticalGradient(
                        if (isDark) listOf(DawakTokens.SeniorDarkSurface, DawakTokens.SeniorDarkSurfaceElevated)
                        else listOf(DawakWhite, DawakWhite)
                    )
                } else {
                    Brush.verticalGradient(
                        if (isDark) listOf(Color(0xFF0A3260), DawakDeepestNavy)
                        else listOf(DawakWhite, Color(0xFFF3F9FF))
                    )
                }
            )
            .border(
                width = if (seniorMode) 2.dp else 1.dp,
                color = when {
                    seniorMode && isDark -> DawakTokens.SeniorDarkBorder
                    seniorMode -> DawakTokens.SeniorLightBorder
                    isDark -> DawakSkyBlue.copy(alpha = 0.28f)
                    else -> DawakPrimaryBlue.copy(alpha = 0.22f)
                },
                shape = shape
            )
            .testTag(testTag)
    ) {
        content()
    }
}

@Composable
fun dawakSettingsSwitchColors(isDark: Boolean) = SwitchDefaults.colors(
    checkedThumbColor = DawakWhite,
    checkedTrackColor = DawakBrightBlue,
    checkedBorderColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
    uncheckedThumbColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
    uncheckedTrackColor = if (isDark) DawakDeepestNavy else DawakSkyBlue,
    uncheckedBorderColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
)
