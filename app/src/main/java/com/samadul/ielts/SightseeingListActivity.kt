package com.samadul.ielts

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.samadul.ielts.databinding.ActivitySightseeingListBinding

class SightseeingListActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySightseeingListBinding
    private lateinit var adapter: SightseeingAdapter
    private lateinit var listType: SightseeingListType

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySightseeingListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        listType = intent.getStringExtra(EXTRA_LIST_TYPE)?.let { SightseeingListType.valueOf(it) }
            ?: SightseeingListType.BANGLADESH

        binding.textTitle.text = when (listType) {
            SightseeingListType.BANGLADESH -> getString(R.string.sightseeing_bd_title)
            SightseeingListType.WORLD -> getString(R.string.sightseeing_world_title)
        }

        adapter = SightseeingAdapter(emptyList()) { place ->
            val intent = Intent(this, SightseeingDetailActivity::class.java)
            intent.putExtra(EXTRA_LIST_TYPE, listType.name)
            intent.putExtra(EXTRA_PLACE_ID, place.id)
            startActivity(intent)
        }

        binding.recyclerSightseeing.layoutManager = LinearLayoutManager(this)
        binding.recyclerSightseeing.adapter = adapter

        loadPlaces()
    }

    private fun loadPlaces() {
        val places = SightseeingRepository.getPlaces(listType, this)
        val items = buildList {
            places.groupBy { it.country }.forEach { (country, list) ->
                add(SightseeingListItem.Header(country))
                list.forEach { add(SightseeingListItem.PlaceItem(it)) }
            }
        }
        adapter.submitList(items)
    }

    companion object {
        const val EXTRA_LIST_TYPE = "extra_list_type"
        const val EXTRA_PLACE_ID = "extra_place_id"
    }
}
