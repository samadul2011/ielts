package com.samadul.ielts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SpeakingPromptAdapter(
    private var items: List<SpeakingPrompt>,
    private val onClick: (SpeakingPrompt) -> Unit
) : RecyclerView.Adapter<SpeakingPromptAdapter.SpeakingPromptViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SpeakingPromptViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_speaking_prompt, parent, false)
        return SpeakingPromptViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: SpeakingPromptViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<SpeakingPrompt>) {
        items = newItems
        notifyDataSetChanged()
    }

    class SpeakingPromptViewHolder(
        itemView: View,
        private val onClick: (SpeakingPrompt) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val title: TextView = itemView.findViewById(R.id.textSpeakingPromptTitle)
        private val meta: TextView = itemView.findViewById(R.id.textSpeakingPromptMeta)
        private var current: SpeakingPrompt? = null

        init {
            itemView.setOnClickListener {
                current?.let(onClick)
            }
        }

        fun bind(item: SpeakingPrompt) {
            current = item
            title.text = item.title
            meta.text = "Prompt ID: ${item.id}"
        }
    }
}
