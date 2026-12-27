package com.example.livestreamapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import java.io.IOException
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var matchAdapter: MatchAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var emptyState: TextView
    private lateinit var offlineBanner: TextView
    private lateinit var searchField: EditText
    private lateinit var leagueFilter: Spinner
    private lateinit var filterButtons: Map<MatchFilter, Button>
    private var matches: List<MatchItem> = emptyList()
    private var selectedFilter = MatchFilter.ALL
    private var selectedLeague: String? = null
    private var settingLeagueOptions = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        swipeRefresh = findViewById(R.id.swipeRefresh)
        emptyState = findViewById(R.id.emptyState)
        offlineBanner = findViewById(R.id.offlineBanner)
        searchField = findViewById(R.id.searchMatches)
        leagueFilter = findViewById(R.id.leagueFilter)
        matchAdapter = MatchAdapter(::openDetails)

        findViewById<RecyclerView>(R.id.recyclerFeed).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = matchAdapter
        }
        filterButtons = mapOf(
            MatchFilter.ALL to findViewById(R.id.filterAll),
            MatchFilter.LIVE to findViewById(R.id.filterLive),
            MatchFilter.UPCOMING to findViewById(R.id.filterUpcoming),
            MatchFilter.FINISHED to findViewById(R.id.filterFinished)
        )
        filterButtons.forEach { (filter, button) ->
            button.setOnClickListener {
                selectedFilter = filter
                updateVisibleMatches()
            }
        }
        searchField.addTextChangedListener(SimpleTextWatcher { updateVisibleMatches() })
        leagueFilter.onItemSelectedListener = LeagueSelectionListener(
            isUpdating = { settingLeagueOptions },
            onSelected = { position ->
                selectedLeague = if (position == 0) null else leagueFilter.selectedItem?.toString()
                updateVisibleMatches()
            }
        )
        swipeRefresh.setOnRefreshListener(::loadData)

        loadData()
    }

    private fun loadData() {
        swipeRefresh.isRefreshing = true
        if (matches.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            emptyState.setText(R.string.loading_matches)
        }
        executor.execute {
            try {
                val result = MatchRepository(applicationContext).loadMatches()
                runOnUiThread {
                    matches = result.matches
                    offlineBanner.visibility = if (result.isOffline) View.VISIBLE else View.GONE
                    updateLeagueOptions()
                    updateVisibleMatches()
                    swipeRefresh.isRefreshing = false
                }
            } catch (error: IOException) {
                runOnUiThread {
                    swipeRefresh.isRefreshing = false
                    emptyState.visibility = if (matches.isEmpty()) View.VISIBLE else View.GONE
                    if (matches.isEmpty()) {
                        emptyState.setText(R.string.offline_matches)
                    }
                }
            }
        }
    }

    private fun updateLeagueOptions() {
        val previousLeague = selectedLeague
        val options = listOf(getString(R.string.all_leagues)) +
            matches.map { it.league }.distinct().sorted()
        settingLeagueOptions = true
        leagueFilter.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        val restoredPosition = previousLeague?.let(options::indexOf)?.takeIf { it > 0 } ?: 0
        leagueFilter.setSelection(restoredPosition, false)
        selectedLeague = if (restoredPosition == 0) null else options[restoredPosition]
        settingLeagueOptions = false
    }

    private fun updateVisibleMatches() {
        val query = searchField.text.toString().trim()
        val visibleMatches = matches.filter { match ->
            val matchesFilter = when (selectedFilter) {
                MatchFilter.ALL -> true
                MatchFilter.LIVE -> match.category == MatchCategory.LIVE
                MatchFilter.UPCOMING -> match.category == MatchCategory.UPCOMING
                MatchFilter.FINISHED -> match.category == MatchCategory.FINISHED
            }
            val matchesLeague = selectedLeague == null || match.league == selectedLeague
            val matchesQuery = query.isBlank() ||
                match.teamHome.contains(query, ignoreCase = true) ||
                match.teamAway.contains(query, ignoreCase = true) ||
                match.league.contains(query, ignoreCase = true)
            matchesFilter && matchesLeague && matchesQuery
        }

        matchAdapter.submitList(visibleMatches)
        emptyState.visibility = if (visibleMatches.isEmpty()) View.VISIBLE else View.GONE
        if (matches.isNotEmpty() && visibleMatches.isEmpty()) {
            emptyState.setText(R.string.empty_matches)
        } else if (matches.isEmpty()) {
            emptyState.setText(R.string.empty_matches)
        }
        filterButtons.forEach { (filter, button) ->
            button.setTextColor(
                getColor(if (filter == selectedFilter) R.color.accent else R.color.text_muted)
            )
        }
    }

    private fun openDetails(match: MatchItem) {
        startActivity(Intent(this, MatchDetailsActivity::class.java).apply {
            putExtra(MatchDetailsActivity.EXTRA_LEAGUE, match.league)
            putExtra(MatchDetailsActivity.EXTRA_HOME, match.teamHome)
            putExtra(MatchDetailsActivity.EXTRA_AWAY, match.teamAway)
            putExtra(MatchDetailsActivity.EXTRA_TIME, match.time)
            putExtra(MatchDetailsActivity.EXTRA_DATE, match.date)
            putExtra(MatchDetailsActivity.EXTRA_STATUS, match.status)
            putExtra(MatchDetailsActivity.EXTRA_STADIUM, match.stadium)
            match.homeScore?.let { putExtra(MatchDetailsActivity.EXTRA_HOME_SCORE, it) }
            match.awayScore?.let { putExtra(MatchDetailsActivity.EXTRA_AWAY_SCORE, it) }
        })
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
