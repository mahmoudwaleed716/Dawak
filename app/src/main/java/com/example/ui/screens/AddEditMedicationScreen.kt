package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MealRelation
import com.example.data.local.MedFrequency
import com.example.data.local.MedStatus
import com.example.data.local.MedicationEntity
import com.example.data.local.ProductEntity
import com.example.i18n.Strings
import com.example.ui.components.DawakSelectorField
import com.example.ui.components.DawakTextField
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.AllergyClassDefinition
import com.example.util.DoseSchedulerEngine
import com.example.util.SearchNormalizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditMedicationScreen(
    existingMed: MedicationEntity?,
    userId: Long,
    catalogProducts: List<ProductEntity>,
    allergiesCsv: String,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onSave: (MedicationEntity) -> Unit,
    onTogglePaused: (MedicationEntity) -> Unit,
    onDelete: (MedicationEntity) -> Unit
) {
    val isEdit = existingMed != null
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberPrefersReducedMotion()

    var currentStep by remember { mutableIntStateOf(0) }

    // Step 1 fields
    var catalogQuery by remember { mutableStateOf("") }
    var catalogProductId by remember { mutableStateOf(existingMed?.catalogProductId) }
    var medName by remember { mutableStateOf(existingMed?.name.orEmpty()) }
    var strength by remember { mutableStateOf(existingMed?.strength.orEmpty()) }
    var activeIngredient by remember { mutableStateOf(existingMed?.activeIngredient.orEmpty()) }
    var dosageForm by remember { mutableStateOf(existingMed?.dosageForm ?: "tablet") }
    var selectedCategoryText by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }

    // Step 2 fields
    var doseAmount by remember { mutableDoubleStateOf(existingMed?.doseAmount ?: 1.0) }
    var doseUnit by remember { mutableStateOf(existingMed?.doseUnit ?: "tablet") }
    var frequencyType by remember { mutableStateOf(existingMed?.frequencyType ?: MedFrequency.ONCE_DAILY) }
    var everyXHours by remember { mutableIntStateOf(existingMed?.everyXHours ?: 8) }
    val selectedDays = remember {
        mutableStateListOf<Int>().apply {
            addAll(DoseSchedulerEngine.parseSpecificDaysSet(existingMed?.specificDaysCsv ?: "1,2,3,4,5,6,7"))
        }
    }
    val scheduledTimes = remember {
        mutableStateListOf<String>().apply {
            val initTimes = if (existingMed != null) {
                DoseSchedulerEngine.parseTimesList(existingMed.timesCsv, existingMed.frequencyType, existingMed.everyXHours)
            } else {
                listOf("08:00")
            }
            addAll(initTimes)
        }
    }
    var mealRelation by remember { mutableStateOf(existingMed?.mealRelation ?: MealRelation.ANYTIME) }

    // Step 3 fields
    var remainingQtyText by remember {
        mutableStateOf(DoseSchedulerEngine.formatDoseQuantity(existingMed?.remainingQuantity ?: 30.0))
    }
    var lowStockAlertDays by remember { mutableIntStateOf(existingMed?.lowStockAlertDays ?: 3) }
    var startDate by remember {
        mutableStateOf(existingMed?.startDate?.ifBlank { DoseSchedulerEngine.todayDateStr() } ?: DoseSchedulerEngine.todayDateStr())
    }
    var endDate by remember { mutableStateOf(existingMed?.endDate.orEmpty()) }
    var remindersEnabled by remember { mutableStateOf(existingMed?.remindersEnabled ?: true) }
    var notes by remember { mutableStateOf(existingMed?.notes.orEmpty()) }

    var allergyConflicts by remember { mutableStateOf<List<AllergyClassDefinition>>(emptyList()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSaveBurst by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(0f) }

    BackHandler {
        if (currentStep > 0) currentStep-- else onBack()
    }

    val catalogSuggestions = remember(catalogQuery, catalogProducts) {
        val norm = SearchNormalizer.normalizeForSearch(catalogQuery)
        if (norm.length < 2) emptyList()
        else catalogProducts
            .filter { it.section == "medicine" && SearchNormalizer.matchesSearch(it, norm, alreadyNormalized = true) }
            .take(6)
    }

    fun buildMedicationEntity(): MedicationEntity {
        val qty = SearchNormalizer.normalizeDigits(remainingQtyText).toDoubleOrNull()?.coerceAtLeast(0.0) ?: 30.0
        val timesCsv = if (frequencyType == MedFrequency.AS_NEEDED) "" else scheduledTimes.joinToString(",")
        return MedicationEntity(
            id = existingMed?.id ?: 0L,
            userId = userId,
            catalogProductId = catalogProductId,
            name = medName.trim(),
            strength = strength.trim(),
            dosageForm = dosageForm,
            activeIngredient = activeIngredient.trim(),
            doseAmount = doseAmount,
            doseUnit = doseUnit,
            frequencyType = frequencyType,
            everyXHours = everyXHours,
            specificDaysCsv = selectedDays.sorted().joinToString(","),
            timesCsv = timesCsv,
            mealRelation = mealRelation,
            notes = notes.trim(),
            remainingQuantity = qty,
            packQuantity = existingMed?.packQuantity ?: maxOf(qty, 20.0),
            lowStockAlertDays = lowStockAlertDays,
            startDate = startDate,
            endDate = endDate,
            remindersEnabled = remindersEnabled,
            status = existingMed?.status ?: MedStatus.ACTIVE
        )
    }

    fun performFinalSave() {
        val entity = buildMedicationEntity()
        scope.launch {
            if (!reducedMotion) {
                showSaveBurst = true
                burstProgress.snapTo(0f)
                burstProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                delay(80L)
            }
            onSave(entity)
        }
    }

    if (allergyConflicts.isNotEmpty()) {
        val conflictNames = allergyConflicts.joinToString(", ") { if (isArabic) it.labelAr else it.labelEn }
        AlertDialog(
            onDismissRequest = { allergyConflicts = emptyList() },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusError) },
            title = { Text(strings.allergyConflictTitle, fontWeight = FontWeight.Bold, color = StatusError) },
            text = { Text(String.format(strings.allergyConflictBody, conflictNames)) },
            confirmButton = {
                Button(
                    onClick = {
                        allergyConflicts = emptyList()
                        performFinalSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(strings.allergyConflictSaveAnyway, color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { allergyConflicts = emptyList() }) {
                    Text(strings.allergyConflictGoBack)
                }
            }
        )
    }

    if (showDeleteConfirm && existingMed != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteMedicationAction, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteMedicationConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingMed)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(strings.deleteMedicationAction, color = DawakWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    fun openTimePicker(initialHHmm: String, onPicked: (String) -> Unit) {
        val parts = initialHHmm.split(":")
        val initH = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val initM = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hour, minute ->
                onPicked(String.format(Locale.US, "%02d:%02d", hour, minute))
            },
            initH,
            initM,
            true
        ).show()
    }

    fun openDatePicker(initialDate: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val parts = initialDate.split("-")
        if (parts.size == 3) {
            cal.set(
                parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR),
                ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11),
                parts[2].toIntOrNull() ?: 1
            )
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
                        titleContentColor = dawakHeadingColor(isDark),
                        navigationIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue
                    ),
                    navigationIcon = {
                        IconButton(onClick = {
                            if (currentStep > 0) currentStep-- else onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancel)
                        }
                    },
                    title = {
                        Text(
                            text = if (isEdit) strings.editMedicationTitle else strings.addMedicationAction,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                // Step indicators
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        strings.stepSearchAndForm,
                        strings.stepDoseAndSchedule,
                        strings.stepSupplyAndReminders
                    ).forEachIndexed { idx, label ->
                        val active = currentStep == idx
                        val done = idx < currentStep
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                active -> DawakBrightBlue
                                done -> StatusSuccess.copy(alpha = 0.16f)
                                isDark -> DawakDarkNavy.copy(alpha = 0.65f)
                                else -> DawakWhite
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    active -> DawakBrightBlue
                                    done -> StatusSuccess
                                    isDark -> DawakTokens.DarkGlassBorder
                                    else -> DawakTokens.LightGlassBorder
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (idx == 0 || medName.isNotBlank()) currentStep = idx
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    active -> DawakWhite
                                    done -> StatusSuccess
                                    else -> dawakSecondaryTextColor(isDark)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                RoyalSectionDivider()
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedContent(targetState = currentStep, label = "medWizardStep") { step ->
                when (step) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Catalog Search
                        if (!isEdit) {
                            DawakTextField(
                                value = catalogQuery,
                                onValueChange = { catalogQuery = it },
                                label = strings.searchCatalogOrManualHint,
                                placeholder = strings.searchCatalogOrManualHint,
                                leadingIcon = Icons.Filled.Search,
                                singleLine = true,
                                inputTestTag = "med_catalog_search_input"
                            )
                            if (catalogSuggestions.isNotEmpty()) {
                                RoyalGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        catalogSuggestions.forEach { prod ->
                                            val displayName = if (isArabic) prod.nameAr else prod.nameEn
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        catalogProductId = prod.id
                                                        medName = displayName
                                                        strength = prod.strength
                                                        activeIngredient = prod.activeIngredient
                                                        selectedCategoryText = "${prod.categoryEn} ${prod.categoryAr}"
                                                        val mappedForm = inferDosageForm(prod.dosageForm)
                                                        dosageForm = mappedForm
                                                        doseUnit = defaultUnitForForm(mappedForm)
                                                        catalogQuery = ""
                                                        nameError = null
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(Icons.Filled.Medication, contentDescription = null, tint = DawakBrightBlue)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = dawakHeadingColor(isDark)
                                                    )
                                                    if (prod.activeIngredient.isNotBlank() || prod.strength.isNotBlank()) {
                                                        Text(
                                                            text = listOf(prod.strength, prod.activeIngredient).filter { it.isNotBlank() }.joinToString(" • "),
                                                            style = MaterialTheme.typography.bodySmall,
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

                        DawakTextField(
                            value = medName,
                            onValueChange = {
                                medName = it
                                if (it.isNotBlank()) nameError = null
                            },
                            label = strings.medicationNameLabel,
                            placeholder = strings.medicationNameLabel,
                            errorMessage = nameError,
                            isRequired = true,
                            singleLine = true,
                            inputTestTag = "med_name_input"
                        )

                        DawakTextField(
                            value = strength,
                            onValueChange = { strength = it },
                            label = strings.strengthLabel,
                            placeholder = "500 mg",
                            optionalLabel = strings.optionalTag,
                            singleLine = true,
                            enforceLtr = true,
                            inputTestTag = "med_strength_input"
                        )

                        DawakTextField(
                            value = activeIngredient,
                            onValueChange = { activeIngredient = it },
                            label = strings.activeIngredientLabel,
                            placeholder = strings.activeIngredientLabel,
                            optionalLabel = strings.optionalTag,
                            singleLine = true,
                            inputTestTag = "med_ingredient_input"
                        )

                        Text(
                            text = strings.dosageFormLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("tablet", "capsule", "syrup", "injection", "drops", "cream", "inhaler", "other").forEach { form ->
                                FilterChip(
                                    selected = dosageForm == form,
                                    onClick = {
                                        dosageForm = form
                                        doseUnit = defaultUnitForForm(form)
                                    },
                                    label = {
                                        Text(
                                            text = DoseSchedulerEngine.dosageFormLabel(form, isArabic),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                )
                            }
                        }
                    }

                    1 -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Dose amount stepper
                        RoyalGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = strings.doseAmountLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = DawakBrightBlue.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { doseAmount = (doseAmount - 0.5).coerceAtLeast(0.5) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Remove, contentDescription = null, tint = DawakBrightBlue)
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${DoseSchedulerEngine.formatDoseQuantity(doseAmount)} ${
                                                DoseSchedulerEngine.doseUnitLabel(doseUnit, isArabic)
                                            }",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = dawakHeadingColor(isDark)
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = DawakBrightBlue.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { doseAmount = (doseAmount + 0.5).coerceAtMost(20.0) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = DawakBrightBlue)
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("tablet", "capsule", "ml", "drop", "puff", "unit", "application").forEach { unit ->
                                        FilterChip(
                                            selected = doseUnit == unit,
                                            onClick = { doseUnit = unit },
                                            label = { Text(DoseSchedulerEngine.doseUnitLabel(unit, isArabic)) }
                                        )
                                    }
                                }
                            }
                        }

                        // Frequency selector
                        Text(
                            text = strings.frequencyLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                MedFrequency.ONCE_DAILY to strings.freqOnceDaily,
                                MedFrequency.TWICE_DAILY to strings.freqTwiceDaily,
                                MedFrequency.THREE_TIMES to strings.freqThreeTimes,
                                MedFrequency.EVERY_X_HOURS to strings.freqEveryXHours,
                                MedFrequency.SPECIFIC_DAYS to strings.freqSpecificDays,
                                MedFrequency.AS_NEEDED to strings.freqAsNeeded
                            ).forEach { (freqId, label) ->
                                FilterChip(
                                    selected = frequencyType == freqId,
                                    onClick = {
                                        frequencyType = freqId
                                        scheduledTimes.clear()
                                        scheduledTimes.addAll(
                                            DoseSchedulerEngine.defaultTimesForFrequency(
                                                freqId,
                                                everyXHours,
                                                scheduledTimes.firstOrNull() ?: "08:00"
                                            )
                                        )
                                    },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }

                        if (frequencyType == MedFrequency.EVERY_X_HOURS) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(4, 6, 8, 12).forEach { hrs ->
                                    FilterChip(
                                        selected = everyXHours == hrs,
                                        onClick = {
                                            everyXHours = hrs
                                            val anchor = scheduledTimes.firstOrNull() ?: "08:00"
                                            scheduledTimes.clear()
                                            scheduledTimes.addAll(DoseSchedulerEngine.computeEveryXHoursTimes(anchor, hrs))
                                        },
                                        label = { Text(String.format(strings.everyHoursFormat, hrs)) }
                                    )
                                }
                            }
                        }

                        if (frequencyType == MedFrequency.SPECIFIC_DAYS) {
                            val dayLabels = if (isArabic) {
                                listOf(1 to "إثنين", 2 to "ثلاثاء", 3 to "أربعاء", 4 to "خميس", 5 to "جمعة", 6 to "سبت", 7 to "أحد")
                            } else {
                                listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dayLabels.forEach { (dayNum, dayLabel) ->
                                    val chosen = dayNum in selectedDays
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            if (chosen && selectedDays.size > 1) selectedDays.remove(dayNum)
                                            else if (!chosen) selectedDays.add(dayNum)
                                        },
                                        label = { Text(dayLabel) }
                                    )
                                }
                            }
                        }

                        if (frequencyType != MedFrequency.AS_NEEDED) {
                            Text(
                                text = strings.pickTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                scheduledTimes.forEachIndexed { idx, timeStr ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = DawakBrightBlue.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                openTimePicker(timeStr) { picked ->
                                                    if (frequencyType == MedFrequency.EVERY_X_HOURS && idx == 0) {
                                                        scheduledTimes.clear()
                                                        scheduledTimes.addAll(
                                                            DoseSchedulerEngine.computeEveryXHoursTimes(picked, everyXHours)
                                                        )
                                                    } else {
                                                        scheduledTimes[idx] = picked
                                                    }
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = DawakBrightBlue, modifier = Modifier.size(18.dp))
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = timeStr,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = dawakHeadingColor(isDark)
                                                )
                                            }
                                            if (scheduledTimes.size > 1 && frequencyType != MedFrequency.EVERY_X_HOURS) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = strings.cancel,
                                                    tint = dawakSecondaryTextColor(isDark),
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clickable { scheduledTimes.removeAt(idx) }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (frequencyType != MedFrequency.EVERY_X_HOURS && scheduledTimes.size < 6) {
                                    OutlinedButton(
                                        onClick = {
                                            openTimePicker("12:00") { picked ->
                                                if (picked !in scheduledTimes) scheduledTimes.add(picked)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.pickTime)
                                    }
                                }
                            }
                        }

                        // Meal relation
                        Text(
                            text = strings.mealRelationLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                MealRelation.ANYTIME to strings.mealAnytime,
                                MealRelation.BEFORE_MEAL to strings.mealBefore,
                                MealRelation.WITH_MEAL to strings.mealWith,
                                MealRelation.AFTER_MEAL to strings.mealAfter,
                                MealRelation.EMPTY_STOMACH to strings.mealEmptyStomach
                            ).forEach { (relId, label) ->
                                FilterChip(
                                    selected = mealRelation == relId,
                                    onClick = { mealRelation = relId },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DawakTextField(
                            value = remainingQtyText,
                            onValueChange = { remainingQtyText = it },
                            label = strings.remainingQtyLabel,
                            placeholder = "30",
                            singleLine = true,
                            enforceLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            inputTestTag = "med_remaining_qty_input"
                        )

                        Text(
                            text = strings.alertWhenDaysLeftLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 5, 7).forEach { days ->
                                FilterChip(
                                    selected = lowStockAlertDays == days,
                                    onClick = { lowStockAlertDays = days },
                                    label = { Text("$days") }
                                )
                            }
                        }

                        DawakSelectorField(
                            value = startDate,
                            label = strings.startDateLabel,
                            leadingIcon = Icons.Filled.CalendarToday,
                            enforceLtrValue = true,
                            onClick = { openDatePicker(startDate) { startDate = it } },
                            buttonTestTag = "med_start_date_selector"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DawakSelectorField(
                                value = endDate.ifBlank { strings.optionalTag },
                                label = strings.endDateLabel,
                                optionalLabel = strings.optionalTag,
                                leadingIcon = Icons.Filled.CalendarToday,
                                enforceLtrValue = endDate.isNotBlank(),
                                onClick = { openDatePicker(endDate.ifBlank { startDate }) { endDate = it } },
                                buttonTestTag = "med_end_date_selector",
                                modifier = Modifier.weight(1f)
                            )
                            if (endDate.isNotBlank()) {
                                OutlinedIconButton(
                                    onClick = { endDate = "" },
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                                }
                            }
                        }

                        RoyalGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.remindersToggleLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dawakHeadingColor(isDark),
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = remindersEnabled,
                                    onCheckedChange = { remindersEnabled = it }
                                )
                            }
                        }

                        DawakTextField(
                            value = notes,
                            onValueChange = { if (it.length <= 250) notes = it },
                            label = strings.notesOptional,
                            placeholder = strings.notesFieldHint,
                            optionalLabel = strings.optionalTag,
                            singleLine = false,
                            maxLines = 4,
                            maxLength = 250,
                            inputTestTag = "med_notes_input"
                        )

                        // Summary card
                        RoyalGlassCard(cornerRadius = 20.dp, isHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = listOf(medName, strength).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark)
                                )
                                Text(
                                    text = "${DoseSchedulerEngine.formatDoseQuantity(doseAmount)} ${
                                        DoseSchedulerEngine.doseUnitLabel(doseUnit, isArabic)
                                    } • " + (if (frequencyType == MedFrequency.AS_NEEDED) strings.freqAsNeeded else scheduledTimes.joinToString(", ")),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DawakBrightBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Edit mode Pause / Resume / Delete controls
                        if (existingMed != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onTogglePaused(existingMed)
                                        onBack()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (existingMed.status == MedStatus.ACTIVE) Icons.Filled.PauseCircle else Icons.Filled.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (existingMed.status == MedStatus.ACTIVE) strings.pauseMedicationAction
                                        else strings.resumeMedicationAction
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("delete_medication_button")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.deleteMedicationAction)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Wizard Navigation Footer
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                        ) {
                            Text(strings.previousPage, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (currentStep < 2) {
                        RoyalGradientButton(
                            onClick = {
                                if (currentStep == 0 && medName.isBlank()) {
                                    nameError = strings.errRequiredField
                                } else {
                                    currentStep++
                                }
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("med_wizard_next_button")
                        ) {
                            Text(strings.nextPage, color = DawakWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    } else {
                        RoyalGradientButton(
                            onClick = {
                                val conflicts = DoseSchedulerEngine.detectAllergyConflicts(
                                    medicationName = medName,
                                    activeIngredient = activeIngredient,
                                    categoryText = selectedCategoryText,
                                    allergiesCsv = allergiesCsv
                                )
                                if (conflicts.isNotEmpty()) {
                                    allergyConflicts = conflicts
                                } else {
                                    performFinalSave()
                                }
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("med_wizard_save_button")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = DawakWhite)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.saveMedicationAction, color = DawakWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }

                // Subtle capsule burst confirmation feedback on save
                if (showSaveBurst && !reducedMotion) {
                    val t = burstProgress.value
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                    ) {
                        val center = Offset(size.width * 0.65f, size.height * 0.5f)
                        val count = 10
                        for (i in 0 until count) {
                            val angle = (i * (360f / count)) * (Math.PI.toFloat() / 180f)
                            val radius = (22.dp.toPx() + 58.dp.toPx() * t)
                            val cx = center.x + cos(angle) * radius
                            val cy = center.y + sin(angle) * radius
                            val alpha = (1f - t).coerceIn(0f, 1f)
                            drawCircle(
                                color = if (i % 2 == 0) AccentTurquoise.copy(alpha = alpha) else StatusSuccess.copy(alpha = alpha),
                                radius = (5.dp.toPx() * (1f - t * 0.4f)),
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun inferDosageForm(raw: String): String {
    val norm = raw.lowercase()
    return when {
        norm.contains("cap") || norm.contains("كبسول") -> "capsule"
        norm.contains("syrup") || norm.contains("susp") || norm.contains("شراب") -> "syrup"
        norm.contains("inj") || norm.contains("amp") || norm.contains("vial") || norm.contains("حقن") -> "injection"
        norm.contains("drop") || norm.contains("قطر") -> "drops"
        norm.contains("cream") || norm.contains("oint") || norm.contains("gel") || norm.contains("كريم") -> "cream"
        norm.contains("inhal") || norm.contains("spray") || norm.contains("بخاخ") -> "inhaler"
        else -> "tablet"
    }
}

private fun defaultUnitForForm(form: String): String = when (form) {
    "capsule" -> "capsule"
    "syrup" -> "ml"
    "drops" -> "drop"
    "inhaler" -> "puff"
    "injection" -> "unit"
    "cream" -> "application"
    else -> "tablet"
}
