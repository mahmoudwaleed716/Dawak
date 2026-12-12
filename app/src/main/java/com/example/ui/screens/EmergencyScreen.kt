package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.config.EmergencyConfig
import com.example.i18n.Strings
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.royalStaggeredEntrance
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyScreen(
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val emergencyList = remember { EmergencyConfig.EMERGENCY_NUMBERS }

    fun dialNumber(number: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            context.startActivity(intent)
        } catch (_: Exception) {
            onShowMessage(
                if (language == AppLanguage.AR) "تعذر فتح تطبيق الاتصال" else "Unable to open phone dialer"
            )
        }
    }

    fun copyNumber(number: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Emergency Number", number)
            clipboard.setPrimaryClip(clip)
            onShowMessage(if (language == AppLanguage.AR) "تم نسخ الرقم" else "Number copied")
        } catch (_: Exception) {
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
                        titleContentColor = dawakHeadingColor(isDark),
                        navigationIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBack()
                            },
                            modifier = Modifier.testTag("emergency_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.cancel
                            )
                        }
                    },
                    title = {
                        Text(
                            text = strings.emergencyNumbersTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                RoyalSectionDivider()
            }
        }
    ) { innerPadding ->
        val listState = rememberLazyListState()
        ObserveScrollForBackgroundPerf(
            isScrollInProgress = listState.isScrollInProgress,
            scrollIndex = listState.firstVisibleItemIndex,
            scrollOffsetPx = listState.firstVisibleItemScrollOffset
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Warning Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.18f else 0.10f),
                    border = BorderStroke(1.2.dp, StatusError.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_warning_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StatusError.copy(alpha = 0.22f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = StatusError,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "في حالة الخطر على الحياة اتصل بالإسعاف فورًا."
                            } else {
                                "In a life-threatening emergency, call the ambulance immediately."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color(0xFFFFB4BE) else Color(0xFF9F1D35),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Emergency Cards (loaded strictly from EmergencyConfig)
            itemsIndexed(emergencyList, key = { _, item -> item.id }) { index, item ->
                val cardTitle = if (language == AppLanguage.AR) item.titleAr else item.titleEn
                val cardDesc = if (language == AppLanguage.AR) item.descAr else item.descEn

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.97f else 1f,
                    animationSpec = spring(stiffness = 500f),
                    label = "emergencyCardScale_${item.id}"
                )

                val cardShape = RoundedCornerShape(20.dp)
                val cardBg = if (isDark) DawakDarkNavy.copy(alpha = 0.80f) else DawakTokens.LightGlassTop
                val borderColor = if (isDark) {
                    item.accentColor.copy(alpha = 0.42f)
                } else {
                    item.accentColor.copy(alpha = 0.30f)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .royalStaggeredEntrance(index)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .shadow(
                            elevation = if (isDark) 6.dp else 10.dp,
                            shape = cardShape,
                            clip = false,
                            ambientColor = if (isDark) Color.Black.copy(alpha = 0.35f) else DawakBrightBlue.copy(alpha = 0.14f),
                            spotColor = if (isDark) Color.Black.copy(alpha = 0.40f) else DawakBrightBlue.copy(alpha = 0.14f)
                        )
                        .clip(cardShape)
                        .background(cardBg)
                        .border(
                            width = 1.2.dp,
                            color = borderColor,
                            shape = cardShape
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { dialNumber(item.number) }
                        .padding(16.dp)
                        .testTag("emergency_card_${item.number}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Circular colored icon
                        Surface(
                            shape = CircleShape,
                            color = item.accentColor.copy(alpha = if (isDark) 0.25f else 0.13f),
                            border = BorderStroke(1.dp, item.accentColor.copy(alpha = 0.50f)),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.iconVector,
                                    contentDescription = cardTitle,
                                    tint = item.accentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Title, optional crisp 1-line desc, and LTR Western digits number
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = cardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (cardDesc.isNotBlank()) {
                                Text(
                                    text = cardDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakSecondaryTextColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = item.number,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = item.accentColor,
                                    maxLines = 1
                                )
                            }
                        }

                        // Action Buttons: Copy & Green Call (>=48dp accessible touch target)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, item.accentColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 78.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { copyNumber(item.number) }
                                    .testTag("emergency_copy_${item.number}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        tint = item.accentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(5.dp))
                                    Text(
                                        text = if (language == AppLanguage.AR) "نسخ" else "Copy",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = item.accentColor
                                    )
                                }
                            }

                            // Green Call CTA
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 78.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF10B981), Color(0xFF059669))
                                        )
                                    )
                                    .clickable { dialNumber(item.number) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("emergency_call_${item.number}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Phone,
                                        contentDescription = null,
                                        tint = DawakWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(5.dp))
                                    Text(
                                        text = if (language == AppLanguage.AR) "اتصال" else "Call",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = DawakWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Note
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (language == AppLanguage.AR) {
                        "دواك ليس خدمة طوارئ. في الطوارئ اتصل بالأرقام أعلاه مباشرة."
                    } else {
                        "Dawak is not an emergency service. In an emergency, call the numbers above directly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
