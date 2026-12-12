package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.Strings
import com.example.ui.components.DawakTextField
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor

internal val HealthProfileTealBright = Color(0xFF19F0D0)

@Composable
internal fun HealthProfileCompletionCard(
    completionFraction: Float,
    percent: Int,
    missingItemsText: String,
    isComplete: Boolean,
    isDark: Boolean,
    reducedMotion: Boolean,
    strings: Strings
) {
    val animatedFraction by animateFloatAsState(
        targetValue = completionFraction.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else tween(520, easing = FastOutSlowInEasing),
        label = "healthProfileRing"
    )
    val trackColor = if (isDark) DawakBrightBlue.copy(alpha = 0.20f) else DawakPrimaryBlue.copy(alpha = 0.14f)

    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = AccentTurquoise,
        elevatedSurface = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("health_profile_completion_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val strokePx = 7.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (animatedFraction > 0.005f) {
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(HealthProfileTealBright, AccentTurquoise, DawakBrightBlue)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedFraction,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Text(
                    text = "$percent%",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) HealthProfileTealBright else AccentTealDeep
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.healthProfileCompletionTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = if (isComplete) {
                        strings.healthProfileCompleteAll
                    } else {
                        "${strings.healthProfileMissingPrefix} $missingItemsText"
                    },
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = if (isComplete) {
                        if (isDark) AccentTurquoise else AccentTealDeep
                    } else {
                        dawakSecondaryTextColor(isDark)
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun HealthAccordionCard(
    title: String,
    summary: String,
    icon: ImageVector,
    accentColor: Color,
    expanded: Boolean,
    isDark: Boolean,
    reducedMotion: Boolean,
    headerTestTag: String,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(220, easing = FastOutSlowInEasing),
        label = "accordionChevron"
    )

    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = expanded,
        accentGlow = expanded,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(12.dp)
                    .testTag(headerTestTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isDark) accentColor else AccentTealDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        fontSize = 13.sp,
                        color = dawakSecondaryTextColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = dawakSecondaryTextColor(isDark),
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) fadeIn(tween(0)) else expandVertically(tween(240)) + fadeIn(tween(180)),
                exit = if (reducedMotion) fadeOut(tween(0)) else shrinkVertically(tween(200)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoyalSectionDivider(accentColor = accentColor.copy(alpha = 0.55f))
                    content()
                }
            }
        }
    }
}

@Composable
internal fun RemovableTealChip(
    label: String,
    removeContentDescription: String,
    isDark: Boolean,
    reducedMotion: Boolean,
    testTag: String? = null,
    onRemove: () -> Unit
) {
    val popScale = remember { Animatable(if (reducedMotion) 1f else 0.86f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val containerColor = if (isDark) Color(0xFF0E4F54) else AccentTealDeep
    val borderColor = if (isDark) HealthProfileTealBright.copy(alpha = 0.72f) else AccentTurquoise

    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = Modifier
            .height(36.dp)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = HealthProfileTealBright.copy(alpha = 0.35f),
                spotColor = HealthProfileTealBright.copy(alpha = 0.35f)
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DawakWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = removeContentDescription,
                tint = if (isDark) HealthProfileTealBright else DawakWhite.copy(alpha = 0.92f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
internal fun OutlineChoiceChip(
    label: String,
    isDark: Boolean,
    isAccentAction: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val bgColor = when {
        isAccentAction && isDark -> AccentTurquoise.copy(alpha = 0.14f)
        isAccentAction -> AccentTealDeep.copy(alpha = 0.08f)
        isDark -> DawakBrightBlue.copy(alpha = 0.10f)
        else -> Color(0xFFF3F8FF)
    }
    val borderColor = when {
        isAccentAction -> AccentTurquoise.copy(alpha = 0.60f)
        isDark -> Color(0xFF4778AA).copy(alpha = 0.50f)
        else -> Color(0xFFB3D1F2)
    }
    val textColor = when {
        isAccentAction && isDark -> HealthProfileTealBright
        isAccentAction -> AccentTealDeep
        else -> dawakBodyColor(isDark)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(36.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isAccentAction) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun InlineAddChipRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    addLabel: String,
    inputTestTag: String,
    confirmTestTag: String,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DawakTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            inputTestTag = inputTestTag,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onAdd,
            enabled = value.trim().isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentTealDeep,
                contentColor = DawakWhite
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag(confirmTestTag)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(addLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun DeleteAllHealthDataGlassDialog(
    strings: Strings,
    isDark: Boolean,
    isDeleting: Boolean,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isDeleting,
            dismissOnClickOutside = !isDeleting
        )
    ) {
        RoyalGlassCard(
            cornerRadius = 26.dp,
            isHighlighted = true,
            accentGlow = true,
            accentColor = StatusError,
            elevatedSurface = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("delete_all_health_data_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.22f else 0.12f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = strings.deleteAllHealthDataDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )

                Text(
                    text = strings.deleteAllHealthDataDialogWarning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = dawakBodyColor(isDark),
                    lineHeight = 20.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            dawakSecondaryTextColor(isDark).copy(alpha = 0.40f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cancel_delete_health_data_button")
                    ) {
                        Text(
                            text = strings.cancel,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakHeadingColor(isDark)
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusError,
                            contentColor = DawakWhite,
                            disabledContainerColor = StatusError.copy(alpha = 0.72f),
                            disabledContentColor = DawakWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_delete_health_data_button")
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(
                                color = DawakWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = strings.deleteConfirmButtonLabel,
                                fontWeight = FontWeight.Bold,
                                color = DawakWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DiscardHealthProfileChangesDialog(
    strings: Strings,
    isDark: Boolean,
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit
) {
    Dialog(onDismissRequest = onKeepEditing) {
        RoyalGlassCard(
            cornerRadius = 26.dp,
            isHighlighted = true,
            accentGlow = true,
            accentColor = AccentTurquoise,
            elevatedSurface = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("discard_health_profile_changes_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AccentTurquoise.copy(alpha = if (isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.40f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isDark) HealthProfileTealBright else AccentTealDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Text(
                    text = strings.discardChangesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )

                Text(
                    text = strings.discardChangesBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = dawakBodyColor(isDark),
                    lineHeight = 20.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onKeepEditing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("keep_editing_health_profile_button")
                    ) {
                        Text(
                            text = strings.keepEditingAction,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakHeadingColor(isDark)
                        )
                    }

                    Button(
                        onClick = onDiscard,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusError,
                            contentColor = DawakWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("discard_health_profile_button")
                    ) {
                        Text(
                            text = strings.discardAction,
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
internal fun FloatingHealthSaveBar(
    enabled: Boolean,
    showSuccessCheck: Boolean,
    isDark: Boolean,
    strings: Strings,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        showSuccessCheck -> AccentTealDeep
        enabled -> AccentTealDeep
        isDark -> Color(0xFF103052).copy(alpha = 0.86f)
        else -> Color(0xFFDCE8F7).copy(alpha = 0.92f)
    }
    val contentColor = when {
        showSuccessCheck || enabled -> DawakWhite
        isDark -> Color(0xFF93B3D6)
        else -> Color(0xFF607892)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (enabled || showSuccessCheck) {
                HealthProfileTealBright.copy(alpha = 0.72f)
            } else {
                dawakSecondaryTextColor(isDark).copy(alpha = 0.22f)
            }
        ),
        shadowElevation = if (enabled || showSuccessCheck) 8.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled && !showSuccessCheck, onClick = onSave)
            .testTag("save_health_profile_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (showSuccessCheck) strings.healthProfileSavedToast else strings.saveHealthProfileAction,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = contentColor
            )
        }
    }
}
