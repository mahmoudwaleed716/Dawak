package com.example.ui.screens

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.nativeCanvas
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.Strings
import com.example.ui.components.DawakInteractiveBackground
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.sin

data class VaultItemData(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val detailsAr: String,
    val detailsEn: String,
    val pharmacyAllowed: Boolean = true,
    val pharmacyAccessAr: String = "الصيدلية: نعم",
    val pharmacyAccessEn: String = "Pharmacy: Yes",
    val thirdPartyAccessAr: String = "جهات خارجية: لا",
    val thirdPartyAccessEn: String = "Third Parties: No",
    val adsAccessAr: String = "إعلانات: لا",
    val adsAccessEn: String = "Ads: No",
    val icon: ImageVector,
    val accentColor: Color
)

@Composable
fun PrivacyVaultScreen(
    language: AppLanguage,
    strings: Strings,
    isFemaleAccount: Boolean = false,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val scale = if (seniorMode) 1.25f else 1f
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isVisible by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isVisible = event == Lifecycle.Event.ON_RESUME
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        onBack()
    }

    var selectedTileId by remember { mutableStateOf<Int?>(0) }
    LaunchedEffect(isFemaleAccount) {
        if (!isFemaleAccount && selectedTileId == 6) {
            selectedTileId = null
        }
    }

    val items = buildList {
        add(
            VaultItemData(
                id = 0,
                titleAr = "الاسم والهاتف",
                titleEn = "Name & Phone",
                detailsAr = "يُستخدم لتعريفك وتجهيز وتوصيل طلباتك والتواصل معك عند الحاجة.",
                detailsEn = "Used to identify you, prepare and deliver your orders, and contact you when needed.",
                icon = Icons.Filled.Person,
                accentColor = Color(0xFF3B82F6) // Blue
            )
        )
        add(
            VaultItemData(
                id = 1,
                titleAr = "البريد والحساب",
                titleEn = "Email & Account",
                detailsAr = "لتأمين حسابك، حفظ سجل طلباتك ومتابعة خططك العلاجية بأمان.",
                detailsEn = "To secure your account, save order history, and track your treatment plans securely.",
                icon = Icons.Filled.Email,
                accentColor = Color(0xFF10B981) // Emerald
            )
        )
        add(
            VaultItemData(
                id = 2,
                titleAr = "عنوان التوصيل",
                titleEn = "Delivery Address",
                detailsAr = "لتوصيل طلبك بدقة. يراه فريق الصيدلية ومندوب التوصيل المعتمد فقط.",
                detailsEn = "To deliver your order accurately. Seen only by the pharmacy team and authorized delivery driver.",
                icon = Icons.Filled.LocationOn,
                accentColor = Color(0xFFF59E0B) // Amber
            )
        )
        add(
            VaultItemData(
                id = 3,
                titleAr = "الروشتات والصور",
                titleEn = "Prescriptions & Photos",
                detailsAr = "تُعرض لفريق الصيدلية فقط لقراءة الأدوية وتجهيز طلبك بدقة.",
                detailsEn = "Shown only to the pharmacy team to read medications and prepare your order accurately.",
                icon = Icons.Filled.Description,
                accentColor = Color(0xFF8B5CF6) // Purple
            )
        )
        add(
            VaultItemData(
                id = 4,
                titleAr = "المحادثات",
                titleEn = "Chats",
                detailsAr = "نص وصوت وصور وملفات متبادلة بينك وبين الصيدلي فقط، بسرية تامة.",
                detailsEn = "Text, voice, photos, and files exchanged between you and the pharmacist only, with strict confidentiality.",
                icon = Icons.Filled.Chat,
                accentColor = Color(0xFFEC4899) // Pink
            )
        )
        add(
            VaultItemData(
                id = 5,
                titleAr = "بياناتي الصحية (صحتي)",
                titleEn = "My Health Data",
                detailsAr = "أدويتك وجرعاتك وملفك الصحي يراها فريق الصيدلية لتجهيز طلباتك. أما سجلات المتابعة اليومية (السكر، الضغط، الوزن، السعرات، اللقاحات، التحاليل) فهي خاصة بك وحدك.",
                detailsEn = "Your medications, doses, and health profile are seen by the pharmacy team to prepare your orders. Your daily tracking logs (blood sugar, pressure, weight, calories, vaccines, labs) are private to you alone.",
                icon = Icons.Filled.Favorite,
                accentColor = Color(0xFF06B6D4) // Cyan
            )
        )
        if (isFemaleAccount) {
            add(
                VaultItemData(
                    id = 6,
                    titleAr = "صحة المرأة",
                    titleEn = "Women's Health",
                    detailsAr = "بيانات الدورة والتبويض والحمل خاصة بك وحدك تماماً، ولا تراها الصيدلية ولا أي جهة خارجية أخرى أبداً.",
                    detailsEn = "Your cycle, ovulation, and pregnancy data are completely private to you alone, and are never seen by the pharmacy or any external party.",
                    pharmacyAllowed = false,
                    pharmacyAccessAr = "الصيدلية: لا",
                    pharmacyAccessEn = "Pharmacy: No",
                    icon = Icons.Filled.HealthAndSafety,
                    accentColor = Color(0xFFF43F5E) // Rose
                )
            )
        }
    }

    val pulseAnim = rememberInfiniteTransition(label = "vaultPulse")
    val pulseScale by pulseAnim.animateFloat(
        initialValue = 1f,
        targetValue = if (reducedMotion) 1f else 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vaultShieldPulse"
    )

    val shouldAnimateVault = !reducedMotion && isVisible && !com.example.ui.perf.DawakPerformanceManager.shouldPauseBackgroundAnimations
    val driftState = if (shouldAnimateVault) {
        val driftAnim = rememberInfiniteTransition(label = "vaultDrift")
        driftAnim.animateFloat(
            initialValue = 0f,
            targetValue = 100f,
            animationSpec = infiniteRepeatable(
                animation = tween(8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vaultDriftVal"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val cachedShapePaint = remember(isDark) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.argb(if (isDark) 22 else 14, 94, 173, 255)
            style = android.graphics.Paint.Style.STROKE
            isAntiAlias = true
        }
    }
    val cachedParticlePaint = remember(isDark) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.argb(if (isDark) 45 else 30, 0, 212, 255)
            style = android.graphics.Paint.Style.FILL
            isAntiAlias = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("privacy_vault_screen")
    ) {
        // Single root DawakInteractiveBackground shows cleanly through; only subtle vault accent rings draw here.
        if (!reducedMotion && isVisible) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val drift = driftState.value
                val time = drift * 0.05f
                cachedShapePaint.strokeWidth = 2.dp.toPx()

                val cx1 = w * 0.2f + sin(time * 0.5f) * 30f
                val cy1 = (h * 0.3f + drift * 2f) % h
                drawContext.canvas.nativeCanvas.drawCircle(cx1, cy1, 36.dp.toPx(), cachedShapePaint)

                val cx2 = w * 0.8f - sin(time * 0.4f) * 40f
                val cy2 = (h * 0.7f - drift * 1.5f + h) % h
                drawContext.canvas.nativeCanvas.drawCircle(cx2, cy2, 48.dp.toPx(), cachedShapePaint)

                for (i in 0..8) {
                    val px = (w * (i * 0.11f + (sin(time + i) * 0.05f))) % w
                    val py = (h * ((i * 0.15f + time * 0.02f) % 1f))
                    drawContext.canvas.nativeCanvas.drawCircle(px, py, (2 + i % 3).dp.toPx(), cachedParticlePaint)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isDark) DawakDarkNavy.copy(alpha = 0.6f) else DawakWhite.copy(alpha = 0.8f))
                        .border(1.dp, DawakBrightBlue.copy(alpha = 0.3f), CircleShape)
                        .testTag("vault_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.searchBack,
                        tint = if (isDark) DawakWhite else DawakPrimaryBlue
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.8f) else DawakWhite.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.4f)),
                    modifier = Modifier.height(36.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) "آخر تحديث: ديسمبر 2026" else "Updated: Dec 2026",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DawakBrightBlue
                        )
                    }
                }
            }

            // Header: Shield Lock & Title
            RoyalGlassCard(
                cornerRadius = 24.dp,
                isHighlighted = true,
                accentColor = DawakBrightBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = DawakBrightBlue.copy(alpha = 0.18f),
                        border = BorderStroke(2.dp, DawakBrightBlue.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(76.dp)
                            .scale(pulseScale)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = DawakBrightBlue,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Text(
                        text = if (language == AppLanguage.AR) "خزنة بياناتك الآمنة" else "Your Secure Data Vault",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = (24 * scale).sp),
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakWhite else DawakDarkNavy,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = if (language == AppLanguage.AR) "اضغط على أي خانة لفتح القفل واستعراض التفاصيل" else "Tap any tile to unlock and inspect details",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = (14 * scale).sp),
                        color = dawakSecondaryTextColor(isDark),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Grid of tiles (2 columns)
            val rows = items.chunked(2)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { item ->
                        val isOpen = selectedTileId == item.id
                        val titleText = if (language == AppLanguage.AR) item.titleAr else item.titleEn

                        val lockRotation by animateFloatAsState(
                            targetValue = if (isOpen) -15f else 0f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                            label = "lockRotation"
                        )
                        val lockScale by animateFloatAsState(
                            targetValue = if (isOpen) 1.25f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "lockScale"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                        ) {
                            RoyalGlassCard(
                                cornerRadius = 20.dp,
                                isHighlighted = isOpen,
                                accentColor = if (isOpen) item.accentColor else item.accentColor.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedTileId = if (isOpen) null else item.id
                                    }
                                    .testTag("vault_tile_${item.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Header row: Thematic icon (left) + Lock unlock badge (right)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Thematic Icon with its own accent color
                                        Surface(
                                            shape = CircleShape,
                                            color = item.accentColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = item.accentColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        // Lock Unlocking Animation Badge
                                        Surface(
                                            shape = CircleShape,
                                            color = (if (isOpen) item.accentColor else DawakBrightBlue).copy(alpha = if (isDark) 0.25f else 0.15f),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isOpen) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = if (isOpen) item.accentColor else (if (isDark) DawakSkyBlue else DawakPrimaryBlue),
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .graphicsLayer {
                                                            rotationZ = lockRotation
                                                            scaleX = lockScale
                                                            scaleY = lockScale
                                                        }
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = (14 * scale).sp),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) DawakWhite else DawakDarkNavy,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                // Detail Panel when one of the row items is open
                val openItem = rowItems.find { it.id == selectedTileId }
                AnimatedVisibility(
                    visible = openItem != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    if (openItem != null) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isDark) DawakDarkNavy.copy(alpha = 0.90f) else DawakWhite.copy(alpha = 0.95f),
                            border = BorderStroke(1.5.dp, openItem.accentColor.copy(alpha = 0.6f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .testTag("vault_detail_panel_${openItem.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = openItem.accentColor.copy(alpha = 0.22f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = openItem.icon,
                                                    contentDescription = null,
                                                    tint = openItem.accentColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = if (language == AppLanguage.AR) openItem.titleAr else openItem.titleEn,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = (16 * scale).sp),
                                            fontWeight = FontWeight.Bold,
                                            color = openItem.accentColor
                                        )
                                    }

                                    IconButton(
                                        onClick = { selectedTileId = null },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = null,
                                            tint = dawakSecondaryTextColor(isDark),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (language == AppLanguage.AR) openItem.detailsAr else openItem.detailsEn,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (14 * scale).sp),
                                    color = if (isDark) DawakWhite else DawakDarkNavy,
                                    lineHeight = 22.sp
                                )

                                HorizontalDivider(color = openItem.accentColor.copy(alpha = 0.25f))

                                Text(
                                    text = if (language == AppLanguage.AR) "مين يشوفها؟" else "Who sees it?",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakSubheadingColor(isDark)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VaultChip(
                                        text = if (language == AppLanguage.AR) openItem.pharmacyAccessAr else openItem.pharmacyAccessEn,
                                        isAllowed = openItem.pharmacyAllowed,
                                        isDark = isDark
                                    )
                                    VaultChip(
                                        text = if (language == AppLanguage.AR) openItem.thirdPartyAccessAr else openItem.thirdPartyAccessEn,
                                        isAllowed = false,
                                        isDark = isDark
                                    )
                                    VaultChip(
                                        text = if (language == AppLanguage.AR) openItem.adsAccessAr else openItem.adsAccessEn,
                                        isAllowed = false,
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Below the grid, three small glass cards
            val cardsInfo = listOf(
                Triple(
                    if (language == AppLanguage.AR) "التخزين والحماية" else "Storage & Security",
                    if (language == AppLanguage.AR) "تُخزَّن بياناتك على خدمات Google Firebase السحابية، وجزء منها على جهازك. نتخذ إجراءات حماية معقولة، ولا توجد وسيلة حماية مضمونة بالكامل." else "Your data is stored on Google Firebase cloud services and partly on your device. We take reasonable security measures, though no method is 100% secure.",
                    Icons.Filled.Security
                ),
                Triple(
                    if (language == AppLanguage.AR) "حقوقك" else "Your Rights",
                    if (language == AppLanguage.AR) "يمكنك تعديل بياناتك من الملف الشخصي، ويمكنك طلب حذف حسابك وبياناتك بالتواصل معنا." else "You can update your data from your profile, and request account/data deletion by contacting us.",
                    Icons.Filled.CheckCircle
                ),
                Triple(
                    if (language == AppLanguage.AR) "التعديلات" else "Updates",
                    if (language == AppLanguage.AR) "قد نحدّث هذه السياسة من وقت لآخر، وسنُعلمك بأي تغييرات جوهرية." else "We may update this policy from time to time and will notify you of any material changes.",
                    Icons.Filled.Shield
                )
            )

            cardsInfo.forEachIndexed { idx, (cardTitle, cardBody, cardIcon) ->
                RoyalGlassCard(
                    cornerRadius = 18.dp,
                    isHighlighted = false,
                    accentColor = DawakBrightBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = DawakBrightBlue.copy(alpha = 0.15f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = cardIcon,
                                    contentDescription = null,
                                    tint = DawakBrightBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = cardTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = (15 * scale).sp),
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) DawakWhite else DawakDarkNavy
                            )
                            Text(
                                text = cardBody,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = (13 * scale).sp),
                                color = dawakSecondaryTextColor(isDark),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun VaultChip(
    text: String,
    isAllowed: Boolean,
    isDark: Boolean
) {
    val chipColor = if (isAllowed) StatusSuccess else StatusError
    Surface(
        shape = RoundedCornerShape(50),
        color = chipColor.copy(alpha = if (isDark) 0.22f else 0.12f),
        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = chipColor
            )
        }
    }
}
