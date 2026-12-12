package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.preferences.UserPreferences
import com.example.data.water.WaterAddResult
import com.example.data.water.WaterTrackerConstants
import com.example.data.water.WaterTrackerRepository
import com.example.data.water.WaterTrackerSnapshot
import com.example.i18n.Strings
import com.example.notifications.HealthWellnessScheduler
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.attemptSilentGoogleSignIn
import com.example.util.authStateFlow
import com.example.util.onInteractiveGoogleSignInClicked
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Composable
fun WaterTrackerScreen(
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val auth = remember { Firebase.auth }
    val firebaseUser by remember(auth) { auth.authStateFlow() }.collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    var attemptedSilentSignIn by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(firebaseUser) {
        if (firebaseUser == null && !attemptedSilentSignIn) {
            attemptedSilentSignIn = true
            attemptSilentGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { signInError = null },
                onUnauthenticated = { /* wait for interactive sign-in */ }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("water_tracker_screen")
    ) {
        val activeUid = firebaseUser?.uid?.takeIf { it.isNotBlank() }
        if (activeUid == null) {
            WaterTrackerAuthGate(
                isArabic = isArabic,
                strings = strings,
                isDark = isDark,
                isSigningIn = isSigningIn,
                errorText = signInError,
                onBack = onBack,
                onSignInClick = {
                    isSigningIn = true
                    signInError = null
                    onInteractiveGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isSigningIn = false
                            signInError = null
                        },
                        onAuthError = { msg ->
                            isSigningIn = false
                            signInError = msg
                        },
                        onAuthCancelled = {
                            isSigningIn = false
                        }
                    )
                }
            )
        } else {
            key(activeUid) {
                WaterTrackerAuthenticatedContent(
                    uid = activeUid,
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

@Composable
private fun WaterTrackerHeaderRow(
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
            border = BorderStroke(
                1.dp,
                if (isDark) DawakTokens.DarkGlassBorder else DawakTokens.LightGlassBorder
            ),
            modifier = Modifier.size(44.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("water_tracker_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.cancel,
                    tint = if (isDark) DawakWhite else DawakPrimaryBlue
                )
            }
        }

        Icon3DBadge(
            icon = Icons.Filled.WaterDrop,
            topColor = AccentCyan,
            bottomColor = DawakPrimaryBlue,
            size = 40.dp,
            iconSize = 22.dp,
            cornerRadius = 13.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isArabic) "متابعة شرب الماء" else "Water Tracker",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = dawakHeadingColor(isDark)
            )
            Text(
                text = if (isArabic) "ترطيب يومي منتظم لصحتك" else "Stay hydrated throughout the day",
                style = MaterialTheme.typography.labelMedium,
                color = dawakSecondaryTextColor(isDark)
            )
        }
    }
}

@Composable
private fun WaterTrackerAuthGate(
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    isSigningIn: Boolean,
    errorText: String?,
    onBack: () -> Unit,
    onSignInClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("water_tracker_auth_gate"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WaterTrackerHeaderRow(
                isArabic = isArabic,
                strings = strings,
                isDark = isDark,
                onBack = onBack
            )
        }
        item {
            RoyalGlassCard(
                cornerRadius = 24.dp,
                accentColor = AccentCyan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon3DBadge(
                        icon = Icons.Filled.Lock,
                        topColor = AccentCyan,
                        bottomColor = DawakPrimaryBlue,
                        size = 64.dp,
                        iconSize = 30.dp,
                        cornerRadius = 20.dp
                    )
                    Text(
                        text = if (isArabic) "حفظ سجل الماء بحسابك" else "Sync Your Water Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) {
                            "سجّل الدخول بحساب Google لحفظ هدفك اليومي، وسجل آخر 7 أيام، ومواعيد التذكير الخاصة بك بأمان."
                        } else {
                            "Sign in with Google to securely save your daily goal, 7-day history, and reminder schedule."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = dawakSecondaryTextColor(isDark),
                        textAlign = TextAlign.Center
                    )
                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = onSignInClick,
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DawakBrightBlue,
                            contentColor = DawakWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("water_tracker_google_signin_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = DawakWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "تسجيل الدخول بحساب Google" else "Sign in with Google",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item {
            WaterMedicalNoteCard(isArabic = isArabic, isDark = isDark)
        }
    }
}

@Composable
private fun WaterTrackerAuthenticatedContent(
    uid: String,
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { WaterTrackerRepository(context) }
    val userPrefs = remember(context) { UserPreferences(context) }

    var isLoading by remember(uid) { mutableStateOf(true) }
    var isSaving by remember(uid) { mutableStateOf(false) }
    var loadError by remember(uid) { mutableStateOf<String?>(null) }
    var snapshot by remember(uid) { mutableStateOf(WaterTrackerSnapshot()) }
    var editingSlotIndex by remember(uid) { mutableStateOf<Int?>(null) }
    var hasNotifPerm by remember {
        mutableStateOf(HealthWellnessScheduler.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || HealthWellnessScheduler.hasNotificationPermission(context)
        if (!hasNotifPerm) {
            onShowMessage(
                if (isArabic) {
                    "يرجى تفعيل إذن الإشعارات لتصلك تذكيرات شرب الماء."
                } else {
                    "Please allow notifications to receive water reminders."
                }
            )
        }
    }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !HealthWellnessScheduler.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun syncLocalReminders(enabled: Boolean, times: List<String>) {
        val sanitized = WaterTrackerConstants.sanitizeReminderTimes(times)
        scope.launch {
            userPrefs.setWaterCustomReminderSettings(enabled, sanitized)
            if (enabled) {
                HealthWellnessScheduler.scheduleWaterReminderSlots(context, sanitized)
            } else {
                HealthWellnessScheduler.cancelWaterReminder(context)
            }
        }
    }

    LaunchedEffect(uid) {
        isLoading = true
        loadError = null
        repository.observeWaterTracker(uid)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) {
                    throw error
                }
                loadError = fsError?.localizedMessage ?: error.localizedMessage
                isLoading = false
            }
            .collect { data ->
                snapshot = data
                isLoading = false
                loadError = null
            }
    }

    // Keep local AlarmManager notifications aligned with user's saved Firestore reminder config
    LaunchedEffect(uid, snapshot.hasSavedConfig, snapshot.config.remindersEnabled, snapshot.config.reminderTimes) {
        if (snapshot.hasSavedConfig) {
            userPrefs.setWaterCustomReminderSettings(
                enabled = snapshot.config.remindersEnabled,
                times = snapshot.config.reminderTimes
            )
            if (snapshot.config.remindersEnabled) {
                HealthWellnessScheduler.scheduleWaterReminderSlots(context, snapshot.config.reminderTimes)
            } else {
                HealthWellnessScheduler.cancelWaterReminder(context)
            }
        }
    }

    val config = snapshot.config
    val dailyGoal = WaterTrackerConstants.clampGoal(config.dailyGoalLiters)
    val maxCap = WaterTrackerConstants.maxAllowedIntake(dailyGoal)
    val todayLog = snapshot.todayLog()
    val todayIntake = todayLog.intakeLiters
    val canAddMore = todayIntake < maxCap - 0.009
    val canUndo = todayLog.entries.isNotEmpty()
    val canDecreaseGoal = dailyGoal > WaterTrackerConstants.MIN_DAILY_GOAL_LITERS + 0.01
    val canIncreaseGoal = dailyGoal < WaterTrackerConstants.MAX_DAILY_GOAL_LITERS - 0.01

    fun handleQuickAdd(liters: Double) {
        if (isSaving) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isSaving = true
        scope.launch {
            val result = repository.addWaterIntake(uid = uid, snapshot = snapshot, deltaLiters = liters)
            isSaving = false
            result.onSuccess { addResult ->
                when (addResult) {
                    is WaterAddResult.Added -> {
                        if (addResult.capped) {
                            onShowMessage(
                                if (isArabic) {
                                    "تم تسجيل ${formatLiters(addResult.addedLiters, true)} والوصول للحد الأقصى اليومي (${formatLiters(maxCap, true)})."
                                } else {
                                    "Added ${formatLiters(addResult.addedLiters, false)} (daily cap ${formatLiters(maxCap, false)} reached)."
                                }
                            )
                        }
                    }

                    is WaterAddResult.AlreadyAtCap -> {
                        onShowMessage(
                            if (isArabic) {
                                "وصلت للحد الأقصى المنطقي اليوم (${formatLiters(addResult.maxLiters, true)})."
                            } else {
                                "Daily intake cap reached (${formatLiters(addResult.maxLiters, false)})."
                            }
                        )
                    }

                    is WaterAddResult.EntryLimitReached -> {
                        onShowMessage(
                            if (isArabic) "تم الوصول لأقصى عدد إدخالات اليوم." else "Daily log entry limit reached."
                        )
                    }
                }
            }.onFailure {
                onShowMessage(
                    if (isArabic) "تعذر حفظ الكمية. حاول مرة أخرى." else "Could not save intake. Please retry."
                )
            }
        }
    }

    fun handleUndo() {
        if (isSaving || !canUndo) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isSaving = true
        scope.launch {
            val result = repository.undoLastEntry(uid = uid, snapshot = snapshot)
            isSaving = false
            result.onSuccess { removed ->
                if (removed != null) {
                    onShowMessage(
                        if (isArabic) {
                            "تم التراجع عن آخر إدخال (${formatLiters(removed, true)})."
                        } else {
                            "Undid last entry (${formatLiters(removed, false)})."
                        }
                    )
                }
            }.onFailure {
                onShowMessage(
                    if (isArabic) "تعذر التراجع عن آخر إدخال." else "Could not undo last entry."
                )
            }
        }
    }

    fun updateConfig(newGoal: Double, newEnabled: Boolean, newTimes: List<String>, successMsg: String? = null) {
        if (isSaving) return
        val safeGoal = WaterTrackerConstants.clampGoal(newGoal)
        val safeTimes = WaterTrackerConstants.sanitizeReminderTimes(newTimes)
        isSaving = true
        scope.launch {
            val res = repository.saveConfig(
                uid = uid,
                hasExistingConfig = snapshot.hasSavedConfig,
                dailyGoalLiters = safeGoal,
                remindersEnabled = newEnabled,
                reminderTimes = safeTimes
            )
            isSaving = false
            res.onSuccess {
                syncLocalReminders(newEnabled, safeTimes)
                if (!successMsg.isNullOrBlank()) onShowMessage(successMsg)
            }.onFailure {
                onShowMessage(
                    if (isArabic) "تعذر حفظ الإعدادات. حاول مرة أخرى." else "Could not save settings."
                )
            }
        }
    }

    editingSlotIndex?.let { slotIdx ->
        val currentStr = config.reminderTimes.getOrNull(slotIdx)
            ?: WaterTrackerConstants.DEFAULT_REMINDER_TIMES[slotIdx]
        val (initHour, initMinute) = WaterTrackerConstants.parseTime(currentStr)
        WaterReminderTimePickerSheet(
            slotIndex = slotIdx,
            initialHour = initHour,
            initialMinute = initMinute,
            isDark = isDark,
            isArabic = isArabic,
            strings = strings,
            onDismiss = { editingSlotIndex = null },
            onConfirm = { hour, minute ->
                editingSlotIndex = null
                ensureNotificationPermissionIfNeeded()
                val updated = config.reminderTimes.toMutableList().apply {
                    while (size < 3) add(WaterTrackerConstants.DEFAULT_REMINDER_TIMES[size])
                    this[slotIdx] = WaterTrackerConstants.formatTime(hour, minute)
                }
                updateConfig(
                    newGoal = dailyGoal,
                    newEnabled = true,
                    newTimes = updated,
                    successMsg = if (isArabic) {
                        "تم حفظ وقت التذكير (${updated[slotIdx]})"
                    } else {
                        "Reminder time saved (${updated[slotIdx]})"
                    }
                )
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WaterTrackerHeaderRow(
                isArabic = isArabic,
                strings = strings,
                isDark = isDark,
                onBack = onBack
            )
        }

        if (isLoading) {
            item {
                RoyalGlassCard(cornerRadius = DawakTokens.RadiusCard, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DawakBrightBlue)
                    }
                }
            }
        } else {
            if (!loadError.isNullOrBlank()) {
                item {
                    RoyalGlassCard(
                        cornerRadius = 18.dp,
                        accentColor = StatusError,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isArabic) {
                                "تعذر المزامنة الآن — يمكنك المحاولة مرة أخرى."
                            } else {
                                "Sync error — please try again."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // 1. Hero Bottle + Quick Add (+1 L, +2 L, +3 L) + Undo
            item {
                RoyalGlassCard(
                    cornerRadius = 26.dp,
                    accentColor = AccentCyan,
                    isHighlighted = todayIntake >= dailyGoal - 0.001,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WaterBottleFillVisual(
                            intakeLiters = todayIntake,
                            goalLiters = dailyGoal,
                            isDark = isDark,
                            isArabic = isArabic
                        )

                        val statusText = when {
                            !canAddMore -> if (isArabic) {
                                "وصلت للحد الأقصى اليومي (${formatLiters(maxCap, true)})"
                            } else {
                                "Daily intake cap reached (${formatLiters(maxCap, false)})"
                            }

                            todayIntake >= dailyGoal - 0.001 -> if (isArabic) {
                                "ممتاز! حققت هدفك اليومي من الماء"
                            } else {
                                "Great job! You reached today's water goal"
                            }

                            else -> {
                                val remaining = WaterTrackerConstants.round2((dailyGoal - todayIntake).coerceAtLeast(0.0))
                                if (isArabic) {
                                    "المتبقي للهدف: ${formatLiters(remaining, true)}"
                                } else {
                                    "Remaining to goal: ${formatLiters(remaining, false)}"
                                }
                            }
                        }

                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (todayIntake >= dailyGoal - 0.001) {
                                if (isDark) AccentTurquoise else AccentEmerald
                            } else {
                                dawakBodyColor(isDark)
                            },
                            textAlign = TextAlign.Center
                        )

                        // Quick Add Buttons: +1 L, +2 L, +3 L
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(1.0, 2.0, 3.0).forEach { amount ->
                                val label = if (isArabic) "+${amount.toInt()} لتر" else "+${amount.toInt()} L"
                                Button(
                                    onClick = { handleQuickAdd(amount) },
                                    enabled = canAddMore && !isSaving,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DawakBrightBlue,
                                        contentColor = DawakWhite,
                                        disabledContainerColor = DawakBrightBlue.copy(alpha = 0.25f),
                                        disabledContentColor = DawakWhite.copy(alpha = 0.55f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 50.dp)
                                        .testTag("water_quick_add_${amount.toInt()}l")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // Undo Last Entry
                        val lastEntry = todayLog.entries.lastOrNull()
                        OutlinedButton(
                            onClick = { handleUndo() },
                            enabled = canUndo && !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (canUndo) {
                                    if (isDark) AccentCyan.copy(alpha = 0.55f) else DawakPrimaryBlue.copy(alpha = 0.5f)
                                } else {
                                    if (isDark) DawakTokens.DarkGlassBorder else DawakTokens.LightGlassBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("water_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = null,
                                tint = if (canUndo) {
                                    if (isDark) AccentCyan else DawakPrimaryBlue
                                } else {
                                    dawakSecondaryTextColor(isDark).copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) {
                                    if (lastEntry != null) {
                                        "تراجع عن آخر إدخال (${formatLiters(lastEntry, true)})"
                                    } else {
                                        "تراجع عن آخر إدخال"
                                    }
                                } else {
                                    if (lastEntry != null) {
                                        "Undo last entry (${formatLiters(lastEntry, false)})"
                                    } else {
                                        "Undo last entry"
                                    }
                                },
                                fontWeight = FontWeight.Bold,
                                color = if (canUndo) {
                                    dawakHeadingColor(isDark)
                                } else {
                                    dawakSecondaryTextColor(isDark).copy(alpha = 0.5f)
                                }
                            )
                        }
                    }
                }
            }

            // 2. Daily Goal Stepper (default 3L, never below 3L)
            item {
                RoyalGlassCard(
                    cornerRadius = DawakTokens.RadiusCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("water_daily_goal_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "الهدف اليومي" else "Daily Goal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = if (isArabic) {
                                    "الحد الأدنى 3 لتر يومياً (يمكنك الزيادة فقط)"
                                } else {
                                    "Minimum 3 L per day (you can increase anytime)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (canDecreaseGoal) {
                                    DawakBrightBlue.copy(alpha = if (isDark) 0.24f else 0.14f)
                                } else {
                                    if (isDark) Color(0x18FFFFFF) else Color(0x18000000)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = (dailyGoal - WaterTrackerConstants.GOAL_STEP_LITERS)
                                            .coerceAtLeast(WaterTrackerConstants.MIN_DAILY_GOAL_LITERS)
                                        updateConfig(next, config.remindersEnabled, config.reminderTimes)
                                    },
                                    enabled = canDecreaseGoal && !isSaving,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("water_goal_decrease_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = if (isArabic) "تقليل الهدف" else "Decrease goal",
                                        tint = if (canDecreaseGoal) {
                                            if (isDark) DawakWhite else DawakPrimaryBlue
                                        } else {
                                            dawakSecondaryTextColor(isDark).copy(alpha = 0.4f)
                                        }
                                    )
                                }
                            }

                            Text(
                                text = formatLiters(dailyGoal, isArabic),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) AccentCyan else DawakPrimaryBlue,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 64.dp)
                                    .testTag("water_goal_value_text")
                            )

                            Surface(
                                shape = CircleShape,
                                color = if (canIncreaseGoal) {
                                    DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f)
                                } else {
                                    if (isDark) Color(0x18FFFFFF) else Color(0x18000000)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = (dailyGoal + WaterTrackerConstants.GOAL_STEP_LITERS)
                                            .coerceAtMost(WaterTrackerConstants.MAX_DAILY_GOAL_LITERS)
                                        updateConfig(next, config.remindersEnabled, config.reminderTimes)
                                    },
                                    enabled = canIncreaseGoal && !isSaving,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("water_goal_increase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = if (isArabic) "زيادة الهدف" else "Increase goal",
                                        tint = if (canIncreaseGoal) {
                                            if (isDark) DawakWhite else DawakPrimaryBlue
                                        } else {
                                            dawakSecondaryTextColor(isDark).copy(alpha = 0.4f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. 7-Day Bar Chart from saved Firestore data
            item {
                WaterSevenDayBarChartCard(
                    logsByDate = snapshot.logsByDate,
                    currentGoalLiters = dailyGoal,
                    isDark = isDark,
                    isArabic = isArabic
                )
            }

            // 4. 3 Daily Reminders Card (Free local AlarmManager notifications)
            item {
                RoyalGlassCard(
                    cornerRadius = DawakTokens.RadiusCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("water_reminders_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isArabic) "تذكيرات شرب الماء (3 يومياً)" else "Water Reminders (3 daily)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "تصلك كإشعارات محلية حتى عند إغلاق التطبيق"
                                        } else {
                                            "Local scheduled notifications even when app is closed"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dawakSecondaryTextColor(isDark)
                                    )
                                }
                            }

                            Switch(
                                checked = config.remindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) ensureNotificationPermissionIfNeeded()
                                    updateConfig(
                                        newGoal = dailyGoal,
                                        newEnabled = enabled,
                                        newTimes = config.reminderTimes,
                                        successMsg = if (enabled) {
                                            if (isArabic) "تم تفعيل 3 تذكيرات يومية للماء" else "3 daily water reminders enabled"
                                        } else {
                                            if (isArabic) "تم إيقاف تذكيرات الماء" else "Water reminders turned off"
                                        }
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DawakWhite,
                                    checkedTrackColor = DawakBrightBlue
                                ),
                                modifier = Modifier.testTag("water_reminders_toggle")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val slotLabelsAr = listOf("التذكير 1", "التذكير 2", "التذكير 3")
                            val slotLabelsEn = listOf("Reminder 1", "Reminder 2", "Reminder 3")
                            val times = WaterTrackerConstants.sanitizeReminderTimes(config.reminderTimes)

                            times.forEachIndexed { idx, timeStr ->
                                Surface(
                                    onClick = { editingSlotIndex = idx },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (config.remindersEnabled) {
                                        if (isDark) DawakPrimaryBlue.copy(alpha = 0.28f) else DawakSkyBlue.copy(alpha = 0.72f)
                                    } else {
                                        if (isDark) Color(0x16FFFFFF) else Color(0x12000000)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (config.remindersEnabled) {
                                            if (isDark) AccentCyan.copy(alpha = 0.45f) else DawakBrightBlue.copy(alpha = 0.45f)
                                        } else {
                                            if (isDark) DawakTokens.DarkGlassBorder else DawakTokens.LightGlassBorder
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 68.dp)
                                        .testTag("water_reminder_slot_$idx")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Alarm,
                                                contentDescription = null,
                                                tint = if (config.remindersEnabled) {
                                                    if (isDark) AccentCyan else DawakPrimaryBlue
                                                } else {
                                                    dawakSecondaryTextColor(isDark)
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isArabic) slotLabelsAr[idx] else slotLabelsEn[idx],
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = dawakSecondaryTextColor(isDark),
                                                maxLines = 1
                                            )
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = timeStr,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (config.remindersEnabled) {
                                                    dawakHeadingColor(isDark)
                                                } else {
                                                    dawakSecondaryTextColor(isDark)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (config.remindersEnabled && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { ensureNotificationPermissionIfNeeded() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "تفعيل إذن الإشعارات" else "Allow notification permission",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) AccentCyan else DawakPrimaryBlue
                                )
                            }
                        }
                    }
                }
            }

            // 5. Fixed Small Medical Note
            item {
                WaterMedicalNoteCard(isArabic = isArabic, isDark = isDark)
            }
        }
    }
}

@Composable
private fun WaterMedicalNoteCard(
    isArabic: Boolean,
    isDark: Boolean
) {
    RoyalGlassCard(
        cornerRadius = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("water_medical_note")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = if (isDark) AccentCyan.copy(alpha = 0.85f) else DawakPrimaryBlue.copy(alpha = 0.85f),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Text(
                text = if (isArabic) {
                    "إرشادات عامة فقط. إذا كنت تعاني من أمراض الكلى أو القلب، استشر طبيبك حول كمية السوائل المسموح بها."
                } else {
                    "General guidance only. If you have kidney or heart conditions, ask your doctor about fluid limits."
                },
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                lineHeight = 18.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaterReminderTimePickerSheet(
    slotIndex: Int,
    initialHour: Int,
    initialMinute: Int,
    isDark: Boolean,
    isArabic: Boolean,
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
        modifier = Modifier.testTag("water_time_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isArabic) {
                    "اختر وقت التذكير ${slotIndex + 1}"
                } else {
                    "Pick Reminder ${slotIndex + 1} Time"
                },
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
                        .testTag("water_confirm_time_button")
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
