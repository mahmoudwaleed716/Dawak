package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.supabase.BulkImportRowAction
import com.example.data.supabase.CatalogActivityLogEntry
import com.example.data.supabase.CustomProductRecord
import com.example.data.supabase.DawakCatalogCategory
import com.example.data.supabase.ManagedCatalogItem
import com.example.i18n.Strings
import com.example.ui.CatalogManagementUiState
import com.example.ui.components.DawakTextField
import com.example.ui.components.ProductImageBox
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Locale

@Composable
internal fun InlinePriceEditDialog(
    item: ManagedCatalogItem,
    isArabic: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirm: (price: Double, oldPrice: Double?) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var priceText by remember(item.stableRowKey) {
        mutableStateOf(formatDecimalInput(item.price))
    }
    var oldPriceText by remember(item.stableRowKey) {
        mutableStateOf(item.oldPrice?.let { formatDecimalInput(it) }.orEmpty())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedPrice = priceText.replace(",", ".").toDoubleOrNull()
    val parsedOldPrice = oldPriceText.trim().takeIf { it.isNotEmpty() }?.replace(",", ".")?.toDoubleOrNull()
    val discountPreview = if (parsedPrice != null && parsedOldPrice != null && parsedOldPrice > parsedPrice && parsedOldPrice > 0) {
        (((parsedOldPrice - parsedPrice) / parsedOldPrice) * 100.0).toInt().takeIf { it in 1..99 }
    } else null

    Dialog(onDismissRequest = onDismiss) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            elevatedSurface = true,
            isHighlighted = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.editPriceDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = item.nameAr.ifBlank { item.nameEn },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                DawakTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        errorMsg = null
                    },
                    label = strings.currentPriceLabel,
                    isRequired = true,
                    enforceLtr = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    inputTestTag = "inline_price_input",
                    modifier = Modifier.fillMaxWidth()
                )

                DawakTextField(
                    value = oldPriceText,
                    onValueChange = {
                        oldPriceText = it
                        errorMsg = null
                    },
                    label = strings.oldPriceOptionalLabel,
                    enforceLtr = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    inputTestTag = "inline_old_price_input",
                    modifier = Modifier.fillMaxWidth()
                )

                if (discountPreview != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoyalStatusBadge(label = "-$discountPreview%", color = StatusSuccess)
                        Text(
                            text = if (isArabic) "سيظهر كخصم مباشر للعملاء" else "Will display as a live discount badge",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSuccess
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusError
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel)
                    }
                    Spacer(Modifier.width(8.dp))
                    RoyalGradientButton(
                        onClick = {
                            val p = priceText.trim().replace(",", ".").toDoubleOrNull()
                            val opRaw = oldPriceText.trim()
                            val op = if (opRaw.isEmpty()) null else opRaw.replace(",", ".").toDoubleOrNull()
                            when {
                                p == null || p < 0.0 -> {
                                    errorMsg = if (isArabic) "يرجى إدخال سعر صحيح" else "Please enter a valid price"
                                }
                                opRaw.isNotEmpty() && (op == null || op <= p) -> {
                                    errorMsg = if (isArabic) "السعر القديم يجب أن يكون أكبر من السعر الحالي" else "Old price must be greater than current price"
                                }
                                else -> onConfirm(p, op)
                            }
                        },
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("inline_price_save_btn")
                    ) {
                        Text(strings.save, color = DawakWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProductPhotoActionDialog(
    item: ManagedCatalogItem,
    uploadProgress: Float?,
    isArabic: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Dialog(onDismissRequest = onDismiss) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            elevatedSurface = true,
            isHighlighted = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.productPhotoAction,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                Text(
                    text = item.nameAr.ifBlank { item.nameEn },
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isDark) DawakDarkNavy.copy(alpha = 0.7f) else DawakSkyBlue.copy(alpha = 0.4f))
                        .border(1.dp, DawakBrightBlue.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    ProductImageBox(
                        imageUrl = item.imageUrl,
                        section = item.category.section,
                        contentDescription = item.nameAr,
                        product = item.masterProduct,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (uploadProgress != null) {
                    LinearProgressIndicator(
                        progress = { uploadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = AccentCyan
                    )
                    Text(
                        text = if (isArabic) "جارٍ ضغط ورفع الصورة ${(uploadProgress * 100).toInt()}%..." else "Compressing & uploading ${(uploadProgress * 100).toInt()}%...",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan
                    )
                }

                RoyalGradientButton(
                    onClick = onPickGallery,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_dialog_gallery_btn")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pickFromGalleryAction, color = DawakWhite, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onTakeCamera,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_dialog_camera_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = DawakBrightBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.captureWithCameraAction, color = dawakHeadingColor(isDark), fontWeight = FontWeight.SemiBold)
                }

                if (item.imageUrl.isNotBlank()) {
                    TextButton(
                        onClick = onRemovePhoto,
                        modifier = Modifier.testTag("photo_dialog_remove_btn")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.removePhotoAction, color = StatusError, fontWeight = FontWeight.SemiBold)
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        }
    }
}

@Composable
internal fun CustomProductFormDialog(
    editingItem: ManagedCatalogItem?,
    formUploadProgress: Float?,
    isArabic: Boolean,
    strings: Strings,
    onPickGalleryForForm: ((String) -> Unit) -> Unit,
    onTakeCameraForForm: ((String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (CustomProductRecord, Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isEdit = editingItem != null && editingItem.isCustom

    var nameAr by remember(editingItem) { mutableStateOf(editingItem?.nameAr.orEmpty()) }
    var nameEn by remember(editingItem) { mutableStateOf(editingItem?.nameEn.orEmpty()) }
    var concentrationForm by remember(editingItem) { mutableStateOf(editingItem?.concentrationForm.orEmpty()) }
    var category by remember(editingItem) { mutableStateOf(editingItem?.category ?: DawakCatalogCategory.MEDICINE) }
    var packageType by remember(editingItem) { mutableStateOf(editingItem?.packageType.orEmpty()) }
    var strengthCode by remember(editingItem) { mutableStateOf(editingItem?.strengthCode.orEmpty()) }
    var priceText by remember(editingItem) {
        mutableStateOf(editingItem?.price?.let { formatDecimalInput(it) }.orEmpty())
    }
    var oldPriceText by remember(editingItem) {
        mutableStateOf(editingItem?.oldPrice?.let { formatDecimalInput(it) }.orEmpty())
    }
    var usesText by remember(editingItem) {
        mutableStateOf(editingItem?.uses?.joinToString(", ").orEmpty())
    }
    var available by remember(editingItem) { mutableStateOf(editingItem?.available ?: true) }
    var imageUrl by remember(editingItem) { mutableStateOf(editingItem?.imageUrl.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        RoyalGlassCard(
            cornerRadius = 26.dp,
            elevatedSurface = true,
            isHighlighted = true,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEdit) strings.editCustomMedicineTitle else strings.addNewMedicineAction,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = dawakHeadingColor(isDark)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                    }
                }

                HorizontalDivider(color = DawakBrightBlue.copy(alpha = 0.2f))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Image upload row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDark) DawakDarkNavy.copy(alpha = 0.7f) else DawakSkyBlue.copy(alpha = 0.4f))
                                .border(1.dp, DawakBrightBlue.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            ProductImageBox(
                                imageUrl = imageUrl,
                                section = category.section,
                                contentDescription = nameAr.ifBlank { nameEn },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (formUploadProgress != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(DawakDarkNavy.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        progress = { formUploadProgress.coerceIn(0.05f, 1f) },
                                        color = AccentCyan,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onPickGalleryForForm { url -> imageUrl = url } },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isArabic) "المعرض" else "Gallery", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onTakeCameraForForm { url -> imageUrl = url } },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isArabic) "كاميرا" else "Camera", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (imageUrl.isNotBlank()) {
                                TextButton(
                                    onClick = { imageUrl = "" },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(strings.removePhotoAction, color = StatusError, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    DawakTextField(
                        value = nameAr,
                        onValueChange = { nameAr = it; validationError = null },
                        label = strings.nameInArabicLabel,
                        isRequired = true,
                        inputTestTag = "custom_form_name_ar",
                        modifier = Modifier.fillMaxWidth()
                    )

                    DawakTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = strings.nameInEnglishLabel,
                        enforceLtr = true,
                        inputTestTag = "custom_form_name_en",
                        modifier = Modifier.fillMaxWidth()
                    )

                    DawakTextField(
                        value = concentrationForm,
                        onValueChange = { concentrationForm = it },
                        label = strings.concentrationFormLabel,
                        inputTestTag = "custom_form_concentration",
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.categoryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakHeadingColor(isDark)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DawakCatalogCategory.entries.forEach { cat ->
                                val selected = category == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { category = cat },
                                    label = {
                                        Text(if (isArabic) cat.labelAr else cat.labelEn)
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DawakBrightBlue.copy(alpha = 0.25f),
                                        selectedLabelColor = if (isDark) DawakWhite else DawakPrimaryBlue
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DawakTextField(
                            value = priceText,
                            onValueChange = { priceText = it; validationError = null },
                            label = strings.currentPriceLabel,
                            isRequired = true,
                            enforceLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "custom_form_price",
                            modifier = Modifier.weight(1f)
                        )
                        DawakTextField(
                            value = oldPriceText,
                            onValueChange = { oldPriceText = it; validationError = null },
                            label = strings.oldPriceOptionalLabel,
                            enforceLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "custom_form_old_price",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DawakTextField(
                            value = packageType,
                            onValueChange = { packageType = it },
                            label = strings.packageTypeLabel,
                            modifier = Modifier.weight(1f)
                        )
                        DawakTextField(
                            value = strengthCode,
                            onValueChange = { strengthCode = it },
                            label = strings.strengthCodeLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    DawakTextField(
                        value = usesText,
                        onValueChange = { usesText = it },
                        label = strings.usesCommaSeparatedLabel,
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        inputTestTag = "custom_form_uses",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (available) strings.available else strings.outOfStock,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (available) StatusSuccess else StatusError
                        )
                        Switch(
                            checked = available,
                            onCheckedChange = { available = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DawakWhite,
                                checkedTrackColor = StatusSuccess
                            )
                        )
                    }

                    if (!validationError.isNullOrBlank()) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError
                        )
                    }
                }

                HorizontalDivider(color = DawakBrightBlue.copy(alpha = 0.2f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel)
                    }
                    Spacer(Modifier.width(8.dp))
                    RoyalGradientButton(
                        onClick = {
                            val cleanAr = nameAr.trim()
                            val cleanEn = nameEn.trim()
                            val p = priceText.trim().replace(",", ".").toDoubleOrNull()
                            val opRaw = oldPriceText.trim()
                            val op = if (opRaw.isEmpty()) null else opRaw.replace(",", ".").toDoubleOrNull()
                            when {
                                cleanAr.isBlank() && cleanEn.isBlank() -> {
                                    validationError = if (isArabic) "الاسم بالعربية مطلوب" else "Arabic name is required"
                                }
                                p == null || p <= 0.0 -> {
                                    validationError = if (isArabic) "يرجى إدخال سعر صحيح أكبر من صفر" else "Valid price > 0 is required"
                                }
                                opRaw.isNotEmpty() && (op == null || op <= p) -> {
                                    validationError = if (isArabic) "السعر القديم يجب أن يكون أكبر من السعر الحالي" else "Old price must be greater than current price"
                                }
                                else -> {
                                    val uses = usesText.split(',', '،', ';').map { it.trim() }.filter { it.isNotEmpty() }
                                    val record = CustomProductRecord(
                                        id = editingItem?.id ?: 0L,
                                        nameAr = cleanAr.ifBlank { cleanEn },
                                        nameEn = cleanEn,
                                        concentrationForm = concentrationForm.trim(),
                                        category = category.key,
                                        packageType = packageType.trim(),
                                        strengthCode = strengthCode.trim(),
                                        price = p,
                                        oldPrice = op,
                                        available = available,
                                        uses = uses,
                                        imageUrl = imageUrl.trim()
                                    )
                                    onSave(record, isEdit)
                                }
                            }
                        },
                        enabled = formUploadProgress == null,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("custom_form_save_btn")
                    ) {
                        Text(strings.save, color = DawakWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ConfirmHideOrDeleteDialog(
    item: ManagedCatalogItem,
    isArabic: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val title = when {
        item.isCustom -> strings.deleteCustomProductAction
        item.hidden -> strings.showToCustomersAction
        else -> strings.hideFromCustomersAction
    }
    val message = when {
        item.isCustom -> if (isArabic) {
            "سيتم حذف المنتج المضاف \"${item.nameAr.ifBlank { item.nameEn }}\" نهائياً من التطبيق."
        } else {
            "This will permanently delete the custom product \"${item.nameEn.ifBlank { item.nameAr }}\"."
        }
        item.hidden -> if (isArabic) {
            "سيعود الدواء \"${item.nameAr.ifBlank { item.nameEn }}\" للظهور للعملاء في البحث والأقسام."
        } else {
            "\"${item.nameEn.ifBlank { item.nameAr }}\" will become visible to customers again."
        }
        else -> if (isArabic) {
            "سيتم إخفاء \"${item.nameAr.ifBlank { item.nameEn }}\" عن العملاء بدون مسح السجل الأصلي ويمكنك إظهاره في أي وقت."
        } else {
            "\"${item.nameEn.ifBlank { item.nameAr }}\" will be hidden from customers without altering the master catalog. You can restore it anytime."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("confirm_hide_or_delete_btn")) {
                Text(
                    text = title,
                    color = if (item.isCustom) StatusError else if (item.hidden) StatusSuccess else StatusWarning,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
internal fun BulkImportDialog(
    uiState: CatalogManagementUiState,
    isArabic: Boolean,
    strings: Strings,
    onDownloadTemplate: () -> Unit,
    onPickFile: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val preview = uiState.bulkPreview

    Dialog(
        onDismissRequest = { if (!uiState.isApplyingBulkImport) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        RoyalGlassCard(
            cornerRadius = 26.dp,
            elevatedSurface = true,
            isHighlighted = true,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.bulkImportAction,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = dawakHeadingColor(isDark)
                    )
                    IconButton(
                        onClick = onDismiss,
                        enabled = !uiState.isApplyingBulkImport
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                    }
                }

                HorizontalDivider(color = DawakBrightBlue.copy(alpha = 0.2f))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isArabic) {
                            "استورد ملف Excel (.xlsx) أو CSV لتعديل أسعار/توفر الأدوية الحالية (بواسطة الكود id أو الاسم) أو إضافة منتجات جديدة دفعة واحدة."
                        } else {
                            "Import an Excel (.xlsx) or CSV file to update master prices/availability (matched by id or exact name) or add new custom products in bulk."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDownloadTemplate,
                            enabled = !uiState.isApplyingBulkImport,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bulk_download_template_btn")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = AccentTurquoise, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.downloadCsvTemplateAction, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                        }

                        RoyalGradientButton(
                            onClick = onPickFile,
                            enabled = !uiState.isApplyingBulkImport && !uiState.isParsingBulkFile,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bulk_pick_file_btn")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.chooseExcelOrCsvAction, color = DawakWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (uiState.isParsingBulkFile) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(if (isArabic) "جارٍ فحص الصفوف ومطابقتها..." else "Validating & matching rows...")
                        }
                    }

                    if (uiState.isApplyingBulkImport && uiState.bulkProgress != null) {
                        val (done, total) = uiState.bulkProgress
                        val frac = if (total > 0) done.toFloat() / total.toFloat() else 0f
                        LinearProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = AccentTurquoise
                        )
                        Text(
                            text = if (isArabic) "جارٍ التطبيق: $done / $total" else "Applying: $done / $total",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentTurquoise
                        )
                    }

                    if (preview != null) {
                        if (!preview.parseError.isNullOrBlank()) {
                            Text(
                                text = preview.parseError,
                                color = StatusError,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoyalStatusBadge(
                                    label = "${if (isArabic) "تعديل" else "Overrides"}: ${preview.overrideCount}",
                                    color = AccentCyan
                                )
                                RoyalStatusBadge(
                                    label = "${if (isArabic) "جديد" else "New"}: ${preview.customCreateCount}",
                                    color = AccentPurpleTop
                                )
                                if (preview.invalidCount > 0) {
                                    RoyalStatusBadge(
                                        label = "${if (isArabic) "أخطاء" else "Errors"}: ${preview.invalidCount}",
                                        color = StatusError
                                    )
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(preview.rows, key = { it.rowNumber }) { row ->
                                    val badgeColor = when (row.action) {
                                        BulkImportRowAction.UPDATE_MASTER_OVERRIDE -> AccentCyan
                                        BulkImportRowAction.CREATE_CUSTOM_PRODUCT -> AccentPurpleTop
                                        BulkImportRowAction.INVALID -> StatusError
                                    }
                                    val badgeLabel = when (row.action) {
                                        BulkImportRowAction.UPDATE_MASTER_OVERRIDE -> if (isArabic) "تعديل #${row.matchedMasterId}" else "Override #${row.matchedMasterId}"
                                        BulkImportRowAction.CREATE_CUSTOM_PRODUCT -> if (isArabic) "إضافة جديد" else "New Custom"
                                        BulkImportRowAction.INVALID -> if (isArabic) "خطأ" else "Error"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = badgeColor.copy(alpha = if (isDark) 0.14f else 0.08f),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "#${row.rowNumber}  ${row.nameAr.ifBlank { row.nameEn }.ifBlank { row.matchedMasterName }}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = dawakHeadingColor(isDark),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                RoyalStatusBadge(label = badgeLabel, color = badgeColor)
                                            }
                                            if (!row.isValid) {
                                                Text(
                                                    text = if (isArabic) row.errorAr else row.errorEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusError
                                                )
                                            } else {
                                                Text(
                                                    text = buildString {
                                                        row.price?.let { append("${String.format(Locale.US, "%.2f", it)} ${strings.currency}") }
                                                        row.oldPrice?.let { append(" (old ${String.format(Locale.US, "%.2f", it)})") }
                                                        append(" • ")
                                                        append(if (row.available) strings.available else strings.outOfStock)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = dawakSecondaryTextColor(isDark)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = DawakBrightBlue.copy(alpha = 0.2f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !uiState.isApplyingBulkImport
                    ) {
                        Text(strings.cancel)
                    }
                    Spacer(Modifier.width(8.dp))
                    RoyalGradientButton(
                        onClick = onApply,
                        enabled = preview != null && preview.validCount > 0 && !uiState.isApplyingBulkImport,
                        cornerRadius = 14.dp,
                        modifier = Modifier.testTag("bulk_apply_valid_btn")
                    ) {
                        Text(
                            text = if (preview != null && preview.validCount > 0) {
                                "${strings.applyBulkImportAction} (${preview.validCount})"
                            } else strings.applyBulkImportAction,
                            color = DawakWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CategoryPercentagePriceDialog(
    isApplying: Boolean,
    progress: Pair<Int, Int>?,
    isArabic: Boolean,
    strings: Strings,
    onDismiss: () -> Unit,
    onApply: (DawakCatalogCategory, Double) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var selectedCategory by remember { mutableStateOf(DawakCatalogCategory.SKIN) }
    var percentText by remember { mutableStateOf("10") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        RoyalGlassCard(
            cornerRadius = 24.dp,
            elevatedSurface = true,
            isHighlighted = true,
            accentColor = AccentGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.categoryPriceAdjustAction,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = dawakHeadingColor(isDark)
                )

                Text(
                    text = strings.categoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakHeadingColor(isDark)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DawakCatalogCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { if (!isApplying) selectedCategory = cat },
                            label = { Text(if (isArabic) cat.labelAr else cat.labelEn) }
                        )
                    }
                }

                // Quick presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("-15", "-10", "-5", "+5", "+10", "+15").forEach { preset ->
                        FilterChip(
                            selected = percentText == preset || percentText == preset.removePrefix("+"),
                            onClick = {
                                if (!isApplying) {
                                    percentText = preset
                                    errorMsg = null
                                }
                            },
                            label = { Text("$preset%") }
                        )
                    }
                }

                DawakTextField(
                    value = percentText,
                    onValueChange = { percentText = it; errorMsg = null },
                    label = strings.percentageChangeLabel,
                    enabled = !isApplying,
                    enforceLtr = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    inputTestTag = "category_percent_input",
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (isArabic) {
                        "عند الخصم (نسبة سالبة) يتم حفظ السعر السابق تلقائياً كسعر قبل الخصم ليظهر للعملاء."
                    } else {
                        "Negative percentages automatically store the previous price as old_price so discounts appear live."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark)
                )

                if (isApplying && progress != null) {
                    val (done, total) = progress
                    val frac = if (total > 0) done.toFloat() / total.toFloat() else 0f
                    LinearProgressIndicator(
                        progress = { frac.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = AccentGold
                    )
                    Text(
                        text = if (isArabic) "تم تحديث $done / $total منتج..." else "Updated $done / $total items...",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentGold
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = StatusError, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, enabled = !isApplying) {
                        Text(strings.cancel)
                    }
                    Spacer(Modifier.width(8.dp))
                    RoyalGradientButton(
                        onClick = {
                            val pct = percentText.trim().replace("%", "").replace(",", ".").toDoubleOrNull()
                            if (pct == null || pct == 0.0 || pct !in -80.0..200.0) {
                                errorMsg = if (isArabic) "أدخل نسبة بين -80 و +200 (غير صفر)" else "Enter a non-zero % between -80 and +200"
                            } else {
                                onApply(selectedCategory, pct)
                            }
                        },
                        enabled = !isApplying,
                        cornerRadius = 14.dp,
                        modifier = Modifier.testTag("category_percent_apply_btn")
                    ) {
                        Text(strings.applyPercentageAction, color = DawakWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatalogActivityLogDialog(
    entries: List<CatalogActivityLogEntry>,
    isLoading: Boolean,
    error: String?,
    isArabic: Boolean,
    strings: Strings,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        RoyalGlassCard(
            cornerRadius = 26.dp,
            elevatedSurface = true,
            isHighlighted = true,
            accentColor = AccentPurpleTop,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = AccentPurpleTop)
                        Text(
                            text = strings.activityLogTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                    Row {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Filled.Refresh, contentDescription = strings.retryLoadingAction)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                        }
                    }
                }

                HorizontalDivider(color = DawakBrightBlue.copy(alpha = 0.2f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(14.dp)
                ) {
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AccentPurpleTop)
                            }
                        }
                        !error.isNullOrBlank() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(34.dp))
                                Text(error, color = StatusError, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        entries.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.noActivityLogYet,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(entries, key = { it.id }) { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.65f) else DawakSkyBlue.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, AccentPurpleTop.copy(alpha = 0.28f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = entry.targetName.ifBlank { "#${entry.targetId}" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = dawakHeadingColor(isDark),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                RoyalStatusBadge(
                                                    label = localizeActivityAction(entry.action, isArabic),
                                                    color = AccentCyan
                                                )
                                            }
                                            if (entry.summary.isNotBlank()) {
                                                Text(
                                                    text = entry.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = dawakSecondaryTextColor(isDark)
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = entry.actorName.ifBlank { entry.actorUid.take(10) },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AccentPurpleTop,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = entry.createdAt.replace("T", " ").take(16),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = dawakSecondaryTextColor(isDark)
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
    }
}

private fun localizeActivityAction(action: String, isArabic: Boolean): String = when (action) {
    "price_update" -> if (isArabic) "سعر" else "Price"
    "availability_toggle" -> if (isArabic) "توفر" else "Stock"
    "image_update" -> if (isArabic) "صورة" else "Photo"
    "image_remove" -> if (isArabic) "حذف صورة" else "Photo -"
    "hide_master" -> if (isArabic) "إخفاء" else "Hidden"
    "unhide_master" -> if (isArabic) "إظهار" else "Shown"
    "reset_override" -> if (isArabic) "استعادة" else "Reset"
    "create_custom" -> if (isArabic) "منتج جديد" else "Added"
    "update_custom" -> if (isArabic) "تعديل" else "Edited"
    "delete_custom" -> if (isArabic) "حذف" else "Deleted"
    "bulk_import" -> if (isArabic) "استيراد" else "Bulk"
    "bulk_price_percent" -> if (isArabic) "تعديل %" else "Bulk %"
    else -> action
}

private fun formatDecimalInput(value: Double): String =
    if (value % 1.0 == 0.0) String.format(Locale.US, "%.0f", value)
    else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
