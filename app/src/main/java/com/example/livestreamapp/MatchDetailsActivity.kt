package com.example.livestreamapp

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray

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
        showChannels()
        findViewById<android.view.View>(R.id.backButton).setOnClickListener { finish() }
    }

    private fun showChannels() {
        val container = findViewById<LinearLayout>(R.id.channelContainer)
        val channels = try {
            JSONArray(intent.getStringExtra(EXTRA_CHANNELS) ?: "[]")
        } catch (_: org.json.JSONException) {
            JSONArray()
        }

        if (channels.length() == 0) {
            container.addView(TextView(this).apply {
                text = getString(R.string.no_match_channels)
                setTextColor(getColor(R.color.text_muted))
            })
            return
        }

        for (index in 0 until channels.length()) {
            val channel = channels.optJSONObject(index) ?: continue
            val channelName = channel.optString("name", getString(R.string.channel_name))
            val streams = channel.optJSONArray("streams") ?: JSONArray()
            for (streamIndex in 0 until streams.length()) {
                val stream = streams.optJSONObject(streamIndex) ?: continue
                val url = stream.optString("url").takeIf(String::isNotBlank) ?: continue
                val quality = stream.optString("quality", getString(R.string.stream_quality))
                val fallback = stream.optString("fallbackUrl")
                    .takeIf(String::isNotBlank)
                container.addView(Button(this).apply {
                    text = getString(R.string.play_channel, channelName, quality)
                    setOnClickListener {
                        startActivity(android.content.Intent(
                            this@MatchDetailsActivity,
                            PlayerActivity::class.java
                        ).apply {
                            putExtra(PlayerActivity.EXTRA_STREAM_URL, url)
                            fallback?.let { putExtra(PlayerActivity.EXTRA_FALLBACK_URL, it) }
                        })
                    }
                })
            }
        }
        if (container.childCount == 0) {
            container.addView(TextView(this).apply {
                text = getString(R.string.no_match_channels)
                setTextColor(getColor(R.color.text_muted))
            })
        }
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
        const val EXTRA_CHANNELS = "channels"
    }
}
