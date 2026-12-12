package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.preferences.ChatAppearancePref
import com.example.i18n.Strings
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.ChatMediaUtils
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ChatWallpaperPreset(val id: String) {
    ROYAL_MEDICAL(ChatAppearancePref.DEFAULT_WALLPAPER_ID),
    CAPSULES("capsule_drift"),
    BOTANICAL("botanical_care"),
    SAPPHIRE_WAVES("aurora_waves"),
    CRYSTAL_MESH("midnight_grid");

    fun label(strings: Strings): String = when (this) {
        ROYAL_MEDICAL -> strings.chatWallpaperRoyalMedical
        CAPSULES -> strings.chatWallpaperCapsules
        BOTANICAL -> strings.chatWallpaperBotanical
        SAPPHIRE_WAVES -> strings.chatWallpaperWaves
        CRYSTAL_MESH -> strings.chatWallpaperCrystal
    }

    companion object {
        fun fromId(id: String): ChatWallpaperPreset =
            entries.firstOrNull { it.id == id } ?: ROYAL_MEDICAL
    }
}

data class ChatBubblePalette(
    val sentStart: Color,
    val sentEnd: Color,
    val sentBorder: Color,
    val sentText: Color,
    val sentMeta: Color,
    val sentTickSent: Color,
    val sentTickRead: Color,
    val receivedBg: Color,
    val receivedBorder: Color,
    val receivedText: Color,
    val receivedMeta: Color,
    val accent: Color,
    val swatchSent: Color,
    val swatchReceived: Color
)

enum class ChatBubbleTheme(val id: String) {
    ROYAL_BLUE(ChatAppearancePref.DEFAULT_BUBBLE_THEME_ID),
    CLINICAL_TEAL("clinical_teal"),
    DEEP_INDIGO("deep_indigo"),
    EMERALD_CARE("emerald_care"),
    ROYAL_VIOLET("royal_violet");

    fun label(strings: Strings): String = when (this) {
        ROYAL_BLUE -> strings.chatThemeRoyalBlue
        CLINICAL_TEAL -> strings.chatThemeClinicalTeal
        DEEP_INDIGO -> strings.chatThemeDeepIndigo
        EMERALD_CARE -> strings.chatThemeEmeraldCare
        ROYAL_VIOLET -> strings.chatThemeRoyalViolet
    }

    fun resolve(isDark: Boolean): ChatBubblePalette = when (this) {
        ROYAL_BLUE -> if (isDark) {
            ChatBubblePalette(
                sentStart = Color(0xFF1D7AE0),
                sentEnd = Color(0xFF125BA8),
                sentBorder = Color(0xFF4CA5FF).copy(alpha = 0.34f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.80f),
                sentTickSent = DawakWhite.copy(alpha = 0.80f),
                sentTickRead = Color(0xFF7BF2EC),
                receivedBg = Color(0xFF102B48),
                receivedBorder = Color(0xFF285582).copy(alpha = 0.72f),
                receivedText = Color(0xFFF3F8FF),
                receivedMeta = Color(0xFFA9C5E2),
                accent = Color(0xFF4CA5FF),
                swatchSent = Color(0xFF1D7AE0),
                swatchReceived = Color(0xFF133354)
            )
        } else {
            ChatBubblePalette(
                sentStart = Color(0xFF2B8DF2),
                sentEnd = Color(0xFF196DD1),
                sentBorder = Color(0xFF1761BA).copy(alpha = 0.25f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.84f),
                sentTickSent = DawakWhite.copy(alpha = 0.84f),
                sentTickRead = Color(0xFFB5FAFF),
                receivedBg = Color(0xFFFFFFFF),
                receivedBorder = Color(0xFFBFD9F7),
                receivedText = Color(0xFF0A2242),
                receivedMeta = Color(0xFF4F6B8E),
                accent = Color(0xFF1D75D8),
                swatchSent = Color(0xFF2382E8),
                swatchReceived = Color(0xFFFFFFFF)
            )
        }

        CLINICAL_TEAL -> if (isDark) {
            ChatBubblePalette(
                sentStart = Color(0xFF158A83),
                sentEnd = Color(0xFF0D6661),
                sentBorder = Color(0xFF4CE0D5).copy(alpha = 0.32f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.82f),
                sentTickSent = DawakWhite.copy(alpha = 0.82f),
                sentTickRead = Color(0xFFA5FFF4),
                receivedBg = Color(0xFF102A34),
                receivedBorder = Color(0xFF235966).copy(alpha = 0.74f),
                receivedText = Color(0xFFF1FCFB),
                receivedMeta = Color(0xFFA3C9CE),
                accent = Color(0xFF3AD4C9),
                swatchSent = Color(0xFF13827B),
                swatchReceived = Color(0xFF13323D)
            )
        } else {
            ChatBubblePalette(
                sentStart = Color(0xFF149991),
                sentEnd = Color(0xFF0B7670),
                sentBorder = Color(0xFF09635E).copy(alpha = 0.25f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.85f),
                sentTickSent = DawakWhite.copy(alpha = 0.85f),
                sentTickRead = Color(0xFFC2FFF5),
                receivedBg = Color(0xFFFFFFFF),
                receivedBorder = Color(0xFFB7E3E0),
                receivedText = Color(0xFF0A2A29),
                receivedMeta = Color(0xFF476F6D),
                accent = Color(0xFF0E857E),
                swatchSent = Color(0xFF118E86),
                swatchReceived = Color(0xFFFFFFFF)
            )
        }

        DEEP_INDIGO -> if (isDark) {
            ChatBubblePalette(
                sentStart = Color(0xFF4E5EE0),
                sentEnd = Color(0xFF3645B8),
                sentBorder = Color(0xFF8B99FF).copy(alpha = 0.34f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.82f),
                sentTickSent = DawakWhite.copy(alpha = 0.82f),
                sentTickRead = Color(0xFF9DF5FF),
                receivedBg = Color(0xFF161F45),
                receivedBorder = Color(0xFF334380).copy(alpha = 0.76f),
                receivedText = Color(0xFFF4F6FF),
                receivedMeta = Color(0xFFB2BCE6),
                accent = Color(0xFF7D8DFF),
                swatchSent = Color(0xFF4959D6),
                swatchReceived = Color(0xFF1B254F)
            )
        } else {
            ChatBubblePalette(
                sentStart = Color(0xFF5364E6),
                sentEnd = Color(0xFF3949C4),
                sentBorder = Color(0xFF2F3DA8).copy(alpha = 0.25f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.85f),
                sentTickSent = DawakWhite.copy(alpha = 0.85f),
                sentTickRead = Color(0xFFC9FAFF),
                receivedBg = Color(0xFFFFFFFF),
                receivedBorder = Color(0xFFCAD2FA),
                receivedText = Color(0xFF141B44),
                receivedMeta = Color(0xFF525D8E),
                accent = Color(0xFF4555D4),
                swatchSent = Color(0xFF4B5CDB),
                swatchReceived = Color(0xFFFFFFFF)
            )
        }

        EMERALD_CARE -> if (isDark) {
            ChatBubblePalette(
                sentStart = Color(0xFF1B875A),
                sentEnd = Color(0xFF126342),
                sentBorder = Color(0xFF5CE0A8).copy(alpha = 0.32f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.82f),
                sentTickSent = DawakWhite.copy(alpha = 0.82f),
                sentTickRead = Color(0xFFA8FFD8),
                receivedBg = Color(0xFF102B22),
                receivedBorder = Color(0xFF265947).copy(alpha = 0.74f),
                receivedText = Color(0xFFF1FBF6),
                receivedMeta = Color(0xFFA6CEBC),
                accent = Color(0xFF44D196),
                swatchSent = Color(0xFF187C52),
                swatchReceived = Color(0xFF14342A)
            )
        } else {
            ChatBubblePalette(
                sentStart = Color(0xFF1D9662),
                sentEnd = Color(0xFF127248),
                sentBorder = Color(0xFF0E5E3B).copy(alpha = 0.25f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.85f),
                sentTickSent = DawakWhite.copy(alpha = 0.85f),
                sentTickRead = Color(0xFFC8FFE7),
                receivedBg = Color(0xFFFFFFFF),
                receivedBorder = Color(0xFFBBE6D2),
                receivedText = Color(0xFF0C2B1E),
                receivedMeta = Color(0xFF4A7260),
                accent = Color(0xFF168454),
                swatchSent = Color(0xFF198B5A),
                swatchReceived = Color(0xFFFFFFFF)
            )
        }

        ROYAL_VIOLET -> if (isDark) {
            ChatBubblePalette(
                sentStart = Color(0xFF7447CC),
                sentEnd = Color(0xFF5630A3),
                sentBorder = Color(0xFFB394FF).copy(alpha = 0.34f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.82f),
                sentTickSent = DawakWhite.copy(alpha = 0.82f),
                sentTickRead = Color(0xFF9DF5FF),
                receivedBg = Color(0xFF1E183D),
                receivedBorder = Color(0xFF413478).copy(alpha = 0.76f),
                receivedText = Color(0xFFF6F2FF),
                receivedMeta = Color(0xFFC0B5E3),
                accent = Color(0xFFA680FF),
                swatchSent = Color(0xFF6A3FBE),
                swatchReceived = Color(0xFF251E4A)
            )
        } else {
            ChatBubblePalette(
                sentStart = Color(0xFF7E4FD6),
                sentEnd = Color(0xFF5D33B0),
                sentBorder = Color(0xFF4C2894).copy(alpha = 0.25f),
                sentText = DawakWhite,
                sentMeta = DawakWhite.copy(alpha = 0.85f),
                sentTickSent = DawakWhite.copy(alpha = 0.85f),
                sentTickRead = Color(0xFFD5FAFF),
                receivedBg = Color(0xFFFFFFFF),
                receivedBorder = Color(0xFFD8C9F7),
                receivedText = Color(0xFF1F133D),
                receivedMeta = Color(0xFF64558A),
                accent = Color(0xFF6E41C4),
                swatchSent = Color(0xFF7244C7),
                swatchReceived = Color(0xFFFFFFFF)
            )
        }
    }

    companion object {
        fun fromId(id: String): ChatBubbleTheme =
            entries.firstOrNull { it.id == id } ?: ROYAL_BLUE
    }
}

val LocalChatBubbleTheme = staticCompositionLocalOf { ChatBubbleTheme.ROYAL_BLUE }

/**
 * Lightweight, smooth chat wallpaper renderer supporting 5 built-in Royal Blue medical/pharmacy
 * designs plus a user-selected compressed gallery image with a readability scrim.
 */
@Composable
fun ChatWallpaperBackground(
    appearance: ChatAppearancePref,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val customFile = remember(appearance.customWallpaperPath) {
        if (appearance.customWallpaperPath.isNotBlank()) File(appearance.customWallpaperPath) else null
    }
    val useCustomImage = appearance.wallpaperId == ChatAppearancePref.CUSTOM_WALLPAPER_ID &&
        customFile != null && customFile.exists()

    if (useCustomImage && customFile != null) {
        val context = LocalContext.current
        val request = remember(customFile.absolutePath, customFile.lastModified()) {
            ImageRequest.Builder(context)
                .data(customFile)
                .crossfade(180)
                .build()
        }
        Box(modifier = modifier.fillMaxSize()) {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    ChatPresetWallpaperCanvas(
                        preset = ChatWallpaperPreset.ROYAL_MEDICAL,
                        isDark = isDark,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
            // Subtle readability scrim so bubbles, date pills & timestamps stay clear over any photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF041022).copy(alpha = 0.42f),
                                    Color(0xFF06162C).copy(alpha = 0.34f),
                                    Color(0xFF041022).copy(alpha = 0.46f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFF2F8FF).copy(alpha = 0.24f),
                                    Color(0xFFEAF4FF).copy(alpha = 0.16f),
                                    Color(0xFFF2F8FF).copy(alpha = 0.28f)
                                )
                            )
                        }
                    )
            )
        }
    } else {
        ChatPresetWallpaperCanvas(
            preset = ChatWallpaperPreset.fromId(appearance.wallpaperId),
            isDark = isDark,
            modifier = modifier.fillMaxSize()
        )
    }
}

@Composable
fun ChatPresetWallpaperCanvas(
    preset: ChatWallpaperPreset,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isThumbnail: Boolean = false
) {
    Canvas(modifier = modifier) {
        when (preset) {
            ChatWallpaperPreset.ROYAL_MEDICAL -> drawRoyalMedicalWallpaper(isDark, isThumbnail)
            ChatWallpaperPreset.CAPSULES -> drawCapsulesWallpaper(isDark, isThumbnail)
            ChatWallpaperPreset.BOTANICAL -> drawBotanicalWallpaper(isDark, isThumbnail)
            ChatWallpaperPreset.SAPPHIRE_WAVES -> drawSapphireWavesWallpaper(isDark, isThumbnail)
            ChatWallpaperPreset.CRYSTAL_MESH -> drawCrystalMeshWallpaper(isDark, isThumbnail)
        }
    }
}

private fun DrawScope.drawRoyalMedicalWallpaper(isDark: Boolean, isThumbnail: Boolean) {
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF051329), Color(0xFF092140), Color(0xFF06152B))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFEAF4FF), Color(0xFFF6FAFF), Color(0xFFE4F0FF))
        )
    }
    drawRect(brush = bgBrush)

    // Soft atmospheric radial glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (isDark) Color(0xFF2882E0) else Color(0xFF6CB5FF)).copy(alpha = if (isDark) 0.14f else 0.16f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.82f, size.height * 0.18f),
            radius = size.maxDimension * 0.55f
        ),
        radius = size.maxDimension * 0.55f,
        center = Offset(size.width * 0.82f, size.height * 0.18f)
    )

    val step = if (isThumbnail) 24.dp.toPx() else 52.dp.toPx()
    val crossHalf = if (isThumbnail) 3.2.dp.toPx() else 5.5.dp.toPx()
    val strokeW = if (isThumbnail) 1.0.dp.toPx() else 1.4.dp.toPx()
    val crossColor = if (isDark) Color(0xFF70BAFF).copy(alpha = 0.085f) else Color(0xFF1F74D6).copy(alpha = 0.09f)
    val dotColor = if (isDark) Color(0xFF56E0E8).copy(alpha = 0.07f) else Color(0xFF1A8CA6).copy(alpha = 0.075f)

    var row = 0
    var y = step * 0.5f
    while (y < size.height + step) {
        var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
        while (x < size.width + step) {
            drawLine(
                color = crossColor,
                start = Offset(x - crossHalf, y),
                end = Offset(x + crossHalf, y),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = crossColor,
                start = Offset(x, y - crossHalf),
                end = Offset(x, y + crossHalf),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = dotColor,
                radius = strokeW * 1.15f,
                center = Offset(x + step * 0.45f, y + step * 0.35f)
            )
            x += step
        }
        y += step * 0.92f
        row++
    }
}

private fun DrawScope.drawCapsulesWallpaper(isDark: Boolean, isThumbnail: Boolean) {
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF061630), Color(0xFF0B274C), Color(0xFF061A36)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFE3F1FF), Color(0xFFF1F8FF), Color(0xFFDBEBFD)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    }
    drawRect(brush = bgBrush)

    val step = if (isThumbnail) 30.dp.toPx() else 74.dp.toPx()
    val strokeW = if (isThumbnail) 1.0.dp.toPx() else 1.5.dp.toPx()
    val capW = if (isThumbnail) 10.dp.toPx() else 20.dp.toPx()
    val capH = if (isThumbnail) 5.dp.toPx() else 9.5.dp.toPx()
    val outlineColor = if (isDark) Color(0xFF7BC4FF).copy(alpha = 0.10f) else Color(0xFF1A6FD1).copy(alpha = 0.11f)
    val fillTint = if (isDark) Color(0xFF42B8E8).copy(alpha = 0.055f) else Color(0xFF2882E0).copy(alpha = 0.055f)

    var row = 0
    var y = step * 0.45f
    while (y < size.height + step) {
        var col = 0
        var x = if (row % 2 == 0) step * 0.35f else step * 0.85f
        while (x < size.width + step) {
            val isTablet = (row + col) % 3 == 1
            if (isTablet) {
                val r = capH * 0.65f
                drawCircle(color = fillTint, radius = r, center = Offset(x, y))
                drawCircle(color = outlineColor, radius = r, center = Offset(x, y), style = Stroke(strokeW))
                drawLine(
                    color = outlineColor,
                    start = Offset(x - r * 0.62f, y - r * 0.35f),
                    end = Offset(x + r * 0.62f, y + r * 0.35f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            } else {
                val angle = if ((row + col) % 2 == 0) -32f else 28f
                rotate(degrees = angle, pivot = Offset(x, y)) {
                    val topLeft = Offset(x - capW / 2f, y - capH / 2f)
                    val corner = CornerRadius(capH / 2f, capH / 2f)
                    drawRoundRect(
                        color = fillTint,
                        topLeft = topLeft,
                        size = Size(capW / 2f, capH),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = topLeft,
                        size = Size(capW, capH),
                        cornerRadius = corner,
                        style = Stroke(strokeW)
                    )
                    drawLine(
                        color = outlineColor,
                        start = Offset(x, y - capH / 2f),
                        end = Offset(x, y + capH / 2f),
                        strokeWidth = strokeW
                    )
                }
            }
            x += step
            col++
        }
        y += step * 0.88f
        row++
    }
}

private fun DrawScope.drawBotanicalWallpaper(isDark: Boolean, isThumbnail: Boolean) {
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF061B2C), Color(0xFF092A3D), Color(0xFF061929))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFE5F7F7), Color(0xFFF3FAFD), Color(0xFFE4F2FC))
        )
    }
    drawRect(brush = bgBrush)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (isDark) Color(0xFF1EC4B6) else Color(0xFF39C4B8)).copy(alpha = if (isDark) 0.12f else 0.14f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.20f, size.height * 0.80f),
            radius = size.maxDimension * 0.6f
        ),
        radius = size.maxDimension * 0.6f,
        center = Offset(size.width * 0.20f, size.height * 0.80f)
    )

    val step = if (isThumbnail) 30.dp.toPx() else 76.dp.toPx()
    val leafLen = if (isThumbnail) 11.dp.toPx() else 23.dp.toPx()
    val leafWide = leafLen * 0.44f
    val strokeW = if (isThumbnail) 1.0.dp.toPx() else 1.4.dp.toPx()
    val leafStroke = if (isDark) Color(0xFF66E2D8).copy(alpha = 0.10f) else Color(0xFF108588).copy(alpha = 0.11f)
    val leafFill = if (isDark) Color(0xFF34B8B0).copy(alpha = 0.05f) else Color(0xFF1DA8A0).copy(alpha = 0.055f)

    var row = 0
    var y = step * 0.4f
    while (y < size.height + step) {
        var col = 0
        var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
        while (x < size.width + step) {
            val angle = if ((row + col) % 2 == 0) -38f else 34f
            rotate(degrees = angle, pivot = Offset(x, y)) {
                val path = Path().apply {
                    moveTo(x - leafLen / 2f, y)
                    quadraticTo(x, y - leafWide, x + leafLen / 2f, y)
                    quadraticTo(x, y + leafWide, x - leafLen / 2f, y)
                    close()
                }
                drawPath(path = path, color = leafFill)
                drawPath(path = path, color = leafStroke, style = Stroke(strokeW))
                drawLine(
                    color = leafStroke,
                    start = Offset(x - leafLen * 0.36f, y),
                    end = Offset(x + leafLen * 0.34f, y),
                    strokeWidth = strokeW * 0.85f,
                    cap = StrokeCap.Round
                )
            }
            x += step
            col++
        }
        y += step * 0.9f
        row++
    }
}

private fun DrawScope.drawSapphireWavesWallpaper(isDark: Boolean, isThumbnail: Boolean) {
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF041126), Color(0xFF0A2650), Color(0xFF061630))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFE0EEFF), Color(0xFFF3F8FF), Color(0xFFDCEBFF))
        )
    }
    drawRect(brush = bgBrush)

    val waveCount = if (isThumbnail) 4 else 6
    val strokeW = if (isThumbnail) 1.2.dp.toPx() else 1.8.dp.toPx()
    for (i in 0 until waveCount) {
        val frac = (i + 0.6f) / (waveCount + 0.5f)
        val baseY = size.height * frac
        val amp = size.height * (if (isThumbnail) 0.065f else 0.036f) * (if (i % 2 == 0) 1f else -0.85f)
        val wavePath = Path().apply {
            moveTo(-12f, baseY)
            val segments = 24
            for (s in 1..segments) {
                val t = s.toFloat() / segments
                val px = t * (size.width + 24f) - 12f
                val py = baseY + sin((t * 2.1f + i * 0.38f) * PI).toFloat() * amp
                lineTo(px, py)
            }
        }
        val fillPath = Path().apply {
            addPath(wavePath)
            lineTo(size.width + 12f, size.height + 12f)
            lineTo(-12f, size.height + 12f)
            close()
        }
        val fillColor = if (isDark) {
            if (i % 2 == 0) Color(0xFF1F7CE0).copy(alpha = 0.065f) else Color(0xFF28B9D6).copy(alpha = 0.048f)
        } else {
            if (i % 2 == 0) Color(0xFF2684E8).copy(alpha = 0.055f) else Color(0xFF1DA6C4).copy(alpha = 0.045f)
        }
        val lineColor = if (isDark) {
            if (i % 2 == 0) Color(0xFF6AB8FF).copy(alpha = 0.14f) else Color(0xFF56DCE8).copy(alpha = 0.11f)
        } else {
            if (i % 2 == 0) Color(0xFF2077DB).copy(alpha = 0.13f) else Color(0xFF1898B8).copy(alpha = 0.11f)
        }
        drawPath(path = fillPath, color = fillColor)
        drawPath(path = wavePath, color = lineColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCrystalMeshWallpaper(isDark: Boolean, isThumbnail: Boolean) {
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF07112B), Color(0xFF0D1E47), Color(0xFF081430)),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFE7EEFF), Color(0xFFF5F8FF), Color(0xFFE3ECFF)),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
    }
    drawRect(brush = bgBrush)

    val hexR = if (isThumbnail) 13.dp.toPx() else 30.dp.toPx()
    val dx = hexR * 1.75f
    val dy = hexR * 1.52f
    val strokeW = if (isThumbnail) 0.9.dp.toPx() else 1.25.dp.toPx()
    val hexStroke = if (isDark) Color(0xFF7D9BFF).copy(alpha = 0.105f) else Color(0xFF3554C8).copy(alpha = 0.095f)
    val nodeColor = if (isDark) Color(0xFF63D4FF).copy(alpha = 0.15f) else Color(0xFF2B6CE0).copy(alpha = 0.14f)

    var row = 0
    var cy = hexR * 0.6f
    while (cy < size.height + hexR) {
        var col = 0
        var cx = if (row % 2 == 0) hexR * 0.8f else hexR * 0.8f + dx * 0.5f
        while (cx < size.width + hexR) {
            // Draw every other hexagon lightly for an airy molecular lattice look
            if ((row + col) % 2 == 0) {
                val hexPath = Path()
                for (v in 0 until 6) {
                    val rad = ((60 * v - 30) * PI / 180.0)
                    val px = cx + (hexR * 0.78f * cos(rad)).toFloat()
                    val py = cy + (hexR * 0.78f * sin(rad)).toFloat()
                    if (v == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                }
                hexPath.close()
                drawPath(path = hexPath, color = hexStroke, style = Stroke(strokeW))
                drawCircle(
                    color = nodeColor,
                    radius = strokeW * 1.6f,
                    center = Offset(cx, cy - hexR * 0.78f)
                )
            }
            cx += dx
            col++
        }
        cy += dy
        row++
    }
}

/**
 * Interactive bottom sheet letting each user personalize their chat wallpaper (5 built-in Royal
 * Blue pharmacy designs + compressed gallery photo) and bubble color theme (5 high-contrast themes)
 * with an instant live mini-chat preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatPersonalizationBottomSheet(
    appearance: ChatAppearancePref,
    accountKey: String,
    strings: Strings,
    onSelectWallpaperPreset: (String) -> Unit,
    onSelectCustomWallpaper: (String) -> Unit,
    onSelectBubbleTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeTheme = remember(appearance.bubbleThemeId) { ChatBubbleTheme.fromId(appearance.bubbleThemeId) }
    val activePalette = activeTheme.resolve(isDark)
    var isCompressingGallery by remember { mutableStateOf(false) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isCompressingGallery = true
        scope.launch {
            val result = ChatMediaUtils.compressChatWallpaperToFile(
                context = context,
                sourceUri = uri,
                userKey = accountKey
            )
            isCompressingGallery = false
            result.fold(
                onSuccess = { savedFile ->
                    onSelectCustomWallpaper(savedFile.absolutePath)
                    Toast.makeText(context, strings.chatWallpaperUpdatedToast, Toast.LENGTH_SHORT).show()
                },
                onFailure = {
                    Toast.makeText(context, strings.chatWallpaperErrorToast, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF0A1D36) else Color(0xFFF8FBFF),
        contentColor = dawakHeadingColor(isDark),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = activePalette.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = null,
                            tint = activePalette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = strings.chatPersonalizeTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_personalize_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.close,
                        tint = dawakSecondaryTextColor(isDark)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live mini-chat preview
            ChatAppearancePreviewCard(
                appearance = appearance,
                palette = activePalette,
                strings = strings,
                isCompressingGallery = isCompressingGallery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Section 1: Wallpapers (5 built-in + Choose from gallery)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Wallpaper,
                    contentDescription = null,
                    tint = activePalette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.chatWallpaperSectionTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakHeadingColor(isDark)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val isCustomSelected = appearance.wallpaperId == ChatAppearancePref.CUSTOM_WALLPAPER_ID &&
                appearance.customWallpaperPath.isNotBlank() &&
                File(appearance.customWallpaperPath).exists()

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_wallpaper_picker_row")
            ) {
                items(ChatWallpaperPreset.entries, key = { it.id }) { preset ->
                    val isSelected = !isCustomSelected && appearance.wallpaperId == preset.id
                    WallpaperPresetTile(
                        preset = preset,
                        label = preset.label(strings),
                        isSelected = isSelected,
                        accentColor = activePalette.accent,
                        isDark = isDark,
                        onClick = { onSelectWallpaperPreset(preset.id) }
                    )
                }

                item(key = "gallery_picker_tile") {
                    GalleryWallpaperTile(
                        customPath = appearance.customWallpaperPath,
                        isSelected = isCustomSelected,
                        isLoading = isCompressingGallery,
                        label = strings.chatChooseFromGallery,
                        accentColor = activePalette.accent,
                        isDark = isDark,
                        onClick = {
                            if (!isCompressingGallery) {
                                galleryPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 2: Bubble color themes (5 high-contrast options)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = activePalette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.chatBubbleThemeSectionTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakHeadingColor(isDark)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_bubble_theme_picker_row")
            ) {
                items(ChatBubbleTheme.entries, key = { it.id }) { theme ->
                    val palette = theme.resolve(isDark)
                    val isSelected = activeTheme == theme
                    BubbleThemeSwatchCard(
                        theme = theme,
                        palette = palette,
                        label = theme.label(strings),
                        isSelected = isSelected,
                        isDark = isDark,
                        onClick = { onSelectBubbleTheme(theme.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatAppearancePreviewCard(
    appearance: ChatAppearancePref,
    palette: ChatBubblePalette,
    strings: Strings,
    isCompressingGallery: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) palette.accent.copy(alpha = 0.32f) else Color(0xFFBBD4F5)
        ),
        shadowElevation = if (isDark) 0.dp else 3.dp,
        modifier = modifier.height(152.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ChatWallpaperBackground(appearance = appearance, modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Sample received bubble (start side)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    val receivedShape = if (isRtl) {
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp)
                    } else {
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 5.dp, bottomEnd = 18.dp)
                    }
                    Surface(
                        shape = receivedShape,
                        color = palette.receivedBg,
                        border = BorderStroke(1.dp, palette.receivedBorder),
                        shadowElevation = if (isDark) 1.dp else 2.dp,
                        modifier = Modifier.widthIn(max = 240.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = strings.chatPreviewReceivedSample,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = palette.receivedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "10:24",
                                fontSize = 10.sp,
                                color = palette.receivedMeta,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }

                // Sample sent bubble (end side)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    val sentShape = if (isRtl) {
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 5.dp, bottomEnd = 18.dp)
                    } else {
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp)
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .clip(sentShape)
                            .background(Brush.linearGradient(listOf(palette.sentStart, palette.sentEnd)))
                            .border(1.dp, palette.sentBorder, sentShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(
                                text = strings.chatPreviewSentSample,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = palette.sentText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.align(Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "10:25",
                                    fontSize = 10.sp,
                                    color = palette.sentMeta
                                )
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = null,
                                    tint = palette.sentTickRead,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isCompressingGallery) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A1D36).copy(alpha = 0.90f))
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DawakWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.chatCompressingWallpaper,
                            fontSize = 12.5.sp,
                            color = DawakWhite,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperPresetTile(
    preset: ChatWallpaperPreset,
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        isSelected -> accentColor
        isDark -> DawakWhite.copy(alpha = 0.16f)
        else -> Color(0xFFC5DAF5)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("chat_wallpaper_preset_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .size(width = 86.dp, height = 106.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            ChatPresetWallpaperCanvas(
                preset = preset,
                isDark = isDark,
                isThumbnail = true,
                modifier = Modifier.fillMaxSize()
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .border(1.5.dp, DawakWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) accentColor else dawakSecondaryTextColor(isDark),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GalleryWallpaperTile(
    customPath: String,
    isSelected: Boolean,
    isLoading: Boolean,
    label: String,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val customFile = remember(customPath) {
        if (customPath.isNotBlank()) File(customPath).takeIf { it.exists() } else null
    }
    val borderColor = when {
        isSelected -> accentColor
        isDark -> accentColor.copy(alpha = 0.45f)
        else -> accentColor.copy(alpha = 0.55f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isLoading, onClick = onClick)
            .testTag("chat_wallpaper_gallery_button")
    ) {
        Box(
            modifier = Modifier
                .size(width = 86.dp, height = 106.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isDark) Color(0xFF102846) else Color(0xFFE7F2FF)
                )
                .border(
                    width = if (isSelected) 2.5.dp else 1.3.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (customFile != null) {
                val request = remember(customFile.absolutePath, customFile.lastModified()) {
                    ImageRequest.Builder(context)
                        .data(customFile)
                        .crossfade(120)
                        .build()
                }
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.26f))
                )
            }

            if (isLoading) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (customFile != null) Color.Black.copy(alpha = 0.50f) else accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = label,
                            tint = if (customFile != null) DawakWhite else accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isSelected && !isLoading) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .border(1.5.dp, DawakWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) accentColor else dawakSecondaryTextColor(isDark),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BubbleThemeSwatchCard(
    theme: ChatBubbleTheme,
    palette: ChatBubblePalette,
    label: String,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = when {
        isSelected && isDark -> palette.accent.copy(alpha = 0.16f)
        isSelected && !isDark -> palette.accent.copy(alpha = 0.10f)
        isDark -> Color(0xFF102542)
        else -> Color(0xFFFFFFFF)
    }
    val borderColor = when {
        isSelected -> palette.accent
        isDark -> DawakWhite.copy(alpha = 0.14f)
        else -> Color(0xFFCDE0F7)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .widthIn(min = 96.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("chat_bubble_theme_${theme.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Overlapping Sent + Received color preview circles
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.swatchReceived)
                        .border(1.5.dp, palette.receivedBorder, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = (-2).dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(palette.sentStart, palette.sentEnd)))
                        .border(2.dp, if (isDark) Color(0xFF0A1D36) else DawakWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = DawakWhite,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) palette.accent else dawakHeadingColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
