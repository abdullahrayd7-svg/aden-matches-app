package com.example.livestreamapp

import android.content.Context
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class MatchRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences =
        appContext.getSharedPreferences("match_data", Context.MODE_PRIVATE)
    private val matchesUrl = "https://abdullahrayd7-svg.github.io/aden-matches-app/matches.json"

    @Throws(IOException::class)
    fun loadMatches(): MatchLoadResult {
        var dataError: Exception? = null
        val remoteJson = try {
            downloadMatches()
        } catch (error: IOException) {
            dataError = error
            null
        }

        if (remoteJson != null) {
            val remoteMatches = parseOrNull(remoteJson)
            if (remoteMatches != null) {
                preferences.edit().putString(CACHED_MATCHES, remoteJson).apply()
                return MatchLoadResult(remoteMatches, isOffline = false)
            }
        }

        val cachedJson = preferences.getString(CACHED_MATCHES, null)
        if (cachedJson != null) {
            val cachedMatches = parseOrNull(cachedJson)
            if (cachedMatches != null) {
                return MatchLoadResult(cachedMatches, isOffline = true)
            }
        }

        val bundledJson = try {
            appContext.assets.open("matches.json").bufferedReader().use { it.readText() }
        } catch (error: IOException) {
            throw IOException("Unable to read bundled match data", dataError ?: error)
        }
        val bundledMatches = parseOrNull(bundledJson)
            ?: throw IOException("Bundled match data is invalid", dataError)
        return MatchLoadResult(bundledMatches, isOffline = true)
    }

    private fun downloadMatches(): String {
        val connection = URL(matchesUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = NETWORK_TIMEOUT_MS
        connection.readTimeout = NETWORK_TIMEOUT_MS
        connection.requestMethod = "GET"
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseOrNull(json: String): List<MatchItem>? = try {
        parseMatches(json)
    } catch (_: JSONException) {
        null
    }

    @Throws(JSONException::class)
    private fun parseMatches(json: String): List<MatchItem> {
        val matches = JSONObject(json).optJSONArray("matches")
            ?: throw JSONException("Missing matches array")
        return List(matches.length()) { index ->
            val match = matches.getJSONObject(index)
            MatchItem(
                id = match.optString("id", "match_$index"),
                league = match.optString("league", "كرة قدم"),
                teamHome = match.optString("team_home", "فريق 1"),
                teamAway = match.optString("team_away", "فريق 2"),
                time = match.optString("time", "--:--"),
                date = match.optString("date", ""),
                status = match.optString("status", "مجدولة"),
                stadium = match.optString("stadium", ""),
                homeScore = match.optString("home_score").toIntOrNull(),
                awayScore = match.optString("away_score").toIntOrNull()
            )
        }
    }

    private companion object {
        const val CACHED_MATCHES = "matches_json"
        const val NETWORK_TIMEOUT_MS = 8_000
    }
}
