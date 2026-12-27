package com.example.livestreamapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.google.gson.Gson
import okhttp3.*
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val configUrl = "https://your-username.github.io/livestream-config/channels.json"
    private val currentAppVersion = 1

    private lateinit var tabLayout: TabLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var adapter: FeedAdapter

    private val client = OkHttpClient()
    private val gson = Gson()

    private var apiMatches: List<MatchItem> = emptyList()
    private var fallbackMatches: List<MatchItem> = emptyList()
    private var channelsList: List<ChannelItem> = emptyList()
    private var currentTabIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tabLayout = findViewById(R.id.tabLayout)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = FeedAdapter(emptyList()) { handleRowClick(it) }
        recyclerView.adapter = adapter

        loadCachedConfig()
        setupTabs()
        fetchChannelsConfig()
        fetchTodayMatches()
    }

    private fun setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("المباريات"))
        tabLayout.addTab(tabLayout.newTab().setText("القنوات"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTabIndex = tab.position
                renderCurrentTab()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = renderCurrentTab()
        })
    }

    private fun loadCachedConfig() {
        val prefs = getSharedPreferences("cache_prefs", Context.MODE_PRIVATE)
        val cachedJson = prefs.getString("channels_json", null) ?: return
        try {
            val config = gson.fromJson(cachedJson, RemoteConfig::class.java)
            channelsList = config.channels
            fallbackMatches = config.matches
            renderCurrentTab()
        } catch (_: Exception) {
        }
    }

    private fun fetchChannelsConfig() {
        progressBar.visibility = View.VISIBLE
        client.newCall(Request.Builder().url(configUrl).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread { progressBar.visibility = View.GONE }
            }

            override fun onResponse(call: Call, response: Response) {
                val json = response.body?.string() ?: return
                try {
                    val config = gson.fromJson(json, RemoteConfig::class.java)
                    getSharedPreferences("cache_prefs", Context.MODE_PRIVATE)
                        .edit().putString("channels_json", json).apply()

                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        channelsList = config.channels
                        fallbackMatches = config.matches
                        if (config.app_version > currentAppVersion && !config.update_url.isNullOrEmpty()) {
                            showUpdateDialog(config.update_url)
                        }
                        renderCurrentTab()
                    }
                } catch (_: Exception) {
                    runOnUiThread { progressBar.visibility = View.GONE }
                }
            }
        })
    }

    private fun fetchTodayMatches() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val apiUrl = "https://www.thesportsdb.com/api/v1/json/123/eventsday.php?d=$today&s=Soccer"

        client.newCall(Request.Builder().url(apiUrl).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = Unit

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: return
                try {
                    val parsed = gson.fromJson(body, SportsDbResponse::class.java)
                    val events = parsed.events.orEmpty()
                    val mapped = events.mapIndexed { idx, ev ->
                        MatchItem(
                            id = ev.idEvent ?: "ev_$idx",
                            league = ev.strLeague ?: "كرة قدم",
                            team_home = ev.strHomeTeam ?: "فريق 1",
                            team_away = ev.strAwayTeam ?: "فريق 2",
                            time = ev.strTime?.take(5) ?: "--:--",
                            status = ev.strStatus?.ifBlank { "مجدولة" } ?: "مجدولة",
                            channel_id = null
                        )
                    }
                    runOnUiThread {
                        if (mapped.isNotEmpty()) {
                            apiMatches = mapped
                            renderCurrentTab()
                        }
                    }
                } catch (_: Exception) {
                }
            }
        })
    }

    private fun renderCurrentTab() {
        if (currentTabIndex == 0) {
            val source = if (apiMatches.isNotEmpty()) apiMatches else fallbackMatches
            adapter.updateData(source.map { FeedRow.MatchRow(it) })
        } else {
            adapter.updateData(channelsList.map { FeedRow.ChannelRow(it) })
        }
    }

    private fun handleRowClick(row: FeedRow) {
        val targetChannel = when (row) {
            is FeedRow.MatchRow -> {
                channelsList.find { it.id == row.match.channel_id }
                    ?: channelsList.find { row.match.league.contains(it.category, ignoreCase = true) }
                    ?: channelsList.firstOrNull()
            }
            is FeedRow.ChannelRow -> row.channel
        }

        if (targetChannel == null || targetChannel.streams.isEmpty()) {
            Toast.makeText(this, "لا توجد قناة بث متاحة حالياً", Toast.LENGTH_SHORT).show()
            return
        }

        startActivity(Intent(this, PlayerActivity::class.java).apply {
            putExtra("CHANNEL", targetChannel)
        })
    }

    private fun showUpdateDialog(updateUrl: String) {
        AlertDialog.Builder(this)
            .setTitle("تحديث جديد متاح")
            .setMessage("يتوفر إصدار أحدث من التطبيق. هل تريد تحميله الآن؟")
            .setPositiveButton("تحديث") { _, _ ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl)))
            }
            .setNegativeButton("لاحقاً", null)
            .show()
    }
}
