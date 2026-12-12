package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.ui.components.ZoomImageDialog
import com.example.ui.theme.CairoFontFamily

private val HoloCardCornerShape = RoundedCornerShape(20.dp)
private val HoloInnerPhotoPlateShape = RoundedCornerShape(14.dp)

/**
 * 200dp square 3D holographic product card with:
 * - Touch-reactive 3D tilt (rotationX/rotationY) & gentle float
 * - Moving iridescent radial + conic sheen
 * - Sweeping top-to-bottom scan line
 * - 4 glowing corner brackets
 * - Real Supabase product photo inside (with tap-to-zoom) or glowing category icon fallback
 * - Bottom category caption (HOLO • SCAN / HAIR • CARE / SKIN • CARE / BODY • CARE)
 */
@Composable
internal fun ProductDetailHoloCard(
    imageUrl: String,
    productName: String,
    palette: ProductDetailPalette,
    controller: ProductDetailMotionController,
    isVisible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val animate = isVisible && !reducedMotion

    val floatOffsetY: Float
    val scanProgress: Float
    val iconRockYaw: Float

    if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "holo_card_anim")
        floatOffsetY = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -10f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "holo_float"
        ).value
        scanProgress = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "holo_scan"
        ).value
        iconRockYaw = infiniteTransition.animateFloat(
            initialValue = -10f,
            targetValue = 22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "holo_icon_rock"
        ).value
    } else {
        floatOffsetY = 0f
        scanProgress = 0.38f
        iconRockYaw = 0f
    }

    var photoLoadFailed by remember(imageUrl) { mutableStateOf(false) }
    var photoLoadSucceeded by remember(imageUrl) { mutableStateOf(false) }
    var showZoomDialog by remember { mutableStateOf(false) }
    val hasValidImage = imageUrl.isNotBlank() && !photoLoadFailed

    // Outer stage gives room for the 4 glowing corner brackets (-9dp outset) and 3D perspective tilt
    Box(
        modifier = modifier
            .size(226.dp)
            .testTag("detail_holo_card"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .graphicsLayer {
                    val pulseScale = 1f + 0.015f * controller.heartPulse
                    translationY = floatOffsetY.dp.toPx()
                    rotationX = controller.currentTiltX.coerceIn(-22f, 22f)
                    rotationY = controller.currentTiltY.coerceIn(-22f, 22f)
                    scaleX = pulseScale
                    scaleY = pulseScale
                    cameraDistance = 14f * density
                },
            contentAlignment = Alignment.Center
        ) {
            // Soft outer holographic glow behind the 200dp card
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to palette.glow.copy(alpha = 0.55f),
                                0.65f to palette.glow.copy(alpha = 0.20f),
                                1.0f to Color.Transparent,
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.width * 0.78f
                            ),
                            radius = size.width * 0.78f
                        )
                    }
                    .clip(HoloCardCornerShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.tileBg.copy(alpha = 0.48f),
                                Color(0xFF6FF3FF).copy(alpha = 0.10f),
                                Color(0xFFAA6EFF).copy(alpha = 0.24f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = palette.accent2.copy(alpha = 0.75f),
                        shape = HoloCardCornerShape
                    )
                    .clickable(enabled = hasValidImage && photoLoadSucceeded) {
                        showZoomDialog = true
                    }
            ) {
                // Moving iridescent sheen + sweeping scan line canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val mx = ((0.5f + controller.currentTiltY * 0.016f).coerceIn(0.1f, 0.9f)) * size.width
                    val my = ((0.4f - controller.currentTiltX * 0.016f).coerceIn(0.1f, 0.9f)) * size.height

                    // Inner glow rim
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            0.0f to palette.tileBg.copy(alpha = 0.12f),
                            0.75f to palette.tileBg.copy(alpha = 0.30f),
                            1.0f to palette.accent.copy(alpha = 0.38f),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.width * 0.72f
                        ),
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                    )

                    // Conic-style iridescent shimmer
                    drawRect(
                        brush = Brush.sweepGradient(
                            0.00f to Color(0xFFFF50C8).copy(alpha = 0.22f),
                            0.33f to Color(0xFF50FFF0).copy(alpha = 0.22f),
                            0.66f to Color(0xFF5A78FF).copy(alpha = 0.24f),
                            1.00f to Color(0xFFFF50C8).copy(alpha = 0.22f),
                            center = Offset(mx, my)
                        )
                    )

                    // Specular white highlight following tilt
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color.White.copy(alpha = 0.52f),
                            0.45f to Color.White.copy(alpha = 0.14f),
                            1.0f to Color.Transparent,
                            center = Offset(mx, my),
                            radius = size.width * 0.50f
                        ),
                        radius = size.width * 0.50f,
                        center = Offset(mx, my)
                    )

                    // Sweeping scan line (top to bottom)
                    val scanY = scanProgress * size.height
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.5f to palette.accent2.copy(alpha = 0.35f),
                            1.0f to Color.Transparent,
                            startY = scanY - 12.dp.toPx(),
                            endY = scanY + 12.dp.toPx()
                        ),
                        topLeft = Offset(0f, scanY - 12.dp.toPx()),
                        size = Size(size.width, 24.dp.toPx())
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.5f to palette.accent2,
                            1.0f to Color.Transparent
                        ),
                        topLeft = Offset(0f, scanY - 1.5.dp.toPx()),
                        size = Size(size.width, 3.dp.toPx())
                    )
                }

                // Real Supabase Product Photo OR Floating Category Vector Icon Fallback
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasValidImage) {
                        val context = LocalContext.current
                        val imageRequest = remember(imageUrl, context) {
                            ImageRequest.Builder(context)
                                .data(imageUrl)
                                .size(512, 512)
                                .scale(Scale.FIT)
                                .precision(Precision.INEXACT)
                                .crossfade(180)
                                .memoryCacheKey(imageUrl)
                                .diskCacheKey(imageUrl)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .build()
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(HoloInnerPhotoPlateShape)
                                .background(Color(0xFFF7F9FC))
                                .border(1.dp, palette.accent2.copy(alpha = 0.55f), HoloInnerPhotoPlateShape)
                                .padding(8.dp)
                                .testTag("detail_holo_real_photo"),
                            contentAlignment = Alignment.Center
                        ) {
                            SubcomposeAsyncImage(
                                model = imageRequest,
                                contentDescription = productName,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                when (painter.state) {
                                    is AsyncImagePainter.State.Success -> {
                                        LaunchedEffect(imageUrl) { photoLoadSucceeded = true }
                                        SubcomposeAsyncImageContent()
                                    }
                                    is AsyncImagePainter.State.Error -> {
                                        LaunchedEffect(imageUrl) { photoLoadFailed = true }
                                        HoloCategoryVectorIcon(
                                            theme = palette.theme,
                                            tint = palette.accent2,
                                            modifier = Modifier.size(96.dp)
                                        )
                                    }
                                    else -> {
                                        HoloCategoryVectorIcon(
                                            theme = palette.theme,
                                            tint = palette.accent.copy(alpha = 0.65f),
                                            modifier = Modifier.size(84.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        HoloCategoryVectorIcon(
                            theme = palette.theme,
                            tint = palette.accent2,
                            modifier = Modifier
                                .size(116.dp)
                                .graphicsLayer {
                                    rotationY = iconRockYaw
                                    cameraDistance = 10f * density
                                }
                                .testTag("detail_holo_fallback_icon")
                        )
                    }
                }

                // Bottom caption (HOLO • SCAN / HAIR • CARE / SKIN • CARE / BODY • CARE)
                Text(
                    text = palette.caption,
                    fontFamily = CairoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = palette.accent2,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 9.dp)
                        .testTag("detail_holo_caption")
                )
            }

            // 4 Glowing Corner Brackets protruding cleanly outside the 200dp card
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 2.dp.toPx()
                val arm = 26.dp.toPx()
                val strokeW = 3.dp.toPx()
                val haloW = 7.dp.toPx()
                val w = size.width
                val h = size.height

                fun drawBracket(color: Color, width: Float) {
                    val stroke = Stroke(width = width, cap = StrokeCap.Square, join = StrokeJoin.Miter)
                    // Top-left
                    drawPath(
                        Path().apply {
                            moveTo(inset, inset + arm)
                            lineTo(inset, inset)
                            lineTo(inset + arm, inset)
                        },
                        color = color,
                        style = stroke
                    )
                    // Top-right
                    drawPath(
                        Path().apply {
                            moveTo(w - inset - arm, inset)
                            lineTo(w - inset, inset)
                            lineTo(w - inset, inset + arm)
                        },
                        color = color,
                        style = stroke
                    )
                    // Bottom-left
                    drawPath(
                        Path().apply {
                            moveTo(inset, h - inset - arm)
                            lineTo(inset, h - inset)
                            lineTo(inset + arm, h - inset)
                        },
                        color = color,
                        style = stroke
                    )
                    // Bottom-right
                    drawPath(
                        Path().apply {
                            moveTo(w - inset - arm, h - inset)
                            lineTo(w - inset, h - inset)
                            lineTo(w - inset, h - inset - arm)
                        },
                        color = color,
                        style = stroke
                    )
                }

                drawBracket(palette.accent2.copy(alpha = 0.26f), haloW)
                drawBracket(palette.accent2, strokeW)
            }
        }
    }

    if (showZoomDialog && hasValidImage) {
        ZoomImageDialog(
            imageUrl = imageUrl,
            contentDescription = productName,
            onDismiss = { showZoomDialog = false }
        )
    }
}

/**
 * Native Jetpack Compose Canvas drawing of the 4 glowing holographic category icons
 * matching the exact reference SVGs in dawak-holo.html.
 */
@Composable
private fun HoloCategoryVectorIcon(
    theme: ProductDetailCategoryTheme,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 120f
        val glowStroke = Stroke(width = 6.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val mainStroke = Stroke(width = 2.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun DrawScope.drawIconPass(color: Color, stroke: Stroke) {
            when (theme) {
                ProductDetailCategoryTheme.MEDS -> {
                    // Medical box
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(14f * s, 40f * s),
                        size = Size(70f * s, 46f * s),
                        cornerRadius = CornerRadius(6f * s, 6f * s),
                        style = stroke
                    )
                    // Lid line
                    drawLine(color, Offset(14f * s, 54f * s), Offset(84f * s, 54f * s), stroke.width, StrokeCap.Round)
                    // Top handle
                    drawPath(
                        Path().apply {
                            moveTo(34f * s, 40f * s)
                            lineTo(34f * s, 28f * s)
                            lineTo(64f * s, 28f * s)
                            lineTo(64f * s, 40f * s)
                        },
                        color = color,
                        style = stroke
                    )
                    // Circle with plus inside box
                    drawCircle(color = color, radius = 8f * s, center = Offset(34f * s, 72f * s), style = stroke)
                    drawLine(color, Offset(34f * s, 67f * s), Offset(34f * s, 77f * s), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(29f * s, 72f * s), Offset(39f * s, 72f * s), stroke.width, StrokeCap.Round)

                    // Tilted capsule (-30 deg around 84, 70)
                    rotate(degrees = -30f, pivot = Offset(84f * s, 70f * s)) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(58f * s, 60f * s),
                            size = Size(52f * s, 20f * s),
                            cornerRadius = CornerRadius(10f * s, 10f * s),
                            style = stroke
                        )
                        drawLine(color, Offset(84f * s, 60f * s), Offset(84f * s, 80f * s), stroke.width, StrokeCap.Round)
                    }
                }
                ProductDetailCategoryTheme.HAIR -> {
                    // 3 vertical wavy silky hair strands
                    listOf(42f, 60f, 78f).forEach { x ->
                        val p = Path().apply {
                            moveTo(x * s, 24f * s)
                            quadraticTo((x - 10f) * s, 36f * s, x * s, 48f * s)
                            quadraticTo((x + 10f) * s, 60f * s, x * s, 72f * s)
                            quadraticTo((x - 10f) * s, 84f * s, x * s, 96f * s)
                        }
                        drawPath(p, color = color, style = stroke)
                    }
                    // Sparkle plus at top-right
                    drawLine(color, Offset(96f * s, 20f * s), Offset(96f * s, 30f * s), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(91f * s, 25f * s), Offset(101f * s, 25f * s), stroke.width, StrokeCap.Round)
                }
                ProductDetailCategoryTheme.SKIN -> {
                    // Serum teardrop
                    val dropPath = Path().apply {
                        moveTo(60f * s, 22f * s)
                        cubicTo(60f * s, 22f * s, 34f * s, 54f * s, 34f * s, 74f * s)
                        arcTo(
                            rect = Rect(34f * s, 48f * s, 86f * s, 100f * s),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = -180f,
                            forceMoveTo = false
                        )
                        cubicTo(86f * s, 54f * s, 60f * s, 22f * s, 60f * s, 22f * s)
                        close()
                    }
                    drawPath(dropPath, color = color, style = stroke)
                    // Inner drop highlight arc
                    val innerArc = Path().apply {
                        moveTo(48f * s, 76f * s)
                        quadraticTo(48f * s, 86f * s, 57f * s, 87f * s)
                    }
                    drawPath(innerArc, color = color, style = stroke)
                    // Tilted orbit ellipse (-12 deg around 60, 72)
                    rotate(degrees = -12f, pivot = Offset(60f * s, 72f * s)) {
                        drawOval(
                            color = color.copy(alpha = color.alpha * 0.65f),
                            topLeft = Offset(8f * s, 58f * s),
                            size = Size(104f * s, 28f * s),
                            style = stroke
                        )
                    }
                    // Sparkle plus
                    drawLine(color, Offset(96f * s, 24f * s), Offset(96f * s, 34f * s), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(91f * s, 29f * s), Offset(101f * s, 29f * s), stroke.width, StrokeCap.Round)
                }
                ProductDetailCategoryTheme.BODY -> {
                    // Pump lotion bottle
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(36f * s, 50f * s),
                        size = Size(48f * s, 56f * s),
                        cornerRadius = CornerRadius(14f * s, 14f * s),
                        style = stroke
                    )
                    // Pump neck & nozzle
                    drawPath(
                        Path().apply {
                            moveTo(60f * s, 50f * s)
                            lineTo(60f * s, 30f * s)
                            lineTo(78f * s, 30f * s)
                            moveTo(60f * s, 30f * s)
                            lineTo(50f * s, 30f * s)
                        },
                        color = color,
                        style = stroke
                    )
                    // Medical plus on bottle
                    drawLine(color, Offset(60f * s, 68f * s), Offset(60f * s, 90f * s), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(49f * s, 79f * s), Offset(71f * s, 79f * s), stroke.width, StrokeCap.Round)
                }
            }
        }

        // Soft glow halo pass + crisp foreground line pass
        drawIconPass(tint.copy(alpha = 0.25f), glowStroke)
        drawIconPass(tint, mainStroke)
    }
}
