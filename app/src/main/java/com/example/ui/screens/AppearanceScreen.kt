package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.Strings
import com.example.ui.components.dawakSettingsSwitchColors
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.dawakDividerColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import kotlinx.coroutines.launch

/**
 * Calm full-screen "Appearance / المظهر" settings page rendered over the app's existing
 * animated 4D background.
 * Features:
 * 1. Three theme preview cards (Follow device, Light, Dark) with real miniature previews and glowing border/checkmark when selected.
 * 2. Senior / Elderly mode separate card with a live preview of larger text and buttons.
 */
@Composable
fun AppearanceScreen(
    isDark: Boolean,
    seniorModeEnabled: Boolean,
    strings: Strings,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleSeniorMode: (Boolean) -> Unit,
    onBack: () -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    val activeIsDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    BackHandler(enabled = true) {
        onBack()
    }

    val entryAlpha = remember { Animatable(0f) }
    val entryShiftPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 14.dp.toPx() }) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entryShiftPx.snapTo(0f)
            entryAlpha.animateTo(1f, tween(180))
        } else {
            launch { entryAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
            launch { entryShiftPx.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
        }
    }

    val topBarBg = when {
        seniorMode && activeIsDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        activeIsDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val topBarDivider = when {
        seniorMode && activeIsDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        activeIsDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    val aaScale by animateFloatAsState(
        targetValue = if (seniorModeEnabled) 1.34f else 1f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 120 else 240,
            easing = FastOutSlowInEasing
        ),
        label = "seniorAaPreviewScale"
    )
    val aaBgColor by animateColorAsState(
        targetValue = if (seniorModeEnabled) {
            DawakBrightBlue.copy(alpha = if (activeIsDark) 0.28f else 0.16f)
        } else {
            if (activeIsDark) DawakDarkNavy.copy(alpha = 0.55f)
            else DawakSkyBlue.copy(alpha = 0.50f)
        },
        animationSpec = tween(220),
        label = "seniorAaBg"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("appearance_screen")
    ) {
        // Glass Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(topBarBg)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (seniorMode) 64.dp else 58.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .defaultMinSize(
                            minWidth = if (seniorMode) 56.dp else 48.dp,
                            minHeight = if (seniorMode) 56.dp else 48.dp
                        )
                        .testTag("appearance_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.searchBack,
                        tint = if (activeIsDark) DawakWhite else DawakPrimaryBlue,
                        modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                    )
                }

                Text(
                    text = strings.drawerAppearanceTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(activeIsDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )

                Spacer(modifier = Modifier.size(if (seniorMode) 56.dp else 48.dp))
            }

            HorizontalDivider(
                thickness = if (seniorMode) 2.dp else 1.dp,
                color = topBarDivider
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .navigationBarsPadding()
                .graphicsLayer {
                    alpha = entryAlpha.value
                    translationY = entryShiftPx.value
                },
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Section 1: Theme (Three preview cards: Follow device, Light, Dark)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.appearanceThemeSection,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakSubheadingColor(activeIsDark),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemePreviewCard(
                        label = strings.themeSystem,
                        description = strings.themeSystemDesc,
                        icon = Icons.Filled.SettingsBrightness,
                        mode = ThemeMode.SYSTEM,
                        selected = themeMode == ThemeMode.SYSTEM,
                        appIsDark = activeIsDark,
                        reducedMotion = reducedMotion,
                        onClick = {
                            if (themeMode != ThemeMode.SYSTEM) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectThemeMode(ThemeMode.SYSTEM)
                            }
                        },
                        modifier = Modifier.testTag("appearance_theme_system_option")
                    )

                    ThemePreviewCard(
                        label = strings.themeLight,
                        description = strings.themeLightDesc,
                        icon = Icons.Filled.LightMode,
                        mode = ThemeMode.LIGHT,
                        selected = themeMode == ThemeMode.LIGHT,
                        appIsDark = activeIsDark,
                        reducedMotion = reducedMotion,
                        onClick = {
                            if (themeMode != ThemeMode.LIGHT) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectThemeMode(ThemeMode.LIGHT)
                            }
                        },
                        modifier = Modifier.testTag("appearance_theme_light_option")
                    )

                    ThemePreviewCard(
                        label = strings.themeDark,
                        description = strings.themeDarkDesc,
                        icon = Icons.Filled.DarkMode,
                        mode = ThemeMode.DARK,
                        selected = themeMode == ThemeMode.DARK,
                        appIsDark = activeIsDark,
                        reducedMotion = reducedMotion,
                        onClick = {
                            if (themeMode != ThemeMode.DARK) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectThemeMode(ThemeMode.DARK)
                            }
                        },
                        modifier = Modifier.testTag("appearance_theme_dark_option")
                    )
                }
            }

            // Section 2: Senior / Elderly Mode (Separate card with switch + live preview of larger text & buttons)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.seniorModeTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakSubheadingColor(activeIsDark),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                val cardBg = when {
                    seniorMode && activeIsDark -> DawakTokens.SeniorDarkSurface
                    seniorMode -> DawakTokens.SeniorLightSurface
                    activeIsDark -> DawakTokens.DarkGlassElevated
                    else -> DawakTokens.LightGlassTop
                }
                val cardBorder = when {
                    seniorMode && activeIsDark -> DawakTokens.SeniorDarkBorder
                    seniorMode -> DawakTokens.SeniorLightBorder
                    activeIsDark -> DawakTokens.DarkGlassBorder
                    else -> DawakTokens.LightGlassBorder
                }
                val cardShape = RoundedCornerShape(22.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(cardBg)
                        .border(if (seniorMode) 2.dp else 1.dp, cardBorder, cardShape)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = if (seniorMode) 64.dp else 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Switch) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleSeniorMode(!seniorModeEnabled)
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("appearance_senior_mode_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (seniorMode) 48.dp else 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DawakBrightBlue.copy(alpha = if (activeIsDark) 0.24f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessibilityNew,
                                    contentDescription = null,
                                    tint = if (activeIsDark) DawakSkyBlue else DawakPrimaryBlue,
                                    modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = strings.seniorModeTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(activeIsDark),
                                    maxLines = 2
                                )
                                Text(
                                    text = strings.appearanceSeniorDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakSecondaryTextColor(activeIsDark),
                                    maxLines = 2
                                )
                            }

                            Switch(
                                checked = seniorModeEnabled,
                                onCheckedChange = { checked ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleSeniorMode(checked)
                                },
                                colors = dawakSettingsSwitchColors(activeIsDark),
                                modifier = Modifier.testTag("appearance_senior_mode_toggle")
                            )
                        }

                        HorizontalDivider(
                            thickness = if (seniorMode) 1.5.dp else 0.8.dp,
                            color = dawakDividerColor(activeIsDark)
                        )

                        // Live "Aa" preview that grows smoothly when Senior Mode is turned on
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(aaBgColor)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("appearance_senior_aa_preview"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (seniorModeEnabled) DawakBrightBlue
                                            else if (activeIsDark) DawakPrimaryBlue.copy(alpha = 0.45f)
                                            else DawakWhite
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Aa",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (seniorModeEnabled || activeIsDark) DawakWhite else DawakPrimaryBlue,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = aaScale
                                            scaleY = aaScale
                                        }
                                    )
                                }
                            }

                            Text(
                                text = if (seniorModeEnabled) strings.seniorModeSubOn else strings.seniorModeSubOff,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (seniorModeEnabled) FontWeight.Bold else FontWeight.Medium,
                                color = dawakHeadingColor(activeIsDark),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    label: String,
    description: String,
    icon: ImageVector,
    mode: ThemeMode,
    selected: Boolean,
    appIsDark: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.98f else 1f,
        animationSpec = tween(140),
        label = "themeCardScale"
    )
    val cardBg = when {
        selected && appIsDark -> DawakBrightBlue.copy(alpha = 0.22f)
        selected -> DawakBrightBlue.copy(alpha = 0.12f)
        appIsDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassTop
    }
    val cardBorderColor = when {
        selected -> if (appIsDark) DawakSkyBlue else DawakBrightBlue
        appIsDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(cardBg)
            .border(
                width = if (selected) (if (seniorMode) 2.5.dp else 2.dp) else (if (seniorMode) 1.5.dp else 1.dp),
                color = cardBorderColor,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Real miniature preview swatch
            val previewDark = mode == ThemeMode.DARK || (mode == ThemeMode.SYSTEM && appIsDark)
            val swatchBrush = when (mode) {
                ThemeMode.SYSTEM -> Brush.horizontalGradient(
                    colors = listOf(DawakDeepestNavy, Color(0xFF144278), DawakSkyBlue, DawakWhite)
                )
                ThemeMode.DARK -> Brush.linearGradient(colors = listOf(DawakDeepestNavy, DawakDarkNavy))
                ThemeMode.LIGHT -> Brush.linearGradient(colors = listOf(DawakWhite, Color(0xFFF1F7FE)))
            }
            val swatchCard = when (mode) {
                ThemeMode.SYSTEM -> DawakPrimaryBlue.copy(alpha = 0.55f)
                ThemeMode.DARK -> Color(0xFF0E396A)
                ThemeMode.LIGHT -> DawakSkyBlue.copy(alpha = 0.72f)
            }
            val swatchLinePrimary = if (previewDark || mode == ThemeMode.SYSTEM) {
                DawakWhite.copy(alpha = 0.88f)
            } else {
                DawakDarkNavy.copy(alpha = 0.78f)
            }
            val swatchLineMuted = if (previewDark || mode == ThemeMode.SYSTEM) {
                DawakSkyBlue.copy(alpha = 0.52f)
            } else {
                DawakPrimaryBlue.copy(alpha = 0.35f)
            }

            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatchBrush)
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(swatchLinePrimary)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(DawakBrightBlue)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(swatchCard)
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(DawakBrightBlue)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(swatchLinePrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(swatchLineMuted)
                            )
                        }
                    }
                }
            }

            // Icon + Title + Description
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) {
                            if (appIsDark) DawakSkyBlue else DawakBrightBlue
                        } else {
                            dawakSecondaryTextColor(appIsDark)
                        },
                        modifier = Modifier.size(if (seniorMode) 22.dp else 18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(appIsDark)
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(appIsDark)
                )
            }

            // Selection Checkmark
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (appIsDark) DawakSkyBlue.copy(alpha = 0.25f) else DawakBrightBlue.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (appIsDark) DawakSkyBlue else DawakBrightBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
