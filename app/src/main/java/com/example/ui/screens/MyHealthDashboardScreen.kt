package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.DoseLogEntity
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import com.example.data.local.ProductEntity
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.notifications.MedAlarmScheduler
import com.example.ui.DailyTrackingUiState
import com.example.ui.MyHealthUiState
import com.example.ui.components.BackgroundPerfMonitor
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.RoyalSkeletonCard
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentSkyLightBottom
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.DoseSchedulerEngine
import com.example.util.RefillStatusInfo
import com.example.util.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class MyHealthSectionTab {
    DASHBOARD,
    SCHEDULE,
    REFILLS,
    PROFILE,
    DAILY_TRACKING,
    WOMEN_HEALTH,
    WATER
}

private enum class MaleProfileSubScreen {
    HUB,
    DETAILS
}

private object HealthNavRoutes {
    const val WOMEN = "health_women"
    const val PROFILE = "health_profile"
    const val TRACKING = "health_tracking"
    const val REFILLS = "health_refills"
    const val MEDICATIONS = "health_medications"
    const val WATER = "health_water"
}

private fun MyHealthSectionTab.toHealthRoute(isFemale: Boolean): String = when (this) {
    MyHealthSectionTab.WOMEN_HEALTH -> if (isFemale) HealthNavRoutes.WOMEN else HealthNavRoutes.PROFILE
    MyHealthSectionTab.PROFILE -> HealthNavRoutes.PROFILE
    MyHealthSectionTab.DAILY_TRACKING -> HealthNavRoutes.TRACKING
    MyHealthSectionTab.REFILLS -> HealthNavRoutes.REFILLS
    MyHealthSectionTab.DASHBOARD, MyHealthSectionTab.SCHEDULE -> HealthNavRoutes.MEDICATIONS
    MyHealthSectionTab.WATER -> HealthNavRoutes.WATER
}

private fun MyHealthSectionTab.toWomenNavTab(): WomenV2NavTab = when (this) {
    MyHealthSectionTab.WOMEN_HEALTH -> WomenV2NavTab.WOMEN
    MyHealthSectionTab.PROFILE -> WomenV2NavTab.PROFILE
    MyHealthSectionTab.DAILY_TRACKING -> WomenV2NavTab.TRACKING
    MyHealthSectionTab.REFILLS -> WomenV2NavTab.REFILLS
    MyHealthSectionTab.DASHBOARD, MyHealthSectionTab.SCHEDULE -> WomenV2NavTab.MEDICATIONS
    MyHealthSectionTab.WATER -> WomenV2NavTab.WATER
}

private fun MyHealthSectionTab.toMaleBarTab(): HealthBarTab = when (this) {
    MyHealthSectionTab.PROFILE, MyHealthSectionTab.WOMEN_HEALTH -> HealthBarTab.PROFILE
    MyHealthSectionTab.DAILY_TRACKING -> HealthBarTab.TRACKING
    MyHealthSectionTab.REFILLS -> HealthBarTab.REFILLS
    MyHealthSectionTab.DASHBOARD, MyHealthSectionTab.SCHEDULE -> HealthBarTab.MEDICATIONS
    MyHealthSectionTab.WATER -> HealthBarTab.WATER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyHealthContainerScreen(
    activeSection: MyHealthSectionTab,
    onSelectSection: (MyHealthSectionTab) -> Unit,
    openProfileDetailsTrigger: Int = 0,
    currentUser: UserEntity?,
    healthState: MyHealthUiState,
    dailyTrackingState: DailyTrackingUiState = DailyTrackingUiState(),
    dailyTrackingActions: DailyTrackingActions = DailyTrackingActions(),
    catalogProducts: List<ProductEntity>,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onRequireLogin: () -> Unit,
    onRetrySync: () -> Unit,
    onAcceptConsent: () -> Unit,
    onMarkDoseTaken: (DoseLogEntity) -> Unit,
    onLogAsNeededTaken: (MedicationEntity) -> Unit,
    onSkipDose: (DoseLogEntity) -> Unit,
    onSnoozeDose: (DoseLogEntity, Int) -> Unit,
    onSaveMedication: (MedicationEntity, (Long) -> Unit) -> Unit,
    onToggleMedicationPaused: (MedicationEntity) -> Unit,
    onDeleteMedication: (MedicationEntity, () -> Unit) -> Unit,
    onMarkRefillReceived: (MedicationEntity, Double) -> Unit,
    onReorderMedicationToCart: (MedicationEntity) -> Unit,
    onSaveHealthProfile: (String, String, String) -> Unit,
    onUpdateHealthSettings: ((com.example.data.local.HealthSettingsEntity) -> com.example.data.local.HealthSettingsEntity) -> Unit,
    onDeleteAllHealthData: ((Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isFemale = currentUser?.gender?.trim()?.equals("female", ignoreCase = true) == true
    val firstTab = if (isFemale) MyHealthSectionTab.WOMEN_HEALTH else MyHealthSectionTab.PROFILE

    var hasUnsavedProfileChanges by remember { mutableStateOf(false) }
    var pendingDiscardAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var editingMed by remember { mutableStateOf<MedicationEntity?>(null) }
    var isAddingMed by remember { mutableStateOf(false) }
    var activeDailySubScreen by remember { mutableStateOf(DailyTrackingSubScreen.HUB) }
    var activeWomenSubScreen by remember { mutableStateOf(WomenHealthSubScreen.HUB) }
    var activeMaleProfileSubScreen by remember {
        mutableStateOf(
            if (openProfileDetailsTrigger > 0 && !isFemale) MaleProfileSubScreen.DETAILS else MaleProfileSubScreen.HUB
        )
    }
    var lastMedicationsTab by remember {
        mutableStateOf(
            if (activeSection == MyHealthSectionTab.SCHEDULE) MyHealthSectionTab.SCHEDULE else MyHealthSectionTab.DASHBOARD
        )
    }

    LaunchedEffect(openProfileDetailsTrigger, isFemale) {
        if (openProfileDetailsTrigger > 0 && !isFemale) {
            activeMaleProfileSubScreen = MaleProfileSubScreen.DETAILS
        }
    }

    LaunchedEffect(isFemale, activeSection) {
        if (!isFemale && activeSection == MyHealthSectionTab.WOMEN_HEALTH) {
            onSelectSection(MyHealthSectionTab.PROFILE)
        }
        if (activeSection == MyHealthSectionTab.DASHBOARD || activeSection == MyHealthSectionTab.SCHEDULE) {
            lastMedicationsTab = activeSection
        }
        if (activeSection != MyHealthSectionTab.DAILY_TRACKING) {
            activeDailySubScreen = DailyTrackingSubScreen.HUB
        }
        if (activeSection != MyHealthSectionTab.WOMEN_HEALTH) {
            activeWomenSubScreen = WomenHealthSubScreen.HUB
        }
        if (activeSection != MyHealthSectionTab.PROFILE) {
            activeMaleProfileSubScreen = MaleProfileSubScreen.HUB
        }
    }

    val isOnHealthProfileEditor = activeSection == MyHealthSectionTab.PROFILE &&
        (isFemale || activeMaleProfileSubScreen == MaleProfileSubScreen.DETAILS)

    fun guardUnsavedProfile(action: () -> Unit) {
        if (isOnHealthProfileEditor && hasUnsavedProfileChanges) {
            pendingDiscardAction = action
        } else {
            action()
        }
    }

    BackHandler {
        when {
            pendingDiscardAction != null -> {
                pendingDiscardAction = null
            }

            isAddingMed || editingMed != null -> {
                isAddingMed = false
                editingMed = null
            }

            activeSection == MyHealthSectionTab.DAILY_TRACKING &&
                activeDailySubScreen != DailyTrackingSubScreen.HUB -> {
                activeDailySubScreen = DailyTrackingSubScreen.HUB
            }

            isFemale && activeSection == MyHealthSectionTab.WOMEN_HEALTH &&
                activeWomenSubScreen != WomenHealthSubScreen.HUB -> {
                activeWomenSubScreen = WomenHealthSubScreen.HUB
            }

            !isFemale && activeSection == MyHealthSectionTab.PROFILE &&
                activeMaleProfileSubScreen != MaleProfileSubScreen.HUB -> {
                guardUnsavedProfile {
                    activeMaleProfileSubScreen = MaleProfileSubScreen.HUB
                }
            }

            activeSection != firstTab -> {
                guardUnsavedProfile {
                    onSelectSection(firstTab)
                }
            }

            else -> {
                guardUnsavedProfile {
                    onBack()
                }
            }
        }
    }

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val isArabic = language == AppLanguage.AR

    val isWomenHealthActive = isFemale && activeSection == MyHealthSectionTab.WOMEN_HEALTH && !isAddingMed && editingMed == null
    val showHealthFloatingMedicines = !isWomenHealthActive && !seniorMode && !BackgroundPerfMonitor.nonEssentialEffectsDisabled
    var activeBgTouchPoint by remember { mutableStateOf<Offset?>(null) }

    var hasNotifPerm by remember { mutableStateOf(MedAlarmScheduler.hasNotificationPermission(context)) }
    val canExactAlarm = remember(healthState.medications, activeSection) {
        MedAlarmScheduler.canScheduleExactAlarms(context)
    }
    var showPermissionRationale by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || MedAlarmScheduler.hasNotificationPermission(context)
    }

    if (isAddingMed || editingMed != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(showHealthFloatingMedicines) {
                    if (!showHealthFloatingMedicines) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            activeBgTouchPoint = event.changes.firstOrNull { it.pressed }?.position
                        }
                    }
                }
        ) {
            if (showHealthFloatingMedicines) {
                CareFloating3DCapsulesCanvas(
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    activeTouch = activeBgTouchPoint,
                    modifier = Modifier.fillMaxSize()
                )
            }
            AddEditMedicationScreen(
                existingMed = editingMed,
                userId = currentUser?.id ?: 0L,
                catalogProducts = catalogProducts,
                allergiesCsv = healthState.healthProfile?.allergiesCsv.orEmpty(),
                language = language,
                strings = strings,
                onBack = {
                    isAddingMed = false
                    editingMed = null
                },
                onSave = { med ->
                    onSaveMedication(med) {
                        isAddingMed = false
                        editingMed = null
                    }
                },
                onTogglePaused = onToggleMedicationPaused,
                onDelete = { med ->
                    onDeleteMedication(med) {
                        isAddingMed = false
                        editingMed = null
                    }
                }
            )
        }
        return
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = { Text(strings.permissionRationaleTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.permissionRationaleBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }
                    }
                ) {
                    Text(strings.permissionGrantAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val firebaseAuth = remember { Firebase.auth }
    val firebaseUser by remember(firebaseAuth) { firebaseAuth.authStateFlow() }.collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)
    val showPersistentBottomBar = currentUser != null && healthState.healthSettings?.consentAccepted != false
    val isHealthContentReady = currentUser != null &&
        healthState.healthSettings?.consentAccepted == true &&
        !(healthState.isLoading && healthState.medications.isEmpty()) &&
        !(healthState.error != null && healthState.medications.isEmpty())

    if (pendingDiscardAction != null) {
        DiscardHealthProfileChangesDialog(
            strings = strings,
            isDark = isDark,
            onDiscard = {
                val action = pendingDiscardAction
                hasUnsavedProfileChanges = false
                pendingDiscardAction = null
                action?.invoke()
            },
            onKeepEditing = {
                pendingDiscardAction = null
            }
        )
    }

    val showCustomFullBleedHeader = isHealthContentReady && (
        activeSection == MyHealthSectionTab.WATER ||
            (isFemale && activeSection == MyHealthSectionTab.WOMEN_HEALTH &&
                firebaseUser?.uid?.isNotBlank() == true &&
                activeWomenSubScreen == WomenHealthSubScreen.HUB) ||
            (!isFemale && activeSection == MyHealthSectionTab.PROFILE &&
                activeMaleProfileSubScreen == MaleProfileSubScreen.HUB)
        )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(showHealthFloatingMedicines) {
                if (!showHealthFloatingMedicines) {
                    activeBgTouchPoint = null
                    return@pointerInput
                }
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        activeBgTouchPoint = event.changes.firstOrNull { it.pressed }?.position
                    }
                }
            }
    ) {
        if (showHealthFloatingMedicines) {
            CareFloating3DCapsulesCanvas(
                isDark = isDark,
                reducedMotion = reducedMotion,
                activeTouch = activeBgTouchPoint,
                modifier = Modifier.fillMaxSize()
            )
        }

        Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.95f) else DawakWhite.copy(alpha = 0.96f),
                    contentColor = if (isDark) DawakWhite else DawakDarkNavy,
                    actionColor = AccentTurquoise
                )
            }
        },
        topBar = {
            if (!showCustomFullBleedHeader) {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
                            titleContentColor = dawakHeadingColor(isDark),
                            navigationIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    guardUnsavedProfile { onBack() }
                                },
                                modifier = Modifier.testTag("my_health_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancel)
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon3DBadge(
                                    icon = Icons.Filled.Favorite,
                                    topColor = if (isFemale) WomenV2Colors.HeartBadgeTop else MaleHealthColors.BadgeTop,
                                    bottomColor = if (isFemale) WomenV2Colors.HeartBadgeBottom else MaleHealthColors.BadgeBottom,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    cornerRadius = 11.dp
                                )
                                Text(
                                    text = strings.myHealthTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )

                    RoyalSectionDivider()
                }
            }
        },
        floatingActionButton = {
            if (isHealthContentReady &&
                (activeSection == MyHealthSectionTab.DASHBOARD || activeSection == MyHealthSectionTab.SCHEDULE)
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isAddingMed = true
                    },
                    containerColor = DawakBrightBlue,
                    contentColor = DawakWhite,
                    shape = RoundedCornerShape(18.dp),
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = strings.addMedicationAction,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    },
                    modifier = Modifier.testTag("my_health_add_med_fab")
                )
            }
        },
        bottomBar = {
            if (showPersistentBottomBar) {
                if (isFemale) {
                    WomenHealthV2BottomBar(
                        selectedTab = activeSection.toWomenNavTab(),
                        isDark = isDark,
                        isArabic = isArabic,
                        onSelectTab = { navTab ->
                            if (navTab == WomenV2NavTab.PROFILE && activeSection == MyHealthSectionTab.PROFILE) {
                                return@WomenHealthV2BottomBar
                            }
                            guardUnsavedProfile {
                                when (navTab) {
                                    WomenV2NavTab.WOMEN -> {
                                        activeWomenSubScreen = WomenHealthSubScreen.HUB
                                        onSelectSection(MyHealthSectionTab.WOMEN_HEALTH)
                                    }
                                    WomenV2NavTab.PROFILE -> onSelectSection(MyHealthSectionTab.PROFILE)
                                    WomenV2NavTab.TRACKING -> {
                                        activeDailySubScreen = DailyTrackingSubScreen.HUB
                                        onSelectSection(MyHealthSectionTab.DAILY_TRACKING)
                                    }
                                    WomenV2NavTab.REFILLS -> onSelectSection(MyHealthSectionTab.REFILLS)
                                    WomenV2NavTab.MEDICATIONS -> onSelectSection(lastMedicationsTab)
                                    WomenV2NavTab.WATER -> onSelectSection(MyHealthSectionTab.WATER)
                                }
                            }
                        }
                    )
                } else {
                    MaleHealthBottomBar(
                        selectedTab = activeSection.toMaleBarTab(),
                        isDark = isDark,
                        isArabic = isArabic,
                        onSelectTab = { barTab ->
                            guardUnsavedProfile {
                                when (barTab) {
                                    HealthBarTab.PROFILE, HealthBarTab.WOMEN -> {
                                        activeMaleProfileSubScreen = MaleProfileSubScreen.HUB
                                        onSelectSection(MyHealthSectionTab.PROFILE)
                                    }
                                    HealthBarTab.TRACKING -> {
                                        activeDailySubScreen = DailyTrackingSubScreen.HUB
                                        onSelectSection(MyHealthSectionTab.DAILY_TRACKING)
                                    }
                                    HealthBarTab.REFILLS -> onSelectSection(MyHealthSectionTab.REFILLS)
                                    HealthBarTab.MEDICATIONS -> onSelectSection(lastMedicationsTab)
                                    HealthBarTab.WATER -> onSelectSection(MyHealthSectionTab.WATER)
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showCustomFullBleedHeader) PaddingValues(0.dp) else innerPadding)
        ) {
            when {
                currentUser == null -> {
                    MyHealthAuthGateView(
                        strings = strings,
                        isDark = isDark,
                        onSignIn = onRequireLogin
                    )
                }

                healthState.healthSettings != null && !healthState.healthSettings.consentAccepted -> {
                    MyHealthConsentView(
                        strings = strings,
                        isDark = isDark,
                        onAccept = {
                            onAcceptConsent()
                            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                showPermissionRationale = true
                            }
                        }
                    )
                }

                healthState.isLoading && healthState.medications.isEmpty() -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(4) { RoyalSkeletonCard(height = 110.dp) }
                    }
                }

                healthState.error != null && healthState.medications.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RoyalGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusError, modifier = Modifier.size(40.dp))
                                Text(
                                    text = healthState.error,
                                    color = dawakBodyColor(isDark),
                                    textAlign = TextAlign.Center
                                )
                                RoyalGradientButton(onClick = onRetrySync) {
                                    Text(strings.retryAction, color = DawakWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    key(isFemale, currentUser.id) {
                        val navController = rememberNavController()
                        val startRoute = remember(isFemale) { firstTab.toHealthRoute(isFemale) }
                        val targetRoute = activeSection.toHealthRoute(isFemale)
                        val backStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = backStackEntry?.destination?.route

                        LaunchedEffect(targetRoute, navController) {
                            if (currentRoute != targetRoute) {
                                navController.navigate(targetRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = startRoute,
                            enterTransition = { fadeIn(tween(160)) },
                            exitTransition = { fadeOut(tween(120)) },
                            popEnterTransition = { fadeIn(tween(160)) },
                            popExitTransition = { fadeOut(tween(120)) },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isFemale) {
                                composable(HealthNavRoutes.WOMEN) {
                                    WomenHealthContainer(
                                        activeSubScreen = activeWomenSubScreen,
                                        onSelectSubScreen = { activeWomenSubScreen = it },
                                        currentUser = currentUser,
                                        language = language,
                                        strings = strings,
                                        isDark = isDark,
                                        onOpenDoseSchedule = {
                                            onSelectSection(MyHealthSectionTab.SCHEDULE)
                                        },
                                        onLeaveUnauthorized = {
                                            activeWomenSubScreen = WomenHealthSubScreen.HUB
                                            onSelectSection(MyHealthSectionTab.PROFILE)
                                        },
                                        onShowMessage = onShowMessage,
                                        onBack = onBack,
                                        onSelectHealthSection = onSelectSection
                                    )
                                }
                            }

                            composable(HealthNavRoutes.PROFILE) {
                                if (!isFemale && activeMaleProfileSubScreen == MaleProfileSubScreen.HUB) {
                                    MaleHealthEntryHubScreen(
                                        isArabic = isArabic,
                                        strings = strings,
                                        isDark = isDark,
                                        onBack = onBack,
                                        onOpenProfileDetails = {
                                            activeMaleProfileSubScreen = MaleProfileSubScreen.DETAILS
                                        },
                                        onOpenTracking = {
                                            activeDailySubScreen = DailyTrackingSubScreen.HUB
                                            onSelectSection(MyHealthSectionTab.DAILY_TRACKING)
                                        },
                                        onOpenMedications = {
                                            onSelectSection(lastMedicationsTab)
                                        },
                                        onOpenWater = {
                                            onSelectSection(MyHealthSectionTab.WATER)
                                        }
                                    )
                                } else {
                                    HealthProfileScreen(
                                        healthState = healthState,
                                        language = language,
                                        strings = strings,
                                        onSaveProfile = onSaveHealthProfile,
                                        onUpdateSettings = onUpdateHealthSettings,
                                        onRequestPermissions = { showPermissionRationale = true },
                                        onDeleteAllHealthData = onDeleteAllHealthData,
                                        onDirtyStateChanged = { hasUnsavedProfileChanges = it },
                                        onShowSnackbar = { msg ->
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        }
                                    )
                                }
                            }

                            composable(HealthNavRoutes.TRACKING) {
                                DailyTrackingContainer(
                                    activeSubScreen = activeDailySubScreen,
                                    onSelectSubScreen = { activeDailySubScreen = it },
                                    trackingState = dailyTrackingState,
                                    actions = dailyTrackingActions,
                                    language = language,
                                    strings = strings,
                                    isDark = isDark
                                )
                            }

                            composable(HealthNavRoutes.REFILLS) {
                                MedicationRefillsScreen(
                                    healthState = healthState,
                                    language = language,
                                    strings = strings,
                                    onReorderToCart = onReorderMedicationToCart,
                                    onMarkRefillReceived = onMarkRefillReceived,
                                    onShowMessage = onShowMessage
                                )
                            }

                            composable(HealthNavRoutes.MEDICATIONS) {
                                MedicationsSegmentedHost(
                                    activeSection = activeSection,
                                    onSelectSection = onSelectSection,
                                    healthState = healthState,
                                    language = language,
                                    isArabic = isArabic,
                                    isDark = isDark,
                                    strings = strings,
                                    hasNotifPerm = hasNotifPerm,
                                    canExactAlarm = canExactAlarm,
                                    onRequestReminderPermission = { showPermissionRationale = true },
                                    onAddMedication = { isAddingMed = true },
                                    onEditMedication = { editingMed = it },
                                    onMarkDoseTaken = onMarkDoseTaken,
                                    onLogAsNeededTaken = onLogAsNeededTaken,
                                    onSkipDose = onSkipDose,
                                    onSnoozeDose = onSnoozeDose,
                                    onTogglePaused = onToggleMedicationPaused,
                                    onOpenRefills = { onSelectSection(MyHealthSectionTab.REFILLS) },
                                    onReorderToCart = onReorderMedicationToCart
                                )
                            }

                            composable(HealthNavRoutes.WATER) {
                                WaterTrackerScreen(
                                    isArabic = isArabic,
                                    strings = strings,
                                    isDark = isDark,
                                    onBack = onBack,
                                    onShowMessage = onShowMessage
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedicationsSegmentedHost(
    activeSection: MyHealthSectionTab,
    onSelectSection: (MyHealthSectionTab) -> Unit,
    healthState: MyHealthUiState,
    language: AppLanguage,
    isArabic: Boolean,
    isDark: Boolean,
    strings: Strings,
    hasNotifPerm: Boolean,
    canExactAlarm: Boolean,
    onRequestReminderPermission: () -> Unit,
    onAddMedication: () -> Unit,
    onEditMedication: (MedicationEntity) -> Unit,
    onMarkDoseTaken: (DoseLogEntity) -> Unit,
    onLogAsNeededTaken: (MedicationEntity) -> Unit,
    onSkipDose: (DoseLogEntity) -> Unit,
    onSnoozeDose: (DoseLogEntity, Int) -> Unit,
    onTogglePaused: (MedicationEntity) -> Unit,
    onOpenRefills: () -> Unit,
    onReorderToCart: (MedicationEntity) -> Unit
) {
    val isScheduleSelected = activeSection == MyHealthSectionTab.SCHEDULE
    val segmentedColors = SegmentedButtonDefaults.colors(
        activeContainerColor = AccentSkyLightBottom,
        activeContentColor = DawakWhite,
        inactiveContainerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.60f) else DawakWhite.copy(alpha = 0.84f),
        inactiveContentColor = dawakHeadingColor(isDark),
        activeBorderColor = AccentSkyLightTop,
        inactiveBorderColor = AccentSkyLightTop.copy(alpha = if (isDark) 0.30f else 0.24f)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("my_health_meds_segmented_row")
        ) {
            SegmentedButton(
                selected = !isScheduleSelected,
                onClick = { onSelectSection(MyHealthSectionTab.DASHBOARD) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = segmentedColors,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("my_health_meds_today_tab")
            ) {
                Text(
                    text = strings.myHealthMedicationsItem,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SegmentedButton(
                selected = isScheduleSelected,
                onClick = { onSelectSection(MyHealthSectionTab.SCHEDULE) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = segmentedColors,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("my_health_meds_schedule_tab")
            ) {
                Text(
                    text = strings.myHealthDoseScheduleItem,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (isScheduleSelected) {
                DoseScheduleScreen(
                    healthState = healthState,
                    language = language,
                    strings = strings,
                    onMarkDoseTaken = onMarkDoseTaken,
                    onLogAsNeededTaken = onLogAsNeededTaken,
                    onSkipDose = onSkipDose,
                    onSnoozeDose = onSnoozeDose
                )
            } else {
                MyHealthDashboardContent(
                    healthState = healthState,
                    isArabic = isArabic,
                    isDark = isDark,
                    strings = strings,
                    hasNotifPerm = hasNotifPerm,
                    canExactAlarm = canExactAlarm,
                    onRequestReminderPermission = onRequestReminderPermission,
                    onAddMedication = onAddMedication,
                    onEditMedication = onEditMedication,
                    onMarkDoseTaken = onMarkDoseTaken,
                    onLogAsNeededTaken = onLogAsNeededTaken,
                    onSkipDose = onSkipDose,
                    onSnoozeDose = onSnoozeDose,
                    onTogglePaused = onTogglePaused,
                    onOpenRefills = onOpenRefills,
                    onOpenSchedule = { onSelectSection(MyHealthSectionTab.SCHEDULE) },
                    onReorderToCart = onReorderToCart
                )
            }
        }
    }
}

@Composable
private fun MyHealthAuthGateView(
    strings: Strings,
    isDark: Boolean,
    onSignIn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            isHighlighted = true,
            accentGlow = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("my_health_auth_gate")
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Lock,
                    topColor = DawakBrightBlue,
                    bottomColor = DawakPrimaryBlue,
                    size = 64.dp,
                    iconSize = 32.dp,
                    cornerRadius = 20.dp
                )
                Text(
                    text = strings.myHealthAuthGateTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.myHealthAuthGateBody,
                    style = MaterialTheme.typography.bodyLarge,
                    color = dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
                RoyalGradientButton(
                    onClick = onSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("my_health_auth_cta")
                ) {
                    Text(
                        text = strings.myHealthAuthGateCta,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun MyHealthConsentView(
    strings: Strings,
    isDark: Boolean,
    onAccept: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            isHighlighted = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("my_health_consent_card")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Shield,
                    topColor = AccentEmerald,
                    bottomColor = AccentTealDeep,
                    size = 62.dp,
                    iconSize = 30.dp,
                    cornerRadius = 20.dp
                )
                Text(
                    text = strings.myHealthConsentTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.myHealthConsentBody,
                    style = MaterialTheme.typography.bodyLarge,
                    color = dawakBodyColor(isDark),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DawakBrightBlue.copy(alpha = if (isDark) 0.16f else 0.08f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.myHealthMedicalDisclaimer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = dawakSecondaryTextColor(isDark),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                RoyalGradientButton(
                    onClick = onAccept,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("my_health_consent_accept")
                ) {
                    Text(
                        text = strings.myHealthConsentCta,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun MyHealthDashboardContent(
    healthState: MyHealthUiState,
    isArabic: Boolean,
    isDark: Boolean,
    strings: Strings,
    hasNotifPerm: Boolean,
    canExactAlarm: Boolean,
    onRequestReminderPermission: () -> Unit,
    onAddMedication: () -> Unit,
    onEditMedication: (MedicationEntity) -> Unit,
    onMarkDoseTaken: (DoseLogEntity) -> Unit,
    onLogAsNeededTaken: (MedicationEntity) -> Unit,
    onSkipDose: (DoseLogEntity) -> Unit,
    onSnoozeDose: (DoseLogEntity, Int) -> Unit,
    onTogglePaused: (MedicationEntity) -> Unit,
    onOpenRefills: () -> Unit,
    onOpenSchedule: () -> Unit,
    onReorderToCart: (MedicationEntity) -> Unit
) {
    val activeMeds = remember(healthState.medications) {
        healthState.medications.filter { it.status == MedStatus.ACTIVE }
    }
    val pausedMeds = remember(healthState.medications) {
        healthState.medications.filter { it.status == MedStatus.PAUSED }
    }
    val lowRefills = remember(healthState.refillInfos) {
        healthState.refillInfos.filter { it.isLowStock }
    }
    val reducedMotion = rememberPrefersReducedMotion()
    val summary = healthState.todaySummary
    val defaultSnooze = healthState.healthSettings?.defaultSnoozeMinutes ?: 15

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Permission banner if notifications or exact alarms are disabled
        if (!hasNotifPerm || !canExactAlarm) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StatusWarning.copy(alpha = if (isDark) 0.18f else 0.11f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (!hasNotifPerm) strings.permissionRationaleBody else strings.exactAlarmWarning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = dawakHeadingColor(isDark),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRequestReminderPermission) {
                            Text(
                                text = strings.permissionGrantAction,
                                fontWeight = FontWeight.Bold,
                                color = DawakBrightBlue
                            )
                        }
                    }
                }
            }
        }

        if (healthState.medications.isEmpty()) {
            item {
                RoyalGlassCard(
                    cornerRadius = 24.dp,
                    isHighlighted = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon3DBadge(
                            icon = Icons.Filled.Medication,
                            topColor = DawakBrightBlue,
                            bottomColor = DawakPrimaryBlue,
                            size = 64.dp,
                            iconSize = 32.dp,
                            cornerRadius = 20.dp
                        )
                        Text(
                            text = strings.noMedicationsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.noMedicationsBody,
                            style = MaterialTheme.typography.bodyLarge,
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp
                        )
                        RoyalGradientButton(
                            onClick = onAddMedication,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = DawakWhite)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.addMedicationAction,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DawakWhite
                            )
                        }
                    }
                }
            }
        } else {
            // Today's Progress Ring Card
            item {
                val animatedProgress by animateFloatAsState(
                    targetValue = summary.progressFraction,
                    animationSpec = if (reducedMotion) tween(1) else tween(650, easing = FastOutSlowInEasing),
                    label = "todayRingProgress"
                )
                RoyalGlassCard(
                    cornerRadius = 24.dp,
                    isHighlighted = true,
                    accentGlow = true,
                    onClick = onOpenSchedule,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_health_today_ring_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = if (isDark) DawakWhite.copy(alpha = 0.14f) else DawakSkyBlue
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 9.dp.toPx()
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                if (animatedProgress > 0.005f) {
                                    drawArc(
                                        color = StatusSuccess,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${summary.takenCount}/${summary.totalCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = dawakHeadingColor(isDark)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = strings.myHealthDoseScheduleItem,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = if (isArabic) {
                                    "تم تناول ${summary.takenCount} من ${summary.totalCount} جرعة اليوم"
                                } else {
                                    "${summary.takenCount} of ${summary.totalCount} taken today"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = dawakBodyColor(isDark)
                            )
                            Text(
                                text = if (isArabic) {
                                    "الالتزام الأسبوعي: ${healthState.weeklyAdherence.overallPercent}%"
                                } else {
                                    "7-day adherence: ${healthState.weeklyAdherence.overallPercent}%"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Big Next Scheduled Dose Card
            val nextLog = summary.nextDueLog
            val nextMed = summary.nextDueMedication
            if (nextLog != null && nextMed != null) {
                item {
                    RoyalGlassCard(
                        cornerRadius = 24.dp,
                        isHighlighted = true,
                        accentColor = AccentEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_health_next_dose_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    Icon(Icons.Filled.Alarm, contentDescription = null, tint = DawakBrightBlue)
                                    Text(
                                        text = strings.nextDoseTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = DawakBrightBlue
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DawakBrightBlue.copy(alpha = 0.14f)
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = nextLog.scheduledTime,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DawakBrightBlue,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = listOf(nextMed.name, nextMed.strength).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = dawakHeadingColor(isDark)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${DoseSchedulerEngine.formatDoseQuantity(nextMed.doseAmount)} ${
                                            DoseSchedulerEngine.doseUnitLabel(nextMed.doseUnit, isArabic)
                                        }",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakBodyColor(isDark)
                                    )
                                }
                                Text(
                                    text = "• " + mealRelationText(nextMed.mealRelation, strings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onMarkDoseTaken(nextLog) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusSuccess,
                                        contentColor = DawakWhite
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("next_dose_taken_button")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.takenAction,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onSnoozeDose(nextLog, defaultSnooze) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("next_dose_snooze_button")
                                ) {
                                    Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.snoozeAction,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Medications Horizontal Strip
            if (activeMeds.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.activeMedicationsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(activeMeds, key = { it.id }) { med ->
                                val refillInfo = remember(med) { DoseSchedulerEngine.computeRefillInfo(med) }
                                ActiveMedHorizontalCard(
                                    med = med,
                                    refillInfo = refillInfo,
                                    isArabic = isArabic,
                                    isDark = isDark,
                                    strings = strings,
                                    onClick = { onEditMedication(med) },
                                    onLogAsNeeded = { onLogAsNeededTaken(med) }
                                )
                            }
                        }
                    }
                }
            }

            // Low-Stock Strip
            if (lowRefills.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.lowStockStripTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarning
                            )
                            TextButton(onClick = onOpenRefills) {
                                Text(strings.viewAll, fontWeight = FontWeight.Bold, color = DawakBrightBlue)
                            }
                        }
                        lowRefills.forEach { info ->
                            val isCritical = (info.daysRemaining ?: 0) <= 1
                            val badgeColor = if (isCritical) StatusError else StatusWarning
                            RoyalGlassCard(
                                cornerRadius = 18.dp,
                                accentColor = badgeColor,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = info.medication.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dawakHeadingColor(isDark)
                                        )
                                        Text(
                                            text = if (info.daysRemaining != null) {
                                                String.format(strings.daysLeftFormat, info.daysRemaining)
                                            } else {
                                                "${DoseSchedulerEngine.formatDoseQuantity(info.medication.remainingQuantity)}"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeColor
                                        )
                                    }
                                    RoyalGradientButton(
                                        onClick = { onReorderToCart(info.medication) },
                                        cornerRadius = 12.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(
                                            text = strings.reorderRefillAction,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = DawakWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Paused Medications
            if (pausedMeds.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.pausedMedicationsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        pausedMeds.forEach { med ->
                            RoyalGlassCard(
                                cornerRadius = 18.dp,
                                onClick = { onEditMedication(med) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Filled.PauseCircle, contentDescription = null, tint = dawakSecondaryTextColor(isDark))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = med.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dawakHeadingColor(isDark)
                                        )
                                        Text(
                                            text = med.strength.ifBlank { DoseSchedulerEngine.dosageFormLabel(med.dosageForm, isArabic) },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = dawakSecondaryTextColor(isDark)
                                        )
                                    }
                                    TextButton(
                                        onClick = { onTogglePaused(med) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.resumeMedicationAction, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveMedHorizontalCard(
    med: MedicationEntity,
    refillInfo: RefillStatusInfo,
    isArabic: Boolean,
    isDark: Boolean,
    strings: Strings,
    onClick: () -> Unit,
    onLogAsNeeded: () -> Unit
) {
    val days = refillInfo.daysRemaining
    val stockChipColor = when {
        days != null && days <= 1 -> StatusError
        refillInfo.isLowStock -> StatusWarning
        else -> StatusSuccess
    }
    val nextTime = remember(med) {
        DoseSchedulerEngine.parseTimesList(med.timesCsv, med.frequencyType, med.everyXHours).firstOrNull()
    }
    RoyalGlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        modifier = Modifier
            .width(220.dp)
            .testTag("active_med_card_${med.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DawakBrightBlue.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = DoseSchedulerEngine.dosageFormLabel(med.dosageForm, isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DawakBrightBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = stockChipColor.copy(alpha = 0.16f)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = if (days != null) String.format(strings.daysLeftFormat, days)
                            else "${DoseSchedulerEngine.formatDoseQuantity(med.remainingQuantity)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = stockChipColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Text(
                text = med.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOf(
                    med.strength,
                    "${DoseSchedulerEngine.formatDoseQuantity(med.doseAmount)} ${DoseSchedulerEngine.doseUnitLabel(med.doseUnit, isArabic)}"
                ).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = dawakSecondaryTextColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (med.frequencyType == MedFrequency.AS_NEEDED) {
                OutlinedButton(
                    onClick = onLogAsNeeded,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                ) {
                    Text(strings.logAsNeededDose, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            } else if (nextTime != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = DawakBrightBlue, modifier = Modifier.size(16.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = nextTime,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = DawakBrightBlue
                        )
                    }
                }
            }
        }
    }
}

fun mealRelationText(relation: String, strings: Strings): String = when (relation) {
    com.example.data.local.MealRelation.BEFORE_MEAL -> strings.mealBefore
    com.example.data.local.MealRelation.WITH_MEAL -> strings.mealWith
    com.example.data.local.MealRelation.AFTER_MEAL -> strings.mealAfter
    com.example.data.local.MealRelation.EMPTY_STOMACH -> strings.mealEmptyStomach
    else -> strings.mealAnytime
}




@Composable
fun MyHealthPlaceholderScreen(
    title: String,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Favorite,
                    topColor = DawakBrightBlue,
                    bottomColor = DawakPrimaryBlue,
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
                    color = DawakBrightBlue.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = strings.comingSoon,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = DawakBrightBlue,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
