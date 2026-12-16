package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.navigation.CallMateRoutes
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AuroraBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay

/**
 * Controlled obsidian-to-midnight ambient backdrop with subtle aurora blue & violet corner glows.
 */
@Composable
fun AuroraMidnightBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val primaryGlow = ElectricBlue
    val secondaryGlow = LuminousViolet
    val auroraGlow = AuroraBlue
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.06f),
                        radius = size.width * 0.9f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.15f),
                        radius = size.width * 0.72f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            auroraGlow.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.52f),
                        radius = size.width * 0.85f
                    )
                )
            },
        content = content
    )
}

/**
 * Lightweight staggered entrance container for smooth, natural screen reveals.
 */
@Composable
fun StaggeredEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(delayMillis == 0) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) {
            delay(delayMillis.toLong())
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 12 }
            ),
        modifier = modifier
    ) {
        content()
    }
}

/**
 * Refined glass-like card with consistent 22dp radius, subtle gradient border, and smooth size animation.
 */
@Composable
fun GlassSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                AuroraBlue.copy(alpha = 0.65f),
                LuminousViolet.copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                ElectricBlue.copy(alpha = 0.28f),
                LuminousViolet.copy(alpha = 0.22f)
            )
        )
    }

    val surfaceColors = if (highlighted) {
        listOf(
            Color(0xFF131E3E).copy(alpha = 0.94f),
            Color(0xFF1A1944).copy(alpha = 0.90f)
        )
    } else {
        listOf(
            GlassSurface.copy(alpha = 0.92f),
            Color(0xFF101933).copy(alpha = 0.86f)
        )
    }

    val shape = RoundedCornerShape(cornerRadius)

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_card_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (highlighted) 1.3.dp else 1.dp, borderBrush),
        shadowElevation = if (highlighted) 8.dp else 3.dp
    ) {
        val cardModifier = if (onClick != null) {
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(surfaceColors))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                )
        } else {
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(surfaceColors))
        }

        Column(
            modifier = cardModifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/**
 * Premium Aurora Blue -> Electric Blue -> Violet pill button with haptic feedback,
 * spring bounce press, and click debouncing to prevent accidental double launches.
 */
@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    gradientColors: List<Color> = listOf(ElectricBlue, LuminousViolet),
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "gradient_btn_scale"
    )
    var lastClickAt by remember { mutableLongStateOf(0L) }

    val activeBrush = if (enabled) {
        Brush.horizontalGradient(gradientColors)
    } else {
        Brush.horizontalGradient(gradientColors.map { it.copy(alpha = 0.45f) })
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 50.dp),
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    AuroraBlue.copy(alpha = if (enabled) 0.55f else 0.2f),
                    Color.White.copy(alpha = if (enabled) 0.24f else 0.1f)
                )
            )
        ),
        shadowElevation = if (enabled) 8.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .background(activeBrush)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastClickAt >= 450L) {
                            lastClickAt = now
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        }
                    }
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * Gently floating AI Assistant Orb inspired by the reference illustration.
 * Uses a single lightweight infinite animation for smooth 60fps performance on mid-range phones.
 */
@Composable
fun CallMateFloatingAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 94.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ai_orb_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_bob"
    )
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_halo"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = floatOffset.dp.toPx() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)

            // Soft aurora radial aura behind orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuroraBlue.copy(alpha = 0.28f * haloPulse),
                        LuminousViolet.copy(alpha = 0.16f * haloPulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = w * 0.5f
                )
            )

            // Back half of tilted orbital ring
            rotate(degrees = -14f, pivot = center) {
                drawOval(
                    brush = Brush.linearGradient(
                        listOf(
                            AuroraBlue.copy(alpha = 0.85f),
                            LuminousViolet.copy(alpha = 0.45f)
                        )
                    ),
                    topLeft = Offset(w * 0.06f, h * 0.36f),
                    size = Size(w * 0.88f, h * 0.30f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Friendly AI Orb Body (sleek glass sphere + glowing visor)
            val bodyRadius = w * 0.29f
            // Antenna tip
            drawLine(
                color = AcousticCyan.copy(alpha = 0.8f),
                start = Offset(center.x, center.y - bodyRadius),
                end = Offset(center.x, center.y - bodyRadius - 8.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = AuroraBlue,
                radius = 3.dp.toPx(),
                center = Offset(center.x, center.y - bodyRadius - 9.dp.toPx())
            )

            // Sphere shell
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0F2FE),
                        Color(0xFF93C5FD),
                        Color(0xFF3B82F6),
                        Color(0xFF1E2952)
                    ),
                    center = Offset(center.x - bodyRadius * 0.28f, center.y - bodyRadius * 0.28f),
                    radius = bodyRadius * 1.45f
                ),
                radius = bodyRadius,
                center = center
            )

            // Dark futuristic visor
            val visorW = bodyRadius * 1.32f
            val visorH = bodyRadius * 0.78f
            drawRoundRect(
                color = ObsidianBlack,
                topLeft = Offset(center.x - visorW / 2f, center.y - visorH / 2f),
                size = Size(visorW, visorH),
                cornerRadius = CornerRadius(visorH / 2f, visorH / 2f)
            )

            // Glowing friendly AI eyes
            val eyeY = center.y - 2.dp.toPx()
            val eyeSpacing = visorW * 0.22f
            drawArc(
                color = AcousticCyan,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - eyeSpacing - 4.5.dp.toPx(), eyeY - 3.dp.toPx()),
                size = Size(9.dp.toPx(), 7.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = AcousticCyan,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x + eyeSpacing - 4.5.dp.toPx(), eyeY - 3.dp.toPx()),
                size = Size(9.dp.toPx(), 7.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            // Subtle warm smile
            drawArc(
                color = AuroraBlue,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - 5.dp.toPx(), center.y + 1.5.dp.toPx()),
                size = Size(10.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Tiny sparkle dots
            drawCircle(
                color = Color.White.copy(alpha = 0.75f * haloPulse),
                radius = 1.8.dp.toPx(),
                center = Offset(w * 0.14f, h * 0.22f)
            )
            drawCircle(
                color = AuroraBlue.copy(alpha = 0.85f * haloPulse),
                radius = 2.dp.toPx(),
                center = Offset(w * 0.86f, h * 0.26f)
            )
        }
    }
}

/**
 * Animated glowing 3D-inspired violet-blue bell illustration with concentric sound ripples.
 */
@Composable
fun GlowingBellIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    animate: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bell_glow")
    val wave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bell_ripple"
    )
    val swing by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bell_swing"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val c = Offset(w / 2f, h * 0.52f)

            // Soft violet-blue spotlight beneath bell
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LuminousViolet.copy(alpha = 0.36f),
                        ElectricBlue.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = w * 0.48f
                )
            )

            if (animate) {
                val r1 = w * 0.28f + (w * 0.20f) * wave
                val r2 = w * 0.28f + (w * 0.20f) * ((wave + 0.5f) % 1f)
                drawCircle(
                    color = ElectricBlue.copy(alpha = (1f - wave) * 0.42f),
                    radius = r1,
                    center = c,
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(
                    color = LuminousViolet.copy(alpha = (1f - ((wave + 0.5f) % 1f)) * 0.34f),
                    radius = r2,
                    center = c,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // Sparkle accents
            drawCircle(color = AuroraBlue.copy(alpha = 0.8f), radius = 2.dp.toPx(), center = Offset(w * 0.18f, h * 0.24f))
            drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 1.6.dp.toPx(), center = Offset(w * 0.82f, h * 0.22f))
        }

        Box(
            modifier = Modifier
                .size(size * 0.62f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            ElectricBlue.copy(alpha = 0.28f),
                            LuminousViolet.copy(alpha = 0.34f)
                        )
                    )
                )
                .border(
                    1.2.dp,
                    Brush.linearGradient(listOf(AuroraBlue.copy(alpha = 0.6f), LuminousViolet.copy(alpha = 0.6f))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = Color(0xFFC4B5FD),
                modifier = Modifier
                    .size(size * 0.36f)
                    .graphicsLayer { rotationZ = if (animate) swing else 0f }
            )
        }
    }
}

/**
 * Glowing 3D-inspired phone handset badge for the Test Call card.
 */
@Composable
fun GlowingPhoneIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            ElectricBlue.copy(alpha = 0.42f),
                            LuminousViolet.copy(alpha = 0.24f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(size * 0.82f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            ElectricBlue.copy(alpha = 0.36f),
                            LuminousViolet.copy(alpha = 0.36f)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(AuroraBlue.copy(alpha = 0.6f), LuminousViolet.copy(alpha = 0.5f))),
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhoneInTalk,
                contentDescription = null,
                tint = AuroraBlue,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

@Composable
fun PulsingStatusDot(color: Color, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "status_dot")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Box(
        modifier = modifier.size(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .scale(pulseScale)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.35f))
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Premium dark-glass Bottom Navigation Bar: Home, History, Settings.
 * Handles WindowInsets.navigationBars cleanly so labels and pills are never clipped.
 */
@Composable
fun CallMateBottomBar(
    currentRoute: String?,
    onNavigateToRoute: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val items = listOf(
        Triple(CallMateRoutes.ROUTE_HOME, "Home", Icons.Rounded.Home to Icons.Outlined.Home),
        Triple(CallMateRoutes.ROUTE_HISTORY, "History", Icons.Rounded.History to Icons.Outlined.History),
        Triple(CallMateRoutes.ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings to Icons.Outlined.Settings)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF090E1D).copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Color(0xFF1F2B4A)),
        shadowElevation = 12.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (route, label, icons) ->
                    val selected = currentRoute == route
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "nav_scale_$route"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) AuroraBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(220),
                        label = "nav_tint_$route"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) ElectricBlue.copy(alpha = 0.18f) else Color.Transparent,
                        animationSpec = tween(220),
                        label = "nav_pill_$route"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = AuroraBlue),
                                onClick = {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateToRoute(route)
                                    }
                                }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("bottom_nav_$route"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillColor)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
