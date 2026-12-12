package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.config.PharmacyConfig
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.components.BackgroundPerfMonitor
import com.example.ui.components.BookingRequestCard
import com.example.ui.components.BookingStatusChip
import com.example.ui.components.DawakDashedActionButton
import com.example.ui.components.DawakDatePickerDialog
import com.example.ui.components.DawakFieldLabel
import com.example.ui.components.DawakSelectorField
import com.example.ui.components.DawakTextField
import com.example.ui.components.DawakTimePickerDialog
import com.example.ui.components.LocalBottomNavContentPadding
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.ProposeDateTimeDialog
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.formatPrice
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.components.royalStaggeredEntrance
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import com.example.util.BookingDateTimeUtils

data class MedicalServiceDef(
    val type: String,
    val titleEn: String,
    val titleAr: String,
    val descEn: String,
    val descAr: String,
    val fee: Double,
    val icon: ImageVector,
    val category: ServiceCategory = ServiceCategory.MEASUREMENTS
)

val ALL_MEDICAL_SERVICES = listOf(
    MedicalServiceDef(
        type = "blood_pressure",
        titleEn = "Blood Pressure Check",
        titleAr = "قياس ضغط الدم",
        descEn = "Calibrated digital & manual cuff reading with pharmacist log.",
        descAr = "متابعة وتوثيق القراءات",
        fee = 40.0,
        icon = Icons.Filled.Favorite,
        category = ServiceCategory.MEASUREMENTS
    ),
    MedicalServiceDef(
        type = "glucose",
        titleEn = "Blood Glucose Check",
        titleAr = "قياس سكر الدم",
        descEn = "Rapid fasting or post-meal capillary glucose test.",
        descAr = "تحليل سريع صائم أو فاطر",
        fee = 40.0,
        icon = Icons.Filled.Bloodtype,
        category = ServiceCategory.MEASUREMENTS
    ),
    MedicalServiceDef(
        type = "injections",
        titleEn = "IM / IV Injections",
        titleAr = "إعطاء الحقن الطبية",
        descEn = "Safe sterile intramuscular or prescribed injection administration.",
        descAr = "عضلية ووريدية بأمان",
        fee = 50.0,
        icon = Icons.Filled.Vaccines,
        category = ServiceCategory.INJECTIONS
    ),
    MedicalServiceDef(
        type = "home_nursing",
        titleEn = "Home Nursing Visit",
        titleAr = "التمريض المنزلي",
        descEn = "Certified nurse home visit for wound care, IV drips, & vitals.",
        descAr = "زيارة ممرض مخصص لحد باب بيتك",
        fee = 150.0,
        icon = Icons.Filled.HomeRepairService,
        category = ServiceCategory.NURSING
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    bookings: List<ServiceBookingEntity>,
    currentUser: UserEntity?,
    lastSubmittedBooking: ServiceBookingEntity?,
    language: AppLanguage,
    strings: Strings,
    scrollToTopTrigger: Int = 0,
    onBookService: (
        serviceType: String,
        name: String,
        phone: String,
        date: String,
        time: String,
        notes: String,
        alternativeDate: String,
        alternativeTime: String
    ) -> Unit,
    onDismissSubmittedSummary: () -> Unit,
    onOpenMyBookings: () -> Unit,
    onCustomerAcceptProposed: (Long) -> Unit,
    onCustomerCounterPropose: (Long, String, String, String) -> Unit,
    onCustomerCancelBooking: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    onStartPharmacistChat: () -> Unit = {},
    unreadChatCount: Int = 0
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberPrefersReducedMotion()
    val palette = rememberServicesPalette()
    var activeBookingService by remember { mutableStateOf<MedicalServiceDef?>(null) }
    var counterProposeTarget by remember { mutableStateOf<ServiceBookingEntity?>(null) }
    var selectedCategory by remember { mutableStateOf(ServiceCategory.ALL) }
    var currentBpm by remember { mutableIntStateOf(72) }

    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var activeLocalTouch by remember { mutableStateOf<Offset?>(null) }
    var activeWindowTouch by remember { mutableStateOf<Offset?>(null) }
    var shockwaveSeq by remember { mutableIntStateOf(0) }
    var shockwaveSignal by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    var isLowQuality by remember { mutableStateOf(false) }
    var lowFpsStreak by remember { mutableIntStateOf(0) }
    var highFpsStreak by remember { mutableIntStateOf(0) }
    val effectiveLowQuality = isLowQuality || BackgroundPerfMonitor.nonEssentialEffectsDisabled

    val filteredServices = remember(selectedCategory) {
        if (selectedCategory == ServiceCategory.ALL) {
            ALL_MEDICAL_SERVICES
        } else {
            ALL_MEDICAL_SERVICES.filter { it.category == selectedCategory }
        }
    }

    val listState = rememberLazyListState()
    ObserveScrollForBackgroundPerf(
        isScrollInProgress = listState.isScrollInProgress,
        scrollIndex = listState.firstVisibleItemIndex,
        scrollOffsetPx = listState.firstVisibleItemScrollOffset
    )

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val bottomNavPadding = LocalBottomNavContentPadding.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootCoords = it }
            .pointerInput(reducedMotion) {
                awaitPointerEventScope {
                    var wasPressed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active != null) {
                            val localPos = active.position
                            activeLocalTouch = localPos
                            val coords = rootCoords
                            activeWindowTouch = if (coords != null && coords.isAttached) {
                                coords.localToWindow(localPos)
                            } else {
                                null
                            }
                            if (!wasPressed && !reducedMotion) {
                                shockwaveSeq += 1
                                shockwaveSignal = shockwaveSeq to localPos
                            }
                            wasPressed = true
                        } else {
                            wasPressed = false
                            activeLocalTouch = null
                            activeWindowTouch = null
                        }
                    }
                }
            }
    ) {
        ServicesVanishingMedicinesCanvas(
            reducedMotion = reducedMotion,
            lowQuality = effectiveLowQuality,
            activeLocalTouch = activeLocalTouch,
            shockwaveSignal = shockwaveSignal,
            onFpsSample = { fps ->
                if (fps < 40f) {
                    lowFpsStreak += 1
                    highFpsStreak = 0
                    if (lowFpsStreak >= 2 && !isLowQuality) {
                        isLowQuality = true
                    }
                } else {
                    lowFpsStreak = 0
                    if (isLowQuality && fps >= 52f) {
                        highFpsStreak += 1
                        if (highFpsStreak >= 4) {
                            isLowQuality = false
                            highFpsStreak = 0
                        }
                    } else {
                        highFpsStreak = 0
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                top = 12.dp,
                end = 14.dp,
                bottom = maxOf(bottomNavPadding, 22.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "services_hero_card") {
                HolographicHeroCard(
                    strings = strings,
                    palette = palette,
                    bpmValue = currentBpm,
                    reducedMotion = reducedMotion,
                    activeWindowTouch = activeWindowTouch,
                    modifier = Modifier.dawakCardFingerTilt(activeWindowTouch, reducedMotion)
                ) {
                    HolographicEcgCanvas(
                        reducedMotion = reducedMotion,
                        lowQuality = effectiveLowQuality,
                        onBpmChange = { currentBpm = it }
                    )
                }
            }

            item(key = "services_filter_chips") {
                ServicesCategoryChipsRow(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    strings = strings,
                    palette = palette
                )
            }

            item(key = "service_chat_with_pharmacist") {
                PharmacistChatGlassCard(
                    strings = strings,
                    palette = palette,
                    unreadChatCount = unreadChatCount,
                    reducedMotion = reducedMotion,
                    onStartChat = onStartPharmacistChat,
                    modifier = Modifier
                        .dawakCardFingerTilt(activeWindowTouch, reducedMotion)
                        .royalStaggeredEntrance(0)
                )
            }

            item(key = "services_available_header") {
                Text(
                    text = strings.servicesAvailableSectionTitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.sectionLabel,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            itemsIndexed(filteredServices, key = { _, it -> it.type }) { idx, service ->
                ServiceTicketCard(
                    service = service,
                    title = if (language == AppLanguage.AR) service.titleAr else service.titleEn,
                    description = if (language == AppLanguage.AR) service.descAr else service.descEn,
                    strings = strings,
                    palette = palette,
                    onBookClick = { activeBookingService = service },
                    modifier = Modifier
                        .dawakCardFingerTilt(activeWindowTouch, reducedMotion)
                        .royalStaggeredEntrance(idx)
                )
            }

        if (bookings.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.myBookings,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    TextButton(
                        onClick = onOpenMyBookings,
                        modifier = Modifier.testTag("services_view_all_bookings_button")
                    ) {
                        Text(strings.viewAll, fontWeight = FontWeight.Bold, color = dawakSubheadingColor(isDark))
                    }
                }
            }
            itemsIndexed(bookings, key = { _, it -> it.id }) { _, booking ->
                BookingRequestCard(
                    booking = booking,
                    isOwnerView = false,
                    language = language,
                    strings = strings,
                    onCustomerAcceptProposed = onCustomerAcceptProposed,
                    onCustomerSuggestAgain = { counterProposeTarget = it },
                    onCustomerCancel = onCustomerCancelBooking,
                    onAddToCalendar = { b ->
                        val def = ALL_MEDICAL_SERVICES.firstOrNull { it.type == b.serviceType }
                        val svcTitle = def?.let { if (language == AppLanguage.AR) it.titleAr else it.titleEn }
                            ?: b.serviceType
                        val loc = if (language == AppLanguage.AR) PharmacyConfig.PHARMACY_ADDRESS_AR else PharmacyConfig.PHARMACY_ADDRESS_EN
                        val intent = BookingDateTimeUtils.createCalendarInsertIntent(
                            title = "${strings.pharmacyName}: $svcTitle",
                            description = b.pharmacistMessage.ifBlank { b.notes },
                            location = loc,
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

    activeBookingService?.let { service ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val formScrollState = rememberScrollState()
        val formScope = rememberCoroutineScope()

        var name by remember(service.type, currentUser?.id) {
            mutableStateOf(currentUser?.name.orEmpty())
        }
        var phone by remember(service.type, currentUser?.id) {
            mutableStateOf(
                BookingDateTimeUtils.normalizeWesternDigits(currentUser?.identifier.orEmpty())
                    .filter { it.isDigit() }
            )
        }
        val todayStr = remember { BookingDateTimeUtils.todayDateString() }
        val tomorrowStr = remember { BookingDateTimeUtils.addDaysDateString(1) }
        val thisWeekStr = remember { BookingDateTimeUtils.addDaysDateString(3) }
        var selectedDate by remember { mutableStateOf(tomorrowStr) }
        var selectedTime by remember { mutableStateOf("10:00") }
        var hasAlternativeTime by remember { mutableStateOf(false) }
        var altDate by remember { mutableStateOf(BookingDateTimeUtils.addDaysDateString(2)) }
        var altTime by remember { mutableStateOf("14:00") }
        var notes by remember { mutableStateOf("") }

        var nameTouched by remember { mutableStateOf(false) }
        var phoneTouched by remember { mutableStateOf(false) }
        var submitAttempted by remember { mutableStateOf(false) }
        var isSubmitting by remember { mutableStateOf(false) }

        var nameFieldY by remember { mutableIntStateOf(0) }
        var phoneFieldY by remember { mutableIntStateOf(0) }
        var dateFieldY by remember { mutableIntStateOf(0) }
        var altFieldY by remember { mutableIntStateOf(0) }

        var showMainDatePicker by remember { mutableStateOf(false) }
        var showMainTimePicker by remember { mutableStateOf(false) }
        var showAltDatePicker by remember { mutableStateOf(false) }
        var showAltTimePicker by remember { mutableStateOf(false) }

        val nameValid = name.trim().length >= 2
        val phoneValid = BookingDateTimeUtils.isValidEgyptianPhone(phone)
        val mainDateTimeValid = !BookingDateTimeUtils.isDateTimeInPast(selectedDate, selectedTime)
        val altDateTimeValid = !hasAlternativeTime || !BookingDateTimeUtils.isDateTimeInPast(altDate, altTime)
        val isFormValid = nameValid && phoneValid && mainDateTimeValid && altDateTimeValid

        val nameError = if ((nameTouched || submitAttempted) && !nameValid) strings.errInvalidName else null
        val phoneError = if ((phoneTouched || submitAttempted) && !phoneValid) strings.errInvalidPhoneEgyptian else null
        val mainTimeError = if (!mainDateTimeValid) strings.errPastDateTime else null
        val altTimeError = if (hasAlternativeTime && !altDateTimeValid) strings.errPastAltTime else null

        val chipColors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = DawakBrightBlue,
            selectedLabelColor = DawakWhite,
            containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.72f) else DawakWhite,
            labelColor = if (isDark) DawakSkyBlue else DawakDarkNavy
        )

        ModalBottomSheet(
            onDismissRequest = { if (!isSubmitting) activeBookingService = null },
            sheetState = sheetState,
            containerColor = if (isDark) DawakDarkNavy else DawakWhite,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(formScrollState)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (language == AppLanguage.AR) service.titleAr else service.titleEn,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DawakBrightBlue.copy(alpha = if (isDark) 0.18f else 0.12f),
                        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = formatPrice(service.fee, strings),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakPriceColor(isDark),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("booking_sheet_price_${service.type}")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DawakBrightBlue.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = DawakBrightBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.bookingRequestDisclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakHeadingColor(isDark),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                DawakTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = strings.fullName,
                    placeholder = strings.fullName,
                    isRequired = true,
                    leadingIcon = Icons.Filled.Person,
                    isValid = nameValid,
                    showValidCheck = nameTouched || name.isNotBlank(),
                    errorMessage = nameError,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    onFocusLost = { nameTouched = true },
                    inputTestTag = "booking_name_input",
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { nameFieldY = it.positionInParent().y.toInt() }
                )

                DawakTextField(
                    value = phone,
                    onValueChange = { raw ->
                        val normalized = BookingDateTimeUtils.normalizeWesternDigits(raw)
                        phone = normalized.filter { it.isDigit() || it == ' ' }
                    },
                    label = strings.phoneLabel,
                    placeholder = strings.phoneHintEgyptian,
                    isRequired = true,
                    leadingIcon = Icons.Filled.Phone,
                    isValid = phoneValid,
                    showValidCheck = phoneTouched || phone.isNotBlank(),
                    errorMessage = phoneError,
                    enforceLtr = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    onFocusLost = { phoneTouched = true },
                    inputTestTag = "booking_phone_input",
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { phoneFieldY = it.positionInParent().y.toInt() }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { dateFieldY = it.positionInParent().y.toInt() }
                ) {
                    DawakFieldLabel(label = strings.preferredDate, isRequired = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(todayStr, strings.quickToday, "quick_date_today"),
                            Triple(tomorrowStr, strings.quickTomorrow, "quick_date_tomorrow"),
                            Triple(thisWeekStr, strings.quickThisWeek, "quick_date_week")
                        ).forEach { (dateVal, labelText, tag) ->
                            val selected = selectedDate == dateVal
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedDate = dateVal
                                    if (BookingDateTimeUtils.isDateTimeInPast(selectedDate, selectedTime)) {
                                        selectedTime = BookingDateTimeUtils.defaultSuggestedTimeString()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = if (isDark) androidx.compose.ui.graphics.Color(0xFF3C86C8) else androidx.compose.ui.graphics.Color(0xFF8FBCE6),
                                    selectedBorderColor = DawakBrightBlue
                                ),
                                label = { Text(labelText, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DawakSelectorField(
                            label = strings.pickDate,
                            value = BookingDateTimeUtils.formatDisplayDate(selectedDate, language),
                            leadingIcon = Icons.Filled.CalendarMonth,
                            onClick = { showMainDatePicker = true },
                            errorMessage = null,
                            buttonTestTag = "booking_pick_date_btn",
                            modifier = Modifier.weight(1f)
                        )
                        DawakSelectorField(
                            label = strings.pickTime,
                            value = BookingDateTimeUtils.formatDisplayTime(selectedTime, language),
                            leadingIcon = Icons.Filled.AccessTime,
                            onClick = { showMainTimePicker = true },
                            errorMessage = mainTimeError,
                            enforceLtrValue = true,
                            buttonTestTag = "booking_pick_time_btn",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!hasAlternativeTime) {
                    DawakDashedActionButton(
                        text = strings.addAlternativeDateAction,
                        onClick = {
                            hasAlternativeTime = true
                            altDate = selectedDate
                            altTime = "16:00"
                            if (BookingDateTimeUtils.isDateTimeInPast(altDate, altTime)) {
                                altDate = tomorrowStr
                            }
                        },
                        modifier = Modifier.testTag("booking_add_alt_btn")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) DawakDeepestNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { altFieldY = it.positionInParent().y.toInt() }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DawakFieldLabel(
                                    label = strings.alternativeTimeOptional,
                                    optionalText = strings.optionalTag
                                )
                                IconButton(
                                    onClick = { hasAlternativeTime = false },
                                    modifier = Modifier.testTag("booking_clear_alt_btn")
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = strings.clearAlternativeTime,
                                        tint = dawakSecondaryTextColor(isDark)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DawakSelectorField(
                                    label = "",
                                    value = BookingDateTimeUtils.formatDisplayDate(altDate, language),
                                    leadingIcon = Icons.Filled.CalendarMonth,
                                    onClick = { showAltDatePicker = true },
                                    buttonTestTag = "booking_pick_alt_date_btn",
                                    modifier = Modifier.weight(1f)
                                )
                                DawakSelectorField(
                                    label = "",
                                    value = BookingDateTimeUtils.formatDisplayTime(altTime, language),
                                    leadingIcon = Icons.Filled.AccessTime,
                                    onClick = { showAltTimePicker = true },
                                    errorMessage = altTimeError,
                                    enforceLtrValue = true,
                                    buttonTestTag = "booking_pick_alt_time_btn",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                DawakTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = strings.notesOptional,
                    placeholder = strings.notesFieldHint,
                    optionalLabel = strings.optionalTag,
                    leadingIcon = Icons.Filled.Notes,
                    singleLine = false,
                    minLines = 4,
                    maxLines = 4,
                    maxLength = 250,
                    inputTestTag = "booking_notes_input",
                    modifier = Modifier.fillMaxWidth()
                )

                RoyalGradientButton(
                    onClick = {
                        submitAttempted = true
                        nameTouched = true
                        phoneTouched = true
                        val firstInvalidY = when {
                            !nameValid -> nameFieldY
                            !phoneValid -> phoneFieldY
                            !mainDateTimeValid -> dateFieldY
                            !altDateTimeValid -> altFieldY
                            else -> null
                        }
                        if (firstInvalidY != null) {
                            formScope.launch {
                                formScrollState.animateScrollTo(firstInvalidY)
                            }
                        } else {
                            isSubmitting = true
                            onBookService(
                                service.type,
                                name.trim(),
                                BookingDateTimeUtils.normalizeWesternDigits(phone).filter { it.isDigit() },
                                selectedDate,
                                selectedTime,
                                notes.trim(),
                                if (hasAlternativeTime) altDate else "",
                                if (hasAlternativeTime) altTime else ""
                            )
                            isSubmitting = false
                            activeBookingService = null
                        }
                    },
                    enabled = isFormValid && !isSubmitting,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_booking_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = DawakWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.submittingLabel, fontWeight = FontWeight.Bold, color = DawakWhite)
                    } else {
                        Text(strings.confirmBooking, fontWeight = FontWeight.Bold, color = DawakWhite)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        if (showMainDatePicker) {
            DawakDatePickerDialog(
                initialDateStr = selectedDate,
                strings = strings,
                onConfirmDateStr = {
                    selectedDate = it
                    if (BookingDateTimeUtils.isDateTimeInPast(selectedDate, selectedTime)) {
                        selectedTime = BookingDateTimeUtils.defaultSuggestedTimeString()
                    }
                },
                onDismiss = { showMainDatePicker = false }
            )
        }

        if (showMainTimePicker) {
            DawakTimePickerDialog(
                selectedDateStr = selectedDate,
                initialTimeStr = selectedTime,
                strings = strings,
                onConfirmTimeStr = {
                    selectedTime = it
                },
                onDismiss = { showMainTimePicker = false }
            )
        }

        if (showAltDatePicker) {
            DawakDatePickerDialog(
                initialDateStr = altDate,
                strings = strings,
                onConfirmDateStr = {
                    altDate = it
                },
                onDismiss = { showAltDatePicker = false }
            )
        }

        if (showAltTimePicker) {
            DawakTimePickerDialog(
                selectedDateStr = altDate,
                initialTimeStr = altTime,
                strings = strings,
                onConfirmTimeStr = {
                    altTime = it
                },
                onDismiss = { showAltTimePicker = false }
            )
        }
    }

    lastSubmittedBooking?.let { submitted ->
        val svcDef = ALL_MEDICAL_SERVICES.firstOrNull { it.type == submitted.serviceType }
        val svcTitle = svcDef?.let { if (language == AppLanguage.AR) it.titleAr else it.titleEn }
            ?: submitted.serviceType
        AlertDialog(
            onDismissRequest = onDismissSubmittedSummary,
            containerColor = if (isDark) DawakDarkNavy else DawakWhite,
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = StatusSuccess,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = strings.bookingRequestSentTitle,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(svcTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            if (svcDef != null) {
                                Text(
                                    text = formatPrice(svcDef.fee, strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakPriceColor(isDark)
                                )
                            }
                        }
                        BookingStatusChip(status = submitted.status, strings = strings)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text(
                        text = "${strings.requestedDateTime}: ${
                            BookingDateTimeUtils.formatCombinedDateTime(
                                submitted.scheduledDate,
                                submitted.scheduledTime,
                                language
                            )
                        }",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (submitted.alternativeDateTime.isNotBlank()) {
                        Text(
                            text = "${strings.alternativeTimeOptional}: ${
                                BookingDateTimeUtils.formatAlternativeDateTime(
                                    submitted.alternativeDateTime,
                                    language
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (submitted.notes.isNotBlank()) {
                        Text(
                            text = "${strings.notesOptional}: ${submitted.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = strings.bookingRequestDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    )
                }
            },
            confirmButton = {
                RoyalGradientButton(
                    onClick = {
                        onDismissSubmittedSummary()
                        onOpenMyBookings()
                    },
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("summary_view_my_bookings_btn")
                ) {
                    Text(strings.viewMyBookings, fontWeight = FontWeight.Bold, color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissSubmittedSummary,
                    modifier = Modifier.testTag("summary_close_btn")
                ) {
                    Text(strings.close)
                }
            }
        )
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
                onCustomerCounterPropose(target.id, date, time, note)
                counterProposeTarget = null
            }
        )
    }
}
