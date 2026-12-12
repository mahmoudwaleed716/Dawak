package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.ui.screens.OWNER_TAB_BOOKINGS
import com.example.ui.screens.OWNER_TAB_CHATS
import com.example.ui.screens.OWNER_TAB_OVERVIEW
import com.example.ui.screens.OWNER_TAB_PROMOTIONS
import com.example.ui.screens.OWNER_TAB_STAFF
import com.example.ui.theme.DawakDarkNavy

@Composable
fun DrawerManagementExpansionCard(
    visible: Boolean,
    isDark: Boolean,
    strings: Strings,
    isOwnerDashboardActive: Boolean,
    pendingOwnerBookingCount: Int,
    unreadPharmacistChatCount: Int,
    onOpenOwnerDashboard: (initialTab: Int) -> Unit,
    activeStaff: com.example.data.staff.StaffMember? = null
) {
    val isOwner = activeStaff == null
    val canBookings = isOwner || activeStaff?.perms?.services == true
    val canChats = isOwner || activeStaff?.perms?.chatView == true
    val canPromotions = isOwner || activeStaff?.perms?.offers == true

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
    ) {
        val innerBg = if (isDark) DawakDarkNavy.copy(alpha = 0.72f) else Color(0xFFF0F9FF)
        val innerBorder = Drawer3DTokens.IndigoTop.copy(alpha = if (isDark) 0.36f else 0.28f)

        Surface(
            shape = RoundedCornerShape(15.dp),
            color = innerBg,
            border = BorderStroke(1.dp, innerBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DrawerInteractiveRow(
                    title = strings.ownerDashboard,
                    isDark = isDark,
                    icon = Icons.Filled.BarChart,
                    topColor = Drawer3DTokens.IndigoTop,
                    bottomColor = Drawer3DTokens.IndigoBottom,
                    goldAccent = true,
                    selected = isOwnerDashboardActive,
                    onClick = { onOpenOwnerDashboard(OWNER_TAB_OVERVIEW) },
                    modifier = Modifier.testTag("drawer_owner_dashboard")
                )

                if (canBookings) {
                    DrawerGroupDivider(isDark = isDark)
                    DrawerInteractiveRow(
                        title = strings.bookingRequestsTab,
                        isDark = isDark,
                        icon = Icons.Filled.EventNote,
                        topColor = Drawer3DTokens.TealTop,
                        bottomColor = Drawer3DTokens.TealBottom,
                        badgeCount = pendingOwnerBookingCount,
                        onClick = { onOpenOwnerDashboard(OWNER_TAB_BOOKINGS) },
                        modifier = Modifier.testTag("drawer_owner_bookings")
                    )
                }

                if (canChats) {
                    DrawerGroupDivider(isDark = isDark)
                    DrawerInteractiveRow(
                        title = strings.chatPatientChatsTitle,
                        isDark = isDark,
                        icon = Icons.AutoMirrored.Filled.Chat,
                        topColor = Drawer3DTokens.VioletBlueTop,
                        bottomColor = Drawer3DTokens.VioletBlueBottom,
                        badgeCount = unreadPharmacistChatCount,
                        onClick = { onOpenOwnerDashboard(OWNER_TAB_CHATS) },
                        modifier = Modifier.testTag("drawer_owner_patient_chats")
                    )
                }

                if (isOwner) {
                    DrawerGroupDivider(isDark = isDark)
                    DrawerInteractiveRow(
                        title = strings.staffTabTitle,
                        isDark = isDark,
                        icon = Icons.Filled.Groups,
                        topColor = Drawer3DTokens.PinkCoralTop,
                        bottomColor = Drawer3DTokens.PinkCoralBottom,
                        onClick = { onOpenOwnerDashboard(OWNER_TAB_STAFF) },
                        modifier = Modifier.testTag("drawer_owner_staff")
                    )
                }

                if (canPromotions) {
                    DrawerGroupDivider(isDark = isDark)
                    DrawerInteractiveRow(
                        title = strings.managePromotionsTab,
                        isDark = isDark,
                        icon = Icons.Filled.LocalOffer,
                        topColor = Drawer3DTokens.AmberTop,
                        bottomColor = Drawer3DTokens.AmberBottom,
                        goldAccent = true,
                        onClick = { onOpenOwnerDashboard(OWNER_TAB_PROMOTIONS) },
                        modifier = Modifier.testTag("drawer_owner_promotions")
                    )
                }
            }
        }
    }
}
