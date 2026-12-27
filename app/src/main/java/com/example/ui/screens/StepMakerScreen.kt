package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserConfig
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.components.CyberText
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun StepMakerScreen(
    state: WingoUiState,
    onSaveConfig: (
        initialBet: Double,
        maxSteps: Long,
        multiplier: Double,
        resetAmount: Double,
        maxBetLimit: Double,
        stopLossLimit: Double,
        takeProfitLimit: Double
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val cfg = state.config
    val isBn = cfg.language != "en"

    var initialBetText by remember { mutableStateOf(cfg.initialBet.toString()) }
    var maxStepsText by remember { mutableStateOf(cfg.maxSteps.toString()) }
    var multiplierText by remember { mutableStateOf(cfg.multiplier.toString()) }
    var resetAmountText by remember { mutableStateOf(cfg.resetAmount.toString()) }
    var maxCapText by remember { mutableStateOf(cfg.maxBetLimit.toString()) }
    var stopLossText by remember { mutableStateOf(cfg.stopLossLimit.toString()) }
    var takeProfitText by remember { mutableStateOf(cfg.takeProfitLimit.toString()) }

    LaunchedEffect(
        cfg.initialBet, cfg.maxSteps, cfg.multiplier,
        cfg.resetAmount, cfg.maxBetLimit, cfg.stopLossLimit, cfg.takeProfitLimit
    ) {
        initialBetText = cleanNum(cfg.initialBet)
        maxStepsText = cfg.maxSteps.toString()
        multiplierText = cleanNum(cfg.multiplier)
        resetAmountText = cleanNum(cfg.resetAmount)
        maxCapText = cleanNum(cfg.maxBetLimit)
        stopLossText = cleanNum(cfg.stopLossLimit)
        takeProfitText = cleanNum(cfg.takeProfitLimit)
    }

    val previewConfig = UserConfig(
        initialBet = initialBetText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: cfg.initialBet,
        maxSteps = maxStepsText.toLongOrNull()?.coerceIn(1L, 20L) ?: cfg.maxSteps,
        multiplier = multiplierText.toDoubleOrNull()?.coerceIn(1.0, 10.0) ?: cfg.multiplier,
        resetAmount = resetAmountText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: cfg.resetAmount,
        maxBetLimit = maxCapText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: cfg.maxBetLimit,
        stopLossLimit = stopLossText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: cfg.stopLossLimit,
        takeProfitLimit = takeProfitText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: cfg.takeProfitLimit
    )
    val previewSequence = SimulationEngine.buildStepSequence(previewConfig)
    val maxStepAmount = previewSequence.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0
    val totalExposure = previewSequence.lastOrNull()?.cumulativeExposure ?: 0.0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = if (isBn) "স্টেপ মেকার" else "STEP MAKER",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                CyberText(
                    text = if (isBn) {
                        "লস হলে পরবর্তী স্টেপে যাবে, জিতলে স্টেপ ১-এ রিসেট হবে। সর্বোচ্চ স্টেপ পূর্ণ হলে সিমুলেশন থামবে।"
                    } else {
                        "On simulated loss advance to next step; on win reset to Step 1. Stops at max configured step."
                    },
                    isBengali = isBn,
                    fontSize = 12.sp,
                    color = ext.subtleText
                )
            }
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NumericField(
                        label = if (isBn) "প্রাথমিক বেট (BDT)" else "Initial Bet",
                        value = initialBetText,
                        onValueChange = { initialBetText = it },
                        modifier = Modifier.weight(1f)
                    )
                    NumericField(
                        label = if (isBn) "সর্বোচ্চ স্টেপ" else "Max Steps (1-20)",
                        value = maxStepsText,
                        onValueChange = { maxStepsText = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NumericField(
                        label = if (isBn) "মাল্টিপ্লায়ার (x)" else "Multiplier (x)",
                        value = multiplierText,
                        onValueChange = { multiplierText = it },
                        modifier = Modifier.weight(1f)
                    )
                    NumericField(
                        label = if (isBn) "উইন রিসেট (BDT)" else "Reset on Win",
                        value = resetAmountText,
                        onValueChange = { resetAmountText = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                NumericField(
                    label = if (isBn) "সর্বোচ্চ ভার্চুয়াল বেট সীমা (BDT)" else "Max Single Bet Cap (BDT)",
                    value = maxCapText,
                    onValueChange = { maxCapText = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NumericField(
                        label = if (isBn) "স্টপ লস (0=বন্ধ)" else "Stop Loss (0=off)",
                        value = stopLossText,
                        onValueChange = { stopLossText = it },
                        modifier = Modifier.weight(1f)
                    )
                    NumericField(
                        label = if (isBn) "টেক প্রফিট (0=বন্ধ)" else "Take Profit (0=off)",
                        value = takeProfitText,
                        onValueChange = { takeProfitText = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlowingGradientButton(
                    text = if (isBn) "কনফিগারেশন সংরক্ষণ করুন" else "Save Step Plan",
                    onClick = {
                        onSaveConfig(
                            previewConfig.initialBet,
                            previewConfig.maxSteps,
                            previewConfig.multiplier,
                            previewConfig.resetAmount,
                            previewConfig.maxBetLimit,
                            previewConfig.stopLossLimit,
                            previewConfig.takeProfitLimit
                        )
                    },
                    testTag = "save_step_config_button",
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            tint = Color(0xFF04060D)
                        )
                    }
                )
            }
        }

        // Risk Exposure Summary
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(
                    listOf(ext.neonAmber.copy(alpha = 0.55f), ext.neonPurple.copy(alpha = 0.35f))
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        CyberText(
                            text = if (isBn) "মোট ঝুঁকি (সকল স্টেপ লস হলে)" else "TOTAL EXPOSURE (FULL STREAK)",
                            isBengali = isBn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.subtleText
                        )
                        Text(
                            text = SimulationEngine.formatBdt(totalExposure),
                            fontFamily = MonoFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.neonAmber
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.neonPurple.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${previewConfig.maxSteps} STEPS",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.neonPurple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Generated Step Sequence Table
        items(previewSequence, key = { it.stepNumber }) { item ->
            val isCurrent = item.stepNumber == cfg.currentStep.toInt()
            val ratio = (item.amount / maxStepAmount).toFloat().coerceIn(0.06f, 1f)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isCurrent) ext.neonPurple.copy(alpha = 0.16f) else ext.glassSurface,
                border = BorderStroke(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = if (isCurrent) ext.neonPurple else ext.glassBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "STEP ${item.stepNumber}",
                                fontFamily = MonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) ext.neonPurple else MaterialTheme.colorScheme.onSurface
                            )
                            if (isCurrent) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "চলমান" else "ACTIVE",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.neonGreen
                                )
                            }
                            if (item.isCapped) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "CAPPED",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    color = ext.neonAmber
                                )
                            }
                        }
                        Text(
                            text = SimulationEngine.formatBdt(item.amount),
                            fontFamily = MonoFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.neonBlue
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ext.neonBlue, ext.neonPurple)
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) {
                            "মোট জমা ঝুঁকি: ${SimulationEngine.formatBdt(item.cumulativeExposure)}"
                        } else {
                            "Cumulative: ${SimulationEngine.formatBdt(item.cumulativeExposure)}"
                        },
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = ext.subtleText
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                onValueChange(input)
            }
        },
        label = { Text(text = label, fontSize = 11.sp, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    )
}

private fun cleanNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
