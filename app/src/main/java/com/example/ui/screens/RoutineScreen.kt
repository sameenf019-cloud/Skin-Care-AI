package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.model.RoutinePeriod
import com.example.model.RoutineStep
import com.example.model.SkinType
import com.example.model.UserSkinProfile
import com.example.ui.components.BotanicalCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningSoft
import com.example.ui.theme.BlushPinkDeep
import com.example.ui.theme.BlushPinkSoft
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SageGreenSoft
import com.example.viewmodel.SkincareDashboardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineScreen(
    data: SkincareDashboardData,
    isBusy: Boolean,
    onToggleStep: (RoutineStep) -> Unit,
    onSaveStep: (RoutineStep) -> Unit,
    onDeleteStep: (String) -> Unit,
    onUpdateReminder: (UserSkinProfile) -> Unit,
    onRegenerateRoutine: (SkinType, List<String>) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(RoutinePeriod.MORNING) }
    var editingStep by remember { mutableStateOf<RoutineStep?>(null) }
    var showStepSheet by remember { mutableStateOf(false) }

    val today = DateUtils.todayIso()
    val filteredSteps = data.routineSteps
        .filter { it.period == selectedPeriod.name }
        .sortedBy { it.stepNumber }

    val completedCount = filteredSteps.count { it.isCompletedOn(today) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val nextNum = (filteredSteps.maxOfOrNull { it.stepNumber } ?: 0L) + 1L
                    editingStep = RoutineStep(
                        period = selectedPeriod.name,
                        stepNumber = nextNum,
                        frequency = if (selectedPeriod == RoutinePeriod.MORNING) "Daily AM" else "Daily PM"
                    )
                    showStepSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_routine_step_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add routine step")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Daily Skincare Routine",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Consistent, gentle steps tailored for ${data.profile.skinType.lowercase()} skin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_routine_ritual),
                        contentDescription = "Botanical skincare cleanser, cream jar, jade stone and pink blossom",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                item {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RoutinePeriod.entries.forEachIndexed { idx, period ->
                            SegmentedButton(
                                selected = selectedPeriod == period,
                                onClick = { selectedPeriod = period },
                                shape = SegmentedButtonDefaults.itemShape(idx, RoutinePeriod.entries.size),
                                modifier = Modifier.testTag("routine_tab_${period.name.lowercase()}")
                            ) {
                                Text("${period.label} Routine")
                            }
                        }
                    }
                }

                // Reminder & Progress summary row
                item {
                    val isReminderOn = if (selectedPeriod == RoutinePeriod.MORNING) {
                        data.profile.morningReminderEnabled
                    } else {
                        data.profile.eveningReminderEnabled
                    }
                    val reminderTime = if (selectedPeriod == RoutinePeriod.MORNING) {
                        data.profile.morningReminderTime
                    } else {
                        data.profile.eveningReminderTime
                    }
                    BotanicalCard(
                        containerColor = if (selectedPeriod == RoutinePeriod.MORNING) {
                            SageGreenSoft.copy(alpha = 0.5f)
                        } else {
                            BlushPinkSoft.copy(alpha = 0.55f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${selectedPeriod.label} Reminder ($reminderTime)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "$completedCount of ${filteredSteps.size} steps completed today",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isReminderOn,
                                onCheckedChange = { checked ->
                                    val updated = if (selectedPeriod == RoutinePeriod.MORNING) {
                                        data.profile.copy(morningReminderEnabled = checked)
                                    } else {
                                        data.profile.copy(eveningReminderEnabled = checked)
                                    }
                                    onUpdateReminder(updated)
                                },
                                modifier = Modifier.testTag("routine_reminder_switch")
                            )
                        }
                    }
                }

                // Active conflict warning if user added multiple strong actives
                if (data.routineConflicts.isNotEmpty()) {
                    item {
                        BotanicalCard(
                            containerColor = AmberWarningSoft,
                            borderColor = AmberWarning.copy(alpha = 0.4f)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = "Active ingredient caution",
                                    tint = AmberWarning,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Gentle Barrier Precaution",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AmberWarning
                                    )
                                    data.routineConflicts.forEach { warning ->
                                        Text(
                                            text = warning,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredSteps.isEmpty()) {
                    item {
                        BotanicalCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No ${selectedPeriod.label.lowercase()} steps added yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Start with a gentle cleanser and moisturizer, or generate a beginner-safe starter routine.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        onRegenerateRoutine(
                                            SkinType.fromRaw(data.profile.skinType),
                                            data.profile.concerns
                                        )
                                    }
                                ) {
                                    Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Generate Gentle Starter Routine")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredSteps, key = { it.id }) { step ->
                        RoutineStepCard(
                            step = step,
                            isDoneToday = step.isCompletedOn(today),
                            onToggle = { onToggleStep(step) },
                            onEdit = {
                                editingStep = step
                                showStepSheet = true
                            },
                            onDelete = { onDeleteStep(step.id) }
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            onRegenerateRoutine(
                                SkinType.fromRaw(data.profile.skinType),
                                data.profile.concerns
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("regenerate_routine_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset to Gentle Profile-Based Routine")
                    }
                }

                item {
                    MedicalDisclaimerBanner(compact = true)
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showStepSheet && editingStep != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStepSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            RoutineStepEditorSheet(
                initialStep = editingStep!!,
                onDismiss = { showStepSheet = false },
                onSave = { updated ->
                    onSaveStep(updated)
                    showStepSheet = false
                }
            )
        }
    }
}

@Composable
private fun RoutineStepCard(
    step: RoutineStep,
    isDoneToday: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    BotanicalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDoneToday) SageGreenSoft else BlushPinkSoft,
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onToggle)
                    .testTag("toggle_step_${step.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDoneToday) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (isDoneToday) "Completed step ${step.stepNumber}" else "Complete step ${step.stepNumber}",
                        tint = if (isDoneToday) SageGreenDeep else BlushPinkDeep,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = "Step ${step.stepNumber}")
                        StatusPill(
                            text = step.category,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit step", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete step", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(
                    text = step.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Frequency: ${step.frequency}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (step.instructions.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = step.instructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (step.precautions.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BlushPinkSoft.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "Precaution: ${step.precautions}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BlushPinkDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineStepEditorSheet(
    initialStep: RoutineStep,
    onDismiss: () -> Unit,
    onSave: (RoutineStep) -> Unit
) {
    var period by remember { mutableStateOf(RoutinePeriod.fromRaw(initialStep.period)) }
    var stepNumText by remember { mutableStateOf(initialStep.stepNumber.toString()) }
    var category by remember { mutableStateOf(initialStep.category) }
    var productName by remember { mutableStateOf(initialStep.productName) }
    var instructions by remember { mutableStateOf(initialStep.instructions) }
    var frequency by remember { mutableStateOf(initialStep.frequency) }
    var precautions by remember { mutableStateOf(initialStep.precautions) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (initialStep.id.isBlank()) "Add Routine Step" else "Edit Routine Step",
            style = MaterialTheme.typography.headlineSmall
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            RoutinePeriod.entries.forEachIndexed { idx, p ->
                SegmentedButton(
                    selected = period == p,
                    onClick = { period = p },
                    shape = SegmentedButtonDefaults.itemShape(idx, RoutinePeriod.entries.size)
                ) {
                    Text(p.label)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = stepNumText,
                onValueChange = { stepNumText = it.filter { ch -> ch.isDigit() }.take(2) },
                label = { Text("Step #") },
                singleLine = true,
                modifier = Modifier.width(92.dp)
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it; errorMsg = null },
                label = { Text("Category (e.g., Cleanser)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = productName,
            onValueChange = { productName = it; errorMsg = null },
            label = { Text("Product Name *") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("routine_step_product_input")
        )
        OutlinedTextField(
            value = frequency,
            onValueChange = { frequency = it },
            label = { Text("Recommended Frequency") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = instructions,
            onValueChange = { instructions = it },
            label = { Text("Instructions") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = precautions,
            onValueChange = { precautions = it },
            label = { Text("Important Precautions") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorMsg.isNullOrBlank()) {
            Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val stepNum = stepNumText.toLongOrNull()?.coerceIn(1L, 20L) ?: 1L
                    if (category.isBlank()) {
                        errorMsg = "Please enter a category (e.g., Gentle Cleanser)."
                        return@Button
                    }
                    if (productName.isBlank()) {
                        errorMsg = "Please enter a product name."
                        return@Button
                    }
                    onSave(
                        initialStep.copy(
                            period = period.name,
                            stepNumber = stepNum,
                            category = category.trim(),
                            productName = productName.trim(),
                            instructions = instructions.trim(),
                            frequency = frequency.trim().ifBlank { "Daily" },
                            precautions = precautions.trim()
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_routine_step_button")
            ) {
                Text("Save Step")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}
