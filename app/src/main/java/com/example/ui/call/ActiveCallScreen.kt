package com.example.ui.call

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ConversationTurn
import com.example.permissions.PermissionManager
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AnswerGreen
import com.example.ui.theme.DeclineRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.utils.DateTimeFormatterUtil

@Composable
fun ActiveCallScreen(
    uiState: SimulatedCallUiState,
    onReplayAnnouncement: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSendMessage: (String) -> Unit,
    onScheduleFollowUp: (Int) -> Unit,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    var micDeniedNotice by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedNotice = false
            onStartListening()
        } else {
            micDeniedNotice = true
        }
    }

    LaunchedEffect(uiState.conversation.size, uiState.aiState) {
        if (uiState.conversation.isNotEmpty()) {
            listState.animateScrollToItem(uiState.conversation.lastIndex)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "active_voice_anim")
    val orbScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (uiState.isTtsSpeaking || uiState.isListening) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    val quickReplies = remember {
        listOf(
            "Haan, complete kar liya",
            "Nahi, abhi aadha hua hai"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF06111F),
                        Color(0xFF0B182E),
                        Color(0xFF070C17)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Call Header Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF101D35),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (uiState.isListening) DeclineRed.copy(alpha = 0.7f)
                    else if (uiState.isTtsSpeaking) AcousticCyan.copy(alpha = 0.6f)
                    else Color(0xFF243559)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_callmate_avatar_1797346712669),
                        contentDescription = stringResource(R.string.caller_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .scale(orbScale)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = when {
                                    uiState.isListening -> DeclineRed
                                    uiState.isTtsSpeaking -> AcousticCyan
                                    else -> ElectricBlue
                                },
                                shape = CircleShape
                            )
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.caller_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimaryDark
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AnswerGreen.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = DateTimeFormatterUtil.formatCallDuration(uiState.callElapsedSeconds),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = AnswerGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = uiState.reminder?.title.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBFDBFE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isListening) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = when {
                                    uiState.isListening -> DeclineRed
                                    uiState.isTtsSpeaking -> AcousticCyan
                                    else -> TextSecondaryDark
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when {
                                    uiState.isListening -> "Microphone Active • Listening..."
                                    uiState.isTtsSpeaking -> "CallMate AI is speaking..."
                                    uiState.aiState is AiConversationState.Thinking -> "CallMate AI is thinking..."
                                    else -> "Connected • Tap mic or type to chat"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    uiState.isListening -> Color(0xFFFCA5A5)
                                    uiState.isTtsSpeaking -> AcousticCyan
                                    else -> TextSecondaryDark
                                }
                            )
                        }
                    }
                }
            }

            // Prominent Microphone Active Banner (explicit privacy transparency)
            AnimatedVisibility(visible = uiState.isListening) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = DeclineRed.copy(alpha = 0.18f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeclineRed.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(DeclineRed)
                        )
                        Text(
                            text = uiState.partialVoiceTranscript.ifBlank {
                                "Listening via microphone... Speak naturally in Hinglish or English"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFEE2E2),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Offline / Volume / TTS / Mic / Follow-up notices
            if (uiState.isMediaVolumeMuted) {
                NoticePill(
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    text = "Media volume is muted! Press Volume Up on your phone to hear CallMate AI speak.",
                    tint = WarningAmber
                )
            }
            uiState.ttsError?.let { ttsErr ->
                NoticePill(
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    text = ttsErr,
                    tint = DeclineRed
                )
            }
            if (uiState.isOffline) {
                NoticePill(
                    icon = Icons.Rounded.WifiOff,
                    text = "Offline mode: Voice reminder speech works locally. Gemini chat needs internet.",
                    tint = WarningAmber
                )
            }
            if (micDeniedNotice) {
                NoticePill(
                    icon = Icons.Rounded.MicOff,
                    text = "Microphone permission declined. You can still type your reply below.",
                    tint = WarningAmber
                )
            }
            uiState.micError?.let { err ->
                NoticePill(icon = Icons.Rounded.MicOff, text = err, tint = WarningAmber)
            }
            uiState.followUpScheduledMessage?.let { msg ->
                NoticePill(icon = Icons.Rounded.Schedule, text = msg, tint = AnswerGreen)
            }

            // Spoken Reminder & Conversational Transcript Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.conversation) { turn ->
                    ConversationBubble(turn = turn)
                }

                when (val aiState = uiState.aiState) {
                    is AiConversationState.Thinking -> {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AcousticCyan
                                )
                                Text(
                                    text = "CallMate AI is responding...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }
                    }

                    is AiConversationState.Streaming -> {
                        item {
                            ConversationBubble(
                                turn = ConversationTurn(isUser = false, text = aiState.partialText)
                            )
                        }
                    }

                    is AiConversationState.Error -> {
                        item {
                            val isOfflineError = aiState.message.contains("offline", ignoreCase = true)
                            NoticePill(
                                icon = if (isOfflineError) Icons.Rounded.WifiOff else Icons.Rounded.AutoAwesome,
                                text = aiState.message,
                                tint = if (isOfflineError) WarningAmber else DeclineRed
                            )
                        }
                    }

                    AiConversationState.Idle -> Unit
                }
            }

            // Quick Hinglish replies + Follow-up shortcuts
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    AssistChip(
                        onClick = { onScheduleFollowUp(15) },
                        label = { Text("+15m Follow-up") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ElectricBlue.copy(alpha = 0.2f),
                            labelColor = Color(0xFFDBEAFE),
                            leadingIconContentColor = Color(0xFF93C5FD)
                        ),
                        border = null,
                        modifier = Modifier.testTag("active_followup_15m_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = { onScheduleFollowUp(30) },
                        label = { Text("+30m Follow-up") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ElectricBlue.copy(alpha = 0.16f),
                            labelColor = Color(0xFFDBEAFE),
                            leadingIconContentColor = Color(0xFF93C5FD)
                        ),
                        border = null,
                        modifier = Modifier.testTag("active_followup_30m_chip")
                    )
                }
                items(quickReplies) { suggestion ->
                    AssistChip(
                        onClick = { onSendMessage(suggestion) },
                        label = { Text(suggestion) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = Color(0xFF16223C),
                            labelColor = TextPrimaryDark
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF283A61))
                    )
                }
            }

            // Conversational Text Input Alternative
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("active_call_text_input"),
                    placeholder = {
                        Text(
                            text = "Type a reply to CallMate AI...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (textInput.isNotBlank()) {
                                onSendMessage(textInput)
                                textInput = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = Color(0xFF283A61),
                        focusedContainerColor = Color(0xFF0F192E),
                        unfocusedContainerColor = Color(0xFF0F192E)
                    )
                )

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            onSendMessage(textInput)
                            textInput = ""
                        }
                    },
                    enabled = textInput.isNotBlank(),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("active_call_send_button"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF1C2944),
                        disabledContentColor = TextSecondaryDark
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message"
                    )
                }
            }

            // Bottom Call Control Deck: Replay Voice, Mic Toggle, End Call
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF101B33),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF223154))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Replay Spoken Reminder
                    CallActionControl(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = "Replay",
                        containerColor = Color(0xFF1C2A49),
                        contentColor = Color(0xFF93C5FD),
                        testTag = "active_replay_button",
                        onClick = onReplayAnnouncement
                    )

                    // Microphone Toggle (Explicit user consent + runtime RECORD_AUDIO)
                    CallActionControl(
                        icon = if (uiState.isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        label = if (uiState.isListening) "Mute Mic" else "Speak",
                        containerColor = if (uiState.isListening) ElectricBlue else Color(0xFF1C2A49),
                        contentColor = Color.White,
                        testTag = "active_mic_toggle_button",
                        onClick = {
                            if (uiState.isListening) {
                                onStopListening()
                            } else if (PermissionManager.hasMicrophonePermission(context)) {
                                onStartListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )

                    // End Call Button
                    CallActionControl(
                        icon = Icons.Rounded.CallEnd,
                        label = stringResource(R.string.action_end_call),
                        containerColor = DeclineRed,
                        contentColor = Color.White,
                        testTag = "active_end_call_button",
                        onClick = onEndCall
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationBubble(turn: ConversationTurn) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (turn.isUser) 18.dp else 4.dp,
                bottomEnd = if (turn.isUser) 4.dp else 18.dp
            ),
            color = if (turn.isUser) {
                ElectricBlue.copy(alpha = 0.92f)
            } else {
                Color(0xFF15223E)
            },
            border = if (turn.isUser) null else androidx.compose.foundation.BorderStroke(
                1.dp,
                LuminousViolet.copy(alpha = 0.28f)
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (turn.isUser) "You" else "CallMate AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (turn.isUser) Color(0xFFDBEAFE) else AcousticCyan
                )
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun NoticePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimaryDark
            )
        }
    }
}

@Composable
private fun CallActionControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(58.dp)
                .testTag(testTag),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = containerColor,
                contentColor = contentColor
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimaryDark,
            fontWeight = FontWeight.Medium
        )
    }
}
