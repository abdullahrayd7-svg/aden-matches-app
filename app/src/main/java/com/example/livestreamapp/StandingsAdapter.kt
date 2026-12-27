package com.example.livestreamapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class StandingsAdapter : RecyclerView.Adapter<StandingsAdapter.StandingViewHolder>() {
    private var items: List<StandingItem> = emptyList()

    fun submitList(standings: List<StandingItem>) {
        items = standings
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StandingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_standing, parent, false)
        return StandingViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: StandingViewHolder, position: Int) {
        val standing = items[position]
        holder.position.text = standing.position.toString()
        holder.team.text = standing.team
        holder.statistics.text = holder.itemView.context.getString(
            R.string.standing_stats,
            standing.played,
            standing.won,
            standing.draw,
            standing.lost,
            standing.points
        )
    }

    class StandingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val position: TextView = view.findViewById(R.id.standingPosition)
        val team: TextView = view.findViewById(R.id.standingTeam)
        val statistics: TextView = view.findViewById(R.id.standingStats)
    }
}
