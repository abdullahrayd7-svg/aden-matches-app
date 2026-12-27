package com.example.livestreamapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MatchAdapter(
    private val onMatchClick: (MatchItem) -> Unit
) : RecyclerView.Adapter<MatchAdapter.MatchViewHolder>() {
    private var items: List<MatchItem> = emptyList()

    fun submitList(matches: List<MatchItem>) {
        items = matches
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_card, parent, false)
        return MatchViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) {
        val match = items[position]
        holder.title.text = "${match.teamHome}  ×  ${match.teamAway}"
        val score = if (match.homeScore != null && match.awayScore != null) {
            " • ${match.homeScore} - ${match.awayScore}"
        } else {
            ""
        }
        val date = match.date.ifBlank { holder.itemView.context.getString(R.string.unknown_value) }
        holder.subtitle.text =
            "${match.league} • $date • ${match.time} (عدن +03)$score"
        holder.status.text = match.status
        val statusColor = when (match.category) {
            MatchCategory.LIVE -> R.color.live
            MatchCategory.FINISHED -> R.color.finished
            MatchCategory.UPCOMING -> R.color.accent
        }
        holder.status.setTextColor(holder.itemView.context.getColor(statusColor))
        holder.itemView.setOnClickListener { onMatchClick(match) }
    }

    class MatchViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.txtTitle)
        val subtitle: TextView = view.findViewById(R.id.txtSubtitle)
        val status: TextView = view.findViewById(R.id.txtStatus)
    }
}
