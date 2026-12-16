package com.example.ui.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RepeatInterval
import com.example.database.ReminderEntity
import com.example.ui.call.IncomingCallActivity
import com.example.ui.components.AuroraMidnightBackdrop
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.GlowingBellIllustration
import com.example.ui.components.StaggeredEntrance
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.AnswerGreen
import com.example.ui.theme.AuroraBlue
import com.example.ui.theme.DeclineRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.OutfitFontFamily
import com.example.utils.DateTimeFormatterUtil

@Composable
fun HistoryScreen(
    viewModel: HomeViewModel,
    onEditReminder: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var filterIndex by remember { mutableIntStateOf(0) } // 0 = All, 1 = Completed, 2 = Scheduled

    LaunchedEffect(uiState.bannerMessage) {
        uiState.bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val allItems = remember(uiState.completedReminders, uiState.upcomingReminders) {
        (uiState.completedReminders + uiState.upcomingReminders)
            .sortedByDescending { it.completedAtMillis ?: it.scheduledTimeMillis }
    }

    val filteredItems = when (filterIndex) {
        1 -> uiState.completedReminders
        2 -> uiState.upcomingReminders
        else -> allItems
    }

    val recurringCount = allItems.count { it.repeatInterval != RepeatInterval.NONE }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        AuroraMidnightBackdrop(modifier = Modifier.padding(innerPadding)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "history_header") {
                        StaggeredEntrance(delayMillis = 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElectricBlue.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, AuroraBlue.copy(alpha = 0.35f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = AuroraBlue,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Call & Reminder History",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Replay, reschedule, or manage your scheduled calls",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Summary Metrics Card
                    item(key = "history_metrics") {
                        StaggeredEntrance(delayMillis = 60) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricGlassTile(
                                    label = "Upcoming",
                                    count = uiState.upcomingReminders.size,
                                    accent = AuroraBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricGlassTile(
                                    label = "Completed",
                                    count = uiState.completedReminders.size,
                                    accent = AnswerGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricGlassTile(
                                    label = "Repeating",
                                    count = recurringCount,
                                    accent = LuminousViolet,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Filter Chips
                    item(key = "history_filters") {
                        StaggeredEntrance(delayMillis = 100) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "All (${allItems.size})",
                                    "Completed (${uiState.completedReminders.size})",
                                    "Scheduled (${uiState.upcomingReminders.size})"
                                ).forEachIndexed { index, title ->
                                    FilterChip(
                                        selected = filterIndex == index,
                                        onClick = { filterIndex = index },
                                        label = { Text(title) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricBlue.copy(alpha = 0.28f),
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("history_filter_$index")
                                    )
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item(key = "history_empty") {
                            StaggeredEntrance(delayMillis = 140) {
                                GlassSurfaceCard(cornerRadius = 24.dp) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GlowingBellIllustration(size = 86.dp, animate = false)
                                        Text(
                                            text = "No Call Records Yet",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Your upcoming and answered CallMate AI calls will be archived here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { reminder ->
                            HistoryItemCard(
                                reminder = reminder,
                                onEdit = { onEditReminder(reminder.id) },
                                onRingNow = {
                                    context.startActivity(
                                        IncomingCallActivity.createIntent(
                                            context = context,
                                            reminderId = reminder.id,
                                            autoAnswer = false,
                                            previewMode = true
                                        )
                                    )
                                },
                                onReschedule = { viewModel.rescheduleCompletedForLater(reminder, 60) },
                                onDelete = { viewModel.deleteReminder(reminder.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MetricGlassTile(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassSurfaceCard(
        modifier = modifier,
        cornerRadius = 20.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AnimatedContent(
                targetState = count,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "metric_$label"
            ) { value ->
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HistoryItemCard(
    reminder: ReminderEntity,
    onEdit: () -> Unit,
    onRingNow: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurfaceCard(
        modifier = modifier.testTag("history_card_${reminder.id}"),
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (reminder.isCompleted) {
                            AnswerGreen.copy(alpha = 0.16f)
                        } else {
                            ElectricBlue.copy(alpha = 0.2f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (reminder.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (reminder.isCompleted) AnswerGreen else AuroraBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (reminder.isCompleted) "Completed" else "Scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reminder.isCompleted) AnswerGreen else AuroraBlue
                            )
                        }
                    }

                    if (reminder.repeatInterval != RepeatInterval.NONE) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LuminousViolet.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = null,
                                    tint = Color(0xFFDDD6FE),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = reminder.repeatInterval.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDDD6FE)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = DateTimeFormatterUtil.formatDateTime(
                        reminder.completedAtMillis ?: reminder.scheduledTimeMillis
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit reminder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onRingNow,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AnswerGreen.copy(alpha = 0.16f),
                        contentColor = AnswerGreen
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Call Again", style = MaterialTheme.typography.labelMedium)
                }

                if (reminder.isCompleted) {
                    FilledTonalButton(
                        onClick = onReschedule,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("+1h", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete reminder",
                    tint = DeclineRed.copy(alpha = 0.88f)
                )
            }
        }
    }
}
