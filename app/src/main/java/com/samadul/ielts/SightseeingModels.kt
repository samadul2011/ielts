package com.samadul.ielts

import android.content.Context
import org.json.JSONObject

enum class SightseeingListType {
    BANGLADESH,
    WORLD
}

data class SightseeingPlace(
    val id: String,
    val name: String,
    val country: String,
    val description: String,
    val imageUrl: String
)

sealed class SightseeingListItem {
    data class Header(val title: String) : SightseeingListItem()
    data class PlaceItem(val place: SightseeingPlace) : SightseeingListItem()
}

object SightseeingRepository {
    private var cachedPlaces: Map<SightseeingListType, List<SightseeingPlace>>? = null

    fun getPlaces(type: SightseeingListType, context: Context? = null): List<SightseeingPlace> {
        if (cachedPlaces == null && context != null) {
            loadFromJson(context)
        }
        return cachedPlaces?.get(type) ?: emptyList()
    }

    fun getPlaceById(type: SightseeingListType, id: String, context: Context? = null): SightseeingPlace? {
        return getPlaces(type, context).firstOrNull { it.id == id }
    }

    private fun loadFromJson(context: Context) {
        try {
            val inputStream = context.assets.open("sightseeing.json")
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(jsonString)
            val sightseeingArray = json.getJSONObject("sightseeing")
            
            val bangladeshList = mutableListOf<SightseeingPlace>()
            val worldList = mutableListOf<SightseeingPlace>()
            
            // Parse Bangladesh places
            val bangladeshJson = sightseeingArray.getJSONArray("bangladesh")
            for (i in 0 until bangladeshJson.length()) {
                bangladeshList.add(parsePlace(bangladeshJson.getJSONObject(i)))
            }
            
            // Parse World places
            val worldJson = sightseeingArray.getJSONArray("world")
            for (i in 0 until worldJson.length()) {
                worldList.add(parsePlace(worldJson.getJSONObject(i)))
            }
            
            cachedPlaces = mapOf(
                SightseeingListType.BANGLADESH to bangladeshList,
                SightseeingListType.WORLD to worldList
            )
        } catch (e: Exception) {
            e.printStackTrace()
            cachedPlaces = mapOf(
                SightseeingListType.BANGLADESH to emptyList(),
                SightseeingListType.WORLD to emptyList()
            )
        }
    }

    private fun parsePlace(json: JSONObject): SightseeingPlace {
        return SightseeingPlace(
            id = json.getString("id"),
            name = json.getString("name"),
            country = json.getString("country"),
            description = json.getString("description"),
            imageUrl = json.getString("imageUrl")
        )
    }
}
