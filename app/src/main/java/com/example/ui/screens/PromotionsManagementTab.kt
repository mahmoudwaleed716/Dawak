package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.local.ProductEntity
import com.example.data.promotions.PromotionItem
import com.example.data.promotions.PromotionsRepository
import com.example.i18n.Strings
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.DawakFieldLabel
import com.example.ui.components.DawakTextField
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.OfferPhotoCropDialog
import com.example.ui.components.PromotionArtworkBox
import com.example.ui.components.PromotionPlaceholderIllustration
import com.example.ui.components.PromotionPlaceholderType
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.dawakSettingsSwitchColors
import com.example.ui.components.formatPrice
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OfferOrange
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.BookingDateTimeUtils
import com.example.util.SearchNormalizer
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

// Solid 100% opaque gradient colors for the Edit / Add Promotion bottom sheet
private val PromoSheetDarkTop = Color(0xFF0B2540)
private val PromoSheetDarkBottom = Color(0xFF082B50)
private val PromoSheetLightTop = Color(0xFFFFFFFF)
private val PromoSheetLightBottom = Color(0xFFF3F9FF)

// Solid opaque card and border fills inside the sheet so zero background shows through
private val PromoSheetDarkSectionFill = Color(0xFF0E3156)
private val PromoSheetLightSectionFill = Color(0xFFEAF4FF)
private val PromoSheetDarkBorder = Color(0xFF285F96)
private val PromoSheetLightBorder = Color(0xFFBFD9F2)
private val PromoSheetScrimColor = Color(0f, 0f, 0f, 0.6f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromotionsManagementTabContent(
    promotions: List<PromotionItem>,
    products: List<ProductEntity>,
    language: AppLanguage,
    strings: Strings,
    onSavePromotion: (PromotionItem) -> Unit,
    onDeletePromotion: (String) -> Unit,
    onTogglePromotionActive: (String, Boolean) -> Unit,
    onMovePromotionOrder: (String, Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var editingPromotion by remember { mutableStateOf<PromotionItem?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    val sortedPromotions = remember(promotions) {
        promotions.sortedBy { it.order }
    }

    LazyColumn(
        userScrollEnabled = editingPromotion == null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_promotions_tab_list")
    ) {
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                isHighlighted = true,
                accentColor = OfferOrange,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon3DBadge(
                            icon = Icons.Filled.LocalOffer,
                            topColor = Healthcare3DPalette.CosmeticsTop,
                            bottomColor = Healthcare3DPalette.CosmeticsBottom,
                            size = 48.dp,
                            iconSize = 24.dp,
                            cornerRadius = 15.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.managePromotionsTab,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            Text(
                                text = strings.managePromotionsSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    RoyalGradientButton(
                        onClick = {
                            isCreatingNew = true
                            editingPromotion = PromotionItem(
                                id = "",
                                title = "",
                                price = 0.0,
                                oldPrice = null,
                                label = "",
                                productId = null,
                                order = sortedPromotions.size,
                                active = true
                            )
                        },
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("add_promotion_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = DawakWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.addPromotionAction,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                    }
                }
            }
        }

        if (sortedPromotions.isEmpty()) {
            item {
                RoyalGlassCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DawakEmptyState(
                        title = strings.noPromotionsYet,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            itemsIndexed(sortedPromotions, key = { _, it -> it.id }) { index, promo ->
                val linkedProduct = remember(promo.productId, products) {
                    promo.productId?.let { id -> products.firstOrNull { it.id == id } }
                }
                val decodedBitmap = remember(promo.imageBase64) {
                    PromotionsRepository.decodeBase64ToBitmap(promo.imageBase64)?.asImageBitmap()
                }
                val effectiveImageUrl = promo.imageUrl.ifBlank { linkedProduct?.imageUrl.orEmpty() }

                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    isHighlighted = promo.active,
                    accentColor = if (promo.active) AccentCyan else dawakSecondaryTextColor(isDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_promotion_card_${promo.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xF2F4F8FF))
                                    .border(1.dp, Color(0x8CAAF0FF), RoundedCornerShape(14.dp))
                                    .padding(6.dp)
                            ) {
                                PromotionArtworkBox(
                                    title = promo.title,
                                    placeholderType = promo.placeholderType,
                                    imageUrl = effectiveImageUrl,
                                    decodedBitmap = decodedBitmap,
                                    cornerRadius = 10.dp,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (promo.label.isNotBlank()) {
                                        Surface(
                                            color = OfferOrange,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = promo.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = DawakWhite,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (!promo.active) {
                                        Surface(
                                            color = StatusError.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = strings.promotionInactiveBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusError,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = promo.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formatPrice(promo.price, strings),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakPriceColor(isDark)
                                    )
                                    if (promo.oldPrice != null && promo.oldPrice > 0.0) {
                                        Text(
                                            text = formatPrice(promo.oldPrice, strings),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDecoration = TextDecoration.LineThrough
                                            ),
                                            color = dawakSecondaryTextColor(isDark)
                                        )
                                    }
                                }

                                if (linkedProduct != null) {
                                    Text(
                                        text = if (language == AppLanguage.AR) linkedProduct.nameAr else linkedProduct.nameEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Switch(
                                checked = promo.active,
                                onCheckedChange = { checked ->
                                    onTogglePromotionActive(promo.id, checked)
                                },
                                colors = dawakSettingsSwitchColors(isDark),
                                modifier = Modifier.testTag("toggle_promotion_active_${promo.id}")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onMovePromotionOrder(promo.id, true) },
                                    enabled = index > 0,
                                    modifier = Modifier.testTag("move_promotion_up_${promo.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = strings.promotionMoveUpDesc,
                                        tint = if (index > 0) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark).copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = { onMovePromotionOrder(promo.id, false) },
                                    enabled = index < sortedPromotions.lastIndex,
                                    modifier = Modifier.testTag("move_promotion_down_${promo.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = strings.promotionMoveDownDesc,
                                        tint = if (index < sortedPromotions.lastIndex) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark).copy(alpha = 0.35f)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isCreatingNew = false
                                        editingPromotion = promo
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("edit_promotion_${promo.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.editProfileAction, style = MaterialTheme.typography.labelMedium)
                                }

                                IconButton(
                                    onClick = { onDeletePromotion(promo.id) },
                                    modifier = Modifier.testTag("delete_promotion_${promo.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = strings.delete,
                                        tint = StatusError
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPromotion?.let { initialPromo ->
        PromotionEditorBottomSheet(
            initialPromotion = initialPromo,
            isNew = isCreatingNew,
            products = products,
            language = language,
            strings = strings,
            onDismiss = { editingPromotion = null },
            onSave = { updated ->
                onSavePromotion(updated)
                editingPromotion = null
            }
        )
    }
}

/**
 * Fully opaque bottom sheet modal used for both "Edit Promotion" (تعديل العرض)
 * and "Add Promotion" (إضافة عرض جديد).
 *
 * - Solid opaque background gradient:
 *   Dark mode: `#0B2540` to `#082B50`
 *   Light mode: `#FFFFFF` to `#F3F9FF`
 * - Dark scrim (`rgba(0,0,0,0.6)`) behind the sheet that blocks touches/scrolling on the list
 *   underneath and closes the sheet when tapped.
 * - Full-window Popup layer (`zIndex` above bottom navigation bar & dashboard content) so the bottom
 *   nav never overlaps the Save button.
 * - Max height ~90% of screen, fixed header (title + close X button), single vertical scroll body
 *   with 16dp spacing, and fixed footer holding the Save ("حفظ") button with safe-area & IME padding.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PromotionEditorBottomSheet(
    initialPromotion: PromotionItem,
    isNew: Boolean,
    products: List<ProductEntity>,
    language: AppLanguage,
    strings: Strings,
    onDismiss: () -> Unit,
    onSave: (PromotionItem) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()

    var title by remember(initialPromotion.id) { mutableStateOf(initialPromotion.title) }
    var priceText by remember(initialPromotion.id) {
        mutableStateOf(
            if (initialPromotion.price > 0.0) {
                if (initialPromotion.price % 1.0 == 0.0) initialPromotion.price.toInt().toString()
                else initialPromotion.price.toString()
            } else ""
        )
    }
    var oldPriceText by remember(initialPromotion.id) {
        mutableStateOf(
            initialPromotion.oldPrice?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var label by remember(initialPromotion.id) { mutableStateOf(initialPromotion.label) }
    var imageUrl by remember(initialPromotion.id) { mutableStateOf(initialPromotion.imageUrl) }
    var imageBase64 by remember(initialPromotion.id) { mutableStateOf(initialPromotion.imageBase64) }
    var placeholderType by remember(initialPromotion.id) {
        mutableStateOf(
            PromotionsRepository.inferPlaceholderType(initialPromotion.placeholderType, initialPromotion.title)
        )
    }
    var userManuallyPickedPlaceholder by remember(initialPromotion.id) {
        mutableStateOf(initialPromotion.placeholderType.isNotBlank())
    }
    var linkedProductId by remember(initialPromotion.id) { mutableStateOf(initialPromotion.productId) }
    var active by remember(initialPromotion.id) { mutableStateOf(initialPromotion.active) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isSavingCrop by remember { mutableStateOf(false) }
    var photoError by remember(initialPromotion.id) { mutableStateOf<String?>(null) }
    var cropCandidateBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showProductPickerDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            cropCandidateBitmap?.recycle()
            cropCandidateBitmap = null
        }
    }

    val linkedProduct = remember(linkedProductId, products) {
        linkedProductId?.let { id -> products.firstOrNull { it.id == id } }
    }

    BackHandler(enabled = true) {
        when {
            cropCandidateBitmap != null && !isSavingCrop -> {
                cropCandidateBitmap?.recycle()
                cropCandidateBitmap = null
            }
            showProductPickerDialog -> showProductPickerDialog = false
            else -> onDismiss()
        }
    }

    val loadPickedImageForCrop: (Uri) -> Unit = { uri ->
        isCompressingPhoto = true
        photoError = null
        scope.launch {
            val decoded = PromotionsRepository.decodeImageUriForCrop(context, uri)
            if (decoded != null) {
                cropCandidateBitmap?.recycle()
                cropCandidateBitmap = decoded
            } else {
                photoError = if (language == AppLanguage.AR) {
                    "تعذّر قراءة الصورة المختارة. تأكد من سلامة الملف أو اختر صورة أخرى."
                } else {
                    "Could not read the selected image. Please try another photo."
                }
            }
            isCompressingPhoto = false
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            loadPickedImageForCrop(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            loadPickedImageForCrop(uri)
        }
    }

    val launchCameraCapture = {
        runCatching {
            val dir = File(context.cacheDir, "chat_media").apply { mkdirs() }
            val photoFile = File(dir, "promo_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            pendingCameraUri = uri
            photoError = null
            cameraLauncher.launch(uri)
        }.onFailure {
            photoError = if (language == AppLanguage.AR) {
                "تعذّر فتح الكاميرا على هذا الجهاز."
            } else {
                "Could not open camera on this device."
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            photoError = if (language == AppLanguage.AR) {
                "يلزم السماح بصلاحية الكاميرا لالتقاط صورة العرض."
            } else {
                "Camera permission is required to take an offer photo."
            }
        }
    }

    val parsedPrice = BookingDateTimeUtils.normalizeWesternDigits(priceText).toDoubleOrNull()
    val parsedOldPrice = BookingDateTimeUtils.normalizeWesternDigits(oldPriceText).toDoubleOrNull()?.takeIf { it > 0.0 }
    val isValid = title.trim().length >= 2 &&
        parsedPrice != null &&
        parsedPrice > 0.0 &&
        !isCompressingPhoto &&
        !isSavingCrop

    val decodedPreviewBitmap = remember(imageBase64) {
        PromotionsRepository.decodeBase64ToBitmap(imageBase64)?.asImageBitmap()
    }

    val sheetCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val sheetOpaqueGradient = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(PromoSheetDarkTop, PromoSheetDarkBottom))
        } else {
            Brush.verticalGradient(listOf(PromoSheetLightTop, PromoSheetLightBottom))
        }
    }
    val sheetBorderColor = if (isDark) PromoSheetDarkBorder else PromoSheetLightBorder
    val sectionCardFill = if (isDark) PromoSheetDarkSectionFill else PromoSheetLightSectionFill
    val dividerColor = if (isDark) PromoSheetDarkBorder.copy(alpha = 0.65f) else PromoSheetLightBorder

    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            excludeFromSystemGesture = false,
            clippingEnabled = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(100f)
                .testTag("promo_editor_overlay"),
            contentAlignment = Alignment.BottomCenter
        ) {
            val maxSheetHeight = maxHeight * 0.90f

            // 1) Dark scrim (rgba(0,0,0,0.6)) that blocks all touches/scrolls on the list underneath and closes on tap
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PromoSheetScrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("promo_editor_scrim")
            )

            // 2) SOLID, 100% opaque bottom sheet container (max ~90% screen height, rounded top corners, subtle border, soft shadow)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .heightIn(max = maxSheetHeight)
                    .imePadding()
                    .shadow(
                        elevation = 24.dp,
                        shape = sheetCornerShape,
                        clip = false
                    )
                    .clip(sheetCornerShape)
                    .background(brush = sheetOpaqueGradient, shape = sheetCornerShape)
                    .border(
                        width = 1.2.dp,
                        color = sheetBorderColor,
                        shape = sheetCornerShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* Consume taps inside the sheet so scrim doesn't trigger */ }
                    )
                    .navigationBarsPadding()
                    .testTag("promo_editor_sheet")
            ) {
                // Top drag handle pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isDark) Color(0xFF4B7FB3) else Color(0xFF94B8DC))
                    )
                }

                // Fixed Header: Title ("تعديل العرض" or "إضافة عرض جديد") + Close X button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isNew) strings.addPromotionAction else strings.editPromotionTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("promo_editor_title")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = CircleShape,
                        color = sectionCardFill,
                        border = BorderStroke(1.dp, sheetBorderColor)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("promo_editor_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.close,
                                tint = dawakHeadingColor(isDark)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = dividerColor)

                // Single Vertical Scroll Body with consistent 16dp spacing and clean 1-6 field order
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1) Linked product
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DawakFieldLabel(
                            label = strings.promotionLinkProductLabel,
                            optionalText = strings.optionalTag
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = sectionCardFill,
                            border = BorderStroke(1.2.dp, sheetBorderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (linkedProduct != null) {
                                        if (language == AppLanguage.AR) linkedProduct.nameAr else linkedProduct.nameEn
                                    } else {
                                        strings.promotionNoProductLinked
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (linkedProduct != null) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (linkedProduct != null) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showProductPickerDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, DawakBrightBlue),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("promo_pick_inventory_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Inventory2,
                                            contentDescription = null,
                                            tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.promotionPickFromInventory,
                                            fontWeight = FontWeight.SemiBold,
                                            color = dawakHeadingColor(isDark)
                                        )
                                    }
                                    if (linkedProductId != null) {
                                        TextButton(
                                            onClick = {
                                                val prevLinkedUrl = linkedProduct?.imageUrl.orEmpty()
                                                linkedProductId = null
                                                if (imageUrl == prevLinkedUrl) {
                                                    imageUrl = ""
                                                }
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("promo_unlink_product_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LinkOff,
                                                contentDescription = null,
                                                tint = StatusError,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.promotionUnlinkProduct,
                                                color = StatusError,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2) Offer image with "من المعرض" and "الكاميرا" buttons + conditional Placeholder Type selector
                    val effectivePreviewUrl = imageUrl.trim()
                        .takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
                        ?: linkedProduct?.imageUrl?.trim()?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
                        .orEmpty()
                    val showPlaceholderTypeSelector = decodedPreviewBitmap == null &&
                        effectivePreviewUrl.isBlank() &&
                        linkedProductId == null

                    Column(modifier = Modifier.fillMaxWidth()) {
                        DawakFieldLabel(
                            label = strings.promotionCustomImageLabel,
                            optionalText = strings.optionalTag
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = sectionCardFill,
                            border = BorderStroke(1.2.dp, sheetBorderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Live preview using the exact same soft light panel style used on Home
                                    Box(
                                        modifier = Modifier
                                            .size(112.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color(0xF2F4F8FF))
                                            .border(1.dp, Color(0x8CAAF0FF), RoundedCornerShape(18.dp))
                                            .padding(8.dp)
                                            .testTag("promo_editor_live_preview"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCompressingPhoto || isSavingCrop) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(28.dp),
                                                    color = DawakPrimaryBlue,
                                                    strokeWidth = 2.5.dp
                                                )
                                                Text(
                                                    text = if (language == AppLanguage.AR) "جارٍ التحميل..." else "Loading...",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DawakDarkNavy,
                                                    maxLines = 1
                                                )
                                            }
                                        } else {
                                            PromotionArtworkBox(
                                                title = title,
                                                placeholderType = placeholderType,
                                                imageUrl = effectivePreviewUrl,
                                                decodedBitmap = decodedPreviewBitmap,
                                                cornerRadius = 12.dp,
                                                contentScale = ContentScale.Fit,
                                                showShimmerOnLoad = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    photoError = null
                                                    galleryLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                enabled = !isCompressingPhoto && !isSavingCrop,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.2.dp, sheetBorderColor),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("promo_upload_gallery_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = strings.uploadFromGallery,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dawakHeadingColor(isDark),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    photoError = null
                                                    val hasPerm = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.CAMERA
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (hasPerm) {
                                                        launchCameraCapture()
                                                    } else {
                                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                    }
                                                },
                                                enabled = !isCompressingPhoto && !isSavingCrop,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.2.dp, sheetBorderColor),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("promo_take_camera_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CameraAlt,
                                                    contentDescription = null,
                                                    tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = strings.takeCameraPhoto,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dawakHeadingColor(isDark),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (imageBase64.isNotBlank() || imageUrl.isNotBlank()) {
                                            TextButton(
                                                onClick = {
                                                    imageBase64 = ""
                                                    imageUrl = ""
                                                    photoError = null
                                                },
                                                enabled = !isCompressingPhoto && !isSavingCrop,
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = strings.removeImage,
                                                    color = StatusError,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (photoError != null) {
                                    Surface(
                                        color = StatusError.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("promo_photo_error_banner")
                                    ) {
                                        Text(
                                            text = photoError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusError,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                // "نوع الصورة المؤقتة / Placeholder type" selector shown ONLY when no image is uploaded or linked
                                if (showPlaceholderTypeSelector) {
                                    HorizontalDivider(thickness = 1.dp, color = dividerColor)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("promo_placeholder_type_selector"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.AR) "نوع الصورة المؤقتة" else "Placeholder type",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = dawakHeadingColor(isDark)
                                        )
                                        val selectedType = PromotionPlaceholderType.fromKeyOrGuess(placeholderType, title)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            PromotionPlaceholderType.entries.forEach { chipType ->
                                                val isSelected = selectedType == chipType
                                                val chipBg = if (isSelected) {
                                                    if (isDark) Color(0xFF144B82) else Color(0xFFD6ECFF)
                                                } else {
                                                    if (isDark) PromoSheetDarkTop else DawakWhite
                                                }
                                                val chipBorder = if (isSelected) {
                                                    AccentTurquoise
                                                } else {
                                                    sheetBorderColor
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = chipBg,
                                                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, chipBorder),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            placeholderType = chipType.key
                                                            userManuallyPickedPlaceholder = true
                                                        }
                                                        .testTag("promo_placeholder_chip_${chipType.key}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        PromotionPlaceholderIllustration(
                                                            type = chipType,
                                                            cornerRadius = 6.dp,
                                                            showContainerFrame = true,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                        Text(
                                                            text = if (language == AppLanguage.AR) chipType.labelAr else chipType.labelEn,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = dawakHeadingColor(isDark)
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

                    // 3) Title (label cleanly above field, unified DawakTextField)
                    DawakTextField(
                        value = title,
                        onValueChange = { newTitle ->
                            title = newTitle
                            if (!userManuallyPickedPlaceholder) {
                                placeholderType = PromotionsRepository.inferPlaceholderType("", newTitle)
                            }
                        },
                        label = strings.promotionTitleLabel,
                        placeholder = strings.promotionTitleLabel,
                        isRequired = true,
                        inputTestTag = "promo_title_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 4) Price and Old Price side by side with clear labels above each
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        DawakTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = "${strings.promotionPriceLabel} (${strings.currency})",
                            placeholder = "100",
                            isRequired = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "promo_price_input",
                            modifier = Modifier.weight(1f)
                        )

                        DawakTextField(
                            value = oldPriceText,
                            onValueChange = { oldPriceText = it },
                            label = strings.promotionOldPriceLabel,
                            placeholder = "125",
                            optionalLabel = strings.optionalTag,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "promo_old_price_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 5) Label (e.g. "خصم 20%")
                    DawakTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = strings.promotionBadgeLabel,
                        placeholder = if (language == AppLanguage.AR) "خصم 20% أو جديد" else "20% OFF or New",
                        optionalLabel = strings.optionalTag,
                        inputTestTag = "promo_label_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 6) "مفعّل في الصفحة الرئيسية" switch
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = sectionCardFill,
                        border = BorderStroke(1.2.dp, sheetBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.promotionActiveLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = active,
                                onCheckedChange = { active = it },
                                colors = dawakSettingsSwitchColors(isDark),
                                modifier = Modifier.testTag("promo_active_switch")
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = dividerColor)

                // 7) Fixed Footer holding the "حفظ / Save" button (always visible, never covered by bottom nav or keyboard)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    RoyalGradientButton(
                        onClick = {
                            val priceVal = parsedPrice ?: return@RoyalGradientButton
                            val promoId = initialPromotion.id.ifBlank {
                                "promo_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                            }
                            onSave(
                                initialPromotion.copy(
                                    id = promoId,
                                    title = title.trim(),
                                    imageUrl = imageUrl.trim(),
                                    imageBase64 = imageBase64.trim(),
                                    placeholderType = PromotionsRepository.inferPlaceholderType(placeholderType, title.trim()),
                                    price = priceVal,
                                    oldPrice = parsedOldPrice,
                                    label = label.trim(),
                                    productId = linkedProductId,
                                    active = active
                                )
                            )
                        },
                        enabled = isValid,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("promo_save_button")
                    ) {
                        Text(
                            text = strings.save,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite
                        )
                    }
                }
            }
        }
    }

    if (showProductPickerDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val filteredProducts = remember(searchQuery, products) {
            if (searchQuery.isBlank()) {
                products.take(60)
            } else {
                val normQ = SearchNormalizer.normalizeForSearch(searchQuery)
                products.filter { SearchNormalizer.matchesSearch(it, normQ, alreadyNormalized = true) }.take(60)
            }
        }

        AlertDialog(
            onDismissRequest = { showProductPickerDialog = false },
            containerColor = if (isDark) PromoSheetDarkTop else PromoSheetLightTop,
            titleContentColor = dawakHeadingColor(isDark),
            textContentColor = dawakHeadingColor(isDark),
            title = {
                Text(strings.promotionPickFromInventory, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DawakTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = strings.searchHint,
                        leadingIcon = Icons.Filled.Search,
                        singleLine = true,
                        inputTestTag = "promo_product_picker_search",
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { prod ->
                            val displayName = if (language == AppLanguage.AR) {
                                prod.nameAr.ifBlank { prod.nameEn }
                            } else {
                                prod.nameEn.ifBlank { prod.nameAr }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = sectionCardFill,
                                border = BorderStroke(1.dp, sheetBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        linkedProductId = prod.id
                                        if (title.isBlank()) {
                                            title = displayName
                                        }
                                        if (priceText.isBlank() && prod.price > 0.0) {
                                            priceText = if (prod.price % 1.0 == 0.0) prod.price.toInt().toString()
                                            else prod.price.toString()
                                        }
                                        if (imageUrl.isBlank() && prod.imageUrl.isNotBlank()) {
                                            imageUrl = prod.imageUrl
                                        }
                                        showProductPickerDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = dawakHeadingColor(isDark),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatPrice(prod.price, strings),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakPriceColor(isDark)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProductPickerDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    cropCandidateBitmap?.let { bmp ->
        OfferPhotoCropDialog(
            sourceBitmap = bmp,
            isSaving = isSavingCrop,
            language = language,
            strings = strings,
            onConfirmCrop = { offsetX, offsetY, zoom, viewportPx ->
                isSavingCrop = true
                photoError = null
                scope.launch {
                    val b64 = PromotionsRepository.cropAndCompressOfferBitmap(
                        source = bmp,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        zoom = zoom,
                        viewportSizePx = viewportPx
                    )
                    isSavingCrop = false
                    if (!b64.isNullOrBlank()) {
                        imageBase64 = b64
                        bmp.recycle()
                        cropCandidateBitmap = null
                    } else {
                        photoError = if (language == AppLanguage.AR) {
                            "تعذّر ضغط الصورة وحفظها. جرّب اختيار صورة أصغر."
                        } else {
                            "Failed to compress and prepare the photo. Please try a smaller image."
                        }
                        bmp.recycle()
                        cropCandidateBitmap = null
                    }
                }
            },
            onDismiss = {
                if (!isSavingCrop) {
                    cropCandidateBitmap?.recycle()
                    cropCandidateBitmap = null
                }
            }
        )
    }
}

