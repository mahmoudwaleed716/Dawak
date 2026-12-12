package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.TeamMember
import com.example.data.computeFaceCropTransform
import com.example.data.isValidHttpsTeamUrl
import com.example.data.parseTeamAccentColor
import kotlin.math.roundToInt
import com.example.i18n.Strings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.launch

/**
 * Checks whether the team member's photo asset exists in `assets/team/` and is a readable image.
 */
fun isTeamMemberPhotoAvailable(context: Context, member: TeamMember): Boolean =
    readTeamMemberAssetDimensions(context, member) != null

/**
 * Reads the intrinsic dimensions of `assets/team/${member.photo}` without decoding pixel memory.
 * Returns `null` if [TeamMember.photo] is blank or the asset is missing.
 */
private val teamAssetDimensionsCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Float, Float>>()

fun readTeamMemberAssetDimensions(context: Context, member: TeamMember): Pair<Float, Float>? {
    val fileName = member.photo.trim()
    if (fileName.isEmpty()) return null
    teamAssetDimensionsCache[fileName]?.let { return it }
    return try {
        context.assets.open("team/$fileName").use { stream ->
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(stream, null, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                (opts.outWidth.toFloat() to opts.outHeight.toFloat()).also {
                    teamAssetDimensionsCache[fileName] = it
                }
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Shared face-focused team portrait renderer used by the grid capsules, the profile sheet,
 * and all team member avatars across the app (My Profile, Top Bar, Side Menu, Pharmacist Chat).
 *
 * Uses the same wider head + shoulders crop via [computeFaceCropTransform] from [TeamMember.faceX],
 * [TeamMember.faceY], and [TeamMember.faceW]. If a member's photo is missing, falls back cleanly to
 * the standard avatar drawable ([fallbackDrawableRes]).
 */
@Composable
fun TeamMemberPhoto(
    member: TeamMember,
    shape: Shape,
    modifier: Modifier = Modifier,
    contentDescription: String,
    @DrawableRes fallbackDrawableRes: Int = R.drawable.av_11_neutral_a
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val initialDimensions = remember(context, member.photo) {
        readTeamMemberAssetDimensions(context, member)
    }
    var imageIntrinsicSize by remember(member.photo) { mutableStateOf(initialDimensions) }
    var loadError by remember(member.photo) { mutableStateOf(initialDimensions == null && member.photo.isBlank()) }

    val hasValidAsset = initialDimensions != null && !loadError

    val revealAlpha by animateFloatAsState(
        targetValue = if (imageIntrinsicSize != null) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "teamPhotoReveal"
    )

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(if (isDark) Color(0xFF0A2A4F) else DawakSkyBlue.copy(alpha = 0.55f)),
        contentAlignment = Alignment.TopStart
    ) {
        if (!hasValidAsset) {
            Image(
                painter = painterResource(id = fallbackDrawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .testTag("team_photo_fallback_${member.id}")
            )
        } else {
            val frameWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val frameHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val decodeEdgePx = (maxOf(frameWidthPx, frameHeightPx) * 2.4f).roundToInt().coerceIn(220, 720)
            val imageRequest = remember(context, member.photo, decodeEdgePx) {
                ImageRequest.Builder(context)
                    .data(member.assetUri())
                    .size(Size(decodeEdgePx, decodeEdgePx))
                    .precision(coil.size.Precision.INEXACT)
                    .crossfade(false)
                    .build()
            }

            val crop = remember(
                frameWidthPx,
                frameHeightPx,
                imageIntrinsicSize,
                member.faceX,
                member.faceY,
                member.faceW,
                member.safeMinX,
                member.safeMaxX,
                member.safeCircleRadius
            ) {
                imageIntrinsicSize?.let { (imgW, imgH) ->
                    computeFaceCropTransform(
                        frameWidthPx = frameWidthPx,
                        frameHeightPx = frameHeightPx,
                        imageWidthPx = imgW,
                        imageHeightPx = imgH,
                        faceX = member.faceX,
                        faceY = member.faceY,
                        faceW = member.faceW,
                        safeMinX = member.safeMinX,
                        safeMaxX = member.safeMaxX,
                        safeCircleRadius = member.safeCircleRadius
                    )
                }
            }

            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.FillBounds,
                onSuccess = { success ->
                    val drawable = success.result.drawable
                    val intrinsicW = drawable.intrinsicWidth.toFloat().takeIf { it > 0f }
                        ?: success.painter.intrinsicSize.width
                    val intrinsicH = drawable.intrinsicHeight.toFloat().takeIf { it > 0f }
                        ?: success.painter.intrinsicSize.height
                    if (intrinsicW > 0f && intrinsicH > 0f) {
                        imageIntrinsicSize = intrinsicW to intrinsicH
                    }
                },
                onError = {
                    loadError = true
                },
                modifier = Modifier.layout { measurable, _ ->
                    val targetW = (crop?.renderWidthPx ?: frameWidthPx).roundToInt().coerceAtLeast(1)
                    val targetH = (crop?.renderHeightPx ?: frameHeightPx).roundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(targetW, targetH))
                    val outW = frameWidthPx.roundToInt().coerceAtLeast(1)
                    val outH = frameHeightPx.roundToInt().coerceAtLeast(1)
                    layout(outW, outH) {
                        placeable.placeWithLayer(0, 0) {
                            if (crop != null) {
                                translationX = crop.offsetXPx
                                translationY = crop.offsetYPx
                            }
                            alpha = revealAlpha
                        }
                    }
                }
            )
        }
    }
}

/**
 * Glass bottom sheet (~75% screen height) showcasing a selected team member ("active ingredient").
 * Supports swipe-left/right and arrow-button navigation (RTL-aware), swipe-down / backdrop / X close,
 * Android back handling, and independent verified https:// social buttons.
 */
@Composable
fun TeamMemberProfileSheet(
    members: List<TeamMember>,
    selectedIndex: Int,
    language: AppLanguage,
    strings: Strings,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (members.isEmpty()) return

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val safeIndex = selectedIndex.coerceIn(0, members.lastIndex)
    val member = members[safeIndex]
    val accent = remember(member.accent) { parseTeamAccentColor(member.accent) }

    // Direction for horizontal cross-fade slide (+1 = next, -1 = previous)
    var navDirection by remember { mutableIntStateOf(1) }

    // Open/close transform + opacity animation (~350ms ease-out)
    val openProgress = remember { Animatable(0f) }
    var verticalDragPx by remember { mutableFloatStateOf(0f) }
    var horizontalDragAccum by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            openProgress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        } else {
            openProgress.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
        }
    }

    fun dismissSmoothly() {
        coroutineScope.launch {
            openProgress.animateTo(0f, tween(if (reducedMotion) 180 else 240, easing = FastOutSlowInEasing))
            onDismiss()
        }
    }

    fun goPrevious() {
        if (members.size <= 1) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navDirection = -1
        val prev = if (safeIndex == 0) members.lastIndex else safeIndex - 1
        onSelectIndex(prev)
    }

    fun goNext() {
        if (members.size <= 1) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navDirection = 1
        val next = if (safeIndex == members.lastIndex) 0 else safeIndex + 1
        onSelectIndex(next)
    }

    BackHandler(enabled = true) {
        dismissSmoothly()
    }

    val sheetCorner = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val sheetBgBrush = when {
        seniorMode && isDark -> Brush.verticalGradient(
            listOf(DawakTokens.SeniorDarkSurface, DawakTokens.SeniorDarkSurfaceElevated)
        )
        seniorMode -> Brush.verticalGradient(
            listOf(DawakWhite, DawakWhite)
        )
        isDark -> Brush.verticalGradient(
            listOf(Color(0xF50B3360), Color(0xFA041A33))
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xFAFFFFFF), Color(0xF7EBF5FF))
        )
    }
    val sheetBorderColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> accent.copy(alpha = 0.42f)
        else -> DawakPrimaryBlue.copy(alpha = 0.28f)
    }

    val slideDistancePx = with(density) { 420.dp.toPx() }
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val swipeThresholdPx = with(density) { 48.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("behind_dawak_profile_sheet_overlay"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Soft dim backdrop (tap to close)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = openProgress.value }
                .background(Color.Black.copy(alpha = if (isDark) 0.62f else 0.46f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissSmoothly() }
                )
                .testTag("behind_dawak_sheet_backdrop")
        )

        // Glass Bottom Sheet (~75% height)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.76f)
                .graphicsLayer {
                    val progressOffset = (1f - openProgress.value) * slideDistancePx
                    translationY = progressOffset + verticalDragPx.coerceAtLeast(0f)
                    alpha = openProgress.value.coerceIn(0f, 1f)
                }
                .clip(sheetCorner)
                .background(sheetBgBrush)
                .border(
                    width = if (seniorMode) 2.dp else 1.2.dp,
                    color = sheetBorderColor,
                    shape = sheetCorner
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume taps inside sheet so backdrop doesn't close */ }
                )
                .pointerInput(members.size, safeIndex, isRtl) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            val next = (verticalDragPx + dragAmount).coerceAtLeast(0f)
                            verticalDragPx = next
                        },
                        onDragEnd = {
                            if (verticalDragPx > dismissThresholdPx) {
                                dismissSmoothly()
                            } else {
                                verticalDragPx = 0f
                            }
                        },
                        onDragCancel = { verticalDragPx = 0f }
                    )
                }
                .pointerInput(members.size, safeIndex, isRtl) {
                    detectHorizontalDragGestures(
                        onDragStart = { horizontalDragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            horizontalDragAccum += dragAmount
                        },
                        onDragEnd = {
                            if (horizontalDragAccum <= -swipeThresholdPx) {
                                // Swiped toward left: Next in LTR, Previous in RTL
                                if (isRtl) goPrevious() else goNext()
                            } else if (horizontalDragAccum >= swipeThresholdPx) {
                                // Swiped toward right: Previous in LTR, Next in RTL
                                if (isRtl) goNext() else goPrevious()
                            }
                            horizontalDragAccum = 0f
                        },
                        onDragCancel = { horizontalDragAccum = 0f }
                    )
                }
                .navigationBarsPadding()
                .testTag("behind_dawak_profile_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag handle + Close (X) button row
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isDark) DawakSkyBlue.copy(alpha = 0.40f)
                                else DawakPrimaryBlue.copy(alpha = 0.30f)
                            )
                    )

                    IconButton(
                        onClick = { dismissSmoothly() },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .defaultMinSize(
                                minWidth = if (seniorMode) 56.dp else 48.dp,
                                minHeight = if (seniorMode) 56.dp else 48.dp
                            )
                            .testTag("behind_dawak_sheet_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.close,
                            tint = dawakHeadingColor(isDark),
                            modifier = Modifier.size(if (seniorMode) 28.dp else 22.dp)
                        )
                    }
                }

                // Animated member content (cross-fade + short RTL-aware horizontal slide ~250ms)
                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                        } else {
                            val sign = if (isRtl) -navDirection else navDirection
                            (fadeIn(tween(250, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { width ->
                                    (width / 5) * sign
                                }) togetherWith
                                (fadeOut(tween(210, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { width ->
                                        -(width / 5) * sign
                                    })
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "teamMemberContent"
                ) { index ->
                    val current = members[index.coerceIn(0, members.lastIndex)]
                    val currentAccent = remember(current.accent) { parseTeamAccentColor(current.accent) }

                    val hasLinkedin = isValidHttpsTeamUrl(current.linkedin)
                    val hasFacebook = isValidHttpsTeamUrl(current.facebook)

                    // Shared-element-style smooth expansion of the hero photo (~350ms ease-out)
                    val photoExpandScale = if (reducedMotion) 1f else (0.76f + 0.24f * openProgress.value)
                    val photoSize = if (seniorMode) 156.dp else 144.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (seniorMode) 14.dp else 12.dp)
                    ) {
                        // 1. Large photo with accent-colored glow ring (layered rings, zero blur)
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = photoExpandScale
                                    scaleY = photoExpandScale
                                    alpha = openProgress.value.coerceIn(0f, 1f)
                                }
                                .size(photoSize + 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Outer soft accent halo ring (transform/opacity only, no blur)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(currentAccent.copy(alpha = if (isDark) 0.16f else 0.14f))
                                    .border(
                                        width = 1.dp,
                                        color = currentAccent.copy(alpha = if (isDark) 0.42f else 0.35f),
                                        shape = CircleShape
                                    )
                            )
                            // Crisp inner ring + portrait
                            Box(
                                modifier = Modifier
                                    .size(photoSize + 6.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (seniorMode) 3.dp else 2.5.dp,
                                        color = if (seniorMode && !isDark) DawakPrimaryBlue else currentAccent,
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                            ) {
                                TeamMemberPhoto(
                                    member = current,
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxSize(),
                                    contentDescription = current.fullName(language)
                                )
                            }
                        }

                        // 2. Full name (large, bold)
                        Text(
                            text = current.fullName(language),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("behind_dawak_sheet_name")
                        )

                        // 3. Role as an accent-colored chip
                        val roleChipBg = when {
                            seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
                            seniorMode -> DawakSkyBlue
                            isDark -> currentAccent.copy(alpha = 0.18f)
                            else -> currentAccent.copy(alpha = 0.14f)
                        }
                        val roleChipBorder = when {
                            seniorMode && isDark -> DawakSkyBlue
                            seniorMode -> DawakPrimaryBlue
                            else -> currentAccent.copy(alpha = if (isDark) 0.65f else 0.55f)
                        }
                        val roleChipText = when {
                            seniorMode && isDark -> DawakWhite
                            seniorMode -> DawakDarkNavy
                            isDark -> Color(0xFFE6F8FF)
                            else -> DawakDarkNavy
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = roleChipBg,
                            border = BorderStroke(if (seniorMode) 1.5.dp else 1.dp, roleChipBorder),
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = current.role(language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = roleChipText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }

                        // 4. Short bio (max 4 lines in normal mode, comfortable line height)
                        Text(
                            text = current.bio(language),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = if (seniorMode) 26.sp else 23.sp,
                            color = dawakBodyColor(isDark),
                            textAlign = TextAlign.Center,
                            maxLines = if (seniorMode) 8 else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .testTag("behind_dawak_sheet_bio")
                        )

                        // 5. Independent social link buttons (render ONLY verified https:// links)
                        if (hasLinkedin || hasFacebook) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasLinkedin) {
                                    TeamSocialButton(
                                        badgeGlyph = "in",
                                        badgeColor = Color(0xFF0A66C2),
                                        label = strings.behindDawakLinkedinLabel,
                                        accentColor = currentAccent,
                                        isDark = isDark,
                                        modifier = if (hasFacebook) {
                                            Modifier.weight(1f)
                                        } else {
                                            Modifier.widthIn(min = 190.dp)
                                        }.testTag("behind_dawak_linkedin_btn"),
                                        onClick = {
                                            openVerifiedHttpsUrl(
                                                context = context,
                                                url = current.linkedin,
                                                errorToast = strings.behindDawakOpenLinkError,
                                                onShowMessage = onShowMessage
                                            )
                                        }
                                    )
                                }
                                if (hasFacebook) {
                                    TeamSocialButton(
                                        badgeGlyph = "f",
                                        badgeColor = Color(0xFF1877F2),
                                        label = strings.behindDawakFacebookLabel,
                                        accentColor = currentAccent,
                                        isDark = isDark,
                                        modifier = if (hasLinkedin) {
                                            Modifier.weight(1f)
                                        } else {
                                            Modifier.widthIn(min = 190.dp)
                                        }.testTag("behind_dawak_facebook_btn"),
                                        onClick = {
                                            openVerifiedHttpsUrl(
                                                context = context,
                                                url = current.facebook,
                                                errorToast = strings.behindDawakOpenLinkError,
                                                onShowMessage = onShowMessage
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Pagination dots + Previous / Next arrow buttons (RTL-aware)
                if (members.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { goPrevious() },
                            modifier = Modifier
                                .defaultMinSize(
                                    minWidth = if (seniorMode) 56.dp else 48.dp,
                                    minHeight = if (seniorMode) 56.dp else 48.dp
                                )
                                .testTag("behind_dawak_prev_member")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = strings.behindDawakPrevMemberDesc,
                                tint = dawakHeadingColor(isDark),
                                modifier = Modifier.size(if (seniorMode) 30.dp else 26.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            members.forEachIndexed { idx, item ->
                                val isActive = idx == safeIndex
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isActive) 22.dp else 8.dp,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    label = "teamDotWidth_$idx"
                                )
                                val dotAlpha by animateFloatAsState(
                                    targetValue = if (isActive) 1f else 0.36f,
                                    animationSpec = tween(220),
                                    label = "teamDotAlpha_$idx"
                                )
                                val itemAccent = remember(item.accent) { parseTeamAccentColor(item.accent) }
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(dotWidth)
                                        .clip(RoundedCornerShape(999.dp))
                                        .graphicsLayer { alpha = dotAlpha }
                                        .background(
                                            if (isActive) {
                                                if (seniorMode && !isDark) DawakPrimaryBlue else itemAccent
                                            } else {
                                                dawakSecondaryTextColor(isDark)
                                            }
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (idx != safeIndex) {
                                                navDirection = if (idx > safeIndex) 1 else -1
                                                onSelectIndex(idx)
                                            }
                                        }
                                )
                            }
                        }

                        IconButton(
                            onClick = { goNext() },
                            modifier = Modifier
                                .defaultMinSize(
                                    minWidth = if (seniorMode) 56.dp else 48.dp,
                                    minHeight = if (seniorMode) 56.dp else 48.dp
                                )
                                .testTag("behind_dawak_next_member")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = strings.behindDawakNextMemberDesc,
                                tint = dawakHeadingColor(isDark),
                                modifier = Modifier.size(if (seniorMode) 30.dp else 26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamSocialButton(
    badgeGlyph: String,
    badgeColor: Color,
    label: String,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val shape = RoundedCornerShape(16.dp)
    val bgColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakSkyBlue
        isDark -> DawakPrimaryBlue.copy(alpha = 0.24f)
        else -> DawakWhite
    }
    val borderColor = when {
        seniorMode && isDark -> DawakSkyBlue
        seniorMode -> DawakPrimaryBlue
        isDark -> accentColor.copy(alpha = 0.62f)
        else -> accentColor.copy(alpha = 0.55f)
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (seniorMode) 2.dp else 1.2.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = if (seniorMode) 56.dp else 48.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (seniorMode) 30.dp else 26.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeGlyph,
                        color = DawakWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (seniorMode) 14.sp else 13.sp,
                        lineHeight = 14.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun openVerifiedHttpsUrl(
    context: Context,
    url: String?,
    errorToast: String,
    onShowMessage: (String) -> Unit
) {
    if (!isValidHttpsTeamUrl(url)) return
    val safeUrl = url!!.trim()
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onShowMessage(errorToast)
    }
}
