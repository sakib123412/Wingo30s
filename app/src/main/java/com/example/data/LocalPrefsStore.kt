package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.wingoPrefs: DataStore<Preferences> by preferencesDataStore(name = "wingo_ui_prefs")

class LocalPrefsStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val IS_REGISTERED = booleanPreferencesKey("is_registered")
        val REGISTERED_NAME = stringPreferencesKey("registered_name")
        val DRAGON_THEME = stringPreferencesKey("dragon_theme")
        val DRAGON_TITLE = stringPreferencesKey("dragon_title")
        val PANEL_SUBTITLE = stringPreferencesKey("panel_subtitle")
        val LOGO_STYLE = stringPreferencesKey("logo_style")
        val ACCENT_COLOR_HEX = stringPreferencesKey("accent_color_hex")
        val ACTIVE_WEBSITE_URL = stringPreferencesKey("active_website_url")
        val SIGNAL_SOURCE_MODE = stringPreferencesKey("signal_source_mode")
        val AI_ASSISTANT_ENABLED = booleanPreferencesKey("ai_assistant_enabled")
        val MANAGED_WEBSITES_JSON = stringPreferencesKey("managed_websites_json")
        val NOTICE_BANNER_BN = stringPreferencesKey("notice_banner_bn")
        // Legacy AI widget keys (kept for backwards compatibility)
        val BOT_WIDGET_X_FRAC = floatPreferencesKey("bot_widget_x_frac")
        val BOT_WIDGET_Y_FRAC = floatPreferencesKey("bot_widget_y_frac")
        val BOT_WIDGET_VISIBLE = booleanPreferencesKey("bot_widget_visible")
        // Separate floating button 1: SIGNAL BOT
        val SIGNAL_BOT_X_FRAC = floatPreferencesKey("signal_bot_x_frac")
        val SIGNAL_BOT_Y_FRAC = floatPreferencesKey("signal_bot_y_frac")
        val SIGNAL_BOT_VISIBLE = booleanPreferencesKey("signal_bot_visible")
        val SIGNAL_BOT_EXPANDED = booleanPreferencesKey("signal_bot_expanded")
        // Separate floating button 2: AUTO BOT
        val AUTO_BOT_X_FRAC = floatPreferencesKey("auto_bot_x_frac")
        val AUTO_BOT_Y_FRAC = floatPreferencesKey("auto_bot_y_frac")
        val AUTO_BOT_VISIBLE = booleanPreferencesKey("auto_bot_visible")
        val AUTO_BOT_EXPANDED = booleanPreferencesKey("auto_bot_expanded")
        // Background/restart state persistence
        val LAST_PROCESSED_PERIOD_ID = stringPreferencesKey("last_processed_period_id")
        val LAST_SIGNAL_UPDATE_TIME = stringPreferencesKey("last_signal_update_time")
        val SAVED_BOT_STATUS = stringPreferencesKey("saved_bot_status")
        // Dual independent signal system settings
        val SYSTEM1_ENABLED = booleanPreferencesKey("system1_enabled")
        val SYSTEM1_OFFSET = intPreferencesKey("system1_offset")
        val SYSTEM2_ENABLED = booleanPreferencesKey("system2_enabled")
        val ACTIVE_SIGNAL_PRIORITY = stringPreferencesKey("active_signal_priority")
        val EXTERNAL_DATA_FORMAT = stringPreferencesKey("external_data_format")
        val LOCAL_SIGNAL_FEEDS_JSON = stringPreferencesKey("local_signal_feeds_json")
        val LOCAL_HISTORICAL_PERIODS_JSON = stringPreferencesKey("local_historical_periods_json")
        // Authorized live period & history synchronization
        val HISTORICAL_DATA_SOURCE = stringPreferencesKey("historical_data_source")
        val AUTHORIZED_API_URL = stringPreferencesKey("authorized_api_url")
        val HISTORY_AUTO_REFRESH_ENABLED = booleanPreferencesKey("history_auto_refresh_enabled")
        val LAST_KNOWN_LIVE_PERIOD_ID = stringPreferencesKey("last_known_live_period_id")
        val LAST_KNOWN_END_TIME_MS = longPreferencesKey("last_known_end_time_ms")
        val LAST_KNOWN_SERVER_OFFSET_MS = longPreferencesKey("last_known_server_offset_ms")
        val LAST_SUCCESSFUL_SYNC_TIME = stringPreferencesKey("last_successful_sync_time")
        val LAST_SUCCESSFUL_SYNC_EPOCH_MS = longPreferencesKey("last_successful_sync_epoch_ms")
    }

    val darkThemeFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.DARK_THEME] ?: true }
    val soundEnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.SOUND_ENABLED] ?: true }
    val voiceEnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.VOICE_ENABLED] ?: true }
    val notificationsEnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }
    val languageFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.LANGUAGE] ?: "bn" }
    val isRegisteredFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.IS_REGISTERED] ?: false }
    val registeredNameFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.REGISTERED_NAME] ?: "" }
    val dragonThemeFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.DRAGON_THEME] ?: "ELECTRIC_BLUE" }
    val dragonTitleFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.DRAGON_TITLE] ?: "WINGO AI AUTO BOT" }
    val panelSubtitleFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.PANEL_SUBTITLE] ?: "30S DRAGON HACK OVERLAY" }
    val logoStyleFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.LOGO_STYLE] ?: "DRAGON" }
    val accentColorHexFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.ACCENT_COLOR_HEX] ?: "#00D4FF" }
    val activeWebsiteUrlFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.ACTIVE_WEBSITE_URL] ?: PlatformInfo.DKWIN.url
    }
    val signalSourceModeFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.SIGNAL_SOURCE_MODE] ?: "SIMULATED_LOCAL" }
    val aiAssistantEnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.AI_ASSISTANT_ENABLED] ?: true }
    val noticeBannerBnFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.NOTICE_BANNER_BN] ?: "সতর্কতা: এটি শুধুমাত্র ভার্চুয়াল সিমুলেশন — নিশ্চিত ফলাফল নয়।"
    }
    val botWidgetXFracFlow: Flow<Float> = context.wingoPrefs.data.map { it[Keys.BOT_WIDGET_X_FRAC] ?: 0.04f }
    val botWidgetYFracFlow: Flow<Float> = context.wingoPrefs.data.map { it[Keys.BOT_WIDGET_Y_FRAC] ?: 0.62f }
    val botWidgetVisibleFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.BOT_WIDGET_VISIBLE] ?: true }

    // Floating Button 1: SIGNAL BOT
    val signalBotXFracFlow: Flow<Float> = context.wingoPrefs.data.map { it[Keys.SIGNAL_BOT_X_FRAC] ?: 0.03f }
    val signalBotYFracFlow: Flow<Float> = context.wingoPrefs.data.map { it[Keys.SIGNAL_BOT_Y_FRAC] ?: 0.14f }
    val signalBotVisibleFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.SIGNAL_BOT_VISIBLE] ?: true }
    val signalBotExpandedFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.SIGNAL_BOT_EXPANDED] ?: false }

    // Floating Button 2: AUTO BOT
    val autoBotXFracFlow: Flow<Float> = context.wingoPrefs.data.map { it[Keys.AUTO_BOT_X_FRAC] ?: 0.56f }
    val autoBotYFracFlow: Flow<Float> = context.wingoPrefs.data.map { it[Keys.AUTO_BOT_Y_FRAC] ?: 0.28f }
    val autoBotVisibleFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.AUTO_BOT_VISIBLE] ?: true }
    val autoBotExpandedFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.AUTO_BOT_EXPANDED] ?: false }

    // Background/restart state
    val lastProcessedPeriodIdFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.LAST_PROCESSED_PERIOD_ID] ?: "" }
    val lastSignalUpdateTimeFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.LAST_SIGNAL_UPDATE_TIME] ?: "—" }
    val savedBotStatusFlow: Flow<String> = context.wingoPrefs.data.map { it[Keys.SAVED_BOT_STATUS] ?: "IDLE" }

    val system1EnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.SYSTEM1_ENABLED] ?: true }
    val system1OffsetFlow: Flow<Int> = context.wingoPrefs.data.map { (it[Keys.SYSTEM1_OFFSET] ?: 20).coerceIn(1, 200) }
    val system2EnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map { it[Keys.SYSTEM2_ENABLED] ?: false }
    val activeSignalPriorityFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.ACTIVE_SIGNAL_PRIORITY]?.takeIf { p -> p == "SYSTEM_2" } ?: "SYSTEM_1"
    }
    val externalDataFormatFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.EXTERNAL_DATA_FORMAT]?.takeIf { f -> f in listOf("AUTO", "JSON_OBJECT", "JSON_ARRAY", "PLAIN_TEXT") } ?: "AUTO"
    }
    val localSignalFeedsFlow: Flow<List<SignalFeedDoc>> = context.wingoPrefs.data.map { prefs ->
        val raw = prefs[Keys.LOCAL_SIGNAL_FEEDS_JSON]
        if (raw.isNullOrBlank()) emptyList() else decodeFeeds(raw)
    }
    val localHistoricalPeriodsFlow: Flow<List<HistoricalPeriodDoc>> = context.wingoPrefs.data.map { prefs ->
        val raw = prefs[Keys.LOCAL_HISTORICAL_PERIODS_JSON]
        if (raw.isNullOrBlank()) emptyList() else decodeHistoricalPeriods(raw)
    }

    // Live period & history synchronization flows
    val historicalDataSourceFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.HISTORICAL_DATA_SOURCE]?.takeIf { src -> src == "ADMIN_MANUAL" } ?: "AUTHORIZED_API"
    }
    val authorizedApiUrlFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.AUTHORIZED_API_URL] ?: ""
    }
    val historyAutoRefreshEnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map {
        it[Keys.HISTORY_AUTO_REFRESH_ENABLED] ?: true
    }
    val lastKnownLivePeriodIdFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.LAST_KNOWN_LIVE_PERIOD_ID] ?: ""
    }
    val lastKnownEndTimeMsFlow: Flow<Long> = context.wingoPrefs.data.map {
        it[Keys.LAST_KNOWN_END_TIME_MS] ?: 0L
    }
    val lastKnownServerOffsetMsFlow: Flow<Long> = context.wingoPrefs.data.map {
        it[Keys.LAST_KNOWN_SERVER_OFFSET_MS] ?: 0L
    }
    val lastSuccessfulSyncTimeFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.LAST_SUCCESSFUL_SYNC_TIME] ?: "—"
    }
    val lastSuccessfulSyncEpochMsFlow: Flow<Long> = context.wingoPrefs.data.map {
        it[Keys.LAST_SUCCESSFUL_SYNC_EPOCH_MS] ?: 0L
    }

    // Live period & history synchronization flows
    val historicalDataSourceFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.HISTORICAL_DATA_SOURCE]?.takeIf { src -> src == "ADMIN_MANUAL" } ?: "AUTHORIZED_API"
    }
    val authorizedApiUrlFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.AUTHORIZED_API_URL] ?: ""
    }
    val historyAutoRefreshEnabledFlow: Flow<Boolean> = context.wingoPrefs.data.map {
        it[Keys.HISTORY_AUTO_REFRESH_ENABLED] ?: true
    }
    val lastKnownLivePeriodIdFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.LAST_KNOWN_LIVE_PERIOD_ID] ?: ""
    }
    val lastKnownEndTimeMsFlow: Flow<Long> = context.wingoPrefs.data.map {
        it[Keys.LAST_KNOWN_END_TIME_MS] ?: 0L
    }
    val lastKnownServerOffsetMsFlow: Flow<Long> = context.wingoPrefs.data.map {
        it[Keys.LAST_KNOWN_SERVER_OFFSET_MS] ?: 0L
    }
    val lastSuccessfulSyncTimeFlow: Flow<String> = context.wingoPrefs.data.map {
        it[Keys.LAST_SUCCESSFUL_SYNC_TIME] ?: "—"
    }
    val lastSuccessfulSyncEpochMsFlow: Flow<Long> = context.wingoPrefs.data.map {
        it[Keys.LAST_SUCCESSFUL_SYNC_EPOCH_MS] ?: 0L
    }

    val managedWebsitesFlow: Flow<List<ManagedWebsiteDoc>> = context.wingoPrefs.data.map { prefs ->
        val raw = prefs[Keys.MANAGED_WEBSITES_JSON]
        if (raw.isNullOrBlank()) defaultManagedWebsites()
        else decodeWebsites(raw).ifEmpty { defaultManagedWebsites() }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.wingoPrefs.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.wingoPrefs.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        context.wingoPrefs.edit { it[Keys.VOICE_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.wingoPrefs.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLanguage(language: String) {
        val normalized = if (language == "en") "en" else "bn"
        context.wingoPrefs.edit { it[Keys.LANGUAGE] = normalized }
    }

    suspend fun setRegistered(registered: Boolean, displayName: String = "") {
        context.wingoPrefs.edit {
            it[Keys.IS_REGISTERED] = registered
            if (displayName.isNotBlank()) it[Keys.REGISTERED_NAME] = displayName.take(40)
        }
    }

    suspend fun setDragonDesign(
        themeCode: String,
        title: String,
        subtitle: String? = null,
        logoStyle: String? = null,
        accentColorHex: String? = null
    ) {
        context.wingoPrefs.edit {
            it[Keys.DRAGON_THEME] = themeCode
            if (title.isNotBlank()) it[Keys.DRAGON_TITLE] = title.take(40)
            if (subtitle != null) it[Keys.PANEL_SUBTITLE] = subtitle.take(80)
            if (logoStyle != null) it[Keys.LOGO_STYLE] = logoStyle
            if (accentColorHex != null) it[Keys.ACCENT_COLOR_HEX] = accentColorHex.take(16)
        }
    }

    suspend fun setAdminRuntimePrefs(
        activeWebsiteUrl: String,
        signalSourceMode: String,
        aiAssistantEnabled: Boolean,
        noticeBannerBn: String
    ) {
        context.wingoPrefs.edit {
            if (activeWebsiteUrl.startsWith("https://", ignoreCase = true)) {
                it[Keys.ACTIVE_WEBSITE_URL] = activeWebsiteUrl.take(300)
            }
            it[Keys.SIGNAL_SOURCE_MODE] = signalSourceMode
            it[Keys.AI_ASSISTANT_ENABLED] = aiAssistantEnabled
            it[Keys.NOTICE_BANNER_BN] = noticeBannerBn.take(200)
        }
    }

    suspend fun setActiveWebsiteUrl(url: String) {
        if (url.startsWith("https://", ignoreCase = true)) {
            context.wingoPrefs.edit { it[Keys.ACTIVE_WEBSITE_URL] = url.take(300) }
        }
    }

    suspend fun saveManagedWebsites(sites: List<ManagedWebsiteDoc>) {
        val arr = JSONArray()
        sites.forEach { site ->
            arr.put(
                JSONObject().apply {
                    put("id", site.id)
                    put("name", site.name)
                    put("url", site.url)
                    put("enabled", site.enabled)
                    put("isDefault", site.isDefault)
                }
            )
        }
        context.wingoPrefs.edit { it[Keys.MANAGED_WEBSITES_JSON] = arr.toString() }
    }

    suspend fun setBotWidgetPosition(xFrac: Float, yFrac: Float) {
        context.wingoPrefs.edit {
            it[Keys.BOT_WIDGET_X_FRAC] = xFrac.coerceIn(0f, 1f)
            it[Keys.BOT_WIDGET_Y_FRAC] = yFrac.coerceIn(0f, 1f)
        }
    }

    suspend fun setBotWidgetVisible(visible: Boolean) {
        context.wingoPrefs.edit { it[Keys.BOT_WIDGET_VISIBLE] = visible }
    }

    suspend fun setSignalBotPosition(xFrac: Float, yFrac: Float) {
        context.wingoPrefs.edit {
            it[Keys.SIGNAL_BOT_X_FRAC] = xFrac.coerceIn(0f, 1f)
            it[Keys.SIGNAL_BOT_Y_FRAC] = yFrac.coerceIn(0f, 1f)
        }
    }

    suspend fun setSignalBotVisible(visible: Boolean) {
        context.wingoPrefs.edit { it[Keys.SIGNAL_BOT_VISIBLE] = visible }
    }

    suspend fun setSignalBotExpanded(expanded: Boolean) {
        context.wingoPrefs.edit { it[Keys.SIGNAL_BOT_EXPANDED] = expanded }
    }

    suspend fun setAutoBotPosition(xFrac: Float, yFrac: Float) {
        context.wingoPrefs.edit {
            it[Keys.AUTO_BOT_X_FRAC] = xFrac.coerceIn(0f, 1f)
            it[Keys.AUTO_BOT_Y_FRAC] = yFrac.coerceIn(0f, 1f)
        }
    }

    suspend fun setAutoBotVisible(visible: Boolean) {
        context.wingoPrefs.edit { it[Keys.AUTO_BOT_VISIBLE] = visible }
    }

    suspend fun setAutoBotExpanded(expanded: Boolean) {
        context.wingoPrefs.edit { it[Keys.AUTO_BOT_EXPANDED] = expanded }
    }

    suspend fun setLastProcessedPeriod(periodId: String, updateTime: String) {
        context.wingoPrefs.edit {
            it[Keys.LAST_PROCESSED_PERIOD_ID] = periodId.take(60)
            it[Keys.LAST_SIGNAL_UPDATE_TIME] = updateTime.take(32)
        }
    }

    suspend fun setSavedBotStatus(statusName: String) {
        context.wingoPrefs.edit { it[Keys.SAVED_BOT_STATUS] = statusName }
    }

    suspend fun setDualSignalSettings(
        system1Enabled: Boolean,
        system1Offset: Int,
        system2Enabled: Boolean,
        activeSignalPriority: String,
        externalDataFormat: String
    ) {
        val safePriority = if (activeSignalPriority == "SYSTEM_2") "SYSTEM_2" else "SYSTEM_1"
        val safeFormat = if (externalDataFormat in listOf("AUTO", "JSON_OBJECT", "JSON_ARRAY", "PLAIN_TEXT")) {
            externalDataFormat
        } else "AUTO"
        context.wingoPrefs.edit {
            it[Keys.SYSTEM1_ENABLED] = system1Enabled
            it[Keys.SYSTEM1_OFFSET] = system1Offset.coerceIn(1, 200)
            it[Keys.SYSTEM2_ENABLED] = system2Enabled
            it[Keys.ACTIVE_SIGNAL_PRIORITY] = safePriority
            it[Keys.EXTERNAL_DATA_FORMAT] = safeFormat
        }
    }

    suspend fun setDataSourceSettings(
        historicalDataSource: String,
        authorizedApiUrl: String,
        historyAutoRefreshEnabled: Boolean
    ) {
        val safeSource = if (historicalDataSource == "ADMIN_MANUAL") "ADMIN_MANUAL" else "AUTHORIZED_API"
        val cleanUrl = authorizedApiUrl.trim().take(300)
        context.wingoPrefs.edit {
            it[Keys.HISTORICAL_DATA_SOURCE] = safeSource
            it[Keys.AUTHORIZED_API_URL] = cleanUrl
            it[Keys.HISTORY_AUTO_REFRESH_ENABLED] = historyAutoRefreshEnabled
        }
    }

    suspend fun saveCachedLivePeriodSnapshot(
        periodId: String,
        endTimeMs: Long,
        serverClockOffsetMs: Long,
        lastSyncTime: String,
        lastSyncEpochMs: Long
    ) {
        context.wingoPrefs.edit {
            it[Keys.LAST_KNOWN_LIVE_PERIOD_ID] = periodId.trim().take(40)
            it[Keys.LAST_KNOWN_END_TIME_MS] = endTimeMs.coerceAtLeast(0L)
            it[Keys.LAST_KNOWN_SERVER_OFFSET_MS] = serverClockOffsetMs
            it[Keys.LAST_SUCCESSFUL_SYNC_TIME] = lastSyncTime.take(32)
            it[Keys.LAST_SUCCESSFUL_SYNC_EPOCH_MS] = lastSyncEpochMs.coerceAtLeast(0L)
        }
    }

    suspend fun setDataSourceSettings(
        historicalDataSource: String,
        authorizedApiUrl: String,
        historyAutoRefreshEnabled: Boolean
    ) {
        val safeSource = if (historicalDataSource == "ADMIN_MANUAL") "ADMIN_MANUAL" else "AUTHORIZED_API"
        val cleanUrl = authorizedApiUrl.trim().take(300)
        context.wingoPrefs.edit {
            it[Keys.HISTORICAL_DATA_SOURCE] = safeSource
            it[Keys.AUTHORIZED_API_URL] = cleanUrl
            it[Keys.HISTORY_AUTO_REFRESH_ENABLED] = historyAutoRefreshEnabled
        }
    }

    suspend fun saveCachedLivePeriodSnapshot(
        periodId: String,
        endTimeMs: Long,
        serverClockOffsetMs: Long,
        lastSyncTime: String,
        lastSyncEpochMs: Long
    ) {
        context.wingoPrefs.edit {
            it[Keys.LAST_KNOWN_LIVE_PERIOD_ID] = periodId.trim().take(40)
            it[Keys.LAST_KNOWN_END_TIME_MS] = endTimeMs.coerceAtLeast(0L)
            it[Keys.LAST_KNOWN_SERVER_OFFSET_MS] = serverClockOffsetMs
            it[Keys.LAST_SUCCESSFUL_SYNC_TIME] = lastSyncTime.take(32)
            it[Keys.LAST_SUCCESSFUL_SYNC_EPOCH_MS] = lastSyncEpochMs.coerceAtLeast(0L)
        }
    }

    suspend fun saveLocalSignalFeeds(feeds: List<SignalFeedDoc>) {
        val arr = JSONArray()
        feeds.forEach { feed ->
            arr.put(
                JSONObject().apply {
                    put("id", feed.id)
                    put("name", feed.name)
                    put("feedUrl", feed.feedUrl)
                    put("accessMode", feed.accessMode)
                    put("headerRefName", feed.headerRefName)
                    put("enabled", feed.enabled)
                }
            )
        }
        context.wingoPrefs.edit { it[Keys.LOCAL_SIGNAL_FEEDS_JSON] = arr.toString() }
    }

    suspend fun saveLocalHistoricalPeriods(records: List<HistoricalPeriodDoc>) {
        val arr = JSONArray()
        records.take(300).forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("periodId", rec.periodId)
                    put("resultLabel", rec.resultLabel)
                    put("resultNumber", rec.resultNumber)
                    put("sequenceOrder", rec.sequenceOrder)
                }
            )
        }
        context.wingoPrefs.edit { it[Keys.LOCAL_HISTORICAL_PERIODS_JSON] = arr.toString() }
    }

    private fun decodeFeeds(raw: String): List<SignalFeedDoc> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("feedUrl")
                if (!url.startsWith("https://", ignoreCase = true)) continue
                add(
                    SignalFeedDoc(
                        id = obj.optString("id").ifBlank { "feed_$i" },
                        name = obj.optString("name").ifBlank { "Feed ${i + 1}" },
                        feedUrl = url,
                        accessMode = obj.optString("accessMode", "PUBLIC"),
                        headerRefName = obj.optString("headerRefName", ""),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun decodeHistoricalPeriods(raw: String): List<HistoricalPeriodDoc> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val pid = obj.optString("periodId").trim()
                if (pid.isBlank()) continue
                add(
                    HistoricalPeriodDoc(
                        id = obj.optString("id").ifBlank { "hp_$i" },
                        periodId = pid,
                        resultLabel = if (obj.optString("resultLabel").equals("BIG", true)) "BIG" else "SMALL",
                        resultNumber = obj.optLong("resultNumber", 0L).coerceIn(0L, 9L),
                        sequenceOrder = obj.optLong("sequenceOrder", i.toLong())
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun decodeWebsites(raw: String): List<ManagedWebsiteDoc> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url")
                if (!url.startsWith("https://", ignoreCase = true)) continue
                add(
                    ManagedWebsiteDoc(
                        id = obj.optString("id").ifBlank { "site_$i" },
                        name = obj.optString("name").ifBlank { "Platform ${i + 1}" },
                        url = url,
                        enabled = obj.optBoolean("enabled", true),
                        isDefault = obj.optBoolean("isDefault", false)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        fun defaultManagedWebsites(): List<ManagedWebsiteDoc> = listOf(
            ManagedWebsiteDoc(
                id = "dkwin_default",
                name = "DKWIN",
                url = PlatformInfo.DKWIN.url,
                enabled = true,
                isDefault = true
            ),
            ManagedWebsiteDoc(
                id = "hgnice_default",
                name = "HGNICE",
                url = PlatformInfo.HGNICE.url,
                enabled = true,
                isDefault = false
            )
        )
    }
}
