package com.example.ui.screens

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.i18n.Strings
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private data class TermsClauseItem(
    val id: Int,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accentTop: Color,
    val accentBottom: Color
)

private const val TERMS_LOCAL_PREFS = "dawak_terms_acceptance_cache"

@Composable
fun TermsPrescriptionScreen(
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val textScale = if (seniorMode) 1.2f else 1f
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current

    BackHandler(enabled = true) {
        onBack()
    }

    var isScreenResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isScreenResumed = true
            else if (event == Lifecycle.Event.ON_PAUSE) isScreenResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ObserveScrollForBackgroundPerf(
        isScrollInProgress = listState.isScrollInProgress,
        scrollIndex = listState.firstVisibleItemIndex,
        scrollOffsetPx = listState.firstVisibleItemScrollOffset
    )

    // Reactive Firebase Auth UID + named Firestore database instance
    var activeUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
    LaunchedEffect(Unit) {
        Firebase.auth.authStateFlow().collect { user ->
            activeUid = user?.uid
        }
    }

    val firestore = remember(context) {
        runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull()
    }

    var isAlreadySigned by remember { mutableStateOf(false) }
    var signedDateStr by remember { mutableStateOf("") }
    var isStamping by remember { mutableStateOf(false) }

    // Load cached & Firestore acceptance for the authenticated uid
    LaunchedEffect(activeUid, firestore) {
        val uid = activeUid
        val prefs = context.getSharedPreferences(TERMS_LOCAL_PREFS, Context.MODE_PRIVATE)
        if (uid.isNullOrBlank()) {
            isAlreadySigned = false
            signedDateStr = ""
            return@LaunchedEffect
        }
        val cachedAccepted = prefs.getBoolean("accepted_$uid", false)
        val cachedDate = prefs.getString("date_$uid", "").orEmpty()
        if (cachedAccepted) {
            isAlreadySigned = true
            signedDateStr = cachedDate
        }
        if (firestore != null) {
            runCatching {
                val doc = firestore
                    .collection("users")
                    .document(uid)
                    .collection("termsAcceptance")
                    .document("agreement")
                    .get()
                    .await()
                if (doc.getBoolean("accepted") == true) {
                    val cloudDate = doc.getString("date").orEmpty()
                    isAlreadySigned = true
                    signedDateStr = cloudDate.ifBlank { cachedDate }
                    prefs.edit()
                        .putBoolean("accepted_$uid", true)
                        .putString("date_$uid", signedDateStr)
                        .apply()
                }
            }
        }
    }

    // Keep exact Terms & Conditions content unchanged (from AppStrings)
    val clauses = remember(strings) {
        listOf(
            TermsClauseItem(1, strings.term1Title, strings.term1Body, Icons.Filled.Security, Color(0xFF38BDF8), Color(0xFF2563EB)),
            TermsClauseItem(2, strings.term2Title, strings.term2Body, Icons.Filled.MedicalServices, Color(0xFF34D399), Color(0xFF059669)),
            TermsClauseItem(3, strings.term3Title, strings.term3Body, Icons.Filled.VerifiedUser, Color(0xFFA78BFA), Color(0xFF7C3AED)),
            TermsClauseItem(4, strings.term4Title, strings.term4Body, Icons.Filled.Healing, Color(0xFF22D3EE), Color(0xFF0891B2)),
            TermsClauseItem(5, strings.term5Title, strings.term5Body, Icons.Filled.SupportAgent, Color(0xFFFBBF24), Color(0xFFD97706)),
            TermsClauseItem(6, strings.term6Title, strings.term6Body, Icons.Filled.GppGood, Color(0xFFF472B6), Color(0xFFDB2777)),
            TermsClauseItem(7, strings.term7Title, strings.term7Body, Icons.Filled.Update, Color(0xFF818CF8), Color(0xFF4F46E5))
        )
    }

    // Interactive state: first clause starts expanded and read
    var expandedClauseId by remember { mutableStateOf<Int?>(1) }
    var reviewedClauses by remember { mutableStateOf(setOf(1)) }

    // Reading progress combining scroll depth and clause review progress
    val scrollReadingFraction by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 1) {
                0f
            } else {
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                (lastVisible.toFloat() / (totalItems - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
        }
    }
    val reviewedFraction = if (isAlreadySigned) 1f else (reviewedClauses.size.toFloat() / clauses.size.toFloat()).coerceIn(0f, 1f)
    val effectiveReadingProgress by animateFloatAsState(
        targetValue = if (isAlreadySigned) 1f else maxOf(scrollReadingFraction, reviewedFraction),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "termsReadingProgress"
    )

    // Scroll parallax offset for the lightweight 4D layer
    val scrollParallaxPx by remember(listState) {
        derivedStateOf {
            (listState.firstVisibleItemIndex * 180f + listState.firstVisibleItemScrollOffset * 0.45f)
        }
    }

    // Stamp animation
    val stampScale = remember { Animatable(if (isAlreadySigned) 1f else 0.4f) }
    val stampRotation = remember { Animatable(if (isAlreadySigned) -5f else -24f) }

    LaunchedEffect(isAlreadySigned) {
        if (isAlreadySigned && !isStamping) {
            stampScale.snapTo(1f)
            stampRotation.snapTo(-5f)
        }
    }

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

    // Transparent root so the app's calm animated DawakInteractiveBackground shows through in both Dark & Light modes
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("terms_prescription_screen")
    ) {
        // Lightweight 4D medical parallax overlay (slow-floating capsules & Rx symbols)
        TermsLight4DParallaxLayer(
            isDark = isDark,
            animate = isScreenResumed && !reducedMotion && !seniorMode,
            scrollParallaxPx = scrollParallaxPx,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Frosted Glass Top Bar + Pinned Reading Progress Track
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
                            .testTag("terms_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack,
                            tint = if (isDark) DawakWhite else DawakPrimaryBlue
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.prescriptionHeaderTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = (18 * textScale).sp),
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.prescriptionSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = (12 * textScale).sp),
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Live reading/approved status pill
                    val pillAccent = if (isAlreadySigned) AccentEmerald else DawakBrightBlue
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillAccent.copy(alpha = if (isDark) 0.22f else 0.13f),
                        border = BorderStroke(1.dp, pillAccent.copy(alpha = if (isDark) 0.55f else 0.40f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isAlreadySigned) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = if (isDark) AccentEmerald else StatusSuccess,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (isAlreadySigned) {
                                    if (language == AppLanguage.AR) "معتمد ✓" else "Approved ✓"
                                } else {
                                    val count = reviewedClauses.size
                                    if (language == AppLanguage.AR) {
                                        "${toArabicNumbers(count.toString())}/${toArabicNumbers(clauses.size.toString())}"
                                    } else {
                                        "$count/${clauses.size}"
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isAlreadySigned) {
                                    if (isDark) AccentEmerald else StatusSuccess
                                } else {
                                    if (isDark) DawakSkyBlue else DawakPrimaryBlue
                                }
                            )
                        }
                    }
                }

                // Smooth Reading Progress Bar pinned to header edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(headerBorder.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(effectiveReadingProgress.coerceIn(0.05f, 1f))
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (isAlreadySigned) {
                                        listOf(AccentTurquoise, AccentEmerald)
                                    } else {
                                        listOf(DawakBrightBlue, AccentCyan, AccentTurquoise)
                                    }
                                )
                            )
                    )
                }
            }

            // Main LazyColumn Content
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Card with Floating 3D Rx Element + Interactive Chapter Dot Bar
                item(key = "terms_hero_rx") {
                    TermsHeroRxCard(
                        isApproved = isAlreadySigned,
                        language = language,
                        strings = strings,
                        textScale = textScale
                    )
                }

                // Interactive Clause Cards (distinctive visual style with glowing accent spine, 3D colorful badge, preview & smooth expand)
                itemsIndexed(clauses, key = { _, clause -> "clause_${clause.id}" }) { idx, clause ->
                    val isExpanded = expandedClauseId == clause.id
                    val isReviewed = isAlreadySigned || clause.id in reviewedClauses
                    val clauseNumber = if (language == AppLanguage.AR) {
                        toArabicNumbers((idx + 1).toString())
                    } else {
                        (idx + 1).toString()
                    }

                    TermsInteractiveClauseCard(
                        clause = clause,
                        clauseNumber = clauseNumber,
                        isExpanded = isExpanded,
                        isReviewed = isReviewed,
                        isLockedApproved = isAlreadySigned,
                        language = language,
                        textScale = textScale,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isExpanded) {
                                expandedClauseId = null
                            } else {
                                expandedClauseId = clause.id
                                reviewedClauses = reviewedClauses + clause.id
                            }
                        },
                        onToggleReviewed = {
                            if (!isAlreadySigned) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                reviewedClauses = if (clause.id in reviewedClauses) {
                                    reviewedClauses - clause.id
                                } else {
                                    reviewedClauses + clause.id
                                }
                            }
                        }
                    )
                }

                // Inquiry Notice Card
                item(key = "terms_inquiry_card") {
                    RoyalGlassCard(
                        cornerRadius = 18.dp,
                        accentColor = AccentGold,
                        elevatedSurface = isDark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(AccentGold.copy(alpha = if (isDark) 0.22f else 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = if (isDark) AccentGold else Color(0xFFB45309),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = strings.prescriptionFooterInquiry,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = (13 * textScale).sp,
                                    lineHeight = (20 * textScale).sp
                                ),
                                color = dawakBodyColor(isDark),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Bottom Signature & Stamp Section:
                // When tapped, "Sign to agree" disappears and "Approved ✓" stamp animates in with date,
                // persisted to Firestore users/{uid}/termsAcceptance/agreement.
                item(key = "terms_signature_section") {
                    TermsSignatureApprovalCard(
                        isSigned = isAlreadySigned || isStamping,
                        signedDateStr = signedDateStr,
                        stampScale = stampScale.value,
                        stampRotation = stampRotation.value,
                        language = language,
                        strings = strings,
                        textScale = textScale,
                        onSignAndApprove = {
                            if (!isAlreadySigned && !isStamping) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isStamping = true
                                reviewedClauses = clauses.map { it.id }.toSet()
                                val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
                                val dateStr = dateFormat.format(Date())
                                signedDateStr = dateStr

                                coroutineScope.launch {
                                    stampScale.snapTo(1.75f)
                                    stampRotation.snapTo(-18f)
                                    launch {
                                        stampScale.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                    launch {
                                        stampRotation.animateTo(
                                            targetValue = -5f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessLow
                                            )
                                        )
                                    }

                                    // Persist acceptance under users/{uid}/termsAcceptance/agreement in Firestore + local cache
                                    val uid = activeUid
                                    if (!uid.isNullOrBlank()) {
                                        val prefs = context.getSharedPreferences(TERMS_LOCAL_PREFS, Context.MODE_PRIVATE)
                                        prefs.edit()
                                            .putBoolean("accepted_$uid", true)
                                            .putString("date_$uid", dateStr)
                                            .apply()

                                        if (firestore != null) {
                                            val data = hashMapOf(
                                                "accepted" to true,
                                                "date" to dateStr,
                                                "uid" to uid,
                                                "timestamp" to FieldValue.serverTimestamp()
                                            )
                                            runCatching {
                                                firestore
                                                    .collection("users")
                                                    .document(uid)
                                                    .collection("termsAcceptance")
                                                    .document("agreement")
                                                    .set(data)
                                                    .await()
                                            }
                                        }
                                    }
                                    isAlreadySigned = true
                                    isStamping = false
                                }
                            }
                        }
                    )
                }

                item(key = "terms_bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun TermsHeroRxCard(
    isApproved: Boolean,
    language: AppLanguage,
    strings: Strings,
    textScale: Float
) {
    val isDark = LocalIsDarkTheme.current
    val heroAccent = if (isApproved) AccentEmerald else DawakBrightBlue

    RoyalGlassCard(
        cornerRadius = 20.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = heroAccent,
        elevatedSurface = isDark,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (isApproved) {
                                listOf(AccentTurquoise, AccentEmerald)
                            } else {
                                listOf(AccentSkyLightTop, DawakBrightBlue, DawakPrimaryBlue)
                            }
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = DawakWhite.copy(alpha = if (isDark) 0.45f else 0.70f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Rx",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = DawakWhite,
                    letterSpacing = 0.5.sp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.prescriptionHeaderTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = (17 * textScale).sp),
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = if (language == AppLanguage.AR) "شروط الاستخدام الرسمية • دواك" else "Official Terms & Conditions • Dawak",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (12 * textScale).sp),
                    color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                )
            }
        }
    }
}

@Composable
private fun TermsInteractiveClauseCard(
    clause: TermsClauseItem,
    clauseNumber: String,
    isExpanded: Boolean,
    isReviewed: Boolean,
    isLockedApproved: Boolean,
    language: AppLanguage,
    textScale: Float,
    onToggleExpand: () -> Unit,
    onToggleReviewed: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardAccent = if (isReviewed && isLockedApproved) AccentEmerald else clause.accentTop
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "clauseChevron"
    )
    val spineColor by animateColorAsState(
        targetValue = when {
            isExpanded -> cardAccent
            isReviewed -> cardAccent.copy(alpha = 0.75f)
            else -> cardAccent.copy(alpha = 0.35f)
        },
        label = "clauseSpine"
    )

    RoyalGlassCard(
        cornerRadius = 20.dp,
        isHighlighted = isExpanded,
        accentGlow = isExpanded,
        accentColor = cardAccent,
        elevatedSurface = isDark,
        onClick = onToggleExpand,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("clause_card_${clause.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left/Start Luminous Vertical Spine
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (isExpanded) 110.dp else 72.dp)
                    .align(Alignment.CenterVertically)
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(spineColor, clause.accentBottom.copy(alpha = 0.7f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Colorful 3D Gradient Icon Squircle
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(clause.accentTop, clause.accentBottom)
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = DawakWhite.copy(alpha = if (isDark) 0.30f else 0.55f),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = clause.icon,
                            contentDescription = clause.title,
                            tint = DawakWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cardAccent.copy(alpha = if (isDark) 0.22f else 0.13f)
                            ) {
                                Text(
                                    text = clauseNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) clause.accentTop else clause.accentBottom,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = clause.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = (15.5 * textScale).sp),
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Expand chevron indicator
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) DawakSkyBlue.copy(alpha = 0.12f)
                                else DawakPrimaryBlue.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
                    }
                }

                // Expanded full content + interactive Reviewed toggle
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(
                            color = cardAccent.copy(alpha = if (isDark) 0.24f else 0.18f),
                            thickness = 1.dp
                        )
                        Text(
                            text = clause.body,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (14.5 * textScale).sp,
                                lineHeight = (23 * textScale).sp
                            ),
                            color = dawakBodyColor(isDark)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            val reviewTint = if (isReviewed) {
                                if (isDark) AccentEmerald else StatusSuccess
                            } else {
                                dawakSecondaryTextColor(isDark)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isReviewed) {
                                    StatusSuccess.copy(alpha = if (isDark) 0.20f else 0.12f)
                                } else {
                                    if (isDark) DawakSkyBlue.copy(alpha = 0.10f) else DawakPrimaryBlue.copy(alpha = 0.07f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isReviewed) {
                                        StatusSuccess.copy(alpha = 0.55f)
                                    } else {
                                        dawakSecondaryTextColor(isDark).copy(alpha = 0.25f)
                                    }
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !isLockedApproved, onClick = onToggleReviewed)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isReviewed) Icons.Filled.CheckCircle else Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = reviewTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            isReviewed && language == AppLanguage.AR -> "تمت القراءة"
                                            isReviewed -> "Read"
                                            language == AppLanguage.AR -> "تحديد كمقروء"
                                            else -> "Mark as read"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = reviewTint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TermsSignatureApprovalCard(
    isSigned: Boolean,
    signedDateStr: String,
    stampScale: Float,
    stampRotation: Float,
    language: AppLanguage,
    strings: Strings,
    textScale: Float,
    onSignAndApprove: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardAccent = if (isSigned) AccentEmerald else DawakBrightBlue

    RoyalGlassCard(
        cornerRadius = 24.dp,
        isHighlighted = isSigned,
        accentGlow = isSigned,
        accentColor = cardAccent,
        elevatedSurface = isDark,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedContent(
                targetState = isSigned,
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.85f, animationSpec = tween(300))) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.9f, animationSpec = tween(180)))
                },
                label = "termsSignToStampTransition"
            ) { signed ->
                if (signed) {
                    // Animated "Approved ✓" Prescription Stamp with Date
                    val stampColor = if (isDark) AccentEmerald else StatusSuccess
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("terms_approved_stamp")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(146.dp)
                                .graphicsLayer {
                                    scaleX = stampScale
                                    scaleY = stampScale
                                    rotationZ = stampRotation
                                }
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                stampColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.minDimension * 0.65f
                                    )
                                    drawCircle(
                                        color = stampColor,
                                        radius = size.minDimension * 0.48f,
                                        style = Stroke(width = 3.dp.toPx())
                                    )
                                    drawCircle(
                                        color = stampColor.copy(alpha = 0.72f),
                                        radius = size.minDimension * 0.41f,
                                        style = Stroke(
                                            width = 1.4.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                        )
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = stampColor,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = if (language == AppLanguage.AR) "معتمد ✓" else "Approved ✓",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = (16 * textScale).sp),
                                    fontWeight = FontWeight.Black,
                                    color = stampColor,
                                    letterSpacing = 0.8.sp,
                                    textAlign = TextAlign.Center
                                )
                                if (signedDateStr.isNotBlank()) {
                                    Text(
                                        text = signedDateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark).copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (language == AppLanguage.AR) {
                                "تم حفظ موافقتك على الأحكام والشروط بنجاح"
                            } else {
                                "Your agreement to the Terms & Conditions is saved"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (13 * textScale).sp),
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Unsigned state: clear prompt + Sign to Agree button (disappears on tap)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "بضغطك على الزر أدناه، فإنك تؤكد قراءتك وموافقتك على بنود وصفة استخدام دواك."
                            } else {
                                "By tapping below, you confirm that you have read and agree to Dawak's Terms & Conditions."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (13 * textScale).sp,
                                lineHeight = (20 * textScale).sp
                            ),
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )

                        RoyalGradientButton(
                            onClick = onSignAndApprove,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("sign_and_approve_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Draw,
                                contentDescription = null,
                                tint = DawakWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.prescriptionSignButton,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = (16 * textScale).sp),
                                fontWeight = FontWeight.Bold,
                                color = DawakWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight 4D parallax overlay with slow-floating capsules and Rx emblems.
 * Designed for zero allocations inside draw pass, automatic pause when backgrounded,
 * and reduced particle density on low-end devices.
 */
@Composable
private fun TermsLight4DParallaxLayer(
    isDark: Boolean,
    animate: Boolean,
    scrollParallaxPx: Float,
    modifier: Modifier = Modifier
) {
    val isLowEndDevice = remember { Runtime.getRuntime().availableProcessors() <= 4 }
    val density = LocalDensity.current

    val driftPhase: Float = if (animate) {
        val infinite = rememberInfiniteTransition(label = "terms4DDrift")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "terms4DPhase"
        )
        value
    } else {
        0f
    }

    val rxColor = remember(isDark) {
        if (isDark) Color(0xFF60A5FA).copy(alpha = 0.085f) else Color(0xFF1D4ED8).copy(alpha = 0.075f)
    }
    val capsuleBlue = remember(isDark) {
        if (isDark) Color(0xFF38BDF8).copy(alpha = 0.09f) else Color(0xFF2563EB).copy(alpha = 0.07f)
    }
    val capsuleMint = remember(isDark) {
        if (isDark) Color(0xFF34D399).copy(alpha = 0.08f) else Color(0xFF059669).copy(alpha = 0.065f)
    }

    // Pre-allocated Paint object so Canvas never allocates during draw
    val rxPaint = remember(rxColor, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rxColor.toArgb()
            textSize = with(density) { 28.dp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val capW = 38.dp.toPx()
        val capH = 15.dp.toPx()
        val capRadius = CornerRadius(capH / 2f, capH / 2f)

        // Capsule 1 (near depth)
        val c1X = w * 0.10f + sin(driftPhase) * 14.dp.toPx()
        val c1Y = ((h * 0.18f - scrollParallaxPx * 0.18f) % h + h) % h + cos(driftPhase * 0.7f) * 8.dp.toPx()
        rotate(degrees = -22f + sin(driftPhase) * 5f, pivot = Offset(c1X + capW / 2f, c1Y + capH / 2f)) {
            drawRoundRect(
                color = capsuleBlue,
                topLeft = Offset(c1X, c1Y),
                size = Size(capW, capH),
                cornerRadius = capRadius
            )
            drawRoundRect(
                color = capsuleBlue.copy(alpha = capsuleBlue.alpha * 1.35f),
                topLeft = Offset(c1X, c1Y),
                size = Size(capW * 0.5f, capH),
                cornerRadius = capRadius
            )
        }

        // Capsule 2 (mid depth)
        val c2X = w * 0.80f + cos(driftPhase * 0.9f) * 12.dp.toPx()
        val c2Y = ((h * 0.62f - scrollParallaxPx * 0.12f) % h + h) % h + sin(driftPhase) * 10.dp.toPx()
        rotate(degrees = 28f + cos(driftPhase) * 4f, pivot = Offset(c2X + capW / 2f, c2Y + capH / 2f)) {
            drawRoundRect(
                color = capsuleMint,
                topLeft = Offset(c2X, c2Y),
                size = Size(capW * 1.1f, capH * 1.05f),
                cornerRadius = capRadius
            )
        }

        // Rx symbol 1 (gentle parallax)
        val rx1X = w * 0.78f + sin(driftPhase * 0.8f) * 10.dp.toPx()
        val rx1Y = ((h * 0.28f - scrollParallaxPx * 0.08f) % h + h) % h
        drawContext.canvas.nativeCanvas.drawText("Rx", rx1X, rx1Y, rxPaint)

        // Extra depth elements only on standard/high-end devices
        if (!isLowEndDevice) {
            val rx2X = w * 0.14f + cos(driftPhase * 0.6f) * 10.dp.toPx()
            val rx2Y = ((h * 0.76f - scrollParallaxPx * 0.14f) % h + h) % h
            drawContext.canvas.nativeCanvas.drawText("Rx", rx2X, rx2Y, rxPaint)

            val pillX = w * 0.52f + sin(driftPhase * 1.1f) * 12.dp.toPx()
            val pillY = ((h * 0.44f - scrollParallaxPx * 0.06f) % h + h) % h
            drawCircle(
                color = capsuleBlue,
                radius = 11.dp.toPx(),
                center = Offset(pillX, pillY)
            )
        }
    }
}

private fun toArabicNumbers(s: String): String {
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
