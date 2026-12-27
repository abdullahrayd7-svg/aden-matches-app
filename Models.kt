package com.example.livestreamapp

import java.io.Serializable

data class RemoteConfig(
    val app_version: Int = 1,
    val update_url: String? = null,
    val matches: List<MatchItem> = emptyList(),
    val channels: List<ChannelItem> = emptyList()
)

data class MatchItem(
    val id: String,
    val league: String,
    val team_home: String,
    val team_away: String,
    val time: String,
    val status: String,
    val channel_id: String? = null
)

data class ChannelItem(
    val id: String,
    val name: String,
    val category: String,
    val streams: List<StreamQuality>
) : Serializable

data class StreamQuality(
    val quality: String,
    val url: String
) : Serializable

data class SportsDbResponse(
    val events: List<SportsDbEvent>?
)

data class SportsDbEvent(
    val idEvent: String?,
    val strLeague: String?,
    val strHomeTeam: String?,
    val strAwayTeam: String?,
    val strTime: String?,
    val strStatus: String?
)
