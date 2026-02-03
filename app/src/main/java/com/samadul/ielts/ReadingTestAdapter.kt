package com.samadul.ielts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ReadingTestAdapter(
    private var items: List<ReadingTest>,
    private val onClick: (ReadingTest) -> Unit
) : RecyclerView.Adapter<ReadingTestAdapter.ReadingTestViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReadingTestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_reading_test, parent, false)
        return ReadingTestViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: ReadingTestViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<ReadingTest>) {
        items = newItems
        notifyDataSetChanged()
    }

    class ReadingTestViewHolder(
        itemView: View,
        private val onClick: (ReadingTest) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val title: TextView = itemView.findViewById(R.id.textReadingTestTitle)
        private val meta: TextView = itemView.findViewById(R.id.textReadingTestMeta)
        private var current: ReadingTest? = null

        init {
            itemView.setOnClickListener {
                current?.let(onClick)
            }
        }

        fun bind(item: ReadingTest) {
            current = item
            title.text = item.title
            meta.text = "Questions: ${item.questions.size}"
        }
    }
}
