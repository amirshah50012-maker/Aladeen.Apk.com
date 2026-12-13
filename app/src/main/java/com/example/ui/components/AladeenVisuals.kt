package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun CosmicSpaceBackground(
    modifier: Modifier = Modifier,
    showEarthHorizon: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "cosmic")
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmer"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left cyan & bottom-right purple neon nebula auras
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.14f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.15f, h * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CosmicPurple.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.55f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.88f, h * 0.55f)
            )

            // Subtle cosmic stars
            val starSeeds = listOf(
                0.12f to 0.08f, 0.28f to 0.19f, 0.72f to 0.11f, 0.86f to 0.24f,
                0.08f to 0.38f, 0.91f to 0.44f, 0.22f to 0.63f, 0.77f to 0.72f,
                0.45f to 0.06f, 0.61f to 0.29f, 0.35f to 0.82f, 0.82f to 0.88f
            )
            starSeeds.forEachIndexed { idx, (sx, sy) ->
                val alpha = 0.25f + 0.55f * abs(sin((shimmer * PI + idx * 0.7).toFloat()))
                drawCircle(
                    color = PureWhite.copy(alpha = alpha),
                    radius = if (idx % 3 == 0) 2.2f else 1.3f,
                    center = Offset(w * sx, h * sy)
                )
            }

            if (showEarthHorizon) {
                val earthRadius = w * 1.15f
                val earthCenter = Offset(w * 0.5f, h + earthRadius * 0.76f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricBlue.copy(alpha = 0.65f), DeepSpaceNavy, ObsidianBlack),
                        center = Offset(w * 0.5f, h * 0.92f),
                        radius = w * 0.75f
                    ),
                    radius = earthRadius,
                    center = earthCenter
                )
                drawCircle(
                    color = NeonCyan.copy(alpha = 0.55f),
                    radius = earthRadius,
                    center = earthCenter,
                    style = Stroke(width = 4f)
                )
            }
        }
        content()
    }
}

@Composable
fun AladeenCrownLogo(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp
) {
    val infinite = rememberInfiniteTransition(label = "logo")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "ring"
    )
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h * 0.56f

        // Orbital neon rings
        drawCircle(
            brush = Brush.sweepGradient(listOf(NeonCyan, CosmicPurple, ElectricBlue, NeonCyan)),
            radius = w * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.03f)
        )
        val dotX = cx + (w * 0.42f) * kotlin.math.cos(Math.toRadians(rotation.toDouble())).toFloat()
        val dotY = cy + (w * 0.42f) * kotlin.math.sin(Math.toRadians(rotation.toDouble())).toFloat()
        drawCircle(color = NeonCyan, radius = w * 0.045f, center = Offset(dotX, dotY))

        // Inner dark emblem disc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF141E46), ObsidianBlack),
                center = Offset(cx, cy),
                radius = w * 0.36f
            ),
            radius = w * 0.36f,
            center = Offset(cx, cy)
        )

        // Royal Gold Crown on top
        val crownPath = Path().apply {
            moveTo(w * 0.31f, h * 0.33f)
            lineTo(w * 0.27f, h * 0.13f)
            lineTo(w * 0.40f, h * 0.23f)
            lineTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.60f, h * 0.23f)
            lineTo(w * 0.73f, h * 0.13f)
            lineTo(w * 0.69f, h * 0.33f)
            close()
        }
        drawPath(
            path = crownPath,
            brush = Brush.linearGradient(listOf(WarmGold, RoyalGold, Color(0xFFD99B00)))
        )
        drawRoundRect(
            color = WarmGold,
            topLeft = Offset(w * 0.31f, h * 0.33f),
            size = Size(w * 0.38f, h * 0.045f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Gold 'A' monogram
        val aPath = Path().apply {
            moveTo(cx, h * 0.41f)
            lineTo(w * 0.33f, h * 0.79f)
            lineTo(w * 0.42f, h * 0.79f)
            lineTo(w * 0.46f, h * 0.68f)
            lineTo(w * 0.54f, h * 0.68f)
            lineTo(w * 0.58f, h * 0.79f)
            lineTo(w * 0.67f, h * 0.79f)
            close()
        }
        drawPath(
            path = aPath,
            brush = Brush.linearGradient(listOf(WarmGold, RoyalGold, Color(0xFFCC8A00)))
        )
        // Cyan energy diamond inside 'A'
        val diamond = Path().apply {
            moveTo(cx, h * 0.52f)
            lineTo(w * 0.53f, h * 0.59f)
            lineTo(cx, h * 0.63f)
            lineTo(w * 0.47f, h * 0.59f)
            close()
        }
        drawPath(path = diamond, color = NeonCyan)
    }
}

@Composable
fun AladeenRobotMascot(
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false,
    isListening: Boolean = false,
    size: Dp = 150.dp
) {
    val infinite = rememberInfiniteTransition(label = "robot")
    val floatOffset by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val eyePulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eye"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val dy = floatOffset * (h / 150f)

        // Aura glow behind robot
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isListening) NeonCyan else CosmicPurple).copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.52f + dy),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.52f + dy)
        )

        // Headphones arc & ear cups
        drawArc(
            color = ElectricBlue,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.18f, h * 0.08f + dy),
            size = Size(w * 0.64f, h * 0.44f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(NeonCyan, ElectricBlue)),
            topLeft = Offset(w * 0.14f, h * 0.25f + dy),
            size = Size(w * 0.09f, h * 0.17f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(NeonCyan, ElectricBlue)),
            topLeft = Offset(w * 0.77f, h * 0.25f + dy),
            size = Size(w * 0.09f, h * 0.17f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Head shell (sleek silver-white 3D shading)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF6F9FF), Color(0xFFD5E2FA), Color(0xFF9FB5E0)),
                start = Offset(w * 0.24f, h * 0.13f + dy),
                end = Offset(w * 0.76f, h * 0.49f + dy)
            ),
            topLeft = Offset(w * 0.22f, h * 0.13f + dy),
            size = Size(w * 0.56f, h * 0.37f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        // Dark OLED face visor
        drawRoundRect(
            color = Color(0xFF070C1E),
            topLeft = Offset(w * 0.27f, h * 0.18f + dy),
            size = Size(w * 0.46f, h * 0.27f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )

        // Glowing cyan eyes
        val eyeColor = if (isSpeaking) RoyalGold else NeonCyan.copy(alpha = eyePulse)
        drawCircle(color = eyeColor, radius = w * 0.048f, center = Offset(w * 0.40f, h * 0.29f + dy))
        drawCircle(color = eyeColor, radius = w * 0.048f, center = Offset(w * 0.60f, h * 0.29f + dy))
        drawCircle(color = PureWhite, radius = w * 0.016f, center = Offset(w * 0.41f, h * 0.278f + dy))
        drawCircle(color = PureWhite, radius = w * 0.016f, center = Offset(w * 0.61f, h * 0.278f + dy))

        // Friendly LED smile
        drawArc(
            color = eyeColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.43f, h * 0.33f + dy),
            size = Size(w * 0.14f, if (isSpeaking) h * 0.07f else h * 0.05f),
            style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
        )

        // Torso armor
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF3F7FF), Color(0xFFC5D5F5), Color(0xFF8AA4D6)),
                start = Offset(w * 0.28f, h * 0.53f + dy),
                end = Offset(w * 0.72f, h * 0.87f + dy)
            ),
            topLeft = Offset(w * 0.27f, h * 0.53f + dy),
            size = Size(w * 0.46f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Chest reactor emblem ('A' core)
        drawCircle(
            color = Color(0xFF0A1433),
            radius = w * 0.095f,
            center = Offset(w * 0.50f, h * 0.69f + dy)
        )
        drawCircle(
            color = NeonCyan,
            radius = w * 0.095f,
            center = Offset(w * 0.50f, h * 0.69f + dy),
            style = Stroke(width = w * 0.02f)
        )
        val corePath = Path().apply {
            moveTo(w * 0.50f, h * 0.63f + dy)
            lineTo(w * 0.44f, h * 0.74f + dy)
            lineTo(w * 0.56f, h * 0.74f + dy)
            close()
        }
        drawPath(path = corePath, color = RoyalGold)

        // Left & Right raised robot arms
        drawLine(
            color = Color(0xFFDCE7FC),
            start = Offset(w * 0.26f, h * 0.61f + dy),
            end = Offset(w * 0.13f, h * 0.73f + dy),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFDCE7FC),
            start = Offset(w * 0.74f, h * 0.61f + dy),
            end = Offset(w * 0.87f, h * 0.46f + dy),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawCircle(color = NeonCyan, radius = w * 0.045f, center = Offset(w * 0.87f, h * 0.45f + dy))
    }
}

@Composable
fun AnimatedVoiceOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    amplitude: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 112.dp
) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isThinking) 1200 else 4200, easing = LinearEasing)),
        label = "spin"
    )

    val activeScale = if (isListening) (1f + amplitude * 0.22f) else if (isSpeaking || isThinking) pulse else 1f

    Box(
        modifier = modifier
            .size(orbSize * 1.35f)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (this.size.minDimension / 2f) * 0.72f * activeScale
            val center = this.center

            // Outer glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isSpeaking) RoyalGold else if (isListening) NeonCyan else CosmicPurple).copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.45f
                ),
                radius = radius * 1.45f,
                center = center
            )

            // Rotating neon gradient ring
            val ringBrush = Brush.sweepGradient(
                colors = when {
                    isSpeaking -> listOf(RoyalGold, NeonCyan, CosmicPurple, RoyalGold)
                    isThinking -> listOf(CosmicPurple, NeonCyan, ElectricBlue, CosmicPurple)
                    else -> listOf(NeonCyan, ElectricBlue, CosmicPurple, NeonCyan)
                }
            )
            drawCircle(
                brush = ringBrush,
                radius = radius,
                center = center,
                style = Stroke(width = 10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF152254), Color(0xFF070B1E)),
                    center = center,
                    radius = radius * 0.92f
                ),
                radius = radius * 0.92f,
                center = center
            )

            // Orbiting energy node
            val rad = Math.toRadians(spin.toDouble())
            val nodeX = center.x + radius * kotlin.math.cos(rad).toFloat()
            val nodeY = center.y + radius * kotlin.math.sin(rad).toFloat()
            drawCircle(color = PureWhite, radius = 6f, center = Offset(nodeX, nodeY))
        }

        Icon(
            imageVector = Icons.Filled.Mic,
            contentDescription = "Activate Voice Assistant",
            tint = if (isListening) NeonCyan else PureWhite,
            modifier = Modifier.size(orbSize * 0.44f)
        )
    }
}

@Composable
fun AudioEqualizerWaveform(
    active: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 18
) {
    val infinite = rememberInfiniteTransition(label = "wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "phase"
    )
    Canvas(modifier = modifier.height(34.dp)) {
        val barWidth = size.width / (barCount * 2f)
        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount
            val wave = if (active) {
                val amp = amplitude.coerceIn(0.25f, 1f)
                (0.25f + 0.75f * abs(sin(phase + i * 0.55f)) * amp)
            } else {
                0.15f + 0.22f * abs(sin(i * 0.7f))
            }
            val barHeight = size.height * wave
            val x = i * (barWidth * 2f) + barWidth * 0.5f
            val y = (size.height - barHeight) / 2f
            val color = if (norm < 0.5f) NeonCyan else CosmicPurple
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
        }
    }
}

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SubtleBorder,
    containerColor: Color = GlassSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button, onClick = onClick)
                } else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        Box(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun AladeenTopBar(
    title: String,
    subtitle: String? = null,
    isOnline: Boolean = true,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PureWhite
                )
            }
        } else if (onMenu != null) {
            IconButton(onClick = onMenu, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open navigation menu",
                    tint = PureWhite
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = (if (isOnline) EmeraldGlow else RoyalGold).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (isOnline) EmeraldGlow.copy(alpha = 0.5f) else RoyalGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isOnline) "ONLINE" else "OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOnline) EmeraldGlow else RoyalGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (onSettings != null) {
            IconButton(onClick = onSettings, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = NeonCyan
                )
            }
        }
    }
}
