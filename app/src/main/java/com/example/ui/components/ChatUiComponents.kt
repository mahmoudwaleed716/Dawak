package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.chat.ChatDisplayItem
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatReplyReference
import com.example.data.prescriptions.PrescriptionStatus
import com.example.data.promotions.PromotionsRepository
import com.example.i18n.Strings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.io.File

private val ChatIncomingDarkSurface = Color(0xFF12304F)
private val ChatBgDarkTop = Color(0xFF06192E)
private val ChatBgDarkBottom = Color(0xFF09213B)
private val ChatBgLightTop = Color(0xFFF0F6FD)
private val ChatBgLightBottom = Color(0xFFE5F0FC)

/**
 * Calm Royal Medical Blue chat background with an ultra-subtle (< 5% opacity) static pattern.
 * Replaces animated 4D particles behind chat messages for crisp readability and 60fps scrolling.
 */
@Composable
fun ChatCalmBackground(
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val gradientColors = if (isDark) {
        listOf(ChatBgDarkTop, ChatBgDarkBottom)
    } else {
        listOf(ChatBgLightTop, ChatBgLightBottom)
    }
    val patternColor = if (isDark) {
        DawakSkyBlue.copy(alpha = 0.045f)
    } else {
        DawakPrimaryBlue.copy(alpha = 0.042f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 42.dp.toPx()
            val crossArm = 4.dp.toPx()
            val stroke = 1.2.dp.toPx()
            val dotRadius = 1.6.dp.toPx()
            val cols = (size.width / spacing).toInt() + 2
            val rows = (size.height / spacing).toInt() + 2
            for (r in 0..rows) {
                for (c in 0..cols) {
                    val x = c * spacing + if (r % 2 == 1) spacing * 0.5f else 0f
                    val y = r * spacing
                    if ((r + c) % 3 == 0) {
                        // Subtle medical plus sign
                        drawLine(
                            color = patternColor,
                            start = Offset(x - crossArm, y),
                            end = Offset(x + crossArm, y),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = patternColor,
                            start = Offset(x, y - crossArm),
                            end = Offset(x, y + crossArm),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawCircle(
                            color = patternColor,
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating "scroll to bottom" button with live unread counter badge when scrolled up.
 */
@Composable
fun ChatScrollToBottomFab(
    visible: Boolean,
    unreadCount: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 2 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 2 },
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = if (isDark) ChatIncomingDarkSurface else DawakWhite,
                shadowElevation = 4.dp,
                border = BorderStroke(
                    1.dp,
                    if (isDark) DawakBrightBlue.copy(alpha = 0.45f) else DawakPrimaryBlue.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .padding(top = if (unreadCount > 0) 6.dp else 0.dp)
                    .size(48.dp)
                    .testTag("chat_scroll_to_bottom_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = contentDescription,
                        tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (unreadCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = DawakBrightBlue,
                    modifier = Modifier.testTag("chat_scroll_unread_badge")
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else "$unreadCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatDateSeparator(
    label: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isDark) DawakDarkNavy.copy(alpha = 0.92f) else DawakWhite.copy(alpha = 0.92f),
            shadowElevation = if (isDark) 0.dp else 1.dp,
            border = BorderStroke(
                1.dp,
                if (isDark) DawakPrimaryBlue.copy(alpha = 0.35f) else DawakPrimaryBlue.copy(alpha = 0.14f)
            )
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageBubble(
    item: ChatDisplayItem,
    isOwnMessage: Boolean,
    strings: Strings,
    onRetry: (String) -> Unit,
    isFirstInGroup: Boolean = true,
    isLastInGroup: Boolean = true,
    isHighlighted: Boolean = false,
    onImageClick: (String) -> Unit = {},
    onReply: ((ChatDisplayItem) -> Unit)? = null,
    onLongPress: ((ChatDisplayItem) -> Unit)? = null,
    onQuoteClick: ((String) -> Unit)? = null,
    voicePlayerSlot: (@Composable (ChatDisplayItem, Boolean) -> Unit)? = null,
    fileBubbleSlot: (@Composable (ChatDisplayItem, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val gestureScope = rememberCoroutineScope()

    val latestItem by rememberUpdatedState(item)
    val latestOnReply by rememberUpdatedState(onReply)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    // Crisp 150ms fade + subtle slide-in animation (opacity + translateY only, zero blur)
    val entranceProgress = remember(item.id) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(item.id, reducedMotion) {
        if (!reducedMotion && entranceProgress.value < 1f) {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
        }
    }

    // Brief pulse highlight when scrolled to from a quoted reply tap
    val highlightAlpha = remember(item.id) { Animatable(0f) }
    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            highlightAlpha.snapTo(0f)
            highlightAlpha.animateTo(1f, tween(durationMillis = 180))
            delay(550)
            highlightAlpha.animateTo(0f, tween(durationMillis = 650))
        } else if (highlightAlpha.value > 0f) {
            highlightAlpha.animateTo(0f, tween(durationMillis = 180))
        }
    }

    // Swipe-to-reply offset (LTR: swipe right; RTL: swipe left)
    val swipeOffsetPx = remember(item.id) { Animatable(0f) }
    val triggerThresholdPx = with(density) { 48.dp.toPx() }
    val maxSwipePx = with(density) { 68.dp.toPx() }
    val swipeSign = if (isRtl) -1f else 1f
    val swipeProgress = (kotlin.math.abs(swipeOffsetPx.value) / triggerThresholdPx).coerceIn(0f, 1f)
    val canSwipeToReply = !item.isDeleted && onReply != null

    // Outgoing aligns Start in RTL (End in LTR); incoming aligns opposite side (consistent for both roles)
    val columnAlignment = if (isOwnMessage) {
        if (isRtl) Alignment.Start else Alignment.End
    } else {
        if (isRtl) Alignment.End else Alignment.Start
    }

    val bubbleTheme = LocalChatBubbleTheme.current
    val palette = bubbleTheme.resolve(isDark)

    // Modern rounded bubble (20dp) with subtle grouping stack corner (10dp) and small tail corner (4dp) on last in group
    val outerRadius = 20.dp
    val stackCorner = if (isFirstInGroup) outerRadius else 11.dp
    val tailCorner = if (isLastInGroup) 4.dp else 11.dp
    val bubbleShape = if (isOwnMessage) {
        if (isRtl) {
            RoundedCornerShape(topStart = stackCorner, topEnd = outerRadius, bottomStart = tailCorner, bottomEnd = outerRadius)
        } else {
            RoundedCornerShape(topStart = outerRadius, topEnd = stackCorner, bottomStart = outerRadius, bottomEnd = tailCorner)
        }
    } else {
        if (isRtl) {
            RoundedCornerShape(topStart = outerRadius, topEnd = stackCorner, bottomStart = outerRadius, bottomEnd = tailCorner)
        } else {
            RoundedCornerShape(topStart = stackCorner, topEnd = outerRadius, bottomStart = tailCorner, bottomEnd = outerRadius)
        }
    }

    val sentBrush = if (item.isDeleted) {
        Brush.linearGradient(
            listOf(
                palette.sentStart.copy(alpha = 0.62f),
                palette.sentEnd.copy(alpha = 0.62f)
            )
        )
    } else {
        Brush.linearGradient(listOf(palette.sentStart, palette.sentEnd))
    }
    val receivedBg = if (item.isDeleted) palette.receivedBg.copy(alpha = 0.80f) else palette.receivedBg
    val tailFillColor = when {
        isOwnMessage && item.isDeleted -> palette.sentEnd.copy(alpha = 0.62f)
        isOwnMessage -> palette.sentEnd
        else -> receivedBg
    }
    val tailStrokeColor = if (isOwnMessage) palette.sentBorder else palette.receivedBorder
    val bubbleShadow = if (isDark) 0.dp else if (isOwnMessage) 1.5.dp else 2.dp
    val bubbleBorder = BorderStroke(
        width = if (isOwnMessage) 0.75.dp else 1.dp,
        color = if (isOwnMessage) palette.sentBorder else palette.receivedBorder
    )
    val primaryTextColor = if (isOwnMessage) palette.sentText else palette.receivedText
    val insideMetaColor = if (isOwnMessage) palette.sentMeta else palette.receivedMeta

    val slidePx = with(density) { 10.dp.toPx() }
    val isWideMediaType = !item.isDeleted && (
        item.type == ChatMessageType.IMAGE ||
            item.type == ChatMessageType.PRESCRIPTION ||
            ChatMessageType.isVoice(item.type) ||
            item.type == ChatMessageType.FILE
        )
    val topSpacing = if (isFirstInGroup) 11.dp else 3.5.dp
    val showInsideFooter = true

    val swipeModifier = if (canSwipeToReply) {
        Modifier.pointerInput(item.id, isRtl) {
            var triggered = false
            detectHorizontalDragGestures(
                onDragStart = { triggered = false },
                onHorizontalDrag = { _, dragAmount ->
                    val directionalDelta = dragAmount * swipeSign
                    val currentDirectional = swipeOffsetPx.value * swipeSign
                    val nextDirectional = if (currentDirectional + directionalDelta <= 0f) {
                        0f
                    } else if (currentDirectional >= triggerThresholdPx && directionalDelta > 0f) {
                        (currentDirectional + directionalDelta * 0.35f).coerceAtMost(maxSwipePx)
                    } else {
                        (currentDirectional + directionalDelta).coerceIn(0f, maxSwipePx)
                    }
                    if (!triggered && nextDirectional >= triggerThresholdPx) {
                        triggered = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    gestureScope.launch {
                        swipeOffsetPx.snapTo(nextDirectional * swipeSign)
                    }
                },
                onDragEnd = {
                    val didTrigger = triggered || kotlin.math.abs(swipeOffsetPx.value) >= triggerThresholdPx
                    gestureScope.launch {
                        swipeOffsetPx.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f)
                        )
                    }
                    if (didTrigger) {
                        latestOnReply?.invoke(latestItem)
                    }
                    triggered = false
                },
                onDragCancel = {
                    triggered = false
                    gestureScope.launch {
                        swipeOffsetPx.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = 480f)
                        )
                    }
                }
            )
        }
    } else {
        Modifier
    }

    val highlightOverlayColor = palette.accent.copy(
        alpha = highlightAlpha.value * (if (isDark) 0.30f else 0.18f)
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(highlightOverlayColor)
            .padding(start = 14.dp, end = 14.dp, top = topSpacing, bottom = 0.dp)
            .then(swipeModifier)
            .graphicsLayer {
                alpha = entranceProgress.value
                translationY = (1f - entranceProgress.value) * slidePx
            }
            .testTag("chat_message_row_${item.id}")
    ) {
        val maxBubbleWidth = (maxWidth * 0.78f).coerceAtLeast(180.dp)
        val bubbleWidthModifier = if (isWideMediaType) {
            Modifier.widthIn(min = 244.dp, max = maxBubbleWidth)
        } else {
            Modifier.widthIn(max = maxBubbleWidth)
        }

        // Swipe-to-reply circular indicator revealed on the start edge during horizontal swipe
        if (canSwipeToReply && swipeProgress > 0.04f) {
            val isTriggered = swipeProgress >= 0.98f
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 4.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        val s = 0.55f + 0.45f * swipeProgress
                        scaleX = s
                        scaleY = s
                        alpha = swipeProgress
                    }
                    .clip(CircleShape)
                    .background(
                        if (isTriggered) palette.accent
                        else if (isDark) DawakDarkNavy.copy(alpha = 0.9f)
                        else DawakWhite.copy(alpha = 0.94f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = strings.chatReplyAction,
                    tint = if (isTriggered) DawakWhite else palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        val longPressInteraction = remember { MutableInteractionSource() }
        val longPressModifier = if (!item.isDeleted && onLongPress != null) {
            Modifier.combinedClickable(
                interactionSource = longPressInteraction,
                indication = null,
                onClick = {},
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnLongPress?.invoke(latestItem)
                }
            )
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffsetPx.value },
            horizontalAlignment = columnAlignment
        ) {
            Box(
                modifier = Modifier
                    .drawBehind {
                        if (isLastInGroup) {
                            val tailW = 7.dp.toPx()
                            val tailH = 9.dp.toPx()
                            val baseInset = 2.dp.toPx()
                            val bottomY = size.height
                            val tailPath = if (isOwnMessage) {
                                // Visual right edge in both LTR & RTL
                                androidx.compose.ui.graphics.Path().apply {
                                    moveTo(size.width - baseInset, bottomY - tailH)
                                    quadraticTo(
                                        size.width - baseInset * 0.4f,
                                        bottomY - tailH * 0.25f,
                                        size.width + tailW,
                                        bottomY
                                    )
                                    quadraticTo(
                                        size.width + tailW * 0.1f,
                                        bottomY + 0.5.dp.toPx(),
                                        size.width - tailW * 0.85f,
                                        bottomY
                                    )
                                    close()
                                }
                            } else {
                                // Visual left edge in both LTR & RTL
                                androidx.compose.ui.graphics.Path().apply {
                                    moveTo(baseInset, bottomY - tailH)
                                    quadraticTo(
                                        baseInset * 0.4f,
                                        bottomY - tailH * 0.25f,
                                        -tailW,
                                        bottomY
                                    )
                                    quadraticTo(
                                        -tailW * 0.1f,
                                        bottomY + 0.5.dp.toPx(),
                                        tailW * 0.85f,
                                        bottomY
                                    )
                                    close()
                                }
                            }
                            drawPath(path = tailPath, color = tailFillColor)
                            drawPath(
                                path = tailPath,
                                color = tailStrokeColor.copy(alpha = 0.55f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.75.dp.toPx())
                            )
                        }
                    }
            ) {
                Surface(
                    shape = bubbleShape,
                    color = if (isOwnMessage) Color.Transparent else receivedBg,
                    shadowElevation = bubbleShadow,
                    border = bubbleBorder,
                    modifier = bubbleWidthModifier
                        .then(longPressModifier)
                        .testTag("chat_message_bubble_${item.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (isOwnMessage) Modifier.background(brush = sentBrush, shape = bubbleShape)
                                else Modifier
                            )
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                    if (item.isDeleted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("chat_deleted_placeholder_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = primaryTextColor.copy(alpha = 0.68f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.chatMessageDeletedPlaceholder,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontStyle = FontStyle.Italic,
                                color = primaryTextColor.copy(alpha = 0.78f)
                            )
                        }
                    } else {
                        // Quoted reply preview inside bubble (tappable to scroll & highlight original)
                        if (!item.replyToMessageId.isNullOrBlank()) {
                            ChatQuotedReplyBlock(
                                messageId = item.replyToMessageId,
                                senderName = item.replyToSenderName.orEmpty().ifBlank { strings.chatReplyingToLabel },
                                previewText = item.replyToText.orEmpty().ifBlank { "..." },
                                replyType = item.replyToType.orEmpty().ifBlank { ChatMessageType.TEXT },
                                isOwnMessage = isOwnMessage,
                                onClick = { onQuoteClick?.invoke(item.replyToMessageId) }
                            )
                        }

                        when (item.type) {
                            ChatMessageType.PRESCRIPTION -> {
                                ChatPrescriptionCardContent(
                                    item = item,
                                    isOwnMessage = isOwnMessage,
                                    primaryTextColor = primaryTextColor,
                                    strings = strings,
                                    onImageClick = onImageClick
                                )
                            }

                            ChatMessageType.IMAGE -> {
                                val localFile = item.localFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                val imageModel: Any? = item.mediaUrl?.takeIf { it.isNotBlank() } ?: localFile
                                val decodedThumb = remember(item.thumbnailBase64) {
                                    item.thumbnailBase64?.takeIf { it.isNotBlank() }?.let {
                                        PromotionsRepository.decodeBase64ToBitmap(it)
                                    }
                                }
                                val clickableTarget = item.mediaUrl?.takeIf { it.isNotBlank() }
                                    ?: localFile?.absolutePath
                                    ?: item.prescriptionId?.takeIf { it.isNotBlank() }?.let { rxId ->
                                        "rx:$rxId|${item.chunkCount ?: 0}|${item.thumbnailBase64.orEmpty()}"
                                    }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(196.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DawakDeepestNavy.copy(alpha = 0.25f))
                                        .clickable(enabled = !clickableTarget.isNullOrBlank()) {
                                            clickableTarget?.let(onImageClick)
                                        }
                                        .testTag("chat_image_bubble_${item.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        imageModel != null -> {
                                            SubcomposeAsyncImage(
                                                model = imageModel,
                                                contentDescription = item.caption ?: strings.chatAttachAction,
                                                contentScale = ContentScale.Crop,
                                                loading = {
                                                    if (decodedThumb != null) {
                                                        Image(
                                                            bitmap = decodedThumb.asImageBitmap(),
                                                            contentDescription = item.caption ?: strings.chatPhotoPreviewLabel,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(196.dp)
                                                        )
                                                    } else {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(26.dp),
                                                                color = DawakWhite,
                                                                strokeWidth = 2.4.dp
                                                            )
                                                        }
                                                    }
                                                },
                                                error = {
                                                    if (decodedThumb != null) {
                                                        Image(
                                                            bitmap = decodedThumb.asImageBitmap(),
                                                            contentDescription = item.caption ?: strings.chatPhotoPreviewLabel,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(196.dp)
                                                        )
                                                    } else {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier.padding(16.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.BrokenImage,
                                                                contentDescription = null,
                                                                tint = primaryTextColor.copy(alpha = 0.7f),
                                                                modifier = Modifier.size(28.dp)
                                                            )
                                                            Text(
                                                                text = strings.chatPhotoPreviewLabel,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = primaryTextColor.copy(alpha = 0.8f),
                                                                textAlign = TextAlign.Center
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(196.dp)
                                            )
                                        }
                                        decodedThumb != null -> {
                                            Image(
                                                bitmap = decodedThumb.asImageBitmap(),
                                                contentDescription = item.caption ?: strings.rxCardTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(196.dp)
                                            )
                                        }
                                        else -> {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.BrokenImage,
                                                    contentDescription = null,
                                                    tint = primaryTextColor.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Text(
                                                    text = strings.chatPhotoPreviewLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = primaryTextColor.copy(alpha = 0.8f),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    if (item.isLocalPending && item.status == ChatMessageStatus.SENDING) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .background(DawakDeepestNavy.copy(alpha = 0.48f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    progress = { item.uploadProgress.coerceIn(0.05f, 1f) },
                                                    color = DawakWhite,
                                                    trackColor = DawakWhite.copy(alpha = 0.25f),
                                                    strokeWidth = 3.dp,
                                                    modifier = Modifier.size(38.dp)
                                                )
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(
                                                        text = "${(item.uploadProgress * 100f).toInt().coerceIn(0, 100)}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = DawakWhite
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (!item.caption.isNullOrBlank()) {
                                    Text(
                                        text = item.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp,
                                        color = primaryTextColor
                                    )
                                }
                            }

                            ChatMessageType.AUDIO, ChatMessageType.VOICE -> {
                                if (voicePlayerSlot != null) {
                                    voicePlayerSlot(item, isOwnMessage)
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = strings.chatMicAction,
                                            tint = primaryTextColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = ChatPolicyUtils.formatDurationMmSs(item.mediaDurationSec ?: 0),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryTextColor
                                            )
                                        }
                                    }
                                }
                            }

                            ChatMessageType.FILE -> {
                                if (fileBubbleSlot != null) {
                                    fileBubbleSlot(item, isOwnMessage)
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                                            contentDescription = strings.chatFilePreviewLabel,
                                            tint = primaryTextColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = item.mediaName ?: strings.chatFilePreviewLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 15.sp,
                                            lineHeight = 21.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryTextColor
                                        )
                                    }
                                }
                            }

                            else -> {
                                Text(
                                    text = item.text.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    color = primaryTextColor
                                )
                            }
                        }
                    }

                    // Crisp timestamp & read ticks inside the bubble at bottom-end corner
                    if (showInsideFooter) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(top = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = ChatPolicyUtils.formatWesternTime(item.createdAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 12.sp,
                                    color = insideMetaColor
                                )
                            }
                            if (isOwnMessage && !item.isDeleted) {
                                when (item.status) {
                                    ChatMessageStatus.SENDING -> {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = strings.chatSendingStatus,
                                            tint = palette.sentTickSent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    ChatMessageStatus.SENT -> {
                                        Icon(
                                            imageVector = Icons.Filled.Done,
                                            contentDescription = "Sent",
                                            tint = palette.sentTickSent,
                                            modifier = Modifier.size(13.5.dp)
                                        )
                                    }
                                    ChatMessageStatus.READ -> {
                                        Icon(
                                            imageVector = Icons.Filled.DoneAll,
                                            contentDescription = "Read",
                                            tint = palette.sentTickRead,
                                            modifier = Modifier.size(14.5.dp)
                                        )
                                    }
                                    ChatMessageStatus.FAILED -> {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = strings.chatFailedStatus,
                                            tint = Color(0xFFFFB4AB),
                                            modifier = Modifier.size(13.5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            // Failed state recovery strip: show Retry ONLY for network/temporary failures,
            // and show a clear localized reason without Retry for permission/RLS/size/policy blocks.
            if (isOwnMessage && !item.isDeleted && item.status == ChatMessageStatus.FAILED) {
                val isRetryable = !com.example.ui.chat.isNonRetryableChatError(item.errorReason)
                val nonRetryableMessage = when (item.errorReason) {
                    com.example.ui.chat.CHAT_ERR_STORAGE_PERMISSION -> strings.chatStoragePermissionError
                    com.example.ui.chat.CHAT_ERR_STORAGE_NOT_ENABLED -> strings.chatStorageNotEnabledError
                    com.example.ui.chat.CHAT_ERR_FILE_TOO_LARGE -> strings.chatFileTooLargeError
                    com.example.ui.chat.CHAT_ERR_STORAGE_REJECTED -> strings.chatStorageRejectedError
                    "Local media file missing" -> strings.chatFileError
                    else -> null
                }
                Row(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isRetryable && nonRetryableMessage != null) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = strings.chatFailedStatus,
                            tint = StatusError,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = nonRetryableMessage,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = StatusError,
                            modifier = Modifier.testTag("chat_non_retryable_error_${item.id}")
                        )
                    } else {
                        val readableCode = item.errorReason
                            ?.takeIf { it.isNotBlank() && !it.startsWith("__") }
                            ?.take(32)
                        if (readableCode != null && ChatMessageType.isVoice(item.type)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = readableCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = StatusError
                                )
                            }
                        }
                        TextButton(
                            onClick = { onRetry(item.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 32.dp)
                                .testTag("chat_retry_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = strings.retryAction,
                                tint = StatusError,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = strings.retryAction,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusError,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatComposerBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    onAttachClick: () -> Unit,
    strings: Strings,
    enabled: Boolean = true,
    replyTo: ChatReplyReference? = null,
    onCancelReply: () -> Unit = {},
    isRecordingVoice: Boolean = false,
    isHoldRecording: Boolean = false,
    holdRecordingElapsedSec: Int = 0,
    holdWillCancel: Boolean = false,
    activeRecorderBarSlot: (@Composable () -> Unit)? = null,
    voiceActionSlot: (@Composable () -> Unit)? = null,
    onMicClickFallback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val composerPalette = LocalChatBubbleTheme.current.resolve(isDark)
    val hasText = text.trim().isNotEmpty()
    val pillBg = if (isDark) Color(0xFF0E2947) else DawakWhite
    val pillBorder = when {
        isHoldRecording && holdWillCancel -> StatusError.copy(alpha = 0.75f)
        isHoldRecording -> StatusError.copy(alpha = 0.45f)
        isDark -> composerPalette.accent.copy(alpha = 0.42f)
        else -> composerPalette.accent.copy(alpha = 0.28f)
    }

    val pulseTransition = rememberInfiniteTransition(label = "holdRecPulse")
    val holdDotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
        label = "holdDotAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        AnimatedVisibility(
            visible = replyTo != null && !isRecordingVoice,
            enter = fadeIn(tween(150)) + expandVertically(tween(180)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
        ) {
            replyTo?.let { ref ->
                ChatReplyPreviewBar(
                    replyTo = ref,
                    strings = strings,
                    onCancel = onCancelReply,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }

        if (!isRecordingVoice && text.length >= 1700) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "${text.length} / ${ChatLimits.MAX_MESSAGE_LENGTH}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (text.length >= ChatLimits.MAX_MESSAGE_LENGTH) StatusError else dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp, bottom = 4.dp)
                )
            }
        }

        // Hands-free recording bar (when user tapped mic instead of holding)
        if (isRecordingVoice && !isHoldRecording && activeRecorderBarSlot != null) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = pillBg,
                shadowElevation = if (isDark) 0.dp else 3.dp,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    activeRecorderBarSlot()
                }
            }
        } else {
            // Floating rounded pill input bar with visible border & distinct fill in both themes
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = pillBg,
                shadowElevation = if (isDark) 0.dp else 3.dp,
                border = BorderStroke(1.2.dp, pillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isHoldRecording) {
                        // Hold-to-record live HUD inside the pill while the Mic button stays mounted on the end!
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .graphicsLayer { alpha = holdDotAlpha }
                                        .clip(CircleShape)
                                        .background(StatusError)
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = ChatPolicyUtils.formatDurationMmSs(holdRecordingElapsedSec),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        modifier = Modifier.testTag("chat_hold_voice_timer")
                                    )
                                }
                            }
                            Text(
                                text = if (holdWillCancel) strings.chatReleaseToCancel else strings.chatSlideToCancel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (holdWillCancel) StatusError else dawakSecondaryTextColor(isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onAttachClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = strings.chatAttachAction,
                                tint = composerPalette.accent.copy(alpha = if (enabled) 1f else 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (text.isEmpty()) {
                                Text(
                                    text = strings.chatInputPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 15.sp,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                            BasicTextField(
                                value = text,
                                onValueChange = { next ->
                                    if (next.length <= ChatLimits.MAX_MESSAGE_LENGTH) {
                                        onTextChange(next)
                                    }
                                },
                                enabled = enabled,
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    color = dawakHeadingColor(isDark),
                                    lineHeight = 21.sp
                                ),
                                cursorBrush = SolidColor(DawakBrightBlue),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_input")
                            )
                        }
                    }

                    // ONE end button switching smoothly between Mic (empty) and Send (typed text)
                    AnimatedContent(
                        targetState = hasText && !isHoldRecording,
                        transitionSpec = {
                            (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 4 }) togetherWith
                                (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 4 })
                        },
                        label = "chatSendOrMic"
                    ) { showSend ->
                        if (showSend) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_send_button")
                            ) {
                                Surface(
                                    onClick = onSendText,
                                    enabled = enabled,
                                    shape = CircleShape,
                                    color = composerPalette.sentStart,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = strings.chatSendAction,
                                            tint = DawakWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        } else if (voiceActionSlot != null) {
                            voiceActionSlot()
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_mic_button")
                            ) {
                                Surface(
                                    onClick = onMicClickFallback,
                                    enabled = enabled,
                                    shape = CircleShape,
                                    color = composerPalette.sentStart,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = strings.chatMicAction,
                                            tint = DawakWhite,
                                            modifier = Modifier.size(21.dp)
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
}

@Composable
fun ChatPrescriptionCardContent(
    item: ChatDisplayItem,
    isOwnMessage: Boolean,
    primaryTextColor: Color,
    strings: Strings,
    onImageClick: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val rxStatus = item.prescriptionStatus?.takeIf { it in PrescriptionStatus.ALL } ?: PrescriptionStatus.NEW
    val statusLabel = when (rxStatus) {
        PrescriptionStatus.REVIEWING -> strings.rxStatusReviewing
        PrescriptionStatus.READY -> strings.rxStatusReady
        PrescriptionStatus.DELIVERED -> strings.rxStatusDelivered
        else -> strings.rxStatusNew
    }
    val statusColor = when (rxStatus) {
        PrescriptionStatus.REVIEWING -> StatusWarning
        PrescriptionStatus.READY -> AccentTurquoise
        PrescriptionStatus.DELIVERED -> StatusSuccess
        else -> if (isOwnMessage) AccentTurquoise else DawakBrightBlue
    }
    val statusBg = if (isOwnMessage) {
        DawakWhite.copy(alpha = 0.18f)
    } else {
        statusColor.copy(alpha = if (isDark) 0.22f else 0.14f)
    }
    val statusTextColor = if (isOwnMessage) DawakWhite else statusColor

    val cachedRxFile = remember(item.prescriptionId, item.localFilePath) {
        item.localFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            ?: item.prescriptionId?.takeIf { it.isNotBlank() }?.let { rxId ->
                File(File(context.cacheDir, "prescriptions_cache"), "$rxId.jpg").takeIf { it.exists() }
            }
    }
    val decodedThumb = remember(item.thumbnailBase64) {
        item.thumbnailBase64?.takeIf { it.isNotBlank() }?.let {
            PromotionsRepository.decodeBase64ToBitmap(it)
        }
    }
    val clickTarget = remember(item.prescriptionId, item.chunkCount, item.thumbnailBase64, cachedRxFile) {
        when {
            !item.prescriptionId.isNullOrBlank() ->
                "rx:${item.prescriptionId}|${item.chunkCount ?: 0}|${item.thumbnailBase64.orEmpty()}"
            cachedRxFile != null -> cachedRxFile.absolutePath
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_prescription_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row: icon + "روشتة طبية" + status badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isOwnMessage) DawakWhite.copy(alpha = 0.20f) else DawakBrightBlue.copy(alpha = 0.16f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Medication,
                            contentDescription = null,
                            tint = if (isOwnMessage) DawakWhite else DawakBrightBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = strings.rxCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = statusBg,
                border = BorderStroke(
                    1.dp,
                    if (isOwnMessage) DawakWhite.copy(alpha = 0.35f) else statusColor.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusTextColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Thumbnail preview box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(DawakDeepestNavy.copy(alpha = 0.30f))
                .clickable(enabled = !clickTarget.isNullOrBlank()) {
                    clickTarget?.let(onImageClick)
                }
                .testTag("chat_prescription_thumb_${item.id}"),
            contentAlignment = Alignment.Center
        ) {
            when {
                cachedRxFile != null -> {
                    SubcomposeAsyncImage(
                        model = cachedRxFile,
                        contentDescription = strings.rxCardTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                decodedThumb != null -> {
                    Image(
                        bitmap = decodedThumb.asImageBitmap(),
                        contentDescription = strings.rxCardTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = strings.rxCardTitle,
                        tint = DawakWhite.copy(alpha = 0.8f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            // Bottom subtle dark gradient with zoom hint
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.rxTapToZoomHint,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = DawakWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Notes box
        val noteText = item.caption?.trim().takeIf { !it.isNullOrBlank() }
            ?: item.text?.trim()?.takeIf { it.isNotBlank() && it != "روشتة طبية" && it != "Medical Prescription" }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isOwnMessage) {
                DawakDarkNavy.copy(alpha = 0.25f)
            } else if (isDark) {
                DawakDarkNavy.copy(alpha = 0.55f)
            } else {
                DawakSkyBlue.copy(alpha = 0.35f)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (noteText != null) noteText else strings.rxNoNotesProvided,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (noteText != null) FontWeight.Medium else FontWeight.Normal,
                    color = if (noteText != null) primaryTextColor else primaryTextColor.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun replyTypeIcon(type: String) = when {
    ChatMessageType.isVoice(type) -> Icons.Filled.Mic
    type == ChatMessageType.IMAGE -> Icons.Filled.Image
    type == ChatMessageType.FILE -> Icons.AutoMirrored.Filled.InsertDriveFile
    type == ChatMessageType.PRESCRIPTION -> Icons.Filled.Medication
    else -> null
}

@Composable
fun ChatQuotedReplyBlock(
    messageId: String,
    senderName: String,
    previewText: String,
    replyType: String,
    isOwnMessage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = LocalChatBubbleTheme.current.resolve(isDark)
    val containerBg = when {
        isOwnMessage -> Color.Black.copy(alpha = 0.20f)
        isDark -> Color.Black.copy(alpha = 0.28f)
        else -> palette.accent.copy(alpha = 0.08f)
    }
    val barColor = if (isOwnMessage) palette.sentTickRead else palette.accent
    val senderColor = if (isOwnMessage) palette.sentTickRead else palette.accent
    val previewColor = if (isOwnMessage) {
        palette.sentText.copy(alpha = 0.90f)
    } else {
        palette.receivedText.copy(alpha = 0.80f)
    }
    val typeIcon = replyTypeIcon(replyType)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = containerBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_quoted_reply_$messageId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(barColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = senderName,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = senderColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (typeIcon != null) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = null,
                            tint = previewColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        color = previewColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ChatReplyPreviewBar(
    replyTo: ChatReplyReference,
    strings: Strings,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = LocalChatBubbleTheme.current.resolve(isDark)
    val surfaceBg = if (isDark) Color(0xFF0E2947) else DawakWhite
    val borderColor = if (isDark) palette.accent.copy(alpha = 0.40f) else palette.accent.copy(alpha = 0.24f)
    val typeIcon = replyTypeIcon(replyTo.type)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = surfaceBg,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_reply_preview_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = replyTo.senderName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (typeIcon != null) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = null,
                            tint = dawakSecondaryTextColor(isDark),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = replyTo.previewText,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 13.sp,
                        color = dawakSecondaryTextColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_cancel_reply_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = strings.chatCancelReplyDesc,
                    tint = dawakSecondaryTextColor(isDark),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMessageActionSheet(
    item: ChatDisplayItem,
    isOwnMessage: Boolean,
    previewSnippet: String,
    strings: Strings,
    onReply: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetBg = if (isDark) DawakDarkNavy else DawakWhite
    val dividerColor = if (isDark) DawakPrimaryBlue.copy(alpha = 0.25f) else DawakPrimaryBlue.copy(alpha = 0.12f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        contentColor = dawakHeadingColor(isDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (previewSnippet.isNotBlank()) {
                Text(
                    text = previewSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
                HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
            }

            Surface(
                onClick = {
                    onDismiss()
                    onReply()
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("chat_action_reply")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = null,
                        tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.chatReplyAction,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark)
                    )
                }
            }

            if (isOwnMessage && !item.isDeleted) {
                Surface(
                    onClick = {
                        onDismiss()
                        onDeleteForEveryone()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("chat_action_delete")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.chatDeleteForEveryoneAction,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusError
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatDeleteMessageConfirmDialog(
    strings: Strings,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.chatDeleteMessageTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(text = strings.chatDeleteMessageBody)
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("chat_confirm_delete_message_button")
            ) {
                Text(
                    text = strings.chatDeleteForEveryoneAction,
                    color = StatusError,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(text = strings.cancel)
            }
        }
    )
}


