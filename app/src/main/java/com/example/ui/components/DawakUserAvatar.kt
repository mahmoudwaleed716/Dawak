package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.TeamMember
import com.example.data.findTeamMemberForUser
import com.example.data.local.AvatarSourceType
import com.example.data.local.UserEntity
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

val TeamRingTurquoise = Color(0xFF2DD4BF)
val TeamRingRoyalBlue = Color(0xFF258BE8)

/**
 * Single shared avatar component used across AccountScreen, DrawerHeroAccountCard,
 * DrawerContactExpansionCard, TopAppBar, BookingRequestCard, and OwnerDashboardScreen.
 */
@Composable
fun DawakUserAvatar(
    user: UserEntity?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    borderWidth: Dp = 2.dp,
    ringAccentColor: Color? = null,
    showGlow: Boolean = true,
    contentDescription: String? = null,
    previewAvatarIdOverride: String? = null,
    @DrawableRes defaultOverrideRes: Int? = null,
    testTagPrefix: String? = null
) {
    val teamMember = remember(user?.id, user?.role, user?.identifier, user?.name) {
        findTeamMemberForUser(user)
    }
    DawakUserAvatarRaw(
        photoPath = user?.profilePhotoPath.orEmpty(),
        avatarId = user?.avatarId.orEmpty(),
        activeAvatarType = user?.activeAvatarType ?: AvatarSourceType.DEFAULT,
        isOwner = user?.role == "owner",
        teamMember = teamMember,
        modifier = modifier,
        size = size,
        borderWidth = borderWidth,
        ringAccentColor = ringAccentColor,
        showGlow = showGlow,
        contentDescription = contentDescription ?: user?.name,
        previewAvatarIdOverride = previewAvatarIdOverride,
        defaultOverrideRes = defaultOverrideRes,
        testTagPrefix = testTagPrefix
    )
}

@Composable
fun DawakUserAvatarRaw(
    photoPath: String,
    avatarId: String,
    activeAvatarType: String,
    isOwner: Boolean = false,
    teamMember: TeamMember? = null,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    borderWidth: Dp = 2.dp,
    ringAccentColor: Color? = null,
    showGlow: Boolean = true,
    contentDescription: String? = null,
    previewAvatarIdOverride: String? = null,
    @DrawableRes defaultOverrideRes: Int? = null,
    testTagPrefix: String? = null
) {
    val context = LocalContext.current
    val photoFile = remember(photoPath) {
        if (photoPath.isNotBlank()) File(photoPath).takeIf { it.exists() && it.length() > 0L } else null
    }

    val isTeamPhotoLocked = teamMember != null &&
        previewAvatarIdOverride.isNullOrBlank() &&
        defaultOverrideRes == null

    val resolvedMode = when {
        !previewAvatarIdOverride.isNullOrBlank() -> AvatarSourceType.AVATAR
        activeAvatarType == AvatarSourceType.PHOTO && photoFile != null -> AvatarSourceType.PHOTO
        activeAvatarType == AvatarSourceType.AVATAR && DawakAvatarCatalog.findById(avatarId) != null -> AvatarSourceType.AVATAR
        photoFile != null && activeAvatarType != AvatarSourceType.DEFAULT && activeAvatarType != AvatarSourceType.AVATAR -> AvatarSourceType.PHOTO
        else -> AvatarSourceType.DEFAULT
    }

    val effectiveAvatarId = previewAvatarIdOverride?.takeIf { it.isNotBlank() } ?: avatarId
    val resolvedDrawableRes = when (resolvedMode) {
        AvatarSourceType.AVATAR -> DawakAvatarCatalog.resolveDrawable(effectiveAvatarId)
        else -> defaultOverrideRes ?: R.drawable.av_11_neutral_a
    }

    val ringBrush = remember(isTeamPhotoLocked, ringAccentColor, isOwner) {
        when {
            isTeamPhotoLocked -> Brush.linearGradient(listOf(TeamRingTurquoise, TeamRingRoyalBlue))
            ringAccentColor != null -> Brush.linearGradient(listOf(ringAccentColor, AccentCyan))
            isOwner -> Brush.linearGradient(listOf(AccentGold, DawakBrightBlue, AccentGoldDeep))
            else -> Brush.linearGradient(listOf(AccentCyan, DawakBrightBlue, DawakPrimaryBlue))
        }
    }
    val glowColor = when {
        isTeamPhotoLocked -> TeamRingTurquoise
        ringAccentColor != null -> ringAccentColor
        isOwner -> AccentGold
        else -> DawakBrightBlue
    }
    val modeTag = testTagPrefix?.let { "${it}_$resolvedMode" }
    val avatarSizePx = with(androidx.compose.ui.platform.LocalDensity.current) {
        size.roundToPx().coerceIn(48, 512)
    }

    Box(
        modifier = modifier
            .size(size)
            .then(if (modeTag != null) Modifier.testTag(modeTag) else Modifier)
            .drawBehind {
                if (showGlow) {
                    drawCircle(
                        color = glowColor.copy(alpha = 0.28f),
                        radius = this.size.minDimension * 0.56f
                    )
                }
            }
            .clip(CircleShape)
            .background(ringBrush)
            .padding(borderWidth)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isTeamPhotoLocked && teamMember != null) {
            TeamMemberPhoto(
                member = teamMember,
                shape = CircleShape,
                fallbackDrawableRes = resolvedDrawableRes,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentDescription = contentDescription ?: teamMember.fullNameEn
            )
        } else if (resolvedMode == AvatarSourceType.PHOTO && photoFile != null) {
            val request = remember(photoFile.absolutePath, photoFile.lastModified(), avatarSizePx) {
                ImageRequest.Builder(context)
                    .data(photoFile)
                    .size(avatarSizePx, avatarSizePx)
                    .precision(coil.size.Precision.INEXACT)
                    .crossfade(160)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            )
        } else {
            Image(
                painter = painterResource(id = resolvedDrawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

/**
 * Special larger profile avatar frame for the 6 Dawak team members on the My Profile screen:
 * - Larger diameter (`86.dp` default vs `68.dp` for regular customers)
 * - Slowly rotating turquoise (`#2DD4BF`) to royal blue (`#258BE8`) gradient ring
 * - Soft breathing glow + periodic lightweight sparkle/shimmer pass every few seconds
 * - Verified medical-cross badge attached to the bottom-end corner
 * - Uses [TeamMemberPhoto] with the wider head + shoulders crop from `TEAM_MEMBERS` (single source of truth)
 *   and falls back to the standard avatar if the member's photo is missing.
 */
@Composable
fun TeamMemberSpecialProfileAvatar(
    member: TeamMember,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 86.dp,
    borderWidth: Dp = 3.2.dp,
    testTagPrefix: String? = "account_header_avatar",
    onClick: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberPrefersReducedMotion() || BackgroundPerfMonitor.nonEssentialEffectsDisabled
    val transition = rememberInfiniteTransition(label = "teamProfileSpecialAvatar")

    val ringAngleDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "teamRingRotation"
    )

    val glowPulse by transition.animateFloat(
        initialValue = if (reducedMotion) 0.34f else 0.24f,
        targetValue = if (reducedMotion) 0.34f else 0.44f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "teamGlowPulse"
    )

    // Periodic sparkle/shimmer pass every ~4.2 seconds (active sweep during the first 30% of the cycle)
    val shimmerCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "teamSparklePass"
    )

    val modeTag = testTagPrefix?.let { "${it}_${AvatarSourceType.DEFAULT}" }
    val badgeSize = 26.dp

    Box(
        modifier = modifier
            .size(size)
            .then(if (modeTag != null) Modifier.testTag(modeTag) else Modifier)
            .testTag("team_special_avatar_frame")
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer rotating gradient ring + soft glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val radius = this.size.minDimension * 0.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                TeamRingTurquoise.copy(alpha = glowPulse),
                                TeamRingRoyalBlue.copy(alpha = glowPulse * 0.65f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius * 1.24f
                        ),
                        radius = radius * 1.22f
                    )
                }
        ) {
            // Rotating ring layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = ringAngleDeg }
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(
                                TeamRingTurquoise,
                                Color(0xFF5EEAD4),
                                TeamRingRoyalBlue,
                                Color(0xFF1D4ED8),
                                TeamRingTurquoise
                            )
                        )
                    )
            )

            // Portrait with periodic shimmer pass
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(borderWidth)
                    .clip(CircleShape)
                    .drawWithContent {
                        drawContent()
                        if (!reducedMotion && shimmerCycle in 0.04f..0.32f) {
                            val t = ((shimmerCycle - 0.04f) / 0.28f).coerceIn(0f, 1f)
                            val w = this.size.width
                            val h = this.size.height
                            val sweepX = -w * 0.6f + t * (w * 2.2f)
                            val bandW = w * 0.45f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.28f * (1f - kotlin.math.abs(t - 0.5f) * 1.6f).coerceIn(0f, 1f)),
                                        TeamRingTurquoise.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - bandW, 0f),
                                    end = Offset(sweepX + bandW, h)
                                )
                            )
                        }
                    }
            ) {
                TeamMemberPhoto(
                    member = member,
                    shape = CircleShape,
                    fallbackDrawableRes = R.drawable.av_11_neutral_a,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentDescription = contentDescription
                )
            }

            // Tiny orbiting sparkle dot on the ring during shimmer pass
            if (!reducedMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rad = (ringAngleDeg * Math.PI / 180.0)
                    val ringRadius = (this.size.minDimension * 0.5f) - (borderWidth.toPx() * 0.5f)
                    val sx = center.x + (ringRadius * cos(rad)).toFloat()
                    val sy = center.y + (ringRadius * sin(rad)).toFloat()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = 2.4.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        // Verified medical cross badge attached to bottom-end corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(badgeSize)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(TeamRingTurquoise, TeamRingRoyalBlue)
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (isDark) Color(0xFF071C33) else DawakWhite,
                    shape = CircleShape
                )
                .testTag("team_member_verified_badge"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val w = this.size.width
                val h = this.size.height
                val armThickness = w * 0.32f
                val armLength = w * 0.82f
                val corner = CornerRadius(armThickness * 0.28f, armThickness * 0.28f)

                // Vertical bar of medical cross
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset((w - armThickness) * 0.5f, (h - armLength) * 0.5f),
                    size = Size(armThickness, armLength),
                    cornerRadius = corner
                )
                // Horizontal bar of medical cross
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset((w - armLength) * 0.5f, (h - armThickness) * 0.5f),
                    size = Size(armLength, armThickness),
                    cornerRadius = corner
                )
            }
        }
    }
}

