package com.openstudio.ai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.R
import com.openstudio.ai.ui.theme.StudioColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated drifting aurora mesh background — pure GPU Canvas, 60fps lightweight.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "aurora")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing)),
        label = "aurora_t"
    )
    Canvas(modifier = modifier.fillMaxSize().background(StudioColors.Void)) {
        val w = size.width
        val h = size.height

        // Orb 1: Electric Cyan drifting top-left
        val c1 = Offset(w * (0.22f + 0.16f * sin(t)), h * (0.14f + 0.08f * cos(t)))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(StudioColors.Cyan.copy(alpha = 0.20f), Color.Transparent),
                center = c1,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = c1
        )

        // Orb 2: Royal Violet drifting center-right
        val c2 = Offset(w * (0.82f + 0.14f * cos(t * 0.8f)), h * (0.38f + 0.12f * sin(t * 0.9f)))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(StudioColors.Violet.copy(alpha = 0.22f), Color.Transparent),
                center = c2,
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = c2
        )

        // Orb 3: Neon Magenta drifting bottom-left
        val c3 = Offset(w * (0.25f + 0.20f * cos(t * 1.1f)), h * (0.84f + 0.07f * sin(t)))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(StudioColors.Magenta.copy(alpha = 0.15f), Color.Transparent),
                center = c3,
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = c3
        )
    }
}

/**
 * Generated crystalline prism logo surrounded by an animated rotating gradient halo ring.
 */
@Composable
fun OrbitalBrandLogo(
    size: Dp = 44.dp,
    strokeWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "logo_spin")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "ring_angle"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(angle)
                .clip(CircleShape)
                .border(strokeWidth, StudioColors.BrandGradient, CircleShape)
        )
        Image(
            painter = painterResource(R.drawable.brand_logo),
            contentDescription = "OpenStudio AI Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size - strokeWidth * 3)
                .clip(CircleShape)
        )
    }
}

/**
 * Premium frosted-glass card with subtle gradient stroke and spring press scale.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderBrush: Brush = Brush.linearGradient(
        listOf(Color(0x36FFFFFF), Color(0x14FFFFFF))
    ),
    containerColor: Color = StudioColors.Glass,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "card_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderBrush, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                } else Modifier
            )
            .padding(14.dp),
        content = content
    )
}

/**
 * High-impact animated CTA pill button with sliding glossy shimmer sheen.
 */
@Composable
fun ShimmerGradientButton(
    text: String,
    modifier: Modifier = Modifier,
    brush: Brush = StudioColors.BrandGradient,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )
    val inf = rememberInfiniteTransition(label = "shimmer")
    val sheen by inf.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing)),
        label = "sheen_pos"
    )

    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(shape)
            .alpha(if (enabled) 1f else 0.5f)
            .background(brush)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (enabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width * sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        start = Offset(x - size.width * 0.25f, 0f),
                        end = Offset(x + size.width * 0.1f, size.height)
                    )
                )
            }
        }
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            letterSpacing = 0.3.sp
        )
    }
}

/**
 * Animated equalizer / waveform indicator for streaming chat or live video/audio rendering.
 */
@Composable
fun NeuralWaveBars(
    color: Color = StudioColors.Cyan,
    barCount: Int = 5,
    height: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing)),
        label = "wave_phase"
    )
    Row(
        modifier = modifier.height(height),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        repeat(barCount) { idx ->
            val amp = 0.30f + 0.70f * ((sin(phase + idx * 0.9f) + 1f) * 0.5f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height * amp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

/**
 * Cinematic animated orbital progress visualizer shown inside the Video Studio while rendering.
 */
@Composable
fun VideoRenderOrb(
    statusText: String,
    detailText: String,
    elapsedSec: Int,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "render_orb")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "orb_spin"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orb_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xE60B0F1A))
            .border(1.dp, StudioColors.CardStroke, RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                // Soft pulsing halo
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(StudioColors.Violet.copy(alpha = 0.40f), Color.Transparent),
                        radius = r * pulse
                    ),
                    radius = r * pulse
                )
                // Outer spinning arc
                drawArc(
                    brush = Brush.sweepGradient(listOf(StudioColors.Cyan, StudioColors.Violet, StudioColors.Magenta, StudioColors.Cyan)),
                    startAngle = spin,
                    sweepAngle = 220f,
                    useCenter = false,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                // Inner counter-spinning arc
                drawArc(
                    color = StudioColors.Cyan.copy(alpha = 0.7f),
                    startAngle = -spin * 1.4f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.72f, size.height * 0.72f),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NeuralWaveBars(color = StudioColors.Cyan, barCount = 5, height = 22.dp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${elapsedSec}s",
                    color = StudioColors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = statusText,
            color = StudioColors.Cyan,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        if (detailText.isNotBlank()) {
            Text(
                text = detailText,
                color = StudioColors.TextSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun GlowBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(0.8.dp, color.copy(alpha = 0.50f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            color = color
        )
    }
}

/**
 * Animated launch reveal splash overlay showcasing the custom prism logo and motion glow.
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0.6f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "splash_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(550),
        label = "splash_alpha"
    )
    LaunchedEffect(Unit) {
        started = true
        delay(1350)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AuroraBackground()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
        ) {
            OrbitalBrandLogo(size = 116.dp, strokeWidth = 3.5.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                text = "OpenStudio AI",
                style = TextStyle(
                    brush = StudioColors.BrandGradient,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ASTRA · MUSE VIDEO 2 · OPEN SOURCE",
                color = StudioColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.0.sp
            )
            Spacer(Modifier.height(26.dp))
            NeuralWaveBars(color = StudioColors.Cyan, barCount = 7, height = 22.dp)
        }
    }
}
