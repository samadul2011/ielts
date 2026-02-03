package com.samadul.ielts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ReadingQuestionAdapter(
    private var items: List<ReadingQuestion>,
    private val onAnswerSelected: ((String, Int) -> Unit)? = null
) : RecyclerView.Adapter<ReadingQuestionAdapter.ReadingQuestionViewHolder>() {

    private var selectedAnswers: MutableList<Int?> = MutableList(items.size) { null }
    private var numberOffset: Int = 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReadingQuestionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_reading_question, parent, false)
        return ReadingQuestionViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReadingQuestionViewHolder, position: Int) {
        holder.bind(items[position], position, numberOffset, selectedAnswers, onAnswerSelected)
    }

    override fun getItemCount(): Int = items.size

    fun updateData(
        newItems: List<ReadingQuestion>,
        preselected: Map<String, Int> = emptyMap(),
        numberOffset: Int = 0
    ) {
        items = newItems
        this.numberOffset = numberOffset
        selectedAnswers = MutableList(items.size) { index ->
            val questionId = items.getOrNull(index)?.id
            if (questionId != null) preselected[questionId] else null
        }
        notifyDataSetChanged()
    }

    fun getSelectedAnswers(): List<Int?> = selectedAnswers.toList()

    class ReadingQuestionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val questionText: TextView = itemView.findViewById(R.id.textQuestion)
        private val optionsGroup: RadioGroup = itemView.findViewById(R.id.radioGroupOptions)

        fun bind(
            item: ReadingQuestion,
            position: Int,
            numberOffset: Int,
            selectedAnswers: MutableList<Int?>,
            onAnswerSelected: ((String, Int) -> Unit)?
        ) {
            questionText.text = "${numberOffset + position + 1}. ${item.prompt}"
            optionsGroup.setOnCheckedChangeListener(null)
            optionsGroup.clearCheck()
            optionsGroup.removeAllViews()

            item.options.forEachIndexed { index, option ->
                val radioButton = RadioButton(itemView.context).apply {
                    id = View.generateViewId()
                    text = option
                    isChecked = selectedAnswers[position] == index
                }
                optionsGroup.addView(radioButton)
            }

            optionsGroup.setOnCheckedChangeListener { group, checkedId ->
                val selectedIndex = group.indexOfChild(group.findViewById(checkedId))
                if (selectedIndex >= 0) {
                    selectedAnswers[position] = selectedIndex
                    onAnswerSelected?.invoke(item.id, selectedIndex)
                }
            }
        }
    }
}
