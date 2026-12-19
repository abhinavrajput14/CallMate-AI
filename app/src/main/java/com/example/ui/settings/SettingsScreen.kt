package com.example.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.AppThemeMode
import com.example.data.AssistantLanguage
import com.example.data.TimeZoneOption
import com.example.permissions.PermissionManager
import com.example.ui.components.AuroraMidnightBackdrop
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.GlowingPhoneIllustration
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AnswerGreen
import com.example.ui.theme.AuroraBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var voiceExpanded by rememberSaveable { mutableStateOf(true) }
    var callPrefsExpanded by rememberSaveable { mutableStateOf(true) }
    var permissionsExpanded by rememberSaveable {
        mutableStateOf(!uiState.permissions.allCoreCallPermissionsGranted)
    }
    var appearanceExpanded by rememberSaveable { mutableStateOf(true) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.setRingtone(pickedUri?.toString())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Profile & App Identity Hero Section
                    item(key = "settings_identity") {
                        StaggeredEntrance(delayMillis = 0) {
                            GlassSurfaceCard(
                                highlighted = true,
                                cornerRadius = 24.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_callmate_avatar_1797346712669),
                                        contentDescription = stringResource(R.string.app_name),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .border(
                                                2.dp,
                                                Brush.linearGradient(listOf(AuroraBlue, LuminousViolet)),
                                                CircleShape
                                            )
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = Color.White
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ElectricBlue.copy(alpha = 0.24f),
                                                border = BorderStroke(1.dp, AuroraBlue.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "v${BuildConfig.VERSION_NAME}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AuroraBlue,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "AI Voice Calling Assistant & Diagnostics",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PulsingStatusDot(
                                                color = if (uiState.permissions.allCoreCallPermissionsGranted) AnswerGreen else WarningAmber
                                            )
                                            Text(
                                                text = if (uiState.permissions.allCoreCallPermissionsGranted) {
                                                    "Call System Ready"
                                                } else {
                                                    "${uiState.permissions.missingCoreCount} Permission Setup Needed"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (uiState.permissions.allCoreCallPermissionsGranted) AnswerGreen else WarningAmber
                                            )
                                        }
                                    }
                                }

                                // Immediate Audio Preview Controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.previewCurrentVoice()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricBlue,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_preview_voice_button")
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isTtsSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (uiState.isTtsSpeaking) "Stop Voice" else "Test AI Voice",
                                            maxLines = 1
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleRingtonePreview()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_preview_ringtone_button")
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isRingtonePreviewing) Icons.Rounded.Stop else Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (uiState.isRingtonePreviewing) "Stop Ring" else "Test Ringtone",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Voice & Speech Preferences
                    item(key = "settings_voice") {
                        StaggeredEntrance(delayMillis = 60) {
                            ExpandableSettingsCard(
                                title = "Voice & Speech Preferences",
                                subtitle = "${uiState.settings.assistantLanguage.displayName} • ${String.format(Locale.US, "%.2fx", uiState.settings.speechSpeed)}",
                                icon = Icons.Rounded.RecordVoiceOver,
                                iconTint = AuroraBlue,
                                expanded = voiceExpanded,
                                onToggleExpand = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    voiceExpanded = !voiceExpanded
                                }
                            ) {
                                Text(
                                    text = "Assistant Language",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AssistantLanguage.entries.forEach { lang ->
                                        val selected = uiState.settings.assistantLanguage == lang
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setLanguage(lang)
                                            },
                                            leadingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            label = { Text(lang.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricBlue.copy(alpha = 0.28f),
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = AuroraBlue
                                            ),
                                            modifier = Modifier.testTag("settings_lang_${lang.name}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Speech Speed",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2fx", uiState.settings.speechSpeed),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = AuroraBlue
                                    )
                                }
                                Slider(
                                    value = uiState.settings.speechSpeed,
                                    onValueChange = viewModel::setSpeechSpeed,
                                    valueRange = 0.7f..1.5f,
                                    steps = 7,
                                    modifier = Modifier.testTag("settings_speech_speed_slider")
                                )

                                if (uiState.availableVoices.isNotEmpty()) {
                                    Text(
                                        text = "Installed Device Voices (${uiState.availableVoices.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        item {
                                            val autoSelected = uiState.settings.selectedVoiceName.isBlank()
                                            FilterChip(
                                                selected = autoSelected,
                                                onClick = { viewModel.setVoice("") },
                                                leadingIcon = if (autoSelected) {
                                                    { Icon(Icons.Rounded.Check, null, Modifier.size(15.dp)) }
                                                } else null,
                                                label = { Text("Auto Best Voice") }
                                            )
                                        }
                                        items(uiState.availableVoices.take(12), key = { it.name }) { voice ->
                                            val isSelected = uiState.settings.selectedVoiceName == voice.name
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.setVoice(voice.name) },
                                                leadingIcon = if (isSelected) {
                                                    { Icon(Icons.Rounded.Check, null, Modifier.size(15.dp)) }
                                                } else null,
                                                label = { Text(voice.displayLabel) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Call Preferences (Ringtone, Vibration, Gemini Mode)
                    item(key = "settings_call_prefs") {
                        StaggeredEntrance(delayMillis = 100) {
                            ExpandableSettingsCard(
                                title = "Call Preferences",
                                subtitle = "${uiState.settings.ringtoneTitle} • Vibration ${if (uiState.settings.vibrationEnabled) "On" else "Off"}",
                                icon = Icons.Rounded.PhoneInTalk,
                                iconTint = LuminousViolet,
                                expanded = callPrefsExpanded,
                                onToggleExpand = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    callPrefsExpanded = !callPrefsExpanded
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                            text = "Default Call Ringtone",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        AnimatedContent(
                                            targetState = uiState.settings.ringtoneTitle,
                                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                                            label = "ringtone_title_anim"
                                        ) { title ->
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AuroraBlue
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Default CallMate Ringtone")
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                                val existing = if (uiState.settings.ringtoneUri.isNotBlank()) {
                                                    Uri.parse(uiState.settings.ringtoneUri)
                                                } else {
                                                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                                                }
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                                            }
                                            ringtoneLauncher.launch(pickerIntent)
                                        },
                                        modifier = Modifier.testTag("settings_pick_ringtone_button")
                                    ) {
                                        Text("Choose")
                                    }
                                }

                                AnimatedVisibility(visible = uiState.settings.ringtoneUri.isNotBlank()) {
                                    TextButton(onClick = viewModel::resetRingtoneToDefault) {
                                        Text("Reset to Default Phone Ringtone")
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
                                            text = "Vibrate rhythmically while CallMate AI is ringing.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.settings.vibrationEnabled,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setVibrationEnabled(it)
                                        },
                                        modifier = Modifier.testTag("settings_vibration_switch")
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AuroraBlue
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Conversational AI Mode (Gemini)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Live voice/text chat after answering. Offline spoken reminders always stay active.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.settings.conversationalAiEnabled,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setConversationalAiEnabled(it)
                                        },
                                        modifier = Modifier.testTag("settings_ai_mode_switch")
                                    )
                                }
                            }
                        }
                    }

                    // 4. Permissions & System Reliability
                    item(key = "settings_permissions") {
                        StaggeredEntrance(delayMillis = 140) {
                            val allGranted = uiState.permissions.allCoreCallPermissionsGranted
                            ExpandableSettingsCard(
                                title = "Permissions & Call Reliability",
                                subtitle = if (allGranted) "All core call permissions active" else "${uiState.permissions.missingCoreCount} permission(s) need attention",
                                icon = Icons.Rounded.Security,
                                iconTint = if (allGranted) AnswerGreen else WarningAmber,
                                expanded = permissionsExpanded,
                                onToggleExpand = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    permissionsExpanded = !permissionsExpanded
                                }
                            ) {
                                PermissionStatusRow(
                                    title = stringResource(R.string.permission_exact_alarm_title),
                                    description = stringResource(R.string.permission_exact_alarm_desc),
                                    isGranted = uiState.permissions.canScheduleExactAlarms,
                                    actionLabel = "Configure",
                                    testTag = "settings_exact_alarm_button",
                                    onAction = {
                                        context.startActivity(
                                            PermissionManager.createExactAlarmSettingsIntent(context)
                                        )
                                    }
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                PermissionStatusRow(
                                    title = stringResource(R.string.permission_notifications_title),
                                    description = stringResource(R.string.permission_notifications_desc),
                                    isGranted = uiState.permissions.hasNotifications,
                                    actionLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "Allow" else "Settings",
                                    testTag = "settings_notifications_button",
                                    onAction = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.permissions.hasNotifications) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            context.startActivity(
                                                PermissionManager.createNotificationSettingsIntent(context)
                                            )
                                        }
                                    }
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                PermissionStatusRow(
                                    title = stringResource(R.string.permission_fullscreen_title),
                                    description = stringResource(R.string.permission_fullscreen_desc),
                                    isGranted = uiState.permissions.canUseFullScreenIntent,
                                    actionLabel = "Settings",
                                    testTag = "settings_fullscreen_button",
                                    onAction = {
                                        context.startActivity(
                                            PermissionManager.createFullScreenIntentSettingsIntent(context)
                                        )
                                    }
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PermissionStatusRow(
                                        title = stringResource(R.string.permission_battery_title),
                                        description = stringResource(R.string.permission_battery_desc),
                                        isGranted = uiState.permissions.isIgnoringBatteryOptimizations,
                                        actionLabel = "Battery",
                                        testTag = "settings_battery_button",
                                        onAction = {
                                            context.startActivity(
                                                PermissionManager.createBatteryOptimizationSettingsIntent(context)
                                            )
                                        }
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.BatteryChargingFull,
                                                contentDescription = null,
                                                tint = AuroraBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = uiState.batteryGuidance,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Theme & Time Zone Preferences
                    item(key = "settings_theme_tz") {
                        StaggeredEntrance(delayMillis = 180) {
                            ExpandableSettingsCard(
                                title = "Appearance & Time Zone",
                                subtitle = "${uiState.settings.themeMode.label} • ${uiState.settings.timeZoneOption.label}",
                                icon = Icons.Rounded.Palette,
                                iconTint = AuroraBlue,
                                expanded = appearanceExpanded,
                                onToggleExpand = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    appearanceExpanded = !appearanceExpanded
                                }
                            ) {
                                Text(
                                    text = "Theme Preference",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppThemeMode.entries.forEach { mode ->
                                        val selected = uiState.settings.themeMode == mode
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setThemeMode(mode)
                                            },
                                            leadingIcon = if (selected) {
                                                { Icon(Icons.Rounded.Check, null, Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(mode.label) }
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = "Date & Time Zone",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(TimeZoneOption.entries, key = { it.name }) { tz ->
                                        val selected = uiState.settings.timeZoneOption == tz
                                        FilterChip(
                                            selected = selected,
                                            onClick = { viewModel.setTimeZoneOption(tz) },
                                            leadingIcon = if (selected) {
                                                { Icon(Icons.Rounded.Check, null, Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(tz.label) },
                                            modifier = Modifier.testTag("settings_tz_${tz.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Test Call Experience Card
                    item(key = "settings_test_call") {
                        StaggeredEntrance(delayMillis = 210) {
                            GlassSurfaceCard(
                                highlighted = true,
                                cornerRadius = 24.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    GlowingPhoneIllustration(size = 54.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Test Call Experience",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Schedule a real call 30 seconds from now to verify lock-screen, ringtone & AI voice.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                GradientPrimaryButton(
                                    text = "Test Call Now (30s)",
                                    leadingIcon = Icons.Rounded.Timer,
                                    onClick = viewModel::trigger30SecondTestCall,
                                    gradientColors = listOf(LuminousViolet, RoyalPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_test_30s_button")
                                )
                            }
                        }
                    }

                    // 7. About CallMate AI & App Version Information
                    item(key = "settings_about") {
                        StaggeredEntrance(delayMillis = 240) {
                            GlassSurfaceCard(cornerRadius = 22.dp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ElectricBlue.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = AuroraBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "About CallMate AI",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AuroraBlue
                                        )
                                    }
                                }

                                Text(
                                    text = "CallMate AI simulates incoming voice reminder calls using native AlarmManager scheduling, Room local storage, Android TextToSpeech, and optional Gemini conversational voice replies.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                HorizontalDivider(
                                    color = Color(0xFF223052),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElectricBlue.copy(alpha = 0.10f),
                                    border = BorderStroke(
                                        1.dp,
                                        Brush.horizontalGradient(
                                            listOf(
                                                AuroraBlue.copy(alpha = 0.40f),
                                                LuminousViolet.copy(alpha = 0.40f)
                                            )
                                        )
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = AuroraBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(
                                                    SpanStyle(
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                ) {
                                                    append("Developed by ")
                                                }
                                                withStyle(
                                                    SpanStyle(
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                ) {
                                                    append("Abhinav Rajput")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.testTag("settings_developer_credit")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ExpandableSettingsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "expand_chevron"
    )

    GlassSurfaceCard(cornerRadius = 22.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 4.dp),
                content = content
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    val statusColor by animateColorAsState(
        targetValue = if (isGranted) AnswerGreen else WarningAmber,
        animationSpec = tween(260),
        label = "perm_color"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = if (isGranted) "Granted" else "Needs attention",
            tint = statusColor,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedContent(
                targetState = if (isGranted) "Granted" else "Needs Attention",
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "perm_label"
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
        }
        OutlinedButton(
            onClick = onAction,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Text(actionLabel)
        }
    }
}
