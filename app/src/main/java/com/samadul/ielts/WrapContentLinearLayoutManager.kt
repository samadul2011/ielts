package com.samadul.ielts

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Custom LinearLayoutManager that properly calculates height for all items
 * when RecyclerView is placed inside a ScrollView.
 * This ensures all items are rendered and visible.
 */
class WrapContentLinearLayoutManager(context: Context) : LinearLayoutManager(context) {
    
    override fun onMeasure(
        recycler: RecyclerView.Recycler,
        state: RecyclerView.State,
        widthSpec: Int,
        heightSpec: Int
    ) {
        val heightMode = View.MeasureSpec.getMode(heightSpec)
        val heightSize = View.MeasureSpec.getSize(heightSpec)
        
        // If height is not specified (wrap_content inside ScrollView)
        // measure all children to get total height
        if (heightMode == View.MeasureSpec.UNSPECIFIED || heightMode == View.MeasureSpec.AT_MOST) {
            var height = 0
            for (i in 0 until itemCount) {
                try {
                    val view = recycler.getViewForPosition(i)
                    if (view.layoutParams == null) {
                        view.layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                    
                    measureChild(view, widthSpec, 0)
                    val measuredHeight = view.measuredHeight
                    val params = view.layoutParams as RecyclerView.LayoutParams
                    height += measuredHeight + params.topMargin + params.bottomMargin
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            // Set the calculated height
            val newHeightSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            super.onMeasure(recycler, state, widthSpec, newHeightSpec)
        } else {
            super.onMeasure(recycler, state, widthSpec, heightSpec)
        }
    }
    
    override fun canScrollVertically(): Boolean {
        // Disable vertical scrolling - let the parent ScrollView handle it
        return false
    }
}
