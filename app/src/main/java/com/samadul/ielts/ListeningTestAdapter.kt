package com.samadul.ielts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ListeningTestAdapter(
    private var items: List<ListeningTest>,
    private val onClick: (ListeningTest) -> Unit
) : RecyclerView.Adapter<ListeningTestAdapter.ListeningTestViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListeningTestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_listening_test, parent, false)
        return ListeningTestViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: ListeningTestViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<ListeningTest>) {
        items = newItems
        notifyDataSetChanged()
    }

    class ListeningTestViewHolder(
        itemView: View,
        private val onClick: (ListeningTest) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val title: TextView = itemView.findViewById(R.id.textTestTitle)
        private val description: TextView = itemView.findViewById(R.id.textTestDescription)
        private var current: ListeningTest? = null

        init {
            itemView.setOnClickListener {
                current?.let(onClick)
            }
        }

        fun bind(item: ListeningTest) {
            current = item
            title.text = item.title
            description.text = item.description
        }
    }
}
