package com.example.ui.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.SimulationNoticeChip
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme
import java.security.MessageDigest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// SHA-256 digest of the configured app access passcode
private const val EXPECTED_PASSCODE_SHA256 =
    "0ddee9afa8a8a33c22b4d6c569829b1536144262083c638c0189201915ad651c"

private fun verifyPasscode(input: String): Boolean {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(input.trim().toByteArray(Charsets.UTF_8))
    val hex = digest.joinToString("") { "%02x".format(it) }
    return hex == EXPECTED_PASSCODE_SHA256
}

@Composable
fun PasscodeLockScreen(
    isBengali: Boolean,
    onUnlocked: () -> Unit
) {
    val ext = WingoTheme.colors
    val scope = rememberCoroutineScope()
    var passcode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    val submit: () -> Unit = {
        if (verifyPasscode(passcode)) {
            errorMessage = null
            onUnlocked()
        } else {
            errorMessage = if (isBengali) {
                "ভুল পাসওয়ার্ড! সঠিক পাসওয়ার্ড দিন।"
            } else {
                "Incorrect passcode. Please try again."
            }
            scope.launch {
                shakeOffset.snapTo(0f)
                shakeOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 360
                        (-18f) at 60
                        18f at 120
                        (-12f) at 180
                        12f at 240
                        (-6f) at 300
                        0f at 360
                    }
                )
            }
        }
    }

    val backdropPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_backdrop_1798347904300)
    } else null
    val avatarPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_bot_avatar_1798347903014)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_backdrop_1798347904300,
            contentDescription = "Cyber analytics backdrop",
            placeholder = backdropPreview,
            error = backdropPreview,
            contentScale = ContentScale.Crop,
            alpha = if (ext.isDark) 0.55f else 0.14f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            SimulationNoticeChip(isBengali = isBengali)

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(ext.neonPurple, ext.neonBlue, ext.neonGreen))
                    )
                    .padding(3.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_ai_bot_avatar_1798347903014,
                    contentDescription = "Wingo AI Bot holographic avatar",
                    placeholder = avatarPreview,
                    error = avatarPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "WINGO AI BOT",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "30S SIGNAL & SIMULATION SUITE",
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = ext.neonBlue,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            GlassCard(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                borderBrush = Brush.linearGradient(
                    listOf(ext.neonPurple.copy(alpha = 0.55f), ext.neonBlue.copy(alpha = 0.45f))
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = ext.neonPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBengali) "পাসওয়ার্ড দিয়ে প্রবেশ করুন" else "Enter Passcode to Unlock",
                        fontFamily = if (isBengali) BengaliFontFamily else MaterialTheme.typography.titleMedium.fontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isBengali) {
                        "অ্যাপটি খুলতে আপনার ৬ সংখ্যার পাসওয়ার্ড লিখুন"
                    } else {
                        "Enter your 6-digit passcode to open the app"
                    },
                    fontFamily = if (isBengali) BengaliFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    fontSize = 12.sp,
                    color = ext.subtleText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = passcode,
                    onValueChange = { input ->
                        if (input.length <= 12) {
                            passcode = input
                            errorMessage = null
                        }
                    },
                    label = {
                        Text(
                            text = if (isBengali) "পাসওয়ার্ড" else "Passcode",
                            fontFamily = if (isBengali) BengaliFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
                        )
                    },
                    placeholder = {
                        Text(
                            text = "••••••",
                            fontFamily = MonoFontFamily
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    trailingIcon = {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.testTag("toggle_passcode_visibility")
                        ) {
                            Icon(
                                imageVector = if (showPassword) {
                                    Icons.Filled.VisibilityOff
                                } else {
                                    Icons.Filled.Visibility
                                },
                                contentDescription = if (showPassword) "Hide passcode" else "Show passcode",
                                tint = ext.neonBlue
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ext.neonPurple,
                        unfocusedBorderColor = ext.glassBorder,
                        cursorColor = ext.neonBlue
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passcode_input")
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.neonRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ext.neonRed.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            fontFamily = if (isBengali) BengaliFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                            fontSize = 12.sp,
                            color = ext.neonRed,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                GlowingGradientButton(
                    text = if (isBengali) "প্রবেশ করুন" else "Unlock App",
                    onClick = submit,
                    enabled = passcode.isNotBlank(),
                    testTag = "unlock_app_button",
                    colors = listOf(ext.neonPurple, ext.neonBlue),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = null,
                            tint = Color(0xFF04060D),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "Responsible use notice",
                    tint = ext.subtleText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Virtual balance only • AI Signal Simulation",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.subtleText,
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp
                )
            }
        }
    }
}
