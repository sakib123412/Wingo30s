package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AuthorizedFeedSignal(
    val signal: String,
    val confidence: Int,
    val sourceName: String,
    val periodId: String,
    val signalTime: String,
    val formatUsed: String,
    val rawNote: String
)

sealed class ExternalFeedFetchResult {
    data class Success(val signal: AuthorizedFeedSignal, val httpCode: Int) : ExternalFeedFetchResult()
    data class Failure(val errorMessage: String, val httpCode: Int? = null) : ExternalFeedFetchResult()
}

/**
 * Fetches BIG/SMALL signals strictly from admin-configured HTTPS authorized external feeds.
 * Supports AUTO, JSON_OBJECT, JSON_ARRAY, and PLAIN_TEXT formats.
 * NEVER fabricates or falls back to fake signals when the external source is unavailable.
 */
object SignalFeedClient {

    suspend fun fetchFromFirstEnabledFeed(
        feeds: List<SignalFeedDoc>,
        formatPreference: String = "AUTO"
    ): ExternalFeedFetchResult = withContext(Dispatchers.IO) {
        val candidates = feeds.filter {
            it.enabled && it.feedUrl.trim().startsWith("https://", ignoreCase = true)
        }
        if (candidates.isEmpty()) {
            return@withContext ExternalFeedFetchResult.Failure("No enabled HTTPS external signal feed configured.")
        }
        val errors = mutableListOf<String>()
        for (feed in candidates) {
            if (feed.accessMode != "PUBLIC") {
                errors.add("${feed.name}: API_HEADER_REF requires a server-side proxy (no raw keys in app).")
                continue
            }
            when (val res = fetchSingle(feed, formatPreference)) {
                is ExternalFeedFetchResult.Success -> return@withContext res
                is ExternalFeedFetchResult.Failure -> errors.add("${feed.name}: ${res.errorMessage}")
            }
        }
        ExternalFeedFetchResult.Failure(errors.joinToString(" | ").ifBlank { "External source unavailable." })
    }

    suspend fun testSingleFeed(
        feed: SignalFeedDoc,
        formatPreference: String = "AUTO"
    ): ExternalFeedFetchResult = withContext(Dispatchers.IO) {
        if (!feed.feedUrl.trim().startsWith("https://", ignoreCase = true)) {
            return@withContext ExternalFeedFetchResult.Failure("URL must start with https://")
        }
        if (feed.accessMode != "PUBLIC") {
            return@withContext ExternalFeedFetchResult.Failure("Protected feeds require a secure proxy; only PUBLIC HTTPS preview is direct.")
        }
        fetchSingle(feed, formatPreference)
    }

    private fun fetchSingle(feed: SignalFeedDoc, formatPreference: String): ExternalFeedFetchResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(feed.feedUrl.trim())
            conn = (url.openConnection() as? HttpURLConnection)
                ?: return ExternalFeedFetchResult.Failure("Unable to open HTTPS connection.")
            conn.requestMethod = "GET"
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            conn.setRequestProperty("Accept", "application/json, text/plain")
            val code = conn.responseCode
            if (code !in 200..299) {
                return ExternalFeedFetchResult.Failure("HTTP $code error from source.", httpCode = code)
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(1024)
                var total = 0
                while (total < 16384) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    sb.append(buf, 0, read)
                    total += read
                }
                sb.toString().trim()
            }
            if (body.isBlank()) {
                return ExternalFeedFetchResult.Failure("Empty response from external source.", httpCode = code)
            }
            val parsed = parseBody(
                body = body,
                sourceName = feed.name.ifBlank { "External Feed" },
                formatPreference = formatPreference
            )
            if (parsed != null) {
                ExternalFeedFetchResult.Success(parsed, httpCode = code)
            } else {
                ExternalFeedFetchResult.Failure(
                    "Response format did not contain a valid BIG/SMALL signal ($formatPreference).",
                    httpCode = code
                )
            }
        } catch (e: Exception) {
            ExternalFeedFetchResult.Failure(e.localizedMessage ?: "Connection failed.")
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseBody(
        body: String,
        sourceName: String,
        formatPreference: String
    ): AuthorizedFeedSignal? {
        val nowTime = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        when (formatPreference.uppercase(Locale.US)) {
            "JSON_OBJECT" -> return parseJsonObject(body, sourceName, nowTime)
            "JSON_ARRAY" -> return parseJsonArray(body, sourceName, nowTime)
            "PLAIN_TEXT" -> return parsePlainText(body, sourceName, nowTime)
            else -> {
                parseJsonObject(body, sourceName, nowTime)?.let { return it }
                parseJsonArray(body, sourceName, nowTime)?.let { return it }
                return parsePlainText(body, sourceName, nowTime)
            }
        }
    }

    private fun parseJsonObject(body: String, sourceName: String, fallbackTime: String): AuthorizedFeedSignal? =
        runCatching {
            val obj = JSONObject(body)
            extractSignalFromJsonObject(obj, sourceName, fallbackTime, "JSON_OBJECT")
        }.getOrNull()

    private fun parseJsonArray(body: String, sourceName: String, fallbackTime: String): AuthorizedFeedSignal? =
        runCatching {
            val arr = JSONArray(body)
            if (arr.length() == 0) return@runCatching null
            val first = arr.optJSONObject(0) ?: return@runCatching null
            extractSignalFromJsonObject(first, sourceName, fallbackTime, "JSON_ARRAY")
        }.getOrNull()

    private fun extractSignalFromJsonObject(
        obj: JSONObject,
        sourceName: String,
        fallbackTime: String,
        formatUsed: String
    ): AuthorizedFeedSignal? {
        val sigRaw = obj.optString(
            "signal",
            obj.optString("prediction", obj.optString("result", ""))
        ).trim().uppercase(Locale.US)

        val sig = when {
            sigRaw.contains("BIG") -> "BIG"
            sigRaw.contains("SMALL") -> "SMALL"
            else -> return null
        }
        val period = obj.optString(
            "period",
            obj.optString("periodId", obj.optString("roundId", obj.optString("issueNumber", "N/A")))
        ).trim().take(40).ifBlank { "N/A" }

        val timeStr = obj.optString(
            "time",
            obj.optString("timestamp", obj.optString("signalTime", fallbackTime))
        ).trim().take(32).ifBlank { fallbackTime }

        val conf = obj.optInt("confidence", 0).let { if (it in 1..100) it else 65 }
        val note = obj.optString("note", "Incoming $formatUsed signal").trim().take(160)

        return AuthorizedFeedSignal(
            signal = sig,
            confidence = conf,
            sourceName = sourceName,
            periodId = period,
            signalTime = timeStr,
            formatUsed = formatUsed,
            rawNote = note
        )
    }

    private fun parsePlainText(body: String, sourceName: String, fallbackTime: String): AuthorizedFeedSignal? {
        val upper = body.uppercase(Locale.US)
        val sig = when {
            upper.contains("BIG") && !upper.contains("SMALL") -> "BIG"
            upper.contains("SMALL") && !upper.contains("BIG") -> "SMALL"
            else -> return null
        }
        val periodMatch = Regex("\\b\\d{6,20}\\b").find(body)?.value ?: "N/A"
        return AuthorizedFeedSignal(
            signal = sig,
            confidence = 60,
            sourceName = sourceName,
            periodId = periodMatch,
            signalTime = fallbackTime,
            formatUsed = "PLAIN_TEXT",
            rawNote = body.take(120)
        )
    }
}
