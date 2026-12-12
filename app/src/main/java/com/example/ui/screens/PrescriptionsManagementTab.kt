package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.prescriptions.PrescriptionItem
import com.example.data.prescriptions.PrescriptionStatus
import com.example.data.promotions.PromotionsRepository
import com.example.i18n.Strings
import com.example.ui.components.ChatFullScreenImageDialog
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrescriptionsManagementTab(
    prescriptions: List<PrescriptionItem>,
    strings: Strings,
    onUpdateStatus: (PrescriptionItem, String) -> Unit,
    onLoadFullImageFile: suspend (PrescriptionItem) -> Result<File>,
    onOpenPatientChat: (PrescriptionItem) -> Unit,
    hasMorePrescriptions: Boolean = false,
    onLoadMorePrescriptions: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    var selectedFilter by remember { mutableStateOf("all") }
    var selectedPrescriptionId by remember { mutableStateOf<String?>(null) }
    var fullScreenTarget by remember { mutableStateOf<String?>(null) }

    val filteredList = remember(prescriptions, selectedFilter) {
        if (selectedFilter == "all") {
            prescriptions
        } else {
            prescriptions.filter { it.status == selectedFilter }
        }
    }

    val activePrescription = remember(prescriptions, selectedPrescriptionId) {
        selectedPrescriptionId?.let { id -> prescriptions.firstOrNull { it.id == id } }
    }

    val newCount = remember(prescriptions) {
        prescriptions.count { it.status == PrescriptionStatus.NEW }
    }

    val filters = remember(strings, newCount) {
        listOf(
            "all" to strings.periodAll,
            PrescriptionStatus.NEW to if (newCount > 0) "${strings.rxStatusNew} ($newCount)" else strings.rxStatusNew,
            PrescriptionStatus.REVIEWING to strings.rxStatusReviewing,
            PrescriptionStatus.READY to strings.rxStatusReady,
            PrescriptionStatus.DELIVERED to strings.rxStatusDelivered
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("owner_prescriptions_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (key, label) ->
                val isSelected = selectedFilter == key
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = key },
                    label = {
                        Text(
                            text = label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DawakBrightBlue,
                        selectedLabelColor = DawakWhite,
                        containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.7f) else DawakWhite.copy(alpha = 0.9f),
                        labelColor = dawakHeadingColor(isDark)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = DawakBrightBlue.copy(alpha = 0.3f),
                        selectedBorderColor = DawakBrightBlue
                    ),
                    modifier = Modifier.testTag("owner_rx_filter_$key")
                )
            }
        }

        if (filteredList.isEmpty()) {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_prescriptions_empty_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon3DBadge(
                        icon = Icons.Filled.Medication,
                        topColor = Healthcare3DPalette.MedicineTop,
                        bottomColor = Healthcare3DPalette.MedicineBottom,
                        size = 58.dp,
                        iconSize = 28.dp,
                        cornerRadius = 18.dp
                    )
                    Text(
                        text = strings.rxEmptyListTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.rxEmptyListSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            filteredList.forEach { rx ->
                PrescriptionRequestRowCard(
                    rx = rx,
                    strings = strings,
                    onClick = { selectedPrescriptionId = rx.id }
                )
            }
            if (hasMorePrescriptions) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = onLoadMorePrescriptions,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("owner_prescriptions_load_more_button")
                    ) {
                        Text(
                            text = strings.loadMoreItemsAction,
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    activePrescription?.let { rx ->
        PrescriptionDetailDialog(
            rx = rx,
            strings = strings,
            onDismiss = { selectedPrescriptionId = null },
            onUpdateStatus = { newStatus ->
                onUpdateStatus(rx, newStatus)
            },
            onLoadFullImageFile = { onLoadFullImageFile(rx) },
            onExpandFullScreen = { target ->
                fullScreenTarget = target
            },
            onOpenPatientChat = {
                selectedPrescriptionId = null
                onOpenPatientChat(rx)
            }
        )
    }

    fullScreenTarget?.let { target ->
        ChatFullScreenImageDialog(
            imageTarget = target,
            strings = strings,
            onDismiss = { fullScreenTarget = null }
        )
    }
}

@Composable
private fun PrescriptionRequestRowCard(
    rx: PrescriptionItem,
    strings: Strings,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val (statusLabel, statusColor) = prescriptionStatusVisual(rx.status, strings)
    val formattedTime = remember(rx.createdAtMillis) {
        formatPrescriptionDateTime(rx.createdAtMillis)
    }

    val cachedFile = remember(rx.id) {
        File(File(context.cacheDir, "prescriptions_cache"), "${rx.id}.jpg").takeIf { it.exists() }
    }
    val thumbBitmap = remember(rx.thumbnailBase64) {
        rx.thumbnailBase64.takeIf { it.isNotBlank() }?.let {
            PromotionsRepository.decodeBase64ToBitmap(it)
        }
    }

    RoyalGlassCard(
        cornerRadius = 18.dp,
        isHighlighted = rx.status == PrescriptionStatus.NEW,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("owner_prescription_card_${rx.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thumbnail preview
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DawakDeepestNavy.copy(alpha = 0.32f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    cachedFile != null -> {
                        SubcomposeAsyncImage(
                            model = cachedFile,
                            contentDescription = strings.rxCardTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    thumbBitmap != null -> {
                        Image(
                            bitmap = thumbBitmap.asImageBitmap(),
                            contentDescription = strings.rxCardTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = DawakSkyBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = rx.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = rx.phone,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = DawakBrightBlue
                        )
                    }
                    Text(
                        text = "•",
                        color = dawakSecondaryTextColor(isDark)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }

                if (rx.notes.isNotBlank()) {
                    Text(
                        text = rx.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PrescriptionDetailDialog(
    rx: PrescriptionItem,
    strings: Strings,
    onDismiss: () -> Unit,
    onUpdateStatus: (String) -> Unit,
    onLoadFullImageFile: suspend () -> Result<File>,
    onExpandFullScreen: (String) -> Unit,
    onOpenPatientChat: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var loadedFile by remember(rx.id) { mutableStateOf<File?>(null) }
    var isLoadingImage by remember(rx.id) { mutableStateOf(true) }
    var zoomScale by remember(rx.id) { mutableFloatStateOf(1f) }
    var zoomOffset by remember(rx.id) { mutableStateOf(Offset.Zero) }

    val thumbBitmap = remember(rx.thumbnailBase64) {
        rx.thumbnailBase64.takeIf { it.isNotBlank() }?.let {
            PromotionsRepository.decodeBase64ToBitmap(it)
        }
    }

    LaunchedEffect(rx.id) {
        isLoadingImage = true
        val res = onLoadFullImageFile()
        loadedFile = res.getOrNull()
        isLoadingImage = false
    }

    val (currentStatusLabel, currentStatusColor) = prescriptionStatusVisual(rx.status, strings)
    val formattedTime = remember(rx.createdAtMillis) {
        formatPrescriptionDateTime(rx.createdAtMillis)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = if (isDark) Color(0xFF0A233E) else DawakWhite,
                border = BorderStroke(
                    1.2.dp,
                    if (isDark) DawakBrightBlue.copy(alpha = 0.38f) else DawakPrimaryBlue.copy(alpha = 0.18f)
                ),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_prescription_detail_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon3DBadge(
                                icon = Icons.Filled.Medication,
                                topColor = Healthcare3DPalette.MedicineTop,
                                bottomColor = Healthcare3DPalette.MedicineBottom,
                                size = 42.dp,
                                iconSize = 22.dp,
                                cornerRadius = 13.dp
                            )
                            Column {
                                Text(
                                    text = strings.rxCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = currentStatusColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    border = BorderStroke(1.dp, currentStatusColor.copy(alpha = 0.45f)),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = currentStatusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = currentStatusColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("owner_rx_detail_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.cancel,
                                tint = dawakHeadingColor(isDark)
                            )
                        }
                    }

                    // Interactive zoomable full prescription image
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF041323))
                            .pointerInput(rx.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.2f) {
                                            zoomScale = 1f
                                            zoomOffset = Offset.Zero
                                        } else {
                                            zoomScale = 2.4f
                                        }
                                    }
                                )
                            }
                            .pointerInput(rx.id) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                    zoomScale = nextScale
                                    zoomOffset = if (nextScale <= 1.02f) {
                                        Offset.Zero
                                    } else {
                                        Offset(
                                            x = (zoomOffset.x + pan.x).coerceIn(-450f, 450f),
                                            y = (zoomOffset.y + pan.y).coerceIn(-450f, 450f)
                                        )
                                    }
                                }
                            }
                            .testTag("owner_rx_detail_image_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            loadedFile != null -> {
                                SubcomposeAsyncImage(
                                    model = loadedFile,
                                    contentDescription = strings.rxCardTitle,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = zoomOffset.x
                                            translationY = zoomOffset.y
                                        }
                                )
                            }
                            thumbBitmap != null -> {
                                Image(
                                    bitmap = thumbBitmap.asImageBitmap(),
                                    contentDescription = strings.rxCardTitle,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = zoomOffset.x
                                            translationY = zoomOffset.y
                                        }
                                )
                            }
                        }

                        if (isLoadingImage) {
                            CircularProgressIndicator(
                                color = DawakBrightBlue,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        // Top-end Full-screen expand button
                        Surface(
                            onClick = {
                                val target = loadedFile?.absolutePath
                                    ?: "rx:${rx.id}|${rx.chunkCount}|${rx.thumbnailBase64}"
                                onExpandFullScreen(target)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = DawakDarkNavy.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, DawakSkyBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .testTag("owner_rx_expand_fullscreen_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ZoomIn,
                                    contentDescription = null,
                                    tint = DawakWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.rxTapToZoomHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DawakWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Customer Details section
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.85f) else Color(0xFFF3F8FE),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) DawakPrimaryBlue.copy(alpha = 0.32f) else DawakPrimaryBlue.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.rxCustomerDetailsTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DawakBrightBlue
                            )

                            DetailInfoRow(
                                icon = Icons.Filled.Person,
                                label = strings.fullNameHint,
                                value = rx.name,
                                forceLtr = false,
                                isDark = isDark
                            )
                            DetailInfoRow(
                                icon = Icons.Filled.Phone,
                                label = strings.phoneHint,
                                value = rx.phone,
                                forceLtr = true,
                                isDark = isDark
                            )
                            if (rx.address.isNotBlank()) {
                                DetailInfoRow(
                                    icon = Icons.Filled.LocationOn,
                                    label = strings.deliveryAddressLabel,
                                    value = rx.address,
                                    forceLtr = false,
                                    isDark = isDark
                                )
                            }
                            DetailInfoRow(
                                icon = Icons.Filled.Schedule,
                                label = strings.preferredTimeLabel,
                                value = formattedTime,
                                forceLtr = true,
                                isDark = isDark
                            )
                        }
                    }

                    // Notes section
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.85f) else Color(0xFFF3F8FE),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) DawakPrimaryBlue.copy(alpha = 0.32f) else DawakPrimaryBlue.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.prescriptionNotesLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DawakBrightBlue
                            )
                            Text(
                                text = rx.notes.ifBlank { strings.rxNoNotesProvided },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (rx.notes.isNotBlank()) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark)
                            )
                        }
                    }

                    // Status Change Buttons (جديد / قيد المراجعة / جاهزة / اتسلّمت)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.rxChangeStatusTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )

                        val statusPairs = listOf(
                            listOf(
                                PrescriptionStatus.NEW to strings.rxStatusNew,
                                PrescriptionStatus.REVIEWING to strings.rxStatusReviewing
                            ),
                            listOf(
                                PrescriptionStatus.READY to strings.rxStatusReady,
                                PrescriptionStatus.DELIVERED to strings.rxStatusDelivered
                            )
                        )

                        statusPairs.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { (statusCode, statusTitle) ->
                                    val isCurrent = rx.status == statusCode
                                    val (_, accentColor) = prescriptionStatusVisual(statusCode, strings)
                                    Surface(
                                        onClick = {
                                            if (!isCurrent) {
                                                onUpdateStatus(statusCode)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isCurrent) {
                                            accentColor
                                        } else if (isDark) {
                                            DawakDarkNavy
                                        } else {
                                            Color(0xFFF2F7FD)
                                        },
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (isCurrent) accentColor else accentColor.copy(alpha = 0.42f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("owner_rx_status_btn_$statusCode")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = DawakWhite,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = statusTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) DawakWhite else accentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = if (isDark) DawakPrimaryBlue.copy(alpha = 0.25f) else DawakPrimaryBlue.copy(alpha = 0.12f)
                    )

                    // Open Patient Chat button
                    RoyalGradientButton(
                        onClick = onOpenPatientChat,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("owner_rx_open_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            tint = DawakWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.rxOpenPatientChatAction,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    forceLtr: Boolean,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DawakBrightBlue,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = dawakSecondaryTextColor(isDark)
        )
        if (forceLtr) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakHeadingColor(isDark),
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun prescriptionStatusVisual(status: String, strings: Strings): Pair<String, Color> {
    return when (status) {
        PrescriptionStatus.REVIEWING -> strings.rxStatusReviewing to StatusWarning
        PrescriptionStatus.READY -> strings.rxStatusReady to AccentTurquoise
        PrescriptionStatus.DELIVERED -> strings.rxStatusDelivered to StatusSuccess
        else -> strings.rxStatusNew to DawakBrightBlue
    }
}

private fun formatPrescriptionDateTime(millis: Long): String {
    return try {
        val sdf = SimpleDateFormat("yyyy/MM/dd • hh:mm a", Locale.US)
        sdf.format(Date(millis))
    } catch (_: Exception) {
        ""
    }
}
