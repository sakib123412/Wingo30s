package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SimRound
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.components.CyberText
import com.example.ui.components.EquitySparklineChart
import com.example.ui.components.GlassCard
import com.example.ui.components.SimulationNoticeChip
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun HistoryScreen(
    state: WingoUiState,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val cfg = state.config
    val isBn = cfg.language != "en"
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(state.rounds, selectedFilter) {
        when (selectedFilter) {
            "WIN" -> state.rounds.filter { it.outcome == "WIN" }
            "LOSS" -> state.rounds.filter { it.outcome == "LOSS" }
            "BIG" -> state.rounds.filter { it.resultLabel == "BIG" }
            "SMALL" -> state.rounds.filter { it.resultLabel == "SMALL" }
            else -> state.rounds
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "সিমুলেশন হিস্ট্রি" else "HISTORY",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                SimulationNoticeChip(isBengali = isBn)
            }
        }

        // Balance curve summary
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        CyberText(
                            text = if (isBn) "মোট রেকর্ড" else "RECORDS",
                            isBengali = isBn,
                            fontSize = 11.sp,
                            color = ext.subtleText
                        )
                        Text(
                            text = "${state.rounds.size}",
                            fontFamily = MonoFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.neonBlue
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        CyberText(
                            text = if (isBn) "বর্তমান ব্যালেন্স" else "BALANCE",
                            isBengali = isBn,
                            fontSize = 11.sp,
                            color = ext.subtleText
                        )
                        Text(
                            text = SimulationEngine.formatBdt(cfg.virtualBalance),
                            fontFamily = MonoFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cfg.netProfitLoss >= 0) ext.winColor else ext.lossColor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val chronBalances = listOf(cfg.startingBalance) +
                    state.rounds.take(30).reversed().map { it.balanceAfter }
                EquitySparklineChart(
                    balances = chronBalances,
                    startingBalance = cfg.startingBalance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "WIN", "LOSS", "BIG", "SMALL").forEach { chip ->
                    val selected = selectedFilter == chip
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = chip },
                        label = {
                            Text(
                                text = chip,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.neonPurple.copy(alpha = 0.24f),
                            selectedLabelColor = ext.neonPurple
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = ext.subtleText,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CyberText(
                            text = if (isBn) {
                                "কোনো সিমুলেটেড রাউন্ড পাওয়া যায়নি। ড্যাশবোর্ড থেকে AUTO BET বা ১টি রাউন্ড সিমুলেট করুন।"
                            } else {
                                "No simulated rounds yet. Start Auto Bet or simulate a round from the Dashboard."
                            },
                            isBengali = isBn,
                            fontSize = 13.sp,
                            color = ext.subtleText
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.roundId } }) { round ->
                HistoryRoundCard(round = round, isBn = isBn)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HistoryRoundCard(round: SimRound, isBn: Boolean) {
    val ext = WingoTheme.colors
    val won = round.outcome == "WIN"
    val outcomeColor = if (won) ext.winColor else ext.lossColor
    val signalColor = if (round.signal == "BIG") ext.bigColor else ext.smallColor

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, outcomeColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = round.roundId,
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "STEP ${round.stepNumber} • ${round.mode} • ${round.dataSource}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = ext.subtleText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = outcomeColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, outcomeColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${round.outcome} ${if (won) "+" else ""}${SimulationEngine.formatBdt(round.profitDelta)}",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = outcomeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DetailMetric(
                    label = if (isBn) "সিগন্যাল" else "SIGNAL",
                    value = "${round.signal} (${round.confidence}%)",
                    color = signalColor
                )
                DetailMetric(
                    label = if (isBn) "ফলাফল" else "RESULT",
                    value = "${round.resultLabel} (${round.resultNumber})",
                    color = MaterialTheme.colorScheme.onSurface
                )
                DetailMetric(
                    label = if (isBn) "বেট" else "BET",
                    value = SimulationEngine.formatBdt(round.betAmount),
                    color = ext.neonBlue
                )
                DetailMetric(
                    label = if (isBn) "পরবর্তী ব্যালেন্স" else "BAL. AFTER",
                    value = String.format(java.util.Locale.US, "%.1f", round.balanceAfter),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DetailMetric(label: String, value: String, color: Color) {
    Column {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            fontSize = 9.sp,
            color = WingoTheme.colors.subtleText
        )
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
