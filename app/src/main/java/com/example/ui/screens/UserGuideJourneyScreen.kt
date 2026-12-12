package com.example.ui.screens

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.Strings
import com.example.ui.components.DawakInteractiveBackground
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GuideStep(
    val stepNum: Int,
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val textEn: String,
    val icon: ImageVector,
    val colorTop: Color,
    val colorBottom: Color
)

private enum class AtomElectronType {
    CAPSULE,
    TABLET,
    BLISTER,
    VIAL,
    BOTTLE,
    TUBE
}

private data class AtomElectronSpec(
    val orbitIndex: Int, // 0, 1, or 2
    val speed: Float,
    val phaseOffset: Float,
    val type: AtomElectronType,
    val primaryColor: Color,
    val secondaryColor: Color,
    val sizeDp: Float
)

private fun playHeartbeatSound() {
    try {
        val sampleRate = 8000
        val durationSec = 0.25f
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toFloat() / sampleRate
            val sampleVal = when {
                t in 0.01f..0.08f -> {
                    val env = sin(((t - 0.01f) / 0.07f) * PI).toFloat()
                    (sin(t * 2 * PI * 75.0) * 16383 * env).toInt()
                }
                t in 0.12f..0.21f -> {
                    val env = sin(((t - 0.12f) / 0.09f) * PI).toFloat()
                    (sin(t * 2 * PI * 110.0) * 12287 * env).toInt()
                }
                else -> 0
            }
            buffer[2 * i] = (sampleVal and 0xff).toByte()
            buffer[2 * i + 1] = ((sampleVal shr 8) and 0xff).toByte()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(buffer, 0, buffer.size)
        track.play()

        Handler(Looper.getMainLooper()).postDelayed({
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }, 350)
    } catch (_: Exception) {}
}

@Composable
fun UserGuideJourneyScreen(
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val textScale = if (seniorMode) 1.2f else 1f
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isScreenResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isScreenResumed = true
            else if (event == Lifecycle.Event.ON_PAUSE) isScreenResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        onBack()
    }

    var currentStep by remember { mutableIntStateOf(0) }
    var buttonPulseTrigger by remember { mutableIntStateOf(0) }

    val steps = remember {
        listOf(
            GuideStep(
                stepNum = 1,
                titleAr = "إنشاء حساب",
                titleEn = "Create Account",
                textAr = "افتح التطبيق واضغط \"تسجيل الدخول\" ثم \"إنشاء حساب جديد\". أدخل اسمك ورقم هاتفك وكلمة المرور واختر الجنس، ثم اضغط \"تسجيل\".",
                textEn = "Open the app and tap 'Sign In' then 'Create New Account'. Enter your name, phone number, password, select gender, and tap 'Register'.",
                icon = Icons.Filled.PersonAdd,
                colorTop = Color(0xFF38BDF8),
                colorBottom = Color(0xFF2563EB)
            ),
            GuideStep(
                stepNum = 2,
                titleAr = "البحث عن المنتجات",
                titleEn = "Search Products",
                textAr = "استخدم شريط البحث للبحث عن منتج معين، أو تصفّح الأقسام من القائمة السفلية.",
                textEn = "Use the search bar to find a specific product, or browse categories from the bottom navigation.",
                icon = Icons.Filled.Search,
                colorTop = Color(0xFF34D399),
                colorBottom = Color(0xFF0891B2)
            ),
            GuideStep(
                stepNum = 3,
                titleAr = "السلة وإتمام الشراء",
                titleEn = "Cart & Checkout",
                textAr = "اضغط على المنتج ثم \"أضف للسلة\". انتقل إلى السلة، راجع طلبك، ثم اضغط \"إتمام الشراء\".",
                textEn = "Tap the product then 'Add to Cart'. Go to your cart, review your order, and tap 'Checkout'.",
                icon = Icons.Filled.ShoppingCart,
                colorTop = Color(0xFFFBBF24),
                colorBottom = Color(0xFFEA580C)
            ),
            GuideStep(
                stepNum = 4,
                titleAr = "إرسال روشتة",
                titleEn = "Upload Prescription",
                textAr = "من الصفحة الرئيسية اضغط \"إرسال روشتة\"، وأرفق صورة الروشتة مع أي ملاحظات، وسيراجعها الصيدلي ويتواصل معك.",
                textEn = "From the home screen tap 'Send Prescription', attach the prescription photo with any notes, and the pharmacist will review it and contact you.",
                icon = Icons.Filled.Description,
                colorTop = Color(0xFFA78BFA),
                colorBottom = Color(0xFF4F46E5)
            ),
            GuideStep(
                stepNum = 5,
                titleAr = "محادثة الصيدلي",
                titleEn = "Pharmacist Chat",
                textAr = "راسل الصيدلي بالنص أو الصوت أو الصور أو الملفات لأي استفسار.",
                textEn = "Message the pharmacist via text, voice, photos, or files for any inquiry.",
                icon = Icons.Filled.Chat,
                colorTop = Color(0xFFF472B6),
                colorBottom = Color(0xFF9333EA)
            ),
            GuideStep(
                stepNum = 6,
                titleAr = "متابعة الطلبات",
                titleEn = "Track Orders",
                textAr = "تابع حالة طلباتك من قسم \"طلباتي\" وستصلك إشعارات بأي تحديث.",
                textEn = "Track your order status from the 'My Orders' section and receive notifications on any updates.",
                icon = Icons.Filled.LocalShipping,
                colorTop = Color(0xFF22D3EE),
                colorBottom = Color(0xFF059669)
            ),
            GuideStep(
                stepNum = 7,
                titleAr = "أرقام الطوارئ",
                titleEn = "Emergency Numbers",
                textAr = "افتح أرقام الطوارئ من القائمة الجانبية للاطلاع عليها والاتصال المباشر عند الحاجة.",
                textEn = "Open emergency numbers from the side menu to view and call them directly when needed.",
                icon = Icons.Filled.Phone,
                colorTop = Color(0xFFEF4444),
                colorBottom = Color(0xFFB91C1C)
            ),
            GuideStep(
                stepNum = 8,
                titleAr = "صحتي",
                titleEn = "My Health",
                textAr = "تابع جرعاتك، إعادة التعبئة، متابعتك اليومية (السكر، الضغط، الوزن)، والملف الصحي؛ وصحة المرأة تظهر للمستخدمات فقط.",
                textEn = "Track doses, refills, daily tracking (sugar, pressure, weight), and health profile; women's health appears for female users only.",
                icon = Icons.Filled.Favorite,
                colorTop = Color(0xFF38BDF8),
                colorBottom = Color(0xFF1D4ED8)
            ),
            GuideStep(
                stepNum = 9,
                titleAr = "أدويتي",
                titleEn = "My Medicines",
                textAr = "احفظ الأدوية التي تستخدمها، ابحث عنها بسرعة، أضفها للسلة، واستخدم السحب للإزالة.",
                textEn = "Save medicines you use, search them quickly, add to cart, and swipe to remove.",
                icon = Icons.Filled.Healing,
                colorTop = Color(0xFF2DD4BF),
                colorBottom = Color(0xFF0F766E)
            ),
            GuideStep(
                stepNum = 10,
                titleAr = "إسعافات أولية",
                titleEn = "First Aid",
                textAr = "خطوات تفصيلية وبسيطة للتعامل مع الحالات الطارئة الشائعة مع زر طوارئ ثابت.",
                textEn = "Step-by-step simple instructions for common emergencies with a fixed emergency button.",
                icon = Icons.Filled.LocalHospital,
                colorTop = Color(0xFFF87171),
                colorBottom = Color(0xFF991B1B)
            ),
            GuideStep(
                stepNum = 11,
                titleAr = "حجوزاتي الطبية",
                titleEn = "Medical Bookings",
                textAr = "احجز خدمة طبية بتحديد التاريخ والوقت؛ ويقوم الصيدلي بالقبول أو اقتراح وقت آخر أو الرفض.",
                textEn = "Book a medical service with custom date and time; the pharmacist accepts, suggests another time, or declines.",
                icon = Icons.Filled.Event,
                colorTop = Color(0xFFA78BFA),
                colorBottom = Color(0xFF5B21B6)
            ),
            GuideStep(
                stepNum = 12,
                titleAr = "التذكيرات والإشعارات",
                titleEn = "Reminders & Notifications",
                textAr = "اضبط تذكيرات الجرعات، النصيحة اليومية، تذكير المياه، وفعّل وضع كبار السن من الإعدادات.",
                textEn = "Set dose reminders, daily tips, water reminders, and enable elderly mode from Settings.",
                icon = Icons.Filled.Notifications,
                colorTop = Color(0xFFFBBF24),
                colorBottom = Color(0xFFB45309)
            ),
            GuideStep(
                stepNum = 13,
                titleAr = "الإعدادات والمظهر",
                titleEn = "Settings & Appearance",
                textAr = "تحكم في لغة التطبيق (عربي/إنجليزي)، المظهر المظلم أو الفاتح، وإدارة بيانات الحساب بسهولة.",
                textEn = "Manage app language (Arabic/English), dark or light appearance, and account data easily.",
                icon = Icons.Filled.Settings,
                colorTop = Color(0xFF94A3B8),
                colorBottom = Color(0xFF334155)
            )
        )
    }

    val step = steps[currentStep]
    val activeAccentColor by animateColorAsState(
        targetValue = step.colorTop,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "guideAccent"
    )
    val stepProgress by animateFloatAsState(
        targetValue = (currentStep + 1f) / steps.size.toFloat(),
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "guideProgress"
    )

    val headerBg = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
        seniorMode -> DawakTokens.SeniorLightSurfaceElevated
        isDark -> DawakTokens.DarkGlassElevated
        else -> DawakTokens.LightGlassElevated
    }
    val headerBorder = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakTokens.DarkGlassBorder
        else -> DawakTokens.LightGlassBorder
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_guide_screen")
    ) {
        // Transparent root so the single shared DawakInteractiveBackground at root shines through cleanly.

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) DawakBrightBlue.copy(alpha = 0.16f)
                                else DawakPrimaryBlue.copy(alpha = 0.08f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDark) DawakSkyBlue.copy(alpha = 0.30f) else DawakBrightBlue.copy(alpha = 0.24f),
                                shape = CircleShape
                            )
                            .testTag("guide_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack,
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.userGuide,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = (18 * textScale).sp),
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.pharmacyName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = (12 * textScale).sp),
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = activeAccentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                        border = BorderStroke(1.dp, activeAccentColor.copy(alpha = if (isDark) 0.50f else 0.35f))
                    ) {
                        val counterText = if (language == AppLanguage.AR) {
                            "${toArabicGuideDigits((currentStep + 1).toString())} / ${toArabicGuideDigits(steps.size.toString())}"
                        } else {
                            "${currentStep + 1} / ${steps.size}"
                        }
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else DawakPrimaryBlue,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(headerBorder.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(stepProgress)
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(DawakBrightBlue, activeAccentColor)
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { idx, st ->
                        val isActive = idx == currentStep
                        val isCompleted = idx < currentStep
                        val pillWidth by animateDpAsState(
                            targetValue = if (isActive) 26.dp else 8.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "guideDotWidth_$idx"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                isActive -> st.colorTop
                                isCompleted -> st.colorBottom.copy(alpha = if (isDark) 0.72f else 0.62f)
                                isDark -> DawakSkyBlue.copy(alpha = 0.22f)
                                else -> DawakPrimaryBlue.copy(alpha = 0.16f)
                            },
                            label = "guideDotColor_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = pillWidth, height = 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(dotColor)
                                .clickable {
                                    if (currentStep != idx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        playHeartbeatSound()
                                        buttonPulseTrigger++
                                        currentStep = idx
                                    }
                                }
                                .testTag("guide_step_dot_${idx + 1}")
                        )
                    }
                }

                var accumulatedDrag by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(currentStep, layoutDirection) {
                            detectHorizontalDragGestures(
                                onDragStart = { accumulatedDrag = 0f },
                                onDragCancel = { accumulatedDrag = 0f },
                                onDragEnd = {
                                    val threshold = 50f
                                    val isRtl = layoutDirection == LayoutDirection.Rtl
                                    val goNext = if (isRtl) accumulatedDrag > threshold else accumulatedDrag < -threshold
                                    val goPrev = if (isRtl) accumulatedDrag < -threshold else accumulatedDrag > threshold
                                    if (goNext && currentStep < steps.size - 1) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        playHeartbeatSound()
                                        buttonPulseTrigger++
                                        currentStep++
                                    } else if (goPrev && currentStep > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        playHeartbeatSound()
                                        buttonPulseTrigger++
                                        currentStep--
                                    }
                                    accumulatedDrag = 0f
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    accumulatedDrag += dragAmount
                                }
                            )
                        }
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            val movingForward = targetState.stepNum > initialState.stepNum
                            val dir = if (layoutDirection == LayoutDirection.Rtl) {
                                if (movingForward) -1 else 1
                            } else {
                                if (movingForward) 1 else -1
                            }
                            (slideInHorizontally(animationSpec = tween(280, easing = FastOutSlowInEasing)) { w -> (w * 0.35f * dir).toInt() } +
                                fadeIn(tween(240)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
                                (slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { w -> (-w * 0.35f * dir).toInt() } +
                                    fadeOut(tween(180)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(220)))
                        },
                        label = "guideStepCardTransition"
                    ) { currStep ->
                        val stepNumberLabel = if (language == AppLanguage.AR) {
                            "٠${toArabicGuideDigits(currStep.stepNum.toString())}"
                        } else {
                            if (currStep.stepNum < 10) "0${currStep.stepNum}" else "${currStep.stepNum}"
                        }

                        RoyalGlassCard(
                            cornerRadius = 26.dp,
                            isHighlighted = true,
                            accentGlow = true,
                            accentColor = currStep.colorTop,
                            elevatedSurface = isDark,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .drawBehind {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            currStep.colorTop.copy(alpha = if (isDark) 0.38f else 0.25f),
                                                            Color.Transparent
                                                        )
                                                    ),
                                                    radius = size.minDimension * 0.78f
                                                )
                                            }
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(currStep.colorTop, currStep.colorBottom)
                                                )
                                            )
                                            .border(
                                                width = 1.4.dp,
                                                color = DawakWhite.copy(alpha = if (isDark) 0.45f else 0.72f),
                                                shape = RoundedCornerShape(20.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = currStep.icon,
                                            contentDescription = if (language == AppLanguage.AR) currStep.titleAr else currStep.titleEn,
                                            tint = DawakWhite,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Text(
                                        text = stepNumberLabel,
                                        style = MaterialTheme.typography.displaySmall.copy(fontSize = (42 * textScale).sp),
                                        fontWeight = FontWeight.Black,
                                        color = currStep.colorTop.copy(alpha = if (isDark) 0.40f else 0.34f)
                                    )
                                }

                                Text(
                                    text = if (language == AppLanguage.AR) currStep.titleAr else currStep.titleEn,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = (22 * textScale).sp),
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark),
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = if (language == AppLanguage.AR) currStep.textAr else currStep.textEn,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = (15.5 * textScale).sp,
                                        lineHeight = (24 * textScale).sp
                                    ),
                                    color = dawakBodyColor(isDark),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                playHeartbeatSound()
                                buttonPulseTrigger++
                                currentStep--
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = 1.4.dp,
                                color = if (isDark) DawakSkyBlue.copy(alpha = 0.50f) else DawakBrightBlue.copy(alpha = 0.55f)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDark) DawakBrightBlue.copy(alpha = 0.12f) else DawakWhite.copy(alpha = 0.72f),
                                contentColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("guide_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (language == AppLanguage.AR) "السابق" else "Previous",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = (15 * textScale).sp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val isLastStep = currentStep == steps.size - 1
                    RoyalGradientButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            playHeartbeatSound()
                            buttonPulseTrigger++
                            if (isLastStep) {
                                onBack()
                            } else {
                                currentStep++
                            }
                        },
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(if (currentStep > 0) 1f else 2f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("guide_next_button")
                    ) {
                        Text(
                            text = if (isLastStep) {
                                if (language == AppLanguage.AR) "ابدأ الآن" else "Start Now"
                            } else {
                                if (language == AppLanguage.AR) "التالي" else "Next"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = (15.5 * textScale).sp),
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                        if (!isLastStep) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = DawakWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Phase 2: Realistic Holographic Atom drawn entirely in code (Canvas 3D transforms, glossy spheres, orbits, shaded medicine electrons, platform ring)
                RealisticHolographicAtomStage(
                    accentColor = activeAccentColor,
                    isDark = isDark,
                    isScreenVisible = isScreenResumed,
                    reducedMotion = reducedMotion || seniorMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .testTag("guide_realistic_holographic_atom_stage")
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun RealisticHolographicAtomStage(
    accentColor: Color,
    isDark: Boolean,
    isScreenVisible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val disableAnim = reducedMotion

    val infinite = rememberInfiniteTransition(label = "realisticAtomAnim")
    val timeRad by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "realisticAtomTime"
    )

    val pulseGlow by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "realisticNucleusPulse"
    )

    val currentClock = if (isScreenVisible && !disableAnim) timeRad else 0.5f

    val electrons = remember {
        listOf(
            AtomElectronSpec(0, 1.2f, 0.3f, AtomElectronType.CAPSULE, Color(0xFF1E6FD9), Color(0xFFFFFFFF), 20f),
            AtomElectronSpec(0, 1.2f, 3.4f, AtomElectronType.TABLET, Color(0xFF2DBFA8), Color(0xFFFFFFFF), 18f),
            AtomElectronSpec(1, 0.9f, 0.9f, AtomElectronType.BLISTER, Color(0xFFFF8A3D), Color(0xFFFFF7ED), 20f),
            AtomElectronSpec(2, 0.65f, 1.6f, AtomElectronType.BOTTLE, Color(0xFFFF8A7A), Color(0xFFFFFFFF), 18f)
        )
    }

    val count = electrons.size
    val depthsBuf = remember(count) { FloatArray(count) }
    val xBuf = remember(count) { FloatArray(count) }
    val yBuf = remember(count) { FloatArray(count) }
    val orderBuf = remember(count) { IntArray(count) { it } }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.46f
        val radius = (w * 0.38f).coerceAtMost(h * 0.42f)
        val dpPx = density

        // Ground shadow under figure (soft blue-tinted ground shadow in Light Mode, accent in Dark)
        val groundShadowColor = if (isDark) accentColor.copy(alpha = 0.35f * pulseGlow) else Color(0xFF1E6FD9).copy(alpha = 0.18f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(groundShadowColor, Color.Transparent),
                center = Offset(cx, cy + radius * 0.85f),
                radius = radius * 1.3f
            ),
            topLeft = Offset(cx - radius * 1.3f, cy + radius * 0.45f),
            size = Size(radius * 2.6f, radius * 0.8f)
        )

        // 3 elliptical clean gradient orbit rings
        val orbitRotations = listOf(25f, -15f, 45f)
        val orbitTilts = listOf(-40f, 0f, 40f)

        for (oIdx in 0..2) {
            rotate(degrees = orbitRotations[oIdx], pivot = Offset(cx, cy)) {
                val rx = radius
                val ry = radius * 0.35f
                val ringBrush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF1E6FD9).copy(alpha = if (isDark) 0.6f else 0.75f),
                        Color(0xFF4C9AFF).copy(alpha = if (isDark) 0.7f else 0.85f),
                        Color(0xFF2DBFA8).copy(alpha = if (isDark) 0.6f else 0.75f),
                        Color(0xFF1E6FD9).copy(alpha = if (isDark) 0.6f else 0.75f)
                    ),
                    center = Offset(cx, cy)
                )
                // Outer ring stroke
                drawOval(
                    brush = ringBrush,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = if (isDark) 2.5f * dpPx else 2.8f * dpPx)
                )
                // Brighter traveling arc segment
                val arcStart = (currentClock * 50f + oIdx * 120f) % 360f
                drawArc(
                    color = Color.White.copy(alpha = if (isDark) 0.8f else 0.95f),
                    startAngle = arcStart,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = if (isDark) 3f * dpPx else 3.5f * dpPx, cap = StrokeCap.Round)
                )
            }
        }

        // Calculate electron positions
        for (i in 0 until count) {
            val el = electrons[i]
            val theta = currentClock * el.speed + el.phaseOffset
            val oIdx = el.orbitIndex % 3
            val rotDeg = orbitRotations[oIdx]
            val tiltDeg = orbitTilts[oIdx]

            val rx = radius
            val ry = radius * 0.35f

            val localX = cos(theta) * rx
            val localY = sin(theta) * ry

            val radRot = (rotDeg * PI / 180.0).toFloat()
            val cosR = cos(radRot)
            val sinR = sin(radRot)
            val projX = localX * cosR - localY * sinR
            val projY = (localX * sinR + localY * cosR) * cos(tiltDeg * PI / 180.0).toFloat()
            val depthZ = localY * sin(tiltDeg * PI / 180.0).toFloat()

            depthsBuf[i] = depthZ
            xBuf[i] = cx + projX
            yBuf[i] = cy + projY
            orderBuf[i] = i
        }

        // Z-sorting
        for (i in 1 until count) {
            val keyIdx = orderBuf[i]
            val keyDepth = depthsBuf[keyIdx]
            var j = i - 1
            while (j >= 0 && depthsBuf[orderBuf[j]] > keyDepth) {
                orderBuf[j + 1] = orderBuf[j]
                j--
            }
            orderBuf[j + 1] = keyIdx
        }

        // Draw back electrons
        for (k in 0 until count) {
            val idx = orderBuf[k]
            if (depthsBuf[idx] <= 0f) {
                drawRealisticElectron(
                    spec = electrons[idx],
                    x = xBuf[idx],
                    y = yBuf[idx],
                    depth = depthsBuf[idx],
                    isDark = isDark,
                    dpPx = dpPx
                )
            }
        }

        // Center 3D Medical Core (No white cloud)
        val nucBaseR = 26f * dpPx * pulseGlow
        // Soft blue glow ring around core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF4C9AFF).copy(alpha = if (isDark) 0.6f else 0.45f), Color.Transparent),
                center = Offset(cx, cy),
                radius = nucBaseR * 2.2f
            ),
            radius = nucBaseR * 2.2f,
            center = Offset(cx, cy)
        )

        // Solid 3D royal blue sphere with radial gradient highlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF4C9AFF), Color(0xFF1E6FD9), Color(0xFF0B3FA0)),
                center = Offset(cx - nucBaseR * 0.35f, cy - nucBaseR * 0.35f),
                radius = nucBaseR * 1.4f
            ),
            radius = nucBaseR,
            center = Offset(cx, cy)
        )

        // Glossy highlight dot
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = nucBaseR * 0.28f,
            center = Offset(cx - nucBaseR * 0.35f, cy - nucBaseR * 0.35f)
        )

        // Crisp white medical cross in center
        val crossLen = nucBaseR * 0.92f
        val crossThick = nucBaseR * 0.30f
        val cRadius = CornerRadius(crossThick * 0.4f, crossThick * 0.4f)
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - crossLen / 2f, cy - crossThick / 2f),
            size = Size(crossLen, crossThick),
            cornerRadius = cRadius
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - crossThick / 2f, cy - crossLen / 2f),
            size = Size(crossThick, crossLen),
            cornerRadius = cRadius
        )

        // Draw front electrons
        for (k in 0 until count) {
            val idx = orderBuf[k]
            if (depthsBuf[idx] > 0f) {
                drawRealisticElectron(
                    spec = electrons[idx],
                    x = xBuf[idx],
                    y = yBuf[idx],
                    depth = depthsBuf[idx],
                    isDark = isDark,
                    dpPx = dpPx
                )
            }
        }
    }
}

private fun DrawScope.drawRealisticElectron(
    spec: AtomElectronSpec,
    x: Float,
    y: Float,
    depth: Float,
    isDark: Boolean,
    dpPx: Float
) {
    val depthNorm = (depth + 35f) / 70f
    val scale = 0.75f + depthNorm * 0.45f
    val sizePx = spec.sizeDp * dpPx * scale

    // Opaque clean badge background with glossy highlight and blue-tinted shadow
    drawCircle(
        color = Color(0xFF1E6FD9).copy(alpha = 0.22f),
        radius = sizePx * 1.1f,
        center = Offset(x + 2f, y + 3f)
    )

    // Badge circle body (fully opaque)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(spec.primaryColor, spec.primaryColor),
            center = Offset(x - sizePx * 0.3f, y - sizePx * 0.3f),
            radius = sizePx * 1.2f
        ),
        radius = sizePx,
        center = Offset(x, y)
    )

    // Glossy highlight dot on badge
    drawCircle(
        color = Color.White.copy(alpha = 0.75f),
        radius = sizePx * 0.25f,
        center = Offset(x - sizePx * 0.32f, y - sizePx * 0.32f)
    )

    // Crisp white icon inside badge (symbolized by clear medical shapes)
    val iconR = sizePx * 0.4f
    when (spec.type) {
        AtomElectronType.CAPSULE -> {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x - iconR, y - iconR * 0.5f),
                size = Size(iconR * 2f, iconR),
                cornerRadius = CornerRadius(iconR * 0.5f)
            )
        }
        AtomElectronType.TABLET -> {
            drawCircle(color = Color.White, radius = iconR * 0.8f, center = Offset(x, y))
            drawLine(
                color = spec.primaryColor,
                start = Offset(x - iconR * 0.5f, y),
                end = Offset(x + iconR * 0.5f, y),
                strokeWidth = 2f
            )
        }
        AtomElectronType.BLISTER -> {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x - iconR * 0.9f, y - iconR * 0.9f),
                size = Size(iconR * 1.8f, iconR * 1.8f),
                cornerRadius = CornerRadius(iconR * 0.4f)
            )
        }
        else -> {
            // Cross
            drawRect(
                color = Color.White,
                topLeft = Offset(x - iconR * 0.25f, y - iconR * 0.8f),
                size = Size(iconR * 0.5f, iconR * 1.6f)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(x - iconR * 0.8f, y - iconR * 0.25f),
                size = Size(iconR * 1.6f, iconR * 0.5f)
            )
        }
    }
}

private fun toArabicGuideDigits(s: String): String {
    val arabicDigits = arrayOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩")
    val sb = StringBuilder(s.length)
    for (ch in s) {
        if (ch in '0'..'9') {
            sb.append(arabicDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}
