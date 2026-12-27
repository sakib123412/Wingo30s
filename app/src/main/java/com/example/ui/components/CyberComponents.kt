package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderBrush: Brush? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = WingoTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBorder = borderBrush ?: Brush.linearGradient(
        listOf(
            ext.glassBorder,
            ext.neonBlue.copy(alpha = if (ext.isDark) 0.16f else 0.12f)
        )
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = ext.glassSurface,
        tonalElevation = if (ext.isDark) 2.dp else 4.dp,
        shadowElevation = if (ext.isDark) 0.dp else 6.dp,
        border = BorderStroke(1.dp, effectiveBorder)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlowingGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = "glow_button",
    colors: List<Color> = listOf(WingoTheme.colors.neonPurple, WingoTheme.colors.neonBlue),
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(16.dp)
    val glowColor = colors.first()
    Box(
        modifier = modifier
            .height(50.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.55f),
                spotColor = glowColor.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(colors)
                else Brush.horizontalGradient(
                    listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.3f))
                )
            )
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color(0xFF04060D) else Color.White.copy(alpha = 0.6f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PulsingStatusDot(
    color: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 9.dp
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = if (isActive) 0.35f else 0.8f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha * 0.4f))
            )
        }
        Box(
            modifier = Modifier
                .size(size * 0.65f)
                .clip(CircleShape)
                .background(color.copy(alpha = if (isActive) alpha else 0.9f))
        )
    }
}

@Composable
fun SimulationNoticeChip(
    isBengali: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ext.neonAmber.copy(alpha = 0.14f))
            .border(1.dp, ext.neonAmber.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = "Simulation mode badge",
            tint = ext.neonAmber,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = if (isBengali) "ভার্চুয়াল সিমুলেশন • লাইভ নয়" else "SIMULATED • VIRTUAL ONLY",
            fontFamily = if (isBengali) BengaliFontFamily else MonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = ext.neonAmber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ConfidenceGaugeArc(
    confidence: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (confidence.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "confidenceArc"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier.size(110.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val strokeWidth = 10.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor.copy(alpha = 0.5f), accentColor)
                ),
                startAngle = 140f,
                sweepAngle = 260f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${confidence}%",
                fontFamily = MonoFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "EST.",
                fontFamily = MonoFontFamily,
                fontSize = 9.sp,
                color = WingoTheme.colors.subtleText
            )
        }
    }
}

@Composable
fun EquitySparklineChart(
    balances: List<Double>,
    startingBalance: Double,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val points = if (balances.size >= 2) balances else listOf(startingBalance, balances.lastOrNull() ?: startingBalance)
    val isPositive = (points.last() >= points.first())
    val lineColor = if (isPositive) ext.neonGreen else ext.neonRed
    val baselineColor = ext.subtleText.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val minVal = (points.minOrNull() ?: startingBalance).coerceAtMost(startingBalance)
        val maxVal = (points.maxOrNull() ?: startingBalance).coerceAtLeast(startingBalance)
        val range = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0
        val padY = size.height * 0.12f
        val usableH = size.height - padY * 2f

        fun yFor(v: Double): Float {
            val normalized = ((v - minVal) / range).toFloat()
            return size.height - padY - (normalized * usableH)
        }

        // Baseline
        val baseY = yFor(startingBalance)
        drawLine(
            color = baselineColor,
            start = Offset(0f, baseY),
            end = Offset(size.width, baseY),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width
        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { i, value ->
            val x = i * stepX
            val y = yFor(value)
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CyberText(
    text: String,
    isBengali: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = if (isBengali) BengaliFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
        lineHeight = fontSize * 1.42f,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
