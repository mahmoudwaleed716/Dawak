package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.PharmacyConfig
import com.example.data.local.OrderEntity
import com.example.data.local.UserEntity
import com.example.data.orders.FirestoreOrderItem
import com.example.data.orders.OrderCloudStatus
import com.example.data.orders.OrderFulfillment
import com.example.data.orders.OrdersRepository
import com.example.i18n.Strings
import com.example.ui.CartItemUi
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.DawakHorizontalLogo
import com.example.ui.components.DawakOrderConfirmationBanner
import com.example.ui.components.DawakTextField
import com.example.ui.components.LocalBottomNavContentPadding
import com.example.ui.components.ObserveScrollForBackgroundPerf
import com.example.ui.components.ProductImageBox
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.components.formatPrice
import com.example.ui.components.royalStaggeredEntrance
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentSkyLightBottom
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OfferGreen
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSectionAccentColor
import com.example.util.BookingDateTimeUtils
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DisplayOrderItem(
    val stableKey: String,
    val cloudOrderId: String = "",
    val orderNumber: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val fulfillment: String,
    val status: String,
    val paymentMethod: String,
    val totalAmount: Double,
    val itemsJson: String,
    val createdAtMillis: Long,
    val isCloudBacked: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    cartItems: List<CartItemUi>,
    orders: List<OrderEntity>,
    cloudOrders: List<FirestoreOrderItem> = emptyList(),
    isPlacingOrder: Boolean = false,
    currentUser: UserEntity?,
    language: AppLanguage,
    strings: Strings,
    scrollToTopTrigger: Int = 0,
    openOrdersSubTabTrigger: Int = 0,
    focusOrderId: String? = null,
    onConsumeFocusOrder: () -> Unit = {},
    onUpdateCartQty: (productId: Long, delta: Int) -> Unit,
    onPlaceOrderWithFulfillment: (
        name: String,
        phone: String,
        address: String,
        paymentMethod: String,
        fulfillment: String,
        onConfirmed: (FirestoreOrderItem) -> Unit
    ) -> Unit,
    onReorderItemsJson: (String) -> Unit,
    onBrowseMedicines: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var selectedSubTab by remember {
        mutableIntStateOf(if (!focusOrderId.isNullOrBlank() || cartItems.isEmpty()) 1 else 0)
    }
    LaunchedEffect(openOrdersSubTabTrigger, focusOrderId) {
        if (openOrdersSubTabTrigger > 0 || !focusOrderId.isNullOrBlank()) {
            selectedSubTab = 1
        }
    }
    var showOrderConfirmedBanner by remember { mutableStateOf(false) }
    val cartListState = rememberLazyListState()
    val ordersListState = rememberLazyListState()
    val activeListState = if (selectedSubTab == 0) cartListState else ordersListState
    ObserveScrollForBackgroundPerf(
        isScrollInProgress = activeListState.isScrollInProgress,
        scrollIndex = activeListState.firstVisibleItemIndex,
        scrollOffsetPx = activeListState.firstVisibleItemScrollOffset
    )

    // Merge real-time Firestore orders with any legacy local Room orders not yet in Firestore
    val mergedOrders = remember(cloudOrders, orders) {
        val visibleCloudOrders = cloudOrders.filter { !OrdersRepository.isTestOrderRecord(it) }
        val syncedLocalIds = visibleCloudOrders.mapNotNull { it.localOrderId.takeIf { id -> id > 0L } }.toSet()
        val fromCloud = visibleCloudOrders.map { item ->
            val normFulfillment = OrderFulfillment.normalize(item.fulfillment)
            val normStatus = OrderCloudStatus.normalize(item.status)
            DisplayOrderItem(
                stableKey = "cloud_${item.id}",
                cloudOrderId = item.id,
                orderNumber = item.orderNumber,
                customerName = item.customerName,
                phone = item.phone,
                address = item.address,
                fulfillment = normFulfillment,
                status = normStatus,
                paymentMethod = item.paymentMethod,
                totalAmount = item.totalAmount,
                itemsJson = item.itemsJson,
                createdAtMillis = item.createdAtMillis,
                isCloudBacked = true
            )
        }
        val legacyLocal = orders
            .filter { local ->
                val isLegacyTest = local.id == 999001L ||
                    local.customerName.contains(OrdersRepository.TEST_ORDER_NAME_AR) ||
                    local.customerName.equals("Test Order", ignoreCase = true)
                local.id !in syncedLocalIds && !isLegacyTest
            }
            .map { local ->
                val inferredFulfillment = if (local.notes.contains("fulfillment:pickup")) {
                    OrderFulfillment.PICKUP
                } else {
                    OrderFulfillment.DELIVERY
                }
                val normStatus = OrderCloudStatus.normalize(local.status)
                DisplayOrderItem(
                    stableKey = "local_${local.id}",
                    cloudOrderId = "",
                    orderNumber = "${PharmacyConfig.ORDER_PREFIX}-${1000 + local.id}",
                    customerName = local.customerName,
                    phone = local.phone,
                    address = local.address,
                    fulfillment = inferredFulfillment,
                    status = normStatus,
                    paymentMethod = local.paymentMethod,
                    totalAmount = local.totalAmount,
                    itemsJson = local.itemsJson,
                    createdAtMillis = local.createdAt,
                    isCloudBacked = false
                )
            }
        (fromCloud + legacyLocal).sortedByDescending { it.createdAtMillis }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (selectedSubTab == 0) cartListState.animateScrollToItem(0)
            else ordersListState.animateScrollToItem(0)
        }
    }

    val segmentedColors = SegmentedButtonDefaults.colors(
        activeContainerColor = AccentSkyLightBottom,
        activeContentColor = DawakWhite,
        inactiveContainerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.60f) else DawakWhite.copy(alpha = 0.84f),
        inactiveContentColor = dawakHeadingColor(isDark),
        activeBorderColor = AccentSkyLightTop,
        inactiveBorderColor = AccentSkyLightTop.copy(alpha = if (isDark) 0.30f else 0.24f)
    )

    val reducedMotion = com.example.ui.components.rememberPrefersReducedMotion()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isScreenVisible by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        )
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> isScreenVisible = true
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> isScreenVisible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.DawakCatalogPatternBackground(
            pageTheme = com.example.ui.components.DawakPageBackgroundTheme.ORDERS,
            isScreenVisible = isScreenVisible,
            reducedMotion = reducedMotion
        )

        Column(modifier = Modifier.fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = segmentedColors,
                    modifier = Modifier.testTag("orders_cart_tab")
                ) {
                    Text("${strings.cartTab} (${cartItems.sumOf { it.quantity }})")
                }
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = segmentedColors,
                    modifier = Modifier.testTag("orders_tracking_tab")
                ) {
                    Text("${strings.trackingTab} (${mergedOrders.size})")
                }
            }

            if (selectedSubTab == 0) {
                CartCheckoutContent(
                    cartItems = cartItems,
                    currentUser = currentUser,
                    isPlacingOrder = isPlacingOrder,
                    language = language,
                    strings = strings,
                    listState = cartListState,
                    onUpdateCartQty = onUpdateCartQty,
                    onConfirmOrderWithFulfillment = { n, p, a, pay, fulfillment, onDone ->
                        onPlaceOrderWithFulfillment(n, p, a, pay, fulfillment) {
                            onDone()
                            showOrderConfirmedBanner = true
                            selectedSubTab = 1
                        }
                    },
                    onBrowseMedicines = onBrowseMedicines
                )
            } else {
                OrderTrackingHistoryContent(
                    orders = mergedOrders,
                    language = language,
                    strings = strings,
                    listState = ordersListState,
                    focusOrderId = focusOrderId,
                    onConsumeFocusOrder = onConsumeFocusOrder,
                    showOrderConfirmedBanner = showOrderConfirmedBanner,
                    onReorder = { order ->
                        onReorderItemsJson(order.itemsJson)
                        showOrderConfirmedBanner = false
                        selectedSubTab = 0
                    },
                    onBrowseMedicines = onBrowseMedicines
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartCheckoutContent(
    cartItems: List<CartItemUi>,
    currentUser: UserEntity?,
    isPlacingOrder: Boolean,
    language: AppLanguage,
    strings: Strings,
    listState: LazyListState,
    onUpdateCartQty: (Long, Int) -> Unit,
    onConfirmOrderWithFulfillment: (
        name: String,
        phone: String,
        address: String,
        paymentMethod: String,
        fulfillment: String,
        onDone: () -> Unit
    ) -> Unit,
    onBrowseMedicines: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bottomNavPadding = LocalBottomNavContentPadding.current
    if (cartItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 24.dp,
                    top = 24.dp,
                    end = 24.dp,
                    bottom = maxOf(bottomNavPadding, 24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            DawakEmptyState(
                title = strings.emptyCartTitle,
                subtitle = strings.emptyCartSub,
                action = {
                    RoyalGradientButton(
                        onClick = onBrowseMedicines,
                        cornerRadius = 16.dp
                    ) {
                        Text(strings.browseMedicines, fontWeight = FontWeight.Bold, color = DawakWhite)
                    }
                }
            )
        }
        return
    }

    val savedAddresses = remember(currentUser) {
        currentUser?.savedAddresses?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
    }
    var name by remember(currentUser) { mutableStateOf(currentUser?.name.orEmpty()) }
    var phone by remember(currentUser) {
        mutableStateOf(
            BookingDateTimeUtils.normalizeWesternDigits(currentUser?.identifier.orEmpty())
                .filter { it.isDigit() }
        )
    }
    var address by remember(currentUser) { mutableStateOf(savedAddresses.firstOrNull().orEmpty()) }
    var paymentMethod by remember { mutableStateOf("cod") }

    var nameTouched by remember { mutableStateOf(false) }
    var phoneTouched by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }

    // Fulfillment choice bottom sheet opened when tapping "Place order"
    var showFulfillmentSheet by remember { mutableStateOf(false) }

    val nameValid = name.trim().length >= 2
    val phoneValid = BookingDateTimeUtils.isValidEgyptianPhone(phone)
    val contactFormValid = nameValid && phoneValid

    val subtotal = cartItems.sumOf { it.product.price * it.quantity }
    val deliveryFeeIfDelivery = if (subtotal >= PharmacyConfig.FREE_DELIVERY_THRESHOLD) 0.0 else PharmacyConfig.DELIVERY_FEE

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = maxOf(bottomNavPadding, 16.dp)
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(cartItems, key = { _, it -> it.product.id }) { idx, item ->
            val pName = if (language == AppLanguage.AR) item.product.nameAr else item.product.nameEn
            val sectionAccent = dawakSectionAccentColor(item.product.section)
            RoyalGlassCard(
                cornerRadius = 20.dp,
                accentColor = sectionAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .royalStaggeredEntrance(idx)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductImageBox(
                        imageUrl = item.product.imageUrl,
                        section = item.product.section,
                        contentDescription = pName,
                        product = item.product,
                        modifier = Modifier.size(68.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatPrice(item.product.price, strings),
                            style = MaterialTheme.typography.bodyMedium,
                            color = dawakPriceColor(isDark),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUpdateCartQty(item.product.id, -1) }) {
                            Icon(
                                imageVector = if (item.quantity == 1) Icons.Filled.DeleteOutline else Icons.Filled.Remove,
                                contentDescription = "-"
                            )
                        }
                        Text("${item.quantity}", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onUpdateCartQty(item.product.id, 1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "+")
                        }
                    }
                }
            }
        }

        // Checkout Contact & Summary Form
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                isHighlighted = true,
                accentColor = AccentSkyLightTop,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.checkoutDetails,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )

                    DawakTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = strings.fullName,
                        placeholder = strings.fullName,
                        isRequired = true,
                        leadingIcon = Icons.Filled.Person,
                        isValid = nameValid,
                        showValidCheck = nameTouched || name.isNotBlank(),
                        errorMessage = if ((nameTouched || submitAttempted) && !nameValid) strings.errInvalidName else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        onFocusLost = { nameTouched = true },
                        inputTestTag = "checkout_name_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                    DawakTextField(
                        value = phone,
                        onValueChange = { raw ->
                            phone = BookingDateTimeUtils.normalizeWesternDigits(raw)
                                .filter { it.isDigit() || it == ' ' }
                        },
                        label = strings.phoneLabel,
                        placeholder = strings.phoneHintEgyptian,
                        isRequired = true,
                        leadingIcon = Icons.Filled.Phone,
                        isValid = phoneValid,
                        showValidCheck = phoneTouched || phone.isNotBlank(),
                        errorMessage = if ((phoneTouched || submitAttempted) && !phoneValid) strings.errInvalidPhoneEgyptian else null,
                        enforceLtr = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        onFocusLost = { phoneTouched = true },
                        inputTestTag = "checkout_phone_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(strings.paymentMethod, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
                        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy,
                        selectedLeadingIconColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = paymentMethod == "cod",
                            onClick = { paymentMethod = "cod" },
                            colors = chipColors,
                            leadingIcon = { Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(strings.cashOnDelivery) }
                        )
                        FilterChip(
                            selected = paymentMethod == "card",
                            onClick = { paymentMethod = "card" },
                            colors = chipColors,
                            leadingIcon = { Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(strings.cardOnDelivery) }
                        )
                    }

                    RoyalSectionDivider(accentColor = AccentSkyLightTop)

                    SummaryLine(strings.subtotal, formatPrice(subtotal, strings), bold = true)

                    RoyalGradientButton(
                        onClick = {
                            submitAttempted = true
                            nameTouched = true
                            phoneTouched = true
                            if (contactFormValid) {
                                showFulfillmentSheet = true
                            }
                        },
                        enabled = contactFormValid && !isPlacingOrder,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("place_order_button")
                    ) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.placeOrder, fontWeight = FontWeight.Bold, color = DawakWhite)
                    }
                }
            }
        }
    }

    if (showFulfillmentSheet) {
        FulfillmentCheckoutBottomSheet(
            subtotal = subtotal,
            deliveryFeeIfDelivery = deliveryFeeIfDelivery,
            savedAddresses = savedAddresses,
            address = address,
            onAddressChange = { address = it },
            isPlacingOrder = isPlacingOrder,
            strings = strings,
            onDismiss = { if (!isPlacingOrder) showFulfillmentSheet = false },
            onConfirm = { chosenFulfillment, finalAddress ->
                val cleanPhone = BookingDateTimeUtils.normalizeWesternDigits(phone).filter { it.isDigit() }
                onConfirmOrderWithFulfillment(
                    name.trim(),
                    cleanPhone,
                    finalAddress.trim(),
                    paymentMethod,
                    chosenFulfillment
                ) {
                    showFulfillmentSheet = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FulfillmentCheckoutBottomSheet(
    subtotal: Double,
    deliveryFeeIfDelivery: Double,
    savedAddresses: List<String>,
    address: String,
    onAddressChange: (String) -> Unit,
    isPlacingOrder: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirm: (fulfillment: String, finalAddress: String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFulfillment by remember { mutableStateOf(OrderFulfillment.DELIVERY) }
    var addressTouched by remember { mutableStateOf(false) }
    var confirmAttempted by remember { mutableStateOf(false) }

    val isDelivery = selectedFulfillment == OrderFulfillment.DELIVERY
    val addressValid = !isDelivery || address.trim().length >= 4
    val effectiveDeliveryFee = if (isDelivery) deliveryFeeIfDelivery else 0.0
    val effectiveTotal = subtotal + effectiveDeliveryFee

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        contentColor = dawakHeadingColor(isDark),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.fulfillmentTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )

            // Option 1: Home delivery
            FulfillmentChoiceCard(
                title = strings.fulfillmentHomeDelivery,
                subtitle = strings.fulfillmentHomeDeliverySub,
                badgeText = if (deliveryFeeIfDelivery == 0.0) strings.freeDelivery else formatPrice(deliveryFeeIfDelivery, strings),
                badgeColor = if (deliveryFeeIfDelivery == 0.0) OfferGreen else DawakBrightBlue,
                icon = Icons.Filled.LocalShipping,
                selected = isDelivery,
                accentColor = DawakBrightBlue,
                testTagName = "fulfillment_option_delivery",
                onClick = { selectedFulfillment = OrderFulfillment.DELIVERY }
            )

            // Option 2: Pick up from the pharmacy
            FulfillmentChoiceCard(
                title = strings.fulfillmentPharmacyPickup,
                subtitle = strings.fulfillmentPharmacyPickupSub,
                badgeText = strings.orderPickupNoFee,
                badgeColor = AccentEmerald,
                icon = Icons.Filled.Storefront,
                selected = !isDelivery,
                accentColor = AccentEmerald,
                testTagName = "fulfillment_option_pickup",
                onClick = { selectedFulfillment = OrderFulfillment.PICKUP }
            )

            // Delivery Address section — ONLY shown for Home Delivery; Pickup needs no address
            AnimatedVisibility(
                visible = isDelivery,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (savedAddresses.isNotEmpty()) {
                        Text(
                            text = strings.fulfillmentUsingSavedAddress,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakSecondaryTextColor(isDark)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedAddresses, key = { it }) { saved ->
                                val isCurrent = address.trim() == saved
                                AssistChip(
                                    onClick = { onAddressChange(saved) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (isCurrent) {
                                            DawakBrightBlue.copy(alpha = 0.24f)
                                        } else {
                                            DawakBrightBlue.copy(alpha = 0.10f)
                                        },
                                        labelColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                                    ),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(saved, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.fulfillmentNoAddressPrompt,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                        )
                    }

                    DawakTextField(
                        value = address,
                        onValueChange = onAddressChange,
                        label = strings.deliveryAddress,
                        placeholder = strings.newAddressHint,
                        isRequired = true,
                        leadingIcon = Icons.Filled.LocationOn,
                        isValid = addressValid,
                        showValidCheck = addressTouched || address.isNotBlank(),
                        errorMessage = if ((addressTouched || confirmAttempted) && !addressValid) strings.errInvalidAddress else null,
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        onFocusLost = { addressTouched = true },
                        inputTestTag = "checkout_fulfillment_address_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            RoyalSectionDivider(accentColor = AccentSkyLightTop)

            SummaryLine(strings.subtotal, formatPrice(subtotal, strings))
            SummaryLine(
                label = strings.deliveryFee,
                value = when {
                    !isDelivery -> strings.orderPickupNoFee
                    effectiveDeliveryFee == 0.0 -> strings.freeDelivery
                    else -> formatPrice(effectiveDeliveryFee, strings)
                },
                accentValueColor = if (effectiveDeliveryFee == 0.0) OfferGreen else null
            )
            SummaryLine(strings.total, formatPrice(effectiveTotal, strings), bold = true)

            RoyalGradientButton(
                onClick = {
                    confirmAttempted = true
                    addressTouched = true
                    if (addressValid && !isPlacingOrder) {
                        onConfirm(
                            selectedFulfillment,
                            if (isDelivery) address.trim() else ""
                        )
                    }
                },
                enabled = addressValid && !isPlacingOrder,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_fulfillment_order_button")
            ) {
                if (isPlacingOrder) {
                    CircularProgressIndicator(
                        color = DawakWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Icon(
                        imageVector = if (isDelivery) Icons.Filled.LocalShipping else Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = DawakWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = "${strings.fulfillmentConfirmOrder} • ${formatPrice(effectiveTotal, strings)}",
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }
        }
    }
}

@Composable
private fun FulfillmentChoiceCard(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    testTagName: String,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else accentColor.copy(alpha = if (isDark) 0.24f else 0.18f),
        label = "fulfillmentBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && isDark -> accentColor.copy(alpha = 0.22f)
            selected -> accentColor.copy(alpha = 0.11f)
            isDark -> Color(0xFF10243E).copy(alpha = 0.72f)
            else -> Color(0xFFF6FAFF)
        },
        label = "fulfillmentBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) accentColor else accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) DawakWhite else accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = dawakSecondaryTextColor(isDark)
            )
            RoyalStatusBadge(label = badgeText, color = badgeColor)
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) accentColor else dawakSecondaryTextColor(isDark).copy(alpha = 0.45f),
                    shape = CircleShape
                )
                .background(if (selected) accentColor else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = DawakWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    bold: Boolean = false,
    accentValueColor: Color? = null
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) dawakHeadingColor(isDark) else dawakBodyColor(isDark)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = accentValueColor ?: if (bold) dawakPriceColor(isDark) else dawakHeadingColor(isDark)
        )
    }
}

@Composable
private fun OrderTrackingHistoryContent(
    orders: List<DisplayOrderItem>,
    language: AppLanguage,
    strings: Strings,
    listState: LazyListState,
    focusOrderId: String? = null,
    onConsumeFocusOrder: () -> Unit = {},
    showOrderConfirmedBanner: Boolean,
    onReorder: (DisplayOrderItem) -> Unit,
    onBrowseMedicines: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val bottomNavPadding = LocalBottomNavContentPadding.current
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }
    var selectedOrderForDetails by remember { mutableStateOf<DisplayOrderItem?>(null) }
    var highlightedOrderKey by remember { mutableStateOf<String?>(null) }

    if (orders.isEmpty()) {
        com.example.ui.components.HowToOrderGuide(
            strings = strings,
            onStartShopping = onBrowseMedicines
        )
        return
    }

    val activeOrders = remember(orders) {
        orders.filter { !OrderCloudStatus.isTerminal(it.status) }
    }
    val pastOrders = remember(orders) {
        orders.filter { OrderCloudStatus.isTerminal(it.status) }
    }

    LaunchedEffect(focusOrderId, activeOrders, pastOrders, showOrderConfirmedBanner) {
        val target = focusOrderId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val bannerOffset = if (showOrderConfirmedBanner && orders.isNotEmpty()) 1 else 0
        val activeIdx = activeOrders.indexOfFirst {
            it.cloudOrderId == target || it.stableKey == target || it.orderNumber == target
        }
        val pastIdx = if (activeIdx < 0) {
            pastOrders.indexOfFirst {
                it.cloudOrderId == target || it.stableKey == target || it.orderNumber == target
            }
        } else -1

        when {
            activeIdx >= 0 -> {
                highlightedOrderKey = activeOrders[activeIdx].stableKey
                listState.animateScrollToItem(bannerOffset + activeIdx)
            }
            pastIdx >= 0 -> {
                highlightedOrderKey = pastOrders[pastIdx].stableKey
                listState.animateScrollToItem(bannerOffset + activeOrders.size + 1 + pastIdx)
            }
        }
        onConsumeFocusOrder()
    }

    fun localizedOrderStatus(order: DisplayOrderItem): String = when (OrderCloudStatus.normalize(order.status)) {
        OrderCloudStatus.RECEIVED ->
            if (language == AppLanguage.AR) "تم استلام طلبك" else "Order Received"
        OrderCloudStatus.PREPARING ->
            if (language == AppLanguage.AR) "جاري تجهيز طلبك" else "Preparing Your Order"
        OrderCloudStatus.ON_THE_WAY ->
            if (language == AppLanguage.AR) "الطلب في الطريق" else "Order is on the way"
        OrderCloudStatus.READY_FOR_PICKUP ->
            if (language == AppLanguage.AR) "طلبك جاهز للاستلام" else "Your order is ready for pickup"
        OrderCloudStatus.DELIVERED ->
            if (language == AppLanguage.AR) "تم التسليم" else "Delivered"
        OrderCloudStatus.CANCELLED ->
            if (language == AppLanguage.AR) "تم إلغاء الطلب" else "Order Cancelled"
        else ->
            if (language == AppLanguage.AR) "تم استلام طلبك" else "Order Received"
    }

    @Composable
    fun OrderTrackingCard(order: DisplayOrderItem, idx: Int) {
        val itemsSummary = remember(order.itemsJson, language) {
            parseOrderItemsSummary(order.itemsJson, language)
        }
        val isPickup = order.fulfillment == OrderFulfillment.PICKUP
        val normStatus = OrderCloudStatus.normalize(order.status)
        val isDelivered = normStatus == OrderCloudStatus.DELIVERED
        val isCancelled = normStatus == OrderCloudStatus.CANCELLED
        val isFocused = highlightedOrderKey == order.stableKey
        val accentColor = when {
            isCancelled -> StatusError
            isDelivered -> AccentEmerald
            normStatus == OrderCloudStatus.PREPARING -> AccentGold
            isPickup || normStatus == OrderCloudStatus.READY_FOR_PICKUP -> AccentTurquoise
            else -> AccentSkyLightTop
        }

        RoyalGlassCard(
            cornerRadius = 22.dp,
            isHighlighted = isFocused,
            accentColor = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .royalStaggeredEntrance(idx)
                .testTag("order_tracking_card_${order.cloudOrderId.ifBlank { order.stableKey }}")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DawakHorizontalLogo(
                        height = 28.dp,
                        cornerRadius = 10.dp,
                        contentDescription = strings.pharmacyName
                    )
                    RoyalStatusBadge(
                        label = if (isPickup) strings.fulfillmentPharmacyPickup else strings.fulfillmentHomeDelivery,
                        color = if (isPickup) AccentTurquoise else DawakBrightBlue
                    )
                }

                RoyalSectionDivider(accentColor = accentColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "#${order.orderNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        Text(
                            text = dateFormat.format(Date(order.createdAtMillis)),
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                    Text(
                        text = if (order.totalAmount > 0) formatPrice(order.totalAmount, strings) else strings.uploadPrescription,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakPriceColor(isDark)
                    )
                }

                LiveOrderStatusBanner(
                    status = order.status,
                    language = language
                )

                RoyalSectionDivider(accentColor = accentColor)

                itemsSummary.forEach { line ->
                    Text(
                        text = "• $line",
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakBodyColor(isDark)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPickup) Icons.Filled.Storefront else Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = dawakSecondaryTextColor(isDark),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isPickup) strings.fulfillmentPharmacyPickup else order.address,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onReorder(order) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AccentSkyLightTop.copy(alpha = 0.50f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.reorder, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = maxOf(bottomNavPadding, 16.dp)
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showOrderConfirmedBanner && orders.isNotEmpty()) {
            val latestOrder = orders.first()
            val isPickup = latestOrder.fulfillment == OrderFulfillment.PICKUP
            item(key = "order_confirmation_banner") {
                DawakOrderConfirmationBanner(
                    title = strings.orderPlacedToast,
                    subtitle = "${strings.pharmacyName} • ${strings.tagline}",
                    orderNumber = "#${latestOrder.orderNumber}",
                    statusLabel = localizedOrderStatus(latestOrder),
                    estimatedDeliveryLabel = strings.fulfillmentLabel,
                    estimatedDeliveryValue = if (isPickup) strings.fulfillmentPharmacyPickup else strings.fulfillmentHomeDelivery,
                    deliveryAddressLabel = if (isPickup) strings.fulfillmentLabel else strings.deliveryAddress,
                    deliveryAddressValue = if (isPickup) strings.fulfillmentPharmacyPickup else latestOrder.address,
                    trackOrderLabel = strings.trackOrder,
                    viewOrderDetailsLabel = strings.viewOrderDetails,
                    onTrackOrder = {
                        scope.launch {
                            listState.animateScrollToItem(1)
                        }
                    },
                    onViewOrderDetails = {
                        selectedOrderForDetails = latestOrder
                    }
                )
            }
        }

        if (activeOrders.isNotEmpty()) {
            itemsIndexed(activeOrders, key = { _, it -> "active_${it.stableKey}" }) { idx, order ->
                OrderTrackingCard(order = order, idx = idx)
            }
        }

        if (pastOrders.isNotEmpty()) {
            item(key = "past_orders_header") {
                Text(
                    text = if (language == AppLanguage.AR) "الطلبات السابقة" else "Past Orders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = dawakHeadingColor(isDark),
                    modifier = Modifier
                        .padding(top = if (activeOrders.isNotEmpty()) 8.dp else 0.dp, bottom = 2.dp)
                        .testTag("past_orders_section_header")
                )
            }
            itemsIndexed(pastOrders, key = { _, it -> "past_${it.stableKey}" }) { idx, order ->
                OrderTrackingCard(order = order, idx = idx + activeOrders.size)
            }
        }
    }

    selectedOrderForDetails?.let { order ->
        val isPickup = order.fulfillment == OrderFulfillment.PICKUP
        val summary = remember(order.itemsJson, language) {
            parseOrderItemsSummary(order.itemsJson, language)
        }
        AlertDialog(
            onDismissRequest = { selectedOrderForDetails = null },
            containerColor = if (isDark) DawakDarkNavy else DawakWhite,
            title = {
                Text(
                    text = "${strings.orderReceiptTitle} • #${order.orderNumber}",
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${strings.fullName}: ${order.customerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = "${strings.phoneLabel}: ${order.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    Text(
                        text = "${strings.fulfillmentLabel}: ${if (isPickup) strings.fulfillmentPharmacyPickup else strings.fulfillmentHomeDelivery}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPickup) AccentTurquoise else DawakBrightBlue
                    )
                    if (!isPickup && order.address.isNotBlank()) {
                        Text(
                            text = "${strings.deliveryAddress}: ${order.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                    RoyalSectionDivider(accentColor = AccentSkyLightTop)
                    summary.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakBodyColor(isDark)
                        )
                    }
                    if (order.totalAmount > 0) {
                        RoyalSectionDivider(accentColor = AccentSkyLightTop)
                        Text(
                            text = "${strings.total}: ${formatPrice(order.totalAmount, strings)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakPriceColor(isDark)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedOrderForDetails = null }) {
                    Text(strings.close, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun LiveOrderStatusBanner(
    status: String,
    language: AppLanguage
) {
    val isDark = LocalIsDarkTheme.current
    val normStatus = OrderCloudStatus.normalize(status)

    val statusColor by animateColorAsState(
        targetValue = when (normStatus) {
            OrderCloudStatus.DELIVERED -> StatusSuccess
            OrderCloudStatus.CANCELLED -> StatusError
            OrderCloudStatus.PREPARING -> AccentGold
            OrderCloudStatus.READY_FOR_PICKUP -> AccentTurquoise
            else -> DawakBrightBlue
        },
        label = "liveOrderStatusColor"
    )
    val icon = when (normStatus) {
        OrderCloudStatus.DELIVERED -> Icons.Filled.CheckCircle
        OrderCloudStatus.CANCELLED -> Icons.Filled.Cancel
        OrderCloudStatus.PREPARING -> Icons.Filled.Inventory2
        OrderCloudStatus.READY_FOR_PICKUP -> Icons.Filled.Storefront
        OrderCloudStatus.ON_THE_WAY -> Icons.Filled.LocalShipping
        else -> Icons.Filled.HourglassTop
    }
    val statusText = when (normStatus) {
        OrderCloudStatus.RECEIVED ->
            if (language == AppLanguage.AR) "تم استلام طلبك" else "Order Received"
        OrderCloudStatus.PREPARING ->
            if (language == AppLanguage.AR) "جاري تجهيز طلبك" else "Preparing Your Order"
        OrderCloudStatus.ON_THE_WAY ->
            if (language == AppLanguage.AR) "الطلب في الطريق" else "Order is on the way"
        OrderCloudStatus.READY_FOR_PICKUP ->
            if (language == AppLanguage.AR) "طلبك جاهز للاستلام" else "Your order is ready for pickup"
        OrderCloudStatus.DELIVERED ->
            if (language == AppLanguage.AR) "تم التسليم" else "Delivered"
        OrderCloudStatus.CANCELLED ->
            if (language == AppLanguage.AR) "تم إلغاء الطلب" else "Order Cancelled"
        else ->
            if (language == AppLanguage.AR) "تم استلام طلبك" else "Order Received"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(statusColor.copy(alpha = if (isDark) 0.18f else 0.11f))
            .border(
                width = 1.dp,
                color = statusColor.copy(alpha = if (isDark) 0.42f else 0.30f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(statusColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = statusText,
                tint = DawakWhite,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (isDark) DawakWhite else DawakDarkNavy,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun parseOrderItemsSummary(itemsJson: String, language: AppLanguage): List<String> =
    try {
        val arr = JSONArray(itemsJson)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val nm = if (language == AppLanguage.AR && obj.optString("nameAr").isNotBlank()) {
                obj.optString("nameAr")
            } else {
                obj.optString("name")
            }
            "${obj.optInt("quantity", 1)}× $nm"
        }
    } catch (_: Exception) {
        emptyList()
    }
