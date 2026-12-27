package com.example.livestreamapp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

sealed class FeedRow {
    data class MatchRow(val match: MatchItem) : FeedRow()
    data class ChannelRow(val channel: ChannelItem) : FeedRow()
}

class FeedAdapter(
    private var items: List<FeedRow>,
    private val onClick: (FeedRow) -> Unit
) : RecyclerView.Adapter<FeedAdapter.FeedViewHolder>() {

    class FeedViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvSubtitle: TextView = view.findViewById(R.id.tvSubtitle)
        val tvBadge: TextView = view.findViewById(R.id.tvBadge)
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvMeta: TextView = view.findViewById(R.id.tvMeta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeedViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_card, parent, false)
        return FeedViewHolder(view)
    }

    override fun onBindViewHolder(holder: FeedViewHolder, position: Int) {
        when (val row = items[position]) {
            is FeedRow.MatchRow -> {
                val m = row.match
                holder.tvSubtitle.text = m.league
                holder.tvBadge.text = m.status
                holder.tvBadge.setBackgroundColor(
                    if (m.status.contains("مباشر") || m.status.equals("LIVE", true))
                        Color.parseColor("#E53935")
                    else
                        Color.parseColor("#2A3444")
                )
                holder.tvTitle.text = "${m.team_home}  ×  ${m.team_away}"
                holder.tvMeta.text = "التوقيت: ${m.time}  •  اضغط لفتح البث"
            }

            is FeedRow.ChannelRow -> {
                val c = row.channel
                holder.tvSubtitle.text = c.category
                holder.tvBadge.text = "${c.streams.size} جودة"
                holder.tvBadge.setBackgroundColor(Color.parseColor("#1E3A5F"))
                holder.tvTitle.text = c.name
                holder.tvMeta.text = "مصادر متاحة: ${c.streams.joinToString { it.quality }}"
            }
        }

        holder.itemView.setOnClickListener { onClick(row) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<FeedRow>) {
        items = newItems
        notifyDataSetChanged()
    }
}
