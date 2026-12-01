package com.livetracker.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HistoryAdapter(private var items: List<SessionHistory>) :
    RecyclerView.Adapter<HistoryAdapter.Holder>() {

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.historyTitle)
        val detail: TextView = v.findViewById(R.id.historyDetail)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(h: Holder, pos: Int) {
        val s = items[pos]
        val typeText = if (s.type == NetworkMonitor.TYPE_WIFI) "ওয়াইফাই" else "মোবাইল ডাটা"
        h.title.text = "$typeText • ${FormatUtils.formatBytes(s.bytesUsed)}"
        h.detail.text = "${FormatUtils.formatDhaka(s.startTimeMillis)} — ${FormatUtils.formatDhakaTime(s.endTimeMillis)}"
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<SessionHistory>) {
        items = newItems
        notifyDataSetChanged()
    }
}
