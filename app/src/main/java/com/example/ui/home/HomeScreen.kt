package com.example.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.RepeatInterval
import com.example.database.ReminderEntity
import com.example.permissions.PermissionStatusSnapshot
import com.example.ui.call.IncomingCallActivity
import com.example.ui.components.AuroraMidnightBackdrop
import com.example.ui.components.CallMateFloatingAiOrb
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.GlowingBellIllustration
import com.example.ui.components.GlowingPhoneIllustration
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AnswerGreen
import com.example.ui.theme.AuroraBlue
import com.example.ui.theme.DeclineRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.utils.DateTimeFormatterUtil

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddReminder: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Upcoming, 1 = Completed

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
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

    LaunchedEffect(uiState.bannerMessage) {
        uiState.bannerMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    val displayedList = if (selectedTab == 0) {
        uiState.upcomingReminders
    } else {
        uiState.completedReminders
    }

    // One prominent Create Reminder button at a time:
    // Empty Upcoming state shows the primary gradient Create Reminder button;
    // when reminders exist (or on Completed tab), show the single floating Create Reminder button.
    val showFab = !(selectedTab == 0 && uiState.upcomingReminders.isEmpty())

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showFab,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                val fabInteraction = remember { MutableInteractionSource() }
                val fabPressed by fabInteraction.collectIsPressedAsState()
                val fabScale by animateFloatAsState(
                    targetValue = if (fabPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "fab_scale"
                )
                ExtendedFloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddReminder()
                    },
                    interactionSource = fabInteraction,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_reminder)
                        )
                    },
                    text = {
                        Text(
                            text = "Create Reminder",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    containerColor = ElectricBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = fabScale
                            scaleY = fabScale
                        }
                        .testTag("home_add_reminder_fab")
                )
            }
        }
    ) { innerPadding ->
        AuroraMidnightBackdrop(
            modifier = Modifier.padding(innerPadding)
        ) {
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
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 14.dp,
                        bottom = if (showFab) 96.dp else 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Branded CallMate AI Header
                    item(key = "branded_header") {
                        StaggeredEntrance(delayMillis = 0) {
                            BrandedTopBar(onOpenSettings = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSettings()
                            })
                        }
                    }

                    // 2. Dynamic Greeting, Current Date & Floating AI Orb
                    item(key = "greeting_orb_row") {
                        StaggeredEntrance(delayMillis = 50) {
                            GreetingAndOrbHeroRow(
                                greeting = uiState.greeting,
                                nowMillis = uiState.nowMillis,
                                clockHeader = uiState.currentClockHeader
                            )
                        }
                    }

                    // 3. Visually Prominent Next Reminder OR Permissions Setup Spotlight Card
                    if (uiState.nextUpcomingReminder != null) {
                        item(key = "next_reminder_spotlight") {
                            StaggeredEntrance(delayMillis = 90) {
                                NextReminderSpotlightCard(
                                    reminder = uiState.nextUpcomingReminder!!,
                                    nowMillis = uiState.nowMillis,
                                    onRingNow = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        context.startActivity(
                                            IncomingCallActivity.createIntent(
                                                context = context,
                                                reminderId = uiState.nextUpcomingReminder!!.id,
                                                autoAnswer = false,
                                                previewMode = true
                                            )
                                        )
                                    },
                                    onEdit = { onEditReminder(uiState.nextUpcomingReminder!!.id) }
                                )
                            }
                        }
                    }

                    if (!uiState.permissions.allCoreCallPermissionsGranted) {
                        item(key = "permissions_card") {
                            StaggeredEntrance(delayMillis = 120) {
                                PermissionsActionCard(
                                    permissions = uiState.permissions,
                                    onRequestNotifications = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onOpenSettings()
                                        }
                                    },
                                    onReviewSetup = onOpenSettings
                                )
                            }
                        }
                    } else if (uiState.nextUpcomingReminder == null) {
                        item(key = "permissions_ready_pill") {
                            StaggeredEntrance(delayMillis = 110) {
                                CallReadinessBanner(onOpenSettings = onOpenSettings)
                            }
                        }
                    }

                    // 4. Modern Upcoming / Completed Segmented Control with Counts
                    item(key = "segmented_control") {
                        StaggeredEntrance(delayMillis = 150) {
                            HomeSegmentedControl(
                                selectedTab = selectedTab,
                                upcomingCount = uiState.upcomingReminders.size,
                                completedCount = uiState.completedReminders.size,
                                onSelectTab = { tab ->
                                    if (selectedTab != tab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTab = tab
                                    }
                                }
                            )
                        }
                    }

                    // 5. Reminder Cards or Animated Empty State
                    if (displayedList.isEmpty()) {
                        item(key = "empty_state_$selectedTab") {
                            StaggeredEntrance(delayMillis = 190) {
                                HomeEmptyStateCard(
                                    isCompletedTab = selectedTab == 1,
                                    onCreateReminder = onAddReminder,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    } else {
                        items(displayedList, key = { it.id }) { reminder ->
                            val isNext = selectedTab == 0 && uiState.nextUpcomingReminder?.id == reminder.id
                            HomeReminderCard(
                                reminder = reminder,
                                isNext = isNext,
                                nowMillis = uiState.nowMillis,
                                onEdit = { onEditReminder(reminder.id) },
                                onDelete = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.deleteReminder(reminder.id)
                                },
                                onComplete = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.completeReminder(reminder)
                                },
                                onSnooze = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.snoozeReminder(reminder.id, 10)
                                },
                                onRescheduleCompleted = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.rescheduleCompletedForLater(reminder, 60)
                                },
                                onRingNow = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    context.startActivity(
                                        IncomingCallActivity.createIntent(
                                            context = context,
                                            reminderId = reminder.id,
                                            autoAnswer = false,
                                            previewMode = true
                                        )
                                    )
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    // 6. Rich Test Call Card with Phone Illustration
                    item(key = "test_call_card") {
                        StaggeredEntrance(delayMillis = 220) {
                            RichTestCallCard(
                                isScheduling = uiState.isSchedulingTestCall,
                                onTestCallNow = {
                                    viewModel.scheduleTestCallIn30Seconds()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandedTopBar(onOpenSettings: () -> Unit) {
    val settingsInteraction = remember { MutableInteractionSource() }
    val settingsPressed by settingsInteraction.collectIsPressedAsState()
    val settingsScale by animateFloatAsState(
        targetValue = if (settingsPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "home_settings_scale"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(listOf(AuroraBlue, ElectricBlue, LuminousViolet)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_callmate_avatar_1797346712669),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("CallMate ")
                        }
                        withStyle(
                            SpanStyle(
                                color = AuroraBlue,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("AI")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 22.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Your Personal Voice Reminder",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF101933).copy(alpha = 0.85f),
            border = BorderStroke(1.dp, Color(0xFF28385E)),
            modifier = Modifier.graphicsLayer {
                scaleX = settingsScale
                scaleY = settingsScale
            }
        ) {
            IconButton(
                onClick = onOpenSettings,
                interactionSource = settingsInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun GreetingAndOrbHeroRow(
    greeting: String,
    nowMillis: Long,
    clockHeader: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$greeting! \uD83D\uDC4B",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = AuroraBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = DateTimeFormatterUtil.formatShortDate(nowMillis) +
                        " • " + DateTimeFormatterUtil.formatTime(nowMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulsingStatusDot(color = AnswerGreen)
                Text(
                    text = clockHeader.substringAfterLast(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = AnswerGreen
                )
                Text(
                    text = "• Active Assistant",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        CallMateFloatingAiOrb(size = 94.dp)
    }
}

@Composable
private fun NextReminderSpotlightCard(
    reminder: ReminderEntity,
    nowMillis: Long,
    onRingNow: () -> Unit,
    onEdit: () -> Unit
) {
    GlassSurfaceCard(
        highlighted = true,
        cornerRadius = 24.dp,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlowingBellIllustration(size = 72.dp, animate = true)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ElectricBlue.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, AuroraBlue.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Next Reminder",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0F2FE),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AnswerGreen.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = DateTimeFormatterUtil.formatCountdown(
                                reminder.scheduledTimeMillis,
                                nowMillis
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AnswerGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${DateTimeFormatterUtil.getRelativeDayLabel(reminder.scheduledTimeMillis, nowMillis)} • ${DateTimeFormatterUtil.formatTime(reminder.scheduledTimeMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuroraBlue
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GradientPrimaryButton(
                text = "Ring Now",
                leadingIcon = Icons.Rounded.Call,
                onClick = onRingNow,
                gradientColors = listOf(AnswerGreen, Color(0xFF059669)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_next_ring_now_button")
            )

            OutlinedButton(
                onClick = onEdit,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFF334776)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Call", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PermissionsActionCard(
    permissions: PermissionStatusSnapshot,
    onRequestNotifications: () -> Unit,
    onReviewSetup: () -> Unit
) {
    GlassSurfaceCard(
        highlighted = true,
        cornerRadius = 24.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlowingBellIllustration(size = 68.dp, animate = true)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricBlue.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, AuroraBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Call Readiness",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE0F2FE),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = "${permissions.missingCoreCount} Call Permission${if (permissions.missingCoreCount > 1) "s" else ""} Recommended",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )

                Text(
                    text = "Allow notifications & exact alarms for reliable calls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!permissions.hasNotifications) {
                GradientPrimaryButton(
                    text = "Allow Notifications",
                    leadingIcon = Icons.Rounded.NotificationsActive,
                    onClick = onRequestNotifications,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_grant_notifications_button")
                )
            }

            OutlinedButton(
                onClick = onReviewSetup,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFF334776)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("home_fix_permissions_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = AuroraBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Review Setup",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CallReadinessBanner(onOpenSettings: () -> Unit) {
    GlassSurfaceCard(
        cornerRadius = 20.dp,
        onClick = onOpenSettings
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                PulsingStatusDot(color = AnswerGreen)
                Text(
                    text = "Call System Ready • Exact Alarms & Alerts Active",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HomeSegmentedControl(
    selectedTab: Int,
    upcomingCount: Int,
    completedCount: Int,
    onSelectTab: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = Color(0xFF0B1124),
        border = BorderStroke(1.dp, Color(0xFF223055)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SegmentedPillTab(
                selected = selectedTab == 0,
                label = "Upcoming",
                count = upcomingCount,
                icon = Icons.Rounded.Schedule,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_tab_upcoming")
            )
            SegmentedPillTab(
                selected = selectedTab == 1,
                label = "Completed",
                count = completedCount,
                icon = Icons.Rounded.CheckCircle,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_tab_completed")
            )
        }
    }
}

@Composable
private fun SegmentedPillTab(
    selected: Boolean,
    label: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "seg_scale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "seg_fg"
    )

    val bgModifier = if (selected) {
        Modifier.background(
            Brush.horizontalGradient(listOf(ElectricBlue, LuminousViolet))
        )
    } else {
        Modifier.background(Color.Transparent)
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .then(bgModifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        AnimatedContent(
            targetState = "$label ($count)",
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "seg_text"
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeReminderCard(
    reminder: ReminderEntity,
    isNext: Boolean,
    nowMillis: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onRescheduleCompleted: () -> Unit,
    onRingNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember(reminder.id) { mutableStateOf(false) }

    GlassSurfaceCard(
        modifier = modifier.testTag("reminder_card_${reminder.id}"),
        highlighted = isNext,
        cornerRadius = 22.dp,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            expanded = !expanded
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DateTimeFormatterUtil.formatTime(reminder.scheduledTimeMillis),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = if (reminder.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            AuroraBlue
                        }
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF1A2546)
                    ) {
                        Text(
                            text = DateTimeFormatterUtil.getRelativeDayLabel(
                                reminder.scheduledTimeMillis,
                                nowMillis
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }

                    if (reminder.repeatInterval != RepeatInterval.NONE) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LuminousViolet.copy(alpha = 0.22f)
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
                    maxLines = if (expanded) 4 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (reminder.description.isNotBlank()) {
                    Text(
                        text = reminder.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 6 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("reminder_edit_${reminder.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit reminder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0A1021),
                border = BorderStroke(1.dp, Color(0xFF1F2B4A))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = DateTimeFormatterUtil.formatDateTime(reminder.scheduledTimeMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = AuroraBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = reminder.ringtoneTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = LuminousViolet,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (reminder.voiceAnnouncementEnabled) "AI Voice On" else "Voice Off",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    TextButton(onClick = onEdit) {
                        Text("Edit")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!reminder.isCompleted) {
                    FilledTonalButton(
                        onClick = onRingNow,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AnswerGreen.copy(alpha = 0.16f),
                            contentColor = AnswerGreen
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ring Now", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onSnooze,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+10m", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onRescheduleCompleted,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reschedule +1h", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse details" else "Expand details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!reminder.isCompleted) {
                    IconButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("reminder_complete_${reminder.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Mark completed",
                            tint = AnswerGreen
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("reminder_delete_${reminder.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete reminder",
                        tint = DeclineRed.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeEmptyStateCard(
    isCompletedTab: Boolean,
    onCreateReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlowingBellIllustration(
            size = 108.dp,
            animate = !isCompletedTab
        )

        Text(
            text = if (isCompletedTab) "No Completed Reminders" else "No Upcoming Reminders",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (isCompletedTab) {
                "Answered and completed voice reminder calls will appear neatly here."
            } else {
                "Create your first AI voice reminder and let CallMate take care of the rest."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )

        if (!isCompletedTab) {
            Spacer(modifier = Modifier.height(6.dp))
            GradientPrimaryButton(
                text = "Create Reminder",
                leadingIcon = Icons.Rounded.Add,
                onClick = onCreateReminder,
                gradientColors = listOf(ElectricBlue, LuminousViolet),
                contentPadding = PaddingValues(horizontal = 30.dp, vertical = 15.dp),
                modifier = Modifier.testTag("home_empty_create_reminder_button")
            )
        }
    }
}

@Composable
private fun RichTestCallCard(
    isScheduling: Boolean,
    onTestCallNow: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    ElectricBlue.copy(alpha = 0.35f),
                    LuminousViolet.copy(alpha = 0.45f)
                )
            )
        ),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF101936),
                            Color(0xFF1B1845),
                            Color(0xFF101530)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                GlowingPhoneIllustration(size = 54.dp)

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Experience a CallMate Call",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Preview how your AI voice reminder call will sound.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            GradientPrimaryButton(
                text = if (isScheduling) "Starting..." else "30s Test",
                leadingIcon = Icons.Rounded.PlayArrow,
                enabled = !isScheduling,
                onClick = onTestCallNow,
                gradientColors = listOf(LuminousViolet, RoyalPurple),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("home_test_30s_button")
            )
        }
    }
}
