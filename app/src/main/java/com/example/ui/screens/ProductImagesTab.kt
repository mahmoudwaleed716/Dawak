package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import com.example.ui.components.DawakTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.buildProductImageQuery
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.i18n.Strings
import com.example.ui.ProductImageBatchState
import com.example.ui.components.DawakIconLogo
import com.example.ui.components.DawakPulseLoader
import com.example.ui.components.ProductImageBox
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OfferOrange
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSectionAccentColor
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductImagesTab(
    products: List<ProductEntity>,
    imageBatchState: ProductImageBatchState,
    language: AppLanguage,
    strings: Strings,
    onFetchMissingImages: () -> Unit,
    onPauseFetching: () -> Unit,
    onResumeFetching: () -> Unit,
    onApproveImage: (ProductEntity) -> Unit,
    onRemoveImage: (ProductEntity) -> Unit,
    onSearchAgain: (ProductEntity, String) -> Unit,
    onSetManualImageUrl: (ProductEntity, String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=Found, 1=Missing, 2=Needs review
    var search by remember { mutableStateOf("") }
    var targetProductForPhoto by remember { mutableStateOf<ProductEntity?>(null) }
    var customQueryDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pasteUrlDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = targetProductForPhoto
        if (uri != null && target != null) {
            onSetManualImageUrl(target, uri.toString())
        }
        targetProductForPhoto = null
    }

    val foundProducts = remember(products) {
        products.filter { it.imageStatus == ImageStatus.FOUND && it.imageUrl.isNotBlank() }
    }
    val needsReviewProducts = remember(products) {
        products.filter { it.imageStatus == ImageStatus.NEEDS_REVIEW && it.imageUrl.isNotBlank() }
    }
    val missingProducts = remember(products) {
        products.filter { it.imageStatus == ImageStatus.MISSING || it.imageUrl.isBlank() }
    }

    val totalCount = products.size
    val foundCount = foundProducts.size
    val catalogProgress = if (totalCount > 0) foundCount.toFloat() / totalCount.toFloat() else 0f

    val filteredList = remember(selectedFilter, foundProducts, missingProducts, needsReviewProducts, search) {
        val base = when (selectedFilter) {
            0 -> foundProducts
            1 -> missingProducts
            else -> needsReviewProducts
        }
        val normQ = com.example.util.SearchNormalizer.normalizeForSearch(search)
        if (normQ.isEmpty()) base
        else base.filter { com.example.util.SearchNormalizer.matchesSearch(it, normQ, alreadyNormalized = true) }
    }

    val pageSize = 50
    var currentPage by remember(selectedFilter, search) { mutableIntStateOf(0) }
    val totalPages = ((filteredList.size - 1).coerceAtLeast(0) / pageSize) + 1
    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val activeList = remember(filteredList, safePage) {
        val from = safePage * pageSize
        val to = (from + pageSize).coerceAtMost(filteredList.size)
        if (from >= filteredList.size) emptyList() else filteredList.subList(from, to)
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AccentPurpleTop.copy(alpha = if (isDark) 0.26f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy,
        containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakWhite.copy(alpha = 0.85f),
        labelColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary, Batch Runner & Progress Card
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                isHighlighted = true,
                accentGlow = true,
                accentColor = AccentPurpleTop,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = AccentPurpleTop
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.aiImageFinder,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                    }
                    Text(
                        text = strings.aiImageFinderSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    RoyalSectionDivider(accentColor = AccentPurpleTop)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.US, strings.imagesFoundProgressFormat, foundCount, totalCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) AccentCyan else DawakPrimaryBlue,
                            modifier = Modifier.testTag("images_found_progress_text")
                        )
                        if (imageBatchState.isRunning) {
                            Text(
                                text = if (imageBatchState.isPaused) {
                                    strings.pausedStatus
                                } else {
                                    "${imageBatchState.processed}/${imageBatchState.totalTargets}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (imageBatchState.isPaused) StatusWarning else dawakSecondaryTextColor(isDark)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { catalogProgress.coerceIn(0f, 1f) },
                        color = AccentPurpleTop,
                        trackColor = if (isDark) DawakDarkNavy else AccentPurpleTop.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .testTag("images_found_progress_bar")
                    )

                    if (imageBatchState.isRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DawakPulseLoader(size = 28.dp)
                            Text(
                                text = imageBatchState.currentProductName.ifBlank { strings.searchingImages },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalGradientButton(
                            onClick = {
                                when {
                                    !imageBatchState.isRunning -> onFetchMissingImages()
                                    imageBatchState.isPaused -> onResumeFetching()
                                    else -> onPauseFetching()
                                }
                            },
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fetch_missing_images_button")
                        ) {
                            val icon = when {
                                !imageBatchState.isRunning || imageBatchState.isPaused -> Icons.Filled.PlayArrow
                                else -> Icons.Filled.Pause
                            }
                            val label = when {
                                !imageBatchState.isRunning -> strings.fetchMissingImages
                                imageBatchState.isPaused -> strings.resumeFetching
                                else -> strings.pauseFetching
                            }
                            Icon(icon, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, fontWeight = FontWeight.SemiBold, color = DawakWhite)
                        }
                    }

                    if (!imageBatchState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = imageBatchState.errorMessage,
                            color = StatusError,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Copyright & Accuracy Owner Notice
        item {
            RoyalGlassCard(
                cornerRadius = 18.dp,
                accentColor = OfferOrange,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = OfferOrange,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.imageReviewNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakBodyColor(isDark)
                    )
                }
            }
        }

        // Status Tabs: Found, Missing, Needs Review
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == 0,
                    onClick = { selectedFilter = 0 },
                    colors = chipColors,
                    modifier = Modifier.testTag("images_tab_found"),
                    label = { Text("${strings.foundTab} (${foundProducts.size})") }
                )
                FilterChip(
                    selected = selectedFilter == 1,
                    onClick = { selectedFilter = 1 },
                    colors = chipColors,
                    modifier = Modifier.testTag("images_tab_missing"),
                    label = { Text("${strings.missingTab} (${missingProducts.size})") }
                )
                FilterChip(
                    selected = selectedFilter == 2,
                    onClick = { selectedFilter = 2 },
                    colors = chipColors,
                    modifier = Modifier.testTag("images_tab_needs_review"),
                    label = { Text("${strings.needsReviewTab} (${needsReviewProducts.size})") }
                )
            }
        }

        // Filter search inside active sub-tab
        item {
            DawakTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = strings.searchHint,
                leadingIcon = Icons.Filled.Search,
                singleLine = true,
                inputTestTag = "images_search_field",
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeList.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DawakIconLogo(size = 56.dp, alpha = 0.42f)
                    Text(
                        text = strings.noImagesInCategory,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(activeList, key = { "img_${it.id}" }) { prod ->
                val isBusy = imageBatchState.searchingSingleId == prod.id
                ProductImageReviewCard(
                    product = prod,
                    isBusy = isBusy,
                    language = language,
                    strings = strings,
                    onApprove = { onApproveImage(prod) },
                    onRemove = { onRemoveImage(prod) },
                    onSearchAgain = { customQueryDialogProduct = prod },
                    onPasteUrl = { pasteUrlDialogProduct = prod },
                    onUpload = {
                        targetProductForPhoto = prod
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            if (totalPages > 1) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (safePage > 0) currentPage = safePage - 1 },
                            enabled = safePage > 0
                        ) {
                            Text(strings.previousPage)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("${safePage + 1} / $totalPages (${filteredList.size})", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 },
                            enabled = safePage < totalPages - 1
                        ) {
                            Text(strings.nextPage)
                        }
                    }
                }
            }
        }
    }

    // Custom Search Query Dialog
    customQueryDialogProduct?.let { prod ->
        var queryText by remember(prod.id) { mutableStateOf(buildProductImageQuery(prod)) }
        AlertDialog(
            onDismissRequest = { customQueryDialogProduct = null },
            containerColor = if (isDark) DawakDarkNavy else DawakWhite,
            title = { Text(strings.customSearchQuery, fontWeight = FontWeight.Bold, color = dawakHeadingColor(isDark)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == AppLanguage.AR) prod.nameAr else prod.nameEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    DawakTextField(
                        value = queryText,
                        onValueChange = { queryText = it },
                        label = strings.customSearchQuery,
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        inputTestTag = "custom_query_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                RoyalGradientButton(
                    onClick = {
                        onSearchAgain(prod, queryText)
                        customQueryDialogProduct = null
                    },
                    enabled = queryText.isNotBlank(),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(strings.searchAgain, color = DawakWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { customQueryDialogProduct = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Paste Manual Image URL Dialog
    pasteUrlDialogProduct?.let { prod ->
        var urlText by remember(prod.id) { mutableStateOf(prod.imageUrl) }
        AlertDialog(
            onDismissRequest = { pasteUrlDialogProduct = null },
            containerColor = if (isDark) DawakDarkNavy else DawakWhite,
            title = { Text(strings.pasteImageUrl, fontWeight = FontWeight.Bold, color = dawakHeadingColor(isDark)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == AppLanguage.AR) prod.nameAr else prod.nameEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    DawakTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        label = strings.pasteImageUrl,
                        placeholder = strings.enterImageUrlHint,
                        enforceLtr = true,
                        singleLine = true,
                        inputTestTag = "paste_url_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                RoyalGradientButton(
                    onClick = {
                        onSetManualImageUrl(prod, urlText)
                        pasteUrlDialogProduct = null
                    },
                    enabled = urlText.isNotBlank(),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(strings.save, color = DawakWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pasteUrlDialogProduct = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductImageReviewCard(
    product: ProductEntity,
    isBusy: Boolean,
    language: AppLanguage,
    strings: Strings,
    onApprove: () -> Unit,
    onRemove: () -> Unit,
    onSearchAgain: () -> Unit,
    onPasteUrl: () -> Unit,
    onUpload: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sectionAccent = dawakSectionAccentColor(product.section)
    val name = if (language == AppLanguage.AR) product.nameAr else product.nameEn
    val meta = listOf(product.strength, product.dosageForm, product.manufacturer)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    RoyalGlassCard(
        cornerRadius = 20.dp,
        accentColor = sectionAccent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductImageBox(
                    imageUrl = product.imageUrl,
                    section = product.section,
                    contentDescription = name,
                    product = product,
                    modifier = Modifier.size(72.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (product.imageUrl.isNotBlank()) {
                        val confPct = (product.imageConfidence * 100).toInt().coerceIn(0, 100)
                        val confColor = if (product.imageConfidence >= 0.6) StatusSuccess else OfferOrange
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoyalStatusBadge(
                                label = "${strings.confidenceLabel}: $confPct%",
                                color = confColor
                            )
                            if (product.imageSourcePage.isNotBlank()) {
                                Text(
                                    text = "${strings.sourcePageLabel}: ${product.imageSourcePage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dawakSecondaryTextColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (isBusy) {
                    CircularProgressIndicator(
                        color = sectionAccent,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                }
            }

            RoyalSectionDivider(accentColor = sectionAccent)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (product.imageUrl.isNotBlank() && product.imageStatus != ImageStatus.FOUND) {
                    RoyalGradientButton(
                        onClick = onApprove,
                        enabled = !isBusy,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("approve_image_${product.id}")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.approveImage, color = DawakWhite, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (product.imageUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRemove,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("remove_image_${product.id}")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.removeImage, color = StatusError, style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onSearchAgain,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("search_again_${product.id}")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.searchAgain, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onPasteUrl,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, AccentPurpleTop.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("paste_url_${product.id}")
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, tint = AccentPurpleTop, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.pasteImageUrl, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onUpload,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("upload_image_${product.id}")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = AccentTurquoise, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.replaceUpload, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
