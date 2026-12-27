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
    val awayScore: Int?
) {
    val category: MatchCategory
        get() = MatchCategory.from(status)
}

enum class MatchCategory {
    LIVE,
    UPCOMING,
    FINISHED;

    companion object {
        fun from(status: String): MatchCategory {
            val normalized = status.trim().lowercase()
            return when (normalized) {
                "live", "1h", "2h", "ht", "in play", "مباشر" -> LIVE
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

data class MatchLoadResult(
    val matches: List<MatchItem>,
    val isOffline: Boolean
)
