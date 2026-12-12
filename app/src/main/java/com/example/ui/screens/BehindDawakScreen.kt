package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.ui.platform.LocalContext
import com.example.config.PharmacyConfig
import com.example.data.TEAM_MEMBERS
import com.example.data.TeamMember
import com.example.data.parseTeamAccentColor
import com.example.i18n.Strings
import com.example.ui.components.DawakLogoMark
import com.example.ui.components.Drawer3DTokens
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.TeamMemberPhoto
import com.example.ui.components.TeamMemberProfileSheet
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * "Behind Dawak | وراء دواك" — "The Formula / تركيبة دواك".
 * Full-screen team showcase rendered directly over the app's existing animated 4D background.
 * Renders entirely from [members] (defaults to [TEAM_MEMBERS]).
 */
@Composable
fun BehindDawakScreen(
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    members: List<TeamMember> = TEAM_MEMBERS
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current

    var selectedMemberIndex by remember { mutableStateOf<Int?>(null) }
    var showNovaBoltDialog by remember { mutableStateOf(false) }

    // Android Back closes the profile sheet or Nova Bolt dialog first,
    // and closes this screen when no overlay is open.
    BackHandler(enabled = selectedMemberIndex == null && !showNovaBoltDialog) {
        onBack()
    }

    val topBarBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val topBarDividerColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("behind_dawak_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Glass Top Bar (RTL-aware back arrow, title, existing animated Dawak logo mark)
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
                            .testTag("behind_dawak_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack,
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue,
                            modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                        )
                    }

                    Text(
                        text = strings.behindDawakTopBarTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )

                    DawakLogoMark(
                        size = if (seniorMode) 38.dp else 34.dp,
                        isDark = isDark,
                        interactive = !reducedMotion,
                        contentDescription = strings.pharmacyName,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }

                HorizontalDivider(
                    thickness = if (seniorMode) 2.dp else 1.dp,
                    color = topBarDividerColor
                )
            }

            if (members.isEmpty()) {
                // Friendly empty state if TEAM_MEMBERS is ever emptied
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RoyalGlassCard(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DawakLogoMark(size = 48.dp, isDark = isDark, interactive = false)
                            Text(
                                text = strings.behindDawakEmptyState,
                                style = MaterialTheme.typography.bodyLarge,
                                color = dawakHeadingColor(isDark),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val rows = remember(members) { members.chunked(2) }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("behind_dawak_grid"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 18.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Subtitle: "Team Nova Bolt" — clickable luminous glass pill opening the Nova Bolt dialog with electric spark animation
                    item(key = "behind_dawak_subtitle") {
                        val cyanGlow = Color(0xFF38D5F5)
                        var isSparking by remember { mutableStateOf(false) }
                        val titleInteraction = remember { MutableInteractionSource() }
                        val isTitlePressed by titleInteraction.collectIsPressedAsState()

                        LaunchedEffect(isSparking) {
                            if (isSparking) {
                                delay(350L)
                                isSparking = false
                            }
                        }

                        val titleScale by animateFloatAsState(
                            targetValue = if (isSparking) 1.08f else if (isTitlePressed && !reducedMotion) 0.95f else 1f,
                            animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh),
                            label = "novaBoltTitleScale"
                        )
                        val pillShape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .graphicsLayer {
                                            scaleX = titleScale
                                            scaleY = titleScale
                                            translationX = if (isSparking) ((Math.random() * 8 - 4).toFloat()) else 0f
                                            translationY = if (isSparking) ((Math.random() * 6 - 3).toFloat()) else 0f
                                        }
                                        .clip(pillShape)
                                        .background(
                                            when {
                                                seniorMode && isDark -> DawakTokens.SeniorDarkSurface
                                                seniorMode -> DawakTokens.SeniorLightSurface
                                                isSparking -> Color(0xFFFACC15).copy(alpha = 0.35f)
                                                isTitlePressed -> cyanGlow.copy(alpha = if (isDark) 0.24f else 0.18f)
                                                else -> cyanGlow.copy(alpha = if (isDark) 0.12f else 0.10f)
                                            }
                                        )
                                        .border(
                                            width = if (seniorMode) 1.5.dp else (if (isSparking) 2.dp else 1.dp),
                                            color = when {
                                                seniorMode && isDark -> DawakSkyBlue
                                                seniorMode -> DawakPrimaryBlue
                                                isSparking -> Color(0xFFFDE047)
                                                isTitlePressed -> cyanGlow.copy(alpha = 0.78f)
                                                else -> cyanGlow.copy(alpha = if (isDark) 0.38f else 0.34f)
                                            },
                                            shape = pillShape
                                        )
                                        .clickable(
                                            interactionSource = titleInteraction,
                                            indication = null,
                                            role = Role.Button
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isSparking = true
                                            showNovaBoltDialog = true
                                        }
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                        .testTag("behind_dawak_subtitle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.behindDawakSubtitle,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = if (seniorMode) 15.sp else 12.5.sp,
                                            letterSpacing = 3.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            shadow = if (seniorMode) null else Shadow(
                                                color = if (isSparking) Color(0xFFFEF08A) else cyanGlow.copy(alpha = if (isDark) 0.70f else 0.45f),
                                                offset = Offset.Zero,
                                                blurRadius = if (isSparking) 16f else 10f
                                            )
                                        ),
                                        color = when {
                                            seniorMode -> dawakHeadingColor(isDark)
                                            isSparking -> Color(0xFFFEF08A)
                                            isDark -> Color(0xFFC8F4FF)
                                            else -> Color(0xFF0E6C9C)
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 2-column tall vertical glass capsules (6 members = 3 rows)
                    itemsIndexed(
                        items = rows,
                        key = { rowIndex, rowMembers -> "row_${rowIndex}_${rowMembers.first().id}" }
                    ) { rowIndex, rowMembers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            rowMembers.forEachIndexed { colIndex, member ->
                                val memberIndex = rowIndex * 2 + colIndex
                                TeamCapsuleItem(
                                    member = member,
                                    index = memberIndex,
                                    language = language,
                                    isDark = isDark,
                                    reducedMotion = reducedMotion,
                                    onTap = { selectedMemberIndex = memberIndex },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowMembers.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Pharmacy Info Glass Card
                    item(key = "pharmacy_info_card") {
                        PharmacyInfoGlassCard(
                            language = language,
                            strings = strings,
                            onShowMessage = onShowMessage
                        )
                    }

                    // Footer: tiny centered muted "Dawak © 2026" with logo mark
                    item(key = "behind_dawak_footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .navigationBarsPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("behind_dawak_footer")
                                ) {
                                    DawakLogoMark(
                                        size = 20.dp,
                                        isDark = isDark,
                                        interactive = false,
                                        contentDescription = null
                                    )
                                    Text(
                                        text = strings.behindDawakFooterCopyright,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dawakSecondaryTextColor(isDark)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Glass Bottom Sheet Profile View
        val activeIndex = selectedMemberIndex
        if (activeIndex != null && members.isNotEmpty()) {
            TeamMemberProfileSheet(
                members = members,
                selectedIndex = activeIndex,
                language = language,
                strings = strings,
                onSelectIndex = { nextIndex -> selectedMemberIndex = nextIndex },
                onDismiss = { selectedMemberIndex = null },
                onShowMessage = onShowMessage
            )
        }

        if (showNovaBoltDialog) {
            NovaBoltDialog(
                language = language,
                strings = strings,
                onDismiss = { showNovaBoltDialog = false },
                onShowMessage = onShowMessage
            )
        }
    }
}

@Composable
private fun PharmacyInfoGlassCard(
    language: AppLanguage,
    strings: Strings,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR

    val cardAlpha = remember { Animatable(0f) }
    val cardShift = remember { Animatable(30f) }

    LaunchedEffect(Unit) {
        delay(300L)
        launch { cardAlpha.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
        launch { cardShift.animateTo(0f, tween(400, easing = FastOutSlowInEasing)) }
    }

    val items = listOf(
        Triple(Icons.Filled.HealthAndSafety, if (isArabic) "صاحبة الصيدلية" else "Pharmacy Owner", if (isArabic) "د. آية مطاوع" else "Dr. Aya Matawe'"),
        Triple(Icons.Filled.Medication, if (isArabic) "الصيدلي" else "Pharmacist", if (isArabic) "محمد وليد حجاج" else "Mohamed Walid Hegag"),
        Triple(Icons.Filled.LocationOn, if (isArabic) "العنوان" else "Address", if (isArabic) "شبين الكوم - كفر المصيلحة" else "Shebin El-Kom - Kafr El-Museilha")
    )

    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = true,
        accentGlow = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer {
                alpha = cardAlpha.value
                translationY = cardShift.value
            }
            .testTag("pharmacy_info_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isArabic) "صيدلية دواك" else "Dawak Pharmacy",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center
            )

            HorizontalDivider(
                color = (if (isDark) DawakSkyBlue else DawakPrimaryBlue).copy(alpha = 0.20f),
                thickness = 1.dp
            )

            items.forEachIndexed { idx, (icon, label, value) ->
                val itemAlpha = remember { Animatable(0f) }
                val itemShift = remember { Animatable(20f) }

                LaunchedEffect(Unit) {
                    delay(400L + (idx * 80L))
                    launch { itemAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
                    launch { itemShift.animateTo(0f, tween(300, easing = FastOutSlowInEasing)) }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = itemAlpha.value
                            translationY = itemShift.value
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val iconBg = when (idx) {
                        0 -> com.example.ui.theme.AccentRoseTop
                        1 -> Drawer3DTokens.IndigoTop
                        else -> Drawer3DTokens.TealTop
                    }
                    val iconBottom = when (idx) {
                        0 -> Color(0xFFE11D48)
                        1 -> Drawer3DTokens.IndigoBottom
                        else -> Drawer3DTokens.TealBottom
                    }

                    Icon3DBadge(
                        icon = icon,
                        topColor = iconBg,
                        bottomColor = iconBottom,
                        size = 42.dp,
                        iconSize = 20.dp,
                        cornerRadius = 14.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            RoyalGradientButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PharmacyConfig.PHARMACY_GEO_URI))
                    runCatching {
                        context.startActivity(intent)
                    }.onFailure {
                        onShowMessage(strings.behindDawakOpenLinkError)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("open_in_maps_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Map,
                    contentDescription = null,
                    tint = DawakWhite,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "فتح في الخرائط" else "Open in Maps",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }
        }
    }
}

@Composable
private fun TeamCapsuleItem(
    member: TeamMember,
    index: Int,
    language: AppLanguage,
    isDark: Boolean,
    reducedMotion: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val accent = remember(member.accent) { parseTeamAccentColor(member.accent) }

    // 1. Entry animation: fade + rise, 60ms stagger, max 400ms delay (transform & opacity only)
    val entryAlpha = remember { Animatable(0f) }
    val entryShiftPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 22.dp.toPx() }) }

    LaunchedEffect(member.id, reducedMotion) {
        val staggerMs = (index * 60L).coerceAtMost(400L)
        if (reducedMotion) {
            entryShiftPx.snapTo(0f)
            delay(staggerMs / 2L)
            entryAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        } else {
            delay(staggerMs)
            launch { entryAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
            launch { entryShiftPx.animateTo(0f, tween(380, easing = FastOutSlowInEasing)) }
        }
    }

    // 2. Idle vertical float ±4dp with slow varied durations (4–6s), disabled in reduced motion / Senior Mode
    val floatAmplitudePx = with(density) { 4.dp.toPx() }
    val idleFloatOffsetY = if (reducedMotion) {
        0f
    } else {
        val durationMs = 4000 + ((index * 370) % 1900) // 4.0s .. 5.9s
        val infiniteTransition = rememberInfiniteTransition(label = "capsuleFloat_$index")
        val initialSign = if (index % 2 == 0) -1f else 1f
        infiniteTransition.animateFloat(
            initialValue = initialSign * floatAmplitudePx,
            targetValue = -initialSign * floatAmplitudePx,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "capsuleFloatY_$index"
        ).value
    }

    // 3. Press scale (0.96f), accent glow opacity, and subtle touch-follow tilt (max ±6°) on pressed capsule only
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "capsulePressScale"
    )
    val glowOverlayAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 0.0f,
        animationSpec = tween(durationMillis = if (isPressed) 120 else 240),
        label = "capsuleGlowAlpha"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "capsuleTiltX"
    )
    val tiltY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltY,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "capsuleTiltY"
    )

    val capsuleShape = RoundedCornerShape(percent = 50)
    val shellGradient = when {
        seniorMode && isDark -> Brush.verticalGradient(
            listOf(DawakTokens.SeniorDarkSurface, DawakTokens.SeniorDarkSurfaceElevated)
        )
        seniorMode -> Brush.verticalGradient(
            listOf(DawakWhite, DawakWhite)
        )
        isDark -> Brush.verticalGradient(
            listOf(
                accent.copy(alpha = 0.22f),
                Color(0xA6082B50),
                Color(0xCC041A33)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                Color(0xF5FFFFFF),
                DawakSkyBlue.copy(alpha = 0.85f)
            )
        )
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = entryAlpha.value
                translationY = entryShiftPx.value + idleFloatOffsetY
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tall vertical glass CAPSULE
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    rotationX = tiltX
                    rotationY = tiltY
                    cameraDistance = 14f * density.density
                }
                .pointerInput(reducedMotion) {
                    if (reducedMotion) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val halfW = (size.width / 2f).coerceAtLeast(1f)
                        val halfH = (size.height / 2f).coerceAtLeast(1f)
                        val normX = ((down.position.x - halfW) / halfW).coerceIn(-1f, 1f)
                        val normY = ((down.position.y - halfH) / halfH).coerceIn(-1f, 1f)
                        targetTiltY = normX * 6f
                        targetTiltX = -normY * 6f

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                targetTiltX = 0f
                                targetTiltY = 0f
                                break
                            }
                            val nx = ((change.position.x - halfW) / halfW).coerceIn(-1f, 1f)
                            val ny = ((change.position.y - halfH) / halfH).coerceIn(-1f, 1f)
                            targetTiltY = nx * 6f
                            targetTiltX = -ny * 6f
                        }
                    }
                }
                .clip(capsuleShape)
                .background(shellGradient)
                .border(
                    width = if (seniorMode) 2.dp else 1.4.dp,
                    color = when {
                        seniorMode && isDark -> DawakSkyBlue
                        seniorMode -> DawakPrimaryBlue
                        isDark -> accent.copy(alpha = 0.68f)
                        else -> accent.copy(alpha = 0.72f)
                    },
                    shape = capsuleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTap()
                }
                .testTag("behind_dawak_capsule_${member.id}")
        ) {
            // Full-bleed face-cropped portrait filling the entire glass capsule
            TeamMemberPhoto(
                member = member,
                shape = capsuleShape,
                contentDescription = member.fullName(language),
                modifier = Modifier.fillMaxSize()
            )

            // Soft bottom gradient (transparent to dark navy) + subtle upper glass sheen (zero blur)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to DawakWhite.copy(alpha = if (seniorMode) 0f else if (isDark) 0.14f else 0.18f),
                            0.22f to Color.Transparent,
                            0.60f to Color.Transparent,
                            0.84f to DawakDarkNavy.copy(alpha = if (seniorMode) 0.25f else 0.42f),
                            1.0f to DawakDarkNavy.copy(alpha = if (seniorMode) 0.55f else 0.78f)
                        )
                    )
            )

            // Thin inner glass border framing the full-bleed portrait
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .border(
                        width = 1.dp,
                        color = DawakWhite.copy(alpha = if (isDark) 0.28f else 0.55f),
                        shape = capsuleShape
                    )
            )

            // Animated opacity accent glow overlay on press (GPU opacity only — no animated blur/shadow)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = glowOverlayAlpha }
                    .border(
                        width = 3.dp,
                        color = accent,
                        shape = capsuleShape
                    )
                    .background(accent.copy(alpha = 0.14f), capsuleShape)
            )
        }

        // First name (bold) + short role label (consistent size & alignment; wraps up to 2 centered lines without "...")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = member.firstName(language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = member.roleShort(language),
                style = MaterialTheme.typography.bodySmall,
                lineHeight = if (seniorMode) 20.sp else 16.sp,
                color = dawakSecondaryTextColor(isDark),
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true
            )
        }
    }
}

const val TEAM_NOVA_BOLT_FACEBOOK_URL = "https://www.facebook.com/share/1DLcQeAXZJ/"

@Composable
private fun NovaBoltDialog(
    language: AppLanguage,
    strings: Strings,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val isArabic = language == AppLanguage.AR

    val dialogAlpha = remember { Animatable(0f) }
    val dialogScale = remember { Animatable(if (reducedMotion) 1f else 0.88f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            dialogScale.snapTo(1f)
            dialogAlpha.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
        } else {
            launch { dialogAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            launch {
                dialogScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }

    val glowPulse = if (reducedMotion || seniorMode) {
        0.85f
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "novaBoltGlowPulse")
        pulseTransition.animateFloat(
            initialValue = 0.68f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "novaBoltGlowAlpha"
        ).value
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    alpha = dialogAlpha.value
                    scaleX = dialogScale.value
                    scaleY = dialogScale.value
                }
                .testTag("nova_bolt_dialog"),
            contentAlignment = Alignment.Center
        ) {
            RoyalGlassCard(
                cornerRadius = 28.dp,
                elevatedSurface = isDark,
                isHighlighted = true,
                accentGlow = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Small circular glass close button at top-end corner
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("nova_bolt_close_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) DawakSkyBlue.copy(alpha = 0.14f)
                                    else DawakPrimaryBlue.copy(alpha = 0.10f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDark) DawakSkyBlue.copy(alpha = 0.28f)
                                    else DawakPrimaryBlue.copy(alpha = 0.20f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.cancel,
                                tint = dawakHeadingColor(isDark),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = strings.behindDawakSubtitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                color = dawakHeadingColor(isDark),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Large Nova Bolt logo framed with a lightweight dual-tone soft glow
                        val logoFrameShape = RoundedCornerShape(22.dp)
                        val novaRed = Color(0xFFEF4444)
                        val novaBlue = Color(0xFF258BE8)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Soft ambient halo glow (GPU alpha only, zero heavy blur)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.42f)
                                    .graphicsLayer { alpha = glowPulse }
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                novaRed.copy(alpha = if (isDark) 0.34f else 0.22f),
                                                Color(0xFF38D5F5).copy(alpha = if (isDark) 0.28f else 0.18f),
                                                novaBlue.copy(alpha = if (isDark) 0.38f else 0.24f)
                                            )
                                        ),
                                        shape = RoundedCornerShape(26.dp)
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp)
                                    .aspectRatio(1.46f)
                                    .clip(logoFrameShape)
                                    .background(Color(0xFF04060A))
                                    .border(
                                        width = 1.5.dp,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                novaRed.copy(alpha = 0.72f),
                                                Color(0xFF38D5F5).copy(alpha = 0.75f),
                                                novaBlue.copy(alpha = 0.78f)
                                            )
                                        ),
                                        shape = logoFrameShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = com.example.R.drawable.nova_bolt_logo),
                                    contentDescription = strings.behindDawakSubtitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Text(
                            text = if (isArabic) "فريق التطوير والابتكار التقني" else "App Development & Innovation Team",
                            style = MaterialTheme.typography.bodyMedium,
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )

                        RoyalGradientButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(TEAM_NOVA_BOLT_FACEBOOK_URL)
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching {
                                    context.startActivity(intent)
                                }.onFailure {
                                    onShowMessage(strings.behindDawakOpenLinkError)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("nova_bolt_facebook_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = DawakWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "زيارة صفحتنا على فيسبوك" else "Visit our Facebook page",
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
}
