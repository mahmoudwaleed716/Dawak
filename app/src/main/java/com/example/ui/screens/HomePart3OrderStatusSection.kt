package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.OrderEntity
import com.example.data.orders.FirestoreOrderItem
import com.example.data.orders.OrderCloudStatus
import com.example.data.orders.OrderFulfillment
import com.example.data.orders.OrdersRepository
import com.example.ui.theme.AppLanguage

/**
 * Active order state derived in real time from Firestore `orders` (with local Room fallback).
 */
internal data class HomeActiveOrderSnapshot(
    val orderId: String,
    val orderKey: String,
    val fulfillment: String,
    val status: String
) {
    val normalizedStatus: String
        get() = OrderCloudStatus.normalize(status)

    /**
     * Whether a pickup order is ready for pickup so the first button becomes "اتجاهات الصيدلية"
     * and the progress bar fills to 100%.
     */
    val isPickupReady: Boolean
        get() = normalizedStatus == OrderCloudStatus.READY_FOR_PICKUP
}

internal fun resolveActiveHomeOrder(
    cloudOrders: List<FirestoreOrderItem>,
    localOrders: List<OrderEntity>
): HomeActiveOrderSnapshot? {
    val activeCloud = cloudOrders
        .filter { !OrdersRepository.isTestOrderRecord(it) && !OrderCloudStatus.isTerminal(it.status) }
        .maxByOrNull { maxOf(it.updatedAtMillis, it.createdAtMillis) }

    if (activeCloud != null) {
        val normStatus = OrderCloudStatus.normalize(activeCloud.status)
        val normFulfillment = OrderFulfillment.normalize(activeCloud.fulfillment)
        return HomeActiveOrderSnapshot(
            orderId = activeCloud.id,
            orderKey = "cloud_${activeCloud.id}_${normStatus}_$normFulfillment",
            fulfillment = normFulfillment,
            status = normStatus
        )
    }

    val activeLocal = localOrders
        .filter { local ->
            val isLegacyTest = local.id == 999001L ||
                local.customerName.contains(OrdersRepository.TEST_ORDER_NAME_AR) ||
                local.customerName.equals("Test Order", ignoreCase = true)
            !isLegacyTest && !OrderCloudStatus.isTerminal(local.status)
        }
        .maxByOrNull { it.createdAt }

    if (activeLocal != null) {
        val inferredFulfillment = if (activeLocal.notes.contains("fulfillment:pickup", ignoreCase = true)) {
            OrderFulfillment.PICKUP
        } else {
            OrderFulfillment.DELIVERY
        }
        val normStatus = OrderCloudStatus.normalize(activeLocal.status)
        return HomeActiveOrderSnapshot(
            orderId = "local_${activeLocal.id}",
            orderKey = "local_${activeLocal.id}_${normStatus}_$inferredFulfillment",
            fulfillment = inferredFulfillment,
            status = normStatus
        )
    }

    return null
}

/**
 * PART 3 OF 3: ORDER STATUS CARD ("طلبك")
 * - Placed at the very bottom of the Home screen content with generous bottom padding.
 * - Section title "طلبك".
 * - Shown ONLY if there is an active non-terminal real order (delivered/cancelled hide the card).
 * - Statuses & progress:
 *   - received / new -> "تم استلام طلبك" (25%)
 *   - preparing -> "جاري تجهيز طلبك" (50%)
 *   - on_the_way -> "الطلب في الطريق" (75%)
 *   - ready_for_pickup -> "طلبك جاهز للاستلام" (100%)
 * - NO time estimate and NO multi-step timeline. Only ONE thin progress bar (6dp).
 * - Primary button: "تتبع الطلب" (opens Orders screen at this order), or "اتجاهات الصيدلية" when ready for pickup.
 * - Secondary button: "رد من الصيدلي" with gold dot ONLY when there is an unread pharmacist message.
 */
@Composable
internal fun HomeOrderStatusSection(
    activeOrder: HomeActiveOrderSnapshot?,
    hasUnreadPharmacistReply: Boolean,
    language: AppLanguage,
    tokens: HomeDesignTokens,
    orbitState: HomeOrbitBackgroundState,
    reducedMotion: Boolean,
    onTrackOrderClick: (orderId: String) -> Unit,
    onOpenPharmacyDirectionsClick: () -> Unit,
    onOpenPharmacistChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeOrder == null) return

    val normalizedStatus = activeOrder.normalizedStatus
    val isPickupReady = activeOrder.isPickupReady

    val sectionTitle = if (language == AppLanguage.AR) "طلبك" else "Your Order"
    val statusTitle = when (normalizedStatus) {
        OrderCloudStatus.RECEIVED ->
            if (language == AppLanguage.AR) "تم استلام طلبك" else "Order Received"
        OrderCloudStatus.PREPARING ->
            if (language == AppLanguage.AR) "جاري تجهيز طلبك" else "Preparing Your Order"
        OrderCloudStatus.READY_FOR_PICKUP ->
            if (language == AppLanguage.AR) "طلبك جاهز للاستلام" else "Your order is ready for pickup"
        else ->
            if (language == AppLanguage.AR) "الطلب في الطريق" else "Order is on the way"
    }

    val targetProgress = when (normalizedStatus) {
        OrderCloudStatus.RECEIVED -> 0.25f
        OrderCloudStatus.PREPARING -> 0.50f
        OrderCloudStatus.ON_THE_WAY -> 0.75f
        OrderCloudStatus.READY_FOR_PICKUP -> 1.0f
        else -> 0.25f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 1 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "homeOrderProgressFill"
    )

    val primaryButtonText = if (isPickupReady) {
        if (language == AppLanguage.AR) "اتجاهات الصيدلية" else "Pharmacy Directions"
    } else {
        if (language == AppLanguage.AR) "تتبع الطلب" else "Track Order"
    }
    val onPrimaryButtonClick: () -> Unit = if (isPickupReady) {
        onOpenPharmacyDirectionsClick
    } else {
        { onTrackOrderClick(activeOrder.orderId) }
    }

    val replyButtonText = if (language == AppLanguage.AR) "رد من الصيدلي" else "Pharmacist Reply"

    val primaryInteraction = remember { MutableInteractionSource() }
    val primaryPressed by primaryInteraction.collectIsPressedAsState()
    val primaryScale by animateFloatAsState(
        targetValue = if (primaryPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "homeOrderPrimaryBtnScale"
    )

    val replyInteraction = remember { MutableInteractionSource() }
    val replyPressed by replyInteraction.collectIsPressedAsState()
    val replyScale by animateFloatAsState(
        targetValue = if (replyPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "homeOrderReplyBtnScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_order_status_section")
    ) {
        HomeSectionTitle(
            title = sectionTitle,
            tokens = tokens
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .homeGlassCardSurface(
                    tokens = tokens,
                    orbitState = orbitState,
                    reducedMotion = reducedMotion
                )
                .padding(14.dp)
                .testTag("home_order_status_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Top row: box icon in a turquoise-tinted 44dp square + single clear status title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.orderIconBoxFillColor)
                            .border(
                                width = 1.dp,
                                color = tokens.orderIconBoxBorderColor,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        OrderCubeBoxIcon(
                            tint = tokens.orderIconTintColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = tokens.titleTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_order_status_title")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Single thin progress bar (6dp): track rgba(255,255,255,.18), fill turquoise gradient (~65% or 100%)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(tokens.orderProgressTrackColor)
                        .testTag("home_order_progress_bar"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .drawBehind {
                                drawRoundRect(
                                    color = tokens.primaryActionGlowColor,
                                    topLeft = Offset(0f, -2.dp.toPx()),
                                    size = Size(size.width, size.height + 4.dp.toPx()),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.primaryActionBrush)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action buttons row:
                // - If hasUnreadPharmacistReply is true: two buttons side by side
                // - If hasUnreadPharmacistReply is false: second button is removed and first button takes full width
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // First button: "تتبع الطلب" or "اتجاهات الصيدلية" (turquoise gradient, dark bold text)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .graphicsLayer {
                                scaleX = primaryScale
                                scaleY = primaryScale
                            }
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(14.dp),
                                ambientColor = tokens.primaryActionGlowColor,
                                spotColor = tokens.primaryActionGlowColor
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.primaryActionBrush)
                            .clickable(
                                interactionSource = primaryInteraction,
                                indication = null,
                                onClick = onPrimaryButtonClick
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("home_order_primary_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = primaryButtonText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = tokens.primaryActionTextColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Second button: "رد من الصيدلي" (shown ONLY when there is an unread pharmacist message)
                    if (hasUnreadPharmacistReply) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .graphicsLayer {
                                    scaleX = replyScale
                                    scaleY = replyScale
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.orderGhostButtonFillColor)
                                .border(
                                    width = 1.dp,
                                    color = tokens.orderGhostButtonBorderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(
                                    interactionSource = replyInteraction,
                                    indication = null,
                                    onClick = onOpenPharmacistChatClick
                                )
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("home_order_pharmacist_reply_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = replyButtonText,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = tokens.orderGhostButtonTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                // Small gold dot with glow
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .drawBehind {
                                            drawCircle(
                                                color = tokens.orderUnreadDotGlowColor,
                                                radius = size.minDimension * 0.95f
                                            )
                                        }
                                        .clip(CircleShape)
                                        .background(tokens.orderUnreadDotColor)
                                        .testTag("home_order_reply_gold_dot")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCubeBoxIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.85f * minOf(sx, sy)
        // Exact SVG path from dawak-home-b.html:
        // <path d="M3 8l9-5 9 5v8l-9 5-9-5zM3 8l9 5 9-5M12 13v8"/>
        val outerHex = Path().apply {
            moveTo(3f * sx, 8f * sy)
            lineTo(12f * sx, 3f * sy)
            lineTo(21f * sx, 8f * sy)
            lineTo(21f * sx, 16f * sy)
            lineTo(12f * sx, 21f * sy)
            lineTo(3f * sx, 16f * sy)
            close()
        }
        drawPath(
            path = outerHex,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        val innerTopV = Path().apply {
            moveTo(3f * sx, 8f * sy)
            lineTo(12f * sx, 13f * sy)
            lineTo(21f * sx, 8f * sy)
        }
        drawPath(
            path = innerTopV,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawLine(
            color = tint,
            start = Offset(12f * sx, 13f * sy),
            end = Offset(12f * sx, 21f * sy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
