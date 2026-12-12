package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.StatusError
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserEntity
import com.example.data.preferences.WellnessNotificationSettings
import com.example.i18n.Strings
import com.example.ui.screens.OWNER_TAB_BOOKINGS
import com.example.ui.screens.OWNER_TAB_CHATS
import com.example.ui.screens.OWNER_TAB_OVERVIEW
import com.example.ui.screens.OWNER_TAB_PROMOTIONS
import com.example.ui.screens.MyHealthSectionTab
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor


@Composable
fun DawakDrawerSheetContent(
    drawerState: DrawerState,
    currentUser: UserEntity?,
    ownerUser: UserEntity? = null,
    isOwnerDashboardActive: Boolean,
    pendingOwnerBookingCount: Int = 0,
    unreadCustomerBookingCount: Int = 0,
    unreadPharmacistChatCount: Int = 0,
    myHealthDueCount: Int = 0,
    myHealthRefillCount: Int = 0,
    favoriteMedicinesCount: Int = 0,
    themeMode: ThemeMode,
    language: AppLanguage,
    seniorModeEnabled: Boolean = false,
    medicationRemindersEnabled: Boolean = true,
    wellnessNotificationSettings: WellnessNotificationSettings = WellnessNotificationSettings(),
    strings: Strings,
    onOpenAccount: () -> Unit,
    onOpenMyBookings: () -> Unit,
    onOpenMyMedicines: () -> Unit = {},
    onOpenOwnerDashboard: (initialTab: Int) -> Unit,
    onOpenAbout: () -> Unit = {},
    onOpenBehindDawak: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenEmergency: () -> Unit,
    sehhatyExpanded: Boolean = false,
    onToggleSehhatyExpanded: () -> Unit = {},
    onOpenMyHealthSection: (MyHealthSectionTab) -> Unit = {},
    onOpenFirstAid: () -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onToggleSeniorMode: (Boolean) -> Unit = {},
    onToggleMedicationReminders: (Boolean) -> Unit = {},
    onToggleDailyTip: (Boolean) -> Unit = {},
    onUpdateDailyTipTime: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    onToggleWaterReminder: (Boolean) -> Unit = {},
    onUpdateWaterWindow: (startHour: Int, endHour: Int) -> Unit = { _, _ -> },
    onOpenTerms: () -> Unit = {},
    onOpenUserGuide: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onLogout: () -> Unit,
    activeStaff: com.example.data.staff.StaffMember? = null
) {
    val context = LocalContext.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val isOwner = currentUser?.role == "owner"
    val hasDashboardAccess = isOwner || activeStaff != null
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemInDark
    }

    var contactExpanded by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val isDrawerVisible = drawerState.targetValue == DrawerValue.Open || drawerState.currentValue == DrawerValue.Open

    val panelShape = RoundedCornerShape(DawakTokens.RadiusDialog)
    val panelBackgroundColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkDrawerSurface
        else -> DawakTokens.LightDrawerSurface
    }
    val panelBorderColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerTonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxWidth(if (seniorMode) 0.92f else 0.86f)
            .widthIn(max = if (seniorMode) 420.dp else 360.dp)
            .fillMaxHeight()
            .testTag("dawak_navigation_drawer")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(panelShape)
                    .background(panelBackgroundColor)
                    .border(width = if (seniorMode) 2.dp else 1.dp, color = panelBorderColor, shape = panelShape)
            ) {
                // Soft inner top highlight line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            if (isDark) DawakSkyBlue.copy(alpha = 0.28f) else DawakWhite
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    val heroAnim = rememberStaggeredEntrance(isDrawerVisible, 0, reducedMotion)
                    DrawerHeroAccountCard(
                        currentUser = currentUser,
                        isDark = isDark,
                        strings = strings,
                        entranceAlpha = heroAnim.first,
                        entranceTranslationY = heroAnim.second,
                        onOpenAccount = onOpenAccount
                    )

                    if (!isOwner && currentUser != null) {
                        val bookingsAnim = rememberStaggeredEntrance(isDrawerVisible, 1, reducedMotion)
                        DrawerSolidGroupCard(
                            isDark = isDark,
                            entranceAlpha = bookingsAnim.first,
                            entranceTranslationY = bookingsAnim.second
                        ) {
                            DrawerInteractiveRow(
                                title = strings.myBookings,
                                isDark = isDark,
                                icon = Icons.Filled.EventNote,
                                topColor = Drawer3DTokens.EmeraldTop,
                                bottomColor = Drawer3DTokens.EmeraldBottom,
                                badgeCount = unreadCustomerBookingCount,
                                onClick = onOpenMyBookings,
                                modifier = Modifier.testTag("drawer_my_bookings")
                            )
                        }
                    }

                    val emergencyAnim = rememberStaggeredEntrance(isDrawerVisible, 1, reducedMotion)
                    DrawerSolidGroupCard(
                        isDark = isDark,
                        entranceAlpha = emergencyAnim.first,
                        entranceTranslationY = emergencyAnim.second
                    ) {
                        EmergencyMenuItemRow(
                            title = strings.emergencyMenu,
                            isDark = isDark,
                            onClick = onOpenEmergency,
                            modifier = Modifier.testTag("drawer_item_emergency")
                        )
                    }

                    val healthLabelAnim = rememberStaggeredEntrance(isDrawerVisible, 2, reducedMotion)
                    DrawerSectionTitle(
                        title = strings.myHealthGroupTitle,
                        isDark = isDark,
                        entranceAlpha = healthLabelAnim.first,
                        entranceTranslationY = healthLabelAnim.second
                    )

                    val sehhatyCardAnim = rememberStaggeredEntrance(isDrawerVisible, 2, reducedMotion)
                    DrawerSolidGroupCard(
                        isDark = isDark,
                        entranceAlpha = sehhatyCardAnim.first,
                        entranceTranslationY = sehhatyCardAnim.second
                    ) {
                        DrawerInteractiveRow(
                            title = strings.myHealthTitle,
                            isDark = isDark,
                            icon = Icons.Filled.Favorite,
                            topColor = Drawer3DTokens.IndigoTop,
                            bottomColor = Drawer3DTokens.IndigoBottom,
                            badgeCount = if (sehhatyExpanded) 0 else myHealthDueCount + myHealthRefillCount,
                            onClick = onToggleSehhatyExpanded,
                            trailing = {
                                DrawerChevronIndicator(expanded = sehhatyExpanded, isDark = isDark)
                            },
                            modifier = Modifier.testTag("drawer_my_health_hub")
                        )

                        DrawerSehhatyExpansionCard(
                            visible = sehhatyExpanded,
                            isDark = isDark,
                            strings = strings,
                            currentUser = currentUser,
                            myHealthDueCount = myHealthDueCount,
                            myHealthRefillCount = myHealthRefillCount,
                            onOpenMyHealthSection = onOpenMyHealthSection
                        )
                    }

                    val myMedicinesCardAnim = rememberStaggeredEntrance(isDrawerVisible, 2, reducedMotion)
                    DrawerSolidGroupCard(
                        isDark = isDark,
                        entranceAlpha = myMedicinesCardAnim.first,
                        entranceTranslationY = myMedicinesCardAnim.second
                    ) {
                        DrawerInteractiveRow(
                            title = strings.myMedicinesMenu,
                            subtitle = strings.myMedicinesSubtitle,
                            isDark = isDark,
                            icon = Icons.Filled.Medication,
                            topColor = Drawer3DTokens.CalmTealTop,
                            bottomColor = Drawer3DTokens.CalmTealBottom,
                            badgeCount = favoriteMedicinesCount,
                            badgeColor = Drawer3DTokens.CalmTealBottom,
                            onClick = onOpenMyMedicines,
                            modifier = Modifier.testTag("drawer_item_my_medicines")
                        )
                    }

                    val firstAidCardAnim = rememberStaggeredEntrance(isDrawerVisible, 2, reducedMotion)
                    DrawerSolidGroupCard(
                        isDark = isDark,
                        entranceAlpha = firstAidCardAnim.first,
                        entranceTranslationY = firstAidCardAnim.second
                    ) {
                        DrawerInteractiveRow(
                            title = strings.firstAidMenu,
                            subtitle = strings.firstAidSubtitle,
                            isDark = isDark,
                            icon = Icons.Filled.MedicalServices,
                            topColor = Drawer3DTokens.FreshGreenTop,
                            bottomColor = Drawer3DTokens.FreshGreenBottom,
                            onClick = onOpenFirstAid,
                            modifier = Modifier.testTag("drawer_item_first_aid")
                        )
                    }

                    val appLabelAnim = rememberStaggeredEntrance(isDrawerVisible, 3, reducedMotion)
                    DrawerSectionTitle(
                        title = strings.drawerAppGroup,
                        isDark = isDark,
                        entranceAlpha = appLabelAnim.first,
                        entranceTranslationY = appLabelAnim.second
                    )

                    val appCardAnim = rememberStaggeredEntrance(isDrawerVisible, 3, reducedMotion)
                    DrawerSolidGroupCard(
                        isDark = isDark,
                        entranceAlpha = appCardAnim.first,
                        entranceTranslationY = appCardAnim.second
                    ) {
                        DrawerInteractiveRow(
                            title = strings.drawerSettingsTitle,
                            subtitle = strings.drawerSettingsSubtitle,
                            isDark = isDark,
                            icon = Icons.Filled.Settings,
                            topColor = DawakBrightBlue,
                            bottomColor = AccentTurquoise,
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("drawer_item_settings")
                        )

                        DrawerGroupDivider(isDark = isDark)

                        DrawerInteractiveRow(
                            title = strings.drawerAppearanceTitle,
                            subtitle = strings.drawerAppearanceSubtitle,
                            isDark = isDark,
                            glyph = DrawerSquircleGlyph.MOON_SUN,
                            topColor = Drawer3DTokens.IndigoTop,
                            bottomColor = AccentGold,
                            goldAccent = true,
                            onClick = onOpenAppearance,
                            modifier = Modifier.testTag("drawer_item_appearance")
                        )
                    }

                    val helpLabelAnim = rememberStaggeredEntrance(isDrawerVisible, 4, reducedMotion)
                    DrawerSectionTitle(
                        title = strings.helpAndInfoGroup,
                        isDark = isDark,
                        entranceAlpha = helpLabelAnim.first,
                        entranceTranslationY = helpLabelAnim.second
                    )

                    val helpCardAnim = rememberStaggeredEntrance(isDrawerVisible, 5, reducedMotion)
                    DrawerSolidGroupCard(
                        isDark = isDark,
                        entranceAlpha = helpCardAnim.first,
                        entranceTranslationY = helpCardAnim.second
                    ) {


                        DrawerInteractiveRow(
                            title = strings.behindDawakMenu,
                            isDark = isDark,
                            glyph = DrawerSquircleGlyph.GLASS_CAPSULE,
                            topColor = AccentGold,
                            bottomColor = AccentTurquoise,
                            goldAccent = true,
                            onClick = onOpenBehindDawak,
                            modifier = Modifier.testTag("drawer_item_behind_dawak")
                        )

                        DrawerGroupDivider(isDark = isDark)

                        DrawerInteractiveRow(
                            title = strings.contactUs,
                            isDark = isDark,
                            icon = Icons.Filled.Phone,
                            topColor = Drawer3DTokens.FreshGreenTop,
                            bottomColor = Drawer3DTokens.FreshGreenBottom,
                            onClick = { contactExpanded = !contactExpanded },
                            trailing = {
                                DrawerChevronIndicator(expanded = contactExpanded, isDark = isDark)
                            },
                            modifier = Modifier.testTag("drawer_item_contact")
                        )

                        DrawerContactExpansionCard(
                            visible = contactExpanded,
                            isDark = isDark,
                            language = language,
                            strings = strings,
                            context = context,
                            ownerUser = ownerUser
                        )

                        DrawerGroupDivider(isDark = isDark)

                        DrawerInteractiveRow(
                            title = strings.privacyPolicy,
                            isDark = isDark,
                            glyph = DrawerSquircleGlyph.SHIELD_LOCK,
                            topColor = Drawer3DTokens.VioletBlueTop,
                            bottomColor = Drawer3DTokens.VioletBlueBottom,
                            onClick = onOpenPrivacy,
                            modifier = Modifier.testTag("drawer_item_privacy_policy")
                        )

                        DrawerGroupDivider(isDark = isDark)

                        DrawerInteractiveRow(
                            title = strings.termsAndConditions,
                            isDark = isDark,
                            icon = Icons.Filled.Description,
                            topColor = DawakBrightBlue,
                            bottomColor = AccentTurquoise,
                            onClick = onOpenTerms,
                            modifier = Modifier.testTag("drawer_item_terms")
                        )

                        DrawerGroupDivider(isDark = isDark)

                        DrawerInteractiveRow(
                            title = strings.userGuide,
                            isDark = isDark,
                            icon = Icons.Filled.MenuBook,
                            topColor = AccentGold,
                            bottomColor = Drawer3DTokens.EmeraldBottom,
                            onClick = onOpenUserGuide,
                            modifier = Modifier.testTag("drawer_item_user_guide")
                        )
                    }

                    if (hasDashboardAccess) {
                        var managementExpanded by remember { mutableStateOf(false) }
                        val toolsLabelAnim = rememberStaggeredEntrance(isDrawerVisible, 6, reducedMotion)
                        DrawerSectionTitle(
                            title = strings.pharmacistToolsGroup,
                            isDark = isDark,
                            entranceAlpha = toolsLabelAnim.first,
                            entranceTranslationY = toolsLabelAnim.second
                        )

                        val toolsCardAnim = rememberStaggeredEntrance(isDrawerVisible, 7, reducedMotion)
                        DrawerSolidGroupCard(
                            isDark = isDark,
                            entranceAlpha = toolsCardAnim.first,
                            entranceTranslationY = toolsCardAnim.second
                        ) {
                            val totalPendingTools = (if (isOwner || activeStaff?.perms?.services == true) pendingOwnerBookingCount else 0) +
                                (if (isOwner || activeStaff?.perms?.chatView == true) unreadPharmacistChatCount else 0)
                            DrawerInteractiveRow(
                                title = strings.drawerManagementTitle,
                                isDark = isDark,
                                glyph = DrawerSquircleGlyph.GLASS_CAPSULE,
                                topColor = Drawer3DTokens.IndigoTop,
                                bottomColor = Drawer3DTokens.IndigoBottom,
                                badgeCount = if (managementExpanded) 0 else totalPendingTools,
                                onClick = { managementExpanded = !managementExpanded },
                                trailing = {
                                    DrawerChevronIndicator(expanded = managementExpanded, isDark = isDark)
                                },
                                modifier = Modifier.testTag("drawer_management_hub")
                            )

                            DrawerManagementExpansionCard(
                                visible = managementExpanded,
                                isDark = isDark,
                                strings = strings,
                                isOwnerDashboardActive = isOwnerDashboardActive,
                                pendingOwnerBookingCount = pendingOwnerBookingCount,
                                unreadPharmacistChatCount = unreadPharmacistChatCount,
                                onOpenOwnerDashboard = onOpenOwnerDashboard,
                                activeStaff = activeStaff
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f, fill = false))

                    if (currentUser != null || activeStaff != null) {
                        val logoutAnim = rememberStaggeredEntrance(isDrawerVisible, 8, reducedMotion)
                        DrawerSolidGroupCard(
                            isDark = isDark,
                            entranceAlpha = logoutAnim.first,
                            entranceTranslationY = logoutAnim.second
                        ) {
                            DrawerInteractiveRow(
                                title = strings.logout,
                                isDark = isDark,
                                icon = Icons.AutoMirrored.Filled.Logout,
                                topColor = Drawer3DTokens.SoftRedTop,
                                bottomColor = Drawer3DTokens.SoftRedBottom,
                                dangerStyle = true,
                                onClick = onLogout,
                                modifier = Modifier.testTag("drawer_logout_button")
                            )
                        }
                    }

                    val footerAnim = rememberStaggeredEntrance(isDrawerVisible, 9, reducedMotion)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp)
                            .graphicsLayer {
                                alpha = footerAnim.first
                                translationY = footerAnim.second
                            }
                    ) {
                        RoyalSectionDivider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "دواك | DAWAK",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = dawakSubheadingColor(isDark),
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = strings.appVersionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
    }
}
}


