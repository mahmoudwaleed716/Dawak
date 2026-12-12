package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.Strings
import com.example.ui.theme.*

data class LeafletSectionData(
    val title: String,
    val body: String,
    val icon: ImageVector? = null
)

@Composable
fun LeafletPage(
    title: String,
    tagline: String,
    lastUpdated: String,
    sections: List<LeafletSectionData>,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val scale = if (seniorMode) 1.25f else 1f
    val scrollState = rememberScrollState()

    val progress = remember {
        derivedStateOf {
            if (scrollState.maxValue > 0) {
                (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
            } else 1f
        }
    }.value

    var expandedIndices by remember {
        mutableStateOf(setOf(0))
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Transparent root so the single shared DawakInteractiveBackground at root shines through cleanly.

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar with Back Button & Progress Capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                        .testTag("leaflet_back_button")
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
                        modifier = Modifier
                            .width(130.dp)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(55.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(DawakBrightBlue.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(DawakBrightBlue)
                                )
                            }
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(48.dp))
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header Capsule
                RoyalGlassCard(
                    cornerRadius = 28.dp,
                    isHighlighted = true,
                    accentColor = DawakBrightBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = DawakBrightBlue.copy(alpha = 0.15f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = DawakBrightBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Text(
                            text = "دواك | DAWAK",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = DawakBrightBlue,
                            letterSpacing = 1.2.sp
                        )

                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = (22 * scale).sp),
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AccentGold.copy(alpha = if (isDark) 0.2f else 0.15f),
                            border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = tagline,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = (12 * scale).sp),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) AccentGold else AccentGoldDeep,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Text(
                            text = lastUpdated,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (11 * scale).sp),
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Sections Connected by Vertical Line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(2.dp)
                            .align(Alignment.CenterStart)
                            .padding(start = 15.dp)
                            .background(DawakBrightBlue.copy(alpha = 0.3f))
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        sections.forEachIndexed { index, section ->
                            val isExpanded = index in expandedIndices
                            val badgeNumber = (index + 1).toString().let {
                                if (language == AppLanguage.AR) toArabicNumbers(it) else it
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isExpanded) DawakBrightBlue else dawakSecondaryTextColor(isDark).copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .padding(top = 12.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = badgeNumber,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DawakWhite
                                        )
                                    }
                                }

                                RoyalGlassCard(
                                    cornerRadius = 20.dp,
                                    isHighlighted = isExpanded,
                                    accentColor = if (isExpanded) DawakBrightBlue else AccentPurpleTop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            expandedIndices = if (isExpanded) {
                                                expandedIndices - index
                                            } else {
                                                expandedIndices + index
                                            }
                                        }
                                        .testTag("leaflet_section_$index")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = section.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = (16 * scale).sp),
                                                fontWeight = FontWeight.Bold,
                                                color = dawakHeadingColor(isDark),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                contentDescription = null,
                                                tint = DawakBrightBlue
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically()
                                        ) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                HorizontalDivider(
                                                    color = dawakSecondaryTextColor(isDark).copy(alpha = 0.2f),
                                                    thickness = 0.5.dp
                                                )
                                                Text(
                                                    text = section.body,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (14 * scale).sp, lineHeight = (22 * scale).sp),
                                                    color = dawakBodyColor(isDark)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                RoyalGradientButton(
                    onClick = onBack,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leaflet_got_it_button")
                ) {
                    Text(
                        text = strings.gotItAction,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = (16 * scale).sp),
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

private fun toArabicNumbers(s: String): String {
    val arabicDigits = arrayOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩")
    val sb = StringBuilder()
    for (ch in s) {
        if (ch in '0'..'9') {
            sb.append(arabicDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}
