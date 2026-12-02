package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.model.RoutinePeriod
import com.example.model.RoutineStep
import com.example.model.SkincareProduct
import com.example.ui.components.BotanicalCard
import com.example.ui.components.DemoDataBanner
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningSoft
import com.example.ui.theme.BlushPinkDeep
import com.example.ui.theme.BlushPinkSoft
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SageGreenMist
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.SageGreenSoft
import com.example.viewmodel.SkincareDashboardData

@Composable
fun DashboardScreen(
    data: SkincareDashboardData,
    isGuestMode: Boolean,
    onToggleStep: (RoutineStep) -> Unit,
    onNavigateToRoutine: () -> Unit,
    onNavigateToAssistant: (String?) -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToJournal: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onClearDemoData: () -> Unit
) {
    val today = DateUtils.todayIso()
    val amSteps = data.routineSteps.filter { it.period == RoutinePeriod.MORNING.name }
    val pmSteps = data.routineSteps.filter { it.period == RoutinePeriod.EVENING.name }
    val totalSteps = data.routineSteps.size
    val completedToday = data.routineSteps.count { it.isCompletedOn(today) }
    val completionPct = if (totalSteps == 0) 0 else ((completedToday * 100f) / totalSteps).toInt()

    val expiringProducts = data.products.filter { prod ->
        val days = DateUtils.daysUntil(prod.expirationDate)
        days != null && days <= 30L
    }
    val latestLog = data.progressLogs.firstOrNull()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateUtils.greetingPrefix()}, ${data.profile.displayName}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = "${data.profile.skinType} Skin")
                            if (isGuestMode) {
                                StatusPill(
                                    text = "Guest Local Mode",
                                    containerColor = BlushPinkSoft,
                                    contentColor = BlushPinkDeep
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings"
                        )
                    }
                }
            }

            if (data.profile.demoSeeded || data.routineSteps.any { it.demoItem } || data.products.any { it.demoItem }) {
                item {
                    DemoDataBanner(onClearDemo = onClearDemoData)
                }
            }

            // Hero Completion Ring + Quick AI CTA
            item {
                BotanicalCard(
                    containerColor = SageGreenMist,
                    borderColor = SageGreenSoft
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = SageGreenSoft
                            val progressColor = SageGreenPrimary
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 10.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = progressColor,
                                    startAngle = -90f,
                                    sweepAngle = (completionPct / 100f) * 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "$completionPct%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SageGreenDeep
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Ritual",
                                style = MaterialTheme.typography.titleLarge,
                                color = SageGreenDeep
                            )
                            Text(
                                text = "$completedToday of $totalSteps steps completed today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onNavigateToRoutine,
                                    modifier = Modifier.testTag("dashboard_open_routine_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("View Routine", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onNavigateToAssistant(null) },
                                    modifier = Modifier.testTag("dashboard_ask_ai_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ask AI", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Skin Profile Summary Card
            item {
                BotanicalCard(onClick = onNavigateToEditProfile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = BlushPinkSoft,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Spa,
                                        contentDescription = null,
                                        tint = BlushPinkDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Your Skin Profile",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${data.profile.skinType} • ${data.profile.currentRoutineLevel} • ${data.profile.language}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (data.profile.concerns.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Concerns: ${data.profile.concerns.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (data.profile.sensitivities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Avoid / Sensitive to: ${data.profile.sensitivities.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BlushPinkDeep
                        )
                    }
                }
            }

            // Today's Morning & Evening Quick Checkoff
            item {
                SectionHeader(
                    title = "Today's Steps",
                    subtitle = "Tap any step to mark complete",
                    actionLabel = "Manage",
                    actionTestTag = "dashboard_manage_routine_link",
                    onActionClick = onNavigateToRoutine
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoutineMiniColumn(
                        title = "Morning",
                        icon = Icons.Outlined.WbSunny,
                        steps = amSteps,
                        todayIso = today,
                        accentBg = SageGreenMist,
                        onToggle = onToggleStep,
                        modifier = Modifier.weight(1f)
                    )
                    RoutineMiniColumn(
                        title = "Evening",
                        icon = Icons.Outlined.NightsStay,
                        steps = pmSteps,
                        todayIso = today,
                        accentBg = BlushPinkSoft.copy(alpha = 0.55f),
                        onToggle = onToggleStep,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick AI Assistant Card
            item {
                Surface(
                    onClick = { onNavigateToAssistant("Can you review my current ${data.profile.skinType.lowercase()} skin routine and suggest gentle improvements?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_ai_banner_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(BlushPinkSoft.copy(alpha = 0.7f), SageGreenMist)
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_skincare_botanical),
                            contentDescription = "AI Skincare Assistant illustration",
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask SkinCare AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Check ingredient conflicts, get Roman Urdu or English guidance, and learn gentle product layering.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Current Products & Expiration Summary
            item {
                SectionHeader(
                    title = "Product Shelf (${data.products.size})",
                    subtitle = if (expiringProducts.isNotEmpty()) {
                        "${expiringProducts.size} product(s) expiring within 30 days"
                    } else {
                        "Track ingredients & expiration dates"
                    },
                    actionLabel = "Library",
                    actionTestTag = "dashboard_open_products_button",
                    onActionClick = onNavigateToProducts
                )
            }

            item {
                if (data.products.isEmpty()) {
                    BotanicalCard(onClick = onNavigateToProducts) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Your shelf is empty. Tap to add your cleansers, serums, or SPF.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.products.take(6), key = { it.id }) { product ->
                            DashboardProductCard(
                                product = product,
                                onClick = onNavigateToProducts
                            )
                        }
                    }
                }
            }

            // Skin Progress Summary & Upcoming Reminders
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BotanicalCard(
                        onClick = onNavigateToJournal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_progress_card")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timeline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Skin Progress", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (latestLog != null) {
                                "Latest: ${latestLog.overallScore}/5 comfort\n${DateUtils.formatDisplayDate(latestLog.dateIso)}"
                            } else {
                                "No logs yet.\nTap to record today"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    BotanicalCard(
                        onClick = onNavigateToSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_reminders_card")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = BlushPinkDeep
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Reminders", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        val activeSummary = buildList {
                            if (data.profile.morningReminderEnabled) add("AM ${data.profile.morningReminderTime}")
                            if (data.profile.eveningReminderEnabled) add("PM ${data.profile.eveningReminderTime}")
                            if (data.profile.expirationReminderEnabled && expiringProducts.isNotEmpty()) {
                                add("${expiringProducts.size} expiry alert")
                            }
                        }.joinToString("\n").ifBlank { "All reminders paused" }
                        Text(
                            text = activeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                MedicalDisclaimerBanner()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RoutineMiniColumn(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    steps: List<RoutineStep>,
    todayIso: String,
    accentBg: Color,
    onToggle: (RoutineStep) -> Unit,
    modifier: Modifier = Modifier
) {
    BotanicalCard(
        modifier = modifier,
        containerColor = accentBg
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (steps.isEmpty()) {
            Text(
                text = "No steps yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            steps.take(4).forEach { step ->
                val done = step.isCompletedOn(todayIso)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggle(step) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (done) "Completed ${step.productName}" else "Mark ${step.productName} complete",
                        tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = step.category,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardProductCard(
    product: SkincareProduct,
    onClick: () -> Unit
) {
    val days = DateUtils.daysUntil(product.expirationDate)
    val isExpiring = days != null && days <= 30L
    BotanicalCard(
        onClick = onClick,
        modifier = Modifier.width(196.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(text = product.category)
            if (isExpiring) {
                StatusPill(
                    text = if ((days ?: 0L) < 0L) "Expired" else "${days}d left",
                    containerColor = AmberWarningSoft,
                    contentColor = AmberWarning
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = product.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = product.brand.ifBlank { "Personal item" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
