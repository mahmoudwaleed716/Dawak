package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.staff.EphemeralStaffCredentials
import com.example.data.staff.PasswordStrength
import com.example.data.staff.StaffIdentityUtils
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffPermissionKey
import com.example.data.staff.StaffPermissions
import com.example.data.staff.StaffRole
import com.example.data.staff.StaffWorkShift
import com.example.ui.components.DawakTextField
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentTurquoise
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStaffBottomSheet(
    isArabic: Boolean,
    isSaving: Boolean,
    existingPhones: Set<String>,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        phone: String,
        password: String,
        role: StaffRole,
        permissions: StaffPermissions,
        shift: StaffWorkShift
    ) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf(StaffRole.WORKER) }
    var permissions by remember { mutableStateOf(StaffPermissions.roleDefault(StaffRole.WORKER)) }
    var shiftEnabled by remember { mutableStateOf(false) }
    var shiftDays by remember { mutableStateOf(StaffWorkShift.DEFAULT_WORK_DAYS) }
    var fromHour by remember { mutableIntStateOf(9) }
    var fromMinute by remember { mutableIntStateOf(0) }
    var toHour by remember { mutableIntStateOf(17) }
    var toMinute by remember { mutableIntStateOf(0) }
    var submitAttempted by remember { mutableStateOf(false) }

    val normalizedLocal = remember(phone) { StaffIdentityUtils.normalizeEgyptianLocalPhone(phone) }
    val isDuplicatePhone = normalizedLocal != null && normalizedLocal in existingPhones
    val nameValid = fullName.trim().length >= 2
    val phoneValid = normalizedLocal != null && !isDuplicatePhone
    val passwordStrength = remember(password) { StaffIdentityUtils.evaluatePasswordStrength(password) }
    val passwordValid = password.length >= 8
    val shiftValid = !shiftEnabled || shiftDays.isNotEmpty()
    val formValid = nameValid && phoneValid && passwordValid && shiftValid

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = if (isDark) DawakDarkNavy else Color(0xFFF6FAFF),
        modifier = Modifier.testTag("add_staff_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isArabic) "إضافة موظف جديد" else "Add New Staff Member",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
            Text(
                text = if (isArabic) {
                    "يتم إنشاء حساب دخول للموظف برقم الموبايل وكلمة المرور دون حفظ كلمة المرور."
                } else {
                    "Creates a staff login with mobile number and password without storing the password."
                },
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark)
            )

            DawakTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = if (isArabic) "الاسم بالكامل" else "Full Name",
                placeholder = if (isArabic) "مثال: أحمد محمد" else "e.g., Ahmed Mohamed",
                isRequired = true,
                leadingIcon = Icons.Filled.Person,
                isValid = nameValid,
                showValidCheck = fullName.isNotBlank(),
                errorMessage = if (submitAttempted && !nameValid) {
                    if (isArabic) "الاسم يجب أن يكون حرفين على الأقل" else "Name must be at least 2 characters"
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                inputTestTag = "add_staff_name_input",
                modifier = Modifier.fillMaxWidth()
            )

            DawakTextField(
                value = phone,
                onValueChange = { phone = it },
                label = if (isArabic) "رقم الموبايل المصري" else "Egyptian Mobile Number",
                placeholder = "01XXXXXXXXX",
                isRequired = true,
                leadingIcon = Icons.Filled.Phone,
                isValid = phoneValid,
                showValidCheck = phone.isNotBlank(),
                enforceLtr = true,
                errorMessage = when {
                    isDuplicatePhone -> if (isArabic) "رقم الموبايل مسجل بالفعل لموظف آخر" else "Phone already assigned to another staff member"
                    (submitAttempted || phone.length >= 11) && normalizedLocal == null ->
                        if (isArabic) "أدخل رقم موبايل مصري صحيح (010/011/012/015)" else "Enter a valid Egyptian mobile (010/011/012/015)"
                    else -> null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                inputTestTag = "add_staff_phone_input",
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DawakTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = if (isArabic) "كلمة المرور (8 أحرف على الأقل)" else "Password (min 8 chars)",
                    placeholder = "••••••••",
                    isRequired = true,
                    leadingIcon = Icons.Filled.Lock,
                    trailingContent = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("add_staff_toggle_password")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = DawakBrightBlue
                            )
                        }
                    },
                    errorMessage = if (submitAttempted && !passwordValid) {
                        if (isArabic) "كلمة المرور يجب أن تكون 8 أحرف على الأقل" else "Password must be at least 8 characters"
                    } else null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    inputTestTag = "add_staff_password_input",
                    modifier = Modifier.fillMaxWidth()
                )
                if (password.isNotEmpty()) {
                    PasswordStrengthIndicator(
                        strength = passwordStrength,
                        isArabic = isArabic,
                        isDark = isDark
                    )
                }
            }

            // Role selector (auto-applies role default permissions)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "الدور الوظيفي" else "Role",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoleChoiceCard(
                        label = if (isArabic) "مدير" else "Manager",
                        subtitle = if (isArabic) "كل الصلاحيات عدا الاستيراد" else "All except bulk import",
                        selected = role == StaffRole.MANAGER,
                        isDark = isDark,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            role = StaffRole.MANAGER
                            permissions = StaffPermissions.roleDefault(StaffRole.MANAGER)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_staff_role_manager")
                    )
                    RoleChoiceCard(
                        label = if (isArabic) "موظف" else "Worker",
                        subtitle = if (isArabic) "الطلبات افتراضياً" else "Orders by default",
                        selected = role == StaffRole.WORKER,
                        isDark = isDark,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            role = StaffRole.WORKER
                            permissions = StaffPermissions.roleDefault(StaffRole.WORKER)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_staff_role_worker")
                    )
                }
            }

            // Granular 12 permission switches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "الصلاحيات (${permissions.countEnabled()}/12)" else "Permissions (${permissions.countEnabled()}/12)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = if (isArabic) "إدارة العاملين للمالك فقط" else "Staff admin is owner-only",
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }

                RoyalGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StaffPermissionKey.entries.forEachIndexed { idx, key ->
                            StaffPermissionSwitchRow(
                                key = key,
                                checked = permissions.isEnabled(key),
                                isArabic = isArabic,
                                isDark = isDark,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    permissions = permissions.withToggle(key, enabled)
                                }
                            )
                            if (idx < StaffPermissionKey.entries.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = if (isDark) DawakSkyBlue.copy(alpha = 0.14f) else DawakPrimaryBlue.copy(alpha = 0.10f)
                                )
                            }
                        }
                    }
                }
            }

            // Optional Work Shift
            RoyalGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = AccentTurquoise,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (isArabic) "تحديد مواعيد العمل (اختياري)" else "Work Shift Schedule (Optional)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    text = if (isArabic) "يسمح بالدخول خلال ساعات الشيفت فقط" else "Restricts staff access to shift hours",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                        Switch(
                            checked = shiftEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                shiftEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DawakWhite,
                                checkedTrackColor = DawakBrightBlue
                            ),
                            modifier = Modifier.testTag("add_staff_shift_toggle")
                        )
                    }

                    AnimatedVisibility(
                        visible = shiftEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        ShiftEditorFields(
                            days = shiftDays,
                            fromHour = fromHour,
                            fromMinute = fromMinute,
                            toHour = toHour,
                            toMinute = toMinute,
                            isArabic = isArabic,
                            isDark = isDark,
                            onToggleDay = { dow ->
                                shiftDays = if (dow in shiftDays) shiftDays - dow else shiftDays + dow
                            },
                            onChangeFrom = { h, m ->
                                fromHour = h
                                fromMinute = m
                            },
                            onChangeTo = { h, m ->
                                toHour = h
                                toMinute = m
                            }
                        )
                    }
                }
            }

            if (submitAttempted && !shiftValid) {
                Text(
                    text = if (isArabic) "اختر يوماً واحداً على الأقل لمواعيد العمل" else "Select at least one work day",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusError
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
                RoyalGradientButton(
                    enabled = !isSaving,
                    isLoading = isSaving,
                    onClick = {
                        submitAttempted = true
                        if (formValid) {
                            onCreate(
                                fullName.trim(),
                                normalizedLocal!!,
                                password,
                                role,
                                permissions.sanitized(),
                                StaffWorkShift(
                                    enabled = shiftEnabled,
                                    days = shiftDays,
                                    fromHour = fromHour,
                                    fromMinute = fromMinute,
                                    toHour = toHour,
                                    toMinute = toMinute
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("add_staff_submit_button")
                ) {
                    Text(
                        text = if (isSaving) {
                            if (isArabic) "جاري الحفظ..." else "Saving..."
                        } else {
                            if (isArabic) "حفظ الموظف" else "Save Staff"
                        },
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
fun ShiftEditorDialog(
    member: StaffMember,
    isArabic: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (StaffWorkShift) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    var enabled by remember(member.uid) { mutableStateOf(member.shift.enabled) }
    var days by remember(member.uid) { mutableStateOf(member.shift.days.ifEmpty { StaffWorkShift.DEFAULT_WORK_DAYS }) }
    var fromHour by remember(member.uid) { mutableIntStateOf(member.shift.fromHour) }
    var fromMinute by remember(member.uid) { mutableIntStateOf(member.shift.fromMinute) }
    var toHour by remember(member.uid) { mutableIntStateOf(member.shift.toHour) }
    var toMinute by remember(member.uid) { mutableIntStateOf(member.shift.toMinute) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = if (isDark) DawakDarkNavy else Color(0xFFF6FAFF),
        title = {
            Text(
                text = if (isArabic) "مواعيد عمل ${member.name}" else "${member.name}'s Shift",
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "تفعيل قيود الشيفت" else "Enforce shift hours",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark)
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            enabled = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DawakWhite,
                            checkedTrackColor = DawakBrightBlue
                        )
                    )
                }

                AnimatedVisibility(visible = enabled) {
                    ShiftEditorFields(
                        days = days,
                        fromHour = fromHour,
                        fromMinute = fromMinute,
                        toHour = toHour,
                        toMinute = toMinute,
                        isArabic = isArabic,
                        isDark = isDark,
                        onToggleDay = { dow ->
                            days = if (dow in days) days - dow else days + dow
                        },
                        onChangeFrom = { h, m ->
                            fromHour = h
                            fromMinute = m
                        },
                        onChangeTo = { h, m ->
                            toHour = h
                            toMinute = m
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isBusy && (!enabled || days.isNotEmpty()),
                onClick = {
                    onSave(
                        StaffWorkShift(
                            enabled = enabled,
                            days = days,
                            fromHour = fromHour,
                            fromMinute = fromMinute,
                            toHour = toHour,
                            toMinute = toMinute
                        )
                    )
                },
                modifier = Modifier.testTag("shift_editor_save_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (isArabic) "حفظ" else "Save",
                        fontWeight = FontWeight.Bold,
                        color = DawakBrightBlue
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
fun ResetStaffPasswordDialog(
    member: StaffMember,
    isArabic: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmReset: (String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var newPassword by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    val strength = remember(newPassword) { StaffIdentityUtils.evaluatePasswordStrength(newPassword) }
    val valid = newPassword.length >= 8

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = if (isDark) DawakDarkNavy else Color(0xFFF6FAFF),
        icon = {
            Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = null,
                tint = AccentGold
            )
        },
        title = {
            Text(
                text = if (isArabic) "إعادة تعيين كلمة المرور" else "Reset Staff Password",
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "سيتم إنشاء كلمة مرور جديدة لـ ${member.name} (${member.phone}) وإيقاف الجلسة القديمة فوراً."
                    } else {
                        "Creates a new login password for ${member.name} (${member.phone}) and signs out their old session immediately."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
                DawakTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = if (isArabic) "كلمة المرور الجديدة" else "New Password",
                    placeholder = "••••••••",
                    isRequired = true,
                    leadingIcon = Icons.Filled.Lock,
                    trailingContent = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = DawakBrightBlue
                            )
                        }
                    },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    errorMessage = if (attempted && !valid) {
                        if (isArabic) "8 أحرف على الأقل" else "At least 8 characters"
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    inputTestTag = "reset_staff_password_input",
                    modifier = Modifier.fillMaxWidth()
                )
                if (newPassword.isNotEmpty()) {
                    PasswordStrengthIndicator(strength = strength, isArabic = isArabic, isDark = isDark)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    attempted = true
                    if (valid) onConfirmReset(newPassword)
                },
                modifier = Modifier.testTag("confirm_reset_staff_password")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (isArabic) "تحديث كلمة المرور" else "Reset Password",
                        fontWeight = FontWeight.Bold,
                        color = DawakBrightBlue
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
fun StaffCredentialsSummaryDialog(
    credentials: EphemeralStaffCredentials,
    isArabic: Boolean,
    onCopyFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val roleLabel = if (credentials.role == StaffRole.MANAGER) {
        if (isArabic) "مدير" else "Manager"
    } else {
        if (isArabic) "موظف" else "Worker"
    }
    val shareText = if (isArabic) {
        "بيانات دخول العاملين - صيدلية دواءك\nالاسم: ${credentials.name} ($roleLabel)\nرقم الموبايل: ${credentials.phoneDisplay}\nكلمة المرور: ${credentials.password}"
    } else {
        "Dawak Staff Login Credentials\nName: ${credentials.name} ($roleLabel)\nMobile: ${credentials.phoneDisplay}\nPassword: ${credentials.password}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else Color(0xFFF6FAFF),
        icon = {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = StatusSuccess,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (credentials.isPasswordReset) {
                    if (isArabic) "تم تحديث كلمة المرور" else "Password Updated"
                } else {
                    if (isArabic) "تم إضافة الموظف بنجاح" else "Staff Account Created"
                },
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "انسخ أو شارك بيانات الدخول الآن — لا يتم حفظ كلمة المرور داخل التطبيق بعد إغلاق هذه البطاقة."
                    } else {
                        "Copy or share these credentials now — the password is never stored once you close this card."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) DawakTokens.DarkGlassElevated else Color.White,
                    border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CredentialLine(
                            label = if (isArabic) "الاسم" else "Name",
                            value = "${credentials.name} ($roleLabel)",
                            isDark = isDark
                        )
                        CredentialLine(
                            label = if (isArabic) "رقم الموبايل" else "Mobile",
                            value = credentials.phoneDisplay,
                            isDark = isDark
                        )
                        CredentialLine(
                            label = if (isArabic) "كلمة المرور" else "Password",
                            value = credentials.password,
                            isDark = isDark,
                            highlight = true
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Dawak Staff Login", shareText))
                            onCopyFeedback(
                                if (isArabic) "تم نسخ بيانات الدخول" else "Credentials copied"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_creds_copy_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "نسخ" else "Copy")
                    }
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    sendIntent,
                                    if (isArabic) "مشاركة بيانات الدخول" else "Share credentials"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_creds_share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "مشاركة" else "Share")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("staff_creds_done_button")
            ) {
                Text(
                    text = if (isArabic) "تم" else "Done",
                    fontWeight = FontWeight.Bold,
                    color = DawakBrightBlue
                )
            }
        }
    )
}

@Composable
private fun CredentialLine(
    label: String,
    value: String,
    isDark: Boolean,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = dawakSecondaryTextColor(isDark)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) DawakBrightBlue else dawakHeadingColor(isDark)
        )
    }
}

@Composable
fun PasswordStrengthIndicator(
    strength: PasswordStrength,
    isArabic: Boolean,
    isDark: Boolean
) {
    val (fraction, color, label) = when (strength) {
        PasswordStrength.TOO_SHORT -> Triple(
            0.22f,
            StatusError,
            if (isArabic) "قصيرة جداً (8 أحرف على الأقل)" else "Too short (min 8 chars)"
        )
        PasswordStrength.WEAK -> Triple(
            0.45f,
            StatusWarning,
            if (isArabic) "ضعيفة — أضف أرقاماً وحروفاً" else "Weak — add numbers & mixed case"
        )
        PasswordStrength.MEDIUM -> Triple(
            0.74f,
            DawakBrightBlue,
            if (isArabic) "متوسطة — جيدة" else "Medium — good"
        )
        PasswordStrength.STRONG -> Triple(
            1f,
            AccentEmerald,
            if (isArabic) "قوية" else "Strong"
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = if (isDark) DawakWhite.copy(alpha = 0.12f) else DawakPrimaryBlue.copy(alpha = 0.10f),
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(99.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RoleChoiceCard(
    label: String,
    subtitle: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) DawakBrightBlue else {
        if (isDark) DawakSkyBlue.copy(alpha = 0.22f) else DawakPrimaryBlue.copy(alpha = 0.16f)
    }
    val bgColor = if (selected) {
        DawakBrightBlue.copy(alpha = if (isDark) 0.24f else 0.12f)
    } else {
        if (isDark) DawakTokens.DarkGlassElevated else Color.White.copy(alpha = 0.85f)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Badge,
                    contentDescription = null,
                    tint = if (selected) DawakBrightBlue else dawakSecondaryTextColor(isDark),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShiftEditorFields(
    days: List<Int>,
    fromHour: Int,
    fromMinute: Int,
    toHour: Int,
    toMinute: Int,
    isArabic: Boolean,
    isDark: Boolean,
    onToggleDay: (Int) -> Unit,
    onChangeFrom: (Int, Int) -> Unit,
    onChangeTo: (Int, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isArabic) "أيام العمل" else "Work Days",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = dawakHeadingColor(isDark)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StaffWorkShift.ORDERED_WEEK_DAYS.forEach { dow ->
                val selected = dow in days
                FilterChip(
                    selected = selected,
                    onClick = { onToggleDay(dow) },
                    label = {
                        Text(
                            text = StaffWorkShift.dayShortLabel(dow, isArabic),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DawakBrightBlue.copy(alpha = 0.22f),
                        selectedLabelColor = if (isDark) DawakWhite else DawakPrimaryBlue
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShiftTimeStepper(
                label = if (isArabic) "من الساعة" else "From",
                hour = fromHour,
                minute = fromMinute,
                isDark = isDark,
                onChange = onChangeFrom,
                modifier = Modifier.weight(1f)
            )
            ShiftTimeStepper(
                label = if (isArabic) "إلى الساعة" else "To",
                hour = toHour,
                minute = toMinute,
                isDark = isDark,
                onChange = onChangeTo,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ShiftTimeStepper(
    label: String,
    hour: Int,
    minute: Int,
    isDark: Boolean,
    onChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    fun stepMinutes(delta: Int) {
        val total = ((hour * 60 + minute + delta) % (24 * 60) + 24 * 60) % (24 * 60)
        onChange(total / 60, total % 60)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) DawakTokens.DarkGlassElevated else Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DawakBrightBlue.copy(alpha = 0.14f))
                        .clickable { stepMinutes(-30) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("-", fontWeight = FontWeight.Bold, color = DawakBrightBlue)
                }
                Text(
                    text = String.format(Locale.US, "%02d:%02d", hour, minute),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DawakBrightBlue.copy(alpha = 0.14f))
                        .clickable { stepMinutes(30) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", fontWeight = FontWeight.Bold, color = DawakBrightBlue)
                }
            }
        }
    }
}

@Composable
fun StaffPermissionSwitchRow(
    key: StaffPermissionKey,
    checked: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val (title, subtitle) = staffPermissionCopy(key, isArabic)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DawakWhite,
                checkedTrackColor = DawakBrightBlue
            ),
            modifier = Modifier.testTag("staff_perm_switch_${key.firestoreKey}")
        )
    }
}

fun staffPermissionCopy(key: StaffPermissionKey, isArabic: Boolean): Pair<String, String> = if (isArabic) {
    when (key) {
        StaffPermissionKey.PRODUCTS_EDIT -> "إضافة وتعديل المنتجات" to "إضافة أدوية جديدة وتعديل البطاقات والصور"
        StaffPermissionKey.PRODUCTS_DELETE -> "حذف وإخفاء المنتجات" to "إخفاء أو حذف المنتجات من العرض للعملاء"
        StaffPermissionKey.PRICES -> "تعديل الأسعار" to "تغيير السعر والسعر قبل الخصم"
        StaffPermissionKey.AVAILABILITY -> "تغيير التوفر" to "تفعيل أو إيقاف توفر المنتج للعملاء"
        StaffPermissionKey.IMPORT -> "الاستيراد الجماعي (Excel/CSV)" to "استيراد الجداول وتعديل أسعار الفئات"
        StaffPermissionKey.ORDERS -> "إدارة الطلبات" to "استقبال الطلبات وتحضيرها وتحديث حالتها"
        StaffPermissionKey.CHAT_VIEW -> "عرض رسائل العملاء" to "قراءة محادثات العملاء فقط بدون رد"
        StaffPermissionKey.CHAT_REPLY -> "الرد على العملاء" to "إرسال رسائل ومرفقات (يفعّل العرض تلقائياً)"
        StaffPermissionKey.PRESCRIPTIONS -> "مراجعة الروشتات" to "عرض روشتات العملاء وتحديث حالتها"
        StaffPermissionKey.SERVICES -> "حجوزات الخدمات" to "قبول وإدارة حجوزات الخدمات الصحية"
        StaffPermissionKey.OFFERS -> "إدارة العروض" to "إنشاء وتعديل وإيقاف العروض الترويجية"
        StaffPermissionKey.REPORTS -> "المبيعات والتقارير" to "عرض إحصائيات المبيعات والتقارير"
    }
} else {
    when (key) {
        StaffPermissionKey.PRODUCTS_EDIT -> "Add & Edit Products" to "Create custom medicines and edit cards/photos"
        StaffPermissionKey.PRODUCTS_DELETE -> "Delete / Hide Products" to "Remove or hide items from customer catalog"
        StaffPermissionKey.PRICES -> "Edit Prices" to "Change item prices and discount prices"
        StaffPermissionKey.AVAILABILITY -> "Change Availability" to "Toggle in-stock / out-of-stock status"
        StaffPermissionKey.IMPORT -> "Excel / CSV Bulk Import" to "Import spreadsheets and bulk category pricing"
        StaffPermissionKey.ORDERS -> "Manage Orders" to "Receive, prepare, and update customer orders"
        StaffPermissionKey.CHAT_VIEW -> "View Customer Messages" to "Read-only access to patient conversations"
        StaffPermissionKey.CHAT_REPLY -> "Reply to Customers" to "Send messages & attachments (auto-enables view)"
        StaffPermissionKey.PRESCRIPTIONS -> "Review Prescriptions" to "Inspect and update uploaded prescriptions"
        StaffPermissionKey.SERVICES -> "Service Bookings" to "Accept and manage health service bookings"
        StaffPermissionKey.OFFERS -> "Offers Management" to "Create, edit, and toggle promotional offers"
        StaffPermissionKey.REPORTS -> "Sales & Reports" to "View revenue charts and sales analytics"
    }
}
