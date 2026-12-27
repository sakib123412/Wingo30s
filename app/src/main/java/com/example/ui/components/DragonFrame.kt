package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class DragonPalette(
    val code: String,
    val label: String,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val fireAccent: Color,
    val coreBg: Color
)

object DragonPalettes {
    val ELECTRIC_BLUE = DragonPalette(
        code = "ELECTRIC_BLUE",
        label = "Electric Blue Dragon",
        primaryGlow = Color(0xFF00D4FF),
        secondaryGlow = Color(0xFF1E6BFF),
        fireAccent = Color(0xFFFF9F1C),
        coreBg = Color(0xF2040712)
    )
    val NEON_PURPLE = DragonPalette(
        code = "NEON_PURPLE",
        label = "Cyber Purple Dragon",
        primaryGlow = Color(0xFFB56BFF),
        secondaryGlow = Color(0xFF00D4FF),
        fireAccent = Color(0xFFFF4D6D),
        coreBg = Color(0xF2070414)
    )
    val EMERALD_JADE = DragonPalette(
        code = "EMERALD_JADE",
        label = "Emerald Jade Dragon",
        primaryGlow = Color(0xFF00F5A0),
        secondaryGlow = Color(0xFF00B4D8),
        fireAccent = Color(0xFFFFD166),
        coreBg = Color(0xF2030D0B)
    )
    val SOLAR_GOLD = DragonPalette(
        code = "SOLAR_GOLD",
        label = "Solar Gold Dragon",
        primaryGlow = Color(0xFFFFC300),
        secondaryGlow = Color(0xFFFF5E3A),
        fireAccent = Color(0xFFFFE066),
        coreBg = Color(0xF2100A03)
    )

    val ALL = listOf(ELECTRIC_BLUE, NEON_PURPLE, EMERALD_JADE, SOLAR_GOLD)

    fun byCode(code: String): DragonPalette =
        ALL.firstOrNull { it.code == code } ?: ELECTRIC_BLUE

    fun resolve(code: String, accentHex: String?): DragonPalette {
        val base = byCode(code)
        val parsed = accentHex?.trim()?.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
            ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
        return if (parsed != null) base.copy(primaryGlow = parsed) else base
    }
}

/**
 * Futuristic glowing Dragon-bordered floating container inspired by the user's
 * electric-blue dragon reference image: obsidian core, glowing multi-layer energy frame,
 * stylized scale chevrons, dragon horn crest & fire accent, and inner corner brackets.
 */
@Composable
fun DragonFrameBox(
    palette: DragonPalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    showDragonCrest: Boolean = true,
    showInnerBrackets: Boolean = true,
    contentPadding: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "dragonPulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )
    val arcPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arcPhase"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = 22.dp,
                shape = shape,
                ambientColor = palette.primaryGlow.copy(alpha = 0.7f),
                spotColor = palette.secondaryGlow.copy(alpha = 0.85f)
            )
            .clip(shape)
            .background(palette.coreBg)
    ) {
        // Glowing animated dragon border, scale ridges & fire breath aura
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val r = cornerRadius.toPx()

            // Outer smoky radial corner glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.secondaryGlow.copy(alpha = 0.24f * glowAlpha), Color.Transparent),
                    center = Offset(w * 0.1f, h * 0.2f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.1f, h * 0.2f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primaryGlow.copy(alpha = 0.22f * glowAlpha), Color.Transparent),
                    center = Offset(w * 0.9f, h * 0.85f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.9f, h * 0.85f)
            )

            // Subtle fiery glow at top-right if crest enabled
            if (showDragonCrest) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.fireAccent.copy(alpha = 0.34f * glowAlpha),
                            Color(0xFFFF4500).copy(alpha = 0.12f * glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.80f, 18.dp.toPx()),
                        radius = 76.dp.toPx()
                    ),
                    radius = 76.dp.toPx(),
                    center = Offset(w * 0.80f, 18.dp.toPx())
                )
            }

            // Outer thick electric aura stroke
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(
                        palette.primaryGlow.copy(alpha = 0.45f * glowAlpha),
                        palette.secondaryGlow.copy(alpha = 0.55f * glowAlpha),
                        palette.primaryGlow.copy(alpha = 0.45f * glowAlpha)
                    )
                ),
                topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                size = Size(w - 6.dp.toPx(), h - 6.dp.toPx()),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 7.dp.toPx())
            )

            // Crisp razor inner electric border
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(palette.primaryGlow, Color.White.copy(alpha = 0.85f), palette.secondaryGlow, palette.primaryGlow)
                ),
                topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                size = Size(w - 6.dp.toPx(), h - 6.dp.toPx()),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 2.dp.toPx())
            )

            // Dragon scale chevron ridges along left & right edges
            val scaleStep = 18.dp.toPx()
            val scaleDepth = 5.dp.toPx()
            var yPos = r + 6.dp.toPx()
            while (yPos < h - r - 6.dp.toPx()) {
                val leftScale = Path().apply {
                    moveTo(2.dp.toPx(), yPos - 6.dp.toPx())
                    lineTo(2.dp.toPx() + scaleDepth, yPos)
                    lineTo(2.dp.toPx(), yPos + 6.dp.toPx())
                }
                val rightScale = Path().apply {
                    moveTo(w - 2.dp.toPx(), yPos - 6.dp.toPx())
                    lineTo(w - 2.dp.toPx() - scaleDepth, yPos)
                    lineTo(w - 2.dp.toPx(), yPos + 6.dp.toPx())
                }
                drawPath(leftScale, palette.primaryGlow.copy(alpha = 0.7f * glowAlpha), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(rightScale, palette.primaryGlow.copy(alpha = 0.7f * glowAlpha), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                yPos += scaleStep
            }

            // Stylized glowing Dragon Horn & Fire Breath accent along top border
            if (showDragonCrest) {
                val crest = Path().apply {
                    moveTo(w * 0.28f, 4.dp.toPx())
                    lineTo(w * 0.36f, 0f)
                    lineTo(w * 0.44f, 6.dp.toPx())
                    lineTo(w * 0.50f, 1.dp.toPx())
                    lineTo(w * 0.56f, 6.dp.toPx())
                    lineTo(w * 0.64f, 0f)
                    lineTo(w * 0.72f, 4.dp.toPx())
                }
                drawPath(
                    path = crest,
                    color = palette.primaryGlow.copy(alpha = 0.9f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Animated fiery breath streak near top-right dragon crest
                val flameReach = 0.78f + (0.14f * arcPhase)
                val fireLine = Path().apply {
                    moveTo(w * 0.66f, 5.dp.toPx())
                    quadraticTo(
                        w * (0.72f + 0.05f * arcPhase),
                        2.dp.toPx() + (5.dp.toPx() * glowAlpha),
                        w * flameReach,
                        5.dp.toPx()
                    )
                }
                drawPath(
                    path = fireLine,
                    brush = Brush.horizontalGradient(
                        listOf(palette.primaryGlow, palette.fireAccent, Color(0xFFFF3D00), Color.Transparent)
                    ),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Crackling electric lightning bolt along top-left dragon spine
                val bolt = Path().apply {
                    val startX = w * (0.10f + 0.04f * arcPhase)
                    moveTo(startX, 5.dp.toPx())
                    lineTo(startX + 14.dp.toPx(), 1.dp.toPx())
                    lineTo(startX + 20.dp.toPx(), 9.dp.toPx())
                    lineTo(startX + 34.dp.toPx(), 3.dp.toPx())
                    lineTo(startX + 42.dp.toPx(), 7.dp.toPx())
                }
                drawPath(
                    path = bolt,
                    color = Color.White.copy(alpha = 0.68f * glowAlpha),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Floating electric & fire energy sparks along perimeter
                for (i in 0..5) {
                    val angle = (arcPhase * 2f * PI.toFloat()) + i * 1.05f
                    val sparkX = if (i % 2 == 0) w * (0.08f + i * 0.16f) else w * (0.12f + i * 0.14f)
                    val sparkY = if (i < 3) 8.dp.toPx() + sin(angle) * 4.dp.toPx() else h - 8.dp.toPx() + cos(angle) * 4.dp.toPx()
                    drawCircle(
                        color = if (i % 2 == 0) palette.primaryGlow.copy(alpha = 0.85f * glowAlpha)
                        else palette.fireAccent.copy(alpha = 0.78f * glowAlpha),
                        radius = (2.2f + (i % 2) * 1.2f).dp.toPx(),
                        center = Offset(sparkX.coerceIn(6f, w - 6f), sparkY.coerceIn(4f, h - 4f))
                    )
                }
            }

            // Inner futuristic corner brackets matching reference image
            if (showInnerBrackets) {
                val pad = 12.dp.toPx()
                val len = 18.dp.toPx()
                val bracketColor = palette.primaryGlow.copy(alpha = 0.85f)
                val sw = 2.dp.toPx()
                // Top-left
                drawLine(bracketColor, Offset(pad, pad), Offset(pad + len, pad), sw, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + len), sw, cap = StrokeCap.Round)
                // Top-right
                drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad - len, pad), sw, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + len), sw, cap = StrokeCap.Round)
                // Bottom-left
                drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + len, h - pad), sw, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(pad, h - pad), Offset(pad, h - pad - len), sw, cap = StrokeCap.Round)
                // Bottom-right
                drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), sw, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), sw, cap = StrokeCap.Round)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Compact stylized dragon-head flame vector emblem used inside mini floating bubbles and headers.
 */
@Composable
fun DragonCrestIcon(
    palette: DragonPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.radialGradient(
                    listOf(palette.secondaryGlow.copy(alpha = 0.55f), palette.coreBg)
                )
            )
            .border(1.5.dp, palette.primaryGlow, RoundedCornerShape(50))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            val head = Path().apply {
                moveTo(w * 0.14f, h * 0.72f)
                lineTo(w * 0.25f, h * 0.28f)
                lineTo(w * 0.42f, h * 0.12f)
                lineTo(w * 0.48f, h * 0.30f)
                lineTo(w * 0.68f, h * 0.22f)
                lineTo(w * 0.60f, h * 0.42f)
                lineTo(w * 0.88f, h * 0.48f)
                lineTo(w * 0.62f, h * 0.66f)
                lineTo(w * 0.72f, h * 0.84f)
                lineTo(w * 0.42f, h * 0.76f)
                close()
            }
            drawPath(
                path = head,
                brush = Brush.linearGradient(listOf(palette.primaryGlow, palette.secondaryGlow))
            )
            // Glowing eye
            drawCircle(
                color = Color.White,
                radius = w * 0.065f,
                center = Offset(w * 0.55f, h * 0.42f)
            )
            // Fire spark at mouth
            drawCircle(
                color = palette.fireAccent,
                radius = w * 0.09f,
                center = Offset(w * 0.86f, h * 0.54f)
            )
        }
    }
}

/**
 * Admin-configurable logo emblem supporting DRAGON, BOLT, SHIELD, and CROWN styles.
 */
@Composable
fun CustomPanelLogo(
    logoStyle: String,
    palette: DragonPalette,
    modifier: Modifier = Modifier
) {
    if (logoStyle.uppercase() == "DRAGON") {
        DragonCrestIcon(palette = palette, modifier = modifier)
        return
    }
    val icon = when (logoStyle.uppercase()) {
        "BOLT" -> Icons.Filled.Bolt
        "SHIELD" -> Icons.Filled.Shield
        else -> Icons.Filled.WorkspacePremium
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.radialGradient(
                    listOf(palette.secondaryGlow.copy(alpha = 0.6f), palette.coreBg)
                )
            )
            .border(1.5.dp, palette.primaryGlow, RoundedCornerShape(50)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Panel logo emblem",
            tint = palette.primaryGlow,
            modifier = Modifier.fillMaxSize(0.58f)
        )
    }
}
