package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.PharmacyConfig
import com.example.data.local.UserEntity
import com.example.data.staff.StaffErrorCode
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffPermissionKey
import com.example.data.staff.StaffPermissionPreset
import com.example.data.staff.StaffRole
import com.example.i18n.Strings
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.DawakTextField
import com.example.ui.components.RoyalGlassCard
import com.example.ui.staff.StaffManagementUiState
import com.example.ui.staff.StaffManagementViewModel
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor

@Composable
fun StaffManagementTab(
    uiState: StaffManagementUiState,
    viewModel: StaffManagementViewModel,
    ownerUser: UserEntity?,
    language: AppLanguage,
    strings: Strings,
    onShowMessage: (String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val haptic = LocalHapticFeedback.current
    val localSnackbarHost = remember { SnackbarHostState() }

    val ownerName = ownerUser?.name?.takeIf { it.isNotBlank() } ?: PharmacyConfig.OWNER_NAME
    var expandedStaffUid by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var shiftEditTarget by remember { mutableStateOf<StaffMember?>(null) }
    var suspendConfirmTarget by remember { mutableStateOf<StaffMember?>(null) }
    var resetPasswordTarget by remember { mutableStateOf<StaffMember?>(null) }

    LaunchedEffect(ownerName) {
        viewModel.startObserving(ownerName)
    }

    // Undo snackbar for optimistic permission changes
    LaunchedEffect(uiState.undoAction?.id) {
        val undo = uiState.undoAction ?: return@LaunchedEffect
        val message = if (isArabic) {
            "تم تحديث صلاحيات ${undo.staffName}"
        } else {
            "Updated ${undo.staffName}'s permissions"
        }
        val actionLabel = if (isArabic) "تراجع" else "Undo"
        val result = localSnackbarHost.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastPermissionChange()
        } else {
            viewModel.consumeUndoAction()
        }
    }

    // Notice events (errors, friendly Email/Password disabled message, success notices)
    LaunchedEffect(uiState.noticeEvent?.id) {
        val ev = uiState.noticeEvent ?: return@LaunchedEffect
        val text = when {
            ev.isSuccessCreate -> if (isArabic) "تم إضافة الموظف بنجاح" else "Staff member added"
            ev.isSuccessReset -> if (isArabic) "تم إعادة تعيين كلمة المرور بنجاح" else "Password reset successfully"
            ev.isSuccessShift -> if (isArabic) "تم حفظ مواعيد العمل" else "Work shift saved"
            ev.isSuccessSuspend -> if (isArabic) "تم إيقاف حساب الموظف فوراً" else "Staff account suspended immediately"
            ev.isSuccessActivate -> if (isArabic) "تم تفعيل حساب الموظف" else "Staff account activated"
            ev.errorCode != null -> staffErrorLocalizedMessage(ev.errorCode, isArabic)
            else -> ev.fallbackMessage
        }
        if (text.isNotBlank()) {
            onShowMessage(text)
        }
        viewModel.consumeNotice()
    }

    val existingPhones = remember(uiState.staffList) {
        uiState.staffList.map { it.phone }.toSet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("staff_management_tab")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Offline banner
            if (uiState.isOffline) {
                item(key = "staff_offline_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusWarning.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = StatusWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isArabic) {
                                    "لا يوجد اتصال بالإنترنت — لا يمكن حفظ تعديلات العاملين حالياً"
                                } else {
                                    "You are offline — staff changes require an internet connection"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                    }
                }
            }

            // Pinned Owner Card (can never be restricted, suspended, or edited)
            item(key = "pinned_owner_card") {
                PinnedOwnerCard(
                    ownerName = ownerName,
                    ownerPhone = PharmacyConfig.OWNER_PHONE,
                    staffCount = uiState.staffList.size,
                    activeCount = uiState.staffList.count { it.active },
                    isArabic = isArabic,
                    isDark = isDark
                )
            }

            // Search bar
            item(key = "staff_search_bar") {
                DawakTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    label = if (isArabic) "بحث بالاسم أو رقم الموبايل" else "Search by name or mobile",
                    placeholder = if (isArabic) "ابحث عن موظف..." else "Search staff...",
                    leadingIcon = Icons.Filled.Search,
                    inputTestTag = "staff_search_input",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Loading skeleton / Error / Empty / Staff list
            when {
                uiState.isLoading -> {
                    items(3, key = { "skeleton_$it" }) {
                        StaffSkeletonCard(isDark = isDark)
                    }
                }
                uiState.errorCode != null && uiState.staffList.isEmpty() -> {
                    item(key = "staff_error_state") {
                        RoyalGlassCard(
                            cornerRadius = 20.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusError,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = staffErrorLocalizedMessage(uiState.errorCode, isArabic),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dawakHeadingColor(isDark)
                                )
                                OutlinedButton(
                                    onClick = viewModel::retry,
                                    modifier = Modifier.testTag("staff_retry_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.retryLoadingAction)
                                }
                            }
                        }
                    }
                }
                uiState.filteredStaffList.isEmpty() -> {
                    item(key = "staff_empty_state") {
                        DawakEmptyState(
                            title = if (uiState.searchQuery.isNotBlank()) {
                                if (isArabic) "لا توجد نتائج مطابقة" else "No matching staff found"
                            } else {
                                if (isArabic) "لم تتم إضافة عاملين بعد" else "No staff members yet"
                            },
                            subtitle = if (uiState.searchQuery.isNotBlank()) {
                                if (isArabic) "جرّب البحث باسم أو رقم موبايل آخر." else "Try searching by another name or phone."
                            } else {
                                if (isArabic) {
                                    "أضف الصيادلة أو الموظفين وحدد صلاحيات كل شخص ومواعيد عمله من هنا."
                                } else {
                                    "Add pharmacists or workers and control each person's permissions and shift hours."
                                }
                            },
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                }
                else -> {
                    items(
                        items = uiState.filteredStaffList,
                        key = { it.uid }
                    ) { member ->
                        val isExpanded = expandedStaffUid == member.uid
                        val isBusy = member.uid in uiState.busyStaffUids
                        StaffMemberExpandableCard(
                            member = member,
                            expanded = isExpanded,
                            isBusy = isBusy,
                            isArabic = isArabic,
                            isDark = isDark,
                            onToggleExpand = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedStaffUid = if (isExpanded) null else member.uid
                            },
                            onTogglePermission = { key, enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.togglePermission(member, key, enabled)
                            },
                            onApplyPreset = { preset ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.applyPreset(member, preset)
                            },
                            onEditShift = { shiftEditTarget = member },
                            onRequestSuspendToggle = { suspendConfirmTarget = member },
                            onRequestResetPassword = { resetPasswordTarget = member }
                        )
                    }
                }
            }
        }

        // Local snackbar host for Undo permission updates
        SnackbarHost(
            hostState = localSnackbarHost,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 78.dp, start = 12.dp, end = 12.dp)
        )

        // Add Staff FAB
        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = DawakBrightBlue,
            contentColor = DawakWhite,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = {
                Text(
                    text = if (isArabic) "إضافة موظف" else "Add Staff",
                    fontWeight = FontWeight.Bold
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_staff_fab")
        )
    }

    if (showAddSheet) {
        AddStaffBottomSheet(
            isArabic = isArabic,
            isSaving = uiState.isSaving,
            existingPhones = existingPhones,
            onDismiss = { showAddSheet = false },
            onCreate = { name, phone, password, role, perms, shift ->
                viewModel.createStaff(
                    fullName = name,
                    rawPhone = phone,
                    password = password,
                    role = role,
                    permissions = perms,
                    shift = shift,
                    onSuccess = { showAddSheet = false }
                )
            }
        )
    }

    shiftEditTarget?.let { target ->
        ShiftEditorDialog(
            member = target,
            isArabic = isArabic,
            isBusy = target.uid in uiState.busyStaffUids,
            onDismiss = { shiftEditTarget = null },
            onSave = { updatedShift ->
                viewModel.updateShift(target, updatedShift) {
                    shiftEditTarget = null
                }
            }
        )
    }

    suspendConfirmTarget?.let { target ->
        val willSuspend = target.active
        AlertDialog(
            onDismissRequest = { suspendConfirmTarget = null },
            containerColor = if (isDark) DawakDarkNavy else Color(0xFFF6FAFF),
            icon = {
                Icon(
                    imageVector = if (willSuspend) Icons.Filled.Block else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (willSuspend) StatusError else StatusSuccess
                )
            },
            title = {
                Text(
                    text = if (willSuspend) {
                        if (isArabic) "إيقاف حساب ${target.name}؟" else "Suspend ${target.name}?"
                    } else {
                        if (isArabic) "تفعيل حساب ${target.name}؟" else "Activate ${target.name}?"
                    },
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            },
            text = {
                Text(
                    text = if (willSuspend) {
                        if (isArabic) {
                            "سيتم تسجيل خروجه فوراً ومنعه من الدخول حتى تقوم بإعادة تفعيله."
                        } else {
                            "They will be signed out immediately and blocked from logging in until reactivated."
                        }
                    } else {
                        if (isArabic) {
                            "سيتمكن الموظف من الدخول مجدداً حسب صلاحياته الحالية."
                        } else {
                            "This staff member will be able to sign in again with their current permissions."
                        }
                    },
                    color = dawakSecondaryTextColor(isDark)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setStaffActive(target, !willSuspend)
                        suspendConfirmTarget = null
                    },
                    modifier = Modifier.testTag("staff_confirm_suspend_toggle")
                ) {
                    Text(
                        text = if (willSuspend) {
                            if (isArabic) "إيقاف الآن" else "Suspend"
                        } else {
                            if (isArabic) "تفعيل" else "Activate"
                        },
                        fontWeight = FontWeight.Bold,
                        color = if (willSuspend) StatusError else StatusSuccess
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { suspendConfirmTarget = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    resetPasswordTarget?.let { target ->
        ResetStaffPasswordDialog(
            member = target,
            isArabic = isArabic,
            isSaving = uiState.isSaving,
            onDismiss = { resetPasswordTarget = null },
            onConfirmReset = { newPassword ->
                viewModel.resetStaffPassword(target, newPassword) {
                    resetPasswordTarget = null
                }
            }
        )
    }

    uiState.ephemeralCredentials?.let { creds ->
        StaffCredentialsSummaryDialog(
            credentials = creds,
            isArabic = isArabic,
            onCopyFeedback = onShowMessage,
            onDismiss = viewModel::dismissCredentialsCard
        )
    }
}

@Composable
private fun PinnedOwnerCard(
    ownerName: String,
    ownerPhone: String,
    staffCount: Int,
    activeCount: Int,
    isArabic: Boolean,
    isDark: Boolean
) {
    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = AccentGold,
        elevatedSurface = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_pinned_owner_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(AccentGold, DawakBrightBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = DawakWhite,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ownerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = AccentGold.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (isArabic) "المالك" else "Owner",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) AccentGold else DawakPrimaryBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = ownerPhone,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
                Text(
                    text = if (isArabic) {
                        "صلاحيات كاملة محمية • $activeCount نشط من $staffCount موظف"
                    } else {
                        "Full protected access • $activeCount active of $staffCount staff"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = AccentGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun StaffMemberExpandableCard(
    member: StaffMember,
    expanded: Boolean,
    isBusy: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onToggleExpand: () -> Unit,
    onTogglePermission: (StaffPermissionKey, Boolean) -> Unit,
    onApplyPreset: (StaffPermissionPreset) -> Unit,
    onEditShift: () -> Unit,
    onRequestSuspendToggle: () -> Unit,
    onRequestResetPassword: () -> Unit
) {
    val roleLabel = when (member.role) {
        StaffRole.MANAGER -> if (isArabic) "مدير" else "Manager"
        StaffRole.WORKER -> if (isArabic) "موظف" else "Worker"
    }
    val roleColor = if (member.role == StaffRole.MANAGER) AccentGold else DawakBrightBlue
    val statusColor = if (member.active) AccentEmerald else StatusError
    val statusLabel = if (member.active) {
        if (isArabic) "نشط" else "Active"
    } else {
        if (isArabic) "موقوف" else "Suspended"
    }
    val enabledCount = member.perms.countEnabled()

    RoyalGlassCard(
        cornerRadius = 20.dp,
        isHighlighted = expanded,
        accentColor = if (member.active) DawakBrightBlue else StatusError,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_card_${member.uid}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row (tap to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (member.active) {
                                    listOf(DawakPrimaryBlue, DawakBrightBlue)
                                } else {
                                    listOf(StatusError.copy(alpha = 0.7f), StatusError.copy(alpha = 0.4f))
                                }
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = member.initials,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(text = roleLabel, color = roleColor, isDark = isDark)
                        StatusPill(text = statusLabel, color = statusColor, isDark = isDark)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = member.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = "•",
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = if (isArabic) "$enabledCount/12 صلاحية" else "$enabledCount/12 perms",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                        )
                    }
                    if (member.shift.enabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = AccentTurquoise,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = member.shift.formatTimeRange(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentTurquoise
                            )
                        }
                    }
                }

                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = dawakSecondaryTextColor(isDark)
                    )
                }
            }

            // Expandable permission controls, quick presets, shift, suspend, reset password
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = if (isDark) DawakSkyBlue.copy(alpha = 0.16f) else DawakPrimaryBlue.copy(alpha = 0.12f)
                    )

                    // Quick Presets Row
                    Text(
                        text = if (isArabic) "قوالب سريعة" else "Quick Presets",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetChip(
                            label = if (isArabic) "الكل" else "All",
                            onClick = { onApplyPreset(StaffPermissionPreset.ALL) }
                        )
                        PresetChip(
                            label = if (isArabic) "افتراضي الدور" else "Role Default",
                            onClick = { onApplyPreset(StaffPermissionPreset.ROLE_DEFAULT) }
                        )
                        PresetChip(
                            label = if (isArabic) "الطلبات فقط" else "Orders Only",
                            onClick = { onApplyPreset(StaffPermissionPreset.ORDERS_ONLY) }
                        )
                        PresetChip(
                            label = if (isArabic) "عرض الرسائل فقط" else "Messages View Only",
                            onClick = { onApplyPreset(StaffPermissionPreset.MESSAGES_VIEW_ONLY) }
                        )
                    }

                    // 12 Permission Switches
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) DawakTokens.DarkGlassElevated else Color.White.copy(alpha = 0.72f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isDark) DawakSkyBlue.copy(alpha = 0.16f) else DawakPrimaryBlue.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            StaffPermissionKey.entries.forEachIndexed { idx, key ->
                                StaffPermissionSwitchRow(
                                    key = key,
                                    checked = member.perms.isEnabled(key),
                                    isArabic = isArabic,
                                    isDark = isDark,
                                    onCheckedChange = { checked ->
                                        onTogglePermission(key, checked)
                                    }
                                )
                                if (idx < StaffPermissionKey.entries.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = if (isDark) DawakSkyBlue.copy(alpha = 0.12f) else DawakPrimaryBlue.copy(alpha = 0.08f)
                                    )
                                }
                            }
                        }
                    }

                    // Action Buttons: Shift, Reset Password, Suspend / Activate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditShift,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("staff_shift_button_${member.uid}")
                        ) {
                            Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "مواعيد العمل" else "Shift",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestResetPassword,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("staff_reset_pw_button_${member.uid}")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "كلمة المرور" else "Reset PW",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestSuspendToggle,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (member.active) StatusError else StatusSuccess
                        ),
                        border = BorderStroke(
                            1.dp,
                            (if (member.active) StatusError else StatusSuccess).copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_suspend_button_${member.uid}")
                    ) {
                        Icon(
                            imageVector = if (member.active) Icons.Filled.Block else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (member.active) {
                                if (isArabic) "إيقاف الحساب مؤقتاً" else "Suspend Staff Account"
                            } else {
                                if (isArabic) "إعادة تفعيل الحساب" else "Activate Staff Account"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color, isDark: Boolean) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = color.copy(alpha = if (isDark) 0.22f else 0.14f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isDark) color.copy(alpha = 0.95f) else color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = DawakBrightBlue.copy(alpha = 0.12f),
            labelColor = DawakBrightBlue
        )
    )
}

@Composable
private fun StaffSkeletonCard(isDark: Boolean) {
    val transition = rememberInfiniteTransition(label = "staffSkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonPulse"
    )
    val shimmerColor = if (isDark) DawakSkyBlue.copy(alpha = 0.18f) else DawakPrimaryBlue.copy(alpha = 0.12f)
    RoyalGlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(shimmerColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
            }
        }
    }
}

fun staffErrorLocalizedMessage(code: StaffErrorCode, isArabic: Boolean): String = if (isArabic) {
    when (code) {
        StaffErrorCode.EMAIL_PASSWORD_DISABLED ->
            "تسجيل الدخول بالبريد وكلمة المرور غير مفعّل بعد في Firebase. يرجى تفعيل Email/Password من إعدادات Authentication ثم المحاولة مجدداً."
        StaffErrorCode.DUPLICATE_PHONE -> "رقم الموبايل مسجّل بالفعل لموظف آخر."
        StaffErrorCode.INVALID_PHONE -> "رقم الموبايل المصري غير صحيح (يجب أن يبدأ بـ 010 أو 011 أو 012 أو 015)."
        StaffErrorCode.WEAK_PASSWORD -> "كلمة المرور يجب أن تكون 8 أحرف على الأقل."
        StaffErrorCode.INVALID_CREDENTIALS -> "رقم الموبايل أو كلمة المرور غير صحيحة."
        StaffErrorCode.ACCOUNT_SUSPENDED -> "تم إيقاف حسابك بواسطة مالك الصيدلية."
        StaffErrorCode.ACCOUNT_REPLACED -> "تم تغيير كلمة مرور حسابك بواسطة مالك الصيدلية. سجّل الدخول بكلمة المرور الجديدة."
        StaffErrorCode.OUTSIDE_SHIFT -> "أنت حالياً خارج مواعيد عمل الشيفت المحددة لك."
        StaffErrorCode.PERMISSION_DENIED -> "ليست لديك صلاحية تنفيذ هذا الإجراء."
        StaffErrorCode.NETWORK_ERROR -> "تعذر الاتصال بالإنترنت. تحقق من الشبكة وحاول مرة أخرى."
        StaffErrorCode.WRONG_CURRENT_PASSWORD -> "كلمة المرور الحالية غير صحيحة."
        StaffErrorCode.NOT_SIGNED_IN -> "انتهت الجلسة. يرجى تسجيل الدخول مجدداً."
        StaffErrorCode.UNKNOWN -> "حدث خطأ غير متوقع. يرجى المحاولة مرة أخرى."
    }
} else {
    when (code) {
        StaffErrorCode.EMAIL_PASSWORD_DISABLED ->
            "Email/Password sign-in is not enabled in Firebase Authentication yet. Please enable it and try again."
        StaffErrorCode.DUPLICATE_PHONE -> "This phone number is already registered to another staff member."
        StaffErrorCode.INVALID_PHONE -> "Invalid Egyptian mobile number (must start with 010, 011, 012, or 015)."
        StaffErrorCode.WEAK_PASSWORD -> "Password must be at least 8 characters."
        StaffErrorCode.INVALID_CREDENTIALS -> "Incorrect mobile number or password."
        StaffErrorCode.ACCOUNT_SUSPENDED -> "Your staff account has been suspended by the pharmacy owner."
        StaffErrorCode.ACCOUNT_REPLACED -> "Your password was reset by the pharmacy owner. Please sign in with the new password."
        StaffErrorCode.OUTSIDE_SHIFT -> "You are currently outside your scheduled work shift hours."
        StaffErrorCode.PERMISSION_DENIED -> "You do not have permission for this action."
        StaffErrorCode.NETWORK_ERROR -> "Network error. Please check your connection and try again."
        StaffErrorCode.WRONG_CURRENT_PASSWORD -> "Current password is incorrect."
        StaffErrorCode.NOT_SIGNED_IN -> "Session expired. Please sign in again."
        StaffErrorCode.UNKNOWN -> "Something went wrong. Please try again."
    }
}
