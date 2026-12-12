package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.perf.VisualQualityMode
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.launch

/**
 * Full-screen "Visual quality / جودة العرض" page inside Settings in Dawak's Royal Blue Glass style.
 * Layout:
 * - Top bar with back arrow and title ("جودة العرض" / "Visual quality")
 * - Full-width Auto card on top (sparkles icon on start, title + subtitle, CheckCircle on end when selected)
 * - 3 equal-width cards below in a Row (High, Medium, Low) with icon, title, subtitle, and check mark when selected
 * - One helper line underneath explaining identical appearance across all options
 */
@Composable
fun VisualQualityScreen(
    selectedMode: VisualQualityMode,
    strings: Strings,
    onSelectMode: (VisualQualityMode) -> Unit,
    onBack: () -> Unit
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
            entryAlpha.animateTo(1f, tween(160))
        } else {
            launch { entryAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            launch { entryShiftPx.animateTo(0f, tween(220, easing = FastOutSlowInEasing)) }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visual_quality_screen")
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
                        .testTag("visual_quality_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.searchBack,
                        tint = if (activeIsDark) DawakWhite else DawakPrimaryBlue,
                        modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                    )
                }

                Text(
                    text = strings.drawerVisualQualityTitle,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Full-width Auto card on top
            AutoQualityCard(
                title = strings.visualQualityAutoTitle,
                subtitle = strings.visualQualityAutoDesc,
                selected = selectedMode == VisualQualityMode.AUTO,
                isDark = activeIsDark,
                seniorMode = seniorMode,
                reducedMotion = reducedMotion,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (selectedMode != VisualQualityMode.AUTO) {
                        onSelectMode(VisualQualityMode.AUTO)
                    }
                },
                modifier = Modifier.testTag("visual_quality_auto_option")
            )

            // 2. Row of 3 equal-width cards: High, Medium, Low
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TierQualityGridCard(
                    title = strings.visualQualityHighTitle,
                    subtitle = strings.visualQualityHighDesc,
                    icon = Icons.Filled.Speed,
                    selected = selectedMode == VisualQualityMode.HIGH,
                    isDark = activeIsDark,
                    seniorMode = seniorMode,
                    reducedMotion = reducedMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (selectedMode != VisualQualityMode.HIGH) {
                            onSelectMode(VisualQualityMode.HIGH)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("visual_quality_high_option")
                )

                TierQualityGridCard(
                    title = strings.visualQualityMediumTitle,
                    subtitle = strings.visualQualityMediumDesc,
                    icon = Icons.Filled.Tune,
                    selected = selectedMode == VisualQualityMode.MEDIUM,
                    isDark = activeIsDark,
                    seniorMode = seniorMode,
                    reducedMotion = reducedMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (selectedMode != VisualQualityMode.MEDIUM) {
                            onSelectMode(VisualQualityMode.MEDIUM)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("visual_quality_medium_option")
                )

                TierQualityGridCard(
                    title = strings.visualQualityLowTitle,
                    subtitle = strings.visualQualityLowDesc,
                    icon = Icons.Filled.BatterySaver,
                    selected = selectedMode == VisualQualityMode.LOW,
                    isDark = activeIsDark,
                    seniorMode = seniorMode,
                    reducedMotion = reducedMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (selectedMode != VisualQualityMode.LOW) {
                            onSelectMode(VisualQualityMode.LOW)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("visual_quality_low_option")
                )
            }

            // 3. Single helper line under the cards
            Text(
                text = strings.visualQualityHelperNote,
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(activeIsDark),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("visual_quality_helper_note")
            )
        }
    }
}

@Composable
private fun AutoQualityCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    isDark: Boolean,
    seniorMode: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val cardShape = RoundedCornerShape(DawakTokens.RadiusCard)

    val bgColor by animateColorAsState(
        targetValue = when {
            selected && isDark -> DawakBrightBlue.copy(alpha = 0.24f)
            selected -> DawakPrimaryBlue.copy(alpha = 0.13f)
            seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
            seniorMode -> DawakTokens.SeniorLightSurfaceElevated
            isDark -> DawakTokens.DarkGlassElevated
            else -> DawakTokens.LightGlassElevated
        },
        animationSpec = tween(180),
        label = "vqAutoBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> DawakBrightBlue
            seniorMode && isDark -> DawakTokens.SeniorDarkBorder
            seniorMode -> DawakTokens.SeniorLightBorder
            isDark -> DawakTokens.DarkGlassBorder
            else -> DawakTokens.LightGlassBorder
        },
        animationSpec = tween(180),
        label = "vqAutoBorder"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (seniorMode) 80.dp else 72.dp)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clip(cardShape)
            .background(bgColor, cardShape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = cardShape
            )
            .clickable(role = Role.RadioButton) {
                if (!reducedMotion) {
                    scope.launch {
                        scaleAnim.snapTo(0.97f)
                        scaleAnim.animateTo(
                            1f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (seniorMode) 46.dp else 42.dp)
                .clip(CircleShape)
                .background(
                    if (selected) DawakBrightBlue.copy(alpha = if (isDark) 0.34f else 0.20f)
                    else if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.55f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = if (selected) {
                    if (isDark) DawakSkyBlue else DawakPrimaryBlue
                } else {
                    if (isDark) DawakWhite.copy(alpha = 0.85f) else DawakPrimaryBlue.copy(alpha = 0.85f)
                },
                modifier = Modifier.size(22.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (selected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.28f) else DawakPrimaryBlue.copy(alpha = 0.28f),
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun TierQualityGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    seniorMode: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val cardShape = RoundedCornerShape(DawakTokens.RadiusCard)

    val bgColor by animateColorAsState(
        targetValue = when {
            selected && isDark -> DawakBrightBlue.copy(alpha = 0.24f)
            selected -> DawakPrimaryBlue.copy(alpha = 0.13f)
            seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
            seniorMode -> DawakTokens.SeniorLightSurfaceElevated
            isDark -> DawakTokens.DarkGlassElevated
            else -> DawakTokens.LightGlassElevated
        },
        animationSpec = tween(180),
        label = "vqGridBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> DawakBrightBlue
            seniorMode && isDark -> DawakTokens.SeniorDarkBorder
            seniorMode -> DawakTokens.SeniorLightBorder
            isDark -> DawakTokens.DarkGlassBorder
            else -> DawakTokens.LightGlassBorder
        },
        animationSpec = tween(180),
        label = "vqGridBorder"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = if (seniorMode) 134.dp else 120.dp)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clip(cardShape)
            .background(bgColor, cardShape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = cardShape
            )
            .clickable(role = Role.RadioButton) {
                if (!reducedMotion) {
                    scope.launch {
                        scaleAnim.snapTo(0.95f)
                        scaleAnim.animateTo(
                            1f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 14.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (seniorMode) 44.dp else 38.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) DawakBrightBlue.copy(alpha = if (isDark) 0.34f else 0.20f)
                        else if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.55f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    } else {
                        if (isDark) DawakWhite.copy(alpha = 0.85f) else DawakPrimaryBlue.copy(alpha = 0.85f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
