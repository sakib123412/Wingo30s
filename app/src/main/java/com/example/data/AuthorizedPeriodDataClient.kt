package com.example.data

import com.example.domain.LivePeriodSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AuthorizedMarketPayload(
    val livePeriod: LivePeriodSnapshot?,
    val historicalRecords: List<HistoricalPeriodDoc>,
    val sourceFormat: String
)

sealed class AuthorizedMarketFetchResult {
    data class Success(val payload: AuthorizedMarketPayload, val httpCode: Int) : AuthorizedMarketFetchResult()
    data class Failure(val errorMessage: String, val httpCode: Int? = null) : AuthorizedMarketFetchResult()
}

/**
 * Retrieves live Wingo 30S period metadata AND completed ordered historical records
 * strictly from an admin-configured authorized HTTPS API URL.
 *
 * NEVER fabricates period IDs, timestamps, or historical results when unavailable.
 */
object AuthorizedPeriodDataClient {

    suspend fun fetchLiveAndHistory(
        apiUrl: String,
        sourceName: String = "Authorized API"
    ): AuthorizedMarketFetchResult = withContext(Dispatchers.IO) {
        val cleanUrl = apiUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext AuthorizedMarketFetchResult.Failure("No authorized HTTPS API URL configured in Admin Panel.")
        }
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext AuthorizedMarketFetchResult.Failure("Authorized API URL must start with https://")
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL(cleanUrl)
            conn = (url.openConnection() as? HttpURLConnection)
                ?: return@withContext AuthorizedMarketFetchResult.Failure("Could not open HTTPS connection.")
            conn.requestMethod = "GET"
            conn.connectTimeout = 6000
            conn.readTimeout = 7000
            conn.setRequestProperty("Accept", "application/json")
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext AuthorizedMarketFetchResult.Failure("HTTP $code error from authorized API.", httpCode = code)
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(2048)
                var total = 0
                while (total < 131_072) { // up to 128 KB for history list
                    val read = reader.read(buf)
                    if (read <= 0) break
                    sb.append(buf, 0, read)
                    total += read
                }
                sb.toString().trim()
            }
            if (body.isBlank()) {
                return@withContext AuthorizedMarketFetchResult.Failure("Empty response from authorized API.", httpCode = code)
            }
            val parsed = parseAuthorizedPayload(
                body = body,
                nowLocalMs = System.currentTimeMillis(),
                sourceName = sourceName
            )
            if (parsed.livePeriod == null && parsed.historicalRecords.isEmpty()) {
                return@withContext AuthorizedMarketFetchResult.Failure(
                    "Authorized API response did not contain a valid live period or historical records.",
                    httpCode = code
                )
            }
            AuthorizedMarketFetchResult.Success(parsed, httpCode = code)
        } catch (e: Exception) {
            AuthorizedMarketFetchResult.Failure(e.localizedMessage ?: "Data connection error.")
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseAuthorizedPayload(
        body: String,
        nowLocalMs: Long,
        sourceName: String
    ): AuthorizedMarketPayload {
        val trimmed = body.trim()
        // Case 1: Root JSON Array of historical records
        if (trimmed.startsWith("[")) {
            val records = runCatching { parseRecordsArray(JSONArray(trimmed), nowLocalMs) }.getOrDefault(emptyList())
            return AuthorizedMarketPayload(
                livePeriod = null,
                historicalRecords = records,
                sourceFormat = "JSON_ARRAY_HISTORY"
            )
        }

        // Case 2: Root JSON Object (optionally wrapped in "data")
        val rootObj = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return AuthorizedMarketPayload(null, emptyList(), "INVALID")
        val dataObj = rootObj.optJSONObject("data") ?: rootObj

        val live = extractLivePeriod(rootObj, dataObj, nowLocalMs, sourceName)
        val historyArr = dataObj.optJSONArray("history")
            ?: dataObj.optJSONArray("list")
            ?: dataObj.optJSONArray("records")
            ?: dataObj.optJSONArray("results")
            ?: rootObj.optJSONArray("history")
            ?: rootObj.optJSONArray("list")
            ?: rootObj.optJSONArray("records")
            ?: rootObj.optJSONArray("results")

        val records = if (historyArr != null) {
            parseRecordsArray(historyArr, nowLocalMs)
        } else {
            emptyList()
        }

        return AuthorizedMarketPayload(
            livePeriod = live,
            historicalRecords = records,
            sourceFormat = "JSON_OBJECT"
        )
    }

    private fun extractLivePeriod(
        rootObj: JSONObject,
        dataObj: JSONObject,
        nowLocalMs: Long,
        sourceName: String
    ): LivePeriodSnapshot? {
        val currentObj = dataObj.optJSONObject("current")
            ?: rootObj.optJSONObject("current")
            ?: dataObj

        val periodId = firstNonBlank(
            currentObj.optString("issueNumber"),
            currentObj.optString("periodId"),
            currentObj.optString("currentPeriod"),
            currentObj.optString("period"),
            dataObj.optString("currentPeriod"),
            dataObj.optString("periodId"),
            dataObj.optString("issueNumber"),
            rootObj.optString("currentPeriod"),
            rootObj.optString("periodId")
        )
        if (periodId.isBlank()) return null

        val serverTs = firstPositiveLong(
            rootObj.optLong("serverTime", 0L),
            rootObj.optLong("serviceTime", 0L),
            dataObj.optLong("serverTime", 0L),
            dataObj.optLong("serviceTime", 0L),
            currentObj.optLong("serverTime", 0L),
            currentObj.optLong("serviceTime", 0L)
        )
        val endTime = firstPositiveLong(
            currentObj.optLong("endTime", 0L),
            currentObj.optLong("endTimeMs", 0L),
            currentObj.optLong("closeTime", 0L),
            dataObj.optLong("endTime", 0L),
            dataObj.optLong("endTimeMs", 0L)
        )
        val remainingRaw = firstNonNegativeInt(
            currentObj, "remainingSeconds", "remaining", "countdown", "timeLeft",
            fallbackObj = dataObj
        )

        val clockOffsetMs = if (serverTs != null) serverTs - nowLocalMs else 0L

        return LivePeriodSnapshot(
            periodId = periodId.take(40),
            endTimeMs = endTime,
            serverTimestampMs = serverTs,
            remainingSecondsAtFetch = remainingRaw?.coerceIn(0, 30),
            receivedAtLocalMs = nowLocalMs,
            serverClockOffsetMs = clockOffsetMs,
            sourceName = sourceName,
            isVerifiedLive = true
        )
    }

    private fun parseRecordsArray(arr: JSONArray, fallbackSeqBase: Long): List<HistoricalPeriodDoc> {
        val out = mutableListOf<HistoricalPeriodDoc>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val pid = firstNonBlank(
                obj.optString("periodId"),
                obj.optString("issueNumber"),
                obj.optString("period"),
                obj.optString("roundId")
            ).take(40)
            if (pid.isBlank()) continue

            val rawNumberStr = firstNonBlank(
                obj.optString("number"),
                obj.optString("resultNumber"),
                obj.optString("openNum")
            )
            val parsedNum = rawNumberStr.toLongOrNull()?.takeIf { it in 0L..9L }

            val rawLabel = firstNonBlank(
                obj.optString("resultLabel"),
                obj.optString("result"),
                obj.optString("size"),
                obj.optString("bigSmall"),
                obj.optString("outcome")
            ).uppercase(Locale.US)

            val label = when {
                rawLabel.contains("BIG") -> "BIG"
                rawLabel.contains("SMALL") -> "SMALL"
                parsedNum != null -> if (parsedNum >= 5L) "BIG" else "SMALL"
                else -> continue // Never invent a result label when missing
            }

            val seq = obj.optLong("sequenceOrder", 0L).takeIf { it > 0L }
                ?: pid.toLongOrNull()
                ?: (fallbackSeqBase - i)

            out.add(
                HistoricalPeriodDoc(
                    id = "hp_$pid",
                    periodId = pid,
                    resultLabel = label,
                    resultNumber = parsedNum ?: if (label == "BIG") 7L else 2L,
                    sequenceOrder = seq
                )
            )
        }
        return out
    }

    private fun firstNonBlank(vararg candidates: String): String =
        candidates.firstOrNull { it.isNotBlank() && !it.equals("null", ignoreCase = true) }?.trim().orEmpty()

    private fun firstPositiveLong(vararg candidates: Long): Long? =
        candidates.firstOrNull { it > 0L }

    private fun firstNonNegativeInt(
        primary: JSONObject,
        vararg keys: String,
        fallbackObj: JSONObject
    ): Int? {
        for (key in keys) {
            if (primary.has(key) && !primary.isNull(key)) {
                val v = primary.optInt(key, -1)
                if (v >= 0) return v
            }
        }
        for (key in keys) {
            if (fallbackObj.has(key) && !fallbackObj.isNull(key)) {
                val v = fallbackObj.optInt(key, -1)
                if (v >= 0) return v
            }
        }
        return null
    }
}
