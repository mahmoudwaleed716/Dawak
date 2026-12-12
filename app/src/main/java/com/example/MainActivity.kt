package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.ui.screens.MissingGenderDialog
import com.example.ui.screens.PrivacyVaultScreen
import com.example.ui.screens.TermsPrescriptionScreen
import com.example.ui.screens.UserGuideJourneyScreen
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import com.example.ui.components.BottomNavItemSpec
import com.example.ui.components.DawakFloatingBottomNav
import com.example.ui.components.LocalBottomNavContentPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import com.example.ui.screens.CareSectionScreen
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.config.PharmacyConfig
import com.example.data.local.BookingStatus
import com.example.data.local.ProductEntity
import com.example.i18n.AppStrings
import com.example.i18n.Strings
import com.example.notifications.HealthWellnessScheduler
import com.example.notifications.MedAlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.CatalogManagementViewModel
import com.example.ui.PharmacyViewModel
import com.example.ui.screens.staffErrorLocalizedMessage
import com.example.ui.staff.StaffManagementViewModel
import com.example.ui.staff.StaffSessionViewModel
import com.example.ui.components.BackgroundPreset
import com.example.ui.components.DawakDrawerSheetContent
import com.example.ui.components.DawakHorizontalLogo
import com.example.ui.components.DawakInteractiveBackground
import com.example.ui.components.DawakSplashOverlay
import com.example.ui.components.DawakTopBarLogo
import com.example.ui.components.DawakUserAvatar
import com.example.ui.components.FlyingCapsuleOverlay
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.passiveBackgroundTouchTracker
import com.example.ui.components.rememberBackgroundInteractionState
import com.example.ui.components.rememberPrefersReducedMotion
import kotlinx.coroutines.delay
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.BehindDawakScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.EmergencyScreen
import com.example.ui.screens.FavoriteMedicinesScreen
import com.example.ui.screens.FirstAidScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.DailyTrackingActions
import com.example.ui.screens.MyBookingsScreen
import com.example.ui.screens.MyHealthContainerScreen
import com.example.ui.screens.MyHealthSectionTab
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SettingsScreen
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatSenderRole
import com.example.data.preferences.UserPreferences
import com.example.data.repository.ChatRepository
import com.example.ui.chat.ChatViewModel
import com.example.ui.chat.observeNetworkConnectivity
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.PatientChatScreen
import com.example.ui.screens.PharmacistChatScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ServicesScreen
import com.example.util.signOutFirebaseSession
import com.google.firebase.firestore.FirebaseFirestore
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val deepLinkMyHealth = mutableStateOf(false)
    private val deepLinkRefills = mutableStateOf(false)
    private val deepLinkOpenHome = mutableStateOf(false)
    private val deepLinkNotifTarget = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        super.onCreate(savedInstanceState)

        window.setBackgroundDrawableResource(R.drawable.splash_launch_gradient)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)
        handleHealthDeepLink(intent)
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            // Defer non-urgent notification channel setup slightly so frame #0 paints immediately
            delay(350L)
            NotificationHelper.ensureChannel(applicationContext)
            MedAlarmScheduler.ensureChannel(applicationContext)
            HealthWellnessScheduler.ensureChannels(applicationContext)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            PharmacyAppRoot(
                initialOpenMyHealth = deepLinkMyHealth.value,
                initialOpenRefills = deepLinkRefills.value,
                initialOpenHome = deepLinkOpenHome.value,
                initialNotifTarget = deepLinkNotifTarget.value,
                onDeepLinkConsumed = {
                    deepLinkMyHealth.value = false
                    deepLinkRefills.value = false
                    deepLinkOpenHome.value = false
                    deepLinkNotifTarget.value = null
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleHealthDeepLink(intent)
    }

    private fun handleHealthDeepLink(intent: Intent?) {
        if (intent?.getBooleanExtra(MedAlarmScheduler.EXTRA_OPEN_MY_HEALTH, false) == true) {
            deepLinkMyHealth.value = true
            deepLinkRefills.value = intent.getBooleanExtra(MedAlarmScheduler.EXTRA_OPEN_REFILLS, false)
        }
        if (intent?.getBooleanExtra(HealthWellnessScheduler.EXTRA_OPEN_HOME, false) == true) {
            deepLinkOpenHome.value = true
        }
        val target = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_TARGET)?.takeIf { it.isNotBlank() }
        if (target != null) {
            deepLinkNotifTarget.value = target
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmacyAppRoot(
    viewModel: PharmacyViewModel = viewModel(),
    initialOpenMyHealth: Boolean = false,
    initialOpenRefills: Boolean = false,
    initialOpenHome: Boolean = false,
    initialNotifTarget: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val usersById by viewModel.usersById.collectAsStateWithLifecycle()
    val ownerUser by viewModel.ownerUser.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val isProductsLoading by viewModel.isProductsLoading.collectAsStateWithLifecycle()
    val isStartupReady by viewModel.isStartupReady.collectAsStateWithLifecycle()
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val allBookings by viewModel.allBookings.collectAsStateWithLifecycle()
    val customerBookings by viewModel.customerBookings.collectAsStateWithLifecycle()
    val pendingOwnerBookingCount by viewModel.pendingOwnerBookingCount.collectAsStateWithLifecycle()
    val unreadCustomerBookingCount by viewModel.unreadCustomerBookingCount.collectAsStateWithLifecycle()
    val lastSubmittedBooking by viewModel.lastSubmittedBooking.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val excelState by viewModel.excelState.collectAsStateWithLifecycle()
    val imageBatchState by viewModel.imageBatchState.collectAsStateWithLifecycle()
    val cleanupReport by viewModel.catalogCleanupReport.collectAsStateWithLifecycle()
    val catalogFilterStates by viewModel.catalogFilterStates.collectAsStateWithLifecycle()
    val backgroundEffectsEnabled by viewModel.backgroundEffectsEnabled.collectAsStateWithLifecycle()
    val myHealthUiState by viewModel.myHealthUiState.collectAsStateWithLifecycle()
    val dailyTrackingUiState by viewModel.dailyTrackingUiState.collectAsStateWithLifecycle()
    val wellnessNotificationSettings by viewModel.wellnessNotificationSettings.collectAsStateWithLifecycle()
    val seniorModeEnabled by viewModel.seniorModeEnabled.collectAsStateWithLifecycle()
    val visualQualityMode by viewModel.visualQualityMode.collectAsStateWithLifecycle()
    val batteryOptPromptShown by viewModel.batteryOptPromptShown.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val activePromotions by viewModel.activePromotions.collectAsStateWithLifecycle()
    val allPrescriptions by viewModel.allPrescriptions.collectAsStateWithLifecycle()
    val hasMorePharmacistPrescriptions by viewModel.hasMorePharmacistPrescriptions.collectAsStateWithLifecycle()
    val newPrescriptionCount by viewModel.newPrescriptionCount.collectAsStateWithLifecycle()
    val favoriteMedicines by viewModel.favoriteMedicines.collectAsStateWithLifecycle()
    val favoriteProductIds by viewModel.favoriteProductIds.collectAsStateWithLifecycle()
    val favoritesLoading by viewModel.favoritesLoading.collectAsStateWithLifecycle()
    val favoritesFirebaseUid by viewModel.firebaseUid.collectAsStateWithLifecycle()
    val firestoreAllOrders by viewModel.firestoreAllOrders.collectAsStateWithLifecycle()
    val hasMorePharmacistOrders by viewModel.hasMorePharmacistOrders.collectAsStateWithLifecycle()
    val firestoreCustomerOrders by viewModel.firestoreCustomerOrders.collectAsStateWithLifecycle()
    val pendingPharmacistOrderCount by viewModel.pendingPharmacistOrderCount.collectAsStateWithLifecycle()
    val isPlacingOrder by viewModel.isPlacingOrder.collectAsStateWithLifecycle()
    val updatingOrderIds by viewModel.updatingOrderIds.collectAsStateWithLifecycle()
    val bulkImportState by viewModel.bulkImportState.collectAsStateWithLifecycle()

    // Refresh Supabase catalog overrides & custom products live whenever the app returns to foreground
    val appLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(appLifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLiveCatalogOnFocus()
            }
        }
        appLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { appLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifSyncScope = rememberCoroutineScope()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notifSyncScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                HealthWellnessScheduler.syncAllSchedules(context)
            }
        }
    }
    val ensureNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val chatViewModel: ChatViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                ChatViewModel(
                    repository = ChatRepository(firestore),
                    preferences = UserPreferences(app),
                    networkFlow = observeNetworkConnectivity(app),
                    appContext = app
                )
            }
        }
    )
    val staffSessionViewModel: StaffSessionViewModel = viewModel(
        factory = remember(context) {
            StaffSessionViewModel.factory(context.applicationContext as android.app.Application)
        }
    )
    val staffSessionState by staffSessionViewModel.uiState.collectAsStateWithLifecycle()
    val activeStaff = staffSessionState.activeStaff
    val chatSessionReady by chatViewModel.chatSessionReady.collectAsStateWithLifecycle()
    val isConnectingChatSession by chatViewModel.isConnectingSession.collectAsStateWithLifecycle()
    val chatSessionError by chatViewModel.chatSessionError.collectAsStateWithLifecycle()
    val currentPatientId by chatViewModel.currentPatientId.collectAsStateWithLifecycle()
    val isChatOnline by chatViewModel.isOnline.collectAsStateWithLifecycle()
    val chatContactOverrides by chatViewModel.chatContactOverrides.collectAsStateWithLifecycle()
    val chatAppearanceByUser by chatViewModel.chatAppearanceByUser.collectAsStateWithLifecycle()
    val activeChatThreadState by chatViewModel.activeThreadState.collectAsStateWithLifecycle()
    val isDeletingChat by chatViewModel.isDeletingConversation.collectAsStateWithLifecycle()
    val chatNoticeMessage by chatViewModel.chatNoticeMessage.collectAsStateWithLifecycle()
    val unreadPatientChatCount by chatViewModel.unreadPatientChatCount.collectAsStateWithLifecycle()
    val pharmacistConversations by chatViewModel.pharmacistConversations.collectAsStateWithLifecycle()
    val hasMorePharmacistConversations by chatViewModel.hasMorePharmacistConversations.collectAsStateWithLifecycle()
    val unreadPharmacistChatCount by chatViewModel.unreadPharmacistChatCount.collectAsStateWithLifecycle()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val strings = AppStrings.get(language)
    val snackbarHostState = remember { SnackbarHostState() }
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current

    var splashTimerDone by remember { mutableStateOf(false) }
    var isSplashExiting by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }
    var mainContentMounted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Let frame #0 draw DawakSplashOverlay immediately so SurfaceSyncGroup never times out at 1000ms
        withFrameNanos { }
        mainContentMounted = true
    }

    LaunchedEffect(Unit) {
        delay(3500L)
        splashTimerDone = true
    }

    LaunchedEffect(splashTimerDone, isStartupReady) {
        if (splashTimerDone && isStartupReady && !isSplashExiting) {
            isSplashExiting = true
            delay(if (reducedMotion) 20L else 300L)
            showSplash = false
        }
    }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var previousNonCartTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAccountScreen by remember { mutableStateOf(false) }
    var showMyBookingsScreen by remember { mutableStateOf(false) }
    var showMyMedicinesScreen by remember { mutableStateOf(false) }
    var showEmergencyScreen by remember { mutableStateOf(false) }
    var showFirstAidScreen by remember { mutableStateOf(false) }
    var hasPlayedFirstAidIntro by remember { mutableStateOf(false) }
    var showBehindDawakScreen by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showAppearanceScreen by remember { mutableStateOf(false) }
    var showVisualQualityScreen by remember { mutableStateOf(false) }
    var showBatteryOptDialog by remember { mutableStateOf(false) }
    var showPrivacyScreen by remember { mutableStateOf(false) }
    var showTermsScreen by remember { mutableStateOf(false) }
    var showUserGuideScreen by remember { mutableStateOf(false) }
    var showMyHealthScreen by remember { mutableStateOf(false) }
    var myHealthActiveSection by remember { mutableStateOf(MyHealthSectionTab.PROFILE) }
    var myHealthProfileDetailsTrigger by remember { mutableIntStateOf(0) }
    var sehhatyExpanded by remember { mutableStateOf(false) }
    var returnToMyHealthAfterLogin by remember { mutableStateOf(false) }
    var showPatientChatScreen by remember { mutableStateOf(false) }
    var returnToPatientChatAfterLogin by remember { mutableStateOf(false) }
    var returnToPrescriptionAfterLogin by remember { mutableStateOf(false) }
    var autoOpenPrescriptionSheet by remember { mutableStateOf(false) }
    var activePharmacistChat by remember { mutableStateOf<ChatConversation?>(null) }
    var showOwnerDashboard by remember { mutableStateOf(false) }
    var ownerDashboardInitialTab by remember { mutableIntStateOf(0) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var scrollToTopTrigger by remember { mutableIntStateOf(0) }
    var openOrdersSubTabTrigger by remember { mutableIntStateOf(0) }
    var targetTrackOrderId by remember { mutableStateOf<String?>(null) }
    var flyingCapsuleTrigger by remember { mutableIntStateOf(0) }

    var askedNotifPermOnce by remember { mutableStateOf(false) }
    LaunchedEffect(showSplash, wellnessNotificationSettings.dailyTipEnabled, wellnessNotificationSettings.waterReminderEnabled) {
        if (!showSplash && !askedNotifPermOnce &&
            (wellnessNotificationSettings.dailyTipEnabled || wellnessNotificationSettings.waterReminderEnabled)
        ) {
            askedNotifPermOnce = true
            ensureNotificationPermission()
        }
    }

    LaunchedEffect(initialOpenMyHealth, initialOpenRefills, initialOpenHome, initialNotifTarget) {
        if (initialOpenMyHealth) {
            showEmergencyScreen = false
            showFirstAidScreen = false
            showBehindDawakScreen = false
            showSettingsScreen = false
            showAppearanceScreen = false
            showVisualQualityScreen = false
            showMyBookingsScreen = false
            showMyMedicinesScreen = false
            showAccountScreen = false
            showOwnerDashboard = false
            showPatientChatScreen = false
            activePharmacistChat = null
            selectedProduct = null
            myHealthProfileDetailsTrigger = 0
            myHealthActiveSection = if (initialOpenRefills) {
                MyHealthSectionTab.REFILLS
            } else if (currentUser?.gender?.trim()?.equals("female", ignoreCase = true) == true) {
                MyHealthSectionTab.WOMEN_HEALTH
            } else {
                MyHealthSectionTab.PROFILE
            }
            showMyHealthScreen = true
            onDeepLinkConsumed()
        } else if (initialOpenHome) {
            showEmergencyScreen = false
            showFirstAidScreen = false
            showBehindDawakScreen = false
            showSettingsScreen = false
            showAppearanceScreen = false
            showVisualQualityScreen = false
            showMyBookingsScreen = false
            showMyMedicinesScreen = false
            showAccountScreen = false
            showMyHealthScreen = false
            showOwnerDashboard = false
            showPatientChatScreen = false
            activePharmacistChat = null
            selectedProduct = null
            activeTab = 0
            onDeepLinkConsumed()
        } else if (!initialNotifTarget.isNullOrBlank()) {
            showEmergencyScreen = false
            showFirstAidScreen = false
            showBehindDawakScreen = false
            showSettingsScreen = false
            showAppearanceScreen = false
            showVisualQualityScreen = false
            showMyBookingsScreen = false
            showMyMedicinesScreen = false
            showAccountScreen = false
            showMyHealthScreen = false
            activePharmacistChat = null
            selectedProduct = null
            when (initialNotifTarget) {
                NotificationHelper.TARGET_OWNER_ORDERS -> {
                    ownerDashboardInitialTab = com.example.ui.screens.OWNER_TAB_ORDERS
                    showPatientChatScreen = false
                    showOwnerDashboard = true
                }
                NotificationHelper.TARGET_OWNER_PRESCRIPTIONS -> {
                    ownerDashboardInitialTab = com.example.ui.screens.OWNER_TAB_PRESCRIPTIONS
                    showPatientChatScreen = false
                    showOwnerDashboard = true
                }
                NotificationHelper.TARGET_OWNER_CHATS -> {
                    ownerDashboardInitialTab = com.example.ui.screens.OWNER_TAB_CHATS
                    showPatientChatScreen = false
                    showOwnerDashboard = true
                }
                NotificationHelper.TARGET_CUSTOMER_ORDERS -> {
                    showOwnerDashboard = false
                    showPatientChatScreen = false
                    openOrdersSubTabTrigger++
                    activeTab = 3
                }
                NotificationHelper.TARGET_CUSTOMER_CHAT -> {
                    showOwnerDashboard = false
                    showPatientChatScreen = true
                }
            }
            onDeepLinkConsumed()
        }
    }

    var lastNotifiedOwnerCount by remember { mutableIntStateOf(0) }
    var lastNotifiedCustomerUnreadKey by remember { mutableStateOf("") }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val totalCartCount = cartItems.sumOf { it.quantity }
    val isOwner = currentUser?.role == "owner"
    val hasDashboardAccess = isOwner || activeStaff != null
    val canViewPharmacistChats = isOwner || (activeStaff?.perms?.chatView == true)
    val canReplyPharmacistChats = isOwner || (activeStaff?.perms?.chatReply == true)

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(chatNoticeMessage) {
        val msg = chatNoticeMessage
        if (!msg.isNullOrBlank()) {
            val displayMsg = when {
                msg.startsWith(com.example.ui.chat.CHAT_ERR_VOICE_PREFIX) -> {
                    val code = msg.removePrefix(com.example.ui.chat.CHAT_ERR_VOICE_PREFIX).ifBlank { "unknown" }
                    String.format(java.util.Locale.US, strings.chatVoiceSendFailedWithCode, code)
                }
                msg == com.example.ui.chat.CHAT_ERR_STORAGE_NOT_ENABLED -> strings.chatStorageNotEnabledError
                msg == com.example.ui.chat.CHAT_ERR_STORAGE_PERMISSION -> strings.chatStoragePermissionError
                msg == com.example.ui.chat.CHAT_ERR_FILE_TOO_LARGE -> strings.chatFileTooLargeError
                msg == com.example.ui.chat.CHAT_ERR_STORAGE_REJECTED -> strings.chatStorageRejectedError
                msg == com.example.ui.chat.CHAT_ERR_NETWORK_TEMPORARY -> strings.chatStorageNetworkError
                else -> msg
            }
            viewModel.showToast(displayMsg)
            chatViewModel.clearNotice()
        }
    }

    val activeChatContactOverride = currentUser?.let { chatContactOverrides[it.id.toString()] }
    val activeChatAppearanceKey = currentUser?.id?.toString()
        ?: currentPatientId?.takeIf { it.isNotBlank() }
        ?: "default"
    val activeChatAppearance = chatAppearanceByUser[activeChatAppearanceKey]
        ?: com.example.data.preferences.ChatAppearancePref()

    LaunchedEffect(currentUser, activeChatContactOverride, activeStaff) {
        if (activeStaff != null) {
            chatViewModel.bindStaffChatSession(activeStaff)
        } else {
            chatViewModel.bindStaffChatSession(null)
            chatViewModel.ensureChatSession(
                currentUser = currentUser,
                nameOverride = activeChatContactOverride?.name,
                phoneOverride = activeChatContactOverride?.phone
            )
        }
    }

    // Realtime staff kick-out handler (suspended, password reset / replaced, deleted, or outside shift)
    LaunchedEffect(staffSessionState.kickoutCode) {
        val code = staffSessionState.kickoutCode ?: return@LaunchedEffect
        com.example.notifications.PharmacistOrderForegroundService.stop(context)
        chatViewModel.closeConversation()
        chatViewModel.bindStaffChatSession(null)
        activePharmacistChat = null
        showOwnerDashboard = false
        viewModel.showToast(staffErrorLocalizedMessage(code, language == AppLanguage.AR))
        staffSessionViewModel.consumeKickout()
    }

    // Keep Auto visual quality monitor paused during loading or screen transitions
    LaunchedEffect(isProductsLoading, showSplash) {
        com.example.ui.perf.DawakPerformanceManager.setLoadingActive(isProductsLoading || showSplash)
    }
    LaunchedEffect(
        activeTab,
        selectedProduct?.id,
        showOwnerDashboard,
        showSettingsScreen,
        showAppearanceScreen,
        showVisualQualityScreen,
        showAccountScreen,
        showMyHealthScreen,
        showPatientChatScreen,
        activePharmacistChat?.id
    ) {
        com.example.ui.perf.DawakPerformanceManager.notifyScreenTransition()
    }

    // Request POST_NOTIFICATIONS (Android 13+) after login and start/stop Pharmacist Foreground Service strictly for pharmacist/team accounts
    LaunchedEffect(showSplash, hasDashboardAccess, currentUser?.id, activeStaff?.uid, language) {
        if (showSplash) return@LaunchedEffect
        if (currentUser != null || activeStaff != null) {
            ensureNotificationPermission()
        }
        if (hasDashboardAccess) {
            val watchOrders = isOwner || (activeStaff?.perms?.orders == true)
            val watchRx = isOwner || (activeStaff?.perms?.prescriptions == true)
            val watchChats = isOwner || (activeStaff?.perms?.chatView == true)
            com.example.notifications.PharmacistOrderForegroundService.start(
                context = context,
                language = language,
                watchOrders = watchOrders,
                watchPrescriptions = watchRx,
                watchChats = watchChats
            )
        } else {
            com.example.notifications.PharmacistOrderForegroundService.stop(context)
        }
    }

    // Ask once on login to disable battery optimization for reliable background notifications
    LaunchedEffect(showSplash, currentUser?.id, activeStaff?.uid, batteryOptPromptShown) {
        if (showSplash) return@LaunchedEffect
        val isSignedIn = currentUser != null || activeStaff != null
        if (isSignedIn && !batteryOptPromptShown) {
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            val alreadyIgnoring = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pm?.isIgnoringBatteryOptimizations(context.packageName) == true
            } else {
                true
            }
            if (alreadyIgnoring) {
                viewModel.markBatteryOptPromptShown()
            } else {
                showBatteryOptDialog = true
            }
        }
    }

    val isAppForeground = com.example.ui.perf.DawakPerformanceManager.isAppInForeground
    LaunchedEffect(
        isAppForeground,
        isOwner,
        activeStaff,
        chatSessionReady,
        currentUser?.identifier,
        currentPatientId,
        favoritesFirebaseUid
    ) {
        if (!isAppForeground) {
            viewModel.pauseFirestoreListenersForBackground(isPharmacistOrStaff = isOwner || activeStaff != null)
            return@LaunchedEffect
        }
        viewModel.resumePromotionsListenerForForeground()

        val hasChatInbox = isOwner || (activeStaff?.perms?.chatView == true)
        val hasRxAccess = isOwner || (activeStaff?.perms?.prescriptions == true)
        val hasOrdersOrReports = isOwner || (activeStaff?.perms?.orders == true) || (activeStaff?.perms?.reports == true)
        val hasOffersAccess = isOwner || (activeStaff?.perms?.offers == true)

        chatViewModel.setPharmacistSession(hasChatInbox)
        val effectiveUserPhone = currentUser?.identifier?.ifBlank { currentPatientId } ?: currentPatientId
        viewModel.syncPrescriptionsListener(
            isOwner = hasRxAccess,
            chatSessionReady = chatSessionReady || activeStaff != null,
            userPhone = effectiveUserPhone
        )
        viewModel.syncOrdersListener(
            isOwner = hasOrdersOrReports,
            chatSessionReady = chatSessionReady || activeStaff != null,
            userPhone = effectiveUserPhone
        )
        viewModel.syncFavoritesListener(
            user = currentUser,
            chatSessionReady = chatSessionReady
        )
        if (!hasChatInbox) {
            activePharmacistChat = null
        }
        if (hasOffersAccess && (chatSessionReady || activeStaff != null)) {
            viewModel.syncPromotionsIfPharmacist()
        }
    }

    // Strict RBAC guard + mandatory first-login password change gate + auto-return to Prescription / My Health / Patient Chat
    LaunchedEffect(currentUser?.id, currentUser?.role, currentUser?.password, activeStaff?.uid) {
        if (currentUser?.role == "owner") {
            showMyBookingsScreen = false
            showPatientChatScreen = false
            if (showAccountScreen) {
                showAccountScreen = false
                if (returnToPrescriptionAfterLogin) {
                    returnToPrescriptionAfterLogin = false
                    activeTab = 0
                    autoOpenPrescriptionSheet = true
                } else if (returnToMyHealthAfterLogin) {
                    returnToMyHealthAfterLogin = false
                    myHealthProfileDetailsTrigger = 0
                    myHealthActiveSection = if (currentUser?.gender?.trim()?.equals("female", ignoreCase = true) == true) {
                        MyHealthSectionTab.WOMEN_HEALTH
                    } else {
                        MyHealthSectionTab.PROFILE
                    }
                    showMyHealthScreen = true
                } else {
                    ownerDashboardInitialTab = 0
                    showOwnerDashboard = true
                }
            }
        } else if (activeStaff != null) {
            showMyBookingsScreen = false
            showPatientChatScreen = false
        } else {
            showOwnerDashboard = false
            if (com.example.data.requiresFirstLoginPasswordChange(currentUser)) {
                showAccountScreen = true
            } else if (currentUser != null && showAccountScreen) {
                if (returnToPrescriptionAfterLogin) {
                    returnToPrescriptionAfterLogin = false
                    showAccountScreen = false
                    activeTab = 0
                    autoOpenPrescriptionSheet = true
                } else if (returnToPatientChatAfterLogin) {
                    returnToPatientChatAfterLogin = false
                    showAccountScreen = false
                    showPatientChatScreen = true
                } else if (returnToMyHealthAfterLogin) {
                    returnToMyHealthAfterLogin = false
                    showAccountScreen = false
                    myHealthProfileDetailsTrigger = 0
                    myHealthActiveSection = if (currentUser?.gender?.trim()?.equals("female", ignoreCase = true) == true) {
                        MyHealthSectionTab.WOMEN_HEALTH
                    } else {
                        MyHealthSectionTab.PROFILE
                    }
                    showMyHealthScreen = true
                }
            }
        }
    }

    // Notify pharmacist when unread/pending booking requests arrive
    LaunchedEffect(isOwner, pendingOwnerBookingCount) {
        if (isOwner && pendingOwnerBookingCount > lastNotifiedOwnerCount) {
            NotificationHelper.showPharmacyNotification(
                context = context,
                notificationId = 1004,
                title = strings.bookingRequestsTab,
                body = "$pendingOwnerBookingCount • ${strings.newBookingRequestsBanner}"
            )
        }
        lastNotifiedOwnerCount = if (isOwner) pendingOwnerBookingCount else 0
    }

    // Notify customer when pharmacist accepts, suggests another time, or updates booking
    LaunchedEffect(currentUser, customerBookings) {
        if (!isOwner && currentUser != null) {
            val latestUnread = customerBookings.firstOrNull { it.customerUnread }
            val key = latestUnread?.let { "${it.id}_${it.updatedAt}_${it.status}" }.orEmpty()
            if (latestUnread != null && key != lastNotifiedCustomerUnreadKey) {
                lastNotifiedCustomerUnreadKey = key
                val body = when (BookingStatus.normalize(latestUnread.status)) {
                    BookingStatus.PROPOSED -> strings.pharmacistProposedNotif
                    BookingStatus.ACCEPTED -> strings.pharmacistAcceptedNotif
                    BookingStatus.DECLINED -> strings.pharmacistDeclinedNotif
                    else -> strings.myBookings
                }
                NotificationHelper.showPharmacyNotification(
                    context = context,
                    notificationId = 1005,
                    title = strings.myBookings,
                    body = body
                )
            }
        } else {
            lastNotifiedCustomerUnreadKey = ""
        }
    }

    // Note: Customer order-status notifications & pharmacist reply notifications are emitted from
    // PharmacyViewModel & ChatViewModel (active in background), while pharmacist orders,
    // prescriptions, and patient chat notifications are emitted from PharmacistOrderForegroundService.

    PharmacyTheme(
        themeMode = themeMode,
        language = language,
        seniorMode = seniorModeEnabled
    ) {
        val isDark = LocalIsDarkTheme.current
        val effectiveReducedMotion = rememberPrefersReducedMotion()
        val view = LocalView.current
        if (!view.isInEditMode) {
            LaunchedEffect(view, isDark) {
                val window = (view.context as? android.app.Activity)?.window
                if (window != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isStatusBarContrastEnforced = false
                        window.isNavigationBarContrastEnforced = false
                    }
                    @Suppress("DEPRECATION")
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            val user = currentUser
            if (user != null && user.gender.isBlank()) {
                MissingGenderDialog(
                    strings = strings,
                    isDark = isDark,
                    onGenderSelected = { gender: String -> viewModel.updateUserGender(gender) }
                )
            }

            // Wire lifecycle, Battery Saver, Choreographer jank monitor, and IME pause once at root
            com.example.ui.perf.ObserveAppPerformanceSignals()

            val bgInteractionState = rememberBackgroundInteractionState()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .passiveBackgroundTouchTracker(bgInteractionState)
            ) {
                val isOverlayOpen = drawerState.targetValue == DrawerValue.Open ||
                    drawerState.currentValue == DrawerValue.Open ||
                    showAboutDialog ||
                    showPatientChatScreen ||
                    activePharmacistChat != null
                val isOnMainTabRoot = !showAccountScreen &&
                    !showMyBookingsScreen &&
                    !showMyMedicinesScreen &&
                    !showEmergencyScreen &&
                    !showFirstAidScreen &&
                    !showBehindDawakScreen &&
                    !showSettingsScreen &&
                    !showAppearanceScreen &&
                    !showVisualQualityScreen &&
                    !showPrivacyScreen &&
                    !showTermsScreen &&
                    !showUserGuideScreen &&
                    !showMyHealthScreen &&
                    !showPatientChatScreen &&
                    activePharmacistChat == null &&
                    !showOwnerDashboard &&
                    selectedProduct == null
                // Screens with their own dedicated animated background canvas (Home orbit, Medicines/Care/Orders pattern, Services vanishing pills, ProductDetail live canvas)
                val hasDedicatedScreenCanvas = selectedProduct != null || isOnMainTabRoot
                if (mainContentMounted) {
                // Shared interactive 3D/4D animated background mounted ONCE at root (paused calmly in Senior Mode or when a dedicated screen canvas is active)
                DawakInteractiveBackground(
                    enabled = backgroundEffectsEnabled && !seniorModeEnabled && (!showSplash || isSplashExiting),
                    preset = when {
                        showEmergencyScreen -> BackgroundPreset.EMERGENCY
                        showMyHealthScreen -> BackgroundPreset.MY_HEALTH
                        else -> BackgroundPreset.APP
                    },
                    isOverlayOpen = isOverlayOpen,
                    animateObjects = !hasDedicatedScreenCanvas,
                    interactionState = bgInteractionState
                )

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                        // Android Back closes the side menu when open (and no sub-screen is active)
                        val isDrawerOpen = drawerState.currentValue == DrawerValue.Open || drawerState.targetValue == DrawerValue.Open
                        BackHandler(enabled = isDrawerOpen && !showSettingsScreen && !showAppearanceScreen && !showVisualQualityScreen && !showBehindDawakScreen && !showEmergencyScreen && !showFirstAidScreen && !showPrivacyScreen && !showTermsScreen && !showUserGuideScreen && !showMyMedicinesScreen) {
                            coroutineScope.launch { drawerState.close() }
                        }

                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            scrimColor = Color.Black.copy(
                                alpha = if (LocalIsDarkTheme.current) 0.56f else 0.40f
                            ),
                            gesturesEnabled = !showAccountScreen && !showMyBookingsScreen && !showMyMedicinesScreen && !showEmergencyScreen && !showFirstAidScreen && !showBehindDawakScreen && !showSettingsScreen && !showAppearanceScreen && !showVisualQualityScreen && !showPrivacyScreen && !showTermsScreen && !showUserGuideScreen && !showMyHealthScreen && !showPatientChatScreen && activePharmacistChat == null && !showOwnerDashboard && selectedProduct == null,
                            drawerContent = {
                                DawakDrawerSheetContent(
                                    drawerState = drawerState,
                                    currentUser = currentUser,
                                    ownerUser = ownerUser,
                                    isOwnerDashboardActive = showOwnerDashboard,
                                    pendingOwnerBookingCount = pendingOwnerBookingCount,
                                    unreadCustomerBookingCount = unreadCustomerBookingCount,
                                    unreadPharmacistChatCount = unreadPharmacistChatCount,
                                    myHealthDueCount = myHealthUiState.dueOrOverdueCount,
                                    myHealthRefillCount = myHealthUiState.lowStockCount,
                                    favoriteMedicinesCount = favoriteMedicines.size,
                                    themeMode = themeMode,
                                    language = language,
                                    seniorModeEnabled = seniorModeEnabled,
                                    medicationRemindersEnabled = myHealthUiState.healthSettings?.remindersEnabled ?: true,
                                    wellnessNotificationSettings = wellnessNotificationSettings,
                                    strings = strings,
                                    onOpenAccount = {
                                        showOwnerDashboard = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        returnToMyHealthAfterLogin = false
                                        selectedProduct = null
                                        showAccountScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenMyBookings = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        selectedProduct = null
                                        showMyBookingsScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenMyMedicines = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showPrivacyScreen = false
                                        showTermsScreen = false
                                        showUserGuideScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showMyMedicinesScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenEmergency = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        selectedProduct = null
                                        showEmergencyScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                     sehhatyExpanded = sehhatyExpanded,
                                     onToggleSehhatyExpanded = { sehhatyExpanded = !sehhatyExpanded },
                                     onOpenMyHealthSection = { targetSection ->
                                         showOwnerDashboard = false
                                         showAccountScreen = false
                                         showMyBookingsScreen = false
                                         showMyMedicinesScreen = false
                                         showEmergencyScreen = false
                                         showFirstAidScreen = false
                                         showBehindDawakScreen = false
                                         showSettingsScreen = false
                                         showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                         showTermsScreen = false
                                         showPrivacyScreen = false
                                         showUserGuideScreen = false
                                         showPatientChatScreen = false
                                         activePharmacistChat = null
                                         selectedProduct = null
                                         if (targetSection == MyHealthSectionTab.PROFILE) {
                                             myHealthProfileDetailsTrigger++
                                         } else {
                                             myHealthProfileDetailsTrigger = 0
                                         }
                                         myHealthActiveSection = targetSection
                                         showMyHealthScreen = true
                                         coroutineScope.launch { drawerState.close() }
                                     },
                                    onOpenFirstAid = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showPrivacyScreen = false
                                        showTermsScreen = false
                                        showUserGuideScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showFirstAidScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenOwnerDashboard = { targetTab ->
                                        ownerDashboardInitialTab = targetTab
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        selectedProduct = null
                                        showOwnerDashboard = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenAbout = {
                                        coroutineScope.launch { drawerState.close() }
                                        showAboutDialog = true
                                    },
                                    onOpenPrivacy = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showTermsScreen = false
                                        showUserGuideScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showPrivacyScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenTerms = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showPrivacyScreen = false
                                        showUserGuideScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showTermsScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenUserGuide = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showPrivacyScreen = false
                                        showTermsScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showUserGuideScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenBehindDawak = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showSettingsScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showBehindDawakScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenSettings = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showAppearanceScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showSettingsScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onOpenAppearance = {
                                        showOwnerDashboard = false
                                        showAccountScreen = false
                                        showMyBookingsScreen = false
                                        showMyMedicinesScreen = false
                                        showEmergencyScreen = false
                                        showFirstAidScreen = false
                                        showBehindDawakScreen = false
                                        showSettingsScreen = false
                                        showVisualQualityScreen = false
                                        showMyHealthScreen = false
                                        showPatientChatScreen = false
                                        activePharmacistChat = null
                                        selectedProduct = null
                                        showAppearanceScreen = true
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onToggleTheme = { isDark ->
                                        viewModel.toggleTheme(isDark)
                                    },
                                    onToggleLanguage = {
                                        viewModel.toggleLanguage()
                                    },
                                    onToggleSeniorMode = { enabled ->
                                        viewModel.setSeniorModeEnabled(enabled)
                                    },
                                    onToggleMedicationReminders = { enabled ->
                                        if (enabled) ensureNotificationPermission()
                                        viewModel.setMedicationRemindersFromDrawer(enabled)
                                    },
                                    onToggleDailyTip = { enabled ->
                                        if (enabled) ensureNotificationPermission()
                                        viewModel.setDailyTipEnabled(enabled)
                                    },
                                    onUpdateDailyTipTime = { hour, minute ->
                                        ensureNotificationPermission()
                                        viewModel.setDailyTipTime(hour, minute)
                                    },
                                    onToggleWaterReminder = { enabled ->
                                        if (enabled) ensureNotificationPermission()
                                        viewModel.setWaterReminderEnabled(enabled)
                                    },
                                    onUpdateWaterWindow = { startHour, endHour ->
                                        ensureNotificationPermission()
                                        viewModel.setWaterWindowHours(startHour, endHour)
                                    },
                                    onLogout = {
                                        com.example.notifications.PharmacistOrderForegroundService.stop(context)
                                        chatViewModel.closeConversation()
                                        if (activeStaff != null) {
                                            staffSessionViewModel.logoutStaff()
                                            showOwnerDashboard = false
                                            activePharmacistChat = null
                                        } else {
                                            signOutFirebaseSession(credentialManager, coroutineScope)
                                            viewModel.logout()
                                        }
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    activeStaff = activeStaff
                                )
                            }
                        ) {
                            when {
                                showPrivacyScreen -> {
                                    PrivacyVaultScreen(
                                        language = language,
                                        strings = strings,
                                        isFemaleAccount = currentUser?.gender?.trim()?.lowercase() == "female",
                                        onBack = {
                                            showPrivacyScreen = false
                                            coroutineScope.launch { drawerState.open() }
                                        }
                                    )
                                }

                                showTermsScreen -> {
                                    TermsPrescriptionScreen(
                                        language = language,
                                        strings = strings,
                                        onBack = {
                                            showTermsScreen = false
                                            coroutineScope.launch { drawerState.open() }
                                        }
                                    )
                                }

                                showUserGuideScreen -> {
                                     UserGuideJourneyScreen(
                                         language = language,
                                         strings = strings,
                                         onBack = {
                                             showUserGuideScreen = false
                                             coroutineScope.launch { drawerState.open() }
                                         }
                                     )
                                 }

                                showEmergencyScreen -> {
                                    EmergencyScreen(
                                        language = language,
                                        strings = strings,
                                        onBack = { showEmergencyScreen = false },
                                        onShowMessage = viewModel::showToast
                                    )
                                }

                                showFirstAidScreen -> {
                                    FirstAidScreen(
                                        language = language,
                                        strings = strings,
                                        playIntroOnOpen = !hasPlayedFirstAidIntro,
                                        onIntroFinished = { hasPlayedFirstAidIntro = true },
                                        onBack = { showFirstAidScreen = false },
                                        onOpenEmergency = { showEmergencyScreen = true }
                                    )
                                }

                                showBehindDawakScreen -> {
                                    BehindDawakScreen(
                                        language = language,
                                        strings = strings,
                                        onBack = { showBehindDawakScreen = false },
                                        onShowMessage = viewModel::showToast
                                    )
                                }

                                showVisualQualityScreen -> {
                                    com.example.ui.screens.VisualQualityScreen(
                                        selectedMode = visualQualityMode,
                                        strings = strings,
                                        onSelectMode = { mode ->
                                            viewModel.setVisualQualityMode(mode)
                                        },
                                        onBack = {
                                            showVisualQualityScreen = false
                                        }
                                    )
                                }

                                showSettingsScreen -> {
                                    SettingsScreen(
                                        language = language,
                                        medicationRemindersEnabled = myHealthUiState.healthSettings?.remindersEnabled ?: true,
                                        wellnessSettings = wellnessNotificationSettings,
                                        strings = strings,
                                        onSelectLanguage = { selectedLang ->
                                            viewModel.setLanguage(selectedLang)
                                        },
                                        onToggleMedicationReminders = { enabled ->
                                            if (enabled) ensureNotificationPermission()
                                            viewModel.setMedicationRemindersFromDrawer(enabled)
                                        },
                                        onToggleDailyTip = { enabled ->
                                            if (enabled) ensureNotificationPermission()
                                            viewModel.setDailyTipEnabled(enabled)
                                        },
                                        onUpdateDailyTipTime = { hour, minute ->
                                            ensureNotificationPermission()
                                            viewModel.setDailyTipTime(hour, minute)
                                        },
                                        onToggleWaterReminder = { enabled ->
                                            if (enabled) ensureNotificationPermission()
                                            viewModel.setWaterReminderEnabled(enabled)
                                        },
                                        onUpdateWaterWindow = { startHour, endHour ->
                                            ensureNotificationPermission()
                                            viewModel.setWaterWindowHours(startHour, endHour)
                                        },
                                        onBack = {
                                            showSettingsScreen = false
                                            coroutineScope.launch { drawerState.open() }
                                        },
                                        visualQualityMode = visualQualityMode,
                                        onOpenVisualQuality = {
                                            showVisualQualityScreen = true
                                        },
                                        activeStaff = activeStaff,
                                        isChangingStaffPassword = staffSessionState.isChangingPassword,
                                        changeStaffPasswordError = staffSessionState.changePasswordErrorCode?.let {
                                            staffErrorLocalizedMessage(it, language == AppLanguage.AR)
                                        },
                                        changeStaffPasswordSuccess = staffSessionState.changePasswordSuccess,
                                        onChangeStaffPassword = staffSessionViewModel::changeOwnPassword,
                                        onClearChangePasswordState = staffSessionViewModel::clearChangePasswordState
                                    )
                                }

                                showAppearanceScreen -> {
                                    AppearanceScreen(
                                        isDark = LocalIsDarkTheme.current,
                                        seniorModeEnabled = seniorModeEnabled,
                                        strings = strings,
                                        onSelectThemeMode = { mode ->
                                            viewModel.setThemeMode(mode)
                                        },
                                        onToggleSeniorMode = { enabled ->
                                            viewModel.setSeniorModeEnabled(enabled)
                                        },
                                        onBack = {
                                            showAppearanceScreen = false
                                            coroutineScope.launch { drawerState.open() }
                                        },
                                        themeMode = themeMode
                                    )
                                }

                                showPatientChatScreen -> {
                                    val pidKey = currentPatientId
                                    PatientChatScreen(
                                        currentUser = currentUser,
                                        patientId = pidKey,
                                        contactNameOverride = activeChatContactOverride?.name.orEmpty(),
                                        contactPhoneOverride = activeChatContactOverride?.phone.orEmpty(),
                                        isSessionReady = chatSessionReady,
                                        isConnectingSession = isConnectingChatSession,
                                        sessionError = chatSessionError,
                                        threadState = activeChatThreadState,
                                        isOnline = isChatOnline,
                                        isDeleting = isDeletingChat,
                                        strings = strings,
                                        onBack = { showPatientChatScreen = false },
                                        onOpenLogin = {
                                            returnToPatientChatAfterLogin = true
                                            showPatientChatScreen = false
                                            showAccountScreen = true
                                        },
                                        onOpenEmergency = {
                                            showPatientChatScreen = false
                                            showEmergencyScreen = true
                                        },
                                        onRetrySession = {
                                            chatViewModel.ensureChatSession(
                                                currentUser = currentUser,
                                                nameOverride = activeChatContactOverride?.name,
                                                phoneOverride = activeChatContactOverride?.phone,
                                                forceRetry = true
                                            )
                                        },
                                        onSaveInlineContactInfo = { name, phone ->
                                            val user = currentUser
                                            if (user != null) {
                                                viewModel.updateCurrentUserNameIfMissing(name)
                                                chatViewModel.saveInlineContactInfo(
                                                    accountKey = user.id.toString(),
                                                    currentPatientId = pidKey,
                                                    name = name,
                                                    phone = phone
                                                )
                                                viewModel.showToast(strings.chatMissingInfoSavedToast)
                                            }
                                        },
                                        onOpenThread = { pid -> chatViewModel.openConversation(pid) },
                                        onCloseThread = chatViewModel::closeConversation,
                                        onMarkRead = { pid ->
                                            chatViewModel.markConversationRead(pid, ChatSenderRole.PATIENT)
                                        },
                                        onLoadOlder = chatViewModel::loadOlderMessages,
                                        onSendText = { pid, pName, pPhone, text, replyTo ->
                                            chatViewModel.sendTextMessage(
                                                patientId = pid,
                                                patientName = pName,
                                                patientPhone = pPhone,
                                                senderRole = ChatSenderRole.PATIENT,
                                                rawText = text,
                                                rateLimitErrorMessage = strings.chatRateLimitError,
                                                replyTo = replyTo
                                            )
                                        },
                                        onSendMedia = { pid, pName, pPhone, type, filePath, mime, caption, durSec, mediaName, mediaSize, waveform, label, replyTo, thumbB64 ->
                                            chatViewModel.sendMediaMessage(
                                                patientId = pid,
                                                patientName = pName,
                                                patientPhone = pPhone,
                                                senderRole = ChatSenderRole.PATIENT,
                                                type = type,
                                                localFilePath = filePath,
                                                mimeType = mime,
                                                caption = caption,
                                                mediaDurationSec = durSec,
                                                mediaName = mediaName,
                                                mediaSize = mediaSize,
                                                waveform = waveform,
                                                previewLabel = label,
                                                rateLimitErrorMessage = strings.chatRateLimitError,
                                                replyTo = replyTo,
                                                thumbnailBase64 = thumbB64
                                            )
                                        },
                                        onRetryMessage = { msgId ->
                                            chatViewModel.retryMessage(msgId)
                                        },
                                        onDeleteMessage = { pid, msgId, deletedLabel, onResult ->
                                            chatViewModel.deleteMessageForEveryone(
                                                patientId = pid,
                                                messageId = msgId,
                                                deletedPreviewLabel = deletedLabel,
                                                onResult = onResult
                                            )
                                        },
                                        onDeleteConversation = { pid ->
                                            chatViewModel.deletePatientConversation(pid) { deleted ->
                                                if (deleted) {
                                                    viewModel.showToast(strings.chatDeletedToast)
                                                }
                                            }
                                        },
                                        onResolveVoiceSource = { pid, item ->
                                            chatViewModel.resolveVoicePlaybackSource(context, pid, item)
                                        },
                                        chatAppearance = activeChatAppearance,
                                        appearanceAccountKey = activeChatAppearanceKey,
                                        onSelectWallpaperPreset = { presetId ->
                                            chatViewModel.updateChatWallpaperPreset(activeChatAppearanceKey, presetId)
                                        },
                                        onSelectCustomWallpaper = { filePath ->
                                            chatViewModel.updateChatCustomWallpaper(activeChatAppearanceKey, filePath)
                                        },
                                        onSelectBubbleTheme = { themeId ->
                                            chatViewModel.updateChatBubbleTheme(activeChatAppearanceKey, themeId)
                                        },
                                        onShowMessage = viewModel::showToast
                                    )
                                }

                                showMyHealthScreen -> {
                                    MyHealthContainerScreen(
                                        activeSection = myHealthActiveSection,
                                        onSelectSection = { myHealthActiveSection = it },
                                        openProfileDetailsTrigger = myHealthProfileDetailsTrigger,
                                        currentUser = currentUser,
                                        healthState = myHealthUiState,
                                        dailyTrackingState = dailyTrackingUiState,
                                        dailyTrackingActions = DailyTrackingActions(
                                            onInsertBloodSugar = viewModel::insertBloodSugar,
                                            onUpdateBloodSugar = viewModel::updateBloodSugar,
                                            onDeleteBloodSugar = viewModel::deleteBloodSugar,
                                            onInsertBloodPressure = viewModel::insertBloodPressure,
                                            onUpdateBloodPressure = viewModel::updateBloodPressure,
                                            onDeleteBloodPressure = viewModel::deleteBloodPressure,
                                            onInsertWeight = viewModel::insertWeightEntry,
                                            onUpdateWeight = viewModel::updateWeightEntry,
                                            onDeleteWeight = viewModel::deleteWeightEntry,
                                            onSaveHeightCm = viewModel::saveUserHeightCm,
                                            onSaveGoalWeightKg = viewModel::saveUserGoalWeightKg,
                                            onSaveDailyCalorieGoal = viewModel::saveUserDailyCalorieGoal,
                                            onInsertCalorie = viewModel::insertCalorieEntry,
                                            onUpdateCalorie = viewModel::updateCalorieEntry,
                                            onDeleteCalorie = viewModel::deleteCalorieEntry
                                        ),
                                        catalogProducts = products,
                                        language = language,
                                        strings = strings,
                                        onBack = {
                                            myHealthProfileDetailsTrigger = 0
                                            showMyHealthScreen = false
                                        },
                                        onRequireLogin = {
                                            returnToMyHealthAfterLogin = true
                                            showMyHealthScreen = false
                                            showAccountScreen = true
                                        },
                                        onRetrySync = viewModel::retryMyHealthSync,
                                        onAcceptConsent = viewModel::acceptMyHealthConsent,
                                        onMarkDoseTaken = viewModel::markDoseTaken,
                                        onLogAsNeededTaken = viewModel::logAsNeededDoseTaken,
                                        onSkipDose = viewModel::skipDose,
                                        onSnoozeDose = viewModel::snoozeDose,
                                        onSaveMedication = viewModel::saveMedication,
                                        onToggleMedicationPaused = viewModel::toggleMedicationPaused,
                                        onDeleteMedication = viewModel::deleteMedication,
                                        onMarkRefillReceived = viewModel::markRefillReceived,
                                        onReorderMedicationToCart = { med ->
                                            viewModel.reorderMedicationToCart(med) {
                                                myHealthProfileDetailsTrigger = 0
                                                showMyHealthScreen = false
                                                activeTab = 3
                                            }
                                        },
                                        onSaveHealthProfile = viewModel::saveHealthProfile,
                                        onUpdateHealthSettings = viewModel::updateHealthSettings,
                                        onDeleteAllHealthData = { onResult ->
                                            viewModel.deleteAllMyHealthData(onResult)
                                        },
                                        onShowMessage = viewModel::showToast
                                    )
                                }

                                isOwner && activePharmacistChat != null -> {
                                    val selectedConv = activePharmacistChat!!
                                    val targetPatientId = selectedConv.patientId.ifBlank { selectedConv.id }
                                    val mergedIds = selectedConv.mergedPatientIds.ifEmpty { listOf(targetPatientId) }
                                    val normalizedPhone = com.example.data.chat.ChatPolicyUtils.normalizePhoneKey(
                                        selectedConv.patientPhone.ifBlank { targetPatientId }
                                    )
                                    val matchedPatientUser = remember(usersById, normalizedPhone) {
                                        usersById.values.firstOrNull { user ->
                                            com.example.data.chat.ChatPolicyUtils.normalizePhoneKey(user.identifier) == normalizedPhone
                                        }
                                    }
                                    PharmacistChatScreen(
                                        patientId = targetPatientId,
                                        mergedPatientIds = mergedIds,
                                        initialConversation = selectedConv,
                                        patientUser = matchedPatientUser,
                                        threadState = activeChatThreadState,
                                        isOnline = isChatOnline,
                                        strings = strings,
                                        onBack = { activePharmacistChat = null },
                                        onOpenThread = { pid, ids ->
                                            chatViewModel.openConversation(pid, ids)
                                        },
                                        onCloseThread = chatViewModel::closeConversation,
                                        onMarkRead = { pid, ids, phone ->
                                            if (canReplyPharmacistChats) {
                                                chatViewModel.markConversationRead(pid, ChatSenderRole.PHARMACIST, ids, phone)
                                            }
                                        },
                                        onMarkUnread = { pid, phone ->
                                            if (canReplyPharmacistChats) {
                                                chatViewModel.markConversationUnreadForPharmacist(pid, phone)
                                            }
                                        },
                                        onLoadOlder = chatViewModel::loadOlderMessages,
                                        onToggleResolved = { pid, targetStatus, ids ->
                                            if (canReplyPharmacistChats) {
                                                chatViewModel.setConversationStatus(pid, targetStatus, ids)
                                            }
                                        },
                                        onSendText = { pid, pName, pPhone, text, replyTo ->
                                            chatViewModel.sendTextMessage(
                                                patientId = pid,
                                                patientName = pName,
                                                patientPhone = pPhone,
                                                senderRole = ChatSenderRole.PHARMACIST,
                                                rawText = text,
                                                rateLimitErrorMessage = strings.chatRateLimitError,
                                                replyTo = replyTo
                                            )
                                        },
                                        onSendMedia = { pid, pName, pPhone, type, filePath, mime, caption, durSec, mediaName, mediaSize, waveform, label, replyTo, thumbB64 ->
                                            chatViewModel.sendMediaMessage(
                                                patientId = pid,
                                                patientName = pName,
                                                patientPhone = pPhone,
                                                senderRole = ChatSenderRole.PHARMACIST,
                                                type = type,
                                                localFilePath = filePath,
                                                mimeType = mime,
                                                caption = caption,
                                                mediaDurationSec = durSec,
                                                mediaName = mediaName,
                                                mediaSize = mediaSize,
                                                waveform = waveform,
                                                previewLabel = label,
                                                rateLimitErrorMessage = strings.chatRateLimitError,
                                                replyTo = replyTo,
                                                thumbnailBase64 = thumbB64
                                            )
                                        },
                                        onRetryMessage = { msgId ->
                                            chatViewModel.retryMessage(msgId)
                                        },
                                        onDeleteMessage = { pid, msgId, deletedLabel, onResult ->
                                            chatViewModel.deleteMessageForEveryone(
                                                patientId = pid,
                                                messageId = msgId,
                                                deletedPreviewLabel = deletedLabel,
                                                onResult = onResult
                                            )
                                        },
                                        onResolveVoiceSource = { pid, item ->
                                            chatViewModel.resolveVoicePlaybackSource(context, pid, item)
                                        },
                                        chatAppearance = activeChatAppearance,
                                        appearanceAccountKey = activeChatAppearanceKey,
                                        onSelectWallpaperPreset = { presetId ->
                                            chatViewModel.updateChatWallpaperPreset(activeChatAppearanceKey, presetId)
                                        },
                                        onSelectCustomWallpaper = { filePath ->
                                            chatViewModel.updateChatCustomWallpaper(activeChatAppearanceKey, filePath)
                                        },
                                        onSelectBubbleTheme = { themeId ->
                                            chatViewModel.updateChatBubbleTheme(activeChatAppearanceKey, themeId)
                                        },
                                        onShowMessage = viewModel::showToast,
                                        canReply = canReplyPharmacistChats
                                    )
                                }

                                showOwnerDashboard && hasDashboardAccess -> {
                                    val catalogManagementViewModel: CatalogManagementViewModel = viewModel(
                                        factory = remember(context, viewModel) {
                                            CatalogManagementViewModel.factory(
                                                application = context.applicationContext as android.app.Application,
                                                catalogRepo = viewModel.supabaseCatalogRepository,
                                                onCatalogMutated = { viewModel.onCatalogMutated() }
                                            )
                                        }
                                    )
                                    val catalogManagementUiState by catalogManagementViewModel.uiState.collectAsStateWithLifecycle()
                                    val staffManagementViewModel: StaffManagementViewModel? = if (isOwner && activeStaff == null) {
                                        viewModel(
                                            factory = remember(context) {
                                                StaffManagementViewModel.factory(
                                                    application = context.applicationContext as android.app.Application
                                                )
                                            }
                                        )
                                    } else null
                                    val staffManagementUiState = staffManagementViewModel?.uiState?.collectAsStateWithLifecycle()?.value
                                    OwnerDashboardScreen(
                                        initialTab = ownerDashboardInitialTab,
                                        products = products,
                                        lowStockProducts = lowStockProducts,
                                        orders = allOrders,
                                        bookings = allBookings,
                                        pendingBookingCount = pendingOwnerBookingCount,
                                        ownerUser = ownerUser,
                                        usersById = usersById,
                                        excelState = excelState,
                                        imageBatchState = imageBatchState,
                                        cleanupReport = cleanupReport,
                                        language = language,
                                        strings = strings,
                                        onBack = { showOwnerDashboard = false },
                                        onOpenAccount = {
                                            showOwnerDashboard = false
                                            showAccountScreen = true
                                        },
                                        onRunCatalogCleanup = { viewModel.runCatalogCleanup() },
                                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                                        onOwnerAcceptBooking = viewModel::ownerAcceptBooking,
                                        onOwnerProposeBooking = viewModel::ownerProposeNewTime,
                                        onOwnerDeclineBooking = viewModel::ownerDeclineBooking,
                                        onOwnerUpdateAcceptedBookingStatus = viewModel::ownerUpdateAcceptedBookingStatus,
                                        onMarkOwnerBookingsRead = viewModel::markOwnerBookingsRead,
                                        onSaveProduct = viewModel::saveProduct,
                                        onDeleteProduct = viewModel::deleteProduct,
                                        onRestockProduct = { viewModel.restockProduct(it, 20) },
                                        onPickExcelUris = { uris -> viewModel.loadSpreadsheetUris(context, uris) },
                                        onLoadBundledCSVs = { viewModel.loadBundledAssetCSVs(context) },
                                        onSelectImportFile = viewModel::selectImportFile,
                                        onSetImportPreviewFilter = viewModel::setImportPreviewFilter,
                                        onUpdateMapping = viewModel::updateColumnMapping,
                                        onToggleUpdateExisting = viewModel::toggleUpdateExisting,
                                        onExecuteImport = viewModel::executeImport,
                                        onResumeImport = viewModel::resumeImport,
                                        onResetImport = viewModel::clearExcelImport,
                                        onDownloadFailedCsv = { ctx -> viewModel.downloadFailedRowsCsv(ctx) },
                                        onFetchMissingImages = viewModel::startFetchMissingImages,
                                        onPauseImageFetching = viewModel::pauseImageFetching,
                                        onResumeImageFetching = viewModel::resumeImageFetching,
                                        onApproveImage = viewModel::approveProductImage,
                                        onRemoveImage = viewModel::removeProductImage,
                                        onSearchAgainImage = viewModel::reSearchProductImage,
                                        onSetManualImageUrl = viewModel::setManualProductImageUrl,
                                        isConnectingChatSession = isConnectingChatSession,
                                        chatSessionError = chatSessionError,
                                        patientConversations = pharmacistConversations,
                                        unreadPharmacistChatCount = unreadPharmacistChatCount,
                                        onRetryChatSession = {
                                            chatViewModel.ensureChatSession(currentUser, forceRetry = true)
                                        },
                                        onOpenPatientChat = { conv ->
                                            val pid = conv.patientId.ifBlank { conv.id }
                                            if (canReplyPharmacistChats) {
                                                chatViewModel.markConversationRead(
                                                    patientId = pid,
                                                    viewerRole = ChatSenderRole.PHARMACIST,
                                                    mergedIds = conv.mergedPatientIds,
                                                    patientPhone = conv.patientPhone
                                                )
                                            }
                                            activePharmacistChat = conv
                                        },
                                        onToggleChatResolved = { conv, targetStatus ->
                                            if (canReplyPharmacistChats) {
                                                val pid = conv.patientId.ifBlank { conv.id }
                                                chatViewModel.setConversationStatus(pid, targetStatus, conv.mergedPatientIds)
                                            }
                                        },
                                        onMarkChatUnread = { conv ->
                                            if (canReplyPharmacistChats) {
                                                val pid = conv.patientId.ifBlank { conv.id }
                                                chatViewModel.markConversationUnreadForPharmacist(pid, conv.patientPhone)
                                            }
                                        },
                                        onMarkChatRead = { conv ->
                                            if (canReplyPharmacistChats) {
                                                val pid = conv.patientId.ifBlank { conv.id }
                                                chatViewModel.markConversationRead(
                                                    patientId = pid,
                                                    viewerRole = ChatSenderRole.PHARMACIST,
                                                    mergedIds = conv.mergedPatientIds,
                                                    patientPhone = conv.patientPhone
                                                )
                                            }
                                        },
                                        onShowChatMessage = viewModel::showToast,
                                        promotions = promotions,
                                        onSavePromotion = viewModel::savePromotion,
                                        onDeletePromotion = viewModel::deletePromotion,
                                        onTogglePromotionActive = viewModel::setPromotionActive,
                                        onMovePromotionOrder = viewModel::movePromotionOrder,
                                        prescriptions = allPrescriptions,
                                        newPrescriptionCount = newPrescriptionCount,
                                        onUpdatePrescriptionStatus = viewModel::updatePrescriptionStatus,
                                        onLoadPrescriptionImageFile = viewModel::loadPrescriptionImageFile,
                                        onOpenPatientChatFromPrescription = { rx ->
                                            val targetPid = rx.patientId.ifBlank {
                                                ChatPolicyUtils.patientConversationId(rx.phone)
                                            }
                                            val existingConv = pharmacistConversations.firstOrNull { conv ->
                                                conv.patientId == targetPid ||
                                                    conv.id == targetPid ||
                                                    targetPid in conv.mergedPatientIds ||
                                                    ChatPolicyUtils.normalizePhoneKey(conv.patientPhone) ==
                                                    ChatPolicyUtils.normalizePhoneKey(rx.phone)
                                            }
                                            val targetConv = existingConv ?: ChatConversation(
                                                id = targetPid,
                                                patientId = targetPid,
                                                patientName = rx.name.ifBlank { "Patient" },
                                                patientPhone = rx.phone,
                                                lastMessage = strings.rxCardTitle,
                                                lastMessageType = com.example.data.chat.ChatMessageType.PRESCRIPTION,
                                                mergedPatientIds = listOf(targetPid)
                                            )
                                            if (canReplyPharmacistChats) {
                                                chatViewModel.markConversationRead(
                                                    patientId = targetConv.patientId.ifBlank { targetConv.id },
                                                    viewerRole = ChatSenderRole.PHARMACIST,
                                                    mergedIds = targetConv.mergedPatientIds,
                                                    patientPhone = targetConv.patientPhone
                                                )
                                            }
                                            activePharmacistChat = targetConv
                                        },
                                        cloudOrders = firestoreAllOrders,
                                        pendingCloudOrderCount = pendingPharmacistOrderCount,
                                        updatingOrderIds = updatingOrderIds,
                                        onFulfillCloudOrder = viewModel::fulfillOrderAsPharmacist,
                                        onSetCloudOrderStatus = viewModel::setOrderStatusAsPharmacist,
                                        isOwnerRole = isOwner,
                                        bulkImportState = bulkImportState,
                                        onSelectBulkCsvFile = viewModel::selectBulkImportCsvFile,
                                        onStartBulkImport = viewModel::startBulkMedicinesImport,
                                        onPauseBulkImport = viewModel::pauseBulkMedicinesImport,
                                        onResumeBulkImport = viewModel::resumeBulkMedicinesImport,
                                        onResetBulkImport = viewModel::resetBulkMedicinesImportProgress,
                                        catalogManagementUiState = catalogManagementUiState,
                                        catalogManagementViewModel = catalogManagementViewModel,
                                        staffManagementUiState = staffManagementUiState,
                                        staffManagementViewModel = staffManagementViewModel,
                                        activeStaff = activeStaff,
                                        hasMoreCloudOrders = hasMorePharmacistOrders,
                                        onLoadMoreCloudOrders = viewModel::loadMorePharmacistOrders,
                                        hasMorePrescriptions = hasMorePharmacistPrescriptions,
                                        onLoadMorePrescriptions = viewModel::loadMorePharmacistPrescriptions,
                                        hasMorePatientConversations = hasMorePharmacistConversations,
                                        onLoadMorePatientConversations = chatViewModel::loadMorePharmacistConversations
                                    )
                                }

                                selectedProduct != null -> {
                                    val rawSelected = selectedProduct!!
                                    val activeProd = products.firstOrNull { it.id == rawSelected.id } ?: rawSelected
                                    val detailUiState by viewModel.productDetailState.collectAsStateWithLifecycle()
                                    LaunchedEffect(rawSelected.id, activeProd.stock) {
                                        viewModel.bindProductDetail(rawSelected.id, activeProd.stock)
                                        if (activeProd.imageUrl.isBlank()) {
                                            viewModel.ensureProductDetailsLoaded(rawSelected.id)
                                        }
                                    }
                                    ProductDetailScreen(
                                        product = activeProd,
                                        language = language,
                                        strings = strings,
                                        onBack = { selectedProduct = null },
                                        onAddToCart = { qty ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.addToCart(activeProd, qty)
                                            flyingCapsuleTrigger++
                                        },
                                        isFavorite = activeProd.id in favoriteProductIds,
                                        onToggleFavorite = { viewModel.toggleFavoriteMedicine(activeProd) },
                                        detailUiState = detailUiState,
                                        onQuantityChange = { newQty, triggerBurst ->
                                            viewModel.updateProductDetailQuantity(newQty, activeProd.stock, triggerBurst)
                                        },
                                        onFavoritePulse = { viewModel.notifyProductDetailFavoritePulse() },
                                        onAddConfirmed = { qty -> viewModel.notifyProductDetailAddedToCart(qty) }
                                    )
                                }

                                showMyMedicinesScreen -> {
                                    FavoriteMedicinesScreen(
                                        favorites = favoriteMedicines,
                                        allProducts = products,
                                        isLoading = favoritesLoading,
                                        language = language,
                                        strings = strings,
                                        onBack = { showMyMedicinesScreen = false },
                                        onOpenProduct = { prod -> selectedProduct = prod },
                                        onAddToCart = { prod ->
                                            viewModel.addToCart(prod, 1)
                                            flyingCapsuleTrigger++
                                        },
                                        onRemoveFavorite = viewModel::removeFavoriteMedicine,
                                        onBrowseMedicines = {
                                            showMyMedicinesScreen = false
                                            activeTab = 1
                                        },
                                        onShowMessage = viewModel::showToast
                                    )
                                }

                                showMyBookingsScreen -> {
                                    MyBookingsScreen(
                                        bookings = if (isOwner) emptyList() else customerBookings,
                                        ownerUser = ownerUser,
                                        language = language,
                                        strings = strings,
                                        onBack = { showMyBookingsScreen = false },
                                        onAcceptProposedTime = viewModel::customerAcceptProposedTime,
                                        onCounterProposeTime = viewModel::customerCounterProposeTime,
                                        onCancelBooking = viewModel::customerCancelBooking,
                                        onMarkRead = viewModel::markCustomerBookingsRead,
                                        onShowMessage = viewModel::showToast
                                    )
                                }

                                showAccountScreen -> {
                                    AccountScreen(
                                        currentUser = currentUser,
                                        customerOrders = customerOrders,
                                        customerBookings = customerBookings,
                                        unreadBookingsCount = unreadCustomerBookingCount,
                                        themeMode = themeMode,
                                        language = language,
                                        authError = authError,
                                        strings = strings,
                                        onBack = { showAccountScreen = false },
                                        onLogin = viewModel::login,
                                        onRegister = viewModel::registerCustomer,
                                        onLogout = {
                                            chatViewModel.closeConversation()
                                            signOutFirebaseSession(credentialManager, coroutineScope)
                                            viewModel.logout()
                                        },
                                        onAddAddress = viewModel::addSavedAddress,
                                        onRemoveAddress = viewModel::removeSavedAddress,
                                        onUpdateProfile = viewModel::updateProfileDetails,
                                        onOpenOwnerDashboard = {
                                            showAccountScreen = false
                                            ownerDashboardInitialTab = 0
                                            showOwnerDashboard = true
                                        },
                                        onOpenMyBookings = {
                                            showAccountScreen = false
                                            showMyBookingsScreen = true
                                        },
                                        onCycleTheme = viewModel::cycleThemeMode,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onClearError = viewModel::clearAuthError,
                                        onSaveCroppedPhoto = { bmp, ox, oy, zoom, vp, cb ->
                                            viewModel.uploadAndSaveCroppedProfilePhoto(
                                                context = context,
                                                source = bmp,
                                                offsetX = ox,
                                                offsetY = oy,
                                                zoom = zoom,
                                                viewportSizePx = vp,
                                                onComplete = cb
                                            )
                                        },
                                        onDeletePhoto = { viewModel.deletePersonalProfilePhoto(context) },
                                        onSaveAvatar = viewModel::saveSelectedAvatar,
                                        onRestoreDefaultAvatar = viewModel::restoreDefaultAvatar,
                                        onUsePersonalPhoto = {
                                            viewModel.switchActiveAvatarSource(com.example.data.local.AvatarSourceType.PHOTO)
                                        },
                                        onCompleteFirstLoginPasswordChange = viewModel::completeFirstLoginPasswordChange,
                                        activeStaff = activeStaff,
                                        isStaffSigningIn = staffSessionState.isSigningIn,
                                        staffLoginError = staffSessionState.loginErrorCode?.let {
                                            staffErrorLocalizedMessage(it, language == AppLanguage.AR)
                                        },
                                        onStaffLogin = { phone, password ->
                                            staffSessionViewModel.signInAsStaff(phone, password) {
                                                showAccountScreen = false
                                                ownerDashboardInitialTab = 0
                                                showOwnerDashboard = true
                                            }
                                        },
                                        onClearStaffLoginError = staffSessionViewModel::clearLoginError,
                                        onStaffLogout = {
                                            chatViewModel.closeConversation()
                                            staffSessionViewModel.logoutStaff()
                                            showOwnerDashboard = false
                                            activePharmacistChat = null
                                        },
                                        onOpenStaffSettings = {
                                            showAccountScreen = false
                                            showSettingsScreen = true
                                        }
                                    )
                                }

                                else -> {
                                    val navItems = listOf(
                                        BottomNavItemSpec(
                                            label = strings.navHome,
                                            filledIcon = Icons.Filled.Home,
                                            outlinedIcon = Icons.Outlined.Home,
                                            accentTop = Healthcare3DPalette.HomeTop,
                                            accentBottom = Healthcare3DPalette.HomeBottom
                                        ),
                                        BottomNavItemSpec(
                                            label = strings.navMedicines,
                                            filledIcon = Icons.Filled.Medication,
                                            outlinedIcon = Icons.Outlined.Medication,
                                            accentTop = Healthcare3DPalette.MedicineTop,
                                            accentBottom = Healthcare3DPalette.MedicineBottom
                                        ),
                                        BottomNavItemSpec(
                                            label = strings.navSkincare,
                                            filledIcon = Icons.Filled.Spa,
                                            outlinedIcon = Icons.Outlined.Spa,
                                            accentTop = Healthcare3DPalette.CosmeticsTop,
                                            accentBottom = Healthcare3DPalette.CosmeticsBottom
                                        ),
                                        BottomNavItemSpec(
                                            label = strings.navOrders,
                                            filledIcon = Icons.Filled.LocalShipping,
                                            outlinedIcon = Icons.Outlined.LocalShipping,
                                            accentTop = Healthcare3DPalette.OrdersTop,
                                            accentBottom = Healthcare3DPalette.OrdersBottom
                                        ),
                                        BottomNavItemSpec(
                                            label = strings.navServices,
                                            filledIcon = Icons.Filled.MedicalServices,
                                            outlinedIcon = Icons.Outlined.MedicalServices,
                                            accentTop = Healthcare3DPalette.NursingTop,
                                            accentBottom = Healthcare3DPalette.NursingBottom
                                        )
                                    )

                                    Scaffold(
                                        containerColor = Color.Transparent,
                                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                        snackbarHost = {
                                            SnackbarHost(hostState = snackbarHostState) { data ->
                                                Snackbar(
                                                    snackbarData = data,
                                                    shape = RoundedCornerShape(16.dp),
                                                    containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.94f) else DawakWhite.copy(alpha = 0.96f),
                                                    contentColor = if (isDark) DawakWhite else DawakDarkNavy,
                                                    actionColor = DawakBrightBlue
                                                )
                                            }
                                        },
                                        topBar = {
                                            val topBarBg = when {
                                                seniorModeEnabled && isDark -> DawakTokens.SeniorDarkSurfaceElevated
                                                seniorModeEnabled -> DawakTokens.SeniorLightSurfaceElevated
                                                isDark -> DawakTokens.DarkGlassElevated
                                                else -> DawakTokens.LightGlassElevated
                                            }
                                            val topIconTint = if (isDark) DawakWhite else DawakPrimaryBlue
                                            val topIconSize = if (seniorModeEnabled) 28.dp else 24.dp
                                            Column {
                                                TopAppBar(
                                                    colors = TopAppBarDefaults.topAppBarColors(
                                                        containerColor = topBarBg,
                                                        navigationIconContentColor = topIconTint,
                                                        actionIconContentColor = topIconTint
                                                    ),
                                                    navigationIcon = {
                                                        IconButton(
                                                            onClick = {
                                                                coroutineScope.launch { drawerState.open() }
                                                            },
                                                            modifier = Modifier.testTag("top_bar_menu_button")
                                                        ) {
                                                            Icon(
                                                                Icons.Filled.Menu,
                                                                contentDescription = strings.menu,
                                                                modifier = Modifier.size(topIconSize)
                                                            )
                                                        }
                                                    },
                                                    title = {
                                                        DawakTopBarLogo(
                                                            iconSize = if (seniorModeEnabled) 38.dp else 34.dp,
                                                            onClick = { scrollToTopTrigger++ },
                                                            contentDescription = strings.pharmacyName
                                                        )
                                                    },
                                                    actions = {
                                                        val cartTint = when {
                                                            activeTab == 3 -> DawakBrightBlue
                                                            isDark -> DawakWhite
                                                            else -> DawakPrimaryBlue
                                                        }
                                                        IconButton(
                                                            onClick = { activeTab = 3 },
                                                            modifier = Modifier.testTag("top_bar_cart_button")
                                                        ) {
                                                            if (totalCartCount > 0) {
                                                                BadgedBox(
                                                                    badge = {
                                                                        Badge(
                                                                            containerColor = DawakBrightBlue,
                                                                            contentColor = DawakWhite
                                                                        ) { Text("$totalCartCount") }
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (activeTab == 3) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                                                                        contentDescription = strings.cart,
                                                                        tint = cartTint,
                                                                        modifier = Modifier.size(topIconSize)
                                                                    )
                                                                }
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (activeTab == 3) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                                                                    contentDescription = strings.cart,
                                                                    tint = cartTint,
                                                                    modifier = Modifier.size(topIconSize)
                                                                )
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                showPatientChatScreen = false
                                                                activePharmacistChat = null
                                                                showAccountScreen = true
                                                            },
                                                            modifier = Modifier.testTag("top_bar_account_button")
                                                        ) {
                                                            DawakUserAvatar(
                                                                user = currentUser,
                                                                size = if (seniorModeEnabled) 38.dp else 32.dp,
                                                                borderWidth = if (seniorModeEnabled) 2.dp else 1.5.dp,
                                                                showGlow = false,
                                                                contentDescription = strings.account,
                                                                testTagPrefix = "top_bar_user_avatar"
                                                            )
                                                        }
                                                    }
                                                )
                                                HorizontalDivider(
                                                    thickness = if (seniorModeEnabled) 2.dp else 1.dp,
                                                    color = when {
                                                        seniorModeEnabled && isDark -> DawakTokens.SeniorDarkBorder
                                                        seniorModeEnabled -> DawakTokens.SeniorLightBorder
                                                        isDark -> DawakTokens.DarkGlassBorder
                                                        else -> DawakTokens.LightGlassBorder
                                                    }
                                                )
                                            }
                                        },
                                        bottomBar = {
                                            val serviceBadgeCount = ChatPolicyUtils.computeServicesTabBadgeCount(
                                                isOwner = isOwner,
                                                pendingOwnerBookingCount = pendingOwnerBookingCount,
                                                unreadCustomerBookingCount = unreadCustomerBookingCount,
                                                unreadPatientChatCount = unreadPatientChatCount
                                            )
                                            DawakFloatingBottomNav(
                                                navItems = navItems,
                                                activeTab = activeTab,
                                                onTabSelected = { index ->
                                                    activeTab = index
                                                },
                                                onTabReselected = { index ->
                                                    scrollToTopTrigger++
                                                },
                                                isDark = isDark,
                                                totalCartCount = totalCartCount,
                                                serviceBadgeCount = serviceBadgeCount,
                                                reducedMotion = effectiveReducedMotion
                                            )
                                        }
                                    ) { innerPadding ->
                                        LaunchedEffect(activeTab) {
                                            if (activeTab != 3) {
                                                previousNonCartTab = activeTab
                                            }
                                            if (activeTab != 2 && activeTab != 3) {
                                                viewModel.resetCareSectionState()
                                            }
                                        }

                                        BackHandler(
                                            enabled = activeTab == 3 &&
                                                previousNonCartTab == 2 &&
                                                selectedProduct == null &&
                                                !isDrawerOpen
                                        ) {
                                            activeTab = 2
                                        }

                                        val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                        val floatingBarHeight = if (seniorModeEnabled) 82.dp else 68.dp
                                        val bottomBarClearance = maxOf(
                                            innerPadding.calculateBottomPadding(),
                                            floatingBarHeight + 20.dp + navBarInsetBottom
                                        ) + 16.dp

                                        val tabStateHolder = rememberSaveableStateHolder()
                                        CompositionLocalProvider(
                                            LocalBottomNavContentPadding provides bottomBarClearance
                                        ) {
                                            AnimatedContent(
                                                targetState = activeTab,
                                                transitionSpec = {
                                                    when {
                                                        seniorModeEnabled -> {
                                                            fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                                                                fadeOut(tween(180, easing = FastOutSlowInEasing))
                                                        }
                                                        effectiveReducedMotion -> {
                                                            fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                                        }
                                                        else -> {
                                                            (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                                                slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 28 }) togetherWith
                                                                fadeOut(tween(180, easing = FastOutSlowInEasing))
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                                label = "mainTabTransition"
                                            ) { tab ->
                                            tabStateHolder.SaveableStateProvider(key = tab) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(top = innerPadding.calculateTopPadding())
                                            ) {
                                            when (tab) {
                                                0 -> {
                                                    val homeSearchResults by viewModel.homeSearchResults.collectAsStateWithLifecycle()
                                                    val isHomeSearchLoading by viewModel.isHomeSearchLoading.collectAsStateWithLifecycle()
                                                    val prescriptionUploadState by viewModel.prescriptionUploadState.collectAsStateWithLifecycle()
                                                    HomeScreen(
                                                        products = products,
                                                        isProductsLoading = isProductsLoading,
                                                        currentUser = currentUser,
                                                        language = language,
                                                        strings = strings,
                                                        scrollToTopTrigger = scrollToTopTrigger,
                                                        promotions = activePromotions,
                                                        onOpenProduct = { selectedProduct = it },
                                                        onAddToCart = {
                                                            viewModel.addToCart(it, 1)
                                                            flyingCapsuleTrigger++
                                                        },
                                                        onNavigateCatalog = { section, cat ->
                                                            if (section == "skincare" || section == "cosmetic") {
                                                                viewModel.openCareSection(cat)
                                                                activeTab = 2
                                                            } else {
                                                                if (cat != null) {
                                                                    viewModel.selectCatalogCategory(section, cat)
                                                                }
                                                                activeTab = 1
                                                            }
                                                        },
                                                        onNavigateServices = { activeTab = 4 },
                                                        onOpenPharmacistChat = {
                                                            showPatientChatScreen = true
                                                        },
                                                        onOpenMyHealth = {
                                                            myHealthProfileDetailsTrigger = 0
                                                            myHealthActiveSection = if (currentUser?.gender?.trim()?.equals("female", ignoreCase = true) == true) {
                                                                MyHealthSectionTab.WOMEN_HEALTH
                                                            } else {
                                                                MyHealthSectionTab.PROFILE
                                                            }
                                                            showMyHealthScreen = true
                                                        },
                                                        myHealthTakenCount = myHealthUiState.todaySummary.takenCount,
                                                        myHealthTotalCount = myHealthUiState.todaySummary.totalCount,
                                                        myHealthAlertCount = myHealthUiState.dueOrOverdueCount + myHealthUiState.lowStockCount,
                                                        todayAdherenceSummary = myHealthUiState.todaySummary,
                                                        autoOpenPrescriptionSheet = autoOpenPrescriptionSheet,
                                                        onConsumeAutoOpenPrescriptionSheet = {
                                                            autoOpenPrescriptionSheet = false
                                                        },
                                                        onRequireLoginForPrescription = {
                                                            returnToPrescriptionAfterLogin = true
                                                            showAccountScreen = true
                                                        },
                                                        onOpenAccountForAddress = {
                                                            showAccountScreen = true
                                                        },
                                                        prescriptionUploadState = prescriptionUploadState,
                                                        onClearPrescriptionError = viewModel::clearPrescriptionUploadError,
                                                        onReportPrescriptionFileTooLarge = viewModel::reportPrescriptionFileTooLarge,
                                                        onSubmitPrescriptionToFirestore = { imageUri, notes, onConfirmed ->
                                                            viewModel.submitPrescriptionToFirestore(
                                                                imageUri = imageUri,
                                                                notes = notes,
                                                                onConfirmedSuccess = {
                                                                    NotificationHelper.showPharmacyNotification(
                                                                        context = context,
                                                                        notificationId = 1002,
                                                                        title = strings.pharmacyName,
                                                                        body = strings.rxSubmittedToast
                                                                    )
                                                                    onConfirmed()
                                                                }
                                                            )
                                                        },
                                                        favoriteProductIds = favoriteProductIds,
                                                        onToggleFavorite = viewModel::toggleFavoriteMedicine,
                                                        homeSearchResults = homeSearchResults,
                                                        isHomeSearchLoading = isHomeSearchLoading,
                                                        onSearchHome = viewModel::searchHomeCatalog,
                                                        cloudOrders = if (isOwner) firestoreAllOrders else firestoreCustomerOrders,
                                                        localOrders = if (isOwner) allOrders else customerOrders,
                                                        unreadChatCount = if (isOwner) unreadPharmacistChatCount else unreadPatientChatCount,
                                                        onOpenOrdersScreen = { orderId ->
                                                            targetTrackOrderId = orderId
                                                            openOrdersSubTabTrigger++
                                                            activeTab = 3
                                                        },
                                                        onOpenPharmacyDirections = {
                                                            runCatching {
                                                                val mapIntent = Intent(
                                                                    Intent.ACTION_VIEW,
                                                                    Uri.parse(PharmacyConfig.PHARMACY_GEO_URI)
                                                                )
                                                                context.startActivity(mapIntent)
                                                            }.onFailure {
                                                                runCatching {
                                                                    val webMapIntent = Intent(
                                                                        Intent.ACTION_VIEW,
                                                                        Uri.parse("https://www.google.com/maps/search/?api=1&query=Shebin+El+Kom+Kafr+El+Maslaha")
                                                                    )
                                                                    context.startActivity(webMapIntent)
                                                                }
                                                            }
                                                        }
                                                    )
                                                }

                                                1 -> {
                                                    val medicineCatalogState by viewModel.medicineCatalogState.collectAsStateWithLifecycle()
                                                    CatalogScreen(
                                                        section = "medicine",
                                                        products = products,
                                                        initialCategory = null,
                                                        language = language,
                                                        strings = strings,
                                                        isProductsLoading = isProductsLoading,
                                                        scrollToTopTrigger = scrollToTopTrigger,
                                                        filterState = catalogFilterStates["medicine"] ?: com.example.ui.components.CatalogFilterState(),
                                                        onFilterStateChange = { viewModel.updateCatalogFilterState("medicine", it) },
                                                        onOpenProduct = { selectedProduct = it },
                                                        onAddToCart = {
                                                            viewModel.addToCart(it, 1)
                                                            flyingCapsuleTrigger++
                                                        },
                                                        favoriteProductIds = favoriteProductIds,
                                                        onToggleFavorite = viewModel::toggleFavoriteMedicine,
                                                        sectionCatalogState = medicineCatalogState,
                                                        onLoadMore = { viewModel.loadMoreCatalogSection("medicine") },
                                                        onRetry = { viewModel.retryCatalogSection("medicine") }
                                                    )
                                                }

                                                2 -> {
                                                    val selectedCareCategory by viewModel.selectedCareCategory.collectAsStateWithLifecycle()
                                                    val careCategoryCounts by viewModel.careCategoryCounts.collectAsStateWithLifecycle()
                                                    val careCategoryCatalogStates by viewModel.careCategoryCatalogStates.collectAsStateWithLifecycle()
                                                    val careScrollPositions by viewModel.careScrollPositions.collectAsStateWithLifecycle()
                                                    CareSectionScreen(
                                                        selectedCategory = selectedCareCategory,
                                                        isOwner = isOwner,
                                                        categoryCounts = careCategoryCounts,
                                                        categoryCatalogStates = careCategoryCatalogStates,
                                                        catalogFilterStates = catalogFilterStates,
                                                        careScrollPositions = careScrollPositions,
                                                        language = language,
                                                        strings = strings,
                                                        scrollToTopTrigger = scrollToTopTrigger,
                                                        favoriteProductIds = favoriteProductIds,
                                                        onEnsureCountsLoaded = { viewModel.ensureCareCategoryCountsLoaded() },
                                                        onSelectCategory = viewModel::selectCareCategory,
                                                        onUpdateFilterState = viewModel::updateCareCategoryFilterState,
                                                        onUpdateScrollPosition = viewModel::updateCareScrollPosition,
                                                        onLoadMore = viewModel::loadMoreCareCategory,
                                                        onRetry = viewModel::retryCareCategory,
                                                        onOpenProduct = { selectedProduct = it },
                                                        onAddToCart = {
                                                            viewModel.addToCart(it, 1)
                                                            flyingCapsuleTrigger++
                                                        },
                                                        onToggleFavorite = viewModel::toggleFavoriteMedicine
                                                    )
                                                }

                                                3 -> OrdersScreen(
                                                    cartItems = cartItems,
                                                    orders = if (isOwner) allOrders else customerOrders,
                                                    cloudOrders = if (isOwner) firestoreAllOrders else firestoreCustomerOrders,
                                                    isPlacingOrder = isPlacingOrder,
                                                    currentUser = currentUser,
                                                    language = language,
                                                    strings = strings,
                                                    scrollToTopTrigger = scrollToTopTrigger,
                                                    openOrdersSubTabTrigger = openOrdersSubTabTrigger,
                                                    focusOrderId = targetTrackOrderId,
                                                    onConsumeFocusOrder = { targetTrackOrderId = null },
                                                    onUpdateCartQty = viewModel::updateCartQuantity,
                                                    onPlaceOrderWithFulfillment = { n, p, a, pay, fulfillment, onConfirmed ->
                                                        ensureNotificationPermission()
                                                        viewModel.placeOrderWithFulfillment(
                                                            customerName = n,
                                                            phone = p,
                                                            address = a,
                                                            paymentMethod = pay,
                                                            fulfillment = fulfillment,
                                                            onConfirmed = { created ->
                                                                NotificationHelper.showPharmacyNotification(
                                                                    context = context,
                                                                    notificationId = 1001,
                                                                    title = strings.pharmacyName,
                                                                    body = strings.orderPlacedToast
                                                                )
                                                                onConfirmed(created)
                                                            }
                                                        )
                                                    },
                                                    onReorderItemsJson = viewModel::reorderFromItemsJson,
                                                    onBrowseMedicines = { activeTab = 1 }
                                                )

                                                else -> ServicesScreen(
                                                    bookings = if (isOwner) emptyList() else customerBookings,
                                                    currentUser = currentUser,
                                                    lastSubmittedBooking = lastSubmittedBooking,
                                                    language = language,
                                                    strings = strings,
                                                    scrollToTopTrigger = scrollToTopTrigger,
                                                    onBookService = { type, n, p, date, time, notes, altDate, altTime ->
                                                        viewModel.bookMedicalService(
                                                            serviceType = type,
                                                            customerName = n,
                                                            phone = p,
                                                            date = date,
                                                            time = time,
                                                            notes = notes,
                                                            alternativeDate = altDate,
                                                            alternativeTime = altTime
                                                        )
                                                        NotificationHelper.showPharmacyNotification(
                                                            context = context,
                                                            notificationId = 1003,
                                                            title = strings.pharmacyName,
                                                            body = strings.bookingConfirmedToast
                                                        )
                                                    },
                                                    onDismissSubmittedSummary = viewModel::clearLastSubmittedBooking,
                                                    onOpenMyBookings = { showMyBookingsScreen = true },
                                                    onCustomerAcceptProposed = viewModel::customerAcceptProposedTime,
                                                    onCustomerCounterPropose = viewModel::customerCounterProposeTime,
                                                    onCustomerCancelBooking = viewModel::customerCancelBooking,
                                                    onShowMessage = viewModel::showToast,
                                                    onStartPharmacistChat = {
                                                        showPatientChatScreen = true
                                                    },
                                                    unreadChatCount = unreadPatientChatCount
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
                    }
                }
                }

                // Flying Royal Blue capsule animation when adding items to cart
                FlyingCapsuleOverlay(triggerId = flyingCapsuleTrigger)

                // About Dialog
                if (showAboutDialog) {
                    AboutDawakDialog(
                        language = language,
                        strings = strings,
                        onDismiss = { showAboutDialog = false }
                    )
                }

                // One-time Battery Optimization prompt dialog shown on login
                if (showBatteryOptDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            showBatteryOptDialog = false
                            viewModel.markBatteryOptPromptShown()
                        },
                        title = {
                            Text(
                                text = strings.batteryOptDialogTitle,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(text = strings.batteryOptDialogMessage)
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showBatteryOptDialog = false
                                    viewModel.markBatteryOptPromptShown()
                                    val opened = runCatching {
                                        context.startActivity(
                                            Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }.isSuccess
                                    if (!opened) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.parse("package:${context.packageName}")
                                                ).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("battery_opt_open_settings_button")
                            ) {
                                Text(
                                    text = strings.batteryOptOpenSettings,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showBatteryOptDialog = false
                                    viewModel.markBatteryOptPromptShown()
                                },
                                modifier = Modifier.testTag("battery_opt_later_button")
                            ) {
                                Text(text = strings.batteryOptLater)
                            }
                        }
                    )
                }

                // Branded Dawak interactive launch splash overlay
                if (showSplash) {
                    DawakSplashOverlay(
                        isExiting = isSplashExiting,
                        interactionState = bgInteractionState,
                        reducedMotion = reducedMotion
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutDawakDialog(
    language: AppLanguage,
    strings: Strings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val mutedLabelColor = dawakSecondaryTextColor(isDark)
    val valueColor = dawakHeadingColor(isDark)

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(DawakTokens.RadiusDialog))
                .background(
                    Brush.verticalGradient(
                        if (isDark) listOf(Color(0xFF0C3A6B), DawakDeepestNavy)
                        else listOf(DawakWhite, DawakSkyBlue.copy(alpha = 0.45f))
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) AccentGold.copy(alpha = 0.28f) else DawakTokens.LightGlassBorder,
                    shape = RoundedCornerShape(DawakTokens.RadiusDialog)
                )
                .testTag("about_dawak_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DawakHorizontalLogo(
                    height = 46.dp,
                    cornerRadius = 14.dp,
                    contentDescription = "${strings.pharmacyName} — ${strings.tagline}"
                )

                Text(
                    text = strings.aboutAppTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    textAlign = TextAlign.Center
                )

                RoyalSectionDivider(accentColor = AccentGold)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.aboutOwnerLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedLabelColor
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.aboutOwnerValue,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = valueColor,
                            textAlign = TextAlign.End
                        )
                    }

                    RoyalSectionDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.aboutPharmacistTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedLabelColor
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.aboutPharmacistValue,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = valueColor,
                            textAlign = TextAlign.End
                        )
                    }

                    RoyalSectionDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(PharmacyConfig.PHARMACY_GEO_URI))
                                    )
                                } catch (_: Exception) {
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("about_pharmacy_location"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.aboutLocationLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedLabelColor
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (isDark) AccentTurquoise else Healthcare3DPalette.NursingBottom,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.pharmacyLocationLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AccentTurquoise else Healthcare3DPalette.NursingBottom,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    RoyalSectionDivider()

                    val designersInteractionSource = remember { MutableInteractionSource() }
                    val isDesignersPressed by designersInteractionSource.collectIsPressedAsState()
                    val designersPressScale by animateFloatAsState(
                        targetValue = if (isDesignersPressed) 0.97f else 1f,
                        animationSpec = tween(durationMillis = 120),
                        label = "aboutDesignersPressScale"
                    )
                    val designersCyanColor = if (isDark) Color(0xFF38D5F5) else Color(0xFF0A84C6)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .graphicsLayer {
                                scaleX = designersPressScale
                                scaleY = designersPressScale
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isDesignersPressed) designersCyanColor.copy(alpha = 0.12f)
                                else Color.Transparent
                            )
                            .clickable(
                                interactionSource = designersInteractionSource,
                                indication = null,
                                role = Role.Button
                            ) {
                                try {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.facebook.com/share/1DLcQeAXZJ/")
                                    ).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("about_app_designers"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.aboutDesignersLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedLabelColor
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = strings.aboutDesignersValue,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = designersCyanColor,
                                textAlign = TextAlign.End
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = strings.aboutDesignersValue,
                                tint = designersCyanColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                RoyalSectionDivider()

                Text(
                    text = strings.aboutServicesLine,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    color = dawakSubheadingColor(isDark),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                RoyalGradientButton(
                    onClick = onDismiss,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("close_about_dialog_button")
                ) {
                    Text(
                        text = strings.close,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}
