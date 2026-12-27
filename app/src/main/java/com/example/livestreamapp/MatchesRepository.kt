package com.example.livestreamapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class MatchesRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences =
        appContext.getSharedPreferences("match_data", Context.MODE_PRIVATE)

    @Throws(IOException::class)
    fun loadData(): MatchLoadResult {
        val channels = loadResource(
            CHANNELS_URL,
            CACHED_CHANNELS,
            "channels.json",
            ::parseChannelCatalog
        )
        val matches = loadResource(
            MATCHES_URL,
            CACHED_MATCHES,
            "matches.json"
        ) { parseMatches(it, channels.value) }
        val standings = loadResource(
            STANDINGS_URL,
            CACHED_STANDINGS,
            "standings.json",
            ::parseStandings
        )

        return MatchLoadResult(
            matches = matches.value,
            standings = standings.value,
            isOffline = channels.isOffline || matches.isOffline || standings.isOffline
        )
    }

    private fun <T> loadResource(
        url: String,
        cacheKey: String,
        assetName: String,
        parse: (String) -> T
    ): LoadedResource<T> {
        var sourceError: Exception? = null
        val remoteJson = try {
            download(url)
        } catch (error: IOException) {
            sourceError = error
            null
        }

        if (remoteJson != null) {
            try {
                val value = parse(remoteJson)
                preferences.edit().putString(cacheKey, remoteJson).apply()
                return LoadedResource(value, isOffline = false)
            } catch (error: JSONException) {
                sourceError = IOException("Remote $assetName is invalid", error)
            }
        }

        val cachedJson = preferences.getString(cacheKey, null)
        if (cachedJson != null) {
            try {
                return LoadedResource(parse(cachedJson), isOffline = true)
            } catch (error: JSONException) {
                sourceError = IOException("Cached $assetName is invalid", error)
            }
        }

        val bundledJson = try {
            appContext.assets.open(assetName).bufferedReader().use { it.readText() }
        } catch (error: IOException) {
            throw IOException("Unable to read bundled $assetName", sourceError ?: error)
        }

        return try {
            LoadedResource(parse(bundledJson), isOffline = true)
        } catch (error: JSONException) {
            throw IOException("Bundled $assetName is invalid", sourceError ?: error)
        }
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = NETWORK_TIMEOUT_MS
        connection.readTimeout = NETWORK_TIMEOUT_MS
        connection.requestMethod = "GET"
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    @Throws(JSONException::class)
    private fun parseChannelCatalog(json: String): ChannelCatalog {
        val root = JSONObject(json)
        val channelsJson = root.optJSONArray("channels")
            ?: throw JSONException("Missing channels array")
        val channels = List(channelsJson.length()) { index ->
            parseChannel(channelsJson.getJSONObject(index), index)
        }
        return ChannelCatalog(
            channels = channels,
            matchChannels = root.optJSONObject("matchChannels") ?: JSONObject(),
            matches = root.optJSONArray("matches") ?: JSONArray()
        )
    }

    @Throws(JSONException::class)
    private fun parseMatches(json: String, catalog: ChannelCatalog): List<MatchItem> {
        val matchesJson = JSONObject(json).optJSONArray("matches")
            ?: throw JSONException("Missing matches array")

        return List(matchesJson.length()) { index ->
            val match = matchesJson.getJSONObject(index)
            val id = firstString(match, "id", "matchId") ?: "match_$index"
            val home = firstString(match, "homeTeam", "team_home", "home") ?: "فريق 1"
            val away = firstString(match, "awayTeam", "team_away", "away") ?: "فريق 2"
            val utcDate = firstString(match, "utcDate")
            val localDateTime = utcDate?.let(::formatAdenDateTime)
            val score = match.optJSONObject("score")
                ?.optJSONObject("fullTime")
                ?: match.optJSONObject("score")

            MatchItem(
                id = id,
                league = firstString(match, "competition", "league") ?: "كرة قدم",
                teamHome = home,
                teamAway = away,
                time = localDateTime?.second
                    ?: firstString(match, "time")
                    ?: "--:--",
                date = localDateTime?.first
                    ?: firstString(match, "date")
                    ?: "",
                status = firstString(match, "status") ?: "مجدولة",
                stadium = firstString(match, "stadium", "venue") ?: "",
                homeScore = readInt(score, "home") ?: readInt(match, "home_score"),
                awayScore = readInt(score, "away") ?: readInt(match, "away_score"),
                channels = resolveChannels(match, id, home, away, catalog)
            )
        }
    }

    @Throws(JSONException::class)
    private fun parseStandings(json: String): List<StandingItem> {
        val root = JSONObject(json)
        val rows = root.optJSONArray("standings")
            ?: throw JSONException("Missing standings array")
        val items = mutableListOf<StandingItem>()
        for (index in 0 until rows.length()) {
            val rowOrBlock = rows.getJSONObject(index)
            val table = rowOrBlock.optJSONArray("table")
            if (table != null) {
                if (rowOrBlock.optString("type") == "TOTAL") {
                    for (rowIndex in 0 until table.length()) {
                        items += parseStanding(table.getJSONObject(rowIndex))
                    }
                }
            } else {
                items += parseStanding(rowOrBlock)
            }
        }
        return items.sortedBy { it.position }
    }

    private fun parseStanding(row: JSONObject): StandingItem {
        val teamValue = row.opt("team")
        val teamName = if (teamValue is JSONObject) {
            firstString(teamValue, "name", "shortName") ?: "—"
        } else {
            teamValue?.toString()?.takeIf { it != "null" } ?: "—"
        }
        return StandingItem(
            position = readInt(row, "position") ?: 0,
            team = teamName,
            played = readInt(row, "played", "playedGames") ?: 0,
            won = readInt(row, "won") ?: 0,
            draw = readInt(row, "draw") ?: 0,
            lost = readInt(row, "lost") ?: 0,
            points = readInt(row, "points") ?: 0
        )
    }

    private fun resolveChannels(
        match: JSONObject,
        matchId: String,
        home: String,
        away: String,
        catalog: ChannelCatalog
    ): List<ChannelItem> {
        val references = mutableListOf<Any>()
        collectReferences(match, references)

        catalog.matchChannels.opt(matchId)?.let { collectValue(it, references) }
        val teamKey = normalized("$home|$away")
        val keys = catalog.matchChannels.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (normalized(key) == teamKey) {
                catalog.matchChannels.opt(key)?.let { collectValue(it, references) }
            }
        }

        for (index in 0 until catalog.matches.length()) {
            val association = catalog.matches.optJSONObject(index) ?: continue
            val associatedId = firstString(association, "matchId", "id", "idEvent")
            val associatedHome = firstString(association, "homeTeam", "team_home")
            val associatedAway = firstString(association, "awayTeam", "team_away")
            val sameId = associatedId == matchId
            val sameTeams = associatedHome != null && associatedAway != null &&
                normalized("$associatedHome|$associatedAway") == teamKey
            if (sameId || sameTeams) collectReferences(association, references)
        }

        return references.mapNotNull { resolveChannel(it, catalog.channels) }
            .distinctBy { it.id.ifBlank { it.name.lowercase() } }
    }

    private fun collectReferences(source: JSONObject, result: MutableList<Any>) {
        for (key in CHANNEL_REFERENCE_KEYS) {
            source.opt(key)?.let { collectValue(it, result) }
        }
    }

    private fun collectValue(value: Any, result: MutableList<Any>) {
        when (value) {
            is JSONArray -> for (index in 0 until value.length()) {
                value.opt(index)?.let { result += it }
            }
            is String -> value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { result += it }
            JSONObject.NULL -> Unit
            else -> result += value
        }
    }

    private fun resolveChannel(reference: Any, channels: List<ChannelItem>): ChannelItem? {
        val refId: String
        val refName: String
        if (reference is JSONObject) {
            refId = firstString(reference, "id", "channelId", "channel_id") ?: ""
            refName = firstString(reference, "name", "channelName", "channel_name") ?: ""
            channels.firstOrNull {
                (refId.isNotBlank() && it.id == refId) ||
                    (refName.isNotBlank() && it.name.equals(refName, ignoreCase = true))
            }?.let { return it }
            return if (reference.has("url") || reference.has("streams") ||
                reference.has("fallbackUrl") || reference.has("fallback_url")
            ) {
                parseChannel(reference, -1)
            } else {
                null
            }
        }

        val ref = reference.toString().trim()
        return channels.firstOrNull {
            it.id == ref || it.name.equals(ref, ignoreCase = true)
        }
    }

    @Throws(JSONException::class)
    private fun parseChannel(channel: JSONObject, index: Int): ChannelItem {
        val channelFallback = firstString(
            channel,
            "fallbackUrl",
            "fallback_url",
            "backupUrl",
            "backup_url"
        )
        val streamsJson = channel.optJSONArray("streams")
        val streams = mutableListOf<StreamItem>()
        if (streamsJson != null) {
            for (streamIndex in 0 until streamsJson.length()) {
                val stream = streamsJson.opt(streamIndex)
                when (stream) {
                    is JSONObject -> {
                        val url = firstString(
                            stream,
                            "url",
                            "streamUrl",
                            "stream_url",
                            "primaryUrl"
                        ) ?: continue
                        streams += StreamItem(
                            quality = firstString(stream, "quality", "name", "label")
                                ?: "البث ${streamIndex + 1}",
                            url = url,
                            fallbackUrl = firstString(
                                stream,
                                "fallbackUrl",
                                "fallback_url",
                                "backupUrl",
                                "backup_url"
                            ) ?: channelFallback
                        )
                    }
                    is String -> if (stream.isNotBlank()) {
                        streams += StreamItem(
                            quality = "البث ${streamIndex + 1}",
                            url = stream,
                            fallbackUrl = channelFallback
                        )
                    }
                }
            }
        }

        if (streams.isEmpty()) {
            val url = firstString(channel, "url", "streamUrl", "stream_url")
                ?: channelFallback
            if (url != null) {
                streams += StreamItem("البث", url, channelFallback?.takeIf { it != url })
            }
        }

        return ChannelItem(
            id = firstString(channel, "id", "channelId", "channel_id")
                ?: "inline_$index",
            name = firstString(channel, "name", "channelName", "channel_name")
                ?: "قناة البث",
            streams = streams
        )
    }

    private fun firstString(json: JSONObject, vararg keys: String): String? {
        for (key in keys) {
            val value = json.opt(key)
            if (value != null && value != JSONObject.NULL) {
                val text = value.toString().trim()
                if (text.isNotEmpty() && text != "null") return text
            }
        }
        return null
    }

    private fun readInt(json: JSONObject?, vararg keys: String): Int? {
        if (json == null) return null
        for (key in keys) {
            when (val value = json.opt(key)) {
                is Number -> return value.toInt()
                is String -> value.toIntOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun normalized(value: String): String =
        value.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun formatAdenDateTime(value: String): Pair<String, String>? {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        val date = patterns.firstNotNullOfOrNull { pattern ->
            val parser = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val position = ParsePosition(0)
            parser.parse(value, position)?.takeIf { position.index == value.length }
        } ?: return null

        val adenTimeZone = TimeZone.getTimeZone("Asia/Aden")
        val localDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = adenTimeZone }
            .format(date)
        val localTime = SimpleDateFormat("HH:mm", Locale.US)
            .apply { timeZone = adenTimeZone }
            .format(date)
        return localDate to localTime
    }

    private data class LoadedResource<T>(val value: T, val isOffline: Boolean)

    private data class ChannelCatalog(
        val channels: List<ChannelItem>,
        val matchChannels: JSONObject,
        val matches: JSONArray
    )

    private companion object {
        const val MATCHES_URL =
            "https://abdullahrayd7-svg.github.io/aden-matches-app/matches.json"
        const val STANDINGS_URL =
            "https://abdullahrayd7-svg.github.io/aden-matches-app/standings.json"
        const val CHANNELS_URL =
            "https://abdullahrayd7-svg.github.io/aden-matches-app/channels.json"
        const val CACHED_MATCHES = "matches_json"
        const val CACHED_STANDINGS = "standings_json"
        const val CACHED_CHANNELS = "channels_json"
        const val NETWORK_TIMEOUT_MS = 8_000
        val CHANNEL_REFERENCE_KEYS = listOf(
            "channelIds",
            "channel_ids",
            "channels",
            "channelId",
            "channel_id",
            "channel"
        )
    }
}
