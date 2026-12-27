package com.example.livestreamapp

data class StreamOption(
    val quality: String,
    val url: String
)

data class ChannelItem(
    val id: String,
    val name: String,
    val category: String,
    val streams: List<StreamOption>
)

data class MatchItem(
    val id: String,
    val league: String,
    val teamHome: String,
    val teamAway: String,
    val time: String,
    val status: String,
    val channelId: String?
)

sealed class FeedRow {
    data class SectionHeader(val title: String) : FeedRow()
    data class MatchRow(val match: MatchItem) : FeedRow()
    data class ChannelRow(val channel: ChannelItem) : FeedRow()
}
