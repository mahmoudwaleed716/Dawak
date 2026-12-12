package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val seniorMode = LocalSeniorMode.current
    val context = LocalContext.current
    val systemReduced = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    return seniorMode || systemReduced
}

/**
 * Dawak Icon-Only Mark cropped directly from the master logo image.
 * Features the white "D" ribbon, turquoise crescent, medical cross with capsule, and two turquoise leaves.
 * Supported by subtle intro scale, idle floating, periodic shine sweep, touch 3D tilt, and tap sparkle burst.
 */
@Composable
fun DawakLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    isDark: Boolean = true,
    interactive: Boolean = true,
    useTile: Boolean = false,
    contentDescription: String? = "Dawak"
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = rememberPrefersReducedMotion()

    val introScale = remember { Animatable(if (reducedMotion) 1f else 0.88f) }
    val introAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val tapScale = remember { Animatable(1f) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var showSparkles by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            coroutineScope.launch {
                introAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
            }
            coroutineScope.launch {
                introScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)
                )
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "logoMarkIdle")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoFloatY"
    )

    val shineSweep by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logoShineSweep"
    )

    val finalScale = introScale.value * tapScale.value
    val currentFloatY = if (reducedMotion) 0f else floatY

    // For light theme on neutral/light surfaces, wrap in the authentic deep blue rounded tile so white elements pop
    val needsTile = !isDark && useTile

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = finalScale
                scaleY = finalScale
                translationY = currentFloatY
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 12f * density
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .then(
                if (needsTile) {
                    Modifier
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(size * 0.24f),
                            spotColor = Color(0xFF062055).copy(alpha = 0.35f)
                        )
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF0A3B85), Color(0xFF051D4D))
                            ),
                            shape = RoundedCornerShape(size * 0.24f)
                        )
                        .border(
                            BorderStroke(1.dp, Color(0xFF2FD3C0).copy(alpha = 0.4f)),
                            RoundedCornerShape(size * 0.24f)
                        )
                        .padding(size * 0.08f)
                } else {
                    Modifier
                }
            )
            .then(
                if (interactive && !reducedMotion) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                val halfW = size.toPx() / 2f
                                val halfH = size.toPx() / 2f
                                tiltY = ((offset.x - halfW) / halfW) * 8f
                                tiltX = -((offset.y - halfH) / halfH) * 8f
                                tryAwaitRelease()
                                tiltX = 0f
                                tiltY = 0f
                            },
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSparkles = true
                                coroutineScope.launch {
                                    tapScale.animateTo(0.92f, tween(80))
                                    tapScale.animateTo(1.08f, spring(dampingRatio = 0.5f, stiffness = 500f))
                                    tapScale.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 400f))
                                    delay(600)
                                    showSparkles = false
                                }
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val painter = painterResource(
            id = R.drawable.dawak_icon_mark_transparent
        )

        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .alpha(introAlpha.value)
        )

        // Periodic shine sweep masked to the icon mark
        if (!reducedMotion && shineSweep in -0.4f..1.4f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasW = this.size.width
                val canvasH = this.size.height
                val sweepX = canvasW * shineSweep
                val bandHalfWidth = canvasW * 0.28f
                rotate(degrees = 28f, pivot = Offset(canvasW * 0.5f, canvasH * 0.5f)) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.45f),
                                Color(0xFF5EE6D4).copy(alpha = 0.35f),
                                Color.Transparent
                            ),
                            startX = sweepX - bandHalfWidth,
                            endX = sweepX + bandHalfWidth
                        ),
                        topLeft = Offset(sweepX - bandHalfWidth, -canvasH * 0.4f),
                        size = Size(bandHalfWidth * 2f, canvasH * 1.8f),
                        blendMode = BlendMode.SrcAtop
                    )
                }
            }
        }

        // Tap sparkle burst
        if (showSparkles) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasW = this.size.width
                val canvasH = this.size.height
                drawCircle(Color(0xFF5EE6D4), radius = 2.5.dp.toPx(), center = Offset(canvasW * 0.28f, canvasH * 0.22f))
                drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(canvasW * 0.72f, canvasH * 0.35f))
                drawCircle(Color(0xFF2FD3C0), radius = 2.dp.toPx(), center = Offset(canvasW * 0.60f, canvasH * 0.65f))
            }
        }
    }
}

/**
 * Compact icon-only mark used in top bars and headers.
 */
@Composable
fun DawakIconLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    alpha: Float = 1f,
    cornerRadius: Dp = 12.dp,
    useInnerMark: Boolean = false,
    contentDescription: String? = "Dawak"
) {
    val isDark = LocalIsDarkTheme.current
    DawakLogoMark(
        modifier = modifier.alpha(alpha),
        size = size,
        isDark = isDark,
        useTile = !isDark,
        contentDescription = contentDescription
    )
}

/**
 * Top bar header logo: Dawak logo mark + "Dawak" brand title.
 */
@Composable
fun DawakTopBarLogo(
    modifier: Modifier = Modifier,
    iconSize: Dp = 34.dp,
    fontSize: TextUnit = 20.sp,
    forceLightText: Boolean = false,
    showTagline: Boolean = false,
    taglineText: String = "",
    onClick: (() -> Unit)? = null,
    contentDescription: String = "Dawak"
) {
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val textColor = if (forceLightText || isDark) DawakWhite else DawakDarkNavy
    val clickableModifier = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .then(clickableModifier)
            .testTag("mobile_header_logo"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DawakIconLogo(
            size = iconSize,
            contentDescription = contentDescription
        )
        Column {
            Text(
                text = "Dawak",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = textColor,
                letterSpacing = (-0.3).sp,
                maxLines = 1
            )
            if (showTagline && taglineText.isNotBlank()) {
                Text(
                    text = taglineText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (forceLightText || isDark) DawakSkyBlue else DawakPrimaryBlue,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Full master logo lockup cropped directly from the authentic artwork.
 * Contains the white D ribbon, turquoise crescent, medical cross with capsule, two leaves,
 * authentic Arabic calligraphy "دواك" with leaf, and Latin "DAWAK" between two thin lines.
 * Never clips or separates Arabic letters.
 */
@Composable
fun DawakHorizontalLogo(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    forceDark: Boolean? = null,
    cornerRadius: Dp = 16.dp,
    language: AppLanguage = AppLanguage.AR,
    contentDescription: String = "Dawak — Your Pharmacy"
) {
    val isDark = forceDark ?: LocalIsDarkTheme.current
    val reducedMotion = rememberPrefersReducedMotion()
    val coroutineScope = rememberCoroutineScope()

    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "horizontalLogoFloat")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lockupFloat"
    )

    val currentFloatY = if (reducedMotion) 0f else floatY

    val painter = painterResource(
        id = if (isDark) R.drawable.dawak_logo_lockup_transparent else R.drawable.dawak_logo_horizontal_light
    )
    val effectiveHeight = if (isDark) height else height.coerceAtMost(64.dp)
    val logoAspect = 640f / 660f

    Box(
        modifier = modifier
            .height(effectiveHeight)
            .aspectRatio(logoAspect, matchHeightConstraintsFirst = true)
            .graphicsLayer {
                translationY = currentFloatY
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 14f * density
            }
            .pointerInput(Unit) {
                if (!reducedMotion) {
                    detectTapGestures(
                        onPress = { offset ->
                            val halfW = size.width / 2f
                            val halfH = size.height / 2f
                            tiltY = ((offset.x - halfW) / halfW) * 7f
                            tiltX = -((offset.y - halfH) / halfH) * 7f
                            tryAwaitRelease()
                            tiltX = 0f
                            tiltY = 0f
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun DawakHorizontalDarkLogo(
    modifier: Modifier = Modifier,
    height: Dp = 92.dp,
    contentDescription: String = "Dawak"
) {
    DawakHorizontalLogo(
        modifier = modifier,
        height = height,
        forceDark = true,
        contentDescription = contentDescription
    )
}

/**
 * Dawak Capsule Loader: clean icon-only crop centered inside an orbiting turquoise ring.
 */
@Composable
fun DawakCapsuleLoader(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "loaderOrbit")
    val angle = if (rememberPrefersReducedMotion()) 0f else infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    ).value

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension * 0.46f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            drawCircle(
                color = Color(0xFF2FD3C0).copy(alpha = 0.22f),
                radius = r,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // Orbiting cyan dots
        Canvas(modifier = Modifier.fillMaxSize().rotate(angle)) {
            val r = this.size.minDimension * 0.46f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            drawCircle(
                color = Color(0xFF2FD3C0),
                radius = 3.dp.toPx(),
                center = Offset(cx + r, cy)
            )
            drawCircle(
                color = Color(0xFF5EE6D4),
                radius = 2.dp.toPx(),
                center = Offset(cx - r, cy)
            )
        }

        DawakIconLogo(
            size = size * 0.68f,
            contentDescription = null
        )
    }
}

// UI Utility Helpers
@Composable
fun DawakBrandPattern(
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = true
) {
    val bgModifier = if (onDarkSurface) {
        Modifier.background(Color(0xFF062055))
    } else {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFDCEEFF)
                )
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(bgModifier)
    )
}

@Composable
fun DawakEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    action: @Composable (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isDark) {
            DawakIconLogo(size = 56.dp)
        } else {
            DawakHorizontalLogo(height = 38.dp)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = dawakHeadingColor(isDark),
            textAlign = TextAlign.Center
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = dawakSecondaryTextColor(isDark),
                textAlign = TextAlign.Center
            )
        }
        if (action != null) {
            Spacer(modifier = Modifier.height(4.dp))
            action()
        }
    }
}

@Composable
fun DawakOrderConfirmationBanner(
    title: String,
    subtitle: String,
    orderNumber: String,
    statusLabel: String,
    estimatedDeliveryLabel: String,
    estimatedDeliveryValue: String,
    deliveryAddressLabel: String,
    deliveryAddressValue: String,
    trackOrderLabel: String,
    viewOrderDetailsLabel: String,
    onTrackOrder: () -> Unit,
    onViewOrderDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF0A2E7A) else DawakWhite.copy(alpha = 0.94f),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF2FD3C0).copy(alpha = 0.4f) else Color(0xFFBFD9F2)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF5EE6D4) else DawakPrimaryBlue
                )
                Text(
                    text = orderNumber,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) DawakSkyBlue else dawakSecondaryTextColor(false)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onTrackOrder) {
                    Text(text = trackOrderLabel)
                }
                OutlinedButton(onClick = onViewOrderDetails) {
                    Text(text = viewOrderDetailsLabel)
                }
            }
        }
    }
}

@Composable
fun DawakPulseLoader(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    DawakCapsuleLoader(modifier = modifier, size = size)
}

@Composable
fun FlyingCapsuleOverlay(
    modifier: Modifier = Modifier,
    triggerId: Int = 0
) {
    // Subtle overlay hook
}
