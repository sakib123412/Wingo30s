package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class UserConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val initialBet: Double = 1.0,
    val maxSteps: Long = 7L,
    val multiplier: Double = 2.0,
    val resetAmount: Double = 1.0,
    val maxBetLimit: Double = 500.0,
    val stopLossLimit: Double = 200.0,
    val takeProfitLimit: Double = 300.0,
    val virtualBalance: Double = 1000.0,
    val startingBalance: Double = 1000.0,
    val language: String = "bn",
    val darkTheme: Boolean = true,
    val soundEnabled: Boolean = true,
    val selectedPlatform: String = "DKWIN",
    val currentStep: Long = 1L,
    val totalBets: Long = 0L,
    val totalWins: Long = 0L,
    val totalLosses: Long = 0L,
    val netProfitLoss: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val winRatePercent: Double
        get() = if (totalBets <= 0L) 0.0 else (totalWins.toDouble() / totalBets.toDouble()) * 100.0
}

@Keep
@IgnoreExtraProperties
data class SimRound(
    @DocumentId val id: String = "",
    val roundId: String = "",
    val signal: String = "BIG",
    val confidence: Long = 50L,
    val betAmount: Double = 1.0,
    val resultNumber: Long = 0L,
    val resultLabel: String = "SMALL",
    val outcome: String = "LOSS",
    val stepNumber: Long = 1L,
    val balanceAfter: Double = 1000.0,
    val profitDelta: Double = 0.0,
    val aiReason: String = "",
    val mode: String = "MANUAL",
    val dataSource: String = "SIMULATED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val sender: String = "AI",
    val text: String = "",
    val roundContext: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminConfigDoc(
    @DocumentId val id: String = "global",
    val dragonTheme: String = "ELECTRIC_BLUE",
    val dragonTitle: String = "WINGO AI AUTO BOT",
    val panelSubtitle: String = "30S DRAGON HACK OVERLAY",
    val logoStyle: String = "DRAGON",
    val accentColorHex: String = "#00D4FF",
    val defaultPlatform: String = "DKWIN",
    val activeWebsiteUrl: String = "https://dkwin10.com/#/register?invitationCode=81228100009",
    val signalSourceMode: String = "SIMULATED_LOCAL",
    val system1Enabled: Boolean = true,
    val system1Offset: Long = 20L,
    val system2Enabled: Boolean = false,
    val activeSignalPriority: String = "SYSTEM_1",
    val externalDataFormat: String = "AUTO",
    val historicalDataSource: String = "AUTHORIZED_API",
    val authorizedApiUrl: String = "",
    val historyAutoRefreshEnabled: Boolean = true,
    val aiAssistantEnabled: Boolean = true,
    val aiDefaultLang: String = "bn",
    val simulationEnabled: Boolean = true,
    val noticeBannerBn: String = "সতর্কতা: এটি শুধুমাত্র ভার্চুয়াল সিমুলেশন — নিশ্চিত ফলাফল নয়।",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoricalPeriodDoc(
    @DocumentId val id: String = "",
    val periodId: String = "",
    val resultLabel: String = "BIG",
    val resultNumber: Long = 5L,
    val sequenceOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManagedWebsiteDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val url: String = "",
    val enabled: Boolean = true,
    val isDefault: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SignalFeedDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val feedUrl: String = "",
    val accessMode: String = "PUBLIC",
    val headerRefName: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PlatformInfo(
    val code: String,
    val displayName: String,
    val url: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val inviteCode: String
) {
    DKWIN(
        code = "DKWIN",
        displayName = "DKWIN",
        url = "https://dkwin10.com/#/register?invitationCode=81228100009",
        subtitleBn = "অফিসিয়াল ওয়েবসাইটে খুলুন (পাসওয়ার্ড সংগ্রহ করা হয় না)",
        subtitleEn = "Open external platform (no passwords collected)",
        inviteCode = "81228100009"
    ),
    HGNICE(
        code = "HGNICE",
        displayName = "HGNICE",
        url = "https://hgnice.biz/#/register?invitationCode=734111055",
        subtitleBn = "অফিসিয়াল ওয়েবসাইটে খুলুন (পাসওয়ার্ড সংগ্রহ করা হয় না)",
        subtitleEn = "Open external platform (no passwords collected)",
        inviteCode = "734111055"
    )
}
