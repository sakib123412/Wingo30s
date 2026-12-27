package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily

/**
 * Floating Dragon Access-Locked card matching the user's electric-blue dragon reference:
 * Gold Wallet+ emblem, REGISTER FIRST, ACCESS LOCKED, CREATE NEW ACCOUNT,
 * glowing REGISTER >> and obsidian CLOSE pill buttons.
 */
@Composable
fun RegisterFirstDragonCard(
    palette: DragonPalette,
    isBengali: Boolean,
    onCompleteRegistration: (displayName: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRegisterDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }

    DragonFrameBox(
        palette = palette,
        showDragonCrest = true,
        showInnerBrackets = true,
        contentPadding = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .height(270.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Gold Wallet+ Emblem matching reference image
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(14.dp, CircleShape, ambientColor = palette.fireAccent, spotColor = palette.fireAccent),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFD166).copy(alpha = 0.25f), Color(0xFFFF9F1C).copy(alpha = 0.14f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = "Account wallet icon",
                        tint = Color(0xFFFFC83D),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFFFFC83D)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = Color(0xFF0A0A12),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "REGISTER FIRST",
                fontFamily = DisplayFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "ACCESS LOCKED",
                fontFamily = MonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = Color(0xFFFFC83D),
                textAlign = TextAlign.Center
            )

            Text(
                text = "CREATE NEW ACCOUNT",
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.0.sp,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Glossy Side-by-Side Buttons: REGISTER >> and CLOSE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // REGISTER >> glossy electric-blue button
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .shadow(14.dp, RoundedCornerShape(50), ambientColor = palette.primaryGlow, spotColor = palette.secondaryGlow)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.primaryGlow.copy(alpha = 0.9f),
                                    palette.secondaryGlow.copy(alpha = 0.95f),
                                    Color(0xFF0A2463)
                                )
                            )
                        )
                        .testTag("dragon_register_button")
                        .clickable { showRegisterDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "REGISTER »",
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = Color.White
                        )
                    }
                }

                // CLOSE obsidian metallic pill button
                Surface(
                    onClick = onClose,
                    shape = RoundedCornerShape(50),
                    color = Color(0xE60B1122),
                    border = BorderStroke(1.2.dp, palette.primaryGlow.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .testTag("dragon_close_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Dragon panel",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CLOSE",
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        AlertDialog(
            onDismissRequest = { showRegisterDialog = false },
            title = {
                Text(
                    text = if (isBengali) "নতুন সিমুলেশন অ্যাকাউন্ট" else "Create Simulation Profile",
                    fontFamily = if (isBengali) BengaliFontFamily else DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBengali) {
                            "অ্যাপের ভার্চুয়াল সিমুলেশন ও AI বট আনলক করতে একটি নাম লিখুন। এখানে কোনো প্ল্যাটফর্ম পাসওয়ার্ড চাওয়া হয় না।"
                        } else {
                            "Enter a nickname to unlock virtual simulation & AI features. No external platform password is collected."
                        },
                        fontFamily = if (isBengali) BengaliFontFamily else null,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 32) nameInput = it },
                        label = { Text(if (isBengali) "আপনার নাম / নিকনেম" else "Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_nickname_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = nameInput.trim().ifBlank { "Trader" }
                        showRegisterDialog = false
                        onCompleteRegistration(finalName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryGlow, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_register_button")
                ) {
                    Text(if (isBengali) "আনলক করুন" else "Unlock Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegisterDialog = false }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }
}
