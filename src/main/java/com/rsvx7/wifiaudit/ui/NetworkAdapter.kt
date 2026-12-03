<![CDATA[package com.rsvx7.wifiaudit.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.rsvx7.wifiaudit.R
import com.rsvx7.wifiaudit.data.WifiNetwork

class NetworkAdapter(
    private val onClick: (WifiNetwork) -> Unit
) : RecyclerView.Adapter<NetworkAdapter.Holder>() {

    private val items = mutableListOf<WifiNetwork>()

    fun submit(list: List<WifiNetwork>) {
        val old = items.toList()
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(a: Int, b: Int) = old[a].key == list[b].key
            override fun areContentsTheSame(a: Int, b: Int) = old[a] == list[b]
        })
        items.clear()
        items.addAll(list)
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_network, parent, false)
        return Holder(v)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    inner class Holder(v: View) : RecyclerView.ViewHolder(v) {
        private val ssid: TextView = v.findViewById(R.id.tvSsid)
        private val bssid: TextView = v.findViewById(R.id.tvBssid)
        private val vendor: TextView = v.findViewById(R.id.tvVendor)
        private val sec: TextView = v.findViewById(R.id.tvSec)
        private val band: TextView = v.findViewById(R.id.tvBand)
        private val level: TextView = v.findViewById(R.id.tvLevel)
        private val icon: ImageView = v.findViewById(R.id.ivSignal)

        fun bind(n: WifiNetwork) {
            val ctx = itemView.context
            ssid.text = n.ssid.ifEmpty { "<مخفي>" }
            bssid.text = n.bssid
            vendor.text = n.vendor
            sec.text = n.security
            band.text = "${n.band} · ch${n.channel}"
            level.text = n.levelLabel

            val color = when (n.strength) {
                4, 3 -> R.color.accent
                2 -> R.color.warn
                else -> R.color.danger
            }
            level.setTextColor(ContextCompat.getColor(ctx, color))
            icon.setColorFilter(ContextCompat.getColor(ctx, color))

            val secColor = when (n.security) {
                "OPEN" -> R.color.danger
                "WEP" -> R.color.warn
                "WPA" -> R.color.warn
                else -> R.color.accent2
            }
            sec.setTextColor(ContextCompat.getColor(ctx, secColor))

            itemView.setOnClickListener { onClick(n) }
        }
    }
}
]]>