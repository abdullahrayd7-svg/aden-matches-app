package com.example.livestreamapp

data class MatchItem(
    val id: String,
    val league: String,
    val teamHome: String,
    val teamAway: String,
    val time: String,
    val date: String,
    val status: String,
    val stadium: String,
    val homeScore: Int?,
    val awayScore: Int?,
    val channels: List<ChannelItem>
) {
    val category: MatchCategory
        get() = MatchCategory.from(status)
}

data class ChannelItem(
    val id: String,
    val name: String,
    val streams: List<StreamItem>
)

data class StreamItem(
    val quality: String,
    val url: String,
    val fallbackUrl: String?
)

data class StandingItem(
    val position: Int,
    val team: String,
    val played: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val points: Int
)

data class MatchLoadResult(
    val matches: List<MatchItem>,
    val standings: List<StandingItem>,
    val isOffline: Boolean
)

enum class MatchCategory {
    LIVE,
    UPCOMING,
    FINISHED;

    companion object {
        fun from(status: String): MatchCategory {
            val normalized = status.trim().lowercase()
            return when (normalized) {
                "live", "1h", "2h", "ht", "in play", "in_play", "مباشر" -> LIVE
                "ft", "aet", "pen", "finished", "match finished", "full time", "ended",
                "منتهية", "انتهت" -> FINISHED
                else -> UPCOMING
            }
        }
    }
}

enum class MatchFilter {
    ALL,
    LIVE,
    UPCOMING,
    FINISHED
}
