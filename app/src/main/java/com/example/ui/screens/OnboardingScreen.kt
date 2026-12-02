package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.SkinType
import com.example.model.UserSkinProfile
import com.example.ui.components.BotanicalCard
import com.example.ui.components.MedicalDisclaimerBanner

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserSkinProfile,
    isEditingExisting: Boolean,
    isSaving: Boolean,
    onSaveProfile: (UserSkinProfile, Boolean) -> Unit,
    onCancelOrSkip: () -> Unit
) {
    if (isEditingExisting) {
        BackHandler(onBack = onCancelOrSkip)
    }

    var displayName by remember(initialProfile) { mutableStateOf(initialProfile.displayName) }
    var ageRange by remember(initialProfile) { mutableStateOf(initialProfile.ageRange.ifBlank { "25-34" }) }
    var selectedSkinType by remember(initialProfile) { mutableStateOf(SkinType.fromRaw(initialProfile.skinType)) }
    var selectedConcerns by remember(initialProfile) { mutableStateOf(initialProfile.concerns.toSet()) }
    var currentProductsNote by remember(initialProfile) { mutableStateOf(initialProfile.currentProductsNote) }
    var selectedSensitivities by remember(initialProfile) { mutableStateOf(initialProfile.sensitivities.toSet()) }
    var routineLevel by remember(initialProfile) { mutableStateOf(initialProfile.currentRoutineLevel.ifBlank { "Beginner" }) }
    var selectedGoals by remember(initialProfile) { mutableStateOf(initialProfile.skincareGoals.toSet()) }
    var selectedLanguage by remember(initialProfile) { mutableStateOf(AppLanguage.fromRaw(initialProfile.language)) }
    var regenerateRoutine by remember { mutableStateOf(!isEditingExisting) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val ageOptions = listOf("Under 18", "18-24", "25-34", "35-44", "45-54", "55+")
    val concernOptions = listOf(
        "Dryness", "Acne", "Blackheads", "Dark spots", "Uneven skin tone", "Redness", "Dullness"
    )
    val sensitivityOptions = listOf(
        "Fragrance", "Essential oils", "Alcohol denat", "Strong AHA/BHA", "Retinoids", "Benzoyl peroxide", "None known"
    )
    val levelOptions = listOf("No routine yet", "Beginner", "Consistent AM/PM", "Experienced")
    val goalOptions = listOf(
        "Calm redness", "Hydration", "Clearer pores", "Even tone", "Barrier support", "Daily SPF habit"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditingExisting) "Edit Skin Profile" else "Personalize Your Skin Profile",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    if (isEditingExisting) {
                        IconButton(
                            onClick = onCancelOrSkip,
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Go back"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BotanicalCard {
                    Text(
                        text = "About You",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it; validationError = null },
                        label = { Text("Your Name or Nickname") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Age Range", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ageOptions.forEach { option ->
                            FilterChip(
                                selected = ageRange == option,
                                onClick = { ageRange = option },
                                label = { Text(option) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Preferred Assistant Language", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }

                BotanicalCard {
                    Text(
                        text = "Skin Type",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedSkinType.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SkinType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedSkinType == type,
                                onClick = { selectedSkinType = type },
                                leadingIcon = if (selectedSkinType == type) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(type.label) },
                                modifier = Modifier.testTag("skin_type_${type.label.lowercase()}")
                            )
                        }
                    }
                }

                BotanicalCard {
                    Text("Main Skin Concerns", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        concernOptions.forEach { concern ->
                            val selected = concern in selectedConcerns
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedConcerns = if (selected) selectedConcerns - concern else selectedConcerns + concern
                                },
                                label = { Text(concern) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Known Ingredient Sensitivities", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sensitivityOptions.forEach { item ->
                            val selected = item in selectedSensitivities
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedSensitivities = if (item == "None known") {
                                        if (selected) emptySet() else setOf("None known")
                                    } else {
                                        val withoutNone = selectedSensitivities - "None known"
                                        if (selected) withoutNone - item else withoutNone + item
                                    }
                                },
                                label = { Text(item) }
                            )
                        }
                    }
                }

                BotanicalCard {
                    Text("Current Routine & Products", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        levelOptions.forEach { lvl ->
                            FilterChip(
                                selected = routineLevel == lvl,
                                onClick = { routineLevel = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = currentProductsNote,
                        onValueChange = { currentProductsNote = it },
                        label = { Text("Current skincare products you use (optional)") },
                        placeholder = { Text("e.g., Gentle cleanser, moisturizer, SPF") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Skincare Goals", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        goalOptions.forEach { goal ->
                            val selected = goal in selectedGoals
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedGoals = if (selected) selectedGoals - goal else selectedGoals + goal
                                },
                                label = { Text(goal) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = regenerateRoutine,
                            onCheckedChange = { regenerateRoutine = it }
                        )
                        Text(
                            text = "Generate a gentle starter AM/PM routine tailored to this profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        if (displayName.isBlank()) {
                            validationError = "Please enter your name or nickname."
                            return@Button
                        }
                        val updated = initialProfile.copy(
                            displayName = displayName.trim(),
                            ageRange = ageRange,
                            skinType = selectedSkinType.label,
                            concerns = selectedConcerns.toList(),
                            currentProductsNote = currentProductsNote.trim(),
                            sensitivities = selectedSensitivities.toList(),
                            currentRoutineLevel = routineLevel,
                            skincareGoals = selectedGoals.toList(),
                            language = selectedLanguage.label,
                            onboardingCompleted = true
                        )
                        onSaveProfile(updated, regenerateRoutine)
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_skin_profile_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isEditingExisting) "Save Profile Changes" else "Save & Open My Dashboard",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (!isEditingExisting) {
                    OutlinedButton(
                        onClick = onCancelOrSkip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("skip_onboarding_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Explore Demo Dashboard First")
                    }
                }

                MedicalDisclaimerBanner(compact = true)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
