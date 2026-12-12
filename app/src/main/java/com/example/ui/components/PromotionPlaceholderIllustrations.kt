package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.promotions.PromotionsRepository
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme

enum class PromotionPlaceholderType(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    SUNSCREEN("sunscreen", "واقي شمس", "Sunscreen"),
    SHAMPOO("shampoo", "شامبو", "Shampoo"),
    CREAM("cream", "كريم مرطب", "Face Cream"),
    SERUM("serum", "سيروم", "Serum"),
    SET("set", "مجموعة عناية", "Skincare Set"),
    MEDICINE("medicine", "دواء", "Medicine");

    companion object {
        fun fromKeyOrGuess(rawKey: String?, title: String): PromotionPlaceholderType {
            val resolvedKey = PromotionsRepository.inferPlaceholderType(rawKey, title)
            return entries.firstOrNull { it.key == resolvedKey } ?: MEDICINE
        }
    }
}

@Composable
fun OfferImageShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val transition = rememberInfiniteTransition(label = "offerImageShimmer")
    val shimmerShift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offerShimmerShift"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE3ECFA),
                        Color(0xFFF7FAFF),
                        Color(0xFFE3ECFA)
                    ),
                    start = Offset(shimmerShift * 260f, 0f),
                    end = Offset((shimmerShift + 1f) * 260f, 260f)
                )
            )
    )
}

/**
 * Renders a promotion image following the priority rule:
 * 1) Promotion's own image (`imageBase64` or `imageUrl`) or a linked product's photo.
 * 2) Custom `fallbackContent` (e.g. Home's bottle icon) or built-in vector illustration for `placeholderType`.
 * Never crops or stretches product photos when using `ContentScale.Fit`.
 */
@Composable
fun PromotionArtworkBox(
    title: String,
    placeholderType: String,
    imageUrl: String,
    decodedBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    contentScale: ContentScale = ContentScale.Fit,
    showShimmerOnLoad: Boolean = true,
    fallbackContent: (@Composable () -> Unit)? = null,
    loadingContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedType = PromotionPlaceholderType.fromKeyOrGuess(placeholderType, title)
    val cleanUrl = imageUrl.trim().takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }

    Box(
        modifier = modifier.clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = title,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
            }
            cleanUrl != null -> {
                val request = remember(cleanUrl, context) {
                    ImageRequest.Builder(context)
                        .data(cleanUrl)
                        .memoryCacheKey(cleanUrl)
                        .diskCacheKey(cleanUrl)
                        .size(512, 512)
                        .crossfade(320)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build()
                }
                val painter = rememberAsyncImagePainter(model = request)
                val painterState = painter.state
                var sawLoadingState by remember(cleanUrl) { mutableStateOf(false) }
                if (painterState is AsyncImagePainter.State.Loading) {
                    sawLoadingState = true
                }
                val imageAlpha by animateFloatAsState(
                    targetValue = if (painterState is AsyncImagePainter.State.Success) 1f else 0f,
                    animationSpec = tween(durationMillis = if (sawLoadingState) 320 else 0),
                    label = "offerImageFade"
                )

                when (painterState) {
                    is AsyncImagePainter.State.Error -> {
                        if (fallbackContent != null) {
                            fallbackContent()
                        } else {
                            PromotionPlaceholderIllustration(
                                type = resolvedType,
                                cornerRadius = cornerRadius,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    else -> {
                        if (showShimmerOnLoad &&
                            (painterState is AsyncImagePainter.State.Loading ||
                                (painterState is AsyncImagePainter.State.Success && imageAlpha < 0.99f))
                        ) {
                            if (loadingContent != null) {
                                loadingContent()
                            } else {
                                OfferImageShimmerBox(
                                    cornerRadius = cornerRadius,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Image(
                            painter = painter,
                            contentDescription = title,
                            contentScale = contentScale,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = imageAlpha }
                        )
                    }
                }
            }
            else -> {
                if (fallbackContent != null) {
                    fallbackContent()
                } else {
                    PromotionPlaceholderIllustration(
                        type = resolvedType,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Built-in original vector illustration for Featured Offers in a soft glass/gradient look
 * using the Royal Medical Blue (#258BE8 / #1264A3 / #082B50) + turquoise (#2DD4BF / #38BDF8) palette,
 * with a subtle shadow beneath the object and full dark/light mode support.
 */
@Composable
fun PromotionPlaceholderIllustration(
    type: PromotionPlaceholderType,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    showContainerFrame: Boolean = true
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)

    val containerModifier = if (showContainerFrame) {
        val bgBrush = if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0E3968),
                    Color(0xFF082444)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFEAF5FF),
                    Color(0xFFD6EEFF)
                )
            )
        }
        val borderColor = if (isDark) {
            AccentTurquoise.copy(alpha = 0.34f)
        } else {
            DawakBrightBlue.copy(alpha = 0.26f)
        }
        modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
    } else {
        modifier
    }

    Box(
        modifier = containerModifier.testTag("promo_placeholder_${type.key}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft ambient turquoise/royal glow behind the object
            if (showContainerFrame) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTurquoise.copy(alpha = if (isDark) 0.24f else 0.20f),
                            DawakBrightBlue.copy(alpha = if (isDark) 0.10f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.46f),
                        radius = w * 0.46f
                    ),
                    center = Offset(w * 0.5f, h * 0.46f),
                    radius = w * 0.46f
                )
            }

            when (type) {
                PromotionPlaceholderType.SUNSCREEN -> drawSunscreenTube(isDark)
                PromotionPlaceholderType.SHAMPOO -> drawShampooBottle(isDark)
                PromotionPlaceholderType.CREAM -> drawFaceCreamJar(isDark)
                PromotionPlaceholderType.SERUM -> drawSerumDropperBottle(isDark)
                PromotionPlaceholderType.SET -> drawSkincareGiftSet(isDark)
                PromotionPlaceholderType.MEDICINE -> drawMedicineBoxAndCapsules(isDark)
            }
        }
    }
}

private fun DrawScope.drawObjectShadow(
    isDark: Boolean,
    centerX: Float = size.width * 0.5f,
    centerY: Float = size.height * 0.84f,
    widthFactor: Float = 0.52f,
    heightFactor: Float = 0.08f
) {
    val sw = size.width * widthFactor
    val sh = size.height * heightFactor
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isDark) Color.Black.copy(alpha = 0.44f) else DawakDarkNavy.copy(alpha = 0.20f),
                Color.Transparent
            ),
            center = Offset(centerX, centerY),
            radius = sw * 0.55f
        ),
        topLeft = Offset(centerX - sw * 0.5f, centerY - sh * 0.5f),
        size = Size(sw, sh)
    )
}

/**
 * 1) Sunscreen tube (for sun care / واقي شمس)
 * Tapered squeeze tube with flip cap, turquoise/royal blue gradient body, and subtle sun-ray emblem.
 */
private fun DrawScope.drawSunscreenTube(isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawObjectShadow(isDark, centerY = h * 0.85f, widthFactor = 0.46f)

    // Subtle sun halo behind top-right of tube
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AccentTurquoise.copy(alpha = if (isDark) 0.35f else 0.28f),
                Color.Transparent
            ),
            center = Offset(w * 0.68f, h * 0.26f),
            radius = w * 0.18f
        ),
        center = Offset(w * 0.68f, h * 0.26f),
        radius = w * 0.18f
    )

    // Tapered tube body (wider crimped top, narrower shoulder before bottom cap)
    val tubePath = Path().apply {
        moveTo(w * 0.31f, h * 0.20f)
        lineTo(w * 0.69f, h * 0.20f)
        lineTo(w * 0.63f, h * 0.66f)
        quadraticTo(w * 0.62f, h * 0.70f, w * 0.58f, h * 0.70f)
        lineTo(w * 0.42f, h * 0.70f)
        quadraticTo(w * 0.38f, h * 0.70f, w * 0.37f, h * 0.66f)
        close()
    }

    val bodyGradient = Brush.linearGradient(
        colors = listOf(
            AccentTurquoise,
            DawakBrightBlue,
            DawakPrimaryBlue
        ),
        start = Offset(w * 0.30f, h * 0.18f),
        end = Offset(w * 0.70f, h * 0.72f)
    )
    drawPath(path = tubePath, brush = bodyGradient)

    // Top crimp seal strip
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(DawakSkyBlue.copy(alpha = 0.85f), AccentCyan, DawakBrightBlue)
        ),
        topLeft = Offset(w * 0.30f, h * 0.17f),
        size = Size(w * 0.40f, h * 0.045f),
        cornerRadius = CornerRadius(w * 0.02f)
    )

    // Bottom flip-top dispenser cap
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                if (isDark) DawakSkyBlue else DawakWhite,
                AccentCyan.copy(alpha = 0.85f)
            ),
            start = Offset(w * 0.38f, h * 0.70f),
            end = Offset(w * 0.62f, h * 0.81f)
        ),
        topLeft = Offset(w * 0.39f, h * 0.70f),
        size = Size(w * 0.22f, h * 0.105f),
        cornerRadius = CornerRadius(w * 0.035f)
    )
    // Cap seam line
    drawLine(
        color = DawakPrimaryBlue.copy(alpha = 0.45f),
        start = Offset(w * 0.40f, h * 0.75f),
        end = Offset(w * 0.60f, h * 0.75f),
        strokeWidth = w * 0.012f,
        cap = StrokeCap.Round
    )

    // Minimalist sun emblem on the tube front (no text or brand logos)
    val sunCenter = Offset(w * 0.50f, h * 0.43f)
    drawCircle(
        color = DawakWhite.copy(alpha = 0.92f),
        radius = w * 0.075f,
        center = sunCenter
    )
    drawCircle(
        color = AccentTurquoise.copy(alpha = 0.55f),
        radius = w * 0.105f,
        center = sunCenter,
        style = Stroke(width = w * 0.016f)
    )

    // Two clean decorative bands under sun emblem
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.75f),
        topLeft = Offset(w * 0.41f, h * 0.57f),
        size = Size(w * 0.18f, h * 0.024f),
        cornerRadius = CornerRadius(w * 0.012f)
    )
    drawRoundRect(
        color = DawakSkyBlue.copy(alpha = 0.55f),
        topLeft = Offset(w * 0.44f, h * 0.615f),
        size = Size(w * 0.12f, h * 0.020f),
        cornerRadius = CornerRadius(w * 0.010f)
    )

    // Soft glass highlight along left edge of tube
    val highlightPath = Path().apply {
        moveTo(w * 0.34f, h * 0.22f)
        lineTo(w * 0.39f, h * 0.22f)
        lineTo(w * 0.42f, h * 0.65f)
        lineTo(w * 0.39f, h * 0.65f)
        close()
    }
    drawPath(
        path = highlightPath,
        brush = Brush.verticalGradient(
            listOf(DawakWhite.copy(alpha = 0.42f), DawakWhite.copy(alpha = 0.06f))
        )
    )
    drawPath(
        path = tubePath,
        color = DawakWhite.copy(alpha = 0.40f),
        style = Stroke(width = w * 0.012f)
    )
}

/**
 * 2) Shampoo bottle (شامبو / hair care)
 * Sleek rounded pump/dispenser bottle with turquoise wave band and glossy highlights.
 */
private fun DrawScope.drawShampooBottle(isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawObjectShadow(isDark, centerY = h * 0.85f, widthFactor = 0.48f)

    // Pump neck & nozzle at top
    drawRoundRect(
        color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
        topLeft = Offset(w * 0.465f, h * 0.17f),
        size = Size(w * 0.07f, h * 0.08f),
        cornerRadius = CornerRadius(w * 0.015f)
    )
    // Pump head + curved spout
    val pumpPath = Path().apply {
        moveTo(w * 0.43f, h * 0.17f)
        lineTo(w * 0.63f, h * 0.17f)
        quadraticTo(w * 0.66f, h * 0.17f, w * 0.65f, h * 0.205f)
        lineTo(w * 0.57f, h * 0.205f)
        lineTo(w * 0.43f, h * 0.21f)
        close()
    }
    drawPath(
        path = pumpPath,
        brush = Brush.horizontalGradient(listOf(AccentTurquoise, DawakBrightBlue))
    )

    // Collar ring
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(DawakSkyBlue, AccentCyan)),
        topLeft = Offset(w * 0.42f, h * 0.24f),
        size = Size(w * 0.16f, h * 0.065f),
        cornerRadius = CornerRadius(w * 0.025f)
    )

    // Main shampoo bottle body
    val bodyRect = RoundRect(
        rect = Rect(w * 0.31f, h * 0.295f, w * 0.69f, h * 0.81f),
        topLeft = CornerRadius(w * 0.12f, w * 0.14f),
        topRight = CornerRadius(w * 0.12f, w * 0.14f),
        bottomLeft = CornerRadius(w * 0.06f, w * 0.06f),
        bottomRight = CornerRadius(w * 0.06f, w * 0.06f)
    )
    val bodyPath = Path().apply { addRoundRect(bodyRect) }
    drawPath(
        path = bodyPath,
        brush = Brush.linearGradient(
            colors = listOf(DawakBrightBlue, DawakPrimaryBlue, DawakDarkNavy),
            start = Offset(w * 0.31f, h * 0.30f),
            end = Offset(w * 0.69f, h * 0.81f)
        )
    )

    // Translucent glass label panel with turquoise water-drop/leaf wave
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                DawakWhite.copy(alpha = 0.26f),
                AccentTurquoise.copy(alpha = 0.34f)
            )
        ),
        topLeft = Offset(w * 0.355f, h * 0.42f),
        size = Size(w * 0.29f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.045f)
    )

    // Droplet shape inside label
    val dropPath = Path().apply {
        moveTo(w * 0.50f, h * 0.47f)
        quadraticTo(w * 0.57f, h * 0.55f, w * 0.50f, h * 0.61f)
        quadraticTo(w * 0.43f, h * 0.55f, w * 0.50f, h * 0.47f)
        close()
    }
    drawPath(
        path = dropPath,
        brush = Brush.verticalGradient(listOf(DawakWhite, AccentTurquoise))
    )

    // Vertical glass specular reflection strip
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(DawakWhite.copy(alpha = 0.45f), Color.Transparent)
        ),
        topLeft = Offset(w * 0.345f, h * 0.34f),
        size = Size(w * 0.042f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.02f)
    )

    drawPath(
        path = bodyPath,
        color = DawakSkyBlue.copy(alpha = 0.48f),
        style = Stroke(width = w * 0.012f)
    )
}

/**
 * 3) Face cream jar (كريم / moisturizer)
 * Wide cosmetic glass jar with domed lid, inner cream swirl/band, and soft glass rim.
 */
private fun DrawScope.drawFaceCreamJar(isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawObjectShadow(isDark, centerY = h * 0.82f, widthFactor = 0.64f, heightFactor = 0.09f)

    // Jar base body
    val jarRect = RoundRect(
        rect = Rect(w * 0.20f, h * 0.43f, w * 0.80f, h * 0.78f),
        topLeft = CornerRadius(w * 0.05f),
        topRight = CornerRadius(w * 0.05f),
        bottomLeft = CornerRadius(w * 0.13f),
        bottomRight = CornerRadius(w * 0.13f)
    )
    val jarPath = Path().apply { addRoundRect(jarRect) }
    drawPath(
        path = jarPath,
        brush = Brush.linearGradient(
            colors = listOf(AccentTurquoise, DawakBrightBlue, DawakPrimaryBlue),
            start = Offset(w * 0.20f, h * 0.43f),
            end = Offset(w * 0.80f, h * 0.78f)
        )
    )

    // Inner frosted label band on jar
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.26f),
        topLeft = Offset(w * 0.26f, h * 0.52f),
        size = Size(w * 0.48f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    // Decorative wave line inside jar label
    val wavePath = Path().apply {
        moveTo(w * 0.33f, h * 0.60f)
        quadraticTo(w * 0.42f, h * 0.55f, w * 0.50f, h * 0.60f)
        quadraticTo(w * 0.58f, h * 0.65f, w * 0.67f, h * 0.60f)
    }
    drawPath(
        path = wavePath,
        color = DawakWhite.copy(alpha = 0.88f),
        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
    )

    // Neck thread strip
    drawRoundRect(
        color = DawakSkyBlue.copy(alpha = 0.70f),
        topLeft = Offset(w * 0.24f, h * 0.40f),
        size = Size(w * 0.52f, h * 0.04f),
        cornerRadius = CornerRadius(w * 0.015f)
    )

    // Glossy domed jar lid
    val lidRect = RoundRect(
        rect = Rect(w * 0.22f, h * 0.28f, w * 0.78f, h * 0.415f),
        topLeft = CornerRadius(w * 0.09f),
        topRight = CornerRadius(w * 0.09f),
        bottomLeft = CornerRadius(w * 0.03f),
        bottomRight = CornerRadius(w * 0.03f)
    )
    val lidPath = Path().apply { addRoundRect(lidRect) }
    drawPath(
        path = lidPath,
        brush = Brush.linearGradient(
            colors = listOf(
                if (isDark) DawakSkyBlue else DawakWhite,
                AccentCyan,
                DawakBrightBlue
            ),
            start = Offset(w * 0.22f, h * 0.28f),
            end = Offset(w * 0.78f, h * 0.42f)
        )
    )

    // Left glass highlight on jar
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(DawakWhite.copy(alpha = 0.45f), Color.Transparent)
        ),
        topLeft = Offset(w * 0.245f, h * 0.46f),
        size = Size(w * 0.055f, h * 0.26f),
        cornerRadius = CornerRadius(w * 0.025f)
    )

    drawPath(
        path = jarPath,
        color = DawakWhite.copy(alpha = 0.42f),
        style = Stroke(width = w * 0.012f)
    )
}

/**
 * 4) Serum dropper bottle (سيروم)
 * Apothecary glass dropper bottle with rubber bulb, collar, internal pipette stem, and floating serum droplet.
 */
private fun DrawScope.drawSerumDropperBottle(isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawObjectShadow(isDark, centerY = h * 0.85f, widthFactor = 0.46f)

    // Rubber dropper bulb at top
    val bulbRect = RoundRect(
        rect = Rect(w * 0.44f, h * 0.14f, w * 0.56f, h * 0.27f),
        topLeft = CornerRadius(w * 0.06f),
        topRight = CornerRadius(w * 0.06f),
        bottomLeft = CornerRadius(w * 0.02f),
        bottomRight = CornerRadius(w * 0.02f)
    )
    drawPath(
        path = Path().apply { addRoundRect(bulbRect) },
        brush = Brush.linearGradient(
            colors = listOf(
                if (isDark) DawakSkyBlue else DawakWhite,
                AccentCyan
            )
        )
    )

    // Metallic/glass dropper collar
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(AccentTurquoise, DawakBrightBlue, AccentCyan)
        ),
        topLeft = Offset(w * 0.40f, h * 0.26f),
        size = Size(w * 0.20f, h * 0.075f),
        cornerRadius = CornerRadius(w * 0.022f)
    )

    // Bottle shoulder & glass body
    val bottleRect = RoundRect(
        rect = Rect(w * 0.32f, h * 0.34f, w * 0.68f, h * 0.81f),
        topLeft = CornerRadius(w * 0.10f),
        topRight = CornerRadius(w * 0.10f),
        bottomLeft = CornerRadius(w * 0.055f),
        bottomRight = CornerRadius(w * 0.055f)
    )
    val bottlePath = Path().apply { addRoundRect(bottleRect) }
    drawPath(
        path = bottlePath,
        brush = Brush.linearGradient(
            colors = listOf(
                AccentTurquoise.copy(alpha = 0.92f),
                DawakBrightBlue,
                DawakDarkNavy
            ),
            start = Offset(w * 0.32f, h * 0.34f),
            end = Offset(w * 0.68f, h * 0.81f)
        )
    )

    // Visible glass pipette tube inside the serum bottle
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.38f),
        topLeft = Offset(w * 0.48f, h * 0.35f),
        size = Size(w * 0.04f, h * 0.33f),
        cornerRadius = CornerRadius(w * 0.02f)
    )
    // Serum droplet at tip of pipette
    drawCircle(
        color = AccentTurquoise,
        radius = w * 0.028f,
        center = Offset(w * 0.50f, h * 0.71f)
    )

    // Frosted front label band
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.24f),
        topLeft = Offset(w * 0.365f, h * 0.48f),
        size = Size(w * 0.27f, h * 0.21f),
        cornerRadius = CornerRadius(w * 0.035f)
    )
    drawLine(
        color = DawakWhite.copy(alpha = 0.82f),
        start = Offset(w * 0.41f, h * 0.56f),
        end = Offset(w * 0.59f, h * 0.56f),
        strokeWidth = w * 0.018f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = DawakSkyBlue.copy(alpha = 0.72f),
        start = Offset(w * 0.44f, h * 0.62f),
        end = Offset(w * 0.56f, h * 0.62f),
        strokeWidth = w * 0.014f,
        cap = StrokeCap.Round
    )

    // Left glass highlight
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(DawakWhite.copy(alpha = 0.48f), Color.Transparent)
        ),
        topLeft = Offset(w * 0.35f, h * 0.39f),
        size = Size(w * 0.038f, h * 0.35f),
        cornerRadius = CornerRadius(w * 0.019f)
    )

    drawPath(
        path = bottlePath,
        color = DawakWhite.copy(alpha = 0.42f),
        style = Stroke(width = w * 0.012f)
    )
}

/**
 * 5) Skincare gift set: 3 products together (مجموعة عناية / كوزمو)
 * Tall pump bottle in center-left, squeeze tube on right, and foreground cream jar in front.
 */
private fun DrawScope.drawSkincareGiftSet(isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawObjectShadow(isDark, centerY = h * 0.85f, widthFactor = 0.74f, heightFactor = 0.09f)

    // Product 1 (Back-Left): Tall lotion/cleanser bottle
    drawRoundRect(
        color = AccentCyan,
        topLeft = Offset(w * 0.27f, h * 0.20f),
        size = Size(w * 0.08f, h * 0.06f),
        cornerRadius = CornerRadius(w * 0.02f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(DawakBrightBlue, DawakPrimaryBlue, DawakDarkNavy),
            start = Offset(w * 0.19f, h * 0.25f),
            end = Offset(w * 0.43f, h * 0.78f)
        ),
        topLeft = Offset(w * 0.19f, h * 0.25f),
        size = Size(w * 0.24f, h * 0.53f),
        cornerRadius = CornerRadius(w * 0.055f)
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.26f),
        topLeft = Offset(w * 0.22f, h * 0.37f),
        size = Size(w * 0.18f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.03f)
    )

    // Product 2 (Back-Right): Tall turquoise tube
    val rightTube = Path().apply {
        moveTo(w * 0.56f, h * 0.24f)
        lineTo(w * 0.81f, h * 0.24f)
        lineTo(w * 0.77f, h * 0.69f)
        lineTo(w * 0.60f, h * 0.69f)
        close()
    }
    drawPath(
        path = rightTube,
        brush = Brush.linearGradient(
            colors = listOf(AccentTurquoise, DawakBrightBlue),
            start = Offset(w * 0.56f, h * 0.24f),
            end = Offset(w * 0.81f, h * 0.70f)
        )
    )
    drawRoundRect(
        color = if (isDark) DawakSkyBlue else DawakWhite,
        topLeft = Offset(w * 0.61f, h * 0.69f),
        size = Size(w * 0.15f, h * 0.08f),
        cornerRadius = CornerRadius(w * 0.025f)
    )

    // Product 3 (Front-Center): Compact moisturizer jar overlapping in front
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(
                if (isDark) DawakSkyBlue else DawakWhite,
                AccentCyan
            )
        ),
        topLeft = Offset(w * 0.35f, h * 0.53f),
        size = Size(w * 0.32f, h * 0.075f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    val frontJar = RoundRect(
        rect = Rect(w * 0.33f, h * 0.595f, w * 0.69f, h * 0.82f),
        topLeft = CornerRadius(w * 0.035f),
        topRight = CornerRadius(w * 0.035f),
        bottomLeft = CornerRadius(w * 0.08f),
        bottomRight = CornerRadius(w * 0.08f)
    )
    val frontJarPath = Path().apply { addRoundRect(frontJar) }
    drawPath(
        path = frontJarPath,
        brush = Brush.linearGradient(
            colors = listOf(AccentTurquoise, DawakBrightBlue, DawakPrimaryBlue),
            start = Offset(w * 0.33f, h * 0.59f),
            end = Offset(w * 0.69f, h * 0.82f)
        )
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.39f, h * 0.66f),
        size = Size(w * 0.24f, h * 0.085f),
        cornerRadius = CornerRadius(w * 0.025f)
    )
    drawPath(
        path = frontJarPath,
        color = DawakWhite.copy(alpha = 0.45f),
        style = Stroke(width = w * 0.012f)
    )
}

/**
 * 6) Medicine box with capsules (دواء / general fallback)
 * Clean medical package box with turquoise header strip, medical cross badge, and two dual-tone capsule pills.
 */
private fun DrawScope.drawMedicineBoxAndCapsules(isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawObjectShadow(isDark, centerY = h * 0.85f, widthFactor = 0.70f, heightFactor = 0.09f)

    // Medicine carton box (slightly left of center)
    val boxRect = RoundRect(
        rect = Rect(w * 0.18f, h * 0.22f, w * 0.66f, h * 0.77f),
        cornerRadius = CornerRadius(w * 0.055f)
    )
    val boxPath = Path().apply { addRoundRect(boxRect) }
    drawPath(
        path = boxPath,
        brush = Brush.linearGradient(
            colors = listOf(DawakBrightBlue, DawakPrimaryBlue, DawakDarkNavy),
            start = Offset(w * 0.18f, h * 0.22f),
            end = Offset(w * 0.66f, h * 0.77f)
        )
    )

    // Top turquoise accent band on box
    val topBand = RoundRect(
        rect = Rect(w * 0.18f, h * 0.22f, w * 0.66f, h * 0.34f),
        topLeft = CornerRadius(w * 0.055f),
        topRight = CornerRadius(w * 0.055f),
        bottomLeft = CornerRadius.Zero,
        bottomRight = CornerRadius.Zero
    )
    drawPath(
        path = Path().apply { addRoundRect(topBand) },
        brush = Brush.horizontalGradient(listOf(AccentTurquoise, AccentCyan))
    )

    // Medical cross emblem on box
    val crossCenter = Offset(w * 0.42f, h * 0.48f)
    drawCircle(
        color = DawakWhite.copy(alpha = 0.22f),
        radius = w * 0.11f,
        center = crossCenter
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.92f),
        topLeft = Offset(crossCenter.x - w * 0.022f, crossCenter.y - w * 0.065f),
        size = Size(w * 0.044f, w * 0.13f),
        cornerRadius = CornerRadius(w * 0.014f)
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.92f),
        topLeft = Offset(crossCenter.x - w * 0.065f, crossCenter.y - w * 0.022f),
        size = Size(w * 0.13f, w * 0.044f),
        cornerRadius = CornerRadius(w * 0.014f)
    )

    // Two clean line strips near bottom of box
    drawRoundRect(
        color = DawakSkyBlue.copy(alpha = 0.70f),
        topLeft = Offset(w * 0.26f, h * 0.64f),
        size = Size(w * 0.30f, h * 0.026f),
        cornerRadius = CornerRadius(w * 0.013f)
    )
    drawRoundRect(
        color = DawakSkyBlue.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.26f, h * 0.69f),
        size = Size(w * 0.20f, h * 0.022f),
        cornerRadius = CornerRadius(w * 0.011f)
    )

    drawPath(
        path = boxPath,
        color = DawakWhite.copy(alpha = 0.40f),
        style = Stroke(width = w * 0.012f)
    )

    // Foreground Capsule 1 (Horizontal two-tone turquoise + white capsule in bottom right)
    val capLeftRect = RoundRect(
        rect = Rect(w * 0.48f, h * 0.67f, w * 0.66f, h * 0.81f),
        topLeft = CornerRadius(w * 0.07f),
        bottomLeft = CornerRadius(w * 0.07f),
        topRight = CornerRadius.Zero,
        bottomRight = CornerRadius.Zero
    )
    val capRightRect = RoundRect(
        rect = Rect(w * 0.65f, h * 0.67f, w * 0.83f, h * 0.81f),
        topLeft = CornerRadius.Zero,
        bottomLeft = CornerRadius.Zero,
        topRight = CornerRadius(w * 0.07f),
        bottomRight = CornerRadius(w * 0.07f)
    )
    drawPath(
        path = Path().apply { addRoundRect(capLeftRect) },
        brush = Brush.verticalGradient(listOf(AccentTurquoise, DawakBrightBlue))
    )
    drawPath(
        path = Path().apply { addRoundRect(capRightRect) },
        brush = Brush.verticalGradient(listOf(DawakWhite, DawakSkyBlue))
    )
    drawRoundRect(
        color = DawakPrimaryBlue.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.48f, h * 0.67f),
        size = Size(w * 0.35f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.07f),
        style = Stroke(width = w * 0.011f)
    )

    // Foreground Capsule 2 (Round tablet behind the capsule on the right)
    val tabCenter = Offset(w * 0.74f, h * 0.54f)
    drawCircle(
        brush = Brush.linearGradient(
            listOf(DawakWhite, DawakSkyBlue),
            start = Offset(w * 0.66f, h * 0.46f),
            end = Offset(w * 0.82f, h * 0.62f)
        ),
        radius = w * 0.095f,
        center = tabCenter
    )
    drawCircle(
        color = AccentTurquoise,
        radius = w * 0.095f,
        center = tabCenter,
        style = Stroke(width = w * 0.012f)
    )
    drawLine(
        color = DawakBrightBlue.copy(alpha = 0.55f),
        start = Offset(tabCenter.x - w * 0.055f, tabCenter.y - w * 0.03f),
        end = Offset(tabCenter.x + w * 0.055f, tabCenter.y + w * 0.03f),
        strokeWidth = w * 0.014f,
        cap = StrokeCap.Round
    )
}
