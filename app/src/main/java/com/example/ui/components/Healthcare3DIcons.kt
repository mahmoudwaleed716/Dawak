package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentOrangeBottom
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleBottom
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentRoseBottom
import com.example.ui.theme.AccentRoseTop
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme

/**
 * Reusable 3D/4D dimensional icon badge with multi-stop gradients, directional lighting,
 * category-colored drop shadows, and optional Gold accent bezel (for Account & Settings).
 */
@Composable
fun Icon3DBadge(
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp,
    cornerRadius: Dp = 15.dp,
    selected: Boolean = false,
    goldAccent: Boolean = false,
    contentDescription: String? = null
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon3DScale"
    )
    val midColor = lerp(topColor, bottomColor, 0.48f)
    val rimLight = if (goldAccent) AccentGold else DawakWhite.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .shadow(
                elevation = if (selected) 10.dp else 5.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = topColor.copy(alpha = 0.45f),
                spotColor = bottomColor.copy(alpha = 0.60f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(topColor, midColor, bottomColor),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 4D top-left specular lighting bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DawakWhite.copy(alpha = 0.48f),
                        DawakWhite.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(this.size.width * 0.24f, this.size.height * 0.18f),
                    radius = this.size.minDimension * 0.68f
                ),
                radius = this.size.minDimension * 0.68f,
                center = Offset(this.size.width * 0.24f, this.size.height * 0.18f)
            )
            // Soft bottom-right ambient bounce highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (goldAccent) AccentGold else topColor).copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = Offset(this.size.width * 0.84f, this.size.height * 0.86f),
                    radius = this.size.minDimension * 0.48f
                ),
                radius = this.size.minDimension * 0.48f,
                center = Offset(this.size.width * 0.84f, this.size.height * 0.86f)
            )
            // Inner bevel rim (Gold for Account/Settings, translucent highlight-to-depth otherwise)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        rimLight,
                        if (goldAccent) AccentGoldDeep.copy(alpha = 0.65f) else DawakDarkNavy.copy(alpha = 0.26f)
                    )
                ),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(this.size.width - 2.dp.toPx(), this.size.height - 2.dp.toPx()),
                cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                style = Stroke(width = if (goldAccent) 1.7.dp.toPx() else 1.4.dp.toPx())
            )
        }

        // Depth drop shadow under the foreground icon glyph
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DawakDeepestNavy.copy(alpha = 0.30f),
            modifier = Modifier
                .size(iconSize)
                .padding(top = 1.6.dp, start = 1.dp)
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (goldAccent) Color(0xFFFFFBEB) else DawakWhite,
            modifier = Modifier.size(iconSize)
        )
    }
}

enum class MedicineVisualKind {
    BLISTER_TABLETS,
    CAPSULES,
    SYRUP_BOTTLE,
    CREAM_TUBE,
    VITAMINS_BOTTLE,
    INJECTION_VIAL,
    SKINCARE_SERUM,
    MEDICAL_SUPPLY
}

fun resolveMedicineVisualKind(product: ProductEntity): MedicineVisualKind {
    val form = product.dosageForm.lowercase()
    val catEn = product.categoryEn.lowercase()
    val catAr = product.categoryAr
    val subEn = product.subcategoryEn.lowercase()
    val subAr = product.subcategoryAr
    val nameEn = product.nameEn.lowercase()
    val nameAr = product.nameAr
    val section = product.section.lowercase()
    val combined = "$form $nameEn $nameAr $catEn $catAr $subEn $subAr"

    val isCareProduct = section == "skincare" ||
        section == "cosmetic" ||
        catEn in listOf("skin", "hair", "body", "cosmetics") ||
        subEn in listOf("skin", "hair", "body")

    if (isCareProduct) {
        return when {
            combined.contains("cream") || combined.contains("balm") || combined.contains("ointment") ||
                combined.contains("gel") || combined.contains("mask") || combined.contains("tube") ||
                combined.contains("كريم") || combined.contains("بلسم") || combined.contains("مرهم") ||
                combined.contains("جل") || combined.contains("ماسك") ->
                MedicineVisualKind.CREAM_TUBE
            else -> MedicineVisualKind.SKINCARE_SERUM
        }
    }

    return when {
        combined.contains("cream") || combined.contains("ointment") || combined.contains("gel") ||
            combined.contains("lotion") || combined.contains("balm") ||
            combined.contains("كريم") || combined.contains("مرهم") || combined.contains("جل") ||
            combined.contains("لوشن") || combined.contains("دهان") ->
            MedicineVisualKind.CREAM_TUBE

        combined.contains("injection") || combined.contains("vial") || combined.contains("ampoule") ||
            combined.contains("amp ") || combined.contains("syringe") ||
            combined.contains("حقن") || combined.contains("أمبول") || combined.contains("امبول") ->
            MedicineVisualKind.INJECTION_VIAL

        combined.contains("capsule") || combined.contains("softgel") || combined.contains("caps") ||
            Regex("\\bcap\\b").containsMatchIn(combined) || combined.contains("كبسول") ->
            MedicineVisualKind.CAPSULES

        combined.contains("tablet") || combined.contains("tabs") ||
            Regex("\\btab\\b").containsMatchIn(combined) ||
            combined.contains("أقراص") || combined.contains("اقراص") || combined.contains("قرص") ->
            MedicineVisualKind.BLISTER_TABLETS

        combined.contains("syrup") || combined.contains("suspension") || combined.contains("susp") ||
            combined.contains("شراب") || combined.contains("معلق") ->
            MedicineVisualKind.SYRUP_BOTTLE

        combined.contains("vitamin") || combined.contains("drops") || combined.contains("drop") ||
            combined.contains("centrum") || combined.contains("omega") || combined.contains("abidec") ||
            combined.contains("فيتامين") || combined.contains("نقط") || combined.contains("قطرة") ||
            combined.contains("قطره") ->
            MedicineVisualKind.VITAMINS_BOTTLE

        combined.contains("suppl") || combined.contains("مستلزم") || combined.contains("device") ->
            MedicineVisualKind.MEDICAL_SUPPLY

        // Generic medicine fallback: alternate tablets blister pack and orange medicine bottle
        combined.contains("mg") || combined.contains("مجم") ->
            MedicineVisualKind.BLISTER_TABLETS

        else -> MedicineVisualKind.VITAMINS_BOTTLE
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMedicineVisualKind3D(
    kind: MedicineVisualKind,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    when (kind) {
        MedicineVisualKind.BLISTER_TABLETS -> drawBlisterPack3D(cx, cy, w, h)
        MedicineVisualKind.CAPSULES -> drawCapsules3D(cx, cy, w, h)
        MedicineVisualKind.SYRUP_BOTTLE -> drawSyrupBottle3D(cx, cy, w, h)
        MedicineVisualKind.CREAM_TUBE -> drawCreamTube3D(cx, cy, w, h)
        MedicineVisualKind.VITAMINS_BOTTLE -> drawVitaminsBottle3D(cx, cy, w, h)
        MedicineVisualKind.INJECTION_VIAL -> drawInjectionVial3D(cx, cy, w, h)
        MedicineVisualKind.SKINCARE_SERUM -> drawSkincareBottle3D(cx, cy, w, h)
        MedicineVisualKind.MEDICAL_SUPPLY -> drawMedicalKit3D(cx, cy, w, h)
    }
}

/**
 * Direct frameless 3D product illustration for the 140dp product area on the shared product card:
 * - Soft sky-blue glow behind the illustration
 * - Soft drop shadow under it
 * - Existing category/dosage-form 3D illustration (~94dp tall) with colors unchanged
 * - Faint vertically-mirrored reflection below it (opacity 0.2, fading out smoothly)
 */
@Composable
fun MedicineNoPhotoHeroIllustration(
    product: ProductEntity?,
    modifier: Modifier = Modifier
) {
    val kind = if (product != null) {
        resolveMedicineVisualKind(product)
    } else {
        MedicineVisualKind.VITAMINS_BOTTLE
    }

    Canvas(
        modifier = modifier.fillMaxSize()
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        val mainArtH = 96.dp.toPx().coerceAtMost(h * 0.72f)
        val mainArtW = 132.dp.toPx().coerceAtMost(w * 0.88f)
        val mainTop = 4.dp.toPx()
        val mainCy = mainTop + mainArtH * 0.5f
        val baselineY = mainTop + mainArtH * 0.88f

        // 1) Soft sky-blue radial glow behind the product illustration
        val glowRadius = 62.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color(0xFF2EAAEB).copy(alpha = 0.44f),
                0.65f to Color(0xFF2EAAEB).copy(alpha = 0.14f),
                1.0f to Color.Transparent,
                center = Offset(cx, mainCy),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(cx, mainCy)
        )

        // 2) Soft drop shadow directly under the illustration (filter: drop-shadow(0 12px 14px rgba(0,0,0,.55)))
        val shadowW = 68.dp.toPx()
        val shadowH = 14.dp.toPx()
        drawOval(
            brush = Brush.radialGradient(
                0.0f to Color.Black.copy(alpha = 0.55f),
                0.65f to Color.Black.copy(alpha = 0.22f),
                1.0f to Color.Transparent,
                center = Offset(cx, baselineY + 2.dp.toPx()),
                radius = shadowW * 0.55f
            ),
            topLeft = Offset(cx - shadowW * 0.5f, baselineY - shadowH * 0.5f + 2.dp.toPx()),
            size = Size(shadowW, shadowH)
        )

        // 3) Faint mirrored reflection below the illustration (transform: scaleY(-1); opacity: 0.2; fading mask)
        val reflectionTop = baselineY - 2.dp.toPx()
        val reflectionHeight = (h - reflectionTop).coerceAtLeast(1f)
        drawContext.canvas.let { nativeCanvas ->
            val layerBounds = androidx.compose.ui.geometry.Rect(0f, reflectionTop, w, h)
            val layerPaint = androidx.compose.ui.graphics.Paint().apply {
                alpha = 0.20f
            }
            nativeCanvas.saveLayer(layerBounds, layerPaint)

            // Draw vertically flipped copy of the exact same illustration anchored at baselineY
            val reflectionPivot = Offset(cx, baselineY - 3.dp.toPx())
            withTransform({
                scale(
                    scaleX = 1f,
                    scaleY = -1f,
                    pivot = reflectionPivot
                )
            }) {
                drawMedicineVisualKind3D(
                    kind = kind,
                    cx = cx,
                    cy = mainCy,
                    w = mainArtW,
                    h = mainArtH
                )
            }

            // Mask out the reflection smoothly downward (linear-gradient(to bottom, #000 0%, transparent 65%))
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black,
                    0.58f to Color.Transparent,
                    1.0f to Color.Transparent,
                    startY = reflectionTop,
                    endY = reflectionTop + reflectionHeight
                ),
                topLeft = Offset(0f, reflectionTop),
                size = Size(w, reflectionHeight),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
            )

            nativeCanvas.restore()
        }

        // 4) Main 3D Product Illustration (existing drawings & colors unchanged)
        drawMedicineVisualKind3D(
            kind = kind,
            cx = cx,
            cy = mainCy,
            w = mainArtW,
            h = mainArtH
        )
    }
}

/**
 * Studio-lit category-specific 3D product illustration used when a product photo is unavailable.
 */
@Composable
fun Medicine3DFallbackIllustration(
    product: ProductEntity,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val kind = resolveMedicineVisualKind(product)

    val tintCenter = when (kind) {
        MedicineVisualKind.SKINCARE_SERUM,
        MedicineVisualKind.CREAM_TUBE -> AccentOrangeTop
        MedicineVisualKind.VITAMINS_BOTTLE -> AccentGold
        MedicineVisualKind.SYRUP_BOTTLE -> AccentTurquoise
        MedicineVisualKind.MEDICAL_SUPPLY,
        MedicineVisualKind.INJECTION_VIAL -> AccentPurpleTop
        MedicineVisualKind.BLISTER_TABLETS,
        MedicineVisualKind.CAPSULES -> AccentCyan
    }

    val bgColors = if (isDark) {
        listOf(lerp(Color(0xFF0E3E72), tintCenter, 0.22f), DawakDeepestNavy)
    } else {
        listOf(tintCenter.copy(alpha = 0.16f), DawakWhite)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(colors = bgColors))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            drawOval(
                color = if (isDark) Color.Black.copy(alpha = 0.35f) else DawakDarkNavy.copy(alpha = 0.12f),
                topLeft = Offset(cx - w * 0.28f, h * 0.78f),
                size = Size(w * 0.56f, h * 0.12f)
            )

            drawMedicineVisualKind3D(kind, cx, cy, w, h)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBlisterPack3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val cardW = (w * 0.56f).coerceAtMost(h * 0.85f)
    val cardH = h * 0.72f
    rotate(degrees = -12f, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = DawakDarkNavy.copy(alpha = 0.22f),
            topLeft = Offset(cx - cardW / 2f + 4.dp.toPx(), cy - cardH / 2f + 5.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(DawakWhite, DawakSkyBlue, Color(0xFFBAE6FD))
            ),
            topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            color = AccentCyan.copy(alpha = 0.75f),
            topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )
        val radius = (cardW * 0.16f).coerceAtLeast(5.dp.toPx())
        val cols = listOf(cx - cardW * 0.22f, cx + cardW * 0.22f)
        val rows = listOf(cy - cardH * 0.27f, cy, cy + cardH * 0.27f)
        rows.forEachIndexed { rIdx, py ->
            cols.forEachIndexed { cIdx, px ->
                drawCircle(
                    color = DawakPrimaryBlue.copy(alpha = 0.30f),
                    radius = radius * 1.06f,
                    center = Offset(px + 1.5.dp.toPx(), py + 2.dp.toPx())
                )
                val tabletColors = if ((rIdx + cIdx) % 2 == 0) {
                    listOf(DawakWhite, Color(0xFFBAE6FD), AccentCyan)
                } else {
                    listOf(DawakWhite, DawakSkyBlue, DawakBrightBlue)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = tabletColors,
                        center = Offset(px - radius * 0.3f, py - radius * 0.3f),
                        radius = radius * 1.4f
                    ),
                    radius = radius,
                    center = Offset(px, py)
                )
                drawLine(
                    color = DawakPrimaryBlue.copy(alpha = 0.45f),
                    start = Offset(px - radius * 0.55f, py),
                    end = Offset(px + radius * 0.55f, py),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCapsules3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val capLen = (w.coerceAtMost(h) * 0.54f)
    val capRad = capLen * 0.24f

    fun drawSingleCapsule(center: Offset, angle: Float, topColor: Color, bottomColor: Color) {
        rotate(degrees = angle, pivot = center) {
            drawRoundRect(
                color = DawakDarkNavy.copy(alpha = 0.20f),
                topLeft = Offset(center.x - capLen / 2f + 3.dp.toPx(), center.y - capRad + 4.dp.toPx()),
                size = Size(capLen, capRad * 2f),
                cornerRadius = CornerRadius(capRad, capRad)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(DawakWhite, DawakSkyBlue)),
                topLeft = Offset(center.x - capLen / 2f, center.y - capRad),
                size = Size(capLen, capRad * 2f),
                cornerRadius = CornerRadius(capRad, capRad)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                topLeft = Offset(center.x - capLen / 2f, center.y - capRad),
                size = Size(capLen * 0.54f, capRad * 2f),
                cornerRadius = CornerRadius(capRad, capRad)
            )
            drawRoundRect(
                color = DawakWhite.copy(alpha = 0.55f),
                topLeft = Offset(center.x - capLen * 0.36f, center.y - capRad * 0.68f),
                size = Size(capLen * 0.65f, capRad * 0.42f),
                cornerRadius = CornerRadius(capRad * 0.21f, capRad * 0.21f)
            )
        }
    }

    drawSingleCapsule(
        center = Offset(cx - w * 0.08f, cy - h * 0.06f),
        angle = -35f,
        topColor = AccentCyan,
        bottomColor = DawakPrimaryBlue
    )
    drawSingleCapsule(
        center = Offset(cx + w * 0.14f, cy + h * 0.14f),
        angle = 22f,
        topColor = AccentTurquoise,
        bottomColor = AccentTealDeep
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSyrupBottle3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val bodyW = (w * 0.28f).coerceAtMost(h * 0.42f)
    val bodyH = h * 0.50f
    val left = cx - bodyW * 0.72f
    val top = cy - bodyH * 0.30f

    val capW = bodyW * 0.54f
    val capH = h * 0.12f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(DawakWhite, Color(0xFFCCFBF1))),
        topLeft = Offset(left + (bodyW - capW) / 2f, top - capH - 3.dp.toPx()),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(AccentTurquoise, AccentEmerald, AccentTealDeep)
        ),
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.94f),
        topLeft = Offset(left + 2.dp.toPx(), top + bodyH * 0.24f),
        size = Size(bodyW - 4.dp.toPx(), bodyH * 0.48f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    val lx = left + bodyW / 2f
    val ly = top + bodyH * 0.48f
    val arm = bodyW * 0.28f
    val thick = arm * 0.36f
    drawRect(AccentTealDeep, Offset(lx - arm / 2f, ly - thick / 2f), Size(arm, thick))
    drawRect(AccentTealDeep, Offset(lx - thick / 2f, ly - arm / 2f), Size(thick, arm))

    val cupW = bodyW * 0.52f
    val cupH = bodyH * 0.42f
    val cupLeft = left + bodyW + 6.dp.toPx()
    val cupTop = top + bodyH - cupH
    val cupPath = Path().apply {
        moveTo(cupLeft, cupTop)
        lineTo(cupLeft + cupW, cupTop)
        lineTo(cupLeft + cupW * 0.84f, cupTop + cupH)
        lineTo(cupLeft + cupW * 0.16f, cupTop + cupH)
        close()
    }
    drawPath(
        path = cupPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF99F6E4).copy(alpha = 0.85f), DawakWhite.copy(alpha = 0.92f)))
    )
    drawPath(path = cupPath, color = DawakWhite, style = Stroke(width = 1.2.dp.toPx()))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCreamTube3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val tubeW = (w * 0.30f).coerceAtMost(h * 0.44f)
    val tubeH = h * 0.62f
    rotate(degrees = 18f, pivot = Offset(cx, cy)) {
        val left = cx - tubeW / 2f
        val top = cy - tubeH / 2f
        val bodyPath = Path().apply {
            moveTo(left - tubeW * 0.08f, top)
            lineTo(left + tubeW * 1.08f, top)
            lineTo(left + tubeW * 0.82f, top + tubeH * 0.78f)
            lineTo(left + tubeW * 0.18f, top + tubeH * 0.78f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.horizontalGradient(listOf(DawakWhite, Color(0xFFFFEDD5), Color(0xFFFED7AA)))
        )
        drawRect(
            color = AccentOrangeTop,
            topLeft = Offset(left + tubeW * 0.08f, top + tubeH * 0.25f),
            size = Size(tubeW * 0.84f, tubeH * 0.16f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(AccentOrangeBottom, AccentOrangeTop)),
            topLeft = Offset(cx - tubeW * 0.22f, top + tubeH * 0.78f),
            size = Size(tubeW * 0.44f, tubeH * 0.18f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVitaminsBottle3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val bodyW = (w * 0.32f).coerceAtMost(h * 0.46f)
    val bodyH = h * 0.50f
    val left = cx - bodyW * 0.60f
    val top = cy - bodyH * 0.30f

    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(DawakWhite, Color(0xFFFEF3C7))),
        topLeft = Offset(left + bodyW * 0.15f, top - h * 0.12f),
        size = Size(bodyW * 0.70f, h * 0.13f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(AccentGold, AccentOrangeTop, AccentGoldDeep)
        ),
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.94f),
        topLeft = Offset(left + 2.dp.toPx(), top + bodyH * 0.25f),
        size = Size(bodyW - 4.dp.toPx(), bodyH * 0.45f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawCircle(
        color = AccentOrangeBottom,
        radius = bodyW * 0.16f,
        center = Offset(left + bodyW / 2f, top + bodyH * 0.47f)
    )
    val softgelX = left + bodyW + 6.dp.toPx()
    val softgelY = top + bodyH * 0.72f
    rotate(degrees = -25f, pivot = Offset(softgelX, softgelY)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(AccentGold, AccentOrangeBottom)),
            topLeft = Offset(softgelX - 9.dp.toPx(), softgelY - 4.5.dp.toPx()),
            size = Size(18.dp.toPx(), 9.dp.toPx()),
            cornerRadius = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawInjectionVial3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val vialW = (w * 0.24f).coerceAtMost(h * 0.34f)
    val vialH = h * 0.44f
    val left = cx - vialW * 0.9f
    val top = cy - vialH * 0.22f

    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(AccentPurpleTop, AccentPurpleBottom)),
        topLeft = Offset(left + vialW * 0.14f, top - h * 0.11f),
        size = Size(vialW * 0.72f, h * 0.10f),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFEDE9FE), DawakWhite, Color(0xFFDDD6FE))),
        topLeft = Offset(left, top),
        size = Size(vialW, vialH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    val syrCenter = Offset(cx + vialW * 0.75f, cy)
    rotate(degrees = -30f, pivot = syrCenter) {
        val barW = 10.dp.toPx()
        val barH = h * 0.44f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(DawakWhite, Color(0xFFDDD6FE))),
            topLeft = Offset(syrCenter.x - barW / 2f, syrCenter.y - barH / 2f),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawLine(
            color = AccentPurpleBottom,
            start = Offset(syrCenter.x, syrCenter.y - barH / 2f),
            end = Offset(syrCenter.x, syrCenter.y - barH / 2f - 12.dp.toPx()),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSkincareBottle3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val bodyW = (w * 0.30f).coerceAtMost(h * 0.44f)
    val bodyH = h * 0.48f
    val left = cx - bodyW / 2f
    val top = cy - bodyH * 0.25f

    drawRect(
        color = DawakWhite,
        topLeft = Offset(cx - 3.dp.toPx(), top - h * 0.16f),
        size = Size(6.dp.toPx(), h * 0.16f)
    )
    drawRoundRect(
        color = AccentGold,
        topLeft = Offset(cx - 4.dp.toPx(), top - h * 0.18f),
        size = Size(16.dp.toPx(), 5.dp.toPx()),
        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFED7AA), AccentOrangeTop, AccentOrangeBottom)
        ),
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.92f),
        topLeft = Offset(left + 4.dp.toPx(), top + bodyH * 0.24f),
        size = Size(bodyW - 8.dp.toPx(), bodyH * 0.50f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawRoundRect(
        color = DawakWhite.copy(alpha = 0.45f),
        topLeft = Offset(left + 4.dp.toPx(), top + 6.dp.toPx()),
        size = Size(4.dp.toPx(), bodyH - 12.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMedicalKit3D(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val boxW = (w * 0.52f).coerceAtMost(h * 0.72f)
    val boxH = h * 0.48f
    val left = cx - boxW / 2f
    val top = cy - boxH / 2f + 4.dp.toPx()

    drawRoundRect(
        color = AccentPurpleBottom,
        topLeft = Offset(cx - boxW * 0.22f, top - 8.dp.toPx()),
        size = Size(boxW * 0.44f, 12.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(width = 3.5.dp.toPx())
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(AccentPurpleTop, AccentPurpleBottom)),
        topLeft = Offset(left, top),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
    )
    val arm = boxH * 0.46f
    val thick = arm * 0.34f
    drawRoundRect(
        color = DawakWhite,
        topLeft = Offset(cx - arm / 2f, top + boxH / 2f - thick / 2f),
        size = Size(arm, thick),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
    drawRoundRect(
        color = DawakWhite,
        topLeft = Offset(cx - thick / 2f, top + boxH / 2f - arm / 2f),
        size = Size(thick, arm),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}
