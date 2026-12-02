package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DateUtils
import com.example.model.RoutineCompletion
import com.example.model.SkinProgressLog
import com.example.ui.components.BotanicalCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlushPinkAccent
import com.example.ui.theme.BlushPinkDeep
import com.example.ui.theme.BlushPinkSoft
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SageGreenMist
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.SageGreenSoft
import com.example.viewmodel.SkincareDashboardData
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkinJournalScreen(
    data: SkincareDashboardData,
    onSaveLog: (SkinProgressLog, Uri?) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Journal, 1 = Progress Charts
    var chartWindowDays by remember { mutableStateOf(7) } // 7 = Weekly, 30 = Monthly
    var showLogSheet by remember { mutableStateOf(false) }

    val logs = data.progressLogs

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showLogSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_progress_log_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Log skin progress")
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Skin Journal & Progress",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Photos stay private on your device and cannot diagnose conditions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Skin Journal", "Progress Charts").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(idx, 2),
                                modifier = Modifier.testTag("journal_tab_$idx")
                            ) {
                                Text(label)
                            }
                        }
                    }
                }

                if (selectedTab == 1) {
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf(7 to "Weekly (7d)", 30 to "Monthly (30d)").forEachIndexed { idx, pair ->
                                SegmentedButton(
                                    selected = chartWindowDays == pair.first,
                                    onClick = { chartWindowDays = pair.first },
                                    shape = SegmentedButtonDefaults.itemShape(idx, 2)
                                ) {
                                    Text(pair.second)
                                }
                            }
                        }
                    }

                    item {
                        RoutineCompletionChartCard(
                            completions = data.completions,
                            windowDays = chartWindowDays
                        )
                    }

                    item {
                        SkinTrendChartCard(
                            logs = logs,
                            windowDays = chartWindowDays
                        )
                    }
                } else {
                    if (logs.size >= 2) {
                        item {
                            CompareEntriesCard(
                                earliest = logs.last(),
                                latest = logs.first()
                            )
                        }
                    }

                    if (logs.isEmpty()) {
                        item {
                            BotanicalCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No skin entries yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Tap + to record daily dryness, oiliness, irritation, breakouts, and optional private photos.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            ProgressLogCard(
                                log = log,
                                onDelete = { onDeleteLog(log.id) }
                            )
                        }
                    }
                }

                item {
                    MedicalDisclaimerBanner(compact = true)
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showLogSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLogSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ProgressLogEditorSheet(
                onDismiss = { showLogSheet = false },
                onSave = { log, uri ->
                    onSaveLog(log, uri)
                    showLogSheet = false
                }
            )
        }
    }
}

@Composable
private fun CompareEntriesCard(
    earliest: SkinProgressLog,
    latest: SkinProgressLog
) {
    BotanicalCard(containerColor = SageGreenMist) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Compare, contentDescription = null, tint = SageGreenDeep)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Progress Comparison", style = MaterialTheme.typography.titleMedium, color = SageGreenDeep)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ComparisonColumn(
                label = "Earlier (${DateUtils.formatDisplayDate(earliest.dateIso)})",
                log = earliest,
                modifier = Modifier.weight(1f)
            )
            ComparisonColumn(
                label = "Latest (${DateUtils.formatDisplayDate(latest.dateIso)})",
                log = latest,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ComparisonColumn(
    label: String,
    log: SkinProgressLog,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            if (log.localPhotoUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(log.localPhotoUri),
                    contentDescription = "Private comparison photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Text("Comfort: ${log.overallScore}/5", style = MaterialTheme.typography.bodySmall)
            Text("Dryness: ${log.drynessLevel}/5 • Oil: ${log.oilinessLevel}/5", style = MaterialTheme.typography.labelSmall)
            Text("Irritation: ${log.irritationLevel}/5 • Breakouts: ${log.breakoutsLevel}/5", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ProgressLogCard(
    log: SkinProgressLog,
    onDelete: () -> Unit
) {
    BotanicalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = DateUtils.formatDisplayDate(log.dateIso))
                StatusPill(
                    text = "Comfort ${log.overallScore}/5",
                    containerColor = BlushPinkSoft,
                    contentColor = BlushPinkDeep
                )
                if (log.demoItem) {
                    StatusPill(
                        text = "Demo",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricMiniBadge("Dryness", log.drynessLevel, Modifier.weight(1f))
            MetricMiniBadge("Oiliness", log.oilinessLevel, Modifier.weight(1f))
            MetricMiniBadge("Irritation", log.irritationLevel, Modifier.weight(1f))
            MetricMiniBadge("Breakouts", log.breakoutsLevel, Modifier.weight(1f))
        }
        if (log.localPhotoUri.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = Uri.parse(log.localPhotoUri),
                contentDescription = "Private skin progress photo for ${log.dateIso}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
        }
        if (log.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(log.notes, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MetricMiniBadge(label: String, level: Long, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$level/5", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RoutineCompletionChartCard(
    completions: List<RoutineCompletion>,
    windowDays: Int
) {
    val cutoff = DateUtils.daysAgoIso(windowDays - 1)
    val recent = completions.filter { it.dateIso >= cutoff }.takeLast(if (windowDays <= 7) 7 else 14)

    BotanicalCard {
        Text(
            text = if (windowDays <= 7) "Weekly Routine Consistency" else "Monthly Routine Consistency",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Daily morning & evening completion percentage",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (recent.isEmpty()) {
            Text(
                text = "Check off routine steps to build your consistency chart.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val barColor = SageGreenPrimary
            val trackColor = SageGreenSoft
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val count = recent.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.52f).coerceAtMost(36.dp.toPx())
                recent.forEachIndexed { index, item ->
                    val x = index * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    val pct = item.totalPercentage / 100f
                    val filledH = size.height * pct
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - filledH),
                        size = Size(barWidth, filledH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                recent.take(7).forEach {
                    Text(
                        text = DateUtils.shortWeekdayLabel(it.dateIso),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinTrendChartCard(
    logs: List<SkinProgressLog>,
    windowDays: Int
) {
    val cutoff = DateUtils.daysAgoIso(windowDays - 1)
    val ordered = logs.filter { it.dateIso >= cutoff }.sortedBy { it.dateIso }

    BotanicalCard {
        Text(
            text = "Skin Condition Trends (1–5)",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Sage: Overall Comfort • Blush Pink: Dryness / Irritation avg",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (ordered.size < 2) {
            Text(
                text = "Log at least 2 skin entries to visualize your trend line.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val comfortColor = SageGreenPrimary
            val sensitivityColor = BlushPinkAccent
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val comfortPath = Path()
                val sensitivityPath = Path()
                val stepX = size.width / (ordered.size - 1).coerceAtLeast(1)
                ordered.forEachIndexed { idx, log ->
                    val x = idx * stepX
                    val yComfort = size.height - ((log.overallScore - 1f) / 4f) * (size.height - 16f) - 8f
                    val sensAvg = (log.drynessLevel + log.irritationLevel) / 2f
                    val ySens = size.height - ((sensAvg - 1f) / 4f) * (size.height - 16f) - 8f
                    if (idx == 0) {
                        comfortPath.moveTo(x, yComfort)
                        sensitivityPath.moveTo(x, ySens)
                    } else {
                        comfortPath.lineTo(x, yComfort)
                        sensitivityPath.lineTo(x, ySens)
                    }
                    drawCircle(comfortColor, radius = 6.dp.toPx(), center = Offset(x, yComfort))
                    drawCircle(sensitivityColor, radius = 5.dp.toPx(), center = Offset(x, ySens))
                }
                drawPath(comfortPath, color = comfortColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                drawPath(sensitivityPath, color = sensitivityColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun ProgressLogEditorSheet(
    onDismiss: () -> Unit,
    onSave: (SkinProgressLog, Uri?) -> Unit
) {
    var overall by remember { mutableFloatStateOf(4f) }
    var dryness by remember { mutableFloatStateOf(2f) }
    var oiliness by remember { mutableFloatStateOf(2f) }
    var irritation by remember { mutableFloatStateOf(1f) }
    var breakouts by remember { mutableFloatStateOf(2f) }
    var notes by remember { mutableStateOf("") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedPhotoUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Log Today's Skin Check-In", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Date: ${DateUtils.formatDisplayDate(DateUtils.todayIso())}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        RatingSliderRow("Overall Skin Comfort", overall) { overall = it }
        RatingSliderRow("Dryness", dryness) { dryness = it }
        RatingSliderRow("Oiliness", oiliness) { oiliness = it }
        RatingSliderRow("Irritation / Redness", irritation) { irritation = it }
        RatingSliderRow("Breakouts", breakouts) { breakouts = it }

        OutlinedButton(
            onClick = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_private_progress_photo"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (pickedPhotoUri == null) "Add Private Progress Photo (On-Device)" else "Change Private Photo")
        }

        if (pickedPhotoUri != null) {
            AsyncImage(
                model = pickedPhotoUri,
                contentDescription = "Selected private skin progress photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Journal Notes (how did products feel today?)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress_notes_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val log = SkinProgressLog(
                        dateIso = DateUtils.todayIso(),
                        overallScore = overall.roundToInt().toLong().coerceIn(1L, 5L),
                        drynessLevel = dryness.roundToInt().toLong().coerceIn(1L, 5L),
                        oilinessLevel = oiliness.roundToInt().toLong().coerceIn(1L, 5L),
                        irritationLevel = irritation.roundToInt().toLong().coerceIn(1L, 5L),
                        breakoutsLevel = breakouts.roundToInt().toLong().coerceIn(1L, 5L),
                        notes = notes.trim()
                    )
                    onSave(log, pickedPhotoUri)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_progress_log_button")
            ) {
                Text("Save Entry")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun RatingSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${value.roundToInt()} / 5", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..5f,
            steps = 3
        )
    }
}
