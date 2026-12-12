package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.importer.ImportField
import com.example.ui.ExcelImportState
import com.example.ui.ImportPreviewFilter
import com.example.util.ProductCatalogCleaner
import com.example.ui.components.DawakPulseLoader
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OfferGreen
import com.example.ui.theme.OfferOrange
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.importer.BulkMedicinesImportState
import com.example.ui.components.BulkMedicinesImportCard
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExcelImportScreen(
    state: ExcelImportState,
    language: AppLanguage,
    strings: Strings,
    onPickFiles: (List<android.net.Uri>) -> Unit,
    onLoadBundledCSVs: () -> Unit,
    onSelectFile: (Int) -> Unit,
    onSetPreviewFilter: (ImportPreviewFilter) -> Unit,
    onUpdateMapping: (Int, Int, ImportField) -> Unit,
    onToggleUpdateExisting: (Boolean) -> Unit,
    onExecuteImport: () -> Unit,
    onResumeImport: () -> Unit,
    onReset: () -> Unit,
    onDownloadFailedCsv: (android.content.Context) -> Unit,
    isOwner: Boolean = true,
    bulkImportState: BulkMedicinesImportState? = null,
    onSelectBulkCsvFile: (String) -> Unit = {},
    onStartBulkImport: () -> Unit = {},
    onPauseBulkImport: () -> Unit = {},
    onResumeBulkImport: () -> Unit = {},
    onResetBulkImport: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onPickFiles(uris)
    }

    val activeFile = state.activeFile
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AccentPurpleTop.copy(alpha = if (isDark) 0.28f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy,
        containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.58f) else DawakWhite.copy(alpha = 0.84f),
        labelColor = dawakSecondaryTextColor(isDark)
    )

    val filteredPreviewRows = remember(
        activeFile,
        state.previewFilter,
        state.existingKeysInDb,
        state.existingBarcodesInDb,
        state.existingDedupKeysInDb
    ) {
        if (activeFile == null) emptyList()
        else {
            fun matchesDb(prod: com.example.data.local.ProductEntity, stableKey: String): Boolean {
                val dKeys = ProductCatalogCleaner.computeDedupKeys(prod.nameEn, prod.nameAr, prod.strength)
                return stableKey in state.existingKeysInDb ||
                    (prod.barcode.isNotBlank() && prod.barcode in state.existingBarcodesInDb) ||
                    dKeys.any { it in state.existingDedupKeysInDb }
            }
            val base = when (state.previewFilter) {
                ImportPreviewFilter.ALL -> activeFile.mappedRows
                ImportPreviewFilter.NEW_ONLY -> activeFile.mappedRows.filter { row ->
                    val prod = row.product
                    row.isValid && prod != null && !row.isDuplicateInFile && !matchesDb(prod, row.stableKey)
                }
                ImportPreviewFilter.DUPLICATES_ONLY -> activeFile.mappedRows.filter { row ->
                    val prod = row.product
                    row.isValid && prod != null && (row.isDuplicateInFile || matchesDb(prod, row.stableKey))
                }
                ImportPreviewFilter.INVALID_ONLY -> activeFile.mappedRows.filter { !it.isValid }
            }
            base.take(50)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isOwner && bulkImportState != null) {
            item(key = "bulk_medicines_import_section") {
                BulkMedicinesImportCard(
                    state = bulkImportState,
                    language = language,
                    onSelectCsvFile = onSelectBulkCsvFile,
                    onStartImport = onStartBulkImport,
                    onPauseImport = onPauseBulkImport,
                    onResumeImport = onResumeBulkImport,
                    onResetProgress = onResetBulkImport
                )
            }
        }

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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        strings.importTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        strings.importSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )

                    if (state.medicineDbCount > 0 || state.skincareDbCount > 0) {
                        RoyalStatusBadge(
                            label = String.format(
                                Locale.US,
                                strings.dbVerificationFormat,
                                state.medicineDbCount,
                                state.skincareDbCount,
                                state.medicineDbCount + state.skincareDbCount
                            ),
                            color = AccentCyan,
                            modifier = Modifier.testTag("import_db_verification_badge")
                        )
                    }

                    RoyalSectionDivider(accentColor = AccentPurpleTop)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawRoundRect(
                                    color = AccentPurpleTop.copy(alpha = 0.55f),
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                    )
                                )
                            }
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RoyalGradientButton(
                                onClick = {
                                    filePicker.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "application/vnd.ms-excel",
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "*/*"
                                        )
                                    )
                                },
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_excel_files_button")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = DawakWhite)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.pickFilesBtn, fontWeight = FontWeight.SemiBold, color = DawakWhite)
                            }

                            OutlinedButton(
                                onClick = onLoadBundledCSVs,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("load_bundled_csvs_button")
                            ) {
                                Icon(Icons.Filled.Dataset, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.importBundledCsvs)
                            }
                        }
                    }

                    if (state.isParsing) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DawakPulseLoader(size = 40.dp)
                        }
                        LinearProgressIndicator(
                            color = DawakBrightBlue,
                            trackColor = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }

                    if (state.isImporting) {
                        val progress = if (state.totalToImport > 0) {
                            (state.processedRows.toFloat() / state.totalToImport.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    strings.importProgressFormat,
                                    state.currentBatch,
                                    state.totalBatches.coerceAtLeast(1),
                                    state.processedRows,
                                    state.totalToImport
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AccentCyan,
                                modifier = Modifier.testTag("import_batch_progress_text")
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = DawakBrightBlue,
                                trackColor = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("import_batch_progress_bar")
                            )
                        }
                    }

                    if (!state.error.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(state.error, color = StatusError, style = MaterialTheme.typography.bodySmall)
                            if (state.failedBatchIndex != null) {
                                OutlinedButton(
                                    onClick = onResumeImport,
                                    border = BorderStroke(1.dp, StatusWarning),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("resume_import_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = StatusWarning)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.retryResumeImport, color = StatusWarning)
                                }
                            }
                        }
                    }

                    if (!state.lastImportSummary.isNullOrBlank()) {
                        Surface(
                            color = StatusSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_summary_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusSuccess)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    state.lastImportSummary,
                                    color = StatusSuccess,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!state.lastImportSummary.isNullOrBlank() || state.failedRows.isNotEmpty()) {
            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = if (state.failedRows.isNotEmpty()) StatusError else StatusSuccess,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.importFailedRowsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        RoyalSectionDivider(accentColor = if (state.failedRows.isNotEmpty()) StatusError else StatusSuccess)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${strings.importReportAdded}: ${state.importedAdded}", color = StatusSuccess, fontWeight = FontWeight.Bold)
                            Text("${strings.importReportUpdated}: ${state.importedUpdated}", color = DawakBrightBlue, fontWeight = FontWeight.Bold)
                            Text("${strings.importReportFailed}: ${state.failedRows.size}", color = StatusError, fontWeight = FontWeight.Bold)
                        }
                        if (state.failedRows.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "الصفوف الفاشلة / المرفوضة (${state.failedRows.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusError
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 200.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                                state.failedRows.forEach { failedRow ->
                                    Surface(
                                        color = StatusError.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "صف ${failedRow.rowIndex}: ${failedRow.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = dawakHeadingColor(isDark)
                                            )
                                            Text(
                                                text = "السبب: ${failedRow.reasonAr}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StatusError
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            RoyalGradientButton(
                                onClick = { onDownloadFailedCsv(context) },
                                cornerRadius = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Dataset, contentDescription = null, tint = DawakWhite)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.downloadFailedCsv, fontWeight = FontWeight.Bold, color = DawakWhite)
                            }
                        }
                    }
                }
            }
        }

        if (state.files.isNotEmpty() && activeFile != null) {
            item {
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = AccentPurpleTop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.importReviewTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        RoyalSectionDivider(accentColor = AccentPurpleTop)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(String.format(Locale.US, strings.importReviewTotalRows, state.totalParsedRows), style = MaterialTheme.typography.bodyMedium, color = dawakHeadingColor(isDark))
                            Text(String.format(Locale.US, strings.importReviewNew, state.newCount), style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                            Text(String.format(Locale.US, strings.importReviewPriceUpdated, state.importedUpdated), style = MaterialTheme.typography.bodySmall, color = DawakBrightBlue)
                            Text(String.format(Locale.US, strings.importReviewDuplicates, state.duplicateOrExistingCount), style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                            Text(String.format(Locale.US, strings.importReviewRejected, state.invalidCount), style = MaterialTheme.typography.bodySmall, color = StatusError)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.importPreviewFirst20,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.heightIn(max = 220.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                            activeFile.mappedRows.take(20).forEach { row ->
                                Surface(
                                    color = if (row.isValid) DawakPrimaryBlue.copy(alpha = 0.08f) else StatusError.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Row ${row.rowIndex}: ${row.rawName.ifBlank { "—" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = dawakHeadingColor(isDark)
                                            )
                                            if (!row.errorReasonAr.isNullOrBlank()) {
                                                Text(
                                                    text = row.errorReasonAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusError
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${row.rawPrice} ج.م",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DawakBrightBlue
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.files.isNotEmpty() && activeFile != null) {
            item {
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = AccentCyan,
                    modifier = Modifier.fillMaxWidth()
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
                            Text(
                                text = strings.previewTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onReset) {
                                Text(strings.cancel)
                            }
                        }

                        if (state.files.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(state.files) { idx, file ->
                                    FilterChip(
                                        selected = idx == state.selectedFileIndex,
                                        onClick = { onSelectFile(idx) },
                                        colors = chipColors,
                                        modifier = Modifier.testTag("import_file_tab_$idx"),
                                        label = {
                                            Text(
                                                "${file.fileName} (${file.mappedRows.size})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "${activeFile.fileName} (${activeFile.mappedRows.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = dawakHeadingColor(isDark)
                            )
                        }

                        if (activeFile.sheetNames.isNotEmpty()) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    strings.sheetsDetectedFormat,
                                    activeFile.sheetNames.joinToString(", ")
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }

                        RoyalSectionDivider(accentColor = AccentCyan)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoyalStatusBadge(
                                label = "${strings.newRowsLabel}: ${state.newCount}",
                                color = StatusSuccess
                            )
                            RoyalStatusBadge(
                                label = "${strings.duplicateRowsLabel}: ${state.duplicateOrExistingCount}",
                                color = StatusWarning
                            )
                            RoyalStatusBadge(
                                label = "${strings.invalidRows}: ${state.invalidCount}",
                                color = if (state.invalidCount > 0) StatusError else DawakPrimaryBlue
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    strings.updateExistingToggle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    strings.updateExistingDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                            Switch(
                                checked = state.updateExisting,
                                onCheckedChange = onToggleUpdateExisting,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DawakWhite,
                                    checkedTrackColor = DawakBrightBlue
                                )
                            )
                        }

                        RoyalGradientButton(
                            onClick = onExecuteImport,
                            enabled = state.validCount > 0 && !state.isImporting,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_excel_import_button")
                        ) {
                            Text("${strings.runImportBtn} (${state.validCount})", fontWeight = FontWeight.Bold, color = DawakWhite)
                        }
                    }
                }
            }

            // Per-file Column Mapping Step
            item {
                RoyalGlassCard(
                    cornerRadius = 20.dp,
                    accentColor = AccentPurpleTop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${strings.columnMapping} — ${activeFile.fileName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        RoyalSectionDivider(accentColor = AccentPurpleTop)
                        activeFile.headers.forEachIndexed { idx, headerName ->
                            val currentField = activeFile.mapping[idx] ?: ImportField.UNMAPPED
                            var expanded by remember(state.selectedFileIndex, idx) { mutableStateOf(false) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = headerName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = dawakHeadingColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.45f)
                                )
                                Box(modifier = Modifier.weight(0.55f)) {
                                    OutlinedButton(
                                        onClick = { expanded = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AccentPurpleTop.copy(alpha = 0.45f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.AR) currentField.labelAr else currentField.labelEn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false },
                                        containerColor = if (isDark) DawakDarkNavy else DawakWhite
                                    ) {
                                        ImportField.entries.forEach { field ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(if (language == AppLanguage.AR) field.labelAr else field.labelEn)
                                                },
                                                onClick = {
                                                    onUpdateMapping(state.selectedFileIndex, idx, field)
                                                    expanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preview Rows Filter + Sample List
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${strings.previewFirst20} (${activeFile.mappedRows.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.previewFilter == ImportPreviewFilter.ALL,
                                onClick = { onSetPreviewFilter(ImportPreviewFilter.ALL) },
                                colors = chipColors,
                                label = { Text("${strings.previewFilterAll} (${activeFile.mappedRows.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.previewFilter == ImportPreviewFilter.NEW_ONLY,
                                onClick = { onSetPreviewFilter(ImportPreviewFilter.NEW_ONLY) },
                                colors = chipColors,
                                label = { Text("${strings.previewFilterNew} (${activeFile.newCount})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.previewFilter == ImportPreviewFilter.DUPLICATES_ONLY,
                                onClick = { onSetPreviewFilter(ImportPreviewFilter.DUPLICATES_ONLY) },
                                colors = chipColors,
                                label = { Text("${strings.previewFilterDuplicates} (${activeFile.duplicateOrExistingCount})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.previewFilter == ImportPreviewFilter.INVALID_ONLY,
                                onClick = { onSetPreviewFilter(ImportPreviewFilter.INVALID_ONLY) },
                                colors = chipColors,
                                label = { Text("${strings.previewFilterInvalid} (${activeFile.invalidCount})") }
                            )
                        }
                    }
                }
            }

            items(filteredPreviewRows, key = { "${state.selectedFileIndex}_${it.rowIndex}" }) { row ->
                val prod = row.product
                val existsInDb = prod != null && (
                    row.stableKey in state.existingKeysInDb ||
                        (prod.barcode.isNotBlank() && prod.barcode in state.existingBarcodesInDb) ||
                        ProductCatalogCleaner.computeDedupKeys(prod.nameEn, prod.nameAr, prod.strength)
                            .any { it in state.existingDedupKeysInDb }
                    )
                val statusAccent = when {
                    !row.isValid -> StatusError
                    row.isDuplicateInFile || existsInDb -> StatusWarning
                    else -> OfferGreen
                }
                RoyalGlassCard(
                    cornerRadius = 16.dp,
                    isHighlighted = !row.isValid,
                    accentColor = statusAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                !row.isValid -> Icons.Filled.ErrorOutline
                                row.isDuplicateInFile || existsInDb -> Icons.Filled.Sync
                                else -> Icons.Filled.CheckCircle
                            },
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${row.rowIndex}  ${if (language == AppLanguage.AR && prod != null) prod.nameAr else row.rawName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dawakHeadingColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                if (row.isValid && prod != null) {
                                    val badgeLabel = when {
                                        row.isDuplicateInFile -> strings.duplicateInFileBadge
                                        existsInDb -> strings.willUpdateBadge
                                        else -> strings.willInsertBadge
                                    }
                                    RoyalStatusBadge(label = badgeLabel, color = statusAccent)
                                }
                            }
                            Text(
                                text = if (row.isValid && prod != null) {
                                    val cat = if (language == AppLanguage.AR) prod.categoryAr else prod.categoryEn
                                    val sub = if (language == AppLanguage.AR) prod.subcategoryAr else prod.subcategoryEn
                                    val catText = if (sub.isNotBlank()) "$cat › $sub" else cat
                                    "${prod.barcode.ifBlank { prod.stableKey }} • $catText • ${row.rawPrice} ${strings.currency} • ${strings.stockQty} ${prod.stock}"
                                } else {
                                    if (language == AppLanguage.AR) row.errorReasonAr else row.errorReason
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (row.isValid) dawakSecondaryTextColor(isDark) else StatusError
                            )
                        }
                    }
                }
            }
        }
    }
}
