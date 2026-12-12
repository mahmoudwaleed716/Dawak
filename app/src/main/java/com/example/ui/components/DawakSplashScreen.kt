package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

/**
 * Full-screen branded launch overlay for Dawak | دواك:
 * - Blue gradient (#082B50 -> #1264A3) with interactive 4D pharmaceutical background
 * - Centered Dawak logo mark fading in smoothly
 * - Single-line "DAWAK | دواك" wordmark with thin vertical divider (no tagline, no spinner, no progress bar)
 * - Smooth fade-out into the Home page while floating objects drift outward
 */
@Composable
fun DawakSplashOverlay(
    isExiting: Boolean,
    interactionState: BackgroundInteractionState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val logoAlpha = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    val logoScale = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0.93f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val splashAlpha by animateFloatAsState(
        targetValue = if (isExiting) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 1 else 360,
            easing = FastOutSlowInEasing
        ),
        label = "dawakSplashFadeOut"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = splashAlpha }
            .testTag("dawak_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        DawakInteractiveBackground(
            enabled = true,
            preset = BackgroundPreset.SPLASH,
            isExiting = isExiting,
            interactionState = interactionState
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.dawak_icon_mark_transparent),
                contentDescription = "DAWAK | دواك",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(164.dp)
                    .testTag("dawak_splash_logo")
            )

            Spacer(modifier = Modifier.height(18.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {
                            contentDescription = "DAWAK | دواك"
                        }
                        .testTag("dawak_splash_wordmark")
                ) {
                    Text(
                        text = "DAWAK",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 3.5.sp,
                        color = DawakWhite,
                        maxLines = 1,
                        softWrap = false
                    )
                    Box(
                        modifier = Modifier
                            .width(1.2.dp)
                            .height(20.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFF5EE6D4).copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Text(
                        text = "دواك",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = DawakWhite,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
