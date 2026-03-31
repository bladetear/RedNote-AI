package com.xiaohongshu.ai

import android.view.MotionEvent
import android.view.View

class SwipeListener(
    private val onSwipeLeft: () -> Unit,
    private val onSwipeRight: () -> Unit
) : View.OnTouchListener {

    private var startX = 0f
    private var startY = 0f

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                return false
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - startX
                val dy = event.y - startY
                if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > 80) {
                    if (dx < 0) onSwipeLeft() else onSwipeRight()
                    return true
                }
                return false
            }
        }
        return false
    }
}
