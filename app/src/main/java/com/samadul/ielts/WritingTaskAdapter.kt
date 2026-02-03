package com.samadul.ielts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class WritingTaskAdapter(
    private var items: List<WritingTask>,
    private val onClick: (WritingTask) -> Unit
) : RecyclerView.Adapter<WritingTaskAdapter.WritingTaskViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WritingTaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_writing_task, parent, false)
        return WritingTaskViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: WritingTaskViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<WritingTask>) {
        items = newItems
        notifyDataSetChanged()
    }

    class WritingTaskViewHolder(
        itemView: View,
        private val onClick: (WritingTask) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val title: TextView = itemView.findViewById(R.id.textWritingTaskTitle)
        private val meta: TextView = itemView.findViewById(R.id.textWritingTaskMeta)
        private var current: WritingTask? = null

        init {
            itemView.setOnClickListener {
                current?.let(onClick)
            }
        }

        fun bind(item: WritingTask) {
            current = item
            title.text = item.title
            meta.text = "Task ID: ${item.id}"
        }
    }
}
