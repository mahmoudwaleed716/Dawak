package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.importer.BulkImportStatus
import com.example.importer.BulkMedicinesImportManager
import com.example.importer.BulkMedicinesImportState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkMedicinesImportCard(
    state: BulkMedicinesImportState,
    language: AppLanguage,
    onSelectCsvFile: (String) -> Unit,
    onStartImport: () -> Unit,
    onPauseImport: () -> Unit,
    onResumeImport: () -> Unit,
    onResetProgress: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isAr = language == AppLanguage.AR

    val titleText = if (isAr) "استيراد الأدوية المجمّع (CSV)" else "Bulk Medicines Import (CSV)"
    val subtitleText = if (isAr) {
        "استيراد ملفات الأدوية من أصول التطبيق على دفعات (500 دواء لكل دفعة) مع تنظيف البيانات وحفظ التقدم تلقائياً."
    } else {
        "Import medicine CSV files from app assets in batches of 500 with automatic row cleaning and progress saving."
    }
    val selectFileLabel = if (isAr) "ملفات CSV المتاحة في الأصول (Assets):" else "Available CSV files in Assets:"
    val progressLabel = if (isAr) "تقدم الاستيراد" else "Import Progress"
    val importedLabel = if (isAr) "تم استيرادها" else "Imported"
    val skippedLabel = if (isAr) "تم تخطيها" else "Skipped"
    val failedLabel = if (isAr) "فشل" else "Failed"
    val startBtnText = if (isAr) "بدء" else "Start"
    val pauseBtnText = if (isAr) "إيقاف مؤقت" else "Pause"
    val resumeBtnText = if (isAr) "استئناف" else "Resume"
    val resetBtnText = if (isAr) "إعادة تعيين التقدم" else "Reset progress"
    val completedBannerText = if (isAr) {
        "اكتمل استيراد الأدوية بنجاح! تم استيراد ${formatCount(state.importedCount)} دواء وتخطي ${formatCount(state.skippedCount)} صف."
    } else {
        "Bulk medicines import completed successfully! Imported ${formatCount(state.importedCount)}, skipped ${formatCount(state.skippedCount)}."
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy,
        containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.58f) else DawakWhite.copy(alpha = 0.88f),
        labelColor = dawakSecondaryTextColor(isDark)
    )

    val displayTotal = if (state.totalRows > 0) state.totalRows else 9712
    val progressFraction = if (displayTotal > 0) {
        (state.processedRows.toFloat() / displayTotal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = true,
        accentGlow = true,
        accentColor = AccentTurquoise,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bulk_medicines_import_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudUpload,
                    contentDescription = titleText,
                    tint = if (isDark) AccentTurquoise else DawakPrimaryBlue,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            }

            RoyalSectionDivider(accentColor = AccentTurquoise)

            // Asset CSV file selector
            Text(
                text = selectFileLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val files = state.availableCsvFiles.ifEmpty { listOf("medicines_part1.csv") }
                files.forEach { fileName ->
                    val isSelected = fileName == state.selectedFileName
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (state.status != BulkImportStatus.RUNNING) {
                                onSelectCsvFile(fileName)
                            }
                        },
                        enabled = state.status != BulkImportStatus.RUNNING,
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = fileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("bulk_csv_file_chip_$fileName")
                    )
                }
            }

            // Progress counter ("4,500 / 9,712") and progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakBodyColor(isDark)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${formatCount(state.processedRows)} / ${formatCount(displayTotal)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) AccentCyan else DawakPrimaryBlue,
                            modifier = Modifier.testTag("bulk_import_counter_text")
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = DawakBrightBlue,
                    trackColor = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("bulk_import_progress_bar")
                )
            }

            // Imported, Skipped & Failed counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = StatusSuccess.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bulk_imported_count_box")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = importedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatCount(state.importedCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) AccentEmerald else DawakDarkNavy
                        )
                    }
                }

                Surface(
                    color = StatusWarning.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bulk_skipped_count_box")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = skippedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatCount(state.skippedCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) StatusWarning else DawakDarkNavy
                        )
                    }
                }

                Surface(
                    color = StatusError.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bulk_failed_count_box")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = failedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatCount(state.failedCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (state.failedCount > 0) StatusError else (if (isDark) StatusError.copy(alpha = 0.75f) else DawakDarkNavy)
                        )
                    }
                }
            }

            // Start / Pause / Resume buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoyalGradientButton(
                    onClick = onStartImport,
                    enabled = state.status != BulkImportStatus.RUNNING,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("bulk_import_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = startBtnText,
                        tint = DawakWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = startBtnText,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onPauseImport,
                    enabled = state.canPause,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (state.canPause) StatusWarning else dawakSecondaryTextColor(isDark).copy(alpha = 0.3f)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("bulk_import_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = pauseBtnText,
                        tint = if (state.canPause) StatusWarning else dawakSecondaryTextColor(isDark),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pauseBtnText,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.canPause) {
                            if (isDark) StatusWarning else DawakDarkNavy
                        } else {
                            dawakSecondaryTextColor(isDark)
                        },
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onResumeImport,
                    enabled = state.canResume,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (state.canResume) DawakBrightBlue else dawakSecondaryTextColor(isDark).copy(alpha = 0.3f)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("bulk_import_resume_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = resumeBtnText,
                        tint = if (state.canResume) DawakBrightBlue else dawakSecondaryTextColor(isDark),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = resumeBtnText,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.canResume) {
                            if (isDark) DawakSkyBlue else DawakPrimaryBlue
                        } else {
                            dawakSecondaryTextColor(isDark)
                        },
                        maxLines = 1
                    )
                }
            }

            // Reset progress button
            val canReset = state.status != BulkImportStatus.RUNNING
            OutlinedButton(
                onClick = onResetProgress,
                enabled = canReset,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (canReset) StatusError.copy(alpha = 0.65f) else dawakSecondaryTextColor(isDark).copy(alpha = 0.25f)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("bulk_import_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = resetBtnText,
                    tint = if (canReset) StatusError else dawakSecondaryTextColor(isDark),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${resetBtnText} (${state.selectedFileName})",
                    fontWeight = FontWeight.SemiBold,
                    color = if (canReset) StatusError else dawakSecondaryTextColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quota reached message ("Daily limit reached, continue tomorrow" / "تم الوصول للحد اليومي، أكمل غداً")
            // plus real Firestore error code and message
            if (state.status == BulkImportStatus.QUOTA_REACHED) {
                val quotaText = if (isAr) {
                    BulkMedicinesImportManager.QUOTA_MSG_AR
                } else {
                    BulkMedicinesImportManager.QUOTA_MSG_EN
                }
                val realErrorLine = buildRealErrorLine(state.errorCode, state.errorDetails)
                Surface(
                    color = StatusWarning.copy(alpha = if (isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_import_quota_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = StatusWarning
                            )
                            Text(
                                text = quotaText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) StatusWarning else DawakDarkNavy
                            )
                        }
                        if (realErrorLine.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = realErrorLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isDark) DawakWhite.copy(alpha = 0.88f) else DawakDarkNavy,
                                    modifier = Modifier.testTag("bulk_import_error_code_details")
                                )
                            }
                        }
                    }
                }
            }

            // Other error message + real Firestore error code and message
            if (state.status == BulkImportStatus.ERROR &&
                (!state.errorMessageAr.isNullOrBlank() || !state.errorMessageEn.isNullOrBlank() || !state.errorCode.isNullOrBlank())
            ) {
                val errText = if (isAr) {
                    state.errorMessageAr ?: state.errorMessageEn.orEmpty()
                } else {
                    state.errorMessageEn ?: state.errorMessageAr.orEmpty()
                }
                val realErrorLine = buildRealErrorLine(state.errorCode, state.errorDetails)
                Surface(
                    color = StatusError.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.40f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_import_error_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = StatusError
                            )
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusError
                            )
                        }
                        if (realErrorLine.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = realErrorLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = StatusError,
                                    modifier = Modifier.testTag("bulk_import_error_code_details")
                                )
                            }
                        }
                    }
                }
            }

            // Success banner at the end
            if (state.status == BulkImportStatus.COMPLETED) {
                Surface(
                    color = StatusSuccess.copy(alpha = if (isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_import_success_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = StatusSuccess
                        )
                        Text(
                            text = completedBannerText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) AccentEmerald else DawakDarkNavy
                        )
                    }
                }
            }
        }
    }
}

private fun buildRealErrorLine(errorCode: String?, errorDetails: String?): String {
    val code = errorCode?.trim().orEmpty()
    val details = errorDetails?.trim().orEmpty()
    return when {
        code.isNotEmpty() && details.isNotEmpty() -> "Firestore [$code]: $details"
        code.isNotEmpty() -> "Firestore [$code]"
        details.isNotEmpty() -> details
        else -> ""
    }
}

private fun formatCount(value: Int): String = String.format(Locale.US, "%,d", value)
