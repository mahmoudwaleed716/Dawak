package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ProductEntity
import com.example.data.supabase.SupabaseCatalogRepository
import com.example.data.supabase.packageTypeLabel
import com.example.data.supabase.usesList
import com.example.i18n.Strings
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.CairoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val StatTileShape = RoundedCornerShape(16.dp)
private val QtyButtonShape = RoundedCornerShape(16.dp)
private val MainCtaShape = RoundedCornerShape(20.dp)
private val ExtraCardShape = RoundedCornerShape(18.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: ProductEntity,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onAddToCart: (Int) -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    detailUiState: ProductDetailUiState? = null,
    onQuantityChange: ((newQty: Int, triggerBurst: Boolean) -> Unit)? = null,
    onFavoritePulse: (() -> Unit)? = null,
    onAddConfirmed: ((Int) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberPrefersReducedMotion()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isScreenVisible by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isScreenVisible = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> isScreenVisible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val categoryTheme = remember(product.id, product.section, product.categoryEn, product.categoryAr, product.subcategoryEn, product.subcategoryAr) {
        resolveProductDetailTheme(product)
    }
    val palette = remember(categoryTheme) { productDetailPaletteFor(categoryTheme) }
    val motionController = remember(product.id, categoryTheme) { ProductDetailMotionController() }

    // Fallback local state ONLY when caller (e.g., standalone unit test) does not pass ViewModel state
    var localState by remember(product.id) {
        mutableStateOf(ProductDetailUiState(productId = product.id, quantity = 1))
    }
    val effectiveState = if (detailUiState != null && detailUiState.productId == product.id) {
        detailUiState
    } else {
        localState
    }
    val maxStock = product.stock.coerceAtLeast(1)
    val qty = effectiveState.quantity.coerceIn(1, maxStock)
    val addedConfirmationQty = effectiveState.addedConfirmationQty

    // Sync ViewModel BPM boost & burst triggers into the motion controller
    LaunchedEffect(effectiveState.bpmBoostEventId) {
        if (effectiveState.bpmBoostEventId > 0L) {
            motionController.boostBpm(effectiveState.bpmBoostTarget)
        }
    }
    LaunchedEffect(effectiveState.burstEventId) {
        if (effectiveState.burstEventId > 0L) {
            motionController.triggerBurst(motionController.pointerNormX, motionController.pointerNormY)
        }
    }

    fun setQty(target: Int, triggerBurst: Boolean) {
        val clamped = target.coerceIn(1, maxStock)
        if (clamped == qty) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (onQuantityChange != null) {
            onQuantityChange(clamped, triggerBurst)
        } else {
            localState = localState.copy(
                quantity = clamped,
                bpmBoostEventId = localState.bpmBoostEventId + 1L,
                bpmBoostTarget = 110f,
                burstEventId = if (triggerBurst) localState.burstEventId + 1L else localState.burstEventId
            )
        }
    }

    val displayImageUrl = remember(product.imageUrl) {
        SupabaseCatalogRepository.sanitizeImageUrl(product.imageUrl)
    }
    val arabicTitle = remember(product.nameAr, product.nameEn) {
        product.nameAr.trim().ifBlank { product.nameEn.trim() }
    }
    val englishSubtitle = remember(product.nameEn, product.nameAr) {
        product.nameEn.trim().takeIf { it.isNotBlank() && it != arabicTitle }.orEmpty()
    }
    val isArabic = language == AppLanguage.AR
    val currencyUnit = if (isArabic) "ج.م" else strings.currency
    val headerTitle = if (isArabic) "ملف المنتج • ${product.id}" else "Product • ${product.id}"
    val priceTileLabel = if (isArabic) "السعر ج.م" else "Price"
    val stockTileLabel = if (isArabic) "الرصيد" else "Stock"
    val qtyTileLabel = if (isArabic) "الكمية" else "Qty"
    val disclaimerText = if (isArabic) {
        "إخلاء مسؤولية طبي: لا يغني عن استشارة الطبيب أو الصيدلي"
    } else {
        "Medical disclaimer: Does not replace a doctor or pharmacist consultation"
    }

    val animatedTotal by animateFloatAsState(
        targetValue = (product.price * qty).toFloat(),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "detail_animated_total"
    )

    val ctaGradientShift = if (isScreenVisible && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "cta_gradient_shift")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cta_shift"
        ).value
    } else {
        0.35f
    }

    var containerSize by remember { mutableStateOf(IntSize(1, 1)) }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it }
                .pointerInput(product.id, categoryTheme) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull()
                            if (change != null) {
                                if (change.pressed) {
                                    val w = containerSize.width.coerceAtLeast(1).toFloat()
                                    val h = containerSize.height.coerceAtLeast(1).toFloat()
                                    motionController.onPointerMoved(
                                        normX = change.position.x / w,
                                        normY = change.position.y / h
                                    )
                                } else {
                                    motionController.resetPointer()
                                }
                            }
                        }
                    }
                }
                .testTag("product_detail_root_${categoryTheme.name.lowercase(Locale.ROOT)}")
        ) {
            // 1) Full-screen live category Canvas background (<= 2x density, lifecycle-aware)
            ProductDetailLiveBackground(
                theme = categoryTheme,
                palette = palette,
                controller = motionController,
                isVisible = isScreenVisible,
                reducedMotion = reducedMotion,
                modifier = Modifier.fillMaxSize()
            )

            // 2) Scrollable foreground content column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 430.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // HEADER: Back button (Right in RTL), Title "ملف المنتج • {id}", Favorite heart (Left in RTL)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoundGlassHeaderButton(
                            palette = palette,
                            isActive = false,
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.searchBack,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = headerTitle,
                            fontFamily = CairoFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .testTag("detail_header_title")
                        )

                        RoundGlassHeaderButton(
                            palette = palette,
                            isActive = isFavorite,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFavorite?.invoke()
                                if (onFavoritePulse != null) {
                                    onFavoritePulse()
                                } else {
                                    localState = localState.copy(
                                        bpmBoostEventId = localState.bpmBoostEventId + 1L,
                                        bpmBoostTarget = 130f,
                                        burstEventId = localState.burstEventId + 1L
                                    )
                                }
                            },
                            modifier = Modifier.testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) strings.myMedicinesUnfavoriteDesc else strings.myMedicinesFavoriteDesc,
                                tint = if (isFavorite) Color.White else palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // MEDS ONLY: 3D Heart + Orbiting ECG Pulse Ring + "♥ 72 BPM" (stops completely on other themes)
                    if (categoryTheme == ProductDetailCategoryTheme.MEDS) {
                        Spacer(modifier = Modifier.height(2.dp))
                        MedsHeartEcgCanvas(
                            controller = motionController,
                            isVisible = isScreenVisible,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.testTag("detail_meds_heart_canvas")
                        )
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // 200dp SQUARE 3D HOLOGRAPHIC CARD
                    ProductDetailHoloCard(
                        imageUrl = displayImageUrl,
                        productName = arabicTitle,
                        palette = palette,
                        controller = motionController,
                        isVisible = isScreenVisible,
                        reducedMotion = reducedMotion
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // PRODUCT NAME (Arabic in Amiri Serif + English always LTR underneath)
                    Text(
                        text = arabicTitle,
                        style = TextStyle(
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            lineHeight = 38.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            shadow = Shadow(
                                color = palette.glow.copy(alpha = 0.85f),
                                offset = Offset.Zero,
                                blurRadius = 22f
                            )
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_product_name_ar")
                    )

                    if (englishSubtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = englishSubtitle,
                            style = TextStyle(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.6.sp,
                                color = palette.accent,
                                textAlign = TextAlign.Center,
                                textDirection = TextDirection.Ltr
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_product_name_en")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3 STAT TILES: السعر ج.م / الرصيد / الكمية
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProductDetailStatTile(
                            label = priceTileLabel,
                            value = String.format(Locale.US, "%.2f", product.price),
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_stat_price")
                        )
                        ProductDetailStatTile(
                            label = stockTileLabel,
                            value = "${product.stock}",
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_stat_stock")
                        )
                        ProductDetailStatTile(
                            label = qtyTileLabel,
                            value = "$qty",
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_stat_qty")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // QUANTITY ROW: "−" | Animated Total "{price} ج.م" | "+"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuantityGlassButton(
                            symbol = "−",
                            contentDescription = if (isArabic) "نقص الكمية" else "Decrease quantity",
                            enabled = qty > 1 && product.stock > 0,
                            palette = palette,
                            onClick = { setQty(qty - 1, triggerBurst = false) },
                            modifier = Modifier.testTag("detail_qty_minus_button")
                        )

                        Text(
                            text = "${String.format(Locale.US, "%.2f", animatedTotal)} $currencyUnit",
                            style = TextStyle(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 31.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                shadow = Shadow(
                                    color = palette.glow.copy(alpha = 0.85f),
                                    offset = Offset.Zero,
                                    blurRadius = 18f
                                )
                            ),
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("detail_animated_total")
                        )

                        QuantityGlassButton(
                            symbol = "+",
                            contentDescription = if (isArabic) "زيادة الكمية" else "Increase quantity",
                            enabled = qty < product.stock,
                            palette = palette,
                            onClick = { setQty(qty + 1, triggerBurst = true) },
                            modifier = Modifier.testTag("detail_qty_plus_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // BIG GRADIENT CTA BUTTON: "أضف للسلة" -> "تمت الإضافة ✓ ({qty})" for 1.8s
                    val ctaLabel = when {
                        product.stock <= 0 -> if (isArabic) "غير متوفر حالياً" else strings.outOfStock
                        addedConfirmationQty != null -> if (isArabic) {
                            "تمت الإضافة ✓ ($addedConfirmationQty)"
                        } else {
                            "Added ✓ ($addedConfirmationQty)"
                        }
                        else -> if (isArabic) "أضف للسلة" else strings.addToCart
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .drawBehind {
                                if (product.stock > 0) {
                                    drawRoundRect(
                                        color = palette.glow.copy(alpha = 0.50f),
                                        topLeft = Offset(6.dp.toPx(), 8.dp.toPx()),
                                        size = Size(size.width - 12.dp.toPx(), size.height),
                                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                                    )
                                }
                            }
                            .clip(MainCtaShape)
                            .background(
                                brush = if (product.stock > 0) {
                                    val shiftX = ctaGradientShift * 260f
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            palette.gradStart,
                                            palette.accent,
                                            palette.accent2,
                                            palette.accent
                                        ),
                                        startX = -shiftX,
                                        endX = 950f - shiftX
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            palette.tileBg,
                                            palette.tileBg
                                        )
                                    )
                                }
                            )
                            .then(
                                if (product.stock <= 0) {
                                    Modifier.border(1.5.dp, palette.lineBorder.copy(alpha = 0.5f), MainCtaShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(enabled = product.stock > 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddToCart(qty)
                                if (onAddConfirmed != null) {
                                    onAddConfirmed(qty)
                                } else {
                                    localState = localState.copy(
                                        addedConfirmationQty = qty,
                                        bpmBoostEventId = localState.bpmBoostEventId + 1L,
                                        bpmBoostTarget = 160f,
                                        burstEventId = localState.burstEventId + 1L
                                    )
                                    scope.launch {
                                        delay(1800L)
                                        localState = localState.copy(addedConfirmationQty = null)
                                    }
                                }
                            }
                            .testTag("detail_add_to_cart_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ctaLabel,
                            fontFamily = CairoFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (product.stock > 0) palette.ctaTextColor else palette.mutedText,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // MEDICAL DISCLAIMER
                    Text(
                        text = disclaimerText,
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.mutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_medical_disclaimer")
                    )

                    // PRESERVED SUPPLEMENTAL PRODUCT DETAILS (rendered cleanly below the fold when present)
                    ProductDetailSupplementalInfo(
                        product = product,
                        language = language,
                        strings = strings,
                        palette = palette
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun RoundGlassHeaderButton(
    palette: ProductDetailPalette,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .drawBehind {
                if (isActive) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to palette.glow.copy(alpha = 0.72f),
                            1f to Color.Transparent
                        ),
                        radius = size.minDimension * 0.85f
                    )
                }
            }
            .clip(CircleShape)
            .background(if (isActive) palette.gradStart else palette.tileBg, CircleShape)
            .border(1.5.dp, palette.lineBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun ProductDetailStatTile(
    label: String,
    value: String,
    palette: ProductDetailPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(StatTileShape)
            .background(palette.tileBg, StatTileShape)
            .border(1.5.dp, palette.lineBorder, StatTileShape)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontFamily = CairoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = AmiriFontFamily,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            maxLines = 1
        )
    }
}

@Composable
private fun QuantityGlassButton(
    symbol: String,
    contentDescription: String,
    enabled: Boolean,
    palette: ProductDetailPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(60.dp)
            .height(52.dp)
            .clip(QtyButtonShape)
            .background(
                color = if (enabled) palette.tileBg else palette.tileBg.copy(alpha = 0.45f),
                shape = QtyButtonShape
            )
            .border(
                width = 1.5.dp,
                color = if (enabled) palette.lineBorder else palette.lineBorder.copy(alpha = 0.4f),
                shape = QtyButtonShape
            )
            .semantics {
                this.contentDescription = contentDescription
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontFamily = CairoFontFamily,
            fontSize = 28.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) palette.accent else palette.accent.copy(alpha = 0.40f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductDetailSupplementalInfo(
    product: ProductEntity,
    language: AppLanguage,
    strings: Strings,
    palette: ProductDetailPalette
) {
    val isArabic = language == AppLanguage.AR
    val description = if (isArabic) product.descriptionAr.trim() else product.descriptionEn.trim()
    val usage = if (isArabic) product.usageInstructionsAr.trim() else product.usageInstructionsEn.trim()
    val uses = remember(product.id, product.extraFieldsJson) { product.usesList() }
    val packageType = remember(product.id, product.extraFieldsJson) { product.packageTypeLabel() }

    val validBarcode = remember(product.barcode) {
        formatValidBarcodeForDisplay(product.barcode)
    }

    val specEntries = remember(product, language) {
        buildList {
            if (product.activeIngredient.isNotBlank()) add(strings.activeIngredient to product.activeIngredient)
            if (product.dosageForm.isNotBlank()) add(strings.dosageForm to product.dosageForm)
            if (product.strength.isNotBlank()) add(strings.strengthSize to product.strength)
            if (packageType.isNotBlank()) add((if (isArabic) "العبوة" else "Package") to packageType)
            if (product.manufacturer.isNotBlank()) add(strings.manufacturer to product.manufacturer)
        }
    }

    val extraFields = remember(product.extraFieldsJson) {
        if (product.extraFieldsJson.isBlank()) emptyList()
        else try {
            val obj = org.json.JSONObject(product.extraFieldsJson)
            val list = mutableListOf<Pair<String, String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "").trim()
                if (k.isNotBlank() && v.isNotBlank()) list.add(k to v)
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    if (uses.isEmpty() && specEntries.isEmpty() && validBarcode == null && extraFields.isEmpty() && description.isBlank() && usage.isBlank()) {
        return
    }

    Spacer(modifier = Modifier.height(18.dp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uses.isNotEmpty()) {
            ThemedDetailSectionCard(palette = palette) {
                Text(
                    text = if (isArabic) "الاستخدامات الشائعة" else "Common Uses",
                    fontFamily = CairoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uses.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.tileBg)
                                .border(1.dp, palette.lineBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tag,
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        if (specEntries.isNotEmpty()) {
            ThemedDetailSectionCard(palette = palette) {
                specEntries.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = palette.lineBorder.copy(alpha = 0.25f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    ThemedSpecRow(label = label, value = value, palette = palette)
                }
            }
        }

        if (validBarcode != null) {
            ThemedBarcodeRow(
                label = strings.barcode,
                barcodeValue = validBarcode,
                palette = palette
            )
        }

        if (extraFields.isNotEmpty()) {
            ThemedDetailSectionCard(palette = palette) {
                Text(
                    text = strings.additionalDetails,
                    fontFamily = CairoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Spacer(modifier = Modifier.height(8.dp))
                extraFields.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = palette.lineBorder.copy(alpha = 0.25f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    ThemedSpecRow(label = label, value = value, palette = palette)
                }
            }
        }

        if (description.isNotBlank() || usage.isNotBlank()) {
            ThemedDetailSectionCard(palette = palette) {
                if (description.isNotBlank()) {
                    Text(
                        text = strings.description,
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = palette.textPrimary
                    )
                }
                if (description.isNotBlank() && usage.isNotBlank()) {
                    HorizontalDivider(
                        color = palette.lineBorder.copy(alpha = 0.25f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
                if (usage.isNotBlank()) {
                    Text(
                        text = if (product.section == "skincare") strings.skincareTipsTitle else strings.usageInstructions,
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = usage,
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemedDetailSectionCard(
    palette: ProductDetailPalette,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExtraCardShape)
            .background(palette.tileBg, ExtraCardShape)
            .border(1.dp, palette.lineBorder.copy(alpha = 0.7f), ExtraCardShape)
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
private fun ThemedSpecRow(
    label: String,
    value: String,
    palette: ProductDetailPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = CairoFontFamily,
            fontSize = 12.sp,
            color = palette.mutedText,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            fontFamily = CairoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            modifier = Modifier.weight(0.55f)
        )
    }
}

/**
 * Normalizes any Arabic-Indic / Eastern Arabic-Indic digits to Latin ASCII (0-9) and
 * returns the full, untrimmed barcode value only when it contains at least 8 digits.
 */
private fun formatValidBarcodeForDisplay(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val cleaned = raw.trim()
    if (cleaned.isEmpty()) return null
    val latinized = buildString(cleaned.length) {
        for (ch in cleaned) {
            when (ch) {
                in '\u0660'..'\u0669' -> append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                else -> append(ch)
            }
        }
    }
    val digitCount = latinized.count { it in '0'..'9' }
    return if (digitCount >= 8) latinized else null
}

@Composable
private fun ThemedBarcodeRow(
    label: String,
    barcodeValue: String,
    palette: ProductDetailPalette
) {
    val valueFontSize = when {
        barcodeValue.length > 18 -> 11.sp
        barcodeValue.length > 14 -> 12.sp
        else -> 13.sp
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_detail_barcode_row")
            .clip(ExtraCardShape)
            .background(palette.tileBg, ExtraCardShape)
            .border(1.dp, palette.lineBorder.copy(alpha = 0.85f), ExtraCardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(end = 12.dp)
        ) {
            SmallBarcodeGlyph(
                color = palette.accent,
                modifier = Modifier.size(width = 18.dp, height = 13.dp)
            )
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.mutedText,
                maxLines = 1,
                softWrap = false
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = barcodeValue,
                fontFamily = FontFamily.Monospace,
                fontSize = valueFontSize,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                style = TextStyle(textDirection = TextDirection.Ltr),
                modifier = Modifier.testTag("product_detail_barcode_value")
            )
        }
    }
}

@Composable
private fun SmallBarcodeGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Crisp 6-bar miniature barcode vector glyph
        val bars = floatArrayOf(
            0.00f, 0.11f,
            0.18f, 0.06f,
            0.31f, 0.14f,
            0.52f, 0.06f,
            0.65f, 0.12f,
            0.85f, 0.15f
        )
        var i = 0
        while (i < bars.size) {
            val left = w * bars[i]
            val barWidth = (w * bars[i + 1]).coerceAtLeast(1f)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
            i += 2
        }
    }
}
