package com.example.ui.screens

import android.graphics.Matrix
import android.graphics.SweepGradient as AndroidSweepGradient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.Strings
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.StatusError
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

enum class ServiceCategory {
    ALL,
    MEASUREMENTS,
    INJECTIONS,
    NURSING
}

enum class ServiceVectorType {
    HEART_PULSE,
    DROPLET,
    SYRINGE,
    MEDICAL_KIT,
    CHAT,
    STORE,
    HOME,
    CLOCK
}

@Stable
data class ServicesThemePalette(
    val gold: Color,
    val goldMuted: Color,
    val goldBorder: Color,
    val goldBgTint: Color,
    val goldPillText: Color,
    val goldPillBorder: Color,
    val heroInnerBg: Color,
    val heroSheen: Color,
    val title: Color,
    val subtitle: Color,
    val sectionLabel: Color,
    val chipSelectedBg: Color,
    val chipSelectedText: Color,
    val chipUnselectedBg: Color,
    val chipUnselectedText: Color,
    val chipUnselectedBorder: Color,
    val chatGradTop: Color,
    val chatGradBottom: Color,
    val chatBorder: Color,
    val chatAccentBlue: Color,
    val chatButtonText: Color,
    val chatAvailableDot: Color,
    val dashedGold: Color
)

@Composable
fun rememberServicesPalette(): ServicesThemePalette {
    val isDark = LocalIsDarkTheme.current
    val isSenior = LocalSeniorMode.current
    return remember(isDark, isSenior) {
        if (isDark) {
            ServicesThemePalette(
                gold = Color(0xFFE6C170),
                goldMuted = Color(0xFFBFA866),
                goldBorder = Color(0xFFE6C170).copy(alpha = if (isSenior) 0.72f else 0.45f),
                goldBgTint = Color(0xFFE6C170).copy(alpha = 0.08f),
                goldPillText = Color(0xFFE9DDB8),
                goldPillBorder = Color(0xFFE6C170).copy(alpha = if (isSenior) 0.65f else 0.40f),
                heroInnerBg = Color(0xFF08162C).copy(alpha = if (isSenior) 0.96f else 0.90f),
                heroSheen = Color.White.copy(alpha = 0.12f),
                title = Color(0xFFFFFFFF),
                subtitle = if (isSenior) Color(0xFFDCEEFF) else Color(0xFF9DB6DD),
                sectionLabel = if (isSenior) Color(0xFFDCEEFF) else Color(0xFF8FA6CC),
                chipSelectedBg = Color(0xFFE6C170),
                chipSelectedText = Color(0xFF0A1A33),
                chipUnselectedBg = Color(0xFF08162C).copy(alpha = 0.35f),
                chipUnselectedText = if (isSenior) Color(0xFFFFFFFF) else Color(0xFFBCD7FF),
                chipUnselectedBorder = if (isSenior) Color(0xFF6EA8FF) else Color(0xFF2A4A80),
                chatGradTop = Color(0xFF6EA8FF).copy(alpha = 0.30f),
                chatGradBottom = Color(0xFF6EA8FF).copy(alpha = 0.08f),
                chatBorder = Color(0xFF6EA8FF).copy(alpha = if (isSenior) 0.85f else 0.60f),
                chatAccentBlue = Color(0xFF6EA8FF),
                chatButtonText = Color(0xFF0A1A33),
                chatAvailableDot = Color(0xFF4FD08A),
                dashedGold = Color(0xFFE6C170).copy(alpha = if (isSenior) 0.72f else 0.50f)
            )
        } else {
            ServicesThemePalette(
                gold = Color(0xFF8F5E00),
                goldMuted = Color(0xFF704800),
                goldBorder = Color(0xFF8F5E00).copy(alpha = if (isSenior) 0.75f else 0.45f),
                goldBgTint = Color(0xFF8F5E00).copy(alpha = 0.08f),
                goldPillText = Color(0xFF6B4700),
                goldPillBorder = Color(0xFF8F5E00).copy(alpha = if (isSenior) 0.65f else 0.42f),
                heroInnerBg = Color(0xFFF6FAFF).copy(alpha = if (isSenior) 0.98f else 0.94f),
                heroSheen = Color(0xFF1E6FD9).copy(alpha = 0.08f),
                title = Color(0xFF0F2540),
                subtitle = Color(0xFF3E556B),
                sectionLabel = Color(0xFF3E556B),
                chipSelectedBg = Color(0xFF0F2540),
                chipSelectedText = Color(0xFFFFFFFF),
                chipUnselectedBg = Color(0xD9FFFFFF),
                chipUnselectedText = Color(0xFF1E3A5F),
                chipUnselectedBorder = if (isSenior) Color(0xFF1E6FD9) else Color(0xFF9BC0EB),
                chatGradTop = Color(0xFF1D6FD9).copy(alpha = 0.16f),
                chatGradBottom = Color(0xFFFFFFFF).copy(alpha = 0.90f),
                chatBorder = Color(0xFF1D6FD9).copy(alpha = if (isSenior) 0.80f else 0.48f),
                chatAccentBlue = Color(0xFF1D6FD9),
                chatButtonText = Color(0xFFFFFFFF),
                chatAvailableDot = Color(0xFF128A4E),
                dashedGold = Color(0xFF8F5E00).copy(alpha = if (isSenior) 0.75f else 0.50f)
            )
        }
    }
}

private data class ServiceTicketVisualPalette(
    val iconColor: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val borderColor: Color,
    val tileFill: Color,
    val tileBorder: Color
)

@Composable
private fun rememberServiceTicketPalette(serviceType: String): ServiceTicketVisualPalette {
    val isDark = LocalIsDarkTheme.current
    val isSenior = LocalSeniorMode.current
    return remember(serviceType, isDark, isSenior) {
        val (darkHex, lightHex, lightTint) = when (serviceType) {
            "blood_pressure" -> Triple(Color(0xFFFF7C98), Color(0xFFC21E4A), Color(0xFFFFF0F4))
            "glucose" -> Triple(Color(0xFF3CC9B0), Color(0xFF0B7D68), Color(0xFFECFAF7))
            "injections" -> Triple(Color(0xFFA99CFF), Color(0xFF543EC9), Color(0xFFF3F0FF))
            "home_nursing" -> Triple(Color(0xFF4FD08A), Color(0xFF127A43), Color(0xFFECFBF2))
            else -> Triple(Color(0xFF6EA8FF), Color(0xFF1D6FD9), Color(0xFFEEF5FF))
        }
        if (isDark) {
            ServiceTicketVisualPalette(
                iconColor = darkHex,
                bgTop = darkHex.copy(alpha = if (isSenior) 0.26f else 0.20f),
                bgBottom = darkHex.copy(alpha = if (isSenior) 0.10f else 0.05f),
                borderColor = darkHex.copy(alpha = if (isSenior) 0.72f else 0.40f),
                tileFill = darkHex.copy(alpha = 0.18f),
                tileBorder = darkHex.copy(alpha = 0.55f)
            )
        } else {
            ServiceTicketVisualPalette(
                iconColor = lightHex,
                bgTop = lightTint.copy(alpha = 0.96f),
                bgBottom = Color.White.copy(alpha = 0.92f),
                borderColor = lightHex.copy(alpha = if (isSenior) 0.68f else 0.36f),
                tileFill = lightHex.copy(alpha = 0.12f),
                tileBorder = lightHex.copy(alpha = 0.45f)
            )
        }
    }
}

fun serviceVectorForType(type: String): ServiceVectorType = when (type) {
    "blood_pressure" -> ServiceVectorType.HEART_PULSE
    "glucose" -> ServiceVectorType.DROPLET
    "injections" -> ServiceVectorType.SYRINGE
    "home_nursing" -> ServiceVectorType.MEDICAL_KIT
    else -> ServiceVectorType.MEDICAL_KIT
}

/**
 * Hero card with rotating holographic conic border, finger light sheen,
 * live BPM badge, ECG canvas slot, and 3 gold-outlined service pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HolographicHeroCard(
    strings: Strings,
    palette: ServicesThemePalette,
    bpmValue: Int,
    reducedMotion: Boolean,
    activeWindowTouch: Offset? = null,
    modifier: Modifier = Modifier,
    ecgContent: @Composable () -> Unit
) {
    val isSenior = LocalSeniorMode.current
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var heroBounds by remember { mutableStateOf<Rect?>(null) }
    var targetAngleDeg by remember { mutableFloatStateOf(0f) }
    var fingerNorm by remember { mutableStateOf(Offset(0.30f, 0.15f)) }

    LaunchedEffect(activeWindowTouch, heroBounds, reducedMotion) {
        val touch = activeWindowTouch ?: return@LaunchedEffect
        val b = heroBounds ?: return@LaunchedEffect
        if (b.width <= 1f || b.height <= 1f) return@LaunchedEffect
        val px = (touch.x - b.left) / b.width
        val py = (touch.y - b.top) / b.height
        if (px in -0.4f..1.4f && py in -1.0f..2.0f) {
            val cx = px.coerceIn(0f, 1f)
            val cy = py.coerceIn(0f, 1f)
            fingerNorm = Offset(cx, cy)
            if (!reducedMotion) {
                targetAngleDeg = (atan2(py - 0.5f, px - 0.5f) * 180f / PI.toFloat()) + 90f
            }
        }
    }

    val animatedAngle by animateFloatAsState(
        targetValue = targetAngleDeg,
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.85f),
        label = "holo_border_angle"
    )

    val holoColors = remember {
        intArrayOf(
            Color(0xFF6EA8FF).toArgb(),
            Color(0xFF2DD4BF).toArgb(),
            Color(0xFFE8F1FF).toArgb(),
            Color(0xFFF2DDA4).toArgb(),
            Color(0xFF6EA8FF).toArgb()
        )
    }

    val sweepShader = remember(boxSize, holoColors) {
        if (boxSize.width > 0 && boxSize.height > 0) {
            AndroidSweepGradient(
                boxSize.width * 0.5f,
                boxSize.height * 0.5f,
                holoColors,
                null
            )
        } else {
            null
        }
    }
    val shaderMatrix = remember { Matrix() }

    val outerRadius = 22.dp
    val borderWidth = 1.5.dp
    val innerRadius = 20.5.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { boxSize = it }
            .onGloballyPositioned { heroBounds = it.boundsInWindow() }
            .clip(RoundedCornerShape(outerRadius))
            .drawBehind {
                val shader = sweepShader
                if (shader != null) {
                    shaderMatrix.setRotate(
                        if (reducedMotion) 0f else animatedAngle,
                        size.width * 0.5f,
                        size.height * 0.5f
                    )
                    shader.setLocalMatrix(shaderMatrix)
                    drawRoundRect(
                        brush = ShaderBrush(shader),
                        cornerRadius = CornerRadius(outerRadius.toPx(), outerRadius.toPx())
                    )
                }
            }
            .padding(borderWidth)
            .testTag("services_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(innerRadius))
                .background(palette.heroInnerBg)
                .drawBehind {
                    val sheenCenter = Offset(
                        x = size.width * fingerNorm.x,
                        y = size.height * fingerNorm.y
                    )
                    val sheenRadius = maxOf(size.width, size.height) * 0.60f
                    if (sheenRadius > 0f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.heroSheen, Color.Transparent),
                                center = sheenCenter,
                                radius = sheenRadius
                            ),
                            radius = sheenRadius,
                            center = sheenCenter
                        )
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.servicesHeroBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = palette.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = strings.medicalServicesTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 21.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.servicesHeroSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            ),
                            color = palette.subtitle,
                            maxLines = if (isSenior) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Live BPM chip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.goldBgTint)
                            .border(1.dp, palette.goldBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("services_hero_bpm_chip"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = bpmValue.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 22.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.gold,
                                maxLines = 1
                            )
                            Text(
                                text = strings.servicesBpmUnit,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp
                                ),
                                color = palette.goldMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                ) {
                    ecgContent()
                }

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HeroFeaturePill(
                        iconType = ServiceVectorType.STORE,
                        label = strings.servicesPillInPharmacy,
                        palette = palette
                    )
                    HeroFeaturePill(
                        iconType = ServiceVectorType.HOME,
                        label = strings.servicesPillAtHome,
                        palette = palette
                    )
                    HeroFeaturePill(
                        iconType = ServiceVectorType.CLOCK,
                        label = strings.servicesPillQuickBooking,
                        palette = palette
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroFeaturePill(
    iconType: ServiceVectorType,
    label: String,
    palette: ServicesThemePalette
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, palette.goldPillBorder, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        ServiceVectorIcon(
            type = iconType,
            tint = palette.goldPillText,
            size = 14.dp,
            strokeWidth = 1.6.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = palette.goldPillText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Horizontal filter chips row: All / Measurements / Injections / Nursing.
 */
@Composable
fun ServicesCategoryChipsRow(
    selectedCategory: ServiceCategory,
    onSelectCategory: (ServiceCategory) -> Unit,
    strings: Strings,
    palette: ServicesThemePalette,
    modifier: Modifier = Modifier
) {
    val chips = remember(strings) {
        listOf(
            ServiceCategory.ALL to strings.servicesFilterAll,
            ServiceCategory.MEASUREMENTS to strings.servicesFilterMeasurements,
            ServiceCategory.INJECTIONS to strings.servicesFilterInjections,
            ServiceCategory.NURSING to strings.servicesFilterNursing
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        chips.forEach { (category, label) ->
            val selected = category == selectedCategory
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = { onSelectCategory(category) }
                    )
                    .testTag("services_filter_chip_${category.name.lowercase(Locale.US)}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) palette.chipSelectedBg else palette.chipUnselectedBg)
                        .then(
                            if (selected) {
                                Modifier
                            } else {
                                Modifier.border(1.dp, palette.chipUnselectedBorder, CircleShape)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) palette.chipSelectedText else palette.chipUnselectedText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Blue-glass "Talk to a pharmacist" card with pulsing available indicator,
 * unread badge preservation, and Start action button.
 */
@Composable
fun PharmacistChatGlassCard(
    strings: Strings,
    palette: ServicesThemePalette,
    unreadChatCount: Int,
    reducedMotion: Boolean,
    onStartChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotAlpha = if (reducedMotion) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "chat_dot_pulse")
        val anim by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "chat_dot_alpha"
        )
        anim
    }

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.chatGradTop, palette.chatGradBottom)
                )
            )
            .border(1.dp, palette.chatBorder, shape)
            .clickable(
                role = Role.Button,
                onClick = onStartChat
            )
            .padding(12.dp)
            .testTag("service_card_pharmacist_chat")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.chatAccentBlue),
                    contentAlignment = Alignment.Center
                ) {
                    ServiceVectorIcon(
                        type = ServiceVectorType.CHAT,
                        tint = palette.chatButtonText,
                        size = 26.dp,
                        strokeWidth = 2.dp
                    )
                }
                if (unreadChatCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = StatusError,
                        border = BorderStroke(1.5.dp, DawakWhite),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("service_card_chat_unread_badge")
                    ) {
                        Text(
                            text = if (unreadChatCount > 99) "99+" else "$unreadChatCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.chatWithPharmacistTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(palette.chatAvailableDot)
                    )
                    Text(
                        text = strings.servicesChatAvailableNowFree,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = palette.subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = onStartChat
                    )
                    .testTag("start_pharmacist_chat_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.chatAccentBlue)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.servicesChatStartShort,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.chatButtonText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Full-width single-column ticket card with translucent service tint,
 * faint 86dp watermark icon, 50dp icon badge, 1.5dp dashed gold separator,
 * two punched-out semicircular notches, fee sourced from MedicalServiceDef, and outlined Book CTA.
 */
@Composable
fun ServiceTicketCard(
    service: MedicalServiceDef,
    title: String,
    description: String,
    strings: Strings,
    palette: ServicesThemePalette,
    onBookClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = rememberServiceTicketPalette(service.type)
    val isSenior = LocalSeniorMode.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val cardRadius = 20.dp
    val stubWidth = if (isSenior) 122.dp else 104.dp
    val notchRadius = 8.dp

    val formattedNumber = remember(service.fee) {
        if (service.fee % 1.0 == 0.0) {
            service.fee.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.2f", service.fee)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Offscreen background layer so semicircular ticket notches cut cleanly through fill and border
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val radiusPx = cardRadius.toPx()
            val stubPx = stubWidth.toPx()
            val notchPx = notchRadius.toPx()
            val dividerX = if (isRtl) stubPx else size.width - stubPx
            val borderPx = 1.dp.toPx()

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(visuals.bgTop, visuals.bgBottom)
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = visuals.borderColor,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = borderPx)
            )

            // Punch top & bottom semicircular notches at the dashed stub seam
            drawCircle(
                color = Color.Black,
                radius = notchPx,
                center = Offset(dividerX, 0f),
                blendMode = BlendMode.Clear
            )
            drawCircle(
                color = Color.Black,
                radius = notchPx,
                center = Offset(dividerX, size.height),
                blendMode = BlendMode.Clear
            )

            // Crisp border arcs hugging the punched notches
            drawArc(
                color = visuals.borderColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(dividerX - notchPx, -notchPx),
                size = Size(notchPx * 2f, notchPx * 2f),
                style = Stroke(width = borderPx)
            )
            drawArc(
                color = visuals.borderColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(dividerX - notchPx, size.height - notchPx),
                size = Size(notchPx * 2f, notchPx * 2f),
                style = Stroke(width = borderPx)
            )

            // Vertical dashed gold separator inside the notches
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
            drawLine(
                color = palette.dashedGold,
                start = Offset(dividerX, notchPx + 2.dp.toPx()),
                end = Offset(dividerX, size.height - notchPx - 2.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dashEffect
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Main service body (Start)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                // Faint 86dp watermark icon near the dashed seam
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(
                            x = if (isRtl) (-6).dp else 6.dp,
                            y = 14.dp
                        )
                        .alpha(0.13f)
                ) {
                    ServiceVectorIcon(
                        type = serviceVectorForType(service.type),
                        tint = visuals.iconColor,
                        size = 86.dp,
                        strokeWidth = 2.dp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(visuals.tileFill)
                            .border(1.dp, visuals.tileBorder, RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ServiceVectorIcon(
                            type = serviceVectorForType(service.type),
                            tint = visuals.iconColor,
                            size = 26.dp,
                            strokeWidth = 2.dp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.title,
                            maxLines = if (isSenior) 3 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            ),
                            color = palette.subtitle,
                            maxLines = if (isSenior) 3 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // End Ticket Stub (Price + Book CTA)
            Column(
                modifier = Modifier
                    .width(stubWidth)
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (service.fee == 0.0) {
                    Text(
                        text = strings.freeDelivery,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.gold,
                        maxLines = 1
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = formattedNumber,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 24.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.gold,
                            maxLines = 1
                        )
                        Text(
                            text = strings.currency,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = palette.goldMuted,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = onBookClick
                        )
                        .testTag("book_service_${service.type}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, palette.gold, RoundedCornerShape(10.dp))
                            .padding(horizontal = 15.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.servicesBookShort,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.gold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom crisp vector icons matching the mockup SVG paths (24x24 viewport).
 */
@Composable
fun ServiceVectorIcon(
    type: ServiceVectorType,
    tint: Color,
    size: Dp,
    strokeWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val strokePx = strokeWidth.toPx()
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(scaleX = sx, scaleY = this.size.height / 24f, pivot = Offset.Zero) {
            val scaledStroke = Stroke(
                width = strokePx / sx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            when (type) {
                ServiceVectorType.HEART_PULSE -> {
                    val heart = Path().apply {
                        moveTo(19.5f, 13.572f)
                        lineTo(12f, 21f)
                        lineTo(4.5f, 13.572f)
                        cubicTo(2.3f, 11.4f, 2.3f, 7.6f, 4.7f, 5.4f)
                        cubicTo(7.1f, 3.3f, 10.6f, 4.1f, 12f, 7.0f)
                        cubicTo(13.4f, 4.1f, 16.9f, 3.3f, 19.3f, 5.4f)
                        cubicTo(21.7f, 7.6f, 21.7f, 11.4f, 19.5f, 13.572f)
                        close()
                    }
                    drawPath(heart, color = tint, style = scaledStroke)
                    val pulse = Path().apply {
                        moveTo(3f, 13f)
                        lineTo(5f, 13f)
                        lineTo(7f, 16f)
                        lineTo(9f, 10f)
                        lineTo(10f, 13f)
                        lineTo(13f, 13f)
                    }
                    drawPath(pulse, color = tint, style = scaledStroke)
                }

                ServiceVectorType.DROPLET -> {
                    val drop = Path().apply {
                        moveTo(12f, 3.5f)
                        cubicTo(15.2f, 8.2f, 18.2f, 11.2f, 18.2f, 14.8f)
                        cubicTo(18.2f, 18.5f, 15.4f, 21f, 12f, 21f)
                        cubicTo(8.6f, 21f, 5.8f, 18.5f, 5.8f, 14.8f)
                        cubicTo(5.8f, 11.2f, 8.8f, 8.2f, 12f, 3.5f)
                        close()
                    }
                    drawPath(drop, color = tint, style = scaledStroke)
                }

                ServiceVectorType.SYRINGE -> {
                    drawLine(tint, Offset(17f, 3f), Offset(21f, 7f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(19f, 5f), Offset(14.5f, 9.5f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(14f, 6f), Offset(18f, 10f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(5f, 19f), Offset(9.5f, 14.5f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    val barrel = Path().apply {
                        moveTo(12f, 8f)
                        lineTo(6.5f, 13.5f)
                        lineTo(10.5f, 17.5f)
                        lineTo(16f, 12f)
                        close()
                    }
                    drawPath(barrel, color = tint, style = scaledStroke)
                }

                ServiceVectorType.MEDICAL_KIT -> {
                    val handle = Path().apply {
                        moveTo(8f, 8f)
                        lineTo(8f, 6f)
                        cubicTo(8f, 4.9f, 8.9f, 4f, 10f, 4f)
                        lineTo(14f, 4f)
                        cubicTo(15.1f, 4f, 16f, 4.9f, 16f, 6f)
                        lineTo(16f, 8f)
                    }
                    drawPath(handle, color = tint, style = scaledStroke)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(4f, 8f),
                        size = Size(16f, 12f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = scaledStroke
                    )
                    drawLine(tint, Offset(10f, 14f), Offset(14f, 14f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(12f, 12f), Offset(12f, 16f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                }

                ServiceVectorType.CHAT -> {
                    val bubble = Path().apply {
                        moveTo(9f, 18f)
                        lineTo(6f, 18f)
                        cubicTo(4.3f, 18f, 3f, 16.7f, 3f, 15f)
                        lineTo(3f, 7f)
                        cubicTo(3f, 5.3f, 4.3f, 4f, 6f, 4f)
                        lineTo(18f, 4f)
                        cubicTo(19.7f, 4f, 21f, 5.3f, 21f, 7f)
                        lineTo(21f, 15f)
                        cubicTo(21f, 16.7f, 19.7f, 18f, 18f, 18f)
                        lineTo(15f, 18f)
                        lineTo(12f, 21f)
                        close()
                    }
                    drawPath(bubble, color = tint, style = scaledStroke)
                    drawLine(tint, Offset(8f, 9f), Offset(16f, 9f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(8f, 13f), Offset(14f, 13f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                }

                ServiceVectorType.STORE -> {
                    drawLine(tint, Offset(3f, 21f), Offset(21f, 21f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    val roof = Path().apply {
                        moveTo(3f, 7f)
                        lineTo(5f, 3f)
                        lineTo(19f, 3f)
                        lineTo(21f, 7f)
                        close()
                    }
                    drawPath(roof, color = tint, style = scaledStroke)
                    drawArc(tint, 0f, 180f, false, Offset(3f, 5f), Size(6f, 4f), style = scaledStroke)
                    drawArc(tint, 0f, 180f, false, Offset(9f, 5f), Size(6f, 4f), style = scaledStroke)
                    drawArc(tint, 0f, 180f, false, Offset(15f, 5f), Size(6f, 4f), style = scaledStroke)
                    drawLine(tint, Offset(5f, 21f), Offset(5f, 10.8f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(19f, 21f), Offset(19f, 10.8f), strokeWidth = scaledStroke.width, cap = StrokeCap.Round)
                    val door = Path().apply {
                        moveTo(9f, 21f)
                        lineTo(9f, 17f)
                        cubicTo(9f, 15.9f, 9.9f, 15f, 11f, 15f)
                        lineTo(13f, 15f)
                        cubicTo(14.1f, 15f, 15f, 15.9f, 15f, 17f)
                        lineTo(15f, 21f)
                    }
                    drawPath(door, color = tint, style = scaledStroke)
                }

                ServiceVectorType.HOME -> {
                    val roof = Path().apply {
                        moveTo(3f, 12f)
                        lineTo(12f, 3f)
                        lineTo(21f, 12f)
                    }
                    drawPath(roof, color = tint, style = scaledStroke)
                    val body = Path().apply {
                        moveTo(5f, 12f)
                        lineTo(5f, 19f)
                        cubicTo(5f, 20.1f, 5.9f, 21f, 7f, 21f)
                        lineTo(17f, 21f)
                        cubicTo(18.1f, 21f, 19f, 20.1f, 19f, 19f)
                        lineTo(19f, 12f)
                    }
                    drawPath(body, color = tint, style = scaledStroke)
                    val door = Path().apply {
                        moveTo(9f, 21f)
                        lineTo(9f, 16f)
                        cubicTo(9f, 15.4f, 9.4f, 15f, 10f, 15f)
                        lineTo(14f, 15f)
                        cubicTo(14.6f, 15f, 15f, 15.4f, 15f, 16f)
                        lineTo(15f, 21f)
                    }
                    drawPath(door, color = tint, style = scaledStroke)
                }

                ServiceVectorType.CLOCK -> {
                    drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = scaledStroke)
                    val hands = Path().apply {
                        moveTo(12f, 7f)
                        lineTo(12f, 12f)
                        lineTo(15f, 15f)
                    }
                    drawPath(hands, color = tint, style = scaledStroke)
                }
            }
            // Keep unused stroke reference out of warnings
            @Suppress("UNUSED_EXPRESSION")
            stroke
        }
    }
}
