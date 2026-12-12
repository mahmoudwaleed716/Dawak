package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.Strings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlin.math.max

@Composable
fun ProfilePhotoCropDialog(
    sourceBitmap: Bitmap,
    isSaving: Boolean,
    strings: Strings,
    onConfirmCrop: (offsetX: Float, offsetY: Float, zoom: Float, viewportSizePx: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val viewportDp = 240.dp
    val viewportPx = with(density) { viewportDp.toPx() }
    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    var zoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceBitmap) { mutableFloatStateOf(0f) }

    val imgW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
    val imgH = sourceBitmap.height.toFloat().coerceAtLeast(1f)
    val baseScale = max(viewportPx / imgW, viewportPx / imgH)

    fun clampOffsets(rawX: Float, rawY: Float, targetZoom: Float): Pair<Float, Float> {
        val totalScale = baseScale * targetZoom.coerceIn(1f, 4f)
        val maxX = max(0f, (imgW * totalScale - viewportPx) / 2f)
        val maxY = max(0f, (imgH * totalScale - viewportPx) / 2f)
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(DawakTokens.RadiusDialog)
        Box(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (isDark) listOf(Color(0xFF0B3566), DawakDeepestNavy)
                        else listOf(DawakWhite, Color(0xFFF3F9FF))
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) DawakSkyBlue.copy(alpha = 0.25f) else DawakPrimaryBlue.copy(alpha = 0.2f),
                    shape = shape
                )
                .testTag("profile_photo_crop_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon3DBadge(
                        icon = Icons.Filled.Crop,
                        topColor = AccentCyan,
                        bottomColor = DawakPrimaryBlue,
                        size = 38.dp,
                        iconSize = 19.dp,
                        cornerRadius = 11.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.adjustPhotoTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        Text(
                            text = strings.adjustPhotoHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }

                // Circular interactive crop viewport
                Box(
                    modifier = Modifier
                        .size(viewportDp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF04142B))
                        .pointerInput(sourceBitmap) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                val (clampedX, clampedY) = clampOffsets(
                                    offsetX + pan.x,
                                    offsetY + pan.y,
                                    nextZoom
                                )
                                zoom = nextZoom
                                offsetX = clampedX
                                offsetY = clampedY
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = strings.adjustPhotoTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(viewportDp)
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )

                    // Circular spotlight mask & clean guide ring
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    ) {
                        drawRect(color = Color.Black.copy(alpha = 0.56f))
                        drawCircle(
                            color = Color.Transparent,
                            radius = size.minDimension / 2f - 4.dp.toPx(),
                            blendMode = BlendMode.Clear
                        )
                        drawCircle(
                            color = AccentCyan.copy(alpha = 0.9f),
                            radius = size.minDimension / 2f - 4.dp.toPx(),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // Zoom Slider + Reset
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = strings.zoomLabel,
                        tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = zoom,
                        onValueChange = { next ->
                            val (cx, cy) = clampOffsets(offsetX, offsetY, next)
                            zoom = next
                            offsetX = cx
                            offsetY = cy
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = DawakBrightBlue,
                            activeTrackColor = AccentCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crop_zoom_slider")
                    )
                    TextButton(
                        onClick = {
                            zoom = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("crop_reset_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.resetCropAction, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDark) DawakSkyBlue.copy(alpha = 0.4f) else DawakPrimaryBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("crop_cancel_button")
                    ) {
                        Text(strings.cancel, fontWeight = FontWeight.SemiBold)
                    }

                    RoyalGradientButton(
                        onClick = { onConfirmCrop(offsetX, offsetY, zoom, viewportPx) },
                        enabled = !isSaving,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("crop_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = DawakWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = strings.savePhotoAction,
                            color = DawakWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
