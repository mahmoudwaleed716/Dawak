package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FirstAidScreen(
    language: AppLanguage,
    strings: Strings,
    playIntroOnOpen: Boolean,
    onIntroFinished: () -> Unit,
    onBack: () -> Unit,
    onOpenEmergency: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()

    var showIntro by remember { mutableStateOf(playIntroOnOpen && !reducedMotion) }
    var selectedTopic by remember { mutableStateOf<FirstAidTopic?>(null) }
    val gridState = rememberLazyGridState()

    ObserveScrollForBackgroundPerf(
        isScrollInProgress = gridState.isScrollInProgress,
        scrollIndex = gridState.firstVisibleItemIndex,
        scrollOffsetPx = gridState.firstVisibleItemScrollOffset
    )

    BackHandler {
        if (selectedTopic != null) {
            selectedTopic = null
        } else {
            if (showIntro) {
                showIntro = false
                onIntroFinished()
            }
            onBack()
        }
    }

    val headerBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val headerBorder = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("first_aid_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = if (seniorMode) 64.dp else 58.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Spacer to balance back button on the right
                    Spacer(modifier = Modifier.width(48.dp))

                    // Center: Title & Subtitle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = strings.firstAidMenu,
                            style = if (seniorMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.firstAidSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Right: Back arrow
                    IconButton(
                        onClick = {
                            if (selectedTopic != null) {
                                selectedTopic = null
                            } else {
                                if (showIntro) {
                                    showIntro = false
                                    onIntroFinished()
                                }
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("first_aid_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack,
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue,
                            modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                        )
                    }
                }

                HorizontalDivider(
                    thickness = if (seniorMode) 2.dp else 1.dp,
                    color = headerBorder
                )
            }

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = selectedTopic,
                    transitionSpec = {
                        (slideInHorizontally(
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> if (layoutDirection == LayoutDirection.Rtl) -fullWidth else fullWidth }
                        ) + fadeIn(tween(200))).togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                targetOffsetX = { fullWidth -> if (layoutDirection == LayoutDirection.Rtl) fullWidth else -fullWidth }
                            ) + fadeOut(tween(160))
                        )
                    },
                    label = "firstAidScreenSwitch"
                ) { topic ->
                    if (topic != null) {
                        FirstAidDetailScreen(
                            topic = topic,
                            language = language,
                            strings = strings,
                            isDark = isDark,
                            seniorMode = seniorMode,
                            onBack = { selectedTopic = null }
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Emergency banner
                            RoyalGlassCard(
                                cornerRadius = 24.dp,
                                isHighlighted = true,
                                accentColor = Color(0xFFEF4444),
                                accentGlow = true,
                                contentPadding = PaddingValues(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenEmergency()
                                    }
                                    .testTag("first_aid_emergency_banner")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                                                )
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = DawakWhite.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(16.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = DawakWhite,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (language == AppLanguage.AR) "وقت الطوارئ" else "Emergency Time",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dawakHeadingColor(isDark)
                                        )
                                        Text(
                                            text = if (language == AppLanguage.AR) "الأرقام السريعة للطوارئ والإسعاف (123, 105, 180...)" else "Quick emergency hotlines (123, 105, 180...)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = dawakSecondaryTextColor(isDark)
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                val introAnim = remember { Animatable(if (showIntro) 0f else 1f) }

                                LaunchedEffect(showIntro) {
                                    if (showIntro) {
                                        introAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 4500, easing = LinearEasing)
                                        )
                                        showIntro = false
                                        onIntroFinished()
                                    }
                                }

                                val p = introAnim.value

                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("first_aid_grid")
                                ) {
                                     itemsIndexed(
                                        items = FIRST_AID_TOPICS,
                                        key = { _, t -> "topic_card_${t.id}" },
                                        span = { idx, _ ->
                                            if (idx == FIRST_AID_TOPICS.size - 1) GridItemSpan(2) else GridItemSpan(1)
                                        }
                                    ) { idx, topic ->
                                        FirstAidCardItem(
                                            topic = topic,
                                            index = idx,
                                            isDark = isDark,
                                            seniorMode = seniorMode,
                                            showIntro = showIntro,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedTopic = topic
                                            }
                                        )
                                    }
                                }

                                // Bottom road ambulance intro overlay
                                if (showIntro) {
                                    FirstAidBottomRoadAmbulanceOverlay(
                                        progress = p,
                                        isDark = isDark,
                                        language = language,
                                        onSkip = {
                                            scope.launch {
                                                introAnim.snapTo(1f)
                                            }
                                            showIntro = false
                                            onIntroFinished()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Fixed bottom note
            FirstAidFixedDisclaimerBar(
                isDark = isDark,
                seniorMode = seniorMode
            )
        }
    }
}

@Composable
private fun FirstAidCardItem(
    topic: FirstAidTopic,
    index: Int,
    isDark: Boolean,
    seniorMode: Boolean,
    showIntro: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cardAlpha = remember { Animatable(if (showIntro) 0f else 1f) }
    val cardScale = remember { Animatable(if (showIntro) 0.85f else 1f) }
    val cardTranslateY = remember { Animatable(if (showIntro) 24f else 0f) }

    LaunchedEffect(showIntro) {
        if (!showIntro) {
            delay(index * 90L)
            launch {
                cardAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
            }
            launch {
                cardScale.animateTo(
                    1f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                cardTranslateY.animateTo(
                    0f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        } else {
            cardAlpha.snapTo(0f)
            cardScale.snapTo(0.85f)
            cardTranslateY.snapTo(24f)
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "firstAidCardPressScale_${topic.id}"
    )

    val combinedScale = pressScale * cardScale.value

    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = isPressed,
        accentColor = topic.accent,
        accentGlow = isPressed,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
                alpha = cardAlpha.value
                translationY = cardTranslateY.value
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("first_aid_card_${topic.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val iconBoxSize = if (seniorMode) 50.dp else 44.dp
            Box(
                modifier = Modifier
                    .size(iconBoxSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                topic.accent.copy(alpha = if (isDark) 0.5f else 0.38f),
                                topic.accent.copy(alpha = if (isDark) 0.25f else 0.18f)
                            )
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = topic.accent.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (topic.emoji != null) {
                    Text(
                        text = topic.emoji,
                        fontSize = if (seniorMode) 26.sp else 22.sp
                    )
                } else if (topic.fallbackIcon != null) {
                    Icon(
                        imageVector = topic.fallbackIcon,
                        contentDescription = null,
                        tint = topic.accent,
                        modifier = Modifier.size(if (seniorMode) 26.dp else 22.dp)
                    )
                }
            }

            Text(
                text = topic.title,
                style = if (seniorMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Start
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = dawakSecondaryTextColor(isDark),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FirstAidDetailScreen(
    topic: FirstAidTopic,
    language: AppLanguage,
    strings: Strings,
    isDark: Boolean,
    seniorMode: Boolean,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "detail_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(if (isDark) DawakSkyBlue.copy(alpha = 0.15f) else DawakPrimaryBlue.copy(alpha = 0.08f))
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack,
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }

                    Text(
                        text = topic.title,
                        style = if (seniorMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = dawakHeadingColor(isDark),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            itemsIndexed(topic.bullets) { idx, bullet ->
                val isLastStep = idx == topic.bullets.size - 1

                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    isHighlighted = isLastStep,
                    accentColor = if (isLastStep) Color(0xFFEF4444) else topic.accent,
                    accentGlow = isLastStep,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (seniorMode) 40.dp else 36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        if (isLastStep) listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                                        else listOf(topic.accent, topic.accent.copy(alpha = 0.7f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = DawakWhite
                            )
                        }

                        Text(
                            text = bullet,
                            style = if (seniorMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (isLastStep) (if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)) else dawakBodyColor(isDark),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "when_to_call_box") {
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    isHighlighted = true,
                    accentColor = Color(0xFFEF4444),
                    accentGlow = true,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Emergency,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.AR) "متى تتصل بالطوارئ؟" else "When to call Emergency?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                            )
                            Text(
                                text = if (language == AppLanguage.AR) "في حالة عدم التحسن أو ظهور أعراض حادة وصعوبة في التنفس، اتصل بالإسعاف 123 فوراً." else "If condition worsens or severe symptoms / breathing difficulty occur, call ambulance 123 immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FirstAidBottomRoadAmbulanceOverlay(
    progress: Float,
    isDark: Boolean,
    language: AppLanguage,
    onSkip: () -> Unit
) {
    val density = LocalDensity.current

    val overlayBg = if (isDark) DawakTokens.DarkGlassElevated.copy(alpha = 0.92f) else DawakTokens.LightGlassElevated.copy(alpha = 0.92f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(overlayBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onSkip() },
        contentAlignment = Alignment.TopCenter
    ) {
        val speechBubbleAlpha = if (progress > 0.88f) 1f - ((progress - 0.88f) / 0.12f) else 1f
        val bubbleText = if (language == AppLanguage.AR) {
            "إسعافات أولية سريعة وبسيطة للتصرف الهادئ في المواقف اليومية"
        } else {
            "Quick & simple first aid for calm action in daily situations"
        }

        // Banner positioned at the top in the header/upper area, well above the road at the bottom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .graphicsLayer { alpha = speechBubbleAlpha },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) DawakTokens.DarkGlassElevated else DawakWhite,
                border = BorderStroke(1.dp, DawakSkyBlue.copy(alpha = 0.4f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Text(
                    text = bubbleText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Road at the bottom
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val roadH = with(density) { 90.dp.toPx() }
            val ambW = with(density) { 160.dp.toPx() }
            val ambH = with(density) { 75.dp.toPx() }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val w = size.width
                val h = size.height
                val p = progress

                val fadeAlpha = if (p > 0.88f) {
                    1f - ((p - 0.88f) / 0.12f)
                } else {
                    1f
                }

                // Bottom Road Strip
                drawRect(
                    color = Color(0xFF1E293B).copy(alpha = fadeAlpha),
                    topLeft = Offset(0f, h - roadH),
                    size = Size(w, roadH)
                )

                // Road Edge Glow
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.4f * fadeAlpha), Color.Transparent),
                        startY = h - roadH - 10f,
                        endY = h - roadH
                    ),
                    topLeft = Offset(0f, h - roadH - 10f),
                    size = Size(w, 10f)
                )

                // Dashed Center Line scrolling
                val dashLen = 24.dp.toPx()
                val dashGap = 16.dp.toPx()
                val scrollOffset = (p * 1200f) % (dashLen + dashGap)
                var dashX = -dashLen + scrollOffset
                val dashY = h - roadH / 2f - 3f

                while (dashX < w + dashLen) {
                    drawRect(
                        color = DawakWhite.copy(alpha = 0.8f * fadeAlpha),
                        topLeft = Offset(dashX, dashY),
                        size = Size(dashLen, 5.dp.toPx())
                    )
                    dashX += dashLen + dashGap
                }

                // Ambulance driving horizontally along the bottom road (NO blue glow whatsoever)
                val startX = -ambW - 50f
                val endX = w + ambW + 50f
                val currentX = startX + (endX - startX) * p
                val currentY = h - roadH - ambH + 12f

                val bodyCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())

                // Ambulance white body
                drawRoundRect(
                    color = Color(0xFFF8FAFC).copy(alpha = fadeAlpha),
                    topLeft = Offset(currentX, currentY),
                    size = Size(ambW, ambH),
                    cornerRadius = bodyCorner
                )

                // Red stripe
                drawRect(
                    color = Color(0xFFEF4444).copy(alpha = fadeAlpha),
                    topLeft = Offset(currentX, currentY + ambH * 0.45f),
                    size = Size(ambW, ambH * 0.24f)
                )

                // Red cross emblem
                val crossCx = currentX + ambW * 0.65f
                val crossCy = currentY + ambH * 0.57f
                val armLen = 18.dp.toPx()
                val armThick = 5.dp.toPx()
                drawRect(
                    color = Color(0xFFEF4444).copy(alpha = fadeAlpha),
                    topLeft = Offset(crossCx - armLen / 2f, crossCy - armThick / 2f),
                    size = Size(armLen, armThick)
                )
                drawRect(
                    color = Color(0xFFEF4444).copy(alpha = fadeAlpha),
                    topLeft = Offset(crossCx - armThick / 2f, crossCy - armLen / 2f),
                    size = Size(armThick, armLen)
                )

                // Windshield
                drawRoundRect(
                    color = Color(0xFF0F172A).copy(alpha = 0.85f * fadeAlpha),
                    topLeft = Offset(currentX + ambW * 0.65f, currentY + ambH * 0.15f),
                    size = Size(ambW * 0.28f, ambH * 0.4f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Headlights
                drawCircle(
                    color = Color(0xFFFEF08A).copy(alpha = 0.9f * fadeAlpha),
                    radius = 6.dp.toPx(),
                    center = Offset(currentX + ambW - 12.dp.toPx(), currentY + ambH * 0.7f)
                )

                // Siren light bar on top (alternating blue/red)
                val barW = ambW * 0.4f
                val barH = 10.dp.toPx()
                val barX = currentX + ambW * 0.3f
                val barY = currentY - barH

                drawRoundRect(
                    color = Color(0xFF334155).copy(alpha = fadeAlpha),
                    topLeft = Offset(barX, barY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                val isRedSiren = ((System.currentTimeMillis() / 150) % 2) == 0L
                val leftSirenColor = if (isRedSiren) Color(0xFFEF4444) else Color(0xFF38BDF8)
                val rightSirenColor = if (isRedSiren) Color(0xFF38BDF8) else Color(0xFFEF4444)

                drawRoundRect(
                    color = leftSirenColor.copy(alpha = fadeAlpha),
                    topLeft = Offset(barX + 2f, barY + 2f),
                    size = Size(barW / 2f - 3f, barH - 4f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawRoundRect(
                    color = rightSirenColor.copy(alpha = fadeAlpha),
                    topLeft = Offset(barX + barW / 2f + 1f, barY + 2f),
                    size = Size(barW / 2f - 3f, barH - 4f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )

                // Visible wheels rotating
                val wheelR = 14.dp.toPx()
                val wheelY = currentY + ambH
                val leftWheelX = currentX + ambW * 0.25f
                val rightWheelX = currentX + ambW * 0.75f

                drawCircle(
                    color = Color(0xFF0F172A).copy(alpha = fadeAlpha),
                    radius = wheelR,
                    center = Offset(leftWheelX, wheelY)
                )
                drawCircle(
                    color = Color(0xFF94A3B8).copy(alpha = fadeAlpha),
                    radius = wheelR * 0.5f,
                    center = Offset(leftWheelX, wheelY)
                )

                drawCircle(
                    color = Color(0xFF0F172A).copy(alpha = fadeAlpha),
                    radius = wheelR,
                    center = Offset(rightWheelX, wheelY)
                )
                drawCircle(
                    color = Color(0xFF94A3B8).copy(alpha = fadeAlpha),
                    radius = wheelR * 0.5f,
                    center = Offset(rightWheelX, wheelY)
                )
            }
        }
    }
}

@Composable
private fun FirstAidFixedDisclaimerBar(
    isDark: Boolean,
    seniorMode: Boolean
) {
    val barBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val barBorder = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
            .navigationBarsPadding()
            .testTag("first_aid_fixed_notice")
    ) {
        HorizontalDivider(
            thickness = if (seniorMode) 2.dp else 1.dp,
            color = barBorder
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (seniorMode) 14.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                modifier = Modifier.size(if (seniorMode) 20.dp else 17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = FIRST_AID_FIXED_NOTICE,
                style = if (seniorMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center
            )
        }
    }
}
