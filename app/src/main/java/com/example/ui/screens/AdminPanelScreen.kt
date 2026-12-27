package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminConfigDoc
import com.example.data.ManagedWebsiteDoc
import com.example.data.SignalFeedDoc
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.components.AdminSignalSystemsSection
import com.example.ui.components.CustomPanelLogo
import com.example.ui.components.CyberText
import com.example.ui.components.DragonPalettes
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun AdminPanelScreen(
    state: WingoUiState,
    isAdminSignedIn: Boolean,
    adminEmail: String?,
    onAdminGoogleSignIn: () -> Unit,
    onSaveGlobalConfig: (AdminConfigDoc) -> Unit,
    onSaveWebsite: (ManagedWebsiteDoc) -> Unit,
    onDeleteWebsite: (String) -> Unit,
    onSetActiveWebsiteUrl: (String) -> Unit,
    onSaveSignalFeed: (SignalFeedDoc) -> Unit,
    onDeleteSignalFeed: (String) -> Unit,
    onPreviewSignalFeed: (SignalFeedDoc) -> Unit,
    onRefreshExternalNow: () -> Unit,
    onUpdateDualSignalConfig: (
        system1Enabled: Boolean,
        system1Offset: Int,
        system2Enabled: Boolean,
        activeSignalPriority: String,
        externalDataFormat: String
    ) -> Unit,
    onSaveHistoricalPeriod: (periodId: String, resultLabel: String, resultNumber: Long) -> Unit,
    onDeleteHistoricalPeriod: (String) -> Unit,
    onUpdateDataSourceConfig: (
        historicalDataSource: String,
        authorizedApiUrl: String,
        historyAutoRefreshEnabled: Boolean
    ) -> Unit = { _, _, _ -> },
    onManualSyncNow: () -> Unit = {},
    onPreviewDragonDesign: (themeCode: String, title: String, subtitle: String, logoStyle: String, accentHex: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val isBn = state.config.language != "en"

    var selectedTheme by remember { mutableStateOf(state.dragonThemeCode) }
    var titleInput by remember { mutableStateOf(state.dragonTitle) }
    var subtitleInput by remember { mutableStateOf(state.panelSubtitle) }
    var logoStyle by remember { mutableStateOf(state.logoStyle) }
    var accentHexInput by remember { mutableStateOf(state.accentColorHex) }
    var defaultPlatform by remember { mutableStateOf(state.adminConfig.defaultPlatform) }
    var activeUrlInput by remember { mutableStateOf(state.activeWebsiteUrl) }
    var signalSourceMode by remember { mutableStateOf(state.signalSourceMode) }
    var aiAssistantEnabled by remember { mutableStateOf(state.aiAssistantEnabled) }
    var noticeInput by remember { mutableStateOf(state.adminConfig.noticeBannerBn) }
    var simulationEnabled by remember { mutableStateOf(state.adminConfig.simulationEnabled) }

    // Website CRUD inputs
    var editingSiteId by remember { mutableStateOf("") }
    var siteNameInput by remember { mutableStateOf("") }
    var siteUrlInput by remember { mutableStateOf("") }

    // Signal Feed inputs
    var newFeedName by remember { mutableStateOf("") }
    var newFeedUrl by remember { mutableStateOf("") }
    var newFeedHeaderRef by remember { mutableStateOf("") }
    var newFeedMode by remember { mutableStateOf("PUBLIC") }

    LaunchedEffect(state.adminConfig, state.activeWebsiteUrl, state.dragonThemeCode, state.logoStyle, state.aiAssistantEnabled) {
        selectedTheme = state.dragonThemeCode
        titleInput = state.dragonTitle
        subtitleInput = state.panelSubtitle
        logoStyle = state.logoStyle
        accentHexInput = state.accentColorHex
        defaultPlatform = state.adminConfig.defaultPlatform
        activeUrlInput = state.activeWebsiteUrl
        signalSourceMode = state.signalSourceMode
        aiAssistantEnabled = state.aiAssistantEnabled
        noticeInput = state.adminConfig.noticeBannerBn
        simulationEnabled = state.adminConfig.simulationEnabled
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = ext.neonBlue,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isBn) "অ্যাডমিন কন্ট্রোল ও ওয়েবসাইট" else "ADMIN & WEBSITE CONTROL",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CyberText(
                        text = if (isBn) {
                            "নিরাপদ Google ভেরিফাইড অ্যাডমিন (কোডে কোনো পাসওয়ার্ড নেই)"
                        } else {
                            "Verified Google Sign-In admin gate (zero hardcoded secrets)"
                        },
                        isBengali = isBn,
                        fontSize = 11.sp,
                        color = ext.subtleText
                    )
                }
            }
        }

        // 1. Secure Admin Auth Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isAdminSignedIn) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (isAdminSignedIn) ext.neonGreen else ext.neonAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isAdminSignedIn) "VERIFIED ADMIN • FIREBASE SYNC" else "LOCAL PREVIEW MODE",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAdminSignedIn) ext.neonGreen else ext.neonAmber
                            )
                            Text(
                                text = adminEmail ?: if (isBn) "সবার জন্য স্থায়ীভাবে সেভ করতে Google সাইন ইন করুন" else "Sign in with Google to sync permanently to Firebase",
                                fontSize = 11.sp,
                                color = ext.subtleText
                            )
                        }
                    }
                }
                if (!isAdminSignedIn) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onAdminGoogleSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.neonBlue, contentColor = Color(0xFF04060D)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_google_sign_in_button")
                    ) {
                        Text(
                            text = if (isBn) "Google দিয়ে Admin ভেরিফাই করুন" else "Sign in with Google (Admin)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 1B. DUAL SIGNAL SYSTEM MANAGEMENT (SYSTEM 1 & SYSTEM 2 Independent Cards)
        item {
            AdminSignalSystemsSection(
                state = state,
                isBn = isBn,
                onUpdateDualSignalConfig = onUpdateDualSignalConfig,
                onSaveHistoricalPeriod = onSaveHistoricalPeriod,
                onDeleteHistoricalPeriod = onDeleteHistoricalPeriod,
                onSaveSignalFeed = onSaveSignalFeed,
                onDeleteSignalFeed = onDeleteSignalFeed,
                onPreviewSignalFeed = onPreviewSignalFeed,
                onRefreshExternalNow = onRefreshExternalNow,
                onUpdateDataSourceConfig = onUpdateDataSourceConfig,
                onManualSyncNow = onManualSyncNow
            )
        }

        // 2. HOME PAGE WEBSITE CONTROL (Add / Edit / Delete / Set Active!)
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = ext.neonBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    CyberText(
                        text = if (isBn) "হোম পেজ ওয়েবসাইট URL কন্ট্রোল" else "HOME PAGE WEBSITE CONTROL",
                        isBengali = isBn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                CyberText(
                    text = if (isBn) "সক্রিয় URL পরিবর্তন করলে হোম পেজ সাথে সাথে আপডেট হবে।"
                    else "Changing the active URL automatically reloads the Home Page WebView.",
                    isBengali = isBn,
                    fontSize = 10.sp,
                    color = ext.subtleText
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = activeUrlInput,
                    onValueChange = { if (it.length <= 300) activeUrlInput = it },
                    label = { Text(if (isBn) "বর্তমান হোম পেজ URL (https://)" else "Active Home Website URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_active_website_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val trimmed = activeUrlInput.trim()
                        if (trimmed.startsWith("https://", ignoreCase = true)) {
                            onSetActiveWebsiteUrl(trimmed)
                        }
                    },
                    enabled = activeUrlInput.trim().startsWith("https://", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.neonBlue, contentColor = Color(0xFF04060D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_apply_active_url_button")
                ) {
                    Text(
                        text = if (isBn) "হোম পেজে এখনই লোড করুন" else "Load URL on Home Page",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                CyberText(
                    text = if (isBn) "নতুন ওয়েবসাইট যোগ / এডিট করুন" else "Add / Edit Saved Website",
                    isBengali = isBn,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.neonGreen
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = siteNameInput,
                    onValueChange = { if (it.length <= 60) siteNameInput = it },
                    label = { Text(if (isBn) "ওয়েবসাইটের নাম" else "Website Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = siteUrlInput,
                    onValueChange = { if (it.length <= 300) siteUrlInput = it },
                    label = { Text("https://example.com/#/register") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val name = siteNameInput.trim()
                            val url = siteUrlInput.trim()
                            if (name.isNotBlank() && url.startsWith("https://", ignoreCase = true)) {
                                onSaveWebsite(
                                    ManagedWebsiteDoc(
                                        id = editingSiteId,
                                        name = name,
                                        url = url,
                                        enabled = true,
                                        isDefault = state.managedWebsites.isEmpty()
                                    )
                                )
                                editingSiteId = ""
                                siteNameInput = ""
                                siteUrlInput = ""
                            }
                        },
                        enabled = siteNameInput.isNotBlank() && siteUrlInput.trim().startsWith("https://", ignoreCase = true),
                        colors = ButtonDefaults.buttonColors(containerColor = ext.neonGreen, contentColor = Color(0xFF04060D)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_save_website_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (editingSiteId.isNotBlank()) "Update" else if (isBn) "যোগ করুন" else "Add Site",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (editingSiteId.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                editingSiteId = ""
                                siteNameInput = ""
                                siteUrlInput = ""
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        // Managed Website List
        items(state.managedWebsites, key = { "site_${it.id.ifBlank { it.url }}" }) { site ->
            val isCurrent = state.activeWebsiteUrl == site.url
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isCurrent) ext.neonBlue.copy(alpha = 0.14f) else ext.glassSurface,
                border = BorderStroke(1.dp, if (isCurrent) ext.neonBlue else ext.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                activeUrlInput = site.url
                                onSetActiveWebsiteUrl(site.url)
                            }
                    ) {
                        Text(
                            text = "${site.name}${if (isCurrent) " • ACTIVE" else ""}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isCurrent) ext.neonBlue else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = site.url,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = {
                        editingSiteId = site.id
                        siteNameInput = site.name
                        siteUrlInput = site.url
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit website", tint = ext.neonAmber, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { if (site.id.isNotBlank()) onDeleteWebsite(site.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete website", tint = ext.neonRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 3. Floating Dragon Panel Design, Logo, Colors & Text
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = ext.neonPurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    CyberText(
                        text = if (isBn) "ড্রাগন প্যানেল ডিজাইন, লোগো ও রঙ" else "DRAGON PANEL DESIGN, LOGO & TEXT",
                        isBengali = isBn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DragonPalettes.ALL.forEach { pal ->
                        val active = selectedTheme == pal.code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.coreBg)
                                .clickable {
                                    selectedTheme = pal.code
                                    accentHexInput = String.format("#%06X", 0xFFFFFF and pal.primaryGlow.value.toInt())
                                    onPreviewDragonDesign(pal.code, titleInput, subtitleInput, logoStyle, "")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = pal.primaryGlow,
                                border = BorderStroke(if (active) 2.5.dp else 1.dp, if (active) Color.White else pal.secondaryGlow),
                                modifier = Modifier.size(if (active) 26.dp else 20.dp)
                            ) {}
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                CyberText(
                    text = if (isBn) "লোগো স্টাইল" else "Logo Style",
                    isBengali = isBn,
                    fontSize = 11.sp,
                    color = ext.subtleText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val previewPal = DragonPalettes.resolve(selectedTheme, accentHexInput)
                    listOf("DRAGON", "BOLT", "SHIELD", "CROWN").forEach { style ->
                        val selected = logoStyle == style
                        Surface(
                            onClick = {
                                logoStyle = style
                                onPreviewDragonDesign(selectedTheme, titleInput, subtitleInput, style, accentHexInput)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) previewPal.primaryGlow.copy(alpha = 0.2f) else ext.glassSurface,
                            border = BorderStroke(1.dp, if (selected) previewPal.primaryGlow else ext.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CustomPanelLogo(logoStyle = style, palette = previewPal, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(style, fontFamily = MonoFontFamily, fontSize = 10.sp, color = Color.White)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { if (it.length <= 40) titleInput = it },
                    label = { Text(if (isBn) "প্যানেল টাইটেল" else "Dragon Panel Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = subtitleInput,
                    onValueChange = { if (it.length <= 80) subtitleInput = it },
                    label = { Text(if (isBn) "সাবটাইটেল টেক্সট" else "Panel Subtitle Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = accentHexInput,
                    onValueChange = { if (it.length <= 7) accentHexInput = it },
                    label = { Text("Custom Glow Hex (#00D4FF)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = noticeInput,
                    onValueChange = { if (it.length <= 200) noticeInput = it },
                    label = { Text(if (isBn) "বাংলা সতর্কবার্তা ব্যানার" else "Responsible-Use Notice (BN)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. AI Assistant Toggle, Signal Source Settings & Simulation Switch
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null, tint = ext.neonGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    CyberText(
                        text = if (isBn) "AI বট ও সিগন্যাল সোর্স সেটিংস" else "AI ASSISTANT & SIGNAL SOURCE",
                        isBengali = isBn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "SIMULATED_LOCAL" to "LOCAL SIM",
                        "AUTHORIZED_FEED" to "AUTH FEED",
                        "GEMINI_AI" to "GEMINI AI"
                    ).forEach { (code, label) ->
                        OutlinedButton(
                            onClick = { signalSourceMode = code },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (signalSourceMode == code) ext.neonGreen else ext.glassBorder)
                        ) {
                            Text(
                                label,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = if (signalSourceMode == code) ext.neonGreen else ext.subtleText
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyberText(
                        text = if (isBn) "AI অ্যাসিস্ট্যান্ট চালু" else "Enable AI Assistant",
                        isBengali = isBn,
                        fontSize = 12.sp
                    )
                    Switch(checked = aiAssistantEnabled, onCheckedChange = { aiAssistantEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyberText(
                        text = if (isBn) "অটো সিমুলেশন ইঞ্জিন চালু" else "Global Simulation Enabled",
                        isBengali = isBn,
                        fontSize = 12.sp
                    )
                    Switch(checked = simulationEnabled, onCheckedChange = { simulationEnabled = it })
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlowingGradientButton(
                    text = if (isBn) "সব অ্যাডমিন সেটিংস সেভ করুন" else "Save All Admin Settings",
                    onClick = {
                        val safeUrl = activeUrlInput.trim().ifBlank { state.activeWebsiteUrl }
                        onPreviewDragonDesign(selectedTheme, titleInput, subtitleInput, logoStyle, accentHexInput)
                        onSaveGlobalConfig(
                            AdminConfigDoc(
                                id = "global",
                                dragonTheme = selectedTheme,
                                dragonTitle = titleInput,
                                panelSubtitle = subtitleInput,
                                logoStyle = logoStyle,
                                accentColorHex = accentHexInput.trim(),
                                defaultPlatform = defaultPlatform,
                                activeWebsiteUrl = safeUrl,
                                signalSourceMode = signalSourceMode,
                                system1Enabled = state.system1Enabled,
                                system1Offset = state.system1Offset.toLong(),
                                system2Enabled = state.system2Enabled,
                                activeSignalPriority = state.activeSignalPriority,
                                externalDataFormat = state.externalDataFormat,
                                historicalDataSource = state.historicalDataSource,
                                authorizedApiUrl = state.authorizedApiUrl,
                                historyAutoRefreshEnabled = state.historyAutoRefreshEnabled,
                                aiAssistantEnabled = aiAssistantEnabled,
                                aiDefaultLang = state.config.language,
                                simulationEnabled = simulationEnabled,
                                noticeBannerBn = noticeInput
                            )
                        )
                    },
                    testTag = "admin_save_config_button",
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(Icons.Filled.Save, contentDescription = null, tint = Color(0xFF04060D))
                    }
                )
            }
        }

        // 6. Managed Application Users (Verified Admin only)
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Group, contentDescription = null, tint = ext.neonBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    CyberText(
                        text = if (isBn) "অ্যাপ্লিকেশন ইউজার তালিকা (${state.adminUsers.size})"
                        else "APPLICATION USERS (${state.adminUsers.size})",
                        isBengali = isBn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (!isAdminSignedIn) {
                    CyberText(
                        text = if (isBn) "ইউজার তালিকা দেখতে ভেরিফাইড Admin Google সাইন ইন করুন।"
                        else "Sign in as verified Admin to inspect registered Firebase users.",
                        isBengali = isBn,
                        fontSize = 11.sp,
                        color = ext.subtleText
                    )
                } else if (state.adminUsers.isEmpty()) {
                    CyberText(
                        text = if (isBn) "কোনো ক্লাউড ইউজার পাওয়া যায়নি।" else "No cloud user documents loaded yet.",
                        isBengali = isBn,
                        fontSize = 11.sp,
                        color = ext.subtleText
                    )
                }
            }
        }

        if (isAdminSignedIn) {
            items(state.adminUsers, key = { "usr_${it.id.ifBlank { it.userId }}" }) { usr ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.glassSurface,
                    border = BorderStroke(1.dp, ext.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UID: ${usr.userId.take(12)}...",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ext.neonBlue
                            )
                            Text(
                                text = "Bets: ${usr.totalBets} • W/L: ${usr.totalWins}/${usr.totalLosses} • ${usr.selectedPlatform}",
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                color = ext.subtleText
                            )
                        }
                        Text(
                            text = SimulationEngine.formatBdt(usr.virtualBalance),
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.neonGreen
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
