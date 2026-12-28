package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlatformInfo
import com.example.domain.AppPage
import com.example.domain.AutoBotPhase
import com.example.domain.BotStatus
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.components.ConfidenceGaugeArc
import com.example.ui.components.CyberText
import com.example.ui.components.EquitySparklineChart
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.SimulationNoticeChip
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme
import java.util.Locale

@Composable
fun DashboardScreen(
    state: WingoUiState,
    onStartAutoBet: () -> Unit,
    onPauseAutoBet: () -> Unit,
    onResumeAutoBet: () -> Unit,
    onStopAutoBet: () -> Unit,
    onSimulateSingleRound: () -> Unit,
    onAskGeminiAnalysis: () -> Unit,
    onSelectPlatform: (String) -> Unit,
    onOpenChat: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val cfg = state.config
    val isBn = cfg.language != "en"
    val context = LocalContext.current
    val currentBetAmount = SimulationEngine.getBetAmountForStep(cfg, cfg.currentStep.toInt())
    val isBig = state.prediction.signal == "BIG"
    val signalColor = if (isBig) ext.bigColor else ext.smallColor
    val isProfitable = cfg.netProfitLoss >= 0.0

    val backdropPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_backdrop_1798347904300)
    } else null
    val avatarPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_bot_avatar_1798347903014)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ext.neonPurple, ext.neonBlue)))
                            .padding(2.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_ai_bot_avatar_1798347903014,
                            contentDescription = "Wingo AI Bot avatar",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "WINGO AI BOT",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotColor = when (state.botStatus) {
                                BotStatus.RUNNING -> ext.neonGreen
                                BotStatus.PAUSED -> ext.neonAmber
                                BotStatus.ANALYZING -> ext.neonBlue
                                else -> ext.subtleText
                            }
                            PulsingStatusDot(
                                color = dotColor,
                                isActive = state.botStatus == BotStatus.RUNNING || state.isAiAnalyzingSignal
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (state.botStatus) {
                                    BotStatus.RUNNING -> if (isBn) "অটো সিমুলেশন চালু" else "AUTO RUNNING"
                                    BotStatus.PAUSED -> if (isBn) "বিরতিতে" else "PAUSED"
                                    BotStatus.STOPPED -> if (isBn) "বন্ধ" else "STOPPED"
                                    else -> if (isBn) "প্রস্তুত • 30S" else "READY • 30S"
                                },
                                fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                                fontSize = 11.sp,
                                color = dotColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Language quick chip (min 48dp touch target)
                Surface(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(50),
                    color = ext.glassSurfaceStrong,
                    border = BorderStroke(1.dp, ext.glassBorder),
                    modifier = Modifier.testTag("toggle_lang_chip")
                ) {
                    Text(
                        text = if (isBn) "বাং / EN" else "EN / বাং",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ext.neonBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Simulation notice pill (uses admin-configured Bengali notice when customized)
        item {
            SimulationNoticeChip(isBengali = isBn)
            val customBanner = state.adminConfig.noticeBannerBn.trim()
            if (isBn && customBanner.isNotEmpty() &&
                customBanner != "সতর্কতা: এটি শুধুমাত্র ভার্চুয়াল সিমুলেশন — নিশ্চিত ফলাফল নয়।"
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.neonAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ext.neonAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CyberText(
                        text = customBanner,
                        isBengali = true,
                        fontSize = 11.sp,
                        color = ext.neonAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Hero Virtual Balance Card with Backdrop + Equity Sparkline
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(ext.neonPurple.copy(alpha = 0.65f), ext.neonBlue.copy(alpha = 0.45f))
                        ),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_backdrop_1798347904300,
                    contentDescription = "Hero virtual wallet backdrop",
                    placeholder = backdropPreview,
                    error = backdropPreview,
                    contentScale = ContentScale.Crop,
                    alpha = if (ext.isDark) 0.65f else 0.14f,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (ext.isDark) Color(0x99070A16)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        )
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CyberText(
                            text = if (isBn) "ভার্চুয়াল ব্যালেন্স (ডেমো)" else "VIRTUAL BALANCE (DEMO)",
                            isBengali = isBn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.subtleText
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.neonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ext.neonPurple.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = state.actualRemainingSeconds?.let { "00:${it.toString().padStart(2, '0')}" } ?: "--:--",
                                fontFamily = MonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.actualRemainingSeconds != null) ext.neonBlue else ext.neonAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = SimulationEngine.formatBdt(cfg.virtualBalance),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = MonoFontFamily
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isProfitable) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                                contentDescription = null,
                                tint = if (isProfitable) ext.winColor else ext.lossColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${if (isProfitable) "+" else ""}${SimulationEngine.formatBdt(cfg.netProfitLoss)}",
                                fontFamily = MonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfitable) ext.winColor else ext.lossColor
                            )
                        }
                        Text(
                            text = state.livePeriodId.ifBlank { state.currentRoundId.ifBlank { "DATA ERR" } },
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = if (state.livePeriodId.isNotBlank()) ext.subtleText else ext.neonAmber
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { ((state.actualRemainingSeconds ?: 0) / 30f).coerceIn(0f, 1f) },
                        color = if (state.actualRemainingSeconds != null) ext.neonBlue else ext.neonAmber,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    if (state.rounds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val chronBalances = listOf(cfg.startingBalance) +
                            state.rounds.take(20).reversed().map { it.balanceAfter }
                        EquitySparklineChart(
                            balances = chronBalances,
                            startingBalance = cfg.startingBalance,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        )
                    }
                }
            }
        }

        // Last Round Result Toast Banner
        item {
            AnimatedVisibility(visible = state.lastRoundBanner != null) {
                val last = state.lastRoundBanner
                if (last != null) {
                    val won = last.outcome == "WIN"
                    val accent = if (won) ext.winColor else ext.lossColor
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (won) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${last.roundId} • ${last.resultLabel} (${last.resultNumber})",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${last.outcome} ${if (won) "+" else ""}${SimulationEngine.formatBdt(last.profitDelta)}",
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // AI BIG / SMALL Signal Analysis Card
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(
                    listOf(signalColor.copy(alpha = 0.65f), ext.neonPurple.copy(alpha = 0.45f))
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ext.neonPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            CyberText(
                                text = when (state.prediction.originSystem) {
                                    "SYSTEM_1" -> if (isBn) "সিস্টেম ১ • হিস্ট্রি (${state.system1Offset}P)" else state.prediction.originLabel
                                    "SYSTEM_2" -> if (isBn) "সিস্টেম ২ • এক্সটার্নাল সোর্স" else state.prediction.originLabel
                                    "NONE" -> if (isBn) "সিগন্যাল বন্ধ (OFF)" else "SIGNALS STOPPED"
                                    else -> if (state.prediction.isGeminiBacked) {
                                        if (isBn) "Gemini AI সিগন্যাল (সিমুলেটেড)" else "Gemini AI Signal (Simulated)"
                                    } else {
                                        if (isBn) "এআই প্যাটার্ন সিগন্যাল (সিমুলেটেড)" else "AI Pattern Signal (Simulated)"
                                    }
                                },
                                isBengali = isBn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.prediction.originSystem == "SYSTEM_2") ext.neonGreen else ext.neonPurple
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = signalColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.5.dp, signalColor)
                            ) {
                                Text(
                                    text = state.prediction.signal,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = signalColor,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                CyberText(
                                    text = if (isBn) "পরবর্তী ধাপ #${cfg.currentStep}" else "Next Step #${cfg.currentStep}",
                                    isBengali = isBn,
                                    fontSize = 11.sp,
                                    color = ext.subtleText
                                )
                                Text(
                                    text = SimulationEngine.formatBdt(currentBetAmount),
                                    fontFamily = MonoFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    ConfidenceGaugeArc(
                        confidence = state.prediction.confidence,
                        accentColor = signalColor
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Continuous Bengali status ticker
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulsingStatusDot(color = ext.neonBlue, isActive = true, size = 8.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        CyberText(
                            text = if (isBn) state.statusTickerBn else state.statusTickerEn,
                            isBengali = isBn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ext.neonBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CyberText(
                    text = if (isBn) state.prediction.reasonBn else state.prediction.reasonEn,
                    isBengali = isBn,
                    fontSize = 12.sp,
                    color = ext.subtleText
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAskGeminiAnalysis,
                        enabled = !state.isAiAnalyzingSignal,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.neonPurple.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("gemini_analyze_button")
                    ) {
                        if (state.isAiAnalyzingSignal) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = ext.neonPurple,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ext.neonPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "AI বিশ্লেষণ" else "AI Analyze",
                            fontFamily = if (isBn) BengaliFontFamily else MaterialTheme.typography.labelLarge.fontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.neonPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenChat,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.neonBlue.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_ai_chat_button")
                    ) {
                        CyberText(
                            text = if (isBn) "AI চ্যাটবট খুলুন" else "Ask AI Chat",
                            isBengali = isBn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.neonBlue,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // AUTO BET Control Deck
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyberText(
                        text = if (isBn) "অটো বেট সিমুলেশন কন্ট্রোল" else "AUTO BET SIMULATION",
                        isBengali = isBn,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onSimulateSingleRound,
                        modifier = Modifier.testTag("simulate_single_round_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Simulate 1 round now",
                            tint = ext.neonGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (state.botStatus) {
                        BotStatus.RUNNING -> {
                            GlowingGradientButton(
                                text = if (isBn) "PAUSE BOT (বিরতি)" else "PAUSE BOT",
                                onClick = onPauseAutoBet,
                                testTag = "auto_bet_pause_button",
                                colors = listOf(ext.neonAmber, Color(0xFFFF8C42)),
                                modifier = Modifier.weight(1.15f),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = null,
                                        tint = Color(0xFF04060D),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                        }
                        BotStatus.PAUSED -> {
                            GlowingGradientButton(
                                text = if (isBn) "RESUME BOT (চালু)" else "RESUME BOT",
                                onClick = onResumeAutoBet,
                                testTag = "auto_bet_resume_button",
                                colors = listOf(ext.neonBlue, ext.neonGreen),
                                modifier = Modifier.weight(1.25f),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color(0xFF04060D),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                        }
                        else -> {
                            GlowingGradientButton(
                                text = if (isBn) "START BOT (চালু)" else "START BOT",
                                onClick = onStartAutoBet,
                                testTag = "auto_bet_start_button",
                                colors = listOf(ext.neonGreen, ext.neonBlue),
                                modifier = Modifier.weight(1.35f),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color(0xFF04060D),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onStopAutoBet,
                        enabled = state.botStatus == BotStatus.RUNNING || state.botStatus == BotStatus.PAUSED,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.botStatus == BotStatus.RUNNING || state.botStatus == BotStatus.PAUSED) {
                                ext.neonRed
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("auto_bet_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop bot simulation",
                            tint = ext.neonRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "STOP BOT",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.neonRed,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onSimulateSingleRound,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.neonBlue.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_one_round_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = ext.neonBlue,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    CyberText(
                        text = if (isBn) "১টি রাউন্ড সিমুলেট করুন (তাৎক্ষণিক)" else "Simulate 1 Round Now",
                        isBengali = isBn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.neonBlue
                    )
                }
            }
        }

        // AUTO BOT ENGINE & EVENT LOG Card
        item {
            val phaseColor = when (state.autoBotPhase) {
                AutoBotPhase.EXECUTING_VIRTUAL_BET, AutoBotPhase.WAITING_RESULT, AutoBotPhase.UPDATING_STATE -> ext.neonGreen
                AutoBotPhase.ERROR_UNAVAILABLE, AutoBotPhase.SUSPENDED_BACKGROUND -> ext.neonRed
                AutoBotPhase.WAITING_FOR_SIGNAL, AutoBotPhase.CONNECTING_SIGNAL, AutoBotPhase.INITIALIZING -> ext.neonBlue
                else -> ext.neonAmber
            }
            GlassCard(
                modifier = Modifier.testTag("engine_event_log_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyberText(
                        text = if (isBn) "অটো বট ইঞ্জিন ও ইভেন্ট লগ" else "AUTO BOT ENGINE & EVENT LOG",
                        isBengali = isBn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = phaseColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = state.autoBotPhase.name,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = phaseColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PAGE: ${state.activePage.labelEn.uppercase()}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.activePage == AppPage.WINGO_SIMULATOR) ext.neonGreen else ext.neonBlue
                    )
                    Text(
                        text = "ACTIVE BET: ${if (state.activeVirtualBetAmount > 0.0) SimulationEngine.formatBdt(state.activeVirtualBetAmount) else "—"}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.activeVirtualBetAmount > 0.0) ext.neonGreen else ext.subtleText
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "LAST RESULT: ${state.lastSimulationResultSummary}",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                )

                if (!state.backgroundSuspendedNotice.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.neonAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ext.neonAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.backgroundSuspendedNotice,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = ext.neonAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Internal simulator only — external website game data is not accessed.",
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = ext.subtleText
                )

                if (state.engineEventLog.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            state.engineEventLog.take(6).forEach { entry ->
                                Text(
                                    text = entry,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2x3 KPI Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard(
                        label = if (isBn) "মোট বেট" else "TOTAL BETS",
                        value = cfg.totalBets.toString(),
                        accent = ext.neonBlue,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = if (isBn) "মোট জয়" else "WINS",
                        value = cfg.totalWins.toString(),
                        accent = ext.winColor,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = if (isBn) "মোট লস" else "LOSSES",
                        value = cfg.totalLosses.toString(),
                        accent = ext.lossColor,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard(
                        label = if (isBn) "জয়ের হার" else "WIN RATE",
                        value = String.format(Locale.US, "%.1f%%", cfg.winRatePercent),
                        accent = ext.neonPurple,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = if (isBn) "বর্তমান স্টেপ" else "CURRENT STEP",
                        value = "${cfg.currentStep}/${cfg.maxSteps}",
                        accent = ext.neonAmber,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = if (isBn) "নেট লাভ/লস" else "NET P/L",
                        value = "${if (cfg.netProfitLoss >= 0) "+" else ""}${String.format(Locale.US, "%.1f", cfg.netProfitLoss)}",
                        accent = if (cfg.netProfitLoss >= 0) ext.winColor else ext.lossColor,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Supported Platforms (External Links only — no passwords collected)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CyberText(
                    text = if (isBn) "সমর্থিত প্ল্যাটফর্ম (বাহ্যিক লিংক)" else "SUPPORTED PLATFORMS (EXTERNAL LINKS)",
                    isBengali = isBn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = ext.subtleText,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                PlatformInfo.entries.forEach { platform ->
                    val isSelected = cfg.selectedPlatform == platform.code
                    PlatformCard(
                        platform = platform,
                        selected = isSelected,
                        isBn = isBn,
                        onSelect = {
                            onSelectPlatform(platform.code)
                        }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    isBn: Boolean,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp),
        borderBrush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent))
    ) {
        CyberText(
            text = label,
            isBengali = isBn,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = WingoTheme.colors.subtleText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlatformCard(
    platform: PlatformInfo,
    selected: Boolean,
    isBn: Boolean,
    onSelect: () -> Unit
) {
    val ext = WingoTheme.colors
    val accent = if (platform == PlatformInfo.DKWIN) ext.neonPurple else ext.neonGreen
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("platform_card_${platform.code.lowercase()}")
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else ext.glassBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = platform.displayName.take(2),
                        fontFamily = MonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SELECTED",
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                    CyberText(
                        text = if (isBn) platform.subtitleBn else platform.subtitleEn,
                        isBengali = isBn,
                        fontSize = 11.sp,
                        color = ext.subtleText,
                        maxLines = 2
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open ${platform.displayName}",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
