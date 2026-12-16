package com.example.ui.call

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AuroraMidnightBackdrop
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AnswerGreen
import com.example.ui.theme.AuroraBlue
import com.example.ui.theme.DeclineRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark

@Composable
fun IncomingCallScreen(
    uiState: SimulatedCallUiState,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onSnooze: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "incoming_ring_anim")
    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_1"
    )
    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_2"
    )
    val answerPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "answer_pulse"
    )

    val answerInteraction = remember { MutableInteractionSource() }
    val answerPressed by answerInteraction.collectIsPressedAsState()
    val answerPressScale by animateFloatAsState(
        targetValue = if (answerPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "answer_press_scale"
    )

    val declineInteraction = remember { MutableInteractionSource() }
    val declinePressed by declineInteraction.collectIsPressedAsState()
    val declinePressScale by animateFloatAsState(
        targetValue = if (declinePressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "decline_press_scale"
    )

    AuroraMidnightBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar: Simulated badge & live clock
                StaggeredEntrance(delayMillis = 0) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ElectricBlue.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, AuroraBlue.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = AuroraBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.simulated_call_badge).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDBEAFE)
                                )
                            }
                        }

                        Text(
                            text = uiState.currentTimeText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = TextSecondaryDark
                        )
                    }
                }

                // Center: Animated Orb Avatar, Caller Identity, and Reminder Banner
                StaggeredEntrance(delayMillis = 80) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val maxRadius = size.minDimension / 2f
                                val minRadius = maxRadius * 0.56f

                                val r1 = minRadius + (maxRadius - minRadius) * ring1Progress
                                drawCircle(
                                    color = ElectricBlue.copy(alpha = (1f - ring1Progress) * 0.48f),
                                    radius = r1,
                                    style = Stroke(width = 3.dp.toPx())
                                )

                                val r2 = minRadius + (maxRadius - minRadius) * ring2Progress
                                drawCircle(
                                    color = LuminousViolet.copy(alpha = (1f - ring2Progress) * 0.44f),
                                    radius = r2,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                            }

                            Image(
                                painter = painterResource(id = R.drawable.img_callmate_avatar_1797346712669),
                                contentDescription = stringResource(R.string.caller_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(134.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.5.dp,
                                        brush = Brush.linearGradient(listOf(AuroraBlue, ElectricBlue, LuminousViolet)),
                                        shape = CircleShape
                                    )
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.caller_name),
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimaryDark,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.caller_subtitle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFFA5B4FC),
                                textAlign = TextAlign.Center
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingStatusDot(color = AnswerGreen)
                                Text(
                                    text = "Incoming Voice Call...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AnswerGreen
                                )
                            }
                        }

                        uiState.reminder?.let { reminder ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color(0xFF101933).copy(alpha = 0.88f),
                                border = BorderStroke(
                                    1.dp,
                                    Brush.horizontalGradient(
                                        listOf(
                                            AuroraBlue.copy(alpha = 0.4f),
                                            LuminousViolet.copy(alpha = 0.4f)
                                        )
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "REMINDER CALL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AuroraBlue
                                    )
                                    Text(
                                        text = reminder.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = TextPrimaryDark,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (reminder.description.isNotBlank()) {
                                        Text(
                                            text = reminder.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondaryDark,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Controls: Snooze chip + Decline & Answer circles
                StaggeredEntrance(delayMillis = 150) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSnooze()
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF1A2544),
                                contentColor = TextPrimaryDark
                            ),
                            modifier = Modifier.testTag("incoming_snooze_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(stringResource(R.string.action_snooze_5m))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDecline()
                                    },
                                    interactionSource = declineInteraction,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .graphicsLayer {
                                            scaleX = declinePressScale
                                            scaleY = declinePressScale
                                        }
                                        .testTag("incoming_decline_button"),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = DeclineRed,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = stringResource(R.string.action_decline),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.action_decline),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimaryDark,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAnswer()
                                    },
                                    interactionSource = answerInteraction,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .scale(answerPulse)
                                        .graphicsLayer {
                                            scaleX = answerPressScale
                                            scaleY = answerPressScale
                                        }
                                        .testTag("incoming_answer_button"),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = AnswerGreen,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(R.string.action_answer),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.action_answer),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimaryDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
