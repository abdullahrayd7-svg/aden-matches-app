package com.example.livestreamapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private val configUrl = "https://abdullahrayd7-svg.github.io/aden-matches-app/channels.json"
    private val matchesUrl = "https://abdullahrayd7-svg.github.io/aden-matches-app/matches-today.json"

    private lateinit var adapter: FeedAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private var channelsMap = mapOf<String, ChannelItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        swipeRefresh = findViewById(R.id.swipeRefresh)
        val recycler = findViewById<RecyclerView>(R.id.recyclerFeed)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = FeedAdapter(
            onMatchClick = { match ->
                val ch = match.channelId?.let { channelsMap[it] } ?: channelsMap.values.firstOrNull()
                val url = ch?.streams?.firstOrNull()?.url
                if (url != null) openPlayer(url)
                else Toast.makeText(this, "لا يوجد رابط بث لهذه المباراة", Toast.LENGTH_SHORT).show()
            },
            onChannelClick = { channel ->
                val url = channel.streams.firstOrNull()?.url
                if (url != null) openPlayer(url)
                else Toast.makeText(this, "لا يوجد رابط بث متاح", Toast.LENGTH_SHORT).show()
            }
        )
        recycler.adapter = adapter

        swipeRefresh.setOnRefreshListener { loadData() }
        loadData()
    }

    private fun openPlayer(url: String) {
        startActivity(Intent(this, PlayerActivity::class.java).putExtra("STREAM_URL", url))
    }

    private fun loadData() {
        swipeRefresh.isRefreshing = true
        thread {
            try {
                val configText = URL(configUrl).readText()
                val configJson = JSONObject(configText)

                val chList = mutableListOf<ChannelItem>()
                val chArray = configJson.optJSONArray("channels")
                if (chArray != null) {
                    for (i in 0 until chArray.length()) {
                        val obj = chArray.getJSONObject(i)
                        val streams = mutableListOf<StreamOption>()
                        val stArr = obj.optJSONArray("streams")
                        if (stArr != null) {
                            for (j in 0 until stArr.length()) {
                                val st = stArr.getJSONObject(j)
                                streams.add(
                                    StreamOption(
                                        quality = st.optString("quality", "HD"),
                                        url = st.optString("url", "")
                                    )
                                )
                            }
                        }
                        chList.add(
                            ChannelItem(
                                id = obj.optString("id", "ch_$i"),
                                name = obj.optString("name", "قناة"),
                                category = obj.optString("category", "رياضة"),
                                streams = streams
                            )
                        )
                    }
                }
                channelsMap = chList.associateBy { it.id }

                val matches = mutableListOf<MatchItem>()
                try {
                    val mText = URL(matchesUrl).readText()
                    val mJson = JSONObject(mText)
                    val mArr = mJson.optJSONArray("matches")
                    if (mArr != null) {
                        for (i in 0 until mArr.length()) {
                            val obj = mArr.getJSONObject(i)
                            matches.add(
                                MatchItem(
                                    id = obj.optString("id", "m_$i"),
                                    league = obj.optString("league", "كرة قدم"),
                                    teamHome = obj.optString("team_home", "فريق 1"),
                                    teamAway = obj.optString("team_away", "فريق 2"),
                                    time = obj.optString("time", "--:--"),
                                    status = obj.optString("status", "مجدولة"),
                                    channelId = if (obj.isNull("channel_id")) null else obj.optString("channel_id")
                                )
                            )
                        }
                    }
                } catch (_: Exception) {
                    val fallbackArr = configJson.optJSONArray("matches")
                    if (fallbackArr != null) {
                        for (i in 0 until fallbackArr.length()) {
                            val obj = fallbackArr.getJSONObject(i)
                            matches.add(
                                MatchItem(
                                    id = obj.optString("id", "m_$i"),
                                    league = obj.optString("league", "كرة قدم"),
                                    teamHome = obj.optString("team_home", "فريق 1"),
                                    teamAway = obj.optString("team_away", "فريق 2"),
                                    time = obj.optString("time", "--:--"),
                                    status = obj.optString("status", "مجدولة"),
                                    channelId = if (obj.isNull("channel_id")) null else obj.optString("channel_id")
                                )
                            )
                        }
                    }
                }

                val rows = mutableListOf<FeedRow>()
                if (matches.isNotEmpty()) {
                    rows.add(FeedRow.SectionHeader("مباريات اليوم"))
                    matches.forEach { rows.add(FeedRow.MatchRow(it)) }
                }
                if (chList.isNotEmpty()) {
                    rows.add(FeedRow.SectionHeader("القنوات المباشرة"))
                    chList.forEach { rows.add(FeedRow.ChannelRow(it)) }
                }

                runOnUiThread {
                    adapter.submitList(rows)
                    swipeRefresh.isRefreshing = false
                }
            } catch (e: Exception) {
                runOnUiThread {
                    swipeRefresh.isRefreshing = false
                    Toast.makeText(this, "تعذر تحميل البيانات: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
