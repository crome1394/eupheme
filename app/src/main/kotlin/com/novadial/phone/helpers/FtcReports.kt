package com.novadial.phone.helpers

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

/**
 * Downloads the FTC's Do Not Call reports (numbers people reported for unwanted calls) into
 * [SpamReports]. The FTC API pages 50 reports at a time and a free api.data.gov key allows about
 * 1,000 requests an hour, so a run stops after [REQUEST_BUDGET] requests and the next goes on
 * from there. Only the key and the dates asked for are sent, over HTTPS; the key is never logged.
 */
object FtcReports {
    private const val ENDPOINT = "https://api.ftc.gov/v0/dnc-complaints"
    private const val PAGE_SIZE = 50
    private const val REQUEST_BUDGET = 900
    private const val TIMEOUT_MS = 20_000
    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val HTTP_FORBIDDEN = 403

    // Reports for a day keep arriving for a few days (weekends are posted on Monday).
    private const val DAYS_UNTIL_FINAL = 5L

    enum class Result { DONE, MORE_TO_DO, BAD_KEY, RATE_LIMITED, NETWORK_ERROR }

    fun update(context: Context, apiKey: String, today: LocalDate = LocalDate.now()): Result {
        val store = SpamReports.get(context)
        store.prune(today)
        var requests = 0
        // Newest days first, so warnings are useful before the whole window is in.
        for (age in 0 until SpamReports.WINDOW_DAYS) {
            val day = today.minusDays(age.toLong())
            var (fetched, final) = store.progress(day)
            if (final) continue
            while (true) {
                if (requests >= REQUEST_BUDGET) return Result.MORE_TO_DO
                requests++
                val numbers = try {
                    fetchPage(apiKey, day, fetched)
                } catch (e: HttpError) {
                    return when (e.code) {
                        HTTP_FORBIDDEN -> Result.BAD_KEY
                        HTTP_TOO_MANY_REQUESTS -> Result.RATE_LIMITED
                        else -> Result.NETWORK_ERROR
                    }
                } catch (e: IOException) {
                    return Result.NETWORK_ERROR
                }
                fetched += numbers.size
                val lastPage = numbers.size < PAGE_SIZE
                final = lastPage && age >= DAYS_UNTIL_FINAL
                store.addPage(day, numbers, fetched, final)
                if (lastPage) break
            }
        }
        return Result.DONE
    }

    private class HttpError(val code: Int) : IOException("HTTP $code")

    private fun fetchPage(apiKey: String, day: LocalDate, offset: Int): List<String> {
        // The key goes in a header, not the address, which servers and proxies tend to log.
        val query = listOf(
            "created_date" to "\"$day\"",
            "items_per_page" to PAGE_SIZE.toString(),
            "offset" to offset.toString(),
            "sort_order" to "ASC"
        ).joinToString("&") { (name, value) -> "$name=${URLEncoder.encode(value, "UTF-8")}" }
        val connection = URL("$ENDPOINT?$query").openConnection() as HttpURLConnection
        try {
            connection.setRequestProperty("X-Api-Key", apiKey)
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw HttpError(connection.responseCode)
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return parseNumbers(body)
        } finally {
            connection.disconnect()
        }
    }

    /** The reported numbers in one page of the API's answer. */
    fun parseNumbers(body: String): List<String> {
        val data = (Json.parseToJsonElement(body) as? JsonObject)?.get("data") as? JsonArray ?: return emptyList()
        return data.mapNotNull { item ->
            val attributes = (item as? JsonObject)?.get("attributes") as? JsonObject
            (attributes?.get("company-phone-number") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }
    }
}
