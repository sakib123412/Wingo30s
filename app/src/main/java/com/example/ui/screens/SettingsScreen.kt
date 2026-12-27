package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.components.CyberText
import com.example.ui.components.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun SettingsScreen(
    state: WingoUiState,
    userEmail: String?,
    onToggleTheme: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onResetSimulation: (Double) -> Unit,
    onLockApp: () -> Unit,
    onOptionalGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val cfg = state.config
    val isBn = cfg.language != "en"
    var showResetDialog by remember { mutableStateOf(false) }
    var startingBalInput by remember { mutableStateOf(cfg.startingBalance.toLong().toString()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (isBn) "সেটিংস" else "SETTINGS",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Security & Optional Cloud Sync Card
        item {
            GlassCard {
                CyberText(
                    text = if (isBn) "নিরাপত্তা ও ক্লাউড সিঙ্ক" else "SECURITY & CLOUD SYNC",
                    isBengali = isBn,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ext.subtleText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (userEmail != null) Icons.Filled.CloudDone else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (userEmail != null) ext.neonGreen else ext.neonBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = userEmail ?: if (isBn) "লোকাল পাসওয়ার্ড মোড (সুরক্ষিত)" else "Local Passcode Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onLockApp,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.neonPurple.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lock_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = ext.neonPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CyberText(
                        text = if (isBn) "অ্যাপ লক করুন" else "Lock App",
                        isBengali = isBn,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ext.neonPurple
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (userEmail == null) {
                    OutlinedButton(
                        onClick = onOptionalGoogleSignIn,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.neonBlue.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("optional_google_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            tint = ext.neonBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CyberText(
                            text = if (isBn) "Google দিয়ে ক্লাউড সিঙ্ক (ঐচ্ছিক)" else "Sync with Google (Optional)",
                            isBengali = isBn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.neonBlue
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.neonRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = ext.neonRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "ক্লাউড সাইন আউট" else "Sign Out Cloud Sync",
                            color = ext.neonRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Appearance, Sound & Language
        item {
            GlassCard {
                SettingToggleRow(
                    icon = Icons.Filled.DarkMode,
                    tint = ext.neonPurple,
                    title = if (isBn) "ডার্ক থিম" else "Dark Theme",
                    subtitle = if (isBn) "সাইবার-ব্ল্যাক নিয়ন ইন্টারফেস" else "Cyber-obsidian neon interface",
                    checked = cfg.darkTheme,
                    isBn = isBn,
                    onCheckedChange = onToggleTheme
                )
                Spacer(modifier = Modifier.height(12.dp))
                SettingToggleRow(
                    icon = Icons.Filled.VolumeUp,
                    tint = ext.neonBlue,
                    title = if (isBn) "সাউন্ড ইফেক্ট" else "Sound Effects",
                    subtitle = if (isBn) "জয়/লস এবং টিক সাউন্ড" else "Win/loss & click tones",
                    checked = cfg.soundEnabled,
                    isBn = isBn,
                    onCheckedChange = onToggleSound
                )
                Spacer(modifier = Modifier.height(12.dp))
                SettingToggleRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    tint = ext.neonGreen,
                    title = if (isBn) "AI ভয়েস (কথা বলা)" else "AI Voice Announcer",
                    subtitle = if (isBn) "সব সিগন্যাল, বেট, জয়/লস ও চ্যাট পড়ে শোনাবে" else "Speaks signals, bets, WIN/LOSS & replies aloud",
                    checked = state.voiceEnabled,
                    isBn = isBn,
                    onCheckedChange = onToggleVoice
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = ext.neonGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        CyberText(
                            text = if (isBn) "AI ভাষা" else "AI Language",
                            isBengali = isBn,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSelectLanguage("bn") },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isBn) ext.neonGreen else ext.glassBorder)
                        ) {
                            Text("বাংলা", fontSize = 12.sp, color = if (isBn) ext.neonGreen else ext.subtleText)
                        }
                        OutlinedButton(
                            onClick = { onSelectLanguage("en") },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (!isBn) ext.neonBlue else ext.glassBorder)
                        ) {
                            Text("EN", fontFamily = MonoFontFamily, fontSize = 12.sp, color = if (!isBn) ext.neonBlue else ext.subtleText)
                        }
                    }
                }
            }
        }

        // Simulation Parameters Summary & Reset
        item {
            GlassCard {
                CyberText(
                    text = if (isBn) "সিমুলেশন সারাংশ" else "SIMULATION PARAMETERS",
                    isBengali = isBn,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ext.subtleText
                )
                Spacer(modifier = Modifier.height(8.dp))
                ParamLine(if (isBn) "প্রাথমিক বেট" else "Initial Bet", SimulationEngine.formatBdt(cfg.initialBet), isBn)
                ParamLine(if (isBn) "সর্বোচ্চ স্টেপ" else "Max Steps", "${cfg.maxSteps}", isBn)
                ParamLine(if (isBn) "মাল্টিপ্লায়ার" else "Multiplier", "${cfg.multiplier}x", isBn)
                ParamLine(if (isBn) "সর্বোচ্চ বেট ক্যাপ" else "Max Bet Cap", SimulationEngine.formatBdt(cfg.maxBetLimit), isBn)
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { showResetDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.neonRed.copy(alpha = 0.2f),
                        contentColor = ext.neonRed
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_simulation_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CyberText(
                        text = if (isBn) "সিমুলেশন রিসেট করুন" else "Reset Simulation",
                        isBengali = isBn,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ext.neonRed
                    )
                }
            }
        }

        // Responsible-Use & Safety Card
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = ext.neonAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CyberText(
                        text = if (isBn) "দায়িত্বশীল ব্যবহার ও সতর্কতা" else "Responsible Use Notice",
                        isBengali = isBn,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ext.neonAmber
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                CyberText(
                    text = if (isBn) {
                        "এই অ্যাপটি শুধুমাত্র ভার্চুয়াল ব্যালেন্স দিয়ে সিমুলেশন ও এআই বিশ্লেষণ অনুশীলনের জন্য তৈরি। কোনো আসল টাকা ব্যবহার করা হয় না, কোনো প্ল্যাটফর্মের পাসওয়ার্ড চাওয়া হয় না এবং কোনো সিগন্যাল ১০০% নিশ্চিত নয়।"
                    } else {
                        "This app operates exclusively with a virtual balance for simulation and AI analysis education. No real-money bets are placed, no third-party passwords are collected, and no signal is guaranteed."
                    },
                    isBengali = isBn,
                    fontSize = 12.sp,
                    color = ext.subtleText
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                CyberText(
                    text = if (isBn) "সিমুলেশন রিসেট করবেন?" else "Reset Simulation?",
                    isBengali = isBn,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberText(
                        text = if (isBn) {
                            "সমস্ত সিমুলেটেড হিস্ট্রি মুছে যাবে এবং ভার্চুয়াল ব্যালেন্স নতুন করে সেট হবে।"
                        } else {
                            "All simulated round history will be cleared and your virtual balance reset."
                        },
                        isBengali = isBn,
                        fontSize = 13.sp,
                        color = ext.subtleText
                    )
                    OutlinedTextField(
                        value = startingBalInput,
                        onValueChange = { if (it.matches(Regex("^\\d{0,7}$"))) startingBalInput = it },
                        label = { Text(if (isBn) "নতুন ভার্চুয়াল ব্যালেন্স (BDT)" else "Starting Virtual Balance (BDT)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bal = startingBalInput.toDoubleOrNull()?.coerceIn(10.0, 10_000_000.0) ?: 1000.0
                        onResetSimulation(bal)
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.neonRed, contentColor = Color.White)
                ) {
                    Text(if (isBn) "রিসেট করুন" else "Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    isBn: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                CyberText(text = title, isBengali = isBn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                CyberText(text = subtitle, isBengali = isBn, fontSize = 11.sp, color = WingoTheme.colors.subtleText)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ParamLine(label: String, value: String, isBn: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CyberText(text = label, isBengali = isBn, fontSize = 12.sp, color = WingoTheme.colors.subtleText)
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
