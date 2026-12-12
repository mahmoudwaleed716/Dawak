package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookingStatus
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.screens.ALL_MEDICAL_SERVICES
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import com.example.util.BookingDateTimeUtils
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DawakDatePickerDialog(
    initialDateStr: String,
    strings: Strings,
    onConfirmDateStr: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val todayUtc = remember { BookingDateTimeUtils.startOfTodayUtcMillis() }
    val initialUtc = remember(initialDateStr) {
        val candidate = BookingDateTimeUtils.dateStringToUtcPickerMillis(initialDateStr)
        if (candidate != null && candidate >= todayUtc) candidate else todayUtc
    }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtc,
        yearRange = currentYear..(currentYear + 5),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis >= BookingDateTimeUtils.startOfTodayUtcMillis()
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year >= currentYear
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(
            containerColor = if (isDark) DawakDarkNavy else DawakWhite
        ),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val chosen = BookingDateTimeUtils.utcPickerMillisToDateString(millis)
                        if (!BookingDateTimeUtils.isDateInPast(chosen)) {
                            onConfirmDateStr(chosen)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("date_picker_confirm_button")
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DawakTimePickerDialog(
    selectedDateStr: String,
    initialTimeStr: String,
    strings: Strings,
    onConfirmTimeStr: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val (initHour, initMin) = remember(initialTimeStr) {
        BookingDateTimeUtils.parseTimeParts(initialTimeStr) ?: (12 to 0)
    }
    val timePickerState = rememberTimePickerState(
        initialHour = initHour,
        initialMinute = initMin,
        is24Hour = false
    )
    var pastError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        title = {
            Text(strings.pickTime, fontWeight = FontWeight.Bold, color = dawakHeadingColor(isDark))
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimePicker(state = timePickerState)
                if (pastError != null) {
                    Text(
                        text = pastError!!,
                        color = StatusError,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val formatted = BookingDateTimeUtils.toCanonicalTime(
                        timePickerState.hour,
                        timePickerState.minute
                    )
                    if (BookingDateTimeUtils.isDateTimeInPast(selectedDateStr, formatted)) {
                        pastError = strings.errPastDateTime
                    } else {
                        pastError = null
                        onConfirmTimeStr(formatted)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("time_picker_confirm_button")
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun BookingStatusChip(
    status: String,
    strings: Strings,
    modifier: Modifier = Modifier
) {
    val normalized = BookingStatus.normalize(status)
    val (label, targetColor) = when (normalized) {
        BookingStatus.ACCEPTED -> strings.statusAccepted to StatusSuccess
        BookingStatus.PROPOSED -> strings.statusProposed to DawakBrightBlue
        BookingStatus.DECLINED -> strings.statusDeclined to StatusError
        BookingStatus.COMPLETED -> strings.statusCompleted to DawakPrimaryBlue
        BookingStatus.CANCELLED -> strings.statusCancelled to MaterialTheme.colorScheme.outline
        else -> strings.statusPending to StatusWarning
    }
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 280),
        label = "bookingStatusColor"
    )

    AnimatedContent(
        targetState = label,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
        modifier = modifier,
        label = "bookingStatusText"
    ) { text ->
        RoyalStatusBadge(
            label = text,
            color = animatedColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProposeDateTimeDialog(
    title: String,
    initialDate: String,
    initialTime: String,
    isOwnerMode: Boolean,
    language: AppLanguage,
    strings: Strings,
    onDismiss: () -> Unit,
    onSubmit: (date: String, time: String, message: String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val fallbackDate = remember(initialDate) {
        if (initialDate.isNotBlank() && !BookingDateTimeUtils.isDateInPast(initialDate)) initialDate
        else BookingDateTimeUtils.addDaysDateString(1)
    }
    val fallbackTime = remember(initialTime) {
        if (initialTime.isNotBlank() && !BookingDateTimeUtils.isDateTimeInPast(fallbackDate, initialTime)) initialTime
        else "10:00"
    }

    var chosenDate by remember { mutableStateOf(fallbackDate) }
    var chosenTime by remember { mutableStateOf(fallbackTime) }
    var message by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        title = { Text(title, fontWeight = FontWeight.Bold, color = dawakHeadingColor(isDark)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DawakSelectorField(
                        label = strings.pickDate,
                        value = BookingDateTimeUtils.formatDisplayDate(chosenDate, language),
                        leadingIcon = Icons.Filled.CalendarMonth,
                        onClick = { showDatePicker = true },
                        buttonTestTag = "propose_pick_date_btn",
                        modifier = Modifier.weight(1f)
                    )
                    DawakSelectorField(
                        label = strings.pickTime,
                        value = BookingDateTimeUtils.formatDisplayTime(chosenTime, language),
                        leadingIcon = Icons.Filled.AccessTime,
                        onClick = { showTimePicker = true },
                        enforceLtrValue = true,
                        buttonTestTag = "propose_pick_time_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isOwnerMode) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { message = strings.presetAvailableAtThisTime },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = DawakBrightBlue.copy(alpha = 0.14f),
                                labelColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                            ),
                            label = { Text(strings.presetAvailableAtThisTime) }
                        )
                    }
                }

                DawakTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = if (isOwnerMode) strings.optionalMessageHint else strings.customerNoteOptional,
                    optionalLabel = strings.optionalTag,
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    maxLength = 200,
                    inputTestTag = "propose_message_input",
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = StatusError,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            RoyalGradientButton(
                onClick = {
                    if (BookingDateTimeUtils.isDateTimeInPast(chosenDate, chosenTime)) {
                        errorMsg = strings.errPastDateTime
                    } else {
                        errorMsg = null
                        onSubmit(chosenDate, chosenTime, message)
                    }
                },
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("propose_submit_button")
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold, color = DawakWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )

    if (showDatePicker) {
        DawakDatePickerDialog(
            initialDateStr = chosenDate,
            strings = strings,
            onConfirmDateStr = {
                chosenDate = it
                errorMsg = null
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        DawakTimePickerDialog(
            selectedDateStr = chosenDate,
            initialTimeStr = chosenTime,
            strings = strings,
            onConfirmTimeStr = {
                chosenTime = it
                errorMsg = null
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
fun DeclineReasonDialog(
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirmDecline: (reason: String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        title = { Text(strings.declineAction, fontWeight = FontWeight.Bold, color = dawakHeadingColor(isDark)) },
        text = {
            DawakTextField(
                value = reason,
                onValueChange = { reason = it },
                label = strings.declineReasonHint,
                optionalLabel = strings.optionalTag,
                singleLine = false,
                minLines = 3,
                maxLines = 4,
                maxLength = 200,
                inputTestTag = "decline_reason_input",
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDecline(reason) },
                colors = ButtonDefaults.buttonColors(containerColor = StatusError, contentColor = DawakWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("decline_confirm_button")
            ) {
                Text(strings.declineAction, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingRequestCard(
    booking: ServiceBookingEntity,
    isOwnerView: Boolean,
    language: AppLanguage,
    strings: Strings,
    customerUser: UserEntity? = null,
    ownerUser: UserEntity? = null,
    onOwnerAccept: ((Long) -> Unit)? = null,
    onOwnerPropose: ((ServiceBookingEntity) -> Unit)? = null,
    onOwnerDecline: ((ServiceBookingEntity) -> Unit)? = null,
    onOwnerMarkCompleted: ((Long) -> Unit)? = null,
    onOwnerCancel: ((Long) -> Unit)? = null,
    onCustomerAcceptProposed: ((Long) -> Unit)? = null,
    onCustomerSuggestAgain: ((ServiceBookingEntity) -> Unit)? = null,
    onCustomerCancel: ((Long) -> Unit)? = null,
    onAddToCalendar: ((ServiceBookingEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val normalizedStatus = BookingStatus.normalize(booking.status)
    val serviceDef = ALL_MEDICAL_SERVICES.firstOrNull { it.type == booking.serviceType }
    val serviceTitle = serviceDef?.let { if (language == AppLanguage.AR) it.titleAr else it.titleEn }
        ?: booking.serviceType

    val (badgeTop, badgeBottom) = when (booking.serviceType) {
        "blood_pressure" -> Healthcare3DPalette.FavoritesTop to Healthcare3DPalette.FavoritesBottom
        "glucose" -> Healthcare3DPalette.LabTop to Healthcare3DPalette.LabBottom
        "injections" -> Healthcare3DPalette.SuppliesTop to Healthcare3DPalette.SuppliesBottom
        "home_nursing" -> Healthcare3DPalette.NursingTop to Healthcare3DPalette.NursingBottom
        else -> Healthcare3DPalette.MedicineTop to Healthcare3DPalette.MedicineBottom
    }

    val isUnread = if (isOwnerView) booking.ownerUnread else booking.customerUnread
    val innerGlassBg = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else badgeTop.copy(alpha = 0.08f)
    val innerGlassBorder = badgeTop.copy(alpha = if (isDark) 0.28f else 0.22f)

    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = isUnread,
        accentGlow = isUnread,
        accentColor = badgeTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Service icon + title + fee + Status chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (serviceDef != null) {
                        Icon3DBadge(
                            icon = serviceDef.icon,
                            topColor = badgeTop,
                            bottomColor = badgeBottom,
                            size = 42.dp,
                            iconSize = 20.dp,
                            cornerRadius = 12.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = serviceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (serviceDef != null) {
                                Text(
                                    text = formatPrice(serviceDef.fee, strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakPriceColor(isDark),
                                    modifier = Modifier.testTag("booking_card_price_${booking.id}")
                                )
                            }
                        }
                        Text(
                            text = "${strings.createdAtLabel}: ${BookingDateTimeUtils.formatTimestamp(booking.createdAt, language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                BookingStatusChip(status = normalizedStatus, strings = strings)
            }

            // Customer name & quick call/WhatsApp in Owner View
            if (isOwnerView) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = innerGlassBg,
                    border = BorderStroke(1.dp, innerGlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DawakUserAvatar(
                                user = customerUser,
                                size = 40.dp,
                                borderWidth = 1.8.dp,
                                showGlow = false,
                                contentDescription = booking.customerName,
                                testTagPrefix = "booking_customer_avatar_${booking.id}"
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = booking.customerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    text = booking.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${booking.phone.trim()}"))
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("call_customer_${booking.id}")
                            ) {
                                Icon(Icons.Filled.Phone, contentDescription = strings.callCustomer, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.callCustomer, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(BookingDateTimeUtils.toWhatsAppUrl(booking.phone))
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("whatsapp_customer_${booking.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Chat,
                                    contentDescription = strings.whatsAppCustomer,
                                    tint = DawakBrightBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.whatsAppCustomer, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Requested / Confirmed Date & Time
            val timeLabel = if (normalizedStatus == BookingStatus.ACCEPTED) {
                strings.confirmedDateTime
            } else {
                strings.requestedDateTime
            }
            val formattedPrimary = BookingDateTimeUtils.formatCombinedDateTime(
                booking.scheduledDate,
                booking.scheduledTime,
                language
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (normalizedStatus == BookingStatus.ACCEPTED) {
                    StatusSuccess.copy(alpha = if (isDark) 0.16f else 0.12f)
                } else {
                    innerGlassBg
                },
                border = BorderStroke(
                    1.dp,
                    if (normalizedStatus == BookingStatus.ACCEPTED) StatusSuccess.copy(alpha = 0.35f) else innerGlassBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (normalizedStatus == BookingStatus.ACCEPTED) Icons.Filled.EventAvailable else Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = if (normalizedStatus == BookingStatus.ACCEPTED) StatusSuccess else badgeTop,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = formattedPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        if (normalizedStatus == BookingStatus.ACCEPTED && !isOwnerView) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.reminderScheduledNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusSuccess
                                )
                            }
                        }
                    }
                }
            }

            // Optional Alternative Date/Time
            if (booking.alternativeDateTime.isNotBlank()) {
                Text(
                    text = "${strings.alternativeTimeOptional}: ${
                        BookingDateTimeUtils.formatAlternativeDateTime(booking.alternativeDateTime, language)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }

            // Proposed New Time by Pharmacist
            if (normalizedStatus == BookingStatus.PROPOSED && booking.proposedDate.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AccentTurquoise.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.ScheduleSend,
                            contentDescription = null,
                            tint = AccentTurquoise,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.proposedDateTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSubheadingColor(isDark),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = BookingDateTimeUtils.formatCombinedDateTime(
                                    booking.proposedDate,
                                    booking.proposedTime,
                                    language
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                    }
                }
            }

            // Pharmacist message & Customer notes
            if (booking.pharmacistMessage.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DawakBrightBlue.copy(alpha = if (isDark) 0.18f else 0.10f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DawakUserAvatar(
                            user = ownerUser,
                            size = 28.dp,
                            borderWidth = 1.5.dp,
                            showGlow = false,
                            contentDescription = strings.pharmacistMessageLabel,
                            testTagPrefix = "booking_pharmacist_avatar_${booking.id}"
                        )
                        Text(
                            text = "${strings.pharmacistMessageLabel}: ${booking.pharmacistMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakBodyColor(isDark),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (booking.notes.isNotBlank()) {
                Text(
                    text = "${strings.notesOptional}: ${booking.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }

            // Action Buttons
            if (isOwnerView) {
                when (normalizedStatus) {
                    BookingStatus.PENDING, BookingStatus.PROPOSED -> {
                        RoyalSectionDivider(accentColor = badgeTop)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOwnerAccept?.invoke(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = DawakWhite),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("accept_booking_${booking.id}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.acceptTimeAction, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOwnerPropose?.invoke(booking) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("propose_booking_${booking.id}")
                            ) {
                                Icon(Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.suggestAnotherTimeAction)
                            }
                            OutlinedButton(
                                onClick = { onOwnerDecline?.invoke(booking) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("decline_booking_${booking.id}")
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.declineAction)
                            }
                        }
                    }

                    BookingStatus.ACCEPTED -> {
                        RoyalSectionDivider(accentColor = badgeTop)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoyalGradientButton(
                                onClick = { onOwnerMarkCompleted?.invoke(booking.id) },
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("complete_booking_${booking.id}")
                            ) {
                                Text(strings.markCompletedAction, fontWeight = FontWeight.Bold, color = DawakWhite)
                            }
                            OutlinedButton(
                                onClick = { onOwnerPropose?.invoke(booking) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("propose_booking_${booking.id}")
                            ) {
                                Text(strings.suggestAnotherTimeAction)
                            }
                            OutlinedButton(
                                onClick = { onOwnerCancel?.invoke(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("owner_cancel_booking_${booking.id}")
                            ) {
                                Text(strings.cancelBookingAction)
                            }
                        }
                    }
                }
            } else {
                // Customer Actions
                when (normalizedStatus) {
                    BookingStatus.PROPOSED -> {
                        RoyalSectionDivider(accentColor = badgeTop)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onCustomerAcceptProposed?.invoke(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = DawakWhite),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_accept_proposed_${booking.id}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.acceptProposedTime, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onCustomerSuggestAgain?.invoke(booking) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_propose_again_${booking.id}")
                            ) {
                                Icon(Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.suggestAnotherTimeAgain)
                            }
                            OutlinedButton(
                                onClick = { onCustomerCancel?.invoke(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_cancel_booking_${booking.id}")
                            ) {
                                Text(strings.cancel)
                            }
                        }
                    }

                    BookingStatus.ACCEPTED -> {
                        RoyalSectionDivider(accentColor = badgeTop)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoyalGradientButton(
                                onClick = { onAddToCalendar?.invoke(booking) },
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("add_calendar_${booking.id}")
                            ) {
                                Icon(Icons.Filled.EventAvailable, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.addToCalendar, fontWeight = FontWeight.Bold, color = DawakWhite)
                            }
                            OutlinedButton(
                                onClick = { onCustomerCancel?.invoke(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_cancel_booking_${booking.id}")
                            ) {
                                Text(strings.cancelBookingAction)
                            }
                        }
                    }

                    BookingStatus.PENDING -> {
                        RoyalSectionDivider(accentColor = badgeTop)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onCustomerSuggestAgain?.invoke(booking) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_propose_again_${booking.id}")
                            ) {
                                Icon(Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.suggestAnotherTimeAgain)
                            }
                            OutlinedButton(
                                onClick = { onCustomerCancel?.invoke(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_cancel_booking_${booking.id}")
                            ) {
                                Text(strings.cancelBookingAction)
                            }
                        }
                    }
                }
            }
        }
    }
}
