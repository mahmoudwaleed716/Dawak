package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.config.PharmacyConfig
import com.example.data.local.MedicationEntity
import com.example.i18n.Strings
import com.example.ui.MyHealthUiState
import com.example.ui.components.DawakTextField
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.DoseSchedulerEngine
import com.example.util.SearchNormalizer

@Composable
fun MedicationRefillsScreen(
    healthState: MyHealthUiState,
    language: AppLanguage,
    strings: Strings,
    onReorderToCart: (MedicationEntity) -> Unit,
    onMarkRefillReceived: (MedicationEntity, Double) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val context = LocalContext.current

    var receivedDialogMed by remember { mutableStateOf<MedicationEntity?>(null) }
    var receivedQtyText by remember { mutableStateOf("30") }

    if (receivedDialogMed != null) {
        val med = receivedDialogMed!!
        AlertDialog(
            onDismissRequest = { receivedDialogMed = null },
            title = { Text(strings.receivedRefillAction, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(med.name, fontWeight = FontWeight.SemiBold)
                    DawakTextField(
                        value = receivedQtyText,
                        onValueChange = { receivedQtyText = it },
                        label = strings.remainingQtyLabel,
                        placeholder = "30",
                        singleLine = true,
                        enforceLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        inputTestTag = "refill_received_qty_input"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = SearchNormalizer.normalizeDigits(receivedQtyText).toDoubleOrNull()?.coerceAtLeast(1.0) ?: 30.0
                        onMarkRefillReceived(med, qty)
                        receivedDialogMed = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
                ) {
                    Text(strings.save, color = DawakWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { receivedDialogMed = null }) { Text(strings.cancel) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("medication_refills_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (healthState.refillInfos.isEmpty()) {
            item {
                RoyalGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon3DBadge(
                            icon = Icons.Filled.CheckCircle,
                            topColor = AccentEmerald,
                            bottomColor = AccentTealDeep,
                            size = 56.dp,
                            iconSize = 28.dp,
                            cornerRadius = 18.dp
                        )
                        Text(
                            text = strings.noRefillsNeededTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.noRefillsNeededBody,
                            style = MaterialTheme.typography.bodyLarge,
                            color = dawakSecondaryTextColor(isDark),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(healthState.refillInfos, key = { it.medication.id }) { info ->
                val med = info.medication
                val days = info.daysRemaining
                val statusColor = when {
                    days != null && days <= 1 -> StatusError
                    info.isLowStock -> StatusWarning
                    else -> StatusSuccess
                }

                RoyalGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = statusColor,
                    isHighlighted = info.isLowStock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("refill_card_${med.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (info.isLowStock) Icons.Filled.Warning else Icons.Filled.Inventory2,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = listOf(med.name, med.strength).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark)
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${DoseSchedulerEngine.formatDoseQuantity(med.remainingQuantity)} ${
                                                DoseSchedulerEngine.doseUnitLabel(med.doseUnit, isArabic)
                                            }",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = dawakSecondaryTextColor(isDark)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = if (days != null) String.format(strings.daysLeftFormat, days)
                                        else "${DoseSchedulerEngine.formatDoseQuantity(med.remainingQuantity)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoyalGradientButton(
                                onClick = { onReorderToCart(med) },
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Filled.AddShoppingCart, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.reorderRefillAction, color = DawakWhite, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    receivedQtyText = info.recommendedOrderQuantity.toString()
                                    receivedDialogMed = med
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(strings.receivedRefillAction, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${PharmacyConfig.OWNER_PHONE}"))
                                    context.startActivity(dial)
                                } catch (_: Exception) {
                                    onShowMessage(PharmacyConfig.OWNER_PHONE)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${strings.callPharmacyAction} (${PharmacyConfig.OWNER_PHONE})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
