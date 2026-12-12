package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HealthSettingsEntity
import com.example.i18n.Strings
import com.example.ui.MyHealthUiState
import com.example.ui.components.DawakTextField
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.AllergyClassDefinition
import com.example.util.DoseSchedulerEngine
import com.example.util.SearchNormalizer
import kotlinx.coroutines.delay
import java.util.Locale

private enum class HealthProfileSection {
    CONDITIONS,
    ALLERGIES,
    NOTES,
    REMINDERS
}

private data class AllergyFamilyGroup(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val classIds: List<String>
)

private val ALLERGY_FAMILY_GROUPS = listOf(
    AllergyFamilyGroup(
        id = "antibiotics",
        titleEn = "Antibiotics",
        titleAr = "المضادات الحيوية",
        classIds = listOf("penicillin", "cephalosporin", "macrolide", "fluoroquinolone", "sulfa")
    ),
    AllergyFamilyGroup(
        id = "analgesics",
        titleEn = "Pain & Anti-inflammatory",
        titleAr = "المسكنات ومضادات الالتهاب",
        classIds = listOf("nsaid", "aspirin")
    ),
    AllergyFamilyGroup(
        id = "cardio",
        titleEn = "Heart & Cholesterol",
        titleAr = "أدوية القلب والكوليسترول",
        classIds = listOf("statin", "ace_inhibitor")
    ),
    AllergyFamilyGroup(
        id = "steroids",
        titleEn = "Corticosteroids",
        titleAr = "الكورتيزون",
        classIds = listOf("corticosteroid")
    )
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HealthProfileScreen(
    healthState: MyHealthUiState,
    language: AppLanguage,
    strings: Strings,
    onSaveProfile: (conditionsCsv: String, allergiesCsv: String, notes: String) -> Unit,
    onUpdateSettings: ((HealthSettingsEntity) -> HealthSettingsEntity) -> Unit,
    onRequestPermissions: () -> Unit,
    onDeleteAllHealthData: ((Boolean) -> Unit) -> Unit,
    onDirtyStateChanged: (Boolean) -> Unit = {},
    onShowSnackbar: (String) -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val reducedMotion = rememberPrefersReducedMotion()

    val profile = healthState.healthProfile
    val settings = healthState.healthSettings ?: HealthSettingsEntity(userId = healthState.userId ?: 0L)

    val savedConditions = remember(profile) {
        profile?.chronicConditionsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
    }
    val savedAllergies = remember(profile) {
        profile?.allergiesCsv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
    }
    val savedNotes = remember(profile) { profile?.notes.orEmpty().trim() }

    val selectedConditions = remember { mutableStateListOf<String>() }
    val selectedAllergies = remember { mutableStateListOf<String>() }
    var notes by remember { mutableStateOf("") }

    var showAllConditions by remember { mutableStateOf(false) }
    var showCustomConditionInput by remember { mutableStateOf(false) }
    var customConditionInput by remember { mutableStateOf("") }

    var allergySearchQuery by remember { mutableStateOf("") }
    var showCustomAllergyInput by remember { mutableStateOf(false) }
    var customAllergyInput by remember { mutableStateOf("") }
    val expandedAllergyGroups = remember { mutableStateMapOf<String, Boolean>() }

    var expandedSection by remember { mutableStateOf<HealthProfileSection?>(null) }
    var hasInitializedAccordion by remember { mutableStateOf(false) }
    var dangerZoneExpanded by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var isDeletingHealthData by remember { mutableStateOf(false) }
    var showSaveSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        selectedConditions.clear()
        selectedConditions.addAll(savedConditions)
        selectedAllergies.clear()
        selectedAllergies.addAll(savedAllergies)
        notes = profile?.notes.orEmpty()

        if (!hasInitializedAccordion) {
            expandedSection = when {
                savedConditions.isEmpty() -> HealthProfileSection.CONDITIONS
                savedAllergies.isEmpty() -> HealthProfileSection.ALLERGIES
                savedNotes.isBlank() -> HealthProfileSection.NOTES
                !settings.remindersEnabled -> HealthProfileSection.REMINDERS
                else -> null
            }
            hasInitializedAccordion = true
        }
    }

    val hasUnsavedChanges = selectedConditions.toList() != savedConditions ||
        selectedAllergies.toList() != savedAllergies ||
        notes.trim() != savedNotes

    LaunchedEffect(hasUnsavedChanges) {
        onDirtyStateChanged(hasUnsavedChanges)
    }

    DisposableEffect(Unit) {
        onDispose { onDirtyStateChanged(false) }
    }

    LaunchedEffect(showSaveSuccess) {
        if (showSaveSuccess) {
            delay(1300L)
            showSaveSuccess = false
        }
    }

    if (showDeleteAllDialog) {
        DeleteAllHealthDataGlassDialog(
            strings = strings,
            isDark = isDark,
            isDeleting = isDeletingHealthData,
            onConfirmDelete = {
                isDeletingHealthData = true
                onDeleteAllHealthData { success ->
                    isDeletingHealthData = false
                    showDeleteAllDialog = false
                    if (success) {
                        selectedConditions.clear()
                        selectedAllergies.clear()
                        notes = ""
                        customConditionInput = ""
                        allergySearchQuery = ""
                        customAllergyInput = ""
                        showCustomConditionInput = false
                        showCustomAllergyInput = false
                        showAllConditions = false
                        expandedAllergyGroups.clear()
                        dangerZoneExpanded = false
                        expandedSection = HealthProfileSection.CONDITIONS
                        onDirtyStateChanged(false)
                        onShowSnackbar(strings.deleteAllHealthDataDoneToast)
                    } else {
                        onShowSnackbar(strings.deleteAllHealthDataErrorToast)
                    }
                }
            },
            onDismiss = { showDeleteAllDialog = false }
        )
    }

    // Completion stats
    val hasConditions = selectedConditions.isNotEmpty()
    val hasAllergies = selectedAllergies.isNotEmpty()
    val hasNotes = notes.trim().isNotBlank()
    val hasReminders = settings.remindersEnabled

    val completionPercent = (if (hasConditions) 30 else 0) +
        (if (hasAllergies) 30 else 0) +
        (if (hasNotes) 20 else 0) +
        (if (hasReminders) 20 else 0)

    val missingSections = buildList {
        if (!hasConditions) add(strings.chronicConditionsTitle)
        if (!hasAllergies) add(strings.allergiesTitle)
        if (!hasNotes) add(strings.healthNotesSectionTitle)
        if (!hasReminders) add(strings.reminderPreferencesTitle)
    }
    val separator = if (isArabic) "، " else ", "

    // Localized summary labels
    fun conditionLabel(id: String): String {
        val found = DoseSchedulerEngine.COMMON_CHRONIC_CONDITIONS.firstOrNull { it.first == id }
        return if (found != null) (if (isArabic) found.third else found.second) else id
    }

    fun allergyLabel(id: String): String {
        val found = DoseSchedulerEngine.DRUG_ALLERGY_CLASSES.firstOrNull { it.id == id }
        return if (found != null) (if (isArabic) found.labelAr else found.labelEn) else id
    }

    val conditionsSummary = if (selectedConditions.isEmpty()) {
        strings.healthSectionNotAddedYet
    } else {
        selectedConditions.joinToString(separator) { conditionLabel(it) }
    }

    val allergiesSummary = if (selectedAllergies.isEmpty()) {
        strings.healthSectionNotAddedYet
    } else {
        selectedAllergies.joinToString(separator) { allergyLabel(it) }
    }

    val notesSummary = notes.trim().ifBlank { strings.healthSectionNotAddedYet }

    val remindersSummary = if (!settings.remindersEnabled) {
        if (isArabic) "التنبيهات متوقفة" else "Reminders off"
    } else {
        if (isArabic) "مفعّل • تأجيل ${settings.defaultSnoozeMinutes}د"
        else "On • ${settings.defaultSnoozeMinutes}m snooze"
    }

    val normalizedAllergyQuery = remember(allergySearchQuery) {
        SearchNormalizer.normalizeForSearch(allergySearchQuery)
    }
    val allergyById = remember {
        DoseSchedulerEngine.DRUG_ALLERGY_CLASSES.associateBy { it.id }
    }
    val filteredAllergyGroups: List<Pair<AllergyFamilyGroup, List<AllergyClassDefinition>>> = remember(normalizedAllergyQuery) {
        ALLERGY_FAMILY_GROUPS.mapNotNull { group ->
            val classes = group.classIds.mapNotNull { allergyById[it] }.filter { def ->
                if (normalizedAllergyQuery.isBlank()) true
                else {
                    SearchNormalizer.normalizeForSearch(def.labelEn).contains(normalizedAllergyQuery) ||
                        SearchNormalizer.normalizeForSearch(def.labelAr).contains(normalizedAllergyQuery) ||
                        def.keywords.any { SearchNormalizer.normalizeForSearch(it).contains(normalizedAllergyQuery) }
                }
            }
            if (classes.isEmpty()) null else group to classes
        }
    }

    fun pickQuietTime(initial: String, onPicked: (String) -> Unit) {
        val parts = initial.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 23
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(String.format(Locale.US, "%02d:%02d", hour, minute)) },
            h,
            m,
            true
        ).show()
    }

    val segmentedColors = SegmentedButtonDefaults.colors(
        activeContainerColor = AccentTealDeep,
        activeContentColor = DawakWhite,
        inactiveContainerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.56f) else DawakWhite.copy(alpha = 0.88f),
        inactiveContentColor = dawakHeadingColor(isDark),
        activeBorderColor = HealthProfileTealBright.copy(alpha = 0.72f),
        inactiveBorderColor = AccentTurquoise.copy(alpha = if (isDark) 0.28f else 0.24f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("health_profile_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Completion Header Summary Card
            item {
                HealthProfileCompletionCard(
                    completionFraction = completionPercent / 100f,
                    percent = completionPercent,
                    missingItemsText = missingSections.joinToString(separator),
                    isComplete = missingSections.isEmpty(),
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    strings = strings
                )
            }

            // Fixed Medical Disclaimer
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AccentTurquoise.copy(alpha = if (isDark) 0.12f else 0.08f),
                    border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.34f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_health_fixed_disclaimer")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = if (isDark) HealthProfileTealBright else AccentTealDeep,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.myHealthMedicalDisclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = dawakBodyColor(isDark),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2A. Accordion Card 1: Chronic Conditions
            item {
                val isOpen = expandedSection == HealthProfileSection.CONDITIONS
                HealthAccordionCard(
                    title = strings.chronicConditionsTitle,
                    summary = conditionsSummary,
                    icon = Icons.Filled.FavoriteBorder,
                    accentColor = AccentTurquoise,
                    expanded = isOpen,
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    headerTestTag = "accordion_header_conditions",
                    onToggle = {
                        expandedSection = if (isOpen) null else HealthProfileSection.CONDITIONS
                    }
                ) {
                    if (selectedConditions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedConditions.forEach { condId ->
                                RemovableTealChip(
                                    label = conditionLabel(condId),
                                    removeContentDescription = strings.delete,
                                    isDark = isDark,
                                    reducedMotion = reducedMotion,
                                    testTag = "selected_condition_chip_$condId",
                                    onRemove = { selectedConditions.remove(condId) }
                                )
                            }
                        }
                    }

                    val unselectedCommon = DoseSchedulerEngine.COMMON_CHRONIC_CONDITIONS.filter {
                        it.first !in selectedConditions
                    }
                    val visibleLimit = 6
                    val displayedCommon = if (showAllConditions) unselectedCommon else unselectedCommon.take(visibleLimit)
                    val hasMoreCommon = unselectedCommon.size > visibleLimit

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayedCommon.forEach { (id, en, ar) ->
                            OutlineChoiceChip(
                                label = if (isArabic) ar else en,
                                isDark = isDark,
                                testTag = "option_condition_chip_$id",
                                onClick = {
                                    if (id !in selectedConditions) selectedConditions.add(id)
                                }
                            )
                        }

                        if (hasMoreCommon) {
                            OutlineChoiceChip(
                                label = if (showAllConditions) strings.showLessAction else strings.showMoreAction,
                                isDark = isDark,
                                isAccentAction = true,
                                testTag = "toggle_more_conditions_chip",
                                onClick = { showAllConditions = !showAllConditions }
                            )
                        }

                        OutlineChoiceChip(
                            label = strings.addOtherChipLabel,
                            isDark = isDark,
                            isAccentAction = true,
                            testTag = "add_custom_condition_chip",
                            onClick = { showCustomConditionInput = !showCustomConditionInput }
                        )
                    }

                    AnimatedVisibility(visible = showCustomConditionInput) {
                        InlineAddChipRow(
                            value = customConditionInput,
                            onValueChange = { customConditionInput = it },
                            placeholder = strings.customConditionOrAllergyHint,
                            addLabel = strings.addOtherChipConfirm,
                            inputTestTag = "custom_condition_input",
                            confirmTestTag = "confirm_custom_condition_button",
                            onAdd = {
                                val clean = customConditionInput.trim()
                                if (clean.isNotBlank() && clean !in selectedConditions) {
                                    selectedConditions.add(clean)
                                }
                                customConditionInput = ""
                                showCustomConditionInput = false
                            }
                        )
                    }
                }
            }

            // 2B. Accordion Card 2: Drug Allergies
            item {
                val isOpen = expandedSection == HealthProfileSection.ALLERGIES
                HealthAccordionCard(
                    title = strings.allergiesTitle,
                    summary = allergiesSummary,
                    icon = Icons.Filled.Warning,
                    accentColor = AccentTurquoise,
                    expanded = isOpen,
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    headerTestTag = "accordion_header_allergies",
                    onToggle = {
                        expandedSection = if (isOpen) null else HealthProfileSection.ALLERGIES
                    }
                ) {
                    DawakTextField(
                        value = allergySearchQuery,
                        onValueChange = { allergySearchQuery = it },
                        placeholder = strings.searchAllergyHint,
                        leadingIcon = Icons.Filled.Search,
                        singleLine = true,
                        trailingContent = if (allergySearchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { allergySearchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = strings.cancel)
                                }
                            }
                        } else null,
                        inputTestTag = "allergy_search_input"
                    )

                    if (selectedAllergies.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedAllergies.forEach { allergyId ->
                                RemovableTealChip(
                                    label = allergyLabel(allergyId),
                                    removeContentDescription = strings.delete,
                                    isDark = isDark,
                                    reducedMotion = reducedMotion,
                                    testTag = "selected_allergy_chip_$allergyId",
                                    onRemove = { selectedAllergies.remove(allergyId) }
                                )
                            }
                        }
                    }

                    val isSearching = normalizedAllergyQuery.isNotBlank()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredAllergyGroups.forEach { (group, classes) ->
                            val isGroupOpen = isSearching || (expandedAllergyGroups[group.id] == true)
                            val groupChevron by animateFloatAsState(
                                targetValue = if (isGroupOpen) 180f else 0f,
                                animationSpec = if (reducedMotion) tween(0) else tween(180),
                                label = "allergyGroupChevron_${group.id}"
                            )
                            val unselectedInGroup = classes.filter { it.id !in selectedAllergies }
                            if (unselectedInGroup.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.52f) else Color(0xFFF5F9FF),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDark) DawakBrightBlue.copy(alpha = 0.25f) else Color(0xFFCFE2FA)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable(role = Role.Button) {
                                                    expandedAllergyGroups[group.id] = !isGroupOpen
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                .testTag("allergy_family_group_${group.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isArabic) group.titleAr else group.titleEn,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = dawakHeadingColor(isDark)
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = dawakSecondaryTextColor(isDark),
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .graphicsLayer { rotationZ = groupChevron }
                                            )
                                        }

                                        AnimatedVisibility(visible = isGroupOpen) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                            ) {
                                                unselectedInGroup.forEach { def ->
                                                    OutlineChoiceChip(
                                                        label = if (isArabic) def.labelAr else def.labelEn,
                                                        isDark = isDark,
                                                        testTag = "option_allergy_chip_${def.id}",
                                                        onClick = {
                                                            if (def.id !in selectedAllergies) {
                                                                selectedAllergies.add(def.id)
                                                            }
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlineChoiceChip(
                            label = strings.addOtherChipLabel,
                            isDark = isDark,
                            isAccentAction = true,
                            testTag = "add_custom_allergy_chip",
                            onClick = { showCustomAllergyInput = !showCustomAllergyInput }
                        )
                    }

                    AnimatedVisibility(visible = showCustomAllergyInput) {
                        InlineAddChipRow(
                            value = customAllergyInput,
                            onValueChange = { customAllergyInput = it },
                            placeholder = strings.customConditionOrAllergyHint,
                            addLabel = strings.addOtherChipConfirm,
                            inputTestTag = "custom_allergy_input",
                            confirmTestTag = "confirm_custom_allergy_button",
                            onAdd = {
                                val clean = customAllergyInput.trim()
                                if (clean.isNotBlank() && clean !in selectedAllergies) {
                                    selectedAllergies.add(clean)
                                }
                                customAllergyInput = ""
                                showCustomAllergyInput = false
                            }
                        )
                    }
                }
            }

            // 2C. Accordion Card 3: Health Notes
            item {
                val isOpen = expandedSection == HealthProfileSection.NOTES
                HealthAccordionCard(
                    title = strings.healthNotesSectionTitle,
                    summary = notesSummary,
                    icon = Icons.AutoMirrored.Filled.Notes,
                    accentColor = AccentTurquoise,
                    expanded = isOpen,
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    headerTestTag = "accordion_header_notes",
                    onToggle = {
                        expandedSection = if (isOpen) null else HealthProfileSection.NOTES
                    }
                ) {
                    DawakTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 280) notes = it },
                        label = strings.healthPersonalNotesLabel,
                        placeholder = strings.notesFieldHint,
                        optionalLabel = strings.optionalTag,
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6,
                        maxLength = 280,
                        inputTestTag = "health_profile_notes_input"
                    )
                }
            }

            // 2D. Accordion Card 4: Reminder Preferences
            item {
                val isOpen = expandedSection == HealthProfileSection.REMINDERS
                HealthAccordionCard(
                    title = strings.reminderPreferencesTitle,
                    summary = remindersSummary,
                    icon = Icons.Filled.NotificationsActive,
                    accentColor = AccentTurquoise,
                    expanded = isOpen,
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    headerTestTag = "accordion_header_reminders",
                    onToggle = {
                        expandedSection = if (isOpen) null else HealthProfileSection.REMINDERS
                    }
                ) {
                    SwitchSettingRow(
                        title = strings.remindersToggleLabel,
                        checked = settings.remindersEnabled,
                        isDark = isDark,
                        onCheckedChange = { enabled ->
                            if (enabled) onRequestPermissions()
                            onUpdateSettings { it.copy(remindersEnabled = enabled) }
                        }
                    )

                    SwitchSettingRow(
                        title = strings.followUpReminderLabel,
                        checked = settings.followUpEnabled,
                        isDark = isDark,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(followUpEnabled = enabled) }
                        }
                    )

                    Text(
                        text = strings.defaultSnoozeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    val snoozeOptions = listOf(10, 15, 30, 60)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        snoozeOptions.forEachIndexed { idx, mins ->
                            SegmentedButton(
                                selected = settings.defaultSnoozeMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(defaultSnoozeMinutes = mins) } },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = snoozeOptions.size),
                                colors = segmentedColors
                            ) {
                                Text("${mins}m", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }

                    Text(
                        text = strings.missedGraceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    val missedOptions = listOf(60 to "1h", 120 to "2h", 240 to "4h")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        missedOptions.forEachIndexed { idx, (mins, label) ->
                            SegmentedButton(
                                selected = settings.missedGraceMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(missedGraceMinutes = mins) } },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = missedOptions.size),
                                colors = segmentedColors
                            ) {
                                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }

                    RoyalSectionDivider()

                    SwitchSettingRow(
                        title = strings.quietHoursLabel,
                        checked = settings.quietHoursEnabled,
                        isDark = isDark,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(quietHoursEnabled = enabled) }
                        }
                    )

                    AnimatedVisibility(visible = settings.quietHoursEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pickQuietTime(settings.quietStartHHmm) { picked ->
                                        onUpdateSettings { it.copy(quietStartHHmm = picked) }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(settings.quietStartHHmm, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    pickQuietTime(settings.quietEndHHmm) { picked ->
                                        onUpdateSettings { it.copy(quietEndHHmm = picked) }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(settings.quietEndHHmm, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    SwitchSettingRow(
                        title = strings.soundVibrationLabel,
                        checked = settings.soundEnabled,
                        isDark = isDark,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(soundEnabled = enabled, vibrationEnabled = enabled) }
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SwitchSettingRow(
                            title = strings.privateNotificationLabel,
                            checked = settings.privateNotificationMode,
                            isDark = isDark,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(privateNotificationMode = enabled) }
                            }
                        )
                        Text(
                            text = strings.privateNotificationDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = dawakSecondaryTextColor(isDark)
                        )
                    }
                }
            }

            // 3. Collapsed-by-default Danger Zone Card
            item {
                val dangerChevron by animateFloatAsState(
                    targetValue = if (dangerZoneExpanded) 180f else 0f,
                    animationSpec = if (reducedMotion) tween(0) else tween(200),
                    label = "dangerZoneChevron"
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.10f else 0.05f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(role = Role.Button) {
                                    dangerZoneExpanded = !dangerZoneExpanded
                                }
                                .padding(12.dp)
                                .testTag("danger_zone_header"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusError.copy(alpha = if (isDark) 0.18f else 0.10f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = StatusError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.dangerZoneTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusError
                                )
                                Text(
                                    text = strings.dangerZoneSub,
                                    fontSize = 12.sp,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = StatusError.copy(alpha = 0.80f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = dangerChevron }
                            )
                        }

                        AnimatedVisibility(
                            visible = dangerZoneExpanded,
                            enter = if (reducedMotion) fadeIn(tween(0)) else expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = if (reducedMotion) fadeOut(tween(0)) else shrinkVertically(tween(180)) + fadeOut(tween(120))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showDeleteAllDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                    border = BorderStroke(1.2.dp, StatusError.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("delete_all_health_data_button")
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.deleteAllHealthDataAction, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Save Action anchored cleanly above persistent bottom bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            (if (isDark) DawakDarkNavy else Color(0xFFF4F9FF)).copy(alpha = 0.88f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            FloatingHealthSaveBar(
                enabled = hasUnsavedChanges,
                showSuccessCheck = showSaveSuccess,
                isDark = isDark,
                strings = strings,
                onSave = {
                    focusManager.clearFocus()
                    onSaveProfile(
                        selectedConditions.joinToString(","),
                        selectedAllergies.joinToString(","),
                        notes
                    )
                    showSaveSuccess = true
                    onShowSnackbar(strings.healthProfileSavedToast)
                }
            )
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    checked: Boolean,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = dawakHeadingColor(isDark),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DawakWhite,
                checkedTrackColor = AccentTealDeep,
                checkedBorderColor = HealthProfileTealBright.copy(alpha = 0.72f)
            )
        )
    }
}
