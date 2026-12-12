package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.DawakTokens
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.config.PharmacyConfig
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.data.supabase.SupabaseCatalogRepository
import com.example.i18n.Strings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrangeBottom
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSectionAccentColor
import com.example.ui.theme.dawakSubheadingColor
import kotlinx.coroutines.delay
import java.util.Locale

fun formatPrice(price: Double, strings: Strings): String {
    val formatted = if (price % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f", price)
    } else {
        String.format(Locale.US, "%.2f", price)
    }
    return "$formatted ${strings.currency}"
}

@Composable
fun FallbackPillIcon(modifier: Modifier = Modifier, tint: Color = DawakPrimaryBlue.copy(alpha = 0.40f)) {
    Canvas(modifier = modifier.size(48.dp)) {
        val sx = size.width / 80f
        val sy = size.height / 80f
        drawRoundRect(
            color = tint,
            topLeft = Offset(20f * sx, 24f * sy),
            size = Size(40f * sx, 32f * sy),
            cornerRadius = CornerRadius(16f * sx, 16f * sy)
        )
        drawLine(
            color = DawakWhite.copy(alpha = 0.8f),
            start = Offset(40f * sx, 24f * sy),
            end = Offset(40f * sx, 56f * sy),
            strokeWidth = 2.5f * sx,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ZoomImageDialog(
    imageUrl: String,
    contentDescription: String,
    onDismiss: () -> Unit
) {
    val cleanUrl = SupabaseCatalogRepository.sanitizeImageUrl(imageUrl)
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            val context = LocalContext.current
            val plateShape = RoundedCornerShape(18.dp)
            val plateBorder = Color(0xFF2E7FE8).copy(alpha = 0.24f)
            val imageRequest = remember(cleanUrl, context) {
                ImageRequest.Builder(context)
                    .data(cleanUrl)
                    .size(720, 720)
                    .scale(Scale.FIT)
                    .precision(Precision.INEXACT)
                    .crossfade(180)
                    .memoryCacheKey(cleanUrl)
                    .diskCacheKey(cleanUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(4f / 3f)
                    .shadow(
                        elevation = 6.dp,
                        shape = plateShape,
                        clip = false,
                        ambientColor = Color(0xFF0A2A5E).copy(alpha = 0.16f),
                        spotColor = Color(0xFF1E78DA).copy(alpha = 0.18f)
                    )
                    .clip(plateShape)
                    .background(Color(0xFFF7F9FC))
                    .border(1.dp, plateBorder, plateShape)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    filterQuality = FilterQuality.Medium,
                    loading = {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            FallbackPillIcon(modifier = Modifier.size(64.dp))
                        }
                    },
                    error = {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            FallbackPillIcon(modifier = Modifier.size(64.dp))
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ProductImageBox(
    imageUrl: String,
    section: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    product: ProductEntity? = null
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val fallbackTint = if (isDark) DawakSkyBlue.copy(alpha = 0.65f) else DawakPrimaryBlue.copy(alpha = 0.45f)

    val cleanUrl = remember(imageUrl) {
        SupabaseCatalogRepository.sanitizeImageUrl(imageUrl)
    }
    var showZoom by remember { mutableStateOf(false) }
    var photoLoadFailed by remember(cleanUrl) { mutableStateOf(false) }
    var photoLoadSucceeded by remember(cleanUrl) { mutableStateOf(false) }

    val hasImage = cleanUrl.isNotBlank() && !photoLoadFailed

    if (hasImage) {
        BoxWithConstraints(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            val isCompactThumb = constraints.hasBoundedWidth && maxWidth < 120.dp
            val plateShape = RoundedCornerShape(if (isCompactThumb) 12.dp else 18.dp)
            val innerPad = if (isCompactThumb) 4.dp else 8.dp
            val targetRatio = 4f / 3f
            val plateSizeModifier = when {
                constraints.hasBoundedWidth && constraints.hasBoundedHeight -> {
                    if (maxWidth / maxHeight.coerceAtLeast(1.dp) > targetRatio) {
                        Modifier.height(maxHeight).aspectRatio(targetRatio)
                    } else {
                        Modifier.width(maxWidth).aspectRatio(targetRatio)
                    }
                }
                constraints.hasBoundedWidth -> Modifier.width(maxWidth).aspectRatio(targetRatio)
                else -> Modifier.fillMaxWidth().aspectRatio(targetRatio)
            }
            val plateBorderColor = Color(0xFF2E7FE8).copy(alpha = 0.24f)
            val decodeW = constraints.maxWidth.takeIf { constraints.hasBoundedWidth && it > 0 }?.coerceIn(120, 640) ?: 420
            val decodeH = ((decodeW * 3f) / 4f).toInt().coerceIn(90, 480)
            val imageRequest = remember(cleanUrl, context, decodeW, decodeH) {
                ImageRequest.Builder(context)
                    .data(cleanUrl)
                    .size(decodeW, decodeH)
                    .scale(Scale.FIT)
                    .precision(Precision.INEXACT)
                    .crossfade(160)
                    .memoryCacheKey("${cleanUrl}_${decodeW}x${decodeH}")
                    .diskCacheKey(cleanUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build()
            }

            Box(
                modifier = plateSizeModifier
                    .shadow(
                        elevation = 4.dp,
                        shape = plateShape,
                        clip = false,
                        ambientColor = Color(0xFF0A2A5E).copy(alpha = 0.14f),
                        spotColor = Color(0xFF1E78DA).copy(alpha = 0.16f)
                    )
                    .clip(plateShape)
                    .background(Color(0xFFF7F9FC))
                    .border(1.dp, plateBorderColor, plateShape)
                    .clickable(enabled = photoLoadSucceeded) { showZoom = true },
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPad),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    filterQuality = FilterQuality.Medium,
                    onSuccess = { photoLoadSucceeded = true },
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            FallbackPillIcon(tint = Color(0xFF258BE8).copy(alpha = 0.26f))
                        }
                    },
                    error = {
                        LaunchedEffect(cleanUrl) {
                            photoLoadFailed = true
                        }
                    }
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (product != null) {
                Medicine3DFallbackIllustration(product = product)
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    FallbackPillIcon(tint = fallbackTint)
                }
            }
        }
    }

    if (showZoom && cleanUrl.isNotBlank() && !photoLoadFailed) {
        ZoomImageDialog(
            imageUrl = cleanUrl,
            contentDescription = contentDescription,
            onDismiss = { showZoom = false }
        )
    }
}

@Composable
private fun ProductFallbackContent(
    product: ProductEntity?,
    pulseOverlay: Boolean = false
) {
    if (pulseOverlay) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            DawakPulseLoader(size = 34.dp)
        }
    } else if (product != null) {
        Medicine3DFallbackIllustration(product = product)
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            DawakIconLogo(
                size = 46.dp,
                alpha = 0.42f
            )
        }
    }
}

@Composable
fun FavoriteHeartButton(
    isFavorite: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circleSize: androidx.compose.ui.unit.Dp = 34.dp,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val heartRose = Color(0xFFF43F5E)

    val popScale = remember { Animatable(1f) }
    val haloProgress = remember { Animatable(0f) }
    var previousState by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(isFavorite) {
        if (isFavorite != previousState) {
            previousState = isFavorite
            if (!reducedMotion) {
                if (isFavorite) {
                    haloProgress.snapTo(0f)
                    popScale.snapTo(0.76f)
                    popScale.animateTo(
                        targetValue = 1.28f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessHigh
                        )
                    )
                    popScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    popScale.snapTo(0.85f)
                    popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
            }
        }
    }

    LaunchedEffect(isFavorite) {
        if (isFavorite && !reducedMotion) {
            haloProgress.snapTo(0f)
            haloProgress.animateTo(1f, tween(380))
        }
    }

    val iconTint by animateColorAsState(
        targetValue = when {
            isFavorite -> heartRose
            isDark -> DawakWhite.copy(alpha = 0.82f)
            else -> DawakDarkNavy.copy(alpha = 0.62f)
        },
        animationSpec = tween(180),
        label = "favoriteIconTint"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFavorite && isDark -> heartRose.copy(alpha = 0.22f)
            isFavorite -> Color(0xFFFFF1F2).copy(alpha = 0.96f)
            isDark -> DawakDarkNavy.copy(alpha = 0.80f)
            else -> DawakWhite.copy(alpha = 0.92f)
        },
        animationSpec = tween(180),
        label = "favoriteBgColor"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFavorite -> heartRose.copy(alpha = 0.60f)
            isDark -> DawakSkyBlue.copy(alpha = 0.25f)
            else -> DawakPrimaryBlue.copy(alpha = 0.16f)
        },
        animationSpec = tween(180),
        label = "favoriteBorderColor"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .drawBehind {
                    if (isFavorite && haloProgress.value > 0f && haloProgress.value < 1f) {
                        val ringAlpha = (1f - haloProgress.value) * 0.48f
                        drawCircle(
                            color = heartRose.copy(alpha = ringAlpha),
                            radius = size.minDimension * (0.5f + haloProgress.value * 0.42f)
                        )
                    }
                }
                .clip(CircleShape)
                .background(bgColor)
                .border(width = 1.dp, color = borderColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                    }
            )
        }
    }
}

@Composable
fun ProductCard(
    product: ProductEntity,
    language: AppLanguage,
    strings: Strings,
    onOpenDetails: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val model = remember(
        product.id,
        product.nameEn,
        product.nameAr,
        product.price,
        product.stock,
        product.imageUrl,
        product.strength,
        product.dosageForm,
        language
    ) {
        com.example.ui.screens.buildMedicineCardUiModel(
            product = product,
            language = language,
            strings = strings
        )
    }

    com.example.ui.screens.MedicineCenterFocusCard(
        model = model,
        isFavorite = isFavorite,
        reducedMotion = reducedMotion,
        strings = strings,
        onOpenDetails = onOpenDetails,
        onAddToCart = onAddToCart,
        onToggleFavorite = { onToggleFavorite?.invoke() },
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun OrderStatusStepper(
    status: String,
    strings: Strings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val steps = listOf(
        "received" to strings.stepReceived,
        "preparing" to strings.stepPreparing,
        "out_for_delivery" to strings.stepOutForDelivery,
        "delivered" to strings.stepDelivered
    )
    val icons = listOf(
        Icons.AutoMirrored.Outlined.ReceiptLong,
        Icons.Outlined.Inventory2,
        Icons.Filled.LocalShipping,
        Icons.Filled.CheckCircle
    )
    val stepColors = listOf(
        AccentSkyLightTop,
        AccentCyan,
        AccentTurquoise,
        AccentEmerald
    )
    val currentIndex = steps.indexOfFirst { it.first == status }.coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, (_, label) ->
                val isCompletedOrCurrent = index <= currentIndex
                val isCurrent = index == currentIndex
                val stepColor = stepColors[index]
                val circleColor by animateColorAsState(
                    targetValue = when {
                        isCurrent -> stepColor
                        isCompletedOrCurrent -> stepColor.copy(alpha = 0.78f)
                        isDark -> DawakSkyBlue.copy(alpha = 0.14f)
                        else -> Color(0xFFE2E8F0)
                    },
                    label = "stepColor"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .drawBehind {
                                if (isCurrent) {
                                    drawCircle(
                                        color = stepColor.copy(alpha = 0.36f),
                                        radius = size.minDimension * 0.65f
                                    )
                                }
                            }
                            .clip(CircleShape)
                            .background(circleColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icons[index],
                            contentDescription = label,
                            tint = if (isCompletedOrCurrent) DawakWhite else dawakSecondaryTextColor(isDark),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCompletedOrCurrent) {
                            if (isDark) stepColor else DawakDarkNavy
                        } else {
                            dawakSecondaryTextColor(isDark)
                        },
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (index < steps.lastIndex) {
                    val lineActive = index < currentIndex
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (lineActive) stepColor
                                else if (isDark) DawakSkyBlue.copy(alpha = 0.14f)
                                else Color(0xFFCBD5E1)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun MedicalDisclaimerBanner(
    strings: Strings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    RoyalGlassCard(
        cornerRadius = DawakTokens.HomeCardRadius,
        accentColor = Healthcare3DPalette.SuppliesTop,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon3DBadge(
                icon = Icons.Filled.Info,
                topColor = Healthcare3DPalette.SuppliesTop,
                bottomColor = Healthcare3DPalette.SuppliesBottom,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp,
                contentDescription = strings.medicalDisclaimerTitle
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = strings.medicalDisclaimerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Spacer(modifier = Modifier.height(4.dp))
                RoyalSectionDivider(accentColor = Healthcare3DPalette.SuppliesTop)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.medicalDisclaimerBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakBodyColor(isDark)
                )
            }
        }
    }
}

@Composable
fun PharmacyBrandBadge(
    pharmacyName: String,
    tagline: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DawakIconLogo(
            size = 40.dp,
            cornerRadius = 12.dp,
            contentDescription = pharmacyName
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = pharmacyName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tagline,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
