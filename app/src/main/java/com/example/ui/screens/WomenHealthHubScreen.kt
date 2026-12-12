package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.local.UserEntity
import com.example.data.womenhealth.CyclePredictionInfo
import com.example.data.womenhealth.OvulationPredictionInfo
import com.example.data.womenhealth.PregnancyMath
import com.example.data.womenhealth.PregnancyProgressInfo
import com.example.data.womenhealth.WomenCycleCalendarMath
import com.example.data.womenhealth.WomenHealthRepository
import com.example.data.womenhealth.WomenHealthSnapshot
import com.example.i18n.Strings
import com.example.notifications.WomenCycleReminderScheduler
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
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
import kotlin.math.hypot

enum class WomenHealthSubScreen {
    HUB,
    CYCLE_TRACKING,
    OVULATION,
    PREGNANCY
}

// Softer rose-and-blue accent tokens harmonized with Royal Medical Blue
object WomenHealthColors {
    val SoftRoseTop = Color(0xFFF472B6)
    val SoftRoseBottom = Color(0xFFDB2777)
    val SoftRoseBlueTop = Color(0xFFEC4899)
    val SoftRoseBlueBottom = DawakPrimaryBlue
    val SoftLavenderTop = Color(0xFFC084FC)
    val SoftLavenderBottom = Color(0xFF7C3AED)
    val SoftPeriwinkleTop = Color(0xFF818CF8)
    val SoftPeriwinkleBottom = DawakPrimaryBlue
    val SoftRoseFill = Color(0xFFE86A92)
}

@Composable
fun WomenHealthContainer(
    activeSubScreen: WomenHealthSubScreen,
    onSelectSubScreen: (WomenHealthSubScreen) -> Unit,
    currentUser: UserEntity?,
    language: AppLanguage,
    strings: Strings,
    isDark: Boolean,
    onOpenDoseSchedule: () -> Unit,
    onLeaveUnauthorized: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit = onLeaveUnauthorized,
    onSelectHealthSection: (MyHealthSectionTab) -> Unit = {}
) {
    val context = LocalContext.current
    val isArabic = language == AppLanguage.AR

    // Strict real protection: re-check saved account gender on entry and on any user change
    val isFemale = currentUser?.gender?.trim()?.lowercase() == "female"
    LaunchedEffect(currentUser?.id, currentUser?.gender) {
        if (!isFemale) {
            WomenCycleReminderScheduler.cancelReminder(context)
            onLeaveUnauthorized()
        }
    }
    if (!isFemale) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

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
                onUnauthenticated = { /* wait for interactive Google Sign-In button */ }
            )
        }
    }

    val activeUid = firebaseUser?.uid?.takeIf { it.isNotBlank() }
    if (activeUid == null) {
        WomenHealthGoogleAuthGate(
            isArabic = isArabic,
            isDark = isDark,
            isSigningIn = isSigningIn,
            errorText = signInError,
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
        return
    }

    // Scope all Firestore state strictly by activeUid so account switches never leak listeners
    key(activeUid) {
        WomenHealthAuthenticatedHost(
            uid = activeUid,
            activeSubScreen = activeSubScreen,
            onSelectSubScreen = onSelectSubScreen,
            isArabic = isArabic,
            strings = strings,
            isDark = isDark,
            onBack = onBack,
            onSelectHealthSection = onSelectHealthSection,
            onOpenDoseSchedule = onOpenDoseSchedule,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun WomenHealthGoogleAuthGate(
    isArabic: Boolean,
    isDark: Boolean,
    isSigningIn: Boolean,
    errorText: String?,
    onSignInClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("women_health_auth_gate"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            RoyalGlassCard(
                cornerRadius = 24.dp,
                accentColor = WomenHealthColors.SoftRoseTop,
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
                        topColor = WomenHealthColors.SoftRoseTop,
                        bottomColor = DawakPrimaryBlue,
                        size = 64.dp,
                        iconSize = 30.dp,
                        cornerRadius = 20.dp
                    )
                    Text(
                        text = if (isArabic) "صحة المرأة — خصوصية تامة" else "Women's Health — Private Sync",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) {
                            "يتم حفظ بيانات صحة المرأة الخاصة بك بشكل آمن وخاص بكِ وحدك فقط. سجّلي الدخول بحساب Google للمتابعة."
                        } else {
                            "Your Women's Health records are stored privately for your account only. Sign in with Google to continue."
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
                            containerColor = WomenHealthColors.SoftRoseBottom,
                            contentColor = DawakWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("women_health_google_signin_button")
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
            WomenHealthPersistentNote(isArabic = isArabic, isDark = isDark)
        }
    }
}

@Composable
private fun WomenHealthAuthenticatedHost(
    uid: String,
    activeSubScreen: WomenHealthSubScreen,
    onSelectSubScreen: (WomenHealthSubScreen) -> Unit,
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit,
    onSelectHealthSection: (MyHealthSectionTab) -> Unit,
    onOpenDoseSchedule: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { WomenHealthRepository(context) }
    val scope = rememberCoroutineScope()

    var profileSynced by remember(uid) { mutableStateOf(false) }
    var isLoading by remember(uid) { mutableStateOf(true) }
    var snapshot by remember(uid) { mutableStateOf(WomenHealthSnapshot()) }
    var loadError by remember(uid) { mutableStateOf<String?>(null) }
    var isSaving by remember(uid) { mutableStateOf(false) }

    LaunchedEffect(uid) {
        isLoading = true
        loadError = null
        val syncResult = repository.syncUserGenderProfile(uid = uid, gender = "female")
        if (syncResult.isFailure) {
            loadError = syncResult.exceptionOrNull()?.localizedMessage
                ?: if (isArabic) "تعذر الاتصال بحسابك السحابي" else "Failed to sync private profile"
            isLoading = false
            return@LaunchedEffect
        }
        profileSynced = true

        repository.observeWomenHealth(uid)
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && firestoreErr == null) {
                    throw error
                }
                loadError = (firestoreErr ?: error).localizedMessage
                    ?: if (isArabic) "تعذر تحميل بيانات صحة المرأة" else "Failed to load Women's Health data"
                isLoading = false
            }
            .collect { data ->
                snapshot = data
                loadError = null
                isLoading = false
            }
    }

    val prediction = remember(snapshot.config, snapshot.cycles) {
        WomenCycleCalendarMath.computePrediction(snapshot.config, snapshot.cycles)
    }
    val ovulationPrediction = remember(prediction) {
        WomenCycleCalendarMath.computeOvulationPrediction(prediction)
    }
    val pregnancyProgress = remember(snapshot.pregnancyConfig) {
        PregnancyMath.computeProgress(snapshot.pregnancyConfig)
    }

    // Keep local period reminder alarm synced whenever config/prediction updates
    LaunchedEffect(profileSynced, snapshot.config?.reminderEnabled, prediction?.nextPeriodStartDate, prediction?.effectiveAverageCycleLength) {
        if (profileSynced) {
            val enabled = snapshot.config?.reminderEnabled == true
            WomenCycleReminderScheduler.syncReminder(
                context = context,
                enabled = enabled,
                predictedNextStartDate = prediction?.nextPeriodStartDate,
                averageCycleLength = prediction?.effectiveAverageCycleLength ?: snapshot.config?.averageCycleLength ?: 28
            )
        }
    }

    // Keep local fertile window start reminder synced whenever config/ovulation prediction updates
    LaunchedEffect(
        profileSynced,
        snapshot.config?.fertileReminderEnabled,
        ovulationPrediction?.fertileWindowStartDate,
        prediction?.effectiveAverageCycleLength
    ) {
        if (profileSynced) {
            val fertileEnabled = snapshot.config?.fertileReminderEnabled == true
            WomenCycleReminderScheduler.syncFertileWindowReminder(
                context = context,
                enabled = fertileEnabled,
                fertileWindowStartDate = ovulationPrediction?.fertileWindowStartDate,
                averageCycleLength = prediction?.effectiveAverageCycleLength ?: snapshot.config?.averageCycleLength ?: 28
            )
        }
    }

    // Keep local pregnancy checkup day-before reminders synced whenever pregnancy state/appointments update
    LaunchedEffect(
        profileSynced,
        snapshot.pregnancyConfig?.active,
        snapshot.pregnancyAppointments
    ) {
        if (profileSynced) {
            WomenCycleReminderScheduler.syncPregnancyAppointments(
                context = context,
                active = snapshot.pregnancyConfig?.active == true,
                appointments = snapshot.pregnancyAppointments
            )
        }
    }

    when (activeSubScreen) {
        WomenHealthSubScreen.HUB -> WomenHealthV2HubScreen(
            loadError = loadError,
            isArabic = isArabic,
            strings = strings,
            isDark = isDark,
            onBack = onBack,
            onSelectSubScreen = onSelectSubScreen
        )

        WomenHealthSubScreen.CYCLE_TRACKING -> WomenCycleTrackingScreen(
            snapshot = snapshot,
            prediction = prediction,
            isLoading = isLoading,
            isSaving = isSaving,
            loadError = loadError,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(WomenHealthSubScreen.HUB) },
            onSaveInitialSetup = { lastStart, avgLen, periodLen, reminderOn ->
                scope.launch {
                    isSaving = true
                    val res = repository.saveInitialSetup(
                        uid = uid,
                        lastPeriodStartDate = lastStart,
                        averageCycleLength = avgLen,
                        periodLength = periodLen,
                        reminderEnabled = reminderOn,
                        existingConfig = snapshot.config,
                        existingCycles = snapshot.cycles
                    )
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ الإعدادات، حاولي مرة أخرى"
                            else "Could not save setup, please try again"
                        )
                    }
                }
            },
            onUpdateSettings = { avgLen, periodLen, reminderOn ->
                scope.launch {
                    isSaving = true
                    val res = repository.updateCycleSettings(
                        uid = uid,
                        averageCycleLength = avgLen,
                        periodLength = periodLen,
                        reminderEnabled = reminderOn,
                        existingConfig = snapshot.config
                    )
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر تحديث الإعدادات"
                            else "Could not update settings"
                        )
                    }
                }
            },
            onToggleReminder = { enabled ->
                scope.launch {
                    val cfg = snapshot.config
                    val res = repository.updateCycleSettings(
                        uid = uid,
                        averageCycleLength = cfg?.averageCycleLength ?: 28,
                        periodLength = cfg?.periodLength ?: 5,
                        reminderEnabled = enabled,
                        existingConfig = cfg
                    )
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر تحديث التذكير"
                            else "Could not update reminder"
                        )
                    }
                }
            },
            onSaveCycle = { existingId, startDate, endDate, note ->
                scope.launch {
                    isSaving = true
                    val res = repository.savePeriodCycle(
                        uid = uid,
                        existingCycleId = existingId,
                        startDate = startDate,
                        endDate = endDate,
                        note = note,
                        currentCycles = snapshot.cycles,
                        currentConfig = snapshot.config
                    )
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ الدورة"
                            else "Could not save cycle"
                        )
                    }
                }
            },
            onDeleteCycle = { cycleId ->
                scope.launch {
                    isSaving = true
                    val res = repository.deletePeriodCycle(
                        uid = uid,
                        cycleId = cycleId,
                        currentCycles = snapshot.cycles,
                        currentConfig = snapshot.config
                    )
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حذف الدورة"
                            else "Could not delete cycle"
                        )
                    }
                }
            },
            onSaveDailyLog = { date, symptoms, note ->
                scope.launch {
                    isSaving = true
                    val res = repository.saveDailyLog(
                        uid = uid,
                        date = date,
                        symptoms = symptoms,
                        note = note,
                        existingLog = snapshot.dailyLogsByDate[date]
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ السجل اليومي"
                            else "Daily log saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ السجل اليومي"
                            else "Could not save daily log"
                        )
                    }
                }
            }
        )

        WomenHealthSubScreen.OVULATION -> WomenOvulationScreen(
            snapshot = snapshot,
            prediction = prediction,
            ovulationPrediction = ovulationPrediction,
            isLoading = isLoading,
            isSaving = isSaving,
            loadError = loadError,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(WomenHealthSubScreen.HUB) },
            onOpenCycleSetup = { onSelectSubScreen(WomenHealthSubScreen.CYCLE_TRACKING) },
            onToggleFertileReminder = { enabled ->
                scope.launch {
                    val res = repository.updateFertileReminder(
                        uid = uid,
                        enabled = enabled,
                        existingConfig = snapshot.config
                    )
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر تحديث التذكير"
                            else "Could not update reminder"
                        )
                    }
                }
            },
            onSaveOvulationLog = { date, lhResult, basalTempC, mucusNote, note ->
                scope.launch {
                    isSaving = true
                    val res = repository.saveOvulationLog(
                        uid = uid,
                        date = date,
                        lhResult = lhResult,
                        basalTempC = basalTempC,
                        cervicalMucusNote = mucusNote,
                        note = note,
                        existingLog = snapshot.ovulationLogsByDate[date]
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ سجل التبويض"
                            else "Ovulation log saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ سجل التبويض"
                            else "Could not save ovulation log"
                        )
                    }
                }
            }
        )

        WomenHealthSubScreen.PREGNANCY -> WomenPregnancyScreen(
            snapshot = snapshot,
            progress = pregnancyProgress,
            isLoading = isLoading,
            isSaving = isSaving,
            loadError = loadError,
            isArabic = isArabic,
            isDark = isDark,
            onBackToHub = { onSelectSubScreen(WomenHealthSubScreen.HUB) },
            onOpenDoseSchedule = onOpenDoseSchedule,
            onSavePregnancyConfig = { entryMode, lmpDate, dueDate ->
                scope.launch {
                    isSaving = true
                    val res = repository.savePregnancyConfig(
                        uid = uid,
                        entryMode = entryMode,
                        lmpDate = lmpDate,
                        dueDate = dueDate,
                        existingConfig = snapshot.pregnancyConfig
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ بيانات متابعة الحمل"
                            else "Pregnancy tracking saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ بيانات الحمل، حاولي مرة أخرى"
                            else "Could not save pregnancy tracking"
                        )
                    }
                }
            },
            onEndTracking = {
                scope.launch {
                    isSaving = true
                    val res = repository.endPregnancyTracking(
                        uid = uid,
                        existingConfig = snapshot.pregnancyConfig
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم إنهاء متابعة الحمل"
                            else "Pregnancy tracking ended"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر إنهاء المتابعة"
                            else "Could not end tracking"
                        )
                    }
                }
            },
            onSaveAppointment = { existingId, date, time, doctorOrPlace, note ->
                scope.launch {
                    isSaving = true
                    val res = repository.savePregnancyAppointment(
                        uid = uid,
                        existingId = existingId,
                        date = date,
                        time = time,
                        doctorOrPlace = doctorOrPlace,
                        note = note
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ موعد الفحص"
                            else "Appointment saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ الموعد"
                            else "Could not save appointment"
                        )
                    }
                }
            },
            onDeleteAppointment = { appointmentId ->
                scope.launch {
                    isSaving = true
                    val res = repository.deletePregnancyAppointment(uid = uid, appointmentId = appointmentId)
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حذف الموعد"
                            else "Could not delete appointment"
                        )
                    }
                }
            },
            onSaveWeight = { existingId, date, weightKg, note ->
                scope.launch {
                    isSaving = true
                    val res = repository.savePregnancyWeight(
                        uid = uid,
                        existingId = existingId,
                        date = date,
                        weightKg = weightKg,
                        note = note
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ قراءة الوزن"
                            else "Weight entry saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ الوزن"
                            else "Could not save weight entry"
                        )
                    }
                }
            },
            onDeleteWeight = { weightId ->
                scope.launch {
                    isSaving = true
                    val res = repository.deletePregnancyWeight(uid = uid, weightId = weightId)
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حذف قراءة الوزن"
                            else "Could not delete weight entry"
                        )
                    }
                }
            },
            onSaveSymptom = { existingId, date, note ->
                scope.launch {
                    isSaving = true
                    val res = repository.savePregnancySymptom(
                        uid = uid,
                        existingId = existingId,
                        date = date,
                        note = note
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ ملاحظة الأعراض"
                            else "Symptom note saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ الملاحظة"
                            else "Could not save symptom note"
                        )
                    }
                }
            },
            onDeleteSymptom = { symptomId ->
                scope.launch {
                    isSaving = true
                    val res = repository.deletePregnancySymptom(uid = uid, symptomId = symptomId)
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حذف الملاحظة"
                            else "Could not delete symptom note"
                        )
                    }
                }
            },
            onSaveKickSession = { date, startedAtMillis, durationSeconds, kickCount ->
                scope.launch {
                    isSaving = true
                    val res = repository.savePregnancyKickSession(
                        uid = uid,
                        date = date,
                        startedAtMillis = startedAtMillis,
                        durationSeconds = durationSeconds,
                        kickCount = kickCount
                    )
                    isSaving = false
                    if (res.isSuccess) {
                        onShowMessage(
                            if (isArabic) "تم حفظ جلسة عدّ الحركة"
                            else "Kick counter session saved"
                        )
                    } else {
                        onShowMessage(
                            if (isArabic) "تعذر حفظ جلسة عدّ الحركة"
                            else "Could not save kick session"
                        )
                    }
                }
            },
            onDeleteKickSession = { sessionId ->
                scope.launch {
                    isSaving = true
                    val res = repository.deletePregnancyKickSession(uid = uid, sessionId = sessionId)
                    isSaving = false
                    if (res.isFailure) {
                        onShowMessage(
                            if (isArabic) "تعذر حذف الجلسة"
                            else "Could not delete session"
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun WomenHealthV2HubScreen(
    loadError: String?,
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit,
    onSelectSubScreen: (WomenHealthSubScreen) -> Unit
) {
    val particlesController = rememberWomenParticlesTouchController()
    val viewConfig = LocalViewConfiguration.current
    var headerBounds by remember { mutableStateOf<Rect?>(null) }

    val headingColor = if (isDark) WomenV2Colors.DarkText else WomenV2Colors.LightText
    val mutedColor = if (isDark) WomenV2Colors.DarkMuted else WomenV2Colors.LightMuted
    val chipTextColor = if (isDark) Color(0xFFFFE3EE) else WomenV2Colors.LightChipText
    val chipBgColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.70f)
    val chipBorderColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color(0x40B0306A)
    val cycleLinkColor = if (isDark) WomenV2Colors.DarkCycleLink else WomenV2Colors.LightLinkRose
    val ovulationLinkColor = if (isDark) WomenV2Colors.DarkOvulationLink else WomenV2Colors.LightLinkRose
    val pregnancyLinkColor = if (isDark) WomenV2Colors.DarkPregnancyLink else WomenV2Colors.LightLinkRose
    val noteBgColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.65f)
    val noteBorderColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0x33B0306A)
    val noteIconColor = if (isDark) WomenV2Colors.DarkCycleLink else Color(0xFFEE5F94)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("women_health_hub")
            .pointerInput(viewConfig.touchSlop) {
                awaitPointerEventScope {
                    var downPos: Offset? = null
                    var movedTooMuch = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val changes = event.changes
                        val primary = changes.firstOrNull() ?: continue
                        val inHeader = headerBounds?.contains(primary.position) == true

                        if (changes.any { it.pressed }) {
                            particlesController.updatePointer(primary.position.x, primary.position.y)
                            if (downPos == null) {
                                downPos = primary.position
                                movedTooMuch = inHeader
                            } else if (!movedTooMuch) {
                                val dist = hypot(
                                    primary.position.x - downPos.x,
                                    primary.position.y - downPos.y
                                )
                                if (dist > viewConfig.touchSlop) {
                                    movedTooMuch = true
                                }
                            }
                        } else {
                            if (downPos != null && !movedTooMuch && !inHeader) {
                                particlesController.triggerBurstAt(primary.position.x, primary.position.y)
                            }
                            downPos = null
                            movedTooMuch = false
                            particlesController.clearPointer()
                        }
                    }
                }
            }
    ) {
        WomenHealthV2BackgroundSurface(isDark = isDark)
        WomenHealthParticlesCanvas(
            isDark = isDark,
            controller = particlesController
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WomenHealthHeaderRow(
                title = if (isArabic) "صحتي" else "My Health",
                isDark = isDark,
                backContentDescription = strings.cancel,
                onBack = onBack,
                modifier = Modifier.onGloballyPositioned { headerBounds = it.boundsInParent() }
            )

            // Hero card "صحة المرأة"
            WomenGlassCard(
                isDark = isDark,
                isHero = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 158.dp)
                    .testTag("women_v2_hero_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WomenHealthHeroOrb(isDark = isDark)

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "صحة المرأة" else "Women's Health",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (isArabic) {
                                "متابعة خاصة بك وحدك بأعلى درجات الخصوصية"
                            } else {
                                "Private personal health tracking with complete privacy"
                            },
                            fontSize = 11.5.sp,
                            lineHeight = 19.5.sp,
                            color = mutedColor
                        )
                        Spacer(modifier = Modifier.height(9.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipBgColor)
                                .border(1.dp, chipBorderColor, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            WomenLockSmallIcon(tint = chipTextColor)
                            Text(
                                text = if (isArabic) "خصوصية تامة" else "Complete Privacy",
                                fontSize = 11.sp,
                                color = chipTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (!loadError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.22f else 0.12f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = loadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = headingColor,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Two mini cards side by side: Cycle & Ovulation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WomenGlassCard(
                    isDark = isDark,
                    onClick = { onSelectSubScreen(WomenHealthSubScreen.CYCLE_TRACKING) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .defaultMinSize(minHeight = 140.dp)
                        .testTag("women_tile_cycle")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        WomenCycleMiniGraphic(isDark = isDark)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column {
                            Text(
                                text = if (isArabic) "الدورة الشهرية" else "Period Cycle",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = headingColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "ابدئي الإعداد" else "Start setup",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cycleLinkColor
                                )
                                WomenSmallChevron(tint = cycleLinkColor)
                            }
                        }
                    }
                }

                WomenGlassCard(
                    isDark = isDark,
                    onClick = { onSelectSubScreen(WomenHealthSubScreen.OVULATION) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .defaultMinSize(minHeight = 140.dp)
                        .testTag("women_tile_ovulation")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        WomenOvulationMiniGraphic()
                        Spacer(modifier = Modifier.height(8.dp))
                        Column {
                            Text(
                                text = if (isArabic) "التبويض" else "Ovulation",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = headingColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "ابدئي الإعداد" else "Start setup",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ovulationLinkColor
                                )
                                WomenSmallChevron(tint = ovulationLinkColor)
                            }
                        }
                    }
                }
            }

            // Wide card "الحمل"
            WomenGlassCard(
                isDark = isDark,
                onClick = { onSelectSubScreen(WomenHealthSubScreen.PREGNANCY) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 104.dp)
                    .testTag("women_tile_pregnancy")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WomenPregnancyOrbitGraphic()
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "الحمل" else "Pregnancy",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isArabic) "ابدئي المتابعة" else "Start tracking",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pregnancyLinkColor
                            )
                            WomenSmallChevron(tint = pregnancyLinkColor)
                        }
                    }
                }
            }

            // Disclaimer note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(noteBgColor)
                    .border(1.dp, noteBorderColor, RoundedCornerShape(18.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp)
                    .testTag("women_health_persistent_note"),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WomenInfoNoteIcon(
                    tint = noteIconColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = if (isArabic) {
                        "التوقعات تقديرية وتختلف من سيدة لأخرى، ولا تغني عن استشارة الطبيبة."
                    } else {
                        "Predictions are estimates that vary from person to person and do not replace a doctor's consultation."
                    },
                    fontSize = 11.sp,
                    lineHeight = 19.8.sp,
                    color = mutedColor
                )
            }
        }
    }
}

@Composable
fun WomenHealthV2WaterScreen(
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val particlesController = rememberWomenParticlesTouchController()
    val headingColor = if (isDark) WomenV2Colors.DarkText else WomenV2Colors.LightText
    val mutedColor = if (isDark) WomenV2Colors.DarkMuted else WomenV2Colors.LightMuted
    val chipColor = if (isDark) WomenV2Colors.DarkCycleLink else WomenV2Colors.LightLinkRose

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("women_water_screen")
    ) {
        WomenHealthV2BackgroundSurface(isDark = isDark)
        WomenHealthParticlesCanvas(isDark = isDark, controller = particlesController)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WomenHealthHeaderRow(
                title = if (isArabic) "الماء" else "Water",
                isDark = isDark,
                backContentDescription = strings.cancel,
                onBack = onBack
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                WomenGlassCard(
                    isDark = isDark,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "الماء" else "Water",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.comingSoon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = chipColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isArabic) {
                                "متابعة شرب الماء اليومي ستتوفر قريباً."
                            } else {
                                "Daily hydration tracking will be available soon."
                            },
                            fontSize = 12.sp,
                            color = mutedColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WomenHealthPersistentNote(
    isArabic: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) {
            DawakDarkNavy.copy(alpha = 0.6f)
        } else {
            DawakSkyBlue.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = WomenHealthColors.SoftRoseTop.copy(alpha = if (isDark) 0.3f else 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("women_health_persistent_note")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = if (isDark) WomenHealthColors.SoftRoseTop else WomenHealthColors.SoftRoseBottom,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isArabic) {
                    "التوقعات تقديرية وتختلف من سيدة لأخرى، ولا تغني عن استشارة الطبيبة"
                } else {
                    "Predictions are estimates that vary from person to person and do not replace a doctor's consultation."
                },
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                lineHeight = 18.sp
            )
        }
    }
}
