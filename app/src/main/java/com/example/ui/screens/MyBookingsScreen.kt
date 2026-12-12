package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.config.PharmacyConfig
import com.example.data.local.BookingStatus
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.screens.ALL_MEDICAL_SERVICES
import com.example.ui.components.BookingRequestCard
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.ProposeDateTimeDialog
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.BookingDateTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    bookings: List<ServiceBookingEntity>,
    ownerUser: UserEntity? = null,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onAcceptProposedTime: (Long) -> Unit,
    onCounterProposeTime: (bookingId: Long, newDate: String, newTime: String, customerNote: String) -> Unit,
    onCancelBooking: (Long) -> Unit,
    onMarkRead: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    var selectedFilter by remember { mutableStateOf("all") }
    var counterProposeTarget by remember { mutableStateOf<ServiceBookingEntity?>(null) }

    LaunchedEffect(bookings) {
        if (bookings.any { it.customerUnread }) {
            onMarkRead()
        }
    }

    val filteredBookings = remember(bookings, selectedFilter) {
        when (selectedFilter) {
            "pending" -> bookings.filter { BookingStatus.normalize(it.status) == BookingStatus.PENDING }
            "proposed" -> bookings.filter { BookingStatus.normalize(it.status) == BookingStatus.PROPOSED }
            "accepted" -> bookings.filter { BookingStatus.normalize(it.status) == BookingStatus.ACCEPTED }
            "history" -> bookings.filter {
                BookingStatus.normalize(it.status) in listOf(
                    BookingStatus.COMPLETED,
                    BookingStatus.DECLINED,
                    BookingStatus.CANCELLED
                )
            }
            else -> bookings
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
                    titleContentColor = dawakHeadingColor(isDark),
                    navigationIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue
                ),
                title = {
                    Text(
                        text = strings.myBookings,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("my_bookings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack
                        )
                    }
                }
            )
        },
        bottomBar = {
            // Floating Bottom Segmented Filter Bar replacing top filter bar
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (isDark) DawakDarkNavy.copy(alpha = 0.94f) else DawakWhite.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.4f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filters = listOf(
                        "all" to strings.filterAll,
                        "proposed" to strings.statusProposed,
                        "pending" to strings.statusPending,
                        "accepted" to strings.statusAccepted,
                        "history" to strings.filterHistory
                    )
                    filters.forEach { (key, label) ->
                        val selected = selectedFilter == key
                        val btnBg by animateColorAsState(
                            targetValue = if (selected) DawakBrightBlue else Color.Transparent,
                            animationSpec = tween(200),
                            label = "segmentBg"
                        )
                        val textColor = if (selected) DawakWhite else dawakSecondaryTextColor(isDark)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = btnBg,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFilter = key
                                }
                                .testTag("bookings_filter_$key"),
                            contentColor = textColor
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(
                visible = filteredBookings.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                DawakEmptyState(
                    title = strings.noBookingsTitle,
                    subtitle = strings.noBookingsSub,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                )
            }
            if (filteredBookings.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredBookings, key = { it.id }) { booking ->
                        BookingRequestCard(
                            booking = booking,
                            isOwnerView = false,
                            language = language,
                            strings = strings,
                            ownerUser = ownerUser,
                            onCustomerAcceptProposed = onAcceptProposedTime,
                            onCustomerSuggestAgain = { counterProposeTarget = it },
                            onCustomerCancel = onCancelBooking,
                            onAddToCalendar = { b ->
                                val serviceDef = ALL_MEDICAL_SERVICES.firstOrNull { it.type == b.serviceType }
                                val serviceTitle = serviceDef?.let {
                                    if (language == AppLanguage.AR) it.titleAr else it.titleEn
                                } ?: b.serviceType
                                val location = if (language == AppLanguage.AR) {
                                    PharmacyConfig.PHARMACY_ADDRESS_AR
                                } else {
                                    PharmacyConfig.PHARMACY_ADDRESS_EN
                                }
                                val intent = BookingDateTimeUtils.createCalendarInsertIntent(
                                    title = "${strings.pharmacyName}: $serviceTitle",
                                    description = b.pharmacistMessage.ifBlank { b.notes },
                                    location = location,
                                    dateStr = b.scheduledDate,
                                    timeStr = b.scheduledTime
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    onShowMessage(strings.noCalendarAppFound)
                                } catch (_: Exception) {
                                    onShowMessage(strings.noCalendarAppFound)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    counterProposeTarget?.let { target ->
        ProposeDateTimeDialog(
            title = strings.suggestAnotherTimeAgain,
            initialDate = target.proposedDate.ifBlank { target.scheduledDate },
            initialTime = target.proposedTime.ifBlank { target.scheduledTime },
            isOwnerMode = false,
            language = language,
            strings = strings,
            onDismiss = { counterProposeTarget = null },
            onSubmit = { date, time, note ->
                onCounterProposeTime(target.id, date, time, note)
                counterProposeTarget = null
            }
        )
    }
}
