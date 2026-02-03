package com.samadul.ielts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.samadul.ielts.databinding.ItemWordBinding

class WordListAdapter(
    private var items: List<String>,
    private val onSelect: (String, Int) -> Unit
) : RecyclerView.Adapter<WordListAdapter.WordViewHolder>() {

    private var selectedPosition: Int = RecyclerView.NO_POSITION

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WordViewHolder {
        val binding = ItemWordBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WordViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WordViewHolder, position: Int) {
        val word = items[position]
        holder.bind(word, position == selectedPosition)
        holder.itemView.setOnClickListener {
            val old = selectedPosition
            selectedPosition = holder.bindingAdapterPosition
            notifyItemChanged(old)
            notifyItemChanged(selectedPosition)
            onSelect(word, selectedPosition)
        }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<String>) {
        items = newItems
        selectedPosition = RecyclerView.NO_POSITION
        notifyDataSetChanged()
    }

    fun getSelectedWord(): String? {
        return if (selectedPosition in items.indices) items[selectedPosition] else null
    }

    fun getSelectedPosition(): Int = selectedPosition

    class WordViewHolder(private val binding: ItemWordBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(word: String, selected: Boolean) {
            binding.textWord.text = word
            binding.root.isSelected = selected
        }
    }
}
