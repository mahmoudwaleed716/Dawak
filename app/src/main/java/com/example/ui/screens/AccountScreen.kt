package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import com.example.ui.components.DawakTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.TEAM_MEMBERS
import com.example.data.TeamMember
import com.example.data.containsArabicScript
import com.example.data.findTeamMemberForUser
import com.example.data.local.OrderEntity
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.data.requiresFirstLoginPasswordChange
import com.example.data.resolveUserDisplayName
import com.example.data.staff.StaffIdentityUtils
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffRole
import com.example.i18n.Strings
import com.example.ui.components.AvatarPickerSection
import com.example.ui.components.BackgroundPerfMonitor
import com.example.ui.components.DawakHorizontalLogo
import com.example.ui.components.DawakUserAvatar
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.components.TeamMemberProfileSheet
import com.example.ui.components.TeamMemberSpecialProfileAvatar
import com.example.ui.components.TeamRingTurquoise
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    currentUser: UserEntity?,
    customerOrders: List<OrderEntity>,
    customerBookings: List<ServiceBookingEntity>,
    unreadBookingsCount: Int = 0,
    themeMode: ThemeMode,
    language: AppLanguage,
    authError: String?,
    strings: Strings,
    onBack: () -> Unit,
    onLogin: (identifier: String, password: String) -> Unit,
    onRegister: (name: String, identifier: String, password: String, gender: String, otherLanguageName: String) -> Unit,
    onLogout: () -> Unit,
    onAddAddress: (String) -> Unit = {},
    onRemoveAddress: (String) -> Unit = {},
    onUpdateProfile: (name: String, addresses: List<String>, gender: String, otherLanguageName: String?) -> Unit = { _, _, _, _ -> },
    onOpenOwnerDashboard: () -> Unit,
    onOpenMyBookings: () -> Unit,
    onCycleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onClearError: () -> Unit,
    onSaveCroppedPhoto: (Bitmap, Float, Float, Float, Float, (Boolean) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(false) },
    onDeletePhoto: () -> Unit = {},
    onSaveAvatar: (String) -> Unit = {},
    onRestoreDefaultAvatar: () -> Unit = {},
    onUsePersonalPhoto: () -> Unit = {},
    onCompleteFirstLoginPasswordChange: (newPassword: String, confirmPassword: String) -> Unit = { _, _ -> },
    activeStaff: StaffMember? = null,
    isStaffSigningIn: Boolean = false,
    staffLoginError: String? = null,
    onStaffLogin: (phone: String, password: String) -> Unit = { _, _ -> },
    onClearStaffLoginError: () -> Unit = {},
    onStaffLogout: () -> Unit = {},
    onOpenStaffSettings: () -> Unit = {}
) {
    var isEditingProfile by remember(currentUser?.id) { mutableStateOf(false) }
    var selectedTeamSheetIndex by remember(currentUser?.id) { mutableStateOf<Int?>(null) }
    val mustChangePassword = remember(currentUser?.id, currentUser?.role, currentUser?.password) {
        requiresFirstLoginPasswordChange(currentUser)
    }

    BackHandler {
        if (selectedTeamSheetIndex != null) {
            selectedTeamSheetIndex = null
        } else if (mustChangePassword) {
            // Mandatory password change on first login cannot be bypassed via Back
        } else if (isEditingProfile && currentUser != null) {
            isEditingProfile = false
        } else {
            onBack()
        }
    }

    val isDark = LocalIsDarkTheme.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
                    titleContentColor = dawakHeadingColor(isDark),
                    navigationIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue,
                    actionIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue
                ),
                title = {
                    Text(
                        text = when {
                            currentUser == null -> strings.account
                            mustChangePassword -> strings.firstLoginChangePasswordTitle
                            isEditingProfile -> strings.editProfileTitle
                            else -> strings.profile
                        },
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                },
                navigationIcon = {
                    if (!mustChangePassword) {
                        IconButton(
                            onClick = {
                                if (isEditingProfile && currentUser != null) {
                                    isEditingProfile = false
                                } else {
                                    onBack()
                                }
                            },
                            modifier = Modifier.testTag("account_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.searchBack)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        ObserveScrollForBackgroundPerf(
            isScrollInProgress = scrollState.isScrollInProgress,
            scrollIndex = 0,
            scrollOffsetPx = scrollState.value
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeStaff != null) {
                    StaffAccountProfileCard(
                        staff = activeStaff,
                        isArabic = language == AppLanguage.AR,
                        isDark = isDark,
                        strings = strings,
                        onOpenDashboard = onOpenOwnerDashboard,
                        onChangePassword = onOpenStaffSettings,
                        onLogout = onStaffLogout
                    )
                } else if (currentUser == null) {
                    // 1. Floating Theme-Aware Dawak Horizontal Logo with soft breathing Royal Blue glow
                    FloatingLogoHeader(strings = strings)

                    // 2. Single Royal Blue Glassmorphic Login / Register Card
                    AuthGlassmorphismCard(
                        authError = authError,
                        language = language,
                        isDark = isDark,
                        strings = strings,
                        onLogin = onLogin,
                        onRegister = onRegister,
                        onClearError = onClearError
                    )

                    // 2b. Dedicated Staff Login entry (دخول العاملين) — keeps customer login untouched
                    StaffLoginEntryCard(
                        isArabic = language == AppLanguage.AR,
                        isDark = isDark,
                        strings = strings,
                        isSigningIn = isStaffSigningIn,
                        staffError = staffLoginError,
                        onStaffLogin = onStaffLogin,
                        onClearError = onClearStaffLoginError
                    )
                } else if (mustChangePassword) {
                    FirstLoginPasswordChangeCard(
                        user = currentUser,
                        language = language,
                        authError = authError,
                        isDark = isDark,
                        strings = strings,
                        onSaveNewPassword = onCompleteFirstLoginPasswordChange,
                        onLogout = onLogout,
                        onClearError = onClearError
                    )
                } else if (isEditingProfile) {
                    EditProfileContent(
                        user = currentUser,
                        language = language,
                        strings = strings,
                        onSaveCroppedPhoto = onSaveCroppedPhoto,
                        onDeletePhoto = onDeletePhoto,
                        onSaveAvatar = onSaveAvatar,
                        onRestoreDefaultAvatar = onRestoreDefaultAvatar,
                        onUsePersonalPhoto = onUsePersonalPhoto,
                        onSaveProfileDetails = { newName, orderedAddresses, gender, otherLangName ->
                            onUpdateProfile(newName, orderedAddresses, gender, otherLangName)
                            isEditingProfile = false
                        },
                        onCancelEdit = { isEditingProfile = false }
                    )
                } else {
                    ProfileContent(
                        user = currentUser,
                        language = language,
                        ordersCount = customerOrders.size,
                        bookingsCount = customerBookings.size,
                        unreadBookingsCount = unreadBookingsCount,
                        strings = strings,
                        onEditProfile = { isEditingProfile = true },
                        onLogout = onLogout,
                        onOpenOwnerDashboard = onOpenOwnerDashboard,
                        onOpenMyBookings = onOpenMyBookings,
                        onOpenTeamMemberSheet = { member ->
                            val idx = TEAM_MEMBERS.indexOfFirst { it.id == member.id }
                            if (idx >= 0) {
                                selectedTeamSheetIndex = idx
                            }
                        }
                    )
                }

                if ((!isEditingProfile && !mustChangePassword) || currentUser == null) {
                    // 3. Settings & About Dawak Card
                    SettingsAndAboutCard(
                        themeMode = themeMode,
                        language = language,
                        strings = strings,
                        onCycleTheme = onCycleTheme,
                        onToggleLanguage = onToggleLanguage
                    )

                    // 4. Bottom Logo & Version
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RoyalSectionDivider(
                            accentColor = AccentGold,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                        DawakHorizontalLogo(
                            height = 42.dp,
                            cornerRadius = 14.dp,
                            contentDescription = "${strings.pharmacyName} — ${strings.tagline}"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.appVersionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            selectedTeamSheetIndex?.let { sheetIdx ->
                TeamMemberProfileSheet(
                    members = TEAM_MEMBERS,
                    selectedIndex = sheetIdx,
                    language = language,
                    strings = strings,
                    onSelectIndex = { nextIdx -> selectedTeamSheetIndex = nextIdx },
                    onDismiss = { selectedTeamSheetIndex = null },
                    onShowMessage = {}
                )
            }
        }
    }
}

@Composable
private fun FloatingLogoHeader(strings: Strings) {
    val reducedMotion = rememberPrefersReducedMotion() || BackgroundPerfMonitor.nonEssentialEffectsDisabled
    val infiniteTransition = rememberInfiniteTransition(label = "floatingLogoTransition")

    val floatOffset by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) 0f else -5f,
        targetValue = if (reducedMotion) 0f else 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoBob"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) 0.55f else 0.38f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(210.dp, 124.dp)
                .graphicsLayer {
                    translationY = floatOffset.dp.toPx()
                }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            DawakBrightBlue.copy(alpha = 0.36f * glowAlpha),
                            DawakPrimaryBlue.copy(alpha = 0.20f * glowAlpha),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .offset(y = floatOffset.dp)
                .testTag("account_floating_logo")
        ) {
            DawakHorizontalLogo(
                height = 96.dp,
                cornerRadius = 22.dp,
                contentDescription = "${strings.pharmacyName} — ${strings.tagline}"
            )
        }
    }
}

@Composable
private fun AuthGlassmorphismCard(
    authError: String?,
    language: AppLanguage,
    isDark: Boolean,
    strings: Strings,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String, String) -> Unit,
    onClearError: () -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var otherLanguageName by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var nameTouched by remember { mutableStateOf(false) }
    var identifierTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    val normalizedIdentifierPreview = remember(identifier) {
        com.example.data.normalizeTeamOrCustomerPhone(identifier)
    }
    val trimmedPasswordPreview = remember(password) {
        com.example.data.normalizePasswordInput(password)
    }
    val nameValid = !isSignUp || name.trim().length >= 2
    val identifierValid = normalizedIdentifierPreview.length >= 3
    val passwordValid = if (isSignUp) trimmedPasswordPreview.length >= 4 else trimmedPasswordPreview.isNotBlank()
    val genderValid = !isSignUp || selectedGender != null
    val authFormValid = nameValid && identifierValid && passwordValid && genderValid

    LaunchedEffect(authError) {
        if (!authError.isNullOrBlank()) {
            isSubmitting = false
        }
    }

    RoyalGlassCard(
        cornerRadius = 26.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = AccentGold,
        elevatedSurface = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_glass_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Person,
                    topColor = Healthcare3DPalette.AccountTop,
                    bottomColor = Healthcare3DPalette.AccountBottom,
                    size = 42.dp,
                    iconSize = 21.dp,
                    cornerRadius = 13.dp,
                    goldAccent = true
                )
                Column {
                    Text(
                        text = if (isSignUp) strings.signUp else strings.login,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = strings.pharmacyName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) AccentGold else AccentGoldDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            RoyalSectionDivider(accentColor = AccentGold)

            AnimatedVisibility(
                visible = isSignUp,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DawakTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = strings.fullName,
                        placeholder = strings.fullName,
                        isRequired = true,
                        leadingIcon = Icons.Filled.Person,
                        isValid = nameValid,
                        showValidCheck = nameTouched || name.isNotBlank(),
                        errorMessage = if ((nameTouched || submitAttempted) && !nameValid) strings.errInvalidName else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        onFocusLost = { nameTouched = true },
                        inputTestTag = "auth_name_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    val primaryIsArabic = remember(name, language) {
                        if (name.isNotBlank()) containsArabicScript(name)
                        else language == AppLanguage.AR
                    }
                    val otherNameLabel = if (primaryIsArabic) strings.nameInEnglishLabel else strings.nameInArabicLabel
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DawakTextField(
                            value = otherLanguageName,
                            onValueChange = { otherLanguageName = it },
                            label = otherNameLabel,
                            placeholder = otherNameLabel,
                            optionalLabel = strings.optionalTag,
                            leadingIcon = Icons.Filled.Language,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            inputTestTag = "auth_other_name_input",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = strings.otherLanguageNameHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    GenderSelector(
                        selectedGender = selectedGender,
                        onGenderSelected = { selectedGender = it },
                        strings = strings,
                        isDark = isDark
                    )
                    if (submitAttempted && selectedGender == null) {
                        Text(
                            text = strings.errSelectGender,
                            color = StatusError,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            DawakTextField(
                value = identifier,
                onValueChange = {
                    identifier = it
                    if (authError != null) onClearError()
                },
                label = strings.emailOrPhone,
                placeholder = strings.phoneHintEgyptian,
                isRequired = true,
                leadingIcon = Icons.Filled.Phone,
                isValid = identifierValid,
                showValidCheck = identifierTouched || identifier.isNotBlank(),
                errorMessage = if ((identifierTouched || submitAttempted) && !identifierValid) strings.errRequiredField else null,
                enforceLtr = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                onFocusLost = { identifierTouched = true },
                inputTestTag = "auth_identifier_input",
                modifier = Modifier.fillMaxWidth()
            )

            DawakTextField(
                value = password,
                onValueChange = {
                    password = it
                    if (authError != null) onClearError()
                },
                label = strings.password,
                placeholder = "••••••••",
                isRequired = true,
                leadingIcon = Icons.Filled.Lock,
                trailingContent = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.testTag("toggle_password_visibility")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) strings.hidePassword else strings.showPassword,
                            tint = DawakBrightBlue
                        )
                    }
                },
                errorMessage = if ((passwordTouched || submitAttempted) && !passwordValid) {
                    if (isSignUp) strings.errPasswordTooShort else strings.errRequiredField
                } else null,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        submitAttempted = true
                        nameTouched = true
                        identifierTouched = true
                        passwordTouched = true
                        if (authFormValid) {
                            onClearError()
                            isSubmitting = true
                            val cleanIdentifier = com.example.data.normalizeTeamOrCustomerPhone(identifier)
                            val cleanPassword = com.example.data.normalizePasswordInput(password)
                            if (isSignUp) {
                                onRegister(
                                    name.trim(),
                                    cleanIdentifier,
                                    cleanPassword,
                                    selectedGender.orEmpty(),
                                    otherLanguageName.trim()
                                )
                            } else {
                                onLogin(cleanIdentifier, cleanPassword)
                            }
                        }
                    }
                ),
                onFocusLost = { passwordTouched = true },
                inputTestTag = "auth_password_input",
                modifier = Modifier.fillMaxWidth()
            )

            if (!authError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = authError,
                            color = StatusError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            RoyalGradientButton(
                onClick = {
                    focusManager.clearFocus()
                    submitAttempted = true
                    nameTouched = true
                    identifierTouched = true
                    passwordTouched = true
                    if (authFormValid) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClearError()
                        isSubmitting = true
                        val cleanIdentifier = com.example.data.normalizeTeamOrCustomerPhone(identifier)
                        val cleanPassword = com.example.data.normalizePasswordInput(password)
                        if (isSignUp) {
                            onRegister(
                                name.trim(),
                                cleanIdentifier,
                                cleanPassword,
                                selectedGender.orEmpty(),
                                otherLanguageName.trim()
                            )
                        } else {
                            onLogin(cleanIdentifier, cleanPassword)
                        }
                    }
                },
                enabled = authFormValid,
                isLoading = isSubmitting && authError == null,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_submit_button")
            ) {
                Text(
                    text = if (isSignUp) strings.signUp else strings.login,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSignUp) strings.alreadyHaveAccount else strings.newToDawak,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(
                    onClick = {
                        isSignUp = !isSignUp
                        onClearError()
                        isSubmitting = false
                    },
                    modifier = Modifier.testTag("auth_toggle_signup_button")
                ) {
                    Text(
                        text = if (isSignUp) strings.login else strings.signUp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun FirstLoginPasswordChangeCard(
    user: UserEntity,
    language: AppLanguage,
    authError: String?,
    isDark: Boolean,
    strings: Strings,
    onSaveNewPassword: (String, String) -> Unit,
    onLogout: () -> Unit,
    onClearError: () -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var newPasswordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var newPasswordTouched by remember { mutableStateOf(false) }
    var confirmPasswordTouched by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val displayName = remember(user.id, user.name, user.nameAr, user.nameEn, language) {
        resolveUserDisplayName(user, language)
    }

    val newPwValid = newPassword.length >= 4
    val confirmPwValid = confirmPassword.length >= 4 && confirmPassword == newPassword
    val formValid = newPwValid && confirmPwValid

    RoyalGlassCard(
        cornerRadius = 26.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = AccentTurquoise,
        elevatedSurface = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("first_login_password_change_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DawakUserAvatar(
                    user = user,
                    size = 58.dp,
                    borderWidth = 2.dp,
                    contentDescription = displayName,
                    testTagPrefix = "first_login_avatar"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = user.identifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AccentTurquoise.copy(alpha = if (isDark) 0.20f else 0.14f),
                        border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = strings.dawakTeamChip,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) AccentTurquoise else DawakPrimaryBlue,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            RoyalSectionDivider(accentColor = AccentTurquoise)

            Text(
                text = strings.firstLoginChangePasswordTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
            Text(
                text = strings.firstLoginChangePasswordSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = dawakBodyColor(isDark)
            )

            DawakTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    if (authError != null) onClearError()
                },
                label = strings.newPasswordLabel,
                placeholder = "••••••••",
                isRequired = true,
                leadingIcon = Icons.Filled.Lock,
                trailingContent = {
                    IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                        Icon(
                            imageVector = if (newPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (newPasswordVisible) strings.hidePassword else strings.showPassword,
                            tint = DawakBrightBlue
                        )
                    }
                },
                errorMessage = if ((newPasswordTouched || submitAttempted) && !newPwValid) {
                    strings.errPasswordTooShort
                } else null,
                visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                onFocusLost = { newPasswordTouched = true },
                inputTestTag = "first_login_new_password_input",
                modifier = Modifier.fillMaxWidth()
            )

            DawakTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    if (authError != null) onClearError()
                },
                label = strings.confirmNewPasswordLabel,
                placeholder = "••••••••",
                isRequired = true,
                leadingIcon = Icons.Filled.Lock,
                trailingContent = {
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (confirmPasswordVisible) strings.hidePassword else strings.showPassword,
                            tint = DawakBrightBlue
                        )
                    }
                },
                errorMessage = if ((confirmPasswordTouched || submitAttempted) && !confirmPwValid) {
                    if (confirmPassword.length < 4) strings.errPasswordTooShort else strings.errPasswordMismatch
                } else null,
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        submitAttempted = true
                        newPasswordTouched = true
                        confirmPasswordTouched = true
                        if (formValid) {
                            onSaveNewPassword(newPassword, confirmPassword)
                        }
                    }
                ),
                onFocusLost = { confirmPasswordTouched = true },
                inputTestTag = "first_login_confirm_password_input",
                modifier = Modifier.fillMaxWidth()
            )

            if (!authError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = authError,
                            color = StatusError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            RoyalGradientButton(
                onClick = {
                    focusManager.clearFocus()
                    submitAttempted = true
                    newPasswordTouched = true
                    confirmPasswordTouched = true
                    if (formValid) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSaveNewPassword(newPassword, confirmPassword)
                    }
                },
                enabled = formValid,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("first_login_save_password_button")
            ) {
                Text(
                    text = strings.saveNewPasswordButton,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }

            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("first_login_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusError)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.logout, fontWeight = FontWeight.SemiBold, color = StatusError)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileContent(
    user: UserEntity,
    language: AppLanguage,
    ordersCount: Int,
    bookingsCount: Int,
    unreadBookingsCount: Int,
    strings: Strings,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenMyBookings: () -> Unit,
    onOpenTeamMemberSheet: (TeamMember) -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val addresses = remember(user.savedAddresses) {
        user.savedAddresses.lines().map { it.trim() }.filter { it.isNotBlank() }
    }
    val primaryAddress = addresses.firstOrNull()
    val displayName = remember(user.id, user.name, user.nameAr, user.nameEn, language) {
        resolveUserDisplayName(user, language)
    }
    val teamMember = remember(user.id, user.role, user.identifier, user.name) {
        findTeamMemberForUser(user)
    }

    // Clean Profile Details Card: photo/avatar, full name, phone number, saved address
    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = if (teamMember != null) TeamRingTurquoise else AccentGold,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_details_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (teamMember != null) {
                    TeamMemberSpecialProfileAvatar(
                        member = teamMember,
                        size = 86.dp,
                        borderWidth = 3.2.dp,
                        contentDescription = displayName,
                        testTagPrefix = "account_header_avatar",
                        onClick = { onOpenTeamMemberSheet(teamMember) }
                    )
                } else {
                    DawakUserAvatar(
                        user = user,
                        size = 68.dp,
                        borderWidth = 2.5.dp,
                        contentDescription = displayName,
                        testTagPrefix = "account_header_avatar"
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        if (teamMember != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) TeamRingTurquoise.copy(alpha = 0.18f) else TeamRingTurquoise.copy(alpha = 0.13f),
                                border = BorderStroke(1.2.dp, TeamRingTurquoise.copy(alpha = if (isDark) 0.78f else 0.72f)),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) {
                                        onOpenTeamMemberSheet(teamMember)
                                    }
                                    .testTag("dawak_team_member_chip")
                            ) {
                                Text(
                                    text = strings.dawakTeamChip,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) TeamRingTurquoise else DawakPrimaryBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (teamMember != null) {
                        Text(
                            text = teamMember.roleShort(language),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) TeamRingTurquoise else DawakPrimaryBlue,
                            modifier = Modifier.testTag("team_member_role_short")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = DawakBrightBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = user.identifier,
                            style = MaterialTheme.typography.bodyMedium,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = DawakBrightBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${strings.genderLabel}: ${if (user.gender == "male") strings.male else if (user.gender == "female") strings.female else "—"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }

                    if (teamMember != null) {
                        if (user.role == "owner") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                            ) {
                                RoyalStatusBadge(
                                    label = strings.ownerPortal,
                                    color = AccentGold
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isDark) TeamRingTurquoise.copy(alpha = 0.16f) else TeamRingTurquoise.copy(alpha = 0.11f),
                                    border = BorderStroke(1.dp, TeamRingTurquoise.copy(alpha = 0.70f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button) {
                                            onOpenTeamMemberSheet(teamMember)
                                        }
                                        .testTag("owner_dawak_team_badge")
                                ) {
                                    Text(
                                        text = strings.dawakTeamChip,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) TeamRingTurquoise else DawakPrimaryBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        RoyalStatusBadge(
                            label = if (user.role == "owner") strings.ownerPortal else strings.customerPortal,
                            color = if (user.role == "owner") AccentGold else DawakBrightBlue
                        )
                    }
                }
            }

            RoyalSectionDivider(accentColor = if (teamMember != null) TeamRingTurquoise else AccentGold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = strings.deliveryAddress,
                    tint = if (primaryAddress != null) AccentTurquoise else dawakSecondaryTextColor(isDark),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.deliveryAddress,
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    Text(
                        text = primaryAddress ?: strings.noAddressAddedYet,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (primaryAddress != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (primaryAddress != null) dawakBodyColor(isDark) else dawakSecondaryTextColor(isDark),
                        modifier = Modifier.testTag("profile_details_address_text")
                    )
                    if (addresses.size > 1) {
                        Text(
                            text = "+${addresses.size - 1} ${strings.savedAddresses}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) AccentTurquoise else DawakPrimaryBlue
                        )
                    }
                }
            }
        }
    }

    // One clear "Edit" button directly under the details card
    RoyalGradientButton(
        onClick = onEditProfile,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(vertical = 13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("edit_profile_button")
    ) {
        Icon(Icons.Filled.Edit, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.editProfileAction, fontWeight = FontWeight.Bold, color = DawakWhite)
    }

    if (user.role == "owner") {
        RoyalGradientButton(
            onClick = onOpenOwnerDashboard,
            cornerRadius = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_owner_dashboard_button")
        ) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = AccentGold)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.ownerDashboard, fontWeight = FontWeight.Bold, color = DawakWhite)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RoyalGlassCard(
            cornerRadius = 18.dp,
            accentColor = AccentSkyLightTop,
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "$ordersCount",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) AccentSkyLightTop else DawakPrimaryBlue
                )
                Text(
                    text = strings.orderHistory,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }
        }
        RoyalGlassCard(
            cornerRadius = 18.dp,
            isHighlighted = unreadBookingsCount > 0,
            accentColor = AccentTurquoise,
            onClick = onOpenMyBookings,
            modifier = Modifier
                .weight(1f)
                .testTag("account_my_bookings_card")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$bookingsCount",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) AccentTurquoise else Healthcare3DPalette.NursingBottom
                    )
                    if (unreadBookingsCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = StatusError
                        ) {
                            Text(
                                text = "$unreadBookingsCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DawakWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = strings.myBookings,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }
        }
    }

    if (user.role != "owner") {
        OutlinedButton(
            onClick = onOpenMyBookings,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 50.dp)
                .testTag("account_open_my_bookings_button")
        ) {
            Text(strings.myBookings, fontWeight = FontWeight.Bold)
            if (unreadBookingsCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = CircleShape, color = StatusError) {
                    Text(
                        text = "$unreadBookingsCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    OutlinedButton(
        onClick = onLogout,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .testTag("logout_button")
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusError)
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.logout, fontWeight = FontWeight.SemiBold, color = StatusError)
    }
}

@Composable
private fun EditProfileContent(
    user: UserEntity,
    language: AppLanguage,
    strings: Strings,
    onSaveCroppedPhoto: (Bitmap, Float, Float, Float, Float, (Boolean) -> Unit) -> Unit,
    onDeletePhoto: () -> Unit,
    onSaveAvatar: (String) -> Unit,
    onRestoreDefaultAvatar: () -> Unit,
    onUsePersonalPhoto: () -> Unit,
    onSaveProfileDetails: (name: String, orderedAddresses: List<String>, gender: String, otherLanguageName: String?) -> Unit,
    onCancelEdit: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val teamMember = remember(user.id, user.role, user.identifier, user.name) {
        findTeamMemberForUser(user)
    }
    val initialDisplayName = remember(user.id, user.name, user.nameAr, user.nameEn, language) {
        resolveUserDisplayName(user, language)
    }
    var nameDraft by remember(user.id, user.name, user.nameAr, user.nameEn, language) {
        mutableStateOf(initialDisplayName)
    }
    val initialOtherLangName = remember(user.id, user.name, user.nameAr, user.nameEn, language) {
        val primaryArabic = if (initialDisplayName.isNotBlank()) containsArabicScript(initialDisplayName) else language == AppLanguage.AR
        val arField = user.nameAr.trim().ifBlank {
            user.name.trim().takeIf { it.isNotBlank() && containsArabicScript(it) }.orEmpty()
        }
        val enField = user.nameEn.trim().ifBlank {
            user.name.trim().takeIf { it.isNotBlank() && !containsArabicScript(it) }.orEmpty()
        }
        if (primaryArabic) enField else arField
    }
    var otherLanguageNameDraft by remember(user.id, user.name, user.nameAr, user.nameEn, language) {
        mutableStateOf(initialOtherLangName)
    }
    var genderDraft by remember(user.gender) { mutableStateOf(user.gender.ifBlank { "male" }) }
    val addressList = remember(user.id, user.savedAddresses) {
        mutableStateListOf<String>().apply {
            addAll(user.savedAddresses.lines().map { it.trim() }.filter { it.isNotBlank() })
        }
    }
    var defaultIdx by remember(user.id, user.savedAddresses) { mutableIntStateOf(0) }
    var addressInput by remember { mutableStateOf("") }
    var editingAddressIndex by remember { mutableIntStateOf(-1) }

    var nameTouched by remember { mutableStateOf(false) }
    val nameValid = nameDraft.trim().length >= 2

    // 1. Photo / 8 Avatars + Crop + Save + Delete (locked/hidden for team members — managed from TEAM_MEMBERS)
    if (teamMember == null) {
        AvatarPickerSection(
            user = user,
            strings = strings,
            onSaveCroppedPhoto = onSaveCroppedPhoto,
            onDeletePhoto = onDeletePhoto,
            onSaveAvatar = onSaveAvatar,
            onRestoreDefaultAvatar = onRestoreDefaultAvatar,
            onUsePersonalPhoto = onUsePersonalPhoto
        )
    }

    // 2. Full Name & Multi-Address Delivery Card
    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = true,
        accentColor = AccentPurpleTop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_profile_details_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.editProfileTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
            RoyalSectionDivider(accentColor = AccentPurpleTop)

            DawakTextField(
                value = nameDraft,
                onValueChange = { nameDraft = it },
                label = strings.fullName,
                placeholder = strings.fullName,
                isRequired = true,
                leadingIcon = Icons.Filled.Person,
                isValid = nameValid,
                showValidCheck = nameTouched || nameDraft.isNotBlank(),
                errorMessage = if (nameTouched && !nameValid) strings.errInvalidName else null,
                onFocusLost = { nameTouched = true },
                inputTestTag = "edit_profile_name_input",
                modifier = Modifier.fillMaxWidth()
            )

            if (teamMember == null) {
                val primaryIsArabic = remember(nameDraft, language) {
                    if (nameDraft.isNotBlank()) containsArabicScript(nameDraft)
                    else language == AppLanguage.AR
                }
                val otherNameLabel = if (primaryIsArabic) strings.nameInEnglishLabel else strings.nameInArabicLabel
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DawakTextField(
                        value = otherLanguageNameDraft,
                        onValueChange = { otherLanguageNameDraft = it },
                        label = otherNameLabel,
                        placeholder = otherNameLabel,
                        optionalLabel = strings.optionalTag,
                        leadingIcon = Icons.Filled.Language,
                        inputTestTag = "edit_profile_other_name_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.otherLanguageNameHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                GenderSelector(
                    selectedGender = genderDraft,
                    onGenderSelected = { genderDraft = it },
                    strings = strings,
                    isDark = isDark
                )
            }

            Text(
                text = strings.deliveryAddressesTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )

            if (addressList.isEmpty()) {
                Text(
                    text = strings.noAddressAddedYet,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            } else {
                addressList.forEachIndexed { idx, addr ->
                    val isDefault = idx == defaultIdx.coerceIn(0, (addressList.size - 1).coerceAtLeast(0))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDefault) {
                            (if (isDark) DawakBrightBlue.copy(alpha = 0.16f) else DawakBrightBlue.copy(alpha = 0.08f))
                        } else {
                            (if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else AccentPurpleTop.copy(alpha = 0.06f))
                        },
                        border = BorderStroke(
                            width = if (isDefault) 1.5.dp else 1.dp,
                            color = if (isDefault) DawakBrightBlue.copy(alpha = 0.65f) else AccentPurpleTop.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isDefault,
                                onClick = { defaultIdx = idx },
                                colors = RadioButtonDefaults.colors(selectedColor = DawakBrightBlue),
                                modifier = Modifier.testTag("set_default_address_$idx")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = addr,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Normal,
                                    color = dawakBodyColor(isDark)
                                )
                                if (isDefault) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = AccentGold,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = strings.defaultAddressBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isDark) AccentGold else DawakPrimaryBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingAddressIndex = idx
                                    addressInput = addr
                                },
                                modifier = Modifier.testTag("edit_address_$idx")
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = strings.editAddress,
                                    tint = DawakBrightBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    addressList.removeAt(idx)
                                    if (editingAddressIndex == idx) {
                                        editingAddressIndex = -1
                                        addressInput = ""
                                    } else if (editingAddressIndex > idx) {
                                        editingAddressIndex--
                                    }
                                    defaultIdx = when {
                                        addressList.isEmpty() -> 0
                                        defaultIdx == idx -> 0
                                        defaultIdx > idx -> defaultIdx - 1
                                        else -> defaultIdx
                                    }
                                },
                                modifier = Modifier.testTag("delete_address_$idx")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = StatusError,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DawakTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    label = if (editingAddressIndex >= 0) strings.editAddress else strings.addAddress,
                    placeholder = strings.newAddressHint,
                    optionalLabel = strings.optionalTag,
                    leadingIcon = Icons.Filled.LocationOn,
                    singleLine = true,
                    inputTestTag = "edit_profile_address_input",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val trimmed = addressInput.trim()
                        if (trimmed.isNotBlank()) {
                            if (editingAddressIndex in addressList.indices) {
                                addressList[editingAddressIndex] = trimmed
                                editingAddressIndex = -1
                            } else if (!addressList.contains(trimmed)) {
                                addressList.add(trimmed)
                            }
                            addressInput = ""
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                        .testTag("save_address_entry_button")
                ) {
                    Icon(
                        imageVector = if (editingAddressIndex >= 0) Icons.Filled.Check else Icons.Filled.AddLocationAlt,
                        contentDescription = if (editingAddressIndex >= 0) strings.save else strings.addAddress,
                        tint = AccentPurpleTop
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelEdit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_edit_profile_button")
                ) {
                    Text(strings.cancel, fontWeight = FontWeight.SemiBold)
                }
                RoyalGradientButton(
                    onClick = {
                        val working = addressList.toMutableList()
                        val pendingAddr = addressInput.trim()
                        if (pendingAddr.isNotBlank()) {
                            if (editingAddressIndex in working.indices) {
                                working[editingAddressIndex] = pendingAddr
                            } else if (!working.contains(pendingAddr)) {
                                working.add(pendingAddr)
                            }
                        }
                        val safeDefault = defaultIdx.coerceIn(0, (working.size - 1).coerceAtLeast(0))
                        val ordered = if (working.size > 1 && safeDefault > 0) {
                            listOf(working[safeDefault]) + working.filterIndexed { i, _ -> i != safeDefault }
                        } else {
                            working
                        }
                        onSaveProfileDetails(
                            nameDraft.trim().ifBlank { user.name },
                            ordered,
                            genderDraft,
                            if (teamMember == null) otherLanguageNameDraft.trim() else null
                        )
                    },
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1.3f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("save_profile_changes_button")
                ) {
                    Text(strings.saveChanges, fontWeight = FontWeight.Bold, color = DawakWhite)
                }
            }
        }
    }
}

@Composable
private fun SettingsAndAboutCard(
    themeMode: ThemeMode,
    language: AppLanguage,
    strings: Strings,
    onCycleTheme: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AccentGold.copy(alpha = if (isDark) 0.22f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy
    )

    RoyalGlassCard(
        cornerRadius = 22.dp,
        accentColor = AccentGold,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DawakHorizontalLogo(
                    height = 46.dp,
                    cornerRadius = 14.dp,
                    contentDescription = "${strings.pharmacyName} — ${strings.tagline}"
                )
                Spacer(modifier = Modifier.height(8.dp))
                RoyalStatusBadge(
                    label = strings.appVersionLabel,
                    color = AccentGold
                )
            }

            RoyalSectionDivider(accentColor = AccentGold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon3DBadge(
                        icon = when (themeMode) {
                            ThemeMode.LIGHT -> Icons.Filled.LightMode
                            ThemeMode.DARK -> Icons.Filled.DarkMode
                            ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                        },
                        topColor = Healthcare3DPalette.AccountTop,
                        bottomColor = Healthcare3DPalette.AccountBottom,
                        size = 36.dp,
                        iconSize = 18.dp,
                        cornerRadius = 11.dp,
                        goldAccent = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.appearanceSettings,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark)
                    )
                }
                FilterChip(
                    selected = true,
                    onClick = onCycleTheme,
                    colors = chipColors,
                    label = {
                        Text(
                            when (themeMode) {
                                ThemeMode.LIGHT -> strings.themeLight
                                ThemeMode.DARK -> strings.themeDark
                                ThemeMode.SYSTEM -> strings.themeSystem
                            }
                        )
                    }
                )
            }

            RoyalSectionDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon3DBadge(
                        icon = Icons.Filled.Language,
                        topColor = Healthcare3DPalette.OrdersTop,
                        bottomColor = Healthcare3DPalette.OrdersBottom,
                        size = 36.dp,
                        iconSize = 18.dp,
                        cornerRadius = 11.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark)
                    )
                }
                FilterChip(
                    selected = true,
                    onClick = onToggleLanguage,
                    colors = chipColors,
                    modifier = Modifier.testTag("account_language_toggle"),
                    label = {
                        Text(if (language == AppLanguage.AR) "English" else "العربية")
                    }
                )
            }

            RoyalSectionDivider(accentColor = AccentGold)

            Row(verticalAlignment = Alignment.Top) {
                Icon3DBadge(
                    icon = Icons.Filled.Info,
                    topColor = Healthcare3DPalette.AccountTop,
                    bottomColor = Healthcare3DPalette.AccountBottom,
                    size = 34.dp,
                    iconSize = 17.dp,
                    cornerRadius = 10.dp,
                    goldAccent = true
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.aboutAppTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.aboutAppBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakBodyColor(isDark)
                    )
                }
            }
        }
    }
}

@Composable
private fun GenderSelector(
    selectedGender: String?,
    onGenderSelected: (String) -> Unit,
    strings: Strings,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.genderLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = dawakHeadingColor(isDark)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isMale = selectedGender == "male"
            val isFemale = selectedGender == "female"

            Surface(
                onClick = { onGenderSelected("male") },
                shape = RoundedCornerShape(14.dp),
                color = if (isMale) DawakBrightBlue.copy(alpha = if (isDark) 0.32f else 0.20f) else if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.8f),
                border = BorderStroke(
                    width = if (isMale) 2.dp else 1.dp,
                    color = if (isMale) DawakBrightBlue else DawakBrightBlue.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("gender_option_male")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.male,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isMale) FontWeight.Bold else FontWeight.Medium,
                        color = if (isMale) (if (isDark) DawakWhite else DawakPrimaryBlue) else dawakHeadingColor(isDark)
                    )
                }
            }

            Surface(
                onClick = { onGenderSelected("female") },
                shape = RoundedCornerShape(14.dp),
                color = if (isFemale) AccentGold.copy(alpha = if (isDark) 0.32f else 0.20f) else if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.8f),
                border = BorderStroke(
                    width = if (isFemale) 2.dp else 1.dp,
                    color = if (isFemale) AccentGold else AccentGold.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("gender_option_female")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.female,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isFemale) FontWeight.Bold else FontWeight.Medium,
                        color = if (isFemale) (if (isDark) DawakWhite else AccentGoldDeep) else dawakHeadingColor(isDark)
                    )
                }
            }
        }
    }
}

@Composable
fun MissingGenderDialog(
    strings: Strings,
    isDark: Boolean,
    onGenderSelected: (String) -> Unit
) {
    var missingGenderSelected by remember { mutableStateOf<String?>(null) }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = { },
        properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            isHighlighted = true,
            accentColor = AccentGold,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.missingGenderDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.missingGenderDialogDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakBodyColor(isDark),
                    textAlign = TextAlign.Center
                )
                GenderSelector(
                    selectedGender = missingGenderSelected,
                    onGenderSelected = { missingGenderSelected = it },
                    strings = strings,
                    isDark = isDark
                )
                RoyalGradientButton(
                    onClick = {
                        if (missingGenderSelected != null) {
                            onGenderSelected(missingGenderSelected!!)
                        }
                    },
                    enabled = missingGenderSelected != null,
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold, color = DawakWhite)
                }
            }
        }
    }
}

