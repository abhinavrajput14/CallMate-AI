package com.example.ui.call

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.ui.theme.CallMateTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MidnightBg

class IncomingCallActivity : ComponentActivity() {

    companion object {
        const val EXTRA_REMINDER_ID = "extra_call_reminder_id"
        const val EXTRA_AUTO_ANSWER = "extra_call_auto_answer"
        const val EXTRA_PREVIEW_MODE = "extra_call_preview_mode"

        fun createIntent(
            context: Context,
            reminderId: Long,
            autoAnswer: Boolean = false,
            previewMode: Boolean = false
        ): Intent {
            return Intent(context, IncomingCallActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_AUTO_ANSWER, autoAnswer)
                putExtra(EXTRA_PREVIEW_MODE, previewMode)
            }
        }
    }

    private val viewModel: SimulatedCallViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure Firebase App Check is configured if this Activity is launched directly from an alarm
        configureAppCheck(this, intent)

        configureLockScreenBehavior()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
            CallMateTheme(forceDark = true) {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.phase) {
                    if (uiState.phase == CallPhase.ENDED) {
                        finish()
                    }
                }

                BackHandler {
                    if (uiState.phase == CallPhase.RINGING) {
                        viewModel.declineCall()
                    } else {
                        viewModel.endCall(markCompleted = true)
                    }
                }

                AnimatedContent(
                    targetState = uiState.phase,
                    transitionSpec = {
                        (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                            .togetherWith(fadeOut(tween(200)))
                    },
                    label = "call_phase_transition"
                ) { phase ->
                    when (phase) {
                        CallPhase.LOADING, CallPhase.ENDED -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MidnightBg),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = ElectricBlue)
                            }
                        }

                        CallPhase.RINGING -> {
                            IncomingCallScreen(
                                uiState = uiState,
                                onAnswer = { viewModel.answerCall() },
                                onDecline = { viewModel.declineCall() },
                                onSnooze = { viewModel.snoozeCall(minutes = 5) }
                            )
                        }

                        CallPhase.ACTIVE -> {
                            ActiveCallScreen(
                                uiState = uiState,
                                onReplayAnnouncement = { viewModel.replayAnnouncement() },
                                onStartListening = { viewModel.startVoiceListening() },
                                onStopListening = { viewModel.stopVoiceListening() },
                                onSendMessage = { viewModel.sendUserMessage(it) },
                                onScheduleFollowUp = { viewModel.scheduleFollowUp(it) },
                                onEndCall = { viewModel.endCall(markCompleted = true) }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val reminderId = intent?.getLongExtra(EXTRA_REMINDER_ID, -1L) ?: -1L
        val autoAnswer = intent?.getBooleanExtra(EXTRA_AUTO_ANSWER, false) ?: false
        val previewMode = intent?.getBooleanExtra(EXTRA_PREVIEW_MODE, false) ?: false
        if (reminderId > 0L) {
            viewModel.initializeCall(
                reminderId = reminderId,
                autoAnswer = autoAnswer,
                previewMode = previewMode
            )
        } else {
            finish()
        }
    }

    @Suppress("DEPRECATION")
    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
