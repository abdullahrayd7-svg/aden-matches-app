package com.example.livestreamapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class FeedAdapter(
    private val onMatchClick: (MatchItem) -> Unit,
    private val onChannelClick: (ChannelItem) -> Unit
) : RecyclerView.Adapter<FeedAdapter.VH>() {

    private val items = mutableListOf<FeedRow>()

    fun submitList(newItems: List<FeedRow>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.txtTitle)
        val subtitle: TextView = view.findViewById(R.id.txtSubtitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_card, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        when (val row = items[position]) {
            is FeedRow.SectionHeader -> {
                holder.title.text = row.title
                holder.subtitle.text = ""
                holder.subtitle.visibility = View.GONE
                holder.itemView.setOnClickListener(null)
            }
            is FeedRow.MatchRow -> {
                val m = row.match
                holder.subtitle.visibility = View.VISIBLE
                holder.title.text = "${m.teamHome} × ${m.teamAway}"
                holder.subtitle.text = "${m.league} • ${m.time} • ${m.status}"
                holder.itemView.setOnClickListener { onMatchClick(m) }
            }
            is FeedRow.ChannelRow -> {
                val c = row.channel
                holder.subtitle.visibility = View.VISIBLE
                holder.title.text = c.name
                holder.subtitle.text = "${c.category} • ${c.streams.size} جودة"
                holder.itemView.setOnClickListener { onChannelClick(c) }
            }
        }
    }
}
