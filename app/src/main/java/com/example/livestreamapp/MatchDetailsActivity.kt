package com.example.livestreamapp

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MatchDetailsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_match_details)

        findViewById<TextView>(R.id.detailLeague).text =
            getString(R.string.match_league) + ": " + extra(EXTRA_LEAGUE)
        findViewById<TextView>(R.id.detailTeams).text =
            "${extra(EXTRA_HOME)}  ×  ${extra(EXTRA_AWAY)}"
        val homeScore = intent.getIntExtra(EXTRA_HOME_SCORE, -1)
        val awayScore = intent.getIntExtra(EXTRA_AWAY_SCORE, -1)
        findViewById<TextView>(R.id.detailScore).text = if (homeScore >= 0 && awayScore >= 0) {
            getString(R.string.match_score, homeScore, awayScore)
        } else {
            getString(R.string.unknown_value)
        }
        findViewById<TextView>(R.id.detailStatus).text =
            getString(R.string.match_status) + ": " + extra(EXTRA_STATUS)
        val dateAndTime = listOf(
            intent.getStringExtra(EXTRA_DATE),
            intent.getStringExtra(EXTRA_TIME)
        ).filterNot { it.isNullOrBlank() }.joinToString(" • ")
        findViewById<TextView>(R.id.detailKickoff).text =
            getString(R.string.match_scheduled) + ": " +
                (dateAndTime.ifBlank { getString(R.string.unknown_value) })
        findViewById<TextView>(R.id.detailVenue).text =
            getString(R.string.match_venue) + ": " + extra(EXTRA_STADIUM)
        findViewById<android.view.View>(R.id.backButton).setOnClickListener { finish() }
    }

    private fun extra(key: String): String =
        intent.getStringExtra(key)?.takeIf { it.isNotBlank() } ?: getString(R.string.unknown_value)

    companion object {
        const val EXTRA_LEAGUE = "league"
        const val EXTRA_HOME = "team_home"
        const val EXTRA_AWAY = "team_away"
        const val EXTRA_TIME = "time"
        const val EXTRA_DATE = "date"
        const val EXTRA_STATUS = "status"
        const val EXTRA_STADIUM = "stadium"
        const val EXTRA_HOME_SCORE = "home_score"
        const val EXTRA_AWAY_SCORE = "away_score"
    }
}
