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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.screens.MyHealthSectionTab
import com.example.ui.theme.DawakDarkNavy

/**
 * Expandable glass panel under the "صحتي" standalone card.
 * Contains all 6 health sub-items:
 * 1. اليوم والأدوية (Medications / Dashboard)
 * 2. جدول الجرعات (Dose Schedule)
 * 3. إعادة التعبئة (Refills)
 * 4. متابعتي اليومية (Daily Tracking)
 * 5. الملف الصحي (Health Profile)
 * 6. صحة المرأة (Women's Health - female accounts only)
 */
@Composable
fun DrawerSehhatyExpansionCard(
    visible: Boolean,
    isDark: Boolean,
    strings: Strings,
    currentUser: UserEntity?,
    myHealthDueCount: Int = 0,
    myHealthRefillCount: Int = 0,
    onOpenMyHealthSection: (MyHealthSectionTab) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
    ) {
        val innerBg = if (isDark) DawakDarkNavy.copy(alpha = 0.72f) else Color(0xFFF0F9FF)
        val innerBorder = Drawer3DTokens.IndigoTop.copy(alpha = if (isDark) 0.36f else 0.28f)
        val isFemale = currentUser?.gender?.trim()?.lowercase() == "female"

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
                    title = strings.myHealthMedicationsItem,
                    isDark = isDark,
                    icon = Icons.Filled.Medication,
                    topColor = Drawer3DTokens.IndigoTop,
                    bottomColor = Drawer3DTokens.IndigoBottom,
                    badgeCount = myHealthDueCount,
                    onClick = { onOpenMyHealthSection(MyHealthSectionTab.DASHBOARD) },
                    modifier = Modifier.testTag("drawer_sehhaty_medications")
                )

                DrawerGroupDivider(isDark = isDark)

                DrawerInteractiveRow(
                    title = strings.myHealthDoseScheduleItem,
                    isDark = isDark,
                    icon = Icons.Filled.CalendarMonth,
                    topColor = Drawer3DTokens.TealTop,
                    bottomColor = Drawer3DTokens.TealBottom,
                    onClick = { onOpenMyHealthSection(MyHealthSectionTab.SCHEDULE) },
                    modifier = Modifier.testTag("drawer_sehhaty_schedule")
                )

                DrawerGroupDivider(isDark = isDark)

                DrawerInteractiveRow(
                    title = strings.myHealthRefillsItem,
                    isDark = isDark,
                    icon = Icons.Filled.Inventory2,
                    topColor = Drawer3DTokens.OrangeTop,
                    bottomColor = Drawer3DTokens.OrangeBottom,
                    badgeCount = myHealthRefillCount,
                    badgeColor = Drawer3DTokens.OrangeBottom,
                    onClick = { onOpenMyHealthSection(MyHealthSectionTab.REFILLS) },
                    modifier = Modifier.testTag("drawer_sehhaty_refills")
                )

                DrawerGroupDivider(isDark = isDark)

                DrawerInteractiveRow(
                    title = strings.dailyTrackingItem,
                    isDark = isDark,
                    icon = Icons.Filled.Timeline,
                    topColor = Drawer3DTokens.VioletBlueTop,
                    bottomColor = Drawer3DTokens.VioletBlueBottom,
                    onClick = { onOpenMyHealthSection(MyHealthSectionTab.DAILY_TRACKING) },
                    modifier = Modifier.testTag("drawer_sehhaty_daily_tracking")
                )

                DrawerGroupDivider(isDark = isDark)

                DrawerInteractiveRow(
                    title = strings.myHealthProfileItem,
                    isDark = isDark,
                    icon = Icons.Filled.HealthAndSafety,
                    topColor = Drawer3DTokens.FreshGreenTop,
                    bottomColor = Drawer3DTokens.FreshGreenBottom,
                    onClick = { onOpenMyHealthSection(MyHealthSectionTab.PROFILE) },
                    modifier = Modifier.testTag("drawer_sehhaty_profile")
                )

                if (isFemale) {
                    DrawerGroupDivider(isDark = isDark)

                    DrawerInteractiveRow(
                        title = strings.womenHealthItem,
                        isDark = isDark,
                        icon = Icons.Filled.Favorite,
                        topColor = Drawer3DTokens.PinkCoralTop,
                        bottomColor = Drawer3DTokens.PinkCoralBottom,
                        onClick = { onOpenMyHealthSection(MyHealthSectionTab.WOMEN_HEALTH) },
                        modifier = Modifier.testTag("drawer_sehhaty_women_health")
                    )
                }
            }
        }
    }
}
