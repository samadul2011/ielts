package com.samadul.ielts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.samadul.ielts.databinding.ItemSightseeingHeaderBinding
import com.samadul.ielts.databinding.ItemSightseeingPlaceBinding

class SightseeingAdapter(
    private var items: List<SightseeingListItem>,
    private val onPlaceClick: (SightseeingPlace) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_PLACE = 1
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is SightseeingListItem.Header -> TYPE_HEADER
            is SightseeingListItem.PlaceItem -> TYPE_PLACE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> {
                val binding = ItemSightseeingHeaderBinding.inflate(inflater, parent, false)
                HeaderViewHolder(binding)
            }
            else -> {
                val binding = ItemSightseeingPlaceBinding.inflate(inflater, parent, false)
                PlaceViewHolder(binding, onPlaceClick)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is SightseeingListItem.Header -> (holder as HeaderViewHolder).bind(item)
            is SightseeingListItem.PlaceItem -> (holder as PlaceViewHolder).bind(item.place)
        }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<SightseeingListItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    class HeaderViewHolder(private val binding: ItemSightseeingHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SightseeingListItem.Header) {
            binding.textHeader.text = item.title
        }
    }

    class PlaceViewHolder(
        private val binding: ItemSightseeingPlaceBinding,
        private val onPlaceClick: (SightseeingPlace) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(place: SightseeingPlace) {
            binding.textPlaceName.text = place.name
            binding.textPlaceCountry.text = place.country
            binding.root.setOnClickListener { onPlaceClick(place) }
        }
    }
}
