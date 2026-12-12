package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.prescriptions.PrescriptionsRepository
import com.example.ui.PrescriptionUploadUiState
import com.example.ui.components.DawakTextField
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.util.BookingDateTimeUtils
import com.example.util.ChatMediaUtils
import java.io.File
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.UserEntity
import com.example.data.orders.FirestoreOrderItem
import com.example.i18n.Strings
import com.example.ui.components.DawakBrandPattern
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.LocalBottomNavContentPadding
import com.example.ui.components.DawakIconLogo
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.ObserveScrollForBackgroundPerf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.promotions.PromotionItem
import com.example.data.promotions.PromotionsRepository
import com.example.ui.components.ProductCard
import com.example.ui.components.PromotionArtworkBox
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.formatPrice
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.components.royalStaggeredEntrance
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.OfferOrange
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos

/**
 * Centralized Home screen design tokens (Parts 1, 2, and 3).
 * Created once and reused everywhere inside the Home screen for both Dark Mode (base) and Light Mode.
 * Every text color is contrast-verified (>= 4.5:1) against its surface in both Dark and Light modes.
 */
@Immutable
internal data class HomeDesignTokens(
    val isDark: Boolean,
    val backgroundGradientStops: List<Color>,
    val topGlowColor: Color,
    val sideGlowColor: Color,
    val glassCardFillColors: List<Color>,
    val glassCardBorderColor: Color,
    val glassCardBorderWidth: Dp,
    val glassCardRadius: Dp,
    val primaryActionGradientColors: List<Color>,
    val primaryActionTextColor: Color,
    val primaryActionGlowColor: Color,
    val goldGradientColors: List<Color>,
    val goldTextColor: Color,
    val goldGlowColor: Color,
    val titleTextColor: Color,
    val bodyTextColor: Color,
    val secondaryTextColor: Color,
    val disabledOrOldPriceTextColor: Color,
    val priceTextColor: Color,
    val sectionBarGradientColors: List<Color>,
    val heroTitleGlowShadow: Shadow,
    val overBackgroundTextShadow: Shadow,
    val rxSphereGradientColors: List<Color>,
    val rxRimGradientColors: List<Color>,
    val rxInnerShineColor: Color,
    val rxOuterGlowColor: Color,
    val rxPressRippleColor: Color,
    val rxSubtitleTextColor: Color,
    val rxBaseEllipseColor: Color,
    val rxEllipseOpacities: List<Float>,
    val rxBaseGlowColor: Color,
    val rxBeamColor: Color,
    val rxScanLineColor: Color,
    val rxSparkleColors: List<Color>,
    val orbitShapeColors: List<Color>,
    val amberRingColor: Color,
    val amberRingTrackColor: Color,
    val newBadgeBackgroundColor: Color,
    val newBadgeTextColor: Color,
    val offerImageBoxFillColor: Color,
    val offerImageBoxBorderColor: Color,
    val offerCardFillColors: List<Color>,
    val offerInnerPanelFillColors: List<Color>,
    val offerProductTileFillColors: List<Color>,
    val offerProductTileBorderColor: Color,
    val offerCardBorderColor: Color,
    val offerCardBorderWidth: Dp,
    val offerCardShadowOrLipColor: Color,
    val offerCardLipBorderColor: Color,
    val offerCardGlowColor: Color,
    val offerTitleTextColor: Color,
    val offerNewPriceTextColor: Color,
    val offerOldPriceTextColor: Color,
    val offerDetailsTextColor: Color,
    val offerBadgeBgColor: Color,
    val offerBadgeTextColor: Color,
    val offerActiveDotColors: List<Color>,
    val offerInactiveDotColor: Color,
    val pagerActiveDotColors: List<Color>,
    val pagerInactiveDotColor: Color,
    val tipCardFillColors: List<Color>,
    val tipCardBorderColor: Color,
    val tipCardShadowColor: Color,
    val tipTitleColor: Color,
    val tipBodyTextColor: Color,
    val tipCounterTextColor: Color,
    val tipImageContainerFillColors: List<Color>,
    val tipImageContainerBorderColor: Color,
    val tipSolidPanelColor: Color,
    val orderIconBoxFillColor: Color,
    val orderIconBoxBorderColor: Color,
    val orderIconTintColor: Color,
    val orderProgressTrackColor: Color,
    val orderGhostButtonFillColor: Color,
    val orderGhostButtonBorderColor: Color,
    val orderGhostButtonTextColor: Color,
    val orderUnreadDotColor: Color,
    val orderUnreadDotGlowColor: Color
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(colors = backgroundGradientStops)

    val glassCardBrush: Brush
        get() = Brush.verticalGradient(colors = glassCardFillColors)

    val primaryActionBrush: Brush
        get() = Brush.horizontalGradient(colors = primaryActionGradientColors)

    val goldBrush: Brush
        get() = Brush.linearGradient(colors = goldGradientColors)

    val sectionBarBrush: Brush
        get() = Brush.verticalGradient(colors = sectionBarGradientColors)
}

@Composable
internal fun rememberHomeDesignTokens(isDark: Boolean): HomeDesignTokens {
    val density = LocalDensity.current
    return remember(isDark, density.density) {
        val textShadowOffsetY = with(density) { 1.dp.toPx() }
        val textShadowBlur = with(density) { 3.dp.toPx() }
        val heroGlowBlur = with(density) { 14.dp.toPx() }
        if (isDark) {
            HomeDesignTokens(
                isDark = true,
                backgroundGradientStops = listOf(
                    DawakTokens.DarkBgTop,
                    DawakTokens.DarkBgBottom
                ),
                topGlowColor = DawakBrightBlue.copy(alpha = 0.20f),
                sideGlowColor = DawakPrimaryBlue.copy(alpha = 0.22f),
                glassCardFillColors = listOf(
                    Color(0x6B286EE6), // rgba(40,110,230,.42)
                    Color(0xEB061A5A)  // rgba(6,26,90,.92)
                ),
                glassCardBorderColor = Color(0x8CAAF0FF), // rgba(170,240,255,.55)
                glassCardBorderWidth = 1.dp,
                glassCardRadius = 22.dp,
                primaryActionGradientColors = listOf(
                    Color(0xFF19F0D0),
                    Color(0xFF1AA7F0)
                ),
                primaryActionTextColor = Color(0xFF03154D),
                primaryActionGlowColor = Color(0x6619F0D0),
                goldGradientColors = listOf(
                    Color(0xFFFFC83D),
                    Color(0xFFFF9F1C)
                ),
                goldTextColor = Color(0xFF1A1200),
                goldGlowColor = Color(0x77FFB02E),
                titleTextColor = Color(0xFFFFFFFF),
                bodyTextColor = Color(0xFFEAF2FF),
                secondaryTextColor = Color(0xFFC8DAFA), // >= 6.4:1 contrast across glass cards
                disabledOrOldPriceTextColor = Color(0xFFB8CCF0), // >= 5.5:1 contrast across glass cards
                priceTextColor = Color(0xFFFFFFFF), // Prices are ALWAYS white in dark mode
                sectionBarGradientColors = listOf(
                    Color(0xFF19F0D0),
                    Color(0xFFFFC83D)
                ),
                heroTitleGlowShadow = Shadow(
                    color = Color(0x8019F0D0),
                    offset = Offset(0f, textShadowOffsetY),
                    blurRadius = heroGlowBlur
                ),
                overBackgroundTextShadow = Shadow(
                    color = Color(0x73000000), // rgba(0,0,0,.45)
                    offset = Offset(0f, textShadowOffsetY),
                    blurRadius = textShadowBlur
                ),
                rxSphereGradientColors = listOf(
                    DawakTokens.DarkRxSphereTop,
                    DawakTokens.DarkRxSphereMid,
                    DawakTokens.DarkRxSphereBottom
                ),
                rxRimGradientColors = listOf(
                    DawakTokens.DarkRxRimStart,
                    DawakTokens.DarkRxRimMid,
                    DawakTokens.DarkRxRimEnd
                ),
                rxInnerShineColor = DawakTokens.DarkRxInnerShine,
                rxOuterGlowColor = Color.Transparent,
                rxPressRippleColor = DawakTokens.DarkRxPressRipple,
                rxSubtitleTextColor = DawakTokens.DarkRxSubtitleText,
                rxBaseEllipseColor = DawakTokens.DarkRxBaseEllipse,
                rxEllipseOpacities = listOf(0.90f, 0.60f, 0.40f, 0.25f),
                rxBaseGlowColor = DawakTokens.DarkRxBaseGlow,
                rxBeamColor = DawakTokens.DarkRxBaseEllipse,
                rxScanLineColor = DawakTokens.DarkRxScanLine,
                rxSparkleColors = listOf(
                    DawakTokens.DarkOrbitSparkle1,
                    DawakTokens.DarkOrbitSparkle3,
                    DawakTokens.DarkOrbitSparkle4,
                    DawakTokens.DarkOrbitSparkle2
                ),
                orbitShapeColors = listOf(
                    DawakTokens.DarkOrbitSparkle1,
                    DawakTokens.DarkOrbitSparkle2,
                    DawakTokens.DarkOrbitSparkle3,
                    DawakTokens.DarkOrbitSparkle4
                ),
                amberRingColor = Color(0xFFFFC83D),
                amberRingTrackColor = Color(0x38FFC83D),
                newBadgeBackgroundColor = Color(0xFFF7E3A8),
                newBadgeTextColor = Color(0xFF2A1700),
                offerImageBoxFillColor = Color(0x14FFFFFF),
                offerImageBoxBorderColor = Color(0x59A0E6FF),
                offerCardFillColors = listOf(
                    DawakTokens.DarkOfferCardStart,
                    DawakTokens.DarkOfferCardEnd
                ),
                offerInnerPanelFillColors = listOf(
                    DawakTokens.DarkOfferInnerPanelStart,
                    DawakTokens.DarkOfferInnerPanelEnd
                ),
                offerProductTileFillColors = listOf(
                    DawakTokens.DarkOfferProductTileStart,
                    DawakTokens.DarkOfferProductTileEnd
                ),
                offerProductTileBorderColor = DawakTokens.DarkOfferProductTileBorder,
                offerCardBorderColor = DawakTokens.DarkOfferBorder,
                offerCardBorderWidth = 2.dp,
                offerCardShadowOrLipColor = DawakTokens.DarkOfferLip,
                offerCardLipBorderColor = DawakTokens.DarkOfferLipBorder,
                offerCardGlowColor = DawakTokens.DarkOfferGlow,
                offerTitleTextColor = DawakTokens.DarkOfferTitleText,
                offerNewPriceTextColor = DawakTokens.DarkOfferNewPriceText,
                offerOldPriceTextColor = DawakTokens.DarkOfferOldPriceText,
                offerDetailsTextColor = DawakTokens.DarkOfferDetailsText,
                offerBadgeBgColor = DawakTokens.DarkOfferBadgeBg,
                offerBadgeTextColor = DawakTokens.DarkOfferBadgeText,
                offerActiveDotColors = listOf(
                    DawakTokens.DarkOfferDotActive1,
                    DawakTokens.DarkOfferDotActive2,
                    DawakTokens.DarkOfferDotActive3
                ),
                offerInactiveDotColor = DawakTokens.DarkOfferDotInactive,
                pagerActiveDotColors = listOf(
                    Color(0xFF19F0D0),
                    Color(0xFF1AA7F0)
                ),
                pagerInactiveDotColor = DawakTokens.DarkTipsDotInactive,
                tipCardFillColors = listOf(
                    Color(0x6B286EE6),
                    Color(0xEB061A5A)
                ),
                tipCardBorderColor = Color(0x8CAAF0FF),
                tipCardShadowColor = Color.Transparent,
                tipTitleColor = Color(0xFF19F0D0),
                tipBodyTextColor = Color(0xFFEAF2FF),
                tipCounterTextColor = Color(0xFFC8DAFA),
                tipImageContainerFillColors = listOf(Color.Transparent, Color.Transparent),
                tipImageContainerBorderColor = Color.Transparent,
                tipSolidPanelColor = Color(0xEB03154D), // rgba(3,21,77,.92)
                orderIconBoxFillColor = Color(0x2E19F0D0), // rgba(25,240,208,.18)
                orderIconBoxBorderColor = Color(0x9919F0D0), // rgba(25,240,208,.60)
                orderIconTintColor = Color(0xFF19F0D0),
                orderProgressTrackColor = Color(0x2EFFFFFF), // rgba(255,255,255,.18)
                orderGhostButtonFillColor = Color(0x1FFFFFFF), // rgba(255,255,255,.12)
                orderGhostButtonBorderColor = Color(0xFFFFFFFF), // white 1dp border
                orderGhostButtonTextColor = Color(0xFFFFFFFF),
                orderUnreadDotColor = Color(0xFFFFC83D),
                orderUnreadDotGlowColor = Color(0x99FFC83D)
            )
        } else {
            HomeDesignTokens(
                isDark = false,
                backgroundGradientStops = listOf(
                    DawakTokens.LightBgTop,
                    DawakTokens.LightBgBottom
                ),
                topGlowColor = DawakBrightBlue.copy(alpha = 0.12f),
                sideGlowColor = DawakPrimaryBlue.copy(alpha = 0.10f),
                glassCardFillColors = listOf(
                    Color(0xD9FFFFFF),
                    Color(0xCCFFFFFF)
                ),
                glassCardBorderColor = Color(0x591264A3), // rgba(18,100,163,.35)
                glassCardBorderWidth = 1.dp,
                glassCardRadius = 22.dp,
                primaryActionGradientColors = listOf(
                    Color(0xFF258BE8),
                    Color(0xFF1264A3)
                ),
                primaryActionTextColor = Color(0xFFFFFFFF),
                primaryActionGlowColor = Color(0x38258BE8),
                goldGradientColors = listOf(
                    Color(0xFFFFC83D),
                    Color(0xFFFF9F1C)
                ),
                goldTextColor = Color(0xFF1A1200),
                goldGlowColor = Color(0x55FFB02E),
                titleTextColor = Color(0xFF082B50), // >= 12.5:1 contrast on light glass
                bodyTextColor = Color(0xFF0C3560), // >= 10.8:1 contrast on light glass
                secondaryTextColor = Color(0xFF1E4E7A), // >= 7.8:1 contrast on light glass
                disabledOrOldPriceTextColor = Color(0xFF2D5C88), // >= 5.9:1 contrast on light glass
                priceTextColor = Color(0xFF082B50),
                sectionBarGradientColors = listOf(
                    DawakTokens.LightOrbitPastelCyan,
                    DawakTokens.LightOfferNewPriceText
                ),
                heroTitleGlowShadow = Shadow(
                    color = Color(0x241D6FE0),
                    offset = Offset(0f, textShadowOffsetY),
                    blurRadius = textShadowBlur
                ),
                overBackgroundTextShadow = Shadow(
                    color = Color(0xB3FFFFFF),
                    offset = Offset(0f, textShadowOffsetY),
                    blurRadius = textShadowBlur
                ),
                rxSphereGradientColors = listOf(
                    DawakTokens.LightRxSphereTop,
                    DawakTokens.LightRxSphereMid,
                    DawakTokens.LightRxSphereBottom
                ),
                rxRimGradientColors = listOf(
                    DawakTokens.LightRxRimStart,
                    DawakTokens.LightRxRimMid,
                    DawakTokens.LightRxRimEnd
                ),
                rxInnerShineColor = DawakTokens.LightRxInnerShine,
                rxOuterGlowColor = DawakTokens.LightRxOuterGlow,
                rxPressRippleColor = DawakTokens.LightRxPressRipple,
                rxSubtitleTextColor = DawakTokens.LightRxSubtitleText,
                rxBaseEllipseColor = DawakTokens.LightRxBaseEllipse,
                rxEllipseOpacities = listOf(0.60f, 0.52f, 0.43f, 0.35f),
                rxBaseGlowColor = DawakTokens.LightRxBaseGlow,
                rxBeamColor = DawakTokens.LightRxBeam,
                rxScanLineColor = DawakTokens.LightRxScanLine,
                rxSparkleColors = listOf(
                    DawakTokens.LightOrbitPastelBlue,
                    DawakTokens.LightOrbitPastelCyan,
                    DawakTokens.LightOrbitPastelSky,
                    DawakTokens.LightOrbitPastelAqua
                ),
                orbitShapeColors = listOf(
                    DawakTokens.LightOrbitPastelBlue,
                    DawakTokens.LightOrbitPastelCyan,
                    DawakTokens.LightOrbitPastelSky,
                    DawakTokens.LightOrbitPastelAqua
                ),
                amberRingColor = Color(0xFFD98A00),
                amberRingTrackColor = Color(0x38D98A00),
                newBadgeBackgroundColor = Color(0xFFF7E3A8),
                newBadgeTextColor = Color(0xFF2A1700),
                offerImageBoxFillColor = Color(0x141264A3),
                offerImageBoxBorderColor = Color(0x401264A3),
                offerCardFillColors = listOf(
                    DawakTokens.LightOfferCardStart,
                    DawakTokens.LightOfferCardEnd
                ),
                offerInnerPanelFillColors = listOf(
                    DawakTokens.LightOfferInnerPanelStart,
                    DawakTokens.LightOfferInnerPanelEnd
                ),
                offerProductTileFillColors = listOf(
                    DawakTokens.LightOfferProductTileStart,
                    DawakTokens.LightOfferProductTileEnd
                ),
                offerProductTileBorderColor = DawakTokens.LightOfferProductTileBorder,
                offerCardBorderColor = DawakTokens.LightOfferBorder,
                offerCardBorderWidth = 1.5.dp,
                offerCardShadowOrLipColor = DawakTokens.LightOfferLip,
                offerCardLipBorderColor = DawakTokens.LightOfferLipBorder,
                offerCardGlowColor = DawakTokens.LightOfferBorder,
                offerTitleTextColor = DawakTokens.LightOfferTitleText,
                offerNewPriceTextColor = DawakTokens.LightOfferNewPriceText,
                offerOldPriceTextColor = DawakTokens.LightOfferOldPriceText,
                offerDetailsTextColor = DawakTokens.LightOfferDetailsText,
                offerBadgeBgColor = DawakTokens.LightOfferBadgeBg,
                offerBadgeTextColor = DawakTokens.LightOfferBadgeText,
                offerActiveDotColors = listOf(
                    DawakTokens.LightPagerDotActiveStart,
                    DawakTokens.LightPagerDotActiveEnd
                ),
                offerInactiveDotColor = DawakTokens.LightPagerDotInactive,
                pagerActiveDotColors = listOf(
                    DawakTokens.LightPagerDotActiveStart,
                    DawakTokens.LightPagerDotActiveEnd
                ),
                pagerInactiveDotColor = DawakTokens.LightPagerDotInactive,
                tipCardFillColors = listOf(
                    DawakTokens.LightTipsCardTop,
                    DawakTokens.LightTipsCardBottom
                ),
                tipCardBorderColor = DawakTokens.LightTipsCardBorder,
                tipCardShadowColor = DawakTokens.LightTipsCardShadow,
                tipTitleColor = DawakTokens.LightTipsTitleText,
                tipBodyTextColor = DawakTokens.LightTipsBodyText,
                tipCounterTextColor = DawakTokens.LightTipsCounterText,
                tipImageContainerFillColors = listOf(
                    DawakTokens.LightTipsImageBgTop,
                    DawakTokens.LightTipsImageBgBottom
                ),
                tipImageContainerBorderColor = DawakTokens.LightTipsImageBorder,
                tipSolidPanelColor = Color(0xF5F4F9FF),
                orderIconBoxFillColor = Color(0x1F1264A3),
                orderIconBoxBorderColor = Color(0x661264A3),
                orderIconTintColor = Color(0xFF1264A3),
                orderProgressTrackColor = Color(0x291264A3),
                orderGhostButtonFillColor = Color(0x141264A3),
                orderGhostButtonBorderColor = Color(0xFF1264A3),
                orderGhostButtonTextColor = Color(0xFF082B50),
                orderUnreadDotColor = Color(0xFFE09200),
                orderUnreadDotGlowColor = Color(0x66FFC83D)
            )
        }
    }
}

@Composable
internal fun HomeSectionTitle(
    title: String,
    tokens: HomeDesignTokens,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(tokens.sectionBarBrush)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                shadow = tokens.overBackgroundTextShadow
            ),
            color = tokens.titleTextColor
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    products: List<ProductEntity>,
    isProductsLoading: Boolean = false,
    currentUser: UserEntity?,
    language: AppLanguage,
    strings: Strings,
    scrollToTopTrigger: Int = 0,
    promotions: List<PromotionItem> = emptyList(),
    onOpenProduct: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onNavigateCatalog: (section: String, category: String?) -> Unit,
    onNavigateServices: () -> Unit,
    onOpenPharmacistChat: () -> Unit = onNavigateServices,
    onOpenMyHealth: () -> Unit = {},
    myHealthTakenCount: Int = 0,
    myHealthTotalCount: Int = 0,
    myHealthAlertCount: Int = 0,
    todayAdherenceSummary: com.example.util.TodayAdherenceSummary? = null,
    autoOpenPrescriptionSheet: Boolean = false,
    onConsumeAutoOpenPrescriptionSheet: () -> Unit = {},
    onRequireLoginForPrescription: () -> Unit = {},
    onOpenAccountForAddress: () -> Unit = {},
    prescriptionUploadState: PrescriptionUploadUiState = PrescriptionUploadUiState(),
    onClearPrescriptionError: () -> Unit = {},
    onReportPrescriptionFileTooLarge: () -> Unit = {},
    onSubmitPrescriptionToFirestore: (imageUri: Uri, notes: String, onConfirmedSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onSubmitPrescription: (name: String, phone: String, address: String, rxUri: String, notes: String) -> Unit = { _, _, _, _, _ -> },
    favoriteProductIds: Set<Long> = emptySet(),
    onToggleFavorite: (ProductEntity) -> Unit = {},
    homeSearchResults: List<ProductEntity> = emptyList(),
    isHomeSearchLoading: Boolean = false,
    onSearchHome: ((String) -> Unit)? = null,
    cloudOrders: List<FirestoreOrderItem> = emptyList(),
    localOrders: List<OrderEntity> = emptyList(),
    unreadChatCount: Int = 0,
    onOpenOrdersScreen: (orderId: String?) -> Unit = {},
    onOpenPharmacyDirections: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    var showRxSheet by remember { mutableStateOf(false) }
    var showRxLoginDialog by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val homeTokens = rememberHomeDesignTokens(isDark = isDark)
    val reducedMotion = rememberPrefersReducedMotion()
    val orbitState = rememberHomeOrbitBackgroundState()
    var homeContainerTopInRoot by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    ObserveScrollForBackgroundPerf(
        isScrollInProgress = listState.isScrollInProgress,
        scrollIndex = listState.firstVisibleItemIndex,
        scrollOffsetPx = listState.firstVisibleItemScrollOffset
    )
    val haptic = LocalHapticFeedback.current

    val handleOpenPrescriptionClick: () -> Unit = {
        if (currentUser == null) {
            showRxLoginDialog = true
        } else {
            onClearPrescriptionError()
            showRxSheet = true
        }
    }

    LaunchedEffect(autoOpenPrescriptionSheet, currentUser) {
        if (autoOpenPrescriptionSheet && currentUser != null) {
            onConsumeAutoOpenPrescriptionSheet()
            onClearPrescriptionError()
            showRxLoginDialog = false
            showRxSheet = true
        }
    }

    LaunchedEffect(searchQuery) {
        onSearchHome?.invoke(searchQuery)
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(300)
            debouncedSearchQuery = searchQuery
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val searchResults = remember(debouncedSearchQuery, homeSearchResults, products, onSearchHome) {
        if (debouncedSearchQuery.isBlank()) {
            emptyList()
        } else if (onSearchHome != null && (homeSearchResults.isNotEmpty() || !isHomeSearchLoading)) {
            if (homeSearchResults.isNotEmpty()) {
                homeSearchResults
            } else {
                val normQ = com.example.util.SearchNormalizer.normalizeForSearch(debouncedSearchQuery)
                products.filter {
                    com.example.util.SearchNormalizer.matchesSearch(it, normQ, alreadyNormalized = true)
                }.take(30)
            }
        } else {
            val normQ = com.example.util.SearchNormalizer.normalizeForSearch(debouncedSearchQuery)
            products.filter {
                com.example.util.SearchNormalizer.matchesSearch(it, normQ, alreadyNormalized = true)
            }.take(30)
        }
    }

    val activePromotions = remember(promotions) {
        promotions.filter { it.active }.sortedBy { it.order }
    }

    val firstName: String? = remember(currentUser, language) {
        currentUser
            ?.let { com.example.data.resolveUserDisplayName(it, language) }
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    val nextDueLog = todayAdherenceSummary?.nextDueLog
    val nextDueMedication = todayAdherenceSummary?.nextDueMedication

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var wasPressed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            val pos = change.position
                            if (!wasPressed) {
                                orbitState.onPointerDown(
                                    x = pos.x,
                                    y = pos.y,
                                    width = size.width.toFloat(),
                                    height = size.height.toFloat()
                                )
                                wasPressed = true
                            } else {
                                orbitState.onPointerMove(
                                    x = pos.x,
                                    y = pos.y,
                                    width = size.width.toFloat(),
                                    height = size.height.toFloat()
                                )
                            }
                        } else if (wasPressed) {
                            wasPressed = false
                            orbitState.onPointerUpOrCancel()
                        }
                    }
                }
            }
    ) {
        // 1) INTERACTIVE BACKGROUND (Canvas drawn BELOW all cards and texts)
        HomeInteractiveOrbitBackground(
            state = orbitState,
            tokens = homeTokens,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    homeContainerTopInRoot = coords.localToRoot(Offset.Zero).y
                }
        )

        val activeHomeOrder = remember(cloudOrders, localOrders) {
            resolveActiveHomeOrder(cloudOrders = cloudOrders, localOrders = localOrders)
        }
        val hasUnreadPharmacistReply = unreadChatCount > 0
        val bottomNavPadding = LocalBottomNavContentPadding.current
        val searchResultPairs = remember(searchResults) { searchResults.chunked(2) }
        com.example.ui.perf.ReportListScrollingToPerf(ownerKey = "home_main_list", listState = listState)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                top = 12.dp,
                end = 14.dp,
                bottom = maxOf(bottomNavPadding, 44.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2) HEADER (top of the page content): Greeting + "صيدلتك في إيدك" + Ask Pharmacist & Search Row
            item(key = "home_header_and_search", contentType = "home_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val bottomInRoot = coords.localToRoot(Offset(0f, coords.size.height.toFloat())).y
                            orbitState.headerBottomY = (bottomInRoot - homeContainerTopInRoot).coerceAtLeast(120f)
                        },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeHeaderGreeting(
                        firstName = firstName,
                        language = language,
                        tokens = homeTokens
                    )

                    HomeAskPharmacistAndSearchRow(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onClearSearch = { searchQuery = "" },
                        onAskPharmacistClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPharmacistChat()
                        },
                        language = language,
                        strings = strings,
                        tokens = homeTokens,
                        orbitState = orbitState,
                        reducedMotion = reducedMotion
                    )
                }
            }

            if (debouncedSearchQuery.isNotBlank()) {
                if (isHomeSearchLoading && searchResultPairs.isEmpty()) {
                    item(key = "home_search_loading", contentType = "home_search_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            com.example.ui.components.PillLoader(
                                size = com.example.ui.components.PillLoaderSize.Medium,
                                language = language
                            )
                        }
                    }
                } else if (searchResultPairs.isEmpty()) {
                    item(key = "home_search_empty", contentType = "home_search_empty") {
                        RoyalGlassCard(
                            cornerRadius = homeTokens.glassCardRadius,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DawakEmptyState(
                                title = strings.noProductsFound,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(
                        items = searchResultPairs,
                        key = { it.first().id },
                        contentType = { "home_search_product_pair" }
                    ) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { prod ->
                                val openItem = remember(prod.id) { { onOpenProduct(prod) } }
                                val addItem = remember(prod.id) { { onAddToCart(prod) } }
                                val toggleFav = remember(prod.id) { { onToggleFavorite(prod) } }
                                ProductCard(
                                    product = prod,
                                    language = language,
                                    strings = strings,
                                    onOpenDetails = openItem,
                                    onAddToCart = addItem,
                                    isFavorite = prod.id in favoriteProductIds,
                                    onToggleFavorite = toggleFav,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // 3) PRESCRIPTION CARD (most important element): 210dp interactive 3D scanner circle in the middle of the page
                item(key = "home_prescription_scanner_circle", contentType = "home_rx_scanner") {
                    HomePrescriptionScannerCircle(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            handleOpenPrescriptionClick()
                        },
                        language = language,
                        tokens = homeTokens,
                        orbitState = orbitState,
                        reducedMotion = reducedMotion,
                        onCenterYInRootChanged = { centerYInRoot ->
                            orbitState.prescriptionCenterY = centerYInRoot - homeContainerTopInRoot
                        }
                    )
                }

                // Part 2 - 2) "NEXT DOSE" CARD (below the prescription circle)
                // Shown only if there is an upcoming dose in the user's "صحتي" dose schedule
                if (nextDueLog != null && nextDueMedication != null) {
                    item(key = "home_next_dose_card") {
                        HomeNextDoseCard(
                            nextDueLog = nextDueLog,
                            nextDueMedication = nextDueMedication,
                            progressFraction = todayAdherenceSummary.progressFraction,
                            language = language,
                            tokens = homeTokens,
                            orbitState = orbitState,
                            reducedMotion = reducedMotion,
                            onClick = onOpenMyHealth
                        )
                    }
                }

                // Part 2 - 3) FEATURED OFFERS ("عروض مميزة")
                if (activePromotions.isNotEmpty()) {
                    item(key = "home_featured_offers_section") {
                        HomeFeaturedOffersSection(
                            promotions = activePromotions,
                            products = products,
                            language = language,
                            strings = strings,
                            tokens = homeTokens,
                            orbitState = orbitState,
                            reducedMotion = reducedMotion,
                            onOpenProduct = onOpenProduct,
                            onNavigateCatalog = onNavigateCatalog
                        )
                    }
                }

                // Part 2 - 4) DAILY PHARMACY TIPS ("نصائح صيدلانية يومية")
                item(key = "home_daily_pharmacy_tips_section") {
                    HomeDailyPharmacyTipsSection(
                        language = language,
                        tokens = homeTokens,
                        orbitState = orbitState,
                        reducedMotion = reducedMotion
                    )
                }

                // Part 3 - 1) ORDER STATUS CARD ("طلبك") at the very bottom of the page content
                // Shown ONLY if there is an active order; hidden completely otherwise (including delivered/cancelled).
                if (activeHomeOrder != null) {
                    item(key = "home_order_status_section") {
                        HomeOrderStatusSection(
                            activeOrder = activeHomeOrder,
                            hasUnreadPharmacistReply = hasUnreadPharmacistReply,
                            language = language,
                            tokens = homeTokens,
                            orbitState = orbitState,
                            reducedMotion = reducedMotion,
                            onTrackOrderClick = { orderId -> onOpenOrdersScreen(orderId) },
                            onOpenPharmacyDirectionsClick = onOpenPharmacyDirections,
                            onOpenPharmacistChatClick = onOpenPharmacistChat
                        )
                    }
                }
            }
        }
    }

    if (showRxLoginDialog) {
        PrescriptionLoginRequiredDialog(
            strings = strings,
            onDismiss = { showRxLoginDialog = false },
            onLoginClick = {
                showRxLoginDialog = false
                onRequireLoginForPrescription()
            }
        )
    }

    if (showRxSheet && currentUser != null) {
        PrescriptionUploadBottomSheet(
            currentUser = currentUser,
            uploadState = prescriptionUploadState,
            strings = strings,
            onDismiss = {
                if (!prescriptionUploadState.isSubmitting) {
                    onClearPrescriptionError()
                    showRxSheet = false
                }
            },
            onOpenAccountForAddress = {
                if (!prescriptionUploadState.isSubmitting) {
                    showRxSheet = false
                    onOpenAccountForAddress()
                }
            },
            onClearError = onClearPrescriptionError,
            onReportFileTooLarge = onReportPrescriptionFileTooLarge,
            onSubmit = { imageUri, notes ->
                onSubmitPrescriptionToFirestore(imageUri, notes) {
                    showRxSheet = false
                }
            }
        )
    }
}

@Composable
private fun PrescriptionLoginRequiredDialog(
    strings: Strings,
    onDismiss: () -> Unit,
    onLoginClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Dialog(onDismissRequest = onDismiss) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            isHighlighted = true,
            elevatedSurface = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rx_login_required_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Lock,
                    topColor = Healthcare3DPalette.MedicineTop,
                    bottomColor = Healthcare3DPalette.MedicineBottom,
                    size = 62.dp,
                    iconSize = 28.dp,
                    cornerRadius = 18.dp
                )
                Text(
                    text = strings.uploadPrescription,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.rxLoginRequiredMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center
                )
                RoyalGradientButton(
                    onClick = onLoginClick,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rx_login_required_button")
                ) {
                    Text(
                        text = strings.rxLoginRequiredButton,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("rx_login_cancel_button")
                ) {
                    Text(
                        text = strings.cancel,
                        color = dawakSecondaryTextColor(isDark),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PrescriptionUploadBottomSheet(
    currentUser: UserEntity,
    uploadState: PrescriptionUploadUiState,
    strings: Strings,
    onDismiss: () -> Unit,
    onOpenAccountForAddress: () -> Unit,
    onClearError: () -> Unit,
    onReportFileTooLarge: () -> Unit,
    onSubmit: (imageUri: Uri, notes: String) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var notes by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val savedAddress = remember(currentUser.savedAddresses) {
        currentUser.savedAddresses
            .lines()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
    }
    val isAddressMissing = savedAddress.isBlank()

    fun handlePickedUri(uri: Uri) {
        onClearError()
        val sizeBytes = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && c.moveToFirst() && !c.isNull(idx)) c.getLong(idx) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
        if (sizeBytes > PrescriptionsRepository.MAX_ORIGINAL_FILE_BYTES) {
            onReportFileTooLarge()
            return
        }
        selectedUri = uri
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handlePickedUri(uri)
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val file = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            handlePickedUri(uri)
        } else {
            file?.delete()
        }
    }

    fun launchCameraNow() {
        runCatching {
            val (uri, file) = ChatMediaUtils.createChatCameraPhotoUri(context)
            pendingCameraUri = uri
            pendingCameraFile = file
            cameraCaptureLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        }
    }

    fun onTapCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraNow()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val canSubmit = selectedUri != null && !uploadState.isSubmitting
    val sheetBg = if (isDark) Color(0xFF0A223D) else DawakWhite

    ModalBottomSheet(
        onDismissRequest = {
            if (!uploadState.isSubmitting) onDismiss()
        },
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("rx_upload_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Filled.Medication,
                    topColor = Healthcare3DPalette.MedicineTop,
                    bottomColor = Healthcare3DPalette.MedicineBottom,
                    size = 46.dp,
                    iconSize = 23.dp,
                    cornerRadius = 14.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.uploadPrescription,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = strings.uploadPrescriptionSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            }

            // (A) Photo Selection / Preview Card (Camera or Gallery + Change / Delete)
            RoyalGlassCard(
                cornerRadius = 20.dp,
                isHighlighted = selectedUri != null,
                accentColor = if (selectedUri != null) AccentTurquoise else DawakBrightBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedUri == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { if (!uploadState.isSubmitting) onTapCamera() },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDark) DawakPrimaryBlue.copy(alpha = 0.24f) else DawakSkyBlue.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.42f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 84.dp)
                                    .testTag("rx_camera_picker_btn")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = strings.rxTakePhotoCamera,
                                        tint = DawakBrightBlue,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = strings.rxTakePhotoCamera,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (!uploadState.isSubmitting) {
                                        galleryPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDark) AccentTurquoise.copy(alpha = 0.16f) else AccentTurquoise.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 84.dp)
                                    .testTag("rx_photo_picker_btn")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = strings.rxChooseFromGallery,
                                        tint = AccentTurquoise,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = strings.rxChooseFromGallery,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        // Selected prescription photo preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DawakDeepestNavy.copy(alpha = 0.3f))
                        ) {
                            AsyncImage(
                                model = selectedUri,
                                contentDescription = strings.rxAttached,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = StatusSuccess.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = DawakWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.rxAttached,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DawakWhite
                                    )
                                }
                            }
                        }

                        // Change (Camera / Gallery) & Remove buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !uploadState.isSubmitting,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("rx_change_photo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    tint = DawakBrightBlue,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = strings.rxChangePhoto,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DawakBrightBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { onTapCamera() },
                                enabled = !uploadState.isSubmitting,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.55f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("rx_retake_camera_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = strings.rxTakePhotoCamera,
                                    tint = AccentTurquoise,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedUri = null
                                    onClearError()
                                },
                                enabled = !uploadState.isSubmitting,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("rx_remove_photo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = strings.rxRemovePhoto,
                                    tint = StatusError,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // (B) Optional Additional Notes (max 250 characters)
            DawakTextField(
                value = notes,
                onValueChange = { next ->
                    if (next.length <= PrescriptionsRepository.MAX_NOTES_LENGTH) {
                        notes = next
                    }
                },
                label = strings.rxNotesHint,
                placeholder = strings.notesFieldHint,
                optionalLabel = strings.optionalTag,
                leadingIcon = Icons.Filled.Notes,
                singleLine = false,
                minLines = 3,
                maxLines = 4,
                maxLength = PrescriptionsRepository.MAX_NOTES_LENGTH,
                enabled = !uploadState.isSubmitting,
                inputTestTag = "rx_notes_input",
                modifier = Modifier.fillMaxWidth()
            )

            // Small notice above Submit button if delivery address is not saved in Account
            if (isAddressMissing) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusWarning.copy(alpha = if (isDark) 0.16f else 0.12f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rx_missing_address_notice")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.rxMissingAddressNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakHeadingColor(isDark),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenAccountForAddress,
                            enabled = !uploadState.isSubmitting,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("rx_open_account_address_btn")
                        ) {
                            Text(
                                text = strings.rxOpenAccountToAddAddress,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DawakBrightBlue
                            )
                        }
                    }
                }
            }

            // Uploading progress indicator
            if (uploadState.isSubmitting) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DawakBrightBlue,
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.rxSendingProgress,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { uploadState.progress.coerceIn(0.05f, 1f) },
                        color = DawakBrightBlue,
                        trackColor = DawakBrightBlue.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }

            // Error banner + Retry button (keeps selected image & notes intact!)
            if (!uploadState.errorMessage.isNullOrBlank() && !uploadState.isSubmitting) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.18f else 0.10f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rx_submit_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = uploadState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = dawakHeadingColor(isDark),
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedUri != null && !uploadState.isFileTooLarge) {
                            TextButton(
                                onClick = {
                                    selectedUri?.let { uri ->
                                        onSubmit(uri, notes.trim())
                                    }
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("rx_retry_submit_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = strings.rxRetrySend,
                                    tint = StatusError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.rxRetrySend,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusError
                                )
                            }
                        }
                    }
                }
            }

            // Submit Button — disabled until a photo is selected
            RoyalGradientButton(
                onClick = {
                    val uri = selectedUri
                    if (uri != null && !uploadState.isSubmitting) {
                        onSubmit(uri, notes.trim())
                    }
                },
                enabled = canSubmit,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("submit_rx_button")
            ) {
                Text(
                    text = if (uploadState.isSubmitting) strings.rxSendingProgress else strings.submitRxOrder,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun HomeHeaderGreeting(
    firstName: String?,
    language: AppLanguage,
    tokens: HomeDesignTokens
) {
    val greetingText = if (language == AppLanguage.AR) {
        if (firstName != null) "أهلاً، $firstName" else "أهلاً بك"
    } else {
        if (firstName != null) "Hello, $firstName" else "Welcome"
    }
    val mainTitleText = if (language == AppLanguage.AR) {
        "صيدلتك في إيدك"
    } else {
        "Your Pharmacy in Your Hand"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("home_header_greeting_section"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = greetingText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
                shadow = tokens.overBackgroundTextShadow
            ),
            color = tokens.bodyTextColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("home_greeting_text")
        )
        Text(
            text = mainTitleText,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 27.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                shadow = tokens.heroTitleGlowShadow
            ),
            color = tokens.titleTextColor,
            modifier = Modifier.testTag("home_hero_title_text")
        )
    }
}

@Composable
private fun HomeAskPharmacistAndSearchRow(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAskPharmacistClick: () -> Unit,
    language: AppLanguage,
    strings: Strings,
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState,
    reducedMotion: Boolean
) {
    val askInteraction = remember { MutableInteractionSource() }
    val askPressed by askInteraction.collectIsPressedAsState()
    val askScale by animateFloatAsState(
        targetValue = if (askPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "askPharmacistPressScale"
    )

    val askLabel = if (language == AppLanguage.AR) "اسأل صيدلي" else "Ask a Pharmacist"
    val searchPlaceholder = if (language == AppLanguage.AR) {
        "ابحث عن دواء أو منتج..."
    } else {
        "Search for a medicine or product..."
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // a) Button "اسأل صيدلي": chat icon with '+' inside, minHeight 50dp, radius 18dp, gold gradient, dark bold text, soft gold glow
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 50.dp)
                .graphicsLayer {
                    scaleX = askScale
                    scaleY = askScale
                }
                .drawBehind {
                    drawRoundRect(
                        color = tokens.goldGlowColor,
                        topLeft = Offset(-4.dp.toPx(), -2.dp.toPx()),
                        size = Size(size.width + 8.dp.toPx(), size.height + 6.dp.toPx()),
                        cornerRadius = CornerRadius(21.dp.toPx(), 21.dp.toPx())
                    )
                }
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.goldBrush)
                .clickable(
                    interactionSource = askInteraction,
                    indication = null,
                    onClick = onAskPharmacistClick
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("home_ask_pharmacist_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ChatBubbleWithPlusIcon(
                    tint = tokens.goldTextColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = askLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = tokens.goldTextColor,
                    maxLines = 1
                )
            }
        }

        // b) Existing search bar, minHeight 50dp, 18dp radius, Home glass style, same search function
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 50.dp)
                .homeGlassCardSurface(
                    tokens = tokens,
                    orbitState = orbitState,
                    reducedMotion = reducedMotion,
                    cornerRadius = 18.dp
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = searchPlaceholder,
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = tokens.secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = tokens.titleTextColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(tokens.titleTextColor),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = onClearSearch,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = strings.cancel,
                            tint = tokens.secondaryTextColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleWithPlusIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.9f * minOf(sx, sy)
        val bubblePath = Path().apply {
            // <path d="M4 5h16v11H9l-5 4z"/>
            moveTo(4f * sx, 5f * sy)
            lineTo(20f * sx, 5f * sy)
            lineTo(20f * sx, 16f * sy)
            lineTo(9f * sx, 16f * sy)
            lineTo(4f * sx, 20f * sy)
            close()
        }
        drawPath(
            path = bubblePath,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        // <path d="M12 8v5M9.5 10.5h5"/>
        drawLine(
            color = tint,
            start = Offset(12f * sx, 8f * sy),
            end = Offset(12f * sx, 13f * sy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(9.5f * sx, 10.5f * sy),
            end = Offset(14.5f * sx, 10.5f * sy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PrescriptionCameraOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.95f * minOf(sx, sy)
        // <path d="M3 8h3l2-3h8l2 3h3v12H3z"/>
        val bodyPath = Path().apply {
            moveTo(3f * sx, 8f * sy)
            lineTo(6f * sx, 8f * sy)
            lineTo(8f * sx, 5f * sy)
            lineTo(16f * sx, 5f * sy)
            lineTo(18f * sx, 8f * sy)
            lineTo(21f * sx, 8f * sy)
            lineTo(21f * sx, 20f * sy)
            lineTo(3f * sx, 20f * sy)
            close()
        }
        drawPath(
            path = bodyPath,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        // <circle cx="12" cy="14" r="3.5"/>
        drawCircle(
            color = tint,
            radius = 3.5f * minOf(sx, sy),
            center = Offset(12f * sx, 14f * sy),
            style = Stroke(width = strokeWidth)
        )
    }
}

@Composable
private fun HomePrescriptionScannerCircle(
    onClick: () -> Unit,
    language: AppLanguage,
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState,
    reducedMotion: Boolean,
    onCenterYInRootChanged: (Float) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val seniorMode = LocalSeniorMode.current
    val scope = rememberCoroutineScope()

    val perfTier = com.example.ui.perf.DawakPerformanceManager.currentTier
    val isGlobalPaused = com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val shimmerPeriodScale = com.example.ui.perf.DawakPerformanceManager.shimmerSweepPeriodScale(perfTier)

    // 3D touch tilt (±8° on both axes, perspective 800dp) easing back to flat when released
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }
    var isTouching by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }

    // Single lightweight draw-phase clock (HIGH 60 / MEDIUM 40 / LOW 30, lifts to 60 on touch; pure delta-time)
    val elapsedSecState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion, isGlobalPaused, perfTier, shimmerPeriodScale) {
        if (reducedMotion || isGlobalPaused) {
            return@LaunchedEffect
        }
        var lastTickNanos = 0L
        var accSec = elapsedSecState.floatValue
        while (true) {
            withFrameNanos { nanos ->
                val targetIntervalNs = com.example.ui.perf.DawakPerformanceManager.frameIntervalNanos(
                    tier = perfTier,
                    isDirectTouchActive = isTouching || isPressed
                )
                if (lastTickNanos != 0L && (nanos - lastTickNanos) < targetIntervalNs) {
                    return@withFrameNanos
                }
                val dt = if (lastTickNanos == 0L) 0.016f else ((nanos - lastTickNanos) / 1_000_000_000f).coerceIn(0.004f, 0.08f)
                lastTickNanos = nanos
                // Slightly gentler shimmer sweep frequency on Medium/Low (invisible battery saving)
                accSec = (accSec + dt / shimmerPeriodScale.coerceAtLeast(1f)) % 36f
                elapsedSecState.floatValue = accSec
            }
        }
    }

    val animatedTiltX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rxProjectorTiltX"
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetTiltY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rxProjectorTiltY"
    )

    // Subtle tactile press feedback: 96% scale spring + single soft #19F0D0 ripple ring inside the sphere (~400ms)
    val circleScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 460f
        ),
        label = "rxCirclePressScale"
    )
    val rippleProgress = remember { Animatable(1f) }

    val beamPath = remember { Path() }
    val sphereClipPath = remember { Path() }
    val sparklePath = remember { Path() }

    val mainText = if (language == AppLanguage.AR) "صوّر الروشتة" else "Scan Prescription"
    val subText = if (language == AppLanguage.AR) "اضغط للمسح" else "Tap to scan"

    // Precomputed static concentric ellipse profiles (outer -> inner)
    val ellipseRxFractions = remember { floatArrayOf(1.000f, 0.833f, 0.667f, 0.500f) }
    val ellipseRyFractions = remember { floatArrayOf(1.000f, 0.848f, 0.667f, 0.485f) }
    val ellipseStrokeDps = remember { floatArrayOf(2.5f, 2.15f, 1.80f, 1.50f) }
    val ellipseOpacities = remember { floatArrayOf(0.90f, 0.60f, 0.40f, 0.25f) }
    val sparkleRadiiDps = remember { floatArrayOf(9f, 7f, 8f, 6f) }
    val sparkleDelaysSec = remember { floatArrayOf(0f, 1.0f, 0f, 1.0f) }
    val sparkleBaseAlphas = remember { floatArrayOf(1.0f, 1.0f, 0.80f, 1.0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val availableW = maxWidth
        val baseCircleDiameter = if (seniorMode) 212.dp else 196.dp
        val circleDiameter = minOf(baseCircleDiameter, availableW * 0.585f).coerceAtLeast(156.dp)
        val circleRadius = circleDiameter / 2f

        // Outer floor ellipse width ~ 77% of the circle area (~1.5x circle diameter), fitting cleanly at 1.15x pulse scale
        val outerEllipseWidth = minOf(availableW * 0.77f, circleDiameter * 1.50f)
        val outerEllipseHeight = outerEllipseWidth * 0.22f
        val topPad = circleRadius * 0.20f
        val circleCenterY = topPad + circleRadius
        val baseCenterY = circleCenterY + circleRadius * 1.38f
        val totalHeight = baseCenterY + (outerEllipseHeight * 0.5f * 1.15f) + 12.dp

        val rimStrokePx = with(density) { 2.5.dp.toPx() }
        val scanLineStrokePx = with(density) { 1.dp.toPx() }

        // Entire hologram projector group (floor ellipses + beam + scan lines + sparkles + glass sphere)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
                .graphicsLayer {
                    val ambientTiltX = if (reducedMotion || isTouching) 0f else (-orbitState.ty * 3.5f)
                    val ambientTiltY = if (reducedMotion || isTouching) 0f else (orbitState.tx * 3.5f)
                    rotationX = (animatedTiltX + ambientTiltX).coerceIn(-8f, 8f)
                    rotationY = (animatedTiltY + ambientTiltY).coerceIn(-8f, 8f)
                    // 800dp equivalent perspective (72dp per unit -> 800 / 72 ~= 11.11f)
                    cameraDistance = 11.11f * density.density
                }
                .pointerInput(reducedMotion) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            if (change != null && change.pressed) {
                                val inBounds = change.position.x in 0f..w && change.position.y in 0f..h
                                if (inBounds) {
                                    if (!isPressed) {
                                        isPressed = true
                                        scope.launch {
                                            rippleProgress.snapTo(0f)
                                            rippleProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(
                                                    durationMillis = 400,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                        }
                                    }
                                    isTouching = true
                                    val nx = (((change.position.x / w) - 0.5f) * 2f).coerceIn(-1f, 1f)
                                    val ny = (((change.position.y / h) - 0.5f) * 2f).coerceIn(-1f, 1f)
                                    targetTiltY = nx * 8f
                                    targetTiltX = -ny * 8f
                                    val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                                    val finalChange = finalEvent.changes.firstOrNull()
                                    if (finalChange != null &&
                                        finalChange.positionChange() != Offset.Zero &&
                                        finalChange.isConsumed
                                    ) {
                                        isPressed = false
                                        isTouching = false
                                        targetTiltX = 0f
                                        targetTiltY = 0f
                                    }
                                } else if (isTouching || isPressed) {
                                    isPressed = false
                                    isTouching = false
                                    targetTiltX = 0f
                                    targetTiltY = 0f
                                }
                            } else if (isTouching || isPressed) {
                                isPressed = false
                                isTouching = false
                                targetTiltX = 0f
                                targetTiltY = 0f
                            }
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        isPressed = false
                        isTouching = false
                        targetTiltX = 0f
                        targetTiltY = 0f
                        onClick()
                    }
                )
                .testTag("upload_prescription_card"),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val elapsedSec = elapsedSecState.floatValue
                val cx = size.width * 0.5f
                val circleCyPx = circleCenterY.toPx()
                val circleRPx = circleRadius.toPx()
                val effectiveCircleRPx = circleRPx * circleScale
                val baseCyPx = baseCenterY.toPx()
                val outerRxPx = outerEllipseWidth.toPx() * 0.5f
                val outerRyPx = outerEllipseHeight.toPx() * 0.5f
                val rippleT = rippleProgress.value

                // 1) Soft turquoise radial glow under outer ellipse (zero BlurMaskFilter overhead)
                val glowAlpha = 0.25f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.rxBaseGlowColor.copy(alpha = glowAlpha),
                            tokens.rxBaseGlowColor.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx, baseCyPx),
                        radius = outerRxPx * 1.12f
                    ),
                    topLeft = Offset(cx - outerRxPx * 1.10f, baseCyPx - outerRyPx * 1.28f),
                    size = Size(outerRxPx * 2.20f, outerRyPx * 2.56f)
                )

                // 2) Four concentric floor ellipses pulsing outward (55% -> 115%, 3.6s cycle, 0.9s stagger)
                for (i in 0 until 4) {
                    val scale: Float
                    val fadeMul: Float
                    if (reducedMotion) {
                        scale = 1f
                        fadeMul = 1f
                    } else {
                        val staggerSec = i * 0.9f
                        val cyclePhase = ((((elapsedSec - staggerSec) % 3.6f) + 3.6f) % 3.6f) / 3.6f
                        val easeOut = 1f - (1f - cyclePhase) * (1f - cyclePhase)
                        scale = 0.55f + (1.15f - 0.55f) * easeOut
                        fadeMul = if (cyclePhase < 0.30f) {
                            (cyclePhase / 0.30f).coerceIn(0f, 1f)
                        } else {
                            ((1f - cyclePhase) / 0.70f).coerceIn(0f, 1f)
                        }
                    }

                    val rx = outerRxPx * ellipseRxFractions[i] * scale
                    val ry = outerRyPx * ellipseRyFractions[i] * scale
                    val strokePx = ellipseStrokeDps[i].dp.toPx()
                    val baseOpacity = tokens.rxEllipseOpacities[i]
                    val alpha = if (tokens.isDark) {
                        (baseOpacity * fadeMul).coerceIn(0f, 1f)
                    } else {
                        // Light mode: keep visible projection & ripple rings in the 35%-60% alpha window
                        (0.35f + (baseOpacity - 0.35f) * fadeMul).coerceIn(0.35f, 0.60f)
                    }

                    if (alpha > 0.01f) {
                        drawOval(
                            color = tokens.rxBaseEllipseColor.copy(alpha = alpha),
                            topLeft = Offset(cx - rx, baseCyPx - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = strokePx)
                        )
                    }
                }

                // 3) Rising trapezoid hologram beam (breathing 100% -> 55% over 3s)
                val beamBreath = if (reducedMotion) {
                    1f
                } else {
                    0.775f + 0.225f * cos(2f * PI.toFloat() * (elapsedSec / 3.0f))
                }
                val beamTopY = circleCyPx + 0.20f * circleRPx
                val beamTopHalfW = 0.98f * circleRPx
                val beamBottomHalfW = 0.867f * outerRxPx

                beamPath.reset()
                beamPath.moveTo(cx - beamBottomHalfW, baseCyPx)
                beamPath.lineTo(cx - beamTopHalfW, beamTopY)
                beamPath.lineTo(cx + beamTopHalfW, beamTopY)
                beamPath.lineTo(cx + beamBottomHalfW, baseCyPx)
                beamPath.close()

                val beamBaseAlpha = if (tokens.isDark) 0.55f else 0.38f
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            tokens.rxBeamColor.copy(alpha = (beamBaseAlpha * beamBreath).coerceIn(0f, 1f))
                        ),
                        startY = beamTopY,
                        endY = baseCyPx
                    )
                )

                // 4) 14 thin horizontal scan lines across the beam area (#7CC4FF, 1dp, 8% opacity in dark mode)
                val scanTopY = circleCyPx + 0.12f * circleRPx
                val scanBottomY = baseCyPx + 4.dp.toPx()
                val scanHalfW = 0.90f * outerRxPx
                val scanColor = tokens.rxScanLineColor.copy(
                    alpha = if (tokens.isDark) 0.08f else 0.16f
                )
                for (lineIdx in 0 until 14) {
                    val t = lineIdx / 13f
                    val y = scanTopY + (scanBottomY - scanTopY) * t
                    drawLine(
                        color = scanColor,
                        start = Offset(cx - scanHalfW, y),
                        end = Offset(cx + scanHalfW, y),
                        strokeWidth = scanLineStrokePx
                    )
                }

                // Light mode outer sky-blue glow behind the glass orb (skipped in dark mode where rxOuterGlowColor is Transparent)
                if (tokens.rxOuterGlowColor.alpha > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to tokens.rxOuterGlowColor.copy(alpha = 0.34f),
                                0.68f to tokens.rxOuterGlowColor.copy(alpha = 0.16f),
                                1.00f to Color.Transparent
                            ),
                            center = Offset(cx, circleCyPx),
                            radius = effectiveCircleRPx * 1.28f
                        ),
                        radius = effectiveCircleRPx * 1.28f,
                        center = Offset(cx, circleCyPx)
                    )
                }

                // 5) Glass sphere drawn over the upper beam & scan lines:
                //    Dark: radial gradient #3A7BEA -> #0B3AA8 -> #041A5C
                //    Light: glossy sky-blue glass gradient #5DB2FF -> #2F86F0 -> #1D63CF
                val sphereDiameterPx = effectiveCircleRPx * 2f
                val gradCenter = Offset(
                    x = cx - effectiveCircleRPx + sphereDiameterPx * 0.38f,
                    y = circleCyPx - effectiveCircleRPx + sphereDiameterPx * 0.28f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to tokens.rxSphereGradientColors[0],
                            0.60f to tokens.rxSphereGradientColors[1],
                            1.00f to tokens.rxSphereGradientColors[2]
                        ),
                        center = gradCenter,
                        radius = sphereDiameterPx * 0.85f
                    ),
                    radius = effectiveCircleRPx,
                    center = Offset(cx, circleCyPx)
                )

                // Soft white elliptical inner shine & press ripple strictly clipped inside the sphere
                sphereClipPath.reset()
                sphereClipPath.addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = cx - effectiveCircleRPx,
                        top = circleCyPx - effectiveCircleRPx,
                        right = cx + effectiveCircleRPx,
                        bottom = circleCyPx + effectiveCircleRPx
                    )
                )
                clipPath(sphereClipPath) {
                    val hlCx = cx - 0.28f * effectiveCircleRPx
                    val hlCy = circleCyPx - 0.58f * effectiveCircleRPx
                    val hlRx = 0.52f * effectiveCircleRPx
                    val hlRy = 0.26f * effectiveCircleRPx
                    rotate(degrees = -20f, pivot = Offset(hlCx, hlCy)) {
                        drawOval(
                            color = tokens.rxInnerShineColor,
                            topLeft = Offset(hlCx - hlRx, hlCy - hlRy),
                            size = Size(hlRx * 2f, hlRy * 2f)
                        )
                    }

                    // In light mode, add a soft upper-arc white inner shine for glossy sky-blue glass depth
                    if (!tokens.isDark) {
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.26f),
                                    Color.Transparent
                                ),
                                startY = circleCyPx - effectiveCircleRPx,
                                endY = circleCyPx
                            ),
                            radius = effectiveCircleRPx * 0.96f,
                            center = Offset(cx, circleCyPx)
                        )
                    }

                    // Single soft ripple ring expanding & fading inside the round sphere (~400ms)
                    if (rippleT < 0.999f) {
                        val ringRadius = effectiveCircleRPx * (0.12f + 0.88f * rippleT)
                        val ringAlpha = (0.72f * (1f - rippleT)).coerceIn(0f, 1f)
                        val ringStrokePx = (3.2f - 1.4f * rippleT).dp.toPx()
                        drawCircle(
                            color = tokens.rxPressRippleColor.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = Offset(cx, circleCyPx),
                            style = Stroke(width = ringStrokePx)
                        )
                    }
                }

                // 2.5dp rim highlight (Dark: turquoise -> light blue -> gold; Light: white rim highlight)
                drawCircle(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to tokens.rxRimGradientColors[0],
                            0.50f to tokens.rxRimGradientColors[1],
                            1.00f to tokens.rxRimGradientColors[2]
                        ),
                        start = Offset(cx - effectiveCircleRPx, circleCyPx - effectiveCircleRPx),
                        end = Offset(cx + effectiveCircleRPx, circleCyPx + effectiveCircleRPx)
                    ),
                    radius = effectiveCircleRPx - rimStrokePx * 0.5f,
                    center = Offset(cx, circleCyPx),
                    style = Stroke(width = rimStrokePx)
                )

                // 6) Four small 4-point sparkle stars around the circle (6dp to 9dp, twinkling 2.4s alternating)
                val sparkleOffsets = arrayOf(
                    Offset(cx - 1.25f * circleRPx, circleCyPx - 1.05f * circleRPx),
                    Offset(cx + 1.27f * circleRPx, circleCyPx - 0.82f * circleRPx),
                    Offset(cx + 1.38f * circleRPx, circleCyPx + 0.92f * circleRPx),
                    Offset(cx - 1.35f * circleRPx, circleCyPx + 0.72f * circleRPx)
                )
                for (si in 0 until 4) {
                    val center = sparkleOffsets[si]
                    val r = sparkleRadiiDps[si].dp.toPx()
                    val waist = r * 0.22f
                    val twinkleMul = if (reducedMotion) {
                        1f
                    } else {
                        0.625f + 0.375f * cos(2f * PI.toFloat() * ((elapsedSec - sparkleDelaysSec[si]) / 2.4f))
                    }
                    val alpha = (sparkleBaseAlphas[si] * twinkleMul).coerceIn(0f, 1f)

                    sparklePath.reset()
                    sparklePath.moveTo(center.x, center.y - r)
                    sparklePath.lineTo(center.x + waist, center.y - waist)
                    sparklePath.lineTo(center.x + r, center.y)
                    sparklePath.lineTo(center.x + waist, center.y + waist)
                    sparklePath.lineTo(center.x, center.y + r)
                    sparklePath.lineTo(center.x - waist, center.y + waist)
                    sparklePath.lineTo(center.x - r, center.y)
                    sparklePath.lineTo(center.x - waist, center.y - waist)
                    sparklePath.close()

                    drawPath(
                        path = sparklePath,
                        color = tokens.rxSparkleColors[si].copy(alpha = alpha)
                    )
                }
            }

            // Inner sphere content overlay (centered directly over the glass sphere & reports sphere center Y to orbits)
            Box(
                modifier = Modifier
                    .padding(top = topPad)
                    .size(circleDiameter)
                    .graphicsLayer {
                        scaleX = circleScale
                        scaleY = circleScale
                    }
                    .clip(CircleShape)
                    .onGloballyPositioned { coords ->
                        val centerInRoot = coords.localToRoot(
                            Offset(
                                x = coords.size.width / 2f,
                                y = coords.size.height / 2f
                            )
                        )
                        onCenterYInRootChanged(centerInRoot.y)
                    }
                    .testTag("upload_prescription_button"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    PrescriptionCameraOutlineIcon(
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = mainText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = tokens.rxSubtitleTextColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

