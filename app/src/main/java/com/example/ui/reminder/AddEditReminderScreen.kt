package com.example.ui.reminder

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.RepeatInterval
import com.example.permissions.PermissionManager
import com.example.ui.components.AuroraMidnightBackdrop
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AuroraBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.WarningAmber
import com.example.utils.DateTimeFormatterUtil
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditReminderScreen(
    reminderId: Long?,
    viewModel: AddEditReminderViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(reminderId) {
        viewModel.initialize(reminderId)
    }

    LaunchedEffect(uiState.saveSuccessNotice) {
        if (uiState.saveSuccessNotice != null) {
            onNavigateBack()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshExactAlarmStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.updateRingtone(pickedUri?.toString())
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.editingReminderId != null) "Edit Voice Reminder" else "Create Voice Reminder",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("add_edit_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        AuroraMidnightBackdrop(modifier = Modifier.padding(innerPadding)) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = AuroraBlue,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!uiState.canScheduleExactAlarms) {
                            StaggeredEntrance(delayMillis = 0) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = WarningAmber.copy(alpha = 0.13f),
                                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = WarningAmber
                                            )
                                            Text(
                                                text = "Exact Alarm Access Disabled",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Android may delay reminder calls slightly without Exact Alarm permission. You can still save using fallback timing or enable Exact Alarms now.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                context.startActivity(
                                                    PermissionManager.createExactAlarmSettingsIntent(context)
                                                )
                                            }
                                        ) {
                                            Text("Enable Exact Alarms")
                                        }
                                    }
                                }
                            }
                        }

                        // 1. Reminder Details Card (Title + Description)
                        StaggeredEntrance(delayMillis = 30) {
                            GlassSurfaceCard(cornerRadius = 22.dp) {
                                Text(
                                    text = "Reminder Details",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AuroraBlue
                                )
                                OutlinedTextField(
                                    value = uiState.title,
                                    onValueChange = viewModel::updateTitle,
                                    label = { Text("Reminder Title *") },
                                    placeholder = { Text("e.g., Complete Physics Assignment") },
                                    singleLine = true,
                                    isError = uiState.validationError != null && uiState.title.isBlank(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AuroraBlue,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reminder_title_input")
                                )

                                OutlinedTextField(
                                    value = uiState.description,
                                    onValueChange = viewModel::updateDescription,
                                    label = { Text("Details for CallMate AI to speak") },
                                    placeholder = { Text("e.g., Complete the electrostatics assignment and revise the formulas.") },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = LuminousViolet,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reminder_description_input")
                                )
                            }
                        }

                        // 2. Date, Time & Recurrence Card
                        StaggeredEntrance(delayMillis = 70) {
                            GlassSurfaceCard(cornerRadius = 22.dp) {
                                Text(
                                    text = "Schedule Date & Time",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AuroraBlue
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        onClick = { showDatePicker = true },
                                        shape = RoundedCornerShape(18.dp),
                                        color = Color(0xFF0A1021),
                                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.32f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("reminder_date_picker_button")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CalendarMonth,
                                                    contentDescription = null,
                                                    tint = AuroraBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Date",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = DateTimeFormatterUtil.formatDate(uiState.scheduledTimeMillis),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { showTimePicker = true },
                                        shape = RoundedCornerShape(18.dp),
                                        color = Color(0xFF0A1021),
                                        border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("reminder_time_picker_button")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AccessTime,
                                                    contentDescription = null,
                                                    tint = LuminousViolet,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Time",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = DateTimeFormatterUtil.formatTime(uiState.scheduledTimeMillis),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = OutfitFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "+1 min" to 1,
                                        "+5 min" to 5,
                                        "+15 min" to 15,
                                        "+30 min" to 30,
                                        "+1 hour" to 60
                                    ).forEach { (label, mins) ->
                                        AssistChip(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.applyQuickOffsetMinutes(mins)
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = null,
                                        tint = AuroraBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Repeat Schedule",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RepeatInterval.entries.forEach { interval ->
                                        val selected = uiState.repeatInterval == interval
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.updateRepeatInterval(interval)
                                            },
                                            leadingIcon = if (selected) {
                                                { Icon(Icons.Rounded.Check, null, Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(interval.shortLabel) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricBlue.copy(alpha = 0.28f),
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = AuroraBlue
                                            ),
                                            modifier = Modifier.testTag("repeat_chip_${interval.name}")
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Ringtone, Vibration & AI Voice Preferences Card
                        StaggeredEntrance(delayMillis = 110) {
                            GlassSurfaceCard(cornerRadius = 22.dp) {
                                Text(
                                    text = "Call & Voice Experience",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AuroraBlue
                                )

                                Surface(
                                    onClick = {
                                        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Call Ringtone")
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                            val existing = if (uiState.ringtoneUri.isNotBlank()) {
                                                Uri.parse(uiState.ringtoneUri)
                                            } else {
                                                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                                            }
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                                        }
                                        ringtonePickerLauncher.launch(pickerIntent)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF0A1021),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reminder_ringtone_picker_row")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = AuroraBlue
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Call Ringtone",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = uiState.ringtoneTitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Change",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AuroraBlue
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Vibration,
                                        contentDescription = null,
                                        tint = LuminousViolet
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Haptic Ring Vibration",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Vibrate rhythmically when the call arrives.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.vibrationEnabled,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.updateVibrationEnabled(it)
                                        },
                                        modifier = Modifier.testTag("reminder_vibration_toggle")
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = AuroraBlue
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AI Voice Announcement",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Speak your reminder aloud naturally when you answer.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.voiceAnnouncementEnabled,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.updateVoiceAnnouncementEnabled(it)
                                        },
                                        modifier = Modifier.testTag("reminder_voice_toggle")
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = uiState.validationError != null) {
                            uiState.validationError?.let { error ->
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        // Save Action
                        StaggeredEntrance(delayMillis = 150) {
                            GradientPrimaryButton(
                                text = if (uiState.isSaving) {
                                    "Scheduling Call..."
                                } else {
                                    stringResource(
                                        if (uiState.editingReminderId != null) {
                                            R.string.action_update_reminder
                                        } else {
                                            R.string.action_save_reminder
                                        }
                                    )
                                },
                                leadingIcon = Icons.Rounded.Check,
                                enabled = !uiState.isSaving,
                                onClick = viewModel::saveReminder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_reminder_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtcDateMillis = remember(uiState.scheduledTimeMillis) {
            DateTimeFormatterUtil.localMillisToUtcPickerDate(uiState.scheduledTimeMillis)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            viewModel.updateDateFromUtcPicker(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentCal = remember(uiState.scheduledTimeMillis) {
            DateTimeFormatterUtil.calendarFor(uiState.scheduledTimeMillis)
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = false
        )
        var useKeyboardInput by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Reminder Time")
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                            contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Switch to keyboard input"
                        )
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (useKeyboardInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateTime(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    }
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
