package com.example.ui.screens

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.staff.StaffIdentityUtils
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffRole
import com.example.i18n.Strings
import com.example.ui.components.DawakTextField
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor

@Composable
fun StaffLoginEntryCard(
    isArabic: Boolean,
    isDark: Boolean,
    strings: Strings,
    isSigningIn: Boolean,
    staffError: String?,
    onStaffLogin: (phone: String, password: String) -> Unit,
    onClearError: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var expanded by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }

    val normalizedPhone = remember(phone) { StaffIdentityUtils.normalizeEgyptianLocalPhone(phone) }
    val phoneValid = normalizedPhone != null
    val passwordValid = password.isNotBlank()

    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = expanded,
        accentColor = AccentTurquoise,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_login_entry_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                        onClearError()
                    }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("staff_login_toggle_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Badge,
                    topColor = AccentTurquoise,
                    bottomColor = DawakPrimaryBlue,
                    size = 40.dp,
                    iconSize = 20.dp,
                    cornerRadius = 12.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.staffLoginTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = strings.staffLoginSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoyalSectionDivider(accentColor = AccentTurquoise)

                    DawakTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            if (staffError != null) onClearError()
                        },
                        label = if (isArabic) "رقم موبايل الموظف" else "Staff Mobile Number",
                        placeholder = "01XXXXXXXXX",
                        isRequired = true,
                        leadingIcon = Icons.Filled.Phone,
                        isValid = phoneValid,
                        showValidCheck = phone.isNotBlank(),
                        enforceLtr = true,
                        errorMessage = if (attempted && !phoneValid) {
                            if (isArabic) "أدخل رقم موبايل مصري صحيح" else "Enter a valid Egyptian mobile number"
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        inputTestTag = "staff_login_phone_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    DawakTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (staffError != null) onClearError()
                        },
                        label = strings.password,
                        placeholder = "••••••••",
                        isRequired = true,
                        leadingIcon = Icons.Filled.Lock,
                        trailingContent = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("staff_login_toggle_password")
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = DawakBrightBlue
                                )
                            }
                        },
                        errorMessage = if (attempted && !passwordValid) {
                            strings.errRequiredField
                        } else null,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                attempted = true
                                if (phoneValid && passwordValid && !isSigningIn) {
                                    onStaffLogin(normalizedPhone!!, password)
                                }
                            }
                        ),
                        inputTestTag = "staff_login_password_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!staffError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = staffError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusError,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    RoyalGradientButton(
                        onClick = {
                            focusManager.clearFocus()
                            attempted = true
                            if (phoneValid && passwordValid && !isSigningIn) {
                                onStaffLogin(normalizedPhone!!, password)
                            }
                        },
                        enabled = !isSigningIn,
                        isLoading = isSigningIn,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_login_submit_button")
                    ) {
                        Text(
                            text = if (isSigningIn) {
                                if (isArabic) "جاري الدخول..." else "Signing in..."
                            } else {
                                strings.staffLoginTitle
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StaffAccountProfileCard(
    staff: StaffMember,
    isArabic: Boolean,
    isDark: Boolean,
    strings: Strings,
    onOpenDashboard: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit
) {
    val roleLabel = when (staff.role) {
        StaffRole.MANAGER -> if (isArabic) "مدير" else "Manager"
        StaffRole.WORKER -> if (isArabic) "موظف" else "Worker"
    }
    val roleColor = if (staff.role == StaffRole.MANAGER) AccentGold else AccentTurquoise

    RoyalGlassCard(
        cornerRadius = 26.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = roleColor,
        elevatedSurface = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_account_profile_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(DawakPrimaryBlue, DawakBrightBlue))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = staff.initials,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = staff.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = roleColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, roleColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) roleColor else DawakPrimaryBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = AccentEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (isArabic) "${staff.perms.countEnabled()}/12 صلاحية" else "${staff.perms.countEnabled()}/12 perms",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AccentEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = staff.phone,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark)
                )
            }

            RoyalSectionDivider(accentColor = roleColor)

            RoyalGradientButton(
                onClick = onOpenDashboard,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_profile_open_dashboard")
            ) {
                Icon(Icons.Filled.Dashboard, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "فتح لوحة العمل" else "Open Staff Dashboard",
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }

            OutlinedButton(
                onClick = onChangePassword,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_profile_change_password")
            ) {
                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.changePasswordTitle, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_profile_logout")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.logout, fontWeight = FontWeight.Bold)
            }
        }
    }
}
